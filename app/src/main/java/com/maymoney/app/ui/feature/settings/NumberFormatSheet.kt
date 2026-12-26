package com.maymoney.app.ui.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * برگهٔ «جداسازی ارقام» (`Oq` در 067 بی بخش «۱. واحد پولی پایه» و «تبدیل مبالغ»، تصمیم ۳؛ فاز C، C-8)، تمام‌صفحه مثل لایهٔ 210:
 * سربرگ (جعبهٔ کهربایی ۳۷٫۵ با سکه، عنوان و زیرنویس، «×» ۳۳)، «پیش‌نمایش ارقام:» با تراشهٔ ریالی، «نحوه جداسازی ۳ رقمی اعداد»
 * و شبکهٔ دو ستونهٔ چهار قالب، سپس «انصراف» / «تأیید و ذخیره». **B119:** نمونهٔ زیر هر قالب در WebView به ۷px کوچک و تقریباً
 * ناپیدا می‌شود؛ Native آن را با اندازهٔ نوشته‌شدهٔ ۱۰ در همان سطر ۱۰٫۵ می‌کشد.
 */
@Composable
fun NumberFormatSheet(ui: NumberFormatDialogUi, themeRaw: String?, actions: NumberFormatDialogActions, modifier: Modifier = Modifier) {
    val p = SettingsDialogPalette.forTheme(themeRaw)
    SettingsDialogFrame(p, fullPage = true, modifier) {
        Header(ui, p, actions.onClose)
        Row(
            modifier = Modifier.fillMaxWidth().height(49.dp).settingsBox(p.PreviewBg, p.PreviewBorder, 15.dp).padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.ShieldCheck, 16.dp, p.AmberIcon)
            Spacer(Modifier.width(7.5.dp))
            ST(ui.previewLabel, 11.25f, p.PreviewLabel, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            Box(Modifier.settingsBox(p.ChipBg, p.ChipBorder, 11.25.dp).padding(horizontal = 12.25.dp, vertical = 4.75.dp)) {
                ST(ui.preview, 11.25f, p.ChipText, FontWeight.Black, lineHeight = 15f, mono = true)
            }
        }
        Spacer(Modifier.height(15.dp + 3.75.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Hash, 14.dp, p.Indigo)
            Spacer(Modifier.width(5.625.dp))
            ST(ui.section, 11.25f, p.SectionText, FontWeight.Black, lineHeight = 15f, mono = true)
        }
        Spacer(Modifier.height(7.5.dp))
        Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            for (row in ui.choices.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    for (c in row) Choice(c, p, actions.onPick, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(15.dp + 7.5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            Box(
                Modifier.weight(1f).height(34.75.dp).settingsBox(p.CancelBg, null, 11.25.dp).settingsTap(onClick = actions.onClose),
                contentAlignment = Alignment.Center,
            ) {
                ST(ui.cancel, 11.25f, p.CancelText, FontWeight.Bold, lineHeight = 15f)
            }
            Row(
                Modifier.weight(1f).height(34.75.dp).settingsBox(p.SaveBg, null, 11.25.dp).settingsTap(onClick = actions.onSave),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 16.dp, p.SaveText)
                Spacer(Modifier.width(5.625.dp))
                ST(ui.save, 11.25f, p.SaveText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

/** سربرگ `pb-3.5` با خط پایین: جعبهٔ ۳۷٫۵ (گوشهٔ ۱۵، حاشیه، سکهٔ ۲۰)، فاصلهٔ ۹٫۳۷۵، عنوان ۱۳٫۱۲۵/۹۰۰ و زیرنویس ۱۱/۱۶٫۵ (`mt-0.5`). */
@Composable
private fun Header(ui: NumberFormatDialogUi, p: SettingsDialogPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(37.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.5.dp).settingsBox(p.AmberBoxBg, p.AmberBoxBorder, 15.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Coins, 20.dp, p.AmberIcon)
            }
            Spacer(Modifier.width(9.375.dp))
            Column {
                ST(ui.title, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                Spacer(Modifier.height(1.875.dp))
                ST(ui.subtitle, 11f, p.SheetSubtitle, lineHeight = 16.5f)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(33.dp).settingsBox(p.CloseBg, null, 11.25.dp).settingsTap(onClick = onClose)
                    .semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 18.dp, p.CloseIcon)
            }
        }
        Spacer(Modifier.height(13.125.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).settingsBox(p.HeaderBorder, null, 0.dp))
    }
    Spacer(Modifier.height(15.dp))
}

/** گزینهٔ `p-2.5 rounded-2xl` (۵۰): نام ۱۱٫۲۵ (انتخاب‌شده ۷۰۰ با تیک نیلی ۱۴)، `mb-1`، نمونهٔ `font-mono` (B119: ۱۰ در سطر ۱۰٫۵). */
@Composable
private fun Choice(c: NumberFormatChoiceUi, p: SettingsDialogPalette, onPick: (String) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.height(50.dp)
            .settingsBox(if (c.selected) p.FormatSelBg else p.FormatBg, if (c.selected) p.FormatSelBorder else p.FormatBorder, 15.dp)
            .settingsTap { onPick(c.id) }
            .semantics { selected = c.selected }
            .padding(10.375.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            ST(c.label, 11.25f, if (c.selected) p.FormatSelText else p.FormatText, if (c.selected) FontWeight.Bold else FontWeight.Normal, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            if (c.selected) LucideIcon(Lucide.Check, 14.dp, p.Indigo)
        }
        Spacer(Modifier.height(3.75.dp))
        ST(c.sample, 10f, p.Sample, if (c.selected) FontWeight.Bold else FontWeight.Normal, lineHeight = 10.5f, mono = true)
    }
}
