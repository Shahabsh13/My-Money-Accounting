package com.maymoney.app.ui.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ترتیب و روشن/خاموش ویجت‌ها مثل `Ie`/`K` کامپوننت داشبورد و پاک‌سازی اسکریپت‌های 000b/095. */
class HomeWidgetConfigTest {
    private val defaultVisible = listOf(
        HomeWidget.ReceivablesPayables, HomeWidget.TodayTransactions, HomeWidget.ChartCategoryBars, HomeWidget.ChartDonut,
        HomeWidget.Shortcuts, HomeWidget.Recurring, HomeWidget.LoansCard, HomeWidget.BanksCard, HomeWidget.RecentTransactions,
    )

    @Test
    fun missingOrBrokenConfigShowsTheDefaultOrderWithoutTheFixedWidgets() {
        assertEquals(defaultVisible, HomeWidgetConfig.parse(null).visibleWidgets())
        assertEquals(defaultVisible, HomeWidgetConfig.parse("{broken").visibleWidgets())
        assertEquals(defaultVisible, HomeWidgetConfig.parse("[1,2]").visibleWidgets())
        assertEquals(defaultVisible, HomeWidgetConfig.parse("""{"payamBank":true,"checksCard":true,"quickAccess":true}""").visibleWidgets())
    }

    @Test
    fun customOrderIsDedupedAndMissingDefaultsAreAppended() {
        val config = HomeWidgetConfig.parse("""{"order":["banksCard","todayIncomes","banksCard","unknown","receivablesPayables"]}""")
        assertEquals(
            listOf(HomeWidget.BanksCard, HomeWidget.TodayTransactions, HomeWidget.ReceivablesPayables, HomeWidget.ChartCategoryBars,
                HomeWidget.ChartDonut, HomeWidget.Shortcuts, HomeWidget.Recurring, HomeWidget.LoansCard, HomeWidget.RecentTransactions),
            config.visibleWidgets(),
        )
    }

    @Test
    fun flagsUseJavaScriptTruthinessAndTodayNeedsOneOfItsTwoFlags() {
        val config = HomeWidgetConfig.parse("""{"receivablesPayables":0,"chartDonut":"","shortcuts":null,"recurring":"no","todayExpenses":false}""")
        assertFalse(config.flag("receivablesPayables"))
        assertFalse(config.flag("chartDonut"))
        assertFalse(config.flag("shortcuts"))
        assertTrue(config.flag("recurring"))
        assertTrue(HomeWidget.TodayTransactions in config.visibleWidgets())
        val noToday = HomeWidgetConfig.parse("""{"todayExpenses":false,"todayIncomes":false}""")
        assertFalse(HomeWidget.TodayTransactions in noToday.visibleWidgets())
        assertFalse(HomeWidget.ReceivablesPayables in config.visibleWidgets())
    }
}
