package com.maymoney.app.data.local.db

import androidx.room.withTransaction

/** پیاده‌سازی [TransactionRunner] با تراکنش Room. */
class RoomTransactionRunner(private val database: AppDatabase) : TransactionRunner {
    override suspend fun inTransaction(block: suspend () -> Unit) {
        database.withTransaction { block() }
    }
}
