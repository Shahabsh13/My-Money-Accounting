package com.maymoney.app.domain.usecase.accounts

import com.maymoney.app.domain.model.AccountsPageParent
import com.maymoney.app.domain.model.AccountsPageView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import java.util.Locale

/**
 * قواعد صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (`I9` در `067-inline.js`، با اسکریپت‌های 099/182). هیچ داده‌ای نمی‌نویسد.
 *
 * تفاوت‌ها با انتخابگر `Mr` ([AccountPickerRules]) که عمداً حفظ شده‌اند:
 * - `T`: **همهٔ** حساب‌های گروه، فعال و غیرفعال (غیرفعال فقط کم‌رنگ است) و شمارنده = `T.length`.
 * - زبانه‌ها همیشه هر هشت گروه `sl`؛ گروه اولیه «هزینه‌ها»؛ تعویض زبانه جست‌وجو و سرگروه باز را پاک می‌کند.
 * - سرگروه‌ها فقط با لمس باز می‌شوند (یکی در هر لحظه)؛ جست‌وجو چیزی را باز نمی‌کند.
 * - فیلتر سرگروه (`E`) فقط با `trim()` ناخالی: نام `toLowerCase().includes`، کد `includes` یا یکی از زیرمجموعه‌ها.
 * - زیرمجموعه‌ها و فهرست ساده با متن **خام** (`!g || name.toLowerCase().includes(g.toLowerCase()) || code.includes(g)`)؛
 *   پس متن فقط-فاصله زیرمجموعه/فهرست را خالی می‌کند ولی سرگروه‌ها را نه؛ فهرست ساده روی `description` جست‌وجو نمی‌کند.
 * - سنجاق‌شده‌ها (`re`): `pinned` هم‌گروه (غیرفعال هم)، در درختی فقط `parentId !== null` (کلید ناموجود هم)، بدون
 *   وابستگی به جست‌وجو.
 */
object AccountsPageRules {
    /** گروه اولیهٔ صفحه (`useState("expense")`). */
    const val INITIAL_GROUP = "expense"

    /** لمس سرگروه (`x(ae => ae.includes(id) ? [] : [id])`). */
    fun toggle(expanded: List<LegacyId>, id: LegacyId?): List<LegacyId> = AccountPickerRules.toggle(expanded, id)

    /** کم‌رنگ (`opacity-40`) وقتی `active` truthy نیست. */
    fun isDimmed(item: PickerAccount): Boolean = item.account.active != true

    /**
     * سطر «کد X» زیر نام دیده می‌شود؟ اسکریپت 182 کد حساب‌هایی با `parentId != null` را پنهان می‌کند و برچسب «کد X»
     * سرفصل بی‌والد در WebView دیده می‌ماند (اندازه‌گیری‌شده در فهرست ساده و سرگروه بی‌زیرمجموعه).
     */
    fun showsCode(item: PickerAccount): Boolean = item.account.parentId == null && !item.account.code.isNullOrEmpty()

    fun view(items: List<PickerAccount>, groupId: String, query: String, expanded: List<LegacyId>): AccountsPageView {
        val groups = AccountPickerRules.GROUPS
        val group = groups.firstOrNull { it.id == groupId } ?: groups[0]
        val hierarchical = group.id == "expense" || group.id == "income"
        val t = items.filter { it.account.group == group.id }
        val pinned = t.filter { it.account.pinned == true && (!hierarchical || !it.explicitRoot) }
        val lowerQuery = query.lowercase(Locale.ROOT)
        fun rawMatch(p: PickerAccount) = query.isEmpty() ||
            p.account.name.orEmpty().lowercase(Locale.ROOT).contains(lowerQuery) || p.account.code.orEmpty().contains(query)
        if (!hierarchical) {
            return AccountsPageView(groups, group, false, t.size, pinned, emptyList(), t.filter(::rawMatch))
        }
        val roots = t.filter { it.explicitRoot }
        fun childrenOf(root: PickerAccount) = t.filter { it.account.parentId != null && it.account.parentId == root.account.id }
        fun trimmedMatch(p: PickerAccount) =
            p.account.name.orEmpty().lowercase(Locale.ROOT).contains(lowerQuery) || p.account.code.orEmpty().contains(lowerQuery)
        val visible = if (query.trim().isEmpty()) roots else roots.filter { root -> trimmedMatch(root) || childrenOf(root).any(::trimmedMatch) }
        val parents = visible.map { root ->
            val children = childrenOf(root)
            val open = root.account.id != null && root.account.id in expanded
            AccountsPageParent(root, children.size, open, if (open) children.filter(::rawMatch) else emptyList())
        }
        return AccountsPageView(groups, group, true, t.size, pinned, parents, emptyList())
    }
}
