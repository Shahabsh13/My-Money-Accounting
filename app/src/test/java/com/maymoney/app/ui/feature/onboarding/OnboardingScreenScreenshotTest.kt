package com.maymoney.app.ui.feature.onboarding

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر اجرای اول (217 WebView) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با ViewModel واقعی و همان لمس‌های مرجع
 * `tools/reference-capture/screens/onboarding.cjs` (مرجع‌ها در `docs/references/onboarding/`): ۴ اسلاید تور، بازیابی، مشخصات
 * (خالی/خطای نام‌ها/خطای موبایل)، دسترسی‌ها و یادآورها، هر کدام تیره و روشن ⇒ `onboarding-*-{dark,light}.png` و `.bounds.txt` در
 * `app/build/home-screenshots` (artifact `native-screenshots`). تفاوت عمدی: گام یادآورها بی بخش واحد پول (B146).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class OnboardingScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long, tolerance: Int = 3) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= tolerance })
    }

    private fun show(theme: String): OnboardingTestStore {
        val f = OnboardingTestStore(theme = if (theme == "light") "light" else "dark")
        f.vm.launch()
        compose.setContent {
            val state by f.vm.state.collectAsState()
            OnboardingScreen(
                state = state,
                onNextSlide = f.vm::nextSlide,
                onSkipIntro = f.vm::skipIntro,
                actions = OnboardingWizardActions(
                    onRestore = f.vm::restore,
                    onGoProfile = f.vm::goProfile,
                    onBackToRestore = f.vm::backToRestore,
                    onFirst = f.vm::setFirst,
                    onLast = f.vm::setLast,
                    onMobile = f.vm::setMobile,
                    onSubmitProfile = f.vm::submitProfile,
                    onTogglePermission = f.vm::togglePermission,
                    onBackToProfile = f.vm::backToProfile,
                    onNextFromPermissions = f.vm::nextFromPermissions,
                    onToggleDaily = f.vm::toggleDaily,
                    onSelectDays = f.vm::selectDays,
                    onFinish = f.vm::finish,
                    onBackToPermissions = f.vm::backToPermissions,
                ),
            )
        }
        compose.waitForIdle()
        return f
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun toRestore(f: OnboardingTestStore) {
        repeat(4) { f.vm.nextSlide() }
        compose.waitForIdle()
    }

    private fun introSlides(theme: String) {
        val f = show(theme)
        for (i in 1..4) {
            compose.onNodeWithText(f.vm.state.value.texts.slides[i - 1].title).assertExists()
            capture("onboarding-intro-$i-$theme")
            if (i < 4) tap("بعدی ←")
        }
        tap("بعدی ←")
        assertEquals(OnboardingStep.RESTORE, f.vm.state.value.step)
    }

    @Test fun introDark() = introSlides("dark")

    @Test fun introLight() = introSlides("light")

    private fun restoreAndProfile(theme: String) {
        val f = show(theme)
        toRestore(f)
        val restore = capture("onboarding-restore-$theme")
        assertPixel(restore, 200f, 400f, 0xFF0275B3, tolerance = 24) // دکمهٔ گوگل درایو
        tap("بعدی")
        assertEquals(OnboardingStep.PROFILE, f.vm.state.value.step)
        capture("onboarding-profile-$theme")
        f.vm.submitProfile()
        compose.onNodeWithText("نام را وارد کنید").assertExists()
        capture("onboarding-profile-errors-$theme")
    }

    @Test fun restoreAndProfileDark() = restoreAndProfile("dark")

    @Test fun restoreAndProfileLight() = restoreAndProfile("light")

    private fun mobileErrorPermissionsPreferences(theme: String) {
        val f = show(theme)
        toRestore(f)
        f.vm.goProfile()
        f.vm.setFirst("علی")
        f.vm.setLast("رضایی")
        f.vm.setMobile("12")
        f.vm.submitProfile()
        compose.onNodeWithText("شماره موبایل معتبر نیست").assertExists()
        capture("onboarding-profile-mobile-error-$theme")
        f.vm.setMobile("09123456789")
        f.vm.submitProfile()
        assertEquals(OnboardingStep.PERMISSIONS, f.vm.state.value.step)
        capture("onboarding-permissions-$theme")
        f.vm.nextFromPermissions()
        compose.onNodeWithText("09:00 PM").assertExists()
        capture("onboarding-preferences-$theme")
        tap("ورود به برنامه")
        assertEquals("1", f.values["hesabno:first_run_profile_done"])
        assertTrue(OnboardingTestStore.CURRENCY !in f.values)
    }

    @Test fun mobileErrorPermissionsPreferencesDark() = mobileErrorPermissionsPreferences("dark")

    @Test fun mobileErrorPermissionsPreferencesLight() = mobileErrorPermissionsPreferences("light")

    /** B147: دکمه‌های بازیابی پیام راست می‌دهند (بی مرجع WebView؛ متن Native). */
    @Test
    fun restoreButtonsShowTheHonestMessage() {
        // تفاوت عمدی (B147 جایگزین شد، برش پشتیبان‌گیری): دکمه دیگر پیام موقت «… هنوز فعال نیست» نمی‌دهد؛ انتخابگر میزبان را
        // می‌خواهد و فایل انتخاب‌شده بازیابی واقعی JSON می‌شود (پیام سبز 217).
        val f = show("dark")
        toRestore(f)
        tap("انتخاب فایل پشتیبان")
        compose.onNodeWithText("بازیابی پشتیبان در این نسخه هنوز فعال نیست؛ برای ادامه «بعدی» را بزنید.").assertDoesNotExist()
        assertEquals(OnboardingRestoreRequest.DRIVE, f.vm.state.value.restoreRequest)
        assertEquals("", f.vm.state.value.restoreStatus)
        f.vm.consumeRestoreRequest()
        f.vm.restoreText(null, com.maymoney.app.domain.usecase.onboarding.OnboardingRules.RESTORE_DRIVE_WEBSITE)
        compose.waitForIdle()
        assertEquals(com.maymoney.app.domain.usecase.onboarding.OnboardingRules.RESTORE_DRIVE_WEBSITE, f.vm.state.value.restoreStatus)
        capture("onboarding-restore-unavailable-dark")
    }
}
