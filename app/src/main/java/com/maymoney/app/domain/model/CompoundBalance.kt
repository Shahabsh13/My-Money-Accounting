package com.maymoney.app.domain.model

/**
 * جعبهٔ «تراز حسابداری سند» فرم سند مرکب (`ve`/`je`/`Me`/`Be` در `Vq`): [sourceTotal] جمع ردیف‌های مبدأ، [destinationTotal] جمع
 * ردیف‌های مقصد، [difference] = مبدأ − مقصد و [balanced] نشان سبز «تراز شد (…)» (هر دو جمع مثبت، اختلاف صفر، همهٔ ردیف‌ها سرفصل
 * دقیق و مبلغ مثبت؛ وگرنه «ناتراز» کهربایی).
 */
data class CompoundBalance(
    val sourceTotal: Long,
    val destinationTotal: Long,
    val difference: Long,
    val balanced: Boolean,
)
