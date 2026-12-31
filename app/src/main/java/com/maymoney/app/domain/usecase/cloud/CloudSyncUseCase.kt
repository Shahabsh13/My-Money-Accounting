package com.maymoney.app.domain.usecase.cloud

import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.CloudBackupFile
import com.maymoney.app.domain.model.CloudDriveException
import com.maymoney.app.domain.model.CloudRestoreText
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.model.CloudSyncStatus
import com.maymoney.app.domain.model.CloudTokenResult
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.CloudBackupCipher
import com.maymoney.app.domain.repository.CloudDriveRepository
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.GoogleAccountGateway
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.backup.BackupNameRules
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱) — همگام‌سازی پشتیبان با پوشهٔ پنهان برنامه در گوگل درایو (`appDataFolder`):
 * - متن بارگذاری‌شده همان JSON «دانلود فایل پشتیبان» است ([BackupWriteRepository.manualBackup])، پس بازیابی موجود (جایگزینی/ادغام) آن را
 *   می‌خواند؛ اگر رمزگذاری روشن باشد، همان قالب پشتیبان رمزگذاری‌شده ([CloudBackupCipher]). نام: [BackupNameRules].
 * - ابر فقط ۱۰ پشتیبان آخر را نگه می‌دارد ([CloudSyncRules.retentionVictims]).
 * - پیوند حساب، زمان آخرین همگام‌سازی، صف تغییرها و گذرواژه فقط در `device_preferences` همین دستگاه؛ هرگز در پشتیبان JSON. هیچ نوشتن در
 *   دادهٔ کاربر (نه `hesabno:last_backup_date`، نه بایگانی فایل‌های خروجی، نه `hesabno:currency`) — وگرنه هر همگام‌سازی خودش تغییر تازه
 *   می‌ساخت.
 * - پیش از پایان اجرای اول هیچ بارگذاری‌ای نیست (دادهٔ seed روی پشتیبان‌های واقعی ابر نمی‌نشیند).
 */
class CloudSyncUseCase(
    private val backups: BackupWriteRepository,
    private val drive: CloudDriveRepository,
    private val gateway: GoogleAccountGateway?,
    private val prefs: DevicePreferenceRepository,
    private val cipher: CloudBackupCipher,
    private val onboarding: OnboardingRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** ورود با گوگل در این نسخه هست (نسخهٔ نصبی)؛ پیش‌نمایش debug و آزمون‌های قدیمی: نه. */
    val available: Boolean get() = gateway != null

    fun status(): CloudSyncStatus = CloudSyncStatus(
        email = prefs.get(DevicePreferenceKey.CLOUD_EMAIL)?.takeIf { it.isNotBlank() },
        lastSyncMillis = prefs.get(DevicePreferenceKey.CLOUD_LAST_SYNC_TS)?.toLongOrNull(),
        encrypted = !prefs.get(DevicePreferenceKey.CLOUD_PASSPHRASE).isNullOrEmpty(),
        pending = isPending(),
        lastOutcome = CloudSyncRules.outcomeFrom(prefs.get(DevicePreferenceKey.CLOUD_LAST_OUTCOME)),
    )

    private fun email(): String? = prefs.get(DevicePreferenceKey.CLOUD_EMAIL)?.takeIf { it.isNotBlank() }

    private fun isPending(): Boolean = CloudSyncRules.isPending(
        prefs.get(DevicePreferenceKey.CLOUD_CHANGE_MARK)?.toLongOrNull(),
        prefs.get(DevicePreferenceKey.CLOUD_SYNCED_MARK)?.toLongOrNull(),
    )

    /** تغییری در صف هست و حساب پیوند دارد (باز شدن برنامه/برگشت شبکه ⇒ بارگذاری). */
    fun hasPending(): Boolean = email() != null && isPending()

    /** «ورود با گوگل» (فقط با لمس کاربر): انتخاب حساب و رضایت `drive.appdata`؛ موفقیت ⇒ پیوند این دستگاه. */
    suspend fun signIn(): com.maymoney.app.domain.model.CloudAuthResult {
        val g = gateway ?: return com.maymoney.app.domain.model.CloudAuthResult.Unavailable(UNAVAILABLE_TEXT)
        val result = g.signIn()
        if (result is com.maymoney.app.domain.model.CloudAuthResult.Linked) link(result.email)
        return result
    }

    /** پس از «ورود با گوگل»: پیوند این دستگاه. */
    fun link(email: String) {
        prefs.put(mapOf(DevicePreferenceKey.CLOUD_EMAIL to email.trim()))
        prefs.remove(listOf(DevicePreferenceKey.CLOUD_LAST_OUTCOME))
    }

    /** «خروج از حساب»: پیوند، صف، زمان آخرین همگام‌سازی و گذرواژه پاک می‌شوند (پشتیبان‌های ابر دست نمی‌خورند). */
    suspend fun unlink() {
        runCatching { gateway?.signOut() }
        prefs.remove(DevicePreferenceKey.CLOUD_KEYS)
    }

    /** تغییر دادهٔ کاربر (Room) ⇒ در صف بارگذاری؛ بی پیوند ⇒ هیچ. true = در صف رفت. */
    fun markChanged(): Boolean {
        if (email() == null) return false
        val previous = prefs.get(DevicePreferenceKey.CLOUD_CHANGE_MARK)?.toLongOrNull()
        prefs.put(mapOf(DevicePreferenceKey.CLOUD_CHANGE_MARK to CloudSyncRules.nextChangeMark(previous, clock()).toString()))
        return true
    }

    /** رمزگذاری پشتیبان ابری: گذرواژه (دست‌کم ۱۲ نویسه) یا null = خاموش. پیام خطا یا null. */
    fun setPassphrase(passphrase: String?): String? {
        if (passphrase == null) {
            prefs.remove(listOf(DevicePreferenceKey.CLOUD_PASSPHRASE))
        } else {
            CloudSyncRules.passphraseError(passphrase)?.let { return it }
            prefs.put(mapOf(DevicePreferenceKey.CLOUD_PASSPHRASE to passphrase))
        }
        // متن بعدی ابر (رمزدار/بی‌رمز) با قبلی فرق دارد، حتی با دادهٔ یکسان.
        prefs.remove(listOf(DevicePreferenceKey.CLOUD_FINGERPRINT))
        return null
    }

    private sealed interface Step<out T> {
        data class Ok<T>(val value: T) : Step<T>
        data class Fail(val outcome: CloudSyncOutcome, val message: String) : Step<Nothing>
    }

    /** توکن + [block]؛ ۴۰۱ ⇒ پاک کردن توکن و یک تلاش دوباره. */
    private suspend fun <T> withToken(email: String, interactive: Boolean, block: suspend (String) -> T): Step<T> {
        val g = gateway ?: return Step.Fail(CloudSyncOutcome.UNAVAILABLE, UNAVAILABLE_TEXT)
        var retried = false
        while (true) {
            val token = when (val t = g.accessToken(email, interactive)) {
                is CloudTokenResult.Token -> t.value
                CloudTokenResult.NeedsSignIn -> return Step.Fail(CloudSyncOutcome.NEEDS_SIGN_IN, NEEDS_SIGN_IN_TEXT)
                is CloudTokenResult.Unavailable -> return Step.Fail(CloudSyncOutcome.UNAVAILABLE, t.message)
                is CloudTokenResult.NetworkError -> return Step.Fail(CloudSyncOutcome.NETWORK_ERROR, NETWORK_TEXT)
            }
            try {
                return Step.Ok(block(token))
            } catch (e: CloudDriveException) {
                when (e.kind) {
                    CloudDriveException.Kind.AUTH -> {
                        runCatching { g.invalidate(token) }
                        if (retried) return Step.Fail(CloudSyncOutcome.NEEDS_SIGN_IN, NEEDS_SIGN_IN_TEXT)
                        retried = true
                    }
                    CloudDriveException.Kind.NETWORK -> return Step.Fail(CloudSyncOutcome.NETWORK_ERROR, NETWORK_TEXT)
                    CloudDriveException.Kind.SERVER -> return Step.Fail(CloudSyncOutcome.FAILED, FAILED_TEXT)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                return Step.Fail(CloudSyncOutcome.FAILED, FAILED_TEXT)
            }
        }
    }

    private fun record(outcome: CloudSyncOutcome): CloudSyncOutcome {
        when (outcome) {
            CloudSyncOutcome.UPLOADED, CloudSyncOutcome.UNCHANGED -> prefs.remove(listOf(DevicePreferenceKey.CLOUD_LAST_OUTCOME))
            CloudSyncOutcome.NEEDS_SIGN_IN, CloudSyncOutcome.NETWORK_ERROR, CloudSyncOutcome.UNAVAILABLE, CloudSyncOutcome.FAILED ->
                prefs.put(mapOf(DevicePreferenceKey.CLOUD_LAST_OUTCOME to outcome.name))
            else -> Unit
        }
        return outcome
    }

    /**
     * یک همگام‌سازی. [force] («همگام‌سازی الان») حتی بی تغییر تازه یک نسخه بالا می‌برد؛ بارگذاری خودکار فقط وقتی تغییری در صف است و
     * دادهٔ پشتیبان با آخرین بارگذاری فرق دارد. [interactive] = اجازهٔ پنجرهٔ رضایت گوگل (فقط لمس کاربر).
     */
    suspend fun sync(stamp: BackupStamp, force: Boolean, interactive: Boolean = false): CloudSyncOutcome = LOCK.withLock {
        val email = email() ?: return@withLock CloudSyncOutcome.NOT_LINKED
        if (gateway == null) return@withLock CloudSyncOutcome.UNAVAILABLE
        if (OnboardingRules.launch(onboarding.source()) != OnboardingLaunch.NONE) return@withLock CloudSyncOutcome.FIRST_RUN_PENDING
        val mark = prefs.get(DevicePreferenceKey.CLOUD_CHANGE_MARK)
        if (!force && !isPending()) return@withLock CloudSyncOutcome.UNCHANGED
        val export = runCatching { backups.manualBackup(stamp) }.getOrNull() ?: return@withLock record(CloudSyncOutcome.FAILED)
        fun settle() { prefs.put(mapOf(DevicePreferenceKey.CLOUD_SYNCED_MARK to (mark ?: "0"))) }
        if (export.accounts <= 0 && export.documents <= 0) {
            settle()
            return@withLock CloudSyncOutcome.EMPTY_DATABASE
        }
        val fingerprint = runCatching { cipher.fingerprint(export.text) }.getOrDefault("")
        if (!force && fingerprint.isNotEmpty() && fingerprint == prefs.get(DevicePreferenceKey.CLOUD_FINGERPRINT)) {
            settle()
            return@withLock record(CloudSyncOutcome.UNCHANGED)
        }
        val passphrase = prefs.get(DevicePreferenceKey.CLOUD_PASSPHRASE)?.takeIf { it.isNotEmpty() }
        val payload = if (passphrase != null) {
            runCatching { cipher.encrypt(export.text, passphrase) }.getOrNull() ?: return@withLock record(CloudSyncOutcome.FAILED)
        } else {
            export.text
        }
        val step = withToken(email, interactive) { token ->
            val existing = drive.list(token)
            val name = BackupNameRules.uniqueName(stamp, existing.map { it.name })
            val uploaded = drive.upload(token, name, payload)
            // نگه‌داری ۱۰ نسخه؛ شکست حذف همگام‌سازی را ناموفق نمی‌کند (دفعهٔ بعد دوباره حذف می‌شود).
            for (victim in CloudSyncRules.retentionVictims(existing.filter { it.id != uploaded.id } + uploaded)) {
                runCatching { drive.delete(token, victim.id) }
            }
            uploaded
        }
        when (step) {
            is Step.Ok -> {
                prefs.put(
                    mapOf(
                        DevicePreferenceKey.CLOUD_LAST_SYNC_TS to clock().toString(),
                        DevicePreferenceKey.CLOUD_SYNCED_MARK to (mark ?: "0"),
                        DevicePreferenceKey.CLOUD_FINGERPRINT to fingerprint,
                    ),
                )
                record(CloudSyncOutcome.UPLOADED)
            }
            is Step.Fail -> record(step.outcome)
        }
    }

    /** پشتیبان‌های ابر، تازه‌ترین اول (فقط نام‌های My Money)؛ شکست ⇒ نتیجه و پیام. */
    suspend fun listBackups(interactive: Boolean = false): Pair<List<CloudBackupFile>, CloudRestoreText.Failed?> {
        val email = email() ?: return emptyList<CloudBackupFile>() to CloudRestoreText.Failed(CloudSyncOutcome.NOT_LINKED, NOT_LINKED_TEXT)
        return when (val step = withToken(email, interactive) { drive.list(it) }) {
            is Step.Ok -> CloudSyncRules.newestFirst(step.value) to null
            is Step.Fail -> emptyList<CloudBackupFile>() to CloudRestoreText.Failed(step.outcome, step.message)
        }
    }

    /**
     * متن تازه‌ترین پشتیبان ابر برای بازیابی. رمزدار ⇒ [passphrase] یا گذرواژهٔ ذخیره‌شده؛ گذرواژهٔ درستِ تازه رمزگذاری را با همان گذرواژه
     * روشن می‌کند (پشتیبان‌های بعدی هم مثل ابر رمزدار می‌مانند).
     */
    suspend fun latestText(passphrase: String? = null, interactive: Boolean = false): CloudRestoreText {
        val email = email() ?: return CloudRestoreText.Failed(CloudSyncOutcome.NOT_LINKED, NOT_LINKED_TEXT)
        val step = withToken(email, interactive) { token ->
            val latest = CloudSyncRules.latest(drive.list(token)) ?: return@withToken null
            latest to drive.download(token, latest.id)
        }
        val (file, text) = when (step) {
            is Step.Fail -> return CloudRestoreText.Failed(step.outcome, step.message)
            is Step.Ok -> step.value ?: return CloudRestoreText.NoBackups
        }
        if (!cipher.isEncrypted(text)) return CloudRestoreText.Ready(text, file.name)
        val key = passphrase ?: prefs.get(DevicePreferenceKey.CLOUD_PASSPHRASE)?.takeIf { it.isNotEmpty() }
            ?: return CloudRestoreText.NeedsPassword(file.name, wrong = false)
        val plain = runCatching { cipher.decrypt(text, key) }.getOrNull() ?: return CloudRestoreText.NeedsPassword(file.name, wrong = passphrase != null)
        if (passphrase != null && CloudSyncRules.passphraseError(passphrase) == null) {
            prefs.put(mapOf(DevicePreferenceKey.CLOUD_PASSPHRASE to passphrase))
        }
        return CloudRestoreText.Ready(plain, file.name)
    }

    companion object {
        /** کار پس‌زمینه و صفحه هر کدام ظرف خود را دارند؛ قفل در سطح فرایند دو بارگذاری هم‌زمان را مانع می‌شود. */
        private val LOCK = Mutex()

        const val UNAVAILABLE_TEXT = "ورود با گوگل در این نسخه در دسترس نیست."
        const val NEEDS_SIGN_IN_TEXT = "دسترسی به گوگل درایو منقضی شده است؛ دوباره «ورود با گوگل» را بزنید."
        const val NETWORK_TEXT = "اتصال به گوگل برقرار نشد (اینترنت یا VPN را بررسی کنید)؛ وقتی شبکه برگردد خودکار دوباره تلاش می‌شود."
        const val FAILED_TEXT = "همگام‌سازی با گوگل درایو انجام نشد؛ بعداً دوباره تلاش کنید."
        const val NOT_LINKED_TEXT = "حساب گوگلی متصل نیست."
    }
}
