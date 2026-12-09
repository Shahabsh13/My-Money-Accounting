package com.maymoney.app.domain.model

/**
 * سند «پرداخت جایگزین» چک برگشتی (`isCheckReplacementPayment === true`)؛ اسکریپت 140 آن را با
 * `relatedCheckDocNumber`/`relatedCheckId` به چک اصلی وصل می‌کند.
 *
 * @property relatedCheckDocNumber متن `String(v)` یا null.
 * @property amount `Number(amount) || 0`.
 */
data class ChequeReplacementPayment(
    val relatedCheckDocNumber: String?,
    val relatedCheckId: String?,
    val amount: Double,
)
