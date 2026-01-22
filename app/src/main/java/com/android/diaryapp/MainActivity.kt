package com.android.diaryapp

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.NumberPicker
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.widget.NestedScrollView
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.firestore.FirebaseFirestore
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class MainActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore // Firebase 인스턴스
    private val currentTodoList = mutableListOf<TodoItem>()
    private lateinit var adapter: TodoAdapter
    private lateinit var calendarView: MaterialCalendarView
    private var selectedDate: String = "" // 현재 선택된 날짜 저장용

    // 일기 관련 뷰를 전역 변수로 선언하여 loadDiary 함수에서도 접근 가능하게 합니다.
    private lateinit var etDiaryTitle: EditText
    private lateinit var etDiaryContent: EditText
    private lateinit var btnSaveDiary: Button
    private lateinit var ivDiaryImage: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = FirebaseFirestore.getInstance()
        val rv = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val tvEmpty = findViewById<TextView>(R.id.emptyText)

        // 뷰 찾기
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val selectDate = findViewById<android.widget.TextView>(R.id.dateText)
        val layoutSchedule = findViewById<ConstraintLayout>(R.id.layoutSchedule)
        val layoutDiary = findViewById<NestedScrollView>(R.id.layoutDiary)

        // 일기 관련 뷰 연결
        etDiaryTitle = findViewById(R.id.etDiaryTitle)
        etDiaryContent = findViewById(R.id.etDiaryContent)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        ivDiaryImage = findViewById(R.id.ivDiaryImage)

        // 탭 생성
        tabLayout.addTab(tabLayout.newTab().setText("일정"))
        tabLayout.addTab(tabLayout.newTab().setText("일기"))

        // 탭 선택 리스너 설정
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) { // [일정 탭] 선택 시
                    calendarView.visibility = View.VISIBLE   // 캘린더 나타남
                    selectDate.visibility = View.VISIBLE     // 날짜 텍스트 나타남
                    layoutSchedule.visibility = View.VISIBLE // 일정 리스트 나타남
                    layoutDiary.visibility = View.GONE       // 일기 입력창 숨김

                } else { // [일기 탭] 선택 시
                    calendarView.visibility = View.GONE      // 핵심: 캘린더를 숨겨야 탭이 올라갑니다!
                    selectDate.visibility = View.GONE        // 날짜 텍스트 숨김
                    layoutSchedule.visibility = View.GONE    // 일정 리스트 숨김
                    layoutDiary.visibility = View.VISIBLE    // 일기 입력창 나타남
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // --- 1. 사이드바 및 상단 툴바 설정 ---
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        toolbar.navigationIcon?.setTint(android.graphics.Color.WHITE)
        // ------------------------------------

        // --- 2. 기존 뷰 연결 ---
        calendarView = findViewById(R.id.calendarView)
        val dateText = findViewById<TextView>(R.id.dateText)
        val emptyText = findViewById<TextView>(R.id.emptyText)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(currentTodoList) { clickedItem ->
            updateTodoInFirestore(clickedItem)
            updateCalendarDots() // 체크 시 캘린더 점 갱신
        }
        recyclerView.adapter = adapter

        // 캘린더 날짜 변경 리스너
        calendarView.setOnDateChangedListener { _, date, _ ->
            // month는 0부터 시작하므로 +1이 필요할 수 있습니다 (라이브러리 버전에 따라 확인 필요)
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
            // 선택한 날짜 텍스트 업데이트
            dateText.text = "${date.month}월 ${date.day}일"

            // 날짜가 바뀔 때마다 일정과 일기를 동시에 불러옵니다.
            fetchTodosFromFirestore(recyclerView, emptyText)
            loadDiary(selectedDate) // 저장된 일기 가져오기
        }

        addBtn.setOnClickListener {
            if (selectedDate.isNotEmpty()) {
                showAddTodoDialog(recyclerView, emptyText)
            } else {
                Toast.makeText(this, "날짜를 먼저 선택하세요", Toast.LENGTH_SHORT).show()
            }
        }

        updateCalendarDots()

        // 저장 버튼 클릭 리스너
        btnSaveDiary.setOnClickListener {
            val title = etDiaryTitle.text.toString()
            val content = etDiaryContent.text.toString()

            if (selectedDate.isEmpty()) {
                Toast.makeText(this, "날짜를 먼저 선택해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (title.isEmpty() || content.isEmpty()) {
                Toast.makeText(this, "제목과 내용을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 회원가입 화면 만들어지면 변경할 필요 있음
            // Diary.kt 구조에 맞춰 임시 사용자 ID로 데이터 객체 생성
            val diaryData = hashMapOf(
                "userId" to "guest_user", // 임시 ID
                "title" to title,
                "content" to content,
                "weather" to "Sunny", // 임시 값
                "imageUrl" to "", // 이미지 경로
                "gptComment" to "",
                "timestamp" to com.google.firebase.Timestamp.now()
            )

            // Firestore "diaries" 컬렉션에 저장
            // .document(selectedDate)를 사용하여 하루에 하나의 일기만 저장되도록 덮어쓰기 설정
            db.collection("diaries").document(selectedDate)
                .set(diaryData)
                .addOnSuccessListener {
                    Toast.makeText(this, "일기가 성공적으로 저장되었습니다!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // 날짜 클릭 시 저장된 일기 불러오는 함수
    private fun loadDiary(date: String) {
        val ivDiaryImage = findViewById<ImageView>(R.id.ivDiaryImage) // 이미지뷰 참조

        db.collection("diaries").document(date).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // 데이터가 있으면 채워넣기 (조회 모드)
                    etDiaryTitle.setText(document.getString("title"))
                    etDiaryContent.setText(document.getString("content"))

                    // 이미지가 있다면 보이기 (제목과 글 사이 이미지 뷰 from 제미나이 API)
                    val imgUrl = document.getString("imageUrl")
                    if (!imgUrl.isNullOrEmpty()) {
                        ivDiaryImage.visibility = View.VISIBLE
                    } else {
                        ivDiaryImage.visibility = View.GONE
                    }
                } else {
                    // 데이터가 없으면 초기화 (작성 모드)
                    etDiaryTitle.setText("")
                    etDiaryContent.setText("")
                    ivDiaryImage.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "일기 불러오기 실패", e)
            }
    }

    // Firestore에서 해당 날짜의 할 일 가져오기
    private fun fetchTodosFromFirestore(recyclerView: RecyclerView, emptyText: TextView) {
        db.collection("todos")
            .whereEqualTo("date", selectedDate)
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
            .addOnFailureListener { e ->
                Log.e("Firestore", "데이터 불러오기 실패", e)
            }
    }

    private fun updateTodoInFirestore(item: TodoItem) {
        if (item.id.isEmpty()) {
            Log.e("Firestore", "ID가 없어 업데이트할 수 없습니다.")
            return
        }
        db.collection("todos").document(item.id)
            .update("done", item.isDone)
            .addOnSuccessListener {
                Log.d("Firestore", "체크 상태 업데이트 성공")
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "업데이트 실패", e)
            }
    }

    private fun refreshUI(recyclerView: RecyclerView, emptyText: TextView) {
        if (currentTodoList.isEmpty()) {
            emptyText.visibility = android.view.View.VISIBLE
            recyclerView.visibility = android.view.View.GONE
        } else {
            emptyText.visibility = android.view.View.GONE
            recyclerView.visibility = android.view.View.VISIBLE
            adapter.notifyDataSetChanged()
        }
    }

    private fun showAddTodoDialog(recyclerView: RecyclerView, emptyText: TextView) {
        val view = layoutInflater.inflate(R.layout.dialog_add_todo, null)
        val editTodo = view.findViewById<EditText>(R.id.editTodo)
        val editTime = view.findViewById<EditText>(R.id.editTime)
        val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val editCategory = view.findViewById<EditText>(R.id.editCategory)

        // EditText 클릭 시 NumberPicker 다이얼로그
        editTime.isFocusable = false
        editTime.setOnClickListener {
            val dialogView = layoutInflater.inflate(R.layout.dialog_time_picker, null)
            val hourPicker = dialogView.findViewById<NumberPicker>(R.id.hourPicker)
            val minutePicker = dialogView.findViewById<NumberPicker>(R.id.minutePicker)

            hourPicker.minValue = 0
            hourPicker.maxValue = 23
            minutePicker.minValue = 0
            minutePicker.maxValue = 59

            android.app.AlertDialog.Builder(this)
                .setTitle("시간 선택")
                .setView(dialogView)
                .setPositiveButton("확인") { _, _ ->
                    editTime.setText(String.format("%02d:%02d", hourPicker.value, minutePicker.value))
                }
                .setNegativeButton("취소", null)
                .show()
        }

        val categories = mutableListOf("업무", "공부", "운동", "기타")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = spinnerAdapter

        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>,
                view: android.view.View,
                position: Int,
                id: Long
            ) {
                val selected = parent.getItemAtPosition(position).toString()
                editCategory.visibility =
                    if (selected == "기타") android.view.View.VISIBLE else android.view.View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        AlertDialog.Builder(this)
            .setTitle("할 일 추가")
            .setView(view)
            .setPositiveButton("추가") { _, _ ->
                val todo = editTodo.text.toString()
                val time = editTime.text.toString() // NumberPicker 로 선택된 시간
                val selectedCategory = categorySpinner.selectedItem.toString()
                val category = if (selectedCategory == "기타") editCategory.text.toString()
                    .ifEmpty { "기타" } else selectedCategory

                val color = when (category) {
                    "업무" -> 0xFFE53935.toInt()
                    "공부" -> 0xFF43A047.toInt()
                    "운동" -> 0xFF1E88E5.toInt()
                    else -> 0xFF6200EE.toInt()
                }

                val item = TodoItem(
                    date = selectedDate,
                    title = todo,
                    time = time,
                    category = category,
                    categoryColor = color
                )
                saveTodoToFirestore(item, recyclerView, emptyText)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun saveTodoToFirestore(
        item: TodoItem,
        recyclerView: RecyclerView,
        emptyText: TextView
    ) {
        db.collection("todos")
            .add(item)
            .addOnSuccessListener {
                Toast.makeText(this, "저장되었습니다", Toast.LENGTH_SHORT).show()
                fetchTodosFromFirestore(recyclerView, emptyText)
                updateCalendarDots()
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "저장 실패", e)
            }
    }

    // 캘린더 점 표시 (할 일 단위, 최대 3개)
    fun updateCalendarDots() {
        if (!::db.isInitialized) return

        db.collection("todos").get().addOnSuccessListener { result ->
            calendarView.removeDecorators()

            val allItems = result.toObjects(TodoItem::class.java)
            val pendingItems = allItems.filter { !it.isDone } // 완료되지 않은 것만 표시
            val grouped = pendingItems.groupBy { it.date }

            grouped.forEach { (date, todos) ->
                try {
                    val parts = date.split("-")
                    val calendarDay = CalendarDay.from(
                        parts[0].toInt(),
                        parts[1].toInt(),
                        parts[2].toInt()
                    )

                    val colors = todos.map { it.categoryColor }.take(3) // 최대 3개 점
                    calendarView.addDecorator(TodoDecorator(setOf(calendarDay), colors))
                } catch (e: Exception) {
                    Log.e("Calendar", "날짜 변환 오류: $date")
                }
            }
        }
    }
}