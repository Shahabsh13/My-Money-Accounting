package com.maymoney.app.ui.feature.home

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر واقعی صفحهٔ خانه روی JVM (Robolectric با گرافیک native) در اندازهٔ صفحهٔ Poco X7 Pro (393×873dp)،
 * با همان داده‌ای که مرجع WebView با آن عکس‌برداری شد. تصویر در `app/build/home-screenshots` ذخیره و در CI
 * به‌صورت artifact منتشر می‌شود تا با عکس WebView مقایسه شود.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val state = HomeUiState(
        greetingName = "کاربر",
        dateLabel = "یکشنبه ۱۵ آذر ۱۴۰۵",
        hero = HomeFormatter.hero(
            com.maymoney.app.domain.model.HomeSummary(
                monthIncome = 25_000_000, monthExpense = 2_050_000, todayIncome = 0, todayExpense = 1_200_000,
                bankBalance = 0, cashBalance = 0,
            ),
            HomeSettings(numberFormatRaw = "standard"),
            hidden = false,
        ),
        // همان سناریوی seed2 که در WebView «۱/۱/۱»، «۳/۲/۱» و طلب ۱۲ و بدهی ۳ میلیون نشان داد.
        cards = HomeFormatter.cards(
            com.maymoney.app.domain.model.HomeCards(
                com.maymoney.app.domain.model.ChequeCounts(1, 1, 1),
                com.maymoney.app.domain.model.SmsCounts(3, 2, 1),
                12_000_000, 3_000_000, 0,
            ),
            com.maymoney.app.domain.model.ReceivablesPayables(12_000_000, 3_000_000),
            HomeSettings(numberFormatRaw = "standard"),
            hidden = false,
        ),
        widgets = HomeWidgetConfig.parse(null).visibleWidgets(),
        // سناریوی seed3 WebView (امروز ۱۶ آذر): سه هزینهٔ دیدنی پس از پنهان شدن چک برگشتی و یک درآمد.
        today = HomeFormatter.today(
            com.maymoney.app.domain.model.TodayTransactions(
                expenses = listOf(
                    todayItem(104, "چک برگشتی", 900_000, hidden = true),
                    todayItem(103, "اصلاح خرید", 40_000, picture = "🍔", reversal = "4"),
                    todayItem(101, "ناهار با همکاران", 250_000, picture = "🍔", fee = 5_000),
                    todayItem(102, "تاکسی", 80_000, account = "صندوق"),
                ),
                incomes = listOf(todayItem(105, "حقوق آذر", 30_000_000, picture = "💰", corrected = true)),
            ),
            showExpenses = true, showIncomes = true, HomeSettings(numberFormatRaw = "standard"), hidden = false,
        ),
        categoryBars = HomeFormatter.categoryBars(
            com.maymoney.app.domain.model.CategoryBars(
                period = com.maymoney.app.domain.model.CategoryPeriod.Days30,
                expense = com.maymoney.app.domain.model.CategoryBarsSide(
                    periodTotal = 375_000,
                    items = listOf(
                        com.maymoney.app.domain.model.CategoryBarItem("خوراک", 290_000, "🍔", false),
                        com.maymoney.app.domain.model.CategoryBarItem("حمل و نقل", 80_000, null, false),
                        com.maymoney.app.domain.model.CategoryBarItem("هزینه کارمزد و بهره", 5_000, null, false),
                    ),
                    itemsTotal = 375_000,
                    fallback = emptyList(),
                ),
                income = com.maymoney.app.domain.model.CategoryBarsSide(0, emptyList(), 0, emptyList()),
            ),
            expense = true, HomeSettings(numberFormatRaw = "standard"), hidden = false,
        ),
        shortcuts = listOf(ShortcutUi("قهوه", ShortcutKind.Expense, "۴۵,۰۰۰ ریال", true), ShortcutUi("حقوق ماهانه", ShortcutKind.Income, "۳۰۰ ریال", true, com.maymoney.app.domain.model.TransactionTemplate("income", "300", "حقوق", "ملت", null, "حقوق ماهانه"))),
        recent = listOf(
            RecentRowUi(
                501, "برگشت تاکسی", com.maymoney.app.domain.model.RecentKind.Reversal, "صندوق", "↺ ۱۲۰,۰۰۰ ریال",
                "امروز، ۱۶ آذر ۱۴۰۵", "۴", false, com.maymoney.app.domain.model.RecentIcon.Glyph("📄"),
            ),
        ),
        loans = LoansUi(true, "۱ وام فعال", "۱ تسهیلات بانکی جاری", "۱۰,۰۰۰,۰۰۰ ریال"),
        banks = listOf(BankRowUi("بانک ملی", "-۲,۵۰۰,۰۰۰ ریال", true, 0xFFFEF9E7, null)),
        recurring = listOf(RecurringCardUi("ماهانه", "سررسید: ۱۴۰۵/۱۰/۰۱", "اجاره خانه", "۱۵,۰۰۰,۰۰۰ ریال")),
        categoryDonut = HomeFormatter.categoryDonut(
            com.maymoney.app.domain.model.CategoryDonut(
                com.maymoney.app.domain.model.CategoryPeriod.Days30,
                expense = com.maymoney.app.domain.model.DonutSide(
                    375_000,
                    listOf(
                        com.maymoney.app.domain.model.DonutSlice("خوراک", 290_000, 77, "🍔", false),
                        com.maymoney.app.domain.model.DonutSlice("حمل و نقل", 80_000, 21, null, false),
                        com.maymoney.app.domain.model.DonutSlice("هزینه کارمزد و بهره", 5_000, 1, null, false),
                    ),
                ),
                income = com.maymoney.app.domain.model.DonutSide(0, emptyList()),
            ),
            expense = true, selected = null, HomeSettings(numberFormatRaw = "standard"), hidden = false,
        ),
    )

    private fun todayItem(
        position: Int, title: String, amount: Long, picture: String? = null, fee: Long? = null, reversal: String? = null,
        corrected: Boolean = false, hidden: Boolean = false, account: String = "ملت",
    ) = com.maymoney.app.domain.model.TodayTransaction(
        position = position, title = title, accountLabel = account, categoryLabel = "", categoryPicture = picture,
        amount = amount, feeAmount = fee, reversalOf = reversal, corrected = corrected, hiddenByCanceledCheck = hidden,
    )

    @Test
    fun homeDarkMatchesTheWebViewReference() {
        var hiddenToggles = 0
        var opened: HomeAction? = null
        // ComposeTestRule فقط یک setContent در هر آزمون می‌پذیرد.
        var openedTransaction: Int? = null
        var barsPeriod: com.maymoney.app.domain.model.CategoryPeriod? = null
        var barsExpense: Boolean? = null
        var donutSlice: Int? = null
        val actions = mutableListOf<HomeAction>()
        // ۵ه-۲: کاشی میانبر نوع‌دار قالب خودش را می‌دهد (نه فقط نوع فرم).
        var shortcut: com.maymoney.app.domain.model.TransactionTemplate? = null
        var donutPeriod: com.maymoney.app.domain.model.CategoryPeriod? = null
        compose.setContent {
            HomeScreen(
                state = state, onToggleHidden = { hiddenToggles++ }, onAction = { opened = it; actions += it }, onOpenTransaction = { openedTransaction = it }, onShortcut = { shortcut = it },
                onBarsPeriod = { barsPeriod = it }, onBarsMode = { barsExpense = it },
                onDonutSlice = { donutSlice = it }, onDonutPeriod = { donutPeriod = it },
            )
        }
        compose.onNodeWithText("درآمد این ماه").assertExists()
        compose.onNodeWithText("۲۵,۰۰۰,۰۰۰").assertExists()
        compose.onNodeWithText("یکشنبه ۱۵ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("چک سررسید نزدیک").assertExists()
        compose.onNodeWithText("نیازمند ثبت").assertExists()
        compose.onNodeWithText("طلب و بدهی اشخاص").assertExists()
        compose.onNodeWithText("۱۲,۰۰۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("هزینه‌های امروز").assertExists()
        compose.onNodeWithText("۳ سند").assertExists()
        compose.onNodeWithText("+ ۵,۰۰۰ ریال کارمزد").assertExists()
        compose.onNodeWithText("اصلاح‌شده").assertExists()
        compose.onNodeWithText("چک برگشتی").assertDoesNotExist()
        compose.onNodeWithText("نمودار افقی سرفصل‌ها").assertExists()
        compose.onNodeWithText("۷۷/۳٪").assertExists()
        // captureToImage در Robolectric به PixelCopy وابسته است و منتظر می‌ماند؛ نمای ریشه مستقیم روی Canvas نرم‌افزاری رسم می‌شود.
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        save("home-dark", bitmap)
        // زمینهٔ main در حاشیهٔ چپ (x=۳dp، y=۲۰۰dp) همان #0B111A صفحهٔ WebView تیره است.
        assertPixel(bitmap, 3f, 200f, 0xFF0B111A.toInt())
        compose.onNodeWithText("دریافت").performClick()
        assertTrue(hiddenToggles == 0)
        compose.onAllNodesWithText("پیامبانک").onFirst().performClick()
        assertTrue(opened == HomeAction.PayamBank)
        // لمس با اکشن معنایی (ردیف ممکن است زیر نوار پایین باشد).
        compose.onNodeWithText("تاکسی").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(openedTransaction == 102)
        compose.onAllNodesWithText("۷ روزه").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(barsPeriod == com.maymoney.app.domain.model.CategoryPeriod.Days7)
        compose.onNodeWithText("سرفصل‌های درآمد").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(barsExpense == false)
        compose.onNodeWithText("نمودار دایره‌ای دسته‌ها").assertExists()
        compose.onNodeWithText("۳ سرفصل").assertExists()
        compose.onNodeWithText("۲۱٪").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(donutSlice == 1)
        compose.onNodeWithText("امروز (ساعتی)").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(donutPeriod == com.maymoney.app.domain.model.CategoryPeriod.Today)
        compose.onNodeWithText("حقوق ماهانه").performSemanticsAction(SemanticsActions.OnClick)
        // B236: قرص «تنظیم میانبرها ›» جای خود را به چرخ‌دندهٔ کنار «…» داد (همان کنش).
        compose.onNodeWithText("تنظیم میانبرها").assertDoesNotExist()
        compose.onNodeWithContentDescription("تنظیم میانبرها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اجاره خانه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("مشاهده سررسیدها").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(shortcut?.to == "حقوق" && shortcut?.type == "income")
        assertTrue(actions.takeLast(3) == listOf(HomeAction.ShortcutSettings, HomeAction.Recurring, HomeAction.Recurring))
        compose.onNodeWithText("۱ وام فعال").assertExists()
        // نشان پیچیده‌شده زیر عنوان فشرده جعبهٔ سطر ۱۰px/۱۵ خود را دارد (WebView آن را با اسکریپت 240 تا ۷px کوچک می‌کند؛ فقط سند).
        // درخت ادغام‌نشده: سربرگ کارت وام‌ها قابل لمس است و در درخت ادغام‌شده گرهٔ سربرگ (نه خود نشان) برمی‌گردد.
        val badgeHeight = compose.onNodeWithText("۱ وام فعال", useUnmergedTree = true).fetchSemanticsNode().size.height / compose.activity.resources.displayMetrics.density
        assertTrue("badge line box $badgeHeight", kotlin.math.abs(badgeHeight - 15f) <= 0.75f)
        compose.onNodeWithText("مشاهده وام‌ها").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(opened == HomeAction.Loans)
        compose.onNodeWithText("بانک ملی").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(opened == HomeAction.BankStatement)
        compose.onNodeWithText("-۲,۵۰۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("↺ ۱۲۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("مشاهده همه").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(opened == HomeAction.AllTransactions)
        compose.onNodeWithText("برگشت تاکسی").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(openedTransaction == 501)
    }

    /**
     * تم روشن (۵ب-۵): همان داده با `hesabno:theme` = "light". رنگ‌ها از computed صفحهٔ WebView روشن (seed8/seed9)؛
     * تصویر `home-light.png` کنار `home-dark.png` منتشر می‌شود.
     */
    @Test
    fun homeLightMatchesTheWebViewReference() {
        var opened: HomeAction? = null
        compose.setContent {
            HomeScreen(state = state.copy(themeRaw = "light"), onToggleHidden = {}, onAction = { opened = it })
        }
        compose.onNodeWithText("درآمد این ماه").assertExists()
        compose.onNodeWithText("طلب و بدهی اشخاص").assertExists()
        compose.onNodeWithText("هزینه‌های امروز").assertExists()
        compose.onNodeWithText("نمودار افقی سرفصل‌ها").assertExists()
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        save("home-light", bitmap)
        // زمینهٔ main روشن WebView (#DFE8EE) به‌جای #0B111A.
        assertPixel(bitmap, 3f, 200f, 0xFFDFE8EE.toInt())
        // تم فقط ظاهر را عوض می‌کند؛ رفتار دکمه‌ها همان است.
        compose.onAllNodesWithText("پیامبانک").onFirst().performClick()
        assertTrue(opened == HomeAction.PayamBank)
        compose.onNodeWithText("مشاهده همه").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(opened == HomeAction.AllTransactions)
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Int) {
        val density = compose.activity.resources.displayMetrics.density
        val actual = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        val close = listOf(16, 8, 0).all { shift -> kotlin.math.abs(((actual shr shift) and 0xFF) - ((expected shr shift) and 0xFF)) <= 2 }
        assertTrue("pixel ${Integer.toHexString(actual)} != ${Integer.toHexString(expected)}", close)
    }

    private fun save(name: String, bitmap: Bitmap) {
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }
}
