package com.maymoney.app.domain.model

/**
 * یک اعلان صندوق «مرکز اعلان‌ها و یادآوری‌ها» (`hesabno:notification-center:v1`، اسکریپت `000b-notification-center.js`) با همان
 * فیلدهای WebView: [nativeId]/[nativeIds] شناسه‌های اعلان سیستمی، [id]، [key] (کلید یکتاسازی)، [title]، [body]، [target] (مقصد
 * لمس: `home`/`checks`/`loans`/`sms:<id>`)، [createdAt] (میلی‌ثانیه) و [read].
 */
data class NotificationEntry(
    val nativeId: String?,
    val nativeIds: List<String>,
    val id: String,
    val key: String,
    val title: String,
    val body: String,
    val target: String,
    val createdAt: Long,
    val read: Boolean,
)
