package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * یک خانوادهٔ رنگی (زمردی، رز، آسمانی، کهربایی، بنفش، فیروزه‌ای) با نقش‌هایی که ویجت‌های خانه به کار می‌برند.
 *
 * در تم تیره زمینه و حاشیهٔ کم‌رنگ همان [solid] با شفافیت کلاس Tailwind است (`bg-rose-500/15`)؛ در تم روشن
 * WebView همهٔ این شفافیت‌ها با یک رنگ مات جایگزین می‌شوند ([lightSoft] و [lightSoftBorder]).
 *
 * - [solid]: رنگ پُر (نقطه، میله، مربع میانبر).
 * - [icon]: آیکون/عنوان روی زمینهٔ کم‌رنگ (`text-*-400`).
 * - [text]: متن نشان‌ها (`text-*-300`).
 * - [amount]: مبلغ ردیف‌ها (`text-*-400` پس از اصلاح کنتراست اسکریپت 901 در تم روشن).
 */
class HomeTone(
    val solid: Color,
    val icon: Color,
    val text: Color,
    val amount: Color,
    private val lightSoft: Color? = null,
    private val lightSoftBorder: Color? = null,
) {
    /** زمینهٔ کم‌رنگ (`bg-*-500/[alpha]`). */
    fun soft(alpha: Float): Color = lightSoft ?: solid.copy(alpha = alpha)

    /** حاشیهٔ کم‌رنگ (`border-*-500/[alpha]`). */
    fun softBorder(alpha: Float): Color = lightSoftBorder ?: solid.copy(alpha = alpha)
}
