package com.maymoney.app.domain.usecase.accounts

import com.maymoney.app.domain.model.AccountFormState
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.usecase.home.BankCatalog

/**
 * فرم «تعریف/ویرایش حساب» (`wk` در `067-inline.js`، فاز C، C-3): باز شدن (`useEffect`)، تغییر هر کادر (`V` بانک، `X` شماره حساب،
 * `B` عنوان، `ee` کارت، `C` شبا، `W` مانده) و «ذخیره سرفصل»/«ثبت و ذخیره بانک» (`ce`)؛ نام حساب بانکی با `Jd`. بی‌حالت.
 *
 * ارقام فارسی/عربی را [EditAccountsUseCase]/ViewModel پیش از این قواعد لاتین می‌کند (B73)؛ این‌جا `\D` مثل JS فقط ارقام لاتین را
 * نگه می‌دارد تا آزمون تفاضلی دقیق بماند.
 */
object AccountFormRules {
    const val NAME_MAX = 25
    const val ERROR_BANK = "لطفاً بانک مورد نظر را انتخاب کنید."
    const val ERROR_ACCOUNT_NUMBER = "شماره حساب اجباری است. لطفاً شماره حساب را وارد کنید تا ۶ رقم آخر آن در عنوان قرار گیرد."
    const val ERROR_NAME = "لطفاً عنوان حساب را وارد کنید."

    /** مانده اولیه حداکثر ۱۵ رقم، همان سقف صفحه‌کلید مبلغ 214 که این کادر را پر می‌کند (`MAX_DIGITS`). */
    const val BALANCE_MAX_DIGITS = 15

    /** کد بانک‌ها (`fs[i].code`) برای جست‌وجوی «انتخاب بانک» (`lN`). */
    private val BANK_CODES: Map<String, String> = linkedMapOf(
        "بانک مسکن" to "014",
        "بانک دی" to "066",
        "بانک ملی ایران" to "017",
        "بانک ملت" to "012",
        "بانک پاسارگاد" to "057",
        "بانک پارسیان" to "054",
        "بانک شهر" to "061",
        "بانک آینده" to "062",
        "بانک سامان" to "056",
        "بانک تجارت" to "018",
        "بانک صادرات ایران" to "019",
        "بانک سپه" to "015",
        "بانک اقتصاد نوین" to "055",
        "بانک انصار" to "063",
        "بانک سینا" to "059",
        "بانک کشاورزی" to "016",
        "بانک قرض‌الحسنه مهر ایران" to "060",
        "پست بانک ایران" to "021",
        "بانک صنعت و معدن" to "011",
        "بانک توسعه تعاون" to "022",
        "بانک کارآفرین" to "053",
        "بانک سرمایه" to "058",
        "بانک رفاه کارگران" to "013",
        "بانک حکمت ایرانیان" to "065",
        "بانک ایران زمین" to "069",
        "بانک گردشگری" to "064",
        "بانک قوامین" to "052",
        "بانک خاورمیانه" to "078",
        "بانک قرض‌الحسنه رسالت" to "070",
        "بانک مهر اقتصاد" to "079",
        "مؤسسه اعتباری ثامن الحجج" to "081",
        "مؤسسه اعتباری کوثر" to "073",
        "مؤسسه اعتباری نور" to "080",
        "مؤسسه اعتباری ثامن" to "082",
        "مؤسسه اعتباری توسعه" to "051",
        "مؤسسه اعتباری ملل" to "075",
        "فردا بانک" to "085",
        "تجارت الکترونیک پارسیان (تاپ)" to "086",
        "سرزمین هوشمند پاد" to "087",
        "بلوبانک (سامان)" to "056",
        "بانک توسعه صادرات ایران" to "020",
        "بانک مرکزی جمهوری اسلامی ایران" to "010",
        "سایر بانک‌ها" to "999",
    )

    private val NOT_DIGIT = Regex("[^0-9]")
    private val PARENS = Regex("\\(([^)]+)\\)")
    private val EDGE_PARENS = Regex("^\\(+|\\)+$")
    private val CARD_GROUP = Regex("(\\d{4})(?=\\d)")
    private val NOT_SHEBA = Regex("[^A-Z0-9]")

    private fun digits(text: String?): String = text.orEmpty().replace(NOT_DIGIT, "")

    /** `te`: ارقام لاتین ← فارسی. */
    private fun persian(text: String): String = buildString(text.length) {
        text.forEach { append(if (it in '0'..'9') '۰' + (it - '0') else it) }
    }

    /**
     * نام حساب بانکی (`Jd`): نام رسمی بانک (`yk`) یا متن داده‌شده، «(عنوان)» بی پرانتزهای لبه، و « - » با ۶ رقم آخر شماره حساب
     * (≥ ۴ رقم)، وگرنه ۶ رقم آخر کارت (≥ ۴ رقم)، وگرنه همان شماره حساب کوتاه؛ ارقام فارسی. بانک خالی ⇒ "".
     */
    fun bankAccountName(bankName: String?, accountNumber: String?, title: String?, cardNumber: String?): String {
        val bank = BankCatalog.find(bankName)
        val base = bank?.name ?: bankName.orEmpty().trim()
        if (base.isEmpty()) return ""
        val clean = title.orEmpty().trim().replace(EDGE_PARENS, "").trim()
        val account = digits(accountNumber)
        val card = digits(cardNumber)
        val tail = when {
            account.length >= 4 -> account.takeLast(6)
            card.length >= 4 -> card.takeLast(6)
            account.isNotEmpty() -> account
            else -> ""
        }
        var name = base
        if (clean.isNotEmpty()) name = "$name ($clean)"
        if (tail.isNotEmpty()) name = "$name - ${persian(tail)}"
        return name
    }

    /**
     * «انتخاب بانک» (`E` در `wk`): همهٔ بانک‌های `fs` به همان ترتیب، یا با متن `trim().toLowerCase()` نام/نام کوتاه/کد شامل آن.
     */
    fun bankSearch(query: String): List<com.maymoney.app.domain.model.BankInfo> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return BankCatalog.banks
        return BankCatalog.banks.filter { b ->
            b.name.lowercase().contains(q) || b.shortName.lowercase().contains(q) || BANK_CODES[b.name].orEmpty().contains(q)
        }
    }

    /** بانک انتخاب‌شده در فهرست (`x.bankName === K.name || x.bankName === K.shortName`). */
    fun isSelectedBank(bankName: String?, bank: com.maymoney.app.domain.model.BankInfo): Boolean =
        bankName != null && (bankName == bank.name || bankName == bank.shortName)

    /** باز شدن فرم (`useEffect([s])`): مانده از `initialBalance` truthy، عنوان از `customTitle` یا متن داخل پرانتز نام. */
    fun open(draft: AccountRecord, bank: Boolean, isNew: Boolean, hierarchical: Boolean): AccountFormState {
        val balance = draft.initialBalance?.takeIf { it != 0L }?.toString().orEmpty()
        val title = draft.customTitle ?: draft.name?.let { PARENS.find(it)?.groupValues?.get(1) }.orEmpty()
        return AccountFormState(draft, title, balance, bank, isNew, hierarchical)
    }

    /** انتخاب بانک (`V`): نام تازه با `Jd` (یا خود نام بانک)، شکلک 🏦، خطا پاک. */
    fun selectBank(state: AccountFormState, bankName: String): AccountFormState {
        val d = state.draft
        val name = bankAccountName(bankName, d.accountNumber, state.customTitle, d.cardNumber).ifEmpty { bankName }
        return state.copy(draft = d.copy(bankName = bankName, name = name, picture = "🏦"), error = null)
    }

    /** شماره حساب (`X`): فقط ارقام؛ با بانک نام دوباره ساخته می‌شود (`Z || he.name`). */
    fun accountNumber(state: AccountFormState, text: String): AccountFormState {
        val d = state.draft
        val value = digits(text)
        val name = if (d.bankName != null) bankAccountName(d.bankName, value, state.customTitle, d.cardNumber) else d.name
        return state.copy(draft = d.copy(accountNumber = value, name = name?.ifEmpty { d.name } ?: d.name), error = null)
    }

    /** عنوان حساب (`B`): `customTitle` همان متن خام؛ با بانک نام دوباره ساخته می‌شود. */
    fun title(state: AccountFormState, text: String): AccountFormState {
        val d = state.draft
        val name = if (d.bankName != null) bankAccountName(d.bankName, d.accountNumber, text, d.cardNumber) else d.name
        return state.copy(customTitle = text, draft = d.copy(customTitle = text, name = name?.ifEmpty { d.name } ?: d.name), error = null)
    }

    /** کارت (`ee`): ۱۶ رقم در گروه‌های چهارتایی با «-»؛ خطا دست نمی‌خورد (مثل WebView). */
    fun cardNumber(state: AccountFormState, text: String): AccountFormState {
        val d = state.draft
        val value = digits(text).take(16).replace(CARD_GROUP, "$1-")
        val name = if (d.bankName != null) bankAccountName(d.bankName, d.accountNumber, state.customTitle, value) else d.name
        return state.copy(draft = d.copy(cardNumber = value, name = name?.ifEmpty { d.name } ?: d.name))
    }

    /** شبا (`C`): حروف بزرگ و رقم؛ بی «IR» ⇒ «IR» + فقط ارقام؛ ۲۶ نویسه. */
    fun sheba(state: AccountFormState, text: String): AccountFormState {
        var value = text.uppercase().replace(NOT_SHEBA, "")
        if (!value.startsWith("IR") && value.isNotEmpty()) value = "IR" + digits(value)
        return state.copy(draft = state.draft.copy(sheba = value.take(26)))
    }

    /** مانده اولیه (`W`): فقط ارقام (حداکثر ۱۵ مثل 214)؛ خالی ⇒ بی `initialBalance`. */
    fun balance(state: AccountFormState, text: String): AccountFormState {
        val value = digits(text).take(BALANCE_MAX_DIGITS)
        return state.copy(balanceText = value, draft = state.draft.copy(initialBalance = value.toLongOrNull()))
    }

    /** نام (`maxLength: 25`، `slice(0, 25)`). */
    fun name(state: AccountFormState, text: String): AccountFormState = state.copy(draft = state.draft.copy(name = text.take(NAME_MAX)))

    fun description(state: AccountFormState, text: String): AccountFormState = state.copy(draft = state.draft.copy(description = text))

    fun branch(state: AccountFormState, text: String): AccountFormState = state.copy(draft = state.draft.copy(branch = text))

    fun picture(state: AccountFormState, emoji: String): AccountFormState = state.copy(draft = state.draft.copy(picture = emoji))

    /** کادر «نام» حلقهٔ خطا دارد (`_as && !(x.name || "").trim()`). */
    fun nameInvalid(state: AccountFormState): Boolean = state.submitted && state.draft.name.orEmpty().trim().isEmpty()

    /** دکمهٔ بانک حلقهٔ خطا دارد. */
    fun bankInvalid(state: AccountFormState): Boolean = state.submitted && state.draft.bankName.isNullOrEmpty()

    /** کادر شماره حساب حلقهٔ خطا دارد. */
    fun accountNumberInvalid(state: AccountFormState): Boolean = state.submitted && digits(state.draft.accountNumber).isEmpty()

    /**
     * «ذخیره» (`ce`): وضعیت تازهٔ فرم (`submitted`، پیام خطا) و رکورد ذخیره‌شدنی یا null. رکورد: نام (بانک: `Jd`، وگرنه `trim`)،
     * `customTitle` فقط بانک، `description` بی فاصله یا بی‌کلید، شکلک (بانک 🏦، خالی 🏷️)، کلیدهای بانکی فقط در فرم بانک، مانده
     * بانک از کادر و بقیه همان قبلی.
     */
    fun submit(state: AccountFormState): Pair<AccountFormState, AccountRecord?> {
        val d = state.draft
        var next = state.copy(submitted = true, error = null)
        var name = d.name.orEmpty().trim()
        if (state.bank) {
            if (d.bankName.isNullOrEmpty()) return next.copy(error = ERROR_BANK) to null
            if (digits(d.accountNumber).isEmpty()) return next.copy(error = ERROR_ACCOUNT_NUMBER) to null
            name = bankAccountName(d.bankName, d.accountNumber, state.customTitle, d.cardNumber)
        } else if (name.isEmpty()) {
            next = next.copy(error = ERROR_NAME)
            return next to null
        }
        val record = d.copy(
            name = name,
            customTitle = if (state.bank) state.customTitle.trim().ifEmpty { null } else null,
            description = d.description?.trim()?.ifEmpty { null },
            picture = if (state.bank) "🏦" else d.picture?.ifEmpty { null } ?: "🏷️",
            bankName = if (state.bank) d.bankName else null,
            branch = if (state.bank) d.branch?.trim() else null,
            accountNumber = if (state.bank) d.accountNumber?.trim() else null,
            cardNumber = if (state.bank) d.cardNumber?.trim() else null,
            sheba = if (state.bank) d.sheba?.trim() else null,
            initialBalance = if (state.bank) state.balanceText.takeIf { it.isNotEmpty() }?.toLongOrNull() else d.initialBalance,
        )
        return next to record
    }
}
