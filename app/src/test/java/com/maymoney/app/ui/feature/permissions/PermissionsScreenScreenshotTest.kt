package com.maymoney.app.ui.feature.permissions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.PermissionKey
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
 * رندر صفحهٔ «مدیریت دسترسی‌ها» (بند ۵) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-item5`:
 * `permissions-*.png`، `permissions-granted-*.png`، `permissions-expanded-*.png`، `permissions-all-*.png`)؛ تصویرها
 * `permissions-*.png` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class PermissionsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Int, yDp: Int, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 2 })
    }

    private fun show(f: PermissionsUiTestData.Fixture, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state = f.vm.state.value
            PermissionsScreen(
                state = state,
                onBack = { events += "back" },
                onToggleDetails = { events += "details:$it" },
                onToggle = { events += "toggle:$it" },
                onAction = { events += "action:$it" },
            )
        }
        compose.waitForIdle()
        assertEquals(0, f.dao.writes + f.stored.writes)
    }

    @Test
    fun darkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(PermissionsUiTestData.viewModel(), events)
        compose.onNodeWithText("مدیریت دسترسی‌ها").assertExists()
        compose.onNodeWithText("(۲ از ۷ فعال)").assertExists()
        compose.onNodeWithText("٪۲۹").assertExists()
        compose.onNodeWithText("ضروری سیستم").assertExists()
        compose.onAllNodesWithText("✓ مجاز")[1].assertExists()
        // مثل WebView (۳۹۳×۸۷۳، متن خطی): عنوان + «✓ مجاز» + «ضروری سیستم» از ستون متن (۲۴۲٫۹) پهن‌ترند و نشان سوم به سطر دوم می‌رود.
        val title = compose.onNodeWithText("حافظه و ذخیره‌سازی فایل‌ها").getBoundsInRoot()
        val critical = compose.onNodeWithText("ضروری سیستم").getBoundsInRoot()
        assertTrue("$title $critical", critical.top >= title.bottom)
        val bitmap = capture("permissions-dark.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-dark")
        assertPixel(bitmap, 100, 40, 0xFF181B20) // پنل
        assertPixel(bitmap, 100, 90, 0xFF20242B) // کارت وضعیت کلی
        compose.onAllNodesWithText("توضیحات و دلیل نیاز به این دسترسی")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بازنشانی پیش‌فرض").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اعطای همه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تأیید و ذخیره").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بازگشت از مدیریت دسترسی‌ها").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("details:STORAGE", "action:RESET", "action:GRANT_ALL", "back", "back"), events)
    }

    /**
     * پیگیری بند ۵ (اصلاح ارتفاع کارت‌ها): فاصلهٔ مرکز متن‌های کارت پیامک مثل جعبه‌های سطر DOM مرجع موبایل
     * (`work/ref-item5/mobile/permissions-dark.txt`: عنوان ۳۷۳٫۱+۷٫۵، زیرنویس ۳۹۰٫۲+۱۳٫۱۵، «توضیحات…» ۴۳۲٫۴+۷٫۹). پیش از
     * `webLineBox` متن با line-height کمتر از ۱٫۵۶۲۵em بلندتر از سطر CSS بود و کارت حدود ۴٫۵dp بلندتر می‌شد.
     */
    @Test
    fun smsCardTextsSitOnTheWebViewLineBoxes() {
        show(PermissionsUiTestData.viewModel())
        val title = compose.onNodeWithText("پیامک‌ها (پیامبانک بانکی)").getBoundsInRoot()
        val subtitle = compose.onNodeWithText("خواندن و استخراج", substring = true).getBoundsInRoot()
        val details = compose.onAllNodesWithText("توضیحات و دلیل نیاز به این دسترسی")[1].getBoundsInRoot()
        fun center(top: androidx.compose.ui.unit.Dp, bottom: androidx.compose.ui.unit.Dp) = (top.value + bottom.value) / 2f
        val titleToSubtitle = center(subtitle.top, subtitle.bottom) - center(title.top, title.bottom)
        val subtitleToDetails = center(details.top, details.bottom) - center(subtitle.top, subtitle.bottom)
        assertTrue("$title $subtitle $titleToSubtitle", kotlin.math.abs(titleToSubtitle - 22.75f) <= 0.75f)
        assertTrue("$subtitle $details $subtitleToDetails", kotlin.math.abs(subtitleToDetails - 36.95f) <= 0.75f)
    }

    @Test
    fun lightRenders() {
        show(PermissionsUiTestData.viewModel("light"))
        val bitmap = capture("permissions-light.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-light")
        assertPixel(bitmap, 100, 40, 0xFFEEF3F6)
        assertPixel(bitmap, 100, 90, 0xFFFFFFFF) // UI-M5: کارت وضعیت کلی روشن سفید با سایهٔ نرم
    }

    @Test
    fun grantedDarkAndLight() {
        show(PermissionsUiTestData.viewModel(values = PermissionsUiTestData.grantedSeed))
        compose.onNodeWithText("(۴ از ۷ فعال)").assertExists()
        capture("permissions-granted-dark.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-granted-dark")
    }

    @Test
    fun grantedLight() {
        show(PermissionsUiTestData.viewModel("light", PermissionsUiTestData.grantedSeed))
        capture("permissions-granted-light.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-granted-light")
    }

    @Test
    fun expandedDark() {
        val f = PermissionsUiTestData.viewModel()
        f.vm.toggleDetails(PermissionKey.STORAGE)
        show(f)
        compose.onNodeWithText("علت استفاده: ", substring = true).assertExists()
        capture("permissions-expanded-dark.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-expanded-dark")
    }

    @Test
    fun expandedLight() {
        val f = PermissionsUiTestData.viewModel("light")
        f.vm.toggleDetails(PermissionKey.STORAGE)
        show(f)
        capture("permissions-expanded-light.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-expanded-light")
    }

    @Test
    fun allGrantedDark() {
        show(PermissionsUiTestData.viewModel(values = PermissionsUiTestData.allSeed, device = PermissionsUiTestData.all))
        compose.onNodeWithText("(۷ از ۷ فعال)").assertExists()
        capture("permissions-all-dark.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-all-dark")
    }

    @Test
    fun allGrantedLight() {
        show(PermissionsUiTestData.viewModel("light", PermissionsUiTestData.allSeed, PermissionsUiTestData.all))
        capture("permissions-all-light.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-all-light")
    }

    /** A-4: فهرست تا پایین اسکرول‌شده (مرجع `permissions-bottom-*`: همان دادهٔ «granted»، `scrollTop = scrollHeight`). */
    private fun bottom(theme: String) {
        show(PermissionsUiTestData.viewModel(if (theme == "dark") null else "light", PermissionsUiTestData.grantedSeed))
        compose.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 5000f) }
        compose.waitForIdle()
        compose.onNodeWithText("شبکه و ارتباط اینترنتی").assertExists()
        capture("permissions-bottom-$theme.png")
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "permissions-bottom-$theme")
    }

    @Test fun bottomDark() = bottom("dark")

    @Test fun bottomLight() = bottom("light")
}
