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
    private val onCheckedChange: (TodoItem) -> Unit
) : RecyclerView.Adapter<TodoAdapter.TodoViewHolder>() {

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

        holder.checkBox.setOnCheckedChangeListener(null)

        holder.title.text = item.title
        holder.time.text = item.time
        holder.checkBox.isChecked = item.isDone
        holder.colorView.setBackgroundColor(item.categoryColor)

        updateStrikeThrough(holder.title, item.isDone)

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            item.isDone = isChecked
            updateStrikeThrough(holder.title, isChecked)
            onCheckedChange(item) // Firestore 업데이트 + MainActivity updateCalendarDots 호출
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
