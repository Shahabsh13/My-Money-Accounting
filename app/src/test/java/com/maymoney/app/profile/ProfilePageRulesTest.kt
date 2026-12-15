package com.maymoney.app.profile

import com.maymoney.app.data.repository.ProfilePageRepositoryImpl
import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.model.ProfilePageSource
import com.maymoney.app.domain.usecase.more.MorePageRules
import com.maymoney.app.domain.usecase.profile.GetProfilePageUseCase
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors
import com.maymoney.app.domain.usecase.profile.ProfilePageRules
import com.maymoney.app.profile.ProfileTestData.EMAIL
import com.maymoney.app.profile.ProfileTestData.FIRST
import com.maymoney.app.profile.ProfileTestData.LAST
import com.maymoney.app.profile.ProfileTestData.MOBILE
import com.maymoney.app.profile.ProfileTestData.TODAY
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** صفحهٔ «ویرایش پروفایل» (بند ۸-۱) در برابر مرجع WebView؛ رفتار WebView با `webView*` و اصلاح‌های Native جدا. */
class ProfilePageRulesTest {
    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content
    private fun fields(s: JsonObject) = s["fields"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private fun nativeView(name: String, theme: String? = null) =
        ProfilePageRules.view(ProfilePageSource(ProfileTestData.profile(ProfileTestData.storedJson(ProfileTestData.scenarios.getValue(name))), theme, TODAY))

    @Test
    fun webViewHelperReproducesEveryReferenceScenario() {
        assertEquals(setOf("none", "filled", "legacy", "long", "twoWordFirst", "stone", "nulls"), ProfileTestData.scenarios.keys)
        for ((name, s) in ProfileTestData.scenarios) {
            val json = ProfileTestData.storedJson(s)
            val w = ProfilePageRules.webViewView(ProfileTestData.profile(json), ProfileTestData.explicitNulls(json), TODAY)
            assertEquals(name, s.str("headerTitle"), w.headerTitle)
            assertEquals(name, s.str("cardName"), w.headerTitle)
            assertEquals(name, s.str("userCodeText"), w.userCodeText.trim())
            assertEquals(name, s.str("membershipDate"), w.membershipDate)
            assertEquals(name, s.str("avatarEmoji"), w.avatarEmoji)
            assertEquals(name, s.str("avatarGradient"), w.avatarColor.gradientClass)
            assertEquals(name, mapOf(FIRST to w.firstName, LAST to w.lastName, MOBILE to w.mobile, EMAIL to w.email), fields(s))
        }
    }

    @Test
    fun nativeMatchesReferenceWhereWebViewHasNoBug() {
        for (name in listOf("none", "filled", "long", "twoWordFirst", "stone")) {
            val s = ProfileTestData.scenarios.getValue(name)
            val v = nativeView(name)
            assertEquals(name, s.str("headerTitle"), v.headerTitle)
            assertEquals(name, s.str("userCodeText"), v.userCodeText)
            assertEquals(name, s.str("membershipDate"), v.membershipDate)
            assertEquals(name, s.str("avatarEmoji"), v.form.avatarEmoji)
            assertEquals(name, s.str("avatarGradient"), v.avatarColor.gradientClass)
            assertEquals(name, mapOf(FIRST to v.form.firstName, LAST to v.form.lastName, MOBILE to v.form.mobile, EMAIL to v.form.email), fields(s))
            assertFalse(name, v.prefilledFromFullName)
            assertFalse(name, v.isLight)
        }
        assertTrue(nativeView("none").membershipDateIsToday)
        assertFalse(nativeView("filled").membershipDateIsToday)
    }

    @Test
    fun fix1LegacyFullNameOnlyPrefillsBothFields() {
        val v = nativeView("legacy")
        assertEquals("رضا محمدی نژاد", v.headerTitle)
        assertEquals("رضا", v.form.firstName)
        assertEquals("محمدی نژاد", v.form.lastName)
        assertEquals("09120002233", v.form.mobile)
        assertTrue(v.prefilledFromFullName)
        // joinDate پیش‌فرض قدیمی ⇒ امروز، فقط در حافظه (B7/B8).
        assertEquals("۱۴۰۵/۰۹/۲۲", v.membershipDate)
        assertTrue(v.membershipDateIsToday)
        // فقط وقتی هر دو خالی‌اند (تصمیم ۲).
        val base = ProfileTestData.profile(ProfileTestData.storedJson(ProfileTestData.scenarios.getValue("legacy")))!!
        val onlyLast = ProfilePageRules.view(ProfilePageSource(base.copy(lastName = "کریمی"), null, TODAY))
        assertEquals("", onlyLast.form.firstName)
        assertEquals("کریمی", onlyLast.form.lastName)
        assertFalse(onlyLast.prefilledFromFullName)
        val oneWord = ProfilePageRules.view(ProfilePageSource(base.copy(fullName = "  رضا  "), null, TODAY))
        assertEquals("رضا", oneWord.form.firstName)
        assertEquals("", oneWord.form.lastName)
    }

    @Test
    fun fix2ExplicitNullsAreEmpty() {
        val v = nativeView("nulls")
        assertEquals("کاربر", v.headerTitle)
        assertEquals("کد کاربر: HN-84920", v.userCodeText)
        assertEquals("👤", v.form.avatarEmoji)
        assertEquals("emerald", v.avatarColor.id)
        assertEquals("emerald", v.form.avatarColorId)
        assertEquals("۱۴۰۴/۱۲/۲۹", v.membershipDate)
        assertEquals(listOf("", "", "", ""), listOf(v.form.firstName, v.form.lastName, v.form.mobile, v.form.email))
    }

    @Test
    fun fix10OneNineColourTableForProfileAndMore() {
        assertEquals(listOf("emerald", "sky", "violet", "amber", "rose", "indigo", "teal", "purple", "stone"), ProfileAvatarColors.IDS)
        assertEquals(listOf(9, 14, 9), ProfileAvatarColors.EMOJI_GROUPS.map { it.emojis.size })
        for ((name, s) in ProfileTestData.scenarios) {
            val profile = ProfileTestData.profile(ProfileTestData.storedJson(s))
            // مرجع «nulls» کلاس گرادیان ندارد (WebView با avatarColor=null کلاسی ثبت نکرد)؛ فقط وقتی مرجع دارد مقایسه می‌شود.
            val moreGradient = s["moreCard"]!!.jsonObject["gradient"]?.jsonPrimitive?.content
            // WebView: جدول ۶ رنگی کارت «بیشتر» (teal و stone ⇒ زمردی).
            if (moreGradient != null) {
                assertEquals(name, moreGradient, ProfileAvatarColors.of(MorePageRules.webViewMoreAvatarColor(profile?.avatarColor)).gradientClass)
            } else {
                assertEquals("nulls", name)
            }
            // Native: کارت «بیشتر» همان رنگ صفحهٔ پروفایل.
            assertEquals(name, nativeView(name).avatarColor.id, MorePageRules.profileCard(profile).avatarColor)
        }
        assertEquals("teal", nativeView("long").avatarColor.id)
        assertEquals("stone", nativeView("stone").avatarColor.id)
    }

    @Test
    fun membershipDateRules() {
        val base = ProfileTestData.profile(ProfileTestData.storedJson(ProfileTestData.scenarios.getValue("filled")))!!
        for (placeholder in listOf("1402/01/15", "۱۴۰۲/۰۱/۱۵", "", "  ", null)) {
            assertEquals(TODAY to true, ProfilePageRules.membershipDate(base.copy(joinDate = placeholder), TODAY))
        }
        assertEquals("1404/03/15" to false, ProfilePageRules.membershipDate(base, TODAY))
        assertEquals(TODAY to true, ProfilePageRules.membershipDate(null, TODAY))
        assertEquals("۱۴۰۵/۰۹/۲۲", ProfilePageRules.toPersianDigits(TODAY))
    }

    @Test
    fun inMemoryEditingKeepsHeaderLive() {
        val form = nativeView("filled").form
        val cleared = ProfilePageRules.withFirstName(form, "")
        // سربرگ در حالت خطا فقط نام خانوادگی است (مثل WebView).
        assertEquals("حسینی", ProfilePageRules.title(cleared))
        val bothEmpty = ProfilePageRules.withLastName(cleared, "")
        assertEquals("کاربر", ProfilePageRules.title(bothEmpty))
        val errored = form.copy(errors = setOf(ProfileField.FIRST_NAME, ProfileField.MOBILE, ProfileField.EMAIL))
        assertEquals(setOf(ProfileField.MOBILE, ProfileField.EMAIL), ProfilePageRules.withFirstName(errored, "رضا").errors)
        assertEquals(errored.errors, ProfilePageRules.withLastName(errored, "x").errors)
        assertEquals(setOf(ProfileField.FIRST_NAME, ProfileField.EMAIL), ProfilePageRules.withMobile(errored, "0912").errors)
        assertEquals(setOf(ProfileField.FIRST_NAME, ProfileField.MOBILE), ProfilePageRules.withEmail(errored, "a@b.co").errors)
        assertEquals("رضا حسینی", ProfilePageRules.title(ProfilePageRules.withFirstName(form, "رضا")))
        assertEquals("teal", ProfilePageRules.color(ProfilePageRules.withColor(form, "teal")).id)
        assertEquals("emerald", ProfilePageRules.withColor(form, "Teal").avatarColorId)
        assertEquals("🦉", ProfilePageRules.withEmoji(form, "🦉").avatarEmoji)
    }

    @Test
    fun themeLightOnlyForExactValue() {
        assertTrue(nativeView("filled", "light").isLight)
        assertFalse(nativeView("filled", "dark").isLight)
        assertFalse(nativeView("filled", "Light").isLight)
    }

    @Test
    fun useCaseReadsOnlyProfileAndThemeAndNeverWrites() = runBlocking {
        val legacy = ProfileTestData.profile(ProfileTestData.storedJson(ProfileTestData.scenarios.getValue("legacy")))
        val profiles = ProfileTestData.ProfileDao(legacy)
        val stored = ProfileTestData.StoredDao(mapOf("hesabno:theme" to "light", "hesabno:currency" to "toman"))
        val view = GetProfilePageUseCase(ProfilePageRepositoryImpl(profiles, stored))(TODAY)
        assertEquals("رضا محمدی نژاد", view.headerTitle)
        assertTrue(view.isLight)
        assertEquals(1, profiles.reads)
        assertEquals(listOf("hesabno:theme"), stored.requested)
        assertEquals(0, profiles.writes)
        assertEquals(0, stored.writes)
        assertFalse("hesabno:currency" in stored.requested)
    }

    @Test
    fun useCaseWithNoProfile() = runBlocking {
        val profiles = ProfileTestData.ProfileDao(null)
        val stored = ProfileTestData.StoredDao(emptyMap())
        val view = GetProfilePageUseCase(ProfilePageRepositoryImpl(profiles, stored))(TODAY)
        assertEquals("کاربر", view.headerTitle)
        assertEquals("۱۴۰۵/۰۹/۲۲", view.membershipDate)
        assertEquals(0, profiles.writes + stored.writes)
    }
}
