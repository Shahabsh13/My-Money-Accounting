package com.maymoney.app.ui.feature.exported

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale

/** ساعت دستگاه برای خروجی‌ها (فاز C، C-9b): تقویم شمسی ICU در منطقهٔ زمانی پیش‌فرض دستگاه، مثل `Zn` در 067. */
object ExportClock {
    fun now(): ExportMoment = at(System.currentTimeMillis())

    fun at(millis: Long): ExportMoment {
        val c = Calendar.getInstance(TimeZone.getDefault(), ULocale.forLanguageTag("fa-IR-u-ca-persian"))
        c.timeInMillis = millis
        return ExportMoment(millis, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }
}
