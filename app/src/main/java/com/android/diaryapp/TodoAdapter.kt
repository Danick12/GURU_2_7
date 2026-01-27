package com.android.diaryapp

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

//리사이클러뷰와 데이터를 연결해주는 어댑터
//할 일의 수정, 삭제, 체크 상태 변경 이벤트를 고차 함수로 받아 처리
class TodoAdapter(
    private val todoList: MutableList<TodoItem>, // 화면에 표시할 할 일 목록
    private val onCheckChanged: (TodoItem) -> Unit, // 체크박스 상태 변경 시 실행할 함수
    private val onItemLongClick: (TodoItem) -> Unit, // 길게 눌렀을 때(삭제) 실행할 함수
    private val onItemClick: (TodoItem) -> Unit // 짧게 눌렀을 때(수정) 실행할 함수
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

    //[TodoViewHolder]
    //개별 아이템 레이아웃(item_todo.xml)에 있는 UI 컴포넌트들을 담아두는 바구니
    inner class TodoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val categoryColorView: View = view.findViewById(R.id.categoryColorView) // 카테고리 색상 표시선
        val checkBox: CheckBox = view.findViewById(R.id.checkBox) // 완료 체크박스
        val todoTitle: TextView = view.findViewById(R.id.todoTitle) // 할 일 제목
        val todoTime: TextView = view.findViewById(R.id.todoTime) // 설정 시간
    }

    // 아이템 하나를 담을 뷰 홀더를 처음 생성할 때 호출
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        // item_to.xml 연결(inflate)
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_todo, parent, false)
        return TodoViewHolder(view)
    }

    // 생성된 뷰 홀더에 실제 데이터 넣기 (바인딩)
    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        //  현재 순서(position)에 맞는 데이터 가져오기
        val item = todoList[position]

        // 데이터와 UI 연결
        holder.categoryColorView.setBackgroundColor(item.categoryColor)
        holder.todoTitle.text = item.title
        holder.todoTime.text = item.time

        // 체크박스 초기화 (리사이클러뷰 재사용 시 꼬임 방지)
        holder.checkBox.setOnCheckedChangeListener(null) // 리스너 잠시 제거
        holder.checkBox.isChecked = item.done // 데이터 상태에 따라 체크 여부 결정
        updateTitleStrikeThrough(holder.todoTitle, item.done) // 완료 상태에 따라 취소선 표시 여부 결정

        // 체크 박스 클릭 리스너 등록
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            item.done = isChecked // 데이터 모델 상태 업데이트
            updateTitleStrikeThrough(holder.todoTitle, isChecked) // 화면 취소선 업데이트
            onCheckChanged(item) // DB 업데이트를 위한 콜백 호출
        }

        // 아이템 클릭 시 수정 다이얼로그 띄우기
        holder.itemView.setOnClickListener {
            onItemClick(item) // MainActivity에서 넘겨받은 수정 다이얼로그 함수 실행
        }

        // 아이템 길게 눌러 삭제 기능 호출
        holder.itemView.setOnLongClickListener {
            onItemLongClick(item) // MainActivity에서 넘겨받은 삭제 확인 다이얼로그 함수 실행
            true // true를 반환하여 클릭 이벤트가 여기서 끝났음을 시스템에 알림 (이후 일반 클릭 방지)
        }
    }

    // 리스트에 보여줄 전체 아이템 개수 반환
    override fun getItemCount(): Int = todoList.size

    // --- [updateTitleStrieThrough] ---
    // 할 일이 완료되었을 때 제목에 취소선을 긋고 투명도 조절하는 시각적 효과 주기
    private fun updateTitleStrikeThrough(textView: TextView, isDone: Boolean) {
        if (isDone) {
            // 취소선 추가 및 텍스트 흐리게 설정
            textView.paintFlags = textView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            textView.alpha = 0.5f
        } else {
            // 취소선 제거 및 텍스트 진하게 설정
            textView.paintFlags = textView.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            textView.alpha = 1.0f
        }
    }
}