package com.maymoney.app.ui.feature.fiscal

/**
 * یک ردیف «چک و بازبینی سرفصل حساب‌ها». [groupText] فقط برچسب گروه (اصلاح ۶: بی «کد:» و بی «·»)، [income] برای رنگ ردیف موقت
 * (درآمد زمردی، هزینه سرخ)، [amountText] «… ریال»، [subText] «مانده پس از بستن: ۰» یا «انتقال به سال جدید (…)»،
 * [logo] لوگوی 069 برای نام «بانک X».
 */
data class FiscalTrialRowUi(
    val name: String,
    val groupText: String,
    val income: Boolean,
    val amountText: String,
    val subText: String,
    val logo: ByteArray?,
    val invalidAmount: Boolean,
)
