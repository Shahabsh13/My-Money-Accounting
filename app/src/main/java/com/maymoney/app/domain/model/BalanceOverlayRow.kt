package com.maymoney.app.domain.model

/**
 * ردیف «ریز اسناد و صورتحساب» یک حساب در «گزارش مانده ها» (`ne` در `tU`): عنوان (`title || category`)، کلید تاریخ، شمارهٔ سند،
 * حساب سند، مبلغ خام، نوع، سند اصلاحی ([reversal] با [reversalOf]) یا سند برگشت‌خورده ([reversedBy])، و طرف حساب ([party]، نام و
 * حساب تطبیق‌یافته برای شکلک).
 */
data class BalanceOverlayRow(
    val position: Int,
    val title: String,
    val date: String,
    val documentNumber: String?,
    val account: String?,
    val amount: Long,
    val invalidAmount: Boolean,
    val type: String?,
    val reversal: Boolean,
    val reversalOf: String?,
    val reversedBy: String?,
    val party: String,
    val partyAccount: Account?,
)
