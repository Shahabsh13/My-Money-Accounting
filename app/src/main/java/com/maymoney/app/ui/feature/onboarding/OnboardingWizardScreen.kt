package com.maymoney.app.ui.feature.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap
import com.maymoney.app.ui.feature.onboarding.OnboardingDraw.cssShadow
import com.maymoney.app.ui.feature.onboarding.OnboardingDraw.radialGlow

/** کنش‌های فرم شروع کار؛ هر کدام همان دکمهٔ 217. */
data class OnboardingWizardActions(
    val onRestore: () -> Unit = {},
    /** «انتخاب فایل پشتیبان» (null = همان [onRestore]، آزمون‌های قدیمی). */
    val onRestoreFile: (() -> Unit)? = null,
    val onGoProfile: () -> Unit = {},
    val onBackToRestore: () -> Unit = {},
    val onFirst: (String) -> Unit = {},
    val onLast: (String) -> Unit = {},
    val onMobile: (String) -> Unit = {},
    val onSubmitProfile: () -> Unit = {},
    val onTogglePermission: (PermissionKey) -> Unit = {},
    val onBackToProfile: () -> Unit = {},
    val onNextFromPermissions: () -> Unit = {},
    val onToggleDaily: () -> Unit = {},
    val onTimeClick: () -> Unit = {},
    val onSelectDays: (String) -> Unit = {},
    val onFinish: () -> Unit = {},
    val onBackToPermissions: () -> Unit = {},
    /** N20: پیشنهاد بازیابی پشتیبان ابری پس از «ورود با گوگل». */
    val onCloudReplace: () -> Unit = {},
    val onCloudMerge: () -> Unit = {},
    val onCloudLater: () -> Unit = {},
)

/**
 * فرم شروع کار (`#hesabno-first-run` در 217، قواعد 235؛ اندازه‌ها از computed style مرجع موبایل `docs/references/onboarding`):
 * پس‌زمینهٔ `linear-gradient(145deg)` با دو درخشش بیضوی، کارت ۳۶۹ وسط صفحه (padding ۱۶، گوشهٔ ۲۰، حاشیهٔ سبز ۲۲٪، سایهٔ ۰/۲۸/۸۰ و
 * خط روشن درونی بالا)، عنوان ۱۸/۲۷ و یکی از چهار گام. جعبه‌های حاشیه‌دار: padding = CSS + ۱ (حاشیهٔ Compose روی محتواست).
 * **B146:** بخش «انتخاب واحد پول برنامه» گام یادآورها نیست (Native کاملاً ریالی)؛ عنوان آن گام فعلاً همان متن WebView است.
 */
@Composable
internal fun OnboardingWizardScreen(state: OnboardingUiState, actions: OnboardingWizardActions) {
    val p = OnboardingPalette.forTheme(state.isLight)
    val t = state.texts
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: قفل و اجرای اول رنگ و متن خودشان را نگه می‌دارند (بی سبک مبلغ مشترک).
        com.maymoney.app.ui.feature.home.LocalAmountStyling provides false,
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().drawWithCache {
                val base = OnboardingDraw.linear(145f, size, 0f to p.PageFrom, 0.52f to p.PageMid, 1f to p.PageTo)
                onDrawBehind {
                    drawRect(base)
                    radialGlow(0.18f, 0.12f, p.Glow1, 0.38f, circle = false)
                    radialGlow(0.88f, 0.86f, p.Glow2, 0.34f, circle = false)
                }
            },
        ) {
            val minHeight = maxHeight - 24.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                Box(Modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.Center) {
                    WizardCard(p) {
                        // نمونهٔ حرکت (مالک ۲۰۲۶-۱۲-۳۰): گام بعد با فنر از جلو (در RTL از چپ) می‌آید؛ «قبلی» برعکس. ارتفاع کارت هم با فنر به
                        // گام تازه می‌رسد. N9/B187: هر دو گام تمام پهنا جابه‌جا می‌شوند (`Motion.stepTransform`) و ظرف بریده می‌شود؛ با
                        // `screenTransform` گام قبل فقط ۲۲٪ عقب می‌رفت و چون گام‌ها زمینه ندارند فیلدهای دو گام روی هم دیده می‌شدند.
                        androidx.compose.animation.AnimatedContent(
                            targetState = state.step,
                            modifier = Modifier.fillMaxWidth().clipToBounds(),
                            transitionSpec = {
                                com.maymoney.app.ui.motion.Motion.stepTransform(initialState.ordinal, targetState.ordinal)
                                    .using(androidx.compose.animation.SizeTransform(clip = true) { _, _ -> com.maymoney.app.ui.motion.Motion.listSize() })
                            },
                            label = "onboarding-step",
                        ) { step ->
                            Column {
                                when (step) {
                                    OnboardingStep.RESTORE, OnboardingStep.INTRO -> RestoreStep(state, t, p, actions)
                                    OnboardingStep.PROFILE -> ProfileStep(state, t, p, actions)
                                    OnboardingStep.PERMISSIONS -> PermissionsStep(state, t, p, actions)
                                    OnboardingStep.PREFERENCES -> PreferencesStep(state, t, p, actions)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardCard(p: OnboardingPalette, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth()
            .cssShadow(p.CardShadow, 28.dp, 80.dp, 20.dp)
            .clip(shape)
            .drawWithCache {
                val brush = OnboardingDraw.linear(155f, size, 0f to p.CardFrom, 1f to p.CardTo)
                onDrawBehind {
                    drawRect(brush)
                    // `inset 0 1px 0 rgba(255,255,255,.05)`: خط ۱px درون لبهٔ بالای جعبهٔ padding.
                    val b = 1.dp.toPx()
                    drawRect(p.CardInset, topLeft = Offset(0f, b), size = Size(size.width, b))
                }
            }
            .border(1.dp, p.CardBorder, shape)
            .padding(17.dp),
    ) { content() }
}

@Composable
private fun Title(text: String, p: OnboardingPalette) {
    FT(text, 18f, p.Title, FontWeight.Bold, 27f, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
}

/** دکمهٔ تمام‌عرض «بعدی ←» / «ورود به برنامه ←» (`.hesabno-fr-submit`، ۴۴ بلند، گرادیان ۱۰۰deg سه‌رنگ، سایهٔ ۰/۱۰/۲۵). */
@Composable
private fun SubmitButton(label: String, p: OnboardingPalette, arrow: Boolean, textColor: Color, fontSize: Float, modifier: Modifier, onClick: () -> Unit) {
    // نمونهٔ دکمه‌ها (مالک ۲۰۲۶-۱۲-۳۰): ۵۲dp، گوشهٔ ۱۴ و فشردن ۰٫۹۷ با فنر؛ گرادیان و سایهٔ همان پالت اجرای اول می‌ماند.
    val shape = RoundedCornerShape(com.maymoney.app.ui.components.AppButtonDefaults.Radius)
    val source = com.maymoney.app.ui.motion.rememberPressSource()
    Row(
        modifier.then(com.maymoney.app.ui.motion.pressScaleOf(source)).height(com.maymoney.app.ui.components.AppButtonDefaults.Height)
            .cssShadow(p.SubmitShadow, 10.dp, 25.dp, 12.dp)
            .clip(shape)
            .drawWithCache {
                val brush = OnboardingDraw.linear(100f, size, 0f to p.SubmitFrom, 0.55f to p.SubmitMid, 1f to p.SubmitTo)
                onDrawBehind { drawRect(brush) }
            }
            .border(1.dp, p.SubmitBorder, shape)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FT(label, fontSize, textColor, FontWeight.Bold, fontSize * 1.5f)
        if (arrow) FT("←", 20f, textColor, FontWeight.Bold, 20f)
    }
}

/** دکمهٔ آبی `.hesabno-fr-back-restore` («قبلی»، «→ بازگشت به مرحله دسترسی‌ها»). */
@Composable
private fun BackButton(label: String, p: OnboardingPalette, modifier: Modifier, radius: Dp, size: Float, arrow: Boolean, onClick: () -> Unit) {
    // نمونهٔ دکمه‌ها: دکمهٔ دوم «تُنال» (ته‌رنگ رنگ متن آبی، بی حاشیه)، ۵۲dp، گوشهٔ ۱۴، فشردن ۰٫۹۷. [radius] پیشین دیگر به کار نمی‌رود.
    val shape = RoundedCornerShape(com.maymoney.app.ui.components.AppButtonDefaults.Radius)
    val source = com.maymoney.app.ui.motion.rememberPressSource()
    Row(
        modifier.then(com.maymoney.app.ui.motion.pressScaleOf(source)).height(com.maymoney.app.ui.components.AppButtonDefaults.Height).clip(shape)
            .background(p.BackText.copy(alpha = 0.14f))
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (arrow) FT("→", size, p.BackText, FontWeight.Bold, size * 1.5f)
        FT(label, size, p.BackText, FontWeight.Bold, size * 1.5f)
    }
}

/** ردیف دوتایی «قبلی» (راست) / «بعدی» (چپ) با فاصلهٔ ۱۰ (`.hesabno-fr-permissions-nav`، ۱۲ بالای آن). */
@Composable
private fun PairNav(t: OnboardingTexts, p: OnboardingPalette, onBack: () -> Unit, onNext: () -> Unit) {
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BackButton(t.previous, p, Modifier.weight(1f), 12.dp, 13f, arrow = false, onClick = onBack)
        SubmitButton(t.nextPlain, p, arrow = false, textColor = p.PairSubmitText, fontSize = 13f, modifier = Modifier.weight(1f), onClick = onNext)
    }
}

@Composable
private fun RestoreStep(state: OnboardingUiState, t: OnboardingTexts, p: OnboardingPalette, a: OnboardingWizardActions) {
    Title(t.restoreTitle, p)
    val boxShape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(boxShape).background(p.DriveBoxBg).border(1.dp, p.DriveBoxBorder, boxShape).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // `gdriveBtn.focus()` هنگام باز شدن گام: حلقهٔ فوکوس پیش‌فرض Chromium مثل مرجع (۱px بیرون، ۲px درون لبهٔ دکمه).
        val driveShape = RoundedCornerShape(14.dp)
        Row(
            Modifier.fillMaxWidth().height(48.25.dp)
                .cssShadow(p.DriveShadow, 8.dp, 20.dp, 14.dp)
                .drawBehind { focusRing(if (state.isLight) p.FocusLight else p.FocusDark, 14.dp.toPx()) }
                .clip(driveShape)
                .drawWithCache {
                    val brush = OnboardingDraw.linear(100f, size, 0f to p.DriveFrom, 1f to p.DriveTo)
                    onDrawBehind { drawRect(brush) }
                }
                .border(1.dp, p.DriveBorder, driveShape)
                .drawWithCache {
                    val inner = if (state.isLight) p.FocusDark else p.FocusLight
                    onDrawWithContent {
                        drawContent()
                        val w = 2.dp.toPx()
                        drawRoundRect(inner, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(14.dp.toPx() - w / 2), style = Stroke(w))
                    }
                }
                .semantics(mergeDescendants = true) { role = Role.Button }
                .fiscalTap(a.onRestore),
            horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Cloud, 18.dp, Color.White)
            // N20: نسخهٔ نصبی «ورود با گوگل» (پیش‌نمایش debug همان «بازیابی از گوگل درایو»).
            FT(
                if (!state.cloudSignIn) t.restoreDrive else if (state.cloudBusy) t.cloudBusy else t.cloudSignIn,
                13.5f, Color.White, FontWeight.Bold, 20.25f,
            )
        }
        state.cloudOffer?.let { offer -> CloudOffer(offer, state, t, p, a) }
        val fileShape = RoundedCornerShape(13.dp)
        Row(
            Modifier.fillMaxWidth().height(42.dp).clip(fileShape).background(p.FileBg).border(1.dp, p.FileBorder, fileShape)
                .semantics(mergeDescendants = true) { role = Role.Button }
                .fiscalTap(a.onRestoreFile ?: a.onRestore),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.File, 16.dp, p.FileText)
            FT(t.restoreFile, 12f, p.FileText, FontWeight.Bold, 18f)
        }
        // `.hesabno-fr-restore-status`: min-height ۴، ۱۲/۲۰٫۴ وسط‌چین، #6ee7b7.
        if (state.restoreStatus.isEmpty()) {
            Spacer(Modifier.height(4.dp))
        } else {
            FT(state.restoreStatus, 12f, p.Ok, FontWeight.Normal, 20.4f, maxLines = 4, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.height(16.dp))
    // 217: پس از بازیابی موفق `goProfileBtn.textContent = "بعدی"` (بی پیکان).
    SubmitButton(t.nextPlain, p, arrow = !state.restored, textColor = p.SubmitText, fontSize = 14f, modifier = Modifier.fillMaxWidth(), onClick = a.onGoProfile)
    if (state.cloudSignIn && !state.restored) {
        // N20: گزینهٔ صریح «رد شدن» از ورود با گوگل (همان «بعدی»).
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().height(34.dp).semantics(mergeDescendants = true) { role = Role.Button }.fiscalTap(a.onGoProfile),
            contentAlignment = Alignment.Center,
        ) { FT(t.cloudSkip, 12f, p.FileText, FontWeight.Medium, 18f) }
    }
}

/** N20: «N پشتیبان ابری پیدا شد … بازیابی شود؟» با «جایگزینی کامل»، «ادغام» و «فعلاً نه» (همان رنگ‌های دکمهٔ فایل این گام). */
@Composable
private fun CloudOffer(offer: String, state: OnboardingUiState, t: OnboardingTexts, p: OnboardingPalette, a: OnboardingWizardActions) {
    FT(offer, 12f, p.Ok, FontWeight.Normal, 20.4f, maxLines = 4, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(t.cloudReplace to a.onCloudReplace, t.cloudMerge to a.onCloudMerge, t.cloudLater to a.onCloudLater).forEach { (label, click) ->
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.weight(1f).height(40.dp).clip(shape).background(p.FileBg).border(1.dp, p.FileBorder, shape)
                    .semantics(mergeDescendants = true) { role = Role.Button }
                    .fiscalTap { if (!state.cloudBusy) click() },
                contentAlignment = Alignment.Center,
            ) { FT(label, 12f, p.FileText, FontWeight.Bold, 18f) }
        }
    }
}

/** بخش بیرونی حلقهٔ فوکوس Chromium: ۱px بیرون لبهٔ دکمه (بخش درونی ۲px روی خود دکمه کشیده می‌شود). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.focusRing(outer: Color, radius: Float) {
    val w = 1.dp.toPx()
    drawRoundRect(outer, Offset(-w / 2, -w / 2), Size(size.width + w, size.height + w), CornerRadius(radius + w / 2), style = Stroke(w))
}

@Composable
private fun ProfileStep(state: OnboardingUiState, t: OnboardingTexts, p: OnboardingPalette, a: OnboardingWizardActions) {
    Title(t.profileTitle, p)
    Field(t.firstLabel, state.first, a.onFirst, t.firstPlaceholder, state.firstError, state.firstInvalid, p, ltr = false, mono = false, KeyboardType.Text)
    Field(t.lastLabel, state.last, a.onLast, t.lastPlaceholder, state.lastError, state.lastInvalid, p, ltr = false, mono = false, KeyboardType.Text)
    Field(t.mobileLabel, state.mobile, a.onMobile, t.mobilePlaceholder, state.mobileError, state.mobileInvalid, p, ltr = true, mono = true, KeyboardType.Phone, last = true)
    PairNav(t, p, a.onBackToRestore, a.onSubmitProfile)
}

/**
 * `.hesabno-fr-field`: برچسب ۱۲٫۵/۱۸٫۷۵ (۷ زیر آن)، ورودی ۴۴ (گوشهٔ ۱۵، padding ۱۰/۱۲، متن ۱۴/۲۱)، خطا ۱۱٫۵/۱۷٫۲۵ با ۴ فاصله
 * (خالی ⇒ بی ارتفاع)، ۱۳ زیر فیلد. نامعتبر: `box-shadow 0 0 0 1px rgba(244,63,94,.35)`. موبایل (`type="tel"`) چپ‌چین و `font-mono`.
 */
@Composable
private fun Field(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    error: String,
    invalid: Boolean,
    p: OnboardingPalette,
    ltr: Boolean,
    mono: Boolean,
    keyboard: KeyboardType,
    last: Boolean = false,
) {
    FT(label, 12.5f, p.Label, FontWeight.Bold, 18.75f, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(7.dp))
    val shape = RoundedCornerShape(15.dp)
    Box(
        Modifier.fillMaxWidth().height(44.dp)
            .drawBehind {
                if (invalid) {
                    val w = 1.dp.toPx()
                    drawRoundRect(p.InvalidRing, Offset(-w / 2, -w / 2), Size(size.width + w, size.height + w), CornerRadius(15.dp.toPx() + w / 2), style = Stroke(w))
                }
            }
            .clip(shape).background(p.InputBg).border(1.dp, p.InputBorder, shape)
            .absolutePadding(left = 13.dp, right = 13.dp),
        contentAlignment = if (ltr) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (ltr) LayoutDirection.Ltr else LayoutDirection.Rtl) {
            val align = if (ltr) TextAlign.Left else TextAlign.Right
            if (value.isEmpty()) FT(placeholder, 14f, p.Placeholder, FontWeight.Normal, 21f, mono = mono, align = align, modifier = Modifier.fillMaxWidth())
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = fiscalStyle(14f, p.InputText, FontWeight.Normal, 21f, mono = mono, align = align)
                    .copy(textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl),
                cursorBrush = SolidColor(p.InputText),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
    }
    if (error.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        FT(error, 11.5f, p.Error, FontWeight.Normal, 17.25f, modifier = Modifier.fillMaxWidth())
    }
    if (!last) Spacer(Modifier.height(13.dp))
}

@Composable
private fun PermissionsStep(state: OnboardingUiState, t: OnboardingTexts, p: OnboardingPalette, a: OnboardingWizardActions) {
    Title(t.permissionsTitle, p)
    FT(t.permissionsSub, 12f, p.Sub, FontWeight.Normal, 19.8f, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    // `.hesabno-fr-perms-list`: padding-left ۲، فاصلهٔ ۶.
    Column(Modifier.fillMaxWidth().absolutePadding(left = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.permissions.forEach { perm ->
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape)
                    .background(if (perm.granted) p.ItemOnBg else p.ItemBg)
                    .border(1.dp, if (perm.granted) p.ItemOnBorder else p.ItemBorder, shape)
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                    FT(perm.title, 13f, p.ItemTitle, FontWeight.Bold, 19.5f, modifier = Modifier.weight(1f))
                    Switch(perm.granted, p, perm.title) { a.onTogglePermission(perm.key) }
                }
                FT(perm.reason, 11f, p.Reason, FontWeight.Normal, 17.6f, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    PairNav(t, p, a.onBackToProfile, a.onNextFromPermissions)
}

/** `.hesabno-fr-perm-switch` ۴۴×۲۴ با دستگیرهٔ سفید ۱۶ (خاموش: ۵ از راست؛ روشن: ۵ از چپ، مثل RTL مرجع). */
@Composable
private fun Switch(on: Boolean, p: OnboardingPalette, description: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val haptics = com.maymoney.app.ui.motion.rememberHaptics()
    // B181 (N1): `offset` در RTL آینه می‌شود؛ دایره با CenterLeft + offset(5/23) به -5/-23 می‌رفت (روشن نیمه‌بیرون، خاموش کاملاً
    // بیرون و نامرئی). absoluteOffset مثل `translate` CSS همیشه از چپ است: روشن ۵dp از چپ، خاموش ۲۳dp از چپ (۵dp از راست)،
    // هر دو کاملاً درون قاب ۴۴×۲۴. نمونهٔ حرکت: دایره با فنر جابه‌جا می‌شود و لمس لرزش سبک دارد.
    val knobX by androidx.compose.animation.core.animateDpAsState(if (on) 5.dp else 23.dp, com.maymoney.app.ui.motion.Motion.press(), label = "switch-knob")
    Box(
        Modifier.size(44.dp, 24.dp).clip(shape)
            .background(if (on) p.SwitchOn else p.SwitchOff)
            .border(1.dp, if (on) p.SwitchOnBorder else p.SwitchOffBorder, shape)
            .semantics { role = Role.Switch; contentDescription = description }
            .fiscalTap { haptics.tick(); onClick() },
    ) {
        Box(
            Modifier.align(AbsoluteAlignment.CenterLeft).absoluteOffset(x = knobX)
                .size(16.dp).clip(shape).background(p.Knob),
        )
    }
}

@Composable
private fun PreferencesStep(state: OnboardingUiState, t: OnboardingTexts, p: OnboardingPalette, a: OnboardingWizardActions) {
    Title(t.preferencesTitle, p)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Section(p) {
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                FT(t.dailyLabel, 12.5f, p.ItemTitle, FontWeight.Bold, 18.75f, modifier = Modifier.weight(1f))
                Switch(state.dailyReminder, p, t.dailyLabel, a.onToggleDaily)
            }
            TimeInput(state.timeLabel, p, a.onTimeClick)
        }
        Section(p) {
            FT(t.daysLabel, 12.5f, p.ItemTitle, FontWeight.Bold, 18.75f, modifier = Modifier.fillMaxWidth())
            val options = t.dayOptions
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.take(4).forEach { (id, digit) -> Pill("$digit ${t.dayWord}", id == state.checkAlertDays, p, Modifier.weight(1f)) { a.onSelectDays(id) } }
            }
            // `flex-wrap` با `flex: 1 1 auto`: گزینهٔ پنجم در سطر دوم و تمام‌عرض (۳۰۷).
            options.drop(4).forEach { (id, digit) -> Pill("$digit ${t.dayWord}", id == state.checkAlertDays, p, Modifier.fillMaxWidth()) { a.onSelectDays(id) } }
        }
    }
    Spacer(Modifier.height(14.dp))
    SubmitButton(t.finish, p, arrow = true, textColor = p.SubmitText, fontSize = 14f, modifier = Modifier.fillMaxWidth(), onClick = a.onFinish)
    Spacer(Modifier.height(10.dp))
    BackButton(t.backToPermissions, p, Modifier.fillMaxWidth(), 14.dp, 12f, arrow = true, onClick = a.onBackToPermissions)
}

/** `.hesabno-fr-pref-section`: گوشهٔ ۱۶، padding ۱۲/۱۳، فاصلهٔ ۸. */
@Composable
private fun Section(p: OnboardingPalette, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(p.ItemBg).border(1.dp, p.ItemBorder, shape).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** `.hesabno-fr-pill` ۳۶ بلند، گوشهٔ ۱۱، ۱۲/۱۸؛ انتخاب‌شده سبز. */
@Composable
private fun Pill(label: String, selected: Boolean, p: OnboardingPalette, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier.height(36.dp).clip(shape)
            .background(if (selected) p.PillOnBg else p.PillBg)
            .border(1.dp, if (selected) p.PillOnBorder else p.PillBorder, shape)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .fiscalTap(onClick),
        contentAlignment = Alignment.Center,
    ) { FT(label, 12f, if (selected) p.PillOnText else p.PillText, FontWeight.Bold, 18f, mono = true) }
}

/**
 * ورودی `type="time"` (`.hesabno-fr-time-input`، ۴۱ بلند، گوشهٔ ۱۲، padding ۹/۱۲، ۱۴/۸۰۰ `font-mono`): مثل مرجع Chromium متن
 * «09:00 PM» چپ‌چین و نماد ساعت ۱۲px در ۱۹ از راست. لمس ⇒ انتخابگر ساعت اندروید در میزبان ([onClick]).
 */
@Composable
private fun TimeInput(label: String, p: OnboardingPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.fillMaxWidth().height(41.dp).clip(shape).background(p.InputBg).border(1.dp, p.InputBorder, shape)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .fiscalTap(onClick),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            FT(label, 14f, p.InputText, FontWeight.Bold, 21f, mono = true, align = TextAlign.Left,
                modifier = Modifier.align(AbsoluteAlignment.CenterLeft).absolutePadding(left = 14.dp))
            LucideIcon(Lucide.Clock, 13.dp, p.InputText, strokeWidth = 2.2f,
                modifier = Modifier.align(AbsoluteAlignment.CenterRight).absolutePadding(right = 18.dp))
        }
    }
}
