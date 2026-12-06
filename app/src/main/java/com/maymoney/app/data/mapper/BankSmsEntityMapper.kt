package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.BankSmsEntity
import com.maymoney.app.domain.model.BankSms

/** تبدیل سطر Room به مدل دامنه. */
fun BankSmsEntity.toDomain(): BankSms = BankSms(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    rawText = rawText,
    type = type,
    amount = amount,
    bankName = bankName,
    balance = balance,
    accountNumber = accountNumber,
    description = description,
    receivedAt = receivedAt,
    date = date,
    isRegistered = isRegistered,
    registeredDocNumber = legacyIdOf(registeredDocNumber, registeredDocNumberIsNumber),
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun BankSms.toEntity(): BankSmsEntity = BankSmsEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    rawText = rawText,
    type = type,
    amount = amount,
    bankName = bankName,
    balance = balance,
    accountNumber = accountNumber,
    description = description,
    receivedAt = receivedAt,
    date = date,
    isRegistered = isRegistered,
    registeredDocNumber = registeredDocNumber?.text,
    registeredDocNumberIsNumber = registeredDocNumber?.isNumber,
    extraJson = extraJson,
)
