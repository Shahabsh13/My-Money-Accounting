package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.ui.components.KeypadImeGuard
import com.maymoney.app.ui.components.closeKeypadOnTextFocus
import com.maymoney.app.ui.feature.home.softCard
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.shadow
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.LocalOverflowMenuLayer
import com.maymoney.app.ui.components.OverflowMenuAnchor
import com.maymoney.app.ui.components.OverflowMenuLayer
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPalette
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPanel
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi
import com.maymoney.app.ui.feature.transactions.TransactionToast
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ فقط-خواندنی «سرفصل حساب‌ها»، پورت `I9` در `067-inline.js` (با 099/182): سربرگ با دکمهٔ برگشت، کارت چسبان
 * زبانه‌ها و جست‌وجو، سنجاق‌شده‌ها، «N سرفصل/حساب»، کارت‌های سرگروه بازشونده (هزینه/درآمد) یا فهرست ساده و دکمه‌های
 * «افزودن …». ابعاد از computed style WebView در ۳۹۳dp؛ مانده ندارد (مثل WebView). فاز C (C-3): سنجاق، گزینه‌های منوی ⋮
 * و «افزودن …» در پایگاه پیش‌نمایش Native می‌نویسند (فرم `wk`، پنجرهٔ حذف و پنجره‌های 004 روی صفحه). نوار پایین مثل WebView
 * در این صفحه نیست.
 */
@Composable
fun AccountsScreen(
    state: AccountsUiState,
    onBack: () -> Unit,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onMenu: (Int) -> Unit,
    onCloseMenu: () -> Unit,
    /** فاز C (C-3): کنش‌های نوشتن (پیش‌فرض هیچ، برای آزمون‌های فقط-خواندنی قبلی). */
    actions: AccountActions = AccountActions(),
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalAccountsPalette provides AccountsPalette.forTheme(state.themeRaw),
        // راست‌به‌چپ مثل بقیهٔ صفحه‌ها (بی آن، با زبان دستگاه/آزمون انگلیسی، ردیف‌ها، زبانه‌ها و منو آینه می‌شدند؛ مرجع موبایل گذر میانی).
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(AccountsPalette.forTheme(state.themeRaw).isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // گذر میانی: سرفصل حساب‌ها با مرجع موبایل سنجیده شده است.
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
        LocalAccountActions provides actions,
    ) {
        Box(Modifier.fillMaxSize()) {
            // B234: منوی ⋮ روی لایهٔ صفحه (بالای همهٔ کارت‌ها)، زیر فرم‌ها و پنجره‌ها.
            OverflowMenuLayer(Modifier.fillMaxSize()) {
                AccountsContent(state, onBack, onTab, onSearch, onToggle, onMenu, onCloseMenu)
            }
            AccountOverlays(state, actions)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountsContent(
    state: AccountsUiState,
    onBack: () -> Unit,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onMenu: (Int) -> Unit,
    onCloseMenu: () -> Unit,
) {
    val listState = rememberLazyListState()
    // B235: با جست‌وجوی تازه اگر فهرست پایین‌تر از کارت جست‌وجو رفته، نتیجه‌ها از بالای فهرست (زیر کارت چسبان) دیده می‌شوند.
    val searching = state.query.trim().isNotEmpty()
    LaunchedEffect(state.query) {
        if (searching && listState.firstVisibleItemIndex > 1) listState.scrollToItem(1)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(AccountsColors.Page)
            .windowInsetsPadding(WindowInsets.statusBars)
            .tap(onCloseMenu),
        contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 11.25.dp, bottom = 105.dp),
        verticalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        item(key = "header") { Header(onBack) }
        stickyHeader(key = "filters") { Filters(state, onTab, onSearch) }
        // N33: نوار سنجاق‌شده‌ها هنگام جست‌وجو پنهان است.
        if (state.pinned.isNotEmpty() && state.query.isEmpty()) item(key = "pinned") { PinnedSection(state) }
        item(key = "count") {
            Row(Modifier.fillMaxWidth().padding(start = 3.75.dp, end = 3.75.dp, top = 1.875.dp)) {
                WebText(state.countText, 11f, AccountsColors.CountText, AccountsColors.PlainWeight, lineHeight = 16.5f)
            }
        }
        if (state.hierarchical) {
            items(state.parents, key = { "p" + it.item.key }) { parent ->
                val open = state.menuKey != null && (state.menuKey == parent.item.key || parent.children.any { it.key == state.menuKey })
                ParentCard(parent, state.menuKey, onToggle, onMenu, onCloseMenu, Modifier.zIndex(if (open) 1f else 0f))
            }
            item(key = "add") { AddButton("افزودن دسته/گروه اصلی جدید به «${state.groupLabel}» +") }
        } else {
            items(state.flat, key = { "f" + it.key }) { row ->
                FlatCard(row, state.menuKey == row.key, onMenu, onCloseMenu, Modifier.zIndex(if (state.menuKey == row.key) 1f else 0f))
            }
            item(key = "add") { AddButton("افزودن حساب جدید به «${state.groupLabel}» +") }
        }
    }
}

/**
 * `opacity-40` حساب غیرفعال: شفافیت گروهی (کارت و محتوا با هم، مثل CSS) ولی بدون بریدن به اندازهٔ کارت. `Modifier.alpha` لایهٔ
 * جدا به اندازهٔ کارت می‌سازد و منوی ⋮ بازِ همان ردیف (که بیرون کارت، روی ردیف‌های بعدی رسم می‌شود) بریده و ناپدید می‌شد (گذر
 * میانی، «میوه و سبزیجات»)؛ در WebView منو با همان شفافیت ۴۰٪ روی ردیف‌های بعدی دیده می‌شود.
 */
private fun Modifier.dimmed(dimmed: Boolean): Modifier = if (!dimmed) this else this.drawWithContent {
    val paint = Paint().apply { alpha = 0.4f }
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(-size.width, -size.height * 4f, size.width * 2f, size.height * 8f), paint)
    drawContent()
    canvas.restore()
}

/** لمس بدون موج (مثل دکمه‌های WebView که فقط رنگ hover دارند). */
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 2.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx() - w / 2),
        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * w, 3 * w))),
    )
}

private fun iconOf(name: String): Lucide = when (name) {
    "TrendingUp" -> Lucide.TrendingUp
    "Banknote" -> Lucide.Banknote
    "Landmark" -> Lucide.Landmark
    "Users" -> Lucide.Users
    "Gem" -> Lucide.Gem
    "HandCoins" -> Lucide.HandCoins
    "BadgeDollarSign" -> Lucide.BadgeDollarSign
    else -> Lucide.TrendingDown
}

@Composable
private fun Emoji(text: String, size: Float, color: Color) {
    if (text.isNotEmpty()) {
        Text(text, style = TextStyle(fontSize = size.sp, color = color, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)), maxLines = 1)
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountsColors.BackButton).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.ArrowRight, 21.dp, AccountsColors.Muted) }
        WebText("سرفصل حساب‌ها", 18.75f, AccountsColors.Title, FontWeight.Black, lineHeight = 26.25f, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Filters(state: AccountsUiState, onTab: (String) -> Unit, onSearch: (String) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(AccountsColors.FilterBg, shape)
            .border(1.dp, AccountsColors.FilterBorder, shape)
            .tap {}
            .padding(start = 13.dp, end = 13.dp, top = 4.75.dp, bottom = 8.5.dp),
        verticalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 1.875.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) { state.tabs.forEach { tab -> GroupTab(tab) { onTab(tab.id) } } }
        SearchField(state.query, onSearch)
    }
}

@Composable
private fun GroupTab(tab: PickerTabUi, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val iconColor = if (tab.active) AccountsColors.TabActiveText else AccountsColors.TabIcon
    val labelColor = if (tab.active) AccountsColors.TabActiveText else AccountsColors.TabLabel
    Row(
        Modifier
            .height(28.3.dp)
            .clip(shape)
            .background(if (tab.active) AccountsColors.TabActiveBg else AccountsColors.TabBg)
            .then(if (tab.active) Modifier else Modifier.border(1.dp, AccountsColors.TabBorder, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        LucideIcon(iconOf(tab.iconName), 15.dp, iconColor)
        WebText(tab.label, 11.25f, labelColor, if (tab.active) AccountsColors.TabActiveWeight else AccountsColors.LabelWeight, lineHeight = 15f)
    }
}

@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit) {
    val textStyle = TextStyle(
        fontFamily = Vazirmatn,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AccountsColors.SearchText,
        textDirection = TextDirection.Rtl,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    BasicTextField(
        value = query,
        onValueChange = onSearch,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(AccountsColors.SearchText),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            val shape = RoundedCornerShape(11.25.dp)
            Box(
                Modifier.fillMaxWidth().height(29.3.dp).clip(shape).background(AccountsColors.SearchBg).border(1.dp, AccountsColors.SearchBorder, shape),
                contentAlignment = Alignment.CenterStart,
            ) {
                LucideIcon(Lucide.Search, 16.dp, AccountsColors.Muted, modifier = Modifier.align(Alignment.CenterStart).padding(start = 11.25.dp))
                Box(Modifier.fillMaxWidth().padding(start = 33.75.dp, end = 11.25.dp)) {
                    if (query.isEmpty()) Text("جستجو", style = textStyle.copy(color = AccountsColors.Placeholder), maxLines = 1)
                    inner()
                }
            }
        },
    )
}

/** N33: برچسب آزمون تراشهٔ سنجاق‌شده (+ کلید حساب). */
const val PINNED_CHIP_TAG = "accounts-pinned-chip-"

/** N33: برچسب آزمون نوار افقی سنجاق‌شده‌ها. */
const val PINNED_STRIP_TAG = "accounts-pinned-strip"

/**
 * N33 (۲۰۲۷-۰۱-۰۲، طراحی مالک): «سنجاق‌شده‌ها (دسترسی سریع)» یک ردیف افقی اسکرولی از تراشه‌های باریک (۳۶dp، آیکون ۱۸dp + نام تا ۱۲
 * نویسه با «…»، ۳–۴ تراشه در عرض صفحه) با محوشدن نرم لبه‌ای که ادامه دارد؛ «×» درون تراشه نیست — لمس طولانی ⇒ پنجرهٔ کوچک
 * «برداشتن سنجاق» روی لایهٔ منوی صفحه. شمارندهٔ «N / ۱۵» می‌ماند.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedSection(state: AccountsUiState) {
    val shape = RoundedCornerShape(15.dp)
    val actions = LocalAccountActions.current
    var menuKey by remember(state.pinMenuKey) { mutableStateOf(state.pinMenuKey) }
    Column(
        Modifier.fillMaxWidth().background(AccountsColors.PinnedBox, shape).border(1.dp, AccountsColors.PinnedBorder, shape)
            .padding(vertical = 8.5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.25.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                LucideIcon(Lucide.Pin, 11.dp, AccountsColors.PinnedIcon)
                WebText("سنجاق‌شده‌ها (دسترسی سریع)", 10.5f, AccountsColors.PinnedLabel, FontWeight.Bold, lineHeight = 15.75f)
            }
            WebText(state.pinnedCountText, 9.5f, AccountsColors.Muted, lineHeight = 14.25f)
        }
        val scroll = rememberScrollState()
        val fade = with(LocalDensity.current) { 18.dp.toPx() }
        Row(
            Modifier
                .fillMaxWidth()
                .testTag(PINNED_STRIP_TAG)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    // RTL: آغاز اسکرول سمت راست است؛ لبه‌ای که تراشهٔ پنهان دارد نرم محو می‌شود.
                    val rightHidden = scroll.value > 0
                    val leftHidden = scroll.value < scroll.maxValue
                    if (leftHidden) {
                        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade), size = Size(fade, size.height), blendMode = BlendMode.DstIn)
                    }
                    if (rightHidden) {
                        drawRect(
                            Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                            topLeft = Offset(size.width - fade, 0f), size = Size(fade, size.height), blendMode = BlendMode.DstIn,
                        )
                    }
                }
                .horizontalScroll(scroll)
                .padding(horizontal = 8.5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.pinned.forEach { item ->
                val chipShape = RoundedCornerShape(12.dp)
                val open = menuKey == item.key
                OverflowMenuAnchor(
                    open = open,
                    onDismiss = { menuKey = null },
                    menu = { UnpinMenu { menuKey = null; actions.onPin(item.key) } },
                ) {
                    Row(
                        Modifier
                            .height(36.dp)
                            .clip(chipShape)
                            .background(if (open) AccountsColors.PinActiveBg else AccountsColors.ChipBg)
                            .border(1.dp, if (open) AccountsColors.PinActiveIcon else AccountsColors.ChipBorder, chipShape)
                            .combinedClickable(onClick = {}, onLongClick = { menuKey = item.key })
                            .semantics { contentDescription = item.name }
                            .testTag(PINNED_CHIP_TAG + item.key)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (item.bankBackground != null) {
                            BankLogo(item, 18.dp)
                        } else {
                            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { Emoji(item.picture, 13.5f, AccountsColors.Name) }
                        }
                        WebText(item.chipName, 11.25f, AccountsColors.ChipText, FontWeight.Bold, lineHeight = 15f)
                    }
                }
            }
        }
    }
}

/** N33: پنجرهٔ کوچک لمس طولانی تراشه — همان سبک منوی ⋮ صفحه، یک گزینه. */
@Composable
private fun UnpinMenu(onUnpin: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier
            .width(135.dp)
            .shadow(25.dp, shape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
            .background(AccountsColors.MenuBg, shape)
            .border(1.dp, AccountsColors.MenuBorder, shape)
            .padding(4.75.dp),
    ) {
        MenuItem(Lucide.PinOff, "برداشتن سنجاق", AccountsColors.PinActiveIcon, AccountsColors.MenuText, Color.Transparent, onUnpin)
    }
}

/** B235: ردیف/کارت منطبق با جست‌وجو — حاشیه و زمینهٔ سبز کم‌رنگ (همان رنگ‌های سنجاق فعال هر تم). */
@Composable
private fun Modifier.matchHighlight(matched: Boolean, radius: Dp): Modifier =
    if (!matched) this else this.border(1.5.dp, AccountsColors.PinActiveIcon, RoundedCornerShape(radius))

@Composable
private fun PictureBox(item: AccountRowUi) {
    if (item.bankBackground != null) {
        BankLogo(item, 36.dp)
    } else {
        Box(Modifier.size(37.5.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountsColors.PictureBox), contentAlignment = Alignment.Center) {
            Emoji(item.picture, 18.75f, AccountsColors.Name)
        }
    }
}

/**
 * در کارت‌های سطح اول (سرگروه و حساب تخت) بلوک نام با خط جزئیات در WebView هم‌قد تصویر (۳۷٫۵) است و متن از بالای آن شروع
 * می‌شود؛ بی خط جزئیات، نام وسط کارت است (مرجع موبایل گذر میانی: «اغذیه»، «خودرو» در برابر «ویلا و باغ»).
 */
private fun Modifier.cardNameBlock(item: AccountRowUi): Modifier =
    if (item.detail != null) this.heightIn(min = 37.5.dp) else this

@Composable
private fun NameLines(item: AccountRowUi, nameColor: Color, modifier: Modifier) {
    Column(modifier) {
        WebText(item.name, 11.25f, nameColor, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
        // `text-[10px] font-mono mt-0.5`: فاصلهٔ ۱٫۸۷۵ و رقم جدول‌وار (مرجع موبایل گذر میانی؛ ۴dp بود).
        item.detail?.let { WebText(it, 10f, AccountsColors.Muted, lineHeight = 15f, ltr = false, modifier = Modifier.padding(top = 1.875.dp), mono = true) }
        item.description?.let {
            WebText(it, 10f, AccountsColors.Description, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis)
        }
    }
}

/** دکمهٔ سنجاق (`C(K)`، فاز C): سنجاق‌شده `PinOff` سبز روی زمینهٔ سبز کم‌رنگ، وگرنه `Pin` خاکستری. */
@Composable
private fun PinButton(item: AccountRowUi, icon: Dp) {
    val actions = LocalAccountActions.current
    Box(
        Modifier
            .clip(RoundedCornerShape(7.5.dp))
            .then(if (item.pinned) Modifier.background(AccountsColors.PinActiveBg) else Modifier)
            .clickable { actions.onPin(item.key) }
            .padding(5.625.dp),
    ) { LucideIcon(if (item.pinned) Lucide.PinOff else Lucide.Pin, icon, if (item.pinned) AccountsColors.PinActiveIcon else AccountsColors.Muted) }
}

@Composable
private fun SystemChip() {
    Box(Modifier.background(AccountsColors.SystemBg, RoundedCornerShape(3.75.dp)).padding(horizontal = 5.625.dp, vertical = 1.875.dp)) {
        WebText("سیستمی", 9f, AccountsColors.SystemText, AccountsColors.PlainWeight, lineHeight = 13.5f)
    }
}

/**
 * دکمهٔ ⋮ و منوی بازشوندهٔ آن (۱۳۵dp). **B234 (۲۰۲۷-۰۱-۰۱):** منو در [OverflowMenuLayer] صفحه (بیرون از کارت و ردیف `LazyColumn`، روی
 * همهٔ کارت‌ها) زیر دکمه و نزدیک پایین صفحه رو به بالا باز می‌شود؛ پیش‌تر درون کارت (`clip` سایه) بود و کارت بعدی رویش می‌افتاد. لمس
 * بیرون منو ⇒ [onCloseMenu]. بی لایه (آزمون‌های قدیمی جدا) همان رسم درون‌کارت با [below].
 */
/** B234: برچسب آزمون دکمهٔ ⋮ هر ردیف (+ کلید ردیف). */
const val ACCOUNT_MENU_BUTTON_TAG = "account-menu-button-"

@Composable
private fun MenuAnchor(item: AccountRowUi, icon: Dp, open: Boolean, below: Dp?, onMenu: (Int) -> Unit, onCloseMenu: () -> Unit, content: @Composable () -> Unit) {
    Box {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            content()
            OverflowMenuAnchor(
                open = open,
                onDismiss = onCloseMenu,
                menu = { AccountMenu(item, onCloseMenu) },
                modifier = Modifier.testTag(ACCOUNT_MENU_BUTTON_TAG + item.key),
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(7.5.dp))
                        .then(if (open) Modifier.background(AccountsColors.MenuButtonOpen) else Modifier)
                        .clickable { onMenu(item.key) }
                        .padding(5.625.dp),
                ) { LucideIcon(Lucide.EllipsisVertical, icon, AccountsColors.Muted) }
            }
        }
        if (open && LocalOverflowMenuLayer.current == null) {
            val gap = with(LocalDensity.current) { (below ?: 33.75.dp).roundToPx() }
            Box(
                Modifier
                    .align(if (below != null) Alignment.TopEnd else Alignment.BottomEnd)
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints())
                        layout(0, 0) { placeable.place(0, if (below != null) gap else -gap - placeable.height) }
                    },
            ) { AccountMenu(item, onCloseMenu) }
        }
    }
}

@Composable
private fun AccountMenu(item: AccountRowUi, onCloseMenu: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier
            .width(135.dp)
            // B234: منوی شناور روی کارت‌ها — همان سایهٔ منوی «…» ویجت‌های خانه.
            .shadow(25.dp, shape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
            .background(AccountsColors.MenuBg, shape)
            .border(1.dp, AccountsColors.MenuBorder, shape)
            .padding(4.75.dp),
        verticalArrangement = Arrangement.spacedBy(1.875.dp),
    ) {
        // فاز C (C-3): ویرایش (`B`)، فعال/غیرفعال‌سازی (`W`) و حذف (`S(K)`)؛ فقط پایگاه پیش‌نمایش Native.
        val actions = LocalAccountActions.current
        MenuItem(Lucide.Pencil, "ویرایش", AccountsColors.MenuIcon, AccountsColors.MenuText, Color.Transparent) { onCloseMenu(); actions.onEdit(item.key) }
        MenuItem(Lucide.Power, if (item.dimmed) "فعال‌سازی" else "غیرفعال‌سازی", AccountsColors.MenuIcon, AccountsColors.MenuText, Color.Transparent) {
            onCloseMenu()
            actions.onToggleActive(item.key)
        }
        MenuItem(Lucide.Trash2, "حذف", AccountsColors.MenuDeleteIcon, AccountsColors.MenuDeleteText, AccountsColors.MenuDeleteBg) { onCloseMenu(); actions.onDelete(item.key) }
    }
}

@Composable
private fun MenuItem(icon: Lucide, label: String, iconColor: Color, textColor: Color, background: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(11.25.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        LucideIcon(icon, 14.dp, iconColor)
        WebText(label, 11.25f, textColor, AccountsColors.PlainWeight, lineHeight = 15f)
    }
}

@Composable
private fun FlatCard(item: AccountRowUi, menuOpen: Boolean, onMenu: (Int) -> Unit, onCloseMenu: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier
            .fillMaxWidth()
            .dimmed(item.dimmed)
            .softCard(AccountsColors.isLight, shape, if (item.matched) AccountsColors.PinActiveBg.compositeOver(AccountsColors.Card) else AccountsColors.Card)
            .matchHighlight(item.matched, 15.dp)
            .padding(12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        PictureBox(item)
        NameLines(item, AccountsColors.Name, Modifier.weight(1f).cardNameBlock(item))
        if (item.system) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                PinButton(item, 15.dp)
                SystemChip()
            }
        } else {
            MenuAnchor(item, 16.dp, menuOpen, 37.5.dp, onMenu, onCloseMenu) { PinButton(item, 15.dp) }
        }
    }
}

@Composable
private fun ParentCard(
    parent: AccountsParentUi,
    menuKey: Int?,
    onToggle: (Int) -> Unit,
    onMenu: (Int) -> Unit,
    onCloseMenu: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(15.dp)
    val item = parent.item
    Column(
        modifier
            .fillMaxWidth()
            .dimmed(item.dimmed)
            .softCard(AccountsColors.isLight, shape, AccountsColors.Card)
            .matchHighlight(item.matched, 15.dp)
            .padding(1.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().tap { onToggle(item.key) }.padding(11.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            Box(Modifier.padding(3.75.dp)) {
                LucideIcon(
                    Lucide.ChevronDown, 18.dp, if (parent.expanded) AccountsColors.Accent else AccountsColors.Muted,
                    modifier = Modifier.rotate(if (parent.expanded) 180f else 0f),
                )
            }
            PictureBox(item)
            NameLines(item, AccountsColors.Name, Modifier.weight(1f).cardNameBlock(item))
            if (item.system) {
                SystemChip()
            } else {
                MenuAnchor(item, 16.dp, menuKey == item.key, 37.5.dp, onMenu, onCloseMenu) {}
            }
        }
        if (parent.expanded) {
            Column(Modifier.fillMaxWidth().background(AccountsColors.ChildArea, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(AccountsColors.ChildBorder))
                Column(Modifier.fillMaxWidth().padding(7.5.dp), verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
                    parent.children.forEachIndexed { index, child ->
                        val last = index == parent.children.lastIndex
                        ChildRow(child, menuKey == child.key, last, onMenu, onCloseMenu, Modifier.zIndex(if (menuKey == child.key) 1f else 0f))
                    }
                    // `mt-0.5` دکمه: فاصله از ردیف آخر ۳٫۷۵ + ۱٫۸۷۵ (Spacer جدا در spacedBy دو بار ۳٫۷۵ می‌گرفت و ۳٫۷۵dp پایین‌تر بود).
                    AddChildButton(item.name, item.key, Modifier.padding(top = 1.875.dp))
                }
            }
        }
    }
}

@Composable
private fun ChildRow(item: AccountRowUi, menuOpen: Boolean, last: Boolean, onMenu: (Int) -> Unit, onCloseMenu: () -> Unit, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .dimmed(item.dimmed)
            .background(if (item.matched) AccountsColors.PinActiveBg.compositeOver(AccountsColors.ChildRow) else AccountsColors.ChildRow, RoundedCornerShape(11.25.dp))
            .matchHighlight(item.matched, 11.25.dp)
            .padding(horizontal = 11.25.dp, vertical = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        if (item.bankBackground != null) {
            BankLogo(item, 30.dp)
        } else {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.5.dp)).background(AccountsColors.ChildRow), contentAlignment = Alignment.Center) {
                Emoji(item.picture, 15f, AccountsColors.Name)
            }
        }
        NameLines(item, AccountsColors.ChildName, Modifier.weight(1f))
        if (item.system) {
            PinButton(item, 14.dp)
        } else {
            // منوی آخرین زیرمجموعه بالای دکمه باز می‌شود (`bottom-9`)، بقیه پایین (`top-9`).
            MenuAnchor(item, 15.dp, menuOpen, if (last) null else 33.75.dp, onMenu, onCloseMenu) { PinButton(item, 14.dp) }
        }
    }
}

@Composable
private fun AddChildButton(parentName: String, parentKey: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(11.25.dp)
    val actions = LocalAccountActions.current
    Row(
        modifier
            .fillMaxWidth()
            .height(38.8.dp)
            .background(AccountsColors.AddChildBg, shape)
            .dashedBorder(AccountsColors.AddChildBorder, 11.25.dp)
            .clickable { actions.onAdd(parentKey) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        // فاز C (C-3): «افزودن تفضیلی» (`X(K.id)`).
        LucideIcon(Lucide.Plus, 16.dp, AccountsColors.Accent)
        WebText("افزودن تفضیلی به «$parentName» +", 11.25f, AccountsColors.AddChildLabel, AccountsColors.LabelWeight, lineHeight = 15f)
    }
}

@Composable
private fun AddButton(label: String) {
    val actions = LocalAccountActions.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.3.dp)
            .background(AccountsColors.AddButtonBg, RoundedCornerShape(15.dp))
            .dashedBorder(AccountsColors.AddButtonBorder, 15.dp)
            .clickable { actions.onAdd(null) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        // فاز C (C-3): «افزودن …» سطح اول (`X(null)`).
        LucideIcon(Lucide.Plus, 18.dp, AccountsColors.Accent)
        WebText(label, 11.25f, AccountsColors.AddButtonLabel, AccountsColors.LabelWeight, lineHeight = 15f)
    }
}

/** لوگوی `Pa` (مثل انتخابگر ۵ه-۱): تصویر رسمی روی رنگ بانک یا آیکون پیش‌فرض. */
@Composable
private fun BankLogo(item: AccountRowUi, size: Dp) {
    val shape = RoundedCornerShape(15.dp)
    val bitmap = remember(item.bankLogo) {
        item.bankLogo?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    }
    Box(
        Modifier.size(size).clip(shape).background(Color(item.bankBackground ?: 0xFFF1F5F9)).border(1.dp, AccountsColors.BankLogoBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = item.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(1.875.dp))
        } else {
            val path = remember { PathParser().parsePathString(DEFAULT_BANK_ICON).toPath() }
            Canvas(Modifier.fillMaxSize().padding(3.75.dp)) {
                val factor = this.size.minDimension / 48f
                scale(factor, factor, pivot = Offset.Zero) { drawPath(path, Color(0xFF0288D1)) }
            }
        }
    }
}

private const val DEFAULT_BANK_ICON =
    "M14 20L24 13L34 20V22H14V20ZM16 24H18V31H16V24ZM21 24H23V31H21V24ZM26 24H28V31H26V24ZM31 24H33V31H31V24ZM13 32H35V34H13V32Z"

/**
 * فاز C (C-3): فرم `wk` («تعریف حساب/تفضیلی جدید»)، «انتخاب بانک» و صفحه‌کلید مانده روی انتخابگر حساب فرم سند (`Mr` → `wk`)؛
 * همان لایه‌های صفحه با همان RTL/چگالی/معیار متن. بی فرم باز چیزی نمی‌کشد.
 */
@Composable
fun AccountFormOverlay(state: AccountsUiState, actions: AccountActions) {
    if (state.form == null) return
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalAccountsPalette provides AccountsPalette.forTheme(state.themeRaw),
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(AccountsPalette.forTheme(state.themeRaw).isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
        LocalAccountActions provides actions,
    ) {
        AccountOverlays(state.copy(dialog = null, toast = null), actions)
    }
}

/** لایه‌های فاز C (C-3) روی صفحه: فرم حساب، «انتخاب بانک»، صفحه‌کلید مانده، پنجره‌ها و پیام کوتاه حذف با «برگرداندن». */
@Composable
private fun AccountOverlays(state: AccountsUiState, actions: AccountActions) {
    val p = AccountFormPalette.forTheme(state.themeRaw)
    // B198: فقط یک صفحه‌کلید (مبلغ برنامه یا سیستم)، مثل 214.
    KeypadImeGuard(state.keypad != null)
    Box(Modifier.fillMaxSize().closeKeypadOnTextFocus(state.keypad != null, actions.onKeypadClose)) {
        state.form?.let { AccountFormLayer(it, p, actions) }
        state.bankPicker?.let { AccountBankPickerLayer(it, p, actions) }
        state.keypad?.let { keypad ->
            AmountKeypadPanel(
                state = keypad,
                palette = AmountKeypadPalette.forTheme(state.themeRaw),
                onDigits = actions.onKeypadDigits,
                onBackspace = actions.onKeypadBackspace,
                onClear = actions.onKeypadClear,
                onConfirm = actions.onKeypadConfirm,
                onClose = actions.onKeypadClose,
            )
        }
        when (val dialog = state.dialog) {
            is AccountDialogUi.Delete -> AccountDeleteDialog(dialog.name, p, actions)
            is AccountDialogUi.Confirm -> AccountHnDialog(dialog.message, true, p, actions)
            is AccountDialogUi.Alert -> AccountHnDialog(dialog.message, false, p, actions)
            null -> Unit
        }
        state.toast?.let { t ->
            TransactionToast(
                t,
                onUndo = { actions.onUndo() },
                onDone = actions.onToastDone,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp),
            )
        }
    }
}
