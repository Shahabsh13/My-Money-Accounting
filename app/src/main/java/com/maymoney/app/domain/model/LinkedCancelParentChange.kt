package com.maymoney.app.domain.model

/**
 * پاک‌سازی یک سند اصلی هنگام لغو سند وابسته (`cancelLinkedDocument` اسکریپت 201).
 *
 * @property position ترتیب سند اصلی.
 * @property reversedByDocNumber مقدار نهایی `reversedByDocNumber` (null یعنی کلید حذف شد).
 * @property refund تغییر برگشت وجه، یا null وقتی دست نمی‌خورد.
 * @property restoredCheckAccount غیر null یعنی چک سند به «در جریان» برمی‌گردد (کلیدهای `debtCanceled*`، `returnedWithCorrection`،
 *   `correction*` حذف می‌شوند) و `account` این حساب سیستمی می‌شود («اسناد دریافتنی»/«اسناد پرداختنی»).
 */
data class LinkedCancelParentChange(
    val position: Int,
    val reversedByDocNumber: LegacyId?,
    val refund: LinkedCancelRefund?,
    val restoredCheckAccount: String?,
)
