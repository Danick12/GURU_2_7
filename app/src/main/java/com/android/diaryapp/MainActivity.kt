package com.android.diaryapp

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.firebase.firestore.FirebaseFirestore
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class MainActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private val currentTodoList = mutableListOf<TodoItem>()
    private lateinit var adapter: TodoAdapter
    private lateinit var calendarView: MaterialCalendarView
    private var selectedDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // [중요] content_main이 아니라 activity_main을 로드해야 사이드바가 보입니다.
        setContentView(R.layout.activity_main)

        db = FirebaseFirestore.getInstance()

        // --- 1. 사이드바 및 상단 툴바 설정 ---
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        // 툴바를 액션바로 설정
        setSupportActionBar(toolbar)

        // 줄 3개 버튼(햄버거 아이콘) 생성 및 설정
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // 아이콘 색상을 흰색으로 변경 (초록색 배경 대비)
        toolbar.navigationIcon?.setTint(android.graphics.Color.WHITE)
        // ------------------------------------

        // --- 2. 기존 뷰 연결 (content_main 내부에 있는 뷰들) ---
        calendarView = findViewById(R.id.calendarView)
        val dateText = findViewById<TextView>(R.id.dateText)
        val emptyText = findViewById<TextView>(R.id.emptyText)
        val recyclerView = findViewById<RecyclerView>(R.id.todoRecyclerView)
        val addBtn = findViewById<FloatingActionButton>(R.id.addTodoBtn)

        // 리사이클러뷰 설정
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TodoAdapter(currentTodoList) { clickedItem ->
            updateTodoInFirestore(clickedItem)
        }
        recyclerView.adapter = adapter

        // 캘린더 날짜 변경 리스너
        calendarView.setOnDateChangedListener { _, date, _ ->
            selectedDate = String.format("%04d-%02d-%02d", date.year, date.month, date.day)
            dateText.text = "${date.month}월 ${date.day}일"
            fetchTodosFromFirestore(recyclerView, emptyText)
        }

        // 추가 버튼 클릭 리스너
        addBtn.setOnClickListener {
            if (selectedDate.isNotEmpty()) {
                showAddTodoDialog(recyclerView, emptyText)
            } else {
                Toast.makeText(this, "날짜를 먼저 선택하세요", Toast.LENGTH_SHORT).show()
            }
        }

        updateCalendarDots()
    }

    // [Firestore] 데이터 불러오기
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

    // [Firestore] 체크박스 상태 업데이트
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

    // [다이얼로그] 할 일 추가 창 띄우기
    private fun showAddTodoDialog(recyclerView: RecyclerView, emptyText: TextView) {
        val view = layoutInflater.inflate(R.layout.dialog_add_todo, null)
        val editTodo = view.findViewById<EditText>(R.id.editTodo)
        val editTime = view.findViewById<EditText>(R.id.editTime)
        val categorySpinner = view.findViewById<Spinner>(R.id.categorySpinner)
        val editCategory = view.findViewById<EditText>(R.id.editCategory)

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
                val time = editTime.text.toString()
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

    // 캘린더 점 표시 업데이트
    private fun updateCalendarDots() {
        if (!::db.isInitialized) return

        db.collection("todos").get().addOnSuccessListener { result ->
            calendarView.removeDecorators()

            val allItems = result.toObjects(TodoItem::class.java)
            val grouped = allItems.groupBy { it.date } // 날짜별 그룹화

            grouped.forEach { (date, todos) ->
                try {
                    val parts = date.split("-")
                    val calendarDay = CalendarDay.from(
                        parts[0].toInt(),
                        parts[1].toInt(),
                        parts[2].toInt()
                    )

                    // 할일 카테고리 색을 리스트로
                    val colors = todos.map { it.categoryColor }

                    // 날짜별 점 데코레이터 추가
                    calendarView.addDecorator(TodoDecorator(setOf(calendarDay), colors))
                } catch (e: Exception) {
                    android.util.Log.e("Calendar", "날짜 변환 오류: $date")
                }
            }

            // 날짜 글씨 색을 검정색으로 통일
            calendarView.setWeekDayTextAppearance(android.R.style.TextAppearance_Material_Body1)
            calendarView.setDateTextAppearance(android.R.style.TextAppearance_Material_Body1)
        }
    }

}
