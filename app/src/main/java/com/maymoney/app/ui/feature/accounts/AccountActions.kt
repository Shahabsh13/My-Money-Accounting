package com.maymoney.app.ui.feature.accounts

/**
 * کنش‌های نوشتن صفحهٔ «سرفصل حساب‌ها» (فاز C، C-3). پیش‌فرض همه هیچ‌کاری است تا آزمون‌های تصویری فقط-خواندنی قبلی همان صفحه
 * را بکشند.
 */
class AccountActions(
    val onPin: (Int) -> Unit = {},
    val onEdit: (Int) -> Unit = {},
    val onToggleActive: (Int) -> Unit = {},
    val onDelete: (Int) -> Unit = {},
    /** «افزودن …»: کلید سرگروه یا null برای سطح اول. */
    val onAdd: (Int?) -> Unit = {},
    val onDialogConfirm: () -> Unit = {},
    val onDialogDismiss: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onToastDone: () -> Unit = {},
    val onFormClose: () -> Unit = {},
    val onFormSubmit: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onIconCategory: (String) -> Unit = {},
    val onPicture: (String) -> Unit = {},
    val onOpenBankPicker: () -> Unit = {},
    val onBankSearch: (String) -> Unit = {},
    val onBankSelect: (String) -> Unit = {},
    val onBankPickerClose: () -> Unit = {},
    val onAccountNumber: (String) -> Unit = {},
    val onTitle: (String) -> Unit = {},
    val onBranch: (String) -> Unit = {},
    val onCardNumber: (String) -> Unit = {},
    val onSheba: (String) -> Unit = {},
    val onOpenKeypad: () -> Unit = {},
    val onKeypadDigits: (String) -> Unit = {},
    val onKeypadBackspace: () -> Unit = {},
    val onKeypadClear: () -> Unit = {},
    val onKeypadConfirm: () -> Unit = {},
    val onKeypadClose: () -> Unit = {},
)

/** کنش‌های صفحه برای ردیف‌ها، منوی ⋮ و دکمه‌های «افزودن …» بی گذراندن از همهٔ تابع‌ها. */
val LocalAccountActions = androidx.compose.runtime.staticCompositionLocalOf { AccountActions() }
