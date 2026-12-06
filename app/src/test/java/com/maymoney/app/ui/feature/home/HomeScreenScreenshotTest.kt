package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
            HomeSettings(currencyRaw = "rial"),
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
            HomeSettings(currencyRaw = "rial"),
            hidden = false,
        ),
        widgets = HomeWidgetConfig.parse(null).visibleWidgets(),
    )

    @Test
    fun homeDarkMatchesTheWebViewReference() {
        var hiddenToggles = 0
        var opened: HomeAction? = null
        // ComposeTestRule فقط یک setContent در هر آزمون می‌پذیرد.
        compose.setContent { HomeScreen(state = state, onToggleHidden = { hiddenToggles++ }, onAction = { opened = it }) }
        compose.onNodeWithText("درآمد این ماه").assertExists()
        compose.onNodeWithText("۲۵،۰۰۰،۰۰۰").assertExists()
        compose.onNodeWithText("یکشنبه ۱۵ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("چک سررسید نزدیک").assertExists()
        compose.onNodeWithText("نیازمند ثبت").assertExists()
        compose.onNodeWithText("طلب و بدهی اشخاص").assertExists()
        compose.onNodeWithText("۱۲،۰۰۰،۰۰۰ ریال").assertExists()
        // captureToImage در Robolectric به PixelCopy وابسته است و منتظر می‌ماند؛ نمای ریشه مستقیم روی Canvas نرم‌افزاری رسم می‌شود.
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        save("home-dark", bitmap)
        compose.onNodeWithText("دریافت").performClick()
        assertTrue(hiddenToggles == 0)
        compose.onAllNodesWithText("پیامبانک").onFirst().performClick()
        assertTrue(opened == HomeAction.PayamBank)
    }

    private fun save(name: String, bitmap: Bitmap) {
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
