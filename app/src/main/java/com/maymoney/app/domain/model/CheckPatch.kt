package com.maymoney.app.domain.model

/**
 * تغییر کلیدهای اضافهٔ شیء `check` سند (`check.extraJson`؛ فاز C، برش C-4) که ستون ندارند، مثل `settlementDate`،
 * `debtCanceledDate` یا `resolutionAccount`. لایهٔ داده کلید موجود را سر جای خودش و کلید تازه را در انتها می‌گذارد.
 *
 * @property set مقدارهای تازه: فقط `String` یا `Boolean`.
 * @property remove کلیدهایی که حذف می‌شوند (`delete check.x`).
 */
data class CheckPatch(
    val set: Map<String, Any> = emptyMap(),
    val remove: List<String> = emptyList(),
) {
    companion object {
        val NONE = CheckPatch()
    }
}
