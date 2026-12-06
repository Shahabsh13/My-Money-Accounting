package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account

/**
 * «زمینه»ی یک حساب برای گام سند (معادل `buildContexts` در ledger.js): مجموعهٔ نام‌ها، گروه، مانده‌ی
 * اولیهٔ جمع‌شده با فرزندان و سه پرچم ویژهٔ هسته.
 */
data class AccountContext(
    val account: Account,
    val names: Set<String>,
    val group: String?,
    val initialBalance: Long,
    val receivableDocuments: Boolean,
    val payableDocuments: Boolean,
    val feeAccountTouched: Boolean,
) {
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
                var initial = 0L
                for (item in accounts) {
                    if (item.id == account.id || names.contains(JsText.nameKey(item.name))) initial += item.initialBalance ?: 0L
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
                )
            }
    }
}
