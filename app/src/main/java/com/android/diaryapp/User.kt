package com.android.diaryapp

data class User(
    val uid: String = "", // 이후 문서번호와 동일하게 만들 예정
    val name: String = "",
    val nickname: String = "",
    val email: String = "",
    val privacyConsent: Boolean = false // 개인정보보호 사용 동의여부
)