package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountKeys
import com.maymoney.app.domain.model.AccountRef

/**
 * «زمینه»ی یک حساب برای گام سند (معادل `buildContexts` در ledger.js): مجموعهٔ نام‌ها، گروه، مانده‌ی
 * اولیهٔ جمع‌شده با فرزندان و سه پرچم ویژهٔ هسته.
 *
 * **B156:** [keys] شناسه‌های پیوندپذیر خود و نوادگان را هم دارد و [tree] مرجع فیلدهای سند را می‌سازد ([ref])؛ گام سند با [has] سند را
 * به حساب می‌بندد: فیلد دارای شناسهٔ معتبر فقط با شناسه، فیلد بی‌شناسه با نام (مثل ledger.js). ماندهٔ اولیه هم فقط حساب‌های همین
 * درخت را با شناسه جمع می‌کند (حساب بی‌شناسهٔ پیوندپذیر با نام)، پس دو سرفصل هم‌نام ماندهٔ اولیهٔ هم را نمی‌گیرند.
 */
data class AccountContext(
    val account: Account,
    val names: Set<String>,
    val group: String?,
    val initialBalance: Long,
    val receivableDocuments: Boolean,
    val payableDocuments: Boolean,
    val feeAccountTouched: Boolean,
    val keys: AccountKeys = AccountKeys(names, emptySet()),
    val tree: AccountTree? = null,
) {
    /** B156: مرجع فیلد سند. */
    fun ref(name: String?, id: String?): AccountRef = tree?.ref(name, id) ?: AccountRef(null, JsText.nameKey(name))

    /** B156: آیا فیلد سند ([name]، شناسهٔ [id]) به این حساب (یا نوادگانش) می‌رسد؟ */
    fun has(name: String?, id: String?): Boolean = keys.has(ref(name, id))

    /** گروه‌های نقد و دارایی که در هسته یک شاخه‌اند. */
    val isLiquid: Boolean get() = group == "bank" || group == "cash" || group == "asset"

    companion object {
        /** نام‌های ثابت هسته (SPECIAL_KEYS در ledger.js)، به همان ترتیب. */
        val SPECIAL_KEYS: List<String> = listOf(
            "اسناد دریافتنی",
            "اسناد پرداختنی",
            "چک ها و اسناد پرداختنی",
            "هزینه کارمزد و بهره",
            "کارمزد و بهره",
            "کارمزد انتقال و خدمات بانکی",
            "کارمزد پوز و درگاه پرداخت",
            "کارمزد بانکی",
        ).map { JsText.nameKey(it) }

        /** ساخت زمینه‌ی همهٔ حساب‌ها به همان ترتیب. */
        fun buildAll(accounts: List<Account>, tree: AccountTree = AccountTree(accounts)): List<AccountContext> =
            accounts.map { account ->
                val names = tree.descendantsById[account.id] ?: setOf(JsText.nameKey(account.name))
                val keys = tree.keysOf(account, names)
                var initial = 0L
                for (item in accounts) {
                    val itemId = item.id?.text?.takeIf { tree.linkById.containsKey(it) }
                    val inTree = if (itemId != null) itemId in keys.ids else names.contains(JsText.nameKey(item.name))
                    if (item.id == account.id || inTree) initial += item.initialBalance ?: 0L
                }
                val nameText = account.name ?: ""
                AccountContext(
                    account = account,
                    names = names,
                    group = account.group,
                    initialBalance = initial,
                    receivableDocuments = names.contains("اسناد دریافتنی") || nameText.contains("اسناد دریافتنی"),
                    payableDocuments = names.contains("اسناد پرداختنی") || names.contains("چک ها و اسناد پرداختنی") ||
                        nameText.contains("اسناد پرداختنی"),
                    feeAccountTouched = SPECIAL_KEYS.drop(3).any { names.contains(it) },
                    keys = keys,
                    tree = tree,
                )
            }
    }
}
