package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.AppButtonDefaults
import com.maymoney.app.ui.components.skeleton

/**
 * N25 (B206): اسکلت درخشان صفحه‌های گزارش (و هر صفحهٔ دیگری که دادهٔ اولش با دادهٔ بزرگ دیر می‌رسد) به‌جای صفحهٔ خالی، به همان زبان
 * D7 خانه (رنگ‌های `SkeletonBase`/`SkeletonHighlight` پالت تم، گوشهٔ کارت). فقط جای خالیِ پیش از اولین داده را پر می‌کند؛ پس از
 * رسیدن داده خود صفحه با همان چیدمان قبلی کشیده می‌شود (هیچ جابه‌جایی در محتوای بارگذاری‌شده).
 *
 * [headerHeight] ارتفاع کارت سربرگ همان صفحه؛ [rows] شمار ردیف‌های کارت فهرست.
 */
@Composable
fun ScreenSkeleton(headerHeight: Dp = 117.5.dp, rows: Int = 6, modifier: Modifier = Modifier) {
    val p = HomeColors
    val line = RoundedCornerShape(6.dp)
    Column(modifier.fillMaxWidth().testTag(SCREEN_SKELETON_TAG), verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
        Box(Modifier.fillMaxWidth().height(headerHeight).skeleton(AppButtonDefaults.CardShape, p.SkeletonBase, p.SkeletonHighlight))
        Box(Modifier.fillMaxWidth().height(43.dp).skeleton(RoundedCornerShape(15.dp), p.SkeletonBase, p.SkeletonHighlight))
        Column(Modifier.fillMaxWidth().homeCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(rows) { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(IconChipSize).skeleton(IconChipShape, p.SkeletonBase, p.SkeletonHighlight))
                    Spacer(Modifier.width(9.375.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth(if (i % 2 == 0) 0.55f else 0.4f).height(11.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
                        Box(Modifier.fillMaxWidth(0.3f).height(9.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
                    }
                    Spacer(Modifier.width(9.375.dp))
                    Box(Modifier.width(64.dp).height(12.dp).skeleton(line, p.SkeletonBase, p.SkeletonHighlight))
                }
            }
        }
    }
}

/** برچسب آزمون اسکلت صفحه‌ها. */
const val SCREEN_SKELETON_TAG = "screen-skeleton"
