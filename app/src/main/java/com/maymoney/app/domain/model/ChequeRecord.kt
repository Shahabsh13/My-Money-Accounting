package com.maymoney.app.domain.model

/**
 * سند دارای شیء `check` (هر روشی) با فیلدهایی که صفحهٔ «مدیریت چک‌ها» (`B9` و اسکریپت‌های 140/143) می‌خواند.
 *
 * فیلدهای `resolutionAccount` تا `correctionDescription` از کلیدهای اضافهٔ شیء چک می‌آیند (ستون ندارند)؛ لایهٔ داده
 * آن‌ها را با همان تبدیل‌های JS پر می‌کند: متن‌ها `clean(String(v || ""))` (خالی = null) و `returnedWithCorrection`
 * فقط وقتی `=== true` است.
 */
data class ChequeRecord(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val title: String?,
    val type: String?,
    val method: String?,
    val amount: Long?,
    val date: String?,
    val account: String?,
    val reversedByDocNumber: LegacyId?,
    val check: EmbeddedCheck,
    val resolutionAccount: String?,
    val returnedWithCorrection: Boolean,
    val debtCanceledDate: String?,
    val correctionDate: String?,
    val debtCanceledDescription: String?,
    val correctionDescription: String?,
)
