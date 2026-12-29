package com.maymoney.app.ui.feature.transactions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * فهرست تراکنش‌ها با چشم روشن خانه (فاز C، C-8b2؛ `hidden:x` در `R9`) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ seed9 و نام‌های مرجع
 * موبایل WebView (`tools/reference-capture/screens/transactions-hidden.cjs`): بالای فهرست (`tx-hidden-list`)، کارت بازشدهٔ «قبض برق»
 * با کارمزد (`tx-hidden-expanded`) و پنجرهٔ حذف (`tx-hidden-delete`)، هر کدام تیره و روشن. متن‌ها از [TransactionsFormatter] با
 * `hidden = true`؛ هر آزمون یک `setContent`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionsHiddenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val seed by lazy {
        val text = javaClass.getResourceAsStream("/transactions/seed9-list.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }

    private inner class SeedRepo : TransactionEditRepository {
        override suspend fun getAt(position: Int) = seed.firstOrNull { it.position == position }
        override suspend fun getReferenceCandidates() = seed.filter { it.reversalOfDocNumber != null || it.reversedByDocNumber != null || it.extraJson != null }
        override suspend fun getByDocumentKeys(keys: List<String>) = seed.filter { it.documentNumber?.text in keys || it.id?.text in keys }
        override suspend fun replaceAt(position: Int, transaction: Transaction) = error("read-only")
        override suspend fun deleteAt(position: Int, updated: List<Transaction>) = error("read-only")
        override suspend fun getWithLegsAt(position: Int) = getAt(position)
        override suspend fun restoreDeleted(deleted: Transaction, previous: List<Transaction>) = error("read-only")
        override suspend fun cancelLinked(plan: LinkedCancelPlan) = error("read-only")
    }

    private fun card(position: Int): TransactionCardUi = runBlocking {
        val details = GetTransactionCardUseCase(
            SeedRepo(),
            TransactionExtraFields::references,
            { json -> LedgerDocumentMapper.legsFromJson(json).map { TransactionCardLeg(it.account, it.amount) } },
        )(position)!!
        TransactionsFormatter.card(details, HomeSettings(numberFormatRaw = "standard"), hidden = true)
    }

    private fun item(position: Int, title: String, kind: RecentKind, emoji: String, fee: Boolean = false, struck: Boolean = false, reversal: String? = null, corrected: String? = null, check: String? = null) =
        TransactionListRowUi.Item(
            position, title, struck, kind, TransactionsFormatter.sign(kind) + " " + TransactionsFormatter.HIDDEN_AMOUNT, fee, false, reversal, corrected, check,
            TransactionListIcon.Emoji(emoji),
        )

    private fun day(date: String, label: String, net: Long) =
        TransactionListRowUi.Day(date, label, TransactionsFormatter.dayBalance(net, HomeSettings(numberFormatRaw = "standard"), hidden = true))

    private val listRows = listOf(
        day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", 71_745_000),
        item(11, "هدیه", RecentKind.Income, "📈"),
        item(10, "نان", RecentKind.Expense, "📉"),
        item(7, "فروش", RecentKind.Income, "📈"),
        item(6, "قبض برق", RecentKind.Expense, "🍔", fee = true),
        day("1405/09/16", "امروز، ۱۶ آذر ۱۴۰۵", 0),
        item(4, "برگشت تاکسی", RecentKind.Reversal, "📈", reversal = "عطف به #۴"),
        item(3, "تاکسی", RecentKind.Expense, "📉", struck = true, corrected = "۵"),
        item(2, "ملی", RecentKind.Transfer, "📈"),
        day("1405/09/15", "دیروز، ۱۵ آذر ۱۴۰۵", -350_000),
        item(1, "ناهار", RecentKind.Expense, "🍔"),
        day("1405/09/14", "شنبه، ۱۴ آذر ۱۴۰۵", 50_000_000),
        item(0, "حقوق آذر", RecentKind.Income, "📈"),
        day("1405/09/12", "پنجشنبه، ۱۲ آذر ۱۴۰۵", -3_000_000),
        item(9, "چک اجاره", RecentKind.Expense, "🍔", check = "وضعیت چک: در جریان"),
        day("1405/09/11", "چهارشنبه، ۱۱ آذر ۱۴۰۵", -90_000_000),
        item(12, "بزرگ", RecentKind.Expense, "📉"),
        day("1405/09/10", "سه\u200cشنبه، ۱۰ آذر ۱۴۰۵", 0),
        item(8, "قرض به علی", RecentKind.Transfer, "📈"),
        day("1405/08/01", "جمعه، ۱ آبان ۱۴۰۵", -90_000),
        item(5, "خرید", RecentKind.Expense, "🍔"),
    )
    private val billRows = listOf(day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", -1_210_000), item(6, "قبض برق", RecentKind.Expense, "🍔", fee = true))

    private val base = TransactionsUiState(countText = "۱۳ سند مالی ثبت‌شده در سیستم", reversalCount = "۱")

    private data class Scene(val rows: List<TransactionListRowUi>, val state: TransactionsUiState)

    private var scene by mutableStateOf<Scene?>(null)
    private var started = false

    private fun render(rows: List<TransactionListRowUi>, state: TransactionsUiState) {
        scene = Scene(rows, state)
        if (!started) {
            started = true
            compose.setContent {
                val current = scene ?: return@setContent
                val flow = remember(current.rows) { flowOf(PagingData.from(current.rows)) }
                TransactionsScreen(state = current.state, rows = flow.collectAsLazyPagingItems(), onFilter = {}, onQuery = {})
            }
        }
        compose.waitForIdle()
    }

    private fun both(name: String, rows: List<TransactionListRowUi>, state: TransactionsUiState) {
        for (theme in listOf("dark", "light")) {
            render(rows, state.copy(themeRaw = if (theme == "light") "light" else null))
            save("$name-$theme")
        }
    }

    @Test
    fun hiddenListMatchesTheReference() {
        both("tx-hidden-list", listRows, base)
        // روزها/کارت‌های هم‌علامت چند بار دیده می‌شوند (مرجع: «+•••» روز ۱۷ و ۱۴، «+ ••••» هدیه/فروش/حقوق آذر).
        compose.onAllNodesWithText("+•••").assertCountEquals(2)
        compose.onAllNodesWithText("−•••")[0].assertExists()
        compose.onAllNodesWithText("+ ••••")[0].assertExists()
        compose.onNodeWithText("↺ ••••").assertExists()
        compose.onAllNodesWithText("ریال", substring = true).assertCountEquals(0)
    }

    @Test
    fun hiddenCardAndDeleteDialogMatchTheReference() {
        val fee = card(6)
        assertEquals("•••", fee.feeText)
        both("tx-hidden-expanded", billRows, base.copy(query = "قبض", expanded = 6, card = fee))
        compose.onNodeWithText("•••").assertExists()
        val delete = TransactionListDeleteUi(6, "حذف سند شماره #۷", "قبض برق", TransactionsFormatter.HIDDEN_AMOUNT, "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵")
        both("tx-hidden-delete", billRows, base.copy(query = "قبض", expanded = 6, card = fee, deleteDialog = delete))
        compose.onNodeWithText("••••").assertExists()
    }

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }
}
