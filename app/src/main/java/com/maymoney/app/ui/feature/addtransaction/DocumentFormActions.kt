package com.maymoney.app.ui.feature.addtransaction

/**
 * کنش‌های بخش‌های فاز C (C-2) فرم سند ([AddTransactionScreen])؛ [AddTransactionViewModel] آن‌ها را اجرا می‌کند. `source` یعنی بخش
 * مبدأ فرم سند مرکب، `index` ردیف از صفر.
 */
data class DocumentFormActions(
    val onCompound: (Boolean) -> Unit = {},
    val onAddLeg: (Boolean) -> Unit = {},
    val onRemoveLeg: (Boolean, Int) -> Unit = { _, _ -> },
    val onLegPicker: (Boolean, Int) -> Unit = { _, _ -> },
    val onLegAmount: (Boolean, Int) -> Unit = { _, _ -> },
    val onToggleMore: () -> Unit = {},
    val onToggleAlwaysOpen: () -> Unit = {},
    /** `project`/`member` باز، null بستن برگه. */
    val onOptionSheet: (String?) -> Unit = {},
    /** انتخاب در برگهٔ باز؛ خالی یعنی «بدون …». */
    val onChooseOption: (String) -> Unit = {},
    val onToggleShortcut: () -> Unit = {},
    val onShortcutName: (String) -> Unit = {},
    /** «انتخاب تصویر»: میزبان انتخابگر تصویر سیستم را باز می‌کند. */
    val onPickAttachment: () -> Unit = {},
    val onRemoveAttachment: () -> Unit = {},
    val onViewer: (Boolean) -> Unit = {},
    /** زبانهٔ «اصلاح سند» (false) / «برگشت وجه» (true). */
    val onCorrectionMode: (Boolean) -> Unit = {},
    val onRefundAmount: () -> Unit = {},
    val onRefundDescription: (String) -> Unit = {},
    val onSaveRefund: () -> Unit = {},
    // ── فاز C (C-4b): روش «چک صیادی» ──
    /** زبانهٔ روش: `normal` / `check`. */
    val onMethod: (String) -> Unit = {},
    /** ردیف سررسید: روز قبل/بعد و انتخابگر تقویمی (`allowFuture`). */
    val onDuePrevious: () -> Unit = {},
    val onDueNext: () -> Unit = {},
    val onDuePicker: () -> Unit = {},
    /** «+N ماه» (`lr(Rt(), N)`). */
    val onQuickDue: (Int) -> Unit = {},
    val onCheckNumber: (String) -> Unit = {},
    val onSayadiId: (String) -> Unit = {},
    val onIssuerBank: (String) -> Unit = {},
    /** «حساب بانکی صاحب دسته‌چک» (انتخابگر فقط بانک). */
    val onCheckBank: () -> Unit = {},
)
