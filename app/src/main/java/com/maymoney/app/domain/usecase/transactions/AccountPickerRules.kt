package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.AccountPickerGroup
import com.maymoney.app.domain.model.AccountPickerParent
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import java.util.Locale

/**
 * قواعد انتخابگر درختی حساب `Mr` در `067-inline.js` (همان‌طور که فرم ثبت سند از راه `W4` آن را باز می‌کند:
 * `allowParentSelection = false`، بدون گروه پیش‌فرض). فقط-خواندنی: هیچ داده‌ای نمی‌نویسد.
 *
 * - گروه‌ها: `sl` به همان ترتیب، فیلترشده با گروه‌های مجاز.
 * - `Q`: حساب‌های `active` (truthy)، هم‌گروه و غیر از [excludeId] (`xe.id !== f`).
 * - درختی (`K`) فقط هزینه/درآمد: سرگروه‌ها `parentId === null` صریح؛ زیرمجموعه‌ها `parentId === id`.
 * - جست‌وجو: نام با `toLowerCase().includes`، کد با `includes`؛ در درختی سرگروهی که خودش یا یکی از زیرمجموعه‌هایش
 *   بخورد می‌ماند و با متن جست‌وجو (حتی فقط فاصله) همهٔ سرگروه‌ها باز و زیرمجموعه‌ها فیلتر می‌شوند؛ فیلتر سرگروه‌ها و
 *   فهرست ساده فقط وقتی `trim()` ناخالی است اعمال می‌شود.
 * - سنجاق‌شده‌ها (`ne`): از همهٔ حساب‌ها، `active && pinned`، هم‌گروه، غیر از [excludeId] و (غیر هزینه/درآمد یا
 *   `parentId !== null`)؛ فقط وقتی متن جست‌وجو خالی است.
 */
object AccountPickerRules {
    val GROUPS: List<AccountPickerGroup> = listOf(
        AccountPickerGroup("expense", "هزینه‌ها", "5", "TrendingDown"),
        AccountPickerGroup("income", "درآمدها", "4", "TrendingUp"),
        AccountPickerGroup("bank", "بانک‌ها", "120", "Landmark"),
        AccountPickerGroup("cash", "صندوق‌ها", "110", "Banknote"),
        AccountPickerGroup("person", "اشخاص", "130", "Users"),
        AccountPickerGroup("asset", "دارایی‌ها", "140", "Gem"),
        AccountPickerGroup("liability", "بدهی‌ها", "200", "HandCoins"),
        AccountPickerGroup("equity", "سرمایه", "300", "BadgeDollarSign"),
    )

    /** زبانه‌ها (`T`): بدون گروه مجاز همهٔ `sl`. */
    fun groups(allowed: List<String>?): List<AccountPickerGroup> =
        if (allowed.isNullOrEmpty()) GROUPS else GROUPS.filter { it.id in allowed }

    /** گروه اولیه (`I`): گروه حساب انتخاب‌شده اگر مجاز است، وگرنه گروه پیش‌فرض مجاز، وگرنه اولین زبانه. */
    fun initialGroup(items: List<PickerAccount>, groups: List<AccountPickerGroup>, selectedId: LegacyId?, defaultGroupId: String? = null): String {
        if (selectedId != null) {
            val selected = items.firstOrNull { it.account.id == selectedId }
            if (selected != null && groups.any { it.id == selected.account.group }) return selected.account.group!!
        }
        if (defaultGroupId != null && groups.any { it.id == defaultGroupId }) return defaultGroupId
        return groups.firstOrNull()?.id ?: "expense"
    }

    /** سرگروه‌های باز در شروع (`B`): والد حساب انتخاب‌شده. */
    fun initialExpanded(items: List<PickerAccount>, selectedId: LegacyId?): List<LegacyId> {
        if (selectedId == null) return emptyList()
        val parent = items.firstOrNull { it.account.id == selectedId }?.account?.parentId
        return if (parent != null) listOf(parent) else emptyList()
    }

    /** لمس سرگروه: فقط یکی باز می‌ماند (`A.includes(id) ? [] : [id]`). */
    fun toggle(expanded: List<LegacyId>, id: LegacyId?): List<LegacyId> =
        if (id == null || id in expanded) emptyList() else listOf(id)

    fun isHierarchical(groupId: String): Boolean = groupId == "expense" || groupId == "income"

    fun view(
        items: List<PickerAccount>,
        groups: List<AccountPickerGroup>,
        groupId: String,
        query: String,
        expanded: List<LegacyId>,
        excludeId: LegacyId?,
        hidePinned: Boolean = false,
    ): AccountPickerView {
        val group = GROUPS.firstOrNull { it.id == groupId } ?: groups.firstOrNull() ?: GROUPS[0]
        val hierarchical = isHierarchical(groupId)
        val q = items.filter { it.account.active == true && it.account.group == groupId && it.account.id != excludeId }
        val lower = query.lowercase(Locale.ROOT)
        val searching = query.trim().isNotEmpty()
        fun nameHas(p: PickerAccount) = p.account.name.orEmpty().lowercase(Locale.ROOT).contains(lower)
        fun codeHas(p: PickerAccount) = p.account.code.orEmpty().contains(lower)
        val pinned = if (hidePinned || query.isNotEmpty()) {
            emptyList()
        } else {
            items.filter {
                it.account.active == true && it.account.pinned == true && it.account.id != excludeId &&
                    it.account.group == groupId && (!hierarchical || !it.explicitRoot)
            }
        }
        if (!hierarchical) {
            val flat = if (!searching) {
                q
            } else {
                q.filter { nameHas(it) || codeHas(it) || it.description?.lowercase(Locale.ROOT)?.contains(lower) == true }
            }
            return AccountPickerView(groups, group, false, q.size, pinned, emptyList(), flat)
        }
        val roots = q.filter { it.explicitRoot }
        val visibleRoots = if (!searching) {
            roots
        } else {
            roots.filter { root ->
                nameHas(root) || codeHas(root) || q.any { it.account.parentId != null && it.account.parentId == root.account.id && (nameHas(it) || codeHas(it)) }
            }
        }
        val parents = visibleRoots.map { root ->
            val children = q.filter { it.account.parentId != null && it.account.parentId == root.account.id }
            val shown = if (query.isNotEmpty()) {
                children.filter { it.account.name.orEmpty().lowercase(Locale.ROOT).contains(lower) || it.account.code.orEmpty().contains(query) }
            } else {
                children
            }
            AccountPickerParent(root, children.size, root.account.id in expanded || query.isNotEmpty(), shown)
        }
        return AccountPickerView(groups, group, true, q.size, pinned, parents, emptyList())
    }
}
