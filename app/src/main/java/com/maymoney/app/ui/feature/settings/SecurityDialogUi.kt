package com.maymoney.app.ui.feature.settings

import com.maymoney.app.domain.model.PinConfirmMessage

/**
 * نمای پنجرهٔ «قفل امنیتی برنامه» (فاز C، C-8). همهٔ متن‌ها از ViewModel (قواعد دامنه) می‌آیند. [fullPage] = لایهٔ تمام‌صفحهٔ
 * اسکریپت 210 (کارت ≥ ۵۵٪ ارتفاع؛ با روشن شدن قفل یک‌بار و تا بستن پنجره). [biometricEnabled] = کادر اثر انگشت لمس می‌گیرد؛
 * [ready] = PIN معتبر و تأییدشده (در غیر این صورت ردیف اثر انگشت `opacity-70`).
 */
data class SecurityDialogUi(
    val title: String,
    val lockTitle: String,
    val lockSubtitle: String,
    val lock: Boolean,
    val pinLabel: String,
    val pin: String,
    val pinVisible: Boolean,
    val confirmLabel: String,
    val confirmHint: String,
    val confirm: String,
    val confirmVisible: Boolean,
    val message: PinConfirmMessage?,
    val biometricTitle: String,
    val biometricSubtitle: String,
    val biometric: Boolean,
    val biometricEnabled: Boolean,
    val ready: Boolean,
    val save: String,
    val showPin: String,
    val hidePin: String,
    val pinInvalid: Boolean = false,
    val confirmInvalid: Boolean = false,
    val fullPage: Boolean = false,
    /** B212: «قفل خودکار» (فقط با قفل روشن): عنوان، زیرعنوان، گزینه‌ها (شناسه، متن) و شناسهٔ انتخاب‌شده؛ خالی ⇒ بخش نیست. */
    val autoLockTitle: String = "",
    val autoLockSubtitle: String = "",
    val autoLockOptions: List<Pair<String, String>> = emptyList(),
    val autoLockSelected: String = "",
)
