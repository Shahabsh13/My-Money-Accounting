package com.maymoney.app.ui.feature.accounts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * نسخهٔ ۲.۰.۳ (۲۰۲۷-۰۱-۰۲): B235 جست‌وجوی «سرفصل حساب‌ها» سرگروه زیرمجموعهٔ منطبق را خودکار باز و منطبق را برجسته می‌کند و پاک کردن
 * جست‌وجو باز بودن پیشین را برمی‌گرداند؛ N33 نام تراشهٔ سنجاق‌شده حداکثر ۱۲ نویسه و «…» و «برداشتن سنجاق» همان سنجاق (`pin`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountsSearchPinsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun parentKey(vm: AccountsViewModel, name: String) = vm.state.value.parents.first { it.item.name == name }.item.key

    @Test
    fun searchExpandsAndHighlightsThenClearingRestoresThePreviousExpansion() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        // پیش از جست‌وجو «مسکن» دستی باز است.
        vm.toggle(parentKey(vm, "مسکن"))
        assertEquals(listOf("مسکن"), vm.state.value.parents.filter { it.expanded }.map { it.item.name })

        vm.search("شیرینی")
        var s = vm.state.value
        val food = s.parents.single()
        assertEquals("اغذیه", food.item.name)
        assertTrue("B235: سرگروه خودکار باز", food.expanded)
        assertEquals(listOf("نان و شیرینی"), food.children.map { it.name })
        assertTrue("B235: زیرمجموعهٔ منطبق برجسته", food.children.single().matched)
        assertFalse(food.item.matched)

        // لمس سرگروه در همین جست‌وجو فقط آن را می‌بندد.
        vm.toggle(food.item.key)
        assertFalse(vm.state.value.parents.single().expanded)
        vm.toggle(food.item.key)
        assertTrue(vm.state.value.parents.single().expanded)

        vm.search("")
        s = vm.state.value
        assertEquals("پاک کردن جست‌وجو باز بودن پیشین را برمی‌گرداند", listOf("مسکن"), s.parents.filter { it.expanded }.map { it.item.name })
        assertTrue(s.parents.all { !it.item.matched && it.children.none { c -> c.matched } })
        assertEquals(0, store.stored.writes)
    }

    @Test
    fun pinnedChipNamesAreShortAndUnpinGoesThroughPin() {
        val formatter = AccountsFormatter { false }
        assertEquals("خرید روزانه…", formatter.chipName("خرید روزانه و سوپرمارکت"))
        assertEquals("رستوران و فس…", formatter.chipName("رستوران و فست‌فود"))
        assertEquals("مسکن", formatter.chipName("مسکن"))
        assertEquals(AccountsFormatter.CHIP_NAME_MAX, formatter.chipName("۱۲۳۴۵۶۷۸۹۰۱۲۳۴").removeSuffix("…").length)

        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        val pinned = vm.state.value.pinned
        assertEquals(listOf("خرید روزانه و سوپرمارکت", "رستوران و فست‌فود"), pinned.map { it.name })
        assertEquals(listOf("خرید روزانه…", "رستوران و فس…"), pinned.map { it.chipName })
        // «برداشتن سنجاق» پنجرهٔ لمس طولانی همان کنش سنجاق است.
        vm.pin(pinned.first().key)
        assertEquals(listOf("رستوران و فست‌فود"), vm.state.value.pinned.map { it.name })
        assertEquals("۱ / ۱۵", vm.state.value.pinnedCountText)
    }
}
