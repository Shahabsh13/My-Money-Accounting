package com.maymoney.app.onboarding

import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.model.OnboardingPreferences
import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اجرای اول نسخهٔ نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸) در برابر اسکریپت واقعی 217 WebView در jsdom
 * (`tools/js/native-onboarding-fixtures.cjs` ⇒ `onboarding/js-onboarding-fixtures.json`): کدام صفحه باز می‌شود و چه نوشته می‌شود،
 * تور معرفی، اعتبارسنجی و پروفایل ادغام‌شدهٔ گام «مشخصات شما»، و کلیدهای «ورود به برنامه». تنها تفاوت عمدی **B146**: Native هرگز
 * `hesabno:currency` نمی‌نویسد (WebView در پایان «rial» می‌نویسد).
 */
class OnboardingJsDifferentialTest {
    private val fixtures: JsonObject = Json.parseToJsonElement(
        javaClass.getResourceAsStream("/onboarding/js-onboarding-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    /** ذخیره‌گاه حافظه‌ای با همان معنای `stored_values` + `user_profile` (پروفایل از JSON خام `hesabno:user_profile`). */
    private class Store(before: Map<String, String>) : OnboardingRepository {
        val values = LinkedHashMap(before.filterKeys { it != PROFILE_KEY })
        var profile: UserProfile? = parseProfile(before[PROFILE_KEY])
        val written = mutableListOf<String>()
        val removed = mutableListOf<String>()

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
            values.forEach { (k, v) -> this.values[k] = v; written += k }
        }

        override suspend fun remove(key: String) {
            values.remove(key)
            removed += key
        }

        override suspend fun profile(): UserProfile? = profile

        override suspend fun saveProfile(profile: UserProfile) {
            this.profile = profile
        }
    }

    @Test
    fun gatingMatchesTheRealScript() = runTest {
        val cases = fixtures["gating"]!!.jsonArray
        assertTrue(cases.size >= 10)
        cases.forEach { c ->
            val o = c.jsonObject
            val name = o.str("name")
            val before = o.map("before")
            val store = Store(before)
            val launch = EditOnboardingUseCase(store).start()
            val expected = when (o.str("screen")) {
                "intro" -> OnboardingLaunch.INTRO
                "restore" -> OnboardingLaunch.WIZARD
                else -> OnboardingLaunch.NONE
            }
            assertEquals(name, expected, launch)
            assertEquals(name, o.map("after").filterKeys { it != PROFILE_KEY }, store.values.toMap())
        }
    }

    @Test
    fun introSlidesAndFinishMatchTheRealScript() = runTest {
        val next = fixtures["intro"]!!.jsonArray.first { it.jsonObject.str("name") == "next" }.jsonObject
        val slides = next["slides"]!!.jsonArray
        assertEquals(OnboardingRules.SLIDES.size, slides.size)
        slides.forEachIndexed { i, s ->
            val o = s.jsonObject
            assertEquals(o.str("kicker"), OnboardingRules.kicker(i))
            assertEquals(o.str("title"), OnboardingRules.SLIDES[i].title)
            assertEquals(o.str("body"), OnboardingRules.SLIDES[i].body)
            assertEquals(o.str("next"), OnboardingRules.NEXT)
            assertEquals(o.str("skip"), OnboardingRules.SKIP)
            assertEquals(o["dots"]!!.jsonPrimitive.int, OnboardingRules.SLIDES.size)
        }
        fixtures["intro"]!!.jsonArray.forEach { c ->
            val o = c.jsonObject
            val store = Store(emptyMap())
            val use = EditOnboardingUseCase(store)
            assertEquals(OnboardingLaunch.INTRO, use.start())
            use.finishIntro()
            assertEquals(o.str("name"), "restore", o.str("screen"))
            assertEquals(o.str("name"), o.map("after"), store.values.toMap())
            // پس از پایان تور، باز شدن دوباره مستقیم فرم را نشان می‌دهد (`showIntro` ⇒ `done()`).
            assertEquals(OnboardingLaunch.WIZARD, use.start())
        }
    }

    @Test
    fun profileStepMatchesTheRealScript() = runTest {
        val cases = fixtures["profile"]!!.jsonArray
        assertTrue(cases.size >= 13)
        cases.forEach { c ->
            val o = c.jsonObject
            val name = o.str("name")
            val input = o["input"]!!.jsonObject
            val store = Store(o.map("before"))
            val storedBefore = store.profile
            val check = EditOnboardingUseCase(store).saveProfile(input.str("first"), input.str("last"), input.str("mobile"), today = null)
            val errors = o["errors"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(name, errors, listOf(check.firstError, check.lastError, check.mobileError))
            val invalid = o["invalid"]!!.jsonArray.map { it.jsonPrimitive.boolean }
            assertEquals(name, invalid, listOf(check.firstError.isNotEmpty(), check.lastError.isNotEmpty(), check.mobileError.isNotEmpty()))
            assertEquals(name, o.str("screen") == "permissions", check.valid)
            val expected = o["profile"]?.let { if (it is JsonPrimitive && it.isString) it.content else null }
            if (expected == null) {
                assertEquals(name, storedBefore, store.profile)
            } else {
                assertEquals(name, parseProfile(expected), store.profile)
            }
        }
    }

    /** تاریخ عضویت همان روز اجرای اول وقتی پروفایل تاریخ ندارد (WebView آن را با بارگذاری دوبارهٔ React پس از پایان می‌نویسد). */
    @Test
    fun profileStepStampsTheMembershipDateOnlyWhenMissing() = runTest {
        val fresh = Store(emptyMap())
        EditOnboardingUseCase(fresh).saveProfile("علی", "رضایی", "", today = "1405/10/08")
        assertEquals("1405/10/08", fresh.profile?.joinDate)
        val existing = Store(mapOf(PROFILE_KEY to "{\"firstName\":\"قدیمی\",\"joinDate\":\"1401/01/01\"}"))
        EditOnboardingUseCase(existing).saveProfile("علی", "رضایی", "", today = "1405/10/08")
        assertEquals("1401/01/01", existing.profile?.joinDate)
        val invalid = Store(emptyMap())
        EditOnboardingUseCase(invalid).saveProfile("", "", "", today = "1405/10/08")
        assertNull(invalid.profile)
    }

    @Test
    fun preferencesStepMatchesTheRealScriptWithoutCurrency() = runTest {
        val cases = fixtures["preferences"]!!.jsonArray
        assertTrue(cases.size >= 5)
        cases.forEach { c ->
            val o = c.jsonObject
            val name = o.str("name")
            val before = o.map("before")
            val store = Store(before + (OnboardingRules.KEY_IN_PROGRESS to OnboardingRules.IN_PROGRESS))
            val use = EditOnboardingUseCase(store)
            val initial = use.preferences()
            val init = o["initial"]!!.jsonObject
            assertEquals(name, init["daily"]!!.jsonPrimitive.boolean, initial.dailyReminder)
            assertEquals(name, init.str("time"), initial.time)
            val selected = OnboardingRules.DAY_OPTIONS.map { it.first }.filter { it == initial.checkAlertDays }
            assertEquals(name, init["days"]!!.jsonArray.map { it.jsonPrimitive.content }, selected)
            assertEquals(name, init["dayLabels"]!!.jsonArray.map { it.jsonPrimitive.content }, OnboardingRules.DAY_OPTIONS.map { it.second })
            var prefs: OnboardingPreferences = initial
            o["actions"]!!.jsonArray.forEach { a ->
                val action = a.jsonArray
                prefs = when (action[0].jsonPrimitive.content) {
                    "daily" -> prefs.copy(dailyReminder = !prefs.dailyReminder)
                    "days" -> prefs.copy(checkAlertDays = action[1].jsonPrimitive.content)
                    // `change` روی ورودی ساعت فقط مقدار غیرخالی را نگه می‌دارد؛ ساعت پایانی `clean(timeInput.value) || dailyReminderTime`.
                    "time" -> prefs.copy(time = action[1].jsonPrimitive.content)
                    else -> error("unknown action $action")
                }
            }
            use.finish(prefs, initialTime = initial.time)
            val after = store.values.toMap()
            val written = o.map("written")
            val beforeAll = before + (OnboardingRules.KEY_IN_PROGRESS to OnboardingRules.IN_PROGRESS)
            val changed = after.filter { (k, v) -> beforeAll[k] != v }
            assertEquals(name, written.filterKeys { it != CURRENCY_KEY }, changed)
            // B146: WebView «rial» می‌نویسد؛ Native هرگز کلید ارز را نمی‌نویسد، نمی‌خواند و پاک نمی‌کند.
            assertEquals(name, "rial", written[CURRENCY_KEY])
            assertFalse(name, CURRENCY_KEY in store.written || CURRENCY_KEY in store.removed || CURRENCY_KEY in after)
            assertEquals(name, o["removed"]!!.jsonArray.map { it.jsonPrimitive.content }, store.removed)
            assertEquals(name, "none", o.str("screen"))
            assertEquals(name, OnboardingLaunch.NONE, use.start())
        }
    }

    private companion object {
        const val PROFILE_KEY = "hesabno:user_profile"
        const val CURRENCY_KEY = "hesabno:currency"

        fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content

        fun JsonObject.map(key: String): Map<String, String> =
            (this[key] as? JsonObject)?.mapValues { it.value.jsonPrimitive.content } ?: emptyMap()

        /** `JSON.parse(hesabno:user_profile)` به مدل؛ JSON خراب = بی پروفایل (`catch ⇒ null` در 217). */
        fun parseProfile(raw: String?): UserProfile? {
            raw ?: return null
            val o = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
            fun s(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val known = setOf("fullName", "firstName", "lastName", "mobile", "email", "avatarEmoji", "joinDate")
            require(o.keys.all { it in known }) { "fixture profile key outside the test mapping: ${o.keys}" }
            return UserProfile(
                fullName = s("fullName"), firstName = s("firstName"), lastName = s("lastName"), mobile = s("mobile"), email = s("email"),
                accountType = null, businessName = null, nationalId = null, businessPhone = null, jobTitle = null, avatarColor = null,
                avatarEmoji = s("avatarEmoji"), joinDate = s("joinDate"), userCode = null, plan = null, bio = null, syncStatus = null,
                lastBackupDate = null, extraJson = null,
            )
        }
    }
}
