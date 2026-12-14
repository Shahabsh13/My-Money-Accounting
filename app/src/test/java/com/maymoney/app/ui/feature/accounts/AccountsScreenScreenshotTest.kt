package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.usecase.accounts.AccountsPageRules
import java.io.File
import java.util.IdentityHashMap
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر صفحهٔ «سرفصل حساب‌ها» (۵f) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView
 * (`accounts-page-reference.json`): «اغذیه» باز با زیرمجموعهٔ سنجاق‌شده و غیرفعال و منوی ⋮ «میوه و سبزیجات» باز
 * (مثل `st-pinned-menu-child`)، و «دارایی‌ها» (فهرست ساده با «کد X»، غیرفعال و منوی ⋮)؛ هر کدام تیره و روشن. تصویرها
 * `accounts-*.png` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AccountsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val items: List<PickerAccount> by lazy {
        val text = javaClass.getResourceAsStream("/accounts/accounts-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["accounts"]!!.jsonArray.mapIndexed { i, o ->
            val account = AccountJsonMapper.fromJson(o.jsonObject, i)
            PickerAccount(account, AccountExtraFields.isExplicitRoot(account), AccountExtraFields.description(account), null)
        }
    }

    private fun state(group: String, menuName: String, theme: String?): AccountsUiState {
        val keys = IdentityHashMap<PickerAccount, Int>().apply { items.forEachIndexed { i, item -> put(item, i) } }
        val food = items.first { it.account.name == "اغذیه" && it.explicitRoot }.account.id!!
        val view = AccountsPageRules.view(items, group, "", if (group == "expense") listOf(food) else emptyList())
        val menu = items.indexOfFirst { it.account.group == group && it.account.name == menuName }
        val formatter = AccountsFormatter(AccountsPageRules::showsCode, AccountsPageRules::isDimmed)
        return formatter.state(view, { keys.getValue(it) }, "", menu, theme)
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

    private fun show(state: AccountsUiState, events: MutableList<String>) {
        compose.setContent {
            AccountsScreen(
                state = state,
                onBack = { events += "back" },
                onTab = { events += "tab:$it" },
                onSearch = { events += "search:$it" },
                onToggle = { events += "toggle:$it" },
                onMenu = { events += "menu:$it" },
                onCloseMenu = { events += "close" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun expenseTreeDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val state = state("expense", "میوه و سبزیجات", null)
        show(state, events)
        compose.onNodeWithText("سرفصل حساب‌ها").assertExists()
        compose.onNodeWithText("۹۳ سرفصل/حساب").assertExists()
        compose.onNodeWithText("سنجاق‌شده‌ها (دسترسی سریع)").assertExists()
        // «میوه و سبزیجات» غیرفعال است، پس مثل `K.active ? "غیرفعال‌سازی" : "فعال‌سازی"` در WebView گزینه «فعال‌سازی» است.
        compose.onNodeWithText("فعال‌سازی").assertExists()
        compose.onNodeWithText("غیرفعال‌سازی").assertDoesNotExist()
        compose.onNodeWithText("افزودن تفضیلی به «اغذیه» +").assertExists()
        val bitmap = capture("accounts-expense-dark.png")
        // زمینهٔ `main` (#0B111A) در گوشهٔ بالا.
        assertPixel(bitmap, 5, 5, 0xFF0B111A)

        compose.onNodeWithText("درآمدها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ویرایش").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("مسکن").performSemanticsAction(SemanticsActions.OnClick)
        val housing = state.parents.first { it.item.name == "مسکن" }.item.key
        assertEquals(listOf("tab:income", "close", "toggle:$housing"), events)
    }

    @Test
    fun expenseTreeLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("expense", "میوه و سبزیجات", "light"), events)
        compose.onNodeWithText("سرفصل حساب‌ها").assertExists()
        compose.onNodeWithText("حذف").assertExists()
        val bitmap = capture("accounts-expense-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun assetListDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("asset", "ویلا و باغ", null), events)
        compose.onNodeWithText("کد 1401").assertExists()
        capture("accounts-asset-dark.png")
        compose.onNodeWithText("حذف").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("close"), events)
    }

    @Test
    fun assetListLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("asset", "ویلا و باغ", "light"), events)
        compose.onNodeWithText("کد 1401").assertExists()
        val bitmap = capture("accounts-asset-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }
}
