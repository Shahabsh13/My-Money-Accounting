package com.maymoney.app.ui.feature.more

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.domain.usecase.more.MorePageRules
import com.maymoney.app.ui.feature.home.HomeAction
import java.io.File
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر صفحهٔ «بیشتر» (۵g) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با پروفایل پیش‌فرض مثل مرجع WebView
 * (`more-dark.png`/`more-light.png` در `work/ref-5g`)؛ تصویرها `more-dark.png` و `more-light.png` در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class MoreScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun state(theme: String?): MoreUiState {
        val profile = UserProfileJsonMapper.fromJson(JsonObject(emptyMap()))
        return MoreFormatter.state(MorePageRules.view(profile, null, null), theme)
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

    private fun show(state: MoreUiState, events: MutableList<String>) {
        compose.setContent {
            MoreScreen(
                state = state,
                onItem = { events += "item:$it" },
                onProfile = { events += "profile" },
                onAction = { events += "action:$it" },
                onHome = { events += "home" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun moreDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null), events)
        compose.onNodeWithText("بیشتر و امکانات").assertExists()
        compose.onNodeWithText("کاربر").assertExists()
        compose.onNodeWithText("سیستم جامع حسابداری شخصی و کسب‌وکار").assertExists()
        compose.onNodeWithText("مدیریت مالی").assertExists()
        compose.onNodeWithText("ابزارهای کاربردی").assertExists()
        val bitmap = capture("more-dark.png")
        // زمینهٔ `main` (#0B111A) در گوشهٔ بالا؛ N22 (UI-M6): کارت دربرگیرندهٔ فهرست (#202833) برداشته شد، پس کنار سرتیتر هم زمینهٔ صفحه است (مثل روشن).
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        assertPixel(bitmap, 30, 156, 0xFF0B111A)

        compose.onNodeWithText("سرفصل حساب‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("چک‌ها و اسناد صیادی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("کاربر").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تراکنش‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("خانه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("item:accounts", "item:checks", "profile", "action:${HomeAction.TabTransactions}", "home"), events)
    }

    @Test
    fun moreLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("light"), events)
        compose.onNodeWithText("بیشتر و امکانات").assertExists()
        compose.onNodeWithText("مدیریت مالی").assertExists()
        val bitmap = capture("more-light.png")
        // زمینهٔ `main` (#DFE8EE)؛ در تم روشن کارت دربرگیرنده نیست، پس کنار سرتیتر هم زمینهٔ صفحه است.
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
        assertPixel(bitmap, 30, 156, 0xFFDFE8EE)
        compose.onNodeWithText("پشتیبان‌گیری و بازیابی داده‌ها").assertExists()
    }
}
