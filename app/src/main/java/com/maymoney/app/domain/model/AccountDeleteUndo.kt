package com.maymoney.app.domain.model

/**
 * «برگرداندن» حذف سرفصل (`__hesabnoUndoAccount`): قلم‌های حذف‌شده با همهٔ کلیدهایشان و جای اصلی ([Account.position]) تا Native
 * آن‌ها را سر جای خودشان برگرداند (B74).
 */
data class AccountDeleteUndo(val removed: List<Account>)
