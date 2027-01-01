package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsPageView
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.DeviceRequestUi

/**
 * وضعیت صفحهٔ «مدیریت دسترسی‌ها» (بند ۵؛ کنش‌های نوشتنی از فاز C، C-8c). [expanded] کارتی است که جعبهٔ «توضیحات و دلیل نیاز به این دسترسی»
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
    /** فاز C (C-8c): پیام کوتاه سراسری `.hn-toast` (`onToast` → `xe`)؛ میزبان آن را مصرف می‌کند. */
    val toast: TransactionToastUi? = null,
    /** فاز C (C-8c): پنجرهٔ مجوز اندرویدی که میزبان باید باز کند. */
    val deviceRequest: DeviceRequestUi? = null,
    /** B233: «گزارش دریافت پیامک» (null ⇒ میزبان گزارشی نمی‌دهد و ردیف دیده نمی‌شود). */
    val smsLog: SmsReceiveLogUi? = null,
)
