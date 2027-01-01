package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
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
import com.maymoney.app.domain.model.PermissionCard
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsPageView
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.CssGap
import com.maymoney.app.ui.components.WebFracColumn
import com.maymoney.app.ui.components.cssHeight
import com.maymoney.app.ui.components.cssLines
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ «مدیریت دسترسی‌ها» (بند ۵، `oq` در 067 که روی ۳۹۳px تمام‌صفحه رسم می‌شود) در تم تیره و روشن: سربرگ با دکمهٔ
 * برگشت (`ArrowRight`)، جعبهٔ سپر گرادیانی و عنوان؛ کارت «وضعیت کلی مجوزها» با «(N از ۷ فعال)»، درصد، نوار رنگی و جعبهٔ «امنیت و
 * حریم خصوصی»؛ فهرست اسکرول‌شوندهٔ هفت کارت (آیکون، عنوان، «✓ مجاز»/«غیرفعال»، «ضروری سیستم»، زیرنویس دوخطی، کلید و
 * «توضیحات و دلیل نیاز به این دسترسی» آکاردئونی)؛ پایین ثابت با «بازنشانی پیش‌فرض»، «اعطای همه» و «تأیید و ذخیره».
 * فاز C (C-8c): کلید هر کارت [onToggle] و «بازنشانی»/«اعطای همه» [onAction] را صدا می‌زنند (نوشتن و درخواست مجوز در ViewModel)؛
 * «تأیید و ذخیره» مثل WebView فقط می‌بندد ([onBack]).
 */
@Composable
fun PermissionsScreen(
    state: PermissionsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleDetails: (PermissionKey) -> Unit = {},
    onToggle: (PermissionKey) -> Unit = {},
    onAction: (PermissionsAction) -> Unit = {},
    /**
     * B180 ⇒ B210 (UI-M8): راهنمای «دریافت پیامک با برنامهٔ بسته» زیر کارت «پیامک‌ها» روی همهٔ گوشی‌ها، با زبانه‌های «شیائومی / پوکو» و
     * «سامسونگ»؛ [smsGuideBrand] زبانهٔ آغازین (میزبان از `Build.MANUFACTURER`). «تنظیمات برنامه» صفحهٔ جزئیات برنامه را باز می‌کند.
     */
    smsGuideBrand: SmsGuideBrand = SmsGuideBrand.XIAOMI,
    onSmsAppSettings: () -> Unit = {},
    /** B233: باز/بستن «گزارش دریافت پیامک» (زیر راهنمای پیامک؛ فقط وقتی [PermissionsUiState.smsLog] هست). */
    onToggleSmsLog: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = PermissionsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Panel)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(15.dp),
            ) {
                // A-4: بالای ثابت و فهرست کارت‌ها روی پشتهٔ کسری (`WebFracColumn`) با ارتفاع CSS هر بخش؛ پیش‌تر گرد کردن px
                // padding ۱۲٫۲۵، `mt-2`/`pt-2` ۷٫۵ و نشان‌های ۱۵٫۵ هر کارت را ~۰٫۷۵dp بلندتر می‌کرد (کارت هفتم ۵dp پایین).
                val view = state.view
                WebFracColumn(Modifier.fillMaxWidth()) {
                    Header(state.title, p, onBack, Modifier.cssHeight(49.75f))
                    CssGap(15f)
                    if (view != null) {
                        Summary(view, p)
                        CssGap(15f)
                    }
                }
                if (view != null) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        WebFracColumn(Modifier.fillMaxWidth().padding(start = 1.875.dp)) {
                            view.cards.forEachIndexed { index, card ->
                                if (index > 0) CssGap(9.375f)
                                Card(card, state, p, onToggleDetails, onToggle)
                                if (card.key == PermissionKey.SMS) {
                                    CssGap(7.5f)
                                    SmsBackgroundGuide(p, smsGuideBrand, onSmsAppSettings)
                                    state.smsLog?.let { log ->
                                        CssGap(7.5f)
                                        SmsReceiveLogCard(log, p, onToggleSmsLog)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Footer(state, p, onBack, onAction)
            }
        }
    }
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

private fun style(size: Float, color: Color, weight: FontWeight, lineHeight: Float, mono: Boolean = false) = TextStyle(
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
)

/*
 * حاشیه‌ها: `border` در CSS جا می‌گیرد ولی در Compose روی محتوا کشیده می‌شود، پس پدینگ هر جعبهٔ حاشیه‌دار ۱dp بیشتر از CSS است
 * (کارت ۱۲٫۲۵، کارت وضعیت ۱۴٫۱۲۵، جعبه‌ها و نشان‌ها) تا اندازه و شکست خط‌ها مثل WebView بماند.
 */

/**
 * متن یک‌خطی با اندازه/ارتفاع خط px وب؛ [mono] = `font-mono` WebView (وزیرمتن + `tnum`). [webLineBox]: ارتفاع دقیقاً جعبهٔ سطر CSS
 * (پیگیری بند ۵: بی آن، متن با line-height کمتر از ۱٫۵۶۲۵em بلندتر از WebView بود و کارت‌ها حدود ۴٫۵dp بلندتر می‌شدند).
 */
@Composable
private fun T(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier.webLineBox(size, lineHeight), maxLines = 1, softWrap = false, style = style(size, color, weight, lineHeight, mono))
}

/** متن چندخطی (`leading-relaxed` = ۱٫۶۲۵). */
@Composable
private fun Paragraph(text: AnnotatedString, size: Float, color: Color, weight: FontWeight, lineHeight: Float, maxLines: Int = Int.MAX_VALUE, modifier: Modifier = Modifier) {
    Text(text = text, modifier = modifier.webLineBox(size, lineHeight), maxLines = maxLines, overflow = TextOverflow.Ellipsis, style = style(size, color, weight, lineHeight))
}

private fun labeled(label: String, labelColor: Color, text: String, textColor: Color?, textWeight: FontWeight): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(color = labelColor, fontWeight = FontWeight.Bold)) { append(label) }
    withStyle(if (textColor != null) SpanStyle(color = textColor, fontWeight = textWeight) else SpanStyle(fontWeight = textWeight)) { append(WebText.blinkLineBreaks(text)) }
}

/** سربرگ: دکمهٔ ۳۵ (`p-2 rounded-xl`، `ArrowRight` ۲۰)، فاصلهٔ ۱۱٫۲۵، سپر ۳۷٫۵ با گرادیان، فاصلهٔ ۹٫۳۷۵ و عنوان ۱۳٫۱۲۵؛ `pb-3` و خط پایین. */
@Composable
private fun Header(title: String, p: PermissionsPalette, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(37.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(35.dp).box(p.BackBg, null, RoundedCornerShape(11.25.dp)).tap(onBack)
                    .semantics { contentDescription = "بازگشت از مدیریت دسترسی‌ها" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon)
            }
            Spacer(Modifier.width(11.25.dp))
            Box(
                Modifier.size(37.5.dp).clip(RoundedCornerShape(15.dp)).background(
                    Brush.linearGradient(
                        listOf(PermissionsPalette.ShieldFrom, PermissionsPalette.ShieldTo),
                        start = androidx.compose.ui.geometry.Offset(0f, Float.POSITIVE_INFINITY),
                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f),
                    ),
                ),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.ShieldCheck, 22.dp, Color.White)
            }
            Spacer(Modifier.width(9.375.dp))
            T(title, 13.125f, p.Title, p.HeaderTitleWeight, lineHeight = 18.75f)
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
    }
}

/** کارت `bg-stone-850/90 p-3.5`: سطر برچسب/شمار/درصد، نوار ۷٫۵ و جعبهٔ «امنیت و حریم خصوصی». */
@Composable
private fun Summary(view: PermissionsPageView, p: PermissionsPalette) {
    WebFracColumn(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.SummaryBg).padding(14.125.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp).cssHeight(16.5f), verticalAlignment = Alignment.CenterVertically) {
            T(view.summaryLabel, 11.25f, p.SummaryLabel, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.width(7.5.dp))
            T(view.countText, 11f, p.Count, FontWeight.Black, lineHeight = 16.5f, mono = true)
            Spacer(Modifier.weight(1f))
            T(view.percentText, 11.25f, p.Percent, FontWeight.Black, lineHeight = 15f, mono = true)
        }
        CssGap(9.375f)
        Box(Modifier.fillMaxWidth().height(7.5.dp).cssHeight(7.5f).clip(CircleShape).background(p.Track)) {
            val (from, to) = p.bar(view.barTone)
            if (view.percent > 0) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(view.percent / 100f).clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(from, to))),
                )
            }
        }
        CssGap(9.375f)
        Row(
            modifier = Modifier.fillMaxWidth().box(p.PrivacyBg, p.PrivacyBorder, RoundedCornerShape(11.25.dp))
                .padding(start = 8.5.dp, end = 8.5.dp, top = 4.75.dp, bottom = 8.5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            LucideIcon(Lucide.Lock, 14.dp, p.PrivacyIcon, modifier = Modifier.padding(top = 1.875.dp))
            Spacer(Modifier.width(7.5.dp))
            Paragraph(
                labeled(view.privacyLabel, p.PrivacyStrong, view.privacyText, null, p.BodyWeight),
                10.5f, p.PrivacyText, p.BodyWeight, 17.0625f, modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * کارت دسترسی (`p-3 rounded-2xl`؛ غیرفعال `opacity-80`): جعبهٔ آیکون ۳۳٫۷۵، عنوان ۱۱٫۲۵/۷۰۰ با نشان‌های ۹/۷۰۰ در یک flex-wrap،
 * زیرنویس ۱۰٫۵ (`line-clamp-2`)، کلید ۴۱٫۲۵×۲۲٫۵ و زیر خط جداکننده دکمهٔ «توضیحات و دلیل نیاز به این دسترسی».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Card(
    card: PermissionCard,
    state: PermissionsUiState,
    p: PermissionsPalette,
    onToggleDetails: (PermissionKey) -> Unit,
    onToggle: (PermissionKey) -> Unit,
) {
    val on = card.granted
    // حاشیه ۱ + `p-3` ۱۱٫۲۵ = ۱۲٫۲۵ بالا و پایین؛ هر بخش با ارتفاع CSS خود (نشان‌ها ردیف‌های ۱۵٫۵ با `gap-1.5`، زیرنویس سطرهای
    // ۱۳٫۱۲۵، `mt-2 pt-2` ۷٫۵ + خط + ۷٫۵، دکمهٔ توضیحات ۱۵٫۷۵).
    WebFracColumn(
        Modifier.fillMaxWidth().alpha(if (on) 1f else 0.8f)
            .box(if (on) p.CardOnBg else p.CardOffBg, p.CardBorder, RoundedCornerShape(15.dp)).padding(horizontal = 12.25.dp),
    ) {
        CssGap(12.25f)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.padding(top = 1.875.dp).size(33.75.dp)
                    .box(if (on) p.OnIconBg.getValue(card.key) else p.OffIconBg, null, RoundedCornerShape(11.25.dp)),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(icon(card.key), 18.dp, if (on) p.OnIcon.getValue(card.key) else p.OffIcon)
            }
            Spacer(Modifier.width(9.375.dp))
            WebFracColumn(Modifier.weight(1f)) {
                FlowRow(
                    modifier = Modifier.cssLines(15.5f, 5.625f),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                    verticalArrangement = Arrangement.spacedBy(5.625.dp),
                ) {
                    Box(Modifier.height(15.5.dp), contentAlignment = Alignment.Center) {
                        T(card.title, 11.25f, p.CardTitle, FontWeight.Bold, lineHeight = 15f)
                    }
                    if (on) {
                        Badge(state.grantedLabel, p.GrantedText, p.GrantedBg, p.GrantedBorder)
                    } else {
                        Badge(state.deniedLabel, p.DeniedText, p.DeniedBg, p.DeniedBorder)
                    }
                    val critical = card.criticalBadge
                    if (critical != null) Badge(critical, p.CriticalText, p.CriticalBg, p.CriticalBorder)
                }
                CssGap(1.875f)
                Paragraph(AnnotatedString(WebText.blinkLineBreaks(card.subtitle)), 10.5f, p.Subtitle, p.BodyWeight, 13.125f, maxLines = 2, modifier = Modifier.cssLines(13.125f))
            }
            Spacer(Modifier.width(9.375.dp))
            Switch(on, p, Modifier.padding(top = 1.875.dp)) { onToggle(card.key) }
        }
        CssGap(7.5f)
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line).cssHeight(1f))
        CssGap(7.5f)
        val open = state.expanded == card.key
        Row(Modifier.cssHeight(15.75f).tap { onToggleDetails(card.key) }, verticalAlignment = Alignment.CenterVertically) {
            T(state.detailsLabel, 10.5f, if (on) p.DetailsOnText else p.DetailsOffText, FontWeight.Medium, lineHeight = 15.75f)
            Spacer(Modifier.width(3.75.dp))
            LucideIcon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, 13.dp, p.DetailsChevron)
        }
        if (open) {
            CssGap(7.5f)
            Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.BoxBg).padding(10.375.dp)) {
                Paragraph(labeled(state.whyLabel, p.WhyLabel, card.whyNeeded, p.WhyText, p.BodyWeight), 10.5f, p.WhyText, p.BodyWeight, 17.0625f)
                Spacer(Modifier.height(5.625.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
                Spacer(Modifier.height(3.75.dp))
                Paragraph(labeled(state.privacyNoteLabel, p.NoteLabel, card.privacyNote, p.NoteText, p.BodyWeight), 10.5f, p.NoteText, p.BodyWeight, 17.0625f)
            }
        }
        CssGap(12.25f)
    }
}

/**
 * B210: جعبهٔ راهنما با دو زبانه («شیائومی / پوکو»، «سامسونگ»)؛ جابه‌جایی زبانه با لغزش/محو ([Motion.stepTransform]) و ارتفاع نرم.
 * هر زبانه سه گام و دکمهٔ «تنظیمات برنامه» دارد. زبانهٔ انتخابی فقط حالت نمایش است (ذخیره نمی‌شود).
 */
@Composable
private fun SmsBackgroundGuide(p: PermissionsPalette, initial: SmsGuideBrand, onAppSettings: () -> Unit) {
    var brand by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(initial) }
    val haptics = com.maymoney.app.ui.motion.rememberHaptics()
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.BoxBg).padding(10.375.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Info, 14.dp, p.WhyLabel)
            Spacer(Modifier.width(5.625.dp))
            T(SmsGuideText.TITLE, 11.25f, p.CardTitle, FontWeight.Bold, lineHeight = 15f)
        }
        Spacer(Modifier.height(7.5.dp))
        // زبانه‌ها: قرص فعال سطح کارت (روشن سفید با سایه) روی ریل نرم؛ هم‌سبک برگه‌های فیلتر تأییدشده (B202).
        Row(
            Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(11.25.dp)).background(p.Line.copy(alpha = 0.55f)).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            SmsGuideBrand.values().forEach { b ->
                val on = b == brand
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .then(if (on) Modifier.softCard(p.isLight, RoundedCornerShape(9.dp), p.Panel) else Modifier.clip(RoundedCornerShape(9.dp)))
                        .semantics(mergeDescendants = true) { role = Role.Tab; selected = on }
                        .tap { if (!on) { haptics.tick(); brand = b } },
                    contentAlignment = Alignment.Center,
                ) { T(b.label, 10.5f, if (on) p.CardTitle else p.DetailsOffText, if (on) FontWeight.Bold else FontWeight.Medium, lineHeight = 15f) }
            }
        }
        Spacer(Modifier.height(7.5.dp))
        androidx.compose.animation.AnimatedContent(
            targetState = brand,
            transitionSpec = {
                com.maymoney.app.ui.motion.Motion.stepTransform(initialState.ordinal, targetState.ordinal)
                    .using(androidx.compose.animation.SizeTransform(clip = true))
            },
            modifier = Modifier.fillMaxWidth().clipToBounds(),
            label = "sms-guide-tab",
        ) { shown ->
            Column(Modifier.fillMaxWidth()) {
                SmsGuideText.steps(shown).forEach { step ->
                    Paragraph(AnnotatedString(step), 10.5f, p.WhyText, p.BodyWeight, 17.0625f)
                }
                Spacer(Modifier.height(7.5.dp))
                Row(
                    Modifier.height(28.dp).box(PermissionsPalette.GrantBg, PermissionsPalette.GrantBorder, RoundedCornerShape(11.25.dp))
                        .tap(onAppSettings).padding(horizontal = 11.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.ExternalLink, 13.dp, PermissionsPalette.GrantIcon)
                    Spacer(Modifier.width(3.75.dp))
                    T(SmsGuideText.APP_SETTINGS, 10.5f, p.GrantText, p.ButtonWeight, lineHeight = 15f)
                }
            }
        }
    }
}

/** B233: برچسب آزمون کارت «گزارش دریافت پیامک». */
const val SMS_RECEIVE_LOG_TAG = "permissions-sms-receive-log"

/**
 * B233: «گزارش دریافت پیامک» — کارت بازشو هم‌سبک راهنمای پیامک (همان `softCard`، آیکون، عنوان ۱۱٫۲۵ و متن ۱۰٫۵ و نشان‌های کارت‌ها)؛
 * سر کارت باز/بسته می‌کند؛ هر رویداد: زمان، نشان نتیجه (سبز اعلان، قرمز دیر/خطا، خنثی بقیه) و سطر جزئیات (مسیر، برنامه بسته/باز، بانک،
 * مبلغ، دلیل).
 */
@Composable
private fun SmsReceiveLogCard(log: SmsReceiveLogUi, p: PermissionsPalette, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.BoxBg).testTag(SMS_RECEIVE_LOG_TAG)) {
        Row(
            Modifier.fillMaxWidth().tap(onToggle).semantics(mergeDescendants = true) { role = Role.Button; stateDescription = if (log.open) "باز" else "بسته" }
                .padding(10.375.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.MessageSquareText, 14.dp, p.WhyLabel)
            Spacer(Modifier.width(5.625.dp))
            T(log.title, 11.25f, p.CardTitle, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.width(5.625.dp))
            T("(" + com.maymoney.app.core.format.Numbers.toPersianDigits(log.rows.size.toString()) + ")", 10.5f, p.Subtitle, FontWeight.Medium, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            LucideIcon(if (log.open) Lucide.ChevronUp else Lucide.ChevronDown, 14.dp, p.DetailsChevron)
        }
        if (log.open) {
            Column(Modifier.fillMaxWidth().padding(start = 10.375.dp, end = 10.375.dp, bottom = 10.375.dp)) {
                if (log.rows.isEmpty()) {
                    Paragraph(AnnotatedString(log.empty), 10.5f, p.WhyText, p.BodyWeight, 17.0625f)
                } else {
                    log.rows.forEachIndexed { i, row ->
                        if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 5.625.dp).height(1.dp).background(p.Line))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            T(row.time, 10.5f, p.CardTitle, FontWeight.Bold, lineHeight = 15f, mono = true)
                            Spacer(Modifier.weight(1f))
                            when {
                                row.tone > 0 -> Badge(row.result, p.GrantedText, p.GrantedBg, p.GrantedBorder)
                                row.tone < 0 -> Badge(row.result, p.DeniedText, p.DeniedBg, p.DeniedBorder)
                                else -> Badge(row.result, p.Subtitle, p.CardOffBg, p.CardBorder)
                            }
                        }
                        Spacer(Modifier.height(1.875.dp))
                        Paragraph(AnnotatedString(row.detail), 10f, p.WhyText, p.BodyWeight, 15f)
                    }
                }
                Spacer(Modifier.height(7.5.dp))
                Paragraph(AnnotatedString(log.note), 9.375f, p.NoteText, p.BodyWeight, 14.0625f)
            }
        }
    }
}

private fun icon(key: PermissionKey): Lucide = when (key) {
    PermissionKey.STORAGE -> Lucide.HardDrive
    PermissionKey.SMS -> Lucide.MessageSquareText
    PermissionKey.NOTIFICATIONS -> Lucide.BellRing
    PermissionKey.CAMERA -> Lucide.Camera
    PermissionKey.BIOMETRICS -> Lucide.Fingerprint
    PermissionKey.CLIPBOARD -> Lucide.ClipboardPaste
    PermissionKey.NETWORK -> Lucide.Globe
}

/** نشان `text-[9px] px-1.5 rounded-md font-bold border` (ارتفاع ۱۵٫۵). */
@Composable
private fun Badge(text: String, color: Color, bg: Color, border: Color) {
    Box(
        Modifier.height(15.5.dp).box(bg, border, RoundedCornerShape(5.625.dp)).padding(horizontal = 6.625.dp),
        contentAlignment = Alignment.Center,
    ) {
        T(text, 9f, color, FontWeight.Bold, lineHeight = 13.5f)
    }
}

/**
 * کلید `role=switch` (`h-6 w-11`): روشن فیروزه‌ای با دایرهٔ سفید ۱۵ در چپ (`-translate-x-6`)، خاموش با دایره در راست
 * (`-translate-x-1`). لمس [onClick] = `m(g.key)` (فاز C، C-8c).
 */
@Composable
private fun Switch(on: Boolean, p: PermissionsPalette, modifier: Modifier, onClick: () -> Unit) {
    // N1 (بررسی ۲۰۲۶-۱۲-۳۰): این کلید درست بود (padding `start` در RTL از راست است، دایره در هر دو حالت درون قاب). نمونهٔ حرکت:
    // دایره با فنر جابه‌جا می‌شود و لمس لرزش سبک دارد (مثل کلید اجرای اول، B181).
    val haptics = com.maymoney.app.ui.motion.rememberHaptics()
    val knob by androidx.compose.animation.core.animateDpAsState(if (on) 22.5.dp else 3.75.dp, com.maymoney.app.ui.motion.Motion.press(), label = "switch-knob")
    Box(
        modifier.size(width = 41.25.dp, height = 22.5.dp).clip(CircleShape).background(if (on) p.SwitchOn else p.SwitchOff)
            .tap { haptics.tick(); onClick() }
            .semantics {
                role = Role.Switch
                stateDescription = if (on) "on" else "off"
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // RTL: Start = راست. روشن ⇒ دایره ۳٫۷۵ از چپ (۲۲٫۵ از راست)، خاموش ⇒ ۳٫۷۵ از راست.
        Box(Modifier.padding(start = knob).size(15.dp).clip(CircleShape).background(Color.White))
    }
}

/** پایین ثابت (`pt-2 border-t`): «بازنشانی پیش‌فرض» راست؛ «اعطای همه» و «تأیید و ذخیره» چپ با فاصلهٔ ۷٫۵. */
@Composable
private fun Footer(state: PermissionsUiState, p: PermissionsPalette, onBack: () -> Unit, onAction: (PermissionsAction) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        Spacer(Modifier.height(7.5.dp))
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.height(30.dp).box(p.ResetBg, null, RoundedCornerShape(11.25.dp)).tap { onAction(PermissionsAction.RESET) }
                    .padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.RotateCcw, 14.dp, p.ResetIcon)
                Spacer(Modifier.width(3.75.dp))
                T(state.resetLabel, 11.25f, p.ResetText, p.ButtonWeight, lineHeight = 15f)
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.height(32.dp).box(PermissionsPalette.GrantBg, PermissionsPalette.GrantBorder, RoundedCornerShape(11.25.dp))
                    .tap { onAction(PermissionsAction.GRANT_ALL) }.padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Sparkles, 14.dp, PermissionsPalette.GrantIcon)
                Spacer(Modifier.width(5.625.dp))
                T(state.grantAllLabel, 11.25f, p.GrantText, p.ButtonWeight, lineHeight = 15f)
            }
            Spacer(Modifier.width(7.5.dp))
            Row(
                Modifier.height(30.dp).box(PermissionsPalette.ConfirmBg, null, RoundedCornerShape(11.25.dp)).tap(onBack)
                    .padding(horizontal = 18.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.CircleCheck, 15.dp, PermissionsPalette.ConfirmText)
                Spacer(Modifier.width(5.625.dp))
                T(state.confirmLabel, 11.25f, PermissionsPalette.ConfirmText, p.ConfirmWeight, lineHeight = 15f)
            }
        }
    }
}
