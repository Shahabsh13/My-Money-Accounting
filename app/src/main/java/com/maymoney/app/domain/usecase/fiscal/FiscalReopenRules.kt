package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.model.FiscalCloseSnapshot
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalReopenCheck
import com.maymoney.app.domain.model.FiscalReopenPlan
import com.maymoney.app.domain.model.FiscalYearArchive
import com.maymoney.app.domain.model.FiscalYearWrite

/**
 * «بازگشایی مجدد سال مالی» (برگردان `Bq` در `067-inline.js`؛ فاز C، C-9 بخش ۲) با تصمیم‌های مالک ۲۰۲۶-۱۲-۲۹:
 * - **B129** فقط آخرین سال بسته (بیشترین تاریخ شروع میان دوره‌های بسته) و فقط وقتی سال بعدش جز سند افتتاحیه سندی ندارد و سرفصل‌ها از
 *   بستن به بعد دست نخورده‌اند ([check]؛ **B159**: تغییر نام تنها مجاز است)؛ وگرنه دکمه غیرفعال با پیام فارسی (متن Native). WebView اسناد و سرفصل‌های پس از بستن را با
 *   بایگانی جایگزین و پاک می‌کرد.
 * - **B130** بازگشایی سند اختتامیهٔ خود را از اسناد بازگردانده برمی‌دارد (WebView آن را درآمد زنده می‌کرد)، سال بعد خودساخته (با رکورد
 *   افتتاحیه‌اش) و کلیدهای بستن سال بازگشایی‌شده را پاک برمی‌دارد، و دوره‌های باز دیگر را فقط `status: "closed"` می‌کند (WebView
 *   `isClosed: true` هم می‌گذاشت: سال «بسته» بی بایگانی).
 */
object FiscalReopenRules {
    const val NOT_CLOSED = "این دوره بسته نیست."

    fun notLatest(title: String): String = "فقط آخرین سال مالی بسته‌شده («$title») قابل بازگشایی است."

    fun successorHasDocuments(title: String, count: Int): String =
        "در «$title» ${FiscalYearPageRules.te(count.toString())} سند ثبت شده است؛ برای حفظ اطلاعات، بازگشایی فقط وقتی ممکن است که سال بعد جز سند افتتاحیه سندی نداشته باشد."

    const val ACCOUNTS_CHANGED = "سرفصل حساب‌ها پس از بستن این سال تغییر کرده است؛ برای حفظ اطلاعات، بازگشایی ممکن نیست."

    fun toast(title: String): String = "«$title» مجدداً بازگشایی و به عنوان سال جاری تنظیم شد ✓"

    /** دورهٔ بستهٔ [position] (جای سطر در `fiscal_years`) در [snapshot]. */
    fun period(snapshot: FiscalCloseSnapshot, position: Int): FiscalPeriodRecord? = snapshot.periods.firstOrNull { it.year.position == position }

    /** نگهبان B129 برای دورهٔ [position]. */
    fun check(snapshot: FiscalCloseSnapshot, position: Int, today: String): FiscalReopenCheck {
        val period = period(snapshot, position)
        if (period == null || !period.isClosed) return FiscalReopenCheck(NOT_CLOSED)
        val periods = FiscalYearPageRules.displayPeriods(snapshot.periods, today)
        val latest = periods.filter { it.isClosed }.sortedWith { a, b -> (b.year.startDate ?: "").compareTo(a.year.startDate ?: "") }.firstOrNull()
        if (latest != null && latest.year.position != period.year.position) return FiscalReopenCheck(notLatest(latest.year.title.orEmpty()))
        val archive = snapshot.archives[position] ?: FiscalYearArchive(null, null, null, null)
        val live = snapshot.transactions.count { it.category != FiscalCloseRules.OPENING_CATEGORY }
        if (live > 0) {
            val successor = archive.nextFiscalYearId?.let { id -> snapshot.periods.firstOrNull { it.year.id == id } }
            return FiscalReopenCheck(successorHasDocuments(successor?.year?.title ?: "سال بعد", live))
        }
        val changed = archive.accounts.orEmpty().any { old ->
            val now = snapshot.accounts.firstOrNull { it.id == old.id }
            // B159 (تصمیم مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۷:۱۸): نام بررسی نمی‌شود؛ اسناد بایگانی از B156 با شناسه پیوند دارند.
            now == null || now.group != old.group || now.parentId != old.parentId
        } || archive.carriedBalances.orEmpty().any { c ->
            val now = snapshot.accounts.firstOrNull { it.id == c.accountId }
            now != null && now.initialBalance != c.initialBalance
        }
        if (changed) return FiscalReopenCheck(ACCOUNTS_CHANGED)
        return FiscalReopenCheck(null)
    }

    /** طرح بازگشایی دورهٔ [position]؛ null اگر [check] اجازه نمی‌دهد. */
    fun plan(snapshot: FiscalCloseSnapshot, position: Int, today: String): FiscalReopenPlan? {
        if (!check(snapshot, position, today).allowed) return null
        val period = period(snapshot, position) ?: return null
        val archive = snapshot.archives[position] ?: FiscalYearArchive(null, null, null, null)
        val closingKey = period.year.closingDocNumber?.text
        val restored = (archive.transactions ?: snapshot.transactions.filter { it.category != FiscalCloseRules.OPENING_CATEGORY })
            .filterNot { it.category == FiscalCloseRules.CLOSING_CATEGORY && closingKey != null && FiscalCloseRules.documentKey(it) == closingKey }
            .mapIndexed { i, t -> t.copy(position = i) }
        val accounts = snapshot.accounts.map { a ->
            val old = archive.accounts?.firstOrNull { it.id == a.id }
            if (old != null) a.copy(initialBalance = old.initialBalance) else a
        }
        val successorId = archive.nextFiscalYearId
        val periods = FiscalYearPageRules.displayPeriods(snapshot.periods, today)
            .filterNot { successorId != null && it.year.id == successorId && it.year.position != position }
            .mapIndexed { i, p ->
                when {
                    p.year.position == position -> FiscalYearWrite(
                        p.year.copy(position = i, isClosed = false, status = "active", closedBy = null, closingDocNumber = null),
                        clearClosing = true,
                    )
                    !p.isClosed && p.year.status == "active" -> FiscalYearWrite(p.year.copy(position = i, status = "closed"))
                    else -> FiscalYearWrite(p.year.copy(position = i))
                }
            }
        val title = period.year.title.orEmpty()
        return FiscalReopenPlan(periods, period.year.id?.text.orEmpty(), accounts, restored, toast(title))
    }
}
