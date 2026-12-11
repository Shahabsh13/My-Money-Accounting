package com.maymoney.app.domain.model

/**
 * نوع ظاهری کارت قاعدهٔ دوره‌ای (جدول `B` در `Aq`): هزینه (رز، `ArrowUpLeft`، «−»)، درآمد (زمردی، `ArrowDownRight`، «+»)،
 * انتقال (آبی، `ArrowLeftRight`، «⇄»). [UNKNOWN] نوعی است که WebView برایش جدولی ندارد و کل صفحه با خطا می‌شکند؛ Native آن را
 * کارت خنثی (رنگ‌های خاکستری، آیکون `Repeat2`، نشان «نامشخص»، بدون علامت) رسم می‌کند (اصلاح ۱ ممیزی بند ۳).
 */
enum class RecurringKind { EXPENSE, INCOME, TRANSFER, UNKNOWN }
