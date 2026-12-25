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
)
