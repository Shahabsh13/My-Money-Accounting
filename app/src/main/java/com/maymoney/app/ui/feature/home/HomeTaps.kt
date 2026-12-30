package com.maymoney.app.ui.feature.home

/**
 * لمس‌های خانه که پنجره/صفحه‌ای روی خود خانه باز می‌کنند (۲۰۲۶-۱۲-۳۰، برگردان WebView): «موجودی کل» ⇒ پنجرهٔ «موجودی نقد و
 * بانک» (`T9`) و ردیف آن یا ردیف ویجت «حساب‌های بانکی» ⇒ صورتحساب تمام‌صفحه (`A9`)؛ «درآمد»/«هزینه» ⇒ «هزینه‌ها و درآمدها»
 * (`D9`، 4b). پیش‌فرض‌ها هیچ کاری نمی‌کنند (آزمون‌ها).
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
    /** «PDF / اشتراک» صورتحساب (`__hesabnoShareOrExportStatement`). */
    val statementPdf: () -> Unit = {},
    /** 4b: «درآمد» (false) / «هزینه» (true) کارت hero ⇒ پنجرهٔ «هزینه‌ها و درآمدها» (`D9`). */
    val openBreakdown: (Boolean) -> Unit = {},
    val closeBreakdown: () -> Unit = {},
    /** زبانهٔ «هزینه‌ها» (true) / «درآمدها» (false). */
    val breakdownTab: (Boolean) -> Unit = {},
    /** «امروز» (true) / «ماهانه» (false)، `hesabno:dashboardPeriod`. */
    val breakdownPeriod: (Boolean) -> Unit = {},
    /** لمس ردیف پنجره (`onEditTransaction(V)`): ترتیب سند در آرایهٔ اصلی. */
    val breakdownRow: (Int) -> Unit = {},
    /** تقویم سربرگ: باز/بسته. */
    val openCalendar: () -> Unit = {},
    val closeCalendar: () -> Unit = {},
    /** زنگ سربرگ: پنجرهٔ «مرکز اعلان‌ها و یادآوری‌ها»، «خواندن همه» و لمس اعلان (شناسه). */
    val openNotifications: () -> Unit = {},
    val closeNotifications: () -> Unit = {},
    val readAllNotifications: () -> Unit = {},
    val openNotification: (String) -> Unit = {},
)
