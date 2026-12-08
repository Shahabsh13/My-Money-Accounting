package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.TransactionTemplate

/**
 * کاشی میانبر. [subText] مبلغ (`Ze`) یا برچسب نوع؛ [amountShown] یعنی opacity ۰٫۸ به‌جای ۰٫۷. [template] قالب فرم ثبت
 * برای نوع دریافت/پرداخت/انتقال (۵ه-۲)؛ null یعنی میانبر بی‌نوع (پنجرهٔ انتخاب نوع WebView هنوز بومی نیست).
 */
data class ShortcutUi(
    val name: String,
    val kind: ShortcutKind,
    val subText: String,
    val amountShown: Boolean,
    val template: TransactionTemplate? = null,
)
