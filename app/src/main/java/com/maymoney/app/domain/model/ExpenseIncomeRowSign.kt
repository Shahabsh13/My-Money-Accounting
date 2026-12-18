package com.maymoney.app.domain.model

/**
 * علامت ردیف «تراکنش‌ها به تفکیک روز» (`V9`): «-» هزینه (قرمز)، «+» درآمد/پول ورودی (سبز)، «(اصلاحی) -» سند اصلاحی (کهربایی) یا
 * [NEUTRAL] انتقال میان حساب‌های خود کاربر (خاکستری، بی علامت، آیکن انتقال؛ تصمیم مالک ۲۰۲۶-۱۲-۱۸، B30). WebView انتقال را سبز «+»
 * نشان می‌دهد و [NEUTRAL] ندارد.
 */
enum class ExpenseIncomeRowSign { MINUS, PLUS, CORRECTION, NEUTRAL }
