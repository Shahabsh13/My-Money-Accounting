package com.maymoney.app.domain.model

/**
 * یک کارت صفحهٔ «مدیریت چک‌ها» پس از `B9` و لایه‌های 115/138/140/143/069، فقط-خواندنی.
 *
 * @property income `type === "income"` (آیکون سبز و «+» مبلغ).
 * @property cardKey کلید رنگ کارت (138، بر پایهٔ متن کارت)؛ null یعنی رنگ پیش‌فرض.
 * @property displayKey کلید «وضعیت چک: …» (140). در پایین کارت فقط وقتی [pendingConfirmLabel] null است دیده می‌شود؛
 *   برای کارت دارای [bannerText] داخل همان بنر هم نشان داده می‌شود.
 * @property amountSign `"+ "` برای دریافتی و خالی برای پرداختی (140 علامت «−» را حذف می‌کند).
 * @property numberText `te(check.number)`.
 * @property dueText `te(check.dueDate)`.
 * @property bankLogoKey نام کوتاه بانک وقتی متن حساب دقیقاً «بانک X» است (069)؛ وجود لوگو را use case بررسی می‌کند.
 * @property sayadiText «شناسه صیاد: …» یا null.
 * @property metaChip «خوابیده در بانک» که 115 به ردیف بالا منتقل می‌کند (فقط `in_bank`).
 * @property resolutionText یادداشت آبی 140 (حساب جایگزین/پرداخت جایگزین/لغو معامله).
 * @property resolutionButton دکمهٔ «تسویه یا لغو مانده» در همان یادداشت.
 * @property correctionText یادداشت قرمز 140 (چک پرداختی برگشتی/مسترد یا اصلاحیهٔ قدیمی).
 * @property bannerText پیام قفل 143 برای چک دارای `resolutionAccount` (بالای کارت، با «وضعیت چک»).
 * @property pendingConfirmLabel متن دکمهٔ سبز چک در انتظار (`received`/`issued`)؛ null برای بقیه.
 */
data class ChequeCard(
    val position: Int,
    val title: String,
    val income: Boolean,
    val cardKey: ChequeStatusKey?,
    val displayKey: ChequeStatusKey,
    val amount: Long?,
    val amountSign: String,
    val numberText: String,
    val dueText: String,
    val accountLabel: String,
    val accountValue: String,
    val bankLogoKey: String?,
    val sayadiText: String?,
    val metaChip: String?,
    val resolutionText: String?,
    val resolutionButton: Boolean,
    val correctionText: String?,
    val bannerText: String?,
    val pendingConfirmLabel: String?,
)
