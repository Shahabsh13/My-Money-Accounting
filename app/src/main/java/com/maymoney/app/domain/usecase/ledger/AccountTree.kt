package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountKeys
import com.maymoney.app.domain.model.AccountRef
import com.maymoney.app.domain.model.LegacyId

/**
 * درخت حساب‌ها، معادل `buildAccountTree` در accounts.js:
 * - حساب بی‌نام در فهرست نام‌ها و فرزندان ثبت نمی‌شود، ولی می‌تواند والد باشد؛
 * - مجموعهٔ نام هر حساب = نام خودش + نام همهٔ نوادگان (کلید `nameKey`)؛ حافظه با شناسه، پس شناسهٔ تکراری
 *   همان مجموعهٔ اولی را می‌گیرد؛
 * - `byNameLower`: برای نام تکراری آخرین حساب برنده است.
 *
 * تفاوت عمدی: چرخهٔ والد/فرزند (دادهٔ خراب) در JS به سرریز پشته می‌رسد؛ این‌جا چرخه قطع می‌شود.
 *
 * **B156 — پیوند با شناسه:** کنار نام‌ها، شناسه‌های پیوندپذیر هر حساب و نوادگانش ([descendantIdsById]) و نمایهٔ «شناسه ⇒ حساب»
 * ([linkById]: فقط شناسهٔ غیر null و یکتا، همان قاعدهٔ `AccountLinkResolver`). [ref] مرجع یک فیلد سند را می‌سازد: شناسه فقط وقتی معتبر
 * است که حسابش هنوز همان نام فیلد را دارد (نام‌ها با تغییر نام از راه شناسه هم‌گام‌اند؛ شناسهٔ کهنهٔ سندی که در حافظه ویرایش شده به
 * نام برمی‌گردد)، وگرنه تطبیق با نام مثل پیش.
 */
class AccountTree(accounts: List<Account>) {
    /** مجموعهٔ کلید نام‌های هر شناسه (خود + نوادگان). */
    val descendantsById: Map<LegacyId?, Set<String>>

    /** B156: شناسه‌های پیوندپذیر هر شناسه (خود + نوادگان). */
    val descendantIdsById: Map<LegacyId?, Set<String>>

    /** حساب با کلید نام (آخرین حساب هم‌نام). */
    val byNameLower: Map<String, Account>

    /** B156: حساب با شناسهٔ پیوندپذیر (غیر null و یکتا). */
    val linkById: Map<String, Account>

    init {
        val byName = LinkedHashMap<String, Account>()
        val children = LinkedHashMap<LegacyId, MutableList<Account>>()
        for (account in accounts) {
            if (account.name.isNullOrEmpty()) continue
            byName[JsText.nameKey(account.name)] = account
            val parent = account.parentId
            if (parent != null) children.getOrPut(parent) { mutableListOf() }.add(account)
        }
        val idCounts = accounts.mapNotNull { it.id?.text }.groupingBy { it }.eachCount()
        linkById = accounts.filter { it.id != null && idCounts[it.id.text] == 1 }.associateBy { it.id!!.text }
        val memo = HashMap<LegacyId?, Set<String>>()
        val idMemo = HashMap<LegacyId?, Set<String>>()
        val inProgress = HashSet<LegacyId?>()
        fun collect(account: Account): Set<String> {
            memo[account.id]?.let { return it }
            if (!inProgress.add(account.id)) return emptySet()
            val names = LinkedHashSet<String>()
            val ids = LinkedHashSet<String>()
            val own = JsText.nameKey(account.name)
            if (own.isNotEmpty()) names.add(own)
            account.id?.text?.takeIf { linkById.containsKey(it) }?.let(ids::add)
            account.id?.let { id ->
                children[id]?.forEach { child ->
                    names.addAll(collect(child))
                    ids.addAll(idMemo[child.id].orEmpty())
                }
            }
            inProgress.remove(account.id)
            memo[account.id] = names
            idMemo[account.id] = ids
            return names
        }
        accounts.forEach { collect(it) }
        descendantsById = memo
        descendantIdsById = idMemo
        byNameLower = byName
    }

    /** گروه حساب با نام (معادل `accountGroup`): نام خالی یا فهرست خالی ⇒ null. */
    fun groupOf(name: String?, hasAccounts: Boolean): String? {
        if (name.isNullOrEmpty() || !hasAccounts) return null
        return byNameLower[JsText.nameKey(name)]?.group
    }

    /**
     * B156: گروه سرفصل فیلد با شناسهٔ پیوند [id] (اگر معتبر است) وگرنه با نام مثل [groupOf].
     */
    fun groupOf(name: String?, id: String?, hasAccounts: Boolean): String? {
        if (name.isNullOrEmpty() || !hasAccounts) return null
        return linked(name, id)?.group ?: groupOf(name, hasAccounts)
    }

    /** B156: حسابی که شناسهٔ [id] فیلدی با نام [name] به آن معتبر پیوند دارد، یا null. */
    fun linked(name: String?, id: String?): Account? {
        if (id == null) return null
        val account = linkById[id] ?: return null
        return account.takeIf { JsText.nameKey(it.name) == JsText.nameKey(name) }
    }

    /** B156: مرجع یک فیلد سند ([normalize] کلید نام همان قاعدهٔ محل فراخوانی است). */
    fun ref(name: String?, id: String?, normalize: (String?) -> String = JsText::nameKey): AccountRef =
        AccountRef(linked(name, id)?.let { id }, normalize(name))

    /** B156: کلیدهای [account] و نوادگانش ([names] پیش‌فرض همان [descendantsById]). */
    fun keysOf(account: Account?, names: Set<String>? = null): AccountKeys {
        val nameSet = names ?: descendantsById[account?.id] ?: setOf(JsText.nameKey(account?.name))
        val ids = if (account == null) emptySet() else descendantIdsById[account.id] ?: setOfNotNull(account.id?.text?.takeIf { linkById.containsKey(it) })
        return AccountKeys(nameSet, ids)
    }
}
