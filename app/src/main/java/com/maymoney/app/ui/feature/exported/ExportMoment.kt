package com.maymoney.app.ui.feature.exported

/**
 * لحظهٔ ساخت یک خروجی: [timestamp] `Date.now()` و اجزای تاریخ/ساعت شمسی **منطقهٔ زمانی دستگاه** (همان `new Date` بی `timeZone` در
 * `Zn`) برای متن «تاریخ ایجاد».
 */
data class ExportMoment(val timestamp: Long, val year: Int, val month: Int, val day: Int, val hour: Int, val minute: Int)
