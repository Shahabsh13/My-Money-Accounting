package com.maymoney.app.backup

import com.maymoney.app.data.backup.BackupEnvelopeWriter
import com.maymoney.app.data.backup.BackupExcelWriter
import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.domain.usecase.backup.BackupWriteRules
import com.maymoney.app.data.backup.BackupResetComposer
import com.maymoney.app.data.backup.BackupRestoreComposer
import com.maymoney.app.data.backup.LegacyStorageEncoder
import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برش پشتیبان‌گیری نسخهٔ نصبی: نوشتن‌های Native روی نگاشت localStorage در برابر کد واقعی WebView
 * (`tools/js/native-backup-write-fixtures.cjs` ⇒ `backup/js-backup-write-fixtures.json`): پاکت JSON (`ge` + `Q$`)، بازیابی جایگزینی/ادغام
 * (`Te` + `Pe` + 108)، ریست (108 + بوت دوباره) و بازگرداندن 205، و گام بازیابی اجرای اول (217). تفاوت‌های عمدی فقط: B148 (هرگز
 * `hesabno:currency`) و B150 (شکست = هیچ نوشتن، حتی نقطهٔ بازگشت).
 */
class BackupWriteComposerTest {
    private val root: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/js-backup-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val scenarios = root.getValue("scenarios").jsonObject
    private val stamp = BackupStamp(
        root.getValue("now").jsonPrimitive.content.toLong(), root.getValue("createdAt").jsonPrimitive.content,
        root.getValue("today").jsonPrimitive.content, "",
    )
    private val nextId = root.getValue("nextId").jsonPrimitive.content.toLong()

    private fun scenario(name: String) = scenarios.getValue(name).jsonObject
    private fun storage(o: JsonObject, key: String): Map<String, String> =
        o.getValue(key).jsonObject.filterValues { it != JsonNull }.mapValues { it.value.jsonPrimitive.content }

    /** متن JSON مرتب (کلیدها مرتب، عدد مثل JS) با رشته‌های JSON درونی باز شده. */
    private fun canon(e: JsonElement, deep: Boolean = true): JsonElement = when (e) {
        is JsonObject -> JsonObject(e.toSortedMap().mapValues { canon(it.value, deep) })
        is JsonArray -> JsonArray(e.map { canon(it, deep) })
        is JsonPrimitive -> if (deep && e.isString && (e.content.startsWith("{") || e.content.startsWith("["))) {
            runCatching { canon(LegacyJson.parseToJsonElement(e.content), deep) }.getOrDefault(e)
        } else e
        else -> e
    }

    private fun canonText(text: String) = JsJsonPrettyPrinter.compact(canon(LegacyJson.parseToJsonElement(text)))

    private fun assertSameStorage(expected: Map<String, String>, actual: Map<String, String>, ignore: Set<String> = setOf(BackupStorageKeys.CURRENCY)) {
        val keys = (expected.keys + actual.keys).filter { it !in ignore }.toSortedSet()
        for (k in keys) {
            val e = expected[k]?.let { canonText(JsonPrimitive(it).let { p -> JsJsonPrettyPrinter.compact(p) }) }
            val a = actual[k]?.let { canonText(JsJsonPrettyPrinter.compact(JsonPrimitive(it))) }
            assertEquals("key $k", e, a)
        }
    }

    @Test
    fun manualEnvelopeIsByteIdenticalToGeAndQ() {
        for (name in listOf("envelope", "envelopeMinimal")) {
            val s = scenario(name)
            val text = BackupEnvelopeWriter.manual(storage(s, "storage"), stamp)
            assertEquals(name, s.getValue("text").jsonPrimitive.content, text)
        }
    }

    @Test
    fun manualFileNameAndArchiveRecordMatchQ() {
        val s = scenario("envelope")
        val filename = s.getValue("filename").jsonPrimitive.content
        // WebView `Q$`: `My-Money-Backup-<fileStamp>.json`؛ N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱، تفاوت عمدی): `MyMoney_<yyyy-MM-dd>_<HH-mm>.json`.
        val fileStamp = filename.removePrefix("My-Money-Backup-").removeSuffix(".json")
        assertTrue(Regex("^\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}$").matches(fileStamp))
        val withStamp = stamp.copy(fileStamp = fileStamp)
        assertEquals("MyMoney_" + fileStamp.dropLast(3) + ".json", BackupWriteRules.manualFilename(withStamp))
        val text = BackupEnvelopeWriter.manual(storage(s, "storage"), stamp)
        val (accounts, documents) = BackupEnvelopeWriter.counts(storage(s, "storage"))
        val record = BackupWriteRules.manualRecord(stamp, filename, text.encodeToByteArray().size, accounts, documents)
        assertEquals(canon(s.getValue("record")), canon(LegacyJson.parseToJsonElement(ExportedFilesWriteMapper.toJson(record).toString())))
    }

    @Test
    fun excelWorkbookIsByteIdenticalToZWithB139OffAndRecordMatches() {
        for (name in listOf("excel", "excelMinimal")) {
            val s = scenario(name)
            val st = storage(s, "storage")
            // بایت‌به‌بایت با `Z$` وقتی قالب ارقام WebView (`numFormat || number_format`) داده شود…
            val webFormat = com.maymoney.app.core.format.NumberFormatPreference.resolve(st["hesabno:numFormat"], st["hesabno:number_format"])
            val file = BackupExcelWriter.excel(st, stamp, rtl = false, format = webFormat)
            assertEquals(name, s.getValue("filename").jsonPrimitive.content, file.filename)
            assertEquals(name, s.getValue("bytes").jsonPrimitive.content, java.util.Base64.getEncoder().encodeToString(file.bytes))
            assertEquals(name, canon(s.getValue("record")), canon(LegacyJson.parseToJsonElement(ExportedFilesWriteMapper.toJson(file.record).toString())))
            // …و B154 (تفاوت عمدی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): پیش‌فرض Native همه‌جا «,» است و فقط جداکننده فرق می‌کند.
            val native = BackupExcelWriter.excel(st, stamp, rtl = false)
            val grouped = Regex("(?<=[۰-۹0-9])[،٬/ ](?=[۰-۹0-9]{3})")
            val webText = String(file.bytes, Charsets.UTF_8)
            val nativeText = String(native.bytes, Charsets.UTF_8)
            assertFalse(name, Regex("(?<=[۰-۹0-9])[،٬](?=[۰-۹0-9]{3})").containsMatchIn(nativeText))
            Regex("[۰-۹0-9]+(?:[،٬][۰-۹0-9]{3})+").findAll(webText).map { it.value }.toSet().forEach { w ->
                assertTrue("$name $w", nativeText.contains(grouped.replace(w, ",")))
            }
            assertEquals(name, file.filename, native.filename)
            val rtl = BackupExcelWriter.excel(st, stamp)
            assertTrue(String(rtl.bytes, Charsets.UTF_8).contains("rightToLeft=\"1\""))
        }
    }

    @Test
    fun beforeResetFileIsByteIdenticalTo108DownloadBackup() {
        val s = scenario("resetBackup")
        val iso = s.getValue("iso").jsonPrimitive.content
        assertEquals(s.getValue("text").jsonPrimitive.content, BackupEnvelopeWriter.beforeReset(storage(s, "storage"), stamp.timestamp, iso))
        assertEquals(s.getValue("name").jsonPrimitive.content, BackupEnvelopeWriter.beforeResetName(iso))
    }

    @Test
    fun envelopeSurvivesTheRoomRoundTripWithEmptyListsAsArrays() {
        val s = scenario("envelope")
        val direct = storage(s, "storage")
        val roomed = LegacyStorageEncoder.encode(LegacySnapshotParser.parse(direct))
        assertEquals(canonText(BackupEnvelopeWriter.manual(direct, stamp)), canonText(BackupEnvelopeWriter.manual(roomed, stamp)))
        val minimal = storage(scenario("envelopeMinimal"), "storage")
        val roomedMinimal = LegacyStorageEncoder.encode(LegacySnapshotParser.parse(minimal))
        val sd = LegacyJson.parseToJsonElement(BackupEnvelopeWriter.manual(roomedMinimal, stamp)).jsonObject.getValue("storageData").jsonObject
        // Native میان «نبود کلید» و «[]» فرق نمی‌گذارد: جدول فهرستی خالی «[]» است (WebView در نصب تازه همین را دارد).
        assertEquals("[]", sd.getValue("hesabno:checks").jsonPrimitive.content)
        assertEquals(JsonNull, sd.getValue("hesabno:projects"))
    }

    @Test
    fun envelopeNeverCarriesTheStoredCurrency() {
        val withCurrency = storage(scenario("envelope"), "storage") + (BackupStorageKeys.CURRENCY to "toman")
        val o = LegacyJson.parseToJsonElement(BackupEnvelopeWriter.manual(withCurrency, stamp)).jsonObject
        assertEquals("rial", o.getValue("currency").jsonPrimitive.content)
        assertEquals(JsonNull, o.getValue("settingsData").jsonObject.getValue(BackupStorageKeys.CURRENCY))
    }

    private fun runRestore(name: String, mode: BackupRestoreMode) = scenario(name).let { s ->
        val file = LegacyJson.parseToJsonElement(s.getValue("file").jsonPrimitive.content).jsonObject
        BackupRestoreComposer.restore(storage(s, "before"), file, BackupRestoreChoice(mode), stamp, "پشتیبان رسمی نرم‌افزار My Money (JSON)") { nextId }
    }

    @Test
    fun restoreReplaceMergeAndLegacyMatchTe() {
        for ((name, mode) in listOf(
            "restoreReplace" to BackupRestoreMode.REPLACE, "restoreMerge" to BackupRestoreMode.MERGE,
            "restoreArraysMerge" to BackupRestoreMode.MERGE, "restoreLegacy" to BackupRestoreMode.REPLACE,
        )) {
            val s = scenario(name)
            val r = runRestore(name, mode)
            assertNull(name, r.error)
            assertSameStorage(storage(s, "storage"), r.target!!)
            assertEquals(name, s.getValue("toast").jsonPrimitive.content, r.toast)
            assertFalse(name, BackupStorageKeys.CURRENCY in r.target!!)
        }
    }

    @Test
    fun b150FailedReplaceWritesNothingNotEvenTheSnapshot() {
        val s = scenario("restoreArraysReplace")
        val r = runRestore("restoreArraysReplace", BackupRestoreMode.REPLACE)
        assertEquals(s.getValue("error").jsonPrimitive.content, r.error)
        assertNull(r.target)
        // WebView پیش از شکست نقطهٔ بازگشت را نوشته بود (سند رفتار WebView).
        assertTrue(BackupStorageKeys.LOCAL_SNAPSHOTS in storage(s, "storage"))
        assertFalse(BackupStorageKeys.LOCAL_SNAPSHOTS in storage(s, "before"))
    }

    @Test
    fun defaultModeFollowsStorageDataPresence() {
        val full = LegacyJson.parseToJsonElement(scenario("restoreReplace").getValue("file").jsonPrimitive.content).jsonObject
        val arrays = LegacyJson.parseToJsonElement(scenario("restoreArraysMerge").getValue("file").jsonPrimitive.content).jsonObject
        assertEquals(BackupRestoreMode.REPLACE, BackupRestoreComposer.defaultMode(full))
        assertEquals(BackupRestoreMode.MERGE, BackupRestoreComposer.defaultMode(arrays))
    }

    private fun resetDefaults(): Map<String, String> = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/native/reset-defaults.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject.mapValues { it.value.jsonPrimitive.content }

    @Test
    fun resetMatches108PlusRebootAndSafetyRestoreMatches205() {
        val s = scenario("reset")
        val before = storage(s, "storage")
        val reset = BackupResetComposer.reset(before, resetDefaults()).target!!
        assertSameStorage(storage(s, "afterResetBoot") + (BackupResetComposer.SAFETY_KEY to storage(s, "afterReset").getValue(BackupResetComposer.SAFETY_KEY)), reset)
        assertTrue(BackupResetComposer.hasSafety(reset))
        val restored = BackupResetComposer.safetyRestore(storage(s, "afterReset")).target!!
        assertSameStorage(storage(s, "afterSafetyRestore"), restored)
        assertFalse(BackupResetComposer.hasSafety(restored))
        assertEquals(BackupResetComposer.SAFETY_FAILED, BackupResetComposer.safetyRestore(before).error)
    }

    @Test
    fun onboardingRestoreMatches217WithoutCurrency() {
        val ok = scenario("onboarding")
        val r = BackupRestoreComposer.onboarding(storage(ok, "before"), ok.getValue("file").jsonPrimitive.content)
        assertNotNull(r.target)
        assertSameStorage(storage(ok, "storage"), r.target!!)
        assertEquals(ok.getValue("status").jsonObject.getValue("text").jsonPrimitive.content, r.toast)
        val bad = scenario("onboardingInvalid")
        val e = BackupRestoreComposer.onboarding(storage(bad, "before"), bad.getValue("file").jsonPrimitive.content)
        assertNull(e.target)
        assertEquals(bad.getValue("status").jsonObject.getValue("text").jsonPrimitive.content, e.error)
        assertEquals(BackupRestoreComposer.ONBOARDING_ERROR, BackupRestoreComposer.onboarding(emptyMap(), "{not json").error)
    }
}
