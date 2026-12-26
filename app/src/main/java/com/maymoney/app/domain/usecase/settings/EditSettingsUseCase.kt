package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.NotificationDraft
import com.maymoney.app.domain.model.SecurityDraft
import com.maymoney.app.domain.model.SecuritySaveResult
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SettingsWriteRepository

/**
 * کنش‌های نوشتنی «تنظیمات پایه» (فاز C، برش C-8): پنجرهٔ «قفل امنیتی برنامه»، «اعلان‌ها» (+ زبانهٔ «چک وام و قسط») و
 * «جداسازی ارقام». هر پنجره از مقدار ذخیره‌شده باز می‌شود (B114) و فقط در `stored_values` پایگاه پیش‌نمایش می‌نویسد.
 */
class EditSettingsUseCase(
    private val page: SettingsPageRepository,
    private val write: SettingsWriteRepository,
) {
    suspend fun openSecurity(): SecurityDraft = SecuritySettingsRules.open(write.getSecuritySource())

    /** «ذخیره تنظیمات»: نتیجهٔ قاعده؛ فقط وقتی [SecuritySaveResult.saved] نوشته می‌شود (بیومتریک هرگز بی PIN معتبر). */
    suspend fun saveSecurity(draft: SecurityDraft): SecuritySaveResult {
        val result = SecuritySettingsRules.save(draft)
        if (result.saved) write.saveSecurity(result.pin, result.lock, result.biometric)
        return result
    }

    suspend fun openNotifications(): NotificationDraft = NotificationSettingsRules.open(page.getSettingsSource())

    suspend fun setReminder(on: Boolean) = write.saveReminder(on)

    suspend fun setReminderTime(time: String) = write.saveReminderTime(time)

    /** «تأیید» زبانهٔ «چک وام و قسط». */
    suspend fun saveCheckAlertDays(days: String) {
        require(NotificationSettingsRules.OPTIONS.any { it.value == days }) { "unknown option $days" }
        write.saveCheckAlertDays(days)
    }

    suspend fun openNumberFormat(): String {
        val s = page.getSettingsSource()
        return SettingsPageRules.numberFormat(s.numFormatRaw, s.numberFormatRaw)
    }

    suspend fun saveNumberFormat(id: String) {
        require(NumberFormatRules.OPTIONS.any { it.id == id }) { "unknown format $id" }
        write.saveNumberFormat(id)
    }
}
