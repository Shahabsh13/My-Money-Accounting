package com.maymoney.app.domain.model

/**
 * B156 — مرجع یک فیلد سند به سرفصل برای مانده‌ها و گزارش‌ها: [id] شناسهٔ پیوند معتبر (سرفصلی با همین شناسهٔ یکتا که نام فعلی‌اش
 * با نام فیلد یکی است) یا null؛ [nameKey] کلید نام فیلد (برای تطبیق با نام وقتی [id] null است). ساخت فقط با
 * `AccountTree.ref`.
 */
data class AccountRef(val id: String?, val nameKey: String) {
    /** نه شناسه دارد و نه نام. */
    val isEmpty: Boolean get() = id == null && nameKey.isEmpty()

    companion object {
        val EMPTY = AccountRef(null, "")
    }
}
