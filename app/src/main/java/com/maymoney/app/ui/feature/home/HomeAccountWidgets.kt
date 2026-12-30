package com.maymoney.app.ui.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * «کارت اقساط و وام‌های بانکی» (`loansCard` داشبورد + لوگوی وام اسکریپت 069 + عنوان فشردهٔ 127).
 * نشان «N وام فعال» در WebView با قانونی ناخواسته ۷px و بریده می‌شود؛ اینجا ۱۰px کامل (انحراف ثبت‌شده).
 */
@Composable
internal fun LoansWidget(ui: LoansUi, onAction: (HomeAction) -> Unit) {
    val open = { onAction(HomeAction.Loans) }
    WidgetCard(
        menuKey = "loansCard",
        title = "کارت اقساط و وام‌های بانکی",
        icon = Lucide.CreditCard,
        iconTint = HomeColors.Purple.icon,
        onHeaderClick = open,
        badge = ui.badgeText,
        badgeStyle = if (ui.hasLoans) WidgetBadgeStyle.Purple else WidgetBadgeStyle.Muted,
        action = WidgetHeaderAction("مشاهده وام‌ها", HomeColors.Purple.text, HomeColors.Purple.soft(0.2f), onClick = open),
        compact = true,
        iconContent = { LoanLogo(Modifier.size(20.dp)) },
    ) {
        val shape = RoundedCornerShape(15.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(HomeColors.WidgetSurface)
                .border(1.dp, HomeColors.Border, shape)
                .clickable(onClick = open)
                .padding(12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                IconBox(30.dp, HomeColors.LoanIconBg, HomeColors.LoanIconBorder) { LoanLogo(Modifier.size(22.dp)) }
                Column {
                    WebText(ui.titleText, 11.25f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 15f)
                    Row(modifier = Modifier.padding(top = 1.875.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText("مانده کل بدهی: ", 11f, HomeColors.TextMuted, lineHeight = 14.6667f)
                        WebText(ui.remainingText, 11f, HomeColors.Purple.amount, FontWeight.Bold, lineHeight = 14.6667f)
                    }
                }
            }
            LucideIcon(Lucide.ChevronLeft, 16.dp, HomeColors.TextFaint)
        }
    }
}

/** «حساب‌های بانکی» (`banksCard`): ردیف هر بانک فعال با لوگوی `Pa`، مبلغ و ورود به صورتحساب. */
@Composable
internal fun BanksWidget(rows: List<BankRowUi>, onAction: (HomeAction) -> Unit, onRow: (String) -> Unit = {}) {
    WidgetCard(
        menuKey = "banksCard",
        title = "حساب‌های بانکی",
        icon = Lucide.Landmark,
        iconTint = HomeColors.Sky.icon,
        onHeaderClick = null,
        badge = rows.takeIf { it.isNotEmpty() }?.let { HomeFormatter.count(it.size) + " بانک" },
    ) {
        val shape = RoundedCornerShape(15.dp)
        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(HomeColors.WidgetSurface)
                    .border(1.dp, HomeColors.Border, shape)
                    .padding(vertical = 23.5.dp),
                contentAlignment = Alignment.Center,
            ) { WebText("حساب بانکی فعالی ثبت نشده است.", 11.25f, HomeColors.EmptyStrongText, HomeColors.InheritedWeight, lineHeight = 15f) }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(HomeColors.WidgetSurface)
                    .border(1.dp, HomeColors.Border, shape)
                    .padding(1.dp),
            ) {
                rows.forEachIndexed { index, row ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.ListDivider))
                    // `U(xt)`: صورتحساب تمام‌صفحهٔ همین بانک (شناسهٔ سرفصل)؛ بی شناسه همان کنش قبلی.
                    BankRow(row) { row.accountId?.let(onRow) ?: onAction(HomeAction.BankStatement) }
                }
            }
        }
    }
}

@Composable
private fun BankRow(row: BankRowUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HomeColors.ListRowBackground)
            .clickable(onClick = onClick)
            .padding(13.125.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            BankLogo(row)
            Column {
                WebText(row.name, 11.25f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                Row(
                    modifier = Modifier.padding(top = 1.875.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                ) {
                    WebText("صورتحساب تفصیلی", 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 15f)
                    LucideIcon(Lucide.ChevronLeft, 11.dp, HomeColors.TextFaint)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            WebText(row.amountText, 11.25f, if (row.negative) HomeColors.Rose.amount else HomeColors.Emerald.amount, FontWeight.Black, lineHeight = 15f)
            LucideIcon(Lucide.ChevronLeft, 16.dp, HomeColors.RowChevron)
        }
    }
}

/** لوگوی `Pa` در ۴۰dp: تصویر رسمی روی رنگ بانک، یا آیکون پیش‌فرض SVG. */
@Composable
private fun BankLogo(row: BankRowUi) {
    val shape = RoundedCornerShape(15.dp)
    val bitmap = remember(row.logo) {
        row.logo?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(Color(row.background))
            .border(1.dp, HomeColors.Border, shape)
            .padding(1.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = row.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(1.875.dp))
        } else {
            val path = remember { PathParser().parsePathString(DEFAULT_BANK_ICON).toPath() }
            val iconColor = HomeColors.BankDefaultIcon
            Canvas(Modifier.fillMaxSize().padding(3.75.dp)) {
                val factor = size.minDimension / 48f
                scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(path, iconColor) }
            }
        }
    }
}

private const val DEFAULT_BANK_ICON =
    "M14 20L24 13L34 20V22H14V20ZM16 24H18V31H16V24ZM21 24H23V31H21V24ZM26 24H28V31H26V24ZM31 24H33V31H31V24ZM13 32H35V34H13V32Z"
