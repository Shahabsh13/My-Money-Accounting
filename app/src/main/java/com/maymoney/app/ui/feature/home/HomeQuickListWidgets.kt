package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * «میانبرهای سریع» (داشبورد `Ji` + خالی 107): نشان تعداد، دکمهٔ «تنظیم میانبرها»، کاشی‌های ۷۵dp با پیمایش افقی.
 * ابعاد از computed صفحهٔ WebView در ۳۹۳dp. سایهٔ مربع آیکون (`shadow-md`) رسم نمی‌شود.
 */
@Composable
internal fun ShortcutsWidget(items: List<ShortcutUi>, onAction: (HomeAction) -> Unit) {
    WidgetCard(
        title = "میانبرهای سریع",
        icon = Lucide.Zap,
        iconTint = HomeColors.Amber.icon,
        onHeaderClick = null,
        badge = items.takeIf { it.isNotEmpty() }?.let { HomeFormatter.count(it.size) },
        action = WidgetHeaderAction("تنظیم میانبرها", HomeColors.Amber.icon, labelColor = HomeColors.ShortcutsActionLabel) {
            onAction(HomeAction.ShortcutSettings)
        },
    ) {
        if (items.isEmpty()) {
            WidgetEmptyBox(
                "میانبری تعریف نشده", "برای ثبت سریع، یک میانبر جدید بسازید.", dashed = true,
                modifier = Modifier.fillMaxWidth().padding(top = 1.875.dp, bottom = 3.75.dp),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 1.875.dp, bottom = 3.75.dp),
                horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            ) {
                // `fe(xt)`: فرم ثبت با قالب میانبر باز می‌شود؛ تا مرحلهٔ ۵د فقط فرم همان نوع.
                items.forEach { item ->
                    ShortcutTile(item) {
                        onAction(
                            when (item.kind) {
                                ShortcutKind.Income -> HomeAction.Income
                                ShortcutKind.Transfer -> HomeAction.Transfer
                                else -> HomeAction.Expense
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(item: ShortcutUi, onClick: () -> Unit) {
    val (tone, icon) = when (item.kind) {
        ShortcutKind.Expense -> HomeColors.Rose to Lucide.ArrowUpLeft
        ShortcutKind.Income -> HomeColors.Emerald to Lucide.ArrowDownRight
        ShortcutKind.Transfer -> HomeColors.Sky to Lucide.ArrowLeftRight
        ShortcutKind.Other -> HomeColors.Amber to Lucide.Zap
    }
    val light = HomeColors.isLight
    val shape = RoundedCornerShape(15.dp)
    Column(
        modifier = Modifier
            .width(75.dp)
            .height(94.25.dp)
            .clip(shape)
            .background(tone.soft(0.1f))
            .border(1.dp, tone.softBorder(0.2f), shape)
            .clickable(onClick = onClick)
            .padding(10.375.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(37.5.dp).clip(RoundedCornerShape(11.25.dp)).background(tone.solid),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, 20.dp, HomeColors.IconOnSolid, strokeWidth = 2.4f) }
        Box(Modifier.height(5.625.dp))
        WebText(item.name, 11.25f, tone.icon, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
        // تم روشن: اسکریپت 901 زیرنویس را مات (opacity 1) و تیره‌تر می‌کند؛ برچسب بدون مبلغ وزن ۵۰۰ می‌گیرد.
        WebText(
            item.subText, 9f, if (light) tone.text else tone.icon,
            if (item.amountShown) FontWeight.Normal else HomeColors.InheritedWeight,
            lineHeight = 13.5f, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 1.875.dp).alpha(if (light) 1f else if (item.amountShown) 0.8f else 0.7f),
        )
    }
}

/**
 * «تراکنش‌های دوره‌ای و سررسیدها»: عنوان فشرده (اسکریپت 127)، کارت‌های حداقل ۱۷۰dp با عرض محتوا.
 * لمس کارت یا «مشاهده سررسیدها» صفحهٔ سررسیدها را باز می‌کند.
 */
@Composable
internal fun RecurringWidget(items: List<RecurringCardUi>, onAction: (HomeAction) -> Unit) {
    val open = { onAction(HomeAction.Recurring) }
    WidgetCard(
        title = "تراکنش‌های دوره‌ای و سررسیدها",
        icon = Lucide.Repeat,
        iconTint = HomeColors.Purple.icon,
        onHeaderClick = null,
        badge = items.takeIf { it.isNotEmpty() }?.let { HomeFormatter.count(it.size) },
        action = WidgetHeaderAction("مشاهده سررسیدها", HomeColors.Purple.icon, labelColor = HomeColors.RecurringActionLabel, onClick = open),
        compact = true,
    ) {
        if (items.isEmpty()) {
            WidgetEmptyBox("هیچ تراکنش دوره‌ای فعالی ثبت نشده است.", null, dashed = false, modifier = Modifier.fillMaxWidth())
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 1.875.dp, bottom = 3.75.dp),
                horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            ) { items.forEach { RecurringCard(it, open) } }
        }
    }
}

@Composable
private fun RecurringCard(item: RecurringCardUi, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val lineColor = HomeColors.Border
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = 170.dp)
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.WidgetIconBorder, shape)
            .clickable(onClick = onClick)
            .padding(12.25.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.75.dp, Alignment.Start),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.625.dp))
                    .background(HomeColors.Purple.soft(0.15f))
                    .padding(horizontal = 5.625.dp, vertical = 1.875.dp),
            ) { WebText(item.frequencyText, 10f, HomeColors.Purple.text, FontWeight.Bold, lineHeight = 15f) }
            Box(Modifier.weight(1f))
            WebText(item.dueText, 9f, HomeColors.TextMuted, lineHeight = 13.5f)
        }
        Column(modifier = Modifier.fillMaxWidth().padding(top = 5.625.dp + 3.75.dp, bottom = 3.75.dp).height(37.5.dp)) {
            WebText(item.title, 11.25f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            WebText(item.amountText, 11f, HomeColors.Purple.amount, FontWeight.Black, lineHeight = 16.5f, modifier = Modifier.padding(top = 4.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.5.dp)
                .drawBehind { drawLine(lineColor, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx()) }
                .padding(top = 6.625.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                    LucideIcon(Lucide.Clock, 11.dp, HomeColors.Purple.icon)
                    WebText("زمان‌بندی‌شده", 10f, HomeColors.EmptyStrongText, HomeColors.InheritedWeight, lineHeight = 15f)
                }
                LucideIcon(Lucide.ChevronLeft, 12.dp, HomeColors.TextFaint)
            }
        }
    }
}

/** جعبهٔ خالی ویجت: نقطه‌چین با دو خط (اسکریپت 107) یا ساده با یک خط (هسته). */
@Composable
internal fun WidgetEmptyBox(title: String, subtitle: String?, dashed: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(15.dp)
    val dashColor = HomeColors.Border
    Column(
        modifier = modifier
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .then(
                if (dashed) {
                    Modifier.drawBehind {
                        val stroke = 1.dp.toPx()
                        drawRoundRect(
                            color = dashColor,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius(15.dp.toPx() - stroke / 2),
                            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * stroke, 3 * stroke))),
                        )
                    }
                } else {
                    Modifier.border(1.dp, HomeColors.Border, shape)
                },
            )
            .padding(horizontal = 12.25.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WebText(title, 11.25f, HomeColors.EmptyStrongText, FontWeight.Medium, lineHeight = 15f)
        if (subtitle != null) {
            WebText(subtitle, 10f, HomeColors.EmptySubText, FontWeight.Medium, lineHeight = 13.3333f, modifier = Modifier.padding(top = 3.75.dp))
        }
    }
}

