package com.maymoney.app.ui.feature.nativemigration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.migration.LegacyMigrationReport
import com.maymoney.app.domain.migration.LegacyMigrationStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * کارت آزمایشی مهاجرت دادهٔ WebView به Native (فقط پیش‌نمایش debug).
 * هیچ منطق مالی ندارد؛ فقط وضعیت [state] را نشان می‌دهد و درخواست‌ها را به ViewModel می‌دهد.
 */
@Composable
fun NativeMigrationScreen(
    state: NativeMigrationUiState,
    onMigrate: () -> Unit,
    onForceMigrate: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "مهاجرت داده به Native",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "دادهٔ نسخهٔ WebView فقط خوانده می‌شود و هیچ تغییری نمی‌کند. نتیجه در دیتابیس جدا ذخیره می‌شود.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            val report = state.report
            when {
                state.loading -> InfoLine("در حال خواندن وضعیت…")
                report != null -> ReportDetails(report)
                state.cleared -> InfoLine("دادهٔ Native پاک شد. دادهٔ WebView دست‌نخورده است.")
                else -> InfoLine("هنوز مهاجرتی انجام نشده است.")
            }
            state.errorMessage?.let {
                Text(
                    text = "خطا (هیچ داده‌ای نوشته نشد): $it",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.busy && !state.loading) InfoLine("در حال اجرا…")
            Button(
                onClick = onMigrate,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text(text = "انتقال داده") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { confirm = ConfirmAction.FORCE },
                    enabled = !state.busy && report != null,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(text = "انتقال دوباره") }
                OutlinedButton(
                    onClick = { confirm = ConfirmAction.CLEAR },
                    enabled = !state.busy && report != null,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(text = "پاک کردن Native") }
            }
        }
    }
    confirm?.let { action ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(text = if (action == ConfirmAction.FORCE) "انتقال دوباره" else "پاک کردن دادهٔ Native") },
            text = {
                Text(
                    text = if (action == ConfirmAction.FORCE) {
                        "دادهٔ Native پاک و دوباره از WebView منتقل می‌شود. دادهٔ WebView دست نمی‌خورد."
                    } else {
                        "فقط دادهٔ Native پاک می‌شود. دادهٔ WebView دست نمی‌خورد."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    if (action == ConfirmAction.FORCE) onForceMigrate() else onClear()
                }) { Text(text = "تأیید") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(text = "انصراف") } },
        )
    }
}

private enum class ConfirmAction { FORCE, CLEAR }

@Composable
private fun InfoLine(text: String) {
    Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ReportDetails(report: LegacyMigrationReport) {
    val status = if (report.status == LegacyMigrationStatus.MIGRATED) "انجام شد" else "قبلاً انجام شده بود"
    InfoLine("وضعیت: $status")
    InfoLine("زمان: ${fa(formatTehran(report.migratedAtMillis))}")
    InfoLine("تعداد کلیدهای منبع: ${fa(report.sourceKeyCount.toString())}")
    InfoLine("هش منبع: ${report.sourceSha256.take(16)}…")
    Text(
        text = "تعداد ردیف هر جدول",
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
    )
    report.tableCounts.toSortedMap().forEach { (table, count) ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = table, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text(text = fa(count.toString()), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (report.rawFallbackKeys.isNotEmpty()) {
        Text(
            text = "کلیدهای ذخیره‌شده به‌صورت خام: ${report.rawFallbackKeys.joinToString("، ")}",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun fa(value: String): String = Numbers.toPersianDigits(value)

private fun formatTehran(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("Asia/Tehran") }.format(Date(millis))
