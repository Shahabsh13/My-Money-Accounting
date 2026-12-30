package com.maymoney.app.ui.feature.reports

/**
 * صورتحساب تمام‌صفحهٔ یک بانک/صندوق (`A9` در 067 با لایه‌های 098/156/210) که از ردیف پنجرهٔ «موجودی نقد و بانک» و ردیف ویجت
 * «حساب‌های بانکی» خانه باز می‌شود. ردیف‌ها و ماندهٔ ابتدای دوره با قاعدهٔ دفترکل «گزارش صورتحساب» (`StatementRules`، بازهٔ «همه»)
 * ساخته می‌شوند؛ [desc] چیدمان «جدید به قدیم» (هر بار باز شدن)، [expanded] سطر جمع گردش (`hesabno:bankStatementSummaryExpanded`).
 */
data class AccountStatementPageUi(
    val accountId: String,
    val themeRaw: String?,
    val title: String,
    val subtitle: String,
    val logo: ByteArray?,
    val logoBackground: Long?,
    val icon: String,
    val desc: Boolean,
    val expanded: Boolean,
    val inflowText: String,
    val outflowText: String,
    val finalText: String,
    val rows: List<StatementRowUi>,
    val opening: StatementOpeningUi?,
)
