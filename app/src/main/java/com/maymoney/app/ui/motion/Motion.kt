package com.maymoney.app.ui.motion

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectDragGestures
import kotlinx.coroutines.launch

/**
 * سامانهٔ حرکت مرکزی (نمونهٔ طراحی تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۰ ۲۰:۴۲؛ ممیزی «حرکت و طراحی — نمونه»). همهٔ فنرها و زمان‌ها فقط
 * این‌جا تعریف می‌شوند تا حس برنامه یک‌دست بماند: فنر نرم بی‌جهش (میرایی ≥ ۰٫۸۵ ⇒ بیش‌جهش حداکثر حدود ۱٪)، بی هیچ تغییری در
 * منطق حسابداری. بند ۶ (حرکت پیش‌بینانهٔ Back) عمداً نیست (رد مالک).
 */
object Motion {
    /** میرایی پیش‌فرض: نرم، بی جهش محسوس. */
    const val DAMPING: Float = 0.9f

    /** سختی فنر صفحه‌ها و برگه‌ها (کمی آرام‌تر از MediumLow پیش‌فرض Compose). */
    const val STIFFNESS_SCREEN: Float = 380f

    /** سختی فنر بازخورد لمس و قرص زبانهٔ انتخاب‌شده (سریع‌تر). */
    const val STIFFNESS_PRESS: Float = 900f

    /** بازخورد فشردن دکمه/کارت. */
    const val PRESS_SCALE: Float = 0.97f

    /** صفحهٔ قبلی هنگام باز شدن صفحهٔ تازه این کسر از پهنا عقب می‌رود و تا [PREVIOUS_ALPHA] کم‌رنگ می‌شود. */
    const val PREVIOUS_SHIFT: Float = 0.22f
    const val PREVIOUS_ALPHA: Float = 0.55f

    /** جابه‌جایی زبانه‌های پایین: فقط محوشدن متقاطع کوتاه. */
    const val TAB_FADE_MS: Int = 220

    /** شمارش کوتاه مبلغ‌ها وقتی عوض می‌شوند. */
    const val COUNT_UP_MS: Int = 450

    /** کشیدن برگه به پایین بیش از این (dp) یا با سرعت بیش از [SHEET_FLING_DP_PER_S] آن را می‌بندد. */
    const val SHEET_DISMISS_DP: Float = 110f
    const val SHEET_FLING_DP_PER_S: Float = 1200f

    /**
     * N9/B187: گام‌های فرم شروع کار هر دو با تمام پهنا جابه‌جا می‌شوند (گام تازه از جلو، گام قبل تا بیرون از لبهٔ دیگر) و گام قبل زود
     * محو می‌شود؛ ظرف بریده می‌شود ([stepTransform]). جابه‌جایی ۲۲٪ صفحه‌ها برای گام‌های بی‌زمینه روی هم می‌افتاد.
     */
    const val STEP_FADE_OUT_MS: Int = 140
    const val STEP_FADE_IN_MS: Int = 220

    /**
     * N11/B188: پیام کوتاه پایین صفحه با کشیدن بسته می‌شود — افقی بیش از [TOAST_DISMISS_DP] (همان ۷۰px اسکریپت 078 WebView) یا
     * به پایین بیش از [TOAST_DISMISS_DOWN_DP]، یا پرتاب سریع‌تر از [TOAST_FLING_DP_PER_S]؛ کدری مثل WebView `max(0.2, 1 - |dx|/250)`.
     */
    const val TOAST_DISMISS_DP: Float = 70f
    const val TOAST_DISMISS_DOWN_DP: Float = 36f
    const val TOAST_FADE_DP: Float = 250f
    const val TOAST_FLING_DP_PER_S: Float = 900f
    const val TOAST_OUT_MS: Int = 180

    /** D7: یک گذر درخشش اسکلت بارگذاری خانه. */
    const val SHIMMER_MS: Int = 1300

    /** UI-M8 (قفل، B211): لرزش افقی نقطه‌های PIN پس از رمز نادرست (dp، سه رفت‌وبرگشت میرا). */
    const val LOCK_SHAKE_MS: Int = 380

    fun lockShake(): FiniteAnimationSpec<Float> = androidx.compose.animation.core.keyframes {
        durationMillis = LOCK_SHAKE_MS
        0f at 0
        -12f at 55
        11f at 115
        -8f at 175
        6f at 240
        -3f at 305
        0f at LOCK_SHAKE_MS
    }

    /** UI-M8 (B211): پر شدن نقطهٔ PIN (کمی بیش‌جهش ملایم). */
    fun <T> lockDot(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** UI-M8 (B213): بسته شدن قلاب قفل سربرگ خانه با جهش کوچک؛ پس از [LOCK_SHACKLE_MS] صفحهٔ قفل می‌آید. */
    fun <T> lockShackle(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.42f, stiffness = 520f)
    const val LOCK_SHACKLE_MS: Long = 420

    /** UI-M8 (B213): ورود نرم صفحهٔ قفل پس از دکمهٔ قفل خانه (محو + بزرگ‌نمایی ۰٫۹۶ ⇒ ۱). */
    const val LOCK_ENTER_MS: Int = 260
    const val LOCK_ENTER_SCALE: Float = 0.96f

    fun <T> lockEnter(): FiniteAnimationSpec<T> = tween(LOCK_ENTER_MS, easing = FastOutSlowInEasing)

    /** UI-M8: باز/بسته شدن چِورون «متن پیامک» و جابه‌جایی زبانه‌های راهنما. */
    fun <T> chevron(): FiniteAnimationSpec<T> = spring(dampingRatio = DAMPING, stiffness = STIFFNESS_PRESS)

    fun <T> soft(): FiniteAnimationSpec<T> = spring(dampingRatio = DAMPING, stiffness = STIFFNESS_SCREEN)

    fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = STIFFNESS_PRESS)

    fun <T> sheet(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow)

    private val screenOffset: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = 0.95f, stiffness = STIFFNESS_SCREEN, visibilityThreshold = IntOffset.VisibilityThreshold)

    private val listSize: FiniteAnimationSpec<IntSize> =
        spring(dampingRatio = DAMPING, stiffness = STIFFNESS_SCREEN, visibilityThreshold = IntSize.VisibilityThreshold)

    /** فنر اندازهٔ فهرست‌ها (`animateContentSize`) هنگام افزودن/حذف ردیف. */
    fun listSize(): FiniteAnimationSpec<IntSize> = listSize

    /** UI-M4 (تأیید مالک ۲۰۲۶-۱۲-۳۱): محو جزئیات کارت تراکنش هنگام باز/بسته شدن. */
    const val CARD_FADE_MS: Int = 200

    /**
     * UI-M4: باز شدن کارت تراکنش — بخش جزئیات با همان فنر اندازهٔ فهرست از بالا به پایین باز می‌شود و محو به درون می‌آید؛ بخش بسته
     * (سر کارت) جابه‌جا نمی‌شود و ردیف‌های زیرین با رشد ارتفاع کارت نرم پایین می‌روند.
     */
    fun cardExpand(): EnterTransition = expandVertically(animationSpec = listSize, expandFrom = Alignment.Top) + fadeIn(tween(CARD_FADE_MS))

    /** UI-M4: بسته شدن کارت تراکنش — جزئیات به سمت بالا جمع و هم‌زمان محو می‌شود. */
    fun cardCollapse(): ExitTransition = shrinkVertically(animationSpec = listSize, shrinkTowards = Alignment.Top) + fadeOut(tween(CARD_FADE_MS))

    /**
     * جابه‌جایی صفحه‌ها. [depthFrom]/[depthTo]: عمق صفحه (۰ زبانه‌های پایین، ۱ صفحه‌های تمام‌صفحه، ۲ فرم ثبت). عمیق‌تر ⇒ رفتن به جلو:
     * صفحهٔ تازه از سمت «جلو» می‌آید — در RTL از چپ — و صفحهٔ قبلی کمی به راست عقب می‌رود و کم‌رنگ می‌شود؛ برگشت برعکس.
     * هم‌عمق (دو زبانهٔ پایین) ⇒ فقط محوشدن متقاطع. [rtl] جهت را برای LTR هم درست نگه می‌دارد.
     */
    fun screenTransform(depthFrom: Int, depthTo: Int, rtl: Boolean = true): ContentTransform {
        if (depthFrom == depthTo) {
            return (fadeIn(tween(TAB_FADE_MS, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(TAB_FADE_MS, easing = FastOutSlowInEasing)))
                .apply { targetContentZIndex = depthTo.toFloat() }
        }
        val forward = depthTo > depthFrom
        // «جلو» در RTL سمت چپ است (x منفی).
        val ahead = if (rtl) -1 else 1
        val transform = if (forward) {
            slideInHorizontally(screenOffset) { w -> ahead * w } togetherWith
                (slideOutHorizontally(screenOffset) { w -> (-ahead * w * PREVIOUS_SHIFT).toInt() } + fadeOut(soft(), targetAlpha = PREVIOUS_ALPHA))
        } else {
            (slideInHorizontally(screenOffset) { w -> (-ahead * w * PREVIOUS_SHIFT).toInt() } + fadeIn(soft(), initialAlpha = PREVIOUS_ALPHA)) togetherWith
                slideOutHorizontally(screenOffset) { w -> ahead * w }
        }
        // صفحهٔ عمیق‌تر همیشه رو است: هنگام باز شدن روی صفحهٔ قبلی می‌آید و هنگام بستن از رویش کنار می‌رود.
        return transform.apply { targetContentZIndex = if (forward) depthTo.toFloat() else depthTo.toFloat() - 0.5f }
    }

    /**
     * N9/B187: جابه‌جایی گام‌های فرم شروع کار ([from]/[to] شمارهٔ گام). هر دو گام تمام پهنا حرکت می‌کنند پس هیچ‌گاه روی هم نمی‌افتند؛
     * همراه `SizeTransform(clip = true)` و `clipToBounds` ظرف به کار می‌رود.
     */
    fun stepTransform(from: Int, to: Int, rtl: Boolean = true): ContentTransform {
        val ahead = if (rtl) -1 else 1
        val dir = if (to >= from) ahead else -ahead
        return (slideInHorizontally(screenOffset) { w -> dir * w } + fadeIn(tween(STEP_FADE_IN_MS, easing = FastOutSlowInEasing))) togetherWith
            (slideOutHorizontally(screenOffset) { w -> -dir * w } + fadeOut(tween(STEP_FADE_OUT_MS, easing = FastOutSlowInEasing)))
    }

    /**
     * D7: حرکت‌های تزئینی بی‌پایان (درخشش اسکلت) فقط وقتی «مقیاس مدت انیمیشن» سیستم صفر نیست؛ با انیمیشن خاموش اسکلت ایستا است.
     */
    fun animationsEnabled(context: android.content.Context): Boolean =
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    /**
     * عدد درون متن مبلغ (رقم فارسی یا لاتین، جداکنندهٔ «,» یا «٬») را برای شمارش جدا می‌کند؛ بی عدد یا بیش از ۱۵ رقم ⇒ null.
     * فقط نمایش است: متن مقصد همیشه همان متن ViewModel است و هیچ عددی حساب نمی‌شود.
     */
    internal fun parseAmount(text: String): AmountParts? {
        val match = AMOUNT.find(text) ?: return null
        val digits = match.value.filter { it != ',' && it != '٬' }
        if (digits.isEmpty() || digits.length > 15) return null
        val value = digits.map { c -> if (c in '۰'..'۹') c - '۰' else c - '0' }.fold(0L) { acc, d -> acc * 10 + d }
        val separator = match.value.firstOrNull { it == ',' || it == '٬' }
        return AmountParts(text.substring(0, match.range.first), text.substring(match.range.last + 1), value, separator, match.value.any { it in '۰'..'۹' })
    }

    internal fun formatAmount(parts: AmountParts, value: Long): String {
        val raw = value.toString()
        val grouped = if (parts.separator == null) raw else raw.reversed().chunked(3).joinToString(parts.separator.toString()).reversed()
        val digits = if (parts.persian) grouped.map { c -> if (c in '0'..'9') '۰' + (c - '0') else c }.joinToString("") else grouped
        return parts.prefix + digits + parts.suffix
    }

    private val AMOUNT = Regex("[0-9۰-۹][0-9۰-۹,٬]*")
}

/** بخش‌های متن مبلغ برای شمارش ([Motion.parseAmount]). */
internal data class AmountParts(val prefix: String, val suffix: String, val value: Long, val separator: Char?, val persian: Boolean)

/**
 * متن مبلغی که با هر تغییر، کوتاه ([Motion.COUNT_UP_MS]) از عدد قبلی تا عدد تازه می‌شمارد. نخستین نمایش و هر تغییر غیرعددی
 * (مثلاً پنهان کردن مبلغ‌ها با «•••») بی‌درنگ است. پیشوند/پسوند (علامت، «ریال») همیشه از متن تازه است.
 */
@Composable
fun rememberCountUpText(text: String): String {
    var shown by remember { mutableStateOf(text) }
    var previous by remember { mutableStateOf(text) }
    LaunchedEffect(text) {
        val from = Motion.parseAmount(previous)
        val to = Motion.parseAmount(text)
        previous = text
        if (from == null || to == null || from.value == to.value || from.prefix != to.prefix) {
            shown = text
            return@LaunchedEffect
        }
        val progress = Animatable(0f)
        progress.animateTo(1f, tween(Motion.COUNT_UP_MS, easing = FastOutSlowInEasing)) {
            val v = from.value + ((to.value - from.value) * value.toDouble()).toLong()
            shown = Motion.formatAmount(to, v)
        }
        shown = text
    }
    return shown
}

/** منبع لمس برای [pressScale] (همان منبعی که به `clickable(interactionSource = …)` داده می‌شود). */
@Composable
fun rememberPressSource(): MutableInteractionSource = remember { MutableInteractionSource() }

/**
 * بازخورد فشردن: هنگام لمس تا [Motion.PRESS_SCALE] کوچک می‌شود و با فنر برمی‌گردد. باید **پیش از** clip/background در زنجیره
 * بیاید تا کل دکمه/کارت کوچک شود؛ همان [source] را به `clickable` بدهید.
 */
fun Modifier.pressScale(source: InteractionSource, scale: Float = Motion.PRESS_SCALE): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scale else 1f, Motion.press(), label = "press-scale")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** همان [pressScale] برای زنجیره‌هایی که با `Modifier.then` ساخته می‌شوند. */
fun pressScaleOf(source: InteractionSource, scale: Float = Motion.PRESS_SCALE): Modifier = Modifier.pressScale(source, scale)

/** لرزش‌های سبک (بند ۵): کلید، ذخیره، حذف، انتخاب تاریخ و زبانه. روی گوشی بی لرزنده یا Robolectric بی‌اثر است. */
class AppHaptics internal constructor(private val view: View) {
    /** کلید، زبانهٔ پایین، روز تقویم. */
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** ذخیرهٔ موفق. */
    fun confirm() {
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.KEYBOARD_TAP)
    }

    /** حذف. */
    fun delete() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** UI-M8 (B211): رمز نادرست قفل — لرزش کوتاه و سبک. */
    fun reject() {
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.KEYBOARD_TAP)
    }
}

@Composable
fun rememberHaptics(): AppHaptics {
    val view = LocalView.current
    return remember(view) { AppHaptics(view) }
}

/**
 * حضور برگه در [MotionSheetHost]: true یعنی برگه در حال بسته شدن است (هنوز کشیده می‌شود تا با فنر پایین برود). برگه‌ای که بیرون
 * از میزبان است (فراخوان‌های دیگر) همیشه false می‌بیند و فقط حرکت ورودش را دارد.
 */
val LocalSheetClosing = compositionLocalOf { false }

/**
 * میزبان برگه/پنجره با حرکت خروج: آخرین [item] غیرتهی را پس از تهی شدن تا پایان فنر خروج نگه می‌دارد (برگه خودش با
 * [LocalSheetClosing] پایین می‌رود و پرده محو می‌شود). در مدت خروج هیچ لمسی به برگهٔ کهنه نمی‌رسد.
 */
@Composable
fun <T : Any> MotionSheetHost(item: T?, exitMillis: Int = 260, content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(item) }
    if (item != null) last = item
    val shown = last ?: return
    val closing = item == null
    CompositionLocalProvider(LocalSheetClosing provides closing) { content(shown) }
    if (closing) {
        // لایهٔ شفاف بالای برگهٔ در حال خروج: لمس‌ها به آن نمی‌رسند.
        Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(exitMillis.toLong())
            last = null
        }
    }
}

/**
 * ردیف فهرستی که هنگام افزوده شدن (پس از نخستین نمایش فهرست) با فنر باز و پدیدار می‌شود؛ ردیف‌های نخستین نمایش بی‌حرکت‌اند.
 * با `Modifier.animateContentSize(Motion.listSize())` روی ستون والد، حذف ردیف هم نرم جمع می‌شود.
 */
@Composable
fun MotionListRow(animateIn: Boolean, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(!animateIn).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = state,
        modifier = Modifier.fillMaxWidth(),
        enter = fadeIn(Motion.soft()) + expandVertically(Motion.soft()),
    ) { content() }
}

/** پس از نخستین قاب فهرست true می‌شود ([MotionListRow] فقط ردیف‌های افزوده‌شده پس از آن را حرکت می‌دهد). */
@Composable
fun rememberListSettled(): Boolean {
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { settled = true }
    return settled
}

/**
 * N11/B188: کشیدن برای بستن پیام کوتاه پایین صفحه (افقی هر دو سو و رو به پایین)؛ زمان‌سنج خود پیام دست نمی‌خورد. لمس کوتاه (زیر
 * آستانهٔ کشیدن) به دکمه‌های درون پیام («برگرداندن») می‌رسد. [key] شناسهٔ پیام: پیام تازه از جای اصلی شروع می‌کند.
 */
fun Modifier.swipeToDismiss(key: Any?, onDismiss: () -> Unit): Modifier = composed {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var dx by remember(key) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var dy by remember(key) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var leaving by remember(key) { mutableStateOf(false) }
    val dismissX = with(density) { Motion.TOAST_DISMISS_DP.dp.toPx() }
    val dismissY = with(density) { Motion.TOAST_DISMISS_DOWN_DP.dp.toPx() }
    val fadeX = with(density) { Motion.TOAST_FADE_DP.dp.toPx() }
    val fling = with(density) { Motion.TOAST_FLING_DP_PER_S.dp.toPx() }
    val tracker = remember(key) { androidx.compose.ui.input.pointer.util.VelocityTracker() }
    fun settle() {
        scope.launch { androidx.compose.animation.core.animate(dx, 0f, animationSpec = Motion.press()) { v, _ -> dx = v } }
        scope.launch { androidx.compose.animation.core.animate(dy, 0f, animationSpec = Motion.press()) { v, _ -> dy = v } }
    }
    this
        .pointerInput(key) {
            detectDragGestures(
                onDragStart = { tracker.resetTracking() },
                onDragCancel = { if (!leaving) settle() },
                onDragEnd = {
                    if (leaving) return@detectDragGestures
                    val v = tracker.calculateVelocity()
                    val horizontal = kotlin.math.abs(dx) > dismissX ||
                        (kotlin.math.abs(v.x) > fling && kotlin.math.abs(v.x) > kotlin.math.abs(v.y) && kotlin.math.sign(v.x) == kotlin.math.sign(dx))
                    val down = dy > dismissY || (v.y > fling && v.y > kotlin.math.abs(v.x))
                    if (horizontal || down) {
                        leaving = true
                        scope.launch {
                            val spec = tween<Float>(Motion.TOAST_OUT_MS, easing = FastOutSlowInEasing)
                            if (horizontal) {
                                val target = kotlin.math.sign(if (dx != 0f) dx else v.x) * (size.width + dismissX)
                                androidx.compose.animation.core.animate(dx, target, animationSpec = spec) { value, _ -> dx = value }
                            } else {
                                androidx.compose.animation.core.animate(dy, size.height * 2f, animationSpec = spec) { value, _ -> dy = value }
                            }
                            onDismiss()
                        }
                    } else {
                        settle()
                    }
                },
            ) { change, drag ->
                if (leaving) return@detectDragGestures
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                dx += drag.x
                dy = (dy + drag.y).coerceAtLeast(0f)
            }
        }
        .graphicsLayer {
            translationX = dx
            translationY = dy
            alpha = kotlin.math.max(0.2f, 1f - kotlin.math.max(kotlin.math.abs(dx) / fadeX, dy / (dismissY * 4f)))
        }
}

/** همان [swipeToDismiss] برای زنجیره‌هایی که با `Modifier.then` ساخته می‌شوند. */
fun swipeToDismissOf(key: Any?, onDismiss: () -> Unit): Modifier = Modifier.swipeToDismiss(key, onDismiss)
