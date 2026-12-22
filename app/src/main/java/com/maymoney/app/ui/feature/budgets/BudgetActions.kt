package com.maymoney.app.ui.feature.budgets

/**
 * لمس‌های صفحهٔ «بودجه‌بندی هوشمند» و فرم آن (فاز C، C-6). هر لمس فقط ViewModel را صدا می‌زند؛ نوشتن فقط در پایگاه پیش‌نمایش
 * Native. [onAddExpense] «ثبت هزینه در این سرفصل» (جای کارت در آرایه).
 */
data class BudgetActions(
    val onAdd: () -> Unit = {},
    val onEdit: (Int) -> Unit = {},
    val onDelete: (Int) -> Unit = {},
    val onAddExpense: (Int) -> Unit = {},
    val onOpenModel: () -> Unit = {},
    val onCloseModel: () -> Unit = {},
    val onApplyModel: () -> Unit = {},
    val onCloseForm: () -> Unit = {},
    val onSuggestion: (Int) -> Unit = {},
    val onTitle: (String) -> Unit = {},
    val onOpenPicker: () -> Unit = {},
    val onOpenKeypad: () -> Unit = {},
    val onPeriod: (String) -> Unit = {},
    val onMonth: (String) -> Unit = {},
    val onYear: (String) -> Unit = {},
    val onThreshold: (Long) -> Unit = {},
    val onRollover: (Boolean) -> Unit = {},
    val onNotes: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
    // انتخابگر سرفصل (`Mr` با گزینهٔ ویژه).
    val onPickerTab: (String) -> Unit = {},
    val onPickerSearch: (String) -> Unit = {},
    val onPickerToggle: (Int) -> Unit = {},
    val onPickerChoose: (Int) -> Unit = {},
    val onPickerSpecial: () -> Unit = {},
    val onClosePicker: () -> Unit = {},
    // صفحه‌کلید مبلغ (214).
    val onKeypadDigits: (String) -> Unit = {},
    val onKeypadBackspace: () -> Unit = {},
    val onKeypadClear: () -> Unit = {},
    val onKeypadConfirm: () -> Unit = {},
    val onKeypadClose: () -> Unit = {},
)
