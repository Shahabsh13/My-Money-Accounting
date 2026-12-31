package com.maymoney.app.ui.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.PinConfirmTone
import com.maymoney.app.ui.components.Lucide

/**
 * پنجرهٔ «قفل امنیتی برنامه» (`b === "security"` در `Rq`، فاز C، C-8): سربرگ با اثر انگشت بنفش، «فعال‌سازی قفل ورود»، و با قفل
 * روشن: «رمز عبور ۴ رقمی (PIN)»، «تکرار رمز ۴ رقمی برای تأیید» (راهنما، پیام کهربایی/سبز/صورتی)، «حسگر اثر انگشت (بیومتریک)»
 * (غیرفعال و `opacity-70` تا PIN آماده نیست — قاعدهٔ مالک)، سپس «ذخیره تنظیمات». کادرهای رمز `type=password` با چشم و فقط ارقام.
 */
@Composable
fun SecurityDialog(ui: SecurityDialogUi, themeRaw: String?, actions: SecurityDialogActions, modifier: Modifier = Modifier) {
    val p = SettingsDialogPalette.forTheme(themeRaw)
    SettingsDialogFrame(p, ui.fullPage, modifier) {
        SettingsDialogHeader(ui.title, Lucide.Fingerprint, p.PurpleBoxBg, p.PurpleIcon, p, actions.onClose)
        SettingsToggleRow(ui.lockTitle, ui.lockSubtitle, ui.lock, p.PurpleAccent, p, onToggle = actions.onLock)
        if (ui.lock) {
            Spacer(Modifier.height(11.25.dp))
            SettingsFieldBox(p) {
                ST(ui.pinLabel, 11.25f, p.FieldLabel, FontWeight.Bold, lineHeight = 15f, mono = true)
                PinField(ui.pin, ui.pinVisible, ui.pinLabel, if (ui.pinVisible) ui.hidePin else ui.showPin, p, actions.onPin, actions.onPinEye)
            }
            Spacer(Modifier.height(11.25.dp))
            SettingsFieldBox(p) {
                ST(ui.confirmLabel, 11.25f, p.FieldLabel, FontWeight.Bold, lineHeight = 15f, mono = true)
                ST(ui.confirmHint, 11f, p.RowSubtitle, lineHeight = 14.667f)
                PinField(
                    ui.confirm, ui.confirmVisible, ui.confirmLabel, if (ui.confirmVisible) ui.hidePin else ui.showPin, p,
                    actions.onConfirm, actions.onConfirmEye,
                )
                ui.message?.let { m ->
                    val color = when (m.tone) {
                        PinConfirmTone.AMBER -> p.Amber
                        PinConfirmTone.EMERALD -> p.Emerald
                        PinConfirmTone.ROSE -> p.Rose
                    }
                    ST(m.text, 11f, color, FontWeight.Bold, lineHeight = 14.667f)
                }
            }
            Spacer(Modifier.height(11.25.dp))
            SettingsToggleRow(
                ui.biometricTitle, ui.biometricSubtitle, ui.biometric, p.PurpleAccent, p,
                enabled = ui.biometricEnabled, dimmed = !ui.ready, onToggle = actions.onBiometric,
            )
            if (ui.autoLockOptions.isNotEmpty()) {
                Spacer(Modifier.height(11.25.dp))
                AutoLockBox(ui, p, actions.onAutoLock)
            }
        }
        Spacer(Modifier.height(15.dp))
        SettingsWideButton(ui.save, p.PurpleButton, Color.White, actions.onSave)
    }
}

/**
 * B212: «قفل خودکار» — پنج گزینهٔ تراشه‌ای (هر بار بستن برنامه / ۱ / ۵ / ۱۵ / ۳۰ دقیقه)؛ گزینهٔ فعال با رنگ بنفش همین پنجره و تیک.
 * لمس همان لحظه ذخیره می‌کند (مثل کلید یادآور «اعلان‌ها»).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AutoLockBox(ui: SecurityDialogUi, p: SettingsDialogPalette, onPick: (String) -> Unit) {
    SettingsFieldBox(p) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            com.maymoney.app.ui.components.LucideIcon(Lucide.Clock, 14.dp, p.PurpleIcon)
            Spacer(Modifier.width(5.625.dp))
            ST(ui.autoLockTitle, 11.25f, p.FieldLabel, FontWeight.Bold, lineHeight = 15f)
        }
        ST(ui.autoLockSubtitle, 11f, p.RowSubtitle, lineHeight = 16f)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.5.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.5.dp),
        ) {
            ui.autoLockOptions.forEach { (id, label) ->
                val on = id == ui.autoLockSelected
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(11.25.dp)
                androidx.compose.foundation.layout.Row(
                    Modifier.height(32.dp)
                        .settingsBox(if (on) p.PurpleAccent.copy(alpha = 0.16f) else p.OptionBg, if (on) p.PurpleAccent.copy(alpha = 0.55f) else p.OptionBorder, 11.25.dp)
                        .clip(shape)
                        .semantics(mergeDescendants = true) {
                            role = androidx.compose.ui.semantics.Role.RadioButton
                            selected = on
                        }
                        .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onPick(id) }
                        .padding(horizontal = 11.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (on) {
                        com.maymoney.app.ui.components.LucideIcon(Lucide.Check, 13.dp, p.PurpleAccent)
                        Spacer(Modifier.width(3.75.dp))
                    }
                    ST(label, 11.25f, if (on) p.PurpleAccent else p.OptionText, if (on) FontWeight.Bold else FontWeight.Medium, lineHeight = 15f)
                }
            }
        }
    }
}

/**
 * کادر رمز ۳۸٫۸ (`px-3 py-2 pl-12`، حاشیه، گوشهٔ ۱۱٫۲۵، متن ۱۴ وسط با `font-mono`)، `inputMode=numeric`؛ پنهان با «•». در
 * مرجع `px-3` بر `pl-12` چیره است (پدینگ هر دو سو ۱۱٫۲۵ ⇒ نقطه‌ها وسط کل کادر) و گام نقطه‌های رمز ~۴٫۷ است (بی `tracking-widest`).
 * چشم در انتهای RTL (چپ) روی متن.
 */
@Composable
private fun PinField(
    value: String,
    visible: Boolean,
    label: String,
    eyeLabel: String,
    p: SettingsDialogPalette,
    onChange: (String) -> Unit,
    onEye: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(38.75.dp).settingsBox(p.InputBg, p.InputBorder, 11.25.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = settingsStyle(14f, 21.78f, p.InputText, FontWeight.Normal, mono = true, align = TextAlign.Center)
                .copy(letterSpacing = if (visible) 1.4.sp else 0.sp),
            cursorBrush = SolidColor(p.InputText),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation('•'),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.25.dp).semantics { contentDescription = label },
            decorationBox = { inner -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { inner() } },
        )
        SettingsEye(visible, p.Eye, eyeLabel, onEye)
    }
}
