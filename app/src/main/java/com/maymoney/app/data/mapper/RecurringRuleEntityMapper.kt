package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.RecurringRuleEntity
import com.maymoney.app.domain.model.RecurringRule

/** تبدیل سطر Room به مدل دامنه. */
fun RecurringRuleEntity.toDomain(): RecurringRule = RecurringRule(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    title = title,
    type = type,
    amount = amount,
    category = category,
    fromAccount = fromAccount,
    toAccount = toAccount,
    project = project,
    frequency = frequency,
    intervalValue = intervalValue,
    dayOfMonth = dayOfMonth,
    startDate = startDate,
    endDate = endDate,
    nextDueDate = nextDueDate,
    lastExecutionDate = lastExecutionDate,
    totalExecutions = totalExecutions,
    maxExecutions = maxExecutions,
    autoCreate = autoCreate,
    remindDaysBefore = remindDaysBefore,
    status = status,
    description = description,
    createdAt = createdAt,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun RecurringRule.toEntity(): RecurringRuleEntity = RecurringRuleEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    title = title,
    type = type,
    amount = amount,
    category = category,
    fromAccount = fromAccount,
    toAccount = toAccount,
    project = project,
    frequency = frequency,
    intervalValue = intervalValue,
    dayOfMonth = dayOfMonth,
    startDate = startDate,
    endDate = endDate,
    nextDueDate = nextDueDate,
    lastExecutionDate = lastExecutionDate,
    totalExecutions = totalExecutions,
    maxExecutions = maxExecutions,
    autoCreate = autoCreate,
    remindDaysBefore = remindDaysBefore,
    status = status,
    description = description,
    createdAt = createdAt,
    extraJson = extraJson,
)
