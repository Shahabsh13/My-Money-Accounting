package com.maymoney.app.ui.feature.more

import com.maymoney.app.ui.components.Lucide

/** یک گزینهٔ فهرست «بیشتر»؛ [icon] null یعنی جعبهٔ شکلک 👥 (کارت اسکریپت 077). */
data class MoreItemUi(
    val id: String,
    val title: String,
    val description: String,
    val icon: Lucide?,
)
