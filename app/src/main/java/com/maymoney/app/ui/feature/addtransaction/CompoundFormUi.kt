package com.maymoney.app.ui.feature.addtransaction

/**
 * فرم سند مرکب «پرداخت مرکب/دریافت مرکب» (فاز C، C-2): شرح کلی ([descriptionPlaceholder])، دو بخش به ترتیب WebView ([sections]: پرداخت
 * اول سرفصل‌های هزینه سپس بانک و صندوق) و جعبهٔ «تراز حسابداری سند»: [balanced] سبز/کهربایی، [badge] «تراز شد (…)»/«ناتراز»، سه ستون
 * [firstLabel]/[firstValue]، [secondLabel]/[secondValue] و «وضعیت:» [statusText] ([statusBalanced] سبز).
 */
data class CompoundFormUi(
    val descriptionPlaceholder: String,
    val sections: List<CompoundSectionUi>,
    val balanced: Boolean,
    val badge: String,
    val firstLabel: String,
    val firstValue: String,
    val secondLabel: String,
    val secondValue: String,
    val statusText: String,
    val statusBalanced: Boolean,
)
