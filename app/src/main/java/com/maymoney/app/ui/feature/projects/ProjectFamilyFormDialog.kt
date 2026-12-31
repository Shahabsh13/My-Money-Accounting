package com.maymoney.app.ui.feature.projects

import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * پنجرهٔ «افزودن/ویرایش پروژه|عضو خانواده» (`renderModal` در 077، CSS `.hpf-modal*`؛ فاز C، C-7b) روی صفحه: لایهٔ تیرهٔ تمام‌صفحه
 * (`rgba(9,14,18,.7)`، لمس زیرین را با `pointerInput` می‌گیرد و پنجره را نمی‌بندد، مثل WebView)، کارت ۳۶۱ با پدینگ ۱۶: سربرگ (عنوان
 * ۱۴/۷۰۰ و «×» ۳۸)، «نام …» با کادر ۴۳، «آیکون» با شبکهٔ ۶ ستونی ۳۸، «توضیحات» با کادر ۶۶، خط خطا (۱۸) و دکمهٔ ۴۲. حاشیهٔ پایین سربرگ
 * (۱۴) با حاشیهٔ بالای فیلد اول (۱۲) مثل CSS در هم می‌روند. محوشدگی پس‌زمینه (`backdrop-filter: blur(5px)`) کشیده نمی‌شود (تفاوت
 * شناخته‌شده در ممیزی).
 */
@Composable
fun ProjectFamilyFormDialog(
    form: ProjectFamilyFormUi,
    themeRaw: String?,
    onName: (String) -> Unit,
    onDescription: (String) -> Unit,
    onIcon: (String) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    val p = ProjectFamilyFormPalette.forTheme(themeRaw)
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier.fillMaxSize().background(p.Scrim).pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(WindowInsets.statusBars).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 841.dp)
                .shadow(18.dp, shape, ambientColor = p.ShadowColor, spotColor = p.ShadowColor)
                .clip(shape).background(p.ModalBg).border(1.dp, p.ModalBorder, shape)
                .verticalScroll(rememberScrollState()).padding(17.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                FT(form.title, 14f, p.Title, FontWeight.Bold, lineHeight = 21f)
                Box(Modifier.size(38.dp).box(p.CloseBg, p.CloseBorder, 14.dp).tap(onClose), contentAlignment = Alignment.Center) {
                    FT(form.close, 20f, p.CloseText, lineHeight = 30f)
                }
            }
            Spacer(Modifier.height(14.dp))
            Label(form.nameLabel, p)
            Input(form.name, form.namePlaceholder, p, onName, onSave)
            Spacer(Modifier.height(12.dp))
            Label(form.iconLabel, p)
            IconGrid(form, p, onIcon)
            Spacer(Modifier.height(12.dp))
            Label(form.descriptionLabel, p)
            TextArea(form.description, form.descriptionPlaceholder, p, onDescription)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.TopStart) {
                if (form.error.isNotEmpty()) FT(form.error, 10f, p.Error, lineHeight = 15f)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(42.dp).appButtonSurface(p.SubmitBg, RoundedCornerShape(13.dp)).tap(onSave),
                contentAlignment = Alignment.Center,
            ) {
                FT(form.submit, 12f, p.SubmitText, FontWeight.Black, lineHeight = 18f)
            }
        }
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(bg: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(bg).border(1.dp, border, shape)
}

private fun style(size: Float, lineHeight: Float, color: Color, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    color = color,
    textDirection = TextDirection.Rtl,
    textAlign = TextAlign.Start,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebText.Motion,
)

/** متن یک‌سطری با جعبهٔ سطر CSS (`webLineBox`). */
@Composable
private fun FT(text: String, size: Float, color: Color, weight: FontWeight = FontWeight.Normal, lineHeight: Float = size * 1.5f, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        style = style(size, lineHeight, color, weight),
    )
}

/** `.hpf-field label` ۱۰/۸۰۰ با فاصلهٔ ۶ (`gap`) تا کادر. */
@Composable
private fun Label(text: String, p: ProjectFamilyFormPalette) {
    Box(Modifier.fillMaxWidth()) { FT(text, 10f, p.Label, FontWeight.ExtraBold, lineHeight = 15f) }
    Spacer(Modifier.height(6.dp))
}

/** `input` ۴۳ (پدینگ ۱۰/۱۱ + حاشیهٔ ۱، متن ۱۴/۲۱، گوشهٔ ۱۲)؛ Enter مثل `onKey` در 077 ذخیره می‌کند. */
@Composable
private fun Input(value: String, placeholder: String, p: ProjectFamilyFormPalette, onChange: (String) -> Unit, onDone: () -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style(14f, 21f, p.InputText),
        cursorBrush = SolidColor(p.InputText),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().height(43.dp).box(p.InputBg, p.InputBorder, 12.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) FT(placeholder, 14f, p.Placeholder, lineHeight = 21f)
                inner()
            }
        },
    )
}

/** `textarea` ۶۶ (دو سطر ۲۱ + پدینگ ۱۰/۱۱ + حاشیه)، متن از بالا. */
@Composable
private fun TextArea(value: String, placeholder: String, p: ProjectFamilyFormPalette, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style(14f, 21f, p.InputText),
        cursorBrush = SolidColor(p.InputText),
        modifier = Modifier.fillMaxWidth().height(66.dp).box(p.InputBg, p.InputBorder, 12.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 11.dp), contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) FT(placeholder, 14f, p.Placeholder, lineHeight = 21f)
                inner()
            }
        },
    )
}

/** `.hpf-icons`: شبکهٔ ۶ ستونی با فاصلهٔ ۷؛ هر آیکون ۳۸ با گوشهٔ ۱۱؛ فعال با حاشیه/زمینهٔ سبز و حلقهٔ ۲px بیرونی. */
@Composable
private fun IconGrid(form: ProjectFamilyFormUi, p: ProjectFamilyFormPalette, onIcon: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        form.icons.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { icon ->
                    val active = icon == form.icon
                    val ring = if (active) Modifier.drawBehind {
                        val w = 2.dp.toPx()
                        drawRoundRect(p.IconRing, Offset(-w / 2, -w / 2), Size(size.width + w, size.height + w), CornerRadius(11.dp.toPx() + w / 2), style = Stroke(w))
                    } else Modifier
                    Box(
                        modifier = Modifier.weight(1f).height(38.dp).then(ring)
                            .box(if (active) p.IconActiveBg else p.IconBg, if (active) p.IconActiveBorder else p.IconBorder, 11.dp)
                            .tap { onIcon(icon) },
                        contentAlignment = Alignment.Center,
                    ) {
                        FT(icon, 20f, p.IconText, lineHeight = 30f)
                    }
                }
            }
        }
    }
}
