package com.android.diaryapp

import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade

class StickerDecorator(
    private val date: CalendarDay,
    private val bitmap: Bitmap
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay?): Boolean {
        return day == date // 특정 날짜만 이 그림으로 채움
    }

    override fun decorate(view: DayViewFacade?) {
        // 이미지를 둥근 사각형이나 원형 배경(SelectionDrawable)으로 설정
        val drawable = BitmapDrawable(null, bitmap)

        // 그림이 너무 진해서 숫자가 안 보인다면 투명도를 조절 (0~255)
        //drawable.alpha = 200

        // 글자 Bold로
        view?.addSpan(StyleSpan(Typeface.BOLD))
        view?.setSelectionDrawable(drawable)

        // 날짜 숫자를 투명하게 만들어 숨기기
        //view?.addSpan(ForegroundColorSpan(android.graphics.Color.TRANSPARENT))
    }
}