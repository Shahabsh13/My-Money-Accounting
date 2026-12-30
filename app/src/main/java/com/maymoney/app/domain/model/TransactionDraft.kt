package com.maymoney.app.domain.model

/**
 * فرم ثبت سند ساده (غیرمرکب، بدون چک) مثل `Vq` در `067-inline.js`: [type] income/expense/transfer، [party] حساب ردیف
 * اول («دریافت از:»/«پرداخت به:»/«از حساب:»)، [wallet] حساب ردیف دوم («به حساب:»/«از حساب:»/«به حساب:»)،
 * [amount] و [feeAmount] ارقام ورودی (۰ یعنی خالی).
 *
 * فاز C (C-2): [compound] سند مرکب با ردیف‌های [sources]/[destinations] (`fe`)؛ [project]/[familyMember] («گزینه‌ها و امکانات بیشتر»،
 * `ne`/`Ee`) و [attachment] (مرجع `attref:` یا نام پیوست). null یعنی فرم این فیلد را تعیین نکرده (ویرایش: مقدار سند اصلی می‌ماند)؛
 * رشتهٔ خالی یعنی پاک شده.
 *
 * فاز C (C-4b): [method] روش سند (`_`: `normal` یا `check`) و [check] فیلدهای «مشخصات چک صیادی» (فقط با روش `check`).
 */
data class TransactionDraft(
    val type: String,
    val date: String?,
    val amount: Long,
    val party: Account?,
    val wallet: Account?,
    val description: String,
    val feeEnabled: Boolean,
    val feeAmount: Long,
    val compound: Boolean = false,
    val sources: List<CompoundLegDraft> = emptyList(),
    val destinations: List<CompoundLegDraft> = emptyList(),
    val project: String? = null,
    val familyMember: String? = null,
    val attachment: String? = null,
    val method: String = "normal",
    val check: CheckDraft? = null,
    /** B178: ساعت سند از پیامک بانکی (`HH:mm:ss`)؛ null ⇒ لحظهٔ ثبت (`lh`) مثل پیش. */
    val time: String? = null,
)
