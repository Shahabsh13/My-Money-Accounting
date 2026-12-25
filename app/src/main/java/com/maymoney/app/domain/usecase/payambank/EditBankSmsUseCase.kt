package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.model.SmsPatternWrite
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.SmsPatternRepository

/**
 * نوشتن‌های «پیامبانک هوشمند» (فاز C، C-4b): صندوق `bank_sms` و الگوهای سفارشی، فقط در پایگاه پیش‌نمایش Native
 * (`maymoney_native.db`؛ هرگز `kv_store`). قواعد در [BankSmsWriteRules]؛ هر نوشتن صندوق کل جدول را در یک تراکنش Room جایگزین
 * می‌کند (مثل `vb(JSON.stringify(...))`). هر متد پیام کوتاه WebView (یا null) را برمی‌گرداند.
 */
class EditBankSmsUseCase(
    private val inbox: BankSmsRepository,
    private val patterns: SmsPatternRepository,
    private val now: () -> Long = System::currentTimeMillis,
    /** شش نویسهٔ تصادفی شناسهٔ پیامک تازه (`Math.random().toString(36).slice(2,8)`). */
    private val randomSuffix: () -> String = { java.lang.Long.toString((Math.random() * 2176782336.0).toLong(), 36).padStart(6, '0') },
) {
    private fun newSmsId(): String = "sms-${now()}-${randomSuffix()}"

    private suspend fun write(result: com.maymoney.app.domain.model.BankSmsWrite): String? {
        result.inbox?.let { inbox.replaceAll(it) }
        return result.toast
    }

    suspend fun setType(position: Int, type: String): String? = write(BankSmsWriteRules.setType(inbox.getAll(), position, type))

    suspend fun toggleStatus(position: Int, registered: Boolean): String? =
        write(BankSmsWriteRules.toggleStatus(inbox.getAll(), position, registered))

    suspend fun delete(position: Int): String? = write(BankSmsWriteRules.delete(inbox.getAll(), position))

    suspend fun clear(): String? = write(BankSmsWriteRules.clear())

    suspend fun loadSamples(): String? = write(BankSmsWriteRules.loadSamples(inbox.getAll()))

    /** پس از ثبت موفق سند از پیامک (`Fe`): پیامک «ثبت شده» می‌شود. true یعنی چیزی نوشته شد. */
    suspend fun markRegistered(position: Int, key: String): Boolean {
        val next = BankSmsWriteRules.markRegistered(inbox.getAll(), position, key) ?: return false
        inbox.replaceAll(next)
        return true
    }

    /** شناسهٔ تازهٔ پیامک تحلیل‌شده (`sms-<زمان>-<۶ نویسه>`، مثل `result` در 005c). */
    fun newId(): String = newSmsId()

    /** `Ce`: «افزودن به صندوق پیامبانک» با شناسهٔ نتیجهٔ تحلیل [id]. */
    suspend fun add(parsed: ParsedSms, id: String = newSmsId()): String? = write(BankSmsWriteRules.add(inbox.getAll(), BankSmsWriteRules.toSms(parsed, id)))

    /** الگوهای نمایش‌داده و به‌کاررفته (`vk`). */
    suspend fun patterns(): List<SmsPattern> = BankSmsWriteRules.visiblePatterns(patterns.getAll())

    /** `T1(text, vk())`. */
    suspend fun analyze(text: String): ParsedSms? = BankSmsParser.analyze(text, patterns())

    /** `ge`. */
    suspend fun savePattern(draft: SmsPatternDraft): SmsPatternWrite {
        val result = BankSmsWriteRules.savePattern(draft, patterns(), inbox.getAll(), now(), newSmsId())
        result.patterns?.let { patterns.saveAll(it) }
        result.inbox?.let { inbox.replaceAll(it) }
        return result
    }

    /** `Ae`. */
    suspend fun deletePattern(index: Int): String? {
        val result = BankSmsWriteRules.deletePattern(patterns(), index) ?: return null
        result.patterns?.let { patterns.saveAll(it) }
        return result.toast
    }
}
