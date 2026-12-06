package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.InstallmentEntity
import com.maymoney.app.domain.model.Installment

/** تبدیل سطر Room به مدل دامنه. */
fun InstallmentEntity.toDomain(): Installment = Installment(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    loanId = legacyIdOf(loanId, loanIdIsNumber),
    loanName = loanName,
    loanType = loanType,
    installmentNumber = installmentNumber,
    totalInstallments = totalInstallments,
    amount = amount,
    dueDate = dueDate,
    status = status,
    paidDate = paidDate,
    paidFromAccount = paidFromAccount,
    transactionId = legacyIdOf(transactionId, transactionIdIsNumber),
    notes = notes,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun Installment.toEntity(): InstallmentEntity = InstallmentEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    loanId = loanId?.text,
    loanIdIsNumber = loanId?.isNumber,
    loanName = loanName,
    loanType = loanType,
    installmentNumber = installmentNumber,
    totalInstallments = totalInstallments,
    amount = amount,
    dueDate = dueDate,
    status = status,
    paidDate = paidDate,
    paidFromAccount = paidFromAccount,
    transactionId = transactionId?.text,
    transactionIdIsNumber = transactionId?.isNumber,
    notes = notes,
    extraJson = extraJson,
)
