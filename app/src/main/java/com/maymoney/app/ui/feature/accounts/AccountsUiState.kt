package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.ui.feature.addtransaction.AmountKeypadUiState
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (۵f). [menuKey] کلید حسابی است که منوی ⋮ آن باز است (فقط ظاهر).
 * [themeRaw] مقدار خام `hesabno:theme`.
 * [toast] پیام کوتاه «حساب یا سرفصل حذف شد» با «برگرداندن» (`undoKey`).
 */
data class AccountsUiState(
    val loaded: Boolean = false,
    val tabs: List<PickerTabUi> = emptyList(),
    val groupLabel: String = "",
    val query: String = "",
    val countText: String = "",
    val pinnedCountText: String = "",
    val pinned: List<AccountRowUi> = emptyList(),
    val hierarchical: Boolean = true,
    val parents: List<AccountsParentUi> = emptyList(),
    val flat: List<AccountRowUi> = emptyList(),
    val menuKey: Int? = null,
    val themeRaw: String? = null,
    /** فاز C (C-3): فرم «تعریف/ویرایش حساب»، «انتخاب بانک»، صفحه‌کلید مانده، پنجره‌ها و پیام کوتاه حذف. */
    val form: AccountFormUiState? = null,
    val bankPicker: AccountBankPickerUiState? = null,
    val keypad: AmountKeypadUiState? = null,
    val dialog: AccountDialogUi? = null,
    val toast: TransactionToastUi? = null,
    /** N33: تراشهٔ سنجاق‌شده‌ای که پنجرهٔ کوچک «برداشتن سنجاق» آن (با لمس طولانی) باز است؛ پیش‌فرض هیچ (آزمون‌ها مستقیم می‌دهند). */
    val pinMenuKey: Int? = null,
)
