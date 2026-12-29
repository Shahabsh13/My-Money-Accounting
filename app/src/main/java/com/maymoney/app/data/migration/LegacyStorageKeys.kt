package com.maymoney.app.data.migration

/** کلیدهای `kv_store` نسخهٔ WebView که جدول اختصاصی دارند (مرجع: `src/storage/keys.js`) و کلیدهای داخلی مهاجرت. */
object LegacyStorageKeys {
    const val ACCOUNTS_V5 = "hesabno:accounts_v5"
    const val ACCOUNTS_LEGACY = "hesabno:accounts"
    const val TRANSACTIONS = "hesabno:transactions"
    const val CHECKS = "hesabno:checks"
    const val LOANS = "hesabno:loans"
    const val INSTALLMENTS = "hesabno:installments"
    const val BUDGETS = "hesabno:budgets"
    const val FISCAL_YEARS = "hesabno:fiscal_years"
    const val SHORTCUTS = "hesabno:shortcuts"
    const val RECURRING_RULES = "hesabno:recurring_rules"
    const val BANK_SMS_INBOX = "hesabno:payambank:inbox"
    const val USER_PROFILE = "hesabno:user_profile"
    const val PROJECTS = "hesabno:projects"
    const val FAMILY_MEMBERS = "hesabno:familyMembers"
    const val FAMILY_MEMBERS_LEGACY = "hesabno:family_members"
    const val PROJECT_META = "hesabno:projectMeta"
    const val FAMILY_MEMBER_META = "hesabno:familyMemberMeta"

    /** نشانگر و گزارش مهاجرت در `stored_values`؛ با کلیدهای `hesabno:` تداخل ندارد. */
    const val MIGRATION_MARKER = "native:legacy_migration:v1"

    /**
     * نسخهٔ نصبی مالک (variant `nativeApp`، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵): نشانگر یک‌بارهٔ «دادهٔ اجرای اول WebView» در
     * `stored_values` پایگاه دائمی؛ با نشانگر مهاجرت [MIGRATION_MARKER] فرق دارد (هیچ دادهٔ WebView خوانده نشده است).
     */
    const val FIRST_RUN_SEED_MARKER = "native:first_run_seed:v1"

    /** کلید ارز WebView؛ Native کاملاً ریالی است و این کلید هرگز در پایگاه Native نوشته نمی‌شود (دادهٔ اجرای اول آن را ندارد). */
    const val CURRENCY = "hesabno:currency"

    /** پیشوند نسخهٔ خام کلیدی که فقط بخشی از آن تفکیک شد (مثلاً آرایه‌ای با قلم غیرشیء). */
    const val RAW_COPY_PREFIX = "native:legacy_raw:"
}
