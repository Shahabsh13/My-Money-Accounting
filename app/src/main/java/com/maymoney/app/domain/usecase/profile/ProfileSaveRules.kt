package com.maymoney.app.domain.usecase.profile

import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.model.ProfileFieldError
import com.maymoney.app.domain.model.ProfileForm
import com.maymoney.app.domain.model.ProfileSavePlan
import com.maymoney.app.domain.model.UserProfile

/**
 * قواعد خالص «ذخیره و تأیید» صفحهٔ پروفایل (`P` در `Gq`) با اصلاح‌های فقط-Native B3–B6 و تصمیم‌های ۵ و ۷.
 *
 * در فاز A فقط [validate] برای نمایش خطا به کار می‌رود (تصمیم ۳)؛ ذخیرهٔ معتبر به هیچ نوشتنی وصل نیست و [plan] فقط
 * قاعدهٔ فاز C را قفل می‌کند.
 */
object ProfileSaveRules {
    const val ERROR_FIRST_NAME = "⚠️ لطفاً نام خود را وارد کنید"
    const val ERROR_MOBILE = "شماره موبایل معتبر نیست"
    const val ERROR_EMAIL = "ایمیل معتبر نیست"
    const val SAVED_TOAST = "مشخصات حساب کاربری و آواتار با موفقیت ذخیره شد ✨"

    /** قاعدهٔ موبایل اسکریپت 217 (پس از ارقام فارسی/عربی → لاتین و حذف فاصله و خط تیره). */
    private val MOBILE = Regex("^\\+?\\d{7,15}$")
    private val MOBILE_STRIP = Regex("[\\s-]")

    /** بررسی سبک ایمیل: یک @، بدون فاصله، نقطه‌ای در دامنه. */
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    /** خطاها به ترتیب فیلدها (نام، موبایل، ایمیل)؛ پیام اولین خطا همان پیام پایین صفحه است. */
    fun validate(form: ProfileForm): List<ProfileFieldError> = buildList {
        if (form.firstName.isBlank()) add(ProfileFieldError(ProfileField.FIRST_NAME, ERROR_FIRST_NAME))
        if (!isValidMobile(form.mobile)) add(ProfileFieldError(ProfileField.MOBILE, ERROR_MOBILE))
        if (!isValidEmail(form.email)) add(ProfileFieldError(ProfileField.EMAIL, ERROR_EMAIL))
    }

    /** فرم با حلقهٔ خطا روی همهٔ فیلدهای نامعتبر (نمایش فاز A). */
    fun withErrors(form: ProfileForm, errors: List<ProfileFieldError>): ProfileForm =
        form.copy(errors = errors.map { it.field }.toSet())

    /** موبایل خالی مجاز است؛ وگرنه قاعدهٔ 217. */
    fun isValidMobile(raw: String): Boolean {
        if (raw.isBlank()) return true
        return MOBILE.matches(latinDigits(raw).replace(MOBILE_STRIP, ""))
    }

    /** ایمیل خالی مجاز است. */
    fun isValidEmail(raw: String): Boolean = raw.isBlank() || EMAIL.matches(raw.trim())

    /**
     * برنامهٔ ذخیره (فاز C؛ اکنون وصل نیست).
     *
     * - نام و نام خانوادگی trim می‌شوند و نام خانوادگی دقیقاً همانی است که تایپ شده (B3، B4)؛ fullName = اتصال با یک فاصله.
     * - موبایل و ایمیل فقط trim می‌شوند (ارقام همان‌طور که تایپ شده‌اند تا زیرنویس «بیشتر» عوض نشود).
     * - فقط کلیدهای تغییرکرده جایگزین می‌شوند؛ پیش‌فرض‌های `Lj` و `__invalidFirstName` هرگز افزوده نمی‌شوند (B6).
     *   شکلک و رنگ فقط اگر نسبت به [initial] عوض شده باشند (تا 👤/زمردیِ پیش‌فرض نوشته نشود).
     * - `joinDate` خالی/پیش‌فرض قدیمی یک بار با [today] نوشته می‌شود (تصمیم ۷).
     */
    fun plan(stored: UserProfile?, initial: ProfileForm, form: ProfileForm, today: String): ProfileSavePlan {
        val errors = validate(form)
        if (errors.isNotEmpty()) return ProfileSavePlan.Invalid(errors)
        val base = stored ?: EMPTY
        val first = form.firstName.trim()
        val last = form.lastName.trim()
        val full = listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
        val mobile = form.mobile.trim()
        val email = form.email.trim()
        val changed = mutableListOf<String>()
        var next = base
        if (full != base.fullName.orEmpty() || first != base.firstName.orEmpty() || last != base.lastName.orEmpty()) {
            next = next.copy(fullName = full, firstName = first, lastName = last)
            changed += listOf("fullName", "firstName", "lastName")
        }
        if (mobile != base.mobile.orEmpty()) {
            next = next.copy(mobile = mobile)
            changed += "mobile"
        }
        if (email != base.email.orEmpty()) {
            next = next.copy(email = email)
            changed += "email"
        }
        if (form.avatarColorId != initial.avatarColorId) {
            next = next.copy(avatarColor = form.avatarColorId)
            changed += "avatarColor"
        }
        if (form.avatarEmoji != initial.avatarEmoji) {
            next = next.copy(avatarEmoji = form.avatarEmoji)
            changed += "avatarEmoji"
        }
        if (ProfilePageRules.needsJoinDate(stored)) {
            next = next.copy(joinDate = today)
            changed += "joinDate"
        }
        return ProfileSavePlan.Valid(next, changed)
    }

    /** پروفایل تهی برای نصب بی‌پروفایل (هیچ پیش‌فرض `Lj` کپی نمی‌شود). */
    val EMPTY = UserProfile(
        fullName = null, firstName = null, lastName = null, mobile = null, email = null, accountType = null,
        businessName = null, nationalId = null, businessPhone = null, jobTitle = null, avatarColor = null, avatarEmoji = null,
        joinDate = null, userCode = null, plan = null, bio = null, syncStatus = null, lastBackupDate = null, extraJson = null,
    )

    /** ارقام فارسی (U+06F0..) و عربی (U+0660..) → لاتین (`toEnglishDigits` در 217). */
    fun latinDigits(value: String): String = buildString(value.length) {
        value.forEach { c ->
            append(
                when (c) {
                    in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    else -> c
                },
            )
        }
    }

    // ---- رفتار دقیق WebView (مستندسازی) ----

    /**
     * `P` در `Gq` برای سه فیلد نام: null یعنی خطای نام. بقیهٔ شیء (`{...x}` با همهٔ پیش‌فرض‌های `Lj` و
     * `__invalidFirstName:false`) بی‌تغییر نوشته می‌شود؛ موبایل و ایمیل اعتبارسنجی نمی‌شوند (B5).
     */
    fun webViewSaveNames(firstName: String, lastName: String, fullName: String): Triple<String, String, String>? {
        if (firstName.trim().isEmpty()) return null
        val u = "$firstName $lastName".trim().ifEmpty { fullName.trim() }.ifEmpty { "کاربر" }
        val words = u.split(" ")
        val first = firstName.ifEmpty { words[0] }
        val last = lastName.ifEmpty { words.drop(1).joinToString(" ") }
        return Triple(u, first, last)
    }
}
