package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.local.query.BalanceBucketRow
import com.maymoney.app.data.local.query.CompoundSignatureRow
import com.maymoney.app.data.local.query.LedgerSql
import com.maymoney.app.data.local.query.LegSumRow
import com.maymoney.app.data.local.query.SplitBucketRow
import com.maymoney.app.domain.model.CompoundDocumentSignature
import com.maymoney.app.domain.model.CompoundLegSum
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerDocumentBucket

/** نگاشت سطرهای تجمیعی SQL به مدل‌های دامنهٔ دفترکل؛ هیچ قاعده‌ای تفسیر نمی‌شود. */
object LedgerAggregateMapper {
    private fun signature(
        date: String? = null,
        type: String?,
        method: String? = null,
        category: String?,
        account: String? = null,
        destinationAccount: String? = null,
        feeAccount: String? = null,
        amount: Long?,
        feeAmount: Long,
        isCompound: Boolean = false,
        isReversal: Boolean,
        hasCheck: Boolean,
        checkStatus: String?,
        checkLinkedBank: String? = null,
        checkDebtCanceled: Boolean?,
        isRefundReceipt: Boolean = false,
        refundCategoryGroup: String? = null,
        reversalOfDocNumber: String? = null,
        reversalOfDocNumberIsNumber: Boolean? = null,
        accountId: String? = null,
        categoryId: String? = null,
        destinationAccountId: String? = null,
        feeAccountId: String? = null,
        checkLinkedBankId: String? = null,
    ) = LedgerDocument(
        position = -1, id = null, documentNumber = null, date = date, type = type, method = method, title = null,
        description = null, category = category, account = account, destinationAccount = destinationAccount,
        feeAccount = feeAccount, amount = amount ?: 0L, feeAmount = feeAmount, isCompound = isCompound,
        isReversal = isReversal, isRefundReceipt = isRefundReceipt, refundCategoryGroup = refundCategoryGroup,
        reversalOfDocNumber = legacyIdOf(reversalOfDocNumber, reversalOfDocNumberIsNumber), hasCheck = hasCheck,
        checkStatus = checkStatus, checkLinkedBank = checkLinkedBank, checkDebtCanceled = checkDebtCanceled,
        sources = emptyList(), destinations = emptyList(),
        accountId = accountId, destinationAccountId = destinationAccountId, categoryId = categoryId, feeAccountId = feeAccountId,
        checkLinkedBankId = checkLinkedBankId,
    )

    fun balanceBucket(row: BalanceBucketRow) = LedgerDocumentBucket(
        document = signature(
            type = row.type, method = row.method, category = row.category, account = row.account,
            destinationAccount = row.destinationAccount, feeAccount = row.feeAccount, amount = row.amountSum,
            feeAmount = row.feeSum, isReversal = row.reversalFlag, hasCheck = row.hasCheck, checkStatus = row.checkStatus,
            checkLinkedBank = row.checkLinkedBank, checkDebtCanceled = row.checkDebtCanceled,
            accountId = row.accountId, categoryId = row.categoryId, destinationAccountId = row.destinationAccountId,
            feeAccountId = row.feeAccountId, checkLinkedBankId = row.checkLinkedBankId,
        ),
        documentCount = row.documentCount,
        missingAmountCount = row.missingAmountCount,
    )

    fun splitBucket(row: SplitBucketRow) = LedgerDocumentBucket(
        document = signature(
            date = row.date, type = row.type, category = row.category, amount = row.amountSum, feeAmount = row.feeSum,
            isCompound = row.compoundFlag, isReversal = row.reversalFlag, hasCheck = row.hasCheck,
            checkStatus = row.checkStatus, checkDebtCanceled = row.checkDebtCanceled, isRefundReceipt = row.refundFlag,
            refundCategoryGroup = row.refundCategoryGroup, reversalOfDocNumber = row.reversalOfDocNumber,
            reversalOfDocNumberIsNumber = row.reversalOfDocNumberIsNumber, categoryId = row.categoryId,
        ),
        documentCount = row.documentCount,
        missingAmountCount = row.missingAmountCount,
    )

    fun legSum(row: LegSumRow) = CompoundLegSum(
        account = row.account,
        isSource = row.side == TransactionLegEntity.SIDE_SOURCE,
        isReversal = row.reversalFlag,
        amount = row.amountSum ?: 0L,
        missingAmountCount = row.missingAmountCount,
        date = row.date,
        hasCheck = row.hasCheck,
        checkStatus = row.checkStatus,
        checkDebtCanceled = row.checkDebtCanceled,
        accountId = row.accountId,
    )

    /**
     * B156: نام و شناسهٔ اقلام از جفت‌های `legAccountIds` (همان ترتیب؛ قلم بی‌نام «» می‌شود و مثل پیش نادیده گرفته می‌شود)؛ اگر نبود
     * (سطر قدیمی آزمون) از `legAccounts`.
     */
    fun compoundSignature(row: CompoundSignatureRow): CompoundDocumentSignature {
        val pairs = row.legAccountIds?.split(LedgerSql.LEG_SEPARATOR)
        return CompoundDocumentSignature(
            legAccounts = pairs?.map { it.substringBefore(LedgerSql.LEG_ID_SEPARATOR) }
                ?: row.legAccounts?.split(LedgerSql.LEG_SEPARATOR).orEmpty(),
            isReversal = row.reversalFlag,
            feeAccountRef = row.feeAccountRef,
            positiveFeeSum = row.positiveFeeSum,
            documentCount = row.documentCount,
            legAccountIds = pairs?.map { it.substringAfter(LedgerSql.LEG_ID_SEPARATOR, "").ifEmpty { null } }.orEmpty(),
            feeAccountRefId = row.feeAccountRefId,
        )
    }
}
