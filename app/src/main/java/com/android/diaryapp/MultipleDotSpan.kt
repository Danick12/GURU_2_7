package com.android.diaryapp

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.LineBackgroundSpan

class MultipleDotSpan(
    private val radius: Float,
    private val colors: List<Int>
) : LineBackgroundSpan {

    override fun drawBackground(
        canvas: Canvas,
        paint: Paint,
        left: Int,
        right: Int,
        top: Int,
        baseline: Int,
        bottom: Int,
        text: CharSequence,
        start: Int,
        end: Int,
        lineNumber: Int
    ) {
        if (colors.isEmpty()) return
        val originalColor = paint.color

        val totalWidth = radius * 2 * colors.size + radius * (colors.size - 1)
        var startX = (left + right) / 2f - totalWidth / 2f
        val y = bottom + radius * 1.5f

        colors.forEach { color ->
            paint.color = color
            canvas.drawCircle(startX + radius, y, radius, paint)
            startX += radius * 3
        }
        paint.color = originalColor
    }
}
