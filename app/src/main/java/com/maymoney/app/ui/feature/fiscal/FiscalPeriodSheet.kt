package com.maymoney.app.ui.feature.fiscal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.CssGap
import com.maymoney.app.ui.components.WebFracColumn
import com.maymoney.app.ui.components.cssHeight

/**
 * پنجرهٔ جزئیات دوره (`fixed inset-0 z-50` که روی ۳۹۳px تمام‌صفحه است): سربرگ ثابت (جعبهٔ `CalendarRange` زمردی/بنفش، عنوان،
 * «شروع تا پایان · وضعیت»، دکمهٔ بستن)، «اطلاعات و شاخص‌های مالی دوره» (دو جعبهٔ درآمد/هزینه و جعبهٔ خالص با «N سند مالی» یا
 * «تاریخ بسته شدن») و «عملیات حسابداری». دورهٔ باز: تراز آزمایشی (وصل)، «بستن اتوماتیک» و «بستن دستی» (وصل‌نشده)؛ دورهٔ بسته:
 * تراز اختتامیه و آرشیو (وصل) و «بازگشایی مجدد». باز/بسته بودن همان وضعیت کارت است (انتخاب موقت بند ۶). از C-9 بخش ۲ «بستن اتوماتیک»،
 * «بستن دستی» و «بازگشایی» پنجره‌های نوشتنی را باز می‌کنند؛ بازگشایی ناممکن (B129) کم‌رنگ و بی لمس با پیام زیر دکمه.
 */
@Composable
internal fun FiscalPeriodSheet(
    detail: FiscalDetailUi,
    p: FiscalYearsPalette,
    onClose: () -> Unit,
    onOpenTrial: () -> Unit,
    onOpenClosing: () -> Unit,
    onOpenArchive: () -> Unit,
    onUnwired: (FiscalYearsUnwiredAction) -> Unit,
) {
    val d = detail.detail
    Column(Modifier.fillMaxSize().background(p.Panel).fiscalTap {}) {
        Row(
            Modifier.fillMaxWidth().height(69.4.dp).padding(horizontal = 18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(37.5.dp).fiscalBox(
                    if (d.open) p.OpenBoxBg else p.ClosedBoxBg,
                    if (d.open) p.OpenBoxBorder else p.ClosedBoxBorder,
                    RoundedCornerShape(15.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.CalendarRange, 20.dp, if (d.open) p.OpenBoxIcon else p.ClosedBoxIcon)
            }
            Spacer(Modifier.width(9.375.dp))
            Column(Modifier.weight(1f)) {
                FT(d.title, 15f, p.Title, FontWeight.Black, 22.5f, mono = true)
                Spacer(Modifier.height(1.875.dp))
                Row(Modifier.height(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    FT(d.rangeText, 11.25f, p.Range, FontWeight.Normal, 15f, mono = true)
                    Spacer(Modifier.width(7.5.dp))
                    FT("·", 11.25f, p.Range, FontWeight.Normal, 15f)
                    Spacer(Modifier.width(7.5.dp))
                    FT(d.statusText, 11.25f, if (d.open) p.OpenStatusDetail else p.ClosedStatusDetail, FontWeight.Bold, 15f)
                }
            }
            Box(
                Modifier.size(31.3.dp).fiscalBox(p.CloseBg, null, CircleShape).fiscalTap(onClose)
                    .semantics { contentDescription = "بستن جزئیات دوره" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 20.dp, p.Muted)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        // A-4: پشتهٔ کسری (`WebFracColumn`) با ارتفاع CSS جعبه‌ها (آمار ۶۷٫۲۵، خالص ۶۳٫۵ باز / ۶۷٫۲۵ بسته)؛ پیش‌تر گرد کردن px
        // padding ۱۲٫۲۵ و سطرهای ۱۶٫۵/۲۲٫۵ «عملیات حسابداری» را ~۰٫۹dp پایین می‌برد.
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
          WebFracColumn(Modifier.fillMaxWidth().padding(horizontal = 18.75.dp)) {
            CssGap(18.75f)
            Row(Modifier.height(15.dp).cssHeight(15f), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.FileText, 14.dp, p.Emerald)
                Spacer(Modifier.width(5.625.dp))
                FT("اطلاعات و شاخص‌های مالی دوره", 11.25f, p.Muted, FontWeight.Bold, 15f)
            }
            CssGap(9.375f)
            Row(Modifier.fillMaxWidth().cssHeight(67.25f), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                StatBox(detail.incomeLabel, detail.incomeText, p.Income, p)
                StatBox(detail.expenseLabel, detail.expenseText, p.Expense, p)
            }
            CssGap(9.375f)
            val netColor = if (detail.netPositive) p.Net else p.NetLoss
            Row(
                Modifier.fillMaxWidth().cssHeight(if (d.open) 63.5f else 67.25f).fiscalBox(p.StatBg, p.Line, RoundedCornerShape(15.dp))
                    .padding(if (d.open) 12.25.dp else 14.125.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    FT(d.netLabel, 11f, p.StatLabel, FontWeight.Normal, 16.5f)
                    FT(detail.netText, 15f, netColor, FontWeight.Black, 22.5f, mono = true)
                }
                Spacer(Modifier.weight(1f))
                val docs = detail.documentText
                if (docs != null) {
                    FT(docs, 11.25f, p.StatLabel, FontWeight.Normal, 15f, mono = true)
                } else {
                    Column(horizontalAlignment = Alignment.End) {
                        FT("تاریخ بسته شدن:", 10f, p.ClosedAtLabel, FontWeight.Normal, 13.3333f)
                        FT(d.closedAtText.orEmpty(), 11.25f, p.ClosedAtValue, FontWeight.Normal, 15f, mono = true)
                    }
                }
            }
            CssGap(18.75f)
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line).cssHeight(1f))
            CssGap(7.5f)
            FT("عملیات حسابداری", 11.25f, p.SectionTitle, FontWeight.Bold, 15f, modifier = Modifier.cssHeight(15f))
            CssGap(7.5f)
            Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                if (d.open) {
                    Action(
                        Lucide.BookOpenCheck, p.SkyBoxBg, p.Sky, "چک و بازبینی حساب‌ها (تراز آزمایشی)",
                        "بررسی حساب‌های موقت (صفر می‌شوند) و حساب‌های دائم (منتقل می‌شوند)", p, onClick = onOpenTrial,
                    )
                    Action(
                        Lucide.Sparkles, FiscalYearsPalette.AutoBox, FiscalYearsPalette.White, "بستن اتوماتیک سال مالی",
                        "صفر شدن حساب‌های موقت، انتقال مانده‌های دائم و صدور اسناد", p,
                        bg = p.AutoBg, border = null, title = FiscalYearsPalette.White, titleWeight = FontWeight.Black,
                        sub = FiscalYearsPalette.AutoSub, chevron = FiscalYearsPalette.AutoChevron,
                    ) { onUnwired(FiscalYearsUnwiredAction.AUTO_CLOSE) }
                    Action(
                        Lucide.SlidersHorizontal, p.PurpleBoxBg, p.Purple, "بستن دستی سال مالی (گام‌به‌گام)",
                        "تنظیم تاریخ سند اختتامیه، سرفصل سود انباشته و نام دوره بعد", p,
                    ) { onUnwired(FiscalYearsUnwiredAction.MANUAL_CLOSE) }
                } else {
                    Action(
                        Lucide.Receipt, p.PurpleBoxBg, p.Purple, "مشاهده تراز و سند اختتامیه",
                        "مشاهده ریز مانده‌های منتقل شده و حساب‌های موقت صفر شده", p, onClick = onOpenClosing,
                    )
                    Action(Lucide.FileText, p.SkyBoxBg, p.Sky, "مشاهده اسناد و تراکنش‌های این سال", detail.archiveYearText, p, onClick = onOpenArchive)
                    // C-9 بخش ۲ (B129): نگهبان بازگشایی ⇒ دکمهٔ کم‌رنگ بی لمس و پیام فارسی زیر آن (حالت فقط Native، بی همتای WebView).
                    val blocked = detail.reopenBlocked
                    Action(
                        Lucide.RotateCcw, p.AmberBoxBg, p.AmberIcon, "بازگشایی مجدد سال مالی", "باز کردن دوره جهت اصلاح فاکتورها و اسناد", p,
                        bg = p.AmberBg, border = p.AmberBorder, title = p.AmberTitle, sub = p.AmberSub, chevron = p.AmberChevron,
                        enabled = blocked == null,
                    ) { onUnwired(FiscalYearsUnwiredAction.REOPEN) }
                    if (blocked != null) {
                        FT(blocked, 10f, p.AmberTitle, FontWeight.Normal, 15f, maxLines = 4, modifier = Modifier.padding(horizontal = 3.75.dp))
                    }
                }
            }
            CssGap(18.75f)
          }
        }
    }
}

/** جعبهٔ `p-3 rounded-2xl` درآمد/هزینه: برچسب ۱۱ (`mb-1`) و مبلغ ۱۳٫۱۲۵/۹۰۰ در سطر ۲۲٫۵ (۲dp پایین‌تر از بالای سطر). */
@Composable
private fun RowScope.StatBox(label: String, value: String, color: Color, p: FiscalYearsPalette) {
    Column(Modifier.weight(1f).fiscalBox(p.StatBg, p.Line, RoundedCornerShape(15.dp)).padding(12.25.dp)) {
        FT(label, 11f, p.StatLabel, FontWeight.Normal, 16.5f)
        Spacer(Modifier.height(3.75.dp))
        Box(Modifier.height(22.5.dp)) {
            FT(value, 13.125f, color, FontWeight.Black, 18.75f, mono = true, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/**
 * دکمهٔ عملیات (`w-full p-3.5 rounded-2xl`): جعبهٔ آیکون ۳۰ (`rounded-xl`)، فاصلهٔ ۹٫۳۷۵، عنوان ۱۱٫۲۵ و زیرنویس ۱۰ در سطرهای ۱۵،
 * و `ChevronLeft` ۱۸ در چپ.
 */
@Composable
private fun Action(
    icon: Lucide,
    iconBg: Color,
    iconColor: Color,
    titleText: String,
    subText: String,
    p: FiscalYearsPalette,
    bg: Color = p.ActionBg,
    border: Color? = p.Line,
    title: Color = p.ActionTitle,
    titleWeight: FontWeight = FontWeight.Bold,
    sub: Color = p.ActionSub,
    chevron: Color = p.Muted,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f).fiscalBox(bg, border, RoundedCornerShape(15.dp))
            // غیرفعال ⇒ گرهٔ معنایی خودش (بی لمس) تا متنش در لایهٔ لمس‌گیر پنجره (`fiscalTap {}` ریشه) ادغام نشود (B129؛ run 52470769880).
            .then(if (enabled) Modifier.fiscalTap(onClick) else Modifier.semantics(mergeDescendants = true) {})
            .padding(if (border != null) 14.125.dp else 13.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).fiscalBox(iconBg, null, RoundedCornerShape(11.25.dp)), contentAlignment = Alignment.Center) {
            LucideIcon(icon, 18.dp, iconColor)
        }
        Spacer(Modifier.width(9.375.dp))
        Column(Modifier.weight(1f)) {
            FT(titleText, 11.25f, title, titleWeight, 15f)
            FT(subText, 10f, sub, FontWeight.Normal, 15f, maxLines = 3)
        }
        LucideIcon(Lucide.ChevronLeft, 18.dp, chevron)
    }
}
