package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.AppButtonDefaults
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.skeleton

/**
 * نمونهٔ طراحی ۲ (UI-M2؛ تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۲۲:۴۰؛ بیرون از هم‌ارزی WebView، فقط ظاهر، بی هیچ تغییری در منطق حسابداری):
 * سطح کارت‌ها با سایهٔ نرم (D2)، چیپ آیکون یک‌دست (D6)، حالت خالی با آیکون و پیوند (D4)، مبلغ با «ریال» کوچک‌تر و صفر کم‌رنگ (D4/D5) و
 * اسکلت بارگذاری (D7). رنگ‌ها از [HomePalette] در هر دو تم (D8).
 */

/** D4/D5: [WebText] خانه مبلغ‌های «… ریال» را با عدد پررنگ و «ریال» کوچک‌تر و کم‌رنگ‌تر می‌کشد و «۰ ریال» را کم‌رنگ؛ فقط درون خانه روشن است. */
val LocalAmountStyling = staticCompositionLocalOf { false }

/** واحد پول همیشه ریال است (Native کاملاً ریالی). */
private const val RIAL = "ریال"

/**
 * متن مبلغ [text] (همان متن ViewModel، دست‌نخورده) با سبک D5: عدد با وزن [weight]، «ریال» ۸۲٪ اندازه با وزن ۵۰۰ و کدری ۷۲٪؛ مبلغ صفر
 * (همهٔ رقم‌ها ۰/۰) با [muted]. متنی که به «ریال» ختم نمی‌شود یا رقمی ندارد (مثلاً «•••») null است و ساده کشیده می‌شود.
 */
internal fun styledAmount(text: String, sizePx: Float, color: Color, muted: Color): Pair<AnnotatedString, Color>? {
    val trimmed = text.trimEnd()
    if (!trimmed.endsWith(RIAL)) return null
    val unitStart = trimmed.length - RIAL.length
    val number = trimmed.substring(0, unitStart)
    val digits = number.filter { it in '0'..'9' || it in '۰'..'۹' }
    if (digits.isEmpty() || !number.endsWith(" ")) return null
    val zero = digits.all { it == '0' || it == '۰' }
    val base = if (zero) muted else color
    val builder = AnnotatedString.Builder(text)
    builder.addStyle(SpanStyle(fontSize = (sizePx * 0.82f).sp, fontWeight = FontWeight.Medium, color = base.copy(alpha = base.alpha * 0.72f)), unitStart, trimmed.length)
    return builder.toAnnotatedString() to base
}

/** آیا متن مبلغ صفر است («۰»، «۰ ریال»، «0»)؛ برای کم‌رنگ کردن مبلغ‌های hero (D4). */
internal fun isZeroAmount(text: String): Boolean {
    val digits = text.filter { it in '0'..'9' || it in '۰'..'۹' }
    return digits.isNotEmpty() && digits.all { it == '0' || it == '۰' }
}

/**
 * D2: سطح کارت خانه — سفید با سایهٔ بسیار نرم به‌جای حاشیهٔ دیدنی در روشن؛ در تیره یک پله روشن‌تر از صفحه با خط ۶٪ سفید.
 * [elevationScale] برای جعبه‌های کوچک‌تر (سایهٔ کمتر).
 */
@Composable
internal fun Modifier.homeCard(shape: Shape = AppButtonDefaults.CardShape, elevationScale: Float = 1f): Modifier {
    val p = HomeColors
    val elevation = (p.CardElevationDp * elevationScale).dp
    val stroke = p.CardStroke
    return this
        .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false, ambientColor = p.CardShadow, spotColor = p.CardShadow) else Modifier)
        .clip(shape)
        .background(p.CardSurface)
        .then(if (stroke != null) Modifier.border(1.dp, stroke, shape) else Modifier)
}

/** جعبهٔ درون کارت (بی حاشیه، زمینهٔ کم‌رنگ). */
@Composable
internal fun Modifier.homeInset(shape: Shape): Modifier = this.clip(shape).background(HomeColors.CardInset)

/** D6: اندازه و شکل یکسان همهٔ چیپ‌های آیکون عنوان ویجت‌ها. */
internal val IconChipSize: Dp = 30.dp
internal val IconChipShape = RoundedCornerShape(10.dp)

/** D6: چیپ آیکون عنوان: مربع گرد ۳۰dp، زمینهٔ کم‌رنگ هم‌خانوادهٔ [tint]، بی حاشیه. */
@Composable
internal fun HomeIconChip(tint: Color, content: @Composable () -> Unit) {
    Box(
        Modifier.size(IconChipSize).clip(IconChipShape).background(tint.copy(alpha = HomeColors.IconChipAlpha)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** D6: چیپ با آیکون Lucide ۱۷dp. */
@Composable
internal fun HomeIconChip(icon: Lucide, tint: Color) = HomeIconChip(tint) { LucideIcon(icon, 17.dp, tint) }

/**
 * D4: حالت خالی به‌جای جعبهٔ خاکستری ساده: آیکون کوچک در دایرهٔ کم‌رنگ، متن همان WebView، و اگر [link] باشد پیوند رنگی (مثلاً
 * «ثبت اولین هزینه» ⇒ فرم ثبت با همان نوع).
 */
@Composable
internal fun HomeEmptyState(icon: Lucide, text: String, tint: Color, link: String? = null, onLink: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().homeInset(shape).padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(tint.copy(alpha = HomeColors.IconChipAlpha)),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, 17.dp, tint) }
        Spacer(Modifier.height(8.dp))
        WebText(text, 11.25f, HomeColors.TodayEmptyText, HomeColors.InheritedWeight, lineHeight = 15f)
        if (link != null && onLink != null) {
            Spacer(Modifier.height(8.dp))
            val linkShape = RoundedCornerShape(10.dp)
            Row(
                Modifier.clip(linkShape).background(tint.copy(alpha = HomeColors.IconChipAlpha))
                    .clickable(role = Role.Button, onClick = onLink)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Plus, 13.dp, tint, strokeWidth = 2.6f)
                Spacer(Modifier.width(4.dp))
                WebText(link, 11.25f, tint, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

/**
 * D7: اسکلت خانه تا آمدن دادهٔ اول (به‌جای صفرها/جای خالی): کارت «موجودی کل»، دو کارت ثابت و یک ویجت، با همان سطح و گوشهٔ کارت‌ها.
 * [heroOnly] وقتی کارت‌ها رسیده‌اند ولی hero نه.
 */
@Composable
internal fun HomeSkeleton(heroOnly: Boolean = false) {
    val p = HomeColors
    Box(Modifier.fillMaxWidth().height(138.dp).skeleton(AppButtonDefaults.CardShape, p.SkeletonBase, p.SkeletonHighlight).testTag(SKELETON_TAG))
    if (!heroOnly) HomeSkeletonCards()
}

/** D7: اسکلت کارت‌های ثابت و یک ویجت (زیر سه دکمهٔ ثبت). */
@Composable
internal fun HomeSkeletonCards() {
    Row(Modifier.fillMaxWidth().testTag(SKELETON_TAG), horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
        repeat(2) { SkeletonCard(Modifier.weight(1f)) }
    }
    SkeletonCard(Modifier.fillMaxWidth())
}

/** برچسب آزمون اسکلت‌ها. */
internal const val SKELETON_TAG = "home-skeleton"

@Composable
private fun SkeletonCard(modifier: Modifier) {
    val p = HomeColors
    val line = RoundedCornerShape(6.dp)
    Column(modifier.homeCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(IconChipSize).skeleton(IconChipShape, p.SkeletonBase, p.SkeletonHighlight))
            Spacer(Modifier.width(9.375.dp))
            Box(Modifier.width(72.dp).height(12.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
        }
        Box(Modifier.fillMaxWidth().height(10.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
        Box(Modifier.fillMaxWidth(0.7f).height(10.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
    }
}
