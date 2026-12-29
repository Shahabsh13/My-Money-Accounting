package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * برگردان خالص «ریست برنامه» روی نگاشت localStorage:
 * - [reset] = `finishReset` اسکریپت 108 (نسخهٔ ایمنی `hesabno:reset_safety_backup` از ۲۴ کلید، پاک کردن همان ۲۴ کلید و کلیدهای اجرای
 *   اول/قفل، سرفصل‌های پیش‌فرض) **به‌علاوهٔ** آنچه بوت دوبارهٔ WebView پس از `__hesabnoSoftReload` می‌نویسد (اسکریپت‌های اجرای اول و
 *   پیش‌فرض‌های React)؛ مقدارها از [defaults] (منبع `native/reset-defaults.json` که `tools/js/native-backup-write-fixtures.cjs` با کد واقعی
 *   می‌سازد). پس از ریست، اجرای اول (217) دوباره نمایش داده می‌شود و قفل برداشته می‌شود — درست مثل WebView.
 * - [safetyRestore] = دکمهٔ اسکریپت 205 «بازگرداندن داده‌های قبل از آخرین ریست» (`restoreResetData` روی همان نسخهٔ ایمنی، سپس حذف آن).
 */
object BackupResetComposer {
    const val SAFETY_KEY = "hesabno:reset_safety_backup"
    const val SAFETY_FAILED = "بازیابی ممکن نشد."
    val RESET_STATE_KEYS: List<String> = listOf(
        "hesabno:first_run_intro_done", "hesabno:first_run_profile_done", "hesabno:first_run_profile_in_progress",
        "hesabno:permissions", "hesabno:lock", "hesabno:pin", "hesabno:biometric",
    )

    fun reset(current: Map<String, String>, defaults: Map<String, String>): BackupComposeResult {
        val target = LinkedHashMap(current)
        target[SAFETY_KEY] = JsJsonPrettyPrinter.compact(BackupEnvelopeWriter.capture(current, blankArchives = false))
        BackupStorageKeys.CURRENT.forEach { target.remove(it) }
        RESET_STATE_KEYS.forEach { target.remove(it) }
        defaults.forEach { (k, v) -> if (k != BackupStorageKeys.CURRENCY) target[k] = v }
        return BackupComposeResult(target)
    }

    /** آیا دکمهٔ 205 نمایش داده شود (`localStorage.getItem(KEY)` ناخالی). */
    fun hasSafety(current: Map<String, String>): Boolean = !current[SAFETY_KEY].isNullOrEmpty()

    fun safetyRestore(current: Map<String, String>): BackupComposeResult {
        val data = runCatching { LegacyJson.parseToJsonElement(current[SAFETY_KEY] ?: "null") as? JsonObject }.getOrNull()
        if (!BackupRestoreComposer.validateResetData(data)) return BackupComposeResult(null, SAFETY_FAILED)
        val target = LinkedHashMap(current)
        for ((k, v) in data!!) {
            if (k == BackupStorageKeys.CURRENCY) continue
            if (v == JsonNull) target.remove(k) else target[k] = (v as JsonPrimitive).content
        }
        target.remove(SAFETY_KEY)
        return BackupComposeResult(target)
    }
}
