package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.domain.model.LinkedDocumentNotice

/**
 * وضعیت فرم ثبت سند ساده (۵د، آزمایشی، فقط پیش‌نمایش debug). [picker] انتخابگر باز: ۰ هیچ، ۱ ردیف اول، ۲ ردیف دوم؛ محتوای آن در [pickerState].
 * [errors] فقط پس از اولین «ثبت» نشان داده می‌شود ([showErrors])، مثل `gt` در WebView.
 */
data class AddTransactionUiState(
    val type: String = "expense",
    val title: String = "ثبت پرداخت",
    val subtitle: String = "ثبت هزینه‌ها و مبالغ پرداختی",
    val documentBadge: String = "",
    val dateRaw: String = "",
    val dateLabel: String = "",
    val canGoNext: Boolean = false,
    val amountText: String = "",
    val currency: String = "ریال",
    val partyLabel: String = "پرداخت به:",
    val walletLabel: String = "از حساب:",
    val partyPlaceholder: String = "انتخاب سرفصل / شخص...",
    val walletPlaceholder: String = "انتخاب بانک یا صندوق...",
    val partyName: String? = null,
    val walletName: String? = null,
    /** C-2: نماد حساب انتخاب‌شده (`I.picture`، `text-lg`) کنار نام در دکمه؛ دکمهٔ پر بی فلش است (067). */
    val partyPicture: String? = null,
    val walletPicture: String? = null,
    val picker: Int = 0,
    /** انتخابگر درختی باز (۵ه-۱)؛ null یعنی بسته. */
    val pickerState: AccountPickerUiState? = null,
    val description: String = "",
    val feeApplies: Boolean = true,
    val feeEnabled: Boolean = false,
    val feeText: String = "",
    val submitLabel: String = "ثبت سند هزینه",
    val errors: List<String> = emptyList(),
    val showErrors: Boolean = false,
    /**
     * متن خطای درون‌فیلد WebView برای هر فیلد (`amount`، `party`، `wallet`، `fee`)؛ [AddTransactionFormatter.inlineErrors] از
     * همان خطاهای [errors] می‌سازد. فقط با [showErrors] دیده می‌شود.
     */
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
    val busy: Boolean = false,
    /** صفحه‌کلید مبلغ باز (۵ه-۳)؛ null یعنی بسته. */
    val keypad: AmountKeypadUiState? = null,
    /** مقدار خام `hesabno:theme` (فقط `"light"` روشن است). */
    val themeRaw: String? = null,
    /** انتخابگر تاریخ باز (۵ه-۳ب)؛ null یعنی بسته. */
    val datePicker: DatePickerUiState? = null,
    /** فاز C (C-1): فرم ویرایش سند موجود (سربرگ «ویرایش …» با دکمهٔ حذف، زبانهٔ مرکب قفل). */
    val editing: Boolean = false,
    /** پنجرهٔ تأیید حذف باز؛ null یعنی بسته. */
    val deleteConfirm: TransactionDeleteConfirmUi? = null,
    /** پنجرهٔ قفل اسناد مرتبط 201 («این سند، سند پیوست دارد»)؛ null یعنی بسته. */
    val notice: LinkedDocumentNotice? = null,
    /** سند ویرایش‌شده حذف شد (میزبان فرم را می‌بندد). */
    val deleted: Boolean = false,
    /**
     * فاز C (C-1b): پیام کوتاه پس از ثبت/ویرایش/حذف (`Pe`/`__hesabnoToast`)؛ میزبان آن را برمی‌دارد ([AddTransactionViewModel.consumeToast])
     * و پس از بستن فرم روی صفحهٔ مبدأ نشان می‌دهد.
     */
    val toast: com.maymoney.app.ui.feature.transactions.TransactionToastUi? = null,
    /** فاز C (C-2): برچسب زبانهٔ مرکب (null برای انتقال). */
    val compoundLabel: String? = "پرداخت مرکب",
    /** زبانهٔ «پرداخت مرکب/دریافت مرکب» فعال است. */
    val compoundOn: Boolean = false,
    /**
     * زبانهٔ مقابل قفل است (`data-hesabno-tx-edit-mode-locked`، `opacity .38`): ویرایش سند غیراصلاحی نوع سند (ساده/مرکب) را
     * نگه می‌دارد.
     */
    val modeLocked: Boolean = false,
    /** فرم سند مرکب (فقط وقتی [compoundOn]). */
    val compound: CompoundFormUi? = null,
    /** «گزینه‌ها و امکانات بیشتر». */
    val more: MoreOptionsUi = MoreOptionsUi(),
    /** «تصویر فیش / سند پیوست». */
    val attachment: AttachmentUi = AttachmentUi(),
    /** فرم «ثبت سند اصلاحی» (`f.isReversal`)؛ null برای فرم عادی. */
    val correction: CorrectionFormUi? = null,
    /** فاز C (C-4b): روش سند (`normal` / `check`)؛ زبانهٔ «چک صیادی» فقط برای دریافت/پرداخت ساده. */
    val method: String = "normal",
    /** زبانهٔ روش مقابل قفل (فرم ویرایش، `data-hesabno-tx-edit-mode-locked`). */
    val methodLocked: Boolean = false,
    /** بخش «مشخصات چک صیادی» (فقط با روش `check`). */
    val check: CheckFormUi? = null,
)
