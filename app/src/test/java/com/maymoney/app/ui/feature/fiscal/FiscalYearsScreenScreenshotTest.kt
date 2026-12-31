package com.maymoney.app.ui.feature.fiscal

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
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
 * رندر «سال مالی و دوره‌ها» (بند ۶-۲) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع `main` در هشت نما و دو تم، هم‌نام مرجع‌های
 * موبایل WebView در `work/ref-item6` (`fiscal-{list,list-bottom,detail-open,detail-closed,trial-temporary,trial-permanent,closing,
 * archive}-{dark,light}.png`)؛ تصویرها و جای گره‌ها (`*.bounds.txt`) در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class FiscalYearsScreenScreenshotTest {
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

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long) {
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(
            Integer.toHexString(pixel),
            listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 2 },
        )
    }

    private fun show(f: FiscalYearsTestData.Fixture, scroll: ScrollState = ScrollState(0), events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by f.vm.state.collectAsState()
            FiscalYearsScreen(
                state = state,
                onBack = { events += "back" },
                listScroll = scroll,
                onSelect = { events += "select:$it"; f.vm.selectPeriod(it) },
                onCloseDetail = { events += "closeDetail"; f.vm.closeDetail() },
                onOpenTrial = { events += "trial"; f.vm.openTrial() },
                onTrialTab = f.vm::selectTrialTab,
                onTrialQuery = f.vm::setTrialQuery,
                onOpenClosing = { events += "closing"; f.vm.openClosing() },
                onOpenArchive = { events += "archive"; f.vm.openArchive() },
                onArchiveQuery = f.vm::setArchiveQuery,
                onCloseOverlay = { events += "closeOverlay"; f.vm.closeOverlay() },
                onUnwired = { events += "unwired:$it" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean) = if (dark) null else "light"
    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun list(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = FiscalYearsTestData.viewModel(theme(dark))
        show(f, events = events)
        compose.onNodeWithText("دوره‌های مالی").assertExists()
        compose.onNodeWithText("۵ دوره ثبت‌شده").assertExists()
        compose.onNodeWithText("دوره مالی تابستان").assertExists()
        compose.onNodeWithText("باز کردن/بستن اتوماتیک سال های مالی").assertExists()
        val bitmap = capture("fiscal-list-${suffix(dark)}")
        if (dark) {
            assertPixel(bitmap, 200f, 30f, 0xFF181B20) // سربرگ
            assertPixel(bitmap, 200f, 140f, 0xFF252A32) // کارت اول
            assertPixel(bitmap, 200f, 850f, 0xFF251B3E) // نوار پایین
        } else {
            assertPixel(bitmap, 200f, 30f, 0xFFEEF3F6)
            assertPixel(bitmap, 200f, 140f, 0xFFFFFFFF) // UI-M5: کارت روشن سفید با سایهٔ نرم
            assertPixel(bitmap, 200f, 850f, 0xFF251B3E)
        }
        compose.onNodeWithContentDescription("تعریف دوره مالی جدید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("باز کردن/بستن اتوماتیک سال های مالی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بازگشت از دوره‌های مالی").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:NEW_PERIOD", "unwired:AUTO_BAR", "back"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun listDark() = list(true)

    @Test fun listLight() = list(false)

    private fun listBottom(dark: Boolean) {
        val scroll = ScrollState(0)
        show(FiscalYearsTestData.viewModel(theme(dark)), scroll)
        compose.runOnUiThread { runBlocking { scroll.scrollTo(scroll.maxValue) } }
        compose.waitForIdle()
        assertTrue(scroll.maxValue > 0)
        capture("fiscal-list-bottom-${suffix(dark)}")
    }

    @Test fun listBottomDark() = listBottom(true)

    @Test fun listBottomLight() = listBottom(false)

    private fun detailOpen(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = FiscalYearsTestData.viewModel(theme(dark))
        show(f, events = events)
        compose.onAllNodesWithText("انتخاب و عملیات")[1].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("+۱۵۵,۶۴۳,۰۰۰ ریال").assertExists() // C-9 بخش ۲، B131/B133/B134 (WebView «+۱۵۵،۰۲۳،۰۰۰»)
        compose.onNodeWithText("۳۹ سند مالی").assertExists()
        capture("fiscal-detail-open-${suffix(dark)}")
        compose.onNodeWithText("بستن اتوماتیک سال مالی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بستن دستی سال مالی (گام‌به‌گام)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بستن جزئیات دوره").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("select:1", "unwired:AUTO_CLOSE", "unwired:MANUAL_CLOSE", "closeDetail"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun detailOpenDark() = detailOpen(true)

    @Test fun detailOpenLight() = detailOpen(false)

    private fun detailClosed(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = FiscalYearsTestData.viewModel(theme(dark))
        f.vm.selectPeriod(2)
        show(f, events = events)
        compose.onNodeWithText("سود قطعی انتقال‌یافته").assertExists()
        compose.onNodeWithText("۱۴۰۴/۱۲/۲۹ ۲۳:۵۹").assertExists()
        capture("fiscal-detail-closed-${suffix(dark)}")
        compose.onNodeWithText("بازگشایی مجدد سال مالی").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:REOPEN"), events)
    }

    @Test fun detailClosedDark() = detailClosed(true)

    @Test fun detailClosedLight() = detailClosed(false)

    private fun trial(dark: Boolean, tab: FiscalTrialTab) {
        val f = FiscalYearsTestData.viewModel(theme(dark))
        f.vm.selectPeriod(1)
        f.vm.openTrial()
        f.vm.selectTrialTab(tab)
        show(f)
        compose.onNodeWithText("چک و بازبینی سرفصل حساب‌ها").assertExists()
        if (tab == FiscalTrialTab.TEMPORARY) {
            compose.onNodeWithText("خوراک").assertExists()
            capture("fiscal-trial-temporary-${suffix(dark)}")
        } else {
            compose.onNodeWithText("بانک ملی").assertExists()
            compose.onNodeWithContentDescription("بانک ملی").assertExists() // لوگوی 069
            capture("fiscal-trial-permanent-${suffix(dark)}")
        }
        assertEquals(0, f.stored.writes)
    }

    @Test fun trialTemporaryDark() = trial(true, FiscalTrialTab.TEMPORARY)

    @Test fun trialTemporaryLight() = trial(false, FiscalTrialTab.TEMPORARY)

    @Test fun trialPermanentDark() = trial(true, FiscalTrialTab.PERMANENT)

    @Test fun trialPermanentLight() = trial(false, FiscalTrialTab.PERMANENT)

    private fun closing(dark: Boolean) {
        val f = FiscalYearsTestData.viewModel(theme(dark))
        f.vm.selectPeriod(2)
        f.vm.openClosing()
        show(f)
        compose.onNodeWithText("شماره ۳۴").assertExists()
        compose.onNodeWithText("-۵۰,۰۰۰,۰۰۰ ریال").assertExists()
        capture("fiscal-closing-${suffix(dark)}")
    }

    @Test fun closingDark() = closing(true)

    @Test fun closingLight() = closing(false)

    private fun archive(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = FiscalYearsTestData.viewModel(theme(dark))
        f.vm.selectPeriod(2)
        f.vm.openArchive()
        show(f, events = events)
        compose.onNodeWithText("حقوق اسفند").assertExists()
        compose.onNodeWithText("جستجو").assertExists()
        capture("fiscal-archive-${suffix(dark)}")
        compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("closeOverlay"), events)
        assertEquals(FiscalOverlay.NONE, f.vm.state.value.overlay)
    }

    @Test fun archiveDark() = archive(true)

    @Test fun archiveLight() = archive(false)
}
