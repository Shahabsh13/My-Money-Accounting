package com.maymoney.app.domain.usecase.reminders

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.ReminderCheck
import com.maymoney.app.domain.model.ReminderInstallment
import com.maymoney.app.domain.model.ReminderSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * یادآورهای زمان‌بندی‌شدهٔ اندروید، برگردان آنچه WebView در APK می‌کند (`MainActivity`: `saveDailyReminderConfig`،
 * `saveFinancialReminderPlan` + `218-native-financial-reminders.js`، `scheduleDailyReminder`، `deliverFinancialReminders`،
 * `DailyReminderReceiver`، `InactivityReminderReceiver`؛ سازندهٔ متن‌ها `__hesabnoBuildCheckNotification`/
 * `__hesabnoBuildInstallmentNotification`/`__hesabnoReminderDueDay` در 067):
 * - **برنامهٔ مالی** ([plan]): هر چک «در جریان» (`received`/`issued`/`in_progress`/`in_bank`) و هر قسط `pending` (وام `completed` یا
 *   `reminder === false` بیرون) با روز سررسید ([dueDay])، `days` = `Number(hesabno:checkAlertDays) || 3`، ساعت
 *   `hesabno:reminderTime || "21:00"` و روشن = `permissions.notifications !== false`.
 * - **تحویل** ([deliveries]): یک بار در روز در ساعت یادآور؛ چک: روز سررسید، ۱ و ۲ روز پیش، `days` روز پیش (`days ≥ 3`) و هر سه روز
 *   پس از سررسید (۱، ۴، ۷، …)؛ قسط همان بی «۲ روز پیش» جدا (`days ≥ 2`). هر قلم یک بار در روز. عنوان «یادآوری سررسید چک/قسط» و
 *   پیشوند «سررسید گذشته • »/«امروز • »/«تا سررسید: N روز • ».
 * - **یادآور روزانه** ([daily]): «یادآوری ثبت روزانه» / «وقتشه حسابامونو صاف کنیم» یا متن دلخواه، هم‌زمان با تحویل مالی.
 * - **زمان هشدار** ([nextAlarm]): ساعت برنامهٔ مالی وقتی قلمی دارد، وگرنه ساعت یادآور روزانه؛ هیچ‌کدام ⇒ بی هشدار. ساعت نامعتبر ⇒ ۲۱:۰۰.
 * - **چهار روز بی ورود** ([inactivity]): «حساب کتاب رفته مرخصی؟😂» / «بیا دوباره مرتبش کنیم».
 *
 * اصلاح‌های فقط Native (ممیزی): **B167** عدد «تا سررسید: N روز» با رقم فارسی (Java WebView رقم لاتین می‌نوشت)؛ **B168** وقتی کاربر
 * «اعلان‌ها» را در «مدیریت دسترسی‌ها» خاموش کرده (`permissions.notifications === false`) یادآور روزانه و چهار روزه هم مثل برنامهٔ
 * مالی خاموش‌اند؛ **B169** متن قسط نام وام (`loan.name`/`inst.loanName`) را می‌گیرد (WebView کلیدهای ناموجود `title`/`lender`/
 * `loanTitle` را می‌خواند و همیشه «قسط (وام و اقساط)» می‌نوشت)؛ **B170** یادآور روزانه فقط با `hesabno:reminder === "true"` ذخیره‌شده
 * روشن است و عنوان بی متن دلخواه همیشه «یادآوری ثبت روزانه» (WebView: نسخهٔ جدای `daily_reminder_*` که فقط با «ذخیره» یا گام
 * «یادآورها» نوشته می‌شد و عنوان آن به مسیر ذخیره بستگی داشت).
 */
object ReminderRules {
    const val TARGET_CHECKS = "checks"
    const val TARGET_LOANS = "loans"
    const val TARGET_HOME = "home"
    const val DEFAULT_TIME = "21:00"
    const val DAILY_TITLE = "یادآوری ثبت روزانه"
    const val DAILY_BODY = "وقتشه حسابامونو صاف کنیم"
    const val INACTIVITY_TITLE = "حساب کتاب رفته مرخصی؟😂"
    const val INACTIVITY_BODY = "بیا دوباره مرتبش کنیم"
    const val INACTIVITY_THRESHOLD_MS = 4L * 24L * 60L * 60L * 1000L
    private val OPEN_CHECK = setOf("received", "issued", "in_progress", "in_bank")
    private val SYSTEM_PAPERS = setOf("اسناد پرداختنی", "اسناد دریافتنی")
    private val TIME = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")

    /** یک قلم برنامهٔ مالی (`{id, target, dueDay, days, title, body}` در 218). */
    data class Entry(val id: String, val target: String, val dueDay: Long, val days: Int, val title: String, val body: String)

    /** برنامهٔ مالی (`{entries, time, enabled}`). */
    data class Plan(val entries: List<Entry>, val time: String, val enabled: Boolean)

    /** اعلانی که باید فرستاده شود؛ [entryId] شناسهٔ قلم برنامهٔ مالی (null برای روزانه و چهار روزه). */
    data class Notice(val title: String, val body: String, val target: String, val entryId: String? = null)

    /** گام گیرندهٔ چهار روزه: [post] اعلان بفرست؛ [rescheduleAt] هشدار تازه (null ⇒ هیچ). */
    data class InactivityStep(val post: Boolean, val rescheduleAt: Long?)

    /** `||` جاوااسکریپت روی رشته: null و "" نادیده. */
    private fun first(vararg values: String?): String? = values.firstOrNull { !it.isNullOrEmpty() }

    /** `__hesabnoReminderDueDay(raw)`: شمارهٔ روز UTC تاریخ میلادی همان روز شمسی؛ تاریخ نامعتبر ⇒ null. */
    fun dueDay(raw: String?): Long? {
        val d = JalaliCalendar.parse(raw ?: return null) ?: return null
        val g = runCatching { JalaliCalendar.toGregorian(d) }.getOrNull() ?: return null
        return LocalDate.of(g.year, g.month, g.day).toEpochDay()
    }

    /** `te(St(dueRaw).replace(/-/g, "/"))`. */
    private fun dueText(raw: String): String = JalaliCalendar.toPersianDigits(JalaliCalendar.normalizeDigits(raw).replace('-', '/'))

    /** `Number(hesabno:checkAlertDays) || 3` و سپس `Math.max(1, optInt(days))` سمت Java. */
    fun alertDays(raw: String?): Int {
        val n = raw?.trim()?.let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() } ?: 0.0
        val js = if (n.isNaN() || n == 0.0) 3.0 else n
        return maxOf(1, js.toInt())
    }

    /** چک واجد برنامه (`__hesabnoBuildCheckNotification(item, due, days)` با «امروز» = سررسید ⇒ همیشه مرحلهٔ «امروز»). */
    fun checkEntry(c: ReminderCheck, days: Int): Entry? {
        if (c.method != "check" || !c.hasCheck) return null
        if (c.checkStatus.orEmpty() !in OPEN_CHECK) return null
        val due = first(c.checkDueDate, c.date) ?: return null
        val day = dueDay(due) ?: return null
        val side = (
            first(
                c.category, c.destinationAccount, c.firstCompoundDestination, c.firstCompoundSource,
                c.account?.takeIf { it !in SYSTEM_PAPERS }, c.title,
            ) ?: "حساب تفصیلی"
            ).trim()
        val id = first(c.id, c.checkNumber, due)!!
        return Entry("$TARGET_CHECKS:$id", TARGET_CHECKS, day, days, "یادآوری سررسید چک", "چک ($side) • سررسید: ${dueText(due)}")
    }

    /** قسط واجد برنامه (`__hesabnoBuildInstallmentNotification`؛ B169 نام وام). */
    fun installmentEntry(i: ReminderInstallment, days: Int): Entry? {
        if (i.loanFound && i.loanReminder == false) return null
        if (i.status.orEmpty() != "pending") return null
        if (i.loanFound && i.loanStatus.orEmpty() == "completed") return null
        val due = first(i.dueDate, i.date) ?: return null
        val day = dueDay(due) ?: return null
        val title = first(i.loanTitle, i.loanLender, i.instLoanTitle, i.instTitle, i.loanName, i.instLoanName)?.trim()?.ifEmpty { null } ?: "وام و اقساط"
        val id = first(i.id, "${i.loanId.orEmpty()}:${first(i.installmentNumber, due)}")!!
        return Entry("$TARGET_LOANS:$id", TARGET_LOANS, day, days, "یادآوری سررسید قسط", "قسط ($title) • سررسید: ${dueText(due)}")
    }

    /** برنامهٔ مالی 218. */
    fun plan(s: ReminderSource): Plan {
        val days = alertDays(s.alertDaysRaw)
        val entries = s.checks.mapNotNull { checkEntry(it, days) } + s.installments.mapNotNull { installmentEntry(it, days) }
        return Plan(entries, first(s.reminderTimeRaw) ?: DEFAULT_TIME, s.notificationsAllowed)
    }

    /** `deliverFinancialReminders`: آیا قلم در روز [today] (شمارهٔ روز محلی) اعلان دارد. */
    fun isDue(e: Entry, today: Long): Boolean {
        val diff = e.dueDay - today
        val days = maxOf(1, e.days)
        val check = e.target == TARGET_CHECKS
        return diff == 0L || (diff == 1L && days >= 1) || (check && diff == 2L && days >= 2) ||
            (diff == days.toLong() && days >= (if (check) 3 else 2)) || (diff < 0 && (-diff - 1) % 3 == 0L)
    }

    /** پیشوند متن (B167: رقم فارسی). */
    fun prefix(diff: Long): String = when {
        diff < 0 -> "سررسید گذشته • "
        diff == 0L -> "امروز • "
        else -> "تا سررسید: ${JalaliCalendar.toPersianDigits(diff.toString())} روز • "
    }

    /** اعلان‌های مالی روز [today]؛ قلم‌های [delivered] (همان روز) دوباره فرستاده نمی‌شوند. برنامهٔ خاموش ⇒ هیچ. */
    fun deliveries(plan: Plan, today: Long, delivered: Set<String>): List<Notice> {
        if (!plan.enabled) return emptyList()
        return plan.entries.filter { isDue(it, today) && it.id !in delivered }
            .map { Notice(it.title, prefix(it.dueDay - today) + it.body, it.target, it.id) }
    }

    /** یادآور روزانه روشن است (B168، B170). */
    fun dailyEnabled(s: ReminderSource): Boolean = s.notificationsAllowed && s.reminderRaw == "true"

    /** اعلان یادآور روزانه؛ خاموش ⇒ null. */
    fun daily(s: ReminderSource): Notice? = if (!dailyEnabled(s)) null else Notice(
        s.customTitle?.takeIf { it.isNotBlank() }?.trim() ?: DAILY_TITLE,
        s.customBody?.takeIf { it.isNotBlank() }?.trim() ?: DAILY_BODY,
        TARGET_HOME,
    )

    /** ساعت هشدار روزانه (`scheduleDailyReminder`)؛ null ⇒ هشداری لازم نیست. */
    fun alarmTime(s: ReminderSource): String? {
        val plan = plan(s)
        val financial = plan.enabled && plan.entries.isNotEmpty()
        if (!dailyEnabled(s) && !financial) return null
        val time = if (financial) plan.time else first(s.reminderTimeRaw) ?: DEFAULT_TIME
        return if (TIME.matches(time)) time else DEFAULT_TIME
    }

    /** نخستین لحظهٔ [time] («HH:mm») پس از [nowMillis] در منطقهٔ [zone] (امروز یا فردا). */
    fun nextAlarm(time: String, nowMillis: Long, zone: ZoneId): Long {
        val t = if (TIME.matches(time)) time else DEFAULT_TIME
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var next = now.toLocalDate().atTime(t.substring(0, 2).toInt(), t.substring(3, 5).toInt()).atZone(zone)
        if (next.toInstant().toEpochMilli() <= nowMillis) next = now.toLocalDate().plusDays(1).atTime(next.toLocalTime()).atZone(zone)
        return next.toInstant().toEpochMilli()
    }

    /** شمارهٔ روز محلی ([zone]) لحظهٔ [nowMillis] (همان `Calendar` محلی ⇒ روز UTC در Java). */
    fun today(nowMillis: Long, zone: ZoneId): Long = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toEpochDay()

    /**
     * `InactivityReminderReceiver`: هشدار ([boot] = false) — اگر از آخرین ورود کمتر از «۴ روز − ۱ دقیقه» گذشته، زمان‌بندی دوباره،
     * وگرنه اعلان؛ روشن شدن گوشی ([boot]) — بی ورود ثبت‌شده هیچ، موعد گذشته ⇒ اعلان، وگرنه زمان‌بندی تا موعد. B168: اعلان‌ها خاموش
     * ([allowed] = false) ⇒ هیچ اعلانی.
     */
    fun inactivity(lastOpen: Long, now: Long, boot: Boolean, allowed: Boolean): InactivityStep {
        val target = lastOpen + INACTIVITY_THRESHOLD_MS
        val step = if (boot) {
            when {
                lastOpen <= 0L -> InactivityStep(false, null)
                now >= target -> InactivityStep(true, null)
                else -> InactivityStep(false, target)
            }
        } else if (lastOpen > 0L && now - lastOpen < INACTIVITY_THRESHOLD_MS - 60_000L) {
            InactivityStep(false, target)
        } else {
            InactivityStep(true, null)
        }
        return if (step.post && !allowed) step.copy(post = false) else step
    }
}
