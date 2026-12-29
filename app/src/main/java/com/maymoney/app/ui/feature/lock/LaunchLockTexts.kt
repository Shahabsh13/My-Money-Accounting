package com.maymoney.app.ui.feature.lock

/** متن‌های ثابت قفل شروع (067) و پنجرهٔ اثر انگشت (`MainActivity.authenticateBiometric`)؛ [keys] (شناسه، برچسب) شبکهٔ ۳ستونه. */
data class LaunchLockTexts(
    val title: String,
    val subtitle: String,
    val error: String,
    val biometricButton: String,
    val promptTitle: String,
    val promptSubtitle: String,
    val promptNegative: String,
    val keys: List<Pair<String, String>>,
    val backKey: String,
)
