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
 *
 * **B156:** همین پیوند برای نام‌های سرفصل بیرون از اسناد (بودجه، قاعدهٔ دوره‌ای، میانبر، وام، قسط؛ [relinkSideTables]) و اسناد بایگانی
 * سال‌های بسته ([relinkArchives]، [ArchivedDocumentLinks])؛ [relinkAll] همه را با هم پیوند می‌دهد و [rename] نام همهٔ آن‌ها را **با
 * شناسه** هم‌گام می‌کند. عنوان خودکار سند (فقط `hasManualDescription = false` با الگوی WebView: سند ساده درآمد/هزینه = نام طرف حساب،
 * انتقال = «انتقال به » + نام مقصد، سند مرکب = برچسب مقصدها (پرداخت) یا مبدأها (دریافت/انتقال)) هم با نام تازه عوض می‌شود؛ عنوانی که
 * کاربر نوشته (`hasManualDescription` true یا null) هرگز.
 */
class AccountLinker(private val dao: AccountLinkDao) {
    /** پیوند دوبارهٔ اسناد [rowIds] و اقلام مرکبشان. */
    suspend fun relink(rowIds: Collection<Long>) {
        if (rowIds.isEmpty()) return
        val resolver = AccountLinkResolver(dao.targets())
        for (chunk in rowIds.distinct().chunked(MAX_ARGS)) apply(resolver.relink(dao.documents(chunk), dao.legs(chunk)))
    }

    /** پیوند دوبارهٔ همهٔ اسناد (و از B156 نام‌های بیرون از اسناد و بایگانی سال‌های بسته)؛ شمارش نام‌های اسناد را برمی‌گرداند. */
    suspend fun relinkAll(): AccountLinkCounts {
        val resolver = AccountLinkResolver(dao.targets())
        val plan = resolver.relink(dao.allDocuments(), dao.allLegs())
        apply(plan)
        relinkSideTables(resolver)
        relinkArchives(resolver)
        return plan.counts
    }

    /** B156: پیوند نام‌های بیرون از اسناد (بودجه، دوره‌ای، میانبر، وام، قسط)؛ پیوند معتبر موجود نگه داشته می‌شود. */
    suspend fun relinkSideTables(resolver: AccountLinkResolver? = null): AccountLinkCounts {
        val plan = (resolver ?: AccountLinkResolver(dao.targets())).relinkFields(SideLinkFields.refs(dao.sideLinks()))
        for (ref in plan.changed) SideLinkFields.write(dao, ref)
        return plan.counts
    }

    /** B156: پیوند اسناد بایگانی سال‌های بسته. */
    suspend fun relinkArchives(resolver: AccountLinkResolver? = null) {
        val r = resolver ?: AccountLinkResolver(dao.targets())
        for (row in dao.archives()) {
            val (links, _) = ArchivedDocumentLinks.link(row.transactionsJson, row.linksJson, r)
            if (links != row.linksJson) dao.setArchiveLinks(row.rowId, links)
        }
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
            CompoundLabels(
                row.rowId, row.account, row.destinationAccount, joined(legs, TransactionLegEntity.SIDE_SOURCE), joined(legs, TransactionLegEntity.SIDE_DESTINATION),
                row.type, row.title, row.hasManualDescription == false,
            )
        }
        writeAccount()
        // B156: عنوان خودکار پیش از هم‌گام کردن نام فیلد (شرط «عنوان = نام قدیم» با نام هنوز قدیمِ همان سطر سنجیده می‌شود).
        dao.renameAutoTitleCategory(id, newName)
        dao.renameAutoTitleTransfer(id, newName)
        dao.renameAccountField(id, newName)
        dao.renameDestinationField(id, newName)
        dao.renameCategoryField(id, newName)
        dao.renameFeeAccountField(id, newName)
        dao.renameCheckLinkedBankField(id, newName)
        dao.renameLegs(id, newName)
        for (c in compound) {
            val legs = dao.legsOf(c.rowId)
            val newSources = joined(legs, TransactionLegEntity.SIDE_SOURCE)
            val newDestinations = joined(legs, TransactionLegEntity.SIDE_DESTINATION)
            val account = if (c.account == c.oldSources) newSources else c.account
            val destination = if (c.destinationAccount == c.oldDestinations) newDestinations else c.destinationAccount
            val (oldLabel, newLabel) = if (c.type == "expense") c.oldDestinations to newDestinations else c.oldSources to newSources
            val title = if (c.autoTitle && oldLabel.isNotEmpty() && c.title == oldLabel) newLabel else c.title
            if (account != c.account || destination != c.destinationAccount || title != c.title) {
                dao.setCompoundLabelsAndTitle(c.rowId, account, destination, title)
            }
        }
        // B156: نام‌های بیرون از اسناد و اسناد بایگانی سال‌های بسته هم با شناسه.
        dao.renameBudgets(id, newName)
        dao.renameRecurring(id, newName)
        dao.renameShortcuts(id, newName)
        dao.renameLoans(id, newName)
        dao.renameInstallments(id, newName)
        for (row in dao.archives()) {
            ArchivedDocumentLinks.rename(row.transactionsJson, row.linksJson, id, newName)?.let { dao.setArchive(row.rowId, it, row.linksJson) }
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
        val type: String?,
        val title: String?,
        val autoTitle: Boolean,
    )

    private companion object {
        /** زیر سقف ۹۹۹ پارامتر SQLite. */
        const val MAX_ARGS = 900
    }
}
