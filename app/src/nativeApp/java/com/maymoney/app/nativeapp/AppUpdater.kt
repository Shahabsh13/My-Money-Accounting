package com.maymoney.app.nativeapp

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.UpdateDownload
import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.UpdateGateway
import com.maymoney.app.domain.usecase.update.UpdateRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * N30 — به‌روزرسان درون برنامهٔ نسخهٔ نصبی (تأیید مالک ۲۰۲۶-۱۲-۳۱). قاعده‌ها و قرارداد نام فایل در [UpdateRules].
 * - بررسی: `GET releases/latest` (User-Agent، ۱۵ ثانیه)، پاسخ سالم در `device_preferences` (بیرون از پشتیبان)؛ خطای شبکه/VPN ⇒ نسخهٔ ذخیره‌شده یا null.
 * - دانلود: `cacheDir/updates/<نام فایل>.part` با `Range` برای ادامه (پاسخ ۲۰۶ ⇒ افزودن، ۲۰۰ ⇒ از نو)، سپس بررسی اندازه و تغییر نام.
 * - نصب: نشست PackageInstaller (`setRequireUserAction(USER_ACTION_NOT_REQUIRED)` روی API 31+)؛ تأیید کاربر (بار اول) با [UpdateInstallReceiver].
 */
class AppUpdater private constructor(private val context: Context) : UpdateGateway {
    private val prefs: DevicePreferenceRepository by lazy { ReminderAlarms.container(context).devicePreferences }

    private fun currentCode(): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(0L)

    private fun currentName(): String = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

    /** آخرین نسخه از GitHub (یا ذخیره‌شده اگر بررسی لازم نیست/شکست خورد). */
    suspend fun latest(force: Boolean): UpdateRelease? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val last = prefs.get(DevicePreferenceKey.UPDATE_LAST_CHECK)?.toLongOrNull()
        val cached = com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(prefs.get(DevicePreferenceKey.UPDATE_LATEST_JSON))
        if (!force && !UpdateRules.due(now, last)) return@withContext cached
        val raw = runCatching { fetch(UpdateRules.API_URL) }.getOrNull() ?: return@withContext cached
        prefs.put(mapOf(DevicePreferenceKey.UPDATE_LAST_CHECK to now.toString()))
        val parsed = com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(raw)
        if (parsed != null) prefs.put(mapOf(DevicePreferenceKey.UPDATE_LATEST_JSON to raw)) else prefs.remove(listOf(DevicePreferenceKey.UPDATE_LATEST_JSON))
        parsed
    }

    override suspend fun newer(force: Boolean): UpdateRelease? =
        latest(force)?.takeIf { UpdateRules.isNewer(it, currentCode(), currentName()) }

    private fun fetch(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun dir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    fun finalFile(release: UpdateRelease): File = File(dir(), release.apkName.replace(Regex("[^A-Za-z0-9._-]"), "_"))

    override suspend fun download(release: UpdateRelease, onProgress: (Long, Long) -> Unit): UpdateDownload = withContext(Dispatchers.IO) {
        val target = finalFile(release)
        if (target.exists() && UpdateRules.sizeOk(target.length(), release.apkSize)) return@withContext UpdateDownload.Done(target.path)
        // فایل‌های نسخه‌های دیگر پاک می‌شوند.
        dir().listFiles()?.filter { !it.name.startsWith(target.name) }?.forEach { it.delete() }
        val part = File(target.path + ".part")
        if (release.apkSize > 0 && part.length() > release.apkSize) part.delete()
        try {
            var have = part.length()
            val c = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/octet-stream")
                if (have > 0) setRequestProperty("Range", "bytes=$have-")
            }
            try {
                val code = c.responseCode
                val append = code == 206 && have > 0
                if (code != 200 && code != 206) return@withContext UpdateDownload.Failed(UpdateRules.ERROR_NETWORK)
                if (!append) have = 0
                val total = if (release.apkSize > 0) release.apkSize else have + c.contentLengthLong.coerceAtLeast(0)
                c.inputStream.use { input ->
                    FileOutputStream(part, append).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = have
                        var lastReport = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            if (done - lastReport >= 128 * 1024) { lastReport = done; onProgress(done, total) }
                        }
                        onProgress(done, total)
                    }
                }
            } finally {
                c.disconnect()
            }
        } catch (e: IOException) {
            val msg = if (e.message?.contains("ENOSPC") == true) UpdateRules.ERROR_SPACE else UpdateRules.ERROR_NETWORK
            return@withContext UpdateDownload.Failed(msg)
        }
        if (!UpdateRules.sizeOk(part.length(), release.apkSize)) {
            if (release.apkSize > 0 && part.length() > release.apkSize) part.delete()
            return@withContext UpdateDownload.Failed(UpdateRules.ERROR_SIZE)
        }
        if (!part.renameTo(target)) return@withContext UpdateDownload.Failed(UpdateRules.ERROR_SPACE)
        UpdateDownload.Done(target.path)
    }

    override fun canInstall(): Boolean = Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    override fun requestInstallPermission() {
        if (Build.VERSION.SDK_INT < 26) return
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        UpdateInstallReceiver.launch(context, intent)
    }

    override suspend fun install(path: String): String? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext UpdateRules.ERROR_SIZE
        runCatching {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(file.length())
                if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                file.inputStream().use { input ->
                    session.openWrite("base.apk", 0, file.length()).use { out ->
                        input.copyTo(out, 64 * 1024)
                        session.fsync(out)
                    }
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val pi = PendingIntent.getBroadcast(context, id, Intent(context, UpdateInstallReceiver::class.java).setPackage(context.packageName), flags)
                session.commit(pi.intentSender)
            }
            null
        }.getOrElse { "نصب شروع نشد: ${it.message ?: it.javaClass.simpleName}" }
    }

    override fun postpone(release: UpdateRelease) {
        prefs.put(mapOf(DevicePreferenceKey.UPDATE_POSTPONED to release.key))
    }

    override fun postponed(release: UpdateRelease): Boolean = prefs.get(DevicePreferenceKey.UPDATE_POSTPONED) == release.key

    /** کار روزانه: نسخهٔ تازه‌تر ⇒ یک اعلان سیستمی برای هر نسخه. */
    suspend fun checkAndNotify() {
        val r = newer(force = true) ?: return
        if (prefs.get(DevicePreferenceKey.UPDATE_NOTIFIED) == r.key) return
        if (UpdateNotifier.showAvailable(context, r)) prefs.put(mapOf(DevicePreferenceKey.UPDATE_NOTIFIED to r.key))
    }

    /** پس از به‌روزرسانی: فایل‌های دانلود پاک می‌شوند. */
    fun cleanup() {
        runCatching { File(context.cacheDir, "updates").deleteRecursively() }
    }

    companion object {
        private const val TIMEOUT_MS = 15_000
        private const val USER_AGENT = "MyMoney-Android-Updater"

        @Volatile private var instance: AppUpdater? = null

        fun get(context: Context): AppUpdater =
            instance ?: synchronized(this) { instance ?: AppUpdater(context.applicationContext).also { instance = it } }
    }
}
