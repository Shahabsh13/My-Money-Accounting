package com.maymoney.app.ui.feature.backup

import com.maymoney.app.data.mapper.ExportedFilesJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.model.DataHealthProbe
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.backup.DataHealthRules
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.ui.feature.exported.ExportedFilesViewModel
import java.io.File
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * دادهٔ مصنوعی مرجع‌های بند ۷ (`work/ref-item7/seed7.cjs`): آخرین پشتیبان «۲۰ آذر ۱۴۰۵، ۱۴:۳۲»، ۳۹ سند، چهار خروجی
 * (`backup/exported-files-reference.json`) و امروز ۱۴۰۵/۰۹/۲۲. [Stored] هر نوشتن و هر خواندن کلید را می‌شمارد؛
 * `hesabno:currency = toman` هست تا ثابت شود خوانده نمی‌شود.
 */
object BackupTestData {
    val today = JalaliDate(1405, 9, 22)

    class Stored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        val reads = mutableListOf<String>()
        override suspend fun get(storageKey: String): StoredValue? {
            reads += storageKey
            return values[storageKey]?.let { StoredValue(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValue> = error("not used")
        override suspend fun save(value: StoredValue) { writes++ }
    }

    fun stored(theme: String?): Stored = Stored(buildMap {
        put("hesabno:currency", "toman")
        put("hesabno:local_snapshots", "[{\"id\":\"snap-1\"}]")
        if (theme != null) put("hesabno:theme", theme)
    })

    /** سلامت ۱۱ بخش (مثل مرجع WebView «11 بخش سالم است ✓»). */
    val healthyProbes: List<DataHealthProbe> = DataHealthRules.KEYS.mapIndexed { i, (key, _) -> DataHealthProbe(key, i < 11, true) }

    data class BackupFixture(val vm: BackupViewModel, val stored: Stored, val healthChecks: () -> Int)

    fun backup(
        theme: String? = null,
        lastBackup: String? = "۲۰ آذر ۱۴۰۵، ۱۴:۳۲",
        drive: CloudDriveStatus = CloudDriveStatus(false, "MyMoney-GoogleDrive-Backup.json", ""),
        probes: List<DataHealthProbe> = healthyProbes,
    ): BackupFixture {
        val stored = stored(theme)
        var checks = 0
        val vm = BackupViewModel(
            getPage = { BackupPageSource(lastBackup, 39, drive) },
            checkHealth = { checks++; DataHealthRules.check(probes) },
            storedValues = stored,
            today = { today },
        )
        return BackupFixture(vm, stored) { checks }
    }

    val exportedRaw: String by lazy {
        LegacyJson.parseToJsonElement(
            BackupTestData::class.java.getResourceAsStream("/backup/exported-files-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject.getValue("exportedFiles").jsonPrimitive.content
    }

    internal val logoTable: Map<String, String> by lazy {
        listOf("src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}", "app/src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}")
            .map { File(it) }.firstOrNull { it.exists() }?.let { BankLogoRepositoryImpl.parse(it.readText()) } ?: emptyMap()
    }

    data class ExportedFixture(val vm: ExportedFilesViewModel, val stored: Stored)

    fun exported(theme: String? = null, files: List<ExportedFileRecord> = ExportedFilesJsonMapper.fromJson(exportedRaw)): ExportedFixture {
        val stored = stored(theme)
        val vm = ExportedFilesViewModel(
            getFiles = { files },
            getLogos = { list ->
                list.flatMap { f -> f.summaryStats.map { it.second } }.toSet().mapNotNull { v ->
                    ChequePageRules.bankLogoKey(v)?.let { k -> logoTable[k]?.let(BankLogoRepositoryImpl::decode)?.let { v to it } }
                }.toMap()
            },
            storedValues = stored,
            today = { today },
        )
        return ExportedFixture(vm, stored)
    }
}
