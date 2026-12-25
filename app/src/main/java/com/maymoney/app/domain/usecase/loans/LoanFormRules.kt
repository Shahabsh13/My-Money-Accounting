package com.maymoney.app.domain.usecase.loans

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.LoanDocumentDraft
import com.maymoney.app.domain.model.LoanFormAmounts
import com.maymoney.app.domain.model.LoanFormDraft
import com.maymoney.app.domain.model.LoanFormInvalid
import com.maymoney.app.domain.model.LoanFormPreviewRow
import com.maymoney.app.domain.model.LoanFormSections
import com.maymoney.app.domain.model.LoanFormResult
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot

/**
 * قواعد خالص فرم افزودن/ویرایش وام یا خرید اقساطی (فاز C، برش C-5b)، پورت کد واقعی `067-inline.js`: کامپوننت `_q` (مقداردهی اولیهٔ
 * `useEffect` برای «ثبت وام جدید» / «ثبت قسط جدید» و ویرایش، پیش‌فرض حساب‌های خالی، قسط خودکار، `useMemo`ها، دستگیره‌ها، ارسال `we`
 * با پیام‌ها و حلقه‌های نامعتبر) و کنش‌های صفحهٔ `Sq` (`yt` وام تازه با اسناد هنگام ذخیره، `gt` ویرایش با بازسازی زمان‌بندی که اقساط
 * پرداخت‌شده را نگه می‌دارد). اسناد مثل C-5 از `onAddTransaction` لایهٔ `wrapPaymentJsx` (شمارهٔ سند پیاپی `max + 1`، عنوان = شرح) و
 * `Fe` (به ابتدای آرایه) می‌گذرند.
 *
 * اسکریپت‌های وصلهٔ فرم (112 «تعداد/قسط/درصد سود» و بازنویسی زمان‌بندی پس از ذخیره، 113، 114 «اقساط دستی»، 128، 137 «پیش‌نمایش»،
 * 193) همه فرم را با عنوان‌های قدیمی «ثبت وام بانکی و تسهیلات» / «ثبت خرید اقساطی کالا و خدمات» پیدا می‌کنند که 067 امروز نمی‌سازد
 * (سربرگ «وام بانکی»/«اقساط»/…) ⇒ در WebView کنونی اثری ندارند و پورت نمی‌شوند؛ تنها اثر زندهٔ 193 پنهان شدن «الگوهای پرکاربرد
 * سریع» است (لایهٔ رابط آن را نمی‌کشد). بازنویسی 112 در هر حال برابر همان ذخیرهٔ 067 است (کل = قسط × تعداد).
 *
 * اصلاح‌های فقط Native: **B93** سند ساخته‌شده هنگام ذخیره با تاریخ بعد از پایان سال مالی فعال ⇒ کل ذخیره رد می‌شود (WebView وام و
 * اقساط را ذخیره و فقط آن سند را رد می‌کند)؛ **B94** وام با شناسهٔ غیرعددی: WebView شناسهٔ اقساط تازه را `a.id*100+n` = `NaN` ⇒ `null`
 * می‌نویسد (همهٔ اقساط هم‌شناسه)، Native شناسهٔ تازهٔ یکتا می‌دهد؛ **B95** ویرایش فقط همان وام لمس‌شده را جایگزین می‌کند (WebView همهٔ
 * وام‌های هم‌شناسه را با آن عوض می‌کند)؛ **B96** کارمزد اولیهٔ پنهان: با «مبلغ وام قبلاً خرج شده است» بخش کارمزد پنهان است ولی WebView
 * آن را می‌سنجد (خطای فیلد پنهان)، ذخیره می‌کند و سند کارمزد می‌سازد؛ Native آن را خاموش می‌گیرد؛ **B97** ویرایش وامی که
 * `installmentsCount` ندارد در WebView خطای `TypeError` می‌دهد و فرم باز نمی‌شود؛ Native با تعداد خالی باز می‌کند.
 */
object LoanFormRules {
    val LOAN_TYPES = listOf("bank_loan", "org_loan", "personal")
    val PURCHASE_TYPES = listOf("purchase", "lottery", "other_installment")

    /** `kq`: فاصلهٔ اقساط (ماه). */
    val PERIODS = listOf(1L, 2L, 3L, 6L, 12L)

    /** `Nq`: آیکون‌های شبکهٔ «تغییر آیکون». */
    val ICONS = listOf(
        "🏦" to "وام بانکی", "🤝" to "قرض‌الحسنه", "🏢" to "وام سازمانی", "🏠" to "مسکن", "💍" to "ازدواج", "💵" to "قرض شخصی",
        "🛍️" to "خرید کالا", "🚗" to "بیمه و خودرو", "💻" to "لپ‌تاپ", "📱" to "موبایل", "📺" to "لوازم خانگی", "🎟️" to "قرعه‌کشی",
        "👥" to "صندوق فامیلی", "🎓" to "شهریه", "🧾" to "متفرقه",
    )

    fun isPurchaseType(type: String?): Boolean = type in PURCHASE_TYPES

    private fun isPurchaseOrOther(type: String) = type == "purchase" || type == "other_installment"

    /** `St(x).replace(/\D/g,"")`: ارقام فارسی ⇒ لاتین، سپس فقط ارقام لاتین. */
    fun digits(text: String): String = buildString {
        for (c in text) {
            when (c) {
                in '0'..'9' -> append(c)
                in '۰'..'۹' -> append('0' + (c - '۰'))
            }
        }
    }

    /** `Number(digits)||0` (رقم‌های بیش از Long به سقف Long؛ صفحه‌کلید مبلغ چنین ورودی نمی‌سازد). */
    fun amount(text: String): Long {
        val d = digits(text).trimStart('0')
        if (d.isEmpty()) return 0
        return d.toLongOrNull() ?: Long.MAX_VALUE
    }

    /** `Math.round` برای مقدار نامنفی. */
    private fun round(numerator: Long, denominator: Long): Long = Math.floorDiv(numerator * 2 + denominator, denominator * 2)

    /** `lr(t, s)`: افزودن ماه به تاریخ شمسی با سقف روز ماه مقصد (ماه‌های ۷ تا ۱۲ روز ۳۱ ندارند؛ اسفند کبیسه ۳۰). */
    fun addMonths(date: String, months: Long, today: String): String {
        if (date.isEmpty()) return today
        val parts = date.map { if (it in '۰'..'۹') '0' + (it - '۰') else it }.joinToString("").replace(",", "").replace("٬", "")
            .replace('-', '/').split('/')
        if (parts.size < 3) return date
        val y = jsParseInt(parts[0]) ?: return date
        val m = jsParseInt(parts[1]) ?: return date
        val d = jsParseInt(parts[2]) ?: return date
        val total = y * 12 + (m - 1) + months
        val year = Math.floorDiv(total, 12L)
        val month = Math.floorMod(total, 12L) + 1
        var day = d
        if (month > 6 && day == 31L) day = 30
        val limit = monthLength(year, month)
        if (day > limit) day = limit
        return "$year/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"
    }

    /** `parseInt(x, 10)`: فاصلهٔ آغاز، علامت و ارقام آغازین؛ بی رقم ⇒ NaN (null). */
    private fun jsParseInt(text: String): Long? {
        val t = text.trimStart()
        var i = 0
        var negative = false
        if (i < t.length && (t[i] == '+' || t[i] == '-')) { negative = t[i] == '-'; i++ }
        val start = i
        while (i < t.length && t[i] in '0'..'9') i++
        if (i == start) return null
        val v = t.substring(start, i).take(15).toLong()
        return if (negative) -v else v
    }

    /** `rn`: شش ماه ۳۱ روزه، پنج ماه ۳۰ روزه، اسفند ۲۹ (کبیسه ۳۰؛ جدول چرخه‌های `f9`). */
    private fun monthLength(year: Long, month: Long): Long = when {
        month in 1..6 -> 31
        month in 7..11 || isLeap(year) -> 30
        else -> 29
    }

    /** `f9` (همان جدول چرخه‌های [JalaliCalendar]). */
    private fun isLeap(year: Long): Boolean = JalaliCalendar.isLeapYear(year.toInt())

    // ── باز شدن فرم (`useEffect` اول و دوم `_q`) ─────────────────────────────────────────────────────────────────────────

    private fun defaultIcon(type: String) = when (type) {
        "purchase" -> "🛍️"
        "lottery" -> "🎟️"
        "other_installment" -> "🧾"
        "personal" -> "🤝"
        "org_loan" -> "🏢"
        else -> "🏦"
    }

    private fun longText(value: Long?): String = if (value == null || value == 0L) "" else value.toString()

    /**
     * «ثبت وام جدید» / «ثبت قسط جدید» یا «ثبت اولین …» (`tt(domain, type)`): [targetDomain] زبانهٔ صفحه، [initialType] نوع اولیه
     * (`P`؛ دکمه‌های صفحه آن را نمی‌دهند ⇒ وام بانکی / خرید اقساطی). [firstAccount] `Ie[0].name` (نخستین حساب بانک/صندوق، "" اگر نیست).
     */
    fun openNew(targetDomain: String, initialType: String?, firstAccount: String, today: String): LoanFormDraft {
        var type = initialType ?: if (targetDomain == "purchases") "purchase" else "bank_loan"
        if (targetDomain == "purchases" && type !in PURCHASE_TYPES) type = "purchase"
        if (targetDomain == "loans" && type !in LOAN_TYPES) type = "bank_loan"
        val (spent, down, count) = when (type) {
            "bank_loan", "org_loan" -> Triple(false, false, "12")
            "personal" -> Triple(false, false, "6")
            "lottery" -> Triple(false, false, "10")
            "other_installment" -> Triple(true, false, "4")
            else -> Triple(true, true, "4")
        }
        return settle(
            LoanFormDraft(
                domain = targetDomain, editingPosition = null, type = type, name = "", principalText = "", receiveDate = today,
                icon = defaultIcon(type), iconsOpen = false, alreadySpent = spent, spentDialog = false, destination = "", hasDown = down,
                downText = "", downAccount = firstAccount, downDate = today, seller = "", lotteryReceived = false,
                lotteryAccount = firstAccount, lotteryDate = today, lotteryNote = "", hasFee = false, feeText = "", feeAccount = firstAccount,
                countText = count, installmentText = "", installmentManual = false, firstDue = addMonths(today, 1, today), period = 1,
                description = "", error = null, submitted = false,
            ),
            firstAccount,
        )
    }

    /** دکمهٔ ویرایش وام بی سند پیوسته (`it(we)`): مقداردهی از وام [loan] در جایگاه [position]. */
    fun openEdit(loan: Loan, position: Int, firstAccount: String, today: String): LoanFormDraft {
        val domain = if (isPurchaseType(loan.type)) "purchases" else "loans"
        val type = loan.type?.takeIf { it.isNotEmpty() } ?: if (domain == "purchases") "purchase" else "bank_loan"
        return settle(
            LoanFormDraft(
                domain = domain, editingPosition = position, type = type, name = loan.name.orEmpty(), principalText = longText(loan.amount),
                receiveDate = loan.receiveDate?.takeIf { it.isNotEmpty() } ?: today,
                icon = loan.icon?.takeIf { it.isNotEmpty() } ?: defaultIcon(type), iconsOpen = false,
                alreadySpent = loan.alreadySpent, spentDialog = false, destination = loan.destinationAccount.orEmpty(),
                hasDown = loan.hasDownPayment == true, downText = longText(loan.downPaymentAmount),
                downAccount = loan.downPaymentAccount?.takeIf { it.isNotEmpty() } ?: firstAccount,
                downDate = loan.downPaymentDate?.takeIf { it.isNotEmpty() } ?: loan.receiveDate?.takeIf { it.isNotEmpty() } ?: today,
                seller = loan.sellerOrProvider.orEmpty(), lotteryReceived = loan.isLotteryReceived == true,
                lotteryAccount = loan.lotteryReceivedAccount?.takeIf { it.isNotEmpty() } ?: firstAccount,
                lotteryDate = loan.lotteryReceivedDate?.takeIf { it.isNotEmpty() } ?: loan.receiveDate?.takeIf { it.isNotEmpty() } ?: today,
                lotteryNote = loan.lotteryRoundNote.orEmpty(), hasFee = loan.hasUpfrontFee == true, feeText = longText(loan.upfrontFeeAmount),
                feeAccount = loan.upfrontFeeAccount?.takeIf { it.isNotEmpty() } ?: firstAccount,
                // B97: `a.installmentsCount.toString()` بی کلید در WebView TypeError است؛ Native تعداد خالی.
                countText = loan.installmentsCount?.toString().orEmpty(),
                installmentText = longText(loan.installmentAmount), installmentManual = true,
                firstDue = loan.firstDueDate?.takeIf { it.isNotEmpty() } ?: addMonths(today, 1, today),
                period = loan.periodInterval?.takeIf { it != 0L } ?: 1, description = loan.description.orEmpty(), error = null, submitted = false,
            ),
            firstAccount,
        )
    }

    /**
     * اثرهای پس از هر تغییر: حساب‌های خالی ⇒ `Ie[0]` (کارمزد: حساب واریز یا `Ie[0]`)، و قسط خودکار (`Fe` خاموش): قرعه‌کشی
     * `round(Re/tt)` اگر مبلغ کل هست، بقیه `round(gt/tt)` اگر مانده قابل تقسیط هست.
     */
    fun settle(draft: LoanFormDraft, firstAccount: String): LoanFormDraft {
        var d = draft
        if (firstAccount.isNotEmpty()) {
            if (d.downAccount.isEmpty()) d = d.copy(downAccount = firstAccount)
            if (d.lotteryAccount.isEmpty()) d = d.copy(lotteryAccount = firstAccount)
            if (d.feeAccount.isEmpty()) d = d.copy(feeAccount = d.destination.ifEmpty { firstAccount })
        }
        if (!d.installmentManual) {
            val a = amounts(d)
            if (d.type == "lottery") {
                if (a.principal > 0) d = d.copy(installmentText = round(a.principal, a.count).toString())
            } else if (a.financed > 0) {
                d = d.copy(installmentText = round(a.financed, a.count).toString())
            }
        }
        return d
    }

    fun amounts(d: LoanFormDraft): LoanFormAmounts {
        val principal = amount(d.principalText)
        val count = maxOf(1L, amount(d.countText).takeIf { it != 0L } ?: 1L)
        val down = if (d.hasDown) amount(d.downText) else 0L
        val fee = amount(d.feeText)
        val financed = if (isPurchaseOrOther(d.type)) maxOf(0L, principal - down) else principal
        val installment = amount(d.installmentText)
        val total = installment * count
        val difference = if (isPurchaseOrOther(d.type)) down + total - principal else total - principal
        return LoanFormAmounts(principal, count, down, fee, financed, installment, total, difference)
    }

    fun sections(d: LoanFormDraft): LoanFormSections {
        val purchaseOrOther = isPurchaseOrOther(d.type)
        val lottery = d.type == "lottery"
        val bank = d.domain == "loans"
        val feeToggle = d.type == "bank_loan" && d.alreadySpent != true && bank
        return LoanFormSections(
            seller = purchaseOrOther, down = purchaseOrOther, downFields = purchaseOrOther && d.hasDown, lottery = lottery,
            lotteryFields = lottery && d.lotteryReceived, bank = bank, destination = bank && d.alreadySpent != true, feeToggle = feeToggle,
            feeFields = feeToggle && d.hasFee,
        )
    }

    /** ردیف‌های کارت خلاصهٔ اقساط. */
    fun preview(d: LoanFormDraft): List<LoanFormPreviewRow> {
        val a = amounts(d)
        val lottery = d.type == "lottery"
        val rows = mutableListOf(
            LoanFormPreviewRow(if (lottery) "سهم ماهانه:" else "مبلغ هر قسط:", a.installment, null, LoanFormPreviewRow.Tone.INSTALLMENT),
            LoanFormPreviewRow(
                if (lottery) "مجموع واریزی شما (${LoanWriteRules.te(a.count.toString())} دوره):" else "کل بازپرداخت (${LoanWriteRules.te(a.count.toString())} قسط):",
                a.total, null, LoanFormPreviewRow.Tone.TOTAL,
            ),
        )
        if (isPurchaseOrOther(d.type) && d.hasDown) rows += LoanFormPreviewRow("پیش‌پرداخت اولیه نقدی:", a.down, null, LoanFormPreviewRow.Tone.DOWN)
        if (a.principal > 0 && !lottery) {
            rows += when {
                a.difference > 0 -> LoanFormPreviewRow("مابه‌التفاوت بازپرداخت (سود یا کارمزد تعهد):", a.difference, null, LoanFormPreviewRow.Tone.PROFIT)
                a.difference == 0L -> LoanFormPreviewRow("نوع بازپرداخت:", null, "بدون سود مازاد (قرض‌الحسنه / اقساط بدون کارمزد)", LoanFormPreviewRow.Tone.ZERO)
                else -> LoanFormPreviewRow("توجه:", null, "مجموع بازپرداخت کمتر از اصل فاکتور است", LoanFormPreviewRow.Tone.LESS)
            }
        }
        return rows
    }

    // ── دستگیره‌های ورودی (state + `De(!1)`) ─────────────────────────────────────────────────────────────────────────────

    fun principal(d: LoanFormDraft, text: String) = d.copy(principalText = text, installmentManual = false)

    fun down(d: LoanFormDraft, text: String) = d.copy(downText = text, installmentManual = false)

    fun count(d: LoanFormDraft, text: String) = d.copy(countText = digits(text), installmentManual = false)

    /** `$t`: قسط دستی؛ در قرعه‌کشی مبلغ کل = سهم × تعداد. */
    fun installment(d: LoanFormDraft, text: String): LoanFormDraft {
        var next = d.copy(installmentText = text, installmentManual = true)
        if (d.type == "lottery") {
            val share = amount(text)
            val count = amounts(d).count
            if (share > 0 && count > 0) next = next.copy(principalText = (share * count).toString())
        }
        return next
    }

    /** `zt`: روشن ⇒ پنجرهٔ «توجه حسابداری»، خاموش ⇒ همان دم. */
    fun toggleSpent(d: LoanFormDraft) = if (d.alreadySpent == true) d.copy(alreadySpent = false) else d.copy(spentDialog = true)

    /** `Kt` «متوجه شدم، تایید». */
    fun confirmSpent(d: LoanFormDraft) = d.copy(alreadySpent = true, spentDialog = false)

    // ── ارسال (`we`) ────────────────────────────────────────────────────────────────────────────────────────────────────

    /** B96: کارمزد فقط وقتی بخش آن دیده می‌شود (وام بانکی و «قبلاً خرج شده» خاموش). */
    fun feeActive(d: LoanFormDraft): Boolean = d.type == "bank_loan" && d.hasFee && d.alreadySpent != true

    fun invalid(d: LoanFormDraft): LoanFormInvalid {
        if (!d.submitted) return LoanFormInvalid()
        val a = amounts(d)
        return LoanFormInvalid(
            name = d.name.isBlank(),
            principal = if (d.type == "lottery") a.principal == 0L && a.installment <= 0 else a.principal <= 0,
            down = d.hasDown && (a.down <= 0 || a.down >= a.principal),
            fee = feeActive(d) && a.fee <= 0,
            count = d.countText.isBlank(),
            installment = a.installment <= 0,
        )
    }

    /** پیام خطای `we` یا null. */
    fun validate(d: LoanFormDraft): String? {
        val a = amounts(d)
        val purchases = d.domain == "purchases"
        if (d.name.isBlank()) {
            return if (purchases) {
                when (d.type) {
                    "lottery" -> "لطفاً نام قرعه‌کشی یا صندوق خانگی را مشخص نمایید."
                    "other_installment" -> "لطفاً عنوان قسط یا تعهد متفرقه را وارد کنید (مثلاً شهریه دانشگاه)."
                    else -> "لطفاً نام خرید یا کالا را وارد کنید (مثلاً بیمه خودرو، گوشی موبایل)."
                }
            } else {
                "لطفاً نام وام یا تسهیلات را وارد کنید."
            }
        }
        val total = totalAmount(d, a)
        if (total <= 0) {
            return if (purchases) {
                if (d.type == "lottery") "لطفاً سهم ماهانه یا مبلغ کل قرعه‌کشی را وارد کنید." else "لطفاً مبلغ کل خرید یا تعهد را وارد کنید."
            } else {
                "لطفاً مبلغ اصل وام دریافتی را وارد کنید."
            }
        }
        if (isPurchaseOrOther(d.type) && d.hasDown && (a.down <= 0 || a.down >= total)) {
            return if (a.down <= 0) "شما گزینه پیش‌پرداخت نقدی را فعال کرده‌اید، لطفاً مبلغ پیش‌پرداخت را وارد کنید یا تیک آن را بردارید."
            else "مبلغ پیش‌پرداخت نمی‌تواند مساوی یا بیشتر از کل مبلغ تعهد باشد."
        }
        if (digits(d.countText).isEmpty()) return "لطفاً تعداد اقساط را وارد کنید."
        if (a.installment <= 0) return if (d.type == "lottery") "لطفاً مبلغ سهم ماهانه صندوق را وارد کنید." else "لطفاً مبلغ هر قسط را مشخص نمایید."
        if (feeActive(d) && a.fee <= 0) return "شما گزینه کارمزد اولیه را فعال کرده‌اید، لطفاً مبلغ آن را وارد کنید یا تیک آن را بردارید."
        if (d.domain == "loans" && d.alreadySpent != true && d.destination.isBlank()) return "لطفاً حساب دریافت وام را انتخاب کنید."
        return null
    }

    /** `kt`: قرعه‌کشی بی مبلغ کل ⇒ سهم × تعداد. */
    private fun totalAmount(d: LoanFormDraft, a: LoanFormAmounts) = if (d.type == "lottery" && a.principal == 0L) a.installment * a.count else a.principal

    /**
     * `reminderDaysBefore`: `Number(__safeGet("hesabno:checkAlertDays"))||3` (مقدار کسری یا نامعتبر ⇒ ۳؛ ستون عدد صحیح است).
     */
    fun alertDays(raw: String?): Long {
        val value = LoanWriteRules.jsNumber(raw?.let { LegacyId(it, false) }) ?: return 3
        if (value == 0.0 || value != Math.floor(value) || Math.abs(value) > 1e15) return 3
        return value.toLong()
    }

    /** وام ذخیره‌شده (`ft`/`Tt` در `we`) روی [base] (ویرایش: همهٔ کلیدهای وام قبلی می‌مانند). */
    private fun record(d: LoanFormDraft, base: Loan, a: LoanFormAmounts, alertDays: Long): Loan {
        val xt = isPurchaseType(d.type)
        val purchaseOrOther = isPurchaseOrOther(d.type)
        val lottery = d.type == "lottery"
        val fee = feeActive(d)
        return base.copy(
            type = d.type,
            name = d.name.trim(),
            amount = totalAmount(d, a),
            receiveDate = d.receiveDate,
            icon = d.icon,
            alreadySpent = if (xt) true else d.alreadySpent,
            destinationAccount = if (xt || d.alreadySpent == true) null else d.destination,
            hasDownPayment = if (purchaseOrOther) d.hasDown else null,
            downPaymentAmount = if (purchaseOrOther && d.hasDown) a.down else null,
            downPaymentAccount = if (purchaseOrOther && d.hasDown) d.downAccount else null,
            downPaymentDate = if (purchaseOrOther && d.hasDown) d.downDate else null,
            sellerOrProvider = if (purchaseOrOther) d.seller.trim().takeIf { it.isNotEmpty() } else null,
            isLotteryReceived = if (lottery) d.lotteryReceived else null,
            lotteryReceivedDate = if (lottery && d.lotteryReceived) d.lotteryDate else null,
            lotteryReceivedAccount = if (lottery && d.lotteryReceived) d.lotteryAccount else null,
            lotteryRoundNote = if (lottery) d.lotteryNote.trim().takeIf { it.isNotEmpty() } else null,
            hasUpfrontFee = if (d.type == "bank_loan") fee else null,
            upfrontFeeAmount = if (fee) a.fee else null,
            upfrontFeeAccount = if (fee) d.feeAccount else null,
            totalRepaymentAmount = a.total,
            installmentsCount = a.count,
            installmentAmount = a.installment,
            firstDueDate = d.firstDue,
            periodInterval = d.period,
            description = d.description.trim().takeIf { it.isNotEmpty() },
            reminder = true,
            reminderDaysBefore = alertDays,
        )
    }

    private fun emptyLoan(id: LegacyId) = Loan(
        position = 0, id = id, type = null, name = null, amount = null, receiveDate = null, icon = null, alreadySpent = null,
        destinationAccount = null, hasDownPayment = null, downPaymentAmount = null, downPaymentAccount = null, downPaymentDate = null,
        sellerOrProvider = null, isLotteryReceived = null, lotteryReceivedDate = null, lotteryReceivedAccount = null, lotteryRoundNote = null,
        hasUpfrontFee = null, upfrontFeeAmount = null, upfrontFeeAccount = null, totalRepaymentAmount = null, installmentsCount = null,
        installmentAmount = null, firstDueDate = null, periodInterval = null, description = null, reminder = null, reminderDaysBefore = null,
        status = null, createdAt = null, extraJson = null,
    )

    private fun installmentRow(
        id: LegacyId?,
        loan: Loan,
        n: Long,
        count: Long,
        amount: Long?,
        due: String,
        paid: Installment?,
        notes: String?,
    ) = Installment(
        position = 0, id = id, loanId = loan.id, loanName = loan.name, loanType = loan.type, installmentNumber = n, totalInstallments = count,
        amount = amount, dueDate = due, status = if (paid != null) "paid" else "pending", paidDate = paid?.paidDate,
        paidFromAccount = paid?.paidFromAccount, transactionId = paid?.transactionId, notes = notes, extraJson = null,
    )

    /** `Number(id)` یا null اگر `NaN`. */
    private fun numericId(id: LegacyId?): Double? = LoanWriteRules.jsNumber(id)

    private fun idText(value: Double): String =
        if (value == Math.floor(value) && Math.abs(value) < 1e21) value.toLong().toString() else value.toString()

    /**
     * ارسال `we` و ذخیرهٔ `yt`/`gt`. [loanId] شناسهٔ وام تازه (`Date.now()`)، [nextId] شناسهٔ هر سند تازه (`__hesabnoNextId`)، [today]
     * `Rt()` (createdAt)، [alertDays] از [alertDays]، [fiscalKey] کلید سال مالی تاریخ، [fiscalEnd] پایان سال فعال ("" = بی سقف).
     */
    fun submit(
        draft: LoanFormDraft,
        snapshot: LoanWriteSnapshot,
        loanId: Long,
        nextId: () -> Long,
        today: String,
        alertDays: Long,
        fiscalKey: (String) -> String,
        fiscalEnd: String,
    ): LoanFormResult {
        val opened = draft.copy(submitted = true, error = null)
        validate(opened)?.let { return LoanFormResult.Invalid(opened.copy(error = it)) }
        val a = amounts(opened)
        val position = opened.editingPosition
        return if (position == null) {
            LoanFormResult.Written(create(opened, snapshot, a, loanId, nextId, today, alertDays, fiscalKey, fiscalEnd))
        } else {
            LoanFormResult.Written(update(opened, snapshot, position, a, loanId, alertDays, today))
        }
    }

    private fun create(
        d: LoanFormDraft,
        snapshot: LoanWriteSnapshot,
        a: LoanFormAmounts,
        loanId: Long,
        nextId: () -> Long,
        today: String,
        alertDays: Long,
        fiscalKey: (String) -> String,
        fiscalEnd: String,
    ): LoanWriteOutcome {
        val id = LegacyId(loanId.toString(), true)
        val loan = record(d, emptyLoan(id), a, alertDays).copy(status = "active", createdAt = today)
        val rows = (1..a.count).map { n ->
            installmentRow(LegacyId((loanId * 100 + n).toString(), true), loan, n, a.count, a.installment, addMonths(d.firstDue, (n - 1) * d.period, today), null, null)
        }
        val docs = documents(loan)
        val blocked = docs.firstOrNull { LoanWriteRules.afterFiscalEnd(fiscalKey(it.date), fiscalEnd) }
        if (blocked != null) return LoanWriteOutcome.Refused(LoanWriteRules.fiscalMessage(fiscalEnd))
        var number = LoanWriteRules.jsNumber(LoanWriteRules.nextDocumentNumber(snapshot.documents))!!.toLong()
        val drafts = docs.map { it.copy(id = LegacyId(nextId().toString(), true), documentNumber = LegacyId((number++).toString(), true)) }
        val loans = listOf(loan) + snapshot.loans
        val installments = snapshot.installments + rows
        return LoanWriteOutcome.Saved(
            LoanWritePlan(
                loans = loans.mapIndexed { i, l -> l.copy(position = i) },
                installments = installments.mapIndexed { i, x -> x.copy(position = i) },
                newDocuments = drafts,
                toast = drafts.lastOrNull()?.let(LoanWriteRules::savedToast),
            ),
        )
    }

    private val LOAN_CATEGORY = mapOf("bank_loan" to "تسهیلات و وام بانکی", "org_loan" to "وام سازمانی و شرکتی")

    /** اسناد `yt` به ترتیب ساخت (شناسه و شمارهٔ سند بعداً). */
    private fun documents(loan: Loan): List<LoanDocumentDraft> {
        val list = mutableListOf<LoanDocumentDraft>()
        fun doc(amount: Long?, type: String, account: String, category: String, date: String, description: String) =
            LoanDocumentDraft(LegacyId("0", true), LegacyId("0", true), amount, type, account, category, date, description, loan.id, null)
        val type = loan.type
        val name = loan.name.orEmpty()
        val receive = loan.receiveDate.orEmpty()
        if (type in LOAN_TYPES) {
            val destination = loan.destinationAccount.orEmpty()
            if (loan.alreadySpent != true && destination.isNotEmpty()) {
                list += doc(loan.amount, "income", destination, LOAN_CATEGORY[type] ?: "قرض شخصی", receive, "$name - وام دریافتی")
            }
            val feeAccount = loan.upfrontFeeAccount.orEmpty()
            if (loan.hasUpfrontFee == true && (loan.upfrontFeeAmount ?: 0L) != 0L && feeAccount.isNotEmpty()) {
                list += doc(loan.upfrontFeeAmount, "expense", feeAccount, "کارمزد و هزینه بانکی", receive, "کارمزد اولیه دریافت $name")
            }
        }
        val downAccount = loan.downPaymentAccount.orEmpty()
        if ((type == "purchase" || type == "other_installment") && loan.hasDownPayment == true && (loan.downPaymentAmount ?: 0L) != 0L &&
            downAccount.isNotEmpty()
        ) {
            val seller = loan.sellerOrProvider?.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
            list += doc(
                loan.downPaymentAmount, "expense", downAccount,
                if (type == "other_installment") "پیش‌پرداخت تعهد / قسط" else "پیش‌پرداخت خرید اقساطی",
                loan.downPaymentDate?.takeIf { it.isNotEmpty() } ?: receive, "پیش‌پرداخت نقدی $name$seller",
            )
        }
        val lotteryAccount = loan.lotteryReceivedAccount.orEmpty()
        if (type == "lottery" && loan.isLotteryReceived == true && lotteryAccount.isNotEmpty()) {
            list += doc(
                loan.amount, "income", lotteryAccount, "دریافت سهم قرعه‌کشی خانگی",
                loan.lotteryReceivedDate?.takeIf { it.isNotEmpty() } ?: receive, "دریافت کل وجه قرعه‌کشی $name",
            )
        }
        return list
    }

    /** `gt` با اقساط `de` (اقساط پرداخت‌شدهٔ هم‌شماره می‌مانند، یادداشت نخستین قسط هم‌شماره). [freshId] برای B94. */
    private fun update(
        d: LoanFormDraft,
        snapshot: LoanWriteSnapshot,
        position: Int,
        a: LoanFormAmounts,
        freshId: Long,
        alertDays: Long,
        today: String,
    ): LoanWriteOutcome {
        val base = snapshot.loans.getOrNull(position) ?: return LoanWriteOutcome.Unchanged
        val loan = record(d, base, a, alertDays)
        val own = snapshot.installments.filter { it.loanId == base.id }
        val paid = LinkedHashMap<Long, Installment>()
        own.filter { it.status == "paid" }.forEach { inst -> inst.installmentNumber?.let { paid[it] = inst } }
        val baseNumber = numericId(base.id)
        val rows = (1..a.count).map { n ->
            val p = paid[n]
            val notes = own.firstOrNull { it.installmentNumber == n }?.notes
            val id = when {
                p != null -> p.id
                baseNumber != null -> LegacyId(idText(baseNumber * 100 + n), true)
                // B94: WebView `NaN` ⇒ `null` (همهٔ اقساط هم‌شناسه)؛ Native شناسهٔ تازهٔ یکتا.
                else -> LegacyId((freshId * 100 + n).toString(), true)
            }
            installmentRow(id, loan, n, a.count, if (p != null) p.amount else a.installment, addMonths(d.firstDue, (n - 1) * d.period, today), p, notes)
        }
        val completed = rows.isNotEmpty() && rows.all { it.status == "paid" }
        val saved = loan.copy(status = if (completed) "completed" else "active")
        // B95: فقط همان وام لمس‌شده (WebView همهٔ وام‌های هم‌شناسه را جایگزین می‌کند).
        val loans = snapshot.loans.mapIndexed { i, l -> if (i == position) saved else l }
        val installments = snapshot.installments.filter { it.loanId != base.id } + rows
        return LoanWriteOutcome.Saved(
            LoanWritePlan(loans.mapIndexed { i, l -> l.copy(position = i) }, installments.mapIndexed { i, x -> x.copy(position = i) }),
        )
    }
}
