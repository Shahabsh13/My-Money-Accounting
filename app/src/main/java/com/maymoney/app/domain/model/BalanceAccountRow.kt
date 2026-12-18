package com.maymoney.app.domain.model

/**
 * ردیف حساب در فهرست یک سرفصل «گزارش مانده ها» (`ce` در `tU`): [account] حساب، [amount] مانده (برای «بستانکاران» قدر مطلق)،
 * [children] زیرحساب‌های پس از جست‌وجو/«بدون صفر» و [hasChildren] آیا حساب پیش از پالایش زیرحساب داشت.
 */
data class BalanceAccountRow(
    val account: Account,
    val amount: Long,
    val children: List<BalanceAccountRow>,
    val hasChildren: Boolean,
)
