package com.maymoney.app.nativepreview

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.ui.feature.exported.ExportedFilesViewModel
import com.maymoney.app.ui.feature.reports.BalancesViewModel
import com.maymoney.app.ui.feature.reports.StatementViewModel
import com.maymoney.app.ui.feature.reports.TrialBalanceViewModel
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import java.io.File

/**
 * فاز C (C-9b): اثرهای خروجی‌ها در میزبان پیش‌نمایش debug (بیرون از `setContent`، سقف اندازهٔ متد):
 * - خروجی اکسل/PDF «گزارش مانده ها» و «ترازنامه آزمایشی»: فایل با **نام و نوع درست** در «Downloads» (MediaStore؛ اندروید ۹ و پایین‌تر
 *   پوشهٔ Downloads خود برنامه) و پیام کوتاه اندروید (B138: WebView در APK با `HnBridge.saveBackup` نام فارسی را «_» می‌کند، نوع را
 *   `application/octet-stream` و پیام را «پشتیبان … ذخیره شد» می‌نویسد).
 * - «ذخیره»/«ذخیره فایل» بایگانی: پنجرهٔ ذخیرهٔ اندروید (SAF، `CreateDocument`) با نام پیشنهادی؛ پیام `yq` فقط پس از نوشتن موفق.
 * - پیام‌های سراسری بایگانی ([onToast]).
 * - C-9b بخش ۲، «گزارش صورتحساب»: فایل اکسل/PDF در Downloads (همان پیام) و متن خلاصهٔ «خروجی PDF و اشتراک‌گذاری» در کلیپ‌بورد
 *   (`navigator.clipboard.writeText` در WebView؛ `navigator.share` در WebView اندروید نیست).
 * `MainActivity` دست نمی‌خورد.
 */
@Composable
internal fun ExportEffects(
    balances: BalancesViewModel,
    trial: TrialBalanceViewModel,
    exported: ExportedFilesViewModel,
    statement: StatementViewModel,
    onToast: (TransactionToastUi) -> Unit,
) {
    val context = LocalContext.current
    val balState by balances.state.collectAsState()
    val trialState by trial.state.collectAsState()
    val exportedState by exported.state.collectAsState()
    val statementState by statement.state.collectAsState()
    LaunchedEffect(statementState.download) {
        statementState.download?.let { ExportDownloads.save(context, it); statement.consumeDownload() }
    }
    LaunchedEffect(statementState.clipboard) {
        statementState.clipboard?.let { text ->
            runCatching { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("صورتحساب", text)) }
            statement.consumeClipboard()
        }
    }
    LaunchedEffect(balState.download) {
        balState.download?.let { ExportDownloads.save(context, it); balances.consumeDownload() }
    }
    LaunchedEffect(trialState.download) {
        trialState.download?.let { ExportDownloads.save(context, it); trial.consumeDownload() }
    }
    LaunchedEffect(exportedState.toast?.id) {
        exportedState.toast?.let { onToast(it); exported.consumeToast() }
    }
    val request = exportedState.saveRequest
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(request?.mime ?: "*/*")) { uri: Uri? ->
        val plan = exported.state.value.saveRequest
        val ok = uri != null && plan?.bytes != null && runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(plan.bytes) } != null
        }.getOrDefault(false)
        exported.saveDone(ok)
    }
    LaunchedEffect(request) {
        if (request?.filename != null) runCatching { launcher.launch(request.filename) }.onFailure { exported.saveDone(false) }
    }
}

/** ذخیرهٔ خودکار فایل خروجی گزارش در «Downloads» (همتای دانلود `Ua` در WebView). */
internal object ExportDownloads {
    fun save(context: Context, file: ExportFile) {
        toast(context, file.filename, write(context, file))
    }

    /** نوشتن در «Downloads» (MediaStore؛ اندروید ۹ و پایین‌تر پوشهٔ Downloads خود برنامه)؛ true = نوشته شد. */
    fun write(context: Context, file: ExportFile): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.filename)
                put(MediaStore.Downloads.MIME_TYPE, file.mime.substringBefore(';'))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
            context.contentResolver.openOutputStream(uri)?.use { it.write(file.bytes) } ?: error("no stream")
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: error("no dir")
            File(dir, file.filename).writeBytes(file.bytes)
        }
    }.isSuccess

    // متن Native (بازبینی مالک): WebView «پشتیبان در Downloads ذخیره شد:\n<نام>» حتی برای گزارش.
    fun toast(context: Context, filename: String, ok: Boolean) {
        Toast.makeText(context, if (ok) "فایل در Downloads ذخیره شد:\n$filename" else "ذخیرهٔ فایل ناموفق بود", Toast.LENGTH_SHORT).show()
    }
}
