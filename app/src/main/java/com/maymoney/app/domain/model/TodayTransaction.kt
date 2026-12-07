package com.maymoney.app.domain.model

/**
 * یک ردیف «هزینه‌های امروز» یا «درآمدهای امروز» خانه (کامپوننت `w9` با اسکریپت‌های 150 و 208).
 * برچسب‌ها همان رشته‌هایی‌اند که WebView نشان می‌دهد (با جایگزین‌های JS مثل «حساب مبدأ»).
 */
data class TodayTransaction(
    /** ترتیب سند در آرایهٔ اصلی JS (برای باز کردن سند). */
    val position: Int,
    /** `j.title` (null یعنی متن خالی). */
    val title: String?,
    /** حسابی که دیده می‌شود: هزینه `account || "حساب مبدأ"`، درآمد `account || "حساب واریز"`. */
    val accountLabel: String,
    /** سرفصل (پنهان در WebView ولی کلید تصویر): `category || destinationAccount || "سرفصل …"`. */
    val categoryLabel: String,
    /** `picture` سرفصل هم‌نام در `accounts_v5` (اسکریپت 150)؛ null یعنی آیکون پیش‌فرض. */
    val categoryPicture: String?,
    /** `j.amount`؛ null یعنی نبود/نامعتبر (نمایش «۰»). */
    val amount: Long?,
    /** `j.feeAmount` اگر truthy باشد (خط «کارمزد»)، وگرنه null. */
    val feeAmount: Long?,
    /** متن شمارهٔ «عطف به #» اگر سند برگشتی است (ممکن است خالی باشد)، وگرنه null. */
    val reversalOf: String?,
    /** نشان «اصلاح‌شده» (`reversedByDocNumber` truthy). */
    val corrected: Boolean,
    /** ردیف هزینه‌ای که اسکریپت 208 به‌خاطر چک برگشتی/لغوشده پنهان می‌کند (هنوز در DOM هست). */
    val hiddenByCanceledCheck: Boolean,
)
