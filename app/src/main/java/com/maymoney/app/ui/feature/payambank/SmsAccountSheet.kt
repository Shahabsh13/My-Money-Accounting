package com.maymoney.app.ui.feature.payambank

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.motion.LocalSheetClosing
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.theme.Vazirmatn

/** برچسب آزمون برگهٔ «کدوم حساب؟». */
const val SMS_ACCOUNT_SHEET_TAG = "sms-account-sheet"

private fun sheetStyle(size: Float, color: Color, weight: FontWeight, lineHeight: Float = size * 1.5f) = TextStyle(
    fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, fontWeight = weight,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/**
 * N29: برگهٔ پایین «کدوم حساب؟» در زبان طراحی پیامبانک (کارت نرم، گوشهٔ ۲۴ بالا، حرکت فنری `Motion.sheet`، هر دو تم). فهرست
 * حساب‌های همان بانک با ماندهٔ کوچک، کلید «پیامک‌های بعدی با …پسوند هم همین حساب» (پیش‌فرض روشن)، «نادیده گرفتن پیامک‌های
 * …پسوند» و «نادیده گرفتن همه پیامک‌های این بانک». روی هر صفحه کشیده می‌شود (لمس اعلان از خانه هم).
 */
@Composable
fun SmsAccountSheet(
    ui: SmsAccountSheetUi,
    themeRaw: String?,
    onChoose: (Int) -> Unit,
    onLearn: (Boolean) -> Unit,
    onIgnoreSuffix: () -> Unit,
    onIgnoreBank: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = PayambankPalette.forTheme(themeRaw)
    val density = LocalDensity.current
    val closing = LocalSheetClosing.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(closing) { appear.animateTo(if (closing) 0f else 1f, Motion.sheet()) }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(
            Modifier.fillMaxSize()
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.45f), alpha = appear.value.coerceIn(0f, 1f)) }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier.fillMaxWidth().testTag(SMS_ACCOUNT_SHEET_TAG)
                    .graphicsLayer { translationY = (1f - appear.value).coerceAtLeast(0f) * size.height }
                    .clip(shape).background(p.HeaderBg).border(1.dp, p.Border, shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 38.dp, height = 4.dp).clip(CircleShape).background(p.Border))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(p.RawBg), contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.Landmark, 17.dp, p.Account)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ui.title, style = sheetStyle(15f, p.Title, FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ui.subtitle, style = sheetStyle(11.5f, p.Muted, FontWeight.Medium, 18f))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.options.forEach { o -> AccountRow(o, p) { onChoose(o.index) } }
                }
                if (ui.suffixLabel != null) {
                    Spacer(Modifier.height(12.dp))
                    LearnRow(ui, p, onLearn)
                }
                Spacer(Modifier.height(10.dp))
                if (ui.suffixLabel != null) LinkRow("نادیده گرفتن پیامک‌های ${ui.suffixLabel}", Lucide.EyeOff, p, onIgnoreSuffix)
                LinkRow("نادیده گرفتن همه پیامک‌های این بانک", Lucide.EyeOff, p, onIgnoreBank)
            }
        }
    }
}

@Composable
private fun AccountRow(o: SmsAccountOptionUi, p: PayambankPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(14.dp)).background(p.RawBg)
            .semantics { role = Role.Button }.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(o.name, style = sheetStyle(13.5f, p.Bank, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (o.numberText != null) Text(o.numberText, style = sheetStyle(10.5f, p.Muted, FontWeight.Medium), maxLines = 1)
        }
        if (o.balanceText != null) {
            Spacer(Modifier.width(8.dp))
            Text(o.balanceText, style = sheetStyle(11f, p.Muted, FontWeight.Medium), maxLines = 1)
        }
        Spacer(Modifier.width(6.dp))
        LucideIcon(Lucide.ChevronLeft, 16.dp, p.Muted)
    }
}

@Composable
private fun LearnRow(ui: SmsAccountSheetUi, p: PayambankPalette, onLearn: (Boolean) -> Unit) {
    val on = ui.learn
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .semantics { role = Role.Checkbox; stateDescription = if (on) "روشن" else "خاموش" }
            .clickable { onLearn(!on) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))
                .background(if (on) p.Income.action else Color.Transparent)
                .border(1.5.dp, if (on) p.Income.action else p.Muted, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) { if (on) LucideIcon(Lucide.Check, 13.dp, Color.White) }
        Spacer(Modifier.width(10.dp))
        Text("پیامک‌های بعدی با ${ui.suffixLabel} هم همین حساب", style = sheetStyle(12f, p.Bank, FontWeight.Medium, 18f))
    }
}

@Composable
private fun LinkRow(label: String, icon: Lucide, p: PayambankPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).semantics { role = Role.Button }.clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 15.dp, p.TrashIcon)
        Spacer(Modifier.width(8.dp))
        Text(label, style = sheetStyle(12f, p.TrashIcon, FontWeight.Medium))
    }
}
