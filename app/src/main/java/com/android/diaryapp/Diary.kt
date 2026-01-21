package com.android.diaryapp

data class Diary(
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val weather: String = "",
    val imageUrl: String = "", // GPT가 생성한 이미지 URL 저장 위치
    val gptComment: String = "", // GPT가 생성할 코멘트
    val timestamp: com.google.firebase.Timestamp? = null
)