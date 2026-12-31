package com.maymoney.app.ui.feature.reports

import androidx.compose.foundation.shape.RoundedCornerShape
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn
import kotlin.math.max

/** کنش‌های صفحهٔ «ترازنامه آزمایشی» (یک پارامتر به‌جای پانزده). */
class TrialBalanceActions(
    val onBack: () -> Unit = {},
    val onColumns: (Boolean) -> Unit = {},
    val onExport: () -> Unit = {},
    /** «خروجی PDF» (فاز C، C-9b)؛ پیش‌فرض همان [onExport] برای سازگاری. */
    val onExportPdf: () -> Unit = onExport,
    val onSearch: (String) -> Unit = {},
    val onNoZero: () -> Unit = {},
    val onOpenPeriodSheet: () -> Unit = {},
    val onClosePeriodSheet: () -> Unit = {},
    val onPeriod: (String) -> Unit = {},
    val onGroup: (String) -> Unit = {},
    val onCloseGroup: () -> Unit = {},
    val onGroupSearch: (String) -> Unit = {},
    val onGroupNoZero: () -> Unit = {},
    val onToggleRow: (String) -> Unit = {},
    val onStatement: (String) -> Unit = {},
    val onCloseStatement: () -> Unit = {},
    val onDocument: (Int) -> Unit = {},
    val onAction: (HomeAction) -> Unit = {},
    val onHome: () -> Unit = {},
)

/**
 * «ترازنامه آزمایشی استاندارد» (`tq`، بند 9-6) تیره/روشن: کارت سربرگ (بازه، ۲/۴ ستونه، اکسل/PDF، اختلاف و جمع تراز)، جست‌وجو و
 * «بدون صفر»، جدول سرفصل‌ها با ستون اول چسبان و جمع، دکمهٔ تقویم و نوار پایین؛ برگهٔ «فیلتر بازه زمانی»، پنجرهٔ تمام‌صفحهٔ سرفصل
 * (ردیف باز با زیرحساب‌ها، جمع پایین) و «ریز صورتحساب». ابعاد از computed style مرجع‌های `reports-trial{,-4col,-group,-period}-*`؛
 * فقط-خواندنی.
 */
@Composable
fun TrialBalanceScreen(state: TrialBalanceUiState, modifier: Modifier = Modifier, actions: TrialBalanceActions = TrialBalanceActions()) {
    val density = LocalDensity.current
    val p = TrialPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        Box(modifier.fillMaxSize().background(p.Page)) {
            Box(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState())
                    // B193 (N16): بی نوار زبانه ⇒ پایین فقط جای دکمهٔ تقویم.
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 30.dp + 60.dp),
            ) {
                if (state.loaded) {
                    EiStack(11.25.dp, heights = listOf(117.5.dp, 43.dp, null)) {
                        HeaderCard(state, p, actions)
                        SearchBar(state.search, state.noZero, p, 43.dp, actions.onSearch, actions.onNoZero, 7.5.dp, 7.5.dp, 26.dp)
                        MainTable(state, p, actions)
                    }
                } else {
                    // N25 (B206): اسکلت تا رسیدن دادهٔ اول (به‌جای صفحهٔ خالی).
                    com.maymoney.app.ui.feature.home.ScreenSkeleton()
                }
            }
            // `fixed bottom-24 left-5`: لبهٔ فیزیکی چپ، مستقل از RTL. B193 (N16، UI-M4، تأیید مالک ۲۰۲۶-۱۲-۳۱): ترازنامه صفحهٔ
            // تمام‌صفحه است و نوار زبانه‌ها (خانه/تراکنش‌ها/گزارش‌ها/بیشتر) را نشان نمی‌دهد؛ دکمه هم‌فاصلهٔ لبهٔ پایین می‌نشیند.
            Fab(p, Modifier.align(AbsoluteAlignment.BottomLeft).absolutePadding(left = 18.75.dp, bottom = 22.5.dp), actions.onOpenPeriodSheet)
            if (state.periodSheet) PeriodSheet(state, p, actions)
            state.group?.let { GroupModal(it, state.fourColumns, p, actions) }
            state.statement?.let { StatementOverlay(it, p, actions) }
        }
    }
}

/** B193: رنگ زمینهٔ ترازنامه برای نوار پایین سیستم (D1) بیرون از بسته. */
object TrialBalanceScreenColors {
    fun page(themeRaw: String?): Color = TrialPalette.forTheme(themeRaw).Page
}

/** رنگ‌های `tq` در دو تم از مرجع‌های `reports-trial*-{dark,light}` (oklab/oklch به sRGB)؛ سازندهٔ تک‌پارامتری. */
internal class TrialPalette private constructor(val light: Boolean) {
    private fun c(dark: Long, light: Long) = Color(if (this.light) light else dark)

    /**
     * وزن متن در تم روشن: CSS روشن فقط وزن متن‌های کارت بالا (عنوان، تراشهٔ بازه، اختلاف/موازنه، «بدون صفر») و زیرعنوان پنجره را ۵۰۰
     * می‌کند (dumpهای روشن)؛ بقیه (جدول، پنجره، برگه) همان وزن تیره را دارند.
     */
    fun w(dark: FontWeight): FontWeight = if (light) FontWeight.Medium else dark

    val Page = c(0xFF0B111A, 0xFFDFE8EE)
    val Card = c(0xFF181B20, 0xFFEEF3F6)
    val Line = c(0xFF39414D, 0xFFC8D5DE)
    val RowLine = c(0xFF39414D, 0xFFE2E8F0)
    val Button = c(0xFF252A32, 0xFFE1E8ED)
    val Title = c(0xFFF8FAFC, 0xFF26343E)
    val Text200 = c(0xFFE5E7EB, 0xFF475569)
    val Text300 = c(0xFFCBD5E1, 0xFF475569)
    val Muted = c(0xFF94A3B8, 0xFF475569)
    val MutedText = c(0xFF94A3B8, 0xFF445266)
    val Muted500 = c(0xFF64748B, 0xFF8796A3)
    val Zero = c(0xFF44403B, 0xFF3D4657)
    val Sky = c(0xFF00BCFF, 0xFF2E6786)
    val Sky300 = c(0xFF74D4FF, 0xFF26536F)
    val SkyBg = c(0x2600A6F4, 0xFFE8F1F6)
    val SkyBg20 = c(0x3300A6F4, 0xFFE8F1F6)
    val SkyBorder = c(0x4D00A6F4, 0xFFB6CCD9)
    val SkyBadgeBg = c(0x1A00A6F4, 0xFFE8F1F6)
    val SkyBadgeBorder = c(0x3300A6F4, 0xFFB6CCD9)
    val Seg = c(0xFF101214, 0xFFD9E3E9)
    val SegActive = c(0xFF00A6F4, 0xFF5C90AC)
    val SegText = c(0xFF94A3B8, 0xFF475569)
    val Emerald = c(0xFF00D492, 0xFF007B40)
    val Rose = c(0xFFFF637E, 0xFFC91C36)
    val Amber = c(0xFFFFB900, 0xFF986F14)
    val AmberText = c(0xFFFFB900, 0xFF614C1D)
    val Input = c(0xFF181B20, 0xFFF8FAFB)
    val InputText = c(0xFFF8FAFC, 0xFF17212B)
    val InputBorder = c(0xFF39414D, 0xFFC3D1DB)
    val Toggle = c(0xFF252A32, 0xFFF1F5F9)
    val ToggleBorder = c(0xFF39414D, 0xFFE2E8F0)
    val Head = c(0xFF20242B, 0xFFE6EDF1)
    val HeadFirst = c(0xFF181B20, 0xFFE6EDF1)
    val Row = c(0xFF252A32, 0xFFE1E8ED)
    val Sticky = c(0xFF181B20, 0xFFEEF3F6)

    /** خانهٔ چسبان ردیف‌های پنجرهٔ سرفصل (روشن `rgb(230,237,241)`، تیره همان [Sticky]). */
    val ModalSticky = c(0xFF181B20, 0xFFE6EDF1)
    val Foot = c(0xFF101214, 0xFFD9E3E9)
    val FootFirst = c(0xFF181B20, 0xFFD9E3E9)
    val ModalBg = c(0xFF181B20, 0xFFEEF3F6)
    val ModalBar = c(0xFF101214, 0xFFF1F5F9)
    val ModalSearch = c(0xFF20242B, 0xFFE6EDF1)
    val ModalHead = c(0xFF181B20, 0xFFE6EDF1)
    val OpenRow = c(0xFF252A32, 0xFFEEF6FA)
    val OpenSticky = c(0xFF181B20, 0xFFE1E8ED)
    val OpenText = c(0xFFFFFFFF, 0xFF1E293B)
    val Child = c(0xFF181B20, 0xFFF8FBFD)
    val ChildSticky = c(0xFF181B20, 0xE8E8EFF3)
    val Badge = c(0xFF181B20, 0xFFF1F5F9)
    val BadgeBorder = c(0xFF39414D, 0xFFE2E8F0)
    val EndLine = c(0xFF2C323B, 0xFFD5E0E6)
    val EndText = c(0xCCA6A09B, 0xFF475569)
    val Chip = c(0xFF2C323B, 0xFFE1E8ED)
    val ChipActiveBorder = c(0xFF00BCFF, 0xFF4F829D)
    val SheetScrim = c(0x73020817, 0x990F172A)
    val ModalScrim = c(0xFF0C0A09, 0xFFEEF3F6)

    companion object {
        private val DARK = TrialPalette(false)
        private val LIGHT = TrialPalette(true)

        fun forTheme(themeRaw: String?): TrialPalette = if (themeRaw == "light") LIGHT else DARK
    }
}

private fun Modifier.line(color: Color, top: Boolean, width: Dp = 1.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(0f, if (top) 0f else size.height - w), size = Size(size.width, w))
}

/** `border-l`: خط چپ خانه (در RTL لبهٔ پایانی). */
private fun Modifier.leftLine(color: Color): Modifier = this.drawBehind { drawRect(color, topLeft = Offset.Zero, size = Size(1.dp.toPx(), size.height)) }

// ── سربرگ ──

@Composable
private fun SquareButton(icon: Lucide, iconSize: Dp, color: Color, size: Dp, label: String, p: TrialPalette, border: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size).box(p.Button, if (border) p.Line else null, 11.25.dp).tap(onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        LucideIcon(icon, iconSize, color)
    }
}

@Composable
private fun HeaderCard(state: TrialBalanceUiState, p: TrialPalette, actions: TrialBalanceActions) {
    Column(Modifier.fillMaxWidth().height(117.5.dp).box(p.Card, p.Line, 15.dp).padding(10.375.dp)) {
        // ردیف ۱ (۳۰): بازگشت و عنوان؛ flex-wrap گروه دوم را به سطر بعد (۷٫۵ فاصله، ۲۸٫۳) می‌برد.
        Row(Modifier.fillMaxWidth().height(30.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            SquareButton(Lucide.ChevronLeft, 18.dp, p.Text300, 30.dp, "بازگشت", p, false, actions.onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.Layers, 16.dp, p.Sky)
                WebText("ترازنامه آزمایشی", 11.25f, p.Title, p.w(FontWeight.Black), lineHeight = 15f)
            }
        }
        Spacer(Modifier.height(7.5.dp))
        Row(Modifier.fillMaxWidth().height(28.3.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.height(24.5.dp).box(p.SkyBg, p.SkyBorder, 11.25.dp).tap(actions.onOpenPeriodSheet).padding(horizontal = 8.5.dp)
                    .semantics { contentDescription = "بازه زمانی" },
                horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Calendar, 12.dp, p.Sky300)
                WebText(state.periodLabel, 10f, p.Sky300, p.w(FontWeight.Bold), lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 85.dp))
            }
            Row(Modifier.height(28.3.dp).box(p.Seg, p.Line, 11.25.dp).padding(2.875.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(false to "۲", true to "۴").forEach { (four, n) ->
                    val active = state.fourColumns == four
                    Box(
                        Modifier.width(48.7.dp).height(22.5.dp).box(if (active) p.SegActive else Color.Transparent, null, 7.5.dp).tap { actions.onColumns(four) }
                            .testTag(if (four) "trial-four" else "trial-two"),
                        contentAlignment = Alignment.Center,
                    ) { WebText("$n ستونه", 10f, if (active) Color.White else p.SegText, FontWeight.Bold, lineHeight = 15f) }
                }
            }
            SquareButton(Lucide.FileSpreadsheet, 14.dp, p.Emerald, 26.3.dp, "خروجی اکسل", p, true, actions.onExport)
            SquareButton(Lucide.FileText, 14.dp, p.Rose, 26.3.dp, "خروجی PDF", p, true, actions.onExportPdf)
        }
        Spacer(Modifier.height(7.5.dp))
        Row(
            Modifier.fillMaxWidth().height(23.5.dp).line(p.Line, top = true).padding(top = 8.5.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.balanced) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.CircleCheck, 12.dp, p.Emerald)
                    WebText("ترازنامه موازنه است", 10f, p.Emerald, p.w(FontWeight.Bold), lineHeight = 15f)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.TriangleAlert, 12.dp, p.Amber)
                    WebText("اختلاف تراز: ${state.differenceText}", 10f, p.AmberText, p.w(FontWeight.Bold), lineHeight = 15f)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText("جمع تراز: ", 10f, p.Muted, lineHeight = 15f)
                WebText(state.totalText, 10f, p.Text200, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun SearchBar(
    search: String,
    noZero: Boolean,
    p: TrialPalette,
    height: Dp,
    onSearch: (String) -> Unit,
    onNoZero: () -> Unit,
    pad: Dp,
    gap: Dp,
    inputHeight: Dp,
    modal: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().height(height).then(
            if (modal) Modifier.background(p.ModalSearch).line(p.Line, top = false).padding(start = pad, end = pad, bottom = 1.dp)
            else Modifier.box(p.Card, p.Line, 11.25.dp).padding(horizontal = pad + 1.dp),
        ),
        horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(inputHeight).box(p.Input, p.InputBorder, if (modal) 11.25.dp else 7.5.dp), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = search, onValueChange = onSearch, singleLine = true,
                textStyle = TextStyle(fontFamily = Vazirmatn, fontSize = 11.sp, color = p.InputText),
                cursorBrush = SolidColor(p.Sky),
                modifier = Modifier.fillMaxWidth().padding(start = 30.dp, end = if (modal) 11.25.dp else 7.5.dp).testTag(if (modal) "trial-group-search" else "trial-search"),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (search.isEmpty()) WebText("جستجو", 11f, p.Muted500, lineHeight = 16.5f)
                        inner()
                    }
                },
            )
            LucideIcon(Lucide.Search, if (modal) 13.dp else 14.dp, p.Muted, modifier = Modifier.padding(start = 9.4.dp))
        }
        Row(
            Modifier.height(if (modal) 28.3.dp else 24.5.dp)
                .box(if (noZero) p.SkyBg20 else p.Toggle, if (noZero) p.SkyBorder else p.ToggleBorder, if (modal) 11.25.dp else 7.5.dp)
                .tap(onNoZero).padding(horizontal = if (modal) 10.375.dp else 8.5.dp).semantics { contentDescription = "فیلتر حساب‌های بدون مانده" },
            horizontalArrangement = Arrangement.spacedBy(if (modal) 5.625.dp else 3.75.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(if (noZero) Lucide.EyeOff else Lucide.Eye, 13.dp, if (noZero) p.Sky300 else p.Muted)
            WebText("بدون صفر", 10f, if (noZero) p.Sky300 else p.MutedText, p.w(FontWeight.Bold), lineHeight = 15f)
        }
    }
}

// ── جدول ──

private const val MONO_TRACKING = -0.28125f

/** پهنای ستون‌ها: [first] ستون چسبان و [numbers] ستون‌های عددی (dp). */
internal class TrialColumns(val first: Float, val numbers: List<Float>) {
    val numbersTotal: Float get() = numbers.sum()
}

/**
 * پهنای ستون‌های جدول از پهنای محتوا (`w-max min-w-full`): ستون عددی پهنای عنوان/عدد بلندترش؛ وقتی جمع از پهنای جعبه کمتر است،
 * ستون اول دست‌کم [firstShare] پهنا (توزیع مرورگر در مرجع جدول اصلی: ۰٫۴؛ پنجرهٔ سرفصل جدول ثابت دارد) و ستون‌های عددی بقیه را برابر
 * می‌گیرند (عدد بلندتر از خانه از راست بیرون می‌زند، مثل وب)؛ بیشتر از جعبه ⇒ همه پهنای محتوا و اسکرول افقی.
 */
internal fun trialColumns(available: Float, firstContent: Float, numberContent: List<Float>, firstShare: Float): TrialColumns {
    val sum = firstContent + numberContent.sum()
    if (sum > available) return TrialColumns(firstContent, numberContent)
    // B161 (تغییر ظاهری تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۰): هیچ ستون مبلغی از پهنای عدد/عنوان خودش باریک‌تر نمی‌شود (پیش‌تر سهم ۴۰٪ ستون اول
    // ستون‌های برابر را از عدد بلند باریک‌تر می‌کرد و رقم‌ها روی هم می‌افتادند و بریده می‌شدند)؛ باقی‌مانده برابر روی همه پخش می‌شود.
    val first = max(firstContent, minOf(available * firstShare, available - numberContent.sum()))
    val extra = (available - first - numberContent.sum()) / numberContent.size
    return TrialColumns(first, numberContent.map { it + extra })
}

/**
 * B161: ستون‌های پنجرهٔ سرفصل («سرفصل / حساب» ثابت با همان سهم CSS 085) و ستون‌های مبلغ پشت آن در اسکرول افقی مشترک (سربرگ هم‌گام):
 * هر ستون مبلغ دست‌کم پهنای عدد/عنوان خودش؛ اگر جا هست، سهم برابر CSS.
 */
internal fun trialFixedFirstColumns(table: Float, first: Float, numberContent: List<Float>): TrialColumns {
    val each = (table - first) / numberContent.size
    return TrialColumns(first, numberContent.map { max(it, each) })
}

@Composable
private fun textWidth(text: String, size: Float, weight: FontWeight, mono: Boolean = false): Float {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val result = remember(text, size, weight, mono) {
        measurer.measure(
            text,
            TextStyle(
                // همان advanceهای خطی متن رسم‌شده (WebMetrics.Motion)؛ بی آن Compose متن را ~۲٪ باریک‌تر می‌سنجد و ستون‌ها تنگ می‌شوند.
                // UI-M4 (N15): ارقام متناسب مثل بقیهٔ برنامه (دیگر `tnum` نیست).
                fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, fontFeatureSettings = PROPORTIONAL_DIGITS, textMotion = WebMetrics.Motion,
                letterSpacing = if (mono) MONO_TRACKING.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
            ),
            softWrap = false, maxLines = 1,
        )
    }
    return with(density) { result.size.width.toDp().value }
}

private fun headers(four: Boolean) = (if (four) listOf("گردش بدهکار", "گردش بستانکار") else emptyList()) + listOf("مانده بدهکار", "مانده بستانکار")

@Composable
private fun numberContent(four: Boolean, rows: List<List<TrialCellUi>>, footer: List<TrialCellUi>): List<Float> {
    val n = headers(four).size
    return headers(four).mapIndexed { i, h ->
        // th: px-4 (۴ ستونه) یا px-5 (مانده در ۲ ستونه)؛ td: px-4؛ `border-l` ۱ (ستون آخر `border-l-0`، نیمی از خط جمع‌شده) —
        // پهنای ستون‌های ۴ ستونهٔ مرجع ۱۰۴٫۸/۱۰۴٫۸/۱۰۵٫۹/۱۰۵٫۴ = عدد بلندتر + ۳۰ + ۱ (آخری ۰٫۵).
        val border = if (i < n - 1) 1f else 0.5f
        val head = textWidth(h, 10f, FontWeight.Bold) + (if (!four) 37.5f else 30f) + border
        val warn = textWidth("⚠", 11.25f, FontWeight.Black)
        // وزن و `tracking` همان که [NumberCells] رسم می‌کند (پهنای td در مرورگر = پهنای متن رسم‌شده).
        val body = rows.mapNotNull { it.getOrNull(i) }.map { it to cellWeight(it, foot = false) } + listOfNotNull(footer.getOrNull(i)?.let { it to cellWeight(it, foot = true) })
        val cells = body.maxOfOrNull { (c, w) -> textWidth(c.text, 11.25f, w, mono = true) + (if (c.invalid) warn else 0f) + 30f + border } ?: 0f
        max(head, cells)
    }
}

@Composable
private fun MainTable(state: TrialBalanceUiState, p: TrialPalette, actions: TrialBalanceActions) {
    val four = state.fourColumns
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxWidth().box(p.Card, p.Line, 15.dp).padding(1.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val firstContent = max(
                textWidth("سرفصل‌ها", 10f, FontWeight.Bold) + 30f,
                (state.rows.maxOfOrNull { textWidth(it.name, 11.25f, FontWeight.Bold) } ?: 0f) + 65.5f,
            )
            val cols = trialColumns(maxWidth.value, firstContent, numberContent(four, state.rows.map { it.cells }, state.footer), 0.4f)
            Column {
                TableRow(cols, 34.3.dp, p.Head, p.HeadFirst, scroll, p, bottomLine = p.Line, sticky = {
                    WebText("سرفصل‌ها", 10f, p.Text200, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(start = 15.dp))
                }) { HeaderCells(four, cols, p) }
                if (state.emptyText != null) {
                    Box(Modifier.fillMaxWidth().height(61.5.dp), contentAlignment = Alignment.Center) { WebText(state.emptyText, 11.25f, p.Muted, lineHeight = 15f) }
                }
                state.rows.forEachIndexed { i, line ->
                    val last = i == state.rows.lastIndex
                    TableRow(
                        cols, if (last) 35.3.dp else 34.75.dp, p.Row, p.Sticky, scroll, p, bottomLine = if (last) null else p.RowLine,
                        modifier = Modifier.tap { if (line.expandable) actions.onGroup(line.id) else line.accountId?.let(actions.onStatement) }.testTag("trial-group-${line.id}"),
                        sticky = {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                WebText(line.name, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f)
                                LucideIcon(Lucide.ChevronLeft, 13.dp, p.Muted500, modifier = Modifier.padding(start = 7.5.dp))
                            }
                        },
                    ) { NumberCells(line.cells, cols, p) }
                }
                TableRow(cols, 38.5.dp, p.Foot, p.FootFirst, scroll, p, topLine = 2.dp, sticky = {
                    WebText("مجموع", 11.25f, p.Text200, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(start = 15.dp))
                }) { NumberCells(state.footer, cols, p, foot = true) }
            }
        }
    }
}

/** سطر جدول با ستون اول چسبان (راست) و خانه‌های عددی در اسکرول افقی مشترک [scroll]؛ سایهٔ `-4px 0 10px` کنار ستون چسبان. */
@Composable
private fun TableRow(
    cols: TrialColumns,
    height: Dp,
    bg: Color,
    stickyBg: Color,
    scroll: ScrollState,
    p: TrialPalette,
    modifier: Modifier = Modifier,
    bottomLine: Color? = null,
    topLine: Dp = 0.dp,
    sticky: @Composable () -> Unit,
    cells: @Composable () -> Unit,
) {
    Row(
        // خط‌های ردیف روی همه چیز (از ستون چسبان هم می‌گذرند، مثل مرز `tr` جمع‌شده در مرجع).
        modifier.fillMaxWidth().height(height).background(bg)
            .drawWithContent {
                drawContent()
                if (bottomLine != null) drawRect(bottomLine, topLeft = Offset(0f, size.height - 1.dp.toPx()), size = Size(size.width, 1.dp.toPx()))
                if (topLine > 0.dp) drawRect(p.Line, topLeft = Offset.Zero, size = Size(size.width, topLine.toPx()))
            },
    ) {
        Box(
            Modifier.width(cols.first.dp).fillMaxHeight().background(stickyBg).leftLine(p.Line)
                .padding(top = topLine),
            contentAlignment = Alignment.CenterStart,
        ) { sticky() }
        Box(
            // سایهٔ `shadow-[-4px_0_10px…]` خانهٔ چسبان در جدول `border-collapse` رسم نمی‌شود (عکس‌های مرجع: هیچ سایه‌ای کنار ستون).
            Modifier.weight(1f).fillMaxHeight().clipToBounds().horizontalScroll(scroll).padding(top = topLine),
        ) { Row(Modifier.fillMaxHeight()) { cells() } }
    }
}

@Composable
private fun HeaderCells(four: Boolean, cols: TrialColumns, p: TrialPalette) {
    headers(four).forEachIndexed { i, h ->
        Box(
            Modifier.width(cols.numbers[i].dp).fillMaxHeight().then(if (i < cols.numbers.lastIndex) Modifier.leftLine(p.Line) else Modifier),
            contentAlignment = Alignment.Center,
        ) { WebText(h, 10f, p.Text300, FontWeight.Bold, lineHeight = 15f) }
    }
}

private fun cellWeight(cell: TrialCellUi, foot: Boolean): FontWeight = when {
    foot -> if (cell.strong) FontWeight.SemiBold else FontWeight.Medium
    !cell.positive -> FontWeight.Normal
    cell.strong -> FontWeight.SemiBold
    else -> FontWeight.Medium
}

/**
 * خانهٔ عددی. UI-M4 (N15، تأیید مالک ۲۰۲۶-۱۲-۳۱): با ارقام متناسب عددها **انتهاچین** (در RTL لبهٔ چپ خانه) تا ستون مرتب بماند
 * (پیش‌تر وسط‌چین با `tnum`)؛ ستون‌ها از پهنای عدد رسم‌شده سنجیده می‌شوند، پس عدد همیشه جا می‌شود؛ اگر روزی بلندتر شد از راست
 * چیده می‌شود و به چپ بیرون می‌زند (مثل وب).
 */
@Composable
private fun NumberCells(cells: List<TrialCellUi>, cols: TrialColumns, p: TrialPalette, foot: Boolean = false, pad: Float = 15f) {
    cells.forEachIndexed { i, cell ->
        val color = when {
            foot -> if (cell.strong) p.Title else p.Text300
            !cell.positive -> p.Zero
            cell.strong -> p.Title
            else -> p.Text300
        }
        val weight = cellWeight(cell, foot)
        OverflowCell(cols.numbers[i].dp, pad, Modifier.then(if (i < cols.numbers.lastIndex) Modifier.leftLine(p.Line) else Modifier)) {
            if (cell.invalid) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WebText("⚠", 11.25f, p.Amber, FontWeight.Black, lineHeight = 15f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
                    WebText(cell.text, 11.25f, color, weight, lineHeight = 18f, letterSpacingPx = MONO_TRACKING)
                }
            } else WebText(cell.text, 11.25f, color, weight, lineHeight = 18f, letterSpacingPx = MONO_TRACKING)
        }
    }
}

@Composable
private fun OverflowCell(width: Dp, padPx: Float, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.width(width).fillMaxHeight()) { measurables, constraints ->
        val pl = measurables.first().measure(androidx.compose.ui.unit.Constraints())
        val w = constraints.maxWidth
        val pad = padPx.dp.roundToPx()
        val avail = w - 2 * pad
        // RTL: آغاز = راست؛ x مطلق از چپ.
        val x = if (pl.width <= avail) pad else w - pad - pl.width
        layout(w, constraints.maxHeight) { pl.place(x, (constraints.maxHeight - pl.height) / 2) }
    }
}

@Composable
private fun Fab(p: TrialPalette, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(45.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF0084D1), Color(0xFF2B7FFF)), start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f)))
            .border(1.dp, Color(0x6674D4FF), CircleShape).tap(onClick).semantics { contentDescription = "انتخاب بازه زمانی گزارش" },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(Lucide.Calendar, 20.dp, Color.White) }
}

// ── برگهٔ بازه ──

@Composable
private fun PeriodSheet(state: TrialBalanceUiState, p: TrialPalette, actions: TrialBalanceActions) {
    Box(Modifier.fillMaxSize().background(p.SheetScrim).tap(actions.onClosePeriodSheet), contentAlignment = Alignment.Center) {
        // UI-M7: سبک برگهٔ تأییدشده — سطح نرم با سایه، خط نرم و تراشه‌های بی حاشیهٔ سنگین.
        Column(Modifier.width(300.dp).softCard(p.light, RoundedCornerShape(15.dp), p.Card).tap {}.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth().height(31.dp).line(com.maymoney.app.ui.feature.home.softOutline(p.light), top = false).padding(bottom = 8.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Calendar, 16.dp, p.Sky)
                    WebText("فیلتر بازه زمانی", 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
                }
                Box(Modifier.size(22.5.dp).box(p.Button, null, 7.5.dp).tap(actions.onClosePeriodSheet).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 15.dp, p.Muted)
                }
            }
            Spacer(Modifier.height(11.25.dp))
            EiStack(5.6.dp, heights = List((state.chips.size + 1) / 2) { 33.5.dp }) {
                state.chips.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(33.5.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                        pair.forEach { (key, label) ->
                            val active = key == state.periodKind
                            Box(
                                Modifier.weight(1f).fillMaxHeight().box(if (active) p.SegActive else p.Chip, if (active) null else com.maymoney.app.ui.feature.home.softOutline(p.light), 11.25.dp)
                                    .tap { actions.onPeriod(key) }.testTag("trial-period-$key"),
                                contentAlignment = Alignment.Center,
                            ) { WebText(label, 11f, if (active) Color.White else p.Text300, if (active) FontWeight.Black else FontWeight.Bold, lineHeight = 16.5f) }
                        }
                    }
                }
            }
        }
    }
}

// ── پنجرهٔ سرفصل ──

@Composable
private fun GroupModal(group: TrialGroupUi, four: Boolean, p: TrialPalette, actions: TrialBalanceActions) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(p.ModalScrim).tap {}) {
        Column(Modifier.fillMaxSize().background(p.ModalBg)) {
            Row(
                Modifier.fillMaxWidth().height(53.5.dp).background(p.ModalBar).line(p.Line, top = false).padding(start = 11.25.dp, end = 11.25.dp, bottom = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).box(p.SkyBg20, null, 11.25.dp), contentAlignment = Alignment.Center) { LucideIcon(Lucide.Layers, 16.dp, p.Sky) }
                    Column {
                        WebText(group.title, 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
                        WebText(group.subText, 9f, p.Muted, p.w(FontWeight.Normal), lineHeight = 13.5f)
                    }
                }
                Box(Modifier.size(30.dp).clip(CircleShape).background(p.Button).tap(actions.onCloseGroup).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 16.dp, p.Text300)
                }
            }
            SearchBar(group.search, group.noZero, p, 45.8.dp, actions.onGroupSearch, actions.onGroupNoZero, 7.5.dp, 7.5.dp, 29.8.dp, modal = true)
            // جدول ۳۹۱ از لبهٔ چپ (۲ کنار راست، جای نوار اسکرول عمودی وب)؛ padding درون اسکرول تا نوار `border-r-4` ردیف زیرحساب
            // (جمع‌شده: نیمی بیرون جدول) در آن ۲ بیفتد.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // 085-hesabno-trial-balance-layout.css: جدول پنجره `table-layout: fixed`، ستون اول ۵۸٪ (۲ ستونه) یا ۳۸٪ (۴ ستونه) و
                // بقیه برابر؛ پهنا از محتوا نمی‌آید (عدد بلند از خانه بیرون می‌زند، مثل وب).
                val table = maxWidth.value - 2f
                val first = table * (if (four) 0.38f else 0.58f)
                // B161: پیش‌تر `table-layout: fixed` با ستون‌های برابر (عدد بلند بیرون می‌زد و روی ستون کناری می‌افتاد/بریده می‌شد).
                val cols = trialFixedFirstColumns(table, first, numberContent(four, group.lines.map { it.cells }, emptyList()))
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 2.dp)) {
                    TableRow(cols, 34.3.dp, p.ModalHead, p.ModalHead, scroll, p, bottomLine = p.Line, sticky = {
                        WebText("سرفصل / حساب", 10f, p.Text200, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(start = 15.dp))
                    }) { HeaderCells(four, cols, p) }
                    group.emptyText?.let { Box(Modifier.fillMaxWidth().height(61.5.dp), contentAlignment = Alignment.Center) { WebText(it, 11.25f, p.Muted, lineHeight = 15f) } }
                    group.lines.forEach { line -> GroupLine(line, cols, scroll, p, actions) }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(40.dp).background(p.ModalBar).line(p.Line, top = true).padding(start = 11.25.dp, end = 11.25.dp, top = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                WebText(group.footTitle, 11f, p.Text300, FontWeight.Bold, lineHeight = 16.5f)
                // مرجع: دو بخش بی فاصله کنار هم (`gap-3` در عمل ۰).
                Row {
                    group.footParts.forEach { WebText(it, 11f, p.Text200, FontWeight.Bold, lineHeight = 16.5f) }
                }
            }
        }
    }
}

@Composable
private fun GroupLine(line: TrialLineUi, cols: TrialColumns, scroll: ScrollState, p: TrialPalette, actions: TrialBalanceActions) {
    when (line.kind) {
        // تیره: `border-b-2` (۲۴)؛ روشن: CSS روشن مرز همهٔ ردیف‌ها را `1px solid` می‌کند (۲۳٫۵، مرجع روشن).
        "end" -> Box(
            Modifier.fillMaxWidth().height(if (p.light) 23.5.dp else 24.dp).background(p.Card).line(p.Line, top = false, width = if (p.light) 1.dp else 2.dp)
                .padding(horizontal = 15.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(p.EndLine))
                WebText(line.name, 10f, p.EndText, FontWeight.SemiBold, lineHeight = 15f)
                Box(Modifier.weight(1f).height(1.dp).background(p.EndLine))
            }
        }
        "childEmpty" -> Box(Modifier.fillMaxWidth().height(37.5.dp).background(p.Card), contentAlignment = Alignment.Center) {
            WebText(line.name, 11.25f, p.Muted500, lineHeight = 15f)
        }
        "child" -> TableRow(
            // `border-r-4 border-sky-500/80`: در عکس‌های مرجع رنگ خط جدول (CSS لایه‌ها)، ۴ پهنا روی لبهٔ راست، نیمی بیرون ردیف.
            cols, 37.5.dp, p.Child, p.ChildSticky, scroll, p, bottomLine = p.Line,
            modifier = Modifier.drawWithContent { drawContent(); drawRect(p.Line, topLeft = Offset(size.width - 2.dp.toPx(), 0f), size = Size(4.dp.toPx(), size.height)) }
                .tap { line.accountId?.let(actions.onStatement) }.testTag("trial-child-${line.id}"),
            sticky = {
                // وب (060-reports-and-motion.css): div خانهٔ زیرحساب شبکهٔ `auto minmax(0,1fr) auto auto` است با gap ستونی ۷٫۵ و
                // padding-inline ۱۱٫۲۵ (راست) / ۷٫۵ (چپ)؛ نام ستون 1fr را پر می‌کند (راست‌چین) و «تفصیلی» پس از آن در ستون خودش؛
                // ستون چهارم (کد) خالی هم فاصله‌اش می‌ماند. راست: ۲ (نیمهٔ border-r-4 جمع‌شده) + ۱۵ + ۱۱٫۲۵؛ چپ: ۰٫۵ + ۱۵ + ۷٫۵.
                Row(Modifier.fillMaxWidth().padding(start = 28.25.dp, end = 23.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { LucideIcon(Lucide.CornerDownLeft, 12.dp, p.Sky.copy(alpha = 0.8f)) }
                    Spacer(Modifier.width(7.5.dp))
                    Box(Modifier.weight(1f)) { WebText(line.name, 11.25f, p.Text200, FontWeight.Medium, lineHeight = 15.1875f) }
                    Spacer(Modifier.width(7.5.dp))
                    Box(Modifier.height(17.8.dp).box(p.SkyBadgeBg, p.SkyBadgeBorder, 3.75.dp).padding(horizontal = 6.625.dp), contentAlignment = Alignment.Center) {
                        WebText("تفصیلی", 8f, p.Sky300, lineHeight = 12f)
                    }
                    Spacer(Modifier.width(7.5.dp))
                }
            },
        ) { NumberCells(line.cells, cols, p, pad = 7.5f) } // `[group/child] > td:not(:first-child) { padding-inline: .5rem }`
        else -> {
            val open = line.expanded
            TableRow(
                cols, if (line.count != null) 39.3.dp else 34.8.dp, if (open) p.OpenRow else p.Row, if (open) p.OpenSticky else p.ModalSticky, scroll, p, bottomLine = p.Line, // پنجره: مرز روشن `1px solid` رنگ خط
                modifier = Modifier.tap { if (line.expandable) actions.onToggleRow(line.id) else line.accountId?.let(actions.onStatement) }.testTag("trial-row-${line.id}"),
                sticky = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (line.expandable) {
                                Box(Modifier.size(17.8.dp), contentAlignment = Alignment.Center) { LucideIcon(if (open) Lucide.ChevronDown else Lucide.ChevronLeft, 14.dp, p.Sky) }
                            } else Spacer(Modifier.width(13.1.dp))
                            WebText(line.name, 11.25f, if (open) p.OpenText else p.Title, FontWeight.Bold, lineHeight = 15f)
                            line.count?.let {
                                Box(Modifier.height(19.3.dp).widthIn(min = 19.2.dp).box(p.Badge, p.BadgeBorder, 999.dp).padding(horizontal = 6.625.dp), contentAlignment = Alignment.Center) {
                                    WebText(it, 9f, p.Muted, lineHeight = 13.5f)
                                }
                            }
                        }
                        if (line.expandable && line.accountId != null) {
                            Box(
                                Modifier.padding(start = 7.5.dp).size(19.5.dp).tap { actions.onStatement(line.accountId) }.semantics { contentDescription = "مشاهده ریز اسناد کل این سرفصل" },
                                contentAlignment = Alignment.Center,
                            ) { LucideIcon(Lucide.FileText, 12.dp, p.Muted) }
                        }
                    }
                },
            ) { NumberCells(line.cells, cols, p) }
        }
    }
}

// ── ریز صورتحساب ──

@Composable
private fun StatementOverlay(s: TrialStatementUi, p: TrialPalette, actions: TrialBalanceActions) {
    Box(Modifier.fillMaxSize().background(Color(0xBF000000)).tap(actions.onCloseStatement).padding(7.5.dp), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val maxH = maxHeight * 0.85f
            Column(Modifier.fillMaxWidth().box(p.Card, p.Line, 22.5.dp).tap {}.then(Modifier.height(maxH))) {
                Row(
                    Modifier.fillMaxWidth().background(p.ModalBar).line(p.Line, top = false).padding(11.25.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(s.picture, 16.875f, Color.Unspecified, lineHeight = 25.3f)
                        Column {
                            WebText(s.title, 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
                            WebText(s.subText, 9f, p.Muted, lineHeight = 13.5f)
                        }
                    }
                    Box(Modifier.size(26.25.dp).clip(CircleShape).background(p.Button).tap(actions.onCloseStatement).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.X, 15.dp, p.Muted)
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(7.5.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    s.rows.forEach { StatementRow(it, p, actions.onDocument) }
                    s.emptyText?.let { Box(Modifier.fillMaxWidth().padding(22.5.dp), contentAlignment = Alignment.Center) { WebText(it, 11.25f, p.Muted, lineHeight = 15f) } }
                }
            }
        }
    }
}

@Composable
private fun StatementRow(r: TrialStatementRowUi, p: TrialPalette, onDocument: (Int) -> Unit) {
    val (bg, border) = when (r.kind) {
        "reversal" -> Color(0x33461901) to Color(0x4DFE9A00)
        "reversed" -> Color(0x26460809) to Color(0x40FF2056)
        else -> p.Row to p.Line
    }
    val (badgeFg, badgeBg) = when (r.tone) { "income" -> p.Emerald to Color(0x1A00BC7D); "expense" -> p.Rose to Color(0x1AFF2056); else -> p.Sky to Color(0x1A00A6F4) }
    Row(
        Modifier.fillMaxWidth().box(bg, border, 11.25.dp).tap { onDocument(r.position) }.padding(10.375.dp).testTag("trial-statement-row"),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.875.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                if (r.kind == "reversal") {
                    Row(Modifier.box(Color(0x26FE9A00), Color(0x4DFE9A00), 3.75.dp).padding(horizontal = 5.6.dp, vertical = 1.9.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                        LucideIcon(Lucide.RotateCcw, 9.dp, p.Amber)
                        WebText("اصلاحی / برگشت", 8f, p.Amber, FontWeight.Bold, lineHeight = 12f)
                    }
                } else {
                    Box(Modifier.box(badgeBg, badgeFg.copy(alpha = 0.2f), 3.75.dp).padding(horizontal = 3.75.dp, vertical = 1.9.dp)) { WebText(r.typeLabel, 8f, badgeFg, FontWeight.Bold, lineHeight = 12f) }
                }
                Text1(r.title, if (r.kind == "reversed") p.Muted else p.Text200, r.kind == "reversed")
                r.reversedByText?.let {
                    Box(Modifier.box(Color(0x26FF2056), Color(0x4DFF2056), 3.75.dp).padding(horizontal = 5.6.dp, vertical = 1.9.dp)) { WebText(it, 8f, p.Rose, FontWeight.Bold, lineHeight = 12f) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                WebText(r.date, 9f, p.Muted, lineHeight = 13.5f)
                r.numberText?.let { WebText(it, 9f, p.Muted, lineHeight = 13.5f) }
                r.reversalOfText?.let { WebText(it, 9f, p.Amber, FontWeight.Bold, lineHeight = 13.5f) }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (r.invalidAmount) WebText("⚠", 11.25f, p.Amber, FontWeight.Black, lineHeight = 15f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
                val color = when { r.kind == "reversal" -> p.Amber; r.kind == "reversed" -> p.Muted; r.tone == "income" -> p.Emerald; r.tone == "expense" -> p.Rose; else -> p.Text300 }
                Text1(r.amountText, color, r.kind == "reversed", FontWeight.Black)
            }
            if (r.kind == "reversal") WebText("(تعدیل / خنثی‌ساز)", 8f, p.Amber.copy(alpha = 0.8f), lineHeight = 12f)
        }
    }
}

@Composable
private fun Text1(text: String, color: Color, struck: Boolean, weight: FontWeight = FontWeight.Bold) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, 11.25f, color)
    androidx.compose.material3.Text(
        amountText, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFamily = Vazirmatn, fontWeight = weight, fontSize = 11.25.sp, lineHeight = 15.sp, color = amountColor, textDecoration = if (struck) TextDecoration.LineThrough else null),
    )
}
