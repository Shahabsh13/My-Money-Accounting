package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import com.maymoney.app.ui.components.Lucide

/**
 * ردیف «پولم کجا خرج شده؟» برای رسم: آیکون (`Fh`: شکلک سرفصل، 💵 صندوق یا آیکون `nq`؛ لوگوی بانک هنوز بومی نیست و
 * جعبهٔ خالی می‌ماند)، نام، درصد، مبلغ، رنگ و پهنای نوار به درصد. [percentText] و [widthPercent] null یعنی جمع تفکیک ≤ ۰
 * است و نشان درصد و نوار سهم رسم نمی‌شوند (تصمیم صاحب پروژه، سؤال ۷).
 */
data class ReportRowUi(
    val name: String,
    val emoji: String?,
    val icon: Lucide?,
    val bankLogo: Boolean,
    val color: Color,
    val percentText: String?,
    val totalText: String,
    val widthPercent: Float?,
)
