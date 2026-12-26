package com.maymoney.app.ui.feature.projects

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.ProjectFamilyTab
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
 * رندر صفحهٔ «مدیریت پروژه و خانواده» (بند ۴) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-item4`:
 * `projects-*.png`، `members-*.png`، `*-empty-*.png`)؛ تصویرها `projectfamily-*.png` در `app/build/home-screenshots`
 * (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ProjectFamilyScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, tab: ProjectFamilyTab, scenario: String = "seed"): ProjectFamilyUiState {
        val f = ProjectFamilyUiTestData.viewModel(theme, scenario)
        f.vm.selectTab(tab)
        assertEquals(0, f.stored.writes)
        return f.vm.state.value
    }

    private fun capture(name: String): Bitmap {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Int, yDp: Int, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 2 })
    }

    private fun show(state: ProjectFamilyUiState, events: MutableList<String>) {
        compose.setContent {
            ProjectFamilyScreen(
                state = state,
                onBack = { events += "back" },
                onTab = { events += "tab:$it" },
                onAction = { events += "action:$it" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun projectsDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null, ProjectFamilyTab.PROJECTS), events)
        compose.onNodeWithText("مدیریت پروژه و خانواده").assertExists()
        compose.onNodeWithText("۸ مورد").assertExists()
        compose.onNodeWithText("افزودن پروژه").assertExists()
        compose.onNodeWithText("سفر شمال").assertExists()
        compose.onAllNodesWithText("استفاده‌شده در سند")[0].assertExists()
        val bitmap = capture("projectfamily-projects-dark.png")
        assertPixel(bitmap, 5, 5, 0xFF252D35)
        assertPixel(bitmap, 100, 75, 0xFF20262D)
        compose.onNodeWithText("افزودن پروژه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("ویرایش")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("حذف")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اعضای خانواده").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("‹").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("action:${ProjectFamilyAction.Add}", "action:${ProjectFamilyAction.Edit(0)}", "action:${ProjectFamilyAction.Delete(0)}", "tab:MEMBERS", "back"), events)
    }

    @Test
    fun projectsLightRenders() {
        show(state("light", ProjectFamilyTab.PROJECTS), mutableListOf())
        val bitmap = capture("projectfamily-projects-light.png")
        assertPixel(bitmap, 5, 5, 0xFFF7FBFC)
        assertPixel(bitmap, 100, 75, 0xFFDFE8EE)
        // اصلاح ۶: «حذف» غیرفعال (ردیف دوم، «سفر شمال» استفاده‌شده) در تم روشن هم ۰٫۵۵ شفاف است: #EDF4F7 روی #FFFFFF.
        // WebView روشن آن را با `[data-hn-lc-opaque="1"] { opacity: 1 !important }` (235/901) کاملاً پررنگ می‌کند.
        assertPixel(bitmap, 47, 317, 0xFFEDF4F7) // «حذف» فعال ردیف اول
        assertPixel(bitmap, 47, 412, 0xFFF5F9FB) // «حذف» غیرفعال ردیف دوم
    }

    @Test
    fun fix5LongNameStaysInsideItsRow() {
        // اصلاح ۵: WebView نام بلند `nowrap` را در ستون grid جا نمی‌دهد و همهٔ ردیف‌ها از پنل بیرون می‌زنند (۴۵۵px در پنل ۳۳۱px)؛
        // Native نام را مثل `text-overflow: ellipsis` کوتاه می‌کند.
        show(state(null, ProjectFamilyTab.PROJECTS), mutableListOf())
        val name = "پروژه‌ای با نام بسیار طولانی برای آزمون کوتاه‌سازی متن در ردیف فهرست"
        val bounds = compose.onNodeWithText(name).fetchSemanticsNode().boundsInRoot
        val density = compose.activity.resources.displayMetrics.density
        assertTrue(bounds.toString(), bounds.left >= 90 * density && bounds.right <= 330 * density)
    }

    @Test
    fun membersDarkAndLight() {
        show(state(null, ProjectFamilyTab.MEMBERS), mutableListOf())
        compose.onNodeWithText("۵ مورد").assertExists()
        compose.onNodeWithText("افزودن عضو خانواده").assertExists()
        compose.onNodeWithText("مادربزرگ").assertExists()
        capture("projectfamily-members-dark.png")
    }

    @Test
    fun membersLightRenders() {
        show(state("light", ProjectFamilyTab.MEMBERS), mutableListOf())
        capture("projectfamily-members-light.png")
    }

    @Test
    fun emptyStates() {
        show(state(null, ProjectFamilyTab.PROJECTS, "empty"), mutableListOf())
        compose.onNodeWithText("هنوز پروژه‌ای تعریف نشده است.").assertExists()
        compose.onNodeWithText("۰ مورد").assertExists()
        val bitmap = capture("projectfamily-projects-empty-dark.png")
        assertPixel(bitmap, 100, 600, 0xFF20262D)
    }

    @Test
    fun emptyLightAndMembers() {
        show(state("light", ProjectFamilyTab.PROJECTS, "empty"), mutableListOf())
        val bitmap = capture("projectfamily-projects-empty-light.png")
        assertPixel(bitmap, 100, 600, 0xFFEDF4F7)
    }

    @Test
    fun membersEmptyDarkRenders() {
        show(state(null, ProjectFamilyTab.MEMBERS, "empty"), mutableListOf())
        compose.onNodeWithText("هنوز عضو خانواده‌ای تعریف نشده است.").assertExists()
        capture("projectfamily-members-empty-dark.png")
    }

    @Test
    fun membersEmptyLightRenders() {
        show(state("light", ProjectFamilyTab.MEMBERS, "empty"), mutableListOf())
        capture("projectfamily-members-empty-light.png")
    }
}
