package com.maymoney.app.ui.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * پنجرهٔ تقویم سربرگ خانه (لمس «مشاهده تقویم و تاریخ امروز»): کارت `max-w-xs` (۳۰۰dp) با کاشی تقویم، نام روز، جعبهٔ «روز هفته:» /
 * «ماه و سال:» / «تاریخ میلادی:» (067 + مقدارهای 116) و دکمهٔ گرد «×» بالا-چپ (116 + 235). دکمهٔ «بستن» React در WebView با CSS
 * پنهان است (مرجع) و کشیده نمی‌شود؛ لمس پرده کاری نمی‌کند (پردهٔ React `onClick` ندارد)؛ Back پنجره را می‌بندد.
 */
@Composable
internal fun HomeCalendarModal(ui: HomeCalendarUi, onClose: () -> Unit) {
    val p = HomeDialogPalette(ui.themeRaw == "light")
    BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize().background(p.scrim).clickable(remember { MutableInteractionSource() }, null) {}.padding(15.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.5.dp)
        Box(
            Modifier.widthIn(max = 300.dp).fillMaxWidth().clip(shape).background(p.card).border(1.dp, p.cardBorder, shape)
                .clickable(remember { MutableInteractionSource() }, null) {}.testTag("home-calendar"),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(19.75.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(15.dp),
            ) {
                Box(Modifier.size(45.dp).clip(RoundedCornerShape(15.dp)).background(p.iconBox), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Calendar, 24.dp, p.icon)
                }
                WebText(ui.weekday, 15f, p.title, FontWeight.Black, lineHeight = 22.5f)
                val box = RoundedCornerShape(15.dp)
                Column(
                    Modifier.fillMaxWidth().clip(box).background(p.infoBox).border(1.dp, p.infoBorder, box).padding(11.25.dp),
                    verticalArrangement = Arrangement.spacedBy(7.5.dp),
                ) {
                    val labelWeight = if (p.light) FontWeight.Medium else FontWeight.Normal
                    InfoRow("روز هفته:", p, labelWeight) { WebText(ui.weekday, 11f, p.infoValue, FontWeight.Bold, lineHeight = 14.6667f) }
                    InfoRow("ماه و سال:", p, labelWeight) {
                        Row {
                            WebText(ui.month + "\u00a0", 11f, p.infoValue, FontWeight.Bold, lineHeight = 14.6667f)
                            WebText(ui.year, 11f, p.infoYear, FontWeight.Bold, lineHeight = 14.6667f, mono = true)
                        }
                    }
                    InfoRow("تاریخ میلادی:", p, labelWeight) { WebText(ui.gregorian, 11f, p.infoValue, lineHeight = 14.6667f, ltr = true, mono = true) }
                }
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 13.dp, end = 13.dp).size(32.dp).clip(CircleShape).background(p.closeCircleBg)
                    .border(1.dp, p.closeCircleBorder, CircleShape).clickable(onClick = onClose).semantics { contentDescription = "بستن تقویم" },
                contentAlignment = Alignment.Center,
            ) { WebText("×", 24f, p.closeCircleText, lineHeight = 24f) }
        }
    }
}

@Composable
private fun InfoRow(label: String, p: HomeDialogPalette, labelWeight: FontWeight, value: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        WebText(label, 11f, p.infoLabel, labelWeight, lineHeight = 14.6667f)
        value()
    }
}
