package com.maymoney.app.ui.feature.addtransaction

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * دو پنجرهٔ وسط‌صفحهٔ فاز C (C-1) با کلاس‌های تیل‌ویند همان WebView (`rem` برنامه = ۱۵px):
 * - [TransactionDeleteConfirmDialog]: `data-hesabno-delete-confirm` فرم ویرایش (`067-inline.js`؛ `max-w-sm`، `p-5`، قاب
 *   `rose-500/40`، «بله، حذف شود» / «بازگشت به فرم»). لمس پس‌زمینه یا × فقط می‌بندد.
 * - [LinkedDocumentNoticeDialog]: `showNotice` قفل اسناد مرتبط اسکریپت 201 (`bg-black/70`، قاب `amber-500/30`، «متوجه شدم»).
 *
 * رنگ‌ها از نقش‌های هم‌ارز [AddTransactionPalette] (تیره/روشن) و رنگ‌های ثابت rose/amber تیل‌ویند؛ مرجع تصویری این دو پنجره در
 * برش بعدی گرفته می‌شود (ممیزی «فاز C — C-1»).
 */
private val Rose400 = Color(0xFFFF637E)
private val Rose600 = Color(0xFFEC003F)
private val RoseBorder40 = Color(0x66FF2056)
private val RoseBg15 = Color(0x26FF2056)
private val RoseBorder30 = Color(0x4DFF2056)
private val AmberBorder30 = Color(0x4DFE9A00)
private val Amber200 = Color(0xFFFEE685)

private fun dialogStyle(size: Float, color: Color, weight: FontWeight, lineHeight: Float = size * 1.5f) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

@Composable
private fun Overlay(scrim: Color, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(
            Modifier.fillMaxSize().background(scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .padding(15.dp),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

private fun Modifier.dialogPanel(bg: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(bg).border(1.dp, border, shape)
}

/** جذب لمس پنل تا به پس‌زمینه نرسد (`stopPropagation`). */
@Composable
private fun Modifier.swallow(): Modifier = clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}

@Composable
fun TransactionDeleteConfirmDialog(
    ui: TransactionDeleteConfirmUi,
    themeRaw: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = AddTransactionPalette.forTheme(themeRaw)
    Overlay(p.Main.copy(alpha = 0.8f), onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().dialogPanel(p.Header, RoseBorder40, 15.dp).swallow().padding(18.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
                Box(Modifier.size(37.5.dp).dialogPanel(RoseBg15, RoseBorder30, 11.25.dp), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Trash2, 20.dp, Rose400)
                }
                Column(Modifier.weight(1f)) {
                    Text(ui.title, style = dialogStyle(13.125f, p.Title, FontWeight.Black, 18.75f))
                    Text(
                        ui.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = dialogStyle(11f, p.Muted, FontWeight.Normal, 16.5f), modifier = Modifier.padding(top = 1.875.dp),
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(7.5.dp)).clickable(onClick = onDismiss).padding(3.75.dp)
                        .semantics { contentDescription = "بستن" },
                ) { LucideIcon(Lucide.X, 18.dp, p.Muted) }
            }
            Text(
                "با تأیید، این سند به‌طور کامل حذف می‌شود و مانده حساب‌های مرتبط به‌روزرسانی خواهد شد.",
                style = dialogStyle(11.25f, p.Soft, FontWeight.Normal, 22.5f),
            )
            Row(Modifier.padding(top = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(11.25.dp)).background(Rose600).clickable(onClick = onConfirm)
                        .padding(vertical = 9.375.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Trash2, 15.dp, Color.White)
                    Text("بله، حذف شود", style = dialogStyle(11.25f, Color.White, FontWeight.Bold))
                }
                Box(
                    Modifier.clip(RoundedCornerShape(11.25.dp)).background(p.ButtonBg).clickable(onClick = onDismiss)
                        .padding(horizontal = 15.dp, vertical = 9.375.dp),
                ) { Text("بازگشت به فرم", style = dialogStyle(11.25f, p.Soft, FontWeight.Bold)) }
            }
        }
    }
}

@Composable
fun LinkedDocumentNoticeDialog(notice: LinkedDocumentNotice, themeRaw: String?, onDismiss: () -> Unit) {
    val p = AddTransactionPalette.forTheme(themeRaw)
    Overlay(Color.Black.copy(alpha = 0.7f), onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().dialogPanel(p.Header, AmberBorder30, 15.dp).swallow().padding(18.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Text(notice.title, style = dialogStyle(13.125f, if (themeRaw == "light") p.BadgeText else Amber200, FontWeight.Black, 18.75f))
            Text(notice.message, style = dialogStyle(11.25f, p.Soft, FontWeight.Normal, 22.5f))
            Column(
                Modifier.fillMaxWidth().dialogPanel(p.Main.copy(alpha = 0.7f), p.PanelBorder, 11.25.dp).padding(11.25.dp),
                verticalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                notice.lines.forEach { Text(it, style = dialogStyle(11.25f, p.Soft, FontWeight.Normal)) }
                notice.resolutionLine?.let { Text(it, style = dialogStyle(11.25f, p.Soft, FontWeight.Normal)) }
                if (notice.moreCount > 0) Text("و ${notice.moreCount} سند مرتبط دیگر", style = dialogStyle(11.25f, p.Faint, FontWeight.Normal))
            }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.25.dp)).background(p.MoreBg).clickable(onClick = onDismiss)
                    .padding(horizontal = 15.dp, vertical = 9.375.dp),
                contentAlignment = Alignment.Center,
            ) { Text("متوجه شدم", style = dialogStyle(11.25f, p.Title, FontWeight.Bold)) }
        }
    }
}
