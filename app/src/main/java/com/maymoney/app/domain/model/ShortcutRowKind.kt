package com.maymoney.app.domain.model

/**
 * نوع ظاهری ردیف «مدیریت میانبرها»: درآمد (زمردی، `TrendingUp`، «درآمد»)، هزینه (رز، `TrendingDown`، «هزینه») و انتقال
 * (آبی، `ArrowLeftRight`، «انتقال»؛ اصلاح Native — WebView انتقال را «هزینه» نشان می‌دهد).
 */
enum class ShortcutRowKind { EXPENSE, INCOME, TRANSFER }
