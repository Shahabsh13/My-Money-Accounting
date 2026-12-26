package com.maymoney.app.ui.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * «آخرین تراکنش‌ها» (`recentTransactions` داشبورد + نشانهٔ 189/069/106 + برچسب تاریخ 105 + حالت خالی 107).
 * زیرعنوان «۵ سند مالی اخیر» در WebView با CSS پنهان است و اینجا هم نمی‌آید.
 */
@Composable
internal fun RecentTransactionsWidget(rows: List<RecentRowUi>, onAction: (HomeAction) -> Unit, onOpenTransaction: (Int) -> Unit) {
    WidgetCard(
        menuKey = "recentTransactions",
        title = "آخرین تراکنش‌ها",
        icon = Lucide.ArrowLeftRight,
        iconTint = HomeColors.EmeraldStrong,
        onHeaderClick = null,
        action = WidgetHeaderAction("مشاهده همه", HomeColors.EmeraldStrong, labelColor = HomeColors.RecentActionLabel) {
            onAction(HomeAction.AllTransactions)
        },
    ) {
        val shape = RoundedCornerShape(15.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(HomeColors.WidgetSurface)
                .border(1.dp, HomeColors.Border, shape)
                .padding(1.dp),
        ) {
            if (rows.isEmpty()) {
                WidgetEmptyBox(
                    "تراکنشی ثبت نشده",
                    "پس از ثبت تراکنش، آخرین موارد در اینجا نمایش داده می‌شوند.",
                    dashed = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                rows.forEachIndexed { index, row ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.ListDivider))
                    RecentRow(row) { onOpenTransaction(row.position) }
                }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun kindColor(kind: RecentKind): Color = when (kind) {
    RecentKind.Income -> HomeColors.Emerald.amount
    RecentKind.Expense -> HomeColors.Rose.amount
    RecentKind.Transfer -> HomeColors.Sky.amount
    RecentKind.Reversal -> HomeColors.Amber.amount
    RecentKind.Other -> HomeColors.TextMuted
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentRow(row: RecentRowUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HomeColors.ListRowBackground)
            .clickable(onClick = onClick)
            .padding(13.125.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        RecentIconBox(row.icon)
        Column(modifier = Modifier.weight(1f)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                verticalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                if (row.title.isEmpty()) {
                    Box(Modifier.size(0.dp))
                } else {
                    WebText(
                        row.title, 11.25f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 15f,
                        modifier = Modifier.align(Alignment.CenterVertically), overflow = TextOverflow.Ellipsis,
                    )
                }
                row.reversalNumber?.let { number ->
                    RowBadge(HomeColors.Amber, Lucide.RotateCcw, "عطف به #", number, Modifier.align(Alignment.CenterVertically))
                }
                if (row.corrected) {
                    RowBadge(HomeColors.Rose, Lucide.CircleAlert, "اصلاح‌شده", null, Modifier.align(Alignment.CenterVertically))
                }
            }
            WebText(
                row.account, 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 15f,
                modifier = Modifier.padding(top = 3.75.dp), overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            WebText(row.amountText, 11.25f, kindColor(row.kind), FontWeight.Black, lineHeight = 15f)
            WebText(row.dateText, 10f, HomeColors.TextMuted, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp))
        }
    }
}

/** مربع ۴۴px (`w-11 h-11`) با ظاهر `.hesabno-recent-account-logo` (235). */
@Composable
private fun RecentIconBox(icon: RecentIcon) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .size(41.25.dp)
            .clip(shape)
            .background(HomeColors.RecentLogoBg)
            .border(1.dp, HomeColors.RecentLogoBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (icon) {
            is RecentIcon.Glyph -> Text(
                icon.text,
                style = TextStyle(fontSize = 22.sp, lineHeight = 22.sp, textAlign = TextAlign.Center),
            )
            RecentIcon.Loan -> LoanLogo(Modifier.size(30.dp))
            is RecentIcon.Bank -> {
                val bitmap = remember(icon.logo) { BitmapFactory.decodeByteArray(icon.logo, 0, icon.logo.size)?.asImageBitmap() }
                val markShape = RoundedCornerShape(6.dp)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(markShape)
                        .background(HomeColors.BankMarkBg)
                        .border(1.dp, HomeColors.BankMarkBorder, markShape)
                        .padding(2.dp),
                ) {
                    if (bitmap != null) Image(bitmap, icon.shortName, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
            }
        }
    }
}
