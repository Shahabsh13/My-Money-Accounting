package com.maymoney.app.ui.feature.exported

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.ExportedFileBadge
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.CssGap
import com.maymoney.app.ui.components.WebFracColumn
import com.maymoney.app.ui.components.cssHeight
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap

/**
 * صفحهٔ فقط-خواندنی «فایل‌های خروجی و بایگانی گزارش‌ها» (بند ۷-۲، `yq`) در تم تیره و روشن: سربرگ (بازگشت، عنوان، «پشتیبان‌گیری
 * و بازیابی» و «پاکسازی تمام فایل‌ها»)، زبانه‌های همه/اکسل/PDF با شمار واقعی، جست‌وجو، جعبهٔ «N فایل ذخیره‌شده»، کارت هر فایل یا
 * حالت خالی، نمایشگر ([ExportedFileViewer]) و لایهٔ تأیید پاک‌سازی. فاز C (C-9b): «ذخیره»/«ذخیره فایل» [onSave]، حذف یک قلم [onDelete]
 * و «حذف همه» [onClearAll] (پیش‌فرض‌ها همان [onUnwired] پیشین).
 */
@Composable
fun ExportedFilesScreen(
    state: ExportedFilesUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    onOpenBackup: () -> Unit = {},
    onTab: (ExportedFileTab) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onOpenViewer: (Int) -> Unit = {},
    onCloseViewer: () -> Unit = {},
    onOpenClear: () -> Unit = {},
    onCloseClear: () -> Unit = {},
    onUnwired: (ExportedFilesUnwiredAction) -> Unit = {},
    onSave: (Int) -> Unit = { onUnwired(ExportedFilesUnwiredAction.SAVE) },
    onDelete: (Int) -> Unit = { onUnwired(ExportedFilesUnwiredAction.DELETE) },
    onClearAll: () -> Unit = { onUnwired(ExportedFilesUnwiredAction.CLEAR_ALL) },
) {
    val density = LocalDensity.current
    val p = ExportedFilesPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier.fillMaxSize().background(p.Main).windowInsetsPadding(WindowInsets.statusBars)) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(top = 7.5.dp, bottom = 90.dp)) {
              // A-4: پشتهٔ کسری (`WebFracColumn`): سربرگ ۵۷٫۲۵ و کارت‌های فایل ۱۴۵٫۸۷۵ (۱۴٫۱۲۵ + ۶۷٫۸۷۵ + ۱۱٫۲۵ + ۳۸٫۵ + ۱۴٫۱۲۵) با
              // ارتفاع CSS؛ پیش‌تر هر کارت ~۰٫۲۵dp کوتاه‌تر بود (گام ۱۵۵ به‌جای ۱۵۵٫۲۵).
              WebFracColumn(Modifier.fillMaxWidth()) {
                Header(state, p, onBack, onOpenBackup, onOpenClear, Modifier.cssHeight(57.25f))
                CssGap(15f)
                Controls(state, p, onTab, onQuery)
                CssGap(15f)
                WebFracColumn(Modifier.fillMaxWidth().padding(horizontal = 11.25.dp)) {
                    if (state.items.isEmpty()) {
                        Empty(p)
                    } else {
                        state.items.forEachIndexed { i, item ->
                            if (i > 0) CssGap(9.375f)
                            FileCard(item, p, onOpenViewer, onSave, onDelete, Modifier.cssHeight(145.875f))
                        }
                    }
                }
              }
            }
            state.viewer?.let { v -> ExportedFileViewer(v, p, onCloseViewer) { onSave(v.index) } }
            if (state.clearOpen) ClearDialog(p, onCloseClear, onClearAll)
        }
    }
}

internal fun Modifier.exportedBottomLine(color: Color): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

internal fun Modifier.exportedTopLine(color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
}

@Composable
private fun Header(
    state: ExportedFilesUiState,
    p: ExportedFilesPalette,
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // `py-3 border-b`: محتوا وسط ۵۶٫۲۵ بالای خط پایین (پیش‌تر وسط کل ۵۷٫۳ ⇒ همه‌چیز ۰٫۵dp پایین).
    Row(
        modifier.fillMaxWidth().height(57.25.dp).background(p.Header).exportedBottomLine(p.Line)
            .padding(start = 15.dp, end = 15.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(33.75.dp).fiscalBox(p.BackBg, p.BackBorder, RoundedCornerShape(11.25.dp))
                .semantics { contentDescription = "بازگشت از فایل‌های خروجی" }.fiscalTap(onBack),
            Alignment.Center,
        ) { LucideIcon(Lucide.ArrowRight, 18.dp, p.BackIcon) }
        Spacer(Modifier.width(11.25.dp))
        LucideIcon(Lucide.Download, 18.dp, p.TitleIcon)
        Spacer(Modifier.width(7.5.dp))
        FT("فایل‌های خروجی و بایگانی گزارش‌ها", 15f, p.Title, FontWeight.Bold, 22.5f, modifier = Modifier.weight(1f))
        HeaderButton(Lucide.DatabaseBackup, p.PurpleBg, p.PurpleBorder, p.PurpleIcon, "پشتیبان‌گیری و بازیابی اطلاعات", onOpenBackup)
        if (state.hasAny) {
            Spacer(Modifier.width(5.625.dp))
            HeaderButton(Lucide.Trash2, p.RoseBg, p.RoseBorder, p.RoseIcon, "پاکسازی تمام فایل‌ها", onOpenClear)
        }
    }
}

@Composable
private fun HeaderButton(icon: Lucide, bg: Color, border: Color, tint: Color, label: String, onClick: () -> Unit) {
    Box(
        Modifier.height(27.25.dp).fiscalBox(bg, border, RoundedCornerShape(11.25.dp))
            .semantics { contentDescription = label }.fiscalTap(onClick).padding(horizontal = 10.375.dp),
        Alignment.Center,
    ) { LucideIcon(icon, 14.dp, tint) }
}

@Composable
private fun Controls(state: ExportedFilesUiState, p: ExportedFilesPalette, onTab: (ExportedFileTab) -> Unit, onQuery: (String) -> Unit) {
    // A-4: پشتهٔ کسری (زبانه‌ها ۳۵٫۷۵، `space-y-2` ۷٫۵، جست‌وجو ۲۹٫۲۵، `mb-3` ۱۱٫۲۵) تا جعبهٔ راهنما و فهرست مثل مرجع بنشینند.
    WebFracColumn(Modifier.fillMaxWidth().padding(horizontal = 11.25.dp)) {
        Row(
            Modifier.cssHeight(35.75f).softCard(p.isLight, RoundedCornerShape(15.dp), p.GroupBg).padding(4.75.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            TabButton(state.allLabel, null, state.tab == ExportedFileTab.ALL, p) { onTab(ExportedFileTab.ALL) }
            TabButton(state.excelLabel, Lucide.FileSpreadsheet, state.tab == ExportedFileTab.EXCEL, p) { onTab(ExportedFileTab.EXCEL) }
            TabButton(state.pdfLabel, Lucide.FileText, state.tab == ExportedFileTab.PDF, p) { onTab(ExportedFileTab.PDF) }
        }
        CssGap(7.5f)
        Box(Modifier.fillMaxWidth().height(29.25.dp).cssHeight(29.25f).fiscalBox(p.InputBg, p.InputBorder, RoundedCornerShape(11.25.dp))) {
            LucideIcon(Lucide.Search, 15.dp, p.InputIcon, modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.25.dp))
            Box(Modifier.fillMaxSize().padding(start = 34.75.dp, end = 12.25.dp), Alignment.CenterStart) {
                if (state.query.isEmpty()) FT("جستجو", 12f, p.InputIcon, FontWeight.Normal, 16f)
                BasicTextField(
                    value = state.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = fiscalStyle(12f, p.InputText, FontWeight.Normal, 16f),
                    cursorBrush = SolidColor(p.TabActive),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "جستجوی فایل‌های خروجی" },
                )
            }
        }
        CssGap(11.25f)
        // B214 (N28، UI-M8): آیکون اندازهٔ درست در کاشی ته‌رنگ، متن کوتاه دوسطری بی بریدن کنار شمارنده، و شمار فایل‌ها در تراشهٔ خودش
        // (هرگز بریده نمی‌شود). پیش‌تر آیکون ۸dp، متن سه‌سطری فشرده و «۰ فایل ذخیره‌ش…» در ستون ۴۶dp.
        Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.InfoBg).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(p.TitleIcon.copy(alpha = if (p.isLight) 0.12f else 0.16f)),
                    Alignment.Center,
                ) { LucideIcon(Lucide.HardDrive, 18.dp, p.TitleIcon) }
                Spacer(Modifier.width(10.dp))
                FT(
                    "خروجی‌های گزارش‌ها این‌جا ماندگار می‌مانند؛ هر وقت خواستید ببینید یا ذخیره کنید.",
                    11.25f, p.InfoText, FontWeight.Medium, 17f, modifier = Modifier.weight(1f), maxLines = 2,
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(p.InfoCount.copy(alpha = if (p.isLight) 0.10f else 0.12f))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.FileText, 13.dp, p.InfoCount)
                Spacer(Modifier.width(5.dp))
                FT(state.savedLabel, 11.25f, p.InfoCount, FontWeight.Bold, 16f)
            }
        }
    }
}

@Composable
private fun TabButton(label: String, icon: Lucide?, active: Boolean, p: ExportedFilesPalette, onClick: () -> Unit) {
    val color = if (active) Color.White else p.TabInactive
    Row(
        Modifier.height(26.25.dp).fiscalBox(if (active) p.TabActive else null, null, RoundedCornerShape(11.25.dp))
            .fiscalTap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            LucideIcon(icon, 14.dp, color)
            Spacer(Modifier.width(5.625.dp))
        }
        FT(label, 11.25f, color, FontWeight.Bold, 15f, mono = true)
    }
}

/** نشان نوع فایل (`text-[9.5px] px-2 py-0.5 rounded-full border`). */
@Composable
internal fun FileBadge(badge: ExportedFileBadge, p: ExportedFilesPalette) {
    val (text, colors) = when (badge) {
        ExportedFileBadge.EXCEL -> "اکسل Excel" to Triple(p.BadgeExcelText, p.BadgeExcelBg, p.BadgeExcelBorder)
        ExportedFileBadge.PDF -> "پی‌دی‌اف PDF" to Triple(p.BadgePdfText, p.BadgePdfBg, p.BadgePdfBorder)
        ExportedFileBadge.BACKUP_JSON -> "پشتیبان JSON" to Triple(p.BadgeJsonText, p.BadgeJsonBg, p.BadgeJsonBorder)
    }
    Box(Modifier.height(20.dp).fiscalBox(colors.second, colors.third, CircleShape).padding(horizontal = 8.5.dp), Alignment.Center) {
        FT(text, 9.5f, colors.first, FontWeight.Bold, 14.25f)
    }
}

@Composable
internal fun FileTile(excel: Boolean, size: Float, iconSize: Float, p: ExportedFilesPalette) {
    Box(
        Modifier.size(size.dp).fiscalBox(
            if (excel) p.TileExcelBg else p.TilePdfBg,
            if (excel) p.TileExcelBorder else p.TilePdfBorder,
            RoundedCornerShape(11.25.dp),
        ),
        Alignment.Center,
    ) { LucideIcon(if (excel) Lucide.FileSpreadsheet else Lucide.FileText, iconSize.dp, if (excel) p.Excel else p.RoseIcon) }
}

@Composable
private fun FileCard(
    item: ExportedFileUi,
    p: ExportedFilesPalette,
    onOpen: (Int) -> Unit,
    onSave: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.CardBg)
            .semantics { contentDescription = "فایل خروجی ${item.title}" }.fiscalTap { onOpen(item.index) }.padding(14.125.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            FileTile(item.excel, 41.25f, 22f, p)
            Spacer(Modifier.width(11.25.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    FT(item.title, 11.25f, p.CardTitle, FontWeight.Bold, 15f)
                    Spacer(Modifier.width(7.5.dp))
                    FileBadge(item.badge, p)
                }
                Spacer(Modifier.height(3.75.dp))
                // `<p dir="ltr" class="truncate">`: نام فایل با جهت چپ‌به‌راست (ترتیب bidi «22-09-1405_…ملی.pdf.html» مثل WebView)، چسبیده
                // به راست ستون و با «…» در انتهای راست وقتی جا نشود.
                Text(
                    text = item.filename,
                    modifier = Modifier.fillMaxWidth().webLineBox(10f, 15f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = fiscalStyle(10f, p.Meta, p.Normal, 15f, mono = true, align = TextAlign.Right).copy(textDirection = TextDirection.Ltr),
                )
                // فاصلهٔ اندازه‌گیری‌شدهٔ مرجع: پایین نام فایل ۲۸۸٫۹ ← متن ردیف زمان/حجم ۳۰۳ (۱۴٫۱؛ space-y-1 + mb + pt-0.5 و جعبهٔ truncate).
                Spacer(Modifier.height(14.1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Clock, 11.dp, p.Meta)
                    Spacer(Modifier.width(3.75.dp))
                    FT(item.createdAt, 10f, p.Meta, p.Normal, 15f, mono = true)
                    Spacer(Modifier.width(11.25.dp))
                    FT("·", 10f, p.Meta, p.Normal, 15f)
                    Spacer(Modifier.width(11.25.dp))
                    FT(item.size, 10f, p.Meta, p.Normal, 15f, mono = true)
                    item.rows?.let {
                        Spacer(Modifier.width(11.25.dp))
                        FT("·", 10f, p.Meta, p.Normal, 15f)
                        Spacer(Modifier.width(11.25.dp))
                        FT(it, 10f, p.Meta, p.Normal, 15f, mono = true)
                    }
                }
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Row(
            Modifier.fillMaxWidth().exportedTopLine(p.Divider).padding(top = 8.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.End),
        ) {
            ActionButton("مشاهده", Lucide.Eye, p.ViewBg, p.ViewBorder, p.ViewText, 28.25f) { onOpen(item.index) }
            ActionButton("ذخیره", Lucide.Download, p.SaveBg, null, p.SaveText, 26.25f) { onSave(item.index) }
            Box(
                Modifier.size(30.dp).fiscalBox(p.TrashBg, p.TrashBorder, RoundedCornerShape(11.25.dp))
                    .semantics { contentDescription = "حذف از بایگانی" }.fiscalTap { onDelete(item.index) },
                Alignment.Center,
            ) { LucideIcon(Lucide.Trash2, 14.dp, p.TrashIcon) }
        }
    }
}

@Composable
private fun ActionButton(label: String, icon: Lucide, bg: Color, border: Color?, color: Color, height: Float, onClick: () -> Unit) {
    Row(
        Modifier.height(height.dp).fiscalBox(bg, border, RoundedCornerShape(11.25.dp)).fiscalTap(onClick)
            .padding(horizontal = if (border != null) 12.25.dp else 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 14.dp, color)
        Spacer(Modifier.width(5.625.dp))
        FT(label, 11.25f, color, FontWeight.Bold, 15f)
    }
}

@Composable
private fun Empty(p: ExportedFilesPalette) {
    Column(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.EmptyBg).padding(horizontal = 16.dp, vertical = 61.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.5.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.EmptyBg), Alignment.Center) {
            LucideIcon(Lucide.Download, 28.dp, p.EmptyIcon)
        }
        Spacer(Modifier.height(11.25.dp))
        FT("هنوز فایل خروجی ذخیره نشده است", 13.125f, p.EmptyTitle, FontWeight.Bold, 18.75f, align = TextAlign.Center)
        Spacer(Modifier.height(11.25.dp))
        FT(
            "هر زمان از بخش گزارش‌ها (صورتحساب، ترازنامه، مانده حساب‌ها) خروجی اکسل یا PDF دریافت کنید، فایل آن در اینجا قرار می‌گیرد.",
            11.25f, p.EmptyText, p.Normal, 15f, maxLines = 3, align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** لایهٔ «پاک‌سازی تمام فایل‌های خروجی؟» (`max-w-sm`): آیکون هشدار، متن، «انصراف» و «حذف همه» (فقط ظاهر). */
@Composable
private fun ClearDialog(p: ExportedFilesPalette, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Box(Modifier.fillMaxSize().background(p.Scrim).fiscalTap {}.padding(15.dp), Alignment.Center) {
        Column(
            Modifier.width(360.dp).softCard(p.isLight, RoundedCornerShape(22.5.dp), p.DialogBg).padding(19.75.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(45.dp).fiscalBox(p.RoseBg, p.RoseBorder, RoundedCornerShape(15.dp)), Alignment.Center) {
                LucideIcon(Lucide.TriangleAlert, 24.dp, p.RoseIcon)
            }
            Spacer(Modifier.height(15.dp))
            FT("پاک‌سازی تمام فایل‌های خروجی؟", 13.125f, p.Title, FontWeight.Bold, 18.75f, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(3.75.dp))
            FT(
                "آیا از حذف تمامی گزارش‌ها و خروجی‌های ذخیره‌شده از این بخش مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
                11.25f, p.SubText, p.Normal, 15f, maxLines = 3, align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(22.5.dp))
            Row(Modifier.fillMaxWidth().height(33.75.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().appButtonTonal(p.CancelText, RoundedCornerShape(11.25.dp)).fiscalTap(onCancel), Alignment.Center) {
                    FT("انصراف", 11.25f, p.CancelText, FontWeight.Bold, 15f)
                }
                Spacer(Modifier.width(7.5.dp))
                Box(
                    Modifier.weight(1f).fillMaxHeight().fiscalBox(ExportedFilesPalette.Rose, null, RoundedCornerShape(11.25.dp))
                        .semantics { contentDescription = "حذف همه" }.fiscalTap(onConfirm),
                    Alignment.Center,
                ) { FT("حذف همه", 11.25f, Color.White, FontWeight.Bold, 15f) }
            }
        }
    }
}
