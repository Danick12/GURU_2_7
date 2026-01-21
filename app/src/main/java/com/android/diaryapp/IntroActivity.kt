package com.android.diaryapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class IntroActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Activity와 .xml 연결
        setContentView(R.layout.activity_intro)

        // 시스템 바(상태바, 네비게이션바) 영역만큼 패딩 설정
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 2초 후 메인 액티비티로 이동
        Handler(Looper.getMainLooper()).postDelayed({
            // MainActivity로 이동할 Intent 생성
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)

            // 현재 IntroActivity를 종료 (뒤로가기 시 다시 안 나타나게 함)
            finish()
        }, 2000) // 2000ms = 2초
    }
}