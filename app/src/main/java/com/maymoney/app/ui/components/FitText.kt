package com.maymoney.app.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/**
 * B238 (۲۰۲۷-۰۱-۰۲): متن یک‌سطری که همیشه **کامل** دیده می‌شود (هرگز «…»): از [maxSizeSp] شروع می‌کند و تا جا شدن در پهنای
 * در دسترس، تا کف [minSizeSp]، کوچک می‌شود ([FitTextRules])؛ جای متن سمت **چپ** جعبه است ([AbsoluteAlignment.CenterLeft]).
 * برای مبلغ نمایشگر صفحه‌کلید و فیلد «مبلغ تراکنش» فرم ثبت.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    maxSizeSp: Float,
    minSizeSp: Float,
    modifier: Modifier = Modifier,
    lineHeightRatio: Float = 1.2f,
    tag: String? = null,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier, contentAlignment = AbsoluteAlignment.CenterLeft) {
        val maxWidth = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth
        val size = remember(text, maxWidth, bounded, style, maxSizeSp, minSizeSp, lineHeightRatio) {
            if (!bounded) {
                maxSizeSp
            } else {
                FitTextRules.fit(maxSizeSp, minSizeSp) { s ->
                    measurer.measure(
                        AnnotatedString(text),
                        style.copy(fontSize = s.sp, lineHeight = (s * lineHeightRatio).sp),
                        maxLines = 1,
                        softWrap = false,
                    ).size.width <= maxWidth
                }
            }
        }
        Text(
            text,
            modifier = if (tag != null) Modifier.testTag(tag) else Modifier,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = style.copy(fontSize = size.sp, lineHeight = (size * lineHeightRatio).sp),
        )
    }
}
