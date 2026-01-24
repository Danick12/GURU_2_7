package com.android.diaryapp

import com.android.diaryapp.CustomMultipleDotSpan
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade

class TodoDecorator(
    private val dates: Set<CalendarDay>,
    private val colors: List<Int>
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return dates.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        if (colors.isNotEmpty()) {
            // 중복 색상 제거 후 최대 3개까지만 가져옵니다.
            val displayColors = colors.distinct().take(3).toIntArray()

            // 우리가 만든 CustomMultipleDotSpan을 적용합니다.
            view.addSpan(CustomMultipleDotSpan(8f, displayColors))
        }
    }
}