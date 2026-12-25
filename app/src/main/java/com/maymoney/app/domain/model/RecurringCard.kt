package com.maymoney.app.domain.model

/**
 * کارت یک قاعدهٔ دوره‌ای در فهرست `Aq` (فقط-خواندنی). متن‌ها همان متن DOM WebView‌اند (ارقام فارسی با `te`)؛ مبلغ عددی است
 * و رابط آن را با `Ze` (جداکنندهٔ تنظیمات و برچسب ارز) قالب می‌زند.
 *
 * @property due سررسیدشده (رنگ کهربایی تاریخ و حاشیه؛ «سررسید شده» اگر متوقف نیست)؛ قاعدهٔ بی‌تاریخ و `completed` هرگز.
 * @property paused `status === "paused"` (کارت کم‌رنگ، نشان «متوقف شده»، آیکون `Play`).
 * @property canRegister دکمهٔ «ثبت نوبت جاری» (نه برای متوقف و نه برای `completed`).
 * @property canToggle دکمهٔ توقف/فعال‌سازی (نه برای `completed`).
 * @property badge «هزینه»/«درآمد»/«انتقال» (برای [RecurringKind.UNKNOWN] «نامشخص»).
 * @property sign «−»/«+»/«⇄» (برای ناشناخته خالی).
 * @property categoryText «سرفصل: …».
 * @property accountText حساب مبدأ، یا «مبدأ ← مقصد» برای انتقال (طرف گم‌شده خالی).
 * @property bankLogoKey نام کوتاه بانک وقتی [accountText] دقیقاً «بانک X» است (لوگوی 069)؛ وجود لوگو را use case بررسی می‌کند.
 * @property frequencyText `hk(frequency)` و « (روز N)».
 * @property nextDueText `te(nextDueDate)`.
 * @property executionsText «اجرا شده: N از M» یا «اجرا شده: N بار».
 * @property position جای قاعده در آرایهٔ اصلی (فاز C، C-7: کنش‌های کارت فقط همان قلم را تغییر می‌دهند).
 */
data class RecurringCard(
    val key: String,
    val kind: RecurringKind,
    val title: String,
    val badge: String,
    val paused: Boolean,
    val due: Boolean,
    val canRegister: Boolean,
    val canToggle: Boolean,
    val categoryText: String,
    val accountText: String,
    val bankLogoKey: String?,
    val sign: String,
    val amount: Double?,
    val frequencyText: String,
    val nextDueText: String,
    val executionsText: String,
    val position: Int = -1,
)
