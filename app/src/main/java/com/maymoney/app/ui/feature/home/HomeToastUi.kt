package com.maymoney.app.ui.feature.home

/**
 * پیام کوتاه محلی خانه (`W` در `M9`: «ویجت با موفقیت از صفحه اصلی حذف شد»، پیام‌های پنجرهٔ «تنظیمات صفحه اول» از منوی «…»)؛
 * ۲٫۵ ثانیه دیده می‌شود. [id] یکتا تا پیام تکراری دوباره زمان بگیرد.
 */
data class HomeToastUi(val id: Long, val text: String) {
    companion object {
        const val DURATION_MS = 2500L
        private val counter = java.util.concurrent.atomic.AtomicLong()

        fun of(text: String) = HomeToastUi(counter.incrementAndGet(), text)
    }
}
