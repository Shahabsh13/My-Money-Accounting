package com.maymoney.app.profile

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.local.entity.UserProfileEntity
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.ProfilePageRepositoryImpl
import com.maymoney.app.data.repository.ProfileWriteRepositoryImpl
import com.maymoney.app.domain.usecase.profile.EditProfileUseCase
import com.maymoney.app.domain.usecase.profile.GetProfilePageUseCase
import com.maymoney.app.domain.usecase.profile.ProfileSaveRules
import com.maymoney.app.ui.feature.profile.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی «ذخیره و تأیید» پروفایل و تاریخ عضویت یک‌باره (فاز C، C-8c) در برابر **کد واقعی 067** (`Lj`/`m9`/`p9`/`Gq`؛
 * `settings/js-profile-permissions-fixtures.json`، امروز ثابت 1405/10/07). همان گام‌ها روی ViewModel، [EditProfileUseCase] و
 * [ProfileWriteRepositoryImpl] واقعی روی `user_profile` درون‌حافظه اجرا می‌شوند: هر فیلدی که Native می‌نویسد همان مقدار WebView است،
 * پیام کوتاه و بستن صفحه یکی است، و تفاوت‌های پذیرفته‌شدهٔ بند ۸ صریح سنجیده می‌شوند: B6 (فقط کلیدهای تغییرکرده، بی پیش‌فرض‌های
 * `Lj`/`__invalidFirstName`؛ فرم بی‌تغییر هیچ نمی‌نویسد) و B7/B8 + تصمیم ۷ (باز شدن هرگز نمی‌نویسد؛ `joinDate` خالی/قدیمی یک بار با
 * همان تاریخ نمایش‌داده‌شده در اولین ذخیره).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/settings/js-profile-permissions-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val today: String get() = fixture["today"]!!.jsonPrimitive.content

    private class Dao(var row: UserProfileEntity?) : UserProfileDao {
        var writes = 0
        override suspend fun upsert(profile: UserProfileEntity) { writes++; row = profile }
        override suspend fun get(): UserProfileEntity? = row
        override suspend fun deleteAll() = error("deleteAll must not be used")
        override suspend fun count(): Int = if (row == null) 0 else 1
    }

    private class Stored : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) = error("no stored_values writes")
        override suspend fun upsertAll(values: List<StoredValueEntity>) = error("no stored_values writes")
        override suspend fun get(storageKey: String): StoredValueEntity? {
            check(storageKey != "hesabno:currency") { "Native must never read hesabno:currency" }
            return null
        }
        override suspend fun getAll(): List<StoredValueEntity> = error("unused")
        override suspend fun count(): Int = 0
        override suspend fun deleteAll() = error("unused")
        override suspend fun delete(storageKey: String) = error("unused")
    }

    private class Run(val vm: ProfileViewModel, val dao: Dao)

    private fun run(stored: JsonObject?): Run {
        val dao = Dao(stored?.let { UserProfileJsonMapper.fromJson(it).toEntity() })
        val page = GetProfilePageUseCase(ProfilePageRepositoryImpl(dao, Stored()))
        val vm = ProfileViewModel(
            getProfilePage = { day -> runBlocking { page(day) } },
            today = { today },
            copyToClipboard = { true },
            edit = EditProfileUseCase(ProfileWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)),
        )
        return Run(vm, dao)
    }

    private fun step(r: Run, name: String, arg: String?) {
        when (name) {
            "firstName" -> r.vm.setFirstName(arg!!)
            "lastName" -> r.vm.setLastName(arg!!)
            "mobile" -> r.vm.setMobile(arg!!)
            "email" -> r.vm.setEmail(arg!!)
            "picker" -> r.vm.togglePicker()
            "emoji" -> r.vm.selectEmoji(arg!!)
            "color" -> r.vm.selectColor(arg!!)
            "save" -> r.vm.save()
            else -> error("unknown step $name")
        }
    }

    private val compared = listOf("fullName", "firstName", "lastName", "mobile", "email", "avatarColor", "avatarEmoji", "joinDate", "userCode")

    private fun field(e: UserProfileEntity, key: String): String? = when (key) {
        "fullName" -> e.fullName
        "firstName" -> e.firstName
        "lastName" -> e.lastName
        "mobile" -> e.mobile
        "email" -> e.email
        "avatarColor" -> e.avatarColor
        "avatarEmoji" -> e.avatarEmoji
        "joinDate" -> e.joinDate
        "userCode" -> e.userCode
        else -> error(key)
    }

    private fun scenarios() = fixture["profile"]!!.jsonArray.map { it.jsonObject }

    private fun scenario(name: String) = scenarios().first { it["name"]!!.jsonPrimitive.content == name }

    @Test
    fun everySavedFieldEqualsTheWebViewValue() {
        for (s in scenarios()) {
            val name = s["name"]!!.jsonPrimitive.content
            val stored = s["stored"]!!.takeUnless { it is JsonNull }?.jsonObject
            val r = run(stored)
            assertEquals(name, 0, r.dao.writes) // B7: باز شدن هرگز نمی‌نویسد
            assertEquals(name, s["membershipOnOpen"]!!.jsonPrimitive.content, ProfileSaveRules.latinDigits(r.vm.state.value.membershipDate))
            for (o in s["steps"]!!.jsonArray.map { it.jsonObject }) {
                val st = o["step"]!!.jsonArray.map { it.jsonPrimitive.content }
                val after = o["after"]!!.jsonObject
                val writesBefore = r.dao.writes
                step(r, st[0], st.getOrNull(1))
                val label = "$name ${st.joinToString(":")}"
                val webToasts = after["toasts"]!!.jsonArray.map { it.jsonPrimitive.content }
                val back = after["back"]!!.jsonPrimitive.int
                val saved = r.vm.state.value.saved
                if (st[0] != "save") continue
                if (webToasts.firstOrNull() == ProfileSaveRules.SAVED_TOAST) {
                    assertEquals(label, 1, back)
                    assertNotNull(label, saved)
                    assertEquals(label, ProfileSaveRules.SAVED_TOAST, saved!!.toast)
                    val web = after["stored"]!!.jsonObject
                    val row = r.dao.row
                    if (r.dao.writes > writesBefore) {
                        // هر فیلدی که Native نوشته همان مقدار WebView است.
                        for (k in compared) field(row!!, k)?.let { assertEquals("$label $k", web[k]!!.jsonPrimitive.content, it) }
                        assertNull(label, row!!.accountType?.takeIf { stored?.containsKey("accountType") != true })
                        assertTrue(label, row.extraJson?.contains("__invalidFirstName") != true)
                    }
                    r.vm.consumeSaved()
                } else {
                    assertEquals(label, 0, back)
                    assertNull(label, saved)
                    assertEquals(label, writesBefore, r.dao.writes)
                    assertEquals(label, webToasts.last(), r.vm.state.value.toast?.text)
                }
            }
        }
    }

    @Test
    fun firstSaveWritesOnlyTypedNamesAndTheMembershipDateOnce() {
        val r = run(null)
        r.vm.setFirstName("سارا")
        r.vm.setLastName("رضایی")
        r.vm.save()
        val row = r.dao.row!!
        assertEquals(listOf("سارا رضایی", "سارا", "رضایی", today), listOf(row.fullName, row.firstName, row.lastName, row.joinDate))
        // B6: پیش‌فرض‌های `Lj` (کد کاربر، نوع حساب، طرح، …) نوشته نمی‌شوند؛ WebView همه را می‌نویسد.
        assertEquals(listOf(null, null, null, null, null, null), listOf(row.userCode, row.accountType, row.plan, row.bio, row.mobile, row.avatarColor))
        val web = scenario("first-save-no-profile")["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject["stored"]!!.jsonObject
        assertEquals("HN-84920", web["userCode"]!!.jsonPrimitive.content)
        assertTrue(web.containsKey("__invalidFirstName"))
        // ذخیرهٔ دوم بی تغییر: تاریخ عضویت دیگر عوض نمی‌شود و هیچ نوشتنی نیست.
        val again = run(null).also { it.dao.row = row }
        again.vm.open()
        again.vm.save()
        assertEquals(1, r.dao.writes)
        assertEquals(0, again.dao.writes)
        assertNotNull(again.vm.state.value.saved)
    }

    @Test
    fun legacyOrMissingJoinDateIsWrittenOnlyAtSaveWithTheShownDate() {
        val legacy = scenario("legacy-join-date")
        assertEquals(today, legacy["loadWrite"]!!.jsonObject["joinDate"]!!.jsonPrimitive.content) // B7 در WebView
        val r = run(legacy["stored"]!!.jsonObject)
        assertEquals(0, r.dao.writes)
        assertEquals("1402/01/15", r.dao.row!!.joinDate)
        r.vm.save()
        assertEquals(today, r.dao.row!!.joinDate)
        assertEquals(1, r.dao.writes)
        val missing = run(scenario("missing-join-date")["stored"]!!.jsonObject)
        missing.vm.save()
        assertEquals(today, missing.dao.row!!.joinDate)
        assertEquals("علی حسینی", missing.dao.row!!.fullName)
    }

    @Test
    fun unchangedSaveWritesNothingButStillConfirmsAndCloses() {
        val s = scenario("unchanged-save")
        val web = s["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject
        assertEquals(true, web["wrote"]!!.jsonPrimitive.content.toBoolean())
        val r = run(s["stored"]!!.jsonObject)
        r.vm.save()
        assertEquals(0, r.dao.writes)
        assertEquals(ProfileSaveRules.SAVED_TOAST, r.vm.state.value.saved!!.toast)
    }

    @Test
    fun explicitNullKeysLeaveExtraJsonWhenTheyAreSaved() {
        val json = LegacyJson.parseToJsonElement("""{"fullName":"علی حسینی","firstName":"علی","lastName":"حسینی","mobile":null,"joinDate":"1404/03/15","x":1}""").jsonObject
        val r = run(json)
        r.vm.setMobile("09121234567")
        r.vm.save()
        val row = r.dao.row!!
        assertEquals("09121234567", row.mobile)
        assertEquals("""{"x":1}""", row.extraJson)
    }
}
