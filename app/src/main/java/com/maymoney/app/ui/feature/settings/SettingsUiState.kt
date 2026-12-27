package com.maymoney.app.ui.feature.settings

import com.maymoney.app.domain.model.SettingsPageView
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.DeviceRequestUi

/**
 * وضعیت صفحهٔ «تنظیمات پایه» (بند ۵؛ فاز C، C-8). [themeRaw] = `hesabno:theme`. پنجرهٔ باز: [security]، [notifications] یا
 * [numberFormat] (حداکثر یکی). [toast] پیام کوتاه سراسری (`.hn-toast`) که میزبان پیش‌نمایش نشان می‌دهد و با `consumeToast` پاک می‌شود.
 */
data class SettingsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val title: String = "",
    val view: SettingsPageView? = null,
    val security: SecurityDialogUi? = null,
    val notifications: NotificationsDialogUi? = null,
    val numberFormat: NumberFormatDialogUi? = null,
    val toast: TransactionToastUi? = null,
    /** فاز C (C-8c): درخواست مجوز اعلان «ذخیره اعلان‌ها» که میزبان باید به اندروید بفرستد. */
    val deviceRequest: DeviceRequestUi? = null,
)
