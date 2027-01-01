package com.maymoney.app.domain.usecase.notifications

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.model.NotificationGroup

/**
 * B228 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): دسته‌بندی ردیف‌های «مرکز اعلان‌ها». اعلان‌های پیامک بانکی (مقصد `sms:<id>`، عنوان
 * «بانک — نوع مبلغ» از `SmsCaptureRules.noticeTitle`) که پشت‌سرهم، از یک بانک و در [BATCH_WINDOW_MS] از نخستینِ دسته ساخته شده‌اند
 * (یک بار خواندن صندوق گوشی، B219/B220، یا «دریافت از گوشی») یک ردیف می‌شوند: «۵ پیامک بانکی تازه — بانک ملی ایران» که صندوق
 * پیامبانک را باز می‌کند ([BATCH_TARGET]). بقیهٔ اعلان‌ها تکی می‌مانند؛ ترتیب فهرست (نزولی زمان) دست نمی‌خورد.
 */
object NotificationGroupRules {
    const val BATCH_WINDOW_MS = 60_000L
    const val BATCH_TARGET = "payambank"
    const val GROUP_PREFIX = "group:"
    private const val SEPARATOR = " — "

    fun isSmsNotice(n: NotificationEntry): Boolean = n.target.startsWith("sms:") && n.title.contains(SEPARATOR)

    /** نام بانک عنوان «بانک — …»؛ null بی جداکننده. */
    fun bankOf(title: String): String? = title.substringBefore(SEPARATOR, "").trim().ifEmpty { null }

    /** بخش «نوع مبلغ» عنوان «بانک — برداشت ۱,۲۰۰,۰۰۰ ریال»؛ null بی جداکننده. */
    fun amountOf(title: String): String? = title.substringAfter(SEPARATOR, "").trim().ifEmpty { null }

    fun group(list: List<NotificationEntry>): List<NotificationGroup> {
        val out = mutableListOf<NotificationGroup>()
        var current = mutableListOf<NotificationEntry>()
        var bank: String? = null
        fun flush() {
            if (current.isEmpty()) return
            if (current.size > 1) out += NotificationGroup(current.toList(), bank) else out += NotificationGroup(current.toList(), null)
            current = mutableListOf()
            bank = null
        }
        for (n in list) {
            val b = if (isSmsNotice(n)) bankOf(n.title) else null
            val head = current.firstOrNull()
            val joins = b != null && head != null && bank == b && kotlin.math.abs(head.createdAt - n.createdAt) <= BATCH_WINDOW_MS
            if (!joins) {
                flush()
                if (b != null) bank = b
            }
            current += n
            if (b == null) flush()
        }
        flush()
        return out
    }

    /** شناسهٔ ردیف: اعلان تکی همان شناسه؛ دسته `group:<شناسهٔ نخستین>`. */
    fun id(g: NotificationGroup): String = if (g.isBatch) GROUP_PREFIX + g.head.id else g.head.id

    /** «۵ پیامک بانکی تازه — بانک ملی ایران». */
    fun batchTitle(g: NotificationGroup): String =
        "${JalaliCalendar.toPersianDigits(g.entries.size.toString())} پیامک بانکی تازه" + (g.bank?.let { "$SEPARATOR$it" } ?: "")

    /** مبلغ‌های دسته (تا سه تا، سپس «…»): «برداشت ۱,۲۰۰,۰۰۰ ریال، واریز ۵۰۰,۰۰۰ ریال، …». */
    fun batchAmounts(g: NotificationGroup): String {
        val amounts = g.entries.mapNotNull { amountOf(it.title) }
        return amounts.take(3).joinToString("، ") + if (amounts.size > 3) "، …" else ""
    }
}
