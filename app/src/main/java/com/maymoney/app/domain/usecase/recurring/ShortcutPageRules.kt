package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.ShortcutRecord
import com.maymoney.app.domain.model.ShortcutRow
import com.maymoney.app.domain.model.ShortcutRowKind
import com.maymoney.app.domain.model.ShortcutsPageView
import com.maymoney.app.domain.usecase.payambank.BankSmsPageRules

/**
 * قواعد خالص صفحهٔ فقط-خواندنی «مدیریت میانبرها» (کامپوننت `P9` در `067-inline.js`): همهٔ میانبرها (فعال و غیرفعال) به ترتیب
 * اصلی؛ زیرنویس `(amount ? Ot(amount) + " " + Kr() : "مبلغ متغیر") + (to && " · سرفصل: " + to) + (from && " · حساب: " + from)`؛
 * دکمهٔ بالا برای اولی و پایین برای آخری غیرفعال.
 *
 * اصلاح‌های Native اشکال‌های WebView (ممیزی بند ۳): (۸) میانبر انتقال در WebView «هزینه» با رنگ رز است (در حالی که خانه و فرم
 * آن را انتقال می‌دانند)؛ Native «انتقال» آبی. (۹) مبلغی که `Ot` خالی می‌کند (منفی یا بی‌رقم) در WebView فقط « ریال» می‌شود؛
 * Native «مبلغ متغیر» (همان معنای `Vq` که مبلغ خالی را متغیر می‌گیرد).
 */
object ShortcutPageRules {
    /** [currencyLabel] «ریال»/«تومان» (`Kr`) و [separator] جداکنندهٔ `uk()`. */
    fun view(shortcuts: List<ShortcutRecord>, currencyLabel: String, separator: String = "،"): ShortcutsPageView =
        ShortcutsPageView(
            shortcuts.mapIndexed { i, s ->
                val kind = when (s.type) {
                    "income" -> ShortcutRowKind.INCOME
                    "transfer" -> ShortcutRowKind.TRANSFER
                    else -> ShortcutRowKind.EXPENSE
                }
                ShortcutRow(
                    key = s.key,
                    name = s.name.orEmpty(),
                    kind = kind,
                    badge = when (kind) {
                        ShortcutRowKind.INCOME -> "درآمد"
                        ShortcutRowKind.TRANSFER -> "انتقال"
                        ShortcutRowKind.EXPENSE -> "هزینه"
                    },
                    subtitle = subtitle(s, currencyLabel, separator),
                    enabled = s.enabled,
                    canMoveUp = i != 0,
                    canMoveDown = i != shortcuts.size - 1,
                    toggleTitle = if (s.enabled) "فعال در داشبورد" else "غیرفعال",
                )
            },
        )

    fun subtitle(s: ShortcutRecord, currencyLabel: String, separator: String = "،"): String = buildString {
        val digits = s.amountText?.let { BankSmsPageRules.ot(it, separator) }.orEmpty()
        append(if (digits.isNotEmpty()) "$digits $currencyLabel" else "مبلغ متغیر")
        s.toAccount?.let { append(" · سرفصل: ").append(it) }
        s.fromAccount?.let { append(" · حساب: ").append(it) }
    }
}
