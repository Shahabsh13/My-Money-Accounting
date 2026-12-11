package com.maymoney.app.domain.model

/**
 * نوع ظاهری ردیف «مدیریت میانبرها»: درآمد (زمردی، `TrendingUp`، «درآمد»)، هزینه (رز، `TrendingDown`، «هزینه»)، انتقال
 * (آبی، `ArrowLeftRight`، «انتقال»؛ اصلاح Native — WebView انتقال را «هزینه» نشان می‌دهد) و میانبر بی‌نوع یا با نوع ناشناخته
 * (کهربایی، `Zap`، «میانبر»؛ تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۰ — مثل ویجت خانه، در حالی که WebView `P9` آن را «هزینه» نشان می‌دهد).
 */
enum class ShortcutRowKind { EXPENSE, INCOME, TRANSFER, OTHER }
