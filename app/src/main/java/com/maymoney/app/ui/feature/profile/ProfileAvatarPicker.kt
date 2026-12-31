package com.maymoney.app.ui.feature.profile

import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.ProfileAvatarColor
import com.maymoney.app.domain.model.ProfileEmojiGroup
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap
import com.maymoney.app.ui.feature.more.MorePalette

/**
 * انتخابگر آواتار درون صفحه (`m && …` در `Gq`، `rounded-2xl p-3.5 space-y-3`): سرخط «انتخاب آواتار و نماد کاربری:» با «نمایش
 * زنده در بالای صفحه»، سه گروه شکلک `Hq` (کاشی ۳۳٫۷۵، فاصلهٔ ۵٫۶۲۵؛ انتخاب‌شده زمینهٔ زمردی ۲۵٪، حاشیهٔ ۲ و `scale-105`)، خط جداکننده و
 * ۹ رنگ `mb` (۲۶٫۲۵؛ انتخاب‌شده `ring-2 ring-white scale-110` با ✓ سفید ۱۲، بقیه `opacity-60`). همه فقط در حافظه.
 */
@Composable
internal fun ProfileAvatarPicker(
    groups: List<ProfileEmojiGroup>,
    colors: List<ProfileAvatarColor>,
    selectedEmoji: String,
    selectedColor: String,
    light: Boolean,
    p: ProfilePalette,
    onEmoji: (String) -> Unit,
    onColor: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.CardBg).padding(14.125.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp), verticalAlignment = Alignment.CenterVertically) {
            FT("انتخاب آواتار و نماد کاربری:", 11.25f, p.PickerTitle, FontWeight.Bold, 15f)
            Spacer(Modifier.weight(1f))
            FT("نمایش زنده در بالای صفحه", 11f, p.PickerLive, FontWeight.Normal, 16.5f)
        }
        Spacer(Modifier.height(7.5.dp))
        groups.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.height(7.5.dp))
            // عنوان گروه span درون‌خطی در سطر ۱۸٫۷۵ (strut ۱۵/۲۲٫۵ والد)؛ مرکز متن ۱۱٫۵ زیر بالای گروه (مرجع `profile-avatar-*`).
            Box(Modifier.fillMaxWidth().height(18.75.dp)) {
                FT(group.title + ":", 10.5f, p.GroupTitle, FontWeight.Medium, 15.75f, modifier = Modifier.offset(y = 3.625.dp))
            }
            Spacer(Modifier.height(3.75.dp))
            EmojiGrid(group.emojis, selectedEmoji, p, onEmoji)
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
        Spacer(Modifier.height(7.5.dp))
        FT("رنگ پس‌زمینه آیکون:", 11.25f, p.PickerTitle, FontWeight.Bold, 15f)
        Spacer(Modifier.height(5.625.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            colors.forEach { color -> Swatch(color, color.id == selectedColor, light) { onColor(color.id) } }
        }
    }
}

private const val TILE = 33.75f
private const val TILE_GAP = 5.625f

/** `flex gap-1.5 flex-wrap`: هر سطر تا جایی که کاشی جا شود (در ۳۹۳dp هشت کاشی). */
@Composable
private fun EmojiGrid(emojis: List<String>, selected: String, p: ProfilePalette, onEmoji: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = (((maxWidth.value + TILE_GAP) / (TILE + TILE_GAP)).toInt()).coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP.dp)) {
            emojis.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(TILE_GAP.dp)) {
                    row.forEach { emoji -> EmojiTile(emoji, emoji == selected, p) { onEmoji(emoji) } }
                }
            }
        }
    }
}

@Composable
private fun EmojiTile(emoji: String, selected: Boolean, p: ProfilePalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Box(
        Modifier.size(TILE.dp)
            .graphicsLayer {
                val scale = if (selected) 1.05f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (selected) p.TileSelectedBg else p.TileBg)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.TileSelectedBorder else p.TileBorder, shape)
            .fiscalTap(onClick)
            .semantics { contentDescription = emoji },
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, maxLines = 1, softWrap = false, style = fiscalStyle(16.875f, p.Title, FontWeight.Normal, 26.25f))
    }
}

@Composable
private fun Swatch(color: ProfileAvatarColor, selected: Boolean, light: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val colors = MorePalette.avatarGradient(color.id, light)
    Box(
        Modifier.size(26.25.dp)
            .graphicsLayer {
                val scale = if (selected) 1.1f else 1f
                scaleX = scale
                scaleY = scale
                alpha = if (selected) 1f else 0.6f
            }
            .drawBehind {
                if (selected) {
                    // `ring-2 ring-white`: حلقهٔ ۲px بیرون جعبه.
                    val w = 2.dp.toPx()
                    drawRoundRect(
                        color = ProfilePalette.White,
                        topLeft = Offset(-w / 2f, -w / 2f),
                        size = Size(size.width + w, size.height + w),
                        cornerRadius = CornerRadius(11.25.dp.toPx() + w / 2f),
                        style = Stroke(w),
                    )
                }
            }
            .clip(shape)
            // `bg-gradient-to-tr`: از گوشهٔ پایین-چپ به بالا-راست.
            .background(Brush.linearGradient(colors, start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f)))
            .fiscalTap(onClick)
            .semantics { contentDescription = color.name },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) LucideIcon(Lucide.Check, 12.dp, ProfilePalette.White)
    }
}

