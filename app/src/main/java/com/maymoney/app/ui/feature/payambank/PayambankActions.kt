package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.SmsPatternDraft

/**
 * دکمه‌های نوشتنی «پیامبانک هوشمند» (فاز C، C-4b). پیش‌فرض‌ها کاری نمی‌کنند (صفحهٔ فقط‌خواندنی ۵l). [position] همان
 * `BankSmsCard.position` است و [index] جای کارت الگو.
 */
data class PayambankActions(
    val onTab: (PayambankTab) -> Unit = {},
    val onType: (position: Int, type: String) -> Unit = { _, _ -> },
    val onStatus: (position: Int) -> Unit = {},
    val onDelete: (position: Int) -> Unit = {},
    val onRegister: (position: Int) -> Unit = {},
    val onClear: () -> Unit = {},
    val onConfirmClear: () -> Unit = {},
    val onDismissClear: () -> Unit = {},
    val onLoadSamples: () -> Unit = {},
    val onAnalyzerText: (String) -> Unit = {},
    val onPaste: () -> Unit = {},
    val onClearAnalyzer: () -> Unit = {},
    val onAnalysisType: (String) -> Unit = {},
    val onAddAnalysis: () -> Unit = {},
    val onRegisterAnalysis: () -> Unit = {},
    val onPatternFromAnalyzer: () -> Unit = {},
    val onPatternForm: (Boolean) -> Unit = {},
    val onDraft: ((SmsPatternDraft) -> SmsPatternDraft) -> Unit = {},
    val onBankPicker: (Boolean) -> Unit = {},
    val onBankSearch: (String) -> Unit = {},
    val onChooseBank: (name: String, shortName: String) -> Unit = { _, _ -> },
    val onSubmitPattern: () -> Unit = {},
    val onDeletePattern: (index: Int) -> Unit = {},
    /** N29: لمس تراشهٔ «کدوم حساب؟» کارت. */
    val onPickAccount: (position: Int) -> Unit = {},
    /** N29: بخش «بانک‌های شناخته‌شده» زبانهٔ الگوها: حذف پسوند آموخته، برگرداندن پسوند نادیده، کلید نادیده گرفتن بانک. */
    val onForgetLearned: (bankKey: String, suffix: String) -> Unit = { _, _ -> },
    val onUnignoreSuffix: (bankKey: String, suffix: String) -> Unit = { _, _ -> },
    val onBankIgnored: (bankKey: String, ignored: Boolean) -> Unit = { _, _ -> },
    /** N31: برگهٔ «افزودن پیامک دستی» (باز/بسته). */
    val onManual: (Boolean) -> Unit = {},
    /** N31: فرم تازهٔ الگو: متن چسبانده/تایپ‌شده، «چسباندن از حافظه»، اصلاح یک بخش و نوع. */
    val onPatternText: (String) -> Unit = {},
    val onPatternPaste: () -> Unit = {},
    val onPatternField: (field: com.maymoney.app.domain.model.SmsField, value: String) -> Unit = { _, _ -> },
    val onPatternType: (String) -> Unit = {},
    val onPatternDescription: (String) -> Unit = {},
    /** N31: بخش «بانک‌های شناخته‌شده»: «افزودن شماره» و «ساخت الگو از این نمونه». */
    val onAddSender: (bankKey: String, sender: String) -> Unit = { _, _ -> },
    val onPatternFromLatest: (bankKey: String) -> Unit = {},
)
