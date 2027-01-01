package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.HomeWidgetsText
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import kotlin.math.roundToInt
import com.maymoney.app.ui.motion.swipeToDismiss

/**
 * منوی «…» ویجت‌های خانه (فاز C، C-8b؛ `fc` در 067): دکمهٔ ۲۹٫۲۵ گوشهٔ چپ بالای هر کارت (`absolute left-2.5 top-2.5`) و منوی
 * ۱۵۵ پهن زیر آن (`absolute left-0 top-9`) با «مدیریت» (پنجرهٔ «تنظیمات صفحه اول») و «حذف» (`ce`). منو در لایهٔ روی کل خانه
 * کشیده می‌شود (جای دکمه از `boundsInRoot`) تا کارت‌های بعدی رویش نیفتند؛ لمس بیرون منو را می‌بندد (`mousedown` بیرون در WebView)
 * و با `pointerInput` به صفحهٔ زیرین نمی‌رسد.
 */
class WidgetMenuState(
    val open: String?,
    val onToggle: (String) -> Unit,
    val anchors: MutableMap<String, Rect>,
)

val LocalWidgetMenu = staticCompositionLocalOf<WidgetMenuState?> { null }

/** دکمهٔ «…» کارت [key] (کلید `hesabno:homeWidgets`؛ بخش درآمد ویجت امروز `todayIncomes`). */
@Composable
internal fun WidgetMenuButton(key: String, modifier: Modifier = Modifier) {
    val menu = LocalWidgetMenu.current
    val open = menu?.open == key
    val shape = RoundedCornerShape(11.25.dp)
    val icon = HomeColors.TextMuted
    Box(
        modifier = modifier
            .size(WIDGET_MENU_BUTTON_SIZE)
            .then(if (open) Modifier.drawRing(icon) else Modifier)
            .clip(shape)
            .background(if (open) HomeColors.WidgetMenuButtonOpen else HomeColors.WidgetMenuButton)
            .onGloballyPositioned { menu?.anchors?.set(key, it.boundsInRoot()) }
            .then(if (menu != null) Modifier.clickable { menu.onToggle(key) } else Modifier)
            .semantics { contentDescription = HomeWidgetsText.MENU_TITLE },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(Lucide.Ellipsis, 18.dp, icon) }
}

/** اندازهٔ دکمهٔ «…» سربرگ ویجت (و چرخ‌دندهٔ B236). */
internal val WIDGET_MENU_BUTTON_SIZE = 29.25.dp

/** B236: برچسب آزمون دکمهٔ چرخ‌دندهٔ سربرگ ویجت. */
const val WIDGET_SETTINGS_BUTTON_TAG = "home-widget-settings"

/** B236 (۲۰۲۷-۰۱-۰۲): چرخ‌دندهٔ سربرگ ویجت — همان اندازه، گوشه، زمینه و رنگ آیکون دکمهٔ «…»؛ لمس ⇒ [onClick]. */
@Composable
internal fun WidgetSettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(11.25.dp)
    Box(
        modifier = modifier
            .size(WIDGET_MENU_BUTTON_SIZE)
            .clip(shape)
            .background(HomeColors.WidgetMenuButton)
            .clickable(onClick = onClick)
            .testTag(WIDGET_SETTINGS_BUTTON_TAG)
            .semantics { contentDescription = "تنظیم میانبرها" },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(Lucide.Settings, 17.dp, HomeColors.TextMuted) }
}

/**
 * لایهٔ منوی باز: پردهٔ شفاف (لمس ⇒ [onDismiss]) و جعبهٔ منو در (چپ دکمه، بالای دکمه + ۳۳٫۷۵). اندازه‌ها از
 * `docs/references/phaseC/home-widget-menu-*.txt`: پدینگ ۵٫۶۲۵ + حاشیهٔ ۱، گزینه‌ها ۳۰ (`px-3 py-2`، آیکون ۱۴، فاصلهٔ ۷٫۵،
 * متن ۱۱٫۲۵/۱۵) با خط جداکنندهٔ ۱px میانشان.
 */
@Composable
internal fun WidgetMenuOverlay(menu: WidgetMenuState, onManage: () -> Unit, onRemove: (String) -> Unit, onDismiss: () -> Unit) {
    val key = menu.open ?: return
    var origin by remember { mutableStateOf(Offset.Zero) }
    val anchor = menu.anchors[key]
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(key) { detectTapGestures { onDismiss() } },
    ) {
        if (anchor != null) {
            // N8/B186: جای منو با مختصات مطلق (از چپ صفحه) مثل `absolute left-0 top-9` WebView: لبهٔ چپ منو = لبهٔ چپ دکمهٔ «…»
            // (گوشهٔ چپ کارت در RTL)، ۳۳٫۷۵ زیر بالای دکمه. پیش‌تر `Modifier.offset` درون جعبهٔ RTL آینه می‌شد و منو از سمت راست
            // زیر عنوان باز می‌شد. لبه‌ها درون صفحه می‌مانند.
            val menuWidth = with(density) { MENU_WIDTH.toPx() }
            val edge = with(density) { 8.dp.toPx() }
            val maxX = (constraints.maxWidth - menuWidth - edge).coerceAtLeast(edge)
            val x = (anchor.left - origin.x).coerceIn(edge, maxX).roundToInt()
            // B234: نزدیک پایین (نوار زبانه‌ها) منو رو به بالا، بالای دکمه، باز می‌شود تا بریده یا زیر نوار نرود.
            val below = with(density) { (anchor.top - origin.y + 33.75.dp.toPx()).roundToInt() }
            val menuHeight = with(density) { MENU_HEIGHT_ESTIMATE.toPx() }
            val limit = constraints.maxHeight - with(density) { (MENU_BOTTOM_RESERVE + 8.dp).toPx() }
            val y = if (below + menuHeight <= limit) below else with(density) {
                (anchor.top - origin.y - 4.dp.toPx() - menuHeight).roundToInt().coerceAtLeast(edge.roundToInt())
            }
            val shape = RoundedCornerShape(15.dp)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    Modifier.align(AbsoluteAlignment.TopLeft)
                        .absoluteOffset { IntOffset(x, y) }
                        .width(MENU_WIDTH)
                        .testTag(MENU_TAG)
                        .shadow(25.dp, shape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                        .clip(shape)
                        .background(HomeColors.MenuBg)
                        .border(1.dp, HomeColors.MenuBorder, shape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(6.625.dp),
                ) {
                    MenuItem(HomeWidgetsText.MENU_MANAGE, Lucide.SlidersHorizontal, HomeColors.MenuManageIcon, HomeColors.MenuManageText, HomeColors.MenuManageBg) {
                        onManage()
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.MenuDivider))
                    MenuItem(HomeWidgetsText.MENU_REMOVE, Lucide.Trash2, HomeColors.MenuRemoveIcon, HomeColors.MenuRemoveText, HomeColors.MenuRemoveBg) {
                        onRemove(key)
                    }
                }
            }
        }
    }
}

/** پهنای منوی «…» (`w-[155px]` در `fc`). */
internal val MENU_WIDTH = 155.dp

/** B234: بلندی منوی «…» (پدینگ ۶٫۶۲۵×۲، دو گزینهٔ ۳۰، خط ۱ و حاشیه) برای باز شدن رو به بالا نزدیک پایین. */
internal val MENU_HEIGHT_ESTIMATE = 77.dp

/** B234: نوار زبانه‌های پایین خانه که منو رویش باز نمی‌شود. */
internal val MENU_BOTTOM_RESERVE = 90.dp

/** برچسب آزمون جعبهٔ منو (N8/B186). */
internal const val MENU_TAG = "home-widget-menu"

@Composable
private fun MenuItem(label: String, icon: Lucide, iconColor: Color, textColor: Color, bg: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(11.25.dp)).background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 14.dp, iconColor)
        Spacer(Modifier.width(7.5.dp))
        WebText(label, 11.25f, textColor, HomeColors.MenuWeight, lineHeight = 15f)
    }
}

/**
 * پیام کوتاه محلی خانه (`W`، `fixed bottom-20 left-1/2 -translate-x-1/2`): حداکثر نیم پهنای صفحه (متن بلند دوسطری می‌شود)،
 * ۷۵ بالاتر از پایین، `px-4 py-2 rounded-2xl` با حاشیه، `circle-check` ۱۵ زمردی و متن ۱۱٫۲۵/۱۵. N11/B188: با [onDismiss] کشیدن
 * افقی یا رو به پایین آن را می‌بندد (زمان‌سنج میزبان می‌ماند).
 */
@Composable
fun HomeToast(toast: HomeToastUi, themeRaw: String?, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalHomePalette provides HomePalette.forTheme(themeRaw),
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        val shape = RoundedCornerShape(15.dp)
        BoxWithConstraints(modifier.fillMaxSize().padding(bottom = 75.dp), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier
                    .widthIn(max = maxWidth / 2)
                    // N11/B188: کشیدن افقی یا رو به پایین پیام را پیش از پایان زمانش می‌بندد.
                    .then(if (onDismiss != null) Modifier.swipeToDismiss(toast.id, onDismiss) else Modifier)
                    .shadow(12.dp, shape, ambientColor = Color(0x1A000000), spotColor = Color(0x1A000000))
                    .clip(shape)
                    .background(HomeColors.HomeToastBg)
                    .border(1.dp, HomeColors.HomeToastBorder, shape)
                    .padding(horizontal = 16.dp, vertical = 8.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.CircleCheck, 15.dp, HomeColors.HomeToastIcon)
                Spacer(Modifier.width(7.5.dp))
                Text(
                    toast.text,
                    Modifier.webLineBox(11.25f, 15f),
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontWeight = HomeColors.HomeToastWeight,
                        fontSize = 11.25.sp,
                        lineHeight = 15.sp,
                        color = HomeColors.HomeToastText,
                        textDirection = TextDirection.Rtl,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        textMotion = com.maymoney.app.ui.components.WebText.Motion,
                    ),
                )
            }
        }
    }
}

/** `ring-1`: حلقهٔ ۱px بیرون جعبه (box-shadow با spread) به رنگ [color]، گوشهٔ ۱۱٫۲۵ + ۱. */
private fun Modifier.drawRing(color: Color): Modifier = this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-w / 2, -w / 2),
        size = androidx.compose.ui.geometry.Size(size.width + w, size.height + w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.25.dp.toPx() + w / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w),
    )
}
