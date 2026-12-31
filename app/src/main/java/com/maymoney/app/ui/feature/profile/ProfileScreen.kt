package com.maymoney.app.ui.feature.profile

import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap
import com.maymoney.app.ui.feature.more.MorePalette
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * صفحهٔ «ویرایش پروفایل» (بند ۸-۲، `Gq` روی مسیر `profile`) در تم تیره و روشن: سربرگ («‹» و نام زنده)، کارت هویت (آواتار با
 * نشان مداد، نام، «کد کاربر: …» با آیکون کپی که مثل WebView زیر متن می‌شکند، «عضویت:» و تاریخ)، انتخابگر آواتار
 * ([ProfileAvatarPicker])، کارت «مشخصات فردی و هویتی» (نام، نام خانوادگی، موبایل، ایمیل)، دکمهٔ ثابت پایین «ذخیره و تأیید» (بالای
 * صفحه‌کلید) و پیام کوتاه پایین (`.hn-toast` با نوار ۳ ثانیه). مثل WebView نوار پایین برنامه ندارد و سربرگ `sticky` عملاً با صفحه
 * اسکرول می‌شود. همهٔ ویرایش‌ها فقط در حافظه‌اند؛ هیچ نوشتنی ندارد. لمس «ذخیره و تأیید» فوکوس را برمی‌دارد (مثل لمس دکمه در WebView).
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    onTogglePicker: () -> Unit = {},
    onEmoji: (String) -> Unit = {},
    onColor: (String) -> Unit = {},
    onFirstName: (String) -> Unit = {},
    onLastName: (String) -> Unit = {},
    onMobile: (String) -> Unit = {},
    onEmail: (String) -> Unit = {},
    onCopy: () -> Unit = {},
    onSave: () -> Unit = {},
    onDismissToast: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = ProfilePalette.forTheme(state.isLight)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page).windowInsetsPadding(WindowInsets.statusBars)) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Header(state.title, p, onBack)
                // `p-4 space-y-4` + `pb-20` ریشه: ۱۵ + ۱۵ (margin آخرین بخش) + ۷۵ زیر کارت دوم.
                Column(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp)) {
                    IdentityCard(state, p, onTogglePicker, onCopy)
                    if (state.pickerOpen) {
                        Spacer(Modifier.height(15.dp))
                        ProfileAvatarPicker(
                            groups = state.emojiGroups,
                            colors = state.colors,
                            selectedEmoji = state.avatarEmoji,
                            selectedColor = state.avatarColorId,
                            light = state.isLight,
                            p = p,
                            onEmoji = onEmoji,
                            onColor = onColor,
                        )
                    }
                    Spacer(Modifier.height(15.dp))
                    DetailsCard(state, p, onFirstName, onLastName, onMobile, onEmail)
                }
            }
            SaveButton(p, onSave)
            state.toast?.let { ProfileToast(it, onDismissToast) }
        }
    }
}

/** سربرگ `px-4 py-3 border-b` (۵۶٫۸): دکمهٔ گرد ۳۳٫۲۵ (`p-1.5 -mr-1.5`، `ChevronLeft` چرخیده ۲۲)، فاصلهٔ ۷٫۵، عنوان ۱۳٫۱۲۵/۹۰۰. */
@Composable
private fun Header(title: String, p: ProfilePalette, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.Page)) {
        Row(
            Modifier.fillMaxWidth().height(55.8.dp).absolutePadding(left = 15.dp, right = 9.375.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(33.25.dp).fiscalBox(p.BackBg, null, CircleShape).fiscalTap(onBack).semantics { contentDescription = "بازگشت" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 22.dp, p.BackIcon) }
            Spacer(Modifier.width(7.5.dp))
            PT(title, 13.125f, p.Title, FontWeight.Black, 18.75f, Modifier.weight(1f, fill = false))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.HeaderLine))
    }
}

/** کارت `rounded-3xl p-4 flex items-center gap-3.5` (۹۷٫۹): آواتار ۵۲٫۵ و ستون متن ۶۵٫۹. */
@Composable
private fun IdentityCard(state: ProfileUiState, p: ProfilePalette, onTogglePicker: () -> Unit, onCopy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarButton(state.avatarEmoji, state.avatarColorId, state.isLight, p, onTogglePicker)
        Spacer(Modifier.width(13.125.dp))
        Column(Modifier.weight(1f)) {
            PT(state.title, 13.125f, p.Name, FontWeight.Bold, 18.75f, Modifier.fillMaxWidth())
            Spacer(Modifier.height(3.75.dp))
            // دکمهٔ `inline-flex whitespace-nowrap font-mono text-[11px]`: در WebView آیکون ۱۱ زیر متن می‌شکند (۲۵٫۶۷ = ۱۴٫۶۷ + ۱۱).
            Box(Modifier.height(25.67.dp).fiscalTap(onCopy).semantics { contentDescription = "کپی شناسه کاربری" }) {
                FT(state.userCodeText, 11f, p.Code, FontWeight.Normal, 14.667f, mono = true)
                LucideIcon(
                    if (state.copied) Lucide.Check else Lucide.Copy, 11.dp, if (state.copied) p.Emerald else p.CodeIcon,
                    modifier = Modifier.align(Alignment.TopStart).padding(top = 14.667.dp),
                )
            }
            Spacer(Modifier.height(3.75.dp))
            Row(Modifier.height(14.dp), verticalAlignment = Alignment.CenterVertically) {
                FT("عضویت:", 10.5f, p.MemberLabel, FontWeight.Normal, 14f)
                Spacer(Modifier.width(5.625.dp))
                FT(state.membershipDate, 10.5f, p.MemberDate, FontWeight.Normal, 14f, mono = true)
            }
        }
    }
}

/** آواتار `w-14 h-14 rounded-2xl bg-gradient-to-tr` (شکلک ۲۲٫۵/۹۰۰) و نشان مداد `-bottom-1 -right-1 w-5 h-5`. */
@Composable
private fun AvatarButton(emoji: String, colorId: String, light: Boolean, p: ProfilePalette, onClick: () -> Unit) {
    val colors = MorePalette.avatarGradient(colorId, light)
    Box(Modifier.size(52.5.dp)) {
        Box(
            Modifier.matchParentSize().clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(colors, start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f)))
                .fiscalTap(onClick).semantics { contentDescription = "تغییر آیکون و رنگ آواتار" },
            contentAlignment = Alignment.Center,
        ) {
            Text(emoji, Modifier.webLineBox(22.5f, 30f), maxLines = 1, softWrap = false, style = fiscalStyle(22.5f, ProfilePalette.White, FontWeight.Black, 30f))
        }
        Box(
            Modifier.align(AbsoluteAlignment.BottomRight).absoluteOffset(x = 3.75.dp, y = 3.75.dp).size(18.75.dp)
                .fiscalBox(p.BadgeBg, p.BadgeBorder, CircleShape).fiscalTap(onClick).semantics { contentDescription = "ویرایش آواتار" },
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.PenLine, 11.dp, p.Emerald) }
    }
}

/** کارت «مشخصات فردی و هویتی» (`rounded-3xl p-4 space-y-3.5`، ۲۵۲٫۹). */
@Composable
private fun DetailsCard(
    state: ProfileUiState,
    p: ProfilePalette,
    onFirstName: (String) -> Unit,
    onLastName: (String) -> Unit,
    onMobile: (String) -> Unit,
    onEmail: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).padding(16.dp)) {
        Row(Modifier.height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.User, 15.dp, p.Emerald)
            Spacer(Modifier.width(7.5.dp))
            FT("مشخصات فردی و هویتی", 11.25f, p.SectionTitle, FontWeight.Bold, 15f)
        }
        Spacer(Modifier.height(13.125.dp))
        Row(Modifier.fillMaxWidth()) {
            ProfileFieldBlock(
                "نام:", state.firstName, onFirstName, "مثلاً علی", Lucide.User, 14.dp, "نام", p,
                modifier = Modifier.weight(1f), invalid = ProfileField.FIRST_NAME in state.errors,
            )
            Spacer(Modifier.width(9.375.dp))
            ProfileFieldBlock("نام خانوادگی:", state.lastName, onLastName, "مثلاً حسینی", Lucide.User, 14.dp, "نام خانوادگی", p, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(13.125.dp))
        ProfileFieldBlock(
            "شماره تلفن همراه:", state.mobile, onMobile, "۰۹۱۲۳۴۵۶۷۸۹", Lucide.Phone, 15.dp, "شماره تلفن همراه", p,
            ltr = true, mono = true, keyboardType = KeyboardType.Phone, invalid = ProfileField.MOBILE in state.errors,
        )
        Spacer(Modifier.height(13.125.dp))
        ProfileFieldBlock(
            "آدرس ایمیل:", state.email, onEmail, "name@example.com", Lucide.Mail, 15.dp, "آدرس ایمیل", p,
            ltr = true, mono = true, keyboardType = KeyboardType.Email, invalid = ProfileField.EMAIL in state.errors,
        )
    }
}

/**
 * «ذخیره و تأیید» (`hesabno-sticky-page-submit` 235): ثابت در پایین با `bottom = kb-offset + 12`، پهنای ۳۶۱، `py-3 rounded-2xl`
 * (۳۸٫۵)، آیکون `Save` ۱۶ و متن ۱۱٫۲۵/۷۰۰. سایه مثل صفحه‌های قبلی رسم نمی‌شود.
 */
@Composable
private fun BoxScope.SaveButton(p: ProfilePalette, onSave: () -> Unit) {
    val focus = LocalFocusManager.current
    Row(
        Modifier.align(Alignment.BottomCenter).imePadding().padding(bottom = 12.dp).width(361.dp).height(38.5.dp)
            .appButtonSurface(p.SaveBg, RoundedCornerShape(15.dp))
            .fiscalTap {
                focus.clearFocus()
                onSave()
            }
            .semantics { contentDescription = "ذخیره و تأیید" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.Save, 16.dp, p.SaveText)
        Spacer(Modifier.width(7.5.dp))
        FT("ذخیره و تأیید", 11.25f, p.SaveText, FontWeight.Bold, 15f)
    }
}

/**
 * پیام کوتاه `.hn-toast` (078 + 235): ۸۸ بالای پایین صفحه، پهنای `min(92vw, 420px)` (۳۶۱٫۵)، `rounded 16`، زمینهٔ
 * `rgba(28,25,23,.97)` در هر دو تم، متن ۱۳/۲۰٫۸ و نوار زمردی ۳px که در ۳ ثانیه از چپ به راست جمع می‌شود (`transform-origin: right`).
 * کشیدن افقی بیش از ۷۰ (مثل 078) یا رو به پایین آن را می‌بندد (N11/B188).
 */
@Composable
private fun BoxScope.ProfileToast(toast: ProfileToastUi, onDismiss: () -> Unit) {
    val progress = remember(toast.id) { Animatable(1f) }
    LaunchedEffect(toast.id) { progress.animateTo(0f, tween(ProfileViewModel.TOAST_MS.toInt(), easing = LinearEasing)) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp).width(361.5.dp)
            // N11/B188: همان کشیدن برای بستن سراسری (افقی بیش از ۷۰ مثل 078، و رو به پایین).
            .then(com.maymoney.app.ui.motion.swipeToDismissOf(toast.id, onDismiss))
            .clip(shape).background(ProfilePalette.ToastBg).border(1.dp, ProfilePalette.ToastBorder, shape),
    ) {
        FT(
            toast.text, 13f, ProfilePalette.ToastText, FontWeight.Normal, 20.8f, maxLines = 3,
            modifier = Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 13.dp, bottom = 12.dp),
        )
        Box(Modifier.fillMaxWidth().padding(horizontal = 1.dp).height(3.dp)) {
            Box(Modifier.align(AbsoluteAlignment.CenterRight).fillMaxWidth(progress.value).fillMaxHeight().background(ProfilePalette.ToastBar))
        }
        Spacer(Modifier.height(1.dp))
    }
}

/** متن یک‌خطی با «…» (`truncate`) و جعبهٔ سطر CSS. */
@Composable
private fun PT(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = fiscalStyle(size, color, weight, lineHeight),
    )
}
