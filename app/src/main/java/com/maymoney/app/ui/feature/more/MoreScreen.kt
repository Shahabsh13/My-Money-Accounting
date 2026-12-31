package com.maymoney.app.ui.feature.more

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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeBottomNav
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ فقط-خواندنی «بیشتر و امکانات»، پورت `jq` در `067-inline.js` با اسکریپت‌های 077/078/147/200/212: عنوان، کارت
 * پروفایل (آواتار، نام، زیرنویس، «ویرایش»)، چهار گروه گزینه و نسخه، با نوار پایین (زبانهٔ «بیشتر» فعال). ابعاد از
 * computed style WebView در ۳۹۳dp. لمس هر گزینه فقط [onItem] را با شناسهٔ آن می‌دهد؛ میزبان تصمیم می‌گیرد کدام مقصد
 * Native است. هیچ نوشتنی ندارد.
 */
@Composable
fun MoreScreen(
    state: MoreUiState,
    onItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    onProfile: () -> Unit = {},
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val density = LocalDensity.current
    val palette = MorePalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        // A-2: «بیشتر» با مرجع موبایل سنجیده شد (Motion + `webLineBox` در WebText مشترک و نوار پایین).
        LocalWebTextMetrics provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(palette.Page)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                WebText("بیشتر و امکانات", 18.75f, palette.Title, FontWeight.Black, lineHeight = 26.25f)
                Spacer(Modifier.height(15.dp))
                ProfileCard(state, palette, onProfile)
                ItemList(state.sections, palette, onItem)
                VersionLine(state, palette)
                CreditLine(palette)
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 3, onHome = onHome)
        }
    }
}

/** لمس بدون موج (مثل دکمه‌های WebView که فقط رنگ hover/active دارند). */
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

@Composable
private fun ProfileCard(state: MoreUiState, palette: MorePalette, onProfile: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            // `bg-gradient-to-r`: چپ شفاف ← راست stone-800 (فیزیکی، مستقل از RTL).
            .background(Brush.horizontalGradient(listOf(palette.ProfileStart, palette.ProfileEnd)))
            .border(1.dp, palette.ProfileBorder, shape)
            .tap(onProfile)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Avatar(state.avatarEmoji, state.avatarColor, state.themeRaw == "light")
            Column(Modifier.padding(start = 11.25.dp).weight(1f, fill = false)) {
                WebText(state.name, 13.125f, palette.Name, FontWeight.Black, lineHeight = 18.75f, overflow = TextOverflow.Ellipsis)
                WebText(
                    state.subtitle, 11f, palette.Subtitle, palette.SubtitleWeight, lineHeight = 16.5f,
                    modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(Modifier.padding(start = 11.25.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText("ویرایش", 11f, palette.Edit, FontWeight.Bold, lineHeight = 14.67f)
            Spacer(Modifier.size(5.625.dp))
            LucideIcon(Lucide.PenLine, 15.dp, palette.Edit)
        }
    }
}

@Composable
private fun Avatar(emoji: String, color: String, light: Boolean) {
    val colors = MorePalette.avatarGradient(color, light)
    Box(
        modifier = Modifier
            .size(45.dp)
            .clip(RoundedCornerShape(15.dp))
            // `bg-gradient-to-tr`: از گوشهٔ پایین-چپ به بالا-راست.
            .background(Brush.linearGradient(colors, start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f))),
        contentAlignment = Alignment.Center,
    ) {
        PlainText(emoji, 18.75f, Color.White, FontWeight.Black, 26.25f)
    }
}

@Composable
private fun ItemList(sections: List<MoreSectionUi>, palette: MorePalette, onItem: (String) -> Unit) {
    val gap = palette.ItemGap.dp
    // N22 (UI-M6، تأیید مالک): در هر دو تم بی کارت دربرگیرنده (WebView تیره همهٔ گروه‌ها را در کارت حاشیه‌دار می‌کشید)؛
    // هر گزینه کارت نرم جدا روی صفحه است. margin سرتیتر با فاصلهٔ ۱۵ بخش‌ها جمع می‌شود (۱۶).
    Column(Modifier.fillMaxWidth()) {
        sections.forEachIndexed { index, section ->
            Spacer(Modifier.height(16.dp))
            WebText(
                section.heading, 10f, palette.Heading, FontWeight.Black, lineHeight = 15f,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(7.dp))
            section.items.forEachIndexed { i, item ->
                if (i > 0) Spacer(Modifier.height(gap))
                ItemRow(item, palette) { onItem(item.id) }
            }
        }
    }
}

@Composable
private fun ItemRow(item: MoreItemUi, palette: MorePalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softCard(palette.isLight, shape, palette.ItemBg)
            .tap(onClick)
            // A-2: ارتفاع CSS صریح (حاشیه ۱ + `p` ۱۳٫۱۲۵ + جعبهٔ ۳۸٫۷۵ یا شکلک ۴۷)؛ با padding عمودی ۱۴٫۱۲۵ هر ردیف در ۳x به ۶۶٫۷۵
            // گرد می‌شد و فهرست ~۰٫۳dp در هر ردیف بالا می‌رفت (درس ۳ A-1: رانش گرد کردن px).
            .height(if (item.icon != null) 67.dp else 75.25.dp)
            .padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val boxShape = RoundedCornerShape(11.25.dp)
        // N22: کاشی آیکون ته‌رنگ بی حلقه.
        if (item.icon != null) {
            Box(
                Modifier.size(38.75.dp).clip(boxShape).background(palette.IconBox),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(item.icon, 18.dp, palette.Icon) }
        } else {
            // کارت اسکریپت 077: شکلک 👥 در جعبهٔ زمردی (text-lg، padding ۱۰ و حاشیهٔ ۱؛ ارتفاع ۴۷).
            Box(
                Modifier.clip(boxShape).background(palette.EmojiBox).padding(10.375.dp + 1.dp),
                contentAlignment = Alignment.Center,
            ) { PlainText("👥", 16.875f, palette.EmojiText, FontWeight.Normal, 26.25f) }
        }
        Column(Modifier.weight(1f).padding(start = 11.25.dp, end = 11.25.dp)) {
            WebText(item.title, 11.25f, palette.ItemTitle, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            WebText(
                item.description, 10f, palette.ItemDescription, palette.DescriptionWeight, lineHeight = 15f,
                modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis,
            )
        }
        LucideIcon(Lucide.ChevronLeft, 15.dp, palette.Chevron)
    }
}

@Composable
private fun VersionLine(state: MoreUiState, palette: MorePalette) {
    val text = buildAnnotatedString {
        append(state.versionPrefix)
        // span `font-mono` با `unicode-bidi: isolate` (CSS 235).
        append('\u2068')
        // `font-mono` = وزیرمتن + tnum.
        withStyle(SpanStyle(color = palette.VersionDigits, fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(state.versionNumber) }
        append('\u2069')
    }
    Text(
        text = text,
        // تأیید مالک ۲۰۲۶-۱۲-۳۱ ۱۷:۴۱: فاصلهٔ پایین (۱۵) به زیر سطر «Made by …» رفت؛ جای پایین فهرست بی تغییر.
        modifier = Modifier.fillMaxWidth().padding(top = 30.dp).webLineBox(11f, 16.5f),
        maxLines = 1,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 16.5.sp,
            color = palette.Version,
            textAlign = TextAlign.Center,
            textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion,
        ),
    )
}

/**
 * افزودهٔ ظاهری تأییدشدهٔ مالک (۲۰۲۶-۱۲-۳۱ ۱۷:۴۱، اصلاح ۱۷:۴۳): یک سطر «Made by Shahab Shahroudbari» درست زیر سطر نسخه؛ انگلیسی و LTR درون
 * چیدمان RTL، هم‌اندازهٔ سطر نسخه (۱۱)، وزن متوسط، رنگ متن ثانویهٔ معمول تم (خوانا، نه کم‌رنگ‌ترین خاکستری).
 */
@Composable
private fun CreditLine(palette: MorePalette) {
    Text(
        text = CREDIT_TEXT,
        modifier = Modifier.fillMaxWidth().padding(top = 3.75.dp, bottom = 15.dp).webLineBox(11f, 16.5f),
        maxLines = 1,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.5.sp,
            color = palette.ItemDescription,
            textAlign = TextAlign.Center,
            textDirection = TextDirection.Ltr,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion,
        ),
    )
}

/** سطر سازندهٔ صفحهٔ «بیشتر». */
internal const val CREDIT_TEXT = "Made by Shahab Shahroudbari"

/** متن ساده (شکلک) بدون قید تک‌خطی WebText. */
@Composable
private fun PlainText(text: String, sizePx: Float, color: Color, weight: FontWeight, lineHeight: Float) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = sizePx.sp,
            lineHeight = lineHeight.sp,
            color = color,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        ),
    )
}
