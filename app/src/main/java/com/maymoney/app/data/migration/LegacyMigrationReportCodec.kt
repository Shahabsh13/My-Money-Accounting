package com.maymoney.app.data.migration

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.migration.LegacyMigrationReport
import com.maymoney.app.domain.migration.LegacyMigrationStatus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** ذخیرهٔ [LegacyMigrationReport] به‌صورت JSON در `stored_values` (کلید [LegacyStorageKeys.MIGRATION_MARKER]). */
object LegacyMigrationReportCodec {
    /** متن JSON گزارش. */
    fun encode(report: LegacyMigrationReport): String = JsonObject(
        linkedMapOf(
            "status" to JsonPrimitive(report.status.name),
            "migratedAtMillis" to JsonPrimitive(report.migratedAtMillis),
            "sourceKeyCount" to JsonPrimitive(report.sourceKeyCount),
            "sourceSha256" to JsonPrimitive(report.sourceSha256),
            "tableCounts" to JsonObject(report.tableCounts.mapValues { JsonPrimitive(it.value) }),
            "rawFallbackKeys" to JsonArray(report.rawFallbackKeys.map { JsonPrimitive(it) }),
        ),
    ).toString()

    /** خواندن گزارش ذخیره‌شده. */
    fun decode(json: String): LegacyMigrationReport {
        val o = LegacyJson.parseToJsonElement(json).jsonObject
        return LegacyMigrationReport(
            status = LegacyMigrationStatus.valueOf(o.getValue("status").jsonPrimitive.content),
            migratedAtMillis = o.getValue("migratedAtMillis").jsonPrimitive.long,
            sourceKeyCount = o.getValue("sourceKeyCount").jsonPrimitive.int,
            sourceSha256 = o.getValue("sourceSha256").jsonPrimitive.content,
            tableCounts = o.getValue("tableCounts").jsonObject.mapValues { it.value.jsonPrimitive.int },
            rawFallbackKeys = o.getValue("rawFallbackKeys").jsonArray.map { it.jsonPrimitive.content },
        )
    }
}
