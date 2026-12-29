package com.maymoney.app.backup

import com.maymoney.app.data.local.dao.DataHealthDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.ExportedFilesJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.BackupPageRepositoryImpl
import com.maymoney.app.data.repository.CloudDriveStatusRepositoryImpl
import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.model.DataHealthProbe
import com.maymoney.app.domain.model.ExportedFileBadge
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.domain.usecase.backup.BackupPageRules
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import com.maymoney.app.domain.usecase.backup.DataHealthRules
import com.maymoney.app.domain.usecase.backup.ExportedFilesRules
import com.maymoney.app.domain.usecase.backup.GetBackupPageUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * بند ۷-۱: قواعد فقط-خواندنی پنجرهٔ «پشتیبان‌گیری و بازیابی» (`vq`)، کارت «بررسی سلامت داده‌ها» (078) و صفحهٔ «فایل‌های
 * خروجی» (`yq`) روی دادهٔ Native، با اصلاح اشکال‌های WebView فقط در Native. رکوردهای خروجی مصنوعی همان دادهٔ مرجع‌های
 * تصویری‌اند (`work/ref-item7/seed7.cjs`؛ رکورد PDF با مولد واقعی `W$`).
 */
class BackupPageRulesTest {
    private val reference = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/exported-files-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val exportedRaw = reference.getValue("exportedFiles").jsonPrimitive.content
    private val webView = reference.getValue("webView").jsonObject

    /** stored_values فقط-خواندنی: هر نوشتن/پاک کردن آزمون را می‌شکند. */
    private class ReadOnlyStoredValues(private val values: Map<String, String>) : StoredValueDao {
        val reads = ArrayList<String>()
        override suspend fun upsert(value: StoredValueEntity) = throw AssertionError("write ${value.storageKey}")
        override suspend fun upsertAll(values: List<StoredValueEntity>) = throw AssertionError("write")
        override suspend fun get(storageKey: String): StoredValueEntity? {
            reads += storageKey
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = throw AssertionError("getAll")
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = throw AssertionError("delete")
        override suspend fun delete(storageKey: String) = throw AssertionError("delete $storageKey")
    }

    private class Counts(private val tables: Map<String, Int>) : DataHealthDao {
        private fun n(k: String) = tables[k] ?: 0
        override suspend fun countAccounts(sourceKey: String) = n(sourceKey)
        override suspend fun countCatalogItems(sourceKey: String) = n(sourceKey)
        override suspend fun countCatalogMeta(sourceKey: String) = n(sourceKey)
        override suspend fun countTransactions() = n("hesabno:transactions")
        override suspend fun countCheques() = n("hesabno:checks")
        override suspend fun countLoans() = n("hesabno:loans")
        override suspend fun countInstallments() = n("hesabno:installments")
        override suspend fun countRecurringRules() = n("hesabno:recurring_rules")
        override suspend fun countBudgets() = n("hesabno:budgets")
        override suspend fun countFiscalYears() = n("hesabno:fiscal_years")
        override suspend fun countShortcuts() = n("hesabno:shortcuts")
        override suspend fun countBankSms() = n("hesabno:payambank:inbox")
        override suspend fun countUserProfile() = n("hesabno:user_profile")
    }

    private fun drive(vararg prefs: Pair<String, String>) = CloudDriveStatusRepositoryImpl { prefs.toMap()[it] }

    @Test
    fun backupTabShowsLastBackupDocumentCountAndDriveLikeVq() {
        val stored = ReadOnlyStoredValues(mapOf("hesabno:last_backup_date" to "۲۰ آذر ۱۴۰۵، ۱۴:۳۲", "hesabno:currency" to "toman"))
        val useCase = GetBackupPageUseCase(BackupPageRepositoryImpl(stored, Counts(mapOf("hesabno:transactions" to 39))), drive())
        val view = BackupPageRules.view(runBlocking { useCase() })
        assertEquals("۲۰ آذر ۱۴۰۵، ۱۴:۳۲", view.lastBackupText)
        assertTrue(view.hasBackup)
        assertEquals(39, view.documentCount)
        assertFalse(view.driveConnected)
        assertEquals("MyMoney-GoogleDrive-Backup.json", view.driveFileName)
        assertEquals("", view.driveLastSync)
        // کاملاً ریالی و فقط-خواندنی: نه ارز خوانده شد، نه local_snapshots.
        assertFalse(BackupStorageKeys.CURRENCY in stored.reads)
        assertFalse(BackupStorageKeys.LOCAL_SNAPSHOTS in stored.reads)

        val empty = BackupPageRules.view(BackupPageSource("", 0, CloudDriveStatus(false, "", "")))
        assertEquals("تاکنون پشتیبان گرفته نشده است", empty.lastBackupText)
        assertFalse(empty.hasBackup)
        assertEquals("MyMoney-GoogleDrive-Backup.json", empty.driveFileName)
    }

    @Test
    fun driveStatusFollowsGetCloudDriveStatus() {
        val connected = drive(
            "cloud_drive_uri" to "content://x", "cloud_drive_name" to "MyMoney-GoogleDrive-Backup.json", "cloud_drive_last_sync" to "1405/09/21 22:10",
        ).current()
        assertEquals(CloudDriveStatus(true, "MyMoney-GoogleDrive-Backup.json", "1405/09/21 22:10"), connected)
        assertEquals(CloudDriveStatus(false, "MyMoney-GoogleDrive-Backup.json", ""), drive("cloud_drive_uri" to "").current())
    }

    @Test
    fun dataHealthChecksThe22KeysOfScript078OnNativeData() {
        assertEquals(22, DataHealthRules.KEYS.size)
        val stored = ReadOnlyStoredValues(
            mapOf(
                "hesabno:homeWidgets" to "[\"recent\"]",
                "hesabno:exported_files" to exportedRaw,
                "hesabno:check_settlement_dates" to "{\"c1\":\"1405/10/02\"}",
            ),
        )
        val tables = mapOf("hesabno:transactions" to 39, "hesabno:accounts_v5" to 214, "hesabno:accounts" to 214, "hesabno:checks" to 0)
        val repo = BackupPageRepositoryImpl(stored, Counts(tables))
        val report = runBlocking { GetBackupPageUseCase(repo, drive()).checkHealth() }
        // جدول خالی چک‌ها = ناموجود (نه «سالم»)؛ عدد با ارقام لاتین مثل WebView.
        assertEquals(6, report.validCount)
        assertEquals("6 بخش سالم است ✓", report.resultText)
        assertTrue(report.ok)
        assertTrue(report.issues.isEmpty())
        // WebView روی localStorage مرجع (آرایه‌های خالی «[]» هم شمرده می‌شوند) «11 بخش سالم است ✓» نشان داد.
        assertEquals("11 بخش سالم است ✓", webView.getValue("healthResult").jsonPrimitive.content)
    }

    @Test
    fun dataHealthReportsCorruptedAndBomValuesAndEmptyState() {
        val stored = ReadOnlyStoredValues(
            mapOf(
                "hesabno:budgets" to "[{bad", // کلید جدول‌دار خراب که مهاجرت خام نگه داشت
                "hesabno:exported_files" to "\uFEFF[]", // BOM: JSON.parse رد می‌کند
                "hesabno:homeWidgets" to "",
            ),
        )
        val report = runBlocking {
            DataHealthRules.check(BackupPageRepositoryImpl(stored, Counts(mapOf("hesabno:transactions" to 1))).getDataHealthProbes(DataHealthRules.KEYS.map { it.first }))
        }
        assertEquals(1, report.validCount)
        assertEquals(listOf("hesabno:budgets", "hesabno:homeWidgets", "hesabno:exported_files"), report.issues.map { it.key })
        assertEquals(listOf("بودجه‌ها", "ابزارک‌های صفحه اصلی", "فایل‌های خروجی"), report.issues.map { it.name })
        assertEquals("خطا در 3 بخش", report.resultText)
        assertFalse(report.ok)
        assertEquals("داده‌ای برای بررسی وجود ندارد", DataHealthRules.check(emptyList()).resultText)
        assertEquals(
            "داده‌ای برای بررسی وجود ندارد",
            DataHealthRules.check(DataHealthRules.KEYS.map { DataHealthProbe(it.first, false, true) }).resultText,
        )
    }

    @Test
    fun exportedFilesListMatchesYqWithRealCounters() {
        val files = ExportedFilesJsonMapper.fromJson(exportedRaw)
        assertEquals(4, files.size)
        assertEquals(listOf("صورتحساب بانک ملی (PDF)", "صورتحساب بانک ملی", "فایل پشتیبان کامل سیستم (JSON)", "ترازنامه آزمایشی چهارستونی"), files.map { it.title })
        val all = ExportedFilesRules.view(files, ExportedFileTab.ALL, "")
        assertEquals(4, all.allCount)
        assertEquals(2, all.excelCount)
        assertEquals(1, all.pdfCount)
        assertEquals(4, all.visible.size)
        assertTrue(all.hasAny)
        // اصلاح ۱: WebView شمارنده‌ها را همیشه «۰» نشان می‌دهد.
        assertEquals("همه (۰)", webView.getValue("tabLabels").let { (it as kotlinx.serialization.json.JsonArray)[0].jsonPrimitive.content })
        assertEquals("۰ فایل ذخیره‌شده", webView.getValue("savedCount").jsonPrimitive.content)
        assertEquals(listOf("صورتحساب بانک ملی", "ترازنامه آزمایشی چهارستونی"), ExportedFilesRules.view(files, ExportedFileTab.EXCEL, "").visible.map { it.title })
        assertEquals(listOf("صورتحساب بانک ملی (PDF)"), ExportedFilesRules.view(files, ExportedFileTab.PDF, "").visible.map { it.title })
        assertEquals(listOf("فایل پشتیبان کامل سیستم (JSON)"), ExportedFilesRules.view(files, ExportedFileTab.ALL, "BACKUP").visible.map { it.title })
        assertEquals(3, ExportedFilesRules.view(files, ExportedFileTab.ALL, "۲۲ آذر").visible.size)
        val excel = files[1]
        assertEquals("2", excel.itemCount)
        assertEquals("۱۸.۲ کیلوبایت", excel.sizeFormatted)
        assertEquals(listOf("حساب" to "بانک ملی", "تعداد اسناد" to "۲ سند", "واحد پول" to "ریال"), excel.summaryStats)
        assertEquals(9, excel.tableHeaders.size)
        assertEquals("ردیف", excel.tableHeaders.first())
        assertEquals(listOf("۱", "۱۴۰۵/۰۹/۰۱", "۱۲"), excel.tableRows[0].take(3))
    }

    @Test
    fun jsonBackupGetsItsOwnBadgeInNative() {
        val backup = ExportedFilesJsonMapper.fromJson(exportedRaw)[2]
        assertEquals(ExportedFileBadge.BACKUP_JSON, ExportedFilesRules.badge(backup))
        // اصلاح ۲: WebView هر غیراکسل را «پی‌دی‌اف PDF» می‌زند.
        assertEquals(ExportedFileBadge.PDF, ExportedFilesRules.webViewBadge(backup))
        assertEquals("پی‌دی‌اف PDF", webView.getValue("backupBadge").jsonPrimitive.content)
    }

    @Test
    fun viewerKeepsTheRealFileNameAndParsesTheHtmlReport() {
        val files = ExportedFilesJsonMapper.fromJson(exportedRaw)
        // اصلاح ۳: WebView تاریخ نام فایل را با لایهٔ 105 به «امروز، …» تبدیل می‌کند؛ Native نام واقعی.
        assertEquals("صورتحساب_بانک ملی_1405-09-22.xlsx", files[1].filename)
        assertTrue(webView.getValue("viewerFilename").jsonPrimitive.content.contains("امروز"))
        val pdf = files[0]
        assertTrue(pdf.hasContentHtml)
        val report = assertNotNullReturn(pdf.report)
        assertEquals("گزارش صورتحساب تفکیکی", report.title)
        assertEquals("My Money · صورتحساب:", report.subtitle)
        assertEquals("بانک ملی", report.subtitleStrong)
        assertEquals(listOf("حساب", "تاریخ گزارش", "تعداد تراکنش‌ها", "واحد پول"), report.meta.map { it.key })
        assertEquals("۱۴۰۵/۰۹/۲۲", report.meta[1].value)
        assertEquals(listOf("ردیف", "تاریخ", "سند #", "شرح سند", "طرف حساب / سرفصل", "بدهکار", "بستانکار", "مانده"), report.headerRows.single().map { it.text })
        assertEquals(2, report.rows.size)
        assertEquals(listOf("۱", "۱۴۰۵/۰۹/۰۱", "۱۲", "واریز حقوق", "حقوق", "۴۵،۰۰۰،۰۰۰", "۰", "۴۵،۰۰۰،۰۰۰"), report.rows[0].map { it.text })
        assertEquals(listOf("جمع بدهکار" to "۴۵،۰۰۰،۰۰۰ ریال", "جمع بستانکار" to "۱،۲۵۰،۰۰۰ ریال", "مانده نهایی" to "۴۳،۷۵۰،۰۰۰ ریال"), report.totals.map { it.key to it.value })
        assertEquals("گزارش رسمی استخراج‌شده از نرم‌افزار My Money · ۲۲ آذر ۱۴۰۵، ۱۰:۵۸", report.footer)
        assertNull(files[1].report)
    }

    @Test
    fun searchNeverCrashesOnMissingFieldsAndInvalidValuesAreEmpty() {
        // اصلاح ۴: WebView با قلم بی‌title/createdAt در جست‌وجو TypeError می‌دهد (صفحه سفید).
        val files = ExportedFilesJsonMapper.fromJson("[{\"id\":1,\"fileType\":\"pdf\"},null,5,{\"filename\":\"a.xlsx\",\"fileType\":\"excel\",\"itemCount\":3}]")
        assertEquals(2, files.size)
        assertEquals("1", files[0].id)
        assertNull(files[0].title)
        assertEquals("3", files[1].itemCount)
        assertEquals(listOf("a.xlsx"), ExportedFilesRules.view(files, ExportedFileTab.ALL, "A.X").visible.map { it.filename })
        assertTrue(ExportedFilesRules.view(files, ExportedFileTab.ALL, "zzz").visible.isEmpty())
        assertTrue(ExportedFilesJsonMapper.fromJson("{\"a\":1}").isEmpty())
        assertTrue(ExportedFilesJsonMapper.fromJson("not json").isEmpty())
        assertTrue(ExportedFilesJsonMapper.fromJson(null).isEmpty())
        val view = ExportedFilesRules.view(emptyList(), ExportedFileTab.ALL, "")
        assertFalse(view.hasAny)
    }

    private fun <T> assertNotNullReturn(value: T?): T {
        assertNotNull(value)
        return value!!
    }
}
