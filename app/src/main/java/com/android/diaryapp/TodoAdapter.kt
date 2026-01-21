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
    // 1. 매개변수 이름을 'onCheckedChange'로 변경하고 'TodoItem'을 받도록 수정했습니다.
    private val onCheckedChange: (TodoItem) -> Unit
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

    // 2. 클래스 하단에 중복되었던 TodoViewHolder를 제거하고 상단 하나만 남겼습니다.
    inner class TodoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val colorView: View = view.findViewById(R.id.categoryColorView)
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val title: TextView = view.findViewById(R.id.todoTitle)
        val time: TextView = view.findViewById(R.id.todoTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_todo, parent, false)
        return TodoViewHolder(view)
    }

    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        val item = todoList[position]

        // 리스너를 잠시 해제 (리사이클러뷰 뷰 재사용 시 오작동 방지)
        holder.checkBox.setOnCheckedChangeListener(null)

        holder.title.text = item.title
        holder.time.text = item.time
        holder.checkBox.isChecked = item.isDone
        holder.colorView.setBackgroundColor(item.categoryColor)

        // 초기 취소선 상태 적용
        updateStrikeThrough(holder.title, item.isDone)

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            item.isDone = isChecked // 데이터 모델 변경
            updateStrikeThrough(holder.title, isChecked) // UI 취소선 업데이트

            // 3. 메인 액티비티의 updateTodoInFirestore 함수를 호출합니다.
            onCheckedChange(item)
        }
    }

    private fun updateStrikeThrough(textView: TextView, isDone: Boolean) {
        textView.paintFlags = if (isDone) {
            textView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            textView.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
    }

    override fun getItemCount(): Int = todoList.size
}