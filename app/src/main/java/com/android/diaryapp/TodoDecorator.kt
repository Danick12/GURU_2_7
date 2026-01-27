package com.android.diaryapp

import com.android.diaryapp.CustomMultipleDotSpan
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade

//캘린더에서 할 일이 있는 특정 날짜들에 색상 점(Dot)을 찍어주는 꾸미기 클래스
class TodoDecorator(
    private val dates: Set<CalendarDay>,  // 점을 찍을 날짜들의 집합
    private val colors: List<Int> // 표시할 카테고리 색상 리스트
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return dates.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        if (colors.isNotEmpty()) {
            // 점 최대 3개까지만 가져옴.
            val displayColors = colors.take(3).toIntArray()

            // 우리가 만든 CustomMultipleDotSpan을 적용
            view.addSpan(CustomMultipleDotSpan(8f, displayColors))
        }
    }
}
