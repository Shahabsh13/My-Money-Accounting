package com.maymoney.app.domain.usecase.ledger

/**
 * رفتار رشته‌ای JS که قواعد مانده به آن تکیه دارند: `String.prototype.trim` (با همهٔ فاصله‌های یونیکد و
 * `\uFEFF`) و کلید نام حساب `String(value || "").trim().toLowerCase()` (تابع `nameKey` در accounts.js).
 */
object JsText {
    private val LINE_AND_SPACE = setOf('\u0009', '\u000A', '\u000B', '\u000C', '\u000D', '\u0020', '\u00A0', '\u2028', '\u2029', '\uFEFF')

    private fun isJsWhitespace(c: Char): Boolean = c in LINE_AND_SPACE || Character.getType(c) == Character.SPACE_SEPARATOR.toInt()

    /** همان `String.prototype.trim`. */
    fun trim(value: String): String {
        var start = 0
        var end = value.length
        while (start < end && isJsWhitespace(value[start])) start++
        while (end > start && isJsWhitespace(value[end - 1])) end--
        return value.substring(start, end)
    }

    /** کلید تطبیق نام حساب؛ null و رشتهٔ خالی هر دو «» می‌شوند. */
    fun nameKey(value: String?): String = trim(value ?: "").lowercase()

    /** `String(value || "")` برای فیلدهای متنی. */
    fun orEmpty(value: String?): String = value ?: ""
}
