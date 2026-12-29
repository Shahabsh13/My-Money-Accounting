package com.maymoney.app.backup

import com.maymoney.app.data.backup.LegacyStorageEncoder
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.migration.LegacySnapshot
import com.maymoney.app.data.migration.LegacySnapshotParser
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * بازنویسی کامل پایگاه در بازیابی/ریست فقط وقتی پایان می‌یابد که بازخوانی Room همان نگاشت باشد (`BackupWriteRepositoryImpl.commit`).
 * این آزمون همان مسیر ردیف‌ها را بی Android می‌رود: نگاشت ⇒ پارسر ⇒ `toEntity`/`toLegEntities` ⇒ `toDomain` ⇒ رمزگذار، روی همهٔ نگاشت‌های
 * fixture (قبل/بعد بازیابی، ریست، اجرای اول) و دادهٔ اجرای اول؛ شکل مقایسه‌پذیر باید برابر بماند (بی‌اتلاف).
 */
class BackupRoomRoundTripTest {
    private val scenarios = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/js-backup-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject.getValue("scenarios").jsonObject

    private fun viaRows(s: LegacySnapshot): LegacySnapshot {
        val rows = s.transactions.map { it.toEntity() }.mapIndexed { i, e -> e.copy(rowId = i + 1L) }
        val legs = s.transactions.indices.flatMap { s.transactions[it].toLegEntities(it + 1L) }.groupBy { it.transactionId }
        return s.copy(
            accounts = s.accounts.map { it.toEntity().toDomain() },
            transactions = rows.map { it.toDomain(legs[it.rowId].orEmpty()) },
            cheques = s.cheques.map { it.toEntity().toDomain() },
            loans = s.loans.map { it.toEntity().toDomain() },
            installments = s.installments.map { it.toEntity().toDomain() },
            budgets = s.budgets.map { it.toEntity().toDomain() },
            fiscalYears = s.fiscalYears.map { it.toEntity().toDomain() },
            shortcuts = s.shortcuts.map { it.toEntity().toDomain() },
            recurringRules = s.recurringRules.map { it.toEntity().toDomain() },
            bankSms = s.bankSms.map { it.toEntity().toDomain() },
            userProfile = s.userProfile?.toEntity()?.toDomain(),
            catalogItems = s.catalogItems.map { it.toEntity().toDomain() },
            catalogMeta = s.catalogMeta.map { it.toEntity().toDomain() },
            storedValues = s.storedValues.map { it.toEntity().toDomain() },
        )
    }

    @Test
    fun everyFixtureStorageSurvivesTheRoomRows() {
        var checked = 0
        for ((name, s) in scenarios) {
            for (key in listOf("storage", "before", "afterReset", "afterResetBoot", "afterSafetyRestore")) {
                val o = s.jsonObject[key] ?: continue
                val map = o.jsonObject.filterValues { it != JsonNull }.mapValues { it.value.jsonPrimitive.content }
                val snapshot = LegacySnapshotParser.parse(map)
                val expected = LegacyStorageEncoder.canonical(LegacyStorageEncoder.encode(snapshot))
                val actual = LegacyStorageEncoder.canonical(LegacyStorageEncoder.encode(viaRows(snapshot)))
                assertEquals("$name/$key", expected, actual)
                checked += 1
            }
        }
        assert(checked >= 15)
    }
}
