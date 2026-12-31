package com.maymoney.app.domain.usecase.onboarding

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.model.OnboardingPreferences
import com.maymoney.app.domain.model.OnboardingProfileCheck
import com.maymoney.app.domain.model.OnboardingSlide
import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.usecase.profile.ProfilePageRules

/**
 * قواعد خالص اجرای اول نسخهٔ نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸)، برگردان دقیق `src/scripts/217-hesabno-first-run-profile.js`:
 * تور معرفی چهار اسلایدی (`showIntro`) و فرم شروع کار (`build`: بازیابی ← مشخصات ← دسترسی‌ها ← یادآورها). مرجع تفاضلی با همان
 * اسکریپت واقعی در jsdom: `tools/js/native-onboarding-fixtures.cjs` ⇒ `onboarding/js-onboarding-fixtures.json`.
 *
 * تفاوت‌های فقط Native: **B146** بخش «انتخاب واحد پول برنامه» نیست و `hesabno:currency` هرگز نوشته نمی‌شود (Native کاملاً ریالی؛
 * WebView در پایان `currency` را می‌نویسد)؛ **B147** دکمه‌های «بازیابی از گوگل درایو» / «انتخاب فایل پشتیبان» پیام راست «فعال نیست»
 * می‌دهند (پشتیبان‌گیری Native تا بازبینی مالک نمایشی است). [joinDateIfMissing]: تاریخ عضویت همان روز اجرای اول (WebView آن را با
 * بارگذاری دوبارهٔ React پس از پایان می‌نویسد).
 */
object OnboardingRules {
    const val KEY_PROFILE_DONE = "hesabno:first_run_profile_done"
    const val KEY_IN_PROGRESS = "hesabno:first_run_profile_in_progress"
    const val KEY_INTRO_DONE = "hesabno:first_run_intro_done"
    const val IN_PROGRESS = "onboarding"
    const val KEY_REMINDER = "hesabno:reminder"
    const val KEY_REMINDER_TIME = "hesabno:reminderTime"
    const val KEY_CHECK_ALERT_DAYS = "hesabno:checkAlertDays"
    const val DEFAULT_TIME = "21:00"
    const val DEFAULT_DAYS = "3"

    // تور معرفی
    const val BRAND = "MY MONEY"
    const val NEXT = "بعدی ←"
    const val SKIP = "رد کردن"
    val SLIDES: List<OnboardingSlide> = listOf(
        OnboardingSlide("دسترسی راحت", "موجودی کل، درآمد و هزینهٔ ماهانه، نمودار سرفصل‌ها و میانبرهای سریع را در یک نگاه ببین.", 0),
        OnboardingSlide("ثبت تراکنش به راحتی", "دریافت، پرداخت و انتقال وجه را با مبلغ، سرفصل، حساب و شرح ثبت کن؛ سندها را دنبال کن.", 1),
        OnboardingSlide("تحلیل راحت", "مقایسهٔ ماهانه، توزیع هزینه‌ها و درآمدها و میانگین روزانه را ببین.", 2),
        OnboardingSlide("مدیریت آسان", "سرفصل‌ها، بانک‌ها، چک‌ها، وام، اقساط و بودجه را یک‌جا کنترل کن.", 3),
    )

    // فرم شروع کار
    const val RESTORE_TITLE = "نسخه پشتیبان قبلی دارید؟"
    const val RESTORE_DRIVE = "بازیابی از گوگل درایو"
    const val RESTORE_FILE = "انتخاب فایل پشتیبان"

    // N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): «ورود با گوگل» و بازیابی پشتیبان ابری در همین گام (فقط نسخهٔ نصبی).
    const val CLOUD_SIGN_IN = "ورود با گوگل"
    const val CLOUD_SKIP = "فعلاً بدون حساب گوگل ادامه می‌دهم"
    const val CLOUD_REPLACE = "جایگزینی کامل"
    const val CLOUD_MERGE = "ادغام"
    const val CLOUD_LATER = "فعلاً نه"
    const val CLOUD_BUSY = "در حال ارتباط با گوگل…"
    const val CLOUD_DOWNLOADING = "در حال دریافت آخرین پشتیبان ابری…"
    const val CLOUD_NONE = "در این حساب گوگل پشتیبان ابری‌ای پیدا نشد."
    const val CLOUD_DECLINED = "حساب گوگل متصل ماند؛ از این پس پشتیبان‌ها خودکار در گوگل ذخیره می‌شوند."
    const val CLOUD_MERGED = "پشتیبان ابری با داده‌های فعلی ادغام شد ✓"

    /** پیشنهاد بازیابی پس از ورود: حساب، شمار پشتیبان‌ها و تاریخ/ساعت آخرین (از نام `MyMoney_…`). */
    fun cloudOffer(email: String, count: Int, latestName: String): String {
        val date = com.maymoney.app.domain.usecase.backup.BackupNameRules.dateOf(latestName)
        val time = com.maymoney.app.domain.usecase.backup.BackupNameRules.timeOf(latestName)
        val latest = if (date != null && time != null) "آخرین: ${com.maymoney.app.domain.usecase.exports.ExportFileRules.te("$date $time")}" else latestName
        return "حساب $email متصل شد ✓ ${com.maymoney.app.domain.usecase.exports.ExportFileRules.te(count.toString())} پشتیبان ابری پیدا شد ($latest). " +
            "آخرین پشتیبان بازیابی شود؟"
    }
    const val NEXT_ARROW = "بعدی"
    const val PROFILE_TITLE = "مشخصات شما"
    const val FIRST_LABEL = "نام *"
    const val LAST_LABEL = "نام خانوادگی *"
    const val MOBILE_LABEL = "شماره موبایل (اختیاری)"
    const val FIRST_PLACEHOLDER = "مثلاً علی"
    const val LAST_PLACEHOLDER = "مثلاً رضایی"
    const val MOBILE_PLACEHOLDER = "۰۹۱۲۳۴۵۶۷۸۹"
    const val NEXT_PLAIN = "بعدی"
    const val PREVIOUS = "قبلی"
    const val FIRST_REQUIRED = "نام را وارد کنید"
    const val LAST_REQUIRED = "نام خانوادگی را وارد کنید"
    const val MOBILE_INVALID = "شماره موبایل معتبر نیست"
    const val PERMISSIONS_TITLE = "دسترسی‌های برنامه"
    const val PERMISSIONS_SUB = "اختیاری‌اند؛ بعداً هم قابل تغییرند."
    /** تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴ (همراه B146): عنوان گام «یادآورها» (WebView «یادآورها و واحد پول»؛ Native بی بخش ارز). */
    const val PREFERENCES_TITLE = "یادآورها"

    /** متن WebView عنوان گام (فقط سند). */
    const val WEBVIEW_PREFERENCES_TITLE = "یادآورها و واحد پول"
    const val DAILY_LABEL = "یادآوری اعلان ثبت روزانه"
    const val DAYS_LABEL = "زمان یادآوری چک وام و قسط"
    const val FINISH = "ورود به برنامه"

    /** 217: `catch` خواندن فایل پشتیبان. */
    const val RESTORE_ERROR = "خطا در خواندن فایل پشتیبان. لطفاً یک فایل JSON معتبر انتخاب کنید."

    /** 217: درایو در دسترس نیست (`rStatus` پیش از `confirm`). */
    const val RESTORE_DRIVE_WEBSITE = "فایل پشتیبان را از سایت درایو دانلود کنید؛ سپس «انتخاب فایل پشتیبان» را بزنید."
    const val RESTORE_DRIVE_CONFIRM = "گوگل درایو در دسترس نیست. سایت درایو باز شود؟ پس از دانلود پشتیبان به برنامه برگردید."
    const val BACK_TO_PERMISSIONS = "بازگشت به مرحله دسترسی‌ها"

    /**
     * B147 (جایگزین‌شده در برش پشتیبان‌گیری ۲۰۲۶-۱۲-۲۹): متن موقت پیشین وقتی بازیابی وصل نبود؛ دیگر نشان داده نمی‌شود (فقط سند).
     * اکنون دکمه‌ها مثل 217 فایل را می‌گیرند و بازیابی واقعی JSON انجام می‌شود.
     */
    const val RESTORE_UNAVAILABLE = "بازیابی پشتیبان در این نسخه هنوز فعال نیست؛ برای ادامه «بعدی» را بزنید."

    /** چهار دسترسی گام سوم به ترتیب `permDefs` (کلید، عنوان، دلیل). */
    val PERMISSIONS: List<Triple<String, String, String>> = listOf(
        Triple("notifications", "اعلان‌ها", "یادآوری چک، اقساط و ثبت روزانه"),
        Triple("sms", "پیامک بانکی", "خواندن پیامک‌های واریز و برداشت"),
        Triple("camera", "دوربین", "عکس‌گرفتن از رسید و چک"),
        Triple("storage", "فایل‌ها و پشتیبان", "ذخیرهٔ پشتیبان و خروجی گزارش‌ها"),
    )

    /** گزینه‌های «زمان یادآوری چک وام و قسط» (شناسه، برچسب). */
    val DAY_OPTIONS: List<Pair<String, String>> = listOf(
        "1" to "۱ روز قبل", "2" to "۲ روز قبل", "3" to "۳ روز قبل", "5" to "۵ روز قبل", "7" to "۷ روز قبل",
    )

    /** «۱ از ۴» (`faDigits(current + 1) + " از " + faDigits(slides.length)`). */
    fun kicker(index: Int, count: Int = SLIDES.size): String =
        JalaliCalendar.toPersianDigits("${index + 1}") + " از " + JalaliCalendar.toPersianDigits("$count")

    /**
     * `startFirstRun`: `DONE === "1"` یا پروفایل با نام کوچک (پس از `clean`) و نه در جریان ⇒ هیچ؛ وگرنه شروع (نوشتن
     * [KEY_IN_PROGRESS] با [startWrites]) و تور معرفی مگر `first_run_intro_done === "1"`.
     */
    fun launch(source: OnboardingSource): OnboardingLaunch {
        val inProgress = source.inProgressRaw == IN_PROGRESS
        if (source.profileDoneRaw == "1" || (clean(source.profileFirstName).isNotEmpty() && !inProgress)) return OnboardingLaunch.NONE
        return if (source.introDoneRaw == "1") OnboardingLaunch.WIZARD else OnboardingLaunch.INTRO
    }

    /** شروع کار (`?firstRun=1` پیش‌نمایش debug همان را بی بررسی پرچم‌ها می‌خواهد): `showIntro` فقط بر پایهٔ پرچم معرفی. */
    fun forcedLaunch(source: OnboardingSource): OnboardingLaunch =
        if (source.introDoneRaw == "1") OnboardingLaunch.WIZARD else OnboardingLaunch.INTRO

    fun startWrites(): List<Pair<String, String>> = listOf(KEY_IN_PROGRESS to IN_PROGRESS)

    /** `finish()` تور: «رد کردن» یا «بعدی ←» اسلاید آخر. */
    fun introDoneWrites(): List<Pair<String, String>> = listOf(KEY_INTRO_DONE to "1")

    /** `validate()` گام «مشخصات شما». */
    fun validate(first: String, last: String, mobile: String): OnboardingProfileCheck {
        val f = clean(first)
        val l = clean(last)
        val m = toEnglishDigits(mobile).replace(MOBILE_STRIP, "")
        val mobileError = if (m.isNotEmpty() && !MOBILE.matches(m)) MOBILE_INVALID else ""
        return OnboardingProfileCheck(
            firstError = if (f.isEmpty()) FIRST_REQUIRED else "",
            lastError = if (l.isEmpty()) LAST_REQUIRED else "",
            mobileError = mobileError,
            first = f,
            last = l,
            mobile = m,
        )
    }

    /** `Object.assign({}, stored || {}, {firstName, lastName, fullName: (f + " " + l).trim(), mobile})`. */
    fun mergedProfile(stored: UserProfile?, check: OnboardingProfileCheck, joinDateIfMissing: String?): UserProfile {
        val base = stored ?: EMPTY_PROFILE
        val next = base.copy(
            firstName = check.first,
            lastName = check.last,
            fullName = jsTrim("${check.first} ${check.last}"),
            mobile = check.mobile,
        )
        return if (joinDateIfMissing != null && ProfilePageRules.needsJoinDate(next)) next.copy(joinDate = joinDateIfMissing) else next
    }

    /** مقدارهای آغازین گام «یادآورها» از ذخیره (`read(...)` در `build`). */
    fun preferences(source: OnboardingSource): OnboardingPreferences = OnboardingPreferences(
        dailyReminder = source.reminderRaw != "false",
        time = clean(source.reminderTimeRaw).ifEmpty { DEFAULT_TIME },
        checkAlertDays = clean(source.checkAlertDaysRaw).ifEmpty { DEFAULT_DAYS },
    )

    /**
     * `savePreferencesAndFinish` + `finishOnboardingAndEnterApp`: یادآوری، ساعت (`clean(time) || dailyReminderTime || "21:00"`)، روزها
     * (`String(selected || "3")`) و `first_run_profile_done = "1"`؛ سپس [KEY_IN_PROGRESS] حذف می‌شود. **B146:** بی `hesabno:currency`.
     */
    fun finishWrites(preferences: OnboardingPreferences, initialTime: String = DEFAULT_TIME): List<Pair<String, String>> {
        val time = clean(preferences.time).ifEmpty { initialTime.ifEmpty { DEFAULT_TIME } }
        return listOf(
            KEY_REMINDER to if (preferences.dailyReminder) "true" else "false",
            KEY_REMINDER_TIME to time,
            KEY_CHECK_ALERT_DAYS to preferences.checkAlertDays.ifEmpty { DEFAULT_DAYS },
            KEY_PROFILE_DONE to "1",
        )
    }

    /**
     * نمایش ورودی `type="time"` (`HH:mm`) مثل مرجع موبایل Chromium: «09:00 PM» (ساعت ۱۲تایی دورقمی با AM/PM، ارقام لاتین).
     * مقدار نامعتبر همان‌طور که هست نشان داده می‌شود.
     */
    fun timeLabel(value: String): String {
        val m = TIME.matchEntire(value.trim()) ?: return value
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2]
        if (h > 23 || min.toInt() > 59) return value
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "${h12.toString().padStart(2, '0')}:$min ${if (h < 12) "AM" else "PM"}"
    }

    /** `String(v || "").replace(/\s+/g, " ").trim()` با فاصله‌های یونیکدی `\s` جاوااسکریپت. */
    fun clean(value: String?): String = jsTrim((value ?: "").replace(JS_SPACES, " "))

    /** `toEnglishDigits`: ارقام فارسی و عربی ⇒ لاتین. */
    fun toEnglishDigits(value: String): String = buildString(value.length) {
        for (c in value) {
            append(
                when (c) {
                    in '۰'..'۹' -> '0' + (c - '۰')
                    in '٠'..'٩' -> '0' + (c - '٠')
                    else -> c
                },
            )
        }
    }

    private fun jsTrim(value: String): String = value.replace(JS_EDGES, "")

    private const val JS_SPACE_CLASS = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"
    private val JS_SPACES = Regex("[$JS_SPACE_CLASS]+")
    private val JS_EDGES = Regex("^[$JS_SPACE_CLASS]+|[$JS_SPACE_CLASS]+$")
    private val MOBILE_STRIP = Regex("[$JS_SPACE_CLASS-]")
    private val TIME = Regex("^(\\d{1,2}):(\\d{2})$")
    private val MOBILE = Regex("^\\+?[0-9]{7,15}$")

    private val EMPTY_PROFILE = UserProfile(
        fullName = null, firstName = null, lastName = null, mobile = null, email = null, accountType = null, businessName = null,
        nationalId = null, businessPhone = null, jobTitle = null, avatarColor = null, avatarEmoji = null, joinDate = null,
        userCode = null, plan = null, bio = null, syncStatus = null, lastBackupDate = null, extraJson = null,
    )
}
