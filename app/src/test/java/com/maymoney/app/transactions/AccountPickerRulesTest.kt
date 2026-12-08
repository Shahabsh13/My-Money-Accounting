package com.maymoney.app.transactions

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * انتخابگر درختی حساب (۵ه-۱) در برابر `Mr` واقعی WebView: `picker-reference.json` با سرفصل‌های پیش‌فرض پس از اولین
 * اجرا و متن دیدنی انتخابگر «پرداخت به:» / «از حساب:» در Chromium (زبانه‌ها، شمارنده، سرگروه‌ها با «تفصیلی N»،
 * زیرمجموعه‌های باز، جست‌وجو و فهرست ساده).
 */
class AccountPickerRulesTest {
    private val reference: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/transactions/picker-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private fun items(): List<PickerAccount> = reference["accounts"]!!.jsonArray.mapIndexed { i, o ->
        val account = AccountJsonMapper.fromJson(o.jsonObject, i)
        PickerAccount(account, AccountExtraFields.isExplicitRoot(account), AccountExtraFields.description(account), null)
    }

    private fun ref(view: String) = reference["views"]!!.jsonObject[view]!!.jsonObject

    private fun strings(o: JsonObject, key: String) = o[key]!!.jsonArray.map { it.jsonPrimitive.content }

    private fun parentNames(view: AccountPickerView) = view.parents.map { it.item.account.name }

    private fun assertMatches(name: String, view: AccountPickerView) {
        val r = ref(name)
        assertEquals(name, strings(r, "tabs"), view.groups.map { it.label })
        val parents = r["parents"]!!.jsonArray.map { it.jsonObject }
        assertEquals(name, parents.map { it["name"]!!.jsonPrimitive.content }, parentNames(view))
        parents.zip(view.parents).forEach { (p, v) ->
            val sub = if (v.childCount > 0) "تفصیلی " + Numbers.toPersianDigits(v.childCount.toString()) else "(فاقد حساب تفصیلی)"
            assertEquals(name, p["sub"]!!.jsonPrimitive.content, sub)
            val expected = strings(p, "children")
            assertEquals(name + " " + v.item.account.name, expected, if (v.expanded) v.children.map { it.account.name } else emptyList<String>())
        }
        assertEquals(name, strings(r, "flat"), view.flat.map { it.account.name })
    }

    @Test
    fun expensePartyPickerMatchesTheWebView() {
        val items = items()
        val groups = AccountPickerRules.groups(AddTransactionRules.partyGroups("expense"))
        val group = AccountPickerRules.initialGroup(items, groups, null)
        assertEquals("expense", group)
        val view = AccountPickerRules.view(items, groups, group, "", emptyList(), null)
        assertMatches("expense", view)
        assertTrue(view.hierarchical)
        assertEquals("۹۲ سرفصل/حساب", Numbers.toPersianDigits(view.total.toString()) + " سرفصل/حساب")
        assertEquals(ref("expense")["count"]!!.jsonPrimitive.content, Numbers.toPersianDigits(view.total.toString()) + " سرفصل/حساب")
        assertTrue(view.pinned.isEmpty())

        val second = view.parents[1].item.account.id
        val expanded = AccountPickerRules.toggle(emptyList(), second)
        assertMatches("expenseOpen2", AccountPickerRules.view(items, groups, group, "", expanded, null))
        // لمس دوباره می‌بندد و لمس سرگروه دیگر فقط همان را باز می‌کند.
        assertEquals(emptyList<LegacyId>(), AccountPickerRules.toggle(expanded, second))
        assertEquals(listOf(view.parents[0].item.account.id!!), AccountPickerRules.toggle(expanded, view.parents[0].item.account.id))
    }

    @Test
    fun searchFiltersParentsAndChildrenLikeTheWebView() {
        val items = items()
        val groups = AccountPickerRules.groups(AddTransactionRules.partyGroups("expense"))
        for (query in listOf("نان", "بیمه", "5", "  ")) {
            assertMatches("search:$query", AccountPickerRules.view(items, groups, "expense", query, emptyList(), null))
        }
    }

    @Test
    fun flatGroupsAndWalletMatchTheWebViewWithTheLiveCount() {
        val items = items()
        val party = AccountPickerRules.groups(AddTransactionRules.partyGroups("expense"))
        val asset = AccountPickerRules.view(items, party, "asset", "", emptyList(), null)
        assertMatches("asset", asset)
        assertFalse(asset.hierarchical)
        // WebView شمارندهٔ کهنهٔ گروه قبلی (۹۲) را نگه می‌دارد؛ Native تعداد واقعی همین گروه را نشان می‌دهد.
        assertEquals(36, asset.total)
        val walletGroups = AccountPickerRules.groups(AddTransactionRules.walletGroups)
        val wallet = AccountPickerRules.view(items, walletGroups, AccountPickerRules.initialGroup(items, walletGroups, null), "", emptyList(), null)
        assertMatches("wallet", wallet)
        assertEquals(0, wallet.total)
        val cash = AccountPickerRules.view(items, walletGroups, "cash", "", emptyList(), null)
        assertEquals(listOf("صندوق اصلی"), cash.flat.map { it.account.name })
        // جست‌وجوی فهرست ساده روی نام، کد و شرح؛ متن فقط-فاصله فیلتر نمی‌کند.
        assertEquals(1, AccountPickerRules.view(items, walletGroups, "cash", "  ", emptyList(), null).flat.size)
        assertEquals(0, AccountPickerRules.view(items, walletGroups, "cash", "zz", emptyList(), null).flat.size)
    }

    @Test
    fun selectionPinnedAndExcludeRules() {
        val base = items()
        val child = base.first { it.account.name == "میوه و سبزیجات" }
        val root = base.first { it.account.name == "اغذیه" }
        val cash = base.first { it.account.name == "صندوق اصلی" }
        val items = base.map {
            if (it === child || it === root || it === cash) PickerAccount(it.account.copy(pinned = true), it.explicitRoot, it.description, null) else it
        }
        val groups = AccountPickerRules.groups(AddTransactionRules.partyGroups("expense"))
        // انتخاب‌شده: گروهش اولیه است و والدش باز.
        assertEquals("expense", AccountPickerRules.initialGroup(items, groups, child.account.id))
        assertEquals(listOf(root.account.id!!), AccountPickerRules.initialExpanded(items, child.account.id))
        val view = AccountPickerRules.view(items, groups, "expense", "", listOf(root.account.id!!), null)
        // سرگروه درختی سنجاق‌شده (parentId === null) در سنجاق‌شده‌ها نیست.
        assertEquals(listOf("میوه و سبزیجات"), view.pinned.map { it.account.name })
        assertTrue(view.parents.first().expanded)
        // با جست‌وجو سنجاق‌شده‌ها پنهان‌اند.
        assertTrue(AccountPickerRules.view(items, groups, "expense", "ن", emptyList(), null).pinned.isEmpty())
        // گروه انتخاب‌شدهٔ غیرمجاز: اولین زبانه.
        val walletGroups = AccountPickerRules.groups(AddTransactionRules.walletGroups)
        assertEquals("bank", AccountPickerRules.initialGroup(items, walletGroups, child.account.id))
        assertEquals("cash", AccountPickerRules.initialGroup(items, walletGroups, cash.account.id))
        // excludeId (انتقال): حساب ردیف دیگر نه در فهرست، نه در سنجاق‌شده‌ها.
        val excluded = AccountPickerRules.view(items, walletGroups, "cash", "", emptyList(), cash.account.id)
        assertTrue(excluded.flat.isEmpty())
        assertTrue(excluded.pinned.isEmpty())
        assertEquals(0, excluded.total)
        assertEquals(1, AccountPickerRules.view(items, walletGroups, "cash", "", emptyList(), null).pinned.size)
        // حساب غیرفعال دیده نمی‌شود.
        val inactive = items.map { if (it.account.id == child.account.id) PickerAccount(it.account.copy(active = false), false, null, null) else it }
        val withoutChild = AccountPickerRules.view(inactive, groups, "expense", "", listOf(root.account.id!!), null)
        assertEquals(91, withoutChild.total)
        assertEquals(5, withoutChild.parents.first().childCount)
    }

    @Test
    fun explicitNullParentIsReadFromExtraJson() {
        val items = items()
        assertEquals(19 + 0, items.count { it.explicitRoot && it.account.group == "expense" })
        assertTrue(items.filter { it.account.parentId != null }.none { it.explicitRoot })
        val json = LegacyJson.parseToJsonElement("""{"id":5,"group":"expense","name":"x","active":true}""").jsonObject
        assertFalse(AccountExtraFields.isExplicitRoot(AccountJsonMapper.fromJson(json, 0)))
        val described = LegacyJson.parseToJsonElement("""{"id":6,"group":"cash","name":"y","active":true,"description":"شرح","bankName":"ملت"}""").jsonObject
        val account = AccountJsonMapper.fromJson(described, 0)
        assertEquals("شرح", AccountExtraFields.description(account))
        assertEquals("ملت", AccountExtraFields.bankName(account))
        assertEquals(19, ref("expense")["parents"]!!.jsonArray.size)
        assertEquals(36, ref("asset")["flat"]!!.jsonArray.size)
        assertTrue(reference["accounts"]!!.jsonArray.size > 0 && reference["accounts"]!!.jsonArray[0].jsonObject["id"]!!.jsonPrimitive.int > 0)
    }
}
