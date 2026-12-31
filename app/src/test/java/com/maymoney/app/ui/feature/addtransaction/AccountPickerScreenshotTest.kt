package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر انتخابگر درختی حساب (۵ه-۱) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با همان وضعیت مرجع WebView (`pk-selected-dark`:
 * «پرداخت به:»، سنجاق‌شدهٔ «میوه و سبزیجات» انتخاب‌شده، «اغذیه» باز)؛ تصویر `add-picker-dark.png` در
 * `app/build/home-screenshots`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AccountPickerScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun item(key: Int, name: String, picture: String, selected: Boolean = false, pinned: Boolean = false) =
        PickerItemUi(key, name, picture, null, selected, pinned)

    private fun referenceState(): AccountPickerUiState {
        val fruit = item(3, "میوه و سبزیجات", "🍏", selected = true, pinned = true)
        val children = listOf(
            item(2, "خرید روزانه و سوپرمارکت", "🛒"), fruit, item(4, "گوشت و پروتئین", "🥩"), item(5, "نان و شیرینی", "🥐"),
            item(6, "رستوران و فست‌فود", "🍕"), item(7, "کافه و نوشیدنی", "☕"),
        )
        val picker = AccountPickerUiState(
            title = "پرداخت به:",
            tabs = listOf(
                PickerTabUi("expense", "هزینه‌ها", "TrendingDown", true), PickerTabUi("person", "اشخاص", "Users", false),
                PickerTabUi("asset", "دارایی‌ها", "Gem", false), PickerTabUi("liability", "بدهی‌ها", "HandCoins", false),
                PickerTabUi("equity", "سرمایه", "BadgeDollarSign", false),
            ),
            query = "",
            countText = "۹۲ سرفصل/حساب",
            pinnedCountText = "۱ / ۱۵",
            pinned = listOf(fruit),
            hierarchical = true,
            parents = listOf(
                PickerParentUi(item(1, "اغذیه", "🍲"), 6, true, children, false),
                PickerParentUi(item(8, "مسکن", "🏠"), 5, false, emptyList(), false),
                PickerParentUi(item(14, "البسه و پوشاک", "👕"), 4, false, emptyList(), false),
                PickerParentUi(item(30, "سرفصل بی‌زیرمجموعه", ""), 0, true, emptyList(), false),
            ),
            flat = emptyList(),
            groupLabel = "هزینه‌ها",
        )
        return picker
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

    @Test
    fun treePickerMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val picker = referenceState()
        compose.setContent {
            AccountPickerSheet(
                state = picker,
                onTab = { events += "tab:$it" },
                onSearch = { events += "search:$it" },
                onToggle = { events += "toggle:$it" },
                onChoose = { events += "choose:$it" },
                onDismiss = { events += "close" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("پرداخت به:").assertExists()
        compose.onNodeWithText("۹۲ سرفصل/حساب").assertExists()
        compose.onNodeWithText("سنجاق‌شده‌ها (دسترسی سریع)").assertExists()
        compose.onNodeWithText("تفصیلی ۶").assertExists()
        compose.onNodeWithText("(فاقد حساب تفصیلی)").assertExists()
        compose.onNodeWithText("افزودن زیرمجموعه جدید به «اغذیه» +").assertExists()
        val bitmap = capture("add-picker-dark.png")
        // زمینهٔ انتخابگر (#181B20) در حاشیهٔ راست سربرگ.
        assertPixel(bitmap, 390, 5, 0xFF181B20)
        // A-3: جعبهٔ تصویر سرگروه «اغذیه» (`bg-stone-700/60` روی سربرگ) = پیکسل مرجع WebView موبایل (55,54,55).
        assertPixel(bitmap, 295, 300, 0xFF373637)

        compose.onNodeWithText("اشخاص").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("مسکن").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("گوشت و پروتئین").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("tab:person", "toggle:8", "choose:4"), events)
    }

    /**
     * ۵ه-۳د: همان وضعیت در تم روشن (`pk-selected-light`)؛ تصویر `add-picker-light.png`. زمینهٔ سربرگ `#EEF3F6`، نوار
     * شمارنده `#F1F5F9` و زبانهٔ فعال `#2B8A73` مثل WebView روشن؛ رفتار لمس‌ها مثل تم تیره.
     */
    @Test
    fun treePickerLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val picker = referenceState()
        compose.setContent {
            AccountPickerSheet(
                state = picker,
                onTab = { events += "tab:$it" },
                onSearch = { events += "search:$it" },
                onToggle = { events += "toggle:$it" },
                onChoose = { events += "choose:$it" },
                onDismiss = { events += "close" },
                palette = AccountPickerPalette.forTheme("light"),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("پرداخت به:").assertExists()
        compose.onNodeWithText("(فاقد حساب تفصیلی)").assertExists()
        compose.onNodeWithText("+ ایجاد اولین حساب تفصیلی").assertExists()
        val bitmap = capture("add-picker-light.png")
        assertPixel(bitmap, 390, 5, 0xFFEEF3F6)
        // A-3 (پیگیری A-2): جعبهٔ تصویر سرگروه «اغذیه» در روشن با پیکسل مرجع WebView موبایل سنجیده شد: #E2E8F0 روی
        // سربرگ #E1E8ED، دقیقاً همان `PictureBox`/`Card` پالت؛ این دو قفل نمی‌گذارند رنگ جعبه از مرجع دور شود.
        assertPixel(bitmap, 295, 300, 0xFFE2E8F0)
        // UI-M5: سطح کارت سرگروه در روشن سفید با سایهٔ نرم (جعبهٔ تصویر همان مرجع).
        assertPixel(bitmap, 285, 300, 0xFFFFFFFF)

        compose.onNodeWithText("دارایی‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اغذیه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("نان و شیرینی").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("tab:asset", "toggle:1", "choose:5"), events)
    }
}
