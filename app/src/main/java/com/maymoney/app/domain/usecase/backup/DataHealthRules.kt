package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.DataHealthIssue
import com.maymoney.app.domain.model.DataHealthProbe
import com.maymoney.app.domain.model.DataHealthReport

/**
 * کارت «بررسی سلامت داده‌ها» (اسکریپت 078) روی دادهٔ Native: همان ۲۲ کلید به همان ترتیب و همان متن نتیجه. WebView هر کلید
 * موجود در localStorage را با `JSON.parse` می‌سنجد؛ Native مقدار خام `stored_values` را می‌سنجد و کلید جدول‌دار را با ردیف
 * داشتن «موجود و سالم» می‌شمارد (جدول خالی = کلید ناموجود، چون Native آرایهٔ خالی `[]` را جدا نگه نمی‌دارد). «تعمیر ایمن»
 * (حذف BOM با نوشتن) فقط ظاهر است.
 */
object DataHealthRules {
    val KEYS: List<Pair<String, String>> = listOf(
        "hesabno:transactions" to "تراکنش‌ها", "hesabno:accounts" to "حساب‌ها", "hesabno:accounts_v5" to "حساب‌ها (نسخه ۵)",
        "hesabno:checks" to "چک‌ها", "hesabno:check_settlement_dates" to "تاریخ تسویه چک‌ها", "hesabno:loans" to "وام‌ها",
        "hesabno:installments" to "اقساط", "hesabno:recurring_rules" to "قوانین دوره‌ای", "hesabno:budgets" to "بودجه‌ها",
        "hesabno:fiscal_years" to "سال‌های مالی", "hesabno:shortcuts" to "میانبرها", "hesabno:familyMembers" to "اعضای خانواده",
        "hesabno:family_members" to "اعضای خانواده (نسخه دیگر)", "hesabno:projects" to "پروژه‌ها", "hesabno:homeWidgets" to "ابزارک‌های صفحه اصلی",
        "hesabno:projectMeta" to "اطلاعات پروژه‌ها", "hesabno:familyMemberMeta" to "اطلاعات اعضای خانواده", "hesabno:payambank:inbox" to "صندوق پیامبانک",
        "hesabno:payambank:custom_patterns" to "الگوهای سفارشی پیامک", "hesabno:user_profile" to "پروفایل کاربر",
        "hesabno:local_snapshots" to "نسخه‌های محلی", "hesabno:exported_files" to "فایل‌های خروجی",
    )

    const val EMPTY = "داده‌ای برای بررسی وجود ندارد"
    const val TITLE = "بررسی سلامت داده‌ها"
    const val KEY_LABEL = "کلید ذخیره‌سازی داخلی برنامه: "
    const val REPAIR = "تعمیر ایمن"

    /** نتیجهٔ `check()`؛ [probes] برای هر کلید [KEYS] (کلید بی‌کاوش = ناموجود). عدد با ارقام لاتین مثل `valid + " بخش…"`. */
    fun check(probes: List<DataHealthProbe>): DataHealthReport {
        val byKey = probes.associateBy { it.key }
        var valid = 0
        val issues = ArrayList<DataHealthIssue>()
        for ((key, name) in KEYS) {
            val probe = byKey[key] ?: continue
            if (!probe.present) continue
            if (probe.validJson) valid++ else issues += DataHealthIssue(key, name)
        }
        val text = when {
            issues.isNotEmpty() -> "خطا در ${issues.size} بخش"
            valid > 0 -> "$valid بخش سالم است ✓"
            else -> EMPTY
        }
        return DataHealthReport(valid, issues, text, issues.isEmpty())
    }
}
