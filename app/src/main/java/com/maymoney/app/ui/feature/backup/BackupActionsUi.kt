package com.maymoney.app.ui.feature.backup

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.ui.components.CssGap
import com.maymoney.app.ui.components.WebFracColumn
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.cssHeight
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap

/**
 * برش پشتیبان‌گیری (نسخهٔ نصبی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸): کنش‌های پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» که میزبان به
 * [BackupViewModel] وصل می‌کند. پیش‌فرض‌ها هیچ‌کاری نمی‌کنند (آزمون‌های قدیمی بند ۷).
 */
data class BackupActionCallbacks(
    val onCopyReport: () -> Unit = {},
    val onMode: (BackupRestoreMode) -> Unit = {},
    val onMapAccount: (name: String, target: String?) -> Unit = { _, _ -> },
    val onGroup: (name: String, group: String) -> Unit = { _, _ -> },
    val onSmartMap: () -> Unit = {},
    val onCreateAll: () -> Unit = {},
    val onToggleSamples: () -> Unit = {},
    val onApply: () -> Unit = {},
    val onPinInput: (String) -> Unit = {},
    val onPinCancel: () -> Unit = {},
    val onPinSubmit: () -> Unit = {},
    val onRestoreSafety: () -> Unit = {},
    val onSafeRepair: ((key: String, name: String) -> Unit)? = null,
)

/**
 * رنگ‌های computed مرجع‌های `docs/references/backup/` (`backup-analysis-*`, `backup-rejected`, `backup-pin*`, `backup-safety`) در دو تم.
 * [Normal] وزن متن معمولی (تم روشن WebView ۴۰۰ را ۵۰۰ می‌کند).
 */
internal class BackupActionsPalette(
    val Normal: FontWeight,
    val PanelBg: Color, val PanelBorder: Color, val Divider: Color, val OkTitle: Color, val Source: Color,
    val CopyBg: Color, val CopyText: Color, val BadgeBg: Color, val BadgeText: Color,
    val StatBg: Color, val StatLabel: Color, val StatValue: Color, val StatMono: Color, val StatCount: Color,
    val ModeActiveText: Color, val ModeActiveBorder: Color, val ModeBg: Color, val ModeBorder: Color, val ModeText: Color,
    val MapBg: Color, val MapBorder: Color, val MapTitle: Color, val MapCount: Color,
    val SmartText: Color, val SmartBg: Color, val SmartBorder: Color, val AllBg: Color, val AllText: Color,
    val RowBg: Color, val RowBorder: Color, val RowName: Color, val SelectBg: Color, val SelectBorder: Color, val SelectText: Color,
    val RowLine: Color, val TypeLabel: Color, val ChipOn: Color, val ChipOffBg: Color, val ChipOffText: Color,
    val MarkBg: Color, val MarkBorder: Color,
    val SamplesBtnBg: Color, val SamplesBtnText: Color, val SamplesBg: Color, val SamplesBorder: Color, val SamplesLine: Color,
    val SampleTitle: Color, val SampleAccount: Color, val SampleAmount: Color, val Confirm: Color,
    val RejBorder: Color, val RejTitle: Color, val RejText: Color, val RejFoot: Color,
    val PinScrim: Color, val PinBg: Color, val PinBorder: Color, val PinTitle: Color, val PinSub: Color, val PinInputBg: Color,
    val PinInputBorder: Color, val PinInputText: Color, val PinError: Color, val PinCancelBg: Color, val PinCancelText: Color, val PinOk: Color,
    val SafetyText: Color, val SafetyBg: Color, val SafetyBorder: Color,
) {
    companion object {
        val Dark = BackupActionsPalette(
            Normal = FontWeight.Normal,
            PanelBg = Color(0xFF252A32), PanelBorder = Color(0x4D00BC7D), Divider = Color(0xFF46515F), OkTitle = Color(0xFF00D492),
            Source = Color(0xFFCBD5E1), CopyBg = Color(0xCC44403B), CopyText = Color(0xFFE5E7EB), BadgeBg = Color(0x2600BC7D),
            BadgeText = Color(0xFF5EE9B5), StatBg = Color(0xFF181B20), StatLabel = Color(0xFF94A3B8), StatValue = Color(0xFFE5E7EB),
            StatMono = Color(0xFFB9CBD4), StatCount = Color(0xFFE5E7EB),
            ModeActiveText = Color(0xFFE9D4FF), ModeActiveBorder = Color(0xFFAD46FF), ModeBg = Color(0xFF181B20),
            ModeBorder = Color(0xFF46515F), ModeText = Color(0xFF94A3B8),
            MapBg = Color(0xFF181B20), MapBorder = Color(0xFF46515F), MapTitle = Color(0xFFE5E7EB), MapCount = Color(0xFFE5E7EB),
            SmartText = Color(0xFF74D4FF), SmartBg = Color(0x2600A6F4), SmartBorder = Color(0x4D00A6F4), AllBg = Color(0xFF252A32),
            AllText = Color(0xFFCBD5E1), RowBg = Color(0xFF252A32), RowBorder = Color(0xFF46515F), RowName = Color(0xFFF8FAFC),
            SelectBg = Color(0xFF181B20), SelectBorder = Color(0xFF39414D), SelectText = Color(0xFFE5E7EB), RowLine = Color(0xFF39414D),
            TypeLabel = Color(0xFF94A3B8), ChipOn = Color(0xFF9810FA), ChipOffBg = Color(0xFF181B20), ChipOffText = Color(0xFF94A3B8),
            MarkBg = Color(0xFFD9EEF7), MarkBorder = Color(0x7394A3B8),
            SamplesBtnBg = Color(0xFF181B20), SamplesBtnText = Color(0xFFCBD5E1), SamplesBg = Color(0xFF181B20),
            SamplesBorder = Color(0xFF46515F), SamplesLine = Color(0xFF39414D), SampleTitle = Color(0xFFE5E7EB),
            SampleAccount = Color(0xFF94A3B8), SampleAmount = Color(0xFF00D492), Confirm = Color(0xFF009966),
            RejBorder = Color(0x66FF2056), RejTitle = Color(0xFFFFA1AD), RejText = Color(0xFFFFCCD3), RejFoot = Color(0xFF94A3B8),
            PinScrim = Color(0x73020817), PinBg = Color(0xFF181B20), PinBorder = Color(0x66FE9A00), PinTitle = Color(0xFFF8FAFC),
            PinSub = Color(0xFF94A3B8), PinInputBg = Color(0xFF181B20), PinInputBorder = Color(0xFF39414D), PinInputText = Color(0xFFF8FAFC),
            PinError = Color(0xFFFF637E), PinCancelBg = Color(0xFF252A32), PinCancelText = Color(0xFFE5E7EB), PinOk = Color(0xFFE17100),
            SafetyText = Color(0xFF009966), SafetyBg = Color(0x1A00BC7D), SafetyBorder = Color(0x6600BC7D),
        )
        val Light = BackupActionsPalette(
            Normal = FontWeight.Medium,
            PanelBg = Color(0xFFE1E8ED), PanelBorder = Color(0xFFA7F3D0), Divider = Color(0xFFC8D5DE), OkTitle = Color(0xFF065337),
            Source = Color(0xFF475569), CopyBg = Color(0xCC44403B), CopyText = Color(0xFF475569), BadgeBg = Color(0xFFE3F1EB),
            BadgeText = Color(0xFF14574A), StatBg = Color(0xFFEEF3F6), StatLabel = Color(0xFF475569), StatValue = Color(0xFF475569),
            StatMono = Color(0xFF526875), StatCount = Color(0xFF445266),
            ModeActiveText = Color(0xFF45465F), ModeActiveBorder = Color(0xFFAD46FF), ModeBg = Color(0xFFEEF3F6),
            ModeBorder = Color(0xFFC8D5DE), ModeText = Color(0xFF475569),
            MapBg = Color(0xFFEEF3F6), MapBorder = Color(0xFFC8D5DE), MapTitle = Color(0xFF475569), MapCount = Color(0xFF445266),
            SmartText = Color(0xFF26536F), SmartBg = Color(0xFFE8F1F6), SmartBorder = Color(0xFFB6CCD9), AllBg = Color(0xFFE1E8ED),
            AllText = Color(0xFF475569), RowBg = Color(0xFFE1E8ED), RowBorder = Color(0xFFC8D5DE), RowName = Color(0xFF26343E),
            SelectBg = Color(0xFFEEF3F6), SelectBorder = Color(0xFFC8D5DE), SelectText = Color(0xFF475569), RowLine = Color(0xFFC8D5DE),
            TypeLabel = Color(0xFF3F4C60), ChipOn = Color(0xFF79618F), ChipOffBg = Color(0xFFF1F5F9), ChipOffText = Color(0xFF475569),
            MarkBg = Color(0xFFE1F5FE), MarkBorder = Color(0x5994A3B8),
            SamplesBtnBg = Color(0xFFEEF3F6), SamplesBtnText = Color(0xFF445266), SamplesBg = Color(0xFFEEF3F6),
            SamplesBorder = Color(0xFFC8D5DE), SamplesLine = Color(0xFFC8D5DE), SampleTitle = Color(0xFF445266),
            SampleAccount = Color(0xFF475569), SampleAmount = Color(0xFF055D39), Confirm = Color(0xFF277C68),
            RejBorder = Color(0x66FF2056), RejTitle = Color(0xFF9B1B33), RejText = Color(0xFF574D5D), RejFoot = Color(0xFF475569),
            PinScrim = Color(0x990F172A), PinBg = Color(0xFFFFFFFF), PinBorder = Color(0xFFE2E8F0), PinTitle = Color(0xFF26343E),
            PinSub = Color(0xFF4C5A69), PinInputBg = Color(0xFFF8FAFB), PinInputBorder = Color(0xFFC3D1DB), PinInputText = Color(0xFF17212B),
            PinError = Color(0xFFAD1B34), PinCancelBg = Color(0xFFE1E8ED), PinCancelText = Color(0xFF374650), PinOk = Color(0xFFE17100),
            SafetyText = Color(0xFFFFFFFF), SafetyBg = Color(0xFFDC2626), SafetyBorder = Color(0xFF9BCFBA),
        )

        fun forTheme(themeRaw: String?): BackupActionsPalette = if (themeRaw == "light") Light else Dark
    }
}

private fun Modifier.bottomRule(color: Color): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

private fun Modifier.topRule(color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
}

/** هشدار `role="alert"` «سپر سلامت فایل: فایل انتخابی رد شد» (`ee`). */
@Composable
internal fun BackupRejectedAlert(message: String, a: BackupActionsPalette) {
    Column(Modifier.fillMaxWidth().fiscalBox(null, a.RejBorder, RoundedCornerShape(15.dp)).padding(14.125.dp)) {
        FT("سپر سلامت فایل: فایل انتخابی رد شد", 11.25f, a.RejTitle, FontWeight.Bold, 15f, maxLines = 2)
        Spacer(Modifier.height(3.75.dp))
        FT(message, 11f, a.RejText, a.Normal, 17.875f, maxLines = 4)
        Spacer(Modifier.height(3.75.dp))
        FT("اطلاعات فعلی برنامه دست‌نخورده و امن باقی ماند.", 10f, a.RejFoot, a.Normal, 13.3333f, maxLines = 2)
    }
}

private val GROUPS = listOf("bank" to "بانک", "cash" to "صندوق", "expense" to "هزینه", "income" to "درآمد")

/** پنل `data-hesabno-backup-analysis-panel` پس از تحلیل موفق. */
@Composable
internal fun BackupAnalysisPanel(ui: BackupPreviewUi, a: BackupActionsPalette, cb: BackupActionCallbacks) {
    val an = ui.preview.analysis
    val te = { n: Int -> Numbers.toPersianDigits(n.toString()) }
    Column(Modifier.fillMaxWidth().fiscalBox(a.PanelBg, a.PanelBorder, RoundedCornerShape(15.dp)).padding(16.dp)) {
        // سربرگ: عنوان و منبع، «کپی گزارش آنالیز» و «N سند».
        Row(Modifier.fillMaxWidth().bottomRule(a.Divider).padding(bottom = 10.375.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                FT("سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓", 11.25f, a.OkTitle, FontWeight.Bold, 15f, maxLines = 2)
                Spacer(Modifier.height(1.875.dp))
                FT(an.sourceTitle, 10.5f, a.Source, a.Normal, 15.75f)
            }
            Box(
                Modifier.width(70.8.dp).fiscalBox(a.CopyBg, null, RoundedCornerShape(5.625.dp))
                    .semantics { contentDescription = "کپی گزارش آنالیز" }.fiscalTap(cb.onCopyReport).padding(horizontal = 7.5.dp, vertical = 1.875.dp),
                Alignment.Center,
            ) { FT("کپی گزارش آنالیز", 10f, a.CopyText, FontWeight.Bold, 15f, maxLines = 2, align = TextAlign.Center) }
            Spacer(Modifier.width(5.625.dp))
            Box(Modifier.width(37.2.dp).fiscalBox(a.BadgeBg, null, RoundedCornerShape(5.625.dp)).padding(horizontal = 7.5.dp, vertical = 1.875.dp)) {
                FT(te(an.transactionsCount) + " سند", 10f, a.BadgeText, FontWeight.Bold, 15f, mono = true, maxLines = 2)
            }
        }
        Spacer(Modifier.height(13.125.dp))
        Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
            StatBox("حساب‌های جدید در فایل:", Modifier.weight(1f), a) {
                FT(te(ui.preview.newAccounts.size) + " حساب", 11f, a.StatValue, FontWeight.Bold, 16.5f, mono = true)
            }
            Spacer(Modifier.width(7.5.dp))
            StatBox("بازه زمانی اسناد:", Modifier.weight(1f), a) {
                Text(
                    buildAnnotatedString {
                        // برچسب تاریخ لایهٔ 105 («جمعه، ۱ آبان ۱۴۰۵») که در WebView یک span نشکن است (مرجع backup-analysis-*).
                        withStyle(SpanStyle(color = a.StatMono)) { append(WebText.nowrapDateLabel(ui.dateFromLabel.ifEmpty { Numbers.toPersianDigits(an.dateFrom.ifEmpty { "—" }) })) }
                        append(" تا ")
                        withStyle(SpanStyle(color = a.StatMono)) { append(WebText.nowrapDateLabel(ui.dateToLabel.ifEmpty { Numbers.toPersianDigits(an.dateTo.ifEmpty { "—" }) })) }
                    },
                    modifier = Modifier.webLineBox(11f, 16.5f),
                    maxLines = 3,
                    style = fiscalStyle(11f, a.StatValue, FontWeight.Bold, 16.5f, mono = true),
                )
            }
        }
        Spacer(Modifier.height(13.125.dp))
        Row(Modifier.fillMaxWidth()) {
            ModeButton("جایگزینی کامل اطلاعات", ui.mode == BackupRestoreMode.REPLACE, Modifier.weight(1f), a) { cb.onMode(BackupRestoreMode.REPLACE) }
            Spacer(Modifier.width(7.5.dp))
            ModeButton("ادغام با اطلاعات فعلی", ui.mode == BackupRestoreMode.MERGE, Modifier.weight(1f), a) { cb.onMode(BackupRestoreMode.MERGE) }
        }
        if (ui.preview.newAccounts.isNotEmpty()) {
            Spacer(Modifier.height(13.125.dp))
            MappingBox(ui, a, cb)
        }
        if (ui.preview.samples.isNotEmpty()) {
            Spacer(Modifier.height(13.125.dp))
            Row(
                Modifier.fillMaxWidth().height(27.8.dp).fiscalBox(a.SamplesBtnBg, null, RoundedCornerShape(11.25.dp))
                    .fiscalTap(cb.onToggleSamples).padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FT("مشاهده نمونه اسناد استخراج‌شده (${te(ui.preview.samples.size)} نمونه)", 11f, a.SamplesBtnText, FontWeight.Bold, 16.5f, mono = true, modifier = Modifier.weight(1f))
                FT(if (ui.samplesOpen) "▲" else "▼", 11f, a.SamplesBtnText, FontWeight.Bold, 16.5f)
            }
            if (ui.samplesOpen) {
                Spacer(Modifier.height(5.625.dp))
                Samples(ui, a)
            }
        }
        Spacer(Modifier.height(13.125.dp))
        Box(
            Modifier.fillMaxWidth().height(33.75.dp).fiscalBox(a.Confirm, null, RoundedCornerShape(11.25.dp)).fiscalTap(cb.onApply),
            Alignment.Center,
        ) {
            FT(
                if (ui.mode == BackupRestoreMode.REPLACE) "تأیید و جایگزینی کامل اطلاعات" else "تأیید و ادغام اسناد در برنامه",
                11.25f, Color.White, FontWeight.Bold, 15f,
            )
        }
    }
}

@Composable
private fun StatBox(label: String, modifier: Modifier, a: BackupActionsPalette, value: @Composable () -> Unit) {
    Column(modifier.fillMaxSize().fiscalBox(a.StatBg, null, RoundedCornerShape(11.25.dp)).padding(9.375.dp)) {
        FT(label, 10f, a.StatLabel, a.Normal, 15f)
        value()
    }
}

@Composable
private fun ModeButton(label: String, active: Boolean, modifier: Modifier, a: BackupActionsPalette, onClick: () -> Unit) {
    Box(
        modifier.height(32.dp).fiscalBox(if (active) null else a.ModeBg, if (active) a.ModeActiveBorder else a.ModeBorder, RoundedCornerShape(11.25.dp))
            .fiscalTap(onClick).padding(horizontal = 11.25.dp),
        Alignment.Center,
    ) { FT(label, 11.25f, if (active) a.ModeActiveText else a.ModeText, FontWeight.Bold, 15f, align = TextAlign.Center) }
}

@Composable
private fun MappingBox(ui: BackupPreviewUi, a: BackupActionsPalette, cb: BackupActionCallbacks) {
    val te = { n: Int -> Numbers.toPersianDigits(n.toString()) }
    Column(Modifier.fillMaxWidth().fiscalBox(a.MapBg, a.MapBorder, RoundedCornerShape(11.25.dp)).padding(12.25.dp)) {
        FT("معادل‌سازی حساب‌های فایل (${te(ui.preview.newAccounts.size)} حساب):", 11f, a.MapTitle, FontWeight.Bold, 16.5f, mono = true)
        Spacer(Modifier.height(7.5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.height(25.3.dp).fiscalBox(a.SmartBg, a.SmartBorder, RoundedCornerShape(7.5.dp)).fiscalTap(cb.onSmartMap).padding(horizontal = 9.375.dp),
                Alignment.Center,
            ) { FT("معادل‌سازی هوشمند حساب‌های مشابه", 10.5f, a.SmartText, FontWeight.Bold, 15.75f) }
            Spacer(Modifier.width(5.625.dp))
            Box(
                Modifier.height(22.5.dp).fiscalBox(a.AllBg, null, RoundedCornerShape(7.5.dp)).fiscalTap(cb.onCreateAll).padding(horizontal = 7.5.dp),
                Alignment.Center,
            ) { FT("ساخت همه", 10f, a.AllText, FontWeight.Bold, 15f) }
        }
        Spacer(Modifier.height(9.375.dp))
        // پشتهٔ کسری (درس ۳ A-1): ارتفاع CSS هر ردیف (۷۷٫۶۲۵ / ۴۸٫۵) و `space-y-2` ۷٫۵، وگرنه گرد کردن px هر جزء در ۳x
        // هر ردیف را ~۰٫۹dp بلندتر می‌کرد.
        WebFracColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()).padding(start = 1.875.dp)) {
            ui.preview.newAccounts.forEachIndexed { i, acc ->
                if (i > 0) CssGap(7.5f)
                val name = acc.name.trim()
                MapRow(ui, name, acc.group, a, cb, Modifier.cssHeight(mapRowHeight(ui.map[name].orEmpty().isEmpty())))
            }
        }
    }
}

@Composable
private fun mapRowHeight(withTypes: Boolean): Float = 8.5f + 31.5f + (if (withTypes) 5.625f + 23.5f else 0f) + 8.5f

@Composable
private fun MapRow(ui: BackupPreviewUi, name: String, fileGroup: String?, a: BackupActionsPalette, cb: BackupActionCallbacks, modifier: Modifier = Modifier) {
    val target = ui.map[name].orEmpty()
    val group = ui.groups[name] ?: fileGroup?.takeIf { it.isNotEmpty() } ?: "expense"
    WebFracColumn(
        modifier.fillMaxWidth().height(mapRowHeight(target.isEmpty()).dp).fiscalBox(a.RowBg, a.RowBorder, RoundedCornerShape(11.25.dp))
            .padding(horizontal = 8.5.dp),
    ) {
        CssGap(8.5f)
        Row(Modifier.fillMaxWidth().height(31.5.dp).cssHeight(31.5f), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                FT(name, 11f, a.RowName, FontWeight.Bold, 16.5f, modifier = Modifier.weight(1f, fill = false))
                ui.logos[name]?.let { logo ->
                    Spacer(Modifier.width(4.dp))
                    BankMark(logo, name, a)
                }
            }
            Spacer(Modifier.width(7.5.dp))
            AccountSelect(name, target, ui.preview.existingNames, a, cb, Modifier.width(168.1.dp))
        }
        if (target.isEmpty()) {
            CssGap(5.625f)
            Row(Modifier.fillMaxWidth().height(23.5.dp).cssHeight(23.5f).topRule(a.RowLine).padding(top = 4.75.dp), verticalAlignment = Alignment.CenterVertically) {
                FT("نوع حساب جدید:", 10f, a.TypeLabel, a.Normal, 15f, modifier = Modifier.weight(1f))
                GROUPS.forEachIndexed { i, (id, label) ->
                    if (i > 0) Spacer(Modifier.width(3.75.dp))
                    val on = group == id
                    Box(
                        Modifier.height(18.8.dp).fiscalBox(if (on) a.ChipOn else a.ChipOffBg, null, RoundedCornerShape(5.625.dp))
                            .fiscalTap { cb.onGroup(name, id) }.padding(horizontal = 7.5.dp),
                        Alignment.Center,
                    ) { FT(label, 10f, if (on) Color.White else a.ChipOffText, FontWeight.Bold, 15f) }
                }
            }
        }
    }
}

/** `<select>` معادل‌سازی: بسته مثل کنترل WebView (کادر ۳۱٫۵، متن ۱۳، پیکان پایین در چپ)؛ لمس فهرست گزینه‌ها را باز می‌کند. */
@Composable
private fun AccountSelect(name: String, target: String, options: List<String>, a: BackupActionsPalette, cb: BackupActionCallbacks, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    val label = if (target.isEmpty()) "+ ایجاد به‌عنوان حساب جدید" else "معادل با: $target"
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(31.5.dp).fiscalBox(a.SelectBg, a.SelectBorder, RoundedCornerShape(7.5.dp))
                .semantics { contentDescription = "معادل‌سازی $name" }.fiscalTap { open = true }.padding(horizontal = 8.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                style = fiscalStyle(13f, a.SelectText, FontWeight.Normal, 19.5f),
            )
            Spacer(Modifier.width(4.dp))
            com.maymoney.app.ui.components.LucideIcon(com.maymoney.app.ui.components.Lucide.ChevronDown, 14.dp, a.SelectText)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("+ ایجاد به‌عنوان حساب جدید") }, onClick = { open = false; cb.onMapAccount(name, null) })
            options.forEach { o -> DropdownMenuItem(text = { Text("معادل با: $o") }, onClick = { open = false; cb.onMapAccount(name, o) }) }
        }
    }
}

@Composable
private fun BankMark(logo: ByteArray, label: String, a: BackupActionsPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
    val shape = RoundedCornerShape(6.dp)
    Box(Modifier.size(18.dp).clip(shape).background(a.MarkBg).border(1.dp, a.MarkBorder, shape).padding(3.dp)) {
        if (bitmap != null) Image(bitmap, label, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun Samples(ui: BackupPreviewUi, a: BackupActionsPalette) {
    // مرجع: هر ردیف (حتی آخری؛ `last:border-0 last:pb-0` در CSS ساخته نشده) ۱۵٫۷۵ + pb ۳٫۷۵ + خط ۱ = ۲۰٫۵ و `space-y-1.5`؛
    // پشتهٔ کسری تا گرد کردن px جمع نشود.
    WebFracColumn(
        Modifier.fillMaxWidth().fiscalBox(a.SamplesBg, a.SamplesBorder, RoundedCornerShape(11.25.dp)).heightIn(max = 150.dp)
            .verticalScroll(rememberScrollState()).padding(horizontal = 10.375.dp),
    ) {
        val rows = ui.preview.samples
        CssGap(10.375f)
        rows.forEachIndexed { i, s ->
            if (i > 0) CssGap(5.625f)
            Row(
                Modifier.fillMaxWidth().height(20.5.dp).cssHeight(20.5f).bottomRule(a.SamplesLine).padding(bottom = 4.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.getOrNull(0).orEmpty()) }
                        append(" • ")
                        withStyle(SpanStyle(color = a.SampleAccount, fontWeight = a.Normal)) { append("${s.getOrNull(1)} ← ${s.getOrNull(2)}") }
                    },
                    modifier = Modifier.weight(1f).webLineBox(10.5f, 15.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = fiscalStyle(10.5f, a.SampleTitle, FontWeight.Normal, 15.75f),
                )
                Spacer(Modifier.width(7.5.dp))
                FT(BackupPreviewUi.sampleAmount(s), 10.5f, a.SampleAmount, FontWeight.Bold, 15.75f, mono = true)
            }
        }
        CssGap(10.375f)
    }
}

/** پنجرهٔ «تأیید ریست با PIN» (108 `requestResetPin`). */
@Composable
internal fun BackupPinDialog(pin: BackupPinState, a: BackupActionsPalette, cb: BackupActionCallbacks) {
    Box(Modifier.fillMaxSize().background(a.PinScrim).fiscalTap {}.padding(15.dp), Alignment.Center) {
        Column(Modifier.width(360.dp).fiscalBox(a.PinBg, a.PinBorder, RoundedCornerShape(22.5.dp)).padding(19.75.dp)) {
            FT("تأیید ریست با PIN", 15f, a.PinTitle, FontWeight.Black, 22.5f)
            Spacer(Modifier.height(3.75.dp))
            FT("برای ادامه، PIN فعال برنامه را وارد کنید.", 11.25f, a.PinSub, FontWeight.Normal, 15f)
            Spacer(Modifier.height(15.dp))
            BasicTextField(
                value = pin.entered,
                onValueChange = cb.onPinInput,
                modifier = Modifier.fillMaxWidth().height(46.3.dp).semantics { contentDescription = "PIN ریست" },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                textStyle = fiscalStyle(14f, a.PinInputText, FontWeight.Normal, 21.7778f, mono = true).copy(
                    textAlign = TextAlign.Center, letterSpacing = 0.1.em,
                ),
                cursorBrush = SolidColor(a.PinInputText),
                decorationBox = { inner ->
                    Box(
                        Modifier.fillMaxSize().fiscalBox(a.PinInputBg, a.PinInputBorder, RoundedCornerShape(11.25.dp)).padding(12.25.dp),
                        Alignment.Center,
                    ) { inner() }
                },
            )
            Spacer(Modifier.height(15.dp))
            pin.error?.let {
                FT(it, 11.25f, a.PinError, FontWeight.Bold, 15f)
                Spacer(Modifier.height(15.dp))
            }
            Row(Modifier.fillMaxWidth().height(41.3.dp)) {
                Box(
                    Modifier.weight(1f).fillMaxSize().fiscalBox(a.PinCancelBg, null, RoundedCornerShape(11.25.dp)).fiscalTap(cb.onPinCancel),
                    Alignment.Center,
                ) { FT("انصراف", 13.125f, a.PinCancelText, FontWeight.Bold, 18.75f) }
                Spacer(Modifier.width(7.5.dp))
                Box(
                    Modifier.weight(1f).fillMaxSize().fiscalBox(a.PinOk, null, RoundedCornerShape(11.25.dp)).fiscalTap(cb.onPinSubmit),
                    Alignment.Center,
                ) { FT("تأیید PIN", 13.125f, Color.White, FontWeight.Bold, 18.75f) }
            }
        }
    }
}

/** B152: دکمهٔ 205 «بازگرداندن داده‌های قبل از آخرین ریست» زیر ردیف کارت ریست (کلاس 205: `mt-2 w-full … py-2 px-3 text-xs`). */
@Composable
internal fun BackupSafetyButton(a: BackupActionsPalette, onClick: () -> Unit) {
    Box(
        Modifier.padding(top = 7.5.dp).fillMaxWidth().height(32.dp).fiscalBox(a.SafetyBg, a.SafetyBorder, RoundedCornerShape(11.25.dp))
            .fiscalTap(onClick).padding(horizontal = 11.25.dp),
        Alignment.Center,
    ) { FT(BackupStrings.SAFETY, 11.25f, a.SafetyText, FontWeight.Bold, 15f, align = TextAlign.Center) }
}

/** برچسب دکمهٔ دستگاه در حین تحلیل (`I`) با `disabled:opacity-50`. */
internal fun Modifier.analyzingAlpha(analyzing: Boolean): Modifier = if (analyzing) alpha(0.5f) else this

internal object BackupStrings {
    const val ANALYZING = "در حال آنالیز و بررسی ساختار فایل..."
    /** همان `BackupWriteRules.SAFETY_BUTTON` (متن 205). */
    const val SAFETY = "بازگرداندن داده‌های قبل از آخرین ریست"
}
