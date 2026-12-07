package com.maymoney.app.domain.model

/** بازهٔ نمودارهای سرفصل خانه (`gg`): تعداد روزها تا امروز، شامل امروز. */
enum class CategoryPeriod(val key: String, val days: Int) {
    /** «امروز (ساعتی)»؛ فقط در نمودار دایره‌ای دیده می‌شود (در نمودار افقی با CSS پنهان است). */
    Today("today", 1),
    Days7("7days", 7),
    Days14("14days", 14),
    Days30("30days", 30),
}
