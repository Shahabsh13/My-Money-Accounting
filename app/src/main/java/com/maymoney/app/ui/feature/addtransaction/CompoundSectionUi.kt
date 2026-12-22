package com.maymoney.app.ui.feature.addtransaction

/** یک بخش فرم سند مرکب (`section` با نقطهٔ کهربایی، عنوان، «جمع: …»، ردیف‌ها و دکمهٔ «افزودن … دیگر»). [source] بخش مبدأ است. */
data class CompoundSectionUi(
    val source: Boolean,
    val title: String,
    val sumText: String,
    val legs: List<CompoundLegUi>,
    val addLabel: String,
)
