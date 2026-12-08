package com.maymoney.app.accounts

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.AccountsPageView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.usecase.accounts.AccountsPageRules
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * صفحهٔ «سرفصل حساب‌ها» (۵f) در برابر `I9` واقعی WebView: `accounts-page-reference.json` (سرفصل‌های پیش‌فرض با
 * سنجاق/غیرفعال/والد گم‌شده/شخص/سرگروه بی‌زیرمجموعه و متن دیدنی هر کارت در Chromium برای هر گروه، باز کردن سرگروه و
 * جست‌وجوها).
 */
class AccountsPageRulesTest {
    private val reference: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/accounts/accounts-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private val items: List<PickerAccount> by lazy {
        reference["accounts"]!!.jsonArray.mapIndexed { i, o ->
            val account = AccountJsonMapper.fromJson(o.jsonObject, i)
            PickerAccount(account, AccountExtraFields.isExplicitRoot(account), AccountExtraFields.description(account), null)
        }
    }

    private fun idOf(name: String, group: String): LegacyId =
        items.first { it.account.name == name && it.account.group == group && it.explicitRoot }.account.id!!

    private fun ref(view: String) = reference["views"]!!.jsonObject[view]!!.jsonObject

    private fun strings(o: JsonObject, key: String) = o[key]!!.jsonArray.map { it.jsonPrimitive.content }

    private fun lines(p: PickerAccount, childCount: Int?): List<String> {
        val out = mutableListOf(p.account.name.orEmpty())
        if (childCount != null && childCount > 0) {
            out += "تفصیلی " + Numbers.toPersianDigits(childCount.toString())
        } else if (AccountsPageRules.showsCode(p)) {
            out += "کد " + p.account.code
        }
        if (childCount == null && !p.description.isNullOrEmpty()) out += p.description!!
        return out
    }

    private fun dim(p: PickerAccount) = if (AccountsPageRules.isDimmed(p)) "0.4" else "1"

    private fun assertMatches(name: String, view: AccountsPageView) {
        val r = ref(name)
        assertEquals(name, strings(r, "tabs"), view.groups.map { it.label })
        assertEquals(name, r["active"]!!.jsonPrimitive.content, view.group.label)
        assertEquals(name, strings(r, "pinned"), view.pinned.map { it.account.picture.orEmpty() + it.account.name.orEmpty() })
        val parents = r["parents"]!!.jsonArray.map { it.jsonObject }
        assertEquals(name, parents.size, view.parents.size)
        parents.zip(view.parents).forEach { (p, v) ->
            val label = name + " " + v.item.account.name
            assertEquals(label, strings(p, "lines"), lines(v.item, v.childCount))
            assertEquals(label, p["op"]!!.jsonPrimitive.content, dim(v.item))
            assertEquals(label, p["expanded"]!!.jsonPrimitive.boolean, v.expanded)
            assertEquals(label, p["system"]!!.jsonPrimitive.boolean, v.item.account.system == true)
            if (v.expanded) {
                val kids = p["children"]!!.jsonArray.map { it.jsonObject }
                assertEquals(label, kids.map { strings(it, "lines") }, v.children.map { lines(it, null) })
                assertEquals(label, kids.map { it["op"]!!.jsonPrimitive.content }, v.children.map(::dim))
                assertEquals(label, kids.map { it["pinned"]!!.jsonPrimitive.boolean }, v.children.map { it.account.pinned == true })
                assertEquals(label, kids.map { it["menu"]!!.jsonPrimitive.boolean }, v.children.map { it.account.system != true })
                assertEquals(label, p["add"]!!.jsonPrimitive.content, "افزودن تفضیلی به «${v.item.account.name}» +")
            }
        }
        val flat = r["flat"]!!.jsonArray.map { it.jsonObject }
        assertEquals(name, flat.map { strings(it, "lines") }, view.flat.map { lines(it, null) })
        assertEquals(name, flat.map { it["op"]!!.jsonPrimitive.content }, view.flat.map(::dim))
        assertEquals(name, flat.map { it["pinned"]!!.jsonPrimitive.boolean }, view.flat.map { it.account.pinned == true })
        assertEquals(name, flat.map { it["system"]!!.jsonPrimitive.boolean }, view.flat.map { it.account.system == true })
        val add = if (view.hierarchical) "افزودن دسته/گروه اصلی جدید به «${view.group.label}» +" else "افزودن حساب جدید به «${view.group.label}» +"
        assertEquals(name, strings(r, "adds"), listOf(add))
    }

    @Test
    fun expenseTreeMatchesTheWebView() {
        val view = AccountsPageRules.view(items, AccountsPageRules.INITIAL_GROUP, "", emptyList())
        assertTrue(view.hierarchical)
        assertMatches("expense", view)
        // شمارندهٔ زنده فقط در اولین نما (238 پس از تعویض زبانه آن را کهنه نگه می‌دارد)؛ غیرفعال‌ها هم شمرده می‌شوند.
        assertEquals(ref("expense")["count"]!!.jsonPrimitive.content, Numbers.toPersianDigits(view.total.toString()) + " سرفصل/حساب")
        assertEquals(items.count { it.account.group == "expense" }, view.total)
        // سرگروه بی‌زیرمجموعه «کد 520» را نشان می‌دهد و سرگروه غیرفعال «مسکن» کم‌رنگ است.
        assertTrue(view.parents.any { it.childCount == 0 && AccountsPageRules.showsCode(it.item) })
        assertTrue(view.parents.any { AccountsPageRules.isDimmed(it.item) })
    }

    @Test
    fun expandingOneParentAtATimeMatchesTheWebView() {
        val food = idOf("اغذیه", "expense")
        val housing = idOf("مسکن", "expense")
        val open1 = AccountsPageRules.toggle(emptyList(), food)
        assertMatches("expenseOpen1", AccountsPageRules.view(items, "expense", "", open1))
        val openHousing = AccountsPageRules.toggle(open1, housing)
        assertEquals(listOf(housing), openHousing)
        assertMatches("expenseOpenMaskan", AccountsPageRules.view(items, "expense", "", openHousing))
        assertEquals(emptyList<LegacyId>(), AccountsPageRules.toggle(openHousing, housing))
        assertMatches("incomeOpen", AccountsPageRules.view(items, "income", "", listOf(idOf("حقوق", "income"))))
        assertMatches("income", AccountsPageRules.view(items, "income", "", emptyList()))
    }

    @Test
    fun searchMatchesTheWebView() {
        val food = listOf(idOf("اغذیه", "expense"))
        assertMatches("searchNanOpenMaskan", AccountsPageRules.view(items, "expense", "نان", listOf(idOf("مسکن", "expense"))))
        assertMatches("searchNanOpen1", AccountsPageRules.view(items, "expense", "نان", food))
        // فقط-فاصله: سرگروه‌ها فیلتر نمی‌شوند ولی زیرمجموعه‌های سرگروه باز خالی می‌شوند.
        val spaces = AccountsPageRules.view(items, "expense", "  ", food)
        assertMatches("searchSpaces", spaces)
        assertTrue(spaces.parents.first { it.expanded }.children.isEmpty())
        assertMatches("searchCode", AccountsPageRules.view(items, "expense", "5010", food))
        assertMatches("searchGhaz", AccountsPageRules.view(items, "expense", "غذ", food))
        assertMatches("assetSearch", AccountsPageRules.view(items, "asset", "خودرو", emptyList()))
        assertMatches("personSearchLower", AccountsPageRules.view(items, "person", "sa", emptyList()))
    }

    @Test
    fun flatGroupsMatchTheWebView() {
        for (group in listOf("asset", "bank", "person", "cash", "liability", "equity")) {
            val view = AccountsPageRules.view(items, group, "", emptyList())
            assertFalse(group, view.hierarchical)
            assertMatches(group, view)
            assertEquals(group, items.count { it.account.group == group }, view.total)
        }
    }

    @Test
    fun pinnedIncludesInactiveAndMissingParentButNotRoots() {
        val expense = AccountsPageRules.view(items, "expense", "زیرمجموعه‌ای-که-نیست", emptyList())
        // سنجاق‌شده‌ها به جست‌وجو وابسته نیستند؛ حساب بی‌کلید parentId (شناسهٔ ۶) سنجاق‌شده است ولی در درخت نیست.
        assertEquals(listOf("خرید روزانه و سوپرمارکت", "رستوران و فست‌فود"), expense.pinned.map { it.account.name })
        assertTrue(expense.parents.isEmpty())
        val asset = AccountsPageRules.view(items, "asset", "", emptyList())
        assertEquals(listOf("مسکن", "خودرو شخصی"), asset.pinned.map { it.account.name })
    }
}
