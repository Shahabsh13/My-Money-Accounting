package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.Transaction

/**
 * تبدیل سطر Room به مدل دامنه. [legs] ردیف‌های همین سند در `transaction_legs` است؛ وقتی شمارندهٔ ردیف یک طرف
 * غیر null باشد، آرایهٔ JSON آن طرف از همین سطرها بازسازی می‌شود.
 */
fun TransactionEntity.toDomain(legs: List<TransactionLegEntity> = emptyList()): Transaction = Transaction(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    documentNumber = legacyIdOf(documentNumber, documentNumberIsNumber),
    title = title,
    category = category,
    amount = amount,
    date = date,
    time = time,
    type = type,
    method = method,
    account = account,
    destinationAccount = destinationAccount,
    project = project,
    familyMember = familyMember,
    notes = notes,
    description = description,
    hasManualDescription = hasManualDescription,
    attachment = attachment,
    isCompound = isCompound,
    compoundSourcesJson = if (compoundSourcesLegCount != null) {
        TransactionLegMapper.toJson(legs.filter { it.side == TransactionLegEntity.SIDE_SOURCE })
    } else {
        compoundSourcesJson
    },
    compoundDestinationsJson = if (compoundDestinationsLegCount != null) {
        TransactionLegMapper.toJson(legs.filter { it.side == TransactionLegEntity.SIDE_DESTINATION })
    } else {
        compoundDestinationsJson
    },
    isReversal = isReversal,
    reversalOfDocNumber = legacyIdOf(reversalOfDocNumber, reversalOfDocNumberIsNumber),
    reversedByDocNumber = legacyIdOf(reversedByDocNumber, reversedByDocNumberIsNumber),
    feeAmount = feeAmount,
    feeAccount = feeAccount,
    isRefundReceipt = isRefundReceipt,
    refundCategoryGroup = refundCategoryGroup,
    check = if (hasCheck) {
        EmbeddedCheck(
            number = checkNumber,
            sayadiId = checkSayadiId,
            dueDate = checkDueDate,
            bank = checkBank,
            linkedBank = checkLinkedBank,
            status = checkStatus,
            debtCanceled = checkDebtCanceled,
            extraJson = checkExtraJson,
        )
    } else {
        null
    },
    extraJson = extraJson,
)

/**
 * تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). آرایه‌های تفکیک‌پذیر سند مرکب در این سطر
 * نمی‌مانند و با [toLegEntities] در جدول ردیف‌ها نوشته می‌شوند.
 */
fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    documentNumber = documentNumber?.text,
    documentNumberIsNumber = documentNumber?.isNumber,
    title = title,
    category = category,
    amount = amount,
    date = date,
    time = time,
    type = type,
    method = method,
    account = account,
    destinationAccount = destinationAccount,
    project = project,
    familyMember = familyMember,
    notes = notes,
    description = description,
    hasManualDescription = hasManualDescription,
    attachment = attachment,
    isCompound = isCompound,
    compoundSourcesJson = compoundSourcesJson.takeIf { TransactionLegMapper.countOf(it) == null },
    compoundDestinationsJson = compoundDestinationsJson.takeIf { TransactionLegMapper.countOf(it) == null },
    compoundSourcesLegCount = TransactionLegMapper.countOf(compoundSourcesJson),
    compoundDestinationsLegCount = TransactionLegMapper.countOf(compoundDestinationsJson),
    isReversal = isReversal,
    reversalOfDocNumber = reversalOfDocNumber?.text,
    reversalOfDocNumberIsNumber = reversalOfDocNumber?.isNumber,
    reversedByDocNumber = reversedByDocNumber?.text,
    reversedByDocNumberIsNumber = reversedByDocNumber?.isNumber,
    feeAmount = feeAmount,
    feeAccount = feeAccount,
    isRefundReceipt = isRefundReceipt,
    refundCategoryGroup = refundCategoryGroup,
    hasCheck = check != null,
    checkNumber = check?.number,
    checkSayadiId = check?.sayadiId,
    checkDueDate = check?.dueDate,
    checkBank = check?.bank,
    checkLinkedBank = check?.linkedBank,
    checkStatus = check?.status,
    checkDebtCanceled = check?.debtCanceled,
    checkExtraJson = check?.extraJson,
    extraJson = extraJson,
)

/** سطرهای `transaction_legs` این سند برای سطر والد با [transactionRowId]. */
fun Transaction.toLegEntities(transactionRowId: Long): List<TransactionLegEntity> =
    TransactionLegMapper.toEntities(compoundSourcesJson, TransactionLegEntity.SIDE_SOURCE, transactionRowId) +
        TransactionLegMapper.toEntities(compoundDestinationsJson, TransactionLegEntity.SIDE_DESTINATION, transactionRowId)
