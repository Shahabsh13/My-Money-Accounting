package com.maymoney.app.ui.feature.home

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.model.CategoryBars
import com.maymoney.app.domain.model.CategoryDonut
import com.maymoney.app.domain.model.HomeBank
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.RecentTransaction
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.model.TodayTransaction
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.model.UserProfile
import kotlin.math.floor

/**
 * قالب‌بندی متن‌های خانه، دقیقاً هم‌رفتار با کامپوننت داشبورد WebView (`M9`) و اسکریپت‌های 090/154.
 * کاملاً خالص است تا با آزمون JVM قفل شود.
 */
object HomeFormatter {
    private val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه")
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    /** متن پنهان مبالغ کوچک (درآمد/هزینه) و موجودی. */
    const val HIDDEN_SHORT = "••••••"
    const val HIDDEN_BALANCE = "••••••••"

    /** `firstName?.trim() || (fullName ? fullName.trim().split(" ")[0] : "کاربر")` */
    fun greetingName(profile: UserProfile?): String {
        val first = profile?.firstName?.trim().orEmpty()
        if (first.isNotEmpty()) return first
        val full = profile?.fullName
        return if (!full.isNullOrEmpty()) full.trim().split(" ")[0] else "کاربر"
    }

    /** `[weekday, " ", te(day), " ", monthName || "شهریور", " ", te(year)]` */
    fun dateLabel(today: JalaliDate): String {
        val weekday = weekdays[JalaliCalendar.toGregorian(today).weekdayIndexSaturdayFirst()]
        val month = months.getOrNull(today.month - 1) ?: "شهریور"
        return "$weekday ${Numbers.toPersianDigits(today.day.toString())} $month ${Numbers.toPersianDigits(today.year.toString())}"
    }

    /** نام روزهای `Intl.DateTimeFormat("fa-IR", {weekday: "long"})` (116؛ «پنجشنبه» بی نیم‌فاصله، برخلاف سربرگ React). */
    private val intlWeekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    private val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** پنجرهٔ تقویم (116: `weekday`، `month + " " + year`، `en-US` کوتاه) برای «امروز» تهران [today]. */
    fun calendar(today: JalaliDate, themeRaw: String?): HomeCalendarUi {
        val g = JalaliCalendar.toGregorian(today)
        return HomeCalendarUi(
            weekday = intlWeekdays[g.weekdayIndexSaturdayFirst()],
            month = months.getOrNull(today.month - 1).orEmpty(),
            year = Numbers.toPersianDigits(today.year.toString()),
            gregorian = "${shortMonths[g.month - 1]} ${g.day}, ${g.year}",
            themeRaw = themeRaw,
        )
    }

    /** `new Date(ms).toLocaleString("fa-IR")`: «سال/ماه/روز, ساعت:دقیقه:ثانیه» شمسی با رقم فارسی، بی صفر پیشین در ماه/روز/ساعت. */
    fun notificationTime(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): String =
        Numbers.toPersianDigits("$year/$month/$day, $hour:${minute.toString().padStart(2, '0')}:${second.toString().padStart(2, '0')}")

    /**
     * مقدار نمایشی hero: همان مقدار ذخیره‌شده (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱؛ بدون ضریب). WebView (`me`) در حالت تومان ×۱۰
     * می‌کرد؛ [webViewDisplayValue] آن را فقط برای سند نگه می‌دارد.
     */
    fun displayValue(value: Long): Double = value.toDouble()

    /** فقط سند رفتار WebView (`me`): در حالت تومان ×۱۰. */
    fun webViewDisplayValue(value: Long, currencyRaw: String?): Double = if (currencyRaw == "toman") value * 10.0 else value.toDouble()

    /** `F0` با جداکنندهٔ تنظیم‌شده. */
    fun amount(value: Double, settings: HomeSettings): String {
        val rounded = jsRound(value)
        return Numbers.formatAmount(rounded, settings.numberFormatRaw)
    }

    /** برچسب واحد: همیشه «ریال» (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱؛ WebView با اسکریپت 154 از `hesabno:currency` می‌گرفت). */
    @Suppress("UNUSED_PARAMETER")
    fun currencyLabel(settings: HomeSettings): String = Numbers.CURRENCY_LABEL

    /** «(بانک و صندوق)» یا «(فقط بانک‌ها)». */
    fun balanceKind(settings: HomeSettings): String = if (settings.includeCash) "(بانک و صندوق)" else "(فقط بانک‌ها)"

    /**
     * اندازهٔ قلم مبلغ موجودی به px/dp برحسب طول متن (کلاس‌های text-* و clamp کامپوننت)، با rem = 15px برنامه.
     * [viewportWidthDp] همان 100vw است.
     */
    fun balanceFontSize(text: String, viewportWidthDp: Float): Float {
        val length = text.length
        val vw = viewportWidthDp / 100f
        fun clamp(minRem: Float, vwFactor: Float, maxRem: Float) = (vwFactor * vw).coerceIn(minRem * REM, maxRem * REM)
        return when {
            length > 18 -> clamp(0.58f, 2f, 0.72f)
            length > 15 -> clamp(0.62f, 2.3f, 0.78f)
            length > 12 -> clamp(0.68f, 2.7f, 0.82f)
            length > 9 -> clamp(0.8f, 3.3f, 0.98f)
            else -> 1.25f * REM
        }
    }

    /** ساخت وضعیت نمایشی hero از اعداد و تنظیمات. */
    fun hero(summary: HomeSummary, settings: HomeSettings, hidden: Boolean): HomeHeroUi {
        val today = settings.isTodayPeriod
        val income = if (today) summary.todayIncome else summary.monthIncome
        val expense = if (today) summary.todayExpense else summary.monthExpense
        val balance = if (settings.includeCash) summary.bankBalance + summary.cashBalance else summary.bankBalance
        return HomeHeroUi(
            incomeLabel = if (today) "درآمد امروز" else "درآمد این ماه",
            expenseLabel = if (today) "هزینه امروز" else "هزینه این ماه",
            incomeText = if (hidden) HIDDEN_SHORT else amount(displayValue(income), settings),
            expenseText = if (hidden) HIDDEN_SHORT else amount(displayValue(expense), settings),
            balanceText = if (hidden) HIDDEN_BALANCE else amount(displayValue(balance), settings),
            balanceKind = balanceKind(settings),
            currencyLabel = currencyLabel(settings),
        )
    }

    /** متن پنهان نوار اشخاص (`•••`). */
    const val HIDDEN_PEOPLE = "•••"

    /** `fa` اسکریپت 090: `Math.max(0, n)` با ارقام فارسی. */
    fun count(value: Int): String = Numbers.toPersianDigits(maxOf(0, value).toString())

    /**
     * `Ze(value)` کامپوننت داشبورد و «ریال».
     * null یعنی NaN در JS که `F0` آن را «۰» می‌نویسد.
     */
    fun money(value: Long?, settings: HomeSettings): String =
        Numbers.formatAmount(value?.toDouble(), settings.numberFormatRaw) + " " + currencyLabel(settings)

    /** متن‌های کارت‌های ثابت و نوار اشخاص. */
    fun cards(cards: HomeCards, people: ReceivablesPayables, settings: HomeSettings, hidden: Boolean) = HomeCardsUi(
        checkNear = count(cards.cheques.near),
        checkOutgoing = count(cards.cheques.outgoing),
        checkReceived = count(cards.cheques.received),
        smsInbox = count(cards.sms.inbox),
        smsPending = count(cards.sms.pending),
        smsRegistered = count(cards.sms.registered),
        receivablesText = if (hidden) HIDDEN_PEOPLE else money(people.receivables, settings),
        payablesText = if (hidden) HIDDEN_PEOPLE else money(people.payablesAndInstallments, settings),
    )

    /** متن پنهان مبلغ ردیف‌های امروز (`••••`) و کارمزد (`•••`). */
    const val HIDDEN_TODAY_AMOUNT = "••••"
    const val HIDDEN_TODAY_FEE = "•••"

    /**
     * ویجت امروز (`w9` + 150 + 208). [showExpenses]/[showIncomes] همان `K.todayExpenses`/`K.todayIncomes`.
     * نشان بخش هزینه را اسکریپت 208 با `toLocaleString("fa-IR")` بازنویسی می‌کند و نشان درآمد `te(length)` است.
     */
    fun today(today: TodayTransactions, showExpenses: Boolean, showIncomes: Boolean, settings: HomeSettings, hidden: Boolean): HomeTodayUi? {
        if (!showExpenses && !showIncomes) return null
        return HomeTodayUi(
            expenses = if (showExpenses) todaySection(today.expenses, expense = true, settings, hidden) else null,
            incomes = if (showIncomes) todaySection(today.incomes, expense = false, settings, hidden) else null,
        )
    }

    private fun todaySection(items: List<TodayTransaction>, expense: Boolean, settings: HomeSettings, hidden: Boolean): TodaySectionUi {
        if (items.isEmpty()) return TodaySectionUi(badge = null, rows = emptyList(), empty = TodayEmpty.Compact)
        val rows = items.mapIndexedNotNull { index, item ->
            if (item.hiddenByCanceledCheck) return@mapIndexedNotNull null
            TodayRowUi(
                position = item.position,
                title = item.title.orEmpty(),
                account = item.accountLabel,
                picture = item.categoryPicture,
                amountText = (if (expense) "- " else "+ ") + if (hidden) HIDDEN_TODAY_AMOUNT else money(item.amount, settings),
                feeText = if (expense && item.feeAmount != null) {
                    "+ " + (if (hidden) HIDDEN_TODAY_FEE else money(item.feeAmount, settings)) + " کارمزد"
                } else null,
                reversalNumber = item.reversalOf?.let { Numbers.toPersianDigits(it) },
                corrected = item.corrected,
                divider = index != items.lastIndex,
            )
        }
        if (rows.isEmpty()) return TodaySectionUi(badge = null, rows = emptyList(), empty = TodayEmpty.Filtered)
        val count = if (expense) faLocale(rows.size) else Numbers.toPersianDigits(rows.size.toString())
        return TodaySectionUi(badge = "$count سند", rows = rows, empty = null)
    }

    /**
     * نمودار افقی سرفصل‌ها. همهٔ مبالغ (جمع و ردیف‌ها) با `Ze` و تنظیمات کاربر نوشته می‌شوند و با دکمهٔ چشم پنهان
     * می‌شوند (اصلاح عمدی نسبت به اسکریپت 159 که «,» و ریال ثابت داشت و چشم را نادیده می‌گرفت؛ به درخواست کاربر).
     */
    fun categoryBars(bars: CategoryBars, expense: Boolean, settings: HomeSettings, hidden: Boolean): CategoryBarsUi {
        val side = if (expense) bars.expense else bars.income
        val rows = if (side.items.isNotEmpty()) {
            side.items.map { item ->
                val pct = if (side.itemsTotal > 0) item.amount.toDouble() / side.itemsTotal * 100 else 0.0
                val picture = item.picture ?: "📁"
                CategoryBarRowUi(
                    name = item.name,
                    icon = if (item.loanLogo || isImageUrl(picture)) null else picture,
                    indexIcon = false,
                    loanLogo = item.loanLogo,
                    amountText = if (hidden) HIDDEN_TODAY_AMOUNT else money(item.amount, settings),
                    percentText = scriptPercent(pct),
                    fraction = (maxOf(3.0, minOf(100.0, pct)) / 100).toFloat(),
                )
            }
        } else {
            side.fallback.mapIndexed { index, item ->
                val percent = item.percent
                CategoryBarRowUi(
                    name = item.name,
                    icon = Numbers.toPersianDigits((index + 1).toString()),
                    indexIcon = true,
                    loanLogo = false,
                    amountText = if (hidden) HIDDEN_TODAY_AMOUNT else money(item.amount, settings),
                    percentText = percentText(percent),
                    // width: max(percent, 3)% — بیش از ۱۰۰ با overflow بریده می‌شود. اصلاح Native: درصد NaN (WebView پهنای کامل و
                    // «NaN٪») کمترین پهنا و «—».
                    fraction = percent?.let { (maxOf(it, 3L).coerceAtMost(100L) / 100f) } ?: 0.03f,
                )
            }
        }
        return CategoryBarsUi(
            period = bars.period,
            expense = expense,
            totalLabel = if (expense) "مجموع هزینه‌ها" else "مجموع درآمدها",
            totalText = if (hidden) HIDDEN_SHORT else money(side.periodTotal, settings),
            rows = rows,
            emptyText = if (rows.isEmpty()) "در بازه انتخابی هیچ ${if (expense) "هزینه‌ای" else "درآمدی"} ثبت نشده است." else null,
        )
    }

    /**
     * متن درصد ردیف/برش نمودارهای سرفصل خانه. اصلاح Native: درصد NaN (جمع دوره NaN به‌خاطر سند با مبلغ نامعتبر) در WebView
     * «NaN٪» است؛ Native «—» (درصد نامعلوم).
     */
    fun percentText(percent: Long?): String = percent?.let { Numbers.toPersianDigits(it.toString()) + "٪" } ?: "—"

    /** رنگ‌های `aN` هسته به ترتیب برش. */
    val donutColors = listOf(
        0xFF10B981, 0xFFF43F5E, 0xFF8B5CF6, 0xFF0EA5E9, 0xFFF59E0B,
        0xFFEC4899, 0xFF14B8A6, 0xFF6366F1, 0xFF84CC16, 0xFFD97706,
    ).map { androidx.compose.ui.graphics.Color(it) }

    /**
     * نمودار دایره‌ای (`N9` + 191). مبالغ با `Ze` و تنظیمات؛ مبلغ مرکز به‌جای فشرده‌سازی خراب اسکریپت 240 در
     * WebView کامل نوشته می‌شود (اصلاح عمدی). [selected] شمارهٔ برش انتخاب‌شده (state محلی).
     */
    fun categoryDonut(donut: CategoryDonut, expense: Boolean, selected: Int?, settings: HomeSettings, hidden: Boolean): CategoryDonutUi {
        val side = if (expense) donut.expense else donut.income
        // اصلاح Native (گذر ناسازگاری‌ها): در WebView درصد منفی یا NaN یک dasharray نامعتبر است که **کل دایره** را روی بقیهٔ برش‌ها
        // با رنگ آن برش می‌کشد (و NaN شروع برش‌های بعدی را صفر می‌کند)؛ Native برای آن برش کمانی نمی‌کشد و برش‌های بعدی پشت
        // سر برش‌های مثبت قبلی می‌آیند.
        var cumulative = 0L
        val slices = side.slices.mapIndexed { index, slice ->
            val percent = slice.percent
            val start = cumulative / 100f
            if (percent != null && percent > 0) cumulative += percent
            DonutSliceUi(
                name = slice.name,
                color = donutColors[index % donutColors.size],
                icon = if (slice.loanLogo) null else (slice.picture ?: if (expense) "🧾" else "💰").takeUnless { isImageLike(it) },
                loanLogo = slice.loanLogo,
                amountText = if (hidden) "•••" else money(slice.amount, settings),
                percentText = percentText(percent),
                centerAmountText = if (hidden) HIDDEN_TODAY_AMOUNT else money(slice.amount, settings),
                sweep = percent?.takeIf { it > 0 }?.let { it / 100f } ?: 0f,
                start = start,
            )
        }
        return CategoryDonutUi(
            period = donut.period,
            expense = expense,
            totalText = if (hidden) HIDDEN_SHORT else money(side.total, settings),
            centerLabel = if (expense) "کل هزینه‌ها" else "کل درآمدها",
            centerAmount = if (hidden) HIDDEN_TODAY_AMOUNT else money(side.total, settings),
            centerCount = Numbers.toPersianDigits(slices.size.toString()) + " سرفصل",
            slices = slices,
            selected = selected?.takeIf { it in slices.indices },
            emptyText = if (slices.isEmpty()) "در بازه انتخابی هیچ ${if (expense) "هزینه‌ای" else "درآمدی"} ثبت نشده است." else null,
        )
    }

    private fun isImageLike(picture: String): Boolean =
        Regex("^(https?:|data:image/|blob:|/|\\.\\.?/)", RegexOption.IGNORE_CASE).containsMatchIn(picture) ||
            Regex("\\.(png|jpe?g|svg|webp)(?:[?#]|$)", RegexOption.IGNORE_CASE).containsMatchIn(picture)

    /** کاشی‌های میانبر: `amount && Number(amount) > 0` مبلغ `Ze` (پنهان «•••») وگرنه برچسب نوع. */
    fun shortcuts(items: List<Shortcut>, settings: HomeSettings, hidden: Boolean): List<ShortcutUi> = items.map { item ->
        val kind = when (item.type) {
            "expense" -> ShortcutKind.Expense
            "income" -> ShortcutKind.Income
            "transfer" -> ShortcutKind.Transfer
            else -> ShortcutKind.Other
        }
        val amount = jsNumber(item.amount)
        val shown = !item.amount.isNullOrEmpty() && amount != null && amount > 0
        ShortcutUi(
            name = item.name.orEmpty(),
            kind = kind,
            subText = when {
                shown && hidden -> HIDDEN_PEOPLE
                shown -> Numbers.formatAmount(amount, settings.numberFormatRaw) + " " + currencyLabel(settings)
                kind == ShortcutKind.Expense -> "پرداخت"
                kind == ShortcutKind.Income -> "دریافت"
                kind == ShortcutKind.Transfer -> "انتقال"
                else -> "میانبر"
            },
            amountShown = shown,
            template = if (kind == ShortcutKind.Other) {
                null
            } else {
                TransactionTemplate(item.type!!, item.amount, item.toAccount, item.fromAccount, item.description, item.name, item.project, item.familyMember)
            },
        )
    }

    /** کارت‌های دوره‌ای: `hk(frequency)`، `te(nextDueDate)` و مبلغ `Ze` (پنهان «••••»). */
    fun recurring(items: List<RecurringRule>, settings: HomeSettings, hidden: Boolean): List<RecurringCardUi> = items.map { rule ->
        RecurringCardUi(
            frequencyText = frequencyLabel(rule.frequency),
            dueText = "سررسید: " + Numbers.toPersianDigits(rule.nextDueDate.orEmpty()),
            title = rule.title.orEmpty(),
            amountText = if (hidden) HIDDEN_TODAY_AMOUNT else money(rule.amount, settings),
        )
    }

    /** ویجت وام‌ها: `De.length` وام فعال و `ne` (= `totalRemainingInstallments`، null یعنی NaN). */
    fun loans(activeLoans: Int, remaining: Long?, settings: HomeSettings, hidden: Boolean): LoansUi = LoansUi(
        hasLoans = activeLoans > 0,
        badgeText = if (activeLoans > 0) count(activeLoans) + " وام فعال" else "بدون وام",
        titleText = if (activeLoans > 0) count(activeLoans) + " تسهیلات بانکی جاری" else "بدون بدهی اقساطی فعال",
        remainingText = if (hidden) HIDDEN_TODAY_AMOUNT else money(remaining, settings),
    )

    /** ردیف‌های بانک‌ها: مبلغ `Ze(balance)` و پنهان «••••••». */
    fun banks(items: List<HomeBank>, settings: HomeSettings, hidden: Boolean): List<BankRowUi> = items.map {
        BankRowUi(
            name = it.name,
            amountText = if (hidden) HIDDEN_BANK_AMOUNT else money(it.balance, settings),
            negative = it.balance < 0,
            background = it.background,
            logo = it.logo,
            accountId = it.accountId,
        )
    }

    /** ردیف‌های «آخرین تراکنش‌ها»: `${ft.sign} ${t ? "••••" : Ze(amount)}` و برچسب تاریخ 105. */
    fun recent(items: List<RecentTransaction>, today: JalaliDate, settings: HomeSettings, hidden: Boolean): List<RecentRowUi> = items.map {
        val sign = when (it.kind) {
            RecentKind.Income -> "+"
            RecentKind.Expense -> "−"
            RecentKind.Transfer -> "⇄"
            RecentKind.Reversal -> "↺"
            RecentKind.Other -> ""
        }
        val amount = if (hidden) HIDDEN_TODAY_AMOUNT else money(it.amount, settings)
        RecentRowUi(
            position = it.position,
            title = it.title,
            kind = it.kind,
            account = it.accountLabel,
            amountText = if (sign.isEmpty()) amount else "$sign $amount",
            dateText = RelativeDateLabel.label(it.date, today),
            reversalNumber = it.reversalOf?.let(Numbers::toPersianDigits),
            corrected = it.corrected,
            icon = it.icon,
        )
    }

    /** متن پنهان مبلغ بانک‌ها. */
    const val HIDDEN_BANK_AMOUNT = "••••••"

    /** `hk` هسته. */
    fun frequencyLabel(frequency: String?): String = when (frequency) {
        "daily" -> "روزانه"
        "weekly" -> "هفتگی"
        "biweekly" -> "دو هفته یک‌بار"
        "quarterly" -> "سه ماه یک‌بار (فصلی)"
        "semiannual" -> "شش ماه یک‌بار"
        "yearly" -> "سالانه"
        else -> "ماهانه"
    }

    /** `Number(string)` جاوااسکریپت برای رشتهٔ عددی ساده (فاصله‌های دو سر مجاز، تهی = ۰)؛ نامعتبر = null (NaN). */
    private fun jsNumber(value: String?): Double? {
        val text = value?.trim() ?: return null
        if (text.isEmpty()) return 0.0
        if (!Regex("^[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?$").matches(text)) return null
        return text.toDoubleOrNull()
    }

    /** `percent` اسکریپت 159: `toFixed(1)`، عدد صحیح بدون اعشار و «.» به «/». */
    fun scriptPercent(value: Double): String {
        val rounded = java.math.BigDecimal(value).setScale(1, java.math.RoundingMode.HALF_UP)
        val text = if (rounded.signum() == 0 || rounded.stripTrailingZeros().scale() <= 0) {
            rounded.setScale(0, java.math.RoundingMode.UNNECESSARY).toPlainString()
        } else {
            rounded.toPlainString().replace('.', '/')
        }
        return Numbers.toPersianDigits(text) + "٪"
    }

    private fun isImageUrl(picture: String): Boolean = Regex("^(https?:|data:image/)", RegexOption.IGNORE_CASE).containsMatchIn(picture)

    /** `Number.prototype.toLocaleString("fa-IR")` برای عدد صحیح نامنفی (جداکنندهٔ «٬»). */
    fun faLocale(value: Int): String =
        Numbers.toPersianDigits(value.toString().reversed().chunked(3).joinToString("٬").reversed())

    /** Math.round جاوااسکریپت (نیم به سمت +∞). */
    private fun jsRound(value: Double): Double = if (value.isNaN()) value else floor(value + 0.5)

    private const val REM = 15f
}
