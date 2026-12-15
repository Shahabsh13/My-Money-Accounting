package com.maymoney.app.profile

import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.model.ProfilePageSource
import com.maymoney.app.domain.model.ProfileSavePlan
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.usecase.profile.ProfilePageRules
import com.maymoney.app.domain.usecase.profile.ProfileSaveRules
import com.maymoney.app.profile.ProfileTestData.TODAY
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** قواعد «ذخیره و تأیید» (بند ۸-۱): رفتار WebView از `profile-behavior.json` و برنامهٔ ذخیرهٔ Native (وصل‌نشده در فاز A). */
class ProfileSaveRulesTest {
    private fun behavior(name: String) = ProfileTestData.behavior[name]!!.jsonObject
    private fun JsonObject.obj(key: String) = this[key]!!.jsonObject
    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content

    private fun scenarioProfile(name: String): UserProfile? =
        ProfileTestData.profile(ProfileTestData.storedJson(ProfileTestData.scenarios.getValue(name)))

    private fun initial(profile: UserProfile?) = ProfilePageRules.view(ProfilePageSource(profile, null, TODAY)).form

    private fun valid(plan: ProfileSavePlan) = plan as ProfileSavePlan.Valid

    @Test
    fun webViewNameRulesReproduceTheProbes() {
        // B3: نام دوکلمه‌ای با نام خانوادگی خالی ⇒ کلمهٔ دوم به نام خانوادگی می‌رود و ذخیرهٔ دوم fullName را خراب می‌کند.
        val first = behavior("twoWordFirstName").obj("firstSave")
        val second = behavior("twoWordFirstName").obj("secondSave")
        assertEquals(Triple(first.str("fullName"), first.str("firstName"), first.str("lastName")), ProfileSaveRules.webViewSaveNames("علی رضا", "", "علی رضا"))
        assertEquals(
            Triple(second.str("fullName"), second.str("firstName"), second.str("lastName")),
            ProfileSaveRules.webViewSaveNames(first.str("firstName"), first.str("lastName"), first.str("fullName")),
        )
        // B4: بدون trim.
        val spaces = behavior("spacesAndNoValidation").obj("stored")
        assertEquals(
            Triple(spaces.str("fullName"), spaces.str("firstName"), spaces.str("lastName")),
            ProfileSaveRules.webViewSaveNames("  علی  ", " حسینی ", "علی حسینی"),
        )
        // B1: پروفایل قدیمی؛ تایپ «رضا» بقیهٔ نام را دور می‌ریزد.
        val legacy = behavior("legacyTypeFirstName").obj("stored")
        assertEquals(Triple(legacy.str("fullName"), legacy.str("firstName"), legacy.str("lastName")), ProfileSaveRules.webViewSaveNames("رضا", "", "رضا"))
        // ذخیرهٔ بدون تایپ و نام فقط-فاصله ⇒ خطای نام.
        assertEquals(ProfileSaveRules.ERROR_FIRST_NAME, behavior("legacySaveWithoutTyping").str("toast"))
        assertEquals(ProfileSaveRules.ERROR_FIRST_NAME, behavior("onlySpacesFirstName").str("toast"))
        assertNull(ProfileSaveRules.webViewSaveNames("", "", "رضا محمدی نژاد"))
        assertNull(ProfileSaveRules.webViewSaveNames("   ", "حسینی", "علی حسینی"))
        assertEquals(ProfileSaveRules.SAVED_TOAST, behavior("saveUnchanged").str("toast"))
    }

    @Test
    fun saveUnchangedWritesNothing() {
        val stored = scenarioProfile("filled")
        val form = initial(stored)
        val plan = valid(ProfileSaveRules.plan(stored, form, form, TODAY))
        assertEquals(emptyList<String>(), plan.changedKeys)
        assertEquals(stored, plan.profile)
    }

    @Test
    fun fix3TwoWordFirstNameStaysStable() {
        val stored = scenarioProfile("filled")
        val start = initial(stored)
        val form = ProfilePageRules.withLastName(ProfilePageRules.withFirstName(start, "علی رضا"), "")
        val once = valid(ProfileSaveRules.plan(stored, start, form, TODAY))
        assertEquals(listOf("علی رضا", "علی رضا", ""), listOf(once.profile.fullName, once.profile.firstName, once.profile.lastName))
        val reopened = initial(once.profile)
        val twice = valid(ProfileSaveRules.plan(once.profile, reopened, reopened, TODAY))
        assertEquals(emptyList<String>(), twice.changedKeys)
        assertEquals("علی رضا", twice.profile.fullName)
    }

    @Test
    fun fix1LegacySaveWithoutTypingKeepsTheWholeName() {
        val stored = scenarioProfile("legacy")
        val form = initial(stored)
        val plan = valid(ProfileSaveRules.plan(stored, form, form, TODAY))
        assertEquals(listOf("fullName", "firstName", "lastName", "joinDate"), plan.changedKeys)
        assertEquals(listOf("رضا محمدی نژاد", "رضا", "محمدی نژاد"), listOf(plan.profile.fullName, plan.profile.firstName, plan.profile.lastName))
        assertEquals(TODAY, plan.profile.joinDate)
        // پیش‌فرض‌های Lj و آواتار پیش‌فرض نوشته نمی‌شوند (B6).
        assertNull(plan.profile.avatarEmoji)
        assertNull(plan.profile.avatarColor)
        assertNull(plan.profile.accountType)
        assertNull(plan.profile.userCode)
        assertEquals("09120002233", plan.profile.mobile)
    }

    @Test
    fun fix4NamesAreTrimmed() {
        val stored = scenarioProfile("filled")
        val start = initial(stored)
        val form = ProfilePageRules.withLastName(ProfilePageRules.withFirstName(start, "  علی  "), " حسینی ")
        val plan = valid(ProfileSaveRules.plan(stored, start, form, TODAY))
        assertEquals(emptyList<String>(), plan.changedKeys)
        assertEquals(listOf("علی حسینی", "علی", "حسینی"), listOf(plan.profile.fullName, plan.profile.firstName, plan.profile.lastName))
    }

    @Test
    fun firstNameRequired() {
        val stored = scenarioProfile("filled")
        val start = initial(stored)
        val plan = ProfileSaveRules.plan(stored, start, ProfilePageRules.withFirstName(start, "   "), TODAY) as ProfileSavePlan.Invalid
        assertEquals(listOf(ProfileField.FIRST_NAME), plan.errors.map { it.field })
        assertEquals("⚠️ لطفاً نام خود را وارد کنید", plan.errors.first().message)
    }

    @Test
    fun fix5MobileAndEmailValidation() {
        for (ok in listOf("", "  ", "09120001122", "۰۹۱۲۰۰۰۱۱۲۲", "۰۹۱۲ ۰۰۰-۱۱۲۲", "+989120001122", "١٢٣٤٥٦٧", "123456789012345")) {
            assertTrue(ok, ProfileSaveRules.isValidMobile(ok))
        }
        for (bad in listOf("abc-12", "123456", "1234567890123456", "++98912", "0912x001122")) {
            assertFalse(bad, ProfileSaveRules.isValidMobile(bad))
        }
        for (ok in listOf("", "ali.test@example.com", " a@b.co ", "very.long.address.for.testing@subdomain.example.com")) {
            assertTrue(ok, ProfileSaveRules.isValidEmail(ok))
        }
        for (bad in listOf("not-an-email", "a@b", "a b@c.d", "@b.co", "a@@b.co")) {
            assertFalse(bad, ProfileSaveRules.isValidEmail(bad))
        }
        val stored = scenarioProfile("filled")
        val start = initial(stored)
        val form = ProfilePageRules.withEmail(ProfilePageRules.withMobile(ProfilePageRules.withFirstName(start, ""), "abc-12"), "not-an-email")
        val errors = ProfileSaveRules.validate(form)
        assertEquals(listOf(ProfileField.FIRST_NAME, ProfileField.MOBILE, ProfileField.EMAIL), errors.map { it.field })
        assertEquals(listOf(ProfileSaveRules.ERROR_FIRST_NAME, "شماره موبایل معتبر نیست", "ایمیل معتبر نیست"), errors.map { it.message })
        assertEquals(setOf(ProfileField.FIRST_NAME, ProfileField.MOBILE, ProfileField.EMAIL), ProfileSaveRules.withErrors(form, errors).errors)
        // موبایل همان‌طور که تایپ شده ذخیره می‌شود (فقط trim)، تا زیرنویس «بیشتر» عوض نشود.
        val typed = ProfilePageRules.withMobile(start, " ۰۹۱۲ ۳۳۳ ۴۴۵۵ ")
        val plan = valid(ProfileSaveRules.plan(stored, start, typed, TODAY))
        assertEquals(listOf("mobile"), plan.changedKeys)
        assertEquals("۰۹۱۲ ۳۳۳ ۴۴۵۵", plan.profile.mobile)
    }

    @Test
    fun fix6UnknownKeysPreservedAndNoUiJunk() {
        val storedJson = behavior("saveUnchanged").obj("stored")
        val stored = UserProfileJsonMapper.fromJson(storedJson)
        val start = initial(stored)
        val form = ProfilePageRules.withColor(ProfilePageRules.withEmail(start, "new@example.com"), "teal")
        val plan = valid(ProfileSaveRules.plan(stored, start, form, TODAY))
        assertEquals(listOf("email", "avatarColor"), plan.changedKeys)
        assertEquals(stored.extraJson, plan.profile.extraJson)
        val written = UserProfileJsonMapper.toJson(plan.profile)
        assertEquals(storedJson.keys, written.keys)
        assertEquals("new@example.com", written["email"]!!.jsonPrimitive.content)
        assertEquals("teal", written["avatarColor"]!!.jsonPrimitive.content)
        assertEquals("215", written["subscriptionDaysLeft"]!!.jsonPrimitive.content)
        // ذخیره چیزی بیش از آنچه بود نمی‌افزاید (`__invalidFirstName` فقط چون از WebView مانده بود هست).
        val clean = UserProfileJsonMapper.toJson(valid(ProfileSaveRules.plan(scenarioProfile("filled"), initial(scenarioProfile("filled")), initial(scenarioProfile("filled")), TODAY)).profile)
        assertFalse("__invalidFirstName" in clean.keys)
    }

    @Test
    fun fix7NoProfileWritesOnlyEditedFieldsAndJoinDateOnce() {
        val start = initial(null)
        val form = ProfilePageRules.withFirstName(start, "شهاب")
        val plan = valid(ProfileSaveRules.plan(null, start, form, TODAY))
        assertEquals(listOf("fullName", "firstName", "lastName", "joinDate"), plan.changedKeys)
        assertEquals(ProfileSaveRules.EMPTY.copy(fullName = "شهاب", firstName = "شهاب", lastName = "", joinDate = TODAY), plan.profile)
        val again = valid(ProfileSaveRules.plan(plan.profile, initial(plan.profile), initial(plan.profile), "1405/10/01"))
        assertEquals(emptyList<String>(), again.changedKeys)
        assertEquals(TODAY, again.profile.joinDate)
    }

    @Test
    fun emojiChangeOnly() {
        val stored = scenarioProfile("stone")
        val start = initial(stored)
        val plan = valid(ProfileSaveRules.plan(stored, start, ProfilePageRules.withEmoji(start, "🦉"), TODAY))
        assertEquals(listOf("avatarEmoji"), plan.changedKeys)
        assertEquals("🦉", plan.profile.avatarEmoji)
        assertEquals("stone", plan.profile.avatarColor)
    }
}
