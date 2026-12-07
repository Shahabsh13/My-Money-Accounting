package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionExtras
import com.maymoney.app.domain.model.TransactionSortKey
import java.util.Locale

/** قواعد «آخرین تراکنش‌ها»: `qe`، `getTransactionIcon` اسکریپت 189، `loanVisual` اسکریپت 069 و جایگزینی 🏦 (106). */
object RecentTransactionRules {
    private val loanText = Regex("قسط|اقساط|وام|تسهیلات|خرید اقساطی")
    private val purchaseText = Regex("قسط خرید|خرید اقساطی|قرعه‌کشی")
    private val purchaseTypes = setOf("purchase", "lottery", "other_installment")

    fun kind(t: Transaction): RecentKind = when {
        t.isReversal == true -> RecentKind.Reversal
        t.type == "income" -> RecentKind.Income
        t.type == "expense" -> RecentKind.Expense
        t.type == "transfer" -> RecentKind.Transfer
        else -> RecentKind.Other
    }

    /** `Qr(t, s, "desc")` روی کلیدها (همان [TodayTransactionRules.compareDesc]). */
    fun compareDesc(t: TransactionSortKey, s: TransactionSortKey): Double = TodayTransactionRules.compareKeysDesc(t, s)

    private fun clean(value: String?): String = TodayTransactionRules.jsTrim((value ?: "").replace(Regex("\\s+"), " "))

    /** `normalize` اسکریپت 189: ارقام فارسی و عربی به لاتین و حروف کوچک. */
    private fun normalize(value: String?): String = buildString {
        clean(value).forEach { c ->
            append(
                when (c) {
                    in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    else -> c
                },
            )
        }
    }.lowercase(Locale.ROOT)

    /** `findAccount` اسکریپت 189: نام برابر، وگرنه بلندترین نام ≥۴ حرف که یکی دیگری را در بر دارد. */
    fun findAccount(value: String?, accounts: List<Account>): Account? {
        val target = normalize(value)
        if (target.isEmpty()) return null
        fun names(a: Account) = listOf(normalize(a.name)).filter(String::isNotEmpty)
        accounts.firstOrNull { target in names(it) }?.let { return it }
        return accounts.filter { a ->
            names(a).any { name -> name.length >= 4 && (target.contains(name) || target.length >= 4 && name.contains(target)) }
        }.sortedByDescending { a -> names(a).maxOf { it.length } }.firstOrNull()
    }

    /**
     * نشانهٔ ردیف. [bankLogo] لوگوی رسمی بانکِ نام حساب (برای 🏦) یا null.
     * اصلاح سمت Native: 106 بانک را از متن کل ردیف حدس می‌زند (مثلاً «انتقال به ملی» از ملت لوگوی ملی می‌گیرد)؛
     * اینجا لوگوی همان حسابی که 189 پیدا کرده رسم می‌شود.
     */
    fun icon(
        t: Transaction,
        extras: TransactionExtras,
        accountLabel: String,
        accounts: List<Account>,
        loans: List<Loan>,
        bankLogo: (String) -> RecentIcon.Bank?,
    ): RecentIcon {
        val rowText = clean(t.title) + " " + accountLabel
        if (extras.loanLinked || loanText.containsMatchIn(rowText)) {
            val tx = if (extras.loanLinked) t else null
            val loan = if (tx != null && extras.loanId != null) loans.firstOrNull { it.id?.text == extras.loanId } else null
            val type = clean(loan?.type?.takeIf(String::isNotEmpty) ?: tx?.let { extras.loanType }).lowercase(Locale.ROOT)
            val text = clean(listOf(tx?.category, tx?.title, tx?.description, tx?.let { extras.loanName }).joinToString(" ") { it ?: "" })
            val purchase = type in purchaseTypes || (loan == null && purchaseText.containsMatchIn(text))
            return if (purchase) RecentIcon.Glyph(clean(loan?.icon).ifEmpty { "🛍️" }) else RecentIcon.Loan
        }
        if (t.isCompound == true) return RecentIcon.Glyph(clean(extras.picture ?: extras.icon).ifEmpty { "📑" })
        val account = findAccount(t.category, accounts) ?: findAccount(t.title, accounts)
            ?: findAccount(t.account, accounts) ?: findAccount(t.destinationAccount, accounts)
        val picture = clean(account?.picture)
        if (picture.isNotEmpty()) return RecentIcon.Glyph(picture)
        if (account == null) return RecentIcon.Glyph("📄")
        return when (account.group) {
            "bank" -> bankLogo(account.name.orEmpty()) ?: RecentIcon.Glyph("🏦")
            "cash" -> RecentIcon.Glyph("💵")
            else -> RecentIcon.Glyph("📄")
        }
    }
}
