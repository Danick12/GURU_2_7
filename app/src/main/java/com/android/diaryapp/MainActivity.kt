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
import com.google.firebase.storage.storage
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.format.TitleFormatter


class MainActivity : AppCompatActivity() {

    // --- 데이터 및 상태 변수 ---
    private lateinit var db: FirebaseFirestore
    private val currentTodoList = mutableListOf<TodoItem>()
    private lateinit var adapter: TodoAdapter
    private lateinit var calendarView: MaterialCalendarView
    private var selectedDate: String = "" // "YYYY-MM-DD" 형식 저장
    private lateinit var addBtn: FloatingActionButton

    // --- UI 컴포넌트 (일기) ---
    private lateinit var etDiaryTitle: EditText
    private lateinit var etDiaryContent: EditText
    private lateinit var btnSaveDiary: Button
    private lateinit var ivDiaryImage: ImageView
    private lateinit var btnWeather: Button
    private lateinit var layoutEditDeleteDiary: LinearLayout
    private lateinit var btnBackToCalendar: Button

    // 1. 이미지 로드 함수 정의
    private var cachedBitmap: Bitmap? = null
    private var cachedDate: String = ""
    private var cachedSticker: Bitmap? = null

    private lateinit var btnDeleteDiary: Button
    private var selectedWeather: String = "" // 날씨 저장용 변수
    private lateinit var tvAiComment: TextView // AI 코멘트 용

    // --- UI 컴포넌트 (로그인/사이드바) ---
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var btnLogin: Button
    private lateinit var btnLogout: Button

    // --- 구글 로그인 결과 처리 런처 ---
    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)!!
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                Log.e("GoogleLogin", "로그인 실패: ${e.message}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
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

        // 오늘 날짜를 기본값으로 설정 (예: 2026-01-24)
        val today = CalendarDay.today()
        selectedDate = String.format("%04d-%02d-%02d", today.year, today.month, today.day)

        // UI 텍스트도 오늘 날짜로 초기화
        findViewById<TextView>(R.id.dateText).text = "${today.month}월 ${today.day}일"

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = ""          // 핵심
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        val logo = findViewById<ImageView>(R.id.toolbar_logo)
        val params = logo.layoutParams
        params.width = 150.dpToPx()   // dp → px 변환 필요
        params.height = 105.dpToPx()
        logo.layoutParams = params

        // 앱 실행시키고, 저장된 그림이 있다면 불러오기
        loadStickerForDate(selectedDate)

        initViews()
        updateAuthUI(auth.currentUser)
    }

    private fun initViews() {
        addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val selectDateText = findViewById<TextView>(R.id.dateText)
        val layoutSchedule = findViewById<ConstraintLayout>(R.id.layoutSchedule)
        val layoutDiary = findViewById<NestedScrollView>(R.id.layoutDiary)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val emptyText = findViewById<TextView>(R.id.emptyText)

        calendarView = findViewById(R.id.calendarView)
        calendarView.setTopbarVisible(false)

        val calendarTitleView = findViewById<TextView>(R.id.calendarTitleView)

        calendarView.setOnMonthChangedListener { _, date ->
            calendarTitleView.text = "${date.year}년 ${date.month}월"
        }

        calendarTitleView.setOnClickListener {
            Log.d("TITLE_CLICK", "타이틀 클릭됨")
            showYearMonthGridPicker()
        }

        // 상단 타이틀 포맷 변경
        calendarView.setTitleFormatter(TitleFormatter { day ->
            "${day.year}년 ${day.month}월"
        })

        etDiaryTitle = findViewById(R.id.etDiaryTitle)
        etDiaryContent = findViewById(R.id.etDiaryContent)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        ivDiaryImage = findViewById(R.id.ivDiaryImage)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(
            currentTodoList,
            { clickedItem ->
                updateTodoInFirestore(clickedItem)
                updateCalendarDots()
            },
            { itemToDelete ->
                deleteTodoFromFirestore(itemToDelete, recyclerView, emptyText)
            },
            { itemToEdit ->
                // 4번째 인자: 그냥 클릭했을 때 수정 다이얼로그를 띄웁니다.
                showAddTodoDialog(recyclerView, emptyText, isEdit = true, todoItem = itemToEdit)
            }
        )
        recyclerView.adapter = adapter

        val loginPlaceholder = findViewById<View>(R.id.loginPlaceholder)
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        loginPlaceholder.apply {
            isClickable = true
            isFocusable = true
        }

        setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close)
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toolbar.navigationIcon?.setTint(android.graphics.Color.WHITE)

        val headerView = navView.getHeaderView(0)
        tvName = headerView.findViewById(R.id.tvUserName)
        tvEmail = headerView.findViewById(R.id.tvUserEmail)
        btnLogin = headerView.findViewById(R.id.btnGoogleLogin)
        btnLogout = headerView.findViewById(R.id.btnLogout)

        // 바로 로그인 되지 않고, 개인정보수집 동의 받기
        btnLogin.setOnClickListener {
            showPrivacyConsentDialog()
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        btnLogout.setOnClickListener {
            auth.signOut()
            googleSignInClient.signOut().addOnCompleteListener {
                updateAuthUI(null)
                drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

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

        tabLayout.addTab(tabLayout.newTab().setText("일정"))
        tabLayout.addTab(tabLayout.newTab().setText("일기"))
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) {
                    calendarView.visibility = View.VISIBLE
                    selectDateText.visibility = View.VISIBLE
                    layoutSchedule.visibility = View.VISIBLE
                    layoutDiary.visibility = View.GONE
                } else {
                    calendarView.visibility = View.GONE
                    selectDateText.visibility = View.GONE
                    layoutSchedule.visibility = View.GONE
                    layoutDiary.visibility = View.VISIBLE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // 일기를 작성한 모든 날짜에 스티커가 보임
        calendarView.setOnDateChangedListener { _, date, _ ->
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
            selectDateText.text = "${date.month}월 ${date.day}일"
            fetchTodosFromFirestore(recyclerView, emptyText) // 기존 할일 목록
            loadStickerForDate(selectedDate) // 생성된 AI 이미지
            loadDiary(selectedDate) // 기존 일기 텍스트
        }

        // 날짜를 클릭하면 1~2초 뒤에 스티커 보임!
//        calendarView.setOnDateChangedListener { _, date, _ ->
//            // 1. 날짜 형식 맞추기
//            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
//            findViewById<TextView>(R.id.dateText).text = "${date.month}월 ${date.day}일"
//
//            // 2. [중요] 이전 데코레이터들을 싹 지워야 새로 클릭한 날짜에만 그림이 뜹니다.
//            calendarView.removeDecorators()
//
//            // 3. 할 일 점(Dots)은 계속 보여야 하니 다시 호출
//            updateCalendarDots()
//
//            // 4. 클릭한 날짜의 이미지를 가져와서 '선택 전용' 데코레이터 부착
//            val storage = com.google.firebase.Firebase.storage
//            val stickerRef = storage.reference.child("stickers/${auth.currentUser?.uid}/$selectedDate.png")
//
//            stickerRef.getBytes(1024 * 1024).addOnSuccessListener { bytes ->
//                val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
//                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 128, 128, true)
//
//                // 클릭한 날짜(date)에만 이 스티커 데코레이터를 적용
//                calendarView.addDecorator(StickerDecorator(date, scaledBitmap))
//
//                // 5. 달력 강제 새로고침 (그림이 즉시 나타나게 함)
//                calendarView.invalidateDecorators()
//            }.addOnFailureListener {
//                // 그림이 없는 날은 기본 선택 원(회색 등)이 나옵니다.
//            }
//
//            loadDiary(selectedDate)
//            fetchTodosFromFirestore(recyclerView, emptyText)
//        }

        // 2. + 버튼 클릭 리스너를 명확하게 설정합니다.
        addBtn.setOnClickListener {
            Log.d("CheckBtn", "버튼 클릭됨!")
            showAddTodoDialog(recyclerView, emptyText)
        }

        btnSaveDiary.setOnClickListener { saveDiary() }

        // 뷰 연결
        btnWeather = findViewById(R.id.btnWeather)
        layoutEditDeleteDiary = findViewById(R.id.layoutEditDeleteDiary)
        btnBackToCalendar = findViewById(R.id.btnBackToCalendar)
        btnDeleteDiary = findViewById(R.id.btnDeleteDiary)
        tvAiComment = findViewById(R.id.tvAiComment)

        // 날씨 이모지 선택
        btnWeather.setOnClickListener {
            val emojis = arrayOf("☀️ 맑음", "☁️ 흐림", "🌧️ 비", "❄️ 눈")
            AlertDialog.Builder(this)
                .setTitle("오늘의 날씨 선택")
                .setItems(emojis) { _, which ->
                    selectedWeather = emojis[which].split(" ")[0] // 이모지만 추출
                    btnWeather.text = "$selectedWeather"
                }
                .show()
        }

        // 캘린더로 돌아가기 버튼 클릭
        btnBackToCalendar.setOnClickListener {
            // 일기 화면 숨기고 캘린더 화면 보이기
            layoutDiary.visibility = View.GONE
            layoutSchedule.visibility = View.VISIBLE
            // 탭을 '일정'으로 변경
            tabLayout.getTabAt(0)?.select()
        }

        // 삭제 버튼 클릭
        btnDeleteDiary.setOnClickListener { deleteDiary() }
    }

    fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    // --- [중요] 병합 및 수정된 단 하나의 updateAuthUI 함수 ---
    private fun updateAuthUI(user: com.google.firebase.auth.FirebaseUser?) {
        val mainLayout = findViewById<View>(R.id.mainContentLayout)
        val loginPlaceholder = findViewById<View>(R.id.loginPlaceholder)

        val navView = findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val ivUserProfile = headerView.findViewById<ImageView>(R.id.ivUserProfile)

        if (user != null) {
            tvName.text = user.displayName
            tvEmail.text = user.email
            btnLogin.visibility = View.GONE
            btnLogout.visibility = View.VISIBLE

            mainLayout.visibility = View.VISIBLE
            loginPlaceholder.visibility = View.GONE

            // [수정 포인트] 타입을 명시하여 Cannot infer type 에러 해결
            user.photoUrl?.let { uri: android.net.Uri ->
                Glide.with(this@MainActivity)
                    .load(uri)
                    .circleCrop()
                    .into(ivUserProfile)
            }

            // [추가] 앱 시작 시 혹은 로그인 성공 시 오늘 날짜의 데이터를 불러옴
            val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
            val emptyText = findViewById<TextView>(R.id.emptyText)
            fetchTodosFromFirestore(recyclerView, emptyText)
            loadDiary(selectedDate)

            updateCalendarDots()
        } else {
            tvName.text = "로그인 해주세요"
            tvEmail.text = ""
            btnLogin.visibility = View.VISIBLE
            btnLogout.visibility = View.GONE

            mainLayout.visibility = View.GONE
            loginPlaceholder.visibility = View.VISIBLE

            ivUserProfile.setImageResource(R.mipmap.ic_launcher_round)

            currentTodoList.clear()
            adapter.notifyDataSetChanged()
        }

        Log.d("StickerCheck", "로그인 확인됨, 스티커 로드 시작")
        updateCalendarStickers() // 함수 호출!
    }

    // 동의 다이얼로그 함수
    private fun showPrivacyConsentDialog() {
        val inflater = layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_consent, null)
        val cbConsent = dialogView.findViewById<CheckBox>(R.id.cbConsent)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("동의 및 로그인", null) // 나중에 아래에서 재설정
            .setNegativeButton("취소", null)
            .create()

        dialog.setOnShowListener {
            val posButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            posButton.isEnabled = false // 처음엔 버튼 비활성화

            // 체크박스 상태에 따라 버튼 활성화/비활성화
            cbConsent.setOnCheckedChangeListener { _, isChecked ->
                posButton.isEnabled = isChecked
            }

            posButton.setOnClickListener {
                signIn() // 이제 여기서 로그인 실행!
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun signIn() {
        googleSignInLauncher.launch(googleSignInClient.signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                updateAuthUI(auth.currentUser)
                Toast.makeText(this, "${auth.currentUser?.displayName}님 환영합니다!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 투두 리스트 불러오기
    private fun fetchTodosFromFirestore(recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        // 경로 수정: users -> uid -> user_todos -> {날짜} -> items
        db.collection("users").document(user.uid)
            .collection("user_todos").document(selectedDate)
            .collection("items")
            .get()
            .addOnSuccessListener { result ->
                currentTodoList.clear()
                for (document in result) {
                    val todo = document.toObject(TodoItem::class.java).apply {
                        id = document.id
                    }
                    currentTodoList.add(todo)
                }
                refreshUI(recyclerView, emptyText)
            }
            .addOnFailureListener { e ->
                Log.e("FetchError", "데이터 로드 실패: ${e.message}")
            }
    }

    // 작성한 투두리스트 저장하기
    private fun saveTodoToFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return

        // 경로 수정: users -> uid -> user_todos -> {item.date} -> items
        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items")
            .add(item)
            .addOnSuccessListener {
                fetchTodosFromFirestore(recyclerView, emptyText)
                updateCalendarDots()
                Toast.makeText(this, "할 일이 추가되었습니다.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e("SaveTodo", "저장 실패", e)
            }
    }

    // 투두리스트의 체크박스
    private fun updateTodoInFirestore(item: TodoItem) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return

        // 경로 수정: users -> uid -> user_todos -> {item.date} -> items -> {문서ID}
        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items").document(item.id)
            .update("done", item.done)
    }

    // 투두리스트 삭제
    private fun deleteTodoFromFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle("할 일 삭제")
            .setMessage("'${item.title}'을(를) 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                // 경로: users -> {uid} -> user_todos -> {날짜} -> items -> {문서ID}
                db.collection("users").document(user.uid)
                    .collection("user_todos").document(item.date)
                    .collection("items").document(item.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "삭제되었습니다.", Toast.LENGTH_SHORT).show()
                        fetchTodosFromFirestore(recyclerView, emptyText) // 리스트 새로고침
                        updateCalendarDots() // 캘린더 점 새로고침
                    }
                    .addOnFailureListener { e ->
                        Log.e("DeleteTodo", "삭제 실패: ${e.message}")
                    }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    // 투두 리스트 캘린더 점 찍기
    fun updateCalendarDots() {
        val user = auth.currentUser ?: return
        Log.d("DOT_CHECK", "CollectionGroup 조회 시작 - UID: ${user.uid}")

        // 모든 경로를 뒤져서 내 userId가 들어있는 할 일들을 가져옵니다.
        db.collectionGroup("items")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { querySnapshot ->
                // 달력의 모든 장식을 일단 제거
                calendarView.removeDecorators()
                Log.d("DOT_CHECK", "찾은 총 아이템 개수: ${querySnapshot.size()}")

                // 투두 리스트 점 찍기
                // 날짜별로 그룹화 (2026-01-26 -> [아이템들], 2026-01-28 -> [아이템들])
                val groupedByDate = querySnapshot.toObjects(TodoItem::class.java)
                    .filter { !it.done } // 완료 안 된 것만
                    .groupBy { it.date }

                for ((dateStr, items) in groupedByDate) {
                    try {
                        val dateParts = dateStr.split("-")
                        val calendarDay = CalendarDay.from(
                            dateParts[0].toInt(),
                            dateParts[1].toInt(),
                            dateParts[2].toInt()
                        )

                        val colors = items.map { it.categoryColor }.distinct()
                        calendarView.addDecorator(TodoDecorator(setOf(calendarDay), colors))
                        Log.d("DOT_CHECK", "$dateStr 점 찍기 완료")
                    } catch (e: Exception) {
                        Log.e("DOT_CHECK", "날짜 처리 오류: ${e.message}")
                    }
                }
                updateCalendarStickers() // 지워진 스티커 다시 그리기
                calendarView.invalidate() // 달력 새로고침
            }
            .addOnFailureListener { e ->
                Log.e("DOT_CHECK", "조회 실패: ${e.message}")
            }
    }

    private fun loadDiary(date: String, retryCount: Int = 0) {
        val user = auth.currentUser ?: return

        // 함수 시작 시 이전 데이터를 먼저 초기화
        ivDiaryImage.visibility = View.GONE
        ivDiaryImage.setImageDrawable(null) // 이전 그림 지우기
        tvAiComment.visibility = View.GONE
        tvAiComment.text = "" // 이전 코멘트 지우기
        etDiaryTitle.setText("")
        etDiaryContent.setText("")

        db.collection("users").document(user.uid)
            .collection("user_diaries").document(date)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // 일기가 있을 때: 삭제 모드
                    etDiaryTitle.setText(document.getString("title"))
                    etDiaryContent.setText(document.getString("content"))
                    // 읽기 전용 설정 ( 수정 방지 )
                    etDiaryTitle.isFocusable = false
                    etDiaryContent.isFocusable = false

                    selectedWeather = document.getString("weather") ?: ""
                    btnWeather.text = if (selectedWeather.isEmpty()) "날씨 정보" else "$selectedWeather"

                    btnWeather.isClickable = false   // 클릭 방지
                    btnWeather.isFocusable = false    // 포커스 방지 (선택 방지)

                    //btnWeather.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#141432"))

                    // AI 코멘트 불러오기
                    val aiComment = document.getString("gptComment")
                    if (!aiComment.isNullOrEmpty()) {
                        tvAiComment.visibility = View.VISIBLE
                        tvAiComment.text = "⭐ Canvas Day의 편지:\n$aiComment"
                    } else {
                        etDiaryTitle.setText("")
                        etDiaryContent.setText("")

                        // 1. 텍스트 입력창 활성화
                        etDiaryTitle.isFocusableInTouchMode = true
                        etDiaryContent.isFocusableInTouchMode = true

                        // 2. 날씨 버튼 다시 활성화
                        selectedWeather = ""
                        btnWeather.text = "날씨"
                        btnWeather.isClickable = true    // 다시 클릭 가능하게!
                        btnWeather.isFocusable = true     // 포커스 가능하게!

                        // 코멘트가 아직 없는데 재시도 횟수가 남았다면 (최대 6번 시도)
                        if (retryCount < 6) {
                            tvAiComment.visibility = View.VISIBLE
                            tvAiComment.text = "⭐ Canvas Day가 일기를 읽고 생각에 빠졌어요..."

                            // 5초 뒤에 다시 불러오기 (retryCount 증가)
                            tvAiComment.postDelayed({
                                loadDiary(date, retryCount + 1)
                            }, 5000)
                        } else {
                            // 30초가 지났는데도 없으면 숨김
                            tvAiComment.visibility = View.GONE
                        }
                    }

                    btnSaveDiary.visibility = View.GONE
                    layoutEditDeleteDiary.visibility = View.VISIBLE
                } else {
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
                    layoutEditDeleteDiary.visibility = View.GONE
                }
            }
    }

    private fun saveDiary(isUpdate: Boolean = false) {
        val user = auth.currentUser ?: return
        val title = etDiaryTitle.text.toString()
        val content = etDiaryContent.text.toString()

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "제목과 내용을 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val diaryData = hashMapOf(
            "userId" to user.uid,
            "title" to title,
            "content" to content,
            "weather" to selectedWeather, // 날씨 추가
            "timestamp" to com.google.firebase.Timestamp.now()
        )

        db.collection("users").document(user.uid)
            .collection("user_diaries").document(selectedDate)
            .set(diaryData)
            .addOnSuccessListener {
                Toast.makeText(this, "일기가 안전하게 기록되었습니다! ✨", Toast.LENGTH_SHORT).show()
                loadDiary(selectedDate) // 버튼 상태 갱신
                loadStickerForDate(selectedDate) // 생성된 AI 이미지 불러오기
            }
    }

    private fun deleteDiary() {
        val user = auth.currentUser ?: return

        AlertDialog.Builder(this)
            .setTitle("일기 삭제")
            .setMessage("오늘의 소중한 기록을 정말 지우실 건가요?\n삭제하면 다시 불러올 수 없어요.")
            .setPositiveButton("삭제할게요") { _, _ ->
                db.collection("users").document(user.uid)
                    .collection("user_diaries").document(selectedDate)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "기록이 삭제되었습니다.\n새로운 추억을 채워보세요!", Toast.LENGTH_SHORT).show()
                        loadDiary(selectedDate) // 초기화 상태로 복구
                        btnBackToCalendar.performClick() // 삭제 후 자동으로 캘린더 화면으로 이동
                    }
                    .addOnFailureListener { e ->
                        Log.e("DeleteDiary", "삭제 실패: ${e.message}")
                        Toast.makeText(this, "삭제 중에 문제가 생겼어요. 다시 시도해 주세요.", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("그대로 둘래요", null)
            .show()
    }

    private fun updateCalendarStickers() {
        val user = auth.currentUser ?: return
        val storage = Firebase.storage

        // Firestore에서 일기가 있는 날짜들을 먼저 가져옵니다.
        db.collection("users").document(user.uid)
            .collection("user_diaries")
            .get()
            .addOnSuccessListener { documents ->
                for (doc in documents) {
                    val dateStr = doc.id // "2026-01-23" 형태

                    // 2. 스토리지에서 이미지 존재 여부 확인 및 가져오기
                    val stickerRef = storage.reference.child("stickers/${user.uid}/$dateStr.png")
                    stickerRef.getBytes(1024 * 1024).addOnSuccessListener { bytes ->
                        val originalBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                        // 3. 비트맵 크기 조절 (달력 칸에 맞게)
                        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 120, true)

                        // 4. 날짜 변환 및 데코레이터 추가
                        val dateParts = dateStr.split("-")
                        val calendarDay = CalendarDay.from(
                            dateParts[0].toInt(),
                            dateParts[1].toInt(),
                            dateParts[2].toInt()
                        )

                        calendarView.addDecorator(StickerDecorator(calendarDay, scaledBitmap))

                        // 5. [중요] 데코레이터 추가 후 달력 새로고침
                        calendarView.invalidateDecorators()
                    }.addOnFailureListener {
                        // 파일이 없는 날짜는 그냥 로그만 남기고 조용히 넘어가기
                        Log.d("StickerCheck", "해당 날짜($dateStr)는 아직 그림이 생성되지 않았습니다.")
                    }
                }
            }
    }

    private fun loadStickerForDate(selectedDate: String, retryCount: Int = 0) {
        val ivDiaryImage = findViewById<ImageView>(R.id.ivDiaryImage)

        // 만약 현재 메모리에 같은 날짜의 이미지가 있다면 즉시 표시!
        // 인터넷 연결(stickerRef) 전에 메모리부터 확인
        if (cachedDate == selectedDate && cachedBitmap != null) {
            ivDiaryImage.visibility = View.VISIBLE
            ivDiaryImage.setImageBitmap(cachedBitmap)
            Log.d("FirebaseStorage", "인터넷 안 거치고 메모리에서 즉시 표시!")
            return // 인터넷 요청을 아예 안 하므로 '로딩 구간'이 사라집니다.
        }

        val userUid = Firebase.auth.currentUser?.uid ?: return
        val storage = Firebase.storage
        val stickerRef = storage.reference.child("stickers/$userUid/$selectedDate.png")

        stickerRef.downloadUrl.addOnSuccessListener { uri ->
            ivDiaryImage.visibility = View.VISIBLE
            Glide.with(this)
                .asBitmap() // 캐싱을 위해 비트맵으로 로드
                .load(uri)
                .placeholder(R.drawable.main_logo)
                // 3. [수정] 캐시 기능을 켭니다 (true -> false)
                .skipMemoryCache(false)
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                .into(object : com.bumptech.glide.request.target.CustomTarget<Bitmap>() {
                    // 이미지가 성공적으로 로드되었을 때
                    override fun onResourceReady(resource: Bitmap, transition: com.bumptech.glide.request.transition.Transition<in Bitmap>?) {
                        cachedBitmap = resource
                        cachedDate = selectedDate
                        ivDiaryImage.setImageBitmap(resource)
                        Log.d("FirebaseStorage", "캐시 저장 및 표시 완료")

                        // 달력 스티커도 다시 그리기
                        updateCalendarStickers()
                    }

                    override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {
                        // 이미지가 취소되거나 뷰가 재사용될 때 처리
                        ivDiaryImage.setImageDrawable(placeholder)
                    }
                })
        }.addOnFailureListener { e ->
            if (retryCount < 5) {
                ivDiaryImage.postDelayed({ loadStickerForDate(selectedDate, retryCount + 1) }, 10000)
            } else {
                ivDiaryImage.visibility = View.GONE
                cachedBitmap = null // 실패하면 캐시 비우기
            }
        }
    }

    private fun refreshUI(recyclerView: RecyclerView, emptyText: TextView) {
        if (currentTodoList.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
        }

        // 만약 selectedDate에 해당하는 이미지가 있다면 다시 그려주기
        loadStickerForDate(selectedDate)
    }

    private fun showAddTodoDialog(
        recyclerView: RecyclerView,
        emptyText: TextView,
        isEdit: Boolean = false,    // 추가: 수정 모드 여부
        todoItem: TodoItem? = null  // 추가: 수정할 데이터
    ) {
        Log.d("CheckBtn", "다이얼로그 함수 진입 (수정모드: $isEdit)")

        try {
            val view = layoutInflater.inflate(R.layout.dialog_add_todo, null)
            val editTodo = view.findViewById<EditText>(R.id.editTodo)
            val editTime = view.findViewById<EditText>(R.id.editTime)
            val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
            val editCategory = view.findViewById<EditText>(R.id.editCategory)
            val editMemo = view.findViewById<EditText>(R.id.editMemo) // 메모창 연결

            // 카테고리 설정
            val categories = listOf("업무", "공부", "운동", "기타")
            val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            categorySpinner.adapter = spinnerAdapter

            // --- [수정 모드] 기존 데이터 미리 채우기 ---
            if (isEdit && todoItem != null) {
                editTodo.setText(todoItem.title)
                editTime.setText(todoItem.time)
                editMemo.setText(todoItem.memo) // 기존에 저장된 메모 불러오기

                val categoryPos = categories.indexOf(todoItem.category)
                if (categoryPos >= 0) {
                    categorySpinner.setSelection(categoryPos)
                } else {
                    categorySpinner.setSelection(3) // '기타' 선택
                    editCategory.visibility = View.VISIBLE
                    editCategory.setText(todoItem.category)
                }
            }

            // 시간 피커 클릭 리스너 (기존과 동일)
            editTime.isFocusable = false
            editTime.setOnClickListener {
                val dialogView = layoutInflater.inflate(R.layout.dialog_time_picker, null)

                val hp = dialogView.findViewById<NumberPicker>(R.id.hourPicker).apply {
                    minValue = 0
                    maxValue = 23
                    setFormatter { String.format("%02d", it) }   // ✅ 추가
                }

                val mp = dialogView.findViewById<NumberPicker>(R.id.minutePicker).apply {
                    minValue = 0
                    maxValue = 59
                    setFormatter { String.format("%02d", it) }   // ✅ 추가
                }

                // 수정 모드라면 기존 시간으로 피커 초기화
                if (!editTime.text.isNullOrEmpty()) {
                    val split = editTime.text.toString().split(":")
                    hp.value = split[0].toInt()
                    mp.value = split[1].toInt()
                }

                AlertDialog.Builder(this)
                    .setTitle("시간 선택")
                    .setView(dialogView)
                    .setPositiveButton("확인") { _, _ ->
                        editTime.setText(String.format("%02d:%02d", hp.value, mp.value))
                    }
                    .show()
            }


            categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    editCategory.visibility = if (categories[pos] == "기타") View.VISIBLE else View.GONE
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }

            // --- 다이얼로그 생성 ---
            AlertDialog.Builder(this)
                .setTitle(if (isEdit) "할 일 수정" else "할 일 추가")
                .setView(view)
                .setPositiveButton(if (isEdit) "수정" else "추가") { _, _ ->
                    val category = if (categorySpinner.selectedItem == "기타") editCategory.text.toString() else categorySpinner.selectedItem.toString()
                    val color = when(category) { "업무"->0xFFE53935.toInt(); "공부"->0xFF43A047.toInt(); "운동"->0xFF1E88E5.toInt(); else->0xFF6200EE.toInt() }
                    val memoText = editMemo.text.toString() // 입력한 메모 읽기

                    if (isEdit && todoItem != null) {
                        // 1. 수정 모드: 기존 ID 유지하며 업데이트
                        val updatedItem = todoItem.copy(
                            title = editTodo.text.toString(),
                            time = editTime.text.toString(),
                            memo = memoText, // 메모 업데이트
                            category = category,
                            categoryColor = color
                        )
                        updateTodoFullInFirestore(updatedItem, recyclerView, emptyText)
                    } else {
                        // 2. 추가 모드: 새 아이템 저장
                        val newItem = TodoItem(
                            userId = auth.currentUser?.uid ?: "",
                            date = selectedDate,
                            title = editTodo.text.toString(),
                            time = editTime.text.toString(),
                            memo = memoText, // 메모 저장
                            category = category,
                            categoryColor = color
                        )
                        saveTodoToFirestore(newItem, recyclerView, emptyText)
                    }
                }
                .setNegativeButton("취소", null)
                .show()

        } catch (e: Exception) {
            Log.e("CheckBtn", "에러 발생: ${e.message}")
        }
    }

    private fun updateTodoFullInFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        if (item.id.isEmpty()) return

        db.collection("users").document(user.uid)
            .collection("user_todos").document(item.date)
            .collection("items").document(item.id)
            .set(item) // 기존 문서를 새로운 item 객체로 덮어씌웁니다.
            .addOnSuccessListener {
                fetchTodosFromFirestore(recyclerView, emptyText)
                updateCalendarDots()
                Toast.makeText(this, "수정되었습니다.", Toast.LENGTH_SHORT).show()
            }
    }
    private fun showYearMonthGridPicker() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_year_month_grid, null)

        val yearPicker = dialogView.findViewById<NumberPicker>(R.id.yearPicker)
        val monthGrid = dialogView.findViewById<GridLayout>(R.id.monthGrid)

        val current = calendarView.currentDate

        // 연도 설정
        yearPicker.minValue = 2000
        yearPicker.maxValue = 2100
        yearPicker.value = current.year

        monthGrid.removeAllViews()

        var selectedMonthView: TextView? = null   // ⭐ 선택 상태 추적

        // 월 버튼 생성
        for (m in 1..12) {
            val btn = TextView(this).apply {
                text = "${m}월"
                textSize = 15f
                gravity = android.view.Gravity.CENTER
                setPadding(24, 24, 24, 24)

                // 기본 스타일
                setBackgroundResource(R.drawable.month_btn_bg)
                setTextColor(resources.getColor(android.R.color.black))

                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(12, 12, 12, 12)
                }

                // 현재 월 초기 선택
                if (m == current.month) {
                    setBackgroundResource(R.drawable.month_btn_selected_bg)
                    setTextColor(resources.getColor(android.R.color.white))
                    selectedMonthView = this
                }

                setOnClickListener {
                    // 🔥 이전 선택 해제
                    selectedMonthView?.apply {
                        setBackgroundResource(R.drawable.month_btn_bg)
                        setTextColor(resources.getColor(android.R.color.black))
                    }

                    // 🔥 현재 선택 강조
                    setBackgroundResource(R.drawable.month_btn_selected_bg)
                    setTextColor(resources.getColor(android.R.color.white))
                    selectedMonthView = this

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
            .setNegativeButton("확인", null)
            .show()
    }


}