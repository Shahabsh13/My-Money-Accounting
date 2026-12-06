package com.maymoney.app.data.local.db

/** اجرای چند عملیات دیتابیس به‌صورت اتمی؛ مخزن‌ها را از کلاس دیتابیس جدا نگه می‌دارد و آزمون‌پذیر می‌کند. */
interface TransactionRunner {
    /** [block] را در یک تراکنش اجرا می‌کند؛ با شکست، همه‌چیز برمی‌گردد. */
    suspend fun inTransaction(block: suspend () -> Unit)
}
