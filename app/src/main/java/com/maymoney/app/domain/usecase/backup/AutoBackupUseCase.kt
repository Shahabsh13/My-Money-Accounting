package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.AutoBackupRunResult
import com.maymoney.app.domain.model.AutoBackupStatus
import com.maymoney.app.domain.model.AutoBackupTrigger
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.repository.AutoBackupFileRepository
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * «پشتیبان خودکار روزانه» (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱، B199؛ فقط Native). همان متن JSON دکمهٔ «دانلود فایل پشتیبان (JSON)»
 * ([BackupWriteRepository.manualBackup]، همان پاکت و همان قالب، پس بازیابی موجود آن را می‌خواند) در حافظهٔ خصوصی برنامه، یک فایل در
 * روز، [AutoBackupRules.KEEP] فایل آخر. حالت (کلید، زمان آخرین) فقط در `device_preferences` همین دستگاه و هرگز در پشتیبان JSON.
 * هیچ نوشتنی در دادهٔ کاربر نیست (نه `hesabno:last_backup_date`، نه بایگانی فایل‌های خروجی، نه `hesabno:currency`).
 */
class AutoBackupUseCase(
    private val backups: BackupWriteRepository,
    private val files: AutoBackupFileRepository,
    private val prefs: DevicePreferenceRepository,
    private val onboarding: OnboardingRepository,
) {
    /** اجرای اول تمام شده؟ (همان قاعدهٔ `startFirstRun` 217، بی نوشتن). */
    private suspend fun firstRunDone(): Boolean = OnboardingRules.launch(onboarding.source()) == OnboardingLaunch.NONE

    fun enabled(): Boolean = AutoBackupRules.enabledFrom(prefs.get(DevicePreferenceKey.AUTO_BACKUP_ENABLED))

    fun setEnabled(enabled: Boolean) = prefs.put(mapOf(DevicePreferenceKey.AUTO_BACKUP_ENABLED to AutoBackupRules.enabledValue(enabled)))

    suspend fun status(): AutoBackupStatus {
        val all = files.list().filter { AutoBackupRules.isAutoBackupName(it.name) }
        val order = AutoBackupRules.newestFirst(all.map { it.name })
        return AutoBackupStatus(enabled(), prefs.get(DevicePreferenceKey.AUTO_BACKUP_LAST_LABEL), order.mapNotNull { n -> all.firstOrNull { it.name == n } })
    }

    suspend fun read(name: String): String? = if (AutoBackupRules.isAutoBackupName(name)) files.read(name) else null

    /**
     * اگر موعد است ([AutoBackupRules.isDue])، پشتیبان امروز را می‌نویسد و فایل‌های قدیمی‌تر از [AutoBackupRules.KEEP] را حذف می‌کند.
     * [stamp] لحظهٔ نوشتن (نام فایل از [BackupStamp.shamsiDate] تهران). هم‌زمانی کار روزانه و باز شدن برنامه با یک قفل.
     */
    suspend fun runIfDue(trigger: AutoBackupTrigger, stamp: BackupStamp): AutoBackupRunResult = LOCK.withLock {
        if (!enabled()) return@withLock AutoBackupRunResult.DISABLED
        if (!firstRunDone()) return@withLock AutoBackupRunResult.FIRST_RUN_PENDING
        val last = prefs.get(DevicePreferenceKey.AUTO_BACKUP_LAST_TS)?.toLongOrNull()
        if (!AutoBackupRules.isDue(trigger, enabled = true, firstRunDone = true, lastMillis = last, nowMillis = stamp.timestamp)) {
            return@withLock AutoBackupRunResult.NOT_DUE
        }
        val export = runCatching { backups.manualBackup(stamp) }.getOrNull() ?: return@withLock AutoBackupRunResult.FAILED
        if (AutoBackupRules.isEmpty(export.accounts, export.documents)) return@withLock AutoBackupRunResult.EMPTY_DATABASE
        // N20: همان نام همهٔ پشتیبان‌ها (`MyMoney_1405-10-10_17-53.json`)؛ تکراری ⇒ ثانیه/شماره.
        val name = BackupNameRules.uniqueName(stamp, files.list().map { it.name })
        if (!files.write(name, export.text)) return@withLock AutoBackupRunResult.FAILED
        prefs.put(
            mapOf(
                DevicePreferenceKey.AUTO_BACKUP_LAST_TS to stamp.timestamp.toString(),
                DevicePreferenceKey.AUTO_BACKUP_LAST_LABEL to stamp.createdAt,
            ),
        )
        AutoBackupRules.retentionVictims(files.list().map { it.name }).forEach { files.delete(it) }
        AutoBackupRunResult.WRITTEN
    }

    private companion object {
        /** کار روزانه (WorkManager) و باز شدن برنامه هر کدام ظرف خود را دارند؛ قفل در سطح فرایند یک نوشتن هم‌زمان را مانع می‌شود. */
        val LOCK = Mutex()
    }
}
