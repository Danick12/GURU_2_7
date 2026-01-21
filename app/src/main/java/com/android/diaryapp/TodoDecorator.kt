package com.android.diaryapp

import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade

class TodoDecorator(
    private val dates: Set<CalendarDay>,
    private val colors: List<Int> // 각 점의 색상
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return dates.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        view.addSpan(MultipleDotSpan(8f, colors)) // 점 표시
    }
}
