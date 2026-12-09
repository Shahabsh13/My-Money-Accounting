package com.maymoney.app.ui.feature.more

import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UserProfileRepository
import com.maymoney.app.domain.usecase.more.GetMorePageUseCase
import com.maymoney.app.ui.components.Lucide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** صفحهٔ «بیشتر» (۵g): پروفایل، گروه‌ها، آیکون‌ها، نسخه و تم فقط خوانده می‌شوند و هیچ نوشتنی نیست. */
@OptIn(ExperimentalCoroutinesApi::class)
class MoreViewModelTest {
    private class Profiles(var profile: UserProfile?) : UserProfileRepository {
        var writes = 0
        override suspend fun get() = profile
        override suspend fun save(profile: UserProfile) { writes++ }
    }

    private class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun readsTheProfileBackupDateAndThemeWithoutWriting() {
        val base = UserProfileJsonMapper.fromJson(JsonObject(emptyMap()))
        val profiles = Profiles(base.copy(fullName = "شهاب شهرودبای", mobile = "09121234567", avatarColor = "violet", avatarEmoji = "😀"))
        val stored = Stored(mutableMapOf("hesabno:theme" to "light", "hesabno:last_backup_date" to "1405/09/10"))
        var version: String? = "1.2.3"
        val vm = MoreViewModel(GetMorePageUseCase(profiles, stored), stored) { version }
        var s = vm.state.value
        assertTrue(s.loaded)
        assertEquals("light", s.themeRaw)
        assertEquals("شهاب شهرودبای", s.name)
        assertEquals("همراه: 09121234567", s.subtitle)
        assertEquals("😀", s.avatarEmoji)
        assertEquals("violet", s.avatarColor)
        assertEquals(listOf("مدیریت مالی", "ابزارهای کاربردی", "تنظیمات", "دوره مالی و پشتیبان‌گیری"), s.sections.map { it.heading })
        val items = s.sections.flatMap { it.items }
        assertEquals(12, items.size)
        assertEquals(Lucide.FolderTree, items.first { it.id == "accounts" }.icon)
        assertNull(items.first { it.id == "projects" }.icon)
        assertEquals("آخرین پشتیبان: 1405/09/10", items.last().description)
        assertEquals("My Money · نسخه ", s.versionPrefix)
        assertEquals("۱.۲.۳", s.versionNumber)

        // refresh دوباره می‌خواند (مثلاً پس از بازگشت به صفحه).
        profiles.profile = null
        stored.values.remove("hesabno:theme")
        version = null
        vm.refresh()
        s = vm.state.value
        assertEquals("کاربر", s.name)
        assertEquals("سیستم جامع حسابداری شخصی و کسب‌وکار", s.subtitle)
        assertEquals("👤", s.avatarEmoji)
        assertNull(s.themeRaw)
        assertEquals("۱.۰.۲", s.versionNumber)
        assertEquals(0, profiles.writes)
        assertEquals(0, stored.writes)
    }
}
