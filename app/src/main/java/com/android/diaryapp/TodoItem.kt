package com.android.diaryapp

import com.google.firebase.firestore.Exclude

data class TodoItem(
    @get:Exclude @set:Exclude var id: String = "",
    var userId: String = "", // 글 작성자의 고유 UID
    var date: String = "", // 할 일 날짜
    var title: String = "",  // 할 일 제목
    var time: String = "", // 설정한 시간
    var category: String = "", // 카테고리 (업무, 공부 등)
    var categoryColor: Int = 0, // 카테고리별 강조 색상 값
    @field:JvmField
    var done: Boolean = false, // 완료 여부 (true/false)
    var memo: String = "" // 메모 기능
) {
    // Firebase가 객체를 생성할 때 필요한 빈 생성자
    constructor() : this("", "", "", "", "", "", 0, false)
}
