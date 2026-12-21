package com.maymoney.app.domain.model

/** نتیجهٔ لمس «لغو اصلاحی / لغو برگشت وجه / لغو سند پیوست» کارت فهرست. */
sealed interface LinkedCancelOpen {
    /** سند وابسته و آزاد: پنجرهٔ تأیید. */
    data class Dialog(val dialog: LinkedCancelDialog) : LinkedCancelOpen

    /** سند وابسته خودش سند پیوست دارد: پنجرهٔ قفل 201 (`showNotice`). */
    data class Locked(val notice: LinkedDocumentNotice) : LinkedCancelOpen

    /** سند وابسته نیست (سندی که به آن اشاره کند نیست). */
    data object NotDependent : LinkedCancelOpen

    data object Missing : LinkedCancelOpen
}
