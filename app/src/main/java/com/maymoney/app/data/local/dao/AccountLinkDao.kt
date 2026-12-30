package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.AccountLinkSql
import com.maymoney.app.data.local.query.ArchiveLinkRow
import com.maymoney.app.data.local.query.SideLinkRow
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef

/**
 * B155: پیوند اسناد به سرفصل با شناسهٔ پایدار (ستون‌های `...Id` کنار نام‌ها در `transactions` و `accountId` در `transaction_legs`) و
 * هم‌گام کردن نام‌ها پس از تغییر نام سرفصل **با شناسه** (نه با نام). متن همهٔ کوئری‌ها در [AccountLinkSql] است (آزمون JVM همان متن را
 * روی SQLite واقعی اجرا می‌کند). جدا از DAOهای دیگر تا پیاده‌سازی‌های ساختگی آزمون‌ها دست نخورند.
 */
@Dao
interface AccountLinkDao {
    @Query(AccountLinkSql.TARGETS)
    suspend fun targets(): List<AccountLinkTarget>

    @Query(AccountLinkSql.DOCUMENTS)
    suspend fun allDocuments(): List<DocumentAccountRefs>

    @Query(AccountLinkSql.DOCUMENTS + " WHERE rowId IN (:rowIds)")
    suspend fun documents(rowIds: List<Long>): List<DocumentAccountRefs>

    @Query(AccountLinkSql.LEGS)
    suspend fun allLegs(): List<LegAccountRef>

    @Query(AccountLinkSql.LEGS + " WHERE l.transactionId IN (:rowIds)")
    suspend fun legs(rowIds: List<Long>): List<LegAccountRef>

    @Query(AccountLinkSql.SET_DOCUMENT)
    suspend fun setDocumentLinks(
        rowId: Long,
        accountId: String?,
        destinationAccountId: String?,
        categoryId: String?,
        feeAccountId: String?,
        checkLinkedBankId: String?,
    )

    @Query(AccountLinkSql.SET_LEG)
    suspend fun setLegLink(rowId: Long, accountId: String?)

    @Query(AccountLinkSql.RENAME_ACCOUNT)
    suspend fun renameAccountField(id: String, name: String)

    @Query(AccountLinkSql.RENAME_DESTINATION)
    suspend fun renameDestinationField(id: String, name: String)

    @Query(AccountLinkSql.RENAME_CATEGORY)
    suspend fun renameCategoryField(id: String, name: String)

    @Query(AccountLinkSql.RENAME_FEE_ACCOUNT)
    suspend fun renameFeeAccountField(id: String, name: String)

    @Query(AccountLinkSql.RENAME_CHECK_LINKED_BANK)
    suspend fun renameCheckLinkedBankField(id: String, name: String)

    @Query(AccountLinkSql.RENAME_LEGS)
    suspend fun renameLegs(id: String, name: String)

    @Query(AccountLinkSql.COMPOUND_LINKED_TO)
    suspend fun compoundDocumentsLinkedTo(id: String): List<TransactionEntity>

    @Query(AccountLinkSql.LEGS_OF)
    suspend fun legsOf(transactionId: Long): List<TransactionLegEntity>

    @Query(AccountLinkSql.SET_COMPOUND_LABELS)
    suspend fun setCompoundLabels(rowId: Long, account: String?, destinationAccount: String?)

    // ── B156 ──

    @Query(AccountLinkSql.RENAME_AUTO_TITLE_CATEGORY)
    suspend fun renameAutoTitleCategory(id: String, name: String)

    @Query(AccountLinkSql.RENAME_AUTO_TITLE_TRANSFER)
    suspend fun renameAutoTitleTransfer(id: String, name: String)

    @Query(AccountLinkSql.SET_COMPOUND_LABELS_AND_TITLE)
    suspend fun setCompoundLabelsAndTitle(rowId: Long, account: String?, destinationAccount: String?, title: String?)

    @Query(AccountLinkSql.SIDE_LINKS)
    suspend fun sideLinks(): List<SideLinkRow>

    @Query(AccountLinkSql.SET_BUDGET_CATEGORY)
    suspend fun setBudgetCategory(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_RECURRING_CATEGORY)
    suspend fun setRecurringCategory(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_RECURRING_FROM)
    suspend fun setRecurringFrom(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_RECURRING_TO)
    suspend fun setRecurringTo(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_SHORTCUT_FROM)
    suspend fun setShortcutFrom(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_SHORTCUT_TO)
    suspend fun setShortcutTo(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_LOAN_DESTINATION)
    suspend fun setLoanDestination(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_LOAN_DOWN_PAYMENT)
    suspend fun setLoanDownPayment(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_LOAN_LOTTERY)
    suspend fun setLoanLottery(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_LOAN_UPFRONT_FEE)
    suspend fun setLoanUpfrontFee(rowId: Long, id: String?)

    @Query(AccountLinkSql.SET_INSTALLMENT_PAID_FROM)
    suspend fun setInstallmentPaidFrom(rowId: Long, id: String?)

    @Query(AccountLinkSql.RENAME_BUDGETS)
    suspend fun renameBudgets(id: String, name: String)

    @Query(AccountLinkSql.RENAME_RECURRING)
    suspend fun renameRecurring(id: String, name: String)

    @Query(AccountLinkSql.RENAME_SHORTCUTS)
    suspend fun renameShortcuts(id: String, name: String)

    @Query(AccountLinkSql.RENAME_LOANS)
    suspend fun renameLoans(id: String, name: String)

    @Query(AccountLinkSql.RENAME_INSTALLMENTS)
    suspend fun renameInstallments(id: String, name: String)

    @Query(AccountLinkSql.ARCHIVES)
    suspend fun archives(): List<ArchiveLinkRow>

    @Query(AccountLinkSql.SET_ARCHIVE_LINKS)
    suspend fun setArchiveLinks(rowId: Long, linksJson: String?)

    @Query(AccountLinkSql.SET_ARCHIVE)
    suspend fun setArchive(rowId: Long, transactionsJson: String?, linksJson: String?)
}
