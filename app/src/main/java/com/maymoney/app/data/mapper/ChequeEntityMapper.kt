package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.ChequeEntity
import com.maymoney.app.domain.model.Cheque

/** تبدیل سطر Room به مدل دامنه. */
fun ChequeEntity.toDomain(): Cheque = Cheque(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    type = type,
    sayadNumber = sayadNumber,
    checkNumber = checkNumber,
    person = person,
    issuer = issuer,
    bank = bank,
    amount = amount,
    dueDate = dueDate,
    status = status,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun Cheque.toEntity(): ChequeEntity = ChequeEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    type = type,
    sayadNumber = sayadNumber,
    checkNumber = checkNumber,
    person = person,
    issuer = issuer,
    bank = bank,
    amount = amount,
    dueDate = dueDate,
    status = status,
    extraJson = extraJson,
)
