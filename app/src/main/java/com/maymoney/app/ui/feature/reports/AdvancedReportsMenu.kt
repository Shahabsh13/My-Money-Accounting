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
import com.maymoney.app.ui.feature.home.softCard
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
 * منوی حالت «پیشرفته» (`B` در `aq`) با ابعاد computed style مرجع `reports-adv-menu-*`: شش ردیف `p-4` با جعبهٔ آیکون ۴۵dp، عنوان
 * ۱۳٫۱۲۵/۹۰۰، زیرعنوان ۱۱ و «‹». **N22 (UI-M6، تأیید مالک):** WebView در تم تیره ردیف‌ها را درون کارت `rounded-3xl` (حاشیه‌دار) می‌کشید و
 * کاشی آیکون گرادیان + حلقهٔ رنگی ۳۰٪ + نقطهٔ سفید داشت؛ Native در هر دو تم ردیف‌ها را کارت‌های نرم جدا (`softCard`، فاصلهٔ ۷٫۵) روی صفحه
 * می‌کشد و کاشی آیکون فقط ته‌رنگ است. ترتیب، متن و لمس دست نخورده‌اند. کادر «جستجو»
 * در WebView همیشه پنهان است (070) و رسم نمی‌شود. لمس ردیف فقط [onEntry] را می‌دهد (گزارش‌ها در 9-3…9-6).
 */
@Composable
fun AdvancedReportsMenu(entries: List<AdvancedReportEntry>, extras: ReportsExtrasPalette, onEntry: (String) -> Unit = {}) {
    // N22 (UI-M6، تأیید مالک): بی کارت دربرگیرنده در هر دو تم — ردیف‌ها کارت‌های نرم جدا روی صفحه با فاصلهٔ ۷٫۵.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MENU_GAP)) {
        entries.forEachIndexed { i, entry -> MenuRow(entry, i, extras) { onEntry(entry.id) } }
    }
}

/** N22: فاصلهٔ ردیف‌های منو (کارت‌های جدا). */
internal val MENU_GAP = 7.5.dp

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
            // N22: کارت نرم (تیره سطح کارت خانه + خط ۹٪ + سایهٔ نرم؛ روشن سفید با سایه)، نه جعبهٔ حاشیه‌دار درون قاب.
            .softCard(extras.isLight, RoundedCornerShape(14.dp), extras.MenuRow)
            .tap(onClick)
            .padding(15.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(13.125.dp), verticalAlignment = Alignment.CenterVertically) {
            // N22: کاشی آیکون فقط ته‌رنگ هم‌خانوادهٔ آیکون، بی حلقهٔ رنگی و بی نقطهٔ تزئینی سفید (`absolute top-1 right-1` WebView معنایی نداشت).
            Box(
                Modifier.size(45.dp).clip(RoundedCornerShape(15.dp)).background(extras.MenuIcons[i].copy(alpha = extras.MenuIconTintAlpha)),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(iconOf(entry.id), 20.dp, extras.MenuIcons[i], strokeWidth = 2.3f)
            }
            Column {
                WebText(entry.title, 13.125f, extras.MenuTitle, FontWeight.Black, lineHeight = 18.75f, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.75.dp))
                WebText(entry.subtitle, 11f, extras.MenuSubtitle, extras.MenuSubtitleWeight, lineHeight = 13.75f, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.padding(start = 7.5.dp)) { LucideIcon(Lucide.ChevronLeft, 16.dp, extras.MenuChevron) }
    }
}
