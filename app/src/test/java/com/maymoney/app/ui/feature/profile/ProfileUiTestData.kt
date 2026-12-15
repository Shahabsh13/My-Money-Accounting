package com.maymoney.app.ui.feature.profile

import com.maymoney.app.data.repository.ProfilePageRepositoryImpl
import com.maymoney.app.domain.usecase.profile.GetProfilePageUseCase
import com.maymoney.app.profile.ProfileTestData
import kotlinx.coroutines.runBlocking

/**
 * دادهٔ رابط بند ۸-۲: سناریوهای `profile/profile-reference.json` (همان دادهٔ ساختگی عکس‌های `docs/references/item8`) از راه
 * مخزن واقعی فقط-خواندنی و DAOهای جعلی شمارنده. `hesabno:currency = toman` هم هست تا ثابت شود خوانده نمی‌شود.
 */
object ProfileUiTestData {
    class Fixture(
        val vm: ProfileViewModel,
        val profiles: ProfileTestData.ProfileDao,
        val stored: ProfileTestData.StoredDao,
        val copies: MutableList<String>,
        val loads: () -> Int,
    )

    fun viewModel(scenario: String, light: Boolean = false, clipboardWorks: Boolean = true): Fixture {
        val json = ProfileTestData.storedJson(ProfileTestData.scenarios.getValue(scenario))
        val profiles = ProfileTestData.ProfileDao(ProfileTestData.profile(json))
        val values = mutableMapOf("hesabno:currency" to "toman")
        if (light) values["hesabno:theme"] = "light"
        val stored = ProfileTestData.StoredDao(values)
        val useCase = GetProfilePageUseCase(ProfilePageRepositoryImpl(profiles, stored))
        val copies = mutableListOf<String>()
        var loads = 0
        val vm = ProfileViewModel(
            getProfilePage = { day ->
                loads++
                check(day == ProfileTestData.TODAY)
                // مخزن واقعی روی Dispatchers.IO؛ در آزمون یک‌جا اجرا می‌شود تا وضعیت بی‌درنگ آماده باشد.
                runBlocking { useCase(day) }
            },
            today = { ProfileTestData.TODAY },
            copyToClipboard = { text ->
                copies += text
                clipboardWorks
            },
        )
        return Fixture(vm, profiles, stored, copies) { loads }
    }
}
