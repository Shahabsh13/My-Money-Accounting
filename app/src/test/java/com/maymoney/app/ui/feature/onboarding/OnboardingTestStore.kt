package com.maymoney.app.ui.feature.onboarding

import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import com.maymoney.app.settings.PermissionsWriteTestStore

/**
 * ذخیره‌گاه درون‌حافظهٔ اجرای اول برای آزمون‌های رابط: [OnboardingRepository] جعلی (کلیدهای `stored_values` + پروفایل)، کنش‌های
 * واقعی «مدیریت دسترسی‌ها» روی [PermissionsWriteTestStore] (گوشی جعلی اندروید ۱۴: فقط حافظه داده‌شده، مثل مرجع بی HnBridge) و
 * ViewModel واقعی. نوشتن یا خواندن `hesabno:currency` آزمون را می‌شکند.
 */
class OnboardingTestStore(seed: Map<String, String> = emptyMap(), theme: String? = null, today: String = "1405/10/08") {
    val values = LinkedHashMap(seed)
    var profile: UserProfile? = null
    val permissions = PermissionsWriteTestStore(emptyMap())

    val repository = object : OnboardingRepository {
        override suspend fun source() = OnboardingSource(
            profileDoneRaw = values[OnboardingRules.KEY_PROFILE_DONE],
            inProgressRaw = values[OnboardingRules.KEY_IN_PROGRESS],
            introDoneRaw = values[OnboardingRules.KEY_INTRO_DONE],
            profileFirstName = profile?.firstName,
            reminderRaw = values[OnboardingRules.KEY_REMINDER],
            reminderTimeRaw = values[OnboardingRules.KEY_REMINDER_TIME],
            checkAlertDaysRaw = values[OnboardingRules.KEY_CHECK_ALERT_DAYS],
        )

        override suspend fun write(values: List<Pair<String, String>>) {
            values.forEach { (k, v) ->
                check(k != CURRENCY) { "Native must never write hesabno:currency" }
                this@OnboardingTestStore.values[k] = v
            }
        }

        override suspend fun remove(key: String) {
            check(key != CURRENCY) { "Native must never remove hesabno:currency" }
            values.remove(key)
        }

        override suspend fun profile(): UserProfile? = profile

        override suspend fun saveProfile(profile: UserProfile) {
            this@OnboardingTestStore.profile = profile
        }
    }

    private val stored = object : StoredValueRepository {
        override suspend fun get(storageKey: String): StoredValue? {
            check(storageKey != CURRENCY) { "Native must never read hesabno:currency" }
            return if (storageKey == "hesabno:theme" && theme != null) StoredValue(storageKey, theme) else null
        }
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) = error("onboarding never writes through StoredValueRepository")
    }

    val vm = OnboardingViewModel(EditOnboardingUseCase(repository), stored, { today }, permissions.edit)

    companion object {
        const val CURRENCY = "hesabno:currency"
    }
}
