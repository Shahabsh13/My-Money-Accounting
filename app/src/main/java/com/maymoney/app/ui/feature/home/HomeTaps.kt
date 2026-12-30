package com.maymoney.app.ui.feature.home

/**
 * لمس‌های خانه که پنجره/صفحه‌ای روی خود خانه باز می‌کنند (۲۰۲۶-۱۲-۳۰، برگردان WebView): «موجودی کل» ⇒ پنجرهٔ «موجودی نقد و
 * بانک» (`T9`) و ردیف آن یا ردیف ویجت «حساب‌های بانکی» ⇒ صورتحساب تمام‌صفحه (`A9`). پیش‌فرض‌ها هیچ کاری نمی‌کنند (آزمون‌ها).
 */
class HomeTaps(
    val openBalance: () -> Unit = {},
    val closeBalance: () -> Unit = {},
    val balanceTab: (String) -> Unit = {},
    val toggleIncludeCash: () -> Unit = {},
    val openStatement: (String) -> Unit = {},
    val closeStatement: () -> Unit = {},
    val statementSort: () -> Unit = {},
    val statementSummary: () -> Unit = {},
    /** لمس ردیف صورتحساب (`onEditTransaction(T)`): ترتیب سند در آرایهٔ اصلی. */
    val statementRow: (Int) -> Unit = {},
)
