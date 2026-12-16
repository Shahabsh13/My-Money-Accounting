package com.maymoney.app.ui.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.AdvancedReportEntry
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText

/**
 * منوی حالت «پیشرفته» (`B` در `aq`) با ابعاد computed style مرجع `reports-adv-menu-*`: شش ردیف `p-4` با جعبهٔ آیکون ۴۵dp
 * (گرادیان `from-…` با آلفای ۲۰٪ و `via-…` با ۱۰٪، حاشیهٔ رنگی، نقطهٔ سفید ۳۰٪)، عنوان ۱۳٫۱۲۵/۹۰۰، زیرعنوان ۱۱ و «‹». در تم تیره ردیف‌ها درون
 * کارت `rounded-3xl` با فاصلهٔ ۳dp‌اند و در روشن کارت دیده نمی‌شود و ردیف‌ها تمام‌عرض با فاصلهٔ ۴dp (CSS 235). کادر «جستجو»
 * در WebView همیشه پنهان است (070) و رسم نمی‌شود. لمس ردیف فقط [onEntry] را می‌دهد (گزارش‌ها در 9-3…9-6).
 */
@Composable
fun AdvancedReportsMenu(entries: List<AdvancedReportEntry>, extras: ReportsExtrasPalette, onEntry: (String) -> Unit = {}) {
    val card = extras.MenuCard
    val inset = extras.MenuRowInset
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (card != null) Modifier.box(card, extras.MenuCardBorder, 22.5.dp) else Modifier)
            .padding(horizontal = if (inset) 1.dp else 0.dp, vertical = if (inset) 1.dp + 3.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(if (inset) 3.dp else 4.dp),
    ) {
        entries.forEachIndexed { i, entry -> MenuRow(entry, i, extras) { onEntry(entry.id) } }
    }
}

private fun iconOf(id: String): Lucide = when (id) {
    "summary" -> Lucide.Activity
    "pnl" -> Lucide.ChartPie
    "balances" -> Lucide.Wallet
    "statement" -> Lucide.Receipt
    "family" -> Lucide.Users
    else -> Lucide.Scale
}

@Composable
private fun MenuRow(entry: AdvancedReportEntry, index: Int, extras: ReportsExtrasPalette, onClick: () -> Unit) {
    val i = index.coerceIn(0, 5)
    Row(
        Modifier
            .fillMaxWidth()
            .height(77.dp)
            .box(extras.MenuRow, extras.MenuRowBorder, 14.dp)
            .tap(onClick)
            .padding(15.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(13.125.dp), verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(15.dp)
            Box(
                Modifier
                    .size(45.dp)
                    .clip(shape)
                    .background(extras.MenuIconBox)
                    .background(
                        Brush.linearGradient(
                            0f to ReportsExtrasPalette.MenuFrom[i].copy(alpha = 0.2f),
                            0.5f to ReportsExtrasPalette.MenuVia[i].copy(alpha = 0.1f),
                            1f to Color.Transparent,
                        ),
                    )
                    .border(1.dp, extras.MenuBorders[i], shape),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(iconOf(entry.id), 20.dp, extras.MenuIcons[i], strokeWidth = 2.3f)
                // `absolute top-1 right-1`: در RTL «Start» همان راست است.
                Box(
                    Modifier.align(Alignment.TopStart).padding(top = 4.75.dp, start = 4.75.dp).size(5.6.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                )
            }
            Column {
                WebText(entry.title, 13.125f, extras.MenuTitle, FontWeight.Black, lineHeight = 18.75f, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.75.dp))
                WebText(entry.subtitle, 11f, extras.MenuSubtitle, extras.MenuSubtitleWeight, lineHeight = 13.75f, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.padding(start = 7.5.dp)) { LucideIcon(Lucide.ChevronLeft, 18.dp, extras.MenuChevron) }
    }
}
