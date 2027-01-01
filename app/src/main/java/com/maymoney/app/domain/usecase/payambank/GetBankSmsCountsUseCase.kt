package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.model.SmsCounts

/**
 * B222 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): شمار کارت «پیام‌بانک» خانه با **همان** تعریف صفحهٔ «پیامبانک هوشمند». پیش از این خانه همهٔ
 * ردیف‌های `bank_sms` را می‌شمرد (۴۸/۴۸/۰) و صفحه پیامک‌های بانک/پسوند نادیده‌گرفته (N29) را کنار می‌گذاشت («۲۱ پیامک آماده ثبت»).
 * اکنون هر دو از [BankSmsPageRules.counts] روی همان منبع صفحه ([GetBankSmsPageUseCase]) و همان تطبیق حساب
 * ([SmsCaptureUseCase.matches]) می‌گیرند؛ خطای تطبیق ⇒ همان رفتار صفحه (بی تطبیق).
 */
class GetBankSmsCountsUseCase(
    private val page: GetBankSmsPageUseCase,
    private val matches: (suspend (List<BankSmsRecord>, List<BankSmsBankAccount>) -> Map<String, SmsAccountMatch>)? = null,
) {
    suspend operator fun invoke(): SmsCounts {
        val src = page("")
        val m = matches?.let { f -> runCatching { f(src.messages, src.accounts) }.getOrNull() }.orEmpty()
        return BankSmsPageRules.counts(src.copy(matches = m))
    }
}
