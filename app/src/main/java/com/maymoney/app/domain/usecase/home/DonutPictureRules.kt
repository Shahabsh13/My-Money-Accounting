package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Account

/** `pictureFor` اسکریپت `191-hesabno-donut-category-icons`. */
object DonutPictureRules {
    private val loanPattern = Regex("(وام|تسهیلات)")
    private val invisible = Regex("[\\u200c\\u200f\\u202a-\\u202e]")

    /** `normalize`: جمع فاصله‌ها، «ي/ى»→«ی»، «ك»→«ک»، حذف نویسه‌های نامرئی و حروف کوچک. */
    fun normalize(value: String?): String = TodayTransactionRules.clean(value)
        .replace('ي', 'ی').replace('ى', 'ی').replace('ك', 'ک')
        .replace(invisible, "")
        .lowercase()

    fun isLoan(name: String): Boolean = loanPattern.containsMatchIn(normalize(name))

    /**
     * تصویر سرفصل [name] در گروه [group]: نام برابر، وگرنه بلندترین نام (۴+ نویسه) که شامل دیگری است؛ null یعنی پیش‌فرض.
     * فقط `picture` خوانده می‌شود (`icon`/`emoji` در extraJson نادیده گرفته می‌شود).
     */
    fun pictureFor(name: String, group: String, accounts: List<Account>): String? {
        val target = normalize(name)
        val matches = accounts.filter { it.group == group && it.active != false && !it.name.isNullOrEmpty() }
        val account = matches.firstOrNull { normalize(it.name) == target }
            ?: matches.filter {
                val label = normalize(it.name)
                label.length >= 4 && target.length >= 4 && (target.contains(label) || label.contains(target))
            }.sortedByDescending { it.name!!.length }.firstOrNull()
        return TodayTransactionRules.clean(account?.picture).ifEmpty { null }
    }
}
