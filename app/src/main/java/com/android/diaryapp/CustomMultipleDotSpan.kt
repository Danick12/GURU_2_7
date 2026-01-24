package com.android.diaryapp

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.LineBackgroundSpan

// LineHeightSpan 대신 LineBackgroundSpan을 상속받아야 에러가 사라집니다!
class CustomMultipleDotSpan(
    private val radius: Float,
    private val colors: IntArray
) : LineBackgroundSpan {

    override fun drawBackground(
        canvas: Canvas, paint: Paint,
        left: Int, right: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, lnum: Int
    ) {
        val total = colors.size
        val center = (left + right) / 2
        val separation = radius * 4 // 점들 사이의 간격

        val oldColor = paint.color
        val oldStyle = paint.style

        paint.style = Paint.Style.FILL

        for (i in 0 until total) {
            paint.color = colors[i]
            // 중앙을 기준으로 점들을 나란히 배치하는 계산식입니다.
            val xOffset = center + (i - (total - 1) / 2f) * separation
            // 숫자 아래 적절한 위치(bottom + 12f)에 점을 그립니다.
            canvas.drawCircle(xOffset, bottom.toFloat() + 12f, radius, paint)
        }

        paint.color = oldColor
        paint.style = oldStyle
    }
}