package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.ui.feature.addtransaction.PickerTabUi

/**
 * وضعیت صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (۵f). [menuKey] کلید حسابی است که منوی ⋮ آن باز است (فقط ظاهر).
 * [themeRaw] مقدار خام `hesabno:theme`.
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
)
