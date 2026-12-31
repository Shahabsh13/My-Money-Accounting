package com.maymoney.app.nativepreview

import android.os.SystemClock

/**
 * B216: صفحه‌ای سیستمی که **خود برنامه** باز کرد (انتخابگر/ذخیرهٔ فایل، برگهٔ اشتراک، ورود/رضایت گوگل، نصب‌کنندهٔ به‌روزرسانی، تنظیمات
 * مجوز). میزبان در `startActivityForResult`/`startIntentSenderForResult` و پیش از ورود گوگل [mark] می‌زند؛ `onStop` با [take] می‌پرسد که
 * این رفتن به پس‌زمینه از همان باز کردن بود (حداکثر [WINDOW_MS] پس از علامت)، تا «قفل خودکار: هر بار خروج از برنامه» (B212) در برگشت
 * از آن قفل نکند. باز کردنی که به `onStop` نرسید (پنجرهٔ شفاف، شکست) با [clear] در `onResume` فراموش می‌شود.
 */
object ExternalFlow {
    const val WINDOW_MS = 5_000L

    @Volatile private var markedAt: Long? = null

    fun mark() {
        markedAt = SystemClock.elapsedRealtime()
    }

    /** آیا توقف کنونی از باز کردن صفحهٔ سیستمی برنامه است؟ (علامت پاک می‌شود). */
    fun take(now: Long = SystemClock.elapsedRealtime()): Boolean {
        val at = markedAt ?: return false
        markedAt = null
        return now - at in 0..WINDOW_MS
    }

    fun clear() {
        markedAt = null
    }
}
