package com.maymoney.app.ui.feature.transactions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LinkedCancelDialog
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.model.TransactionListIcon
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
 * رندر واقعی کنش‌های فهرست تراکنش‌ها (فاز C، C-1b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ seed9 و نام‌های مرجع موبایل WebView
 * (`tools/reference-capture/screens/transactions-actions.cjs`): کارت بازشده (`tx-expanded-fee/-corrected/-reversal/-transfer/-check`)،
 * پنجرهٔ حذف فهرست (`tx-delete-dialog`)، لغو اصلاحی 201 (`tx-cancel-dialog`)، قفل 201 (`tx-locked-notice`)، پیام با «برگرداندن»
 * (`tx-undo-toast`) و پیام ویرایش (`tx-edit-toast`)، هر کدام تیره و روشن. جزئیات کارت از [GetTransactionCardUseCase] روی seed9.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val seed by lazy {
        val text = javaClass.getResourceAsStream("/transactions/seed9-list.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }

    /** seed9 در حافظه (sqlite-jdbc زیر Robolectric بار نمی‌شود)؛ همان پرس‌وجوهای [TransactionEditRepository]. */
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
        TransactionsFormatter.card(details, HomeSettings(numberFormatRaw = "standard"))
    }

    private fun item(position: Int, title: String, kind: RecentKind, amount: String, emoji: String, fee: Boolean = false, struck: Boolean = false, reversal: String? = null, corrected: String? = null, check: String? = null) =
        TransactionListRowUi.Item(position, title, struck, kind, amount, fee, false, reversal, corrected, check, TransactionListIcon.Emoji(emoji))

    private val billRows = listOf(
        TransactionListRowUi.Day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", "۷۱,۷۴۵,۰۰۰ ریال"),
        item(6, "قبض برق", RecentKind.Expense, "− ۱,۲۰۵,۰۰۰ ریال", "🍔", fee = true),
    )
    private val taxiRows = listOf(
        TransactionListRowUi.Day("1405/09/16", "امروز، ۱۶ آذر ۱۴۰۵", "۰ ریال"),
        item(4, "برگشت تاکسی", RecentKind.Reversal, "↺ ۱۲۰,۰۰۰ ریال", "📈", reversal = "عطف به #۴"),
        item(3, "تاکسی", RecentKind.Expense, "− ۱۲۰,۰۰۰ ریال", "📉", struck = true, corrected = "۵"),
    )
    private val transferRows = listOf(
        TransactionListRowUi.Day("1405/09/16", "امروز، ۱۶ آذر ۱۴۰۵", "۰ ریال"),
        item(2, "ملی", RecentKind.Transfer, "⇄ ۲,۰۰۰,۰۰۰ ریال", "📈"),
    )
    private val checkRows = listOf(
        TransactionListRowUi.Day("1405/09/12", "پنجشنبه، ۱۲ آذر ۱۴۰۵", "−۳,۰۰۰,۰۰۰ ریال"),
        item(9, "چک اجاره", RecentKind.Expense, "− ۳,۰۰۰,۰۰۰ ریال", "🍔", check = "وضعیت چک: در جریان"),
    )

    private val base = TransactionsUiState(countText = "۱۳ سند مالی ثبت‌شده در سیستم", reversalCount = "۱")

    /** یک صحنه: ردیف‌ها، وضعیت، پیام و لمس‌ها؛ `setContent` فقط یک بار در هر آزمون صدا زده می‌شود. */
    private data class Scene(
        val rows: List<TransactionListRowUi>,
        val state: TransactionsUiState,
        val toast: TransactionToastUi? = null,
        val actions: TransactionCardActions = TransactionCardActions(),
    )

    private var scene by mutableStateOf<Scene?>(null)
    private var started = false

    private fun render(rows: List<TransactionListRowUi>, state: TransactionsUiState, toast: TransactionToastUi? = null, actions: TransactionCardActions = TransactionCardActions()) {
        scene = Scene(rows, state, toast, actions)
        if (!started) {
            started = true
            compose.setContent {
                val current = scene ?: return@setContent
                val flow = remember(current.rows) { flowOf(PagingData.from(current.rows)) }
                val items = flow.collectAsLazyPagingItems()
                Box(Modifier.fillMaxSize()) {
                    TransactionsScreen(state = current.state, rows = items, onFilter = {}, onQuery = {}, actions = current.actions)
                    // `.hn-toast`: ۸۸px بالای لبهٔ پایین.
                    current.toast?.let { TransactionToast(it, {}, {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp), progress = 0.56f) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun both(name: String, rows: List<TransactionListRowUi>, state: TransactionsUiState, toast: TransactionToastUi? = null) {
        for (theme in listOf("dark", "light")) {
            render(rows, state.copy(themeRaw = if (theme == "light") "light" else null), toast)
            save("$name-$theme")
        }
    }

    @Test
    fun expandedCardsMatchTheReference() {
        val fee = card(6)
        assertEquals("اصلاحی / برگشت وجه", fee.correctionLabel)
        assertEquals("نقدی", fee.methodLabel)
        both("tx-expanded-fee", billRows, base.copy(query = "قبض", expanded = 6, card = fee))
        compose.onNodeWithText("شماره سند:").assertExists()
        compose.onNodeWithText("#۷").assertExists()
        both("tx-expanded-corrected", taxiRows, base.copy(query = "تاکسی", expanded = 3, card = card(3)))
        compose.onNodeWithText("اصلاح‌شده در سند #۵").assertExists()
        compose.onNodeWithText("سند اصلاحی #۵").assertExists()
        both("tx-expanded-reversal", taxiRows, base.copy(query = "تاکسی", expanded = 4, card = card(4)))
        compose.onNodeWithText("لغو اصلاحی").assertExists()
        both("tx-expanded-transfer", transferRows, base.copy(query = "انتقال به ملی", expanded = 2, card = card(2)))
        both("tx-expanded-check", checkRows, base.copy(query = "چک اجاره", expanded = 9, card = card(9)))
        compose.onNodeWithText("مشخصات چک صیادی").assertExists()
    }

    @Test
    fun cardButtonsCallTheirActions() {
        var edited: Int? = null
        var deleted: Int? = null
        var focused: Int? = null
        render(taxiRows, base.copy(query = "تاکسی", expanded = 3, card = card(3)), actions = TransactionCardActions(onEdit = { edited = it }, onDelete = { deleted = it }, onFocus = { focused = it }))
        compose.onNodeWithText("ویرایش").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("حذف").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("سند اصلاحی #۵").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(3, edited)
        assertEquals(3, deleted)
        assertEquals(4, focused)
    }

    @Test
    fun dialogsAndToastsMatchTheReference() {
        val fee = card(6)
        val delete = TransactionListDeleteUi(6, "حذف سند شماره #۷", "قبض برق", "۱,۲۰۵,۰۰۰ ریال", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵")
        both("tx-delete-dialog", billRows, base.copy(query = "قبض", expanded = 6, card = fee, deleteDialog = delete))
        compose.onNodeWithText("آیا از حذف این سند اطمینان دارید؟ این عملیات مانده حساب‌ها را به‌روزرسانی خواهد کرد.").assertExists()
        val cancel = LinkedCancelDialog(
            "لغو اصلاحی؟",
            "اثر مالی سند اصلاحی برداشته می‌شود و سند اصلی دوباره به وضعیت قابل ویرایش و حذف برمی‌گردد.",
            "سند #5 · مبلغ ۱۲۰,۰۰۰ ریال · پیوست به #4",
            "تأیید لغو اصلاحی",
        )
        both("tx-cancel-dialog", taxiRows, base.copy(query = "تاکسی", expanded = 4, card = card(4), cancelDialog = cancel, cancelPosition = 4))
        val notice = LinkedDocumentNotice(
            "این سند، سند پیوست دارد",
            "تا وقتی سندهای مرتبط به سند اصلی پیوست هستند، ویرایش یا حذف سند اصلی ممکن نیست. ابتدا سندهای پیوست را لغو کنید.",
            listOf("سند اصلاحی #5"), null, 0,
        )
        both("tx-locked-notice", taxiRows, base.copy(query = "تاکسی", expanded = 3, card = card(3), notice = notice))
        val undo = TransactionToastUi(1, "سند شماره #۷ حذف شد", com.maymoney.app.domain.model.TransactionDeleteUndo(seed[6], emptyList()))
        both("tx-undo-toast", emptyList(), base.copy(countText = "۱۲ سند مالی ثبت‌شده در سیستم"), undo)
        compose.onNodeWithText("برگرداندن").assertExists()
        both("tx-edit-toast", billRows, base.copy(query = "قبض"), TransactionToastUi(2, "سند شماره #۷ با موفقیت ویرایش شد"))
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
