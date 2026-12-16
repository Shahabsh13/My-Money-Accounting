package com.maymoney.app.ui.feature.reports

/**
 * یک سند در فهرست «تراکنش‌های «X»» (لایهٔ 121): [dateHeading] سرگروه تاریخ (فقط وقتی با ردیف قبل فرق دارد)، نام حساب، نشان
 * (لوگوی بانک [logo] یا شکلک [glyph])، مبلغ، [invalidAmount] برای نشان ⚠ «مبلغ نامعتبر» (تصمیم ۷ بند ۹) و توضیح.
 * [position] جای سند در `hesabno:transactions` (لمس ردیف در فاز A وصل نیست).
 */
class ReportDrillDownRowUi(
    val position: Int,
    val dateHeading: String?,
    val bank: String,
    val logo: ByteArray?,
    val glyph: String,
    val amountText: String,
    val invalidAmount: Boolean,
    val description: String,
) {
    override fun equals(other: Any?): Boolean =
        other is ReportDrillDownRowUi && other.position == position && other.dateHeading == dateHeading && other.bank == bank &&
            other.logo.contentEquals(logo) && other.glyph == glyph && other.amountText == amountText &&
            other.invalidAmount == invalidAmount && other.description == description

    override fun hashCode(): Int = listOf(position, dateHeading, bank, glyph, amountText, invalidAmount, description).hashCode()
}
