package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.TransactionEntity

/**
 * B155: [TransactionDao] با پیوند خودکار «سند ⇒ سرفصل با شناسه». همهٔ نوشتن‌های سند (فرم ثبت/ویرایش، چک، وام، دوره‌ای، بازیابی پشتیبان،
 * مهاجرت) از همین در می‌گذرند، پس هیچ نوشتن‌کننده‌ای لازم نیست شناسه‌ها را بداند:
 *
 * - درج ⇒ شناسهٔ هر نام با قاعدهٔ [AccountLinker] (نام تکراری با نوع سند جدا می‌شود؛ مبهم ⇒ null و رفتار با نام).
 * - به‌روزرسانی ⇒ سطر تازه از مدل دامنه (که شناسه ندارد) ساخته می‌شود؛ شناسه‌های قبلی همان سطر نگه داشته و دوباره سنجیده می‌شوند (اگر
 *   نام همان فیلد عوض نشده، پیوند همان می‌ماند).
 *
 * بقیهٔ کوئری‌ها همان [delegate] است.
 */
class LinkingTransactionDao(
    private val delegate: TransactionDao,
    private val links: AccountLinkDao,
    private val linker: AccountLinker,
) : TransactionDao by delegate {
    override suspend fun insertAll(items: List<TransactionEntity>): List<Long> = delegate.insertAll(items).also { linker.relink(it) }

    override suspend fun update(item: TransactionEntity) {
        val previous = links.documents(listOf(item.rowId)).firstOrNull()
        delegate.update(
            if (previous == null) item else item.copy(
                accountId = previous.accountId,
                destinationAccountId = previous.destinationAccountId,
                categoryId = previous.categoryId,
                feeAccountId = previous.feeAccountId,
                checkLinkedBankId = previous.checkLinkedBankId,
            ),
        )
        linker.relink(listOf(item.rowId))
    }
}
