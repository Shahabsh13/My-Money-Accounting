package com.maymoney.app.ui.feature.home

/**
 * پنجرهٔ تقویم سربرگ خانه (لمس «مشاهده تقویم و تاریخ امروز»: `B(!0)` در 067 با بازنویسی‌های 116؛ 117/118 در WebView غیرفعال‌اند):
 * عنوان و «روز هفته:» = نام روز ([weekday])، «ماه و سال:» = نام ماه + سال ([month] و [year] با رقم فارسی)، «تاریخ میلادی:»
 * ([gregorian]، `en-US` کوتاه، مثلاً «Dec 7, 2026»)؛ همه در منطقهٔ زمانی Asia/Tehran (116). [themeRaw] = `hesabno:theme`.
 */
data class HomeCalendarUi(
    val weekday: String,
    val month: String,
    val year: String,
    val gregorian: String,
    val themeRaw: String?,
)
