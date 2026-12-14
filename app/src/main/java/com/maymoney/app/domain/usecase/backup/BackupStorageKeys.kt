package com.maymoney.app.domain.usecase.backup

/**
 * فهرست کلیدهای بخش `storageData` پشتیبان، عیناً `backupKeys` اسکریپت 108 (۲۴ کلید) و `legacyBackupKeys` (۲۳ کلید، بدون
 * `hesabno:check_settlement_dates`؛ پشتیبان‌های نسخه‌های قبل). قانون ۳ GUIDE: هر دو مجموعه خوانده می‌شوند.
 */
object BackupStorageKeys {
    const val CHECK_SETTLEMENT_DATES = "hesabno:check_settlement_dates"
    const val LOCAL_SNAPSHOTS = "hesabno:local_snapshots"
    const val EXPORTED_FILES = "hesabno:exported_files"
    const val LAST_BACKUP_DATE = "hesabno:last_backup_date"

    /** کلیدی که Native هرگز نمی‌نویسد، نمی‌خواند و پاک نمی‌کند (تصمیم مالک ۱۴۰۵/۰۹/۲۱: کاملاً ریالی). */
    const val CURRENCY = "hesabno:currency"

    val CURRENT: List<String> = listOf(
        "hesabno:accounts_v5", "hesabno:accounts", "hesabno:transactions", "hesabno:checks",
        "hesabno:loans", "hesabno:installments", "hesabno:recurring_rules", "hesabno:budgets",
        "hesabno:fiscal_years", "hesabno:active_fiscal_year_id", "hesabno:shortcuts",
        "hesabno:familyMembers", "hesabno:family_members", "hesabno:projects", "hesabno:homeWidgets",
        "hesabno:projectMeta", "hesabno:familyMemberMeta",
        "hesabno:payambank:inbox", "hesabno:payambank:custom_patterns", "hesabno:user_profile",
        LOCAL_SNAPSHOTS, LAST_BACKUP_DATE, EXPORTED_FILES,
        CHECK_SETTLEMENT_DATES,
    )

    val LEGACY: List<String> = CURRENT.filter { it != CHECK_SETTLEMENT_DATES }

    /** کلیدهایی که `gq` پیش از پذیرش، JSON بودن رشتهٔ ناخالی‌شان را بررسی می‌کند (به همین ترتیب). */
    val JSON_CHECKED: List<String> = listOf(
        "hesabno:accounts_v5", "hesabno:transactions", "hesabno:checks", "hesabno:loans", "hesabno:installments",
        "hesabno:budgets", "hesabno:fiscal_years", "hesabno:shortcuts", "hesabno:projects", "hesabno:family_members",
    )

    /**
     * نام فیلدهای سطح بالای پشتیبان و کلید ذخیره‌ای که WebView هنگام «جایگزینی کامل» فایل بی‌`storageData` می‌نویسد (`Te`
     * در `vq`: حساب‌ها و اسناد، سپس `checks`…`shortcuts` اگر باشند). `projects` و `familyMembers` را WebView نمی‌نویسد.
     */
    val ARRAY_FIELD_KEYS: List<Pair<String, String>> = listOf(
        "accounts" to "hesabno:accounts_v5",
        "transactions" to "hesabno:transactions",
        "checks" to "hesabno:checks",
        "loans" to "hesabno:loans",
        "installments" to "hesabno:installments",
        "budgets" to "hesabno:budgets",
        "fiscalYears" to "hesabno:fiscal_years",
        "shortcuts" to "hesabno:shortcuts",
    )
}
