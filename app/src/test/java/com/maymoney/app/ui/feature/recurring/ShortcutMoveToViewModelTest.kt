package com.maymoney.app.ui.feature.recurring

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** B237: رها کردن میانبر کشیده‌شده روی ردیف دیگر ⇒ همان جای ردیف مقصد (بقیه یک خانه جابه‌جا)؛ `enabled` دست نمی‌خورد. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShortcutMoveToViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun dropMovesTheShortcutToTheTargetRowBothWays() {
        val f = RecurringActionsTestStore.viewModel()
        f.vm.selectTab(RecurringTab.SHORTCUTS)
        val names = f.store.shortcutList.map { it.name }
        val enabled = f.store.shortcutList.associate { it.name to it.enabled }
        f.vm.moveShortcutTo(0, 3)
        assertEquals(listOf(names[1], names[2], names[3], names[0]) + names.drop(4), f.store.shortcutList.map { it.name })
        assertEquals((0 until names.size).toList(), f.store.shortcutList.map { it.position })
        assertEquals(listOf(names[1], names[2], names[3], names[0]) + names.drop(4), f.vm.state.value.shortcuts!!.rows.map { it.name })
        f.vm.moveShortcutTo(3, 0)
        assertEquals(names, f.store.shortcutList.map { it.name })
        // رها کردن روی خود ردیف کاری نمی‌کند.
        f.vm.moveShortcutTo(2, 2)
        assertEquals(names, f.store.shortcutList.map { it.name })
        assertEquals(enabled, f.store.shortcutList.associate { it.name to it.enabled })
    }
}
