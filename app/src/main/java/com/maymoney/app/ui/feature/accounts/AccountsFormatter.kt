package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.core.format.AccountCodeDisplay
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.AccountsPageView
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi

/**
 * نگاشت خالص [AccountsPageView] به متن‌های صفحه، همان‌طور که `I9` (با 099/182) نمایش می‌دهد؛ کد حساب هرگز (B197).
 * کم‌رنگی ([dimmed]) را ViewModel از قواعد دامنه می‌دهد (لایهٔ ui جز ViewModel به use case وابسته نیست).
 */
class AccountsFormatter(
    private val dimmed: (PickerAccount) -> Boolean,
) {
    fun count(total: Int): String = Numbers.toPersianDigits(total.toString()) + " سرفصل/حساب"

    fun pinnedCount(size: Int): String = Numbers.toPersianDigits(size.toString()) + " / ۱۵"

    /** «تفصیلی N» (099 از «کد X · N زیرمجموعه»)؛ کد حساب هیچ‌جا دیده نمی‌شود (B197: WebView «کد X» سرفصل بی‌والد را نشان می‌داد). */
    @Suppress("UNUSED_PARAMETER")
    fun detail(item: PickerAccount, childCount: Int): String? =
        if (childCount > 0) AccountCodeDisplay.detailCount(childCount) else null

    /** N33 (۲۰۲۷-۰۱-۰۲): نام تراشهٔ سنجاق‌شده حداکثر [CHIP_NAME_MAX] نویسه، بیشتر ⇒ بریده با «…». */
    fun chipName(name: String): String {
        val n = name.trim()
        return if (n.length <= CHIP_NAME_MAX) n else n.take(CHIP_NAME_MAX).trimEnd() + "…"
    }

    fun row(item: PickerAccount, key: Int, childCount: Int = 0, withDescription: Boolean = true, matched: Boolean = false) = AccountRowUi(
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
        matched = matched,
        chipName = chipName(item.account.name.orEmpty()),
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
            AccountsParentUi(
                row(p.item, keyOf(p.item), p.childCount, withDescription = false, matched = p.item in view.highlighted),
                p.expanded,
                p.children.map { row(it, keyOf(it), matched = it in view.highlighted) },
            )
        },
        flat = view.flat.map { row(it, keyOf(it), matched = it in view.highlighted) },
        menuKey = menuKey,
        themeRaw = themeRaw,
    )

    companion object {
        /** N33: سقف نویسه‌های نام تراشهٔ سنجاق‌شده. */
        const val CHIP_NAME_MAX = 12
    }
}
