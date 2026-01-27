package com.android.diaryapp

import com.bumptech.glide.Glide
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.util.Log
//import android.view.Gravity
import android.view.View
//import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.core.widget.NestedScrollView
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.format.TitleFormatter


class MainActivity : AppCompatActivity() {

    // --- 데이터 및 상태 변수 ---
    private lateinit var db: FirebaseFirestore // Firestore 데이터베이스 객체
    private val currentTodoList = mutableListOf<TodoItem>() // 현재 선택된 날짜의 일정 목록
    private lateinit var adapter: TodoAdapter // 일정 리사이클러뷰 어댑터
    private lateinit var calendarView: MaterialCalendarView // 메인 화면의 달력 뷰
    private var selectedDate: String = "" // 선택된 날짜 형식 (YYYY-MM-DD)
    private lateinit var addBtn: FloatingActionButton // 일정 추가 버튼

    // --- UI 컴포넌트 (일기 영역) ---
    private lateinit var etDiaryTitle: EditText // 일기 제목
    private lateinit var ivDiaryImage: ImageView // AI 생성 그림
    private lateinit var etDiaryContent: EditText // 사용자의 일기 내용
    private lateinit var tvAiComment: TextView // AI 감상평
    private lateinit var btnWeather: Button // 날씨 선택 버튼
    private var selectedWeather: String = "" // 사용자가 선택한 날씨 이모지 저장
    private lateinit var btnSaveDiary: Button // 일기 저장 버튼
    private lateinit var layoutBackDeleteDiary: LinearLayout // 일기 저장 후 나타나는 돌아가기/삭제 버튼 레이아웃
    private lateinit var btnDeleteDiary: Button // 일기 삭제 버튼
    private lateinit var btnBackToCalendar: Button // 달력 탭으로 이동 버튼

    // --- 이미지 저장 및 불러오기 변수 ---
    private var cachedBitmap: Bitmap? = null
    private var cachedDate: String = ""

    // --- 회원 auth 변수 ---
    private lateinit var auth: FirebaseAuth // Firebase 인증 객체
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var tvName: TextView // 사이드바 표시용 이름
    private lateinit var tvEmail: TextView // 사이드바 표시용 이메일
    private lateinit var btnLogin: Button // 사이드바 로그인 버튼
    private lateinit var btnLogout: Button // 사이드바 로그아웃 버튼

    // --- 구글 로그인 과정 ---
    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)!!
                firebaseAuthWithGoogle(account.idToken!!) // 구글 서버에 등록한 토믄(SHA-1)으로 파이어베이스 인증
            } catch (e: ApiException) {
                Log.e("GoogleLogin", "로그인 실패: ${e.message}") // 확인용
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen() // 안드로이드 앱 처음 시작 시 앱 로고와 함께 지나가는 화면
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // 구글 계정 로그인
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id)) // JSON에서 자동으로 가져옴
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // 매번 첫 실행 시, '오늘 날짜'를 기본값으로 설정
        val today = CalendarDay.today()
        selectedDate = String.format("%04d-%02d-%02d", today.year, today.month, today.day)
        findViewById<TextView>(R.id.dateText).text = "${today.month}월 ${today.day}일"

        // 상단바(툴바)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = ""
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        // 상단바에 로고 배치
        val logo = findViewById<ImageView>(R.id.toolbar_logo)
        val params = logo.layoutParams
        params.width = 150.dpToPx()
        params.height = 105.dpToPx()
        logo.layoutParams = params

        // 앱 실행 시, 저장된 그림이 있다면 불러오기
        loadStickerForDate(selectedDate)
        initViews()
        updateAuthUI(auth.currentUser) // 로그인 상태에 따라 버튼 텍스트 변경
    }

    private fun initViews() {
        // -- [기본 UI 및 달력 초기화] --
        addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val selectDateText = findViewById<TextView>(R.id.dateText)
        val layoutSchedule = findViewById<ConstraintLayout>(R.id.layoutSchedule)
        val layoutDiary = findViewById<NestedScrollView>(R.id.layoutDiary)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val emptyText = findViewById<TextView>(R.id.emptyText)
        val calendarTitleView = findViewById<TextView>(R.id.calendarTitleView)

        calendarView = findViewById(R.id.calendarView)
        calendarView.setTopbarVisible(false) // 기본 상단바 대신 직접 설정해서 사용
        // 달력 '월' 변경 시, 달력 상단 타이틀 변경
        calendarView.setOnMonthChangedListener { _, date ->
            calendarTitleView.text = "${date.year}년 ${date.month}월"
        }
        // 달력 내 상단 타이틀 형식 지정
        calendarView.setTitleFormatter(TitleFormatter { day ->
            "${day.year}년 ${day.month}월"
        })
        // 타이틀 클릭 시 연/월 선택 다이얼로그
        calendarTitleView.setOnClickListener {
            Log.d("TITLE_CLICK", "타이틀 클릭됨") //확인용
            showYearMonthGridPicker()
        }

        // --- [일기 관련 뷰 초기화] ---
        etDiaryTitle = findViewById(R.id.etDiaryTitle)
        etDiaryContent = findViewById(R.id.etDiaryContent)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        ivDiaryImage = findViewById(R.id.ivDiaryImage)

        // --- [일정 리사이클러뷰 및 어댑터 설정] ---
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(
            currentTodoList,
            { clickedItem -> // 일정 체크박스 클릭 시: DB 업데이트 및 캘린더 점 표시 갱신
                updateTodoInFirestore(clickedItem)
                updateCalendarDots()
            },
            { itemToDelete -> // 삭제 시: DB에서 삭제 요청
                deleteTodoFromFirestore(itemToDelete, recyclerView, emptyText)
            },
            { itemToEdit -> // 각 일정 길게 누를 시: 수정 가능하도록 다이얼로그 호출
                showAddTodoDialog(recyclerView, emptyText, isEdit = true, todoItem = itemToEdit)
            }
        )
        recyclerView.adapter = adapter

        // --- [사이드 바에서 로그인 설정] ---
        val loginPlaceholder = findViewById<View>(R.id.loginPlaceholder)
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        loginPlaceholder.apply {
            isClickable = true
            isFocusable = true
        }

        setSupportActionBar(toolbar)
        // 상단바에 사이드바와 연결되는 버튼 생성
        val toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close)
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toolbar.navigationIcon?.setTint(android.graphics.Color.WHITE)

        // 사이드바에 사용자 정보 연결
        val headerView = navView.getHeaderView(0)
        tvName = headerView.findViewById(R.id.tvUserName)
        tvEmail = headerView.findViewById(R.id.tvUserEmail)
        btnLogin = headerView.findViewById(R.id.btnGoogleLogin)
        btnLogout = headerView.findViewById(R.id.btnLogout)

        // 로그인 버튼 클릭시 바로 로그인 되지 않고, 개인정보수집 동의 팝업 먼저 띄우기
        btnLogin.setOnClickListener {
            showPrivacyConsentDialog()
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        // 로그아웃
        btnLogout.setOnClickListener {
            auth.signOut()
            googleSignInClient.signOut().addOnCompleteListener {
                updateAuthUI(null)
                drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

        // 사이드바에 앱 설명 버튼으로 팝업 띄우기
        navView.setNavigationItemSelectedListener { menuItem ->
            if (menuItem.itemId == R.id.nav_description) {
                AlertDialog.Builder(this)
                    .setTitle("Canvas Day 설명")
                    .setMessage("🎨 Canvas Day는 당신의 하루를 기록하는 특별한 공간입니다.\n\n✅ 캘린더를 통해 일정을 관리하세요.\n✅ 그날의 소중한 감정을 일기로 남길 수 있습니다.\n✅ 구글 로그인을 통해 안전하게 데이터를 보관하세요.")
                    .setPositiveButton("확인", null).show()

                menuItem.isChecked = false
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            false
        }

        // --- [달력 하단 탭 레이아웃(일정/일기)] ---
        tabLayout.addTab(tabLayout.newTab().setText("일정"))
        tabLayout.addTab(tabLayout.newTab().setText("일기"))
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) { // 일정 탭
                    calendarView.visibility = View.VISIBLE
                    selectDateText.visibility = View.VISIBLE
                    layoutSchedule.visibility = View.VISIBLE
                    layoutDiary.visibility = View.GONE
                } else { // 일기 탭
                    calendarView.visibility = View.GONE
                    selectDateText.visibility = View.GONE
                    layoutSchedule.visibility = View.GONE
                    layoutDiary.visibility = View.VISIBLE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // --- [달력 내 날짜 선택 시 DB와 데이터 동기화] ---
        calendarView.setOnDateChangedListener { _, date, _ ->
            // 선택된 날짜를 DB 조회용 형식으로 저장
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
            selectDateText.text = "${date.month}월 ${date.day}일"
            // 선택된 날짜에 해당되는 일정, AI 생성 스티커, 기존 일기 텍스트 불러오기
            fetchTodosFromFirestore(recyclerView, emptyText)
            loadStickerForDate(selectedDate)
            loadDiary(selectedDate)
        }

        // 일정 추가 버튼
        addBtn.setOnClickListener {
            Log.d("CheckBtn", "버튼 클릭됨!") //확인용
            showAddTodoDialog(recyclerView, emptyText)
        }

        // 일기 저장
        btnSaveDiary.setOnClickListener { saveDiary() }

        // --- [일기 작성 공간 UI 연결] ---
        btnWeather = findViewById(R.id.btnWeather)
        layoutBackDeleteDiary = findViewById(R.id.layoutBackDeleteDiary)
        btnBackToCalendar = findViewById(R.id.btnBackToCalendar)
        btnDeleteDiary = findViewById(R.id.btnDeleteDiary)
        tvAiComment = findViewById(R.id.tvAiComment)

        // 날씨 버튼 클릭 시, 이모지 선택 다이얼로그
        btnWeather.setOnClickListener {
            val emojis = arrayOf("☀️ 맑음", "☁️ 흐림", "🌧️ 비", "❄️ 눈")
            AlertDialog.Builder(this)
                .setTitle("오늘의 날씨 선택")
                .setItems(emojis) { _, which ->
                    selectedWeather = emojis[which].split(" ")[0] // 이모지만 저장
                    btnWeather.text = "$selectedWeather"
                }
                .show()
        }

        // 캘린더로 돌아가기 버튼 클릭 시, 일기 화면 대신 달력 화면으로 변경
        btnBackToCalendar.setOnClickListener {
            layoutDiary.visibility = View.GONE
            layoutSchedule.visibility = View.VISIBLE
            tabLayout.getTabAt(0)?.select() // 일정 탭 선택 상태로 초기화
        }

        // 삭제 버튼 클릭 시 일기 삭제
        btnDeleteDiary.setOnClickListener { deleteDiary() }
    }
    // 달력 화면 px 조정
    fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    // --- [로그인 유무에 따라 전체 화면 구성] ---
    private fun updateAuthUI(user: com.google.firebase.auth.FirebaseUser?) {
        val mainLayout = findViewById<View>(R.id.mainContentLayout) // 메인 화면(달력)
        val loginPlaceholder = findViewById<View>(R.id.loginPlaceholder) // 미로그인 시 안내 화면
        val navView = findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val ivUserProfile = headerView.findViewById<ImageView>(R.id.ivUserProfile) // 사이드 바 프로필 이미지

        if (user != null) {
            // 로그인 시, 사용자 정보 표시
            tvName.text = user.displayName
            tvEmail.text = user.email
            btnLogin.visibility = View.GONE // 로그인 버튼 숨기기
            btnLogout.visibility = View.VISIBLE // 로그아웃 버튼 표시

            mainLayout.visibility = View.VISIBLE // 메인 화면 표시
            loginPlaceholder.visibility = View.GONE // 미로그인 안내 화면 숨기기

            // 사용자의 구글 프로필 사진 불러오기 (Glide 라이브러리 사용)
            user.photoUrl?.let { uri: android.net.Uri ->
                Glide.with(this@MainActivity)
                    .load(uri)
                    .circleCrop()
                    .into(ivUserProfile)
            }

            // 로그인 시, 오늘 날짜에 해당하는 일정/일기 데이터 불러오기
            val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
            val emptyText = findViewById<TextView>(R.id.emptyText)
            fetchTodosFromFirestore(recyclerView, emptyText) // 일정
            loadDiary(selectedDate) // 일기
            updateCalendarDots() // 달력에 일정 표시(점) 업데이트
        } else { // 로그아웃 상태
            tvName.text = "로그인 해주세요"
            tvEmail.text = ""
            btnLogin.visibility = View.VISIBLE
            btnLogout.visibility = View.GONE

            mainLayout.visibility = View.GONE // 메인화면 숨기기(접근 불가)
            loginPlaceholder.visibility = View.VISIBLE // 로그인 안내화면 표시
            ivUserProfile.setImageResource(R.mipmap.ic_launcher_round) // 사이드바의 프로필 이미지도 기본으로 변경

            // 메모리에 존재하는 이전 사용자의 데이터 제거 및 UI 갱신
            currentTodoList.clear()
            adapter.notifyDataSetChanged()
        }

        Log.d("StickerCheck", "로그인 확인됨, 스티커 로드 시작") // 확인용
        updateCalendarStickers() // 로그인 시, 각 날짜 별 생성된 AI 스티커 표시
    }

    // 구글 로그인 전, 개인정보 수집 및 이용에 대한 동의 팝업
    private fun showPrivacyConsentDialog() {
        val inflater = layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_consent, null)
        val cbConsent = dialogView.findViewById<CheckBox>(R.id.cbConsent)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("로그인", null)
            .setNegativeButton("취소", null)
            .create()

        // 팝업 내 동의 체크 박스
        dialog.setOnShowListener {
            val posButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            posButton.isEnabled = false // 미동의 시, 로그인 불가

            // 동의 상태에 따라 로그인 버튼 활성화/비활성화
            cbConsent.setOnCheckedChangeListener { _, isChecked ->
                posButton.isEnabled = isChecked
            }

            posButton.setOnClickListener {
                signIn() // 동의 시, 구글 로그인 가능
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    // 구글 로그인 시작
    private fun signIn() {
        googleSignInLauncher.launch(googleSignInClient.signInIntent)
    }
    // 로그인 성공 시, 구글 토큰으로 Firebase 접근 인증
    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                updateAuthUI(auth.currentUser)
                Toast.makeText(this, "${auth.currentUser?.displayName}님 환영합니다!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- [일정] ---
    // Firestore에서 저장된 일정 목록 가져오기
    private fun fetchTodosFromFirestore(recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        // 경로: users(컬렉션) -> uid -> user_todos(컬렉션) -> {날짜} -> items(컬렉션)
        db.collection("users").document(user.uid)
            .collection("user_todos").document(selectedDate)
            .collection("items")
            .get()
            .addOnSuccessListener { result ->
                currentTodoList.clear() // 기존 메모리 비우기
                for (document in result) {
                    // 각 문서 데이터를 TodoItem 객체로 변환시키고 고유 ID 부여
                    val todo = document.toObject(TodoItem::class.java).apply {
                        id = document.id
                    }
                    currentTodoList.add(todo)
                }
                refreshUI(recyclerView, emptyText) // 리스트가 비었는지 확인 후 화면 갱신
            }
            .addOnFailureListener { e ->
                Log.e("FetchError", "데이터 로드 실패: ${e.message}") // 확인용
            }
    }

    // 작성한 일정 Firestore에 저장
    private fun saveTodoToFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return

        // 경로: users(컬렉션) -> uid -> user_todos(컬렉션) -> {날짜} -> items(컬렉션)
        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items")
            .add(item)
            .addOnSuccessListener {
                fetchTodosFromFirestore(recyclerView, emptyText) // 추가 성공 시, 새로고침
                updateCalendarDots() // 추가된 일정까지 포함하도록 달력 내 점 표시 업데이트
                Toast.makeText(this, "할 일이 추가되었습니다.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e("SaveTodo", "저장 실패", e) // 확인용
            }
    }

    // 일정 완료 상태를 Firestore에 반영
    private fun updateTodoInFirestore(item: TodoItem) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return // 해당 문서가 존재하지 않으면 중단

        // 경로: users(컬렉션) -> uid -> user_todos(컬렉션) -> {날짜} -> items(컬렉션)
        // done 필드만 선택적으로 갱신
        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items").document(item.id)
            .update("done", item.done)
    }

    // 일정 추가/수정
    private fun showAddTodoDialog(
        recyclerView: RecyclerView,
        emptyText: TextView,
        isEdit: Boolean = false,
        todoItem: TodoItem? = null
    ) {
        Log.d("CheckBtn", "다이얼로그 함수 진입 (수정모드: $isEdit)") // 확인용

        try {
            // dialog_add_todo.xml과 연결
            val view = layoutInflater.inflate(R.layout.dialog_add_todo, null)
            val editTodo = view.findViewById<EditText>(R.id.editTodo)
            val editTime = view.findViewById<EditText>(R.id.editTime)
            val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
            val editCategory = view.findViewById<EditText>(R.id.editCategory)
            val editMemo = view.findViewById<EditText>(R.id.editMemo)

            // 카테고리 설정
            val categories = listOf("업무", "공부", "운동", "기타")
            val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            categorySpinner.adapter = spinnerAdapter

            // 수정 시, 이전에 저장한 데이터 불러오기
            if (isEdit && todoItem != null) {
                editTodo.setText(todoItem.title)
                editTime.setText(todoItem.time)
                editMemo.setText(todoItem.memo)
                // 기존 카테고리 위치 찾기
                val categoryPos = categories.indexOf(todoItem.category)
                if (categoryPos >= 0) {
                    categorySpinner.setSelection(categoryPos)
                } else {
                    // 리스트 외 카테고리는 사용자가 직접 입력 가능
                    categorySpinner.setSelection(3) // '기타' 인덱스
                    editCategory.visibility = View.VISIBLE
                    editCategory.setText(todoItem.category)
                }
            }

            // 시간 선택
            editTime.isFocusable = false // 키보드 입력 방지
            editTime.setOnClickListener {
                val dialogView = layoutInflater.inflate(R.layout.dialog_time_picker, null)

                // '시' 표시 (00 ~ 23)
                val hp = dialogView.findViewById<NumberPicker>(R.id.hourPicker).apply {
                    minValue = 0
                    maxValue = 23
                    setFormatter { String.format("%02d", it) } // 한 자리 숫자도 00, 01, 02 와 같이 표시
                }
                // '분' 표시 (00 ~ 59)
                val mp = dialogView.findViewById<NumberPicker>(R.id.minutePicker).apply {
                    minValue = 0
                    maxValue = 59
                    setFormatter { String.format("%02d", it) }
                }

                // 수정 모드라면 기존 시간으로 초기화
                if (!editTime.text.isNullOrEmpty()) {
                    val split = editTime.text.toString().split(":")
                    hp.value = split[0].toInt()
                    mp.value = split[1].toInt()
                }
                // 시간 선택 용 보조 다이얼로그 생성
                AlertDialog.Builder(this)
                    .setTitle("시간 선택")
                    .setView(dialogView)
                    .setPositiveButton("확인") { _, _ ->
                        editTime.setText(String.format("%02d:%02d", hp.value, mp.value))
                    }
                    .show()
            }
            // 카테고리 '기타' 선택 시 직접 입력창 표시
            categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    editCategory.visibility = if (categories[pos] == "기타") View.VISIBLE else View.GONE
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }

            // 다이얼로그 생성
            val dialog = AlertDialog.Builder(this)
                .setTitle(if (isEdit) "할 일 수정" else "할 일 추가")
                .setView(view)
                .setPositiveButton(if (isEdit) "수정" else "추가", null) // 리스너 비워둠
                .setNegativeButton("취소", null)
                .create()

            dialog.setOnShowListener {
                val addButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

                addButton.setOnClickListener {
                    val todoText = editTodo.text.toString().trim()
                    val timeText = editTime.text.toString().trim()
                    val category = if (categorySpinner.selectedItem == "기타")
                        editCategory.text.toString().trim()
                    else
                        categorySpinner.selectedItem.toString().trim()

                    // 각 필요한 정보 입력 시 창 닫기 가능
                    when {
                        todoText.isEmpty() -> {
                            editTodo.error = "할 일을 입력해주세요"
                            editTodo.requestFocus()
                            return@setOnClickListener
                        }

                        timeText.isEmpty() -> {
                            editTime.error = "시간을 선택해주세요"
                            editTime.requestFocus()
                            return@setOnClickListener
                        }

                        category.isEmpty() -> {
                            Toast.makeText(this, "카테고리를 선택해주세요", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                    }

                    // 카테고리 별 고유 색상 지정 (달력 점 표시용)
                    val color = when(category) {
                        "업무" -> 0xFFE53935.toInt()
                        "공부" -> 0xFF43A047.toInt()
                        "운동" -> 0xFF1E88E5.toInt()
                        else -> 0xFF6200EE.toInt()
                    }

                    val memoText = editMemo.text.toString()

                    if (isEdit && todoItem != null) {
                        // 기존 아이텝 객체를 이용해서 firestore 업데이트
                        val updatedItem = todoItem.copy(
                            title = todoText,
                            time = timeText,
                            memo = memoText,
                            category = category,
                            categoryColor = color
                        )
                        updateTodoFullInFirestore(updatedItem, recyclerView, emptyText)
                    } else {
                        // 새로운 일정(TodoItem) 객체 생성하여 Firestroe 저장
                        val newItem = TodoItem(
                            userId = auth.currentUser?.uid ?: "",
                            date = selectedDate,
                            title = todoText,
                            time = timeText,
                            memo = memoText,
                            category = category,
                            categoryColor = color
                        )
                        saveTodoToFirestore(newItem, recyclerView, emptyText)
                    }

                    dialog.dismiss() // 정상 입력일 때만 완료
                }
            }

            dialog.show()

        } catch (e: Exception) {
            Log.e("CheckBtn", "에러 발생: ${e.message}") // 확인용
        }
    }

    // Firestore 내 기존 데이터를 수정된 데이터로 변경
    private fun updateTodoFullInFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return // 기존에 작성한 이력이 없으면 업데이트 불가 (수정 반영이므로)
        // 경로: users(컬렉션) > {uid} > user_todos(컬렉션) > {날짜} > items(컬렉션)
        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items").document(item.id)
            .set(item) // 기존 문서를 새로운 item 객체로 덮어씌우기
            .addOnSuccessListener {
                // 수정 성공 시, 화면 갱신
                fetchTodosFromFirestore(recyclerView, emptyText)
                // 일정 별 점 색상 갱신
                updateCalendarDots()
                Toast.makeText(this, "수정되었습니다.", Toast.LENGTH_SHORT).show()
            }
    }

    // 선택한 일정 Firestore에서 영구 삭제
    private fun deleteTodoFromFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return

        // 실수를 방지하기 위한 삭제 확인 다이얼로그
        AlertDialog.Builder(this)
            .setTitle("할 일 삭제")
            .setMessage("'${item.title}'을(를) 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                // 경로: users(컬렉션) -> uid -> user_todos(컬렉션) -> {날짜} -> items(컬렉션)
                db.collection("users").document(user.uid)
                    .collection("user_todos").document(item.date)
                    .collection("items").document(item.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "삭제되었습니다.", Toast.LENGTH_SHORT).show()
                        fetchTodosFromFirestore(recyclerView, emptyText) // 일정 UI 갱신
                        updateCalendarDots() // 삭제 반영하여 달력 내 점 업데이트
                    }
                    .addOnFailureListener { e ->
                        Log.e("DeleteTodo", "삭제 실패: ${e.message}") // 확인용
                    }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    // 달력 내에 일정이 있는 날짜마다 점을 표시
    fun updateCalendarDots() {
        val user = auth.currentUser ?: return
        Log.d("DOT_CHECK", "CollectionGroup 조회 시작 - UID: ${user.uid}") // 확인용

        // 전 경로의 items 컬렉션에서 본인 UID만 필터링하여 조회
        db.collectionGroup("items")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { querySnapshot ->
                Log.d("DOT_CHECK", "찾은 총 아이템 개수: ${querySnapshot.size()}") // 확인용

                // 미완료된 일정만 필터링하여 각 날짜 별로 그룹화
                val groupedByDate = querySnapshot.toObjects(TodoItem::class.java)
                    .filter { !it.done } // 미완료 상태만
                    .groupBy { it.date }

                // 각 날짜별로 그룹화 된대로 달력에 점 표시
                for ((dateStr, items) in groupedByDate) {
                    try {
                        val dateParts = dateStr.split("-")
                        val calendarDay = CalendarDay.from(
                            dateParts[0].toInt(),
                            dateParts[1].toInt(),
                            dateParts[2].toInt()
                        )
                        // 각 해당 날짜의 일정 별 고유 색상 표시
                        val colors = items.map { it.categoryColor }.take(3)
                        calendarView.addDecorator(TodoDecorator(setOf(calendarDay), colors))
                        Log.d("DOT_CHECK", "$dateStr 점 찍기 완료") // 확인용
                    } catch (e: Exception) {
                        Log.e("DOT_CHECK", "날짜 처리 오류: ${e.message}") // 확인용
                    }
                }

                calendarView.invalidate() // 달력 새로고침
            }
            .addOnFailureListener { e ->
                Log.e("DOT_CHECK", "조회 실패: ${e.message}") // 확인용
            }
    }

    // --- [일기] ---
    // Firestore에서 선택된 날짜 별 일기 불러오기
    private fun loadDiary(date: String, retryCount: Int = 0) {
        val user = auth.currentUser ?: return
        // 새로운 날짜 선택 시 이전 UI 데이터(그림, 텍스트, 감상평) 초기화
        ivDiaryImage.visibility = View.GONE
        ivDiaryImage.setImageDrawable(null)
        tvAiComment.visibility = View.GONE
        tvAiComment.text = ""
        etDiaryTitle.setText("")
        etDiaryContent.setText("")

        // 경로: users(컬렉션) -> uid -> user_diaries(컬렉션) -> {날짜} -> items(컬렉션)
        db.collection("users").document(user.uid)
            .collection("user_diaries").document(date)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // 이미 작성된 일기가 존재하는 경우
                    etDiaryTitle.setText(document.getString("title"))
                    etDiaryContent.setText(document.getString("content"))
                    // '읽기 전용'으로 설정 (수정 방지)
                    etDiaryTitle.isFocusable = false
                    etDiaryContent.isFocusable = false
                    selectedWeather = document.getString("weather") ?: ""
                    btnWeather.text = if (selectedWeather.isEmpty()) "날씨 정보" else "$selectedWeather"
                    btnWeather.isClickable = false
                    btnWeather.isFocusable = false

                    // AI 감상평 불러오기
                    val aiComment = document.getString("gptComment")
                    if (!aiComment.isNullOrEmpty()) {
                        // AI 감상평이 존재하면 화면에 표시
                        tvAiComment.visibility = View.VISIBLE
                        tvAiComment.text = "⭐ Canvas Day의 편지:\n$aiComment"
                    } else {
                        // AI 코멘트가 아직 생성중인 경우, 재시도
                        if (retryCount < 6) {
                            tvAiComment.visibility = View.VISIBLE
                            tvAiComment.text = "⭐ Canvas Day가 일기를 읽고 생각에 빠졌어요..."
                            // 5초 뒤에 다시 불러오며 생성 여부 확인
                            tvAiComment.postDelayed({
                                loadDiary(date, retryCount + 1)
                            }, 5000)
                        } else {
                            // 30초가 지났는데도 없으면 숨기기
                            tvAiComment.visibility = View.GONE
                        }
                    }
                    // 저장 버튼 대신 돌아가기/삭제 버튼 표시
                    btnSaveDiary.visibility = View.GONE
                    layoutBackDeleteDiary.visibility = View.VISIBLE
                } else {
                    // 일기가 존재하지 않는 경우 새로 작성 가능
                    etDiaryTitle.setText("")
                    etDiaryContent.setText("")
                    etDiaryTitle.isFocusableInTouchMode = true
                    etDiaryContent.isFocusableInTouchMode = true
                    selectedWeather = ""
                    btnWeather.text = "날씨 정보"

                    btnWeather.isClickable = true
                    btnWeather.isFocusable = true
                    btnWeather.isEnabled = true

                    tvAiComment.visibility = View.GONE
                    btnSaveDiary.visibility = View.VISIBLE
                    layoutBackDeleteDiary.visibility = View.GONE
                }
            }
    }

    // 작성한 일기를 Firestore에 저장
    private fun saveDiary(isUpdate: Boolean = false) {
        val user = auth.currentUser ?: return
        val title = etDiaryTitle.text.toString()
        val content = etDiaryContent.text.toString()

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "제목과 내용을 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        // 저장할 데이터 구성
        val diaryData = hashMapOf(
            "userId" to user.uid,
            "title" to title,
            "content" to content,
            "weather" to selectedWeather,
            "timestamp" to com.google.firebase.Timestamp.now()
        )

        // 경로: users(컬렉션) -> uid -> user_diaries(컬렉션) -> {날짜} -> items(컬렉션)
        db.collection("users").document(user.uid)
            .collection("user_diaries").document(selectedDate)
            .set(diaryData) // 날짜를 문서 ID로 사용
            .addOnSuccessListener {
                Toast.makeText(this, "일기가 안전하게 기록되었습니다! ✨", Toast.LENGTH_SHORT).show()
                loadDiary(selectedDate) // 저장 후, 버튼 상태 갱신
                loadStickerForDate(selectedDate) // 생성된 AI 이미지 불러오기
            }
    }

    // 작성된 일기 Firestoer에서 영구적으로 삭제
    private fun deleteDiary() {
        val user = auth.currentUser ?: return
        // Firebase.storage 참조 (상단에 import com.google.firebase.ktx.storage.storage 필요)
        val storage = Firebase.storage

        AlertDialog.Builder(this)
            .setTitle("일기 삭제")
            .setMessage("오늘의 소중한 기록을 정말 지우실 건가요?\n삭제하면 다시 불러올 수 없어요.")
            .setPositiveButton("삭제할게요") { _, _ ->
                // 경로: users(컬렉션) -> uid -> user_diaries(컬렉션) -> {날짜} -> items(컬렉션)
                db.collection("users").document(user.uid)
                    .collection("user_diaries").document(selectedDate)
                    .delete()
                    .addOnSuccessListener {
                        // Storage 이미지 파일 삭제
                        val stickerRef = storage.reference.child("stickers/${user.uid}/$selectedDate.png")
                        stickerRef.delete().addOnSuccessListener {
                            Log.d("DeleteDiary", "이미지 삭제 완료") // 확인용
                        }.addOnFailureListener {
                            Log.e("DeleteDiary", "이미지가 이미 없거나 삭제 실패") // 확인용
                        }

                        // 로컬 상태 초기화
                        cachedBitmap = null
                        cachedDate = ""
                        Toast.makeText(this, "기록이 삭제되었습니다.", Toast.LENGTH_SHORT).show()

                        loadDiary(selectedDate) // 초기화 상태로 UI 갱신
                        updateCalendarStickers()
                        btnBackToCalendar.performClick() // 삭제 후 자동으로 캘린더 화면으로 이동
                    }
                    .addOnFailureListener { e ->
                        Log.e("DeleteDiary", "데이터베이스 삭제 실패: ${e.message}") // 확인용
                        Toast.makeText(this, "삭제 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("그대로 둘래요", null)
            .show()
    }

    // 캘린더 내 일기가 작성된 모든 날짜에 AI 스티커 표시
    private fun updateCalendarStickers() {
        val user = auth.currentUser ?: return
        val storage = Firebase.storage

        // 기존 스티커와 일정 표시를 모두 제거
        calendarView.removeDecorators()
        // 변경된 스티커와 일정 표시 점 불러오기
        updateCalendarDots()

        // Firestore에서 일기가 있는 날짜들을 먼저 불러오기
        db.collection("users").document(user.uid)
            .collection("user_diaries")
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    calendarView.invalidateDecorators() // 일기가 없으면 스티커 없이 새로고침
                }
                for (doc in documents) {
                    val dateStr = doc.id

                    // 해당 날짜에 이미지(스티커)가 Storage 내에 존재하는지 확인
                    val stickerRef = storage.reference.child("stickers/${user.uid}/$dateStr.png")
                    stickerRef.getBytes(1024 * 1024).addOnSuccessListener { bytes ->
                        // 이미지(스티커)가 있다면 비트맵으로 변환 후 달력 크기에 맞게 조정
                        val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 120, true)
                        
                        val dateParts = dateStr.split("-")
                        val calendarDay = CalendarDay.from(
                            dateParts[0].toInt(),
                            dateParts[1].toInt(),
                            dateParts[2].toInt()
                        )
                        // 스티커를 해당 날짜 칸에 표시
                        calendarView.addDecorator(StickerDecorator(calendarDay, scaledBitmap))
                        calendarView.invalidateDecorators() // 달력 UI 새로고침
                    }.addOnFailureListener {
                        calendarView.invalidateDecorators()
                        // 스티커가 없는 날짜는 로그만 남기고 넘어가기
                        Log.d("StickerCheck", "해당 날짜($dateStr)는 아직 그림이 생성되지 않았습니다.")
                    }
                }
            }
    }

    //  일기 화면에 해당 날짜의 AI 생성 이미지 불러오기
    private fun loadStickerForDate(selectedDate: String, retryCount: Int = 0) {
        val ivDiaryImage = findViewById<ImageView>(R.id.ivDiaryImage)
        
        // 인터넷 연결(stickerRef) 전에 메모리부터 확인하여 동일한 날짜의 이미지가 존재하면 표시
        if (cachedDate == selectedDate && cachedBitmap != null) {
            ivDiaryImage.visibility = View.VISIBLE
            ivDiaryImage.setImageBitmap(cachedBitmap)
            Log.d("FirebaseStorage", "인터넷 안 거치고 메모리에서 즉시 표시!")
            return // 불필요한 서버 요청을 안 하도록 최적화
        }

        val userUid = Firebase.auth.currentUser?.uid ?: return
        val stickerRef = Firebase.storage.reference.child("stickers/$userUid/$selectedDate.png")

        stickerRef.downloadUrl.addOnSuccessListener { uri ->
            ivDiaryImage.visibility = View.VISIBLE
            Glide.with(this)
                .asBitmap() // 캐싱을 위해 비트맵으로 로드
                .load(uri)
                .placeholder(R.drawable.main_logo)
                .skipMemoryCache(false) // 캐시 기능 사용
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                .into(object : com.bumptech.glide.request.target.CustomTarget<Bitmap>() {
                    override fun onResourceReady(resource: Bitmap, transition: com.bumptech.glide.request.transition.Transition<in Bitmap>?) {
                        // 이미지 불러오기가 성공한 경우 캐시 변수에 저장
                        cachedBitmap = resource
                        cachedDate = selectedDate
                        ivDiaryImage.setImageBitmap(resource)
                        Log.d("FirebaseStorage", "캐시 저장 및 표시 완료") // 확인용
                    }
                    // 뷰 재사용시 처리
                    override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {
                        ivDiaryImage.setImageDrawable(placeholder)
                    }
                })
        }.addOnFailureListener { e ->
            // 이미지가 아직 생성 중인 경우, 10초 간격으로 5번 시도
            if (retryCount < 5) {
                ivDiaryImage.postDelayed({ loadStickerForDate(selectedDate, retryCount + 1) }, 10000)
            } else {
                ivDiaryImage.visibility = View.GONE
                cachedBitmap = null // 실패하면 캐시 비우기
            }
        }
    }

    // --- [UI 관리] ---
    private fun refreshUI(recyclerView: RecyclerView, emptyText: TextView) {
        // 일정이 유무에 따른 안내 문구
        if (currentTodoList.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
        }
        // UI 갱신 시, 각 날짜 별 스티커 유지용
        loadStickerForDate(selectedDate)
        updateCalendarStickers()
        updateCalendarDots()
    }

    // --- [달력 상탄 클릭 시, 원하는 일자로 이동 가능] ---
    private fun showYearMonthGridPicker() {
        // dialog_year_month_grid.xml 연결
        val dialogView = layoutInflater.inflate(R.layout.dialog_year_month_grid, null)
        val yearPicker = dialogView.findViewById<NumberPicker>(R.id.yearPicker) // 연도 선택
        val monthGrid = dialogView.findViewById<GridLayout>(R.id.monthGrid) // 월 선택
        val current = calendarView.currentDate // 현재 선택된 달력 날짜 정보 가져오기

        // 연도 설정
        yearPicker.minValue = 2000
        yearPicker.maxValue = 2100
        yearPicker.value = current.year // 현재 선택한 연도로 초기화
        monthGrid.removeAllViews() // 기존 뷰 초기화
        // 현재 선택한 '월' 버튼 표현
        var selectedMonthView: TextView? = null

        // '월' 버튼 생성
        for (m in 1..12) {
            val btn = TextView(this).apply {
                text = "${m}월"
                textSize = 15f
                gravity = android.view.Gravity.CENTER
                setPadding(24, 24, 24, 24)
                // 기본 스타일 설정
                setBackgroundResource(R.drawable.month_btn_bg)
                setTextColor(resources.getColor(android.R.color.black))
                // 균등하도록 비율 설정
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(12, 12, 12, 12)
                }

                // 현재 선택된 월은 선택된 버튼으로 초기화
                if (m == current.month) {
                    setBackgroundResource(R.drawable.month_btn_selected_bg)
                    setTextColor(resources.getColor(android.R.color.white))
                    selectedMonthView = this
                }

                setOnClickListener {
                    selectedMonthView?.apply { // 이전에 선택된 버튼은 기본으로
                        setBackgroundResource(R.drawable.month_btn_bg)
                        setTextColor(resources.getColor(android.R.color.black))
                    }
                    // 현재 클릭한 버튼 선택된 버튼으로 변경
                    setBackgroundResource(R.drawable.month_btn_selected_bg)
                    setTextColor(resources.getColor(android.R.color.white))
                    selectedMonthView = this
                    // 메인 달력에서 선택한 연도/월의 1일로 이동
                    val y = yearPicker.value
                    val target = CalendarDay.from(y, m, 1)
                    calendarView.setCurrentDate(target, true)
                }
            }

            monthGrid.addView(btn)
        }

        AlertDialog.Builder(this)
            .setTitle("연 / 월 선택")
            .setView(dialogView)
            .setNegativeButton("확인", null) // 선택 없이, 확인 버튼 누르면 다이얼로그 닫기
            .show()
    }

}