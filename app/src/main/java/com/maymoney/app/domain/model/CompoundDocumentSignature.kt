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
    /** شناسهٔ سرفصل هر قلم هم‌ردیف [legAccounts] (B156؛ null = تطبیق با نام). خالی = همه null. */
    val legAccountIds: List<String?> = emptyList(),
    /** شناسهٔ سرفصل [feeAccountRef] (B156؛ null = تطبیق با نام). */
    val feeAccountRefId: String? = null,
)
