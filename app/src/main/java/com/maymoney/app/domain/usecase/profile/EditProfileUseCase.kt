package com.maymoney.app.domain.usecase.profile

import com.maymoney.app.domain.model.ProfileForm
import com.maymoney.app.domain.model.ProfileSavePlan
import com.maymoney.app.domain.repository.ProfileWriteRepository

/**
 * «ذخیره و تأیید» پروفایل (فاز C، C-8c؛ قاعدهٔ مالک (د) بند ۸): برنامهٔ [ProfileSaveRules.plan] روی سطر **همین حالا**ی
 * `user_profile` و نوشتن فقط کلیدهای تغییرکرده؛ `joinDate` خالی/پیش‌فرض قدیمی یک بار با [today] (همان تاریخی که صفحه نشان داده؛
 * تصمیم ۷). فرم بی‌تغییر با `joinDate` موجود هیچ نمی‌نویسد (B6).
 */
class EditProfileUseCase(private val write: ProfileWriteRepository) {
    suspend fun save(initial: ProfileForm, form: ProfileForm, today: String): ProfileSavePlan {
        val plan = ProfileSaveRules.plan(write.profile(), initial, form, today)
        if (plan is ProfileSavePlan.Valid && plan.changedKeys.isNotEmpty()) write.save(plan.profile, plan.changedKeys)
        return plan
    }
}
