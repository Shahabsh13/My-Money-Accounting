package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.ReportAccountMark

/**
 * متن ردیف‌های فهرست «تراکنش‌های «X»» صفحهٔ «ریز سرفصل» همان‌طور که لایه‌های DOM WebView می‌سازند (121 ردیف و سرگروه تاریخ را
 * از نو می‌سازد، 139 نشان حساب را می‌گذارد):
 * - نام حساب ([bankLabel]): `account || destinationAccount` (خط «پرداخت‌کننده: …» React)، وگرنه «بدون حساب».
 * - نشان ([mark]): لوگوی رسمی بانک اگر نام (یا نام سرفصل منطبق) «X» یا «X …» یکی از کلیدهای لوگوست، وگرنه شکلک
 *   `resolveAccountGlyph`: تصویر سرفصل، 💵 صندوق/نقد، 🏦 بانک، 👤 شخص، وگرنه 💵.
 * - توضیح ([description]): عنوان سند وقتی خالی، «بدون عنوان»، برابر نام ردیف یا نام حساب نیست.
 *   **اصلاح B16:** WebView فقط برگ‌های DOM را نامزد می‌کند و لایهٔ ارقام (238) رقم‌های عنوان را در span جدا می‌پیچد؛ پس از
 *   «سند 29» فقط «29» دیده می‌شود ([webViewDescription]). Native کل عنوان را نشان می‌دهد.
 */
object ReportDrillDownListRules {
    const val NO_ACCOUNT = "بدون حساب"
    private const val NO_TITLE = "بدون عنوان"
    private val lucideNames = Regex("^(Landmark|Banknote|Wallet|TrendingUp|TrendingDown|User|Users|Gem|HandCoins|Scale)$", RegexOption.IGNORE_CASE)
    private val cashText = Regex("صندوق|تنخواه|نقد|کیف پول")
    private val digitRun = Regex("[0-9۰-۹٠-٩]+")

    private fun clean(value: String?): String = (value ?: "").replace(Regex("\\s+"), " ").trim()

    /** `normalizeAccountName` اسکریپت 139. */
    fun normalize(value: String?): String = clean(value)
        .map { c -> if (c in '\u06F0'..'\u06F9') '0' + (c - '\u06F0') else c }.joinToString("")
        .replace(Regex("[يى]"), "ی").replace('ك', 'ک')
        .replace(Regex("[\u200c\u200f\u202a-\u202e]"), "")
        .replace(Regex("[‐‑‒–—−]"), "-")
        .replace(Regex("\\s+"), " ").trim().lowercase()

    /** JS `a || b`: رشتهٔ خالی دروغ است. */
    private fun or(a: String?, b: String?): String? = if (!a.isNullOrEmpty()) a else b

    fun bankLabel(document: LedgerDocument): String = clean(or(document.account, document.destinationAccount)).ifEmpty { NO_ACCOUNT }

    /** سرفصل منطبق با نام نمایش (`findCounterpartyAccount`، بدون `bankName` که در `extraJson` است). */
    fun account(displayName: String, accounts: List<Account>): Account? {
        val target = normalize(displayName)
        if (target.isEmpty()) return null
        val stripped = target.replace(Regex("^بانک\\s+"), "")
        return accounts.firstOrNull { normalize(it.name) == target }
            ?: accounts.firstOrNull { val n = normalize(it.name).replace(Regex("^بانک\\s+"), ""); n.isNotEmpty() && n == stripped }
    }

    /** `resolveAccountGlyph`. */
    fun glyph(displayName: String, account: Account?): String {
        val picture = clean(account?.picture)
        if (picture.isNotEmpty() && !lucideNames.matches(picture)) return picture
        val text = normalize(displayName)
        if (account?.group == "cash" || cashText.containsMatchIn(text)) return "💵"
        if (account?.group == "bank" || text.contains("بانک")) return "🏦"
        if (account?.group == "person") return "👤"
        return "💵"
    }

    /** نام‌های کوتاه لوگو برای `resolveBank`: متن کامل، سپس هر پیشوندی که پیش از فاصله یا «-» تمام می‌شود (بلندتر اول). */
    fun logoCandidates(displayName: String, account: Account?): List<String> {
        var text = clean(account?.name?.takeIf { it.isNotEmpty() } ?: displayName)
            .replace(Regex("^•\\s*"), "").replace(Regex("^از\\s+"), "")
            .replace(Regex("\\s*\\([^)]*\\)"), " ").replace(Regex("\\s+"), " ").trim()
        if (text.startsWith("بانک ")) text = text.substring(5).trim()
        if (text.isEmpty()) return emptyList()
        val out = mutableListOf(text)
        for (i in text.length - 1 downTo 1) {
            if (text[i] == ' ' || text[i] == '-') out += text.substring(0, i)
        }
        return out.distinct()
    }

    fun mark(displayName: String, accounts: List<Account>): ReportAccountMark {
        val account = account(displayName, accounts)
        return ReportAccountMark(logoCandidates(displayName, account), glyph(displayName, account))
    }

    /** توضیح ردیف (اصلاح B16). */
    fun description(document: LedgerDocument, rowName: String, bank: String): String {
        val title = clean(or(document.title, NO_TITLE))
        if (title.isEmpty() || title == NO_TITLE || title == clean(rowName) || title == bank) return ""
        return title
    }

    /** توضیح WebView (فقط مستند): عنوان رقم‌دار فقط رقم‌هایش را نشان می‌دهد (نامزدهای بیش از یکی: از دومی به بعد با « • »). */
    fun webViewDescription(document: LedgerDocument, rowName: String, bank: String): String {
        val title = clean(or(document.title, NO_TITLE))
        val runs = digitRun.findAll(title).map { it.value }.toList()
        val candidates = if (runs.isEmpty()) listOf(title) else runs
        val kept = candidates.filter { it.isNotEmpty() && it != bank && it != clean(rowName) }
        return when {
            kept.size > 1 -> kept.drop(1).joinToString(" • ")
            kept.size == 1 && kept[0] != NO_TITLE -> kept[0]
            else -> ""
        }
    }
}
