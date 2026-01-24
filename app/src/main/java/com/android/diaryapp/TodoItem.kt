package com.android.diaryapp

import com.google.firebase.firestore.Exclude

data class TodoItem(
    @get:Exclude @set:Exclude var id: String = "",
    var userId: String = "",
    var date: String = "",
    var title: String = "",
    var time: String = "",
    var category: String = "",
    var categoryColor: Int = 0,
    @field:JvmField
    var done: Boolean = false,
    var memo: String = "" // 메모 기능
) {
    // Firebase가 객체를 생성할 때 필요한 빈 생성자
    constructor() : this("", "", "", "", "", "", 0, false)
}