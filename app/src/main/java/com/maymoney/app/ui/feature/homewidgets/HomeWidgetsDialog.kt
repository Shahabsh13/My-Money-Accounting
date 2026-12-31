package com.maymoney.app.ui.feature.homewidgets

import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.HomeWidgetRow
import com.maymoney.app.domain.model.HomeWidgetsText as Rules
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.settings.ST
import com.maymoney.app.ui.feature.settings.settingsBox
import com.maymoney.app.ui.feature.settings.settingsStyle
import com.maymoney.app.ui.feature.settings.settingsTap

/**
 * پنجرهٔ «تنظیمات صفحه اول» (فاز C، C-8b؛ `jk` در 067)، همیشه تمام‌صفحه مثل لایهٔ 210 (کارت با ≥۹ ردیف از ۵۵٪ ارتفاع بلندتر
 * است): پدینگ ۱۵، سربرگ (جعبهٔ بنفش ۳۳٫۷۵ با `layout-grid`، عنوان و زیرنویس، «×» ۲۹٫۲۵)، سطر راهنما با «پیش‌فرض»، فهرست اسکرولی
 * («ویجت‌های فعال در داشبورد» با دستگیره، شماره، بالا/پایین و «حذف»؛ جداکنندهٔ «سایر ویجت‌ها»؛ «سایر ویجت‌ها (غیرفعال)» با
 * «افزودن») و پایین ثابت «تأیید و ذخیره تنظیمات». اندازه‌ها px CSS با ریشهٔ ۱۵px از `docs/references/phaseC/homewidgets-*.txt`.
 * توضیح ردیف‌ها مثل مرجع موبایل چندسطری است (`line-clamp-1` در CSS برنامه نیست). کشیدن دستگیره با `detectDragGestures`
 * (ردیف زیر انگشت از جای ردیف‌ها). لمس زیر لایه با `pointerInput` گرفته می‌شود.
 */
@Composable
fun HomeWidgetsDialog(ui: HomeWidgetsDialogUi, themeRaw: String?, actions: HomeWidgetsActions, modifier: Modifier = Modifier) {
    val p = HomeWidgetsPalette.forTheme(themeRaw)
    val density = LocalDensity.current
    val rows = remember { mutableStateMapOf<String, Rect>() }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Column(modifier.fillMaxSize().background(p.Card).pointerInput(Unit) { detectTapGestures { } }.padding(15.dp)) {
            Header(p, actions.onClose)
            HintRow(p, actions.onReset)
            Spacer(Modifier.height(13.125.dp))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 3.75.dp)) {
                SectionHeader(Rules.ACTIVE_TITLE, ui.view.activeCount, Rules.ACTIVE_HINT, p.ActiveDot, p.Title, FontWeight.Black, p.ActiveChipBg, p.ActiveChipText, p.Muted)
                Spacer(Modifier.height(7.5.dp))
                val activeEmpty = ui.view.activeEmpty
                if (activeEmpty != null) {
                    EmptyBox(activeEmpty, p)
                } else {
                    Rows {
                        ui.view.active.forEach { row ->
                            ActiveRow(row, p, actions, dragging = ui.dragging == row.key, target = ui.dropTarget == row.key, rows = rows)
                        }
                    }
                }
                Spacer(Modifier.height(15.dp))
                Divider(p)
                Spacer(Modifier.height(11.25.dp))
                SectionHeader(Rules.INACTIVE_TITLE, ui.view.inactiveCount, Rules.INACTIVE_HINT, p.InactiveDot, p.InactiveTitle, FontWeight.Bold, p.InactiveChipBg, p.InactiveChipText, p.Faint)
                Spacer(Modifier.height(7.5.dp))
                val inactiveEmpty = ui.view.inactiveEmpty
                if (inactiveEmpty != null) {
                    EmptyBox(inactiveEmpty, p)
                } else {
                    Rows { ui.view.inactive.forEach { InactiveRow(it, p, actions.onAdd) } }
                }
            }
            Spacer(Modifier.height(13.125.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
            Spacer(Modifier.height(7.5.dp))
            Row(
                Modifier.fillMaxWidth().height(34.75.dp).appButtonSurface(p.SaveBg, RoundedCornerShape(15.dp)).settingsTap(onClick = actions.onSave),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 16.dp, Color.White)
                Spacer(Modifier.width(5.625.dp))
                ST(Rules.SAVE, 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

/** سربرگ `border-b pb-3` (۳۵٫۲۵ + ۱۱٫۲۵ + ۱) و فاصلهٔ ۱۳٫۱۲۵. */
@Composable
private fun Header(p: HomeWidgetsPalette, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(35.25.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(33.75.dp).settingsBox(p.IconBoxBg, null, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.LayoutGrid, 20.dp, p.Purple)
        }
        Spacer(Modifier.width(9.375.dp))
        Column {
            ST(Rules.TITLE, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
            ST(Rules.SUBTITLE, 11f, p.Muted, lineHeight = 16.5f)
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(29.25.dp).settingsBox(p.CloseBg, null, 11.25.dp).settingsTap(onClick = onClose).semantics { contentDescription = "بستن" },
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
    }
    Spacer(Modifier.height(11.25.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
    Spacer(Modifier.height(13.125.dp))
}

/** «ویجت‌های فعال را با کشیدن آیکون مرتب کنید» و دکمهٔ «پیش‌فرض» (`px-1`، ارتفاع ۲۴). */
@Composable
private fun HintRow(p: HomeWidgetsPalette, onReset: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(24.dp).padding(horizontal = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
        ST(Rules.HINT, 11f, p.Muted, lineHeight = 16.5f)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.height(24.dp).settingsBox(p.ResetBg, null, 7.5.dp).settingsTap(onClick = onReset)
                .semantics { contentDescription = Rules.RESET_TITLE }.padding(horizontal = 7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.RotateCcw, 12.dp, p.Purple)
            Spacer(Modifier.width(3.75.dp))
            ST(Rules.RESET, 11f, p.ResetText, FontWeight.Medium, lineHeight = 16.5f)
        }
    }
}

/** سطر عنوان بخش (`px-1`، ۱۸٫۷۵): نقطهٔ ۷٫۵، عنوان ۱۱٫۲۵، تراشهٔ شمار ۱۰/۷۰۰ و راهنمای ۱۰ در چپ. */
@Composable
private fun SectionHeader(
    title: String,
    count: String,
    hint: String,
    dot: Color,
    titleColor: Color,
    weight: FontWeight,
    chipBg: Color,
    chipText: Color,
    hintColor: Color,
) {
    Row(Modifier.fillMaxWidth().height(18.75.dp).padding(horizontal = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.5.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(7.5.dp))
        ST(title, 11.25f, titleColor, weight, lineHeight = 15f)
        Spacer(Modifier.width(7.5.dp))
        Box(Modifier.height(18.75.dp).clip(CircleShape).background(chipBg).padding(horizontal = 7.5.dp), contentAlignment = Alignment.Center) {
            ST(count, 10f, chipText, FontWeight.Bold, lineHeight = 15f, mono = true)
        }
        Spacer(Modifier.weight(1f))
        ST(hint, 10f, hintColor, lineHeight = 15f)
    }
}

@Composable
private fun Rows(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.625.dp), content = content)
}

/** جعبهٔ خالی `p-4 rounded-2xl border-dashed` (متن ۱۱٫۲۵ وسط). */
@Composable
private fun EmptyBox(text: String, p: HomeWidgetsPalette) {
    Box(Modifier.fillMaxWidth().dashedBox(p.EmptyBg, p.Border, 15.dp).padding(16.dp), contentAlignment = Alignment.Center) {
        Text(text, Modifier.fillMaxWidth().webLineBox(11.25f, 15f), style = settingsStyle(11.25f, 15f, p.Faint, FontWeight.Normal, false, TextAlign.Center))
    }
}

/** جداکنندهٔ «سایر ویجت‌ها»: خط ۱ و برچسب ۱۰/۵۰۰ روی زمینهٔ کارت (`px-3`). */
@Composable
private fun Divider(p: HomeWidgetsPalette) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border), contentAlignment = Alignment.Center) {
        Box(Modifier.wrapContentSize(unbounded = true).background(p.Card).padding(horizontal = 11.25.dp)) {
            ST(Rules.DIVIDER, 10f, p.Faint, FontWeight.Medium, lineHeight = 15f)
        }
    }
}

/**
 * ردیف فعال (`p-2.5 rounded-2xl border`، فاصلهٔ ۷٫۵): دستگیرهٔ ۲۶٫۲۵، شمارهٔ ۲۰٫۶۲۵، دو دکمهٔ ۱۷٫۵ بالا/پایین (`disabled:opacity-20`)،
 * عنوان ۱۱٫۲۵/۷۰۰ یک‌سطری و توضیح ۱۰/۱۳٫۳۳ چندسطری (`px-1`)، دکمهٔ «حذف» با `minus` (برچسب «حذف» زیر `sm` پنهان است).
 * در حال کشیدن `opacity-40` با حاشیهٔ بنفش و `scale-[0.98]`؛ ردیف مقصد حاشیهٔ بنفش روشن.
 */
@Composable
private fun ActiveRow(
    row: HomeWidgetRow,
    p: HomeWidgetsPalette,
    actions: HomeWidgetsActions,
    dragging: Boolean,
    target: Boolean,
    rows: MutableMap<String, Rect>,
) {
    val bg = if (dragging) p.DragBg else p.RowBg
    val border = when {
        dragging -> p.DragBorder
        target -> p.TargetBorder
        else -> p.RowBorder
    }
    val handle = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val current by rememberUpdatedState(actions)
    Row(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { rows[row.key] = it.boundsInRoot() }
            .then(if (dragging) Modifier.alpha(0.4f).scale(0.98f) else Modifier)
            .settingsBox(bg, border, 15.dp)
            .padding(10.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.25.dp).settingsBox(p.HandleBg, p.HandleBorder, 7.5.dp)
                    .onGloballyPositioned { handle[0] = it }
                    .pointerInput(row.key) {
                        detectDragGestures(
                            onDragStart = { current.onDragStart(row.key) },
                            onDragEnd = { current.onDragEnd() },
                            onDragCancel = { current.onDragEnd() },
                            onDrag = { change, _ ->
                                val y = handle[0]?.takeIf { it.isAttached }?.localToRoot(change.position)?.y
                                current.onDragOver(y?.let { yy -> rows.entries.firstOrNull { yy >= it.value.top && yy <= it.value.bottom }?.key })
                            },
                        )
                    }
                    .semantics { contentDescription = Rules.DRAG_TITLE },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.GripVertical, 15.dp, p.HandleIcon) }
            Spacer(Modifier.width(5.625.dp))
            Box(Modifier.size(20.625.dp).settingsBox(p.HandleBg, p.NumberBorder, 7.5.dp), contentAlignment = Alignment.Center) {
                ST(row.number, 10f, p.NumberText, FontWeight.Bold, lineHeight = 13.3333f, mono = true)
            }
            Spacer(Modifier.width(5.625.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.875.dp)) {
                Arrow(Lucide.ArrowUp, row.upEnabled, Rules.UP_TITLE, p) { actions.onUp(row.key) }
                Arrow(Lucide.ArrowDown, row.downEnabled, Rules.DOWN_TITLE, p) { actions.onDown(row.key) }
            }
        }
        Spacer(Modifier.width(7.5.dp))
        Column(Modifier.weight(1f).padding(horizontal = 3.75.dp)) {
            Label(row.label, p.Label)
            Desc(row.desc, p.Desc)
        }
        Spacer(Modifier.width(7.5.dp))
        Box(
            Modifier.settingsBox(p.RemoveBg, p.RemoveBorder, 11.25.dp).settingsTap { actions.onRemove(row.key) }
                .semantics { contentDescription = Rules.REMOVE_TITLE }.padding(horizontal = 8.5.dp, vertical = 6.625.dp),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.Minus, 13.dp, p.RemoveIcon) }
    }
}

@Composable
private fun Arrow(icon: Lucide, enabled: Boolean, label: String, p: HomeWidgetsPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(17.5.dp).alpha(if (enabled) 1f else 0.2f).settingsBox(p.ArrowBg, null, 3.75.dp).settingsTap(enabled, onClick)
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 10.dp, p.ArrowIcon) }
}

/** ردیف «سایر ویجت‌ها»: عنوان/توضیح و دکمهٔ «افزودن» (`px-2.5 py-1.5`، `plus` ۱۳ و برچسب ۱۱/۷۰۰). */
@Composable
private fun InactiveRow(row: HomeWidgetRow, p: HomeWidgetsPalette, onAdd: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().settingsBox(p.RowBg, p.InactiveRowBorder, 15.dp).padding(10.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(row.label, p.InactiveLabel)
            Desc(row.desc, p.InactiveDesc)
        }
        Spacer(Modifier.width(7.5.dp))
        Row(
            Modifier.settingsBox(p.AddBg, p.AddBorder, 11.25.dp).settingsTap { onAdd(row.key) }
                .semantics { contentDescription = Rules.ADD_TITLE }.padding(horizontal = 10.375.dp, vertical = 6.625.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 13.dp, p.AddIcon)
            Spacer(Modifier.width(3.75.dp))
            ST(Rules.ADD, 11f, p.AddText, FontWeight.Bold, lineHeight = 14.6667f)
        }
    }
}

@Composable
private fun Label(text: String, color: Color) {
    Text(
        text,
        Modifier.fillMaxWidth().webLineBox(11.25f, 15f),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = settingsStyle(11.25f, 15f, color, FontWeight.Bold, false, TextAlign.Start),
    )
}

@Composable
private fun Desc(text: String, color: Color) {
    Text(text, Modifier.fillMaxWidth().webLineBox(10f, 13.3333f), style = settingsStyle(10f, 13.3333f, color, FontWeight.Normal, false, TextAlign.Start))
}

/** جعبه با حاشیهٔ خط‌چین ۱px (`border-dashed`). */
private fun Modifier.dashedBox(bg: Color, border: Color, radius: Dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(bg)
    .drawBehind {
        val w = 1.dp.toPx()
        drawRoundRect(
            color = border,
            topLeft = Offset(w / 2, w / 2),
            size = Size(size.width - w, size.height - w),
            cornerRadius = CornerRadius(radius.toPx()),
            style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
        )
    }
