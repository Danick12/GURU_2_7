package com.android.diaryapp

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
import com.google.firebase.Timestamp
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.android.material.tabs.TabLayout
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class MainActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    // ⭐ 사이드바 UI 요소 전역 변수
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var btnLogin: Button
    private lateinit var btnLogout: Button

    private val currentTodoList = mutableListOf<TodoItem>()
    private lateinit var adapter: TodoAdapter
    private lateinit var calendarView: MaterialCalendarView
    private var selectedDate: String = ""

    private lateinit var etDiaryTitle: EditText
    private lateinit var etDiaryContent: EditText
    private lateinit var btnSaveDiary: Button
    private lateinit var ivDiaryImage: ImageView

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

        // 구글 로그인 설정
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("507154934176-7tmevjjg67u1u6lmroh3qnnrgf87oolv.apps.googleusercontent.com") // 본인의 클라이언트 ID로 교체 확인
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // 사이드바 및 툴바 설정
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close)
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toolbar.navigationIcon?.setTint(android.graphics.Color.WHITE)

        // ⭐ 사이드바 헤더 뷰 연결
        val headerView = navView.getHeaderView(0)
        tvName = headerView.findViewById(R.id.tvUserName)
        tvEmail = headerView.findViewById(R.id.tvUserEmail)
        btnLogin = headerView.findViewById(R.id.btnGoogleLogin)
        btnLogout = headerView.findViewById(R.id.btnLogout)

        // ⭐ 초기 로그인 상태 확인 및 UI 업데이트
        updateUI(auth.currentUser)

        // 로그인 버튼
        btnLogin.setOnClickListener {
            signIn()
            drawerLayout.closeDrawer(GravityCompat.START)
        }

        // 로그아웃 버튼
        btnLogout.setOnClickListener {
            auth.signOut()
            googleSignInClient.signOut().addOnCompleteListener {
                updateUI(null)
                Toast.makeText(this, "로그아웃 되었습니다.", Toast.LENGTH_SHORT).show()
                drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

        // ⭐ 사이드바 메뉴(앱 설명) 클릭 리스너 추가
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_description -> { // activity_main_drawer.xml에 설정한 ID
                    AlertDialog.Builder(this)
                        .setTitle("Canvas Day 설명")
                        .setMessage("🎨 Canvas Day는 당신의 하루를 기록하는 특별한 공간입니다.\n\n" +
                                "✅ 캘린더를 통해 일정을 관리하세요.\n" +
                                "✅ 그날의 소중한 감정을 일기로 남길 수 있습니다.\n" +
                                "✅ 구글 로그인을 통해 안전하게 데이터를 보관하세요.")
                        .setPositiveButton("확인", null)
                        .show()
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        // 탭 및 뷰 연결
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val dateText = findViewById<TextView>(R.id.dateText)
        val layoutSchedule = findViewById<ConstraintLayout>(R.id.layoutSchedule)
        val layoutDiary = findViewById<NestedScrollView>(R.id.layoutDiary)
        val emptyText = findViewById<TextView>(R.id.emptyText)

        etDiaryTitle = findViewById(R.id.etDiaryTitle)
        etDiaryContent = findViewById(R.id.etDiaryContent)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        ivDiaryImage = findViewById(R.id.ivDiaryImage)
        calendarView = findViewById(R.id.calendarView)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)

        tabLayout.addTab(tabLayout.newTab().setText("일정"))
        tabLayout.addTab(tabLayout.newTab().setText("일기"))
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) {
                    calendarView.visibility = View.VISIBLE
                    dateText.visibility = View.VISIBLE
                    layoutSchedule.visibility = View.VISIBLE
                    layoutDiary.visibility = View.GONE
                } else {
                    calendarView.visibility = View.GONE
                    dateText.visibility = View.GONE
                    layoutSchedule.visibility = View.GONE
                    layoutDiary.visibility = View.VISIBLE
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(currentTodoList) { clickedItem ->
            updateTodoInFirestore(clickedItem)
            updateCalendarDots()
        }
        recyclerView.adapter = adapter

        calendarView.setOnDateChangedListener { _, date, _ ->
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month + 1, date.day)
            dateText.text = "${date.month + 1}월 ${date.day}일"
            fetchTodosFromFirestore(recyclerView, emptyText)
            loadDiary(selectedDate)
        }

        addBtn.setOnClickListener {
            if (selectedDate.isNotEmpty()) showAddTodoDialog(recyclerView, emptyText)
            else Toast.makeText(this, "날짜를 먼저 선택하세요", Toast.LENGTH_SHORT).show()
        }

        btnSaveDiary.setOnClickListener { saveDiary() }
        updateCalendarDots()
    }

    // ⭐ UI 상태 변경 함수
    private fun updateUI(user: com.google.firebase.auth.FirebaseUser?) {
        if (user != null) {
            tvName.text = user.displayName
            tvEmail.text = user.email
            btnLogin.visibility = View.GONE
            btnLogout.visibility = View.VISIBLE
        } else {
            tvName.text = "로그인 해주세요"
            tvEmail.text = ""
            btnLogin.visibility = View.VISIBLE
            btnLogout.visibility = View.GONE
        }
    }

    private fun signIn() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                updateUI(auth.currentUser) // 로그인 성공 시 즉시 UI 업데이트
                Toast.makeText(this, "${auth.currentUser?.displayName}님 환영합니다!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "인증 실패", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveDiary() {
        val title = etDiaryTitle.text.toString()
        val content = etDiaryContent.text.toString()
        if (selectedDate.isEmpty() || title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "내용을 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val diaryData = hashMapOf(
            "userId" to (auth.currentUser?.uid ?: "guest_user"),
            "title" to title,
            "content" to content,
            "timestamp" to Timestamp.now()
        )
        db.collection("diaries").document(selectedDate).set(diaryData)
            .addOnSuccessListener { Toast.makeText(this, "저장 완료!", Toast.LENGTH_SHORT).show() }
    }

    private fun loadDiary(date: String) {
        db.collection("diaries").document(date).get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                etDiaryTitle.setText(doc.getString("title"))
                etDiaryContent.setText(doc.getString("content"))
                ivDiaryImage.visibility = if (!doc.getString("imageUrl").isNullOrEmpty()) View.VISIBLE else View.GONE
            } else {
                etDiaryTitle.setText(""); etDiaryContent.setText("")
                ivDiaryImage.visibility = View.GONE
            }
        }
    }

    private fun fetchTodosFromFirestore(recyclerView: RecyclerView, emptyText: TextView) {
        db.collection("todos").whereEqualTo("date", selectedDate).get().addOnSuccessListener { result ->
            currentTodoList.clear()
            for (document in result) {
                val todo = document.toObject(TodoItem::class.java).apply { id = document.id }
                currentTodoList.add(todo)
            }
            refreshUI(recyclerView, emptyText)
        }
    }

    private fun updateTodoInFirestore(item: TodoItem) {
        if (item.id.isNotEmpty()) db.collection("todos").document(item.id).update("done", item.isDone)
    }

    private fun refreshUI(recyclerView: RecyclerView, emptyText: TextView) {
        if (currentTodoList.isEmpty()) {
            emptyText.visibility = View.VISIBLE; recyclerView.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE; recyclerView.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
        }
    }

    private fun showAddTodoDialog(recyclerView: RecyclerView, emptyText: TextView) {
        // [기존 다이얼로그 로직]
    }

    fun updateCalendarDots() {
        if (!::db.isInitialized) return
        db.collection("todos").get().addOnSuccessListener { result ->
            calendarView.removeDecorators()
            val grouped = result.toObjects(TodoItem::class.java).filter { !it.isDone }.groupBy { it.date }
            grouped.forEach { (date, todos) ->
                try {
                    val p = date.split("-")
                    val day = CalendarDay.from(p[0].toInt(), p[1].toInt(), p[2].toInt())
                    calendarView.addDecorator(TodoDecorator(setOf(day), todos.map { it.categoryColor }.take(3)))
                } catch (e: Exception) { }
            }
        }
    }
}