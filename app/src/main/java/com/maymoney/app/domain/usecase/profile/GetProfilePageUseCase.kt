package com.maymoney.app.domain.usecase.profile

import com.maymoney.app.domain.model.ProfilePageSource
import com.maymoney.app.domain.model.ProfilePageView
import com.maymoney.app.domain.repository.ProfilePageRepository

/**
 * نمای فقط-خواندنی صفحهٔ «ویرایش پروفایل» (بند ۸): پروفایل و تم از [repository]، امروز از فراخوان (تهران، `yyyy/MM/dd`).
 * هیچ چیز نمی‌نویسد (برخلاف `m9` که `joinDate` را هنگام بارگذاری ذخیره می‌کند، B7).
 */
class GetProfilePageUseCase(private val repository: ProfilePageRepository) {
    suspend operator fun invoke(today: String): ProfilePageView =
        ProfilePageRules.view(source(today))

    suspend fun source(today: String): ProfilePageSource =
        ProfilePageSource(repository.profile(), repository.theme(), today)
}
