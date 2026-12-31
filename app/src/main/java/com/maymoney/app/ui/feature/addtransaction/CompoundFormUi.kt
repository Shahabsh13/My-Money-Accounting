package com.maymoney.app.ui.feature.addtransaction

/**
 * فرم سند مرکب «پرداخت مرکب/دریافت مرکب» (فاز C، C-2): شرح کلی ([descriptionPlaceholder])، دو بخش به ترتیب WebView ([sections]: پرداخت
 * اول سرفصل‌های هزینه سپس بانک و صندوق) و نوار باریک تراز سند (N19، نمونهٔ طراحی ۵): [balanced] سبز/کهربایی، [stripText] «سند تراز است ✓»،
 * «اختلاف X ریال» یا «ناتراز» و [stripSide] طرف بزرگ‌تر («سرفصل‌ها بیشتر»/«بانک/صندوق بیشتر») یا null.
 */
data class CompoundFormUi(
    val descriptionPlaceholder: String,
    val sections: List<CompoundSectionUi>,
    val balanced: Boolean,
    val stripText: String,
    val stripSide: String? = null,
)
