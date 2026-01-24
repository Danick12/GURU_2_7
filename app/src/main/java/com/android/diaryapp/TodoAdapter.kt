package com.android.diaryapp

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TodoAdapter(
    private val todoList: MutableList<TodoItem>,
    private val onCheckChanged: (TodoItem) -> Unit,
    private val onItemLongClick: (TodoItem) -> Unit, // 삭제를 위한 롱 클릭 리스너 추가
    private val onItemClick: (TodoItem) -> Unit // 수정을 위한 인자
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

    inner class TodoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // 알려주신 XML의 ID와 정확히 맞췄습니다.
        val categoryColorView: View = view.findViewById(R.id.categoryColorView)
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val todoTitle: TextView = view.findViewById(R.id.todoTitle)
        val todoTime: TextView = view.findViewById(R.id.todoTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_todo, parent, false)
        return TodoViewHolder(view)
    }

    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        val item = todoList[position]

        // 데이터 연결
        holder.categoryColorView.setBackgroundColor(item.categoryColor)
        holder.todoTitle.text = item.title
        holder.todoTime.text = item.time

        // 체크박스 설정 및 취소선
        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = item.done
        updateTitleStrikeThrough(holder.todoTitle, item.done)

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            item.done = isChecked
            updateTitleStrikeThrough(holder.todoTitle, isChecked)
            onCheckChanged(item)
        }

        // 아이템 클릭 시 수정 다이얼로그 띄우기
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }

        // ⭐ 아이템 길게 누르면 삭제 기능 호출
        holder.itemView.setOnLongClickListener {
            onItemLongClick(item)
            true // 이벤트 소비
        }
    }

    override fun getItemCount(): Int = todoList.size

    private fun updateTitleStrikeThrough(textView: TextView, isDone: Boolean) {
        if (isDone) {
            textView.paintFlags = textView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            textView.alpha = 0.5f
        } else {
            textView.paintFlags = textView.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            textView.alpha = 1.0f
        }
    }
}