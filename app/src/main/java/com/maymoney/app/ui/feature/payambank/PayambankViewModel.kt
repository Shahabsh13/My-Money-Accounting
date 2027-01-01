package com.maymoney.app.ui.feature.payambank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.model.BankSmsPageSource
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.home.BankCatalog
import com.maymoney.app.domain.usecase.payambank.BankSmsIngestRules
import com.maymoney.app.domain.usecase.payambank.BankSmsPageRules
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import com.maymoney.app.domain.usecase.payambank.DeviceSmsUseCase
import com.maymoney.app.domain.usecase.payambank.EditBankSmsUseCase
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import com.maymoney.app.domain.usecase.payambank.SmsAccountLearning
import com.maymoney.app.domain.usecase.payambank.SmsBankCatalog
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.domain.model.BankSmsPageView
import com.maymoney.app.domain.usecase.payambank.SmsBankLogos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * صفحهٔ «پیامبانک هوشمند» (۵l، `zq`). خواندن با [GetBankSmsPageUseCase] و نما با [BankSmsPageRules]؛ فاز C (C-4b): نوشتن‌ها با
 * [EditBankSmsUseCase] فقط در پایگاه پیش‌نمایش Native (null ⇒ صفحه مثل ۵l فقط‌خواندنی می‌ماند و دکمه‌ها کاری نمی‌کنند).
 * گام ۷ (۲۰۲۶-۱۲-۳۰): «دریافت از گوشی» با [deviceSms] (صندوق پیامک گوشی، پنجرهٔ مجوز، اعلان پیامک تازه) و باز کردن فرم سند از
 * اعلان پیامک ([openFromNotification]). فیلتر، جست‌وجو، متن زبانهٔ تحلیل و فرم الگو فقط در حافظه‌اند.
 * [today] امروز تهران (`yyyy/MM/dd`).
 *
 * **B86 (فقط Native):** WebView شناسهٔ پیامک «ثبت تراکنش» (`ee(Le)` = `B`) را فقط پس از ثبت موفق پاک می‌کند؛ اگر کاربر فرم را
 * بی‌ثبت ببندد، `B` می‌ماند و نخستین سند تازهٔ بعدی (حتی از خانه) همان پیامک را «ثبت شده» می‌کند. Native پیامک در انتظار را با
 * بسته شدن فرم ([formClosed]) همیشه فراموش می‌کند و فقط با ثبت موفق همان فرم علامت می‌زند.
 */
class PayambankViewModel(
    private val getBankSmsPage: GetBankSmsPageUseCase,
    private val storedValues: StoredValueRepository,
    private val editBankSms: EditBankSmsUseCase? = null,
    private val logos: BankLogoRepository? = null,
    private val today: () -> String,
    /** گام ۷: «پیامک گوشی»؛ null ⇒ «دریافت از گوشی» کاری نمی‌کند (آزمون‌های قدیمی). */
    private val deviceSms: DeviceSmsUseCase? = null,
    /**
     * B177/B178 (دریافت پیامک با برنامهٔ بسته، رفتار تازه): فرم پیش‌پر اعلان پیامک (حساب به خاطر سپرده، تاریخ/ساعت و شرح) و به خاطر
     * سپردن حساب پس از ثبت؛ null ⇒ همان فرم گام ۷ (آزمون‌های قدیمی).
     */
    private val capture: com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase? = null,
    /** N29: مانده‌ها (شناسهٔ حساب ⇒ مانده) برای ماندهٔ کوچک برگهٔ «کدوم حساب؟»؛ null ⇒ بی مانده. */
    private val balances: (suspend () -> Map<String, Long>)? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(PayambankUiState())
    val state: StateFlow<PayambankUiState> = _state.asStateFlow()

    private var source: BankSmsPageSource? = null
    private var separator: String = "،"
    private var parsed: ParsedSms? = null
    private var parsedType: String? = null
    /** شناسهٔ نتیجهٔ تحلیل (`k.id`)؛ «افزودن» و «ثبت مستقیم» همان را به کار می‌برند. */
    private var parsedId: String = ""
    private var patterns: List<SmsPattern> = emptyList()
    private var submitted = false
    private val logoCache = mutableMapOf<String, ByteArray?>()

    /** N29: زمینهٔ برگهٔ «کدوم حساب؟» باز: پیامک، تطبیق مبهم و (برای فرم) سازندهٔ فرم و [onOpen]. */
    private class SheetContext(
        val record: BankSmsRecord,
        val match: SmsAccountMatch.Ambiguous,
        val build: ((BankSmsBankAccount) -> BankSmsRegistration.Open)?,
        val onOpen: ((BankSmsRegistration.Open) -> Unit)?,
    )

    private var sheet: SheetContext? = null

    /** پیامکی که فرم ثبت سند برای آن باز است (`B`): کلید و جایگاه. */
    private var pending: Pair<String, Int>? = null

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (باز شدن صفحه از «بیشتر»)؛ زبانه، فیلتر، جست‌وجو و فرم‌ها مثل WebView از نو شروع می‌شوند. */
    fun refresh() {
        parsed = null
        parsedType = null
        submitted = false
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val format = HomeSettings.numberFormat(storedValues)
            separator = when (format) {
                "slash" -> "/"
                "space" -> " "
                "standard" -> ","
                else -> "،"
            }
            source = withMatches(getBankSmsPage(today()))
            patterns = editBankSms?.patterns().orEmpty()
            render(
                PayambankUiState(
                    loaded = true, themeRaw = theme, currencyLabel = Numbers.CURRENCY_LABEL,
                    patterns = patternCards(), libraryNames = SmsBankCatalog.names.joinToString("، "),
                    bankSettings = bankSettings(),
                ),
            )
        }
    }

    /** دوباره خواندن پس از نوشتن؛ زبانه، فیلتر، جست‌وجو، تحلیل و فرم می‌مانند (مثل `x(R)` در React). */
    private suspend fun reload(toast: String?) {
        source = withMatches(getBankSmsPage(today()))
        patterns = editBankSms?.patterns().orEmpty()
        val base = _state.value.copy(patterns = patternCards(), bankSettings = bankSettings())
        render(if (toast != null) base.copy(toast = toastOf(toast)) else base)
    }

    private fun toastOf(text: String) = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text))

    private fun toast(text: String) = _state.update { it.copy(toast = toastOf(text)) }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    /** دکمه‌های فیلتر «همه / آماده ثبت / برداشت / واریز» (فقط نمایش). */
    fun selectFilter(filter: BankSmsFilter) = render(_state.value.copy(filter = filter))

    /** کادر «جستجو» (فقط نمایش). */
    fun setQuery(query: String) = render(_state.value.copy(query = query))

    /** زبانه‌ها (`c(...)`). */
    fun selectTab(tab: PayambankTab) = _state.update { it.copy(tab = tab) }

    private fun record(position: Int): BankSmsRecord? = source?.messages?.firstOrNull { it.position == position }

    private fun write(block: suspend EditBankSmsUseCase.() -> String?) {
        val edit = editBankSms ?: return
        viewModelScope.launch { reload(edit.block()) }
    }

    /** «واریز» / «پرداخت» کارت (`ne`). */
    fun setType(position: Int, type: String) = write { setType(position, type) }

    /** دکمهٔ وضعیت «در انتظار ثبت» / «ثبت شده ✓» (`F`). */
    fun toggleStatus(position: Int) {
        val registered = record(position)?.registered ?: return
        write { toggleStatus(position, registered) }
    }

    /** سطل زبالهٔ کارت (`le`). */
    fun delete(position: Int) = write { delete(position) }

    /** «خالی کردن صندوق» ⇒ پنجرهٔ `confirm` 004. */
    fun requestClear() {
        if (editBankSms == null) return
        _state.update { it.copy(clearConfirm = true) }
    }

    fun dismissClear() = _state.update { it.copy(clearConfirm = false) }

    /** «بله» پنجرهٔ تأیید (`Pe`). */
    fun confirmClear() {
        _state.update { it.copy(clearConfirm = false) }
        write { clear() }
    }

    /** «بارگذاری پیامک‌های تستی شتاب» (B87). */
    fun loadSamples() = write { loadSamples() }

    /**
     * «ثبت تراکنش» / «ثبت مجدد سند» (`xe`): حساب منطبق یکتا ⇒ [onOpen] فرم ثبت سند را با قالب باز می‌کند و پیامک در انتظار ثبت
     * می‌ماند؛ وگرنه فقط پیام.
     */
    fun register(position: Int, onOpen: (BankSmsRegistration.Open) -> Unit) {
        if (editBankSms == null) return
        val src = source ?: return
        val r = record(position) ?: return
        // N29: حساب آموخته/یکتا ⇒ همان؛ بانک چندحسابی بی آموخته ⇒ اول برگهٔ «کدوم حساب؟»، سپس فرم.
        when (val m = src.matches[r.key]) {
            is SmsAccountMatch.Resolved -> open(BankSmsWriteRules.register(r, src.accounts, chosen = m.account), onOpen)
            is SmsAccountMatch.Ambiguous -> showSheet(r, m, { a -> BankSmsWriteRules.register(r, src.accounts, chosen = a) as BankSmsRegistration.Open }, onOpen)
            else -> open(BankSmsWriteRules.register(r, src.accounts), onOpen)
        }
    }

    private fun open(result: BankSmsRegistration, onOpen: (BankSmsRegistration.Open) -> Unit) {
        when (result) {
            is BankSmsRegistration.NoAccount -> toast(result.toast)
            is BankSmsRegistration.Open -> {
                pending = result.key to result.position
                onOpen(result)
                toast(result.toast)
            }
        }
    }

    /** بسته شدن فرم ثبت سند باز شده از پیامک: با [saved] پیامک «ثبت شده» می‌شود (`Fe`)؛ در هر حال فراموش می‌شود (B86). */
    fun formClosed(saved: Boolean, wallet: com.maymoney.app.domain.model.Account? = null) {
        val p = pending ?: return
        pending = null
        val edit = editBankSms ?: return
        viewModelScope.launch {
            if (saved) edit.markRegistered(p.second, p.first)
            // B177: حساب بانکی انتخاب‌شده برای بانک این پیامک (و چهار رقم آخرش) به خاطر سپرده می‌شود.
            if (saved && wallet != null) runCatching { capture?.remember(p.first, wallet) }
            reload(null)
        }
    }

    // ── گام ۷: پیامک گوشی ─────────────────────────────────────────────────────────────────────────────────────────────────

    private var permissionSeq = 0

    private suspend fun applyFetch(r: SmsFetch) {
        if (r.added > 0 && _state.value.loaded) reload(null)
        _state.update { s ->
            s.copy(
                toast = r.toast?.let(::toastOf) ?: s.toast,
                smsPermissionRequest = if (r.requestPermission) ++permissionSeq else s.smsPermissionRequest,
                smsNotices = s.smsNotices + r.notices,
            )
        }
    }

    /** «دریافت از گوشی» (`__hesabnoSyncDeviceBankSms`). */
    fun fetchFromPhone() {
        val use = deviceSms ?: return
        viewModelScope.launch { applyFetch(use.fetchFromPhone()) }
    }

    /** پنجرهٔ مجوز «دریافت از گوشی» پاسخ داد (کد ۱۰۰۳). */
    fun smsPermissionResult() {
        _state.update { it.copy(smsPermissionRequest = null) }
        val use = deviceSms ?: return
        viewModelScope.launch { applyFetch(use.permissionResult()) }
    }

    /** نتیجهٔ کار پیامک گوشی بیرون از صفحه (پیامک رسیدهٔ زنده یا پس از دادن مجوز در «مدیریت دسترسی‌ها»). */
    fun deviceResult(r: SmsFetch) {
        viewModelScope.launch { applyFetch(r) }
    }

    /** میزبان اعلان‌ها را فرستاد. */
    fun consumeSmsNotices() = _state.update { it.copy(smsNotices = emptyList()) }

    /**
     * لمس اعلان پیامک (`sms:<id>`، `__hesabnoOpenSmsFromNotification` ⇒ `__hesabnoOpenAddFromSms`): فرم سند تازهٔ آن پیامک بی پیام
     * کوتاه ([BankSmsIngestRules.notificationForm]، B174) و پیامک در انتظار ثبت تا ثبت موفق (B86)؛ پیامک نبود ⇒ هیچ.
     */
    fun openFromNotification(target: String, onOpen: (BankSmsRegistration.Open) -> Unit) {
        if (editBankSms == null) return
        viewModelScope.launch {
            val src = withMatches(getBankSmsPage(today()))
            source = src
            val record = BankSmsIngestRules.findForNotification(src.messages, target) ?: return@launch
            // B215: بانک چندحسابی بی آموخته ⇒ اول برگهٔ «کدوم حساب؟» و سپس فرم با همان حساب در «به حساب/از حساب».
            val c = capture
            val m = src.matches[record.key]
            if (c != null && m is SmsAccountMatch.Ambiguous) {
                showSheet(record, m, { a -> c.prefill(record, a) }, onOpen)
                return@launch
            }
            // B178: با [capture] فرم پیش‌پر کامل (حساب آموخته/یکتا، تاریخ و ساعت، شرح)؛ وگرنه فرم گام ۷.
            val open = c?.let { runCatching { it.form(target) }.getOrNull() } ?: BankSmsIngestRules.notificationForm(record, src.accounts)
            pending = open.key to open.position
            onOpen(open)
        }
    }

    // ── N29: «کدوم حساب؟» و بانک‌های شناخته‌شده ───────────────────────────────────────────────────────────────────────────

    private suspend fun withMatches(src: BankSmsPageSource): BankSmsPageSource {
        val c = capture ?: return src
        val m = runCatching { c.matches(src.messages, src.accounts) }.getOrNull() ?: return src
        return src.copy(matches = m)
    }

    /** لمس تراشهٔ «کدوم حساب؟» کارت: فقط آموختن (بی فرم). */
    fun pickAccount(position: Int) {
        val src = source ?: return
        val r = record(position) ?: return
        val m = src.matches[r.key] as? SmsAccountMatch.Ambiguous ?: return
        showSheet(r, m, null, null)
    }

    private fun showSheet(
        record: BankSmsRecord,
        match: SmsAccountMatch.Ambiguous,
        build: ((BankSmsBankAccount) -> BankSmsRegistration.Open)?,
        onOpen: ((BankSmsRegistration.Open) -> Unit)?,
    ) {
        sheet = SheetContext(record, match, build, onOpen)
        viewModelScope.launch {
            val bal = balances?.let { b -> runCatching { b() }.getOrNull() }.orEmpty()
            val bank = SmsCaptureRules.displayBank(record.bankName)
            val options = match.candidates.mapIndexed { i, a ->
                val digits = Numbers.normalizeDigits(a.cardNumber?.takeIf { it.isNotBlank() } ?: a.accountNumber).filter { it in '0'..'9' }
                SmsAccountOptionUi(
                    index = i,
                    name = a.name.orEmpty(),
                    balanceText = a.id?.let { bal[it] }?.let { Numbers.formatMoney(it.toDouble(), "standard") },
                    numberText = digits.takeIf { it.length >= 4 }?.let { Numbers.toPersianDigits("…" + it.takeLast(4)) },
                )
            }
            val suffix = match.suffix
            _state.update {
                it.copy(
                    accountSheet = SmsAccountSheetUi(
                        title = SmsAccountLearning.chipLabel(suffix),
                        subtitle = "پیامک $bank با ${Numbers.toPersianDigits(options.size.toString())} حساب شما می‌خورد؛ کدام است؟",
                        options = options,
                        suffixLabel = suffix?.let(SmsAccountLearning::suffixLabel),
                        forForm = build != null,
                        bankName = bank,
                    ),
                )
            }
        }
    }

    fun setSheetLearn(on: Boolean) = _state.update { s -> s.copy(accountSheet = s.accountSheet?.copy(learn = on)) }

    fun dismissSheet() {
        sheet = null
        _state.update { it.copy(accountSheet = null) }
    }

    /** انتخاب حساب [index] برگه: با کلید روشن پسوند آموخته می‌شود؛ برای فرم، فرم با همان حساب باز می‌شود. */
    fun chooseSheetAccount(index: Int) {
        val ctx = sheet ?: return
        val account = ctx.match.candidates.getOrNull(index) ?: return
        val learn = _state.value.accountSheet?.learn != false
        dismissSheet()
        viewModelScope.launch {
            val suffix = ctx.match.suffix
            if (learn && suffix != null) runCatching { capture?.learn(ctx.match.bankKey, suffix, account) }
            val toastText = if (learn && suffix != null) SmsAccountLearning.TOAST_LEARNED.format(SmsAccountLearning.suffixLabel(suffix).removePrefix("…")) else null
            if (ctx.build != null && ctx.onOpen != null) {
                val open = ctx.build.invoke(account)
                pending = open.key to open.position
                ctx.onOpen.invoke(open)
            }
            reload(if (ctx.build == null) toastText else null)
        }
    }

    /** «نادیده گرفتن پیامک‌های …پسوند». */
    fun ignoreSheetSuffix() {
        val ctx = sheet ?: return
        val suffix = ctx.match.suffix ?: return
        dismissSheet()
        viewModelScope.launch {
            runCatching { capture?.setSuffixIgnored(ctx.match.bankKey, suffix, true) }
            reload(SmsAccountLearning.TOAST_IGNORED_SUFFIX.format(SmsAccountLearning.suffixLabel(suffix).removePrefix("…")))
        }
    }

    /** «نادیده گرفتن همه پیامک‌های این بانک». */
    fun ignoreSheetBank() {
        val ctx = sheet ?: return
        dismissSheet()
        viewModelScope.launch {
            runCatching { capture?.setBankIgnored(ctx.match.bankKey, true) }
            reload(SmsAccountLearning.TOAST_IGNORED_BANK.format(SmsCaptureRules.displayBank(ctx.record.bankName)))
        }
    }

    /** زبانهٔ الگوها: حذف پسوند آموخته‌شده. */
    fun forgetLearned(bankKey: String, suffix: String) {
        val c = capture ?: return
        viewModelScope.launch {
            c.forget(bankKey, suffix)
            reload(SmsAccountLearning.TOAST_FORGOT.format(SmsAccountLearning.suffixLabel(suffix).removePrefix("…")))
        }
    }

    /** زبانهٔ الگوها: برگرداندن پسوند نادیده. */
    fun unignoreSuffix(bankKey: String, suffix: String) {
        val c = capture ?: return
        viewModelScope.launch { c.setSuffixIgnored(bankKey, suffix, false); reload(null) }
    }

    /** زبانهٔ الگوها: کلید «نادیده گرفتن همه پیامک‌های این بانک». */
    fun setBankIgnored(bankKey: String, ignored: Boolean) {
        val c = capture ?: return
        viewModelScope.launch { c.setBankIgnored(bankKey, ignored); reload(null) }
    }

    /** N31: آخرین پیامک هر بانک (کلید ⇒ فرستنده، متن) برای «ساخت الگو از این نمونه». */
    private var latestSamples: Map<String, Pair<String?, String>> = emptyMap()

    private suspend fun bankSettings(): List<SmsBankSettingsUi> {
        val c = capture ?: return emptyList()
        val list = runCatching { c.bankSettings() }.getOrNull().orEmpty()
        latestSamples = list.mapNotNull { b -> b.latest?.let { b.bankKey to (it.sender to it.body) } }.toMap()
        return list.map { b ->
            SmsBankSettingsUi(
                bankKey = b.bankKey,
                name = b.name,
                logo = logo(b.logoKey),
                senders = b.senders.joinToString("، "),
                learned = b.learned.map { (suffix, name) -> SmsLearnedRowUi(suffix, SmsAccountLearning.suffixLabel(suffix), name) },
                ignoredSuffixes = b.ignoredSuffixes.map { SmsLearnedRowUi(it, SmsAccountLearning.suffixLabel(it), null) },
                ignored = b.ignored,
                accountsText = Numbers.toPersianDigits(b.accountCount.toString()) + " حساب",
                canAddSender = b.catalogId != null,
                latestSender = b.latest?.sender,
                latestLabel = b.latest?.let { SmsCaptureRules.latestLabel(it.timestamp, it.receivedAt, java.time.ZoneId.systemDefault()) }.orEmpty(),
                latestBody = b.latest?.body,
                latestRecognized = b.latest?.recognized == true,
            )
        }
    }

    // ── زبانهٔ «پردازش و تست پیامک» ─────────────────────────────────────────────────────────────────────────────────────

    /** تایپ در کادر متن (`Ee`؛ N31: برگهٔ «افزودن پیامک دستی»). */
    fun setAnalyzerText(text: String) {
        val edit = editBankSms ?: run { _state.update { it.copy(analyzer = it.analyzer.copy(text = text, status = "")) }; return }
        _state.update { it.copy(analyzer = it.analyzer.copy(text = text)) }
        viewModelScope.launch {
            parsed = if (text.trim().isEmpty()) null else edit.analyze(text)
            parsedType = parsed?.type
            parsedId = edit.newId()
            parsed?.bankName?.let { b -> SmsBankLogos.keyFor(b)?.let { k -> logo(k) } }
            _state.update { it.copy(analyzer = analyzerUi(text, "")) }
        }
    }

    /** «چسباندن از حافظه» (`ke`): [clip] متن کلیپ‌بورد اندروید یا null وقتی در دسترس نیست. */
    fun paste(clip: String?) {
        val edit = editBankSms ?: return
        when {
            clip == null -> _state.update { it.copy(analyzer = it.analyzer.copy(status = PASTE_UNAVAILABLE)) }
            clip.trim().isEmpty() -> _state.update { it.copy(analyzer = it.analyzer.copy(status = PASTE_EMPTY)) }
            else -> viewModelScope.launch {
                parsed = edit.analyze(clip)
                parsedType = parsed?.type
                parsedId = edit.newId()
                parsed?.bankName?.let { b -> SmsBankLogos.keyFor(b)?.let { k -> logo(k) } }
                _state.update { it.copy(analyzer = analyzerUi(clip, PASTE_DONE)) }
            }
        }
    }

    /** «پاک کردن متن و نتیجه». */
    fun clearAnalyzer() {
        parsed = null
        parsedType = null
        _state.update { it.copy(analyzer = SmsAnalyzerUi()) }
    }

    /** «واریز» / «پرداخت» کارت نتیجه (`S({...k, type})`، فقط حافظه). */
    fun setAnalysisType(type: String) {
        if (parsed == null) return
        parsedType = type
        _state.update { it.copy(analyzer = analyzerUi(it.analyzer.text, it.analyzer.status)) }
    }

    private fun currentParsed(): ParsedSms? = parsed?.let { p -> parsedType?.let { t -> if (t == p.type) p else p.copy(type = t) } ?: p }

    /** «افزودن به صندوق پیامبانک» (`Ce`): پس از افزودن به زبانهٔ صندوق می‌رود. */
    fun addAnalysis() {
        val edit = editBankSms ?: return
        val p = currentParsed() ?: return
        viewModelScope.launch {
            val text = edit.add(p, parsedId)
            reload(text)
            // N31: «افزودن به صندوق» برگهٔ «افزودن پیامک دستی» را می‌بندد.
            if (text == BankSmsWriteRules.TOAST_ADDED) _state.update { it.copy(tab = PayambankTab.INBOX, manualOpen = false, analyzer = SmsAnalyzerUi()) }
        }
    }

    /** «ثبت مستقیم تراکنش» (`xe(k)`). */
    fun registerAnalysis(onOpen: (BankSmsRegistration.Open) -> Unit) {
        if (editBankSms == null) return
        val src = source ?: return
        val p = currentParsed() ?: return
        val r = BankSmsRecord(
            position = -1, key = parsedId, bankName = p.bankName, rawText = p.rawText, type = p.type, amountText = p.amount.toString(),
            hasBalance = p.balance != null, balanceText = p.balance?.toString(), description = p.description, receivedAt = "امروز",
            registered = false,
        )
        open(BankSmsWriteRules.register(r, src.accounts, position = -1), onOpen)
    }

    /**
     * «ساخت الگو از این پیامک» (`A`؛ N31: از برگهٔ «افزودن پیامک دستی»): برگه بسته، زبانهٔ الگوها و فرم تازه با همان متن و «تشخیص خودکار».
     */
    fun patternFromAnalyzer() {
        if (editBankSms == null) return
        val text = _state.value.analyzer.text
        _state.update {
            it.copy(
                tab = PayambankTab.PATTERNS,
                manualOpen = false,
                patternForm = it.patternForm.copy(open = true, draft = it.patternForm.draft.copy(sampleSms = text)),
                toast = toastOf(BankSmsWriteRules.TOAST_PATTERN_FROM_SMS),
            )
        }
        detectPattern(text, null)
    }

    /** N31: برگهٔ «افزودن پیامک دستی» زبانهٔ صندوق (بستن ⇒ متن و نتیجه پاک). */
    fun setManualOpen(open: Boolean) {
        if (editBankSms == null) return
        parsed = null
        parsedType = null
        _state.update { it.copy(manualOpen = open, analyzer = SmsAnalyzerUi()) }
    }

    private fun analyzerUi(text: String, status: String): SmsAnalyzerUi {
        val p = currentParsed()
        val accounts = source?.accounts.orEmpty()
        val result = p?.let {
            SmsAnalysisUi(
                bankName = it.bankName,
                incomeSelected = it.type == "income",
                expenseSelected = it.type == "expense",
                amountText = BankSmsPageRules.amountDigits(it.amount.toString(), separator),
                description = it.description,
                balanceText = it.balance?.let { b -> BankSmsPageRules.amountDigits(b.toString(), separator, signed = true) },
                accountName = BankSmsPageRules.matchAccount(it.bankName, accounts)?.name,
                descriptionFound = it.description != it.bankName + " - " + (if (it.type == "income") "واریز" else "برداشت"),
                accountSuffix = Numbers.normalizeDigits(it.cardNumber ?: it.accountNumber).filter { c -> c in '0'..'9' }
                    .takeIf { d -> d.length >= 4 }?.let { d -> Numbers.toPersianDigits("…" + d.takeLast(4)) },
                logo = SmsBankLogos.keyFor(it.bankName)?.let { k -> logoCache[k] },
            )
        }
        return SmsAnalyzerUi(text = text, status = status, result = result, unknown = result == null && text.trim().length > 5)
    }

    // ── زبانهٔ «الگوهای پیامک» ─────────────────────────────────────────────────────────────────────────────────────────

    /** «ارسال الگوی جدید» / «انصراف» (`he`). */
    fun setPatternFormOpen(open: Boolean) {
        if (editBankSms == null) return
        // `he(!1)` مثل WebView `_ps` را پاک نمی‌کند (حلقهٔ قرمز با باز کردن دوباره می‌ماند).
        _state.update { it.copy(patternForm = it.patternForm.copy(open = open)) }
    }

    // ── N31: فرم تازهٔ «ارسال الگوی جدید» ────────────────────────────────────────────────────────────────────────────────

    private var detectSeq = 0

    /** متن پیامک فرم (چسبانده یا تایپ‌شده) ⇒ «تشخیص خودکار» بخش‌ها؛ [sender] فرستندهٔ شناخته‌شده (آخرین پیامک بانک) یا null. */
    private fun detectPattern(text: String, sender: String?) {
        val seq = ++detectSeq
        if (text.isBlank()) {
            _state.update { it.copy(patternForm = it.patternForm.copy(fields = null, draft = it.patternForm.draft.copy(sampleSms = text))) }
            return
        }
        viewModelScope.launch {
            val c = capture
            val banks = c?.bankProfiles() ?: SmsBankCatalog.banks
            val inbox = if (sender.isNullOrBlank()) c?.let { runCatching { it.senderOf(text) }.getOrNull() } else null
            val found = com.maymoney.app.domain.usecase.payambank.SmsPatternLayout.detect(text, sender, banks) { inbox }
            // مقدارها با رقم فارسی نشان داده می‌شوند (جایشان در متن با نرمال‌سازی هم‌طول پیدا می‌شود).
            val fields = found.copy(
                amount = Numbers.toPersianDigits(found.amount), balance = Numbers.toPersianDigits(found.balance),
                account = Numbers.toPersianDigits(found.account), date = Numbers.toPersianDigits(found.date),
            )
            if (seq != detectSeq) return@launch
            _state.update { s ->
                val form = s.patternForm
                val bank = fields.bankName.ifEmpty { form.draft.bankName }
                s.copy(
                    patternForm = form.copy(
                        fields = fields.copy(bankName = bank),
                        draft = form.draft.copy(sampleSms = text, bankName = bank, bankKeyword = form.draft.bankKeyword.ifEmpty { if (bank.isEmpty()) "" else SmsCaptureRules.displayBank(bank) }),
                    ),
                )
            }
            val name = _state.value.patternForm.draft.bankName
            if (name.isNotEmpty()) {
                val logo = logo(ChequePageRules.bankLogoKey(name) ?: SmsCaptureRules.displayBank(name))
                _state.update { s -> if (s.patternForm.draft.bankName == name) s.copy(patternForm = s.patternForm.copy(bankLogo = logo)) else s }
            }
        }
    }

    /** N31: کادر متن پیامک فرم الگو. */
    fun setPatternText(text: String) {
        if (editBankSms == null) return
        _state.update { it.copy(patternForm = it.patternForm.copy(draft = it.patternForm.draft.copy(sampleSms = text))) }
        detectPattern(text, null)
    }

    /** N31: «چسباندن از حافظه» فرم الگو ([clip] null ⇒ در دسترس نیست). */
    fun pastePattern(clip: String?) {
        when {
            clip == null -> toast(PASTE_UNAVAILABLE)
            clip.trim().isEmpty() -> toast(PASTE_EMPTY)
            else -> setPatternText(clip)
        }
    }

    /** N31: اصلاح یک بخش (مقدار تازه؛ جایش هنگام ذخیره در متن پیدا می‌شود). */
    fun setPatternField(field: com.maymoney.app.domain.model.SmsField, value: String) = _state.update { s ->
        val f = s.patternForm.fields ?: return@update s
        val next = when (field) {
            com.maymoney.app.domain.model.SmsField.SENDER -> f.copy(sender = value)
            com.maymoney.app.domain.model.SmsField.AMOUNT -> f.copy(amount = value)
            com.maymoney.app.domain.model.SmsField.BALANCE -> f.copy(balance = value)
            com.maymoney.app.domain.model.SmsField.ACCOUNT -> f.copy(account = value)
            com.maymoney.app.domain.model.SmsField.DATE -> f.copy(date = value)
            com.maymoney.app.domain.model.SmsField.TYPE -> f.copy(type = value)
        }
        s.copy(patternForm = s.patternForm.copy(fields = next))
    }

    fun setPatternType(type: String) = setPatternField(com.maymoney.app.domain.model.SmsField.TYPE, type)

    fun setPatternDescription(text: String) = _state.update { s ->
        val f = s.patternForm.fields ?: return@update s
        s.copy(patternForm = s.patternForm.copy(fields = f.copy(description = text)))
    }

    /** N31: «ساخت الگو از این نمونه» کارت بانک: فرم تازه با آخرین پیامک پیدا‌شده و فرستنده‌اش. */
    fun patternFromLatest(bankKey: String) {
        if (editBankSms == null) return
        val (sender, body) = latestSamples[bankKey] ?: return
        _state.update { it.copy(tab = PayambankTab.PATTERNS, patternForm = it.patternForm.copy(open = true, draft = it.patternForm.draft.copy(sampleSms = body))) }
        detectPattern(body, sender)
    }

    /** N31: «افزودن شماره» کارت بانک. */
    fun addSender(bankKey: String, sender: String) {
        val c = capture ?: return
        viewModelScope.launch {
            val ok = runCatching { c.addSender(bankKey, sender) }.getOrDefault(false)
            reload(if (ok) SmsCaptureRules.SENDER_SAVED else SmsCaptureRules.SENDER_PICK)
        }
    }

    /** ویرایش فیلدهای فرم الگو. */
    fun updateDraft(change: (SmsPatternDraft) -> SmsPatternDraft) = _state.update { s ->
        val draft = change(s.patternForm.draft)
        s.copy(patternForm = s.patternForm.copy(draft = draft, keywordError = submitted && BankSmsWriteRules.keywordInvalid(draft)))
    }

    /** دکمهٔ «برای انتخاب بانک اینجا کلیک کنید...» / «بازگشت — انتخاب بانک». */
    fun setBankPicker(open: Boolean) {
        _state.update { it.copy(patternForm = it.patternForm.copy(pickerOpen = open, pickerSearch = "", banks = if (open) bankOptions("", it.patternForm.draft.bankName) else emptyList())) }
        if (open) loadPickerLogos()
    }

    fun setBankSearch(text: String) = _state.update {
        it.copy(patternForm = it.patternForm.copy(pickerSearch = text, banks = bankOptions(text, it.patternForm.draft.bankName)))
    }

    /** ردیف بانک: `P(bank.name)`، `U(bank.shortName)`. */
    fun chooseBank(name: String, shortName: String) {
        _state.update { s ->
            val draft = s.patternForm.draft.copy(bankName = name, bankKeyword = shortName)
            s.copy(patternForm = s.patternForm.copy(draft = draft, fields = s.patternForm.fields?.copy(bankName = name, bankFromSender = false), pickerOpen = false, pickerSearch = "", banks = emptyList(), keywordError = submitted && BankSmsWriteRules.keywordInvalid(draft)))
        }
        viewModelScope.launch {
            val logo = logo(ChequePageRules.bankLogoKey(name) ?: shortName)
            _state.update { s -> if (s.patternForm.draft.bankName == name) s.copy(patternForm = s.patternForm.copy(bankLogo = logo)) else s }
        }
    }

    /**
     * «ثبت و فعال‌سازی الگو» (`ge`). N31: با متن چسبانده و بخش‌های تشخیص‌داده‌شده ⇒ الگو از جای همان بخش‌ها (`saveLayoutPattern`) و شمارهٔ
     * فرستنده برای همان بانک؛ بی متن ⇒ همان قاعدهٔ پیشین (نام بانک/کلمهٔ کلیدی لازم).
     */
    fun submitPattern() {
        val edit = editBankSms ?: return
        submitted = true
        val draft = _state.value.patternForm.draft
        val fields = _state.value.patternForm.fields?.takeIf { it.text.isNotBlank() }
        viewModelScope.launch {
            val r = if (fields != null) {
                val f = fields.copy(bankName = draft.bankName.ifEmpty { fields.bankName })
                val c = capture
                val saved = edit.saveLayoutPattern(f, c?.bankProfiles() ?: SmsBankCatalog.banks)
                if (saved.patterns != null && f.sender.isNotBlank() && c != null) {
                    SmsCaptureRules.bankKey(f.bankName)?.let { key -> runCatching { c.addSender(key, f.sender) } }
                }
                saved
            } else {
                edit.savePattern(draft)
            }
            if (r.patterns == null) {
                _state.update { it.copy(patternForm = it.patternForm.copy(keywordError = BankSmsWriteRules.keywordInvalid(draft)), toast = toastOf(r.toast)) }
                return@launch
            }
            submitted = false
            // `P("")`، `U("")`، `K("")`، `_sps(!1)`، `he(!1)`؛ نوع، کلمات کلیدی و پیشوند می‌مانند.
            _state.update { s ->
                val d = s.patternForm.draft.copy(bankName = "", bankKeyword = "", sampleSms = "")
                s.copy(patternForm = SmsPatternFormUi(draft = d))
            }
            reload(r.toast)
        }
    }

    /** سطل زبالهٔ کارت الگو (`Ae`). */
    fun deletePattern(index: Int) = write { deletePattern(index) }

    private fun bankOptions(query: String, selected: String): List<SmsBankOptionUi> {
        fun norm(v: String) = v.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9').replace(Regex("[\\s\u200C]+"), "").lowercase(Locale.ROOT)
        val term = norm(query)
        return BankCatalog.banks.filter { norm(it.name).contains(term) || norm(it.shortName).contains(term) }
            .map { SmsBankOptionUi(it.name, it.shortName, it.background, logoCache[it.shortName], it.name == selected) }
    }

    private fun loadPickerLogos() {
        val repo = logos ?: return
        viewModelScope.launch {
            BankCatalog.banks.forEach { b -> if (!logoCache.containsKey(b.shortName)) logoCache[b.shortName] = runCatching { repo.logo(b.shortName) }.getOrNull() }
            _state.update { s -> if (s.patternForm.pickerOpen) s.copy(patternForm = s.patternForm.copy(banks = bankOptions(s.patternForm.pickerSearch, s.patternForm.draft.bankName))) else s }
        }
    }

    private suspend fun logo(key: String?): ByteArray? {
        if (key == null) return null
        val repo = logos ?: return null
        return logoCache.getOrPut(key) { runCatching { repo.logo(key) }.getOrNull() }
    }

    private suspend fun patternCards(): List<SmsPatternCardUi> = patterns.map { p ->
        SmsPatternCardUi(
            bankName = p.bankName.orEmpty(),
            keyword = p.bankKeyword.orEmpty(),
            income = p.incomeKeywords?.takeIf { it.isNotEmpty() } ?: DEFAULT_WORDS,
            expense = p.expenseKeywords?.takeIf { it.isNotEmpty() } ?: DEFAULT_WORDS,
            sample = p.sampleSms?.takeIf { it.isNotEmpty() },
            logo = logo(ChequePageRules.bankLogoKey(p.bankName.orEmpty())),
        )
    }

    private fun render(base: PayambankUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = BankSmsPageRules.view(src, base.filter, base.query, separator)
        _state.value = base.copy(
            view = view,
            pendingText = if (view.pendingCount > 0) ReportCalendar.fa(view.pendingCount) else "",
            cardLogos = cardLogos(view),
        )
        loadCardLogos(view)
    }

    /** N27: لوگوهای در کش برای کارت‌های [view] (کلید = نام بانک کارت). */
    private fun cardLogos(view: BankSmsPageView): Map<String, ByteArray> =
        view.cards.mapNotNull { c -> SmsBankLogos.keyFor(c.bankName)?.let { k -> logoCache[k]?.let { c.bankName to it } } }.toMap()

    /** N27: لوگوهای تازهٔ کارت‌ها یک بار از `assets/native/bank-logos.json` (همان کش انتخابگر بانک) و انتشار دوباره. */
    private fun loadCardLogos(view: BankSmsPageView) {
        val repo = logos ?: return
        val keys = view.cards.mapNotNull { SmsBankLogos.keyFor(it.bankName) }.distinct().filter { !logoCache.containsKey(it) }
        if (keys.isEmpty()) return
        viewModelScope.launch {
            keys.forEach { k -> if (!logoCache.containsKey(k)) logoCache[k] = runCatching { repo.logo(k) }.getOrNull() }
            _state.update { s -> s.view?.let { v -> s.copy(cardLogos = cardLogos(v)) } ?: s }
        }
    }

    companion object {
        const val PASTE_UNAVAILABLE = "دسترسی خودکار به حافظه ممکن نیست؛ داخل کادر نگه دارید و «جای‌گذاری» را بزنید."
        const val PASTE_EMPTY = "حافظهٔ کپی خالی است؛ ابتدا متن پیامک را کپی کنید."
        const val PASTE_DONE = "متن پیامک از حافظه چسبانده و تحلیل شد."
        private const val DEFAULT_WORDS = "پیش‌فرض"
    }
}
