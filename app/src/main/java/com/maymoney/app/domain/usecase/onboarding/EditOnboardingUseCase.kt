package com.maymoney.app.domain.usecase.onboarding

import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.model.OnboardingPreferences
import com.maymoney.app.domain.model.OnboardingProfileCheck
import com.maymoney.app.domain.repository.OnboardingRepository

/**
 * کنش‌های اجرای اول نسخهٔ نصبی (217 WebView، [OnboardingRules]) روی `stored_values`/`user_profile` پایگاه Native. هر نوشتن همان
 * لحظه‌ای است که WebView می‌نویسد: شروع (`in_progress`)، پایان تور، «بعدی» معتبر گام مشخصات (پروفایل) و «ورود به برنامه».
 */
class EditOnboardingUseCase(private val repository: OnboardingRepository) {
    /** باز شدن برنامه (`startFirstRun`): اگر شروع شود، `in_progress = "onboarding"` نوشته می‌شود. */
    suspend fun start(): OnboardingLaunch {
        val launch = OnboardingRules.launch(repository.source())
        if (launch != OnboardingLaunch.NONE) repository.write(OnboardingRules.startWrites())
        return launch
    }

    /** پیش‌نمایش debug (مثل `?firstRun=1`): همیشه شروع می‌شود. */
    suspend fun forceStart(): OnboardingLaunch {
        val launch = OnboardingRules.forcedLaunch(repository.source())
        repository.write(OnboardingRules.startWrites())
        return launch
    }

    suspend fun finishIntro() = repository.write(OnboardingRules.introDoneWrites())

    suspend fun preferences(): OnboardingPreferences = OnboardingRules.preferences(repository.source())

    /** «بعدی» گام مشخصات: معتبر ⇒ پروفایل ادغام و ذخیره (با تاریخ عضویت [today] اگر نیست؛ null فقط در آزمون تفاضلی). */
    suspend fun saveProfile(first: String, last: String, mobile: String, today: String?): OnboardingProfileCheck {
        val check = OnboardingRules.validate(first, last, mobile)
        if (check.valid) repository.saveProfile(OnboardingRules.mergedProfile(repository.profile(), check, today))
        return check
    }

    /** «ورود به برنامه». */
    suspend fun finish(preferences: OnboardingPreferences, initialTime: String) {
        repository.write(OnboardingRules.finishWrites(preferences, initialTime))
        repository.remove(OnboardingRules.KEY_IN_PROGRESS)
    }
}
