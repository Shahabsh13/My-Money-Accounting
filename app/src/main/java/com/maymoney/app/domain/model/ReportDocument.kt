package com.maymoney.app.domain.model

/** سند یک گزارش با کلید مرتب‌سازی `Qr` آن (تاریخ، ساعت، شمارهٔ سند، شناسه)؛ [document] نمای فقط-خواندنی تفکیک است. */
data class ReportDocument(val document: LedgerDocument, val sortKey: TransactionSortKey)
