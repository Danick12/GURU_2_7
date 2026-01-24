package com.android.diaryapp

data class TodoItem(
    val date: String = "",
    val title: String = "",
    val time: String = "",
    var id: String = "",
    var category: String = "기본",     // 카테고리 이름
    var categoryColor: Int = 0xFF6200EE.toInt(), // 기본 보라색
    var isDone: Boolean = false,
    var userId: String = "",
)