package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.ShortcutEntity
import com.maymoney.app.domain.model.Shortcut

/** تبدیل سطر Room به مدل دامنه. */
fun ShortcutEntity.toDomain(): Shortcut = Shortcut(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    name = name,
    type = type,
    amount = amount,
    fromAccount = fromAccount,
    toAccount = toAccount,
    project = project,
    familyMember = familyMember,
    description = description,
    enabled = enabled,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun Shortcut.toEntity(): ShortcutEntity = ShortcutEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    name = name,
    type = type,
    amount = amount,
    fromAccount = fromAccount,
    toAccount = toAccount,
    project = project,
    familyMember = familyMember,
    description = description,
    enabled = enabled,
    extraJson = extraJson,
)
