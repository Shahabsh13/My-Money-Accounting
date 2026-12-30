package com.maymoney.app.nativepreview

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.ui.feature.home.HomeTaps
import com.maymoney.app.ui.feature.home.HomeViewModel

/**
 * لمس‌های خانه (۲۰۲۶-۱۲-۳۰): پنجرهٔ «موجودی نقد و بانک» و صورتحساب تمام‌صفحه روی خانه؛ لمس ردیف صورتحساب فرم ویرایش Native
 * (`onEditTransaction`) را باز می‌کند. در تابع جدا تا متد میزبان از سقف ۶۴KB دور بماند.
 */
internal fun homeTaps(vm: HomeViewModel, openEdit: (Int) -> Unit) = HomeTaps(
    openBalance = vm::openBalanceModal,
    closeBalance = vm::closeBalanceModal,
    balanceTab = vm::balanceTab,
    toggleIncludeCash = vm::toggleIncludeCash,
    openStatement = vm::openAccountStatement,
    closeStatement = vm::closeAccountStatement,
    statementSort = vm::toggleStatementSort,
    statementSummary = vm::toggleStatementSummary,
    statementRow = openEdit,
    statementPdf = vm::exportStatementPdf,
    openBreakdown = vm::openBreakdown,
    closeBreakdown = vm::closeBreakdown,
    breakdownTab = vm::breakdownTab,
    breakdownPeriod = vm::breakdownPeriod,
    breakdownRow = openEdit,
)

/**
 * «PDF / اشتراک» صورتحساب تمام‌صفحهٔ خانه (`A9`): فایل در «Downloads» (همان [ExportDownloads] برش C-9b) و متن خلاصه در
 * کلیپ‌بورد (`navigator.clipboard.writeText`؛ `navigator.share` در WebView اندروید نیست).
 */
@Composable
internal fun HomeExportEffects(vm: HomeViewModel) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    LaunchedEffect(state.statementDownload) {
        state.statementDownload?.let { ExportDownloads.save(context, it); vm.consumeStatementDownload() }
    }
    LaunchedEffect(state.statementClipboard) {
        state.statementClipboard?.let { text ->
            runCatching { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("صورتحساب", text)) }
            vm.consumeStatementClipboard()
        }
    }
}
