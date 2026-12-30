package com.maymoney.app.domain.model

/**
 * B156 — کلیدهایی که یک سرفصل (یا مجموعه‌ای از سرفصل‌ها، مثلاً خود + زیرحساب‌ها) با آن‌ها اسناد را می‌گیرد: [ids] شناسه‌های پیوندپذیر و
 * [names] کلید نام‌ها. فیلدی که شناسهٔ معتبر دارد فقط با [ids] تطبیق می‌خورد (دو سرفصل هم‌نام دیگر قاطی نمی‌شوند)؛ فیلد بی‌شناسه
 * (سند قدیمی/مبهم، پشتیبان JSON) مثل پیش با [names].
 */
data class AccountKeys(val names: Set<String>, val ids: Set<String>) {
    /** آیا [ref] به این مجموعه می‌رسد؟ */
    fun has(ref: AccountRef): Boolean =
        if (ref.id != null) ref.id in ids else ref.nameKey.isNotEmpty() && ref.nameKey in names

    companion object {
        val EMPTY = AccountKeys(emptySet(), emptySet())
    }
}
