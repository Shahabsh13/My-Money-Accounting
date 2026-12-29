package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.AccountLinkSql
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
}
