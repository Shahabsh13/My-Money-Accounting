package com.maymoney.app.ui.feature.payambank

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.maymoney.app.domain.model.BankSmsCard
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageView
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.permissions.SmsGuideText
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
 * نمونهٔ طراحی ۸ (UI-M8) صندوق «پیام بانک» روی JVM (Robolectric، ۳۹۳×۸۷۳dp): B207/N26 (نام حساب و بانک بلند دکمه‌ها را نمی‌فشارد و
 * از انتها «…» می‌شود)، تراشهٔ نوع، «متن پیامک» جمع‌شده، ردیف «دریافت از گوشی» + سطل (B209) و پیوند «شمارهٔ فرستندهٔ بانک» (A6).
 * تصویرها `payambank-m8-{dark,light}.png` در `app/build/home-screenshots`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class PayambankUiM8Test {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val longAccount = "حساب جاری بانک ملت شعبهٔ میدان انقلاب اسلامی — کارت حقوق و دستمزد ماهانه"
    private val raw = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال"

    private fun card(position: Int, income: Boolean, account: String?, bank: String) = BankSmsCard(
        key = "k$position", bankName = bank, receivedLabel = "امروز، ۱۰ دی ۱۴۰۵", isIncome = income, neutral = false,
        incomeSelected = income, expenseSelected = !income, amountText = if (income) "+۶۵,۰۰۰,۰۰۰" else "-۱,۴۵۰,۰۰۰",
        balanceText = "مانده: ۲۵,۸۰۰,۰۰۰", rawText = raw + position, registered = false, accountName = account, position = position,
    )

    private fun state(theme: String?) = PayambankUiState(
        loaded = true,
        themeRaw = theme,
        view = BankSmsPageView(
            pendingCount = 2, totalCount = 2, filter = BankSmsFilter.ALL, query = "",
            cards = listOf(
                card(0, income = false, account = longAccount, bank = "بانک قرض‌الحسنه مهر ایران — شعبهٔ مرکزی تهران با نام بسیار بلند"),
                card(1, income = true, account = null, bank = "بانک ملی"),
            ),
        ),
        pendingText = "۲",
    )

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun run(theme: String?, suffix: String) {
        val events = mutableListOf<String>()
        compose.setContent {
            PayambankScreen(
                state = state(theme),
                onBack = {},
                onUnwired = { events += "fetch" },
                onSenderSetup = { events += "sender" },
                actions = PayambankActions(
                    onType = { pos, type -> events += "type:$pos:$type" },
                    onClear = { events += "clear" },
                    onDelete = { events += "delete:$it" },
                    onRegister = { events += "register:$it" },
                ),
            )
        }
        compose.waitForIdle()
        capture("payambank-m8-$suffix.png")
        // B207 (N26): «ثبت تراکنش» کمینهٔ پهنا را نگه می‌دارد و سطل دیده می‌شود، هرچند نام حساب بسیار بلند است.
        val register = compose.onAllNodesWithText("ثبت تراکنش")[0].getUnclippedBoundsInRoot()
        assertTrue("register ${register.width}", register.width >= 117.dp)
        val trash = compose.onAllNodesWithContentDescription("حذف پیامک")[0].getUnclippedBoundsInRoot()
        assertTrue("trash ${trash.width}", trash.width >= 33.dp)
        val account = compose.onNodeWithText(longAccount, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("account row stays inside the card: ${account.left}", account.left >= 15.dp)
        // متن خام تا «متن پیامک» بسته است.
        compose.onNodeWithText(raw + "0").assertDoesNotExist()
        compose.onAllNodesWithText("متن پیامک")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(raw + "0").assertExists()
        capture("payambank-m8-raw-$suffix.png")
        // «برداشت» اول = زبانهٔ فیلتر بالای ثابت، دوم = تراشهٔ نوع کارت اول.
        compose.onAllNodesWithText("برداشت")[1].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("دریافت از گوشی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("پاک‌سازی همهٔ پیامک‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(SmsGuideText.SENDER).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("type:0:income", "fetch", "clear", "sender"), events)
    }

    @Test fun cardsDark() = run(null, "dark")

    @Test fun cardsLight() = run("light", "light")
}
