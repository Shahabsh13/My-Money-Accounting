package com.maymoney.app.perf

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random

/**
 * N25 (کارایی): مولد پشتیبان JSON ساختگی (قالب 5.1، ریالی) برای سنجش باز شدن صفحه‌ها با دادهٔ بزرگ.
 *
 * **هیچ دادهٔ واقعی ندارد و از دادهٔ هیچ کاربری مشتق نشده است**: نام‌ها، مبلغ‌ها و تاریخ‌ها با [Random] ثابت ساخته می‌شوند. واحد [scale] = ۱
 * حجمی هم‌اندازهٔ یک دفتر شخصی پرکار یک‌ساله است (~۱۰۰۰ سند، ~۲۳۰ سرفصل، ۹ شخص) به‌علاوهٔ چک، وام/اقساط و بودجه؛ ۵ و ۲۰ برابر برای
 * سنجش N25. کلید `hesabno:currency` نوشته نمی‌شود (فقط فیلد بالای پاکت `currency = "rial"` مثل خروجی Native).
 */
class SyntheticLedgerGenerator(private val scale: Int, seed: Long = 25L) {
    private val rnd = Random(seed + scale)

    private var nextAccountId = 1L
    private val accounts = ArrayList<JsonObject>()
    private val banks = ArrayList<String>()
    private val cashes = ArrayList<String>()
    private val persons = ArrayList<String>()
    private val expenses = ArrayList<String>()
    private val incomes = ArrayList<String>()
    private val assets = ArrayList<String>()
    private val liabilities = ArrayList<String>()

    /** شمار سندهای ساخته‌شده (پس از [backupJson]). */
    var documentCount = 0
        private set

    private fun fa(n: Long): String = n.toString().map { c -> if (c.isDigit()) ('۰' + (c - '0')) else c }.joinToString("")

    private fun account(group: String, code: String, name: String, picture: String, parentId: Long? = null, system: Boolean = false, initial: Long? = null, bankName: String? = null): Long {
        val id = nextAccountId++
        accounts += buildJsonObject {
            put("id", id); put("group", group); put("code", code); put("name", name); put("picture", picture)
            if (parentId == null) put("parentId", JsonNull) else put("parentId", parentId)
            put("active", true); put("pinned", false); put("system", system)
            if (initial != null) put("initialBalance", initial)
            if (bankName != null) { put("bankName", bankName); put("branch", "مرکزی") }
        }
        return id
    }

    private fun buildAccounts() {
        val bankNames = listOf("بانک ملت", "بانک ملی ایران", "بانک صادرات ایران", "بانک تجارت", "بانک سامان", "بانک پاسارگاد", "بانک کشاورزی", "بانک مسکن")
        repeat(6 * scale) { i ->
            val bn = bankNames[i % bankNames.size]
            val name = "$bn (شعبه ${fa(i + 1L)}) - ${fa(100000L + i * 37)}"
            account("bank", "${12001 + i}", name, "🏦", initial = rnd.nextLong(0, 500) * 1_000_000, bankName = bn); banks += name
        }
        repeat(2 + scale) { i -> val n = "صندوق ${fa(i + 1L)}"; account("cash", "${11001 + i}", n, "💵", initial = rnd.nextLong(0, 20) * 100_000); cashes += n }
        account("asset", "106", "اسناد دریافتنی", "📄", system = true)
        account("liability", "206", "اسناد پرداختنی", "🧾", system = true)
        repeat(9 * scale) { i -> val n = "شخص ساختگی ${fa(i + 1L)}"; account("person", "${13001 + i}", n, "👤", initial = rnd.nextLong(-200, 200) * 1_000_000); persons += n }
        // سرفصل‌های هزینه: سرگروه با زیرحساب (مثل ساختار پیش‌فرض)؛ ~۹۷ در هر واحد.
        var code = 501
        repeat(14 * scale) { g ->
            val parentName = "هزینهٔ گروه ${fa(g + 1L)}"
            val pid = account("expense", "${code++}", parentName, "🧾"); expenses += parentName
            repeat(6) { c -> val n = "$parentName - ریز ${fa(c + 1L)}"; account("expense", "${code++}", n, "🔹", parentId = pid); expenses += n }
        }
        repeat(38 * scale) { i -> val n = "درآمد ساختگی ${fa(i + 1L)}"; account("income", "${401 + i}", n, "💰"); incomes += n }
        repeat(40 * scale) { i -> val n = "دارایی ساختگی ${fa(i + 1L)}"; account("asset", "${120 + i}", n, "🏠", initial = rnd.nextLong(0, 50) * 1_000_000); assets += n }
        repeat(24 * scale) { i -> val n = "بدهی ساختگی ${fa(i + 1L)}"; account("liability", "${220 + i}", n, "📉", initial = -rnd.nextLong(0, 50) * 1_000_000); liabilities += n }
        repeat(6) { i -> account("equity", "${301 + i}", "سرمایهٔ ساختگی ${fa(i + 1L)}", "🏛") }
    }

    private fun date(dayOfYear: Int): String {
        // ۱۴۰۵: شش ماه ۳۱ روزه، پنج ماه ۳۰ روزه.
        var d = dayOfYear
        var m = 1
        while (true) { val len = if (m <= 6) 31 else 30; if (d < len) break; d -= len; m++ }
        return "1405/%02d/%02d".format(m, d + 1)
    }

    private fun <T> List<T>.pick(): T = this[rnd.nextInt(size)]

    private fun amount(): Long = (rnd.nextLong(1, 5000) * 10_000)

    /** پاکت پشتیبان کامل (رشتهٔ JSON) برای `BackupWriteRepository.restore`. */
    fun backupJson(): String {
        buildAccounts()
        val docs = 1000 * scale
        val days = 280
        val txs = ArrayList<JsonElement>(docs)
        var number = 0L
        val chequeEvery = 50 // ~۲۰ چک در هر واحد
        for (i in 0 until docs) {
            number++
            val dt = date((i.toLong() * days / docs).toInt())
            val id = 1_800_000_000_000L + number
            val r = rnd.nextInt(100)
            val compound = i % chequeEvery != 7 && r < 8
            val o = buildJsonObject {
                put("id", id); put("documentNumber", number); put("date", dt); put("method", "normal")
                when {
                    i % chequeEvery == 7 -> {
                        val receivable = rnd.nextBoolean()
                        val status = listOf("received", "in_progress", "cleared", "bounced", "issued").pick()
                        put("type", if (receivable) "income" else "expense"); put("method", "check")
                        put("title", "چک ساختگی ${fa(number)}"); put("amount", amount())
                        put("account", if (receivable) "اسناد دریافتنی" else "اسناد پرداختنی"); put("category", persons.pick())
                        put("check", buildJsonObject {
                            put("number", "${7000 + number}"); put("dueDate", date(minOf(days + 40, (i.toLong() * days / docs).toInt() + 30)))
                            put("status", status); put("bank", "ملت"); put("linkedBank", banks.pick())
                        })
                    }
                    r < 8 -> {
                        // سند مرکب: یک مبدأ، دو تا سه مقصد.
                        val src = banks.pick()
                        val n = 2 + rnd.nextInt(2)
                        val parts = List(n) { amount() }
                        val dsts = List(n) { expenses.pick() }
                        put("type", "expense"); put("title", dsts.joinToString(" + ")); put("category", "پرداخت مرکب"); put("amount", parts.sum())
                        put("account", src); put("destinationAccount", dsts.joinToString(" + ")); put("hasManualDescription", false); put("isCompound", true)
                        put("compoundSources", buildJsonArray { add(buildJsonObject { put("id", "src-$number-1"); put("account", src); put("amount", parts.sum()) }) })
                        put("compoundDestinations", buildJsonArray { parts.forEachIndexed { k, a -> add(buildJsonObject { put("id", "dst-$number-${k + 1}"); put("account", dsts[k]); put("amount", a) }) } })
                    }
                    r < 70 -> {
                        put("type", "expense"); put("title", "هزینهٔ ساختگی ${fa(number)}"); put("amount", amount())
                        put("account", if (rnd.nextInt(5) == 0) cashes.pick() else banks.pick()); put("category", expenses.pick())
                        if (rnd.nextInt(3) == 0) put("notes", "یادداشت ساختگی سند ${fa(number)}")
                    }
                    r < 78 -> {
                        put("type", "income"); put("title", "درآمد ساختگی سند ${fa(number)}"); put("amount", amount() * 3)
                        put("account", banks.pick()); put("category", incomes.pick())
                    }
                    else -> {
                        val from = listOf(banks, cashes, persons, assets, liabilities).pick().pick()
                        var to = listOf(banks, persons, cashes).pick().pick()
                        if (to == from) to = banks.first { it != from }
                        put("type", "transfer"); put("title", "انتقال ساختگی ${fa(number)}"); put("amount", amount())
                        put("account", from); put("destinationAccount", to); put("category", to)
                    }
                }
                if (!compound) put("hasManualDescription", true)
                if (rnd.nextInt(40) == 0) put("project", "پروژهٔ ساختگی ${fa(1L + rnd.nextInt(3))}")
            }
            txs += o
        }
        documentCount = txs.size

        val loans = ArrayList<JsonElement>()
        val installments = ArrayList<JsonElement>()
        var instId = 10_000L
        repeat(4 * scale) { l ->
            val lid = 1L + l
            val count = 12 + rnd.nextInt(13)
            val per = rnd.nextLong(1, 20) * 1_000_000
            val name = "وام ساختگی ${fa(lid)}"
            loans += buildJsonObject {
                put("id", lid); put("type", "bank_loan"); put("name", name); put("amount", per * count); put("totalRepaymentAmount", per * count)
                put("installmentsCount", count); put("installmentAmount", per); put("receiveDate", "1405/01/10"); put("firstDueDate", "1405/02/10")
                put("icon", "🏦"); put("hasUpfrontFee", false); put("description", ""); put("status", "active"); put("createdAt", "2026-03-30")
            }
            for (k in 1..count) {
                val month = 1 + k
                val due = "%04d/%02d/10".format(1405 + (month - 1) / 12, (month - 1) % 12 + 1)
                val paid = month <= 9
                installments += buildJsonObject {
                    put("id", instId++); put("loanId", lid); put("loanName", name); put("loanType", "bank_loan"); put("installmentNumber", k)
                    put("totalInstallments", count); put("amount", per); put("dueDate", due); put("status", if (paid) "paid" else "pending")
                    if (paid) { put("paidDate", due); put("paidFromAccount", banks.pick()) }
                }
            }
        }
        val budgets = ArrayList<JsonElement>()
        repeat(10 * scale) { b ->
            budgets += buildJsonObject {
                put("id", 500L + b); put("title", "بودجهٔ ساختگی ${fa(b + 1L)}"); put("category", expenses[(b * 7) % expenses.size])
                put("period", "monthly"); put("periodYear", "1405"); put("periodMonth", "%02d".format(1 + b % 10)); put("limitAmount", rnd.nextLong(1, 50) * 1_000_000)
                put("alertThresholdPercent", 80); put("rollover", false); put("status", "active"); put("createdAt", "1405/01/01")
            }
        }
        val projects = buildJsonArray { (1..3).forEach { add(JsonPrimitive("پروژهٔ ساختگی ${fa(it.toLong())}")) } }
        val accArr = JsonArray(accounts)
        val txArr = JsonArray(txs)
        val storage = buildJsonObject {
            put("hesabno:accounts_v5", accArr.toString()); put("hesabno:accounts", JsonNull)
            put("hesabno:transactions", txArr.toString()); put("hesabno:checks", "[]")
            put("hesabno:loans", JsonArray(loans).toString()); put("hesabno:installments", JsonArray(installments).toString())
            put("hesabno:recurring_rules", JsonNull); put("hesabno:budgets", JsonArray(budgets).toString())
            put("hesabno:fiscal_years", JsonNull); put("hesabno:active_fiscal_year_id", JsonNull); put("hesabno:shortcuts", "[]")
            put("hesabno:familyMembers", JsonNull); put("hesabno:family_members", JsonNull); put("hesabno:projects", projects.toString())
            for (k in listOf("homeWidgets", "projectMeta", "familyMemberMeta", "payambank:inbox", "payambank:custom_patterns", "user_profile", "local_snapshots", "last_backup_date", "exported_files", "check_settlement_dates")) put("hesabno:$k", JsonNull)
        }
        return buildJsonObject {
            put("version", "5.1"); put("exportDate", "۱۰ دی ۱۴۰۵، ۱۰:۰۰"); put("shamsiDate", "1405/10/10"); put("timestamp", 1_798_700_000_000L)
            put("currency", "rial"); put("numberFormat", "comma")
            put("accounts", accArr); put("transactions", txArr); put("checks", JsonArray(emptyList())); put("loans", JsonArray(loans)); put("installments", JsonArray(installments))
            put("budgets", JsonArray(budgets)); put("fiscalYears", JsonArray(emptyList())); put("activeFiscalYearId", JsonNull); put("shortcuts", JsonArray(emptyList()))
            put("familyMembers", JsonArray(emptyList())); put("projects", projects); put("storageData", storage)
            put("settingsData", buildJsonObject { put("hesabno:theme", "light"); put("hesabno:numFormat", "comma") })
            put("attachments", JsonObject(emptyMap()))
        }.toString()
    }
}
