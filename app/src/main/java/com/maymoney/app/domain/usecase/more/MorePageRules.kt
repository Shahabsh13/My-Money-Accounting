package com.maymoney.app.domain.usecase.more

import com.maymoney.app.domain.model.MorePageItem
import com.maymoney.app.domain.model.MorePageSection
import com.maymoney.app.domain.model.MorePageView
import com.maymoney.app.domain.model.MoreProfileCard
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors

/**
 * قواعد خالص صفحهٔ «بیشتر و امکانات»، پورت خط‌به‌خط `jq` در `067-inline.js` همراه با اسکریپت‌های 077 (کارت
 * «پروژه‌ها و اعضای خانواده»)، 078 (گروه‌بندی و ترتیب، حذف «دانلود فایل HTML»، «پروفایل شخصی» و «آخرین پشتیبان»)،
 * 147 (پنهان کردن نشان‌ها) و 212 (حذف زیرعنوان صفحه). هیچ چیز نمی‌نویسد.
 *
 * پروفایل مثل `m9` = `{...Lj, ...ذخیره‌شده}`؛ چون همهٔ فیلدهای این کارت با `||` خوانده می‌شوند، فیلد null (کلید
 * ناموجود یا null صریح) همان پیش‌فرض `Lj` را می‌دهد.
 */
object MorePageRules {
    const val DEFAULT_NAME = "کاربر"
    const val DEFAULT_SUBTITLE = "سیستم جامع حسابداری شخصی و کسب‌وکار"
    const val DEFAULT_EMOJI = "👤"
    const val DEFAULT_COLOR = "emerald"
    const val DEFAULT_VERSION = "1.0.2"
    const val KEY_LAST_BACKUP = "hesabno:last_backup_date"

    /** متنی که 078 (`profileClean`) با «پروفایل شخصی» جایگزین می‌کند. */
    private const val PLACEHOLDER_MOBILE = "همراه: ۰۹۱۲۳۴۵۶۷۸۹"
    private const val PERSONAL_PROFILE = "پروفایل شخصی"

    /**
     * کلیدهای رنگ آواتار: جدول واحد ۹ رنگی `mb` ([ProfileAvatarColors]، اصلاح B10 بند ۸)؛ هر مقدار دیگر زمردی می‌شود.
     * WebView در `jq` فقط ۶ رنگ دارد ([WEBVIEW_AVATAR_COLORS]) و teal/purple/stone را زمردی نشان می‌دهد.
     */
    val AVATAR_COLORS: List<String> = ProfileAvatarColors.IDS

    /** جدول ۶ رنگی `ee` در `jq` (رفتار WebView، فقط برای مستندسازی). */
    val WEBVIEW_AVATAR_COLORS: List<String> = listOf("emerald", "violet", "sky", "amber", "rose", "indigo")

    /** رنگ کارت «بیشتر» در WebView (B10): خارج از ۶ رنگ ⇒ زمردی. */
    fun webViewMoreAvatarColor(raw: String?): String =
        raw.orEmpty().ifEmpty { DEFAULT_COLOR }.takeIf { it in WEBVIEW_AVATAR_COLORS } ?: DEFAULT_COLOR

    const val ACCOUNTS = "accounts"
    const val CHECKS = "checks"
    const val LOANS = "loans"
    const val BUDGETING = "budgeting"
    const val PAYAMBANK = "payambank"
    const val RECURRING = "recurring"
    const val PROJECTS = "projects"
    const val BASE_SETTINGS = "baseSettings"
    const val PERMISSIONS = "permissions"
    const val FISCAL_YEAR = "fiscalYear"
    const val EXPORTED_FILES = "exportedFiles"
    const val BACKUP = "backup"

    /**
     * B166 (پیرو B165، ورود پارمیس با تصمیم مالک ۲۰۲۶-۱۲-۳۰ کنار گذاشته شد): WebView «تهیه فایل پشتیبان، پارمیس و ریست داده‌ها»
     * ([WEBVIEW_BACKUP_DESCRIPTION]) را می‌نویسد؛ Native فقط آنچه هست: پشتیبان JSON/اکسل My Money و ریست.
     */
    const val BACKUP_DESCRIPTION = "تهیه فایل پشتیبان JSON و اکسل و ریست داده‌ها"

    /** متن WebView همان ردیف (`Wr`/077) پیش از B166؛ فقط برای سند و آزمون مرجع. */
    const val WEBVIEW_BACKUP_DESCRIPTION = "تهیه فایل پشتیبان، پارمیس و ریست داده‌ها"

    /** همهٔ گزینه‌ها با متن `Wr`/077 (بدون «دانلود فایل HTML مستقل نرم‌افزار» که 078 حذف می‌کند). */
    private val ITEMS: Map<String, MorePageItem> = listOf(
        MorePageItem(BASE_SETTINGS, "تنظیمات پایه", "واحد پول و تنظیمات اولیه برنامه"),
        MorePageItem(ACCOUNTS, "سرفصل حساب‌ها", "بانک‌ها، صندوق‌ها، هزینه‌ها و اشخاص"),
        MorePageItem(CHECKS, "چک‌ها و اسناد صیادی", "ثبت، پیگیری و وضعیت وصول چک‌ها"),
        MorePageItem(LOANS, "وام و خریدهای اقساطی", "مدیریت وام‌ها، خریدهای قسطی و سررسیدها"),
        MorePageItem(PAYAMBANK, "پیامبانک", "استخراج خودکار پیامک‌های واریز و برداشت"),
        MorePageItem(BUDGETING, "بودجه‌بندی هوشمند", "تعیین سقف هزینه ماهانه و کنترل مصرف"),
        MorePageItem(RECURRING, "دوره‌ای و میانبرهای سریع", "زمان‌بندی پرداخت‌ها و ثبت فوری تراکنش‌ها"),
        MorePageItem(PROJECTS, "پروژه‌ها و اعضای خانواده", "مدیریت مراکز هزینه و افراد خانواده"),
        MorePageItem(PERMISSIONS, "مدیریت دسترسی‌ها", "تنظیم دسترسی دوربین، اعلان و حافظه"),
        MorePageItem(FISCAL_YEAR, "سال مالی و دوره‌های مالی", "بستن حساب‌ها و تفکیک دوره مالی"),
        MorePageItem(EXPORTED_FILES, "فایل‌های خروجی و گزارش‌ها", "آرشیو فایل‌های اکسل و PDF تولیدشده"),
        MorePageItem(BACKUP, "پشتیبان‌گیری و بازیابی داده‌ها", BACKUP_DESCRIPTION),
    ).associateBy { it.id }

    /** گروه‌ها و ترتیب `groups` در 078. */
    private val GROUPS: List<Pair<String, List<String>>> = listOf(
        "مدیریت مالی" to listOf(ACCOUNTS, CHECKS, LOANS, BUDGETING),
        "ابزارهای کاربردی" to listOf(PAYAMBANK, RECURRING, PROJECTS),
        "تنظیمات" to listOf(BASE_SETTINGS, PERMISSIONS),
        "دوره مالی و پشتیبان‌گیری" to listOf(FISCAL_YEAR, EXPORTED_FILES, BACKUP),
    )

    /** نمای کامل صفحه. [lastBackupRaw] مقدار خام `hesabno:last_backup_date`؛ [appVersion] نسخهٔ برنامهٔ میزبان. */
    fun view(profile: UserProfile?, lastBackupRaw: String?, appVersion: String?): MorePageView =
        MorePageView(profileCard(profile), sections(lastBackupRaw), version(appVersion))

    /** کارت پروفایل: نام، زیرنویس (`jq` + 078)، شکلک و رنگ آواتار. */
    fun profileCard(profile: UserProfile?): MoreProfileCard {
        val name = profile?.fullName.orEmpty().ifEmpty { DEFAULT_NAME }
        val business = profile?.businessName.orEmpty()
        val mobile = profile?.mobile.orEmpty()
        val raw = when {
            profile?.accountType == "business" && business.isNotEmpty() -> business
            mobile.isNotEmpty() -> "همراه: $mobile"
            else -> DEFAULT_SUBTITLE
        }
        val subtitle = if (clean(raw) == PLACEHOLDER_MOBILE) PERSONAL_PROFILE else raw
        val emoji = profile?.avatarEmoji.orEmpty().ifEmpty { DEFAULT_EMOJI }
        val color = profile?.avatarColor.orEmpty().ifEmpty { DEFAULT_COLOR }.takeIf { it in AVATAR_COLORS } ?: DEFAULT_COLOR
        return MoreProfileCard(name, subtitle, emoji, color)
    }

    /** گروه‌ها به ترتیب 078؛ زیرنویس پشتیبان‌گیری با `last_backup_date` ناخالی «آخرین پشتیبان: …» می‌شود. */
    fun sections(lastBackupRaw: String?): List<MorePageSection> = GROUPS.map { (heading, ids) ->
        MorePageSection(
            heading,
            ids.map { id ->
                val item = ITEMS.getValue(id)
                if (id == BACKUP) item.copy(description = backupDescription(lastBackupRaw)) else item
            },
        )
    }

    /** `updateBackupSubtitle` در 078. */
    fun backupDescription(lastBackupRaw: String?): String =
        if (!lastBackupRaw.isNullOrEmpty()) "آخرین پشتیبان: $lastBackupRaw" else BACKUP_DESCRIPTION

    /** نسخه مثل تابع داخل `jq`: مقدار trim‌شدهٔ میزبان اگر ناخالی، وگرنه «1.0.2». */
    fun version(appVersion: String?): String = appVersion?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_VERSION

    /** `clean` در 078: هر دنبالهٔ فاصلهٔ JS (`\s`) یک فاصله و trim. */
    private fun clean(value: String): String = value.replace(JS_SPACE, " ").trim(*JS_SPACE_CHARS)

    private const val JS_SPACE_CLASS = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"
    private val JS_SPACE = Regex("[$JS_SPACE_CLASS]+")
    private val JS_SPACE_CHARS: CharArray = (
        listOf('\t', '\n', '\u000B', '\u000C', '\r', ' ', '\u00A0', '\u1680', '\u2028', '\u2029', '\u202F', '\u205F', '\u3000', '\uFEFF') +
            ('\u2000'..'\u200A')
        ).toCharArray()
}
