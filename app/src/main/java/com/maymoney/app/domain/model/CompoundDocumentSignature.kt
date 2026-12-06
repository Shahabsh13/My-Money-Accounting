package com.maymoney.app.domain.model

/**
 * امضای سندهای مرکب برای شمارش «سندهای لمس‌کننده» و کارمزد: نام خام حساب‌های ردیف‌ها، برگشتی بودن،
 * مرجع کارمزد (`feeAccount || account`) و جمع کارمزد مثبت.
 */
data class CompoundDocumentSignature(
    val legAccounts: List<String>,
    val isReversal: Boolean,
    val feeAccountRef: String,
    val positiveFeeSum: Long,
    val documentCount: Long,
)
