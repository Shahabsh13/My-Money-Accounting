package com.maymoney.app.ui.feature.settings

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.SettingsRow
import com.maymoney.app.domain.model.SettingsRowKind
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ فقط-خواندنی «تنظیمات پایه» (بند ۵، `Rq` + `Ql` در 067) در تم تیره و روشن: سربرگ با دکمهٔ گرد برگشت (chevron) و
 * «تنظیمات پایه»، سپس چهار ردیف: «تنظیمات صفحه اول»، «قفل امنیتی» (فعال/غیرفعال)، «اعلان‌ها» (ساعت یادآوری · چک وام و قسط N روز)
 * و «جداسازی ارقام». ردیف چهارم WebView («واحد پول و جداسازی ارقام» با «ریال · …») به تصمیم صاحب پروژه بی‌گزینهٔ ریال/تومان
 * است. هر ردیف [onAction] را صدا می‌زند؛ فاز C (C-8): «قفل امنیتی»، «اعلان‌ها» و «جداسازی ارقام» پنجرهٔ نوشتنی خود را روی صفحه
 * باز می‌کنند ([SecurityDialog]، [NotificationsDialog]، [NumberFormatSheet])؛ «تنظیمات صفحه اول» تا C-8b. مثل WebView نوار پایین ندارد.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAction: (SettingsAction) -> Unit = {},
    securityActions: SecurityDialogActions = SecurityDialogActions(),
    notificationsActions: NotificationsDialogActions = NotificationsDialogActions(),
    numberFormatActions: NumberFormatDialogActions = NumberFormatDialogActions(),
) {
    val density = LocalDensity.current
    val p = SettingsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState()),
            ) {
                Header(state.title, p, onBack)
                val view = state.view
                if (view != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = if (p.cards) 8.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(if (p.cards) 8.dp else 0.dp),
                    ) {
                        view.rows.forEachIndexed { i, row ->
                            SettingRow(row, i, p) { onAction(action(row.kind)) }
                        }
                    }
                }
            }
            state.security?.let { SecurityDialog(it, state.themeRaw, securityActions) }
            state.notifications?.let { NotificationsDialog(it, state.themeRaw, notificationsActions) }
            state.numberFormat?.let { NumberFormatSheet(it, state.themeRaw, numberFormatActions) }
        }
    }
}

private fun action(kind: SettingsRowKind): SettingsAction = when (kind) {
    SettingsRowKind.HOME_WIDGETS -> SettingsAction.HOME_WIDGETS
    SettingsRowKind.SECURITY -> SettingsAction.SECURITY
    SettingsRowKind.NOTIFICATIONS -> SettingsAction.NOTIFICATIONS
    SettingsRowKind.NUMBER_FORMAT -> SettingsAction.NUMBER_FORMAT
}

private fun icon(kind: SettingsRowKind): Lucide = when (kind) {
    SettingsRowKind.HOME_WIDGETS -> Lucide.LayoutGrid
    SettingsRowKind.SECURITY -> Lucide.Fingerprint
    SettingsRowKind.NOTIFICATIONS -> Lucide.CalendarPlus
    SettingsRowKind.NUMBER_FORMAT -> Lucide.Coins
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(bg: Color?, border: Color?, shape: Shape): Modifier {
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

/** متن با اندازه/ارتفاع خط px وب؛ [mono] = `font-mono` WebView (وزیرمتن + `tnum`). */
@Composable
private fun T(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text = text,
        // A-3: جعبهٔ سطر CSS (`webLineBox`): عنوان ۱۳٫۱۲۵/۱۸٫۷۵ و زیرنویس ۱۱/۱۶٫۵ با ارتفاع طبیعی وزیرمتن ~۰٫۶–۰٫۹dp از مرجع دور بودند.
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = 1,
        softWrap = false,
        overflow = overflow,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            color = color,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
            textDirection = TextDirection.Rtl,
            textAlign = TextAlign.Start,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebText.Motion,
        ),
    )
}

/**
 * `header`: پدینگ ۱۳٫۱۲۵/۱۵، دکمهٔ گرد ۳۳٫۳ (`p-1.5 -mr-1.5`، chevron ۲۲ چرخیده) و فاصلهٔ ۱۱٫۲۵ تا عنوان ۱۵/۹۰۰؛ خط پایین ۱px.
 */
@Composable
private fun Header(title: String, p: SettingsPalette, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.Page)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 9.375.dp, end = 15.dp, top = 13.125.dp, bottom = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(33.25.dp).box(p.BackBg, null, CircleShape).tap(onBack).semantics { contentDescription = "بازگشت" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.ChevronRight, 22.dp, p.BackIcon)
            }
            Spacer(Modifier.width(11.25.dp))
            T(title, 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.HeaderBorder))
    }
}

/**
 * ردیف `Ql`: پدینگ ۱۳٫۱۲۵/۱۵؛ جعبهٔ آیکون ۴۱٫۲۵ (گوشهٔ ۱۵، حاشیه، رنگ کم‌رنگ و نقطهٔ سفید)، فاصلهٔ ۱۳٫۱۲۵، عنوان ۱۳٫۱۲۵/۷۰۰ و
 * زیرنویس ۱۱ (کوتاه‌شده با «…»)، سپس `mr-2` ۷٫۵، نشان مقدار ۱۰٫۵/۵۰۰ (ارقام `font-mono`) و chevron ۱۸. تیره: خط پایین؛ روشن: کارت.
 */
@Composable
private fun SettingRow(row: SettingsRow, index: Int, p: SettingsPalette, onClick: () -> Unit) {
    val base = if (p.cards) {
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(16.dp), p.RowBg)
    } else {
        Modifier.fillMaxWidth().background(p.RowBg)
    }
    Column(base.tap(onClick)) {
        Row(
            // روشن: حاشیهٔ ۱px کارت در CSS جا می‌گیرد ولی در Compose روی محتوا کشیده می‌شود ⇒ پدینگ ۱dp بیشتر (ارتفاع ۶۹٫۵).
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = if (p.cards) 16.dp else 15.dp, vertical = if (p.cards) 14.125.dp else 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(icon(row.kind), p.Tints[index % 4], p.Icons[index % 4], p)
            Spacer(Modifier.width(13.125.dp))
            Column(Modifier.weight(1f)) {
                T(row.title, 13.125f, p.RowTitle, FontWeight.Bold, lineHeight = 18.75f)
                Spacer(Modifier.height(1.875.dp))
                T(row.subtitle, 11f, p.RowSubtitle, lineHeight = 16.5f, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(7.5.dp))
            Box(
                modifier = Modifier.box(p.BadgeBg, p.BadgeBorder, RoundedCornerShape(11.25.dp))
                    .padding(horizontal = 10.375.dp, vertical = 4.75.dp), // پدینگ CSS + حاشیهٔ ۱
            ) {
                T(row.badge, 10.5f, p.BadgeText, FontWeight.Medium, lineHeight = 15.75f, mono = true)
            }
            Spacer(Modifier.width(7.5.dp))
            LucideIcon(Lucide.ChevronLeft, 18.dp, p.Chevron)
        }
        if (!p.cards) Box(Modifier.fillMaxWidth().height(1.dp).background(p.RowBorder))
    }
}

/** جعبهٔ ۴۱٫۲۵ با حاشیهٔ ۱، لایهٔ رنگی `inset-0 opacity-20`، آیکون ۲۰ (`strokeWidth` ۲٫۲) و نقطهٔ سفید ۳٫۷۵ گوشهٔ بالا-راست. */
@Composable
private fun IconBox(icon: Lucide, tint: Color, color: Color, p: SettingsPalette) {
    val shape = RoundedCornerShape(15.dp)
    Box(Modifier.size(41.25.dp).box(p.IconBoxBg, p.IconBoxBorder, shape), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().padding(1.dp).background(tint))
        LucideIcon(icon, 20.dp, color, strokeWidth = 2.2f)
        Box(
            Modifier.align(Alignment.TopStart).padding(start = 4.75.dp, top = 4.75.dp).size(3.75.dp)
                .clip(CircleShape).background(p.Dot),
        )
    }
}
