package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.ui.feature.home.softCard
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * انتخابگر درختی حساب، پورت تمام‌صفحهٔ `Mr` در `067-inline.js` (با اسکریپت‌های 080 و 099): سربرگ با عنوان ردیف فرم،
 * زبانه‌های گروه، جست‌وجو، «N سرفصل/حساب»، سنجاق‌شده‌ها و سرگروه‌های بازشونده (هزینه/درآمد) یا فهرست ساده. ابعاد از
 * computed style WebView در ۳۹۳dp. دکمه‌های سنجاق و «افزودن …» با [onPin]/[onAdd] کار می‌کنند (فاز C، C-3)؛ بی آن‌ها
 * مثل پیش فقط ظاهرند (ممیزی ۵ه-۱). کد حساب (قاعدهٔ 099) هیچ‌جا نشان داده نمی‌شود.
 */
@Composable
fun AccountPickerSheet(
    state: AccountPickerUiState,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    palette: AccountPickerPalette = AccountPickerPalette.Dark,
    /** فاز C (C-6): زیرعنوان سربرگ (`subtitle` در `Mr`)؛ null مثل فرم ثبت سند (بی زیرعنوان). */
    subtitle: String? = null,
    /** فاز C (C-6): ردیف گزینهٔ ویژه (`specialOption` در `Mr`) زیر سربرگ با ارتفاع CSS [specialHeight] (dp). */
    special: (@Composable () -> Unit)? = null,
    specialHeight: Float = 0f,
    /** فاز C (C-6): دکمه‌های «افزودن سرفصل/زیرمجموعه/حساب جدید …» (`g` در `Mr`: فقط با `onSaveAccount`)؛ انتخابگر بودجه بی آن‌هاست. */
    showAddButtons: Boolean = true,
    /** فاز C (C-3): دکمهٔ سنجاق ردیف‌ها و تراشه‌ها (`onTogglePin` = `_e`)؛ null ⇒ فقط ظاهر. */
    onPin: ((Int) -> Unit)? = null,
    /** فاز C (C-3): «افزودن …» و «ایجاد اولین حساب تفصیلی» (`H(parent)` در `Mr`): کلید سرگروه یا null؛ null ⇒ فقط ظاهر. */
    onAdd: ((Int?) -> Unit)? = null,
    /** B158: ردیف بالای فهرست (پس از سنجاق‌شده‌ها)، مثل «کل <گروه>» `allowGroupSelection` در `Mr`؛ null ⇒ هیچ. */
    listHeader: (@Composable () -> Unit)? = null,
) {
    val density = LocalDensity.current
    // A-2: برگه خودش RTL و fontScale ۱ را می‌دهد (مثل `JalaliDatePickerSheet`)؛ پیش‌تر فقط فرم میزبان RTL بود و آزمون تصویری
    // برگه را چپ‌به‌راست می‌کشید. Motion + `webLineBox` (`LocalWebTextMetrics`) پس از مقایسه با مرجع موبایل روشن است.
    CompositionLocalProvider(
        LocalAccountPickerPalette provides palette,
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(palette.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) { PickerContent(state, onTab, onSearch, onToggle, onChoose, onDismiss, subtitle, special, specialHeight, showAddButtons, PickerWrite(onPin, onAdd), listHeader) }
}

@Composable
private fun PickerContent(
    state: AccountPickerUiState,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    special: (@Composable () -> Unit)? = null,
    specialHeight: Float = 0f,
    showAddButtons: Boolean = true,
    write: PickerWrite = PickerWrite(null, null),
    listHeader: (@Composable () -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AccountPickerColors.Panel)
            .clickable(onClick = {})
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // A-2: بالای فهرست با ارتفاع جمع CSS (سربرگ ۵۹٫۵ + فیلترها + نوار شمارنده ۲۸٫۸)؛ نوار شمارنده باقی را می‌گیرد تا گرد
        // کردن px هر padding (۷٫۵ ⇒ ۲۲٫۵px …) فهرست را ~۱dp پایین نبرد (درس ۳ A-1).
        val headerHeight = if (subtitle != null) 61f else 59.5f
        val topHeight = headerHeight + specialHeight + 7.5f + (if (state.tabs.size > 1) 28.3f + 1.875f + 7.5f else 0f) + 33f + 7.5f + 1f + 28.8f
        Column(Modifier.fillMaxWidth().height(topHeight.dp)) {
            if (subtitle != null) PickerHeaderWithSubtitle(state.title, subtitle, onDismiss) else PickerHeader(state.title, onDismiss)
            if (special != null) Box(Modifier.fillMaxWidth().height(specialHeight.dp)) { special() }
            PickerFilters(state, onTab, onSearch)
            Box(Modifier.fillMaxWidth().weight(1f).background(AccountPickerColors.CountBg)) {
                WebText(state.countText, 11f, AccountPickerColors.CountText, AccountPickerColors.PlainWeight, lineHeight = 16.5f, mono = true, modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 15.dp))
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(AccountPickerColors.Divider))
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 15.dp, vertical = 11.25.dp),
        ) {
            if (state.pinned.isNotEmpty()) {
                PinnedSection(state, onChoose, write)
                Spacer(Modifier.height(9.375.dp))
            }
            listHeader?.invoke()
            if (state.hierarchical) HierarchicalList(state, onToggle, onChoose, showAddButtons, write) else FlatList(state, onChoose, showAddButtons, write)
        }
    }
}

private fun style(size: Float, color: Color, weight: FontWeight = FontWeight.Normal, lineHeight: Float = size * 1.5f, align: TextAlign = TextAlign.Start) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textAlign = align,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
)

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

/** حاشیهٔ خط‌چین دوپیکسلی (`border-2 border-dashed`). */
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

@Composable
private fun PickerHeader(title: String, onDismiss: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(AccountPickerColors.Panel)) {
        Row(
            Modifier.fillMaxWidth().height(58.5.dp).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountPickerColors.HeaderButton).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ArrowRight, 21.dp, AccountPickerColors.Muted) }
            WebText(title, 15f, AccountPickerColors.Title, FontWeight.Black, lineHeight = 22.5f, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountPickerColors.HeaderButton).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 19.dp, AccountPickerColors.Muted) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AccountPickerColors.Divider))
    }
}

/**
 * فاز C (C-6): سربرگ `Mr` با زیرعنوان (`text-xs text-stone-400 truncate`): ارتفاع ۶۰ + خط ۱ (مرجع `budget-form-picker`)، عنوان
 * ۱۵/۲۲٫۵ و زیرعنوان ۱۱٫۲۵/۱۵ زیر هم.
 */
@Composable
private fun PickerHeaderWithSubtitle(title: String, subtitle: String, onDismiss: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(AccountPickerColors.Panel)) {
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountPickerColors.HeaderButton).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ArrowRight, 21.dp, AccountPickerColors.Muted) }
            Column(Modifier.weight(1f)) {
                WebText(title, 15f, AccountPickerColors.Title, FontWeight.Black, lineHeight = 22.5f, overflow = TextOverflow.Ellipsis)
                WebText(subtitle, 11.25f, AccountPickerColors.Muted, AccountPickerColors.PlainWeight, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountPickerColors.HeaderButton).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 19.dp, AccountPickerColors.Muted) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AccountPickerColors.Divider))
    }
}

@Composable
private fun PickerFilters(state: AccountPickerUiState, onTab: (String) -> Unit, onSearch: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().background(AccountPickerColors.Panel)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 7.5.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            if (state.tabs.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 1.875.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                ) { state.tabs.forEach { tab -> GroupTab(tab) { onTab(tab.id) } } }
            }
            SearchField(state.query, onSearch)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AccountPickerColors.Divider))
    }
}

@Composable
private fun GroupTab(tab: PickerTabUi, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val iconColor = if (tab.active) AccountPickerColors.TabActiveText else AccountPickerColors.TabIcon
    val labelColor = if (tab.active) AccountPickerColors.TabActiveText else AccountPickerColors.TabLabel
    Row(
        Modifier
            .height(28.3.dp)
            .clip(shape)
            .background(if (tab.active) AccountPickerColors.TabActiveBg else AccountPickerColors.TabBg)
            .then(if (tab.active) Modifier else Modifier.border(1.dp, AccountPickerColors.TabBorder, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = if (tab.active) 11.25.dp else 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        LucideIcon(iconOf(tab.iconName), 15.dp, iconColor)
        WebText(tab.label, 11.25f, labelColor, AccountPickerColors.LabelWeight, lineHeight = 15f)
    }
}

@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit) {
    val textStyle = style(12f, AccountPickerColors.SearchText, lineHeight = 16f)
    BasicTextField(
        value = query,
        onValueChange = onSearch,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(AccountPickerColors.SearchText),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            val shape = RoundedCornerShape(11.25.dp)
            Box(
                Modifier.fillMaxWidth().height(33.dp).clip(shape).background(AccountPickerColors.SearchBg).border(1.dp, AccountPickerColors.SearchBorder, shape),
                contentAlignment = Alignment.CenterStart,
            ) {
                LucideIcon(Lucide.Search, 16.dp, AccountPickerColors.Muted, modifier = Modifier.align(Alignment.CenterStart).padding(start = 11.25.dp))
                Box(Modifier.fillMaxWidth().padding(start = 33.75.dp, end = 30.dp)) {
                    if (query.isEmpty()) Text("جستجو", style = textStyle.copy(color = AccountPickerColors.Placeholder), maxLines = 1)
                    inner()
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.align(Alignment.CenterEnd).padding(end = 9.375.dp).size(14.dp).clickable { onSearch("") }) {
                        LucideIcon(Lucide.X, 14.dp, AccountPickerColors.Muted)
                    }
                }
            }
        },
    )
}

@Composable
private fun Emoji(text: String, size: Float, color: Color = AccountPickerColors.Title) {
    if (text.isNotEmpty()) Text(text, style = TextStyle(fontSize = size.sp, color = color, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)), maxLines = 1)
}

@Composable
private fun PinnedSection(state: AccountPickerUiState, onChoose: (Int) -> Unit, write: PickerWrite) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        // ارتفاع CSS: حاشیه ۱ + `p-2` ۷٫۵ + سطر ۱۵٫۷۵ + ۵٫۶۲۵ + تراشه‌ها ۳۵٫۷۵ + ۷٫۵ + ۱ = ۷۴٫۱۲۵ (بی آن گرد کردن px ~۰٫۵dp می‌افزود).
        Modifier.fillMaxWidth().height(74.125.dp).clip(shape).background(AccountPickerColors.PinnedBox).border(1.dp, AccountPickerColors.PinnedBorder, shape).padding(8.5.dp),
        verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                LucideIcon(Lucide.Pin, 11.dp, AccountPickerColors.PinnedIcon)
                WebText("سنجاق‌شده‌ها (دسترسی سریع)", 10.5f, AccountPickerColors.PinnedLabel, FontWeight.Bold, lineHeight = 15.75f)
            }
            WebText(state.pinnedCountText, 9.5f, AccountPickerColors.Muted, lineHeight = 14.25f, mono = true)
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 1.875.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            state.pinned.forEach { item ->
                val chipShape = RoundedCornerShape(11.25.dp)
                val text = if (item.selected) AccountPickerColors.ChipSelectedText else AccountPickerColors.ChipText
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(chipShape)
                        .background(if (item.selected) AccountPickerColors.ChipSelectedBg else AccountPickerColors.Card)
                        .border(1.dp, if (item.selected) AccountPickerColors.ChipSelectedBorder else AccountPickerColors.ChipBorder, chipShape)
                        .clickable { onChoose(item.key) }
                        .padding(horizontal = 9.375.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                ) {
                    if (item.bankBackground != null) PickerBankLogo(item, 16.dp) else Emoji(item.picture, 13.125f, text)
                    WebText(item.name, 11.25f, text, FontWeight.Bold, lineHeight = 14.0625f, modifier = Modifier.widthIn(max = 110.dp), overflow = TextOverflow.Ellipsis)
                    // C-3: برداشتن سنجاق (`Ee(ge, xe)`).
                    Box(Modifier.then(write.pinModifier(item.key)).padding(1.875.dp)) { LucideIcon(Lucide.PinOff, 10.dp, AccountPickerColors.Chevron) }
                }
            }
        }
    }
}

@Composable
private fun HierarchicalList(state: AccountPickerUiState, onToggle: (Int) -> Unit, onChoose: (Int) -> Unit, showAddButtons: Boolean, write: PickerWrite) {
    Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        state.parents.forEach { parent -> ParentCard(parent, onToggle, onChoose, showAddButtons, write) }
        if (state.parents.isEmpty()) EmptyText("سرفصلی در این گروه یافت نشد.")
        // C-3: «افزودن سرفصل جدید» (`H(null)`).
        if (showAddButtons) AddButton("افزودن سرفصل جدید به «${state.groupLabel}» +", write.addAction(null))
    }
}

@Composable
private fun FlatList(state: AccountPickerUiState, onChoose: (Int) -> Unit, showAddButtons: Boolean, write: PickerWrite) {
    Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        state.flat.forEach { item -> FlatRow(item, onChoose, write) }
        if (state.flat.isEmpty()) EmptyText("حسابی در این سرفصل یافت نشد.")
        if (showAddButtons) AddButton("افزودن حساب جدید به «${state.groupLabel}» +", write.addAction(null))
    }
}

@Composable
private fun EmptyText(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 45.dp), contentAlignment = Alignment.Center) {
        WebText(text, 11.25f, AccountPickerColors.FaintText, lineHeight = 15f)
    }
}

@Composable
private fun AddButton(label: String, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.3.dp)
            .clip(RoundedCornerShape(15.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(AccountPickerColors.AddButtonBg)
            .dashedBorder(AccountPickerColors.AddButtonBorder, 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        LucideIcon(Lucide.Plus, 18.dp, AccountPickerColors.Accent)
        WebText(label, 11.25f, AccountPickerColors.AddButtonLabel, AccountPickerColors.LabelWeight, lineHeight = 15f)
    }
}

@Composable
private fun PictureBox(item: PickerItemUi) {
    if (item.bankBackground != null) {
        PickerBankLogo(item, 36.dp)
    } else {
        Box(Modifier.size(37.5.dp).clip(RoundedCornerShape(11.25.dp)).background(AccountPickerColors.PictureBox), contentAlignment = Alignment.Center) {
            Emoji(item.picture, 18.75f)
        }
    }
}

@Composable
private fun TrailingIcons(item: PickerItemUi, pinSize: Dp, pinPadding: Dp, chevron: Dp, check: Dp, checkIcon: Dp, write: PickerWrite) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
        // C-3: سنجاق/برداشتن سنجاق (`Ee(ge, A)`؛ لمس به ردیف نمی‌رسد، مثل `stopPropagation`).
        Box(
            Modifier
                .clip(RoundedCornerShape(7.5.dp))
                .then(write.pinModifier(item.key))
                .then(if (item.pinned) Modifier.background(AccountPickerColors.PinActiveBg) else Modifier)
                .padding(pinPadding),
        ) { LucideIcon(if (item.pinned) Lucide.PinOff else Lucide.Pin, pinSize, if (item.pinned) AccountPickerColors.PinActiveIcon else AccountPickerColors.Muted) }
        if (item.selected) {
            Box(Modifier.size(check).clip(CircleShape).background(AccountPickerColors.CheckBg), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Check, checkIcon, AccountPickerColors.CheckIcon, strokeWidth = 3f)
            }
        } else {
            LucideIcon(Lucide.ChevronLeft, chevron, AccountPickerColors.Chevron)
        }
    }
}

@Composable
private fun FlatRow(item: PickerItemUi, onChoose: (Int) -> Unit, write: PickerWrite) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .softCard(AccountPickerColors.isLight, shape, AccountPickerColors.FlatCard)
            .clickable { onChoose(item.key) }
            .padding(12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        PictureBox(item)
        Column(Modifier.weight(1f)) {
            WebText(item.name, 11.25f, if (item.selected) AccountPickerColors.SelectedName else AccountPickerColors.Title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            item.description?.let {
                WebText(it, 10f, AccountPickerColors.FaintText, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis)
            }
        }
        TrailingIcons(item, 15.dp, 5.625.dp, 16.dp, 22.5.dp, 14.dp, write)
    }
}

@Composable
private fun ParentCard(parent: PickerParentUi, onToggle: (Int) -> Unit, onChoose: (Int) -> Unit, showAddButtons: Boolean, write: PickerWrite) {
    val shape = RoundedCornerShape(15.dp)
    val item = parent.item
    Column(Modifier.fillMaxWidth().softCard(AccountPickerColors.isLight, shape, AccountPickerColors.Card)) {
        // `p-3` (۱۱٫۲۵) زیر حاشیهٔ ۱ کارت: ردیف ۶۰ + حاشیهٔ بالا (و پایین برای سرگروه بسته)؛ سرگروه باز به ناحیهٔ زیرمجموعه
        // می‌رسد ⇒ ۶۱. A-2: ستون نام/«تفصیلی N» مثل دکمهٔ `grow` WebView بالای جعبهٔ تصویر ۳۷٫۵ است، نه وسط آن (پیش‌تر ۲٫۸dp پایین).
        Row(
            Modifier.fillMaxWidth().height(if (parent.expanded) 61.dp else 62.dp).clickable { onToggle(item.key) }
                .padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Row(
                Modifier.fillMaxWidth().height(37.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.25.dp),
            ) {
                if (parent.childCount > 0) {
                    Box(Modifier.padding(3.75.dp)) {
                        LucideIcon(
                            Lucide.ChevronDown, 18.dp, if (parent.expanded) AccountPickerColors.Accent else AccountPickerColors.Muted,
                            modifier = Modifier.rotate(if (parent.expanded) 180f else 0f),
                        )
                    }
                } else {
                    Spacer(Modifier.width(22.5.dp))
                }
                PictureBox(item)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    WebText(item.name, 11.25f, if (item.selected) AccountPickerColors.SelectedParentName else AccountPickerColors.Title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                    // اسکریپت 182 «تفصیلی N» را `inline-block` می‌کند؛ پس روی سطر ۲۲٫۵ دکمه (۱۵px/۱٫۵) با خط پایه می‌نشیند و بالایش
                    // ۴٫۰ زیر نام است، نه `mt-0.5` (۱٫۸۷۵) — درس ۴ A-1 (اندازه‌گیری getBoundingClientRect مرجع).
                    Row(Modifier.padding(top = 4.dp)) {
                        if (parent.childCount > 0) {
                            WebText("تفصیلی " + com.maymoney.app.core.format.Numbers.toPersianDigits(parent.childCount.toString()), 10f, AccountPickerColors.Muted, lineHeight = 15f, mono = true)
                        } else {
                            WebText("(فاقد حساب تفصیلی)", 10f, AccountPickerColors.Amber, lineHeight = 15f)
                        }
                    }
                }
            }
        }
        if (parent.expanded) {
            Column(Modifier.fillMaxWidth().background(AccountPickerColors.ChildArea)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(AccountPickerColors.Divider))
                Column(
                    Modifier.fillMaxWidth().padding(start = 8.5.dp, end = 8.5.dp, top = 7.5.dp, bottom = 8.5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.75.dp),
                ) {
                    if (parent.childCount == 0) NoChildrenNote(write.addAction(item.key))
                    parent.children.forEach { child -> ChildRow(child, onChoose, write) }
                    if (parent.searching && parent.children.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 9.375.dp, horizontal = 15.dp), contentAlignment = Alignment.Center) {
                            WebText("زیرمجموعه‌ای مطابق جستجو در این دسته یافت نشد.", 11f, AccountPickerColors.FaintText, lineHeight = 16.5f)
                        }
                    }
                    if (showAddButtons) AddChildButton(item.name, write.addAction(item.key))
                }
            }
        }
    }
}

@Composable
private fun NoChildrenNote(onAdd: (() -> Unit)?) {
    val shape = RoundedCornerShape(11.25.dp)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 3.75.dp).clip(shape).background(AccountPickerColors.EmptyParentBg).border(1.dp, AccountPickerColors.EmptyParentBorder, shape).padding(12.25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        Text(
            "این سرگروه هنوز حساب تفصیلی ندارد. برای ثبت سند، لطفاً ابتدا یک حساب تفصیلی برای آن ایجاد کنید.",
            style = style(11f, AccountPickerColors.EmptyParentText, AccountPickerColors.PlainWeight, lineHeight = 16.5f, align = TextAlign.Center),
            modifier = Modifier.webLineBox(11f, 16.5f),
        )
        // C-3: «+ ایجاد اولین حساب تفصیلی» (`H(xe.id)`).
        Row(
            Modifier.clip(RoundedCornerShape(11.25.dp)).then(if (onAdd != null) Modifier.clickable(onClick = onAdd) else Modifier).background(AccountPickerColors.FirstChildBg).padding(horizontal = 11.25.dp, vertical = 5.625.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        ) {
            LucideIcon(Lucide.Plus, 13.dp, AccountPickerColors.FirstChildText)
            WebText("+ ایجاد اولین حساب تفصیلی", 11.25f, AccountPickerColors.FirstChildText, AccountPickerColors.LabelWeight, lineHeight = 15f)
        }
    }
}

@Composable
private fun AddChildButton(parentName: String, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        Modifier
            .padding(top = 1.875.dp)
            .fillMaxWidth()
            .height(38.8.dp)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(AccountPickerColors.AddChildBg)
            .dashedBorder(AccountPickerColors.AddChildBorder, 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        LucideIcon(Lucide.Plus, 16.dp, AccountPickerColors.Accent)
        WebText("افزودن زیرمجموعه جدید به «$parentName» +", 11.25f, AccountPickerColors.AddChildLabel, AccountPickerColors.LabelWeight, lineHeight = 15f)
    }
}

@Composable
private fun ChildRow(item: PickerItemUi, onChoose: (Int) -> Unit, write: PickerWrite) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AccountPickerColors.Card)
            .then(if (item.selected) Modifier.border(1.dp, AccountPickerColors.ChildSelectedBorder, shape) else Modifier)
            .clickable { onChoose(item.key) }
            // A-2: ارتفاع CSS صریح (۷٫۵ + ۳۰ + ۷٫۵، انتخاب‌شده با حاشیه ۴۷)؛ padding عمودی ۷٫۵ (۲۲٫۵px) هر ردیف را ~۰٫۳dp بلند می‌کرد.
            .height(if (item.selected) 47.dp else 45.dp)
            .padding(horizontal = if (item.selected) 12.25.dp else 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        if (item.bankBackground != null) {
            PickerBankLogo(item, 30.dp)
        } else {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.5.dp)).background(AccountPickerColors.ChildPicture), contentAlignment = Alignment.Center) {
                Emoji(item.picture, 15f)
            }
        }
        Column(Modifier.weight(1f)) {
            WebText(item.name, 11.25f, if (item.selected) AccountPickerColors.SelectedName else AccountPickerColors.ChildName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            item.description?.let {
                WebText(it, 10f, AccountPickerColors.FaintText, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis)
            }
        }
        TrailingIcons(item, 14.dp, 5.625.dp, 14.dp, 18.75.dp, 12.dp, write)
    }
}

/** لوگوی `Pa` (گوشهٔ ۱۵، حاشیهٔ `border-stone-200/20` که CSS اپ آن را به رنگ حاشیهٔ تم می‌برد): تصویر رسمی روی رنگ بانک یا آیکون پیش‌فرض. */
@Composable
private fun PickerBankLogo(item: PickerItemUi, size: Dp) {
    val shape = RoundedCornerShape(15.dp)
    val bitmap = remember(item.bankLogo) {
        item.bankLogo?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    }
    val iconColor = AccountPickerColors.BankDefaultIcon
    Box(
        Modifier.size(size).clip(shape).background(Color(item.bankBackground ?: 0xFFF1F5F9)).border(1.dp, AccountPickerColors.BankLogoBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = item.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(1.875.dp))
        } else {
            val path = remember { PathParser().parsePathString(DEFAULT_BANK_ICON).toPath() }
            Canvas(Modifier.fillMaxSize().padding(3.75.dp)) {
                val factor = this.size.minDimension / 48f
                scale(factor, factor, pivot = Offset.Zero) { drawPath(path, iconColor) }
            }
        }
    }
}

private const val DEFAULT_BANK_ICON =
    "M14 20L24 13L34 20V22H14V20ZM16 24H18V31H16V24ZM21 24H23V31H21V24ZM26 24H28V31H26V24ZM31 24H33V31H31V24ZM13 32H35V34H13V32Z"

/** فاز C (C-3): کنش‌های نوشتن انتخابگر؛ هر کدام null بماند دکمه‌اش مثل پیش فقط ظاهر است. */
private class PickerWrite(val onPin: ((Int) -> Unit)?, val onAdd: ((Int?) -> Unit)?) {
    fun pinModifier(key: Int): Modifier = onPin?.let { pin -> Modifier.clickable { pin(key) } } ?: Modifier

    fun addAction(parentKey: Int?): (() -> Unit)? = onAdd?.let { add -> { add(parentKey) } }
}
