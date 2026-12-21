package com.maymoney.app.domain.model

/** نتیجهٔ «تأیید لغو …» (`cancelLinkedDocument`). */
sealed interface LinkedCancelResult {
    /** سند [documentKey] برداشته و اسناد اصلی پاک‌سازی شدند. */
    data class Cancelled(val documentKey: LegacyId?) : LinkedCancelResult

    /** لغو انجام نشد ([message] زیر پنجره، مثل `.hesabno-linked-cancel-error`). */
    data class Blocked(val message: String) : LinkedCancelResult
}
