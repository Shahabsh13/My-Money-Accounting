package com.maymoney.app.domain.model

/**
 * یک سرفصل `hesabno:accounts_v5` به شکلی که دکمه‌های نوشتن «سرفصل حساب‌ها»، فرم `wk` و انتخابگر `Mr` آن را می‌خوانند و
 * می‌سازند (فاز C، C-3). null یعنی کلید نیست (`undefined`)؛ [parentIdNull] یعنی `parentId: null` صریح (سرگروه درختی؛ نبودن کلید
 * سرگروه نیست). [position] جای قلم در آرایهٔ اصلی (۱- برای رکورد تازه). کلیدهایی که این‌جا نیستند (افزوده‌های دیگر) را لایهٔ
 * داده هنگام ذخیره از قلم قبلی نگه می‌دارد، مثل `{...he, ...K}` در WebView.
 */
data class AccountRecord(
    val position: Int = -1,
    val id: LegacyId?,
    val group: String?,
    val parentId: LegacyId?,
    val parentIdNull: Boolean,
    val code: String?,
    val name: String?,
    val picture: String?,
    val active: Boolean?,
    val pinned: Boolean?,
    val system: Boolean? = null,
    val locked: Boolean? = null,
    val description: String? = null,
    val customTitle: String? = null,
    val bankName: String? = null,
    val branch: String? = null,
    val accountNumber: String? = null,
    val cardNumber: String? = null,
    val sheba: String? = null,
    val initialBalance: Long? = null,
)
