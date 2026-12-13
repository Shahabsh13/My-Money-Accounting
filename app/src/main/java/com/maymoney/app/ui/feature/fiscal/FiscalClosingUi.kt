package com.maymoney.app.ui.feature.fiscal

/** «تراز اختتامیه و اسناد انتقال دوره …»: شماره‌های سند، حساب مقصد سود و ردیف‌های حساب‌های دائم منتقل‌شده (نام، مبلغ). */
data class FiscalClosingUi(
    val title: String,
    val closingDocText: String,
    val destination: String,
    val openingDocText: String,
    val accounts: List<Pair<String, String>>,
)
