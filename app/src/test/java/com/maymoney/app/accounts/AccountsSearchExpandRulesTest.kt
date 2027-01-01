package com.maymoney.app.accounts

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.usecase.accounts.AccountsPageRules
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B235 (۲۰۲۷-۰۱-۰۲، فقط Native): جست‌وجوی «سرفصل حساب‌ها» سرگروهی را که زیرمجموعهٔ منطبق دارد خودکار باز می‌کند و منطبق‌ها را برجسته
 * می‌کند؛ باز بودن دستی دست نمی‌خورد و لمس در همان جست‌وجو فقط آن را برعکس می‌کند. بی `autoExpand` همان `I9` (آزمون مرجع جدا).
 */
class AccountsSearchExpandRulesTest {
    private val items: List<PickerAccount> by lazy {
        val text = javaClass.getResourceAsStream("/accounts/accounts-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["accounts"]!!.jsonArray.mapIndexed { i, o ->
            val account = AccountJsonMapper.fromJson(o.jsonObject, i)
            PickerAccount(account, AccountExtraFields.isExplicitRoot(account), AccountExtraFields.description(account), null)
        }
    }

    private fun idOf(name: String, group: String = "expense"): LegacyId =
        items.first { it.account.name == name && it.account.group == group && it.explicitRoot }.account.id!!

    private fun view(query: String, expanded: List<LegacyId> = emptyList(), toggles: Set<LegacyId> = emptySet(), group: String = "expense") =
        AccountsPageRules.view(items, group, query, expanded, autoExpand = true, searchToggles = toggles)

    @Test
    fun searchAutoExpandsTheParentOfAMatchingSubAccount() {
        val v = view("نان")
        // «نان» در «نان و شیرینی» (اغذیه) و «زنانه» (البسه و پوشاک): هر دو سرگروه خودکار باز و فقط زیرمجموعه‌های منطبق.
        val open = v.parents.filter { it.expanded }
        assertEquals(listOf("اغذیه", "البسه و پوشاک"), open.map { it.item.account.name })
        assertEquals(listOf("نان و شیرینی"), open[0].children.map { it.account.name })
        assertEquals(listOf("لباس و پوشاک زنانه/مردانه"), open[1].children.map { it.account.name })
        assertEquals(setOf("نان و شیرینی", "لباس و پوشاک زنانه/مردانه"), v.highlighted.map { it.account.name }.toSet())
        assertEquals(2, v.parents.size)
        // WebView (بی autoExpand): همان جست‌وجو چیزی را باز نمی‌کند.
        assertTrue(AccountsPageRules.view(items, "expense", "نان", emptyList()).parents.none { it.expanded })
    }

    @Test
    fun aParentMatchedOnlyByItsOwnNameStaysClosedButIsHighlighted() {
        val v = view("مسکن")
        val housing = v.parents.first { it.item.account.name == "مسکن" }
        assertFalse(housing.expanded)
        val invest = v.parents.first { it.item.account.name == "سرمایه‌گذاری" }
        assertTrue(invest.expanded)
        assertEquals(listOf("سپرده‌گذاری و مسکن"), invest.children.map { it.account.name })
        assertTrue(housing.item in v.highlighted)
        assertTrue(invest.children.single() in v.highlighted)
        assertFalse(invest.item in v.highlighted)
        // باز کردن دستی سرگروهی که فقط نامش منطبق است همهٔ زیرمجموعه‌هایش را نشان می‌دهد.
        val opened = view("مسکن", toggles = setOf(idOf("مسکن")))
        assertEquals(5, opened.parents.first { it.item.account.name == "مسکن" }.children.size)
    }

    @Test
    fun aTapDuringSearchOnlyFlipsThatParentAndClearingRestoresTheManualExpansion() {
        val food = idOf("اغذیه")
        val collapsed = view("نان", toggles = setOf(food))
        assertEquals(listOf("البسه و پوشاک"), collapsed.parents.filter { it.expanded }.map { it.item.account.name })
        assertFalse(collapsed.parents.first { it.item.account.name == "اغذیه" }.expanded)
        // باز بودن دستی «مسکن» پیش از جست‌وجو: در جست‌وجو هم باز است (سرگروهش منطبق نیست پس فیلتر شده)، و با خالی شدن جست‌وجو برمی‌گردد.
        val manual = listOf(idOf("مسکن"))
        val cleared = view("", expanded = manual)
        assertEquals(listOf("مسکن"), cleared.parents.filter { it.expanded }.map { it.item.account.name })
        assertTrue(cleared.highlighted.isEmpty())
        // متن فقط-فاصله مثل نبود جست‌وجو: هیچ بازشدن خودکار یا برجستگی.
        val spaces = view("   ")
        assertTrue(spaces.parents.none { it.expanded })
        assertTrue(spaces.highlighted.isEmpty())
    }

    @Test
    fun flatGroupsHighlightEveryMatch() {
        val v = view("خودرو", group = "asset")
        assertFalse(v.hierarchical)
        assertTrue(v.flat.isNotEmpty())
        assertEquals(v.flat.toSet(), v.highlighted)
    }
}
