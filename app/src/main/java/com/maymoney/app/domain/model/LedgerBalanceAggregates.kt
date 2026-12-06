package com.maymoney.app.domain.model

/**
 * ورودی تجمیعی محاسبهٔ مانده‌ها که مستقیم از SQL می‌آید (بدون لود همهٔ اسناد).
 *
 * @property simpleBuckets سندهای غیرمرکب، گروه‌بندی‌شده با امضا.
 * @property compoundLegSums جمع ردیف‌های سندهای مرکب منظم.
 * @property compoundSignatures امضای سندهای مرکب منظم (شمارش و کارمزد).
 * @property irregularDocuments سندهای مرکبی که ردیف‌هایشان قابل تفکیک نبود؛ تک‌به‌تک محاسبه می‌شوند (نادر).
 */
data class LedgerBalanceAggregates(
    val simpleBuckets: List<LedgerDocumentBucket>,
    val compoundLegSums: List<CompoundLegSum>,
    val compoundSignatures: List<CompoundDocumentSignature>,
    val irregularDocuments: List<LedgerDocument>,
)
