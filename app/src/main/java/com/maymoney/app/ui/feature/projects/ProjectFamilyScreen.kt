package com.maymoney.app.ui.feature.projects

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.maymoney.app.domain.model.ProjectFamilyRow
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (بند ۴، اسکریپت 077 با CSS `050-hesabno-project-family-management`) در تم تیره و
 * روشن: سربرگ با دکمهٔ «‹» و «مدیریت پروژه و خانواده»، دو زبانهٔ «پروژه‌ها / اعضای خانواده»، پنل با عنوان و «N مورد»، دکمهٔ
 * «＋ افزودن …»، فهرست ردیف‌ها (آیکون، نام، توضیح، «استفاده‌شده در سند»، «ویرایش»/«حذف») یا جعبهٔ خالی خط‌چین (087).
 * زبانه فقط نمایش را عوض می‌کند. فاز C (C-7b): «＋ افزودن …»، «ویرایش» و «حذف» [onAction] را با اندیس قلم صدا می‌زنند؛ پیام صفحه
 * (`.hpf-status`: ۹ فاصله، کمینهٔ ۱۸، متن ۱۰/۱۵) زیر دکمهٔ افزودن و پنجرهٔ [ProjectFamilyFormDialog] روی صفحه. نام و توضیح بلند مثل
 * `text-overflow: ellipsis` کوتاه می‌شوند (اصلاح ۵: WebView ردیف بلند را از پنل بیرون می‌برد).
 */
@Composable
fun ProjectFamilyScreen(
    state: ProjectFamilyUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTab: (ProjectFamilyTab) -> Unit = {},
    onAction: (ProjectFamilyAction) -> Unit = {},
    onFormName: (String) -> Unit = {},
    onFormDescription: (String) -> Unit = {},
    onFormIcon: (String) -> Unit = {},
    onFormClose: () -> Unit = {},
    onFormSave: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = ProjectFamilyPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Shell)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState()),
            ) {
                Header(state.pageTitle, p, onBack)
                Column(
                    modifier = Modifier.fillMaxWidth().background(p.MainBg)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                ) {
                    Tabs(state, p, onTab)
                    val view = state.view
                    if (view != null) {
                        Spacer(Modifier.height(14.dp))
                        Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(20.dp), p.PanelBg).padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(19.5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                T(view.title, 13f, p.PanelTitle, FontWeight.Bold, lineHeight = 19.5f)
                                T(view.countText, 10f, p.Count, p.CountWeight, mono = true)
                            }
                            Spacer(Modifier.height(10.dp))
                            AddButton(view.addLabel, p) { onAction(ProjectFamilyAction.Add) }
                            if (state.status.isNotEmpty()) {
                                Spacer(Modifier.height(9.dp))
                                Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.TopStart) {
                                    T(state.status, 10f, p.StatusText, lineHeight = 15f)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val empty = view.emptyText
                            if (empty != null) EmptyBox(empty, p)
                            view.rows.forEachIndexed { i, row ->
                                if (i > 0) Spacer(Modifier.height(8.dp))
                                ItemRow(row, state, p, onAction)
                            }
                        }
                    }
                }
            }
            val form = state.form
            if (form != null) {
                ProjectFamilyFormDialog(form, state.themeRaw, onFormName, onFormDescription, onFormIcon, onFormClose, onFormSave)
            }
        }
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

/** حاشیهٔ خط‌چین (`border: 1px dashed`) با گوشهٔ گرد. */
private fun Modifier.dashed(color: Color, radius: Dp): Modifier = this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
    )
}

/**
 * متن با اندازه/ارتفاع خط px وب؛ [mono] = `font-mono` WebView (وزیرمتن + `tnum`). A-2: Motion (advanceهای خطی Blink) و
 * `webLineBox` (جعبهٔ سطر CSS به‌جای ارتفاع طبیعی ۱٫۵۶۲۵em وزیرمتن) مثل صفحه‌های سنجیده با مرجع موبایل.
 */
@Composable
private fun T(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(
        text = amountText,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = 1,
        softWrap = false,
        overflow = overflow,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            color = amountColor,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
            textDirection = TextDirection.Rtl,
            textAlign = align,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebText.Motion,
        ),
    )
}

/** `.hpf-header`: پدینگ ۱۴/۱۶، دکمهٔ ۳۸ با «‹»، فاصلهٔ ۱۲ و عنوان ۱۵/۹۰۰؛ خط پایین ۱px. */
@Composable
private fun Header(title: String, p: ProjectFamilyPalette, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.HeaderBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).box(p.BackBg, p.BackBorder, 14.dp).tap(onBack), contentAlignment = Alignment.Center) {
                T("‹", 20f, p.BackText, lineHeight = 30f)
            }
            Spacer(Modifier.width(12.dp))
            T(title, 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.HeaderBorder))
    }
}

/** `.hpf-tabs`: قاب ۵۴ با پدینگ ۵ و دو دکمهٔ ۴۲ با فاصلهٔ ۵. */
@Composable
private fun Tabs(state: ProjectFamilyUiState, p: ProjectFamilyPalette, onTab: (ProjectFamilyTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().box(p.TabsBg, p.TabsBorder, 18.dp).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ProjectFamilyTab.values().forEachIndexed { i, tab ->
            TabButton(state.tabLabels.getOrElse(i) { "" }, state.tab == tab, p) { onTab(tab) }
        }
    }
}

@Composable
private fun RowScope.TabButton(label: String, active: Boolean, p: ProjectFamilyPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier.weight(1f).height(42.dp).box(if (active) p.TabActiveBg else null, null, 13.dp).tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        T(label, 12f, if (active) p.TabActiveText else p.TabIdleText, FontWeight.ExtraBold, lineHeight = 18f)
    }
}

/** `.hpf-add-button`: ۴۲ ارتفاع، «＋» و ۷ فاصله و متن ۱۲/۹۰۰ در وسط. */
@Composable
private fun AddButton(label: String, p: ProjectFamilyPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(42.dp).box(p.AddBg, p.AddBorder, 13.dp).tap(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T("＋", 12f, p.AddText, p.PlusWeight, lineHeight = 18f)
        Spacer(Modifier.width(7.dp))
        T(label, 12f, p.AddText, FontWeight.Black, lineHeight = 18f)
    }
}

/** `.hpf-empty` با متن 087: خط‌چین، پدینگ ۱۶/۸، متن ۱۱ وسط‌چین. */
@Composable
private fun EmptyBox(text: String, p: ProjectFamilyPalette) {
    Box(
        modifier = Modifier.fillMaxWidth().dashed(p.EmptyBorder, 14.dp).padding(horizontal = 9.dp, vertical = 17.dp),
        contentAlignment = Alignment.Center,
    ) {
        T(text, 11f, p.EmptyText, lineHeight = 16.5f, align = TextAlign.Center)
    }
}

/** `.hpf-item`: آیکون ۳۵، ستون نام/توضیح/نشان و ستون «ویرایش»/«حذف»؛ پدینگ ۱۱ و فاصلهٔ ۹. */
@Composable
private fun ItemRow(row: ProjectFamilyRow, state: ProjectFamilyUiState, p: ProjectFamilyPalette, onAction: (ProjectFamilyAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.ItemBg).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(35.dp).box(p.IconBg, null, 12.dp), contentAlignment = Alignment.Center) {
            T(row.icon, 19f, p.Name, lineHeight = 28.5f)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            T(row.name, 12f, p.Name, FontWeight.ExtraBold, lineHeight = 18f, overflow = TextOverflow.Ellipsis)
            val description = row.description
            if (description != null) {
                Spacer(Modifier.height(3.dp))
                T(description, 9f, p.Description, lineHeight = 13.5f, overflow = TextOverflow.Ellipsis)
            }
            if (row.used) {
                Spacer(Modifier.height(4.dp))
                Box(Modifier.box(null, p.UsedBorder, 7.dp).padding(horizontal = 6.dp, vertical = 3.dp)) {
                    T(state.usedBadge, 8f, p.UsedText, p.UsedWeight, lineHeight = 12f)
                }
                Spacer(Modifier.height(1.5.dp))
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.width(IntrinsicSize.Max)) {
            ActionButton(state.editLabel, p.ActionText, true, p) { onAction(ProjectFamilyAction.Edit(row.position)) }
            Spacer(Modifier.height(5.dp))
            ActionButton(state.deleteLabel, p.DangerText, row.deleteEnabled, p) { onAction(ProjectFamilyAction.Delete(row.position)) }
        }
    }
}

/** `.hpf-action`: پدینگ ۶/۸، حاشیهٔ ۱، گوشهٔ ۹، متن ۱۰؛ غیرفعال با شفافیت ۰٫۵۵ و بدون لمس. */
@Composable
private fun ActionButton(label: String, color: Color, enabled: Boolean, p: ProjectFamilyPalette, onClick: () -> Unit) {
    val base = Modifier.fillMaxWidth().height(29.dp).alpha(if (enabled) 1f else 0.55f).box(p.ActionBg, p.ActionBorder, 9.dp)
    Box(
        modifier = (if (enabled) base.tap(onClick) else base).padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        T(label, 10f, color, lineHeight = 15f)
    }
}
