package com.maymoney.app.ui.navigation

import com.maymoney.app.ui.components.OverflowMenuPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B231/B232: جلو ⇒ صفحهٔ مقصد تازه، برگشت ⇒ همان جای پیمایش، زبانه ⇒ رفتار پیشین (مقصد تازه) و بستن ردیف باز زبانه‌ها.
 * B234: جای منوی ⋮ روی لایهٔ صفحه (زیر دکمه، نزدیک پایین رو به بالا).
 */
class RouteNavigatorTest {
    private val home = 1
    private val transactions = 2
    private val more = 5
    private val backup = 16
    private val forgotten = mutableListOf<Int>()
    private val reset = mutableListOf<Int>()
    private val nav = RouteNavigator(home, setOf(home, transactions, more), { forgotten += it }, { reset += it })

    @Test
    fun forwardIsFreshBackRestoresTabsBehaveAsBefore() {
        nav.mark(RouteNav.TAB); nav.go(more)
        assertEquals(listOf(more), forgotten)
        assertEquals(listOf(home, more), reset)
        forgotten.clear(); reset.clear()
        // «بیشتر» ⇐ «پشتیبان‌گیری»: پشتیبان تازه؛ Back به «بیشتر»: حافظهٔ «بیشتر» می‌ماند (B232).
        nav.go(backup)
        assertEquals(listOf(backup), forgotten)
        nav.go(more)
        assertEquals(listOf(backup), forgotten)
        assertEquals(more, nav.screen)
        assertTrue(reset.isEmpty())
    }

    @Test
    fun leavingTransactionsByATabCollapsesButASubPageTripKeepsIt() {
        nav.mark(RouteNav.TAB); nav.go(transactions)
        reset.clear()
        nav.go(3) // فرم ویرایش
        nav.mark(RouteNav.BACK); nav.go(transactions)
        assertFalse(transactions in reset)
        nav.mark(RouteNav.TAB); nav.go(more)
        assertTrue(transactions in reset)
    }

    @Test
    fun sameScreenIsANoOpAndTheMarkIsUsedOnce() {
        nav.mark(RouteNav.TAB); nav.go(home)
        assertTrue(forgotten.isEmpty() && reset.isEmpty())
        nav.go(backup)
        nav.go(more) // پیش‌فرض زبانه = برگشت
        assertEquals(listOf(backup), forgotten)
    }

    @Test
    fun overflowMenuOpensBelowAndFlipsUpNearTheBottom() {
        val below = OverflowMenuPlacement.place(OverflowMenuPlacement.Box(40f, 100f, 70f, 130f), 135, 100, 393, 873, 4f, 8f)
        assertEquals(OverflowMenuPlacement.Spot(40, 134, false), below)
        val up = OverflowMenuPlacement.place(OverflowMenuPlacement.Box(40f, 800f, 70f, 830f), 135, 100, 393, 873, 4f, 8f)
        assertEquals(OverflowMenuPlacement.Spot(40, 696, true), up)
        val clampedX = OverflowMenuPlacement.place(OverflowMenuPlacement.Box(380f, 100f, 390f, 130f), 135, 100, 393, 873, 4f, 8f)
        assertEquals(250, clampedX.x)
        val reserve = OverflowMenuPlacement.place(OverflowMenuPlacement.Box(40f, 700f, 70f, 730f), 135, 100, 393, 873, 4f, 8f, bottomReserve = 90f)
        assertTrue(reserve.above)
    }
}
