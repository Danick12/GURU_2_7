package com.android.diaryapp

import com.bumptech.glide.Glide
import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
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
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class MainActivity : AppCompatActivity() {

    // --- 데이터 및 상태 변수 ---
    private lateinit var db: FirebaseFirestore
    private val currentTodoList = mutableListOf<TodoItem>()
    private lateinit var adapter: TodoAdapter
    private lateinit var calendarView: MaterialCalendarView
    private var selectedDate: String = "" // "YYYY-MM-DD" 형식 저장

    // --- UI 컴포넌트 (일기) ---
    private lateinit var etDiaryTitle: EditText
    private lateinit var etDiaryContent: EditText
    private lateinit var btnSaveDiary: Button
    private lateinit var ivDiaryImage: ImageView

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
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("507154934176-7tmevjjg67u1u6lmroh3qnnrgf87oolv.apps.googleusercontent.com")
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        initViews()
        updateAuthUI(auth.currentUser)
    }

    private fun initViews() {
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val selectDateText = findViewById<TextView>(R.id.dateText)
        val layoutSchedule = findViewById<ConstraintLayout>(R.id.layoutSchedule)
        val layoutDiary = findViewById<NestedScrollView>(R.id.layoutDiary)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val emptyText = findViewById<TextView>(R.id.emptyText)
        val addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)

        calendarView = findViewById(R.id.calendarView)
        etDiaryTitle = findViewById(R.id.etDiaryTitle)
        etDiaryContent = findViewById(R.id.etDiaryContent)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        ivDiaryImage = findViewById(R.id.ivDiaryImage)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(currentTodoList) { clickedItem ->
            updateTodoInFirestore(clickedItem)
            updateCalendarDots()
        }
        recyclerView.adapter = adapter

        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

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

        btnLogin.setOnClickListener { signIn(); drawerLayout.closeDrawer(GravityCompat.START) }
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
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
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

        calendarView.setOnDateChangedListener { _, date, _ ->
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
            selectDateText.text = "${date.month}월 ${date.day}일"
            fetchTodosFromFirestore(recyclerView, emptyText)
            loadDiary(selectedDate)
        }

        addBtn.setOnClickListener {
            if (selectedDate.isNotEmpty()) showAddTodoDialog(recyclerView, emptyText)
            else Toast.makeText(this, "날짜를 먼저 선택하세요", Toast.LENGTH_SHORT).show()
        }

        btnSaveDiary.setOnClickListener { saveDiary() }
    }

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

    private fun fetchTodosFromFirestore(recyclerView: RecyclerView, emptyText: TextView) {
        val user = auth.currentUser ?: return
        db.collection("todos")
            .whereEqualTo("date", selectedDate)
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { result ->
                currentTodoList.clear()
                for (document in result) {
                    val todo = document.toObject(TodoItem::class.java)
                    todo.id = document.id
                    currentTodoList.add(todo)
                }
                refreshUI(recyclerView, emptyText)
            }
    }

    private fun loadDiary(date: String) {
        val user = auth.currentUser ?: return
        db.collection("diaries").document(date).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists() && document.getString("userId") == user.uid) {
                    etDiaryTitle.setText(document.getString("title"))
                    etDiaryContent.setText(document.getString("content"))
                    val imgUrl = document.getString("imageUrl")
                    ivDiaryImage.visibility = if (!imgUrl.isNullOrEmpty()) View.VISIBLE else View.GONE
                } else {
                    etDiaryTitle.setText("")
                    etDiaryContent.setText("")
                    ivDiaryImage.visibility = View.GONE
                }
            }
    }

    private fun saveDiary() {
        val user = auth.currentUser ?: return
        val title = etDiaryTitle.text.toString()
        val content = etDiaryContent.text.toString()

        if (selectedDate.isEmpty() || title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "날짜 선택 및 내용을 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val diaryData = hashMapOf(
            "userId" to user.uid,
            "title" to title,
            "content" to content,
            "timestamp" to com.google.firebase.Timestamp.now()
        )

        db.collection("diaries").document(selectedDate).set(diaryData)
            .addOnSuccessListener { Toast.makeText(this, "저장되었습니다!", Toast.LENGTH_SHORT).show() }
    }

    private fun updateTodoInFirestore(item: TodoItem) {
        if (item.id.isNotEmpty()) db.collection("todos").document(item.id).update("done", item.isDone)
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
    }

    private fun showAddTodoDialog(recyclerView: RecyclerView, emptyText: TextView) {
        val view = layoutInflater.inflate(R.layout.dialog_add_todo, null)
        val editTodo = view.findViewById<EditText>(R.id.editTodo)
        val editTime = view.findViewById<EditText>(R.id.editTime)
        val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val editCategory = view.findViewById<EditText>(R.id.editCategory)

        editTime.isFocusable = false
        editTime.setOnClickListener {
            val dialogView = layoutInflater.inflate(R.layout.dialog_time_picker, null)
            val hp = dialogView.findViewById<NumberPicker>(R.id.hourPicker).apply { minValue=0; maxValue=23 }
            val mp = dialogView.findViewById<NumberPicker>(R.id.minutePicker).apply { minValue=0; maxValue=59 }
            AlertDialog.Builder(this).setTitle("시간 선택").setView(dialogView)
                .setPositiveButton("확인") { _, _ -> editTime.setText(String.format("%02d:%02d", hp.value, mp.value)) }.show()
        }

        val categories = listOf("업무", "공부", "운동", "기타")
        categorySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                editCategory.visibility = if (categories[pos] == "기타") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        AlertDialog.Builder(this).setTitle("할 일 추가").setView(view)
            .setPositiveButton("추가") { _, _ ->
                val category = if (categorySpinner.selectedItem == "기타") editCategory.text.toString() else categorySpinner.selectedItem.toString()
                val color = when(category) { "업무"->0xFFE53935.toInt(); "공부"->0xFF43A047.toInt(); "운동"->0xFF1E88E5.toInt(); else->0xFF6200EE.toInt() }

                val item = TodoItem(
                    userId = auth.currentUser?.uid ?: "",
                    date = selectedDate,
                    title = editTodo.text.toString(),
                    time = editTime.text.toString(),
                    category = category,
                    categoryColor = color
                )
                saveTodoToFirestore(item, recyclerView, emptyText)
            }.show()
    }

    private fun saveTodoToFirestore(item: TodoItem, recyclerView: RecyclerView, emptyText: TextView) {
        db.collection("todos").add(item).addOnSuccessListener {
            fetchTodosFromFirestore(recyclerView, emptyText)
            updateCalendarDots()
        }
    }

    fun updateCalendarDots() {
        val user = auth.currentUser ?: return
        db.collection("todos").whereEqualTo("userId", user.uid).get().addOnSuccessListener { result ->
            calendarView.removeDecorators()
            val pendingItems = result.toObjects(TodoItem::class.java).filter { !it.isDone }
            pendingItems.groupBy { it.date }.forEach { (date, todos) ->
                try {
                    val p = date.split("-")
                    val day = CalendarDay.from(p[0].toInt(), p[1].toInt(), p[2].toInt())
                    calendarView.addDecorator(TodoDecorator(setOf(day), todos.map { it.categoryColor }.take(3)))
                } catch (e: Exception) { }
            }
        }
    }
}