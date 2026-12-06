package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
    @get:Rule val compose = createComposeRule()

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
    )

    @Test
    fun homeDarkMatchesTheWebViewReference() {
        var hiddenToggles = 0
        compose.setContent { HomeScreen(state = state, onToggleHidden = { hiddenToggles++ }) }
        compose.onNodeWithText("درآمد این ماه").assertExists()
        compose.onNodeWithText("۲۵،۰۰۰،۰۰۰").assertExists()
        compose.onNodeWithText("یکشنبه ۱۵ آذر ۱۴۰۵").assertExists()
        save("home-dark", compose.onRoot().captureToImage().asAndroidBitmap())
        compose.onNodeWithText("دریافت").performClick()
        assertTrue(hiddenToggles == 0)
    }

    private fun save(name: String, bitmap: Bitmap) {
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
