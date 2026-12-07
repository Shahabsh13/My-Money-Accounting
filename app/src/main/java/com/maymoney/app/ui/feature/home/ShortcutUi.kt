package com.maymoney.app.ui.feature.home

/** کاشی میانبر. [subText] مبلغ (`Ze`) یا برچسب نوع؛ [amountShown] یعنی opacity ۰٫۸ به‌جای ۰٫۷. */
data class ShortcutUi(
    val name: String,
    val kind: ShortcutKind,
    val subText: String,
    val amountShown: Boolean,
)
