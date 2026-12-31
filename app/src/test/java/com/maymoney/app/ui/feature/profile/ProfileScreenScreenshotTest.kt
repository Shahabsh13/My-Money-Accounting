package com.maymoney.app.ui.feature.profile

import androidx.compose.ui.graphics.toArgb
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeScreen
import com.maymoney.app.ui.feature.home.HomeUiState
import com.maymoney.app.ui.feature.more.MorePalette
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر «ویرایش پروفایل» (بند ۸-۲) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ ساختگی مرجع در ۱۳ نما و دو تم، هم‌نام مرجع‌های
 * موبایل WebView در `docs/references/item8` (`profile-{empty,filled,avatar,avatar-bottom,error,error-focused,focus,copied,legacy,long,
 * stone,nulls,home}-{dark,light}.png`)؛ تصویرها و جای گره‌ها (`*.bounds.txt`) در `app/build/home-screenshots` (artifact
 * `native-screenshots`). پیام کوتاه با ساعت دستی ۷۸۰ms پس از نمایش گرفته می‌شود (نوار ۰٫۷۴، مثل مرجع).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ProfileScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val density get() = compose.activity.resources.displayMetrics.density

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, density, name)
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long, tolerance: Int = 2) {
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(
            Integer.toHexString(pixel) + " != " + java.lang.Long.toHexString(expected),
            listOf(16, 8, 0).all { s -> abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= tolerance },
        )
    }

    private fun show(f: ProfileUiTestData.Fixture, scroll: ScrollState = ScrollState(0), events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by f.vm.state.collectAsState()
            ProfileScreen(
                state = state,
                onBack = { events += "back" },
                scroll = scroll,
                onTogglePicker = { events += "picker"; f.vm.togglePicker() },
                onEmoji = { events += "emoji:$it"; f.vm.selectEmoji(it) },
                onColor = { events += "color:$it"; f.vm.selectColor(it) },
                onFirstName = f.vm::setFirstName,
                onLastName = f.vm::setLastName,
                onMobile = f.vm::setMobile,
                onEmail = f.vm::setEmail,
                onCopy = { events += "copy"; f.vm.copyCode() },
                onSave = { if (f.vm.save()) events += "unwired:SAVE" else events += "invalid" },
                onDismissToast = f.vm::dismissToast,
            )
        }
        compose.waitForIdle()
    }

    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun fixture(scenario: String, dark: Boolean, clipboardWorks: Boolean = true) =
        ProfileUiTestData.viewModel(scenario, light = !dark, clipboardWorks = clipboardWorks)

    private fun assertNoWrites(f: ProfileUiTestData.Fixture) {
        assertEquals(0, f.profiles.writes)
        assertEquals(0, f.stored.writes)
        assertFalse("hesabno:currency" in f.stored.requested)
    }

    private fun top(node: androidx.compose.ui.test.SemanticsNodeInteraction): Float = node.getUnclippedBoundsInRoot().top.value

    /**
     * UI-M5: «ذخیره و تأیید» با سطح [com.maymoney.app.ui.components.appButtonSurface] — گرادیان عمودی از ۱۰٪ روشن‌تر [color] در بالا تا خود
     * [color] در پایین؛ پیکسل وسط-افقی سطر ۸۴۱ با همان کسر ارتفاع دکمه سنجیده می‌شود (همان رواداری ۲).
     */
    private fun assertSavePixel(bitmap: Bitmap, color: Long) {
        val b = compose.onNodeWithContentDescription("ذخیره و تأیید").getUnclippedBoundsInRoot()
        val f = ((841f - b.top.value) / (b.bottom.value - b.top.value)).coerceIn(0f, 1f)
        val c = androidx.compose.ui.graphics.Color(color)
        val top = androidx.compose.ui.graphics.lerp(c, androidx.compose.ui.graphics.Color.White, 0.10f)
        // رنگ بالا با `lerp` کامپوز (فضای Oklab) مثل خود دکمه؛ ولی `Brush.verticalGradient` (LinearGradient) میان دو رنگ کانال‌به‌کانال در sRGB درون‌یابی می‌کند.
        val t = top.toArgb()
        val e = c.toArgb()
        val expected = listOf(16, 8, 0).fold(0xFF000000L) { acc, s ->
            val a = (t shr s) and 0xFF
            val z = (e shr s) and 0xFF
            acc or (Math.round(a + (z - a) * f).toLong() shl s)
        }
        assertPixel(bitmap, 60f, 841f, expected)
    }

    private fun filled(dark: Boolean, name: String = "filled") {
        val events = mutableListOf<String>()
        val f = fixture("filled", dark)
        show(f, events = events)
        compose.onNodeWithText("مشخصات فردی و هویتی").assertExists()
        compose.onNodeWithText("نام:").assertExists()
        compose.onNodeWithText("ذخیره و تأیید", useUnmergedTree = true).assertExists()
        // جای سطرهای اصلی در برابر DOM مرجع (`profile-filled-*.txt`): کارت دوم ۱۸۴٫۷، برچسب «نام:» ۲۲۸٫۸، دکمهٔ ذخیره ۸۲۲٫۵.
        assertEquals(228.8f, top(compose.onNodeWithText("نام:")), 2f)
        assertEquals(822.5f, top(compose.onNodeWithContentDescription("ذخیره و تأیید")), 2f)
        val bitmap = capture("profile-$name-${suffix(dark)}")
        if (dark) {
            assertPixel(bitmap, 200f, 30f, 0xFF181B20) // سربرگ
            assertPixel(bitmap, 200f, 120f, 0xFF20242B) // کارت هویت
            assertPixel(bitmap, 100f, 300f, 0xFF20242B) // کارت مشخصات
            assertSavePixel(bitmap, 0xFF00BC7D) // ذخیره (UI-M5: گرادیان دکمهٔ ثبت UI-M1)
        } else {
            assertPixel(bitmap, 200f, 30f, 0xFFEEF3F6)
            // UI-M5: کارت‌ها در روشن سطح سفید با سایهٔ نرم (به‌جای #E6EDF1 با حاشیه).
            assertPixel(bitmap, 200f, 120f, 0xFFFFFFFF)
            assertPixel(bitmap, 100f, 300f, 0xFFFFFFFF)
            assertSavePixel(bitmap, 0xFF2B8A73)
        }
        compose.onNodeWithContentDescription("ذخیره و تأیید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:SAVE", "back"), events)
        assertTrue(f.vm.state.value.toast == null)
        assertNoWrites(f)
    }

    @Test fun filledDark() = filled(true)

    @Test fun filledLight() = filled(false)

    /** «home»: همان پروفایل که از آواتار سربرگ خانه باز شده؛ مبدأ را میزبان پیش‌نمایش نگه می‌دارد. */
    @Test fun homeDark() = filled(true, "home")

    @Test fun homeLight() = filled(false, "home")

    private fun scenario(name: String, scenario: String, dark: Boolean, vararg texts: String) {
        val f = fixture(scenario, dark)
        show(f)
        // عنوان سربرگ و نام کارت یک متن‌اند؛ هر متن دست‌کم یک‌بار.
        texts.forEach { assertTrue(it, compose.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()) }
        capture("profile-$name-${suffix(dark)}")
        assertNoWrites(f)
    }

    @Test fun emptyDark() = scenario("empty", "none", true, "کاربر", "مثلاً علی", "name@example.com", "۱۴۰۵/۰۹/۲۲")

    @Test fun emptyLight() = scenario("empty", "none", false, "کاربر", "مثلاً علی", "name@example.com", "۱۴۰۵/۰۹/۲۲")

    // B1: Native فیلدهای نام را از fullName قدیمی پر می‌کند (WebView خالی).
    @Test fun legacyDark() = scenario("legacy", "legacy", true, "رضا", "محمدی نژاد", "09120002233")

    @Test fun legacyLight() = scenario("legacy", "legacy", false, "رضا", "محمدی نژاد", "09120002233")

    @Test fun longDark() = scenario("long", "long", true, "very.long.address.for.testing@subdomain.example.com")

    @Test fun longLight() = scenario("long", "long", false, "very.long.address.for.testing@subdomain.example.com")

    @Test fun stoneDark() = scenario("stone", "stone", true, "علی حسینی")

    @Test fun stoneLight() = scenario("stone", "stone", false, "علی حسینی")

    // B2: «کاربر» و «HN-84920» (WebView «null null» و «کد کاربر: »).
    @Test fun nullsDark() = scenario("nulls", "nulls", true, "کاربر", "کد کاربر: HN-84920")

    @Test fun nullsLight() = scenario("nulls", "nulls", false, "کاربر", "کد کاربر: HN-84920")

    private fun avatar(dark: Boolean, bottom: Boolean) {
        val events = mutableListOf<String>()
        val scroll = ScrollState(0)
        val f = fixture("filled", dark)
        show(f, scroll, events)
        compose.onNodeWithContentDescription("تغییر آیکون و رنگ آواتار").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("انتخاب آواتار و نماد کاربری:").assertExists()
        compose.onNodeWithText("کسب‌وکار، مالی و موفقیت:").assertExists()
        compose.onNodeWithText("رنگ پس‌زمینه آیکون:").assertExists()
        // جای سطرها در مرجع `profile-avatar-*.txt`: گروه دوم ۳۲۸٫۹ (متن)، رنگ‌ها ۵۶۵، کارت مشخصات ۶۲۰٫۴ (عنوان ۶۳۶٫۴).
        assertEquals(565f, top(compose.onNodeWithContentDescription("سبز زمردی")), 2f)
        assertEquals(636.4f, top(compose.onNodeWithText("مشخصات فردی و هویتی")), 2.5f)
        if (bottom) {
            compose.runOnUiThread { runBlocking { scroll.scrollTo(scroll.maxValue) } }
            compose.waitForIdle()
            // سند WebView ۹۷۸٫۳ بلند است ⇒ ۱۰۵ اسکرول.
            assertEquals(105f, scroll.maxValue / density, 2.5f)
        }
        capture("profile-${if (bottom) "avatar-bottom" else "avatar"}-${suffix(dark)}")
        // انتخاب شکلک و رنگ فقط در حافظه؛ سربرگ زنده.
        compose.onNodeWithContentDescription("🦉").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("فیروزه‌ای تیره").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("🦉", f.vm.state.value.avatarEmoji)
        assertEquals("teal", f.vm.state.value.avatarColorId)
        compose.onNodeWithContentDescription("ویرایش آواتار").performSemanticsAction(SemanticsActions.OnClick)
        assertFalse(f.vm.state.value.pickerOpen)
        assertEquals(listOf("picker", "emoji:🦉", "color:teal", "picker"), events)
        assertNoWrites(f)
    }

    @Test fun avatarDark() = avatar(true, false)

    @Test fun avatarLight() = avatar(false, false)

    @Test fun avatarBottomDark() = avatar(true, true)

    @Test fun avatarBottomLight() = avatar(false, true)

    private fun error(dark: Boolean, focused: Boolean) {
        val events = mutableListOf<String>()
        val f = fixture("filled", dark)
        show(f, events = events)
        val first = compose.onNodeWithContentDescription("نام")
        first.performSemanticsAction(SemanticsActions.RequestFocus)
        first.performTextClearance()
        compose.waitForIdle()
        assertEquals("حسینی", f.vm.state.value.title)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("ذخیره و تأیید").performSemanticsAction(SemanticsActions.OnClick)
        // error-focused: در WebView فیلد پس از کلیک برنامه‌ای فوکوس می‌ماند؛ در Native لمس ذخیره فوکوس را برمی‌دارد، پس دوباره فوکوس.
        if (focused) compose.onNodeWithContentDescription("نام").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.mainClock.advanceTimeBy(780)
        assertEquals(setOf(ProfileField.FIRST_NAME), f.vm.state.value.errors)
        compose.onNodeWithText("⚠️ لطفاً نام خود را وارد کنید").assertExists()
        // جای پیام (مرجع: ۷۳۵٫۲، ۴۹٫۸ بلند).
        val toastTop = top(compose.onNodeWithText("⚠️ لطفاً نام خود را وارد کنید"))
        assertEquals(748.2f, toastTop, 3f)
        capture("profile-${if (focused) "error-focused" else "error"}-${suffix(dark)}")
        compose.mainClock.autoAdvance = true
        assertEquals(listOf("invalid"), events)
        assertNoWrites(f)
    }

    @Test fun errorDark() = error(true, false)

    @Test fun errorLight() = error(false, false)

    @Test fun errorFocusedDark() = error(true, true)

    // B11: Native حلقهٔ صورتی را با فوکوس هم نشان می‌دهد (WebView فقط حلقهٔ زمردی فوکوس).
    @Test fun errorFocusedLight() = error(false, true)

    private fun focus(dark: Boolean) {
        val f = fixture("filled", dark)
        show(f)
        compose.onNodeWithContentDescription("آدرس ایمیل").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitForIdle()
        capture("profile-focus-${suffix(dark)}")
        assertNoWrites(f)
    }

    @Test fun focusDark() = focus(true)

    @Test fun focusLight() = focus(false)

    private fun copied(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = fixture("filled", dark)
        show(f, events = events)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("کپی شناسه کاربری").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(780)
        assertTrue(f.vm.state.value.copied)
        compose.onNodeWithText("کد کاربری در کلیپ‌بورد کپی شد").assertExists()
        capture("profile-copied-${suffix(dark)}")
        compose.mainClock.autoAdvance = true
        assertEquals(listOf("copy"), events)
        assertEquals(listOf("HN-84920"), f.copies)
        assertNoWrites(f)
    }

    @Test fun copiedDark() = copied(true)

    @Test fun copiedLight() = copied(false)

    @Test
    fun copyFailureNeverClaimsSuccess() {
        val f = fixture("filled", true, clipboardWorks = false)
        show(f)
        compose.onNodeWithContentDescription("کپی شناسه کاربری").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("کد: HN-84920").assertExists()
        assertFalse(f.vm.state.value.copied)
    }

    @Test
    fun mobileAndEmailErrorsRingBothFields() {
        val f = fixture("filled", false)
        f.vm.setMobile("abc-12")
        f.vm.setEmail("not-an-email")
        show(f)
        compose.onNodeWithContentDescription("ذخیره و تأیید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("شماره موبایل معتبر نیست").assertExists()
        assertEquals(setOf(ProfileField.MOBILE, ProfileField.EMAIL), f.vm.state.value.errors)
        assertNoWrites(f)
    }

    @Test
    fun homeHeaderAvatarReadsTheProfileAndOpensIt() {
        // تصمیم ۸ بند ۸: آواتار سربرگ خانه شکلک و رنگ پروفایل را نشان می‌دهد و صفحهٔ پروفایل را باز می‌کند.
        val events = mutableListOf<HomeAction>()
        compose.setContent {
            HomeScreen(state = HomeUiState(avatarEmoji = "💼", avatarColor = "violet"), onToggleHidden = {}, onAction = { events += it })
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("مشاهده و ویرایش پروفایل کاربری").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(HomeAction.Profile), events)
    }

    @Test
    fun oneNineColourGradientTableWithAWhiteLightStone() {
        val gradients = ProfileAvatarColors.IDS.map { MorePalette.avatarGradient(it) }
        assertEquals(9, gradients.toSet().size)
        assertEquals(MorePalette.avatarGradient("emerald"), MorePalette.avatarGradient("constructor"))
        assertEquals(listOf(ProfilePalette.White, ProfilePalette.White), MorePalette.avatarGradient("stone", light = true))
        assertEquals(MorePalette.avatarGradient("violet"), MorePalette.avatarGradient("violet", light = true))
    }
}
