package com.maymoney.app.domain.model

/**
 * ورودی تجمیعی تفکیک درآمد/هزینه/کارمزد (ماهانه یا دوره) از SQL.
 *
 * @property buckets همهٔ سندها جز مرکب نامنظم، گروه‌بندی‌شده با تاریخ و امضای تفکیک (سند مرکب فقط کارمزدش).
 * @property legSums جمع ردیف‌های سندهای مرکب منظم با تاریخ و وضعیت چک.
 * @property irregularDocuments سندهای مرکب نامنظم که تک‌به‌تک تفکیک می‌شوند.
 */
data class LedgerSplitAggregates(
    val buckets: List<LedgerDocumentBucket>,
    val legSums: List<CompoundLegSum>,
    val irregularDocuments: List<LedgerDocument>,
)
