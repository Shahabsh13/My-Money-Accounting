package com.maymoney.app.ui.feature.home

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/** ویجت‌های قابل‌تنظیم خانه، با همان کلیدهای `hesabno:homeWidgets`. */
enum class HomeWidget(val key: String) {
    ReceivablesPayables("receivablesPayables"),
    PayamBank("payamBank"),
    QuickAccess("quickAccess"),
    TodayTransactions("todayExpenses"),
    ChartCategoryBars("chartCategoryBars"),
    ChartDonut("chartDonut"),
    Shortcuts("shortcuts"),
    Recurring("recurring"),
    ChecksCard("checksCard"),
    LoansCard("loansCard"),
    BanksCard("banksCard"),
    RecentTransactions("recentTransactions"),
}

/**
 * تنظیم ترتیب و روشن/خاموش ویجت‌های خانه، هم‌رفتار با کامپوننت داشبورد WebView:
 *
 * - `K = {...dl, ...config}`: هر کلید پیش‌فرض true است و مقدار ذخیره‌شده با truthiness جاوااسکریپت خوانده می‌شود؛
 * - ترتیب: `K.order || cl` بدون تکرار، سپس کلیدهای جاافتادهٔ `cl`؛ کلید ناشناخته نادیده گرفته می‌شود؛
 * - `todayExpenses`/`todayIncomes` یک بلوک‌اند و در جای اولینِ آن دو رسم می‌شوند؛
 * - اسکریپت‌های `000b`/`095` در هر اجرا payamBank، checksCard و quickAccess را خاموش و از ترتیب حذف می‌کنند
 *   (کارت‌های ثابت 090 جایشان را گرفته‌اند)، پس این سه هیچ‌وقت در فهرست نیستند.
 */
class HomeWidgetConfig private constructor(private val config: JsonObject?) {
    /** فهرست نهایی ویجت‌هایی که رسم می‌شوند، به ترتیب. */
    fun visibleWidgets(): List<HomeWidget> {
        val order = (config?.get("order") as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            ?: DEFAULT_ORDER
        val seen = LinkedHashSet<String>()
        (order + DEFAULT_ORDER).forEach { seen.add(it) }
        val result = ArrayList<HomeWidget>()
        var todayPlaced = false
        for (key in seen) {
            when (key) {
                "todayExpenses", "todayIncomes" -> {
                    if (todayPlaced || (!flag("todayExpenses") && !flag("todayIncomes"))) continue
                    todayPlaced = true
                    result.add(HomeWidget.TodayTransactions)
                }
                else -> {
                    val widget = HomeWidget.entries.firstOrNull { it.key == key } ?: continue
                    if (widget in FORCED_OFF || !flag(key)) continue
                    result.add(widget)
                }
            }
        }
        return result
    }

    /** `K[key]` با پیش‌فرض true. */
    fun flag(key: String): Boolean {
        val value = config?.get(key) ?: return true
        return jsTruthy(value)
    }

    companion object {
        const val KEY = "hesabno:homeWidgets"

        /** `cl` در هسته (todayIncomes در آن نیست؛ از راه order کاربر می‌آید). */
        val DEFAULT_ORDER = listOf(
            "receivablesPayables", "payamBank", "quickAccess", "todayExpenses", "chartCategoryBars", "chartDonut",
            "shortcuts", "recurring", "checksCard", "loansCard", "banksCard", "recentTransactions",
        )
        private val FORCED_OFF = setOf(HomeWidget.PayamBank, HomeWidget.ChecksCard, HomeWidget.QuickAccess)
        private val json = Json { ignoreUnknownKeys = true }

        /** [raw] مقدار خام ذخیره‌شده؛ خراب یا غیرشیء مثل `{}` است. */
        fun parse(raw: String?): HomeWidgetConfig {
            val parsed = try {
                raw?.let { json.parseToJsonElement(it) as? JsonObject }
            } catch (error: Exception) {
                null
            }
            return HomeWidgetConfig(parsed)
        }

        private fun jsTruthy(value: JsonElement): Boolean = when (value) {
            JsonNull -> false
            is JsonObject, is JsonArray -> true
            is JsonPrimitive -> when {
                value.isString -> value.content.isNotEmpty()
                value.booleanOrNull != null -> value.booleanOrNull == true
                else -> value.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: false
            }
        }
    }
}
