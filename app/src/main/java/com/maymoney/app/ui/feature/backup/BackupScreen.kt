package com.maymoney.app.ui.feature.backup

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalTap

/**
 * پنجرهٔ تمام‌صفحهٔ فقط-خواندنی «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷-۲، `vq` + لایه‌های 078) در تم تیره و روشن: سربرگ (آیکون،
 * عنوان، دکمهٔ «فایل‌های خروجی» و بستن)، دو زبانه، زبانهٔ پشتیبان‌گیری (آخرین پشتیبان و «N سند فعال»، گوگل درایو، JSON، اکسل،
 * ریست برنامه)، زبانهٔ بازیابی (کارت پشتیبان JSON/اکسل، بازیابی از درایو، فایل دستگاه)، کارت ثابت «بررسی سلامت داده‌ها» و لایهٔ هشدار ریست.
 * «بررسی سلامت داده‌ها» فقط می‌خواند و شمارش می‌کند؛ هر دکمهٔ نوشتنی/اتصالی فقط [onUnwired] را صدا می‌زند (فاز ج).
 */
@Composable
fun BackupScreen(
    state: BackupUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    onOpenExportedFiles: () -> Unit = {},
    onTab: (BackupTab) -> Unit = {},
    onHealthCheck: () -> Unit = {},
    onOpenReset: () -> Unit = {},
    onCloseReset: () -> Unit = {},
    onUnwired: (BackupUnwiredAction) -> Unit = {},
    actions: BackupActionCallbacks = BackupActionCallbacks(),
) {
    val density = LocalDensity.current
    val p = BackupPalette.forTheme(state.themeRaw)
    val a = BackupActionsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier.fillMaxSize().background(p.Page).windowInsetsPadding(WindowInsets.statusBars)) {
            Column(Modifier.fillMaxSize()) {
                Header(p, onOpenExportedFiles, onClose)
                Tabs(state.tab, p, onTab)
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(18.75.dp),
                ) {
                    if (state.tab == BackupTab.BACKUP) {
                        BackupTabContent(state, p, onOpenReset, onUnwired, a, actions)
                    } else {
                        RestoreTabContent(state, p, onUnwired, a, actions)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HealthCard(state, p, onHealthCheck, onUnwired, actions)
            }
            if (state.resetOpen) ResetDialog(p, onCloseReset, onUnwired)
            state.pin?.let { BackupPinDialog(it, a, actions) }
        }
    }
}

private fun Modifier.bottomLine(color: Color): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

private fun Modifier.topLine(color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
}

@Composable
private fun Header(p: BackupPalette, onOpenExportedFiles: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(61.dp).bottomLine(p.Line).padding(horizontal = 18.75.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(33.75.dp).fiscalBox(p.PurpleBoxBg, p.PurpleBoxBorderHeader, RoundedCornerShape(11.25.dp)), Alignment.Center) {
            LucideIcon(Lucide.DatabaseBackup, 19.dp, p.PurpleIcon)
        }
        Spacer(Modifier.width(11.25.dp))
        FT("پشتیبان‌گیری و بازیابی داده‌ها", 13.125f, p.Title, FontWeight.Bold, 18.75f, modifier = Modifier.weight(1f))
        Box(
            Modifier.height(26.25.dp).fiscalBox(p.ExpBtnBg, p.ExpBtnBorder, RoundedCornerShape(11.25.dp))
                .semantics { contentDescription = "فایل‌های خروجی" }.fiscalTap(onOpenExportedFiles).padding(horizontal = 10.375.dp),
            Alignment.Center,
        ) { LucideIcon(Lucide.FolderArchive, 13.dp, p.EmIcon) }
        Spacer(Modifier.width(5.625.dp))
        Box(
            Modifier.size(29.25.dp).fiscalBox(p.CloseBg, null, RoundedCornerShape(11.25.dp))
                .semantics { contentDescription = "بستن پشتیبان‌گیری" }.fiscalTap(onClose),
            Alignment.Center,
        ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
    }
}

@Composable
private fun Tabs(tab: BackupTab, p: BackupPalette, onTab: (BackupTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.3.dp).bottomLine(p.Line).padding(start = 18.75.dp, end = 18.75.dp, top = 11.25.dp, bottom = 4.75.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabButton("پشتیبان‌گیری", Lucide.Download, tab == BackupTab.BACKUP, p) { onTab(BackupTab.BACKUP) }
        Spacer(Modifier.width(7.5.dp))
        TabButton("بازیابی اطلاعات", Lucide.Upload, tab == BackupTab.RESTORE, p) { onTab(BackupTab.RESTORE) }
    }
}

@Composable
private fun TabButton(label: String, icon: Lucide, active: Boolean, p: BackupPalette, onClick: () -> Unit) {
    val color = if (active) Color.White else p.TabInactive
    Row(
        Modifier.height(26.25.dp).fiscalBox(if (active) p.TabActiveBg else null, null, RoundedCornerShape(11.25.dp))
            .fiscalTap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 13.dp, color)
        Spacer(Modifier.width(5.625.dp))
        FT(label, 11.25f, color, FontWeight.Bold, 15f)
    }
}

@Composable
private fun Card(bg: Color, border: Color, padding: Float, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().fiscalBox(bg, border, RoundedCornerShape(15.dp)).padding((padding + 1f).dp), content = content)
}

/** دکمهٔ پهن رنگی (۳۳٫۸ ارتفاع، گوشهٔ ۱۱٫۲۵، آیکون ۱۴ + فاصلهٔ ۷٫۵ + متن ۱۱٫۲۵/۷۰۰). */
@Composable
private fun WideButton(label: String, icon: Lucide, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(33.75.dp).appButtonSurface(bg, RoundedCornerShape(11.25.dp)).fiscalTap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        LucideIcon(icon, 14.dp, Color.White)
        Spacer(Modifier.width(7.5.dp))
        FT(label, 11.25f, Color.White, FontWeight.Bold, 15f)
    }
}

@Composable
private fun IconBox(icon: Lucide, size: Float, iconSize: Float, bg: Color, border: Color?, tint: Color) {
    Box(Modifier.size(size.dp).fiscalBox(bg, border, RoundedCornerShape(11.25.dp)), Alignment.Center) { LucideIcon(icon, iconSize.dp, tint) }
}

/** عنوان ۱۱٫۲۵/۷۰۰ و توضیح ۱۰٫۵/۱۷٫۰۶ کارت‌های پشتیبان‌گیری. */
@Composable
private fun CardTexts(title: String, desc: @Composable () -> Unit, p: BackupPalette, modifier: Modifier) {
    Column(modifier) {
        FT(title, 11.25f, p.CardTitle, FontWeight.Bold, 15f, maxLines = 2)
        Spacer(Modifier.height(1.875.dp))
        desc()
    }
}

@Composable
private fun BackupTabContent(
    state: BackupUiState,
    p: BackupPalette,
    onOpenReset: () -> Unit,
    onUnwired: (BackupUnwiredAction) -> Unit,
    a: BackupActionsPalette,
    actions: BackupActionCallbacks,
) {
    // آخرین پشتیبان‌گیری کامل + «N سند فعال».
    Card(p.CardBg, p.CardBorderSoft, 13.125f) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Clock, 16.dp, p.Sky)
            Spacer(Modifier.width(9.375.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.height(22.5.dp), Alignment.CenterStart) { FT("آخرین پشتیبان‌گیری کامل:", 11f, p.Label, p.Normal, 16.5f) }
                FT(state.lastBackupText, 11.25f, p.LastValue, FontWeight.Bold, 15f, mono = true)
            }
            Box(
                Modifier.fiscalBox(p.BadgeBg, p.BadgeBorder, RoundedCornerShape(5.625.dp)).padding(horizontal = 10.375.dp, vertical = 4.75.dp),
            ) { FT(state.documentBadge, 10f, p.BadgeText, FontWeight.Bold, 15f, mono = true) }
        }
    }
    Spacer(Modifier.height(15.dp))
    // N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): بخش قدیمی «پشتیبان‌گیری ابری گوگل درایو» (انتخابگر فایل SAF) با پنل وضعیت همگام‌سازی گوگل جایگزین شد.
    CloudSyncPanel(state, p, actions)
    Spacer(Modifier.height(15.dp))
    ExportCard(
        "فایل پشتیبان کامل (JSON)", "شامل تمام اسناد، حساب‌ها، چک‌ها، وام‌ها و تنظیمات سیستم", Lucide.FileText,
        p.PurpleBoxBg, p.PurpleBoxBorder, p.PurpleIcon, "دانلود فایل پشتیبان (JSON)", Lucide.Download, p.PurpleButton, p,
    ) { onUnwired(BackupUnwiredAction.DOWNLOAD_JSON) }
    Spacer(Modifier.height(15.dp))
    ExportCard(
        "خروجی اکسل چندبرگی (Excel)", "استخراج تراکنش‌ها، مانده حساب‌ها و چک‌ها در برگه‌های مجزا", Lucide.FileSpreadsheet,
        p.EmBoxBg, p.EmBoxBorder, p.EmIcon, "دریافت فایل اکسل", Lucide.FileSpreadsheet, p.EmButton, p,
    ) { onUnwired(BackupUnwiredAction.DOWNLOAD_EXCEL) }
    Spacer(Modifier.height(15.dp))
    // ریست برنامه (078: نشان «غیرقابل‌بازگشت»، عنوان «ریست برنامه»، بی‌توضیح).
    Column(Modifier.fillMaxWidth().topLine(p.Line).padding(top = 8.5.dp)) {
      Column(Modifier.fillMaxWidth().fiscalBox(p.ResetBg, p.ResetBorder, RoundedCornerShape(15.dp)).padding(14.125.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(Lucide.Trash2, 30f, 16f, p.RoseBoxBg, null, p.RoseIcon)
            Spacer(Modifier.width(9.375.dp))
            Column(Modifier.weight(1f)) {
                // نشان inline-block در جعبهٔ سطر ۲۲٫۵px والد روی خط پایه می‌نشیند: ۳px پایین‌تر از بالای ستون (مرجع: ستون ۴۰، نشان +۳).
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fiscalBox(p.WarnBg, p.WarnBorder, RoundedCornerShape(7.dp)).padding(horizontal = 7.dp, vertical = 3.dp)) {
                    FT("غیرقابل‌بازگشت", 8f, p.WarnText, p.WarnWeight, 12f)
                }
                Spacer(Modifier.height(4.dp))
                FT("ریست برنامه", 11.25f, p.ResetTitle, FontWeight.Bold, 15f)
            }
            Row(
                Modifier.height(26.25.dp).fiscalBox(p.ResetButton, null, RoundedCornerShape(11.25.dp))
                    .semantics { contentDescription = "ریست برنامه" }.fiscalTap(onOpenReset).padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.RotateCcw, 12.dp, Color.White)
                Spacer(Modifier.width(5.625.dp))
                FT("ریست برنامه", 11.25f, Color.White, p.ResetButtonWeight, 15f)
            }
        }
        // B152: دکمهٔ 205 (WebView هرگز نشانش نمی‌دهد: 205 عنوان‌های قدیمی را می‌جوید و 078 عنوان را «ریست برنامه» کرده است).
        if (state.safetyAvailable) BackupSafetyButton(a, actions.onRestoreSafety)
      }
    }
    // B199 (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱): «پشتیبان خودکار» در پایان صفحه؛ بخش‌های بالا و ترتیبشان دست نخوردند.
    if (state.autoAvailable) {
        Spacer(Modifier.height(15.dp))
        AutoBackupSection(state, p, actions)
    }
}

private const val CLOUD_BUSY = "در حال ارتباط با گوگل…"

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): پنل وضعیت همگام‌سازی گوگل به جای انتخابگر فایل درایو — حساب پیوندشده، آخرین همگام‌سازی (شمسی)، یادداشت
 * صف/خطای نرم، «همگام‌سازی الان»، «خروج از حساب» و کلید «رمزگذاری با گذرواژه»؛ بی پیوند: «ورود با گوگل». همان کارت و دکمه‌های این صفحه.
 */
@Composable
private fun CloudSyncPanel(state: BackupUiState, p: BackupPalette, actions: BackupActionCallbacks) {
    val linked = state.cloudEmail != null
    Card(p.DriveBg, p.DriveBorder, 15f) {
        Row(verticalAlignment = Alignment.Top) {
            IconBox(Lucide.Cloud, 37.5f, 20f, p.SkyBoxBg, p.SkyBoxBorder, p.Sky)
            Spacer(Modifier.width(11.25.dp))
            CardTexts(
                "همگام‌سازی با حساب گوگل",
                {
                    FT(
                        if (linked) state.cloudLastSyncText
                        else "پس از هر تغییر، پشتیبان کامل خودکار در فضای پنهان برنامه در گوگل درایو ذخیره می‌شود؛ ۱۰ نسخهٔ آخر نگه داشته می‌شود.",
                        10.5f, p.Desc, p.Normal, 17.0625f, maxLines = 4,
                    )
                },
                p,
                Modifier.weight(1f),
            )
            Spacer(Modifier.width(7.5.dp))
            Box(
                Modifier.fiscalBox(
                    if (linked) p.ConnChipBg else p.SkyBoxBg,
                    if (linked) p.ConnChipBorder else p.SkyBoxBorder,
                    RoundedCornerShape(7.5.dp),
                ).padding(horizontal = 8.5.dp, vertical = 2.875.dp),
            ) { FT(if (linked) "متصل ✓" else "متصل نیست", 10f, if (linked) p.ConnChipText else p.ReadyChip, FontWeight.Bold, 15f) }
        }
        if (linked) {
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.fillMaxWidth().fiscalBox(p.SkyBoxBg, null, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.User, 13.dp, p.Sky)
                Spacer(Modifier.width(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    FT(state.cloudEmail.orEmpty(), 11f, p.CardTitle, FontWeight.Bold, 16.5f, mono = true, maxLines = 1)
                }
            }
        }
        if (state.cloudNote.isNotEmpty()) {
            Spacer(Modifier.height(7.5.dp))
            FT(state.cloudNote, 10.5f, p.Label, p.Normal, 16.5f, maxLines = 3)
        }
        Spacer(Modifier.height(11.25.dp))
        if (linked) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WideButton(
                    if (state.cloudBusy) CLOUD_BUSY else "همگام‌سازی الان", Lucide.RefreshCw, p.SkyButton,
                    Modifier.weight(1f).analyzingAlpha(state.cloudBusy),
                ) { if (!state.cloudBusy) actions.onCloudSync() }
                Spacer(Modifier.width(7.5.dp))
                Box(
                    Modifier.height(35.25.dp).appButtonTonal(p.CutText, RoundedCornerShape(11.25.dp))
                        .semantics { contentDescription = "خروج از حساب" }
                        .fiscalTap { if (!state.cloudBusy) actions.onCloudSignOut() }.padding(horizontal = 11.25.dp),
                    Alignment.Center,
                ) { FT("خروج از حساب", 11f, p.CutText, FontWeight.Bold, 16.5f) }
            }
            Spacer(Modifier.height(11.25.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    FT("رمزگذاری پشتیبان ابری با گذرواژه", 11f, p.CardTitle, FontWeight.Bold, 16.5f)
                    FT(
                        if (state.cloudEncrypted) "روشن — بی گذرواژه بازیابی ممکن نیست." else "اختیاری؛ همان قالب پشتیبان رمزگذاری‌شده.",
                        10f, p.Desc, p.Normal, 15f, maxLines = 2,
                    )
                }
                Spacer(Modifier.width(7.5.dp))
                AutoSwitch(state.cloudEncrypted, p, actions.onCloudEncrypt, onText = "رمزگذاری روشن", offText = "رمزگذاری خاموش")
            }
        } else {
            WideButton(
                if (state.cloudBusy) CLOUD_BUSY else "ورود با گوگل", Lucide.Cloud, p.SkyButton,
                Modifier.fillMaxWidth().analyzingAlpha(state.cloudBusy),
            ) { if (!state.cloudBusy) actions.onCloudSignIn() }
        }
    }
}

/**
 * B199: کلید روشن/خاموش (پیش‌فرض روشن)، زمان آخرین پشتیبان خودکار و فایل‌های نگه‌داشته (۷ روز آخر) با «بازگردانی» (همان مسیر
 * آنالیز و پرسش تأیید بازیابی) و «ذخیره / اشتراک» (همان پنجرهٔ ذخیرهٔ سیستم). سبک کارت‌های همین صفحه (UI-M5/M7).
 */
@Composable
private fun AutoBackupSection(state: BackupUiState, p: BackupPalette, actions: BackupActionCallbacks) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.CardBg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            IconBox(Lucide.HardDrive, 37.5f, 20f, p.EmBoxBg, null, p.EmIcon)
            Spacer(Modifier.width(11.25.dp))
            CardTexts(
                "پشتیبان خودکار",
                { FT("هر روز یک نسخهٔ کامل JSON در حافظهٔ گوشی ذخیره می‌شود؛ ۷ نسخهٔ آخر نگه داشته می‌شوند.", 10.5f, p.Desc, p.Normal, 17.0625f, maxLines = 3) },
                p,
                Modifier.weight(1f),
            )
            Spacer(Modifier.width(7.5.dp))
            AutoSwitch(state.autoEnabled, p, actions.onAutoToggle)
        }
        Spacer(Modifier.height(11.25.dp))
        FT(state.autoLastText, 10.5f, p.Label, p.Normal, 16.5f, maxLines = 2)
        state.autoFiles.forEach { file ->
            Spacer(Modifier.height(7.5.dp))
            Row(
                Modifier.fillMaxWidth().fiscalBox(p.EmBoxBg.copy(alpha = 0.5f), null, RoundedCornerShape(11.25.dp)).padding(horizontal = 11.25.dp, vertical = 7.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    FT(file.dateText, 11f, p.CardTitle, FontWeight.Bold, 16.5f)
                    FT(file.sizeText, 10f, p.Desc, p.Normal, 15f, mono = true)
                }
                AutoAction("بازگردانی", Lucide.Upload, p.PurpleButton) { actions.onAutoRestore(file.name) }
                Spacer(Modifier.width(5.625.dp))
                AutoAction("ذخیره / اشتراک", Lucide.Download, p.SkyButton) { actions.onAutoSave(file.name) }
            }
        }
    }
}

/** دکمهٔ ثانویهٔ کوچک ردیف فایل (تُنال هم‌رنگ، بی حاشیه). */
@Composable
private fun AutoAction(label: String, icon: Lucide, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.height(28.dp).appButtonTonal(color, RoundedCornerShape(9.375.dp)).semantics { contentDescription = label }
            .fiscalTap(onClick).padding(horizontal = 8.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 12.dp, color)
        Spacer(Modifier.width(4.dp))
        FT(label, 10f, color, FontWeight.Bold, 15f)
    }
}

/** کلید روشن/خاموش ۳۸×۲۲ (روشن = سبز دکمهٔ اکسل). */
@Composable
private fun AutoSwitch(
    on: Boolean,
    p: BackupPalette,
    onClick: () -> Unit,
    onText: String = "پشتیبان خودکار روشن",
    offText: String = "پشتیبان خودکار خاموش",
) {
    Box(
        Modifier.size(width = 38.dp, height = 22.dp)
            .fiscalBox(if (on) p.EmButton else p.Desc.copy(alpha = 0.35f), null, RoundedCornerShape(11.dp))
            .semantics { contentDescription = if (on) onText else offText }
            .fiscalTap(onClick).padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(16.dp).fiscalBox(Color.White, null, RoundedCornerShape(8.dp))) }
}

@Composable
private fun ExportCard(
    title: String,
    desc: String,
    icon: Lucide,
    boxBg: Color,
    boxBorder: Color,
    tint: Color,
    button: String,
    buttonIcon: Lucide,
    buttonBg: Color,
    p: BackupPalette,
    onClick: () -> Unit,
) {
    Card(p.CardBg, p.CardBorder, 15f) {
        Row(verticalAlignment = Alignment.Top) {
            IconBox(icon, 37.5f, 20f, boxBg, boxBorder, tint)
            Spacer(Modifier.width(11.25.dp))
            CardTexts(title, { FT(desc, 10.5f, p.Desc, p.Normal, 17.0625f, maxLines = 3) }, p, Modifier.weight(1f))
        }
        Spacer(Modifier.height(11.25.dp))
        WideButton(button, buttonIcon, buttonBg, Modifier.fillMaxWidth(), onClick)
    }
}

@Composable
private fun RestoreTabContent(
    state: BackupUiState,
    p: BackupPalette,
    onUnwired: (BackupUnwiredAction) -> Unit,
    a: BackupActionsPalette,
    actions: BackupActionCallbacks,
) {
    Spacer(Modifier.height(12.dp))
    // کارت بنفش (`hn-parmis-card`). B165 (تصمیم مالک ۲۰۲۶-۱۲-۳۰، B149/B163): ورود پارمیس کنار گذاشته شد؛ همان کارت با همان سبک فقط
    // آنچه هست را می‌گوید (پشتیبان JSON/اکسل، بازیابی JSON) و دکمه‌اش فایل‌های قابل بازیابی را اعلام می‌کند.
    Column(Modifier.fillMaxWidth().fiscalBox(p.ParmisBg, p.ParmisBorder, RoundedCornerShape(16.dp)).padding(15.dp)) {
        FT("پشتیبان My Money — JSON و اکسل", 13.5f, p.ParmisText, FontWeight.ExtraBold, 20.25f, mono = true)
        Spacer(Modifier.height(6.dp))
        FT(
            "پشتیبان کامل JSON و خروجی اکسل جامع در زبانهٔ «پشتیبان‌گیری» ساخته می‌شوند؛ بازیابی فقط از فایل پشتیبان JSON خود برنامه انجام می‌شود (جایگزینی کامل یا ادغام).",
            11.5f, p.ParmisText, FontWeight.Normal, 21.275f, modifier = Modifier.alpha(0.85f), maxLines = 3,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(44.dp).fiscalBox(p.ParmisButton, null, RoundedCornerShape(12.dp))
                .fiscalTap { onUnwired(BackupUnwiredAction.PARMIS_TOOL) },
            Alignment.Center,
        ) { FT("فایل‌های قابل بازیابی", 14f, Color.White, FontWeight.Bold, 21f) }
    }
    Spacer(Modifier.height(12.dp))
    // N20: «انتخاب فایل پشتیبان از گوگل درایو» (SAF) ⇒ آخرین پشتیبان پوشهٔ پنهان برنامه در حساب گوگل، با همان آنالیز/جایگزینی/ادغام.
    Card(p.DriveBg, p.DriveBorder, 15f) {
        FT("بازیابی از پشتیبان ابری گوگل", 11.25f, p.CardTitle, FontWeight.Bold, 15f)
        Spacer(Modifier.height(3.75.dp))
        FT(
            "در صورت تعویض گوشی یا نصب مجدد برنامه، آخرین نسخهٔ پشتیبان حساب گوگل را فراخوانی کنید؛ پس از آنالیز، جایگزینی کامل یا ادغام را انتخاب می‌کنید.",
            11f, p.Desc, p.Normal, 17.875f, maxLines = 4,
        )
        Spacer(Modifier.height(11.25.dp))
        val linked = state.cloudEmail != null
        WideButton(
            if (state.cloudBusy) CLOUD_BUSY else if (linked) "بازیابی آخرین پشتیبان ابری" else "ورود با گوگل",
            Lucide.Cloud, p.SkyButton, Modifier.fillMaxWidth().analyzingAlpha(state.cloudBusy),
        ) {
            if (!state.cloudBusy) { if (linked) actions.onCloudRestore() else actions.onCloudSignIn() }
        }
    }
    Spacer(Modifier.height(15.dp))
    Card(p.CardBg, p.CardBorder, 15f) {
        FT("بازیابی و آنالیز فایل پشتیبان (JSON)", 11.25f, p.CardTitle, FontWeight.Bold, 15f)
        Spacer(Modifier.height(3.75.dp))
        FT(
            "فایل پشتیبان JSON برنامه را از دستگاه انتخاب کنید. ساختار جداول و اسناد آنالیز شده و پیش از اعمال، جایگزینی کامل یا ادغام را انتخاب می‌کنید.",
            11f, p.Desc, p.Normal, 17.875f, maxLines = 4,
        )
        Spacer(Modifier.height(11.25.dp))
        WideButton(
            if (state.analyzing) BackupStrings.ANALYZING else "انتخاب فایل پشتیبان از دستگاه", Lucide.Upload, p.PurpleButton,
            Modifier.fillMaxWidth().analyzingAlpha(state.analyzing),
        ) {
            if (!state.analyzing) onUnwired(BackupUnwiredAction.RESTORE_FROM_DEVICE)
        }
    }
    state.rejected?.let {
        Spacer(Modifier.height(15.dp))
        BackupRejectedAlert(it, a)
    }
    state.preview?.let {
        Spacer(Modifier.height(15.dp))
        BackupAnalysisPanel(it, a, actions)
    }
}

/** کارت ثابت پایین 078 (`hesabno-health-card`): عنوان، دکمهٔ بررسی، نتیجه و بخش‌های خراب با «تعمیر ایمن» (فقط ظاهر). */
@Composable
private fun HealthCard(
    state: BackupUiState,
    p: BackupPalette,
    onCheck: () -> Unit,
    onUnwired: (BackupUnwiredAction) -> Unit,
    actions: BackupActionCallbacks = BackupActionCallbacks(),
) {
    val health = state.health
    Column(Modifier.fillMaxWidth().fiscalBox(p.HealthBg, p.HealthBorder, RoundedCornerShape(16.dp)).padding(13.dp)) {
        FT("بررسی سلامت داده‌ها", 12f, p.HealthTitle, FontWeight.Bold, 18f, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.height(31.dp).fiscalBox(p.HealthBtnBg, p.HealthBtnBorder, RoundedCornerShape(10.dp))
                    .semantics { contentDescription = "اجرای بررسی سلامت داده‌ها" }.fiscalTap(onCheck).padding(horizontal = 11.dp),
                Alignment.Center,
            ) { FT("بررسی سلامت داده‌ها", 10f, p.HealthBtnText, FontWeight.ExtraBold, 15f) }
            if (health != null) {
                Spacer(Modifier.width(7.dp))
                FT(health.resultText, 15f, if (health.ok) p.HealthOk else p.HealthBad, p.Normal, 22.5f)
            }
        }
        health?.issues?.forEach { issue ->
            Column(Modifier.padding(top = 10.dp)) {
                FT(issue.name, 15f, p.HealthTitle, FontWeight.Bold, 27f)
                FT("کلید ذخیره‌سازی داخلی برنامه: " + issue.key, 15f, p.HealthTitle, p.Normal, 27f, maxLines = 3)
                Box(
                    Modifier.fiscalTap {
                        actions.onSafeRepair?.invoke(issue.key, issue.name) ?: onUnwired(BackupUnwiredAction.SAFE_REPAIR)
                    },
                ) { FT("تعمیر ایمن", 13.33f, p.HealthBtnText, p.Normal, 20f) }
                state.repairMessages[issue.key]?.let { FT(it, 13.33f, p.HealthBad, p.Normal, 20f, maxLines = 3) }
            }
        }
    }
}

/** لایهٔ هشدار «ریست برنامه» (`vq` + 108): متن هشدار، «انصراف»، «پشتیبان‌گیری و ریست برنامه»، «ریست بدون پشتیبان». */
@Composable
private fun ResetDialog(p: BackupPalette, onClose: () -> Unit, onUnwired: (BackupUnwiredAction) -> Unit) {
    Box(Modifier.fillMaxSize().background(p.Scrim).fiscalTap {}.padding(15.dp), Alignment.Center) {
        Column(
            Modifier.width(360.dp).softCard(p.isLight, RoundedCornerShape(22.5.dp), p.DialogBg).padding(19.75.dp),
        ) {
            Row(Modifier.fillMaxWidth().bottomLine(p.Line).padding(bottom = 12.25.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBox(Lucide.Trash2, 30f, 18f, p.RoseBoxBg, null, p.RoseIcon)
                Spacer(Modifier.width(7.5.dp))
                FT("ریست برنامه", 13.125f, p.Title, FontWeight.Black, 18.75f, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(27.25.dp).fiscalBox(p.DialogCloseBg, null, RoundedCornerShape(7.5.dp))
                        .semantics { contentDescription = "بستن ریست برنامه" }.fiscalTap(onClose),
                    Alignment.Center,
                ) { LucideIcon(Lucide.X, 16.dp, p.CloseIcon) }
            }
            Spacer(Modifier.height(15.dp))
            FT(
                "این عملیات داده‌هایی را که خودتان تعریف کرده‌اید پاک می‌کند؛ پیش‌فرض‌های برنامه پس از بارگذاری دوباره ساخته می‌شوند. پیش از ادامه می‌توانید فایل پشتیبان دریافت کنید.",
                11.25f, p.DialogWarn, FontWeight.SemiBold, 18.28125f, maxLines = 3,
            )
            Spacer(Modifier.height(7.5.dp))
            FT(
                "حساب‌ها و اطلاعات سفارشی مثل تراکنش‌ها، چک‌ها، وام‌ها، اقساط، بودجه‌ها، قوانین تکرارشونده، پروژه‌ها، اعضای خانواده، میانبرها و الگوهای پیامک پاک می‌شوند؛ حساب‌ها و داده‌های نمونهٔ پیش‌فرض برنامه دوباره بارگذاری می‌شوند.",
                11f, p.Desc, p.Normal, 17.875f, maxLines = 4,
            )
            Spacer(Modifier.height(22.5.dp))
            Row(Modifier.fillMaxWidth().height(48.75.dp)) {
                DialogButton("انصراف", p.CancelBg, p.CancelText, Modifier.weight(1f), tonal = true, onClick = onClose)
                Spacer(Modifier.width(7.5.dp))
                DialogButton("پشتیبان‌گیری و ریست برنامه", p.Amber, Color.White, Modifier.weight(1f)) { onUnwired(BackupUnwiredAction.BACKUP_AND_RESET) }
                Spacer(Modifier.width(7.5.dp))
                DialogButton("ریست بدون پشتیبان", p.Rose, Color.White, Modifier.weight(1f)) { onUnwired(BackupUnwiredAction.RESET_WITHOUT_BACKUP) }
            }
        }
    }
}

@Composable
private fun RowScope.DialogButton(label: String, bg: Color, color: Color, modifier: Modifier, tonal: Boolean = false, onClick: () -> Unit) {
    // UI-M7: «انصراف» به سبک دکمهٔ ثانویهٔ تأییدشده (تُنال هم‌رنگ متن، بی حاشیه).
    Box(modifier.fillMaxHeight().then(if (tonal) Modifier.appButtonTonal(color, RoundedCornerShape(11.25.dp)) else Modifier.fiscalBox(bg, null, RoundedCornerShape(11.25.dp))).fiscalTap(onClick), Alignment.Center) { // مرجع: padding 9.375px 0 (بی‌فاصلهٔ افقی)
        FT(label, 11.25f, color, FontWeight.Bold, 15f, maxLines = 2, align = TextAlign.Center)
    }
}
