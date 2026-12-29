package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.TransactionLegEntity

/**
 * B155: [TransactionLegDao] با پیوند خودکار حساب اقلام سند مرکب به شناسهٔ سرفصل پس از درج (اقلام همیشه تازه درج می‌شوند؛ ویرایش سند
 * مرکب اقلام قبلی را پاک و دوباره درج می‌کند). بقیهٔ کوئری‌ها همان [delegate] است.
 */
class LinkingTransactionLegDao(
    private val delegate: TransactionLegDao,
    private val linker: AccountLinker,
) : TransactionLegDao by delegate {
    override suspend fun insertAll(items: List<TransactionLegEntity>) {
        delegate.insertAll(items)
        linker.relink(items.map { it.transactionId })
    }
}
