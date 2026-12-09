package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.AccountsPageView
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi

/**
 * نگاشت خالص [AccountsPageView] به متن‌های صفحه، همان‌طور که `I9` (با 099/182) نمایش می‌دهد. قاعدهٔ «کد X» دیدنی
 * ([showsCode]) و کم‌رنگی ([dimmed]) را ViewModel از قواعد دامنه می‌دهد (لایهٔ ui جز ViewModel به use case وابسته نیست).
 */
class AccountsFormatter(
    private val showsCode: (PickerAccount) -> Boolean,
    private val dimmed: (PickerAccount) -> Boolean,
) {
    fun count(total: Int): String = Numbers.toPersianDigits(total.toString()) + " سرفصل/حساب"

    fun pinnedCount(size: Int): String = Numbers.toPersianDigits(size.toString()) + " / ۱۵"

    /** «تفصیلی N» (099 از «کد X · N زیرمجموعه»)، وگرنه «کد X» برای سرفصل بی‌والد (182 بقیه را پنهان می‌کند). */
    fun detail(item: PickerAccount, childCount: Int): String? = when {
        childCount > 0 -> "تفصیلی " + Numbers.toPersianDigits(childCount.toString())
        showsCode(item) -> "کد " + item.account.code
        else -> null
    }

    fun row(item: PickerAccount, key: Int, childCount: Int = 0, withDescription: Boolean = true) = AccountRowUi(
        key = key,
        name = item.account.name.orEmpty(),
        picture = item.account.picture.orEmpty(),
        detail = detail(item, childCount),
        description = if (withDescription) item.description?.takeIf { it.isNotEmpty() } else null,
        pinned = item.account.pinned == true,
        dimmed = dimmed(item),
        system = item.account.system == true,
        bankBackground = item.bankLogo?.background,
        bankLogo = item.bankLogo?.image,
    )

    fun state(view: AccountsPageView, keyOf: (PickerAccount) -> Int, query: String, menuKey: Int?, themeRaw: String?) = AccountsUiState(
        loaded = true,
        tabs = view.groups.map { PickerTabUi(it.id, it.label, it.iconName, it.id == view.group.id) },
        groupLabel = view.group.label,
        query = query,
        countText = count(view.total),
        pinnedCountText = pinnedCount(view.pinned.size),
        pinned = view.pinned.map { row(it, keyOf(it)) },
        hierarchical = view.hierarchical,
        parents = view.parents.map { p ->
            AccountsParentUi(row(p.item, keyOf(p.item), p.childCount, withDescription = false), p.expanded, p.children.map { row(it, keyOf(it)) })
        },
        flat = view.flat.map { row(it, keyOf(it)) },
        menuKey = menuKey,
        themeRaw = themeRaw,
    )
}
