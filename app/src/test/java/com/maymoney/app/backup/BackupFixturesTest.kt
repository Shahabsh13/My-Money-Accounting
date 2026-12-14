package com.maymoney.app.backup

import com.maymoney.app.data.backup.BackupFileParser
import com.maymoney.app.data.backup.BackupStorageExtractor
import com.maymoney.app.data.backup.BackupStorageSnapshot
import com.maymoney.app.data.backup.EncryptedBackupDecoder
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.ChequeJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.domain.model.BackupFieldKind
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.usecase.backup.BackupAnalysisRules
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * بند ۷ و قانون ۳ GUIDE: پشتیبان‌های WebView (مصنوعی، ساخته‌شده با کد واقعی WebView در `tools/js/native-backup-fixtures.cjs`)
 * در Native بی‌اتلاف خوانده می‌شوند و «سپر سلامت فایل» Native همان نتیجهٔ `gq`، `validateResetData` (108) و `planRestore`
 * (`backup.js`) را می‌دهد. هیچ چیزی نوشته نمی‌شود.
 */
class BackupFixturesTest {
    private val fixtures: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/js-backup-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val cases: List<JsonObject> = fixtures.getValue("cases").jsonArray.map { it.jsonObject }
    private val today = fixtures.getValue("today").jsonPrimitive.content
    private val existing = fixtures.getValue("existingAccounts").jsonArray.map { it.jsonPrimitive.content }

    private fun case(prefix: String) = cases.first { it.getValue("name").jsonPrimitive.content.startsWith(prefix) }
    private fun text(c: JsonObject) = c.getValue("text").jsonPrimitive.content
    private fun strings(e: JsonElement) = e.jsonArray.map { it.jsonPrimitive.content }

    @Test
    fun storageKeyListsEqualScript108() {
        assertEquals(strings(fixtures.getValue("backupKeys")), BackupStorageKeys.CURRENT)
        assertEquals(strings(fixtures.getValue("legacyBackupKeys")), BackupStorageKeys.LEGACY)
        assertEquals(24, BackupStorageKeys.CURRENT.size)
        assertEquals(23, BackupStorageKeys.LEGACY.size)
    }

    @Test
    fun everyFixtureMatchesTheWebViewShieldAnalysis() {
        assertTrue(cases.size >= 20)
        for (c in cases) {
            val name = c.getValue("name").jsonPrimitive.content
            val file = BackupFileParser.parse(text(c))
            assertEquals(name, c.getValue("routesToGq").jsonPrimitive.boolean, BackupAnalysisRules.routesToMyMoney(file))
            val expected = c["gq"] as? JsonObject ?: continue
            val a = BackupAnalysisRules.analyze(file, existing, today)
            assertEquals(name, expected.getValue("success").jsonPrimitive.boolean, a.success)
            assertEquals(name, (expected["errorMessage"] as? JsonPrimitive)?.takeIf { it.isString }?.content, a.errorMessage)
            assertEquals(name, expected.getValue("healthVerified").jsonPrimitive.boolean, a.healthVerified)
            assertEquals(name, expected.getValue("sourceTitle").jsonPrimitive.content, a.sourceTitle)
            assertEquals(name, expected.getValue("sourceDescription").jsonPrimitive.content, a.sourceDescription)
            assertEquals(name, expected.getValue("transactionsCount").jsonPrimitive.int, a.transactionsCount)
            assertEquals(
                name,
                expected.getValue("newAccounts").jsonArray.map { it.jsonObject.getValue("name").jsonPrimitive.content to (it.jsonObject["group"] as? JsonPrimitive)?.takeIf { p -> p !is JsonNull }?.content },
                a.newAccounts.map { it.name to it.group },
            )
            assertEquals(name, expected.getValue("existingAccountsCount").jsonPrimitive.int, a.existingAccountsCount)
            val range = expected.getValue("dateRange").jsonObject
            assertEquals(name, range.getValue("from").jsonPrimitive.content, a.dateFrom)
            assertEquals(name, range.getValue("to").jsonPrimitive.content, a.dateTo)
            assertEquals(name, expected.getValue("totalTurnover").jsonPrimitive.double, a.totalTurnover, 0.0)
            assertEquals(name, expected.getValue("detectedCurrency").jsonPrimitive.content, a.detectedCurrency)
            assertEquals(name, expected.getValue("samplePreviewCount").jsonPrimitive.int, a.samplePreviewCount)
            assertEquals(name, expected.getValue("rawRowCount").jsonPrimitive.int, a.rawRowCount)
        }
    }

    @Test
    fun resetDataValidationAndRestorePlanMatchWebView() {
        for (c in cases) {
            val name = c.getValue("name").jsonPrimitive.content
            val file = BackupFileParser.parse(text(c))
            val expectedValid = c["validateResetData"] as? JsonPrimitive
            if (expectedValid != null && expectedValid !is JsonNull) {
                assertEquals(name, expectedValid.boolean, BackupAnalysisRules.validateResetData(file.storageData!!))
            }
            val plan = c["planRestore"] as? JsonObject ?: continue
            val native = BackupAnalysisRules.plan(file.storageData!!)
            assertEquals(name, plan.getValue("ok").jsonPrimitive.boolean, native.ok)
            assertEquals(name, plan.getValue("legacy").jsonPrimitive.boolean, native.legacy)
            assertEquals(name, strings(plan.getValue("writes")), native.writes)
            assertEquals(name, strings(plan.getValue("deletes")), native.deletes)
            assertEquals(name, strings(plan.getValue("untouched")), native.untouched)
            assertTrue(name, BackupStorageKeys.CURRENCY !in native.writes && BackupStorageKeys.CURRENCY !in native.deletes)
        }
    }

    @Test
    fun legacy23KeyBackupIsAcceptedAndLeavesTheNewKeyUntouched() {
        val file = BackupFileParser.parse(text(case("legacy 23-key")))
        val a = BackupAnalysisRules.analyze(file, existing, today)
        assertTrue(a.success)
        assertTrue(a.legacyStorage)
        assertEquals(BackupRestoreMode.REPLACE, a.restoreMode)
        assertEquals(listOf(BackupStorageKeys.CHECK_SETTLEMENT_DATES), BackupAnalysisRules.plan(file.storageData!!).untouched)
    }

    /** محتوای هر کلید جدول‌دار پس از تجزیه با نگاشت‌گرهای مهاجرت و ساخت دوبارهٔ JSON همان محتوای فایل است. */
    private fun assertLossless(name: String, snapshot: BackupStorageSnapshot) {
        val parsed = LegacySnapshotParser.parse(snapshot.values)
        assertTrue("$name: no raw fallback", parsed.rawFallbackKeys.isEmpty())
        fun same(key: String, rebuilt: JsonElement) {
            val raw = snapshot.values[key] ?: return
            assertEquals("$name: $key", LegacyJson.parseToJsonElement(raw), rebuilt)
        }
        same("hesabno:accounts_v5", JsonArray(parsed.accounts.filter { it.sourceKey == "hesabno:accounts_v5" }.sortedBy { it.position }.map(AccountJsonMapper::toJson)))
        same("hesabno:accounts", JsonArray(parsed.accounts.filter { it.sourceKey == "hesabno:accounts" }.sortedBy { it.position }.map(AccountJsonMapper::toJson)))
        same("hesabno:transactions", JsonArray(parsed.transactions.map(TransactionJsonMapper::toJson)))
        same("hesabno:checks", JsonArray(parsed.cheques.map(ChequeJsonMapper::toJson)))
        same("hesabno:loans", JsonArray(parsed.loans.map(LoanJsonMapper::toJson)))
        same("hesabno:installments", JsonArray(parsed.installments.map(InstallmentJsonMapper::toJson)))
        same("hesabno:budgets", JsonArray(parsed.budgets.map(BudgetJsonMapper::toJson)))
        same("hesabno:fiscal_years", JsonArray(parsed.fiscalYears.map(FiscalYearJsonMapper::toJson)))
        same("hesabno:shortcuts", JsonArray(parsed.shortcuts.map(ShortcutJsonMapper::toJson)))
        same("hesabno:payambank:inbox", JsonArray(parsed.bankSms.map(BankSmsJsonMapper::toJson)))
        parsed.userProfile?.let { same("hesabno:user_profile", UserProfileJsonMapper.toJson(it)) }
        for (key in listOf("hesabno:projects", "hesabno:familyMembers", "hesabno:family_members")) {
            val items = parsed.catalogItems.filter { it.sourceKey == key }
            if (snapshot.values.containsKey(key)) same(key, LegacyJson.parseToJsonElement(CatalogJsonMapper.itemsToJson(items)))
        }
        val tableKeys = setOf(
            "hesabno:accounts_v5", "hesabno:accounts", "hesabno:transactions", "hesabno:checks", "hesabno:loans", "hesabno:installments",
            "hesabno:budgets", "hesabno:fiscal_years", "hesabno:shortcuts", "hesabno:payambank:inbox", "hesabno:user_profile",
            "hesabno:projects", "hesabno:familyMembers", "hesabno:family_members", "hesabno:projectMeta", "hesabno:familyMemberMeta",
            "hesabno:recurring_rules",
        )
        val stored = parsed.storedValues.associate { it.storageKey to it.rawValue }
        for ((key, raw) in snapshot.values) if (key !in tableKeys) assertEquals("$name: $key", raw, stored[key])
    }

    @Test
    fun storageDataBackupsAreReadLosslessly() {
        for (prefix in listOf("manual 5.1", "reset backup", "legacy 23-key", "auto/rolling", "storageData whitespace")) {
            val c = case(prefix)
            val snapshot = BackupStorageExtractor.extract(text(c))!!
            assertEquals(prefix, BackupStorageSnapshot.Source.STORAGE_DATA, snapshot.source)
            val storage = LegacyJson.parseToJsonElement(text(c)).jsonObject.getValue("storageData").jsonObject
            assertEquals(prefix, storage.filterValues { it !is JsonNull }.mapValues { it.value.jsonPrimitive.content }, snapshot.values.toMap())
            assertEquals(prefix, storage.filterValues { it is JsonNull }.keys.toList(), snapshot.deletes)
            assertEquals(prefix, storage.keys.toList(), (snapshot.values.keys + snapshot.deletes).let { k -> storage.keys.filter { it in k } })
            assertTrue(prefix, snapshot.invalidKeys.isEmpty())
            if (!prefix.startsWith("storageData whitespace")) assertLossless(prefix, snapshot)
        }
    }

    @Test
    fun envelopeCurrencyIsPreservedUntouchedAndNeverBecomesAStorageWrite() {
        val toman = BackupStorageExtractor.extract(text(case("reset backup")))!!
        assertEquals("toman", toman.envelopeCurrency)
        assertFalse(toman.values.containsKey(BackupStorageKeys.CURRENCY))
        val manual = BackupStorageExtractor.extract(text(case("manual 5.1")))!!
        assertEquals("rial", manual.envelopeCurrency)
        assertFalse(manual.values.containsKey(BackupStorageKeys.CURRENCY))
        // مبلغ‌ها همان مقدار فایل‌اند (هیچ ×۱۰/÷۱۰): تحلیل پشتیبان تومانی همان جمع پشتیبان ریالی است.
        val a = BackupAnalysisRules.analyze(BackupFileParser.parse(text(case("reset backup"))), existing, today)
        val b = BackupAnalysisRules.analyze(BackupFileParser.parse(text(case("manual 5.1"))), existing, today)
        assertEquals("toman", a.detectedCurrency)
        assertEquals(b.totalTurnover, a.totalTurnover, 0.0)
    }

    @Test
    fun arraysOnlyBackupMapsToTheKeysWebViewRestores() {
        val c = case("5.1 without storageData")
        val snapshot = BackupStorageExtractor.extract(text(c))!!
        assertEquals(BackupStorageSnapshot.Source.ARRAYS, snapshot.source)
        assertEquals(listOf("hesabno:accounts_v5", "hesabno:transactions"), snapshot.values.keys.toList())
        assertNull(snapshot.envelopeCurrency)
        assertLossless("arrays", snapshot)
        val manual = BackupStorageExtractor.extract(
            LegacyJson.parseToJsonElement(text(case("manual 5.1"))).jsonObject.let { o -> JsonObject(o.filterKeys { it != "storageData" }) }.toString(),
        )!!
        assertEquals(
            listOf("hesabno:accounts_v5", "hesabno:transactions", "hesabno:checks", "hesabno:loans", "hesabno:installments", "hesabno:budgets", "hesabno:fiscal_years", "hesabno:shortcuts"),
            manual.values.keys.toList(),
        )
        assertEquals(listOf("projects", "familyMembers"), manual.notRestored)
        assertLossless("arrays-full", manual)
    }

    @Test
    fun encryptedBackupDecryptsLosslesslyWithItsPassphraseOnly() {
        val c = case("encrypted")
        val passphrase = c.getValue("passphrase").jsonPrimitive.content
        val entries = EncryptedBackupDecoder.decode(text(c), passphrase)
        val expected = fixtures.getValue("encryptedEntries").jsonArray.map { it.jsonArray[0].jsonPrimitive.content to it.jsonArray[1].jsonPrimitive.content }
        assertEquals(expected, entries)
        val snapshot = BackupStorageExtractor.fromEncryptedEntries(entries)
        assertEquals(BackupStorageSnapshot.Source.ENCRYPTED_ENTRIES, snapshot.source)
        assertEquals("toman", snapshot.values[BackupStorageKeys.CURRENCY])
        assertLossless("encrypted", snapshot)
        // اصلاح: WebView پشتیبان رمزگذاری‌شده را در زبانهٔ بازیابی رد می‌کند و به بخشی می‌فرستد که در رابط وجود ندارد؛ Native
        // آن را رمزگشایی و برای فاز ج نقشه می‌کند — بی‌نوشتن `hesabno:currency` (WebView «toman» را می‌نویسد و ×۱۰ نشان می‌دهد).
        val plan = BackupAnalysisRules.entriesPlan(snapshot.values.keys.toList())
        assertTrue(plan.ok)
        assertEquals(listOf("hesabno:accounts_v5", "hesabno:transactions", "hesabno:theme"), plan.writes)
        assertEquals(listOf(BackupStorageKeys.CURRENCY), plan.skipped)
        val autoEntries = LegacyJson.parseToJsonElement(text(case("auto/rolling"))).jsonObject.getValue("entries").jsonObject.keys.toList()
        val autoPlan = BackupAnalysisRules.entriesPlan(autoEntries)
        assertFalse(BackupStorageKeys.CURRENCY in autoPlan.writes)
        assertEquals(listOf(BackupStorageKeys.CURRENCY), autoPlan.skipped)
        assertThrows(EncryptedBackupDecoder.DecodeException::class.java) { EncryptedBackupDecoder.decode(text(c), "wrong-passphrase-123") }
        val a = BackupAnalysisRules.analyze(BackupFileParser.parse(text(c)), existing, today)
        assertTrue(a.encrypted)
        assertEquals(BackupAnalysisRules.ERR_ENCRYPTED, a.errorMessage)
    }

    @Test
    fun pbkdf2MatchesTheRfc7914TestVector() {
        val key = EncryptedBackupDecoder.pbkdf2("passwd".toByteArray(), "salt".toByteArray(), 1, 64)
        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            key.joinToString("") { "%02x".format(it) },
        )
    }

    @Test
    fun parserGivesJsStringAndNumberSemantics() {
        val f = BackupFileParser.parse("""{"version":5.1,"currency":"toman","transactions":[{"amount":"12a5","date":1405},{"amount":[7]},{}],"accounts":[]}""")
        assertEquals("5.1", f.field("version").jsString)
        assertEquals(BackupFieldKind.NUMBER, f.field("version").kind)
        val docs = f.transactions!!
        assertTrue(docs[0].amount.jsNumber.isNaN())
        assertEquals("1405", docs[0].date.jsString)
        assertEquals(7.0, docs[1].amount.jsNumber, 0.0)
        assertEquals(BackupFieldKind.ABSENT, docs[2].amount.kind)
        assertFalse(BackupFileParser.parse("not json").validJson)
        assertNotNull(BackupFileParser.parse("[]"))
    }
}
