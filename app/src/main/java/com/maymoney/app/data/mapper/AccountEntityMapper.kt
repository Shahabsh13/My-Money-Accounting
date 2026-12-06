package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.AccountEntity
import com.maymoney.app.domain.model.Account

/** تبدیل سطر Room به مدل دامنه. */
fun AccountEntity.toDomain(): Account = Account(
    sourceKey = sourceKey,
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    group = group,
    code = code,
    name = name,
    picture = picture,
    parentId = legacyIdOf(parentId, parentIdIsNumber),
    active = active,
    pinned = pinned,
    system = system,
    locked = locked,
    initialBalance = initialBalance,
    nature = nature,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun Account.toEntity(): AccountEntity = AccountEntity(
    sourceKey = sourceKey,
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    group = group,
    code = code,
    name = name,
    picture = picture,
    parentId = parentId?.text,
    parentIdIsNumber = parentId?.isNumber,
    active = active,
    pinned = pinned,
    system = system,
    locked = locked,
    initialBalance = initialBalance,
    nature = nature,
    extraJson = extraJson,
)
