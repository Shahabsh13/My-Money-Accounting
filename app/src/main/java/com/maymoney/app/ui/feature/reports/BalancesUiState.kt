package com.maymoney.app.ui.feature.reports

/**
 * وضعیت «گزارش مانده ها» (`tU`، بند 9-5): کارت‌های سرفصل، برچسب بازه و برگهٔ بازه، فهرست حساب‌های یک سرفصل ([drill]) و ریز اسناد
 * یک حساب ([overlay]). همه در حافظه. فاز C (C-9b): [download] فایل خروجی تازه برای ذخیرهٔ میزبان.
 */
data class BalancesUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val periodKind: String = "all",
    val periodLabel: String = "",
    val periodSheet: Boolean = false,
    val cards: List<BalanceCardUi> = emptyList(),
    val drill: BalanceDrillUi? = null,
    val overlay: BalanceOverlayUi? = null,
    val download: com.maymoney.app.domain.model.ExportFile? = null,
)

/** کارت سرفصل: [tone] رنگ مبلغ (`rose` | `emerald` | `sky` | `plain` | `zero` | `purple` | `orange` | `teal`). */
data class BalanceCardUi(val key: String, val title: String, val codeText: String, val amountText: String, val tone: String, val invalidAmount: Boolean)

data class BalanceDrillUi(
    val key: String,
    val title: String,
    val codeText: String,
    val totalText: String,
    val countText: String,
    val search: String,
    val noZero: Boolean,
    val rows: List<BalanceRowUi>,
    val emptyText: String?,
)

/** ردیف حساب: [subText] «N زیرمجموعه» وقتی زیرحساب دارد، [logo] لوگوی رسمی بانک. */
data class BalanceRowUi(
    val id: String,
    val name: String,
    val code: String,
    val picture: String,
    val logo: ByteArray?,
    val amountText: String,
    val tone: String,
    val subText: String?,
    val expanded: Boolean,
    val children: List<BalanceRowUi>,
    val childrenEmptyText: String?,
)

data class BalanceOverlayUi(
    val name: String,
    val code: String,
    val picture: String,
    val subText: String,
    val balanceText: String,
    val balancePositive: Boolean,
    val rows: List<BalanceOverlayRowUi>,
    val emptyText: String?,
)

/** ردیف ریز اسناد: [kind] `plain` | `reversal` | `reversed`، [tone] رنگ مبلغ. */
data class BalanceOverlayRowUi(
    val position: Int,
    val partyIcon: String,
    val partyLogo: ByteArray?,
    val title: String,
    val badge: String?,
    val line: String,
    val amountText: String,
    val tone: String,
    val kind: String,
)
