package com.maymoney.app.domain.home

import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.repository.RecurringRuleRepository
import com.maymoney.app.domain.repository.ShortcutRepository
import com.maymoney.app.domain.usecase.home.GetHomeQuickListsUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetHomeQuickListsUseCaseTest {
    private class Shortcuts(private val items: List<Shortcut>) : ShortcutRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Shortcut>) = error("read-only")
        override suspend fun count() = items.size
    }

    private class Rules(private val items: List<RecurringRule>) : RecurringRuleRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<RecurringRule>) = error("read-only")
        override suspend fun count() = items.size
    }

    private fun shortcut(position: Int, name: String, enabled: Boolean?) =
        Shortcut(position, null, name, "expense", null, null, null, null, null, null, enabled, null)

    private fun rule(position: Int, title: String, status: String?) = RecurringRule(
        position, null, title, null, 1, null, null, null, null, "monthly", null, null, null, null, "1405/10/01",
        null, null, null, null, null, status, null, null, null,
    )

    /** مثل `oe = a.filter(enabled)` و `Te = u.filter(status === "active" || !status)` با ترتیب اصلی. */
    @Test
    fun filtersLikeDashboard() = runBlocking {
        val lists = GetHomeQuickListsUseCase(
            Shortcuts(listOf(shortcut(0, "a", true), shortcut(1, "b", false), shortcut(2, "c", null), shortcut(3, "d", true))),
            Rules(listOf(rule(0, "x", "active"), rule(1, "y", null), rule(2, "z", "paused"), rule(3, "w", ""), rule(4, "v", "completed"))),
        )()
        assertEquals(listOf("a", "d"), lists.shortcuts.map { it.name })
        assertEquals(listOf("x", "y", "w"), lists.recurring.map { it.title })
    }
}
