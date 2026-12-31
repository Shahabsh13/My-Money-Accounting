package com.maymoney.app.ui.feature.home

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * پنجرهٔ «مرکز اعلان‌ها و یادآوری‌ها» (زنگ سربرگ؛ `i9` در 067 + صندوق 000b): سربرگ با کاشی زنگ، «هشدارهای سررسید مالی و سیستمی» و
 * «×»؛ فهرست (بیشینه ۶۵٪ ارتفاع صفحه، اسکرول) با «خواندن همه» (غیرفعال و نیمه‌کدر بی اعلان خوانده‌نشده)، «هنوز اعلانی دریافت
 * نکرده‌اید.» یا ردیف‌ها (خوانده‌نشده با قاب زمردی)؛ «متوجه شدم». لمس پرده کاری نمی‌کند؛ Back پنجره را می‌بندد.
 */
@Composable
internal fun NotificationCenterPanel(ui: NotificationPanelUi, onClose: () -> Unit, onReadAll: () -> Unit, onOpen: (String) -> Unit) {
    val p = HomeDialogPalette(ui.themeRaw == "light")
    BackHandler(onBack = onClose)
    val maxList = (LocalConfiguration.current.screenHeightDp * 0.65f).dp
    Box(
        Modifier.fillMaxSize().background(p.scrim).clickable(remember { MutableInteractionSource() }, null) {}.padding(15.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.5.dp)
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().clip(shape).background(p.card).border(1.dp, p.cardBorder, shape)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(19.75.dp).testTag("home-notifications"),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(11.25.dp)).background(p.iconBox), contentAlignment = Alignment.Center) {
                            LucideIcon(Lucide.Bell, 18.dp, p.icon)
                        }
                        // جعبهٔ سطر CSS (۱۸٫۷۵ + ۱۵٫۷۵ = ۳۴٫۵)؛ بی آن سربرگ ۳۶٫۷ بلند بود (مقایسهٔ run 52695943547).
                        CompositionLocalProvider(LocalWebTextMetrics provides true) {
                            Column {
                                WebText("مرکز اعلان‌ها و یادآوری‌ها", 13.125f, p.title, FontWeight.Black, lineHeight = 18.75f)
                                WebText("هشدارهای سررسید مالی و سیستمی", 10.5f, p.subtitle, lineHeight = 15.75f)
                            }
                        }
                    }
                    Box(
                        Modifier.padding(top = 2.25.dp).size(30.dp).clip(RoundedCornerShape(11.25.dp)).background(p.closeBg).clickable(onClick = onClose)
                            .semantics { contentDescription = "بستن" },
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon(Lucide.X, 16.dp, p.closeIcon) }
                }
                Spacer(Modifier.height(7.5.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
            }
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxList).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                val enabled = ui.anyUnread
                Box(
                    Modifier.alpha(if (enabled) 1f else 0.5f).height(30.dp).clip(RoundedCornerShape(11.25.dp)).background(p.button)
                        .clickable(enabled = enabled, onClick = onReadAll).padding(horizontal = 11.25.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText("خواندن همه", 11.25f, Color.White, lineHeight = 15f) }
                if (ui.items.isEmpty()) Paragraph("هنوز اعلانی دریافت نکرده‌اید.", 11.25f, 15f, p.list)
                ui.items.forEach { item -> NotificationRow(item, p) { onOpen(item.id) } }
            }
            Box(
                Modifier.fillMaxWidth().height(33.75.dp).clip(RoundedCornerShape(15.dp)).background(p.button).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { WebText("متوجه شدم", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItemUi, p: HomeDialogPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val text = if (item.read) p.readText else p.unreadText
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (item.read) p.readBg else p.unreadBg)
            .border(1.dp, if (item.read) p.readBorder else p.unreadBorder, shape).clickable(onClick = onClick).padding(12.25.dp)
            .testTag("home-notification-${item.id}"),
    ) {
        Paragraph(item.title, 11.25f, 15f, text, FontWeight.Bold)
        Spacer(Modifier.height(7.5.dp))
        Paragraph(item.body, 11.25f, 15f, text)
        Spacer(Modifier.height(7.5.dp))
        Paragraph(item.time, 10f, 13.3333f, text)
        Spacer(Modifier.height(3.75.dp))
        Paragraph(if (item.read) "خوانده‌شده" else "خوانده‌نشده", 11.25f, 15f, text)
    }
}

/**
 * متن بلوکی چندخطی راست‌به‌چپ (عنوان/متن اعلان ممکن است بشکند) با جعبهٔ سطر CSS ([webLineBox]): بی آن هر سطر ۱۱٫۲۵/۱۵ ارتفاع
 * ۱۷٫۶۷ داشت و هر ردیف اعلان ۱۱dp بلندتر از مرجع (۱۱۲٫۷ به‌جای ۱۰۱٫۶؛ مقایسهٔ run 52695943547).
 */
@Composable
private fun Paragraph(text: String, size: Float, lineHeight: Float, color: Color, weight: FontWeight = FontWeight.Normal) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().webLineBox(size, lineHeight),
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            color = color,
            textDirection = TextDirection.Rtl,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        ),
    )
}
