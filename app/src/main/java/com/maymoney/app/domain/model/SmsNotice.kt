package com.maymoney.app.domain.model

/**
 * اعلان پیامک بانکی تازه (`__hesabnoBuildSmsNotification`): عنوان «پیامکش اومد؛ ثبتش نمیکنی؟»، متن نام بانک، مقصد `sms:<id>`.
 * [nativeId] شناسهٔ اعلان سیستمی که همان ردیف «مرکز اعلان‌ها» را دارد (لمس اعلان سیستمی همان ردیف را خوانده می‌کند).
 */
data class SmsNotice(
    val title: String,
    val body: String,
    val target: String,
    val smsId: String,
    val nativeId: String,
)
