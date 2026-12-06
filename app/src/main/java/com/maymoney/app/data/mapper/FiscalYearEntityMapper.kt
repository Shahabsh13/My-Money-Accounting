package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.domain.model.FiscalYear

/** تبدیل سطر Room به مدل دامنه. */
fun FiscalYearEntity.toDomain(): FiscalYear = FiscalYear(
    position = position,
    id = legacyIdOf(jsId, jsIdIsNumber),
    title = title,
    startDate = startDate,
    endDate = endDate,
    isClosed = isClosed,
    status = status,
    previousFiscalYearId = legacyIdOf(previousFiscalYearId, previousFiscalYearIdIsNumber),
    closedBy = closedBy,
    closingDocNumber = legacyIdOf(closingDocNumber, closingDocNumberIsNumber),
    summaryJson = summaryJson,
    archivedTransactionsJson = archivedTransactionsJson,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun FiscalYear.toEntity(): FiscalYearEntity = FiscalYearEntity(
    position = position,
    jsId = id?.text,
    jsIdIsNumber = id?.isNumber,
    title = title,
    startDate = startDate,
    endDate = endDate,
    isClosed = isClosed,
    status = status,
    previousFiscalYearId = previousFiscalYearId?.text,
    previousFiscalYearIdIsNumber = previousFiscalYearId?.isNumber,
    closedBy = closedBy,
    closingDocNumber = closingDocNumber?.text,
    closingDocNumberIsNumber = closingDocNumber?.isNumber,
    summaryJson = summaryJson,
    archivedTransactionsJson = archivedTransactionsJson,
    extraJson = extraJson,
)
