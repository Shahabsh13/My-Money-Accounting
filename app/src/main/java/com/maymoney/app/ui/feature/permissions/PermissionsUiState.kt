package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsPageView

/**
 * وضعیت صفحهٔ فقط-خواندنی «مدیریت دسترسی‌ها» (بند ۵). [expanded] کارتی است که جعبهٔ «توضیحات و دلیل نیاز به این دسترسی»
 * آن باز است (مثل `l` در `oq` فقط یکی، فقط در حافظه).
 */
data class PermissionsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: PermissionsPageView? = null,
    val expanded: PermissionKey? = null,
    val title: String = "",
    val grantedLabel: String = "",
    val deniedLabel: String = "",
    val detailsLabel: String = "",
    val whyLabel: String = "",
    val privacyNoteLabel: String = "",
    val resetLabel: String = "",
    val grantAllLabel: String = "",
    val confirmLabel: String = "",
)
