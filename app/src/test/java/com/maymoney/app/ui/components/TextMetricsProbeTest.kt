package com.maymoney.app.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.theme.Vazirmatn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * اندازه‌گیری ارتفاع متن وزیرمتن با `lineHeight` کوچک‌تر از ارتفاع طبیعی قلم (۱٫۵۶۲۵em) در Robolectric — همان حالتی که در
 * کارت‌های «مدیریت دسترسی‌ها» دیده شد. جای گره‌ها در `text-metrics-probe.bounds.txt` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TextMetricsProbeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun style(size: Float, lineHeight: Float, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        textDirection = TextDirection.Rtl,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        textMotion = WebText.Motion,
    )

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun dumpsVazirmatnLineHeights() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column {
                    Text("الف عنوان یک‌خطی", maxLines = 1, softWrap = false, style = style(11.25f, 15f, FontWeight.Bold))
                    Text(
                        "ب خواندن و استخراج خودکار مبالغ واریز و برداشت از پیامک‌های بانکی عضو شتاب",
                        modifier = Modifier.width(242.9.dp),
                        maxLines = 2,
                        style = style(10.5f, 13.125f),
                    )
                    Text("ج متن ۱۵٫۷۵", maxLines = 1, softWrap = false, style = style(10.5f, 15.75f))
                    Text("د متن بی ارتفاع خط", maxLines = 1, softWrap = false, style = style(11.25f, 15f).copy(lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified))
                    Box(Modifier.height(15.5.dp), contentAlignment = Alignment.Center) {
                        Text("ه عنوان در جعبه", maxLines = 1, softWrap = false, style = style(11.25f, 15f, FontWeight.Bold))
                    }
                    FlowRow(Modifier.width(242.9.dp)) {
                        Box(Modifier.height(15.5.dp), contentAlignment = Alignment.Center) {
                            Text("و عنوان در ردیف", maxLines = 1, softWrap = false, style = style(11.25f, 15f, FontWeight.Bold))
                        }
                    }
                    Text("ز پایان", maxLines = 1, softWrap = false, style = style(10.5f, 15.75f))
                }
            }
        }
        compose.waitForIdle()
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "text-metrics-probe")
        compose.onNodeWithText("ز پایان").assertExists()
    }
}
