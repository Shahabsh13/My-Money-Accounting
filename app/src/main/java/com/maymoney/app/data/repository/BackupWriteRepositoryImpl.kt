package com.maymoney.app.data.repository

import com.maymoney.app.data.backup.BackupEnvelopeWriter
import com.maymoney.app.data.backup.BackupExcelWriter
import com.maymoney.app.data.backup.BackupFileParser
import com.maymoney.app.data.backup.BackupResetComposer
import com.maymoney.app.data.backup.BackupRestoreComposer
import com.maymoney.app.data.backup.LegacyStorageEncoder
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.migration.LegacySnapshot
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.data.migration.NativeSnapshotWriter
import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupJsonExport
import com.maymoney.app.domain.model.BackupNewAccount
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.BackupWriteResult
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository
import com.maymoney.app.domain.usecase.backup.BackupAnalysisRules
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import com.maymoney.app.domain.usecase.backup.BackupWriteRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * پیاده‌سازی [BackupWriteRepository]. [read] کل پایگاه را به [LegacySnapshot] می‌خواند، [writer] پاک/نوشتن جدول‌ها (همان مسیر آزمودهٔ
 * مهاجرت و seed)، [values] خواندن/نوشتن تک‌کلید `stored_values`، [defaults] مقدارهای ریست (`native/reset-defaults.json`) و [clock]
 * `__hesabnoNextId`. هر بازنویسی کامل در یک تراکنش با بازخوانی و تطبیق (ناهمخوانی ⇒ استثنا ⇒ برگشت).
 */
class BackupWriteRepositoryImpl(
    private val read: suspend () -> LegacySnapshot,
    private val writer: NativeSnapshotWriter,
    private val transactionRunner: TransactionRunner,
    private val exported: ExportedFilesWriteRepository,
    private val defaults: () -> Map<String, String>,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : BackupWriteRepository {
    private var lastId = 0L

    private fun nextId(): Long {
        val now = clock()
        lastId = if (now > lastId) now else lastId + 1
        return lastId
    }

    private suspend fun storage(): Map<String, String> = LegacyStorageEncoder.encode(read())

    /** بازنویسی کامل پایگاه از [target] در یک تراکنش، با تطبیق بازخوانی. */
    private suspend fun commit(target: Map<String, String>) {
        val snapshot = LegacySnapshotParser.parse(target)
        val expected = LegacyStorageEncoder.canonical(LegacyStorageEncoder.encode(snapshot))
        transactionRunner.inTransaction {
            writer.clearAll()
            writer.writeAll(snapshot)
            val actual = LegacyStorageEncoder.canonical(LegacyStorageEncoder.encode(read()))
            check(actual == expected) { "backup write verification failed" }
        }
    }

    private suspend fun apply(result: com.maymoney.app.data.backup.BackupComposeResult): BackupWriteResult {
        val target = result.target ?: return BackupWriteResult(false, result.error)
        return runCatching { commit(target) }.fold(
            onSuccess = { BackupWriteResult(true, result.toast) },
            onFailure = { BackupWriteResult(false, BackupRestoreComposer.ERROR_APPLY) },
        )
    }

    override suspend fun manualBackup(stamp: BackupStamp): BackupJsonExport = withContext(io) {
        val s = storage()
        val (accounts, documents) = BackupEnvelopeWriter.counts(s)
        BackupJsonExport(BackupEnvelopeWriter.manual(s, stamp), BackupWriteRules.manualFilename(stamp), accounts, documents)
    }

    override suspend fun recordManualBackup(stamp: BackupStamp, savedName: String, bytes: Int, accounts: Int, documents: Int) = withContext(io) {
        exported.prepend(BackupWriteRules.manualRecord(stamp, savedName, bytes, accounts, documents))
        writer.writeValue(BackupStorageKeys.LAST_BACKUP_DATE, stamp.createdAt)
    }

    override suspend fun markBackupDate(createdAt: String) = withContext(io) { writer.writeValue(BackupStorageKeys.LAST_BACKUP_DATE, createdAt) }

    override suspend fun excelBackup(stamp: BackupStamp): ExportFile = withContext(io) {
        val file = BackupExcelWriter.excel(storage(), stamp)
        exported.prepend(file.record)
        file
    }

    override suspend fun beforeResetBackup(timestamp: Long, isoDate: String): Pair<String, String> = withContext(io) {
        BackupEnvelopeWriter.beforeResetName(isoDate) to BackupEnvelopeWriter.beforeReset(storage(), timestamp, isoDate)
    }

    private fun parseObject(text: String): JsonObject? = runCatching { LegacyJson.parseToJsonElement(text) as? JsonObject }.getOrNull()

    override suspend fun preview(text: String, today: String): BackupFilePreview? = withContext(io) {
        val file = BackupFileParser.parse(text)
        if (!file.validJson || !BackupAnalysisRules.routesToMyMoney(file)) return@withContext null
        val s = storage()
        val current = (BackupEnvelopeWriter.parsed(s, "hesabno:accounts_v5") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val names = current.map { (it["name"] as? JsonPrimitive)?.content }
        val analysis = BackupAnalysisRules.analyze(file, names, today)
        val root = parseObject(text) ?: JsonObject(emptyMap())
        val fresh = BackupRestoreComposer.newAccounts(root, current)
        fun str(o: JsonObject, k: String) = o[k]?.let { (it as? JsonPrimitive)?.content }
        val txs = (root["transactions"] as? JsonArray).orEmpty()
        val samples = txs.take(5).map { e ->
            val o = e as? JsonObject ?: JsonObject(emptyMap())
            listOf(str(o, "title"), str(o, "account"), str(o, "category"), str(o, "amount"), str(o, "date"))
        }
        val report = JsonObject(
            linkedMapOf(
                "منبع" to JsonPrimitive(analysis.sourceTitle),
                "تعداد_اسناد" to JsonPrimitive(analysis.transactionsCount),
                "تعداد_حساب_های_جدید" to JsonPrimitive(fresh.size),
                "لیست_حساب_های_جدید" to JsonArray(fresh.map { JsonPrimitive("${str(it, "name")} (${str(it, "group")})") }),
                "محدوده_تاریخ" to JsonObject(linkedMapOf("from" to JsonPrimitive(analysis.dateFrom), "to" to JsonPrimitive(analysis.dateTo))),
                "واحد_ارزی" to JsonPrimitive(analysis.detectedCurrency),
                "نمونه_اسناد" to JsonArray(txs.take(3)),
            ),
        )
        BackupFilePreview(
            analysis,
            fresh.map { BackupNewAccount(str(it, "name")!!.trim(), str(it, "group")) },
            names.filterNotNull(),
            samples,
            JsJsonPrettyPrinter.print(report),
        )
    }

    override suspend fun restore(text: String, choice: BackupRestoreChoice, stamp: BackupStamp): BackupWriteResult = withContext(io) {
        val root = parseObject(text) ?: return@withContext BackupWriteResult(false, BackupRestoreComposer.ERROR_APPLY)
        val title = "پشتیبان رسمی نرم‌افزار My Money (JSON)"
        apply(BackupRestoreComposer.restore(storage(), root, choice, stamp, title, ::nextId))
    }

    override suspend fun onboardingRestore(text: String): BackupWriteResult = withContext(io) { apply(BackupRestoreComposer.onboarding(storage(), text)) }

    override suspend fun reset(): BackupWriteResult = withContext(io) { apply(BackupResetComposer.reset(storage(), defaults())) }

    override suspend fun hasResetSafety(): Boolean = withContext(io) { !writer.readValue(BackupResetComposer.SAFETY_KEY).isNullOrEmpty() }

    override suspend fun restoreResetSafety(): BackupWriteResult = withContext(io) { apply(BackupResetComposer.safetyRestore(storage())) }

    override suspend fun lockState(): Pair<String?, String?> = withContext(io) { writer.readValue("hesabno:lock") to writer.readValue("hesabno:pin") }

    override suspend fun safeRepair(key: String): String? = withContext(io) {
        val current = storage()
        val raw = current[key]
        val impossible = "تعمیر بدون احتمال از دست رفتن اطلاعات ممکن نیست؛ داده‌ها تغییر نکردند."
        if (raw == null || !raw.startsWith('\uFEFF')) return@withContext impossible
        val repaired = raw.substring(1)
        if (runCatching { LegacyJson.parseToJsonElement(repaired) }.isFailure) return@withContext impossible
        if ((key == "hesabno:transactions" || key == "hesabno:checks") && "data:" in repaired) {
            return@withContext "تعمیر ایمن این بخش با پیوست‌ها در دسترس نیست؛ داده‌ها تغییر نکردند."
        }
        val ok = runCatching { commit(current + (key to repaired)) }.isSuccess
        if (ok) null else "ثبت تعمیر تأیید نشد؛ وضعیت داده را بررسی کنید."
    }

    override suspend fun counts(): Pair<Int, Int> = withContext(io) { BackupEnvelopeWriter.counts(storage()) }
}
