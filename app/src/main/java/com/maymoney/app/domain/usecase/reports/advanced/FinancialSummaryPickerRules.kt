package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FinancialSummaryPickerGroup
import com.maymoney.app.domain.model.FinancialSummaryPickerRow
import com.maymoney.app.domain.model.FinancialSummarySelection
import com.maymoney.app.domain.model.FinancialSummarySelectionKind
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * برگهٔ «انتخاب حساب از ساختار کدینگ» خلاصهٔ گزارش (`N` در `U9` + لایه‌های 175/182/184):
 * - زبانه‌ها: هشت گروه `sl`؛ ردیف بالا «گزارش تجمیعی کل X» با نشان «سرگروه».
 * - هزینه/درآمد: سرفصل‌های بی‌والد گروه («سرفصل‌های معین و حساب‌های تفصیلی X:»)، شکلک `picture` یا 📁، زیرعنوان «تفصیلی N»
 *   وقتی زیرحساب دارد (لایهٔ 184 نشان «معین» را برمی‌دارد) وگرنه نشان «معین» و «کد … • ۰ زیرمجموعه»؛ زیرحساب‌ها (📄، «کد …»)
 *   با لمس ردیف باز می‌شوند و در جست‌وجو همه باز است.
 * - گروه‌های دیگر: همهٔ حساب‌های گروه («حساب‌های تعریف‌شده در X:»)، 📄 و «کد …»؛ «حسابی در این دسته یافت نشد.».
 * - جست‌وجو: نام (بی‌حساسیت به حروف) یا کد. **اصلاح B17:** WebView `code.includes(q)` را روی حساب بی‌کد صدا می‌زند و با اولین
 *   حرف جست‌وجو کل گزارش از کار می‌افتد (React صفحه را خالی می‌کند)؛ Native حساب بی‌کد را فقط با نام می‌سنجد.
 */
object FinancialSummaryPickerRules {
    const val TITLE = "خلاصه گزارشات"
    const val SUBTITLE = "از سرگروه کل تا گروه‌های اصلی و حساب‌های تفصیلی"
    const val NOTHING_SELECTED = "هیچ حسابی انتخاب نشده"
    const val NO_ACCOUNT = "حسابی در این دسته یافت نشد."

    val groups: List<FinancialSummaryPickerGroup> = FinancialSummaryRules.GROUP_LABELS.map { FinancialSummaryPickerGroup(it.first, it.second) }

    fun isSideGroup(groupId: String): Boolean = groupId == "expense" || groupId == "income"

    fun topTitle(groupId: String): String = "گزارش تجمیعی کل ${FinancialSummaryRules.groupLabel(groupId)}"

    fun heading(groupId: String): String = if (isSideGroup(groupId)) {
        "سرفصل‌های معین و حساب‌های تفصیلی ${FinancialSummaryRules.groupLabel(groupId)}:"
    } else {
        "حساب‌های تعریف‌شده در ${FinancialSummaryRules.groupLabel(groupId)}:"
    }

    private fun code(account: Account): String = ReportCalendar.fa(account.code ?: "")

    private fun codeLine(account: Account): String = "کد ${code(account)}".trim()

    private fun matches(account: Account, query: String): Boolean {
        if (query.isEmpty()) return true
        val q = query.lowercase()
        return (account.name ?: "").lowercase().contains(q) || (account.code?.contains(q) == true)
    }

    private fun leaf(account: Account): FinancialSummaryPickerRow =
        FinancialSummaryPickerRow(account, emptyList(), account.picture?.takeIf { it.isNotEmpty() } ?: "📄", codeLine(account), false)

    /** ردیف‌های زبانهٔ [groupId] با جست‌وجوی [query]. */
    fun rows(groupId: String, accounts: List<Account>, query: String): List<FinancialSummaryPickerRow> {
        if (!isSideGroup(groupId)) return accounts.filter { it.group == groupId && matches(it, query) }.map(::leaf)
        return accounts.filter { it.group == groupId && it.parentId == null }.mapNotNull { parent ->
            val children = accounts.filter { parent.id != null && it.parentId == parent.id }
            if (query.isNotEmpty() && !matches(parent, query) && children.none { matches(it, query) }) return@mapNotNull null
            val subtitle = if (children.isNotEmpty()) "تفصیلی ${ReportCalendar.fa(children.size)}"
            else "کد ${code(parent)} • ${ReportCalendar.fa(children.size)} زیرمجموعه".replace("  ", " ")
            FinancialSummaryPickerRow(
                parent, children.map(::leaf), parent.picture?.takeIf { it.isNotEmpty() } ?: "📁", subtitle, moeinBadge = children.isEmpty(),
            )
        }
    }

    /** انتخاب معین [account]. */
    fun parent(account: Account): FinancialSummarySelection =
        FinancialSummarySelection(FinancialSummarySelectionKind.PARENT_CATEGORY, account.group ?: "", account.name ?: "", account.id)

    /** انتخاب تفصیلی [account]. */
    fun tafsili(account: Account): FinancialSummarySelection =
        FinancialSummarySelection(FinancialSummarySelectionKind.TAFSILI_ACCOUNT, account.group ?: "", account.name ?: "", account.id)

    /** آیا [row] همان [selection] است (`c.accountId === id || c.name === name`). */
    fun isSelected(selection: FinancialSummarySelection?, kind: FinancialSummarySelectionKind, account: Account): Boolean =
        selection != null && selection.kind == kind && (selection.accountId != null && selection.accountId == account.id || selection.name == account.name)
}
