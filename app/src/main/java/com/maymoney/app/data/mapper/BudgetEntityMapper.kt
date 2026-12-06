package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.BudgetEntity
import com.maymoney.app.domain.model.Budget

/** تبدیل سطر Room به مدل دامنه. */
fun BudgetEntity.toDomain(): Budget = Budget(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    title = title,
    category = category,
    period = period,
    periodYear = periodYear,
    periodMonth = periodMonth,
    periodLabel = periodLabel,
    limitAmount = limitAmount,
    alertThresholdPercent = alertThresholdPercent,
    rollover = rollover,
    notes = notes,
    status = status,
    createdAt = createdAt,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun Budget.toEntity(): BudgetEntity = BudgetEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    title = title,
    category = category,
    period = period,
    periodYear = periodYear,
    periodMonth = periodMonth,
    periodLabel = periodLabel,
    limitAmount = limitAmount,
    alertThresholdPercent = alertThresholdPercent,
    rollover = rollover,
    notes = notes,
    status = status,
    createdAt = createdAt,
    extraJson = extraJson,
)
