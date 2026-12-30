package com.maymoney.app.ui.feature.home

/**
 * ردیف `data-hesabno-liquidity-row`: بانک با لوگوی `Pa` (۴۰، [logoBackground]/[logo]) و زیرنویس «کارت: ۱۲۳۴••••» / «حساب: …» /
 * «حساب بانکی فعال» ([subMuted])؛ صندوق با شکلک [emoji] روی کاشی کهربایی و زیرنویس توضیح یا «صندوق نقدینگی».
 */
data class HomeLiquidityRowUi(
    val accountId: String,
    val cash: Boolean,
    val name: String,
    val sub: String,
    val subMuted: Boolean,
    val amountText: String,
    val negative: Boolean,
    val logoBackground: Long,
    val logo: ByteArray?,
    val emoji: String,
)
