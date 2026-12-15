package com.maymoney.app.domain.usecase.profile

import com.maymoney.app.domain.model.ProfileAvatarColor
import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.model.ProfileForm
import com.maymoney.app.domain.model.ProfilePageSource
import com.maymoney.app.domain.model.ProfilePageView
import com.maymoney.app.domain.model.UserProfile

/**
 * قواعد خالص صفحهٔ «ویرایش پروفایل» (بند ۸)، پورت `m9` + `Gq` در `067-inline.js` با اصلاح‌های فقط-Native
 * (B1، B2، B7، B8، B10؛ تصمیم‌های مالک ۲۰۲۶-۱۲-۱۴). هیچ چیز نمی‌نویسد و `hesabno:currency` را نمی‌خواند.
 *
 * رفتار دقیق WebView (از جمله باگ‌ها) در توابع `webView*` مستند و در آزمون‌ها قفل شده است.
 */
object ProfilePageRules {
    const val DEFAULT_NAME = "کاربر"
    const val DEFAULT_USER_CODE = "HN-84920"
    const val USER_CODE_PREFIX = "کد کاربر: "
    const val KEY_PROFILE = "hesabno:user_profile"
    const val KEY_THEME = "hesabno:theme"

    /** تاریخ عضویت پیش‌فرض قدیمی که `m9` با امروز جایگزین می‌کند. */
    val PLACEHOLDER_JOIN_DATES: Set<String> = setOf("1402/01/15", "۱۴۰۲/۰۱/۱۵")

    private val SPACES = Regex("\\s+")

    /** نمای آغازین Native. */
    fun view(source: ProfilePageSource): ProfilePageView {
        val profile = source.profile
        var first = profile?.firstName.orEmpty()
        var last = profile?.lastName.orEmpty()
        val storedFull = profile?.fullName.orEmpty()
        // B1 (تصمیم ۲): پروفایل قدیمی فقط با fullName ⇒ کلمهٔ اول نام، بقیه نام خانوادگی؛ فقط وقتی هر دو خالی‌اند.
        val prefilled = first.isBlank() && last.isBlank() && storedFull.isNotBlank()
        if (prefilled) {
            val words = storedFull.trim().split(SPACES)
            first = words.first()
            last = words.drop(1).joinToString(" ")
        }
        // B2: null = خالی؛ fullName خالی ⇒ نام و نام خانوادگی ⇒ «کاربر» (مثل کارت «بیشتر»).
        val fullName = collapse(storedFull).ifEmpty { joinName(first, last) }
        val color = ProfileAvatarColors.of(profile?.avatarColor)
        val code = profile?.userCode?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_CODE
        val join = membershipDate(profile, source.today)
        val form = ProfileForm(
            firstName = first,
            lastName = last,
            fullName = fullName,
            mobile = profile?.mobile.orEmpty(),
            email = profile?.email.orEmpty(),
            avatarEmoji = profile?.avatarEmoji?.takeIf { it.isNotBlank() } ?: ProfileAvatarColors.DEFAULT_EMOJI,
            avatarColorId = color.id,
        )
        return ProfilePageView(
            headerTitle = title(form),
            userCode = code,
            userCodeText = USER_CODE_PREFIX + code,
            membershipDate = toPersianDigits(join.first),
            membershipDateIsToday = join.second,
            avatarColor = color,
            form = form,
            prefilledFromFullName = prefilled,
            isLight = source.themeRaw == "light",
        )
    }

    /** عنوان زندهٔ سربرگ و کارت برای فرم فعلی (`x.fullName || "کاربر"`). */
    fun title(form: ProfileForm): String = collapse(form.fullName).ifEmpty { DEFAULT_NAME }

    /** رنگ زندهٔ آواتار. */
    fun color(form: ProfileForm): ProfileAvatarColor = ProfileAvatarColors.of(form.avatarColorId)

    /** تایپ در «نام» (`_` در `Gq`): خطای نام پاک می‌شود و fullName = نام + نام خانوادگی. */
    fun withFirstName(form: ProfileForm, value: String): ProfileForm =
        form.copy(firstName = value, fullName = joinName(value, form.lastName), errors = form.errors - ProfileField.FIRST_NAME)

    /** تایپ در «نام خانوادگی» (`z` در `Gq`)؛ خطای نام عوض نمی‌شود. */
    fun withLastName(form: ProfileForm, value: String): ProfileForm =
        form.copy(lastName = value, fullName = joinName(form.firstName, value))

    /** تایپ در «شماره تلفن همراه»؛ خطای موبایل (فقط Native، B5) پاک می‌شود. */
    fun withMobile(form: ProfileForm, value: String): ProfileForm =
        form.copy(mobile = value, errors = form.errors - ProfileField.MOBILE)

    /** تایپ در «آدرس ایمیل»؛ خطای ایمیل (فقط Native، B5) پاک می‌شود. */
    fun withEmail(form: ProfileForm, value: String): ProfileForm =
        form.copy(email = value, errors = form.errors - ProfileField.EMAIL)

    fun withEmoji(form: ProfileForm, emoji: String): ProfileForm = form.copy(avatarEmoji = emoji)

    fun withColor(form: ProfileForm, colorId: String): ProfileForm = form.copy(avatarColorId = ProfileAvatarColors.of(colorId).id)

    /**
     * تاریخ عضویت (B7/B8، تصمیم ۷): مقدار ذخیره‌شده اگر ناخالی و غیر پیش‌فرض قدیمی، وگرنه امروز (فقط در حافظه).
     * دومی true یعنی امروز نشان داده شد.
     */
    fun membershipDate(profile: UserProfile?, today: String): Pair<String, Boolean> {
        val stored = profile?.joinDate
        return if (stored.isNullOrBlank() || stored in PLACEHOLDER_JOIN_DATES) today to true else stored to false
    }

    /** آیا `joinDate` ذخیره‌شده باید در اولین ذخیرهٔ Native نوشته شود (تصمیم ۷). */
    fun needsJoinDate(profile: UserProfile?): Boolean = membershipDate(profile, "").second

    /** `${first} ${last}`.trim() با ترکیب `E || U` در `_`/`z`؛ فاصله‌های داخلی همان‌طور که HTML نشان می‌دهد یکی می‌شوند. */
    private fun joinName(first: String, last: String): String = collapse("$first $last")

    private fun collapse(value: String): String = value.replace(SPACES, " ").trim()

    fun toPersianDigits(value: String?): String = buildString {
        value.orEmpty().forEach { c -> append(if (c in '0'..'9') '۰' + (c - '0') else c) }
    }

    // ---- رفتار دقیق WebView (مستندسازی؛ در Native استفاده نمی‌شود) ----

    /**
     * نمای WebView: `{...Lj, ...stored}` (`m9`) سپس مشتقات `Gq`. [explicitNulls] کلیدهایی که در JSON ذخیره‌شده null صریح
     * دارند (در دامنه همان null می‌شوند ولی در JS «null» چاپ می‌شوند). خروجی: header، userCodeText (بدون trim)، تاریخ
     * عضویت (ارقام فارسی)، شکلک، رنگ و چهار فیلد.
     */
    fun webViewView(profile: UserProfile?, explicitNulls: Set<String>, today: String): WebViewProfile {
        fun merged(key: String, value: String?, default: String): String? = when {
            profile == null -> default
            value != null -> value
            key in explicitNulls -> null
            else -> default
        }
        val first = merged("firstName", profile?.firstName, "")
        val last = merged("lastName", profile?.lastName, "")
        val full = merged("fullName", profile?.fullName, "")
        val fullName = full?.takeIf { it.isNotEmpty() } ?: "${first ?: "null"} ${last ?: "null"}".trim()
        val join = merged("joinDate", profile?.joinDate, "")
        val joinShown = if (profile == null || join.isNullOrEmpty() || join in PLACEHOLDER_JOIN_DATES) today else join
        val colorId = merged("avatarColor", profile?.avatarColor, ProfileAvatarColors.DEFAULT_ID)
        return WebViewProfile(
            headerTitle = fullName.ifEmpty { DEFAULT_NAME },
            userCodeText = USER_CODE_PREFIX + merged("userCode", profile?.userCode, DEFAULT_USER_CODE).orEmpty(),
            membershipDate = toPersianDigits(joinShown),
            avatarEmoji = merged("avatarEmoji", profile?.avatarEmoji, "👤")?.takeIf { it.isNotEmpty() } ?: "👤",
            avatarColor = ProfileAvatarColors.of(colorId),
            firstName = first.orEmpty(),
            lastName = last.orEmpty(),
            mobile = merged("mobile", profile?.mobile, "").orEmpty(),
            email = merged("email", profile?.email, "").orEmpty(),
        )
    }

    /** خروجی [webViewView]. */
    data class WebViewProfile(
        val headerTitle: String,
        val userCodeText: String,
        val membershipDate: String,
        val avatarEmoji: String,
        val avatarColor: ProfileAvatarColor,
        val firstName: String,
        val lastName: String,
        val mobile: String,
        val email: String,
    )
}
