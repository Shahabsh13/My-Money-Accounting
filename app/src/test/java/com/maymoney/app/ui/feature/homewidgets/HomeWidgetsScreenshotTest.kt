package com.maymoney.app.ui.feature.homewidgets

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.usecase.home.HomeWidgetSettingsRules
import com.maymoney.app.homewidgets.HomeWidgetsWriteTestStore
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * پنجرهٔ «تنظیمات صفحه اول» (فاز C، C-8b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/homewidgets-*` (`tools/reference-capture/screens/home-widgets.cjs`): شش فعال / سه غیرفعال (بالا و پایان
 * فهرست)، پس از «حذف» دونات و «هیچ ویجت فعالی نیست». ViewModel و مخزن واقعی روی `stored_values` درون‌حافظه
 * ([HomeWidgetsWriteTestStore]). شمار «سایر ویجت‌ها» در WebView سه ویجت ثابت پنهان را هم می‌شمارد (B120).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeWidgetsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    /** `setContent` فقط یک بار در هر آزمون؛ هر تم با یک [HomeWidgetsWriteTestStore] تازه در همان محتوا (کلید = مخزن). */
    private val current = mutableStateOf<HomeWidgetsWriteTestStore?>(null)
    private var contentSet = false

    private fun show(seed: Map<String, String>): HomeWidgetsWriteTestStore {
        val store = HomeWidgetsWriteTestStore(seed)
        if (contentSet) {
            compose.runOnUiThread { current.value = store }
        } else {
            current.value = store
            contentSet = true
            compose.setContent { current.value?.let { s -> key(s) { Content(s) } } }
        }
        compose.waitForIdle()
        store.vm.open(HomeWidgetsOrigin.SETTINGS)
        compose.waitForIdle()
        return store
    }

    @Composable
    private fun Content(store: HomeWidgetsWriteTestStore) {
        val vm = store.vm
        val state by vm.state.collectAsState()
        state.dialog?.let { ui ->
            HomeWidgetsDialog(
                ui = ui,
                themeRaw = state.themeRaw,
                actions = HomeWidgetsActions(
                    onUp = vm::up, onDown = vm::down, onRemove = vm::remove, onAdd = vm::add, onDragStart = vm::dragStart,
                    onDragOver = vm::dragOver, onDragEnd = vm::dragEnd, onReset = vm::reset, onSave = vm::save, onClose = vm::close,
                ),
            )
        }
    }

    private val themes = listOf("dark" to null, "light" to "light")

    private fun layout(config: Map<String, Any>): String {
        val c = LinkedHashMap(config)
        HomeWidgetSettingsRules.FIXED.forEach { c[it] = false }
        @Suppress("UNCHECKED_CAST")
        val order = (c["order"] as List<String>).filter { it !in HomeWidgetSettingsRules.FIXED }
        val body = c.entries.joinToString(",") { (k, v) ->
            "\"$k\":" + if (k == "order") order.joinToString(",", "[", "]") { "\"$it\"" } else v.toString()
        }
        return "{$body}"
    }

    private val custom = layout(
        linkedMapOf(
            "receivablesPayables" to true, "todayExpenses" to true, "todayIncomes" to true, "chartCategoryBars" to false, "chartDonut" to true,
            "shortcuts" to true, "recurring" to false, "loansCard" to true, "banksCard" to false, "recentTransactions" to true,
            "order" to listOf("recentTransactions", "todayExpenses", "chartDonut", "receivablesPayables", "shortcuts", "loansCard", "banksCard", "chartCategoryBars", "recurring"),
        ),
    )
    private val allOff = layout(
        linkedMapOf(
            "receivablesPayables" to false, "todayExpenses" to false, "todayIncomes" to false, "chartCategoryBars" to false, "chartDonut" to false,
            "shortcuts" to false, "recurring" to false, "loansCard" to false, "banksCard" to false, "recentTransactions" to false, "order" to emptyList<String>(),
        ),
    )

    private fun seed(widgets: String, theme: String?) =
        if (theme == null) mapOf("hesabno:homeWidgets" to widgets) else mapOf("hesabno:homeWidgets" to widgets, "hesabno:theme" to theme)

    @Test
    fun settings() {
        for ((suffix, theme) in themes) {
            val store = show(seed(custom, theme))
            val view = store.vm.state.value.dialog!!.view
            assertEquals("۶", view.activeCount)
            assertEquals("۳", view.inactiveCount)
            compose.onNodeWithText("فهرست آخرین تراکنش‌های ثبت‌شده").assertExists()
            capture("homewidgets-settings-$suffix.png")
        }
    }

    @Test
    fun settingsEnd() {
        for ((suffix, theme) in themes) {
            show(seed(custom, theme))
            compose.onNodeWithText("تراکنش‌های دوره‌ای و سررسیدها").performScrollTo()
            capture("homewidgets-settings-end-$suffix.png")
        }
    }

    @Test
    fun afterRemove() {
        for ((suffix, theme) in themes) {
            val store = show(seed(custom, theme))
            // «حذف» ردیف سوم (نمودار دایره‌ای) با همان دکمهٔ ردیف.
            compose.onAllNodesWithContentDescription(HomeWidgetSettingsRules.REMOVE_TITLE)[2].performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
            val view = store.vm.state.value.dialog!!.view
            assertEquals("chartDonut", view.inactive.last().key)
            assertFalse(view.active.any { it.key == "chartDonut" })
            assertEquals(0, store.upserts)
            capture("homewidgets-after-remove-$suffix.png")
        }
    }

    @Test
    fun allOff() {
        for ((suffix, theme) in themes) {
            val store = show(seed(allOff, theme))
            assertEquals(HomeWidgetSettingsRules.ACTIVE_EMPTY, store.vm.state.value.dialog!!.view.activeEmpty)
            compose.onNodeWithText(HomeWidgetSettingsRules.ACTIVE_EMPTY).assertExists()
            capture("homewidgets-all-off-$suffix.png")
        }
    }

    @Test
    fun saveWritesAndCloses() {
        val store = show(seed(custom, null))
        compose.onAllNodesWithContentDescription(HomeWidgetSettingsRules.ADD_TITLE).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(HomeWidgetSettingsRules.SAVE).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(null, store.vm.state.value.dialog)
        assertEquals(1, store.upserts)
        assertEquals(true, store.values["hesabno:homeWidgets"]!!.contains("\"banksCard\":true"))
    }
}
