package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.CategoryBars
import com.maymoney.app.domain.model.CategoryDonut
import com.maymoney.app.domain.model.HomeBank
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeQuickLists
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.RecentTransaction
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.model.UserProfile

/** N25 (B204): دادهٔ خواندهٔ یک `refresh` خانه که در پس‌زمینه ساخته و روی رشتهٔ اصلی منتشر می‌شود. */
internal class HomeLoad(
    val settings: HomeSettings,
    val profile: UserProfile?,
    val widgetConfig: HomeWidgetConfig,
    val summary: HomeSummary,
    val cards: HomeCards,
    val today: TodayTransactions,
    val bars: CategoryBars,
    val donut: CategoryDonut,
    val lists: HomeQuickLists,
    val banks: List<HomeBank>,
    val recent: List<RecentTransaction>,
)
