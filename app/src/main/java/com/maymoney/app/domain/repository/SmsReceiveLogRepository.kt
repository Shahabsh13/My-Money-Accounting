package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SmsReceiveLogEntry

/**
 * B233: «گزارش دریافت پیامک» همین گوشی (آخرین [com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules.MAX] رویداد، تازه‌ترین اول).
 * فقط محلی؛ هرگز در پشتیبان/ابر. خطای خواندن ⇒ فهرست خالی؛ خطای نوشتن بی‌صدا.
 */
interface SmsReceiveLogRepository {
    fun entries(): List<SmsReceiveLogEntry>

    fun add(entry: SmsReceiveLogEntry)

    fun clear()
}
