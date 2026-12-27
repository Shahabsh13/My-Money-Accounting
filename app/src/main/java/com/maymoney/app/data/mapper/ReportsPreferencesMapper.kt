package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * `JSON.stringify(customRange)` گزارش ساده (فاز C، C-8b3): وقتی بازه همان شیء خوانده‌شده از `hesabno:simpleReports_customRange` است،
 * همان شیء (با کلیدهای اضافه و ترتیبشان) فشرده نوشته می‌شود؛ وگرنه `{"start":…,"end":…}`.
 */
object ReportsPreferencesMapper {
    fun customRange(range: ReportDateRange, storedRaw: String?): String {
        val stored = storedRaw?.let { runCatching { LegacyJson.parseToJsonElement(it) as? JsonObject }.getOrNull() }
        if (stored != null && ReportPeriodRules.parseCustomRange(storedRaw) == range) return stored.toString()
        return buildJsonObject {
            put("start", range.start)
            put("end", range.end)
        }.toString()
    }
}
