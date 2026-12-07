package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.CategoryPeriod

/** زبانه‌های بازه (`gg`) و هزینه/درآمد مشترک دو نمودار سرفصل خانه. */
private val periodLabels = listOf(CategoryPeriod.Today to "امروز (ساعتی)", CategoryPeriod.Days7 to "۷ روزه", CategoryPeriod.Days14 to "۱۴ روزه", CategoryPeriod.Days30 to "یک ماهه")

@Composable
internal fun ChartPeriodTabs(selected: CategoryPeriod, onPeriod: (CategoryPeriod) -> Unit, modifier: Modifier, includeToday: Boolean) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
            .padding(2.875.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        periodLabels.filter { includeToday || it.first != CategoryPeriod.Today }.forEach { (period, label) ->
            val active = period == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.5.dp))
                    .then(if (active) Modifier.background(HomeColors.TabActive) else Modifier)
                    .clickable { onPeriod(period) }
                    .padding(horizontal = 7.5.dp, vertical = 1.875.dp),
            ) {
                WebText(
                    label, 10f, if (active) HomeColors.White else HomeColors.TextMuted,
                    if (active) FontWeight.Black else FontWeight.Bold, lineHeight = 15f,
                )
            }
        }
    }
}

@Composable
internal fun ChartModeTabs(expense: Boolean, onMode: (Boolean) -> Unit, expenseLabel: String, incomeLabel: String, horizontalPadding: Dp) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
            .padding(2.875.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeTab(expenseLabel, HomeColors.Rose, expense, horizontalPadding) { onMode(true) }
        ModeTab(incomeLabel, HomeColors.Emerald, !expense, horizontalPadding) { onMode(false) }
    }
}

@Composable
private fun ModeTab(label: String, tone: HomeTone, active: Boolean, horizontalPadding: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(7.5.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .then(if (active) Modifier.background(tone.soft(0.2f)).border(1.dp, tone.softBorder(0.3f), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = if (active) horizontalPadding + 1.dp else horizontalPadding, vertical = if (active) 4.75.dp else 3.75.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        Box(Modifier.size(7.5.dp).clip(RoundedCornerShape(50)).background(tone.solid))
        WebText(
            label, 11.25f, if (active) tone.text else HomeColors.ModeTabInactiveText,
            if (active) HomeColors.ModeTabActiveWeight else HomeColors.ModeTabInactiveWeight, lineHeight = 15f,
        )
    }
}

