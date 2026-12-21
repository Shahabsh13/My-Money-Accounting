package com.maymoney.app.ui.feature.addtransaction

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.LinkedDocumentNotice
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * فاز C (C-1): فرم ویرایش سند (سربرگ «ویرایش ثبت پرداخت» با سطل حذف) با پنجرهٔ تأیید حذف، و پنجرهٔ قفل اسناد مرتبط 201؛
 * تصویرها (`edit-delete-dark.png`، `edit-notice-light.png`) در artifact `native-screenshots` برای مقایسه با مرجع WebView.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionEditScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun editFormWithDeleteConfirm() {
        val events = mutableListOf<String>()
        val state = AddTransactionUiState(
            title = "ویرایش ثبت پرداخت",
            subtitle = "ویرایش مشخصات و اقلام سند حسابداری شماره ۱۴",
            documentBadge = "سند #۱۴",
            dateRaw = "1405/09/17",
            dateLabel = "(امروز) سه\u200cشنبه ۱۷ آذر ۱۴۰۵",
            amountText = "۲۵۰،۰۰۰",
            partyName = "خوراک",
            walletName = "ملت",
            submitLabel = "ذخیره تغییرات سند #۱۴ ✓",
            editing = true,
            deleteConfirm = TransactionDeleteConfirmUi("حذف سند شماره #۱۴", "نان"),
        )
        compose.setContent {
            AddTransactionScreen(
                state = state,
                onOpenDelete = { events += "trash" },
                onConfirmDelete = { events += "confirm" },
                onDismissDelete = { events += "dismiss" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("ویرایش ثبت پرداخت").assertExists()
        compose.onNodeWithText("ذخیره تغییرات سند #۱۴ ✓").assertExists()
        compose.onNodeWithText("حذف سند شماره #۱۴").assertExists()
        compose.onNodeWithText("با تأیید، این سند به‌طور کامل حذف می‌شود و مانده حساب‌های مرتبط به‌روزرسانی خواهد شد.").assertExists()
        save("edit-delete-dark")
        compose.onNodeWithText("بازگشت به فرم").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بله، حذف شود").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("حذف کامل سند").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("dismiss", "confirm", "trash"), events)
    }

    @Test
    fun linkedDocumentNotice() {
        var closed = 0
        val notice = LinkedDocumentNotice(
            title = "این سند، سند پیوست دارد",
            message = "تا وقتی سندهای مرتبط به سند اصلی پیوست هستند، ویرایش یا حذف سند اصلی ممکن نیست. ابتدا سندهای پیوست را لغو کنید.",
            lines = listOf("سند اصلاحی #5"),
            resolutionLine = null,
            moreCount = 0,
        )
        compose.setContent { LinkedDocumentNoticeDialog(notice, "light") { closed++ } }
        compose.waitForIdle()
        compose.onNodeWithText("این سند، سند پیوست دارد").assertExists()
        compose.onNodeWithText("سند اصلاحی #5").assertExists()
        save("edit-notice-light")
        compose.onNodeWithText("متوجه شدم").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, closed)
    }
}
