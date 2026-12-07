package com.maymoney.app.ui.feature.home

/** کارت قاعدهٔ دوره‌ای: برچسب `hk(frequency)`، «سررسید: …»، عنوان و مبلغ. */
data class RecurringCardUi(
    val frequencyText: String,
    val dueText: String,
    val title: String,
    val amountText: String,
)
