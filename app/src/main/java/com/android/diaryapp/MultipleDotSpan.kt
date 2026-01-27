package com.android.diaryapp

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.LineBackgroundSpan

//  캘린더의 날짜 숫자 아래에 여러 개의 색상 점을 가로로 나열하여 그려주는 클래스
class MultipleDotSpan(
    private val radius: Float, // 점의 반지름 크기
    private val colors: List<Int> // 그릴 점들의 색상 리스트
) : LineBackgroundSpan {

    //실제 화면 배경을 그릴 때 호출되는 함수
    //여기서 좌표를 계산하여 Canvas 위에 점을 직접 그립니다.
    override fun drawBackground(
        canvas: Canvas,
        paint: Paint,
        left: Int, // 텍스트 영역의 왼쪽 끝 좌표
        right: Int, // 텍스트 영역의 오른쪽 끝 좌표
        top: Int,
        baseline: Int,
        bottom: Int,  // 텍스트 영역의 하단 좌표
        text: CharSequence,
        start: Int,
        end: Int,
        lineNumber: Int
    ) {
        // 표시할 색상이 없으면 그리지 않고 종료
        if (colors.isEmpty()) return
        // 원래 붓(paint)의 색상을 보관 (그리기가 끝난 후 복원하기 위함)
        val originalColor = paint.color

        // 1. 모든 점과 점 사이의 간격을 합친 전체 너비를 계산한다.
        // (점의 지름 * 개수) + (점 사이의 여백 * (개수 - 1))
        val totalWidth = radius * 2 * colors.size + radius * (colors.size - 1)
        // 2. 점들을 중앙 정렬하기 위해 시작 X 좌표를 계산한다.
        // 화면 중앙 좌표 - (전체 너비 / 2)
        var startX = (left + right) / 2f - totalWidth / 2f
        // 3. 점이 그려질 Y 좌표를 설정한다. (날짜 숫자 아래쪽 여백 추가)
        val y = bottom + radius * 1.5f

        // Canvas에 원형 그리기: (중심X, 중심Y, 반지름, 붓)
        colors.forEach { color ->
            paint.color = color
            canvas.drawCircle(startX + radius, y, radius, paint)
            // 다음 점을 그리기 위해 X 좌표를 옆으로 이동 (지름 + 여백만큼)
            startX += radius * 3
        }
        // 5. 사용이 끝난 붓의 색상을 원래대로 돌려놓는다. (다른 UI 영향 방지)
        paint.color = originalColor
    }
}
