package com.maymoney.app.domain.model

/**
 * یک سند ماه جاری برای پنجرهٔ «هزینه‌ها و درآمدها» خانه (`D9` در 067 + اسکریپت 152)، با همهٔ آنچه ردیف هر دو زبانه لازم دارد.
 *
 * @property position ترتیب سند در آرایهٔ اصلی (لمس ردیف ⇒ ویرایش سند، `onEditTransaction`).
 * @property title `V.title` خام (خالی ⇒ نام سرفصل جایگزین `D9`).
 * @property isToday `St(date).replace(/-/g,"/") === Rt()`؛ همهٔ ورودی‌ها در ماه جاری‌اند (`startsWith("YYYY/MM")`).
 * @property expenseAmount `Cs(V).expense` (NaN ⇒ ۰، در WebView `NaN > 0` نادرست است)؛ [incomeAmount] همان برای درآمد.
 * @property expenseAccounts نام حساب‌های سند مرکب در زبانهٔ هزینه (`compoundSources` با مبلغ ≠ ۰، بی تکرار، وگرنه `account`)؛
 *   [incomeAccounts] همان در زبانهٔ درآمد (`compoundDestinations`، وگرنه `destinationAccount || account`).
 * @property manualDescription متن کادر «توضیحات:» (`manualDescriptionFor` اسکریپت 152)؛ خالی ⇒ بی کادر.
 * @property d9Footer `D9` پانویس می‌سازد (`description || project || isReversal`)؛ پانویس 152 بی برچسب پنهان می‌ماند ولی
 *   فاصلهٔ `space-y-1` ردیف‌های پیش از خود را نگه می‌دارد.
 * @property expensePicture/incomePicture `picture` سرفصل هم‌نام گروه همان زبانه (`iconFor` 152)؛ null ⇒ نقطهٔ رنگی `D9`.
 * @property accountLogo لوگوی بانک اگر نام حساب دقیقاً «بانک X» است (`hesabno-bank-mark` اسکریپت 069).
 */
data class HomeBreakdownEntry(
    val position: Int,
    val title: String,
    val category: String?,
    val account: String?,
    val date: String?,
    val isToday: Boolean,
    val expenseAmount: Long,
    val incomeAmount: Long,
    val isCompound: Boolean,
    val expenseAccounts: List<String>,
    val incomeAccounts: List<String>,
    val manualDescription: String,
    val d9Footer: Boolean,
    val chips: List<HomeBreakdownChip>,
    val expensePicture: String?,
    val incomePicture: String?,
    val accountLogo: ByteArray?,
)
