package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageView
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ «پیامبانک هوشمند» (۵l). فیلتر و جست‌وجو فقط در حافظه‌اند (مثل `useState` در `zq`) و هیچ نوشتنی ندارند.
 *
 * @property pendingText شمار «آماده ثبت» با ارقام فارسی (`te(ie)`)؛ خالی وقتی صفر.
 * @property currencyLabel «ریال» یا «تومان» کنار مبلغ.
 * @property tab زبانهٔ فعال (فاز C، C-4b)؛ [clearConfirm] پنجرهٔ `confirm` 004 «پاک‌سازی»؛ [toast] پیام کوتاه سراسری (`o`).
 */
data class PayambankUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: BankSmsPageView? = null,
    val filter: BankSmsFilter = BankSmsFilter.ALL,
    val query: String = "",
    val pendingText: String = "",
    val currencyLabel: String = "ریال",
    val tab: PayambankTab = PayambankTab.INBOX,
    val clearConfirm: Boolean = false,
    val toast: TransactionToastUi? = null,
    val analyzer: SmsAnalyzerUi = SmsAnalyzerUi(),
    val patterns: List<SmsPatternCardUi> = emptyList(),
    val patternForm: SmsPatternFormUi = SmsPatternFormUi(),
    /** «بانک‌های دارای نمونهٔ داخلی:» (`HnBankSmsLibrary.names().join("، ")`). */
    val libraryNames: String = "",
    /**
     * گام ۷ (پیامک گوشی): شناسهٔ درخواست پنجرهٔ مجوز اندروید پیامک (READ_SMS + RECEIVE_SMS) برای «دریافت از گوشی»؛ null = هیچ.
     * پاسخ با `PayambankViewModel.smsPermissionResult`.
     */
    val smsPermissionRequest: Int? = null,
    /** اعلان‌های پیامک‌های تازه که میزبان باید به‌صورت اعلان سیستمی بفرستد (ردیف «مرکز اعلان‌ها» ثبت شده است). */
    val smsNotices: List<SmsNotice> = emptyList(),
    /** N27 (UI-M8): لوگوی رسمی بانک هر کارت، کلید = نام بانک کارت (`SmsBankLogos.keyFor`)؛ نبود ⇒ آیکون عمومی. */
    val cardLogos: Map<String, ByteArray> = emptyMap(),
    /** N29: برگهٔ «کدوم حساب؟» باز (null = بسته)؛ میزبان آن را روی هر صفحه می‌کشد (لمس اعلان از خانه هم). */
    val accountSheet: SmsAccountSheetUi? = null,
    /** N29: بخش «بانک‌های شناخته‌شده» زبانهٔ «الگوهای پیامک». */
    val bankSettings: List<SmsBankSettingsUi> = emptyList(),
    /** N31: برگهٔ «افزودن پیامک دستی» زبانهٔ صندوق باز است (متن و نتیجه در [analyzer]). */
    val manualOpen: Boolean = false,
)
