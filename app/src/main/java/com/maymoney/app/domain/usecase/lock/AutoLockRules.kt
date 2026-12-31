package com.maymoney.app.domain.usecase.lock

import com.maymoney.app.domain.model.AutoLockChoice

/**
 * B212 — «قفل خودکار» (قابلیت تازهٔ تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۱؛ بیرون از هم‌ارزی WebView که فقط هنگام باز شدن قفل می‌کرد):
 * - [ON_CLOSE] «فقط با بستن کامل برنامه» (پیش‌فرض = رفتار پیشین): قفل فقط وقتی برنامه بسته و دوباره باز شود (ViewModel تازه)؛
 *   رفتن به پس‌زمینه و برگشت قفل نمی‌کند. مقدار ذخیره‌شدهٔ پیشین `close` (و نبود مقدار) همین گزینه است (سازگار با پیش).
 * - [ON_EXIT] «هر بار خروج از برنامه»: افزون بر آن، **هر** برگشت از پس‌زمینه بی‌درنگ قفل می‌کند (هر مدتی، حتی صفر).
 * - ۱/۵/۱۵/۳۰ دقیقه: افزون بر آن، برگشت از پس‌زمینه پس از **بیشتر از** همان مدت قفل می‌کند ([shouldRelock]).
 * مقدار فقط در `device_preferences` همین دستگاه (مثل حالت پیامک و پشتیبان خودکار)؛ تنظیم‌های قفل در پشتیبان JSON نیستند، پس این هم نیست.
 */
object AutoLockRules {
    const val MINUTE: Long = 60_000L

    val ON_CLOSE = AutoLockChoice("close", "فقط با بستن کامل برنامه", null)
    val ON_EXIT = AutoLockChoice("exit", "هر بار خروج از برنامه", 0L)
    val CHOICES: List<AutoLockChoice> = listOf(
        ON_CLOSE,
        ON_EXIT,
        AutoLockChoice("1m", "بعد از ۱ دقیقه", MINUTE),
        AutoLockChoice("5m", "بعد از ۵ دقیقه", 5 * MINUTE),
        AutoLockChoice("15m", "بعد از ۱۵ دقیقه", 15 * MINUTE),
        AutoLockChoice("30m", "بعد از ۳۰ دقیقه", 30 * MINUTE),
    )
    val DEFAULT: AutoLockChoice = ON_CLOSE

    const val TITLE = "قفل خودکار"
    const val SUBTITLE = "پس از ترک برنامه، چه زمانی دوباره قفل شود"

    /** مقدار ذخیره‌شده ⇒ گزینه؛ نبود یا ناشناخته ⇒ [DEFAULT]. */
    fun parse(raw: String?): AutoLockChoice = CHOICES.firstOrNull { it.id == raw?.trim() } ?: DEFAULT

    /** شناسهٔ گزینهٔ معتبر یا null (برای نوشتن). */
    fun valid(id: String?): AutoLockChoice? = CHOICES.firstOrNull { it.id == id }

    /**
     * برگشت به برنامه پس از [backgroundMillis] میلی‌ثانیه در پس‌زمینه: قفل دوباره فقط با [lockOn] (قفل روشن با PIN معتبر) و:
     * [ON_EXIT] ⇒ همیشه (هر برگشت، بی‌درنگ)؛ گزینهٔ زمان‌دار ⇒ زمان **بیشتر** از آن (زمان منفی، ساعت عوض شد ⇒ هرگز)؛ [ON_CLOSE] ⇒ هرگز.
     * **B216:** [appOpened] = رفتن به پس‌زمینه از صفحهٔ سیستمی‌ای بود که خود برنامه باز کرد (انتخابگر/ذخیرهٔ فایل، اشتراک، ورود گوگل،
     * نصب‌کننده، تنظیمات مجوز) ⇒ [ON_EXIT] قفل نمی‌کند؛ گزینه‌های زمان‌دار همچنان با مدت سنجیده می‌شوند.
     */
    fun shouldRelock(choice: AutoLockChoice, lockOn: Boolean, backgroundMillis: Long, appOpened: Boolean = false): Boolean {
        val after = choice.afterMillis ?: return false
        if (after == 0L) return lockOn && !appOpened
        return lockOn && backgroundMillis >= 0 && backgroundMillis > after
    }
}
