package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * UI-M4 (نمونهٔ طراحی ۴؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۵:۵۶؛ فقط ظاهر): برچسب‌های یک ردیف (سند مرکب، کارمزد، وضعیت چک، عطف به #، اصلاح در #،
 * پروژه، عضو خانواده) در **یک خط جدا** زیر عنوان. خط هرگز نمی‌شکند و چیزی بریده نمی‌شود: اگر جا نشود همان خط افقی پیمایش می‌شود
 * (`horizontalScroll`، در RTL از راست). هر برچسب چیپ کوچک با آیکون و رنگ هم‌خانوادهٔ خودش از [HomePalette] (دو تم).
 */
internal enum class RowTagKind { Compound, Fee, Check, Reversal, Corrected, Project, Family }

/**
 * یک برچسب: [text] متن دیدنی؛ [description] متن کامل برای دسترس‌پذیری (مثلاً «پروژه: بازسازی» وقتی فقط «بازسازی» با آیکون پوشه دیده
 * می‌شود)؛ [onClick] لمس برچسب (مثل «اصلاح در # N ↗»).
 */
internal data class RowTag(val kind: RowTagKind, val text: String, val description: String = text, val onClick: (() -> Unit)? = null)

/** برچسب آزمون خط برچسب‌ها. */
internal const val ROW_TAGS_TAG = "row-tags"

/** آیکون و رنگ هر نوع برچسب در تم فعلی. */
internal fun HomePalette.rowTagStyle(kind: RowTagKind): Pair<Lucide, Color> = when (kind) {
    RowTagKind.Compound -> Lucide.Layers to Purple.icon
    RowTagKind.Fee -> Lucide.Coins to Amber.icon
    RowTagKind.Check -> Lucide.FileCheck2 to Amber.icon
    RowTagKind.Reversal -> Lucide.RotateCcw to Amber.icon
    RowTagKind.Corrected -> Lucide.CircleAlert to Rose.icon
    RowTagKind.Project -> Lucide.FolderKanban to Purple.icon
    RowTagKind.Family -> Lucide.Users to Sky.icon
}

/** خط تک‌سطری برچسب‌ها با پیمایش افقی وقتی جا نشود. */
@Composable
internal fun RowTagsLine(tags: List<RowTag>, modifier: Modifier = Modifier) {
    if (tags.isEmpty()) return
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(ROW_TAGS_TAG),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tags.forEach { RowTagChip(it) }
    }
}

@Composable
internal fun RowTagChip(tag: RowTag) {
    val p = LocalHomePalette.current
    val (icon, tint) = p.rowTagStyle(tag.kind)
    val onClick = tag.onClick
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).background(tint.copy(alpha = p.IconChipAlpha + if (p.isLight) 0f else 0.04f))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .clearAndSetSemantics {
                contentDescription = tag.description
                text = AnnotatedString(tag.text)
            }
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 9.dp, tint)
        Spacer(Modifier.width(2.5.dp))
        WebText(tag.text, 9f, tint, FontWeight.Bold, lineHeight = 12.5f)
    }
}
