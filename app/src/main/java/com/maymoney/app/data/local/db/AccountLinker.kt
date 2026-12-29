package com.maymoney.app.data.local.db

import com.maymoney.app.data.local.dao.AccountLinkDao
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.domain.model.AccountLinkCounts
import com.maymoney.app.domain.model.AccountLinkPlan
import com.maymoney.app.domain.usecase.ledger.AccountLinkResolver

/**
 * B155 — نگهداری پیوند «سند ⇒ سرفصل با شناسه» در زمان اجرا (همیشه درون تراکنش Room فراخواننده):
 *
 * - [relink]/[relinkAll] پس از هر نوشتن سند (ثبت، ویرایش، حذف/برگرداندن، بازیابی پشتیبان، مهاجرت، بازگشایی سال مالی): شناسهٔ هر
 *   نام با [AccountLinkResolver] (پیوند معتبر موجود نگه داشته می‌شود).
 * - [rename] هنگام تغییر نام یک سرفصل: اول اسناد هنوز بی‌پیوندی که با نام قدیم یکتا به همین سرفصل می‌رسند پیوند می‌خورند، بعد نام
 *   تازه فقط روی اسنادی نوشته می‌شود که **شناسهٔ** همین سرفصل را دارند (نه هر سندی که نامش برابر است)، و برچسب ساخته‌شدهٔ سند مرکب
 *   («الف + ب») اگر هنوز همان برچسب خودکار است از نام‌های تازهٔ اقلام بازسازی می‌شود.
 */
class AccountLinker(private val dao: AccountLinkDao) {
    /** پیوند دوبارهٔ اسناد [rowIds] و اقلام مرکبشان. */
    suspend fun relink(rowIds: Collection<Long>) {
        if (rowIds.isEmpty()) return
        val resolver = AccountLinkResolver(dao.targets())
        for (chunk in rowIds.distinct().chunked(MAX_ARGS)) apply(resolver.relink(dao.documents(chunk), dao.legs(chunk)))
    }

    /** پیوند دوبارهٔ همهٔ اسناد؛ شمارش نام‌ها را برمی‌گرداند. */
    suspend fun relinkAll(): AccountLinkCounts {
        val plan = AccountLinkResolver(dao.targets()).relink(dao.allDocuments(), dao.allLegs())
        apply(plan)
        return plan.counts
    }

    /**
     * تغییر نام سرفصل با شناسهٔ [id] به [newName]. [writeAccount] خود سطر سرفصل را می‌نویسد (پس از پیوند اسناد با نام قدیم و پیش از
     * هم‌گام کردن نام‌ها). سرفصل بی‌شناسه/با شناسهٔ تکراری یا نام تازهٔ خالی ⇒ فقط [writeAccount] (رفتار پیشین).
     */
    suspend fun rename(id: String?, newName: String?, writeAccount: suspend () -> Unit) {
        relinkAll()
        val resolver = AccountLinkResolver(dao.targets())
        if (id == null || !resolver.isLinkable(id) || newName.isNullOrBlank()) {
            writeAccount()
            return
        }
        val compound = dao.compoundDocumentsLinkedTo(id).map { row ->
            val legs = dao.legsOf(row.rowId)
            CompoundLabels(row.rowId, row.account, row.destinationAccount, joined(legs, TransactionLegEntity.SIDE_SOURCE), joined(legs, TransactionLegEntity.SIDE_DESTINATION))
        }
        writeAccount()
        dao.renameAccountField(id, newName)
        dao.renameDestinationField(id, newName)
        dao.renameCategoryField(id, newName)
        dao.renameFeeAccountField(id, newName)
        dao.renameCheckLinkedBankField(id, newName)
        dao.renameLegs(id, newName)
        for (c in compound) {
            val legs = dao.legsOf(c.rowId)
            val account = if (c.account == c.oldSources) joined(legs, TransactionLegEntity.SIDE_SOURCE) else c.account
            val destination = if (c.destinationAccount == c.oldDestinations) joined(legs, TransactionLegEntity.SIDE_DESTINATION) else c.destinationAccount
            if (account != c.account || destination != c.destinationAccount) dao.setCompoundLabels(c.rowId, account, destination)
        }
        relinkAll()
    }

    private suspend fun apply(plan: AccountLinkPlan) {
        for (d in plan.documents) dao.setDocumentLinks(d.rowId, d.accountId, d.destinationAccountId, d.categoryId, d.feeAccountId, d.checkLinkedBankId)
        for (l in plan.legs) dao.setLegLink(l.rowId, l.accountId)
    }

    /** برچسب خودکار یک طرف سند مرکب: نام‌های اقلام با « + » (`CompoundDocumentRules.joinedNames`). */
    private fun joined(legs: List<TransactionLegEntity>, side: String): String =
        legs.filter { it.side == side }.sortedBy { it.position }.joinToString(" + ") { it.account.orEmpty() }

    private data class CompoundLabels(
        val rowId: Long,
        val account: String?,
        val destinationAccount: String?,
        val oldSources: String,
        val oldDestinations: String,
    )

    private companion object {
        /** زیر سقف ۹۹۹ پارامتر SQLite. */
        const val MAX_ARGS = 900
    }
}
