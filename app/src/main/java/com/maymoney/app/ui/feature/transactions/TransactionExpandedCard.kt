package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * بخش پایین کارت بازشده (`ie && (...)` در `R9`، فاز C برش C-1b) با ابعاد computed مرجع موبایل (`rem` = ۱۵px؛ padding جعبه‌های
 * حاشیه‌دار یک dp بیشتر): خط جداکننده (`mt-2.5 pt-2 border-t`)، ردیف «از/به»، جعبهٔ «شماره سند / روش / کارمزد»، شرح، ردیف‌های
 * مرکب، پیوست، سطرهای عطف/اصلاح، بخش چک و دکمه‌های «ویرایش»، «اصلاحی / برگشت وجه» (یا «سند اصلاحی #N») و «حذف» (یا «لغو …»).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransactionExpandedDetails(card: TransactionCardUi, actions: TransactionCardActions) {
    val p = LocalTransactionCardPalette.current
    Column(Modifier.padding(top = 9.375.dp).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.DetailsRule))
        Column(Modifier.padding(top = 7.5.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
            if (card.flowFrom != null && card.flowTo != null) FlowBox(card)
            MetaBox(card)
            card.description?.let { DescriptionBox(it) }
            if (card.compound) {
                card.legsFromLabel?.let { LegsBox(it, card.legsFrom) }
                card.legsToLabel?.let { LegsBox(it, card.legsTo) }
            }
            card.attachmentLabel?.let { AttachmentRow(it) { actions.onUnwired("attachment") } }
            if (card.reversalNote != null || card.correctedNote != null || card.check != null) {
                // `space-y-1.5 pt-0.5`.
                Column(Modifier.padding(top = 1.875.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    card.reversalNote?.let { NoteRow(it, p.ReversalNote, Lucide.RotateCcw, actions) }
                    card.correctedNote?.let { NoteRow(it, p.CorrectedNote, Lucide.CircleAlert, actions) }
                    card.check?.let { CheckBox(it, card.position, actions) }
                }
            }
            ActionsRow(card, actions)
        }
    }
}

/** متن یک‌خطی با جعبهٔ سطر CSS و advanceهای WebView. */
@Composable
internal fun CardText(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(
        amountText,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            fontWeight = weight,
            color = amountColor,
            textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

private fun Modifier.boxed(bg: Color, border: Color, radius: Float): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape).background(bg).border(1.dp, border, shape)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowBox(card: TransactionCardUi) {
    val p = LocalTransactionCardPalette.current
    fun tone(t: String) = when (t) {
        "income" -> p.IncomeName
        "expense" -> p.ExpenseName
        else -> p.Name
    }
    FlowRow(
        Modifier.fillMaxWidth().boxed(p.FlowBg, p.FlowBorder, 7.5f).padding(horizontal = 10.375.dp, vertical = 4.75.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CardText("از:", 9f, p.Label, p.LabelWeight, 13.5f, Modifier.align(Alignment.CenterVertically))
        FlowName(card.flowFrom.orEmpty(), tone(card.fromTone), card.bankMarks[card.flowFrom], Modifier.align(Alignment.CenterVertically))
        if (card.flowTransfer) {
            CardText("←", 11f, p.TransferArrow, FontWeight.Bold, 16.5f, Modifier.align(Alignment.CenterVertically))
        } else {
            CardText("|", 10f, p.Pipe, p.LabelWeight, 15f, Modifier.align(Alignment.CenterVertically))
        }
        CardText("به:", 9f, p.Label, p.LabelWeight, 13.5f, Modifier.align(Alignment.CenterVertically))
        FlowName(card.flowTo.orEmpty(), tone(card.toTone), card.bankMarks[card.flowTo], Modifier.align(Alignment.CenterVertically))
    }
}

/** نام ردیف «از/به» (`font-semibold`) با لوگوی «بانک X» اسکریپت 069 (۱۸×۱۸، `rounded 6`، فاصلهٔ ۴ تا متن). */
@Composable
private fun FlowName(name: String, color: Color, logo: ByteArray?, modifier: Modifier) {
    val p = LocalTransactionCardPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (logo != null) {
            val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
            Box(Modifier.size(18.dp).boxed(p.BankMarkBg, p.BankMarkBorder, 6f), contentAlignment = Alignment.Center) {
                if (bitmap != null) Image(bitmap, name, Modifier.size(12.dp), contentScale = ContentScale.Fit)
            }
            Spacer(Modifier.width(4.dp))
        }
        CardText(name, 10f, color, FontWeight.SemiBold, 15f)
    }
}

@Composable
private fun MetaChip(text: String, colors: ChipColors) {
    Box(Modifier.boxed(colors.background, colors.border ?: Color.Transparent, 3.75f).padding(horizontal = 6.625.dp)) {
        CardText(text, 9.5f, colors.text, colors.weight, 14.25f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaBox(card: TransactionCardUi) {
    val p = LocalTransactionCardPalette.current
    val method = when (card.methodKey) {
        "check" -> p.MethodCheck
        "cash" -> p.MethodCash
        else -> p.MethodBank
    }
    FlowRow(
        Modifier.fillMaxWidth().boxed(p.MetaBg, p.MetaBorder, 7.5f).padding(horizontal = 10.375.dp, vertical = 6.625.dp),
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
        verticalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        Row(Modifier.align(Alignment.CenterVertically), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            CardText("شماره سند:", 9.5f, p.Label, p.LabelWeight, 14.25f)
            CardText(card.documentNumber, 11f, p.DocNumber, FontWeight.Bold, 16.5f)
        }
        Row(Modifier.align(Alignment.CenterVertically), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            CardText("روش:", 9.5f, p.Label, p.LabelWeight, 14.25f)
            MetaChip(card.methodLabel, method)
        }
        card.feeText?.let {
            Row(Modifier.align(Alignment.CenterVertically), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                CardText("کارمزد:", 9.5f, p.Label, p.LabelWeight, 14.25f)
                MetaChip(it, p.Fee)
            }
        }
        card.project?.let { MetaLine(Lucide.FolderKanban, "پروژه:", it, Modifier.align(Alignment.CenterVertically)) }
        card.member?.let { MetaLine(Lucide.Users, "عضو خانواده:", it, Modifier.align(Alignment.CenterVertically)) }
        if (card.compound) {
            Row(
                Modifier.align(Alignment.CenterVertically).boxed(p.Compound.background, p.Compound.border ?: Color.Transparent, 3.75f).padding(horizontal = 6.625.dp),
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Layers, 9.dp, p.Compound.text)
                CardText("سند مرکب", 8.5f, p.Compound.text, FontWeight.Bold, 12.75f)
            }
        }
    }
}

@Composable
private fun MetaLine(icon: Lucide, label: String, value: String, modifier: Modifier) {
    val p = LocalTransactionCardPalette.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(icon, 10.dp, p.Label)
        CardText(label, 9.5f, p.Label, p.LabelWeight, 14.25f)
        CardText(value, 10f, p.MetaValue, FontWeight.Medium, 15f)
    }
}

@Composable
private fun DescriptionBox(text: String) {
    val p = LocalTransactionCardPalette.current
    Column(Modifier.fillMaxWidth().boxed(p.NoteBg, p.NoteBorder, 7.5f).padding(horizontal = 10.375.dp, vertical = 6.625.dp)) {
        CardText("توضیحات و شرح:", 9.5f, p.Label, FontWeight.Medium, 14.25f, Modifier.padding(bottom = 1.875.dp))
        CardText(
            text, 10.5f, p.NoteText, FontWeight.Normal, 17.06f,
            Modifier.fillMaxWidth().boxed(p.NoteInnerBg, p.NoteBorder, 3.75f).padding(6.625.dp), maxLines = 20,
        )
    }
}

@Composable
private fun LegsBox(label: String, legs: List<TransactionLegUi>) {
    val p = LocalTransactionCardPalette.current
    Column(Modifier.fillMaxWidth().boxed(p.NoteBg, p.FlowBorder, 7.5f).padding(horizontal = 10.375.dp, vertical = 6.625.dp)) {
        CardText(label, 9.5f, p.Label, FontWeight.Bold, 14.25f, Modifier.padding(bottom = 3.75.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.MetaBorder))
        Spacer(Modifier.height(3.75.dp))
        if (legs.isEmpty()) {
            CardText("مشخص نشده", 9f, p.Label, FontWeight.Normal, 13.5f)
        } else {
            legs.forEach { leg ->
                Row(Modifier.fillMaxWidth().padding(vertical = 1.875.dp), verticalAlignment = Alignment.CenterVertically) {
                    CardText(leg.account, 10f, p.Name, FontWeight.Normal, 15f, Modifier.weight(1f))
                    Spacer(Modifier.width(5.625.dp))
                    CardText(leg.amountText, 9.5f, p.NoteText, FontWeight.Bold, 14.25f)
                }
            }
        }
    }
}

@Composable
private fun AttachmentRow(label: String, onOpen: () -> Unit) {
    val p = LocalTransactionCardPalette.current
    Row(
        Modifier.fillMaxWidth().boxed(p.NoteBg, p.NoteBorder, 11.25f).clickable(onClick = onOpen).padding(horizontal = 12.25.dp, vertical = 8.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.Paperclip, 13.dp, p.Attachment)
        Spacer(Modifier.width(7.5.dp))
        CardText("پیوست:", 10f, p.Label, FontWeight.Normal, 15f)
        Spacer(Modifier.width(7.5.dp))
        CardText(label, 11f, p.Name, FontWeight.Medium, 16.5f, Modifier.weight(1f))
        CardText("مشاهده عکس", 10f, p.Attachment, FontWeight.Bold, 15f)
    }
}

/** سطر `data-hesabno-footnote-kind` (202/235): متن ۱۰/۱۳٫۳ با نشانهٔ ۱۱ و دکمهٔ «مشاهده … ↗» ۲۰px. */
@Composable
private fun NoteRow(note: TransactionCardNoteUi, colors: ChipColors, icon: Lucide, actions: TransactionCardActions) {
    val p = LocalTransactionCardPalette.current
    Row(
        Modifier.fillMaxWidth().boxed(colors.background, colors.border ?: Color.Transparent, 6f).padding(horizontal = 10.375.dp, vertical = 6.625.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(icon, 11.dp, colors.text)
            CardText(note.text, 10f, colors.text, p.NoteTextWeight, 13.33f)
        }
        if (note.button != null && note.targetPosition != null) {
            Box(
                Modifier.height(20.dp).clip(RoundedCornerShape(6.dp)).background(colors.background)
                    .clickable { actions.onFocus(note.targetPosition) }.padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) { CardText(note.button, 9f, colors.text, colors.weight, 9f) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckBox(check: TransactionCheckUi, position: Int, actions: TransactionCardActions) {
    val p = LocalTransactionCardPalette.current
    val status = p.checkStatus(check.status)
    Column(Modifier.fillMaxWidth().boxed(p.CheckBg, p.CheckBorder, 11.25f).padding(12.25.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 9.375.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.FileCheck2, 14.dp, p.CheckIcon)
                CardText("مشخصات چک صیادی", 11.25f, p.CheckTitle, FontWeight.Bold, 15f)
            }
            Box(Modifier.boxed(status.background, status.border ?: Color.Transparent, 999f).padding(horizontal = 8.5.dp, vertical = 2.875.dp)) {
                CardText(check.statusLabel, 10f, status.text, FontWeight.Bold, 13.33f)
            }
        }
        Column(Modifier.fillMaxWidth().boxed(p.CheckGridBg, p.CheckGridBorder, 7.5f).padding(10.375.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                CheckCell("شماره چک:", check.number, p.CheckBank, Modifier.weight(1f))
                CheckCell("تاریخ سررسید:", check.dueDate, p.CheckDue, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                CheckCell("بانک صادرکننده:", check.bank, p.CheckBank, Modifier.weight(1f))
                CheckCell(check.linkedLabel, check.linked, p.CheckLinked, Modifier.weight(1f))
            }
            check.sayadi?.let {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CardText("شناسه ۱۶ رقمی صیادی:", 10f, p.Label, p.LabelWeight, 13.33f, Modifier.weight(1f))
                    CardText(it, 11f, p.NoteText, FontWeight.Normal, 14.67f)
                }
            }
        }
        // فاز C (C-4): دکمه‌های وضعیت چک به پنجره‌های کنش چک (ChequesViewModel) می‌روند.
        Column(Modifier.padding(top = 13.125.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                check.passLabel?.let { CheckAction(it, Lucide.CircleCheck, p.CheckPass, FontWeight.Bold, 9.375f, 7.5f) { actions.onCheckPass(position) } }
                if (check.canBounce) CheckAction("برگشت زدن", null, p.CheckBounce, FontWeight.ExtraBold, 7.5f, 9f) { actions.onCheckReturn(position) }
                if (check.canReset) CheckAction(check.resetLabel, Lucide.RotateCcw, p.CheckBounce, FontWeight.Bold, 7.5f, 7.5f) { actions.onCheckResume(position) }
            }
            Row(
                Modifier.clickable { actions.onOpenCheques() }.padding(end = 3.75.dp),
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CardText("مشاهده در بخش چک‌ها", 10f, p.CheckOpen, FontWeight.Bold, 13.33f)
                LucideIcon(Lucide.ExternalLink, 11.dp, p.CheckOpenIcon)
            }
        }
    }
}

@Composable
private fun CheckCell(label: String, value: String, color: Color, modifier: Modifier) {
    val p = LocalTransactionCardPalette.current
    Column(modifier) {
        CardText(label, 10f, p.Label, p.LabelWeight, 13.33f)
        CardText(value, 11f, color, FontWeight.Bold, 14.67f)
    }
}

@Composable
private fun CheckAction(label: String, icon: Lucide?, colors: ActionColors, weight: FontWeight, paddingH: Float, radius: Float, onClick: () -> Unit) {
    val p = LocalTransactionCardPalette.current
    Row(
        Modifier.height(22.8.dp).boxed(colors.background, colors.border, radius).clickable(onClick = onClick).padding(horizontal = (paddingH + 1f).dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) LucideIcon(icon, 12.dp, colors.icon)
        CardText(label, 10f, colors.text, if (p.isLight) FontWeight.Medium else weight, 13.33f)
    }
}

/**
 * ردیف دکمه‌ها (`pt-2 border-t flex-wrap justify-end gap-1.5`): «ویرایش» (`px-2.5`)، دکمهٔ میانی و «حذف»/«لغو …» (`px-2`)؛ دکمهٔ
 * قفل 201 نیمه‌شفاف (`opacity: .5`) است و لمس آن پنجرهٔ قفل را نشان می‌دهد.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionsRow(card: TransactionCardUi, actions: TransactionCardActions) {
    val p = LocalTransactionCardPalette.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.ActionsRule))
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 7.5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            ActionButton("ویرایش", Lucide.PenLine, p.Edit, p.ActionWeight, 9.375f, 9f, card.locked) { actions.onEdit(card.position) }
            when {
                card.linkedLabel != null -> ActionButton(card.linkedLabel, Lucide.RotateCcw, p.Linked, p.LinkedWeight, 9.375f, 7.5f, false) {
                    card.linkedPosition?.let(actions.onFocus)
                }
                card.correctionLabel != null -> ActionButton(card.correctionLabel, Lucide.RotateCcw, p.Correction, p.ActionWeight, 9.375f, 9f, false) {
                    actions.onCorrection(card.position)
                }
            }
            if (card.cancel) {
                // 201: «لغو …» با رنگ‌های دکمهٔ اصلاحی و نشانهٔ سطل.
                ActionButton(card.deleteLabel, Lucide.Trash2, p.Correction.copy(icon = p.Delete.icon), p.ActionWeight, 7.5f, 9f, card.locked) { actions.onDelete(card.position) }
            } else {
                ActionButton(card.deleteLabel, Lucide.Trash2, p.Delete, p.ActionWeight, 7.5f, 9f, card.locked) { actions.onDelete(card.position) }
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: Lucide,
    colors: ActionColors,
    weight: FontWeight,
    paddingH: Float,
    radius: Float,
    locked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.height(26.dp).alpha(if (locked) 0.5f else 1f).boxed(colors.background, colors.border, radius)
            .clickable(onClick = onClick).padding(horizontal = (paddingH + 1f).dp).semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 12.dp, colors.icon)
        CardText(label, 11f, colors.text, weight, 16.5f)
    }
}
