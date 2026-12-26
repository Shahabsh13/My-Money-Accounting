package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.HomeWidgetDraft
import com.maymoney.app.domain.model.HomeWidgetLabel
import com.maymoney.app.domain.model.HomeWidgetRow
import com.maymoney.app.domain.model.HomeWidgetsText
import com.maymoney.app.domain.model.HomeWidgetsView

/**
 * قواعد خالص «تنظیمات صفحه اول» و منوی «…» ویجت‌های خانه (فاز C، برش C-8b؛ `cl`/`dl`/`iN`/`jk`/`fc` و `ce` خانه در 067، اسکریپت
 * 095). مرجع تفاضلی: `home/js-home-widgets-fixtures.json` (کد واقعی 067 با رندرکنندهٔ کوچک).
 *
 * - باز شدن: `{...dl, ...ذخیره}` (ذخیرهٔ نامعتبر/غیرشیء ⇒ `dl`)، مثل `ke` صفحهٔ تنظیمات `chartTrend` حذف و از `order` بیرون می‌رود.
 * - `g` = `order` (اگر آرایهٔ ناتهی) وگرنه `cl`، سپس کلیدهای جاافتادهٔ `cl`؛ `N` ردیف‌های فعال و `y` بقیه.
 * - جابه‌جایی (`j`، دکمه‌ها یا کشیدن)، افزودن (`k`) و حذف (`S`) دقیقاً مثل WebView `order = [...N, ...y]` را بازمی‌سازند؛
 *   `todayExpenses` همیشه `todayIncomes` را هم‌راه خود روشن/خاموش می‌کند.
 * - «حذف» منوی «…» خانه (`ce`): فقط همان کلید false (`order` دست نمی‌خورد؛ «درآمدهای امروز» کلید `todayIncomes` را جدا خاموش می‌کند).
 *
 * اصلاح‌های فقط Native: **B120** سه ویجت ثابت (`payamBank`، `checksCard`، `quickAccess`، جایشان کارت‌های ثابت 090) همیشه false‌اند،
 * هرگز فهرست یا شمرده نمی‌شوند و «پیش‌فرض» روشنشان نمی‌کند (WebView آن‌ها را فقط با برچسب پنهان می‌کند، در شمار «سایر ویجت‌ها» هستند،
 * «پیش‌فرض» آن‌ها را فعال و نامرئی می‌کند و شماره‌ها می‌پرند)؛ **B121** کلیدی که برچسب ندارد (`chartTrend` حذف‌شده، `todayIncomes`،
 * کلید ناشناخته یا تکراری در `order`) فهرست نمی‌شود و `chartTrend` از هر دو ورودی کنار گذاشته می‌شود (WebView از منوی خانه با نام خام
 * و «ویجت داشبورد» نشانشان می‌دهد).
 */
object HomeWidgetSettingsRules {
    // متن‌ها: [HomeWidgetsText] (مدل دامنه، تا ui بی use case بخواندشان).
    const val TITLE = HomeWidgetsText.TITLE
    const val SUBTITLE = HomeWidgetsText.SUBTITLE
    const val HINT = HomeWidgetsText.HINT
    const val RESET = HomeWidgetsText.RESET
    const val RESET_TITLE = HomeWidgetsText.RESET_TITLE
    const val ACTIVE_TITLE = HomeWidgetsText.ACTIVE_TITLE
    const val ACTIVE_HINT = HomeWidgetsText.ACTIVE_HINT
    const val ACTIVE_EMPTY = HomeWidgetsText.ACTIVE_EMPTY
    const val DIVIDER = HomeWidgetsText.DIVIDER
    const val INACTIVE_TITLE = HomeWidgetsText.INACTIVE_TITLE
    const val INACTIVE_HINT = HomeWidgetsText.INACTIVE_HINT
    const val INACTIVE_EMPTY = HomeWidgetsText.INACTIVE_EMPTY
    const val ADD = HomeWidgetsText.ADD
    const val SAVE = HomeWidgetsText.SAVE
    const val DRAG_TITLE = HomeWidgetsText.DRAG_TITLE
    const val UP_TITLE = HomeWidgetsText.UP_TITLE
    const val DOWN_TITLE = HomeWidgetsText.DOWN_TITLE
    const val REMOVE_TITLE = HomeWidgetsText.REMOVE_TITLE
    const val ADD_TITLE = HomeWidgetsText.ADD_TITLE
    const val TOAST_RESET = HomeWidgetsText.TOAST_RESET
    const val TOAST_SAVED = HomeWidgetsText.TOAST_SAVED
    const val WEBVIEW_TOAST_SETTINGS = HomeWidgetsText.WEBVIEW_TOAST_SETTINGS
    const val WEBVIEW_TOAST_HOME = HomeWidgetsText.WEBVIEW_TOAST_HOME
    const val MENU_TITLE = HomeWidgetsText.MENU_TITLE
    const val MENU_MANAGE = HomeWidgetsText.MENU_MANAGE
    const val MENU_REMOVE = HomeWidgetsText.MENU_REMOVE
    const val TOAST_REMOVED = HomeWidgetsText.TOAST_REMOVED
    const val TOAST_THEME_LIGHT = HomeWidgetsText.TOAST_THEME_LIGHT
    const val TOAST_THEME_DARK = HomeWidgetsText.TOAST_THEME_DARK

    /** `cl`. */
    val ORDER = listOf(
        "receivablesPayables", "payamBank", "quickAccess", "todayExpenses", "chartCategoryBars", "chartDonut",
        "shortcuts", "recurring", "checksCard", "loansCard", "banksCard", "recentTransactions",
    )

    /** کلیدهای `dl` به ترتیب شیء (همه true) و پس از آن‌ها `order`. */
    private val DEFAULT_KEYS = listOf(
        "chartCategoryBars", "chartDonut", "shortcuts", "quickAccess", "recurring", "todayTransactions", "todayExpenses",
        "todayIncomes", "receivablesPayables", "checksCard", "loansCard", "banksCard", "recentTransactions", "payamBank",
    )

    /** ویجت‌های ثابت (095): همیشه false (B120). */
    val FIXED = setOf("payamBank", "checksCard", "quickAccess")

    private const val REMOVED = "chartTrend"
    private const val TODAY = "todayExpenses"
    private const val TODAY_PAIR = "todayIncomes"

    /** `iN`. */
    val LABELS: Map<String, HomeWidgetLabel> = linkedMapOf(
        "receivablesPayables" to HomeWidgetLabel("نوار طلب از اشخاص و بدهی/اقساط", "خلاصه مبالغ طلبکاری و بدهکاری اشخاص و مانده کل اقساط"),
        "payamBank" to HomeWidgetLabel("ویجت پیامبانک و پیامک بانکی", "خواندن خودکار و استخراج سریع تراکنش از پیامک‌های بانک‌های عضو شتاب"),
        "quickAccess" to HomeWidgetLabel("ویجت دسترسی سریع", "دسترسی فوری با یک لمس به ثبت هزینه، درآمد، انتقال، چک، وام و حساب‌ها"),
        "todayExpenses" to HomeWidgetLabel("هزینه‌ها و درآمدهای امروز", "نمایش لیست و جمع هزینه‌ها و درآمدهای ثبت‌شده امروز همراه با دکمه ثبت فوری"),
        "chartCategoryBars" to HomeWidgetLabel("نمودار افقی سرفصل‌ها", "رتبه‌بندی دسته‌های پرخرج و پردرآمد با درصد سهم"),
        "chartDonut" to HomeWidgetLabel("نمودار دایره‌ای دسته‌ها (دونات)", "نمایش سهم درصدی دسته‌ها و توزیع مخارج در بازه‌ها"),
        "shortcuts" to HomeWidgetLabel("میانبرهای سریع ثبت تراکنش", "دکمه‌های الگوهای پرکاربرد مالی برای ثبت سریع با یک کلیک"),
        "recurring" to HomeWidgetLabel("تراکنش‌های دوره‌ای و سررسیدها", "کارت مستقل اقساط، حقوق، اجاره و سررسیدها با دکمه ثبت فوری"),
        "checksCard" to HomeWidgetLabel("کارت یادآوری چک‌های صیادی", "نمایش تعداد و نزدیک‌ترین سررسید چک‌های در جریان"),
        "loansCard" to HomeWidgetLabel("کارت اقساط و وام‌های بانکی", "نمایش اقساط پیش‌رو و مانده بدهی وام‌ها"),
        "banksCard" to HomeWidgetLabel("کارت حساب‌های بانکی و مانده", "فهرست بانک‌ها با مانده لحظه‌ای و باز شدن صورتحساب با لمس کارت"),
        "recentTransactions" to HomeWidgetLabel("فهرست آخرین تراکنش‌های ثبت‌شده", "نمایش ۵ سند اخیر ثبت‌شده همراه با وضعیت اصلاحی"),
    )

    /** `{...dl}` بی ذخیره، با سه ویجت ثابت false (B120) — همان «پیش‌فرض». */
    fun defaults(): HomeWidgetDraft = merge(null)

    /**
     * `{...dl, ...stored}`: کلیدهای `dl` به ترتیب خود، سپس کلیدهای تازهٔ ذخیره به ترتیب ذخیره؛ `chartTrend` حذف (B121) و سه ویجت
     * ثابت false (B120).
     */
    fun merge(stored: HomeWidgetDraft?): HomeWidgetDraft {
        val keys = ArrayList<String>(DEFAULT_KEYS + "order")
        val values = LinkedHashMap<String, String>()
        DEFAULT_KEYS.forEach { values[it] = "true" }
        var order: List<String>? = ORDER
        if (stored != null) {
            stored.keys.forEach { if (it !in keys) keys += it }
            stored.values.forEach { (k, v) -> values[k] = v }
            order = stored.order
            if (order == null && "order" in stored.values) values["order"] = stored.values.getValue("order") else values.remove("order")
        }
        keys.remove(REMOVED)
        values.remove(REMOVED)
        order = order?.filter { it != REMOVED }
        FIXED.forEach { values[it] = "false" }
        return HomeWidgetDraft(keys, values, order)
    }

    /** `g`: ترتیب کامل بی تکرار (B121). */
    fun ordered(d: HomeWidgetDraft): List<String> {
        val base = d.order?.takeIf { it.isNotEmpty() } ?: ORDER
        val seen = LinkedHashSet<String>(base)
        ORDER.forEach { seen.add(it) }
        return seen.toList()
    }

    /** ویجتی که در پنجره فهرست می‌شود: برچسب دارد و ثابت نیست (B120/B121). */
    fun listed(key: String): Boolean = key in LABELS && key !in FIXED

    /** `N`: کلیدهای فعال فهرست‌شده به ترتیب. */
    fun active(d: HomeWidgetDraft): List<String> = ordered(d).filter { listed(it) && truthy(d, it) }

    /** `y`: بقیهٔ کلیدها به ترتیب (ثابت‌ها و ناشناخته‌ها هم، برای بازسازی `order`). */
    private fun rest(d: HomeWidgetDraft): List<String> = ordered(d).filterNot { listed(it) && truthy(d, it) }

    /** `j(from, to)`: جابه‌جایی در `N`؛ اندیس بیرون یا برابر ⇒ بی‌تغییر. */
    fun move(d: HomeWidgetDraft, from: Int, to: Int): HomeWidgetDraft {
        val n = active(d)
        if (from < 0 || from >= n.size || to < 0 || to >= n.size || from == to) return d
        val c = n.toMutableList()
        val w = c.removeAt(from)
        c.add(to, w)
        return withOrder(d, c + rest(d))
    }

    /** کشیدن ردیف [fromKey] روی [toKey] (`T`/`E`). */
    fun drop(d: HomeWidgetDraft, fromKey: String, toKey: String): HomeWidgetDraft {
        if (fromKey == toKey) return d
        val n = active(d)
        val a = n.indexOf(fromKey)
        val b = n.indexOf(toKey)
        return if (a != -1 && b != -1) move(d, a, b) else d
    }

    /** `k(key)`: افزودن به انتهای فعال‌ها. */
    fun add(d: HomeWidgetDraft, key: String): HomeWidgetDraft {
        var next = set(d, key, true)
        if (key == TODAY) next = set(next, TODAY_PAIR, true)
        val c = active(d) + key
        val w = rest(d).filter { it != key }
        return withOrder(next, c + w)
    }

    /** `S(key)`: انتقال به انتهای «سایر ویجت‌ها». */
    fun remove(d: HomeWidgetDraft, key: String): HomeWidgetDraft {
        var next = set(d, key, false)
        if (key == TODAY) next = set(next, TODAY_PAIR, false)
        val c = active(d).filter { it != key }
        return withOrder(next, c + rest(d) + key)
    }

    /** `ce(key)` خانه: فقط همان کلید false روی `{...dl, ...stored}`. */
    fun removeFromHome(stored: HomeWidgetDraft?, key: String): HomeWidgetDraft = set(merge(stored), key, false)

    /** نمای پنجره. */
    fun view(d: HomeWidgetDraft): HomeWidgetsView {
        val n = active(d)
        val active = n.mapIndexed { i, key ->
            val l = LABELS.getValue(key)
            HomeWidgetRow(key, l.label, l.desc, JalaliCalendar.toPersianDigits((i + 1).toString()), upEnabled = i > 0, downEnabled = i < n.size - 1)
        }
        val inactive = rest(d).filter { listed(it) }.map { key -> LABELS.getValue(key).let { HomeWidgetRow(key, it.label, it.desc) } }
        return HomeWidgetsView(
            active = active,
            inactive = inactive,
            activeCount = JalaliCalendar.toPersianDigits(active.size.toString()),
            inactiveCount = JalaliCalendar.toPersianDigits(inactive.size.toString()),
            activeEmpty = if (active.isEmpty()) ACTIVE_EMPTY else null,
            inactiveEmpty = if (inactive.isEmpty()) INACTIVE_EMPTY else null,
        )
    }

    /** تم بعدی دکمهٔ سربرگ: فقط "light" ⇒ "dark"، بقیه (و نبود مقدار) ⇒ "light" (`b` ریشه مثل `pg`). */
    fun nextTheme(raw: String?): String = if (raw == "light") "dark" else "light"

    fun themeToast(theme: String): String = if (theme == "light") TOAST_THEME_LIGHT else TOAST_THEME_DARK

    /** truthiness جاوااسکریپت مقدار ذخیره‌شدهٔ [key] (نبود ⇒ false، مثل `!!u[key]`). */
    fun truthy(d: HomeWidgetDraft, key: String): Boolean {
        val raw = d.values[key]?.trim() ?: return key == "order" && d.order != null
        return when {
            raw == "true" -> true
            raw == "false" || raw == "null" -> false
            raw.startsWith("\"") -> raw.length > 2
            raw.startsWith("{") || raw.startsWith("[") -> true
            else -> raw.toDoubleOrNull()?.let { it != 0.0 && !it.isNaN() } ?: false
        }
    }

    private fun set(d: HomeWidgetDraft, key: String, on: Boolean): HomeWidgetDraft {
        val keys = if (key in d.keys) d.keys else d.keys + key
        return d.copy(keys = keys, values = LinkedHashMap(d.values).apply { put(key, on.toString()) })
    }

    private fun withOrder(d: HomeWidgetDraft, order: List<String>): HomeWidgetDraft {
        val keys = if ("order" in d.keys) d.keys else d.keys + "order"
        return d.copy(keys = keys, values = LinkedHashMap(d.values).apply { remove("order") }, order = order)
    }
}
