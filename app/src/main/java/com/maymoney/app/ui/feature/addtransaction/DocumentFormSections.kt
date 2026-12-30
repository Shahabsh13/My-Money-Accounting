package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.animation.animateContentSize
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText

/*
 * بخش‌های فاز C (C-2) فرم سند `Vq` (067-inline.js) و اسکریپت‌های 132/133، با همان مقیاس فرم (۱rem = ۱۵dp، px بی‌تغییر؛
 * padding هرجا قاب یک‌پیکسلی هست یک dp بیشتر).
 */

private fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    if (enabled) this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick) else this

/** قاب خط‌چین (`border-dashed`). */
private fun Modifier.dashed(color: Color, radius: Dp): Modifier = this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2f, w / 2f),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * w, 3 * w))),
    )
}

/** برچسب فیلد با «(اختیاری)» (`text-xs font-bold text-stone-300` + `text-[10px] text-stone-500`). */
@Composable
private fun OptionalLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
        WebText(text, 11.25f, AddTransactionColors.Soft, FontWeight.Bold, lineHeight = 15f)
        WebText("(اختیاری)", 10f, AddTransactionColors.Optional, lineHeight = 13.33f)
    }
}

/** ورودی متنی یک‌خطی فرم (`rounded-xl px-3 py-2 text-xs`). */
@Composable
private fun LineInput(value: String, placeholder: String, onChange: (String) -> Unit, background: Color, border: Color, enabled: Boolean = true) {
    val style = webStyle(12f, AddTransactionColors.Title, lineHeight = 16f)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(AddTransactionColors.Title),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().height(33.dp).panel(background, border, 11.25.dp).padding(horizontal = 12.25.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, Modifier.webLineBox(12f, 16f), style = style.copy(color = AddTransactionColors.Faint), maxLines = 1)
                inner()
            }
        },
    )
}

// ——— سند مرکب ———

/** فرم سند مرکب (`fe`): شرح کلی، دو بخش ردیف‌ها و جعبهٔ «تراز حسابداری سند». */
@Composable
internal fun CompoundForm(form: CompoundFormUi, description: String, onDescription: (String) -> Unit, actions: DocumentFormActions, locked: Boolean, themeRaw: String?) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    Column(verticalArrangement = Arrangement.spacedBy(13.125.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
            OptionalLabel("شرح کلی سند")
            LineInput(description, form.descriptionPlaceholder, onDescription, AddTransactionColors.InputBg, p.DescriptionBorder, enabled = !locked)
        }
        form.sections.forEach { CompoundSection(it, p, actions, locked) }
        BalancePanel(form, p)
    }
}

@Composable
private fun CompoundSection(section: CompoundSectionUi, p: DocumentFormPalette, actions: DocumentFormActions, locked: Boolean) {
    Column(
        Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        Column {
            Row(Modifier.fillMaxWidth().padding(bottom = 7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    Box(Modifier.size(7.5.dp).clip(CircleShape).background(p.Dot))
                    WebText(section.title, 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
                }
                WebText(section.sumText, 11f, AddTransactionColors.Label, FontWeight.Black, lineHeight = 16.5f, mono = true)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.SectionDivider))
        }
        // نمونهٔ حرکت (بند ۴، مالک ۲۰۲۶-۱۲-۳۰): ردیف تازهٔ سند مرکب با فنر باز می‌شود و حذف ردیف نرم جمع می‌شود.
        val settled = com.maymoney.app.ui.motion.rememberListSettled()
        Column(Modifier.animateContentSize(com.maymoney.app.ui.motion.Motion.listSize()), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            section.legs.forEachIndexed { index, leg ->
                androidx.compose.runtime.key(index) {
                    com.maymoney.app.ui.motion.MotionListRow(animateIn = settled) { LegRow(section.source, index, leg, p, actions, locked) }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(28.3.dp)
                .clip(RoundedCornerShape(7.5.dp))
                .background(p.RowBg)
                .dashed(p.FieldBorder, 7.5.dp)
                .tap(!locked) { actions.onAddLeg(section.source) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
        ) {
            LucideIcon(Lucide.Plus, 14.dp, AddTransactionColors.Soft)
            WebText(section.addLabel, 11.25f, p.AddText, AddTransactionColors.LabelWeight, lineHeight = 15f)
        }
    }
}

@Composable
private fun LegRow(source: Boolean, index: Int, leg: CompoundLegUi, p: DocumentFormPalette, actions: DocumentFormActions, locked: Boolean) {
    Row(
        Modifier.fillMaxWidth().panel(p.RowBg, AddTransactionColors.PanelBorder, 11.25.dp).padding(8.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(28.3.dp)
                .panel(p.FieldBg, p.FieldBorder, 7.5.dp)
                .tap(!locked) { actions.onLegPicker(source, index) }
                .padding(horizontal = 10.375.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            if (leg.name != null) {
                leg.picture?.takeIf { it.isNotEmpty() }?.let { WebText(it, 13.125f, AddTransactionColors.Title, lineHeight = 18.75f) }
                WebText(leg.name, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                leg.code?.takeIf { it.isNotEmpty() }?.let { WebText(it, 9f, AddTransactionColors.Muted, lineHeight = 13.5f, mono = true) }
            } else {
                WebText(leg.placeholder, 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(
            Modifier
                .width(120.dp)
                .height(29.3.dp)
                .panel(p.AmountBg, p.AmountBorder, 7.5.dp)
                .tap(!locked) { actions.onLegAmount(source, index) }
                .semantics { contentDescription = "مبلغ ردیف" }
                .padding(horizontal = 8.5.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (leg.amountText.isEmpty()) {
                WebText("مبلغ", 12f, AddTransactionColors.Faint, FontWeight.Black, lineHeight = 16f)
            } else {
                WebText(leg.amountText, 12f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 16f, ltr = true, mono = true)
            }
        }
        if (leg.removable) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(7.5.dp)).tap(!locked) { actions.onRemoveLeg(source, index) }
                    .semantics { contentDescription = "حذف این ردیف" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Trash2, 14.dp, AddTransactionColors.Muted) }
        }
    }
}

/** جعبهٔ «تراز حسابداری سند» (سبز «تراز شد (…)»، کهربایی «ناتراز»). */
@Composable
private fun BalancePanel(form: CompoundFormUi, p: DocumentFormPalette) {
    Column(
        Modifier.fillMaxWidth().panel(p.DeepPanel, if (form.balanced) p.EmeraldBorder else p.AmberBorder, 15.dp)
            .padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp, bottom = 15.7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LucideIcon(Lucide.Scale, 16.dp, if (form.balanced) p.Emerald else p.AmberIcon)
                WebText("تراز حسابداری سند", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
            }
            Row(
                Modifier.panel(if (form.balanced) p.EmeraldBadgeBg else p.AmberBadgeBg, if (form.balanced) p.EmeraldBadgeBorder else p.AmberBadgeBorder, 999.dp)
                    .padding(horizontal = 8.5.dp, vertical = 2.875.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                LucideIcon(if (form.balanced) Lucide.CircleCheck else Lucide.TriangleAlert, 12.dp, if (form.balanced) p.Emerald else p.Amber)
                WebText(form.badge, 10f, if (form.balanced) p.Emerald else p.Amber, FontWeight.Bold, lineHeight = 15f)
            }
        }
        // ردیف `flex justify-between … font-mono` در WebView به پهنای بلندترین برچسب جمع می‌شود و سه جمع زیر هم در ستون باریک راست
        // می‌نشینند (راست/وسط/چپ)، با خط بالای خودش؛ فاصلهٔ پایین جعبه ۱۵٫۷.
        Column(Modifier.padding(top = 7.5.dp).width(IntrinsicSize.Max)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Column(Modifier.padding(top = 7.5.dp)) {
                BalanceTotal(form.firstLabel, form.firstValue, AddTransactionColors.Label, Alignment.Start)
                BalanceTotal(form.secondLabel, form.secondValue, AddTransactionColors.Label, Alignment.CenterHorizontally)
                BalanceTotal("وضعیت:", form.statusText, if (form.statusBalanced) p.Emerald else p.AmberIcon, Alignment.End)
            }
        }
    }
}

@Composable
private fun BalanceTotal(label: String, value: String, color: Color, align: Alignment.Horizontal) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
        WebText(label, 10f, AddTransactionColors.Muted, lineHeight = 13.33f)
        WebText(value, 11.25f, color, FontWeight.Bold, lineHeight = 15f, mono = true)
    }
}

// ——— سند اصلاحی / برگشت وجه ———

/** جعبهٔ کهربایی «سند اصلاحی» بالای فرم. */
@Composable
internal fun CorrectionNotice(text: String, themeRaw: String?) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    Row(
        Modifier.fillMaxWidth().panel(p.NoticeBg, p.NoticeBorder, 15.dp).padding(12.25.dp),
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        LucideIcon(Lucide.RotateCcw, 16.dp, p.AmberIcon, modifier = Modifier.padding(top = 1.875.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.875.dp)) {
            WebText("سند اصلاحی", 11.25f, p.Amber, FontWeight.Bold, lineHeight = 15f)
            Text(text, Modifier.webLineBox(11f, 17.875f), style = webStyle(11f, AddTransactionColors.Soft, lineHeight = 17.875f))
        }
    }
}

/** زبانه‌های «اصلاح سند / برگشت وجه» (133) با همان ظاهر زبانه‌های نوع؛ زبانهٔ غیرفعال (B61/B62) کم‌رنگ. */
@Composable
internal fun CorrectionTabs(type: String, c: CorrectionFormUi, onMode: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        val icon = if (type == "income") Lucide.ArrowDownRight else Lucide.ArrowUpLeft
        CorrectionTab("اصلاح سند", icon, type, !c.refundMode, c.correctionEnabled) { onMode(false) }
        CorrectionTab("برگشت وجه", Lucide.Layers, type, c.refundMode, c.refundEnabled) { onMode(true) }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.CorrectionTab(label: String, icon: Lucide, type: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .weight(1f)
            .height(31.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(11.25.dp))
            .then(if (active) Modifier.background(AddTransactionColors.solid(type)) else Modifier)
            .tap(enabled && !active, onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        val color = if (active) AddTransactionColors.onSolid(type) else AddTransactionColors.Muted
        LucideIcon(icon, 16.dp, color)
        WebText(label, 11.25f, if (active) color else AddTransactionColors.MutedLabel, if (active) AddTransactionColors.StrongWeight else AddTransactionColors.LabelWeight, lineHeight = 15f)
    }
}

/** پنل «برگشت وجه» (`data-hesabno-native-refund-panel`، 133). */
@Composable
internal fun RefundPanel(c: CorrectionFormUi, themeRaw: String?, actions: DocumentFormActions) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    Column(
        Modifier.fillMaxWidth().panel(p.RefundPanel, AddTransactionColors.PanelBorder, 15.dp).padding(14.125.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        WebText(c.referenceText, 11f, AddTransactionColors.Muted, AddTransactionColors.PlainWeight, lineHeight = 16.5f)
        Column {
            // برچسب `span` درون‌خطی در خط ۲۲٫۵ (`label` با `text-base`)؛ ورودی بی فاصله زیر آن.
            Box(Modifier.fillMaxWidth().height(22.5.dp), contentAlignment = Alignment.CenterStart) {
                WebText("مبلغ برگشتی", 11.25f, AddTransactionColors.Soft, FontWeight.Bold, lineHeight = 15f)
            }
            Box(
                Modifier.fillMaxWidth().height(46.3.dp).panel(p.RefundInput, p.RefundInputBorder, 11.25.dp).tap(onClick = actions.onRefundAmount)
                    .semantics { contentDescription = "مبلغ برگشتی" }.padding(horizontal = 12.25.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (c.amountText.isEmpty()) {
                    WebText("مبلغ برگشتی را وارد کنید", 14f, AddTransactionColors.Faint, FontWeight.Black, lineHeight = 21.78f)
                } else {
                    WebText(c.amountText, 14f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 21.78f)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText("مانده قابل برگشت", 11.25f, AddTransactionColors.Muted, AddTransactionColors.PlainWeight, lineHeight = 15f, modifier = Modifier.weight(1f))
            WebText(c.remainingText, 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
        }
        // «مسیر حساب‌ها» (`bT` route): «دریافت از: ↩️ برگشت وجه» و «به حساب: حساب پرداخت اصلی» با برچسب بالای دکمه (دکمه‌ها غیرفعال).
        Column(Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(16.dp)) {
            Row(Modifier.padding(bottom = 13.125.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                LucideIcon(Lucide.Route, 16.dp, AddTransactionColors.AttachIcon)
                WebText("مسیر حساب‌ها", 11.25f, AddTransactionColors.MoreText, AddTransactionColors.LabelWeight, lineHeight = 15f)
            }
            StaticRoute("دریافت از:", "↩️", "برگشت وجه")
            Box(Modifier.height(13.125.dp))
            StaticRoute("به حساب:", c.accountPicture, c.accountName)
        }
        Column(Modifier.padding(bottom = 8.5.dp)) {
            WebText("شرح / توضیحات", 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f)
            Box(Modifier.height(5.625.dp))
            val style = webStyle(14f, AddTransactionColors.Soft, lineHeight = 20f)
            BasicTextField(
                value = c.description,
                onValueChange = actions.onRefundDescription,
                textStyle = style,
                cursorBrush = SolidColor(AddTransactionColors.Title),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().heightIn(min = 64.5.dp).panel(p.RowBg, p.FieldBorder, 11.25.dp).padding(12.25.dp)) {
                        if (c.description.isEmpty()) Text("توضیحاتی درباره این پرداخت یا دریافت بنویسید...", style = style.copy(color = AddTransactionColors.Faint))
                        inner()
                    }
                },
            )
        }
        c.error?.let { Text(it, Modifier.webLineBox(12f, 16f), style = webStyle(12f, p.Rose, lineHeight = 16f)) }
        Box(
            Modifier.fillMaxWidth().height(41.25.dp).clip(RoundedCornerShape(11.25.dp)).background(p.EmeraldSolid).tap(onClick = actions.onSaveRefund),
            contentAlignment = Alignment.Center,
        ) { WebText("ثبت برگشت وجه", 13.125f, p.OnEmerald, FontWeight.Black, lineHeight = 18.75f) }
    }
}

/** گروه برچسب بالای دکمهٔ حساب (`label.block mb-1.5` + `button p-3 gap-3`). */
@Composable
private fun StaticRoute(label: String, icon: String?, value: String) {
    Column(Modifier.fillMaxWidth()) {
        WebText(label, 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f)
        Box(Modifier.height(5.625.dp))
        Row(
            Modifier.fillMaxWidth().panel(AddTransactionColors.FieldBg, AddTransactionColors.InputBorder, 11.25.dp).padding(12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            icon?.takeIf { it.isNotEmpty() }?.let { WebText(it, 16.875f, AddTransactionColors.Title, lineHeight = 26.25f) }
            WebText(value, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
        }
    }
}

// ——— پیوست ———

/** data URL تصویر ⇒ بیت‌مپ (null اگر خوانا نیست). */
@Composable
private fun rememberDataUrlBitmap(dataUrl: String?): ImageBitmap? = remember(dataUrl) {
    dataUrl?.let { url ->
        runCatching {
            val bytes = Base64.decode(url.substringAfter(','), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
}

/** «تصویر فیش / سند پیوست»: «انتخاب تصویر» یا نام پیوست با سطل، و ردیف پیش‌نمایش. */
@Composable
internal fun AttachmentSection(att: AttachmentUi, themeRaw: String?, actions: DocumentFormActions, locked: Boolean, cheque: Boolean = false) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    Column(
        Modifier.fillMaxWidth().panel(AddTransactionColors.AttachBg, AddTransactionColors.DateBorder, 15.dp).padding(horizontal = 14.125.dp, vertical = 14.125.dp),
        verticalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 28.3.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                // C-4b: فرم چک «تصویر چک» با نماد تصویر (`zt ? _1 : …`).
                LucideIcon(if (cheque) Lucide.Image else Lucide.Paperclip, 18.dp, AddTransactionColors.AttachIcon)
                WebText(if (cheque) "تصویر چک" else "تصویر فیش / سند پیوست", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
            }
            if (att.label.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    WebText(att.label, 11.25f, p.Emerald, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.widthIn(max = 105.dp), overflow = TextOverflow.Ellipsis)
                    Box(
                        Modifier.size(23.dp).clip(RoundedCornerShape(7.5.dp)).tap(!locked, actions.onRemoveAttachment).semantics { contentDescription = "حذف تصویر" },
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon(Lucide.Trash2, 15.dp, AddTransactionColors.Muted) }
                }
            } else {
                Row(
                    Modifier.height(28.3.dp).panel(AddTransactionColors.AttachButtonBg, AddTransactionColors.DateBorder, 11.25.dp).tap(!locked, actions.onPickAttachment)
                        .padding(horizontal = 12.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                ) {
                    LucideIcon(if (cheque) Lucide.Image else Lucide.Paperclip, 14.dp, AddTransactionColors.AttachIcon)
                    WebText("انتخاب تصویر", 11.25f, AddTransactionColors.AttachButtonText, AddTransactionColors.LabelWeight, lineHeight = 15f)
                }
            }
        }
        if (att.preview != null) {
            val bitmap = rememberDataUrlBitmap(att.preview)
            Row(
                Modifier.fillMaxWidth().panel(p.RowBg, AddTransactionColors.DateBorder, 11.25.dp).padding(8.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.25.dp),
            ) {
                Box(
                    Modifier.size(54.dp).panel(p.RowBg, p.FieldBorder, 7.5.dp).tap { actions.onViewer(true) }
                        .semantics { contentDescription = "مشاهده تصویر در اندازه واقعی" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else LucideIcon(Lucide.Image, 18.dp, AddTransactionColors.Muted)
                }
                Column(Modifier.weight(1f).tap { actions.onViewer(true) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                        WebText(att.label.ifEmpty { "تصویر پیوست" }, 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                        LucideIcon(Lucide.Eye, 12.dp, AddTransactionColors.Muted)
                    }
                    WebText("برای مشاهده تصویر بزرگ کلیک کنید", 10f, p.Emerald, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp))
                }
                Box(
                    Modifier.panel(p.RoseButtonBg, p.RoseButtonBorder, 7.5.dp).tap(!locked, actions.onRemoveAttachment).padding(horizontal = 10.375.dp, vertical = 4.75.dp),
                ) { WebText("حذف", 11.25f, p.RoseText, FontWeight.Bold, lineHeight = 15f) }
            }
        }
    }
}

/** نمای تمام‌صفحهٔ تصویر پیوست (`ie && Pe`). */
@Composable
internal fun AttachmentViewer(att: AttachmentUi, themeRaw: String?, onClose: () -> Unit) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    val bitmap = rememberDataUrlBitmap(att.preview)
    Box(Modifier.fillMaxSize().background(p.ViewerScrim).tap(onClick = onClose).padding(11.25.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().panel(AddTransactionColors.InputBg, AddTransactionColors.PanelBorder, 15.dp).tap {}) {
            Row(Modifier.fillMaxWidth().background(p.ViewerHeader).padding(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    LucideIcon(Lucide.Image, 16.dp, p.AmberIcon)
                    WebText(att.label.ifEmpty { "فیش پیوست تراکنش" }, 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(30.dp).tap(onClick = onClose).semantics { contentDescription = "بستن پیش‌نمایش" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 18.dp, AddTransactionColors.Muted)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Box(Modifier.fillMaxWidth().heightIn(min = 206.dp, max = 560.dp).padding(11.25.dp), contentAlignment = Alignment.Center) {
                if (bitmap != null) Image(bitmap, att.label, Modifier.clip(RoundedCornerShape(11.25.dp)), contentScale = ContentScale.Fit)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Row(Modifier.fillMaxWidth().padding(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("تصویر بارگذاری شده در سند جاری", 11f, AddTransactionColors.Muted, lineHeight = 16.5f, modifier = Modifier.weight(1f))
                Box(Modifier.panel(AddTransactionColors.ButtonBg, AddTransactionColors.ButtonBg, 11.25.dp).tap(onClick = onClose).padding(horizontal = 15.dp, vertical = 5.625.dp)) {
                    WebText("بستن", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

// ——— گزینه‌ها و امکانات بیشتر ———

@Composable
internal fun MoreOptionsSection(more: MoreOptionsUi, themeRaw: String?, actions: DocumentFormActions, locked: Boolean) {
    val p = DocumentFormPalette.forTheme(themeRaw)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().height(41.5.dp).panel(AddTransactionColors.MoreBg, AddTransactionColors.PanelBorder, 15.dp)
                .tap(!locked, actions.onToggleMore).padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LucideIcon(Lucide.SlidersHorizontal, 16.dp, AddTransactionColors.AttachIcon)
                WebText("گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)", 11.25f, AddTransactionColors.MoreText, AddTransactionColors.LabelWeight, lineHeight = 15f)
            }
            LucideIcon(if (more.open) Lucide.ChevronUp else Lucide.ChevronDown, 17.dp, if (more.open) AddTransactionColors.AttachIcon else AddTransactionColors.Soft)
        }
        // بخش باز با حاشیهٔ ۱۵ زیر دکمه (`space-y-4` فرم)؛ درون آن `space-y-3`.
        if (more.open) Column(Modifier.padding(top = 15.dp), verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
            Row(
                Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, p.EmeraldSoftBorder, 15.dp).padding(12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    LucideIcon(Lucide.SlidersHorizontal, 18.dp, AddTransactionColors.AttachIcon)
                    Column {
                        WebText("همیشه در حالت گزینه‌های بیشتر نمایش داده شود", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
                        WebText("فرم ثبت همیشه با فیلدها و امکانات پیشرفته باز خواهد ماند", 10f, AddTransactionColors.Muted, lineHeight = 15f)
                    }
                }
                Toggle(more.alwaysOpen, actions.onToggleAlwaysOpen)
            }
            OptionPicker("انتساب به پروژه", Lucide.FolderKanban, AddTransactionColors.Muted, more.project, "بدون پروژه") { actions.onOptionSheet("project") }
            OptionPicker("عضو خانواده", Lucide.Users, p.AmberIcon, more.member, "بدون انتساب (مشترک)") { actions.onOptionSheet("member") }
            Column(
                Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(12.25.dp),
                verticalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                        LucideIcon(Lucide.Zap, 18.dp, p.AmberIcon)
                        Column {
                            WebText("ذخیره به عنوان میانبر در داشبورد", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
                            WebText("دسترسی سریع برای تکرار در آینده", 10f, AddTransactionColors.Muted, lineHeight = 15f)
                        }
                    }
                    Toggle(more.shortcutOn, actions.onToggleShortcut)
                }
                if (more.shortcutOn) {
                    Column {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(AddTransactionColors.FeeDivider))
                        Box(Modifier.padding(top = 7.5.dp)) {
                            LineInput(more.shortcutName, "نام میانبر (مثلاً خرید نان یا تسویه مرکب)", actions.onShortcutName, AddTransactionColors.InputBg, AddTransactionColors.FeeInputBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionPicker(label: String, icon: Lucide, iconColor: Color, value: String, empty: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
        OptionalLabel(label)
        Row(
            Modifier.fillMaxWidth().height(37.dp).panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 11.25.dp).tap(onClick = onClick).padding(horizontal = 10.375.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.375.dp),
        ) {
            LucideIcon(icon, 16.dp, iconColor)
            if (value.isNotEmpty()) {
                WebText(value, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
            } else {
                WebText(empty, 11.25f, AddTransactionColors.Faint, lineHeight = 15f, modifier = Modifier.weight(1f))
            }
            LucideIcon(Lucide.ChevronLeft, 16.dp, AddTransactionColors.Faint)
        }
    }
}

/** برگهٔ «انتخاب پروژه» / «انتخاب عضو خانواده» (پایین صفحه، `rounded-3xl`). */
@Composable
internal fun OptionSheet(more: MoreOptionsUi, themeRaw: String?, actions: DocumentFormActions) {
    val sheet = more.sheet ?: return
    val p = DocumentFormPalette.forTheme(themeRaw)
    val project = sheet == "project"
    val items = if (project) more.projects else more.members
    val selected = if (project) more.project else more.member
    // `hesabno-catalog-picker-overlay` (087): برگه وسط صفحه (`align-items: center`)، `max-w-sm`؛ فهرست خالی «هنوز … تعریف نشده است.».
    Box(Modifier.fillMaxSize().background(p.Scrim).tap { actions.onOptionSheet(null) }.padding(15.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().panel(p.Sheet, p.SheetBorder, 22.5.dp).tap {}.padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            Column {
                Row(Modifier.fillMaxWidth().padding(bottom = 11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        if (!project) LucideIcon(Lucide.Users, 16.dp, p.AmberIcon)
                        WebText(if (project) "انتخاب پروژه" else "انتخاب عضو خانواده", 13.125f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 18.75f)
                    }
                    Box(Modifier.size(25.5.dp).tap { actions.onOptionSheet(null) }.semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.X, 18.dp, AddTransactionColors.Muted)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(AddTransactionColors.PanelBorder))
            }
            Column(
                Modifier.fillMaxWidth().heightIn(max = 210.dp).panel(p.ListBg, p.ListBorder, 15.dp).padding(p.ListPadding.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OptionRow(if (project) "بدون پروژه" else "بدون انتساب (مشترک)", selected.isEmpty(), plain = true, p) { actions.onChooseOption("") }
                items.forEach { name ->
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.OptionDivider))
                    OptionRow(name, selected == name, plain = false, p) { actions.onChooseOption(name) }
                }
                if (items.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.OptionDivider))
                    Box(
                        Modifier.fillMaxWidth().background(p.EmptyBg).border(1.dp, p.EmptyBorder).padding(horizontal = 13.5.dp, vertical = 16.5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (project) "هنوز پروژه‌ای تعریف نشده است." else "هنوز عضو خانواده‌ای تعریف نشده است.",
                            Modifier.webLineBox(11.25f, 20.25f),
                            style = webStyle(11.25f, p.EmptyText, lineHeight = 20.25f).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(text: String, selected: Boolean, plain: Boolean, p: DocumentFormPalette, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(p.OptionRowBg).tap(onClick = onClick).padding(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText(
            text, 11.25f, if (plain) AddTransactionColors.Muted else AddTransactionColors.Label, if (plain) AddTransactionColors.PlainWeight else FontWeight.Bold,
            lineHeight = 15f, modifier = Modifier.weight(1f),
        )
        if (selected) LucideIcon(Lucide.Check, 16.dp, AddTransactionColors.AttachIcon)
    }
}

/** ثبت سند اصلاحی: دکمهٔ ثبت کهربایی (`bg-amber-500 text-stone-950`). */
internal fun amberSubmitColors(themeRaw: String?): Pair<Color, Color> = DocumentFormPalette.forTheme(themeRaw).let { it.AmberSolid to it.OnAmber }
