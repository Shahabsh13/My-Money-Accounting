package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.LinkedCancelDialog
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * پنجره‌های وسط‌صفحهٔ فهرست تراکنش‌ها و فرم ثبت (فاز C، C-1b) با computed style مرجع موبایل WebView
 * (`tools/reference-capture/screens/transactions-actions.cjs`: `tx-delete-dialog`، `tx-cancel-dialog`، `tx-locked-notice`،
 * `tx-edit-delete`؛ تیره/روشن). پس‌زمینه برای همه `bg-stone-950/80` پس از بازنویسی تم (تیره ‎rgba(2,8,23,.45)‎، روشن
 * ‎rgba(15,23,42,.6)‎) با `p-4`. لمس پس‌زمینه یا × فقط می‌بندد.
 */

private fun dialogStyle(size: Float, color: Color, weight: FontWeight, lineHeight: Float) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
)

@Composable
private fun DialogText(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    // یک‌خطی: جعبهٔ سطر CSS (`webLineBox`) مثل بقیهٔ صفحه‌های سنجیده؛ چندخطی: line-height همان CSS.
    val box = if (maxLines == 1) modifier.webLineBox(size, lineHeight) else modifier
    Text(amountText, modifier = box, maxLines = maxLines, softWrap = maxLines != 1, overflow = TextOverflow.Ellipsis, style = dialogStyle(size, amountColor, weight, lineHeight))
}

/** پس‌زمینهٔ تمام‌صفحه با پنل وسط؛ راست‌به‌چپ و بی بزرگ‌نمایی متن سیستم (مثل بقیهٔ صفحه‌های بومی). */
@Composable
internal fun ActionOverlay(scrim: Color, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        // نمونهٔ حرکت (بند ۲، مالک ۲۰۲۶-۱۲-۳۰): پرده نرم پدیدار می‌شود و پنجره با فنر از کمی پایین‌تر بالا می‌آید؛ در MotionSheetHost
        // هنگام بسته شدن برعکس. لمس پرده مثل قبل فقط می‌بندد.
        val closing = com.maymoney.app.ui.motion.LocalSheetClosing.current
        val appear = remember { androidx.compose.animation.core.Animatable(0f) }
        androidx.compose.runtime.LaunchedEffect(closing) { appear.animateTo(if (closing) 0f else 1f, com.maymoney.app.ui.motion.Motion.sheet()) }
        Box(
            Modifier.fillMaxSize().drawBehind { drawRect(scrim, alpha = appear.value.coerceIn(0f, 1f)) }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .padding(15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.graphicsLayer {
                    val shown = appear.value.coerceIn(0f, 1f)
                    translationY = (1f - appear.value).coerceAtLeast(0f) * 56.dp.toPx()
                    alpha = shown
                    scaleX = 0.96f + 0.04f * shown
                    scaleY = 0.96f + 0.04f * shown
                },
            ) { content() }
        }
    }
}

private fun Modifier.panel(bg: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(bg).border(1.dp, border, shape)
}

/** جذب لمس پنل تا به پس‌زمینه نرسد (`stopPropagation`). */
@Composable
private fun Modifier.swallow(): Modifier = clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}

/** سرِ پنجرهٔ حذف: جعبهٔ سطل ۳۷٫۵، عنوان ۱۳٫۱۲۵/۹۰۰، زیرعنوان ۱۱ و × ۲۵٫۵. */
@Composable
private fun DeleteHeader(p: TransactionCardPalette, title: String, subtitle: String, onDismiss: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(37.5.dp).panel(p.DialogIconBg, p.DialogIconBorder, 11.25.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.Trash2, 20.dp, p.DialogIcon)
        }
        Column(Modifier.weight(1f)) {
            DialogText(title, 13.125f, p.DialogTitle, FontWeight.Black, 18.75f, maxLines = 1)
            DialogText(subtitle, 11f, p.DialogMuted, p.DialogMutedWeight, 16.5f, Modifier.padding(top = 1.875.dp), maxLines = 1)
        }
        Box(
            Modifier.padding(top = 6.dp).clip(RoundedCornerShape(7.5.dp)).clickable(onClick = onDismiss).padding(3.75.dp)
                .semantics { contentDescription = "بستن" },
        ) { LucideIcon(Lucide.X, 18.dp, p.DialogMuted) }
    }
}

/** دکمهٔ «بله، حذف شود» (`grow py-2.5 rounded-xl bg-rose-600`). */
@Composable
private fun ConfirmButton(p: TransactionCardPalette, label: String, color: Color, icon: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(11.25.dp)).background(color).clickable(onClick = onClick).padding(vertical = 9.375.dp)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon) LucideIcon(Lucide.Trash2, 15.dp, Color.White)
        DialogText(label, 11.25f, Color.White, if (icon) p.ConfirmTextWeight else FontWeight.Bold, 15f, maxLines = 1)
    }
}

@Composable
private fun SecondaryButton(label: String, bg: Color, text: Color, onClick: () -> Unit) {
    Box(
        Modifier.appButtonTonal(text, RoundedCornerShape(11.25.dp)).clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 9.375.dp)
            .semantics { contentDescription = label },
    ) { DialogText(label, 11.25f, text, FontWeight.Bold, 15f, maxLines = 1) }
}

/**
 * پنجرهٔ «حذف سند شماره #N» کارت فهرست (`P(A)` در `R9`): خلاصهٔ «مبلغ سند / تاریخ سند»، هشدار `text-rose-300/90` و «بله، حذف شود» /
 * «انصراف» (مرجع `tx-delete-dialog`).
 */
@Composable
fun TransactionListDeleteDialog(ui: TransactionListDeleteUi, palette: TransactionCardPalette, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val p = palette
    ActionOverlay(p.Scrim, onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.DialogBg).swallow().padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            DeleteHeader(p, ui.title, ui.subtitle, onDismiss)
            Column(
                Modifier.fillMaxWidth().panel(p.DialogBoxBg, p.DialogBoxBorder, 11.25.dp).padding(12.25.dp),
                verticalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DialogText("مبلغ سند:", 11f, p.DialogMuted, p.DialogMutedWeight, 14.67f, Modifier.weight(1f), maxLines = 1)
                    DialogText(ui.amountText, 11.25f, p.DialogAmount, FontWeight.Bold, 15f, maxLines = 1)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DialogText("تاریخ سند:", 11f, p.DialogMuted, p.DialogMutedWeight, 14.67f, Modifier.weight(1f), maxLines = 1)
                    DialogText(ui.dateText, 11f, p.DialogDate, FontWeight.Normal, 14.67f, maxLines = 1)
                }
            }
            DialogText(
                "آیا از حذف این سند اطمینان دارید؟ این عملیات مانده حساب‌ها را به‌روزرسانی خواهد کرد.",
                11.25f, p.DialogWarning, p.DialogWarningWeight, 18.28f,
            )
            Row(Modifier.padding(top = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                ConfirmButton(p, "بله، حذف شود", p.Confirm, icon = true, modifier = Modifier.weight(1f), onClick = onConfirm)
                SecondaryButton("انصراف", p.CancelBg, p.CancelText, onDismiss)
            }
        }
    }
}

/**
 * پنجرهٔ سطل سربرگ فرم ویرایش (`data-hesabno-delete-confirm`، مرجع `tx-edit-delete`): «حذف سند شماره #N»، شرح، «بله، حذف شود» /
 * «بازگشت به فرم».
 */
@Composable
fun FormDeleteConfirmDialog(title: String, subtitle: String, palette: TransactionCardPalette, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val p = palette
    ActionOverlay(p.Scrim, onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.FormDialogBg).swallow().padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            DeleteHeader(p, title, subtitle, onDismiss)
            DialogText(
                "با تأیید، این سند به‌طور کامل حذف می‌شود و مانده حساب‌های مرتبط به‌روزرسانی خواهد شد.",
                11.25f, p.DialogText, p.DialogTextWeight, 15f,
            )
            Row(Modifier.padding(top = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                // نمونهٔ دکمه‌ها (مالک ۲۰۲۶-۱۲-۳۰): فقط تأیید نهایی حذف قرمز پُر است؛ «بازگشت به فرم» تُنال.
                com.maymoney.app.ui.components.AppButton(
                    "بله، حذف شود", onConfirm, Modifier.weight(1f), kind = com.maymoney.app.ui.components.AppButtonKind.DestructiveConfirm, textSize = 12.5f,
                    leading = { c -> LucideIcon(Lucide.Trash2, 16.dp, c) },
                )
                com.maymoney.app.ui.components.AppButton(
                    "بازگشت به فرم", onDismiss, kind = com.maymoney.app.ui.components.AppButtonKind.Secondary, primary = p.CancelText, textSize = 12.5f,
                )
            }
        }
    }
}

/** پنجرهٔ قفل اسناد مرتبط اسکریپت 201 (`showNotice`، مرجع `tx-locked-notice`) با «متوجه شدم». */
@Composable
fun LinkedNoticeDialog(notice: LinkedDocumentNotice, palette: TransactionCardPalette, onDismiss: () -> Unit) {
    val p = palette
    ActionOverlay(p.Scrim, onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().panel(p.NoticeBg, p.NoticeBorder, 15.dp).swallow().padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            DialogText(notice.title, 13.125f, p.NoticeTitle, FontWeight.Black, 18.75f, maxLines = 1)
            DialogText(notice.message, 11.25f, p.NoticeText, FontWeight.Normal, 15f)
            Column(
                Modifier.fillMaxWidth().panel(p.NoticeListBg, p.NoticeListBorder, 11.25.dp).padding(12.25.dp),
                verticalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                notice.lines.forEach { DialogText(it, 11.25f, p.NoticeListText, FontWeight.Normal, 15f, maxLines = 1) }
                notice.resolutionLine?.let { DialogText(it, 11.25f, p.NoticeListText, FontWeight.Normal, 15f) }
                if (notice.moreCount > 0) DialogText("و ${notice.moreCount} سند مرتبط دیگر", 11.25f, p.DialogMuted, FontWeight.Normal, 15f)
            }
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.25.dp)).background(p.NoticeButtonBg).clickable(onClick = onDismiss)
                    .padding(vertical = 9.375.dp).semantics { contentDescription = "متوجه شدم" },
                contentAlignment = Alignment.Center,
            ) { DialogText("متوجه شدم", 11.25f, p.NoticeButtonText, FontWeight.Bold, 15f, maxLines = 1) }
        }
    }
}

/**
 * پنجرهٔ تأیید لغو سند وابسته (`showCancelDialog` اسکریپت 201، مرجع `tx-cancel-dialog`): عنوان، شرح، ردیف مرجع، خطای
 * `.hesabno-linked-cancel-error` و «تأیید لغو …» / «انصراف».
 */
@Composable
fun LinkedCancelDialogView(
    dialog: LinkedCancelDialog,
    error: String?,
    palette: TransactionCardPalette,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = palette
    ActionOverlay(p.Scrim, onDismiss) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().panel(p.CancelPanelBg, p.CancelPanelBorder, 15.dp).swallow().padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            DialogText(dialog.title, 13.125f, p.CancelTitle, FontWeight.Black, 18.75f, maxLines = 1)
            DialogText(dialog.description, 11.25f, p.CancelDesc, FontWeight.Normal, 15f)
            DialogText(
                dialog.reference, 11.25f, p.CancelRefText, FontWeight.Normal, 15f,
                Modifier.fillMaxWidth().panel(p.CancelRefBg, p.CancelRefBorder, 11.25.dp).padding(12.25.dp),
                // یک سند اصلی: یک سطر با جعبهٔ سطر CSS (مرجع `tx-cancel-dialog`)؛ چند سند اصلی («، #») می‌شکند.
                maxLines = if ("، #" in dialog.reference) Int.MAX_VALUE else 1,
            )
            error?.let { DialogText(it, 11.25f, p.CancelError, FontWeight.Bold, 15f) }
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                ConfirmButton(p, dialog.confirm, p.CancelConfirm, icon = false, modifier = Modifier.weight(1f), onClick = onConfirm)
                SecondaryButton("انصراف", p.CancelCloseBg, p.CancelCloseText, onDismiss)
            }
        }
    }
}

/**
 * B224 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): پنجرهٔ تأیید/پیام مشترک به سبک همین پنجره‌های حذف — کارت وسط‌صفحه روی پردهٔ نیمه‌تیره
 * ([ActionOverlay] با `Scrim` تم)، جعبهٔ آیکون، عنوان، متن و دکمه‌ها. جایگزین پنجرهٔ `data-hn-dialog` اسکریپت 004 که پردهٔ آن
 * در تم روشن سفید کامل (`HnScrim` #FFFFFF) و در تیره تیرهٔ کامل بود و مثل یک صفحهٔ تمام‌سفید دیده می‌شد.
 * [onDismiss] null ⇒ پیام ساده (فقط [confirmLabel]، لمس پرده هم همان). [destructive] ⇒ آیکون سطل رز و دکمهٔ قرمز پُر
 * (`DestructiveConfirm`)؛ وگرنه آیکون [icon] آبی و دکمهٔ اصلی آبی.
 */
@Composable
fun ConfirmCardDialog(
    themeRaw: String?,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: (() -> Unit)?,
    destructive: Boolean = false,
    icon: Lucide = if (destructive) Lucide.Trash2 else Lucide.CircleAlert,
    cancelLabel: String = "انصراف",
    modifier: Modifier = Modifier,
) {
    val p = TransactionCardPalette.forTheme(themeRaw)
    val close = onDismiss ?: onConfirm
    val iconBg = if (destructive) p.DialogIconBg else if (p.isLight) Color(0xFFE6F2FB) else Color(0xFF00A6F4).copy(alpha = 0.15f)
    val iconBorder = if (destructive) p.DialogIconBorder else if (p.isLight) Color(0xFFB4D5EC) else Color(0xFF00A6F4).copy(alpha = 0.3f)
    val iconTint = if (destructive) p.DialogIcon else if (p.isLight) Color(0xFF1D6FA5) else Color(0xFF74D4FF)
    ActionOverlay(p.Scrim, close) {
        Column(
            modifier.widthIn(max = 360.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.DialogBg).swallow().padding(19.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(37.5.dp).panel(iconBg, iconBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                    LucideIcon(icon, 20.dp, iconTint)
                }
                DialogText(title, 13.125f, p.DialogTitle, FontWeight.Black, 18.75f, Modifier.weight(1f), maxLines = 2)
            }
            DialogText(message, 11.25f, p.DialogText, p.DialogTextWeight, 18.28f)
            Row(Modifier.padding(top = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                com.maymoney.app.ui.components.AppButton(
                    confirmLabel, onConfirm, Modifier.weight(1f),
                    kind = if (destructive) com.maymoney.app.ui.components.AppButtonKind.DestructiveConfirm else com.maymoney.app.ui.components.AppButtonKind.Primary,
                    primary = Color(0xFF2563EB),
                    textSize = 12.5f,
                )
                if (onDismiss != null) {
                    com.maymoney.app.ui.components.AppButton(
                        cancelLabel, onDismiss, Modifier.weight(1f),
                        kind = com.maymoney.app.ui.components.AppButtonKind.Secondary,
                        textSize = 12.5f,
                    )
                }
            }
        }
    }
}
