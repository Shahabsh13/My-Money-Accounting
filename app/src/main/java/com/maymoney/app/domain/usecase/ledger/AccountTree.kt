package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId

/**
 * درخت حساب‌ها، معادل `buildAccountTree` در accounts.js:
 * - حساب بی‌نام در فهرست نام‌ها و فرزندان ثبت نمی‌شود، ولی می‌تواند والد باشد؛
 * - مجموعهٔ نام هر حساب = نام خودش + نام همهٔ نوادگان (کلید `nameKey`)؛ حافظه با شناسه، پس شناسهٔ تکراری
 *   همان مجموعهٔ اولی را می‌گیرد؛
 * - `byNameLower`: برای نام تکراری آخرین حساب برنده است.
 *
 * تفاوت عمدی: چرخهٔ والد/فرزند (دادهٔ خراب) در JS به سرریز پشته می‌رسد؛ این‌جا چرخه قطع می‌شود.
 */
class AccountTree(accounts: List<Account>) {
    /** مجموعهٔ کلید نام‌های هر شناسه (خود + نوادگان). */
    val descendantsById: Map<LegacyId?, Set<String>>

    /** حساب با کلید نام (آخرین حساب هم‌نام). */
    val byNameLower: Map<String, Account>

    init {
        val byName = LinkedHashMap<String, Account>()
        val children = LinkedHashMap<LegacyId, MutableList<Account>>()
        for (account in accounts) {
            if (account.name.isNullOrEmpty()) continue
            byName[JsText.nameKey(account.name)] = account
            val parent = account.parentId
            if (parent != null) children.getOrPut(parent) { mutableListOf() }.add(account)
        }
        val memo = HashMap<LegacyId?, Set<String>>()
        val inProgress = HashSet<LegacyId?>()
        fun collect(account: Account): Set<String> {
            memo[account.id]?.let { return it }
            if (!inProgress.add(account.id)) return emptySet()
            val names = LinkedHashSet<String>()
            val own = JsText.nameKey(account.name)
            if (own.isNotEmpty()) names.add(own)
            account.id?.let { id -> children[id]?.forEach { child -> names.addAll(collect(child)) } }
            inProgress.remove(account.id)
            memo[account.id] = names
            return names
        }
        accounts.forEach { collect(it) }
        descendantsById = memo
        byNameLower = byName
    }

    /** گروه حساب با نام (معادل `accountGroup`): نام خالی یا فهرست خالی ⇒ null. */
    fun groupOf(name: String?, hasAccounts: Boolean): String? {
        if (name.isNullOrEmpty() || !hasAccounts) return null
        return byNameLower[JsText.nameKey(name)]?.group
    }
}
