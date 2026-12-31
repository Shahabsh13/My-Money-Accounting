package com.maymoney.app.ui.feature.settings

import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * پنجرهٔ «اعلان‌ها» (`b === "reminder"` در `Rq` + اسکریپت‌های 075/076؛ فاز C، C-8): زبانه‌های «یادآوری ثبت» / «چک وام و قسط»؛
 * زبانهٔ اول: «یادآوری ثبت روزانه هزینه‌ها» (کادر تیک نارنجی) و با یادآوری روشن «ساعت یادآوری روزانه»، سپس «ذخیره اعلان‌ها»؛
 * زبانهٔ دوم: پنل «چک وام و قسط» با پنج گزینهٔ روز و «تأیید». دکمهٔ پنهان «تنظیم هشدار چک وام و قسط» WebView کشیده نمی‌شود
 * ولی فاصلهٔ `space-y-4` پس از «ذخیره اعلان‌ها» (۱۵) می‌ماند.
 */
@Composable
fun NotificationsDialog(ui: NotificationsDialogUi, themeRaw: String?, actions: NotificationsDialogActions, modifier: Modifier = Modifier) {
    val p = SettingsDialogPalette.forTheme(themeRaw)
    SettingsDialogFrame(p, ui.fullPage, modifier, bottomGap = 15.dp) {
        SettingsDialogHeader(ui.title, Lucide.CalendarPlus, p.OrangeBoxBg, p.OrangeIcon, p, actions.onClose)
        Tabs(ui, p, actions.onTab)
        Spacer(Modifier.height(15.dp))
        if (!ui.checksTab) {
            SettingsToggleRow(ui.reminderTitle, ui.reminderSubtitle, ui.reminderOn, p.OrangeAccent, p, onToggle = actions.onReminder)
            if (ui.reminderOn) {
                Spacer(Modifier.height(11.25.dp))
                SettingsFieldBox(p) {
                    ST(ui.timeLabel, 11.25f, p.FieldLabel, FontWeight.Bold, lineHeight = 15f)
                    TimeField(ui.time, p, actions.onTime)
                }
            }
            Spacer(Modifier.height(15.dp))
            SettingsWideButton(ui.save, p.OrangeButton, Color.White, actions.onSave)
        } else {
            CheckPanel(ui, p, actions)
        }
    }
}

/** `.hesabno-notification-tabs`: شبکهٔ دو ستونه با پدینگ ۴، حاشیه، گوشهٔ ۱۶؛ زبانه ۳۸ (گوشهٔ ۱۲، ۱۲/۸۰۰)؛ فعال با زمینه، حاشیه و سایه. */
@Composable
private fun Tabs(ui: NotificationsDialogUi, p: SettingsDialogPalette, onTab: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().settingsBox(p.TabsBg, p.TabsBorder, 16.dp).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((checks, label) in listOf(false to ui.tabDaily, true to ui.tabChecks)) {
            val active = ui.checksTab == checks
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier.weight(1f).height(38.dp)
                    .then(if (active) Modifier.shadow(3.dp, shape, ambientColor = p.TabShadow, spotColor = p.TabShadow) else Modifier)
                    .settingsBox(if (active) p.TabActiveBg else null, if (active) p.TabActiveBorder else null, 12.dp)
                    .settingsTap { onTab(checks) }
                    .semantics { role = Role.Tab; selected = active },
                contentAlignment = Alignment.Center,
            ) {
                ST(label, 12f, if (active) p.TabActiveText else p.TabText, FontWeight.ExtraBold, lineHeight = 18f)
            }
        }
    }
}

/** کادر `input type=time` (۳۷٫۷، چپ‌چین LTR با آیکون ساعت در انتها)؛ لمس انتخابگر ساعت را باز می‌کند. */
@Composable
private fun TimeField(time: String, p: SettingsDialogPalette, onTime: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth().height(37.75.dp).settingsBox(p.InputBg, p.InputBorder, 11.25.dp)
                .settingsTap(onClick = onTime).padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ST(time, 14f, p.InputText, lineHeight = 18.667f, mono = true, align = TextAlign.Left)
            Spacer(Modifier.weight(1f))
            LucideIcon(Lucide.Clock, 14.dp, p.InputText)
        }
    }
}

/** `.hesabno-notification-check-panel` (پدینگ ۱۴، حاشیه، گوشهٔ ۱۶، فاصلهٔ ۱۲): عنوان ۱۳/۷۰۰، متن ۱۱/۱٫۸، گزینه‌ها (۴۴، فاصلهٔ ۸) و «تأیید». */
@Composable
private fun CheckPanel(ui: NotificationsDialogUi, p: SettingsDialogPalette, actions: NotificationsDialogActions) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(16.dp), p.PanelBg).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ST(ui.checksTitle, 13f, p.PanelTitle, FontWeight.Bold, lineHeight = 19.5f)
        ST(ui.checksText, 11f, p.PanelText, lineHeight = 19.8f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in ui.choices) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                        .settingsBox(
                            if (c.selected) p.OptionActiveBg else p.OptionBg,
                            if (c.selected) p.OptionActiveBorder else p.OptionBorder, 14.dp,
                        )
                        .settingsTap { actions.onPickDays(c.value) }
                        .semantics { selected = c.selected }
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    ST(c.label, 12f, if (c.selected) p.OptionActiveText else p.OptionText, FontWeight.Bold, lineHeight = 18f, mono = true)
                }
            }
        }
        SettingsWideButton(ui.confirm, p.OrangeButton, Color.White, actions.onConfirmDays)
    }
}
