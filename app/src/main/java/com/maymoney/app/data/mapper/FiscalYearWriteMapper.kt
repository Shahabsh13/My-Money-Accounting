package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.FiscalYear
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * سطر Room یک دوره برای نوشتن «سال مالی و دوره‌ها» (فاز C، C-9): جای [position] در آرایه، `closingNotes` دورهٔ تازه در `extraJson`
 * (همان‌جا که `FiscalYearJsonMapper` کلیدهای بی‌ستون را نگه می‌دارد) و حذف `status` غیررشته‌ای قدیمی از `extraJson` وقتی `status`
 * رشته‌ای تازه نوشته می‌شود (مثل `{...We, status: "closed"}` که کلید را جایگزین می‌کند). بقیهٔ کلیدها بی‌تغییر می‌مانند.
 */
object FiscalYearWriteMapper {
    fun entity(year: FiscalYear, position: Int, closingNotes: String? = null): FiscalYearEntity {
        var extra = year.extraJson?.let { runCatching { LegacyJson.parseToJsonElement(it) as? JsonObject }.getOrNull() }
        if (extra != null && year.status != null && extra.containsKey("status")) extra = JsonObject(extra - "status")
        if (closingNotes != null) extra = JsonObject((extra ?: JsonObject(emptyMap())) + ("closingNotes" to JsonPrimitive(closingNotes)))
        val extraJson = when {
            extra == null -> year.extraJson
            extra.isEmpty() -> null
            else -> extra.toString()
        }
        return year.copy(position = position, extraJson = extraJson).toEntity()
    }
}
