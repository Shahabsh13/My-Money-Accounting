package com.maymoney.app.ui.feature.cheques

/** دکمه‌های کارت صفحهٔ «مدیریت چک‌ها» که به [ChequesViewModel.onCardAction] می‌روند (فاز C، برش C-4: همه وصل‌اند). */
object ChequeUnwiredAction {
    const val CONFIRM = "confirm"
    const val BOUNCE = "bounce"
    const val CHANGE_STATUS = "change-status"
    const val SETTLE_REMAINDER = "settle-remainder"
    const val CANCEL_RESOLUTION = "cancel-resolution"
}
