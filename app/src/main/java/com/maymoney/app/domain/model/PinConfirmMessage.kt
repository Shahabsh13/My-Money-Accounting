package com.maymoney.app.domain.model

/** پیام زیر کادر «تکرار رمز» (`role` = `alert` وقتی [alert]، وگرنه `status`). */
data class PinConfirmMessage(val text: String, val tone: PinConfirmTone, val alert: Boolean)
