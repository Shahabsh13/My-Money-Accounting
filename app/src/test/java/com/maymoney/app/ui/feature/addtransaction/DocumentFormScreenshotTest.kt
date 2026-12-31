package com.maymoney.app.ui.feature.addtransaction

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.transactions.RefundReceiptDialog
import com.maymoney.app.ui.feature.transactions.RefundReceiptDialogUi
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * فاز C (C-2): فرم سند مرکب با جعبهٔ «تراز حسابداری سند»، «گزینه‌ها و امکانات بیشتر» باز با پیوست، فرم «ثبت سند اصلاحی» و پنل
 * «برگشت وجه»، و پنجرهٔ «ویرایش مبلغ برگشت وجه» (132)؛ تصویرها (`doc-*.png`) در artifact `native-screenshots` برای مقایسه با مرجع
 * WebView. آزمون‌های `…LikeReference` همان داده‌های مرجع (`tools/reference-capture/screens/document-form.cjs`، seed9، سند #۱۴، امروز
 * دوشنبه ۱۶ آذر ۱۴۰۵، سند #۷ «قبض» برای اصلاحی) را در تم تیره و روشن با `doc-*-dark/light` و `.bounds.txt` می‌کشند.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class DocumentFormScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private val date = "(امروز) سه\u200cشنبه ۱۷ آذر ۱۴۰۵"

    private fun leg(id: String, name: String?, amount: String, placeholder: String, removable: Boolean) =
        CompoundLegUi(id, name, null, name?.let { "51" }, amount, placeholder, removable)

    @Test
    fun compoundForm() {
        val events = mutableListOf<String>()
        val state = AddTransactionUiState(
            title = "ثبت پرداخت مرکب (چندطرفه)",
            subtitle = "پرداخت همزمان از چند حساب به چند هزینه/طرف‌حساب با تراز خودکار",
            documentBadge = "سند #۱۵",
            dateLabel = date,
            submitLabel = "تکمیل و ثبت سند مرکب",
            compoundOn = true,
            compound = CompoundFormUi(
                descriptionPlaceholder = "مثلاً پرداخت کرایه و خرید همزمان از کارت و نقد",
                sections = listOf(
                    CompoundSectionUi(
                        false, "سرفصل‌های هزینه (بابت):", "جمع: ۲۵۰,۰۰۰ ریال",
                        listOf(leg("dst-1", "خوراک", "250,000", "+ انتخاب سرفصل هزینه...", false)), "افزودن سرفصل هزینه دیگر",
                    ),
                    CompoundSectionUi(
                        true, "بانک و صندوق (پرداخت از):", "جمع: ۱۰۰,۰۰۰ ریال",
                        listOf(
                            leg("src-1", "ملت", "100,000", "+ انتخاب حساب پرداخت (بانک/صندوق)...", true),
                            leg("src-2", null, "", "+ انتخاب حساب پرداخت (بانک/صندوق)...", true),
                        ),
                        "افزودن حساب پرداخت دیگر",
                    ),
                ),
                balanced = false, stripText = "اختلاف ۱۵۰,۰۰۰ ریال", stripSide = "سرفصل‌ها بیشتر",
            ),
        )
        compose.setContent {
            AddTransactionScreen(
                state = state,
                actions = DocumentFormActions(
                    onCompound = { events += "compound:$it" },
                    onAddLeg = { events += "add:$it" },
                    onLegPicker = { s, i -> events += "picker:$s:$i" },
                    onLegAmount = { s, i -> events += "amount:$s:$i" },
                ),
            )
        }
        compose.waitForIdle()
        // N19: یک نوار باریک — اختلاف و طرف بزرگ‌تر؛ جمع‌های تکراری و نشان «ناتراز» دیگر نیستند.
        compose.onNodeWithContentDescription("تراز حسابداری سند").assertExists()
        compose.onNodeWithText("اختلاف ۱۵۰,۰۰۰ ریال", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("سرفصل‌ها بیشتر", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("مجموع سرفصل‌ها:", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("مجموع بانک/صندوق:", useUnmergedTree = true).assertDoesNotExist()
        save("doc-compound-filled-dark")
        compose.onNodeWithText("افزودن حساب پرداخت دیگر").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("خوراک").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ثبت پرداخت").assertDoesNotExist()
        compose.onNodeWithText("پرداخت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("add:true", "picker:false:0", "compound:false"), events)
    }

    @Test
    fun moreOptionsWithAttachment() {
        val events = mutableListOf<String>()
        val state = AddTransactionUiState(
            documentBadge = "سند #۱۵",
            dateLabel = date,
            themeRaw = "light",
            attachment = AttachmentUi("fish.png", "data:image/png;base64,iVBORw0KGgo="),
            more = MoreOptionsUi(open = true, alwaysOpen = true, project = "ویلا", shortcutOn = true, shortcutName = "نان"),
        )
        compose.setContent {
            AddTransactionScreen(
                state = state,
                actions = DocumentFormActions(
                    onRemoveAttachment = { events += "remove" },
                    onOptionSheet = { events += "sheet:$it" },
                    onToggleShortcut = { events += "shortcut" },
                ),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("همیشه در حالت گزینه‌های بیشتر نمایش داده شود").assertExists()
        compose.onNodeWithText("ویلا").assertExists()
        compose.onNodeWithText("بدون انتساب (مشترک)").assertExists()
        compose.onNodeWithText("برای مشاهده تصویر بزرگ کلیک کنید").assertExists()
        save("doc-more-attachment-light")
        compose.onNodeWithText("حذف").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بدون انتساب (مشترک)").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("remove", "sheet:member"), events)
    }

    @Test
    fun projectSheet() {
        var chosen: String? = null
        val state = AddTransactionUiState(
            dateLabel = date,
            more = MoreOptionsUi(open = true, project = "ویلا", sheet = "project", projects = listOf("ویلا", "دفتر")),
        )
        compose.setContent { AddTransactionScreen(state = state, actions = DocumentFormActions(onChooseOption = { chosen = it })) }
        compose.waitForIdle()
        compose.onNodeWithText("انتخاب پروژه").assertExists()
        save("doc-project-sheet-items-dark")
        compose.onNodeWithText("دفتر").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("دفتر", chosen)
    }

    private fun correctionState(refund: Boolean, theme: String?) = AddTransactionUiState(
        title = "ثبت سند اصلاحی",
        subtitle = "اصلاح و خنثی‌سازی اقلام سند حسابداری شماره ۴",
        documentBadge = "سند #۱۵",
        dateLabel = date,
        amountText = "۲۵۰,۰۰۰",
        partyName = "خوراک",
        walletName = "ملت",
        submitLabel = "ثبت نهایی سند اصلاحیه #۴ ✓",
        editing = true,
        themeRaw = theme,
        correction = CorrectionFormUi(
            reversalBadge = "عطف به سند #۴",
            noticeText = "این سند به عنوان سند اصلاحی برای سند شماره #۴ صادر می‌شود. مبالغ و گردش‌های مالی به صورت خودکار خنثی و در دفاتر تعدیل خواهند شد.",
            showTabs = true, correctionEnabled = true, refundEnabled = true, refundMode = refund, locked = !refund,
            referenceText = "مرتبط با سند پرداختی #4", amountText = if (refund) "۱۰۰,۰۰۰" else "", remainingText = "۲۵۰,۰۰۰ ریال",
            accountName = "ملت", description = "",
        ),
    )

    @Test
    fun correctionForm() {
        val events = mutableListOf<String>()
        compose.setContent { AddTransactionScreen(state = correctionState(false, null), actions = DocumentFormActions(onCorrectionMode = { events += "refund:$it" })) }
        compose.waitForIdle()
        compose.onNodeWithText("عطف به سند #۴").assertExists()
        compose.onNodeWithText("سند اصلاحی").assertExists()
        compose.onNodeWithText("ثبت نهایی سند اصلاحیه #۴ ✓").assertExists()
        save("doc-correction-expense-dark")
        compose.onNodeWithText("برگشت وجه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("refund:true"), events)
    }

    @Test
    fun refundPanel() {
        val events = mutableListOf<String>()
        compose.setContent {
            AddTransactionScreen(
                state = correctionState(true, "light"),
                actions = DocumentFormActions(onRefundAmount = { events += "amount" }, onSaveRefund = { events += "save" }),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("مرتبط با سند پرداختی #4").assertExists()
        compose.onNodeWithText("۲۵۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("ثبت نهایی سند اصلاحیه #۴ ✓").assertDoesNotExist()
        save("doc-refund-amount-light")
        compose.onNodeWithContentDescription("مبلغ برگشتی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ثبت برگشت وجه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("amount", "save"), events)
    }

    @Test
    fun refundReceiptDialog() {
        val events = mutableListOf<String>()
        val ui = RefundReceiptDialogUi("ویرایش مبلغ برگشت وجه", "مرتبط با سند پرداختی #4", "ملت", "۱۵۰,۰۰۰ ریال", "100000")
        compose.setContent { RefundReceiptDialog(ui, null, { events += "amount" }, { events += "save" }, { events += "close" }) }
        compose.waitForIdle()
        compose.onNodeWithText("ویرایش مبلغ برگشت وجه").assertExists()
        compose.onNodeWithText("واریز به حساب پرداخت اصلی").assertExists()
        save("doc-refund-receipt-dark")
        compose.onNodeWithText("ثبت واریزی برگشت وجه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("save", "close"), events)
    }

    // ——— همان داده‌های مرجع WebView (تیره و روشن) ———

    private val shown = mutableStateOf<AddTransactionUiState?>(null)

    /** `setContent` فقط یک‌بار در هر آزمون؛ تم دوم از راه [shown]. */
    private fun show(state: AddTransactionUiState) {
        val first = shown.value == null
        shown.value = state
        if (first) compose.setContent { val current by shown; current?.let { AddTransactionScreen(state = it) } }
        compose.waitForIdle()
    }

    private val themes = listOf(null to "dark", "light" to "light")
    private val refDate = "(امروز) دوشنبه ۱۶ آذر ۱۴۰۵"

    private fun refCompound(theme: String?) = AddTransactionUiState(
        title = "ثبت پرداخت مرکب (چندطرفه)",
        subtitle = "پرداخت همزمان از چند حساب به چند هزینه/طرف‌حساب با تراز خودکار",
        documentBadge = "سند #۱۴",
        dateLabel = refDate,
        submitLabel = "تکمیل و ثبت سند مرکب",
        themeRaw = theme,
        compoundOn = true,
        compound = CompoundFormUi(
            descriptionPlaceholder = "مثلاً پرداخت کرایه و خرید همزمان از کارت و نقد",
            sections = listOf(
                CompoundSectionUi(false, "سرفصل‌های هزینه (بابت):", "جمع: ۰ ریال", listOf(leg("dst-1", null, "", "+ انتخاب سرفصل هزینه...", false)), "افزودن سرفصل هزینه دیگر"),
                CompoundSectionUi(true, "بانک و صندوق (پرداخت از):", "جمع: ۰ ریال", listOf(leg("src-1", null, "", "+ انتخاب حساب پرداخت (بانک/صندوق)...", false)), "افزودن حساب پرداخت دیگر"),
            ),
            balanced = false, stripText = "ناتراز", stripSide = null,
        ),
    )

    @Test
    fun compoundLikeReference() {
        for ((theme, suffix) in themes) {
            show(refCompound(theme))
            compose.onNodeWithContentDescription("تراز حسابداری سند").assertExists()
            compose.onNodeWithText("ناتراز", useUnmergedTree = true).assertExists()
            save("doc-compound-$suffix")
        }
    }

    @Test
    fun moreOptionsLikeReference() {
        for ((theme, suffix) in themes) {
            show(AddTransactionUiState(documentBadge = "سند #۱۴", dateLabel = refDate, themeRaw = theme, more = MoreOptionsUi(open = true)))
            compose.onNodeWithText("بدون پروژه").assertExists()
            compose.onNodeWithText("ذخیره به عنوان میانبر در داشبورد").performScrollTo()
            compose.waitForIdle()
            save("doc-more-$suffix")
        }
    }

    @Test
    fun projectSheetLikeReference() {
        for ((theme, suffix) in themes) {
            show(AddTransactionUiState(documentBadge = "سند #۱۴", dateLabel = refDate, themeRaw = theme, more = MoreOptionsUi(open = true, sheet = "project")))
            // 087: فهرست بی پروژه «هنوز پروژه‌ای تعریف نشده است.» دارد.
            compose.onNodeWithText("هنوز پروژه‌ای تعریف نشده است.").assertExists()
            save("doc-project-sheet-$suffix")
        }
    }

    private fun refCorrection(refund: Boolean, theme: String?) = AddTransactionUiState(
        type = "income",
        title = "ثبت سند اصلاحی",
        subtitle = "اصلاح و خنثی‌سازی اقلام سند حسابداری شماره ۷",
        documentBadge = "سند #۱۴",
        dateLabel = refDate,
        amountText = AddTransactionFormatter.amount("1200000", null),
        partyLabel = "دریافت از:",
        walletLabel = "به حساب:",
        partyName = "خوراک",
        partyPicture = "🍔",
        walletName = "صندوق",
        feeApplies = false,
        submitLabel = "ثبت نهایی سند اصلاحیه #۷ ✓",
        editing = true,
        themeRaw = theme,
        compoundLabel = "دریافت مرکب",
        correction = CorrectionFormUi(
            reversalBadge = "عطف به سند #۷",
            noticeText = "این سند به عنوان سند اصلاحی برای سند شماره #۷ صادر می‌شود. مبالغ و گردش‌های مالی به صورت خودکار خنثی و در دفاتر تعدیل خواهند شد.",
            showTabs = true, correctionEnabled = true, refundEnabled = true, refundMode = refund, locked = !refund,
            referenceText = "مرتبط با سند پرداختی #7", amountText = "", remainingText = "۱,۲۰۰,۰۰۰ ریال", accountName = "صندوق", description = "",
        ),
    )

    @Test
    fun correctionLikeReference() {
        for ((theme, suffix) in themes) {
            show(refCorrection(false, theme))
            compose.onNodeWithText("عطف به سند #۷").assertExists()
            save("doc-correction-$suffix")
        }
    }

    @Test
    fun refundLikeReference() {
        for ((theme, suffix) in themes) {
            show(refCorrection(true, theme))
            compose.onNodeWithText("مسیر حساب‌ها").assertExists()
            compose.onNodeWithText("مبلغ برگشتی را وارد کنید").assertExists()
            save("doc-refund-$suffix")
        }
    }
}
