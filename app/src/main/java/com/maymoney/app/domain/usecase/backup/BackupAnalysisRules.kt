package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupAnalysis
import com.maymoney.app.domain.model.BackupField
import com.maymoney.app.domain.model.BackupFieldKind
import com.maymoney.app.domain.model.BackupFile
import com.maymoney.app.domain.model.BackupNewAccount
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupRestorePlan
import com.maymoney.app.domain.usecase.ledger.JsText

/**
 * قواعد خالص خواندن پشتیبان My Money (بند ۷)، پورت خط‌به‌خط کد زندهٔ WebView:
 * - [routesToMyMoney] = شرط `U4` برای سپردن JSON به `gq` (نه پارمیس/اکسل)؛
 * - [analyze] = `gq` («سپر سلامت فایل پشتیبان») با `__hesabnoValidateResetData` اسکریپت 108؛
 * - [validateResetData] = همان تابع 108 (مجموعهٔ ۲۴ یا ۲۳ کلیدی، مقدار رشته یا null)؛
 * - [plan] = `planRestore` ماژول `src/domain/backup.js` (نقشهٔ خشک) + کلید ارز که Native هرگز نمی‌نویسد.
 * هیچ چیزی نوشته یا تبدیل نمی‌شود؛ مبلغ‌ها همان مقدار ذخیره‌شده‌اند (بدون ×۱۰/÷۱۰).
 */
object BackupAnalysisRules {
    const val ENCRYPTED_FORMAT = "hesabno-encrypted-backup"
    const val SOURCE_TYPE = "hesabno"
    const val SHIELD_TITLE = "سپر سلامت فایل پشتیبان"
    const val SHIELD_DESCRIPTION = "بررسی یکپارچگی و سلامت ساختار فایل پشتیبان"
    const val SUCCESS_TITLE = "پشتیبان رسمی نرم‌افزار My Money (JSON)"

    const val ERR_NOT_OBJECT = "فایل پشتیبان باید یک شیء JSON معتبر باشد."
    const val ERR_ENCRYPTED = "این فایل یک پشتیبان رمزگذاری‌شده است. برای بازیابی آن از بخش «پشتیبان رمزگذاری‌شده» در تب پشتیبان‌گیری استفاده کنید."
    const val ERR_VERSION = "نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود (انتظار: نسخه 5.1)."
    const val ERR_MISSING_ARRAYS = "ساختار فایل پشتیبان ناقص است: بخش حساب‌ها یا تراکنش‌ها در فایل وجود ندارد."
    const val ERR_BAD_DOCUMENT = "سند نامعتبر در فایل پشتیبان شناسایی شد؛ برای حفاظت از اطلاعات فعلی، بازیابی متوقف شد."
    const val ERR_BAD_AMOUNT = "مبلغ نامعتبر در اسناد فایل پشتیبان شناسایی شد؛ بازیابی متوقف شد."
    const val ERR_STORAGE = "بخش ذخیره‌سازی فایل پشتیبان دستکاری یا ناقص شده است؛ برای حفاظت از اطلاعات فعلی، بازیابی متوقف شد."

    /** آرایه‌های اختیاری که `gq` (اگر باشند) باید آرایه باشند، به همین ترتیب. */
    val OPTIONAL_ARRAYS: List<String> = listOf("checks", "loans", "installments", "budgets", "fiscalYears", "shortcuts", "projects", "familyMembers")

    /** شرط `U4`: JSON غیرپارمیسی که شیء است و `format`/`version`/`storageData` یا هر دو آرایهٔ حساب و سند را دارد. */
    fun routesToMyMoney(file: BackupFile): Boolean {
        if (!file.validJson || file.parmisLike || file.root != BackupFieldKind.OBJECT) return false
        return file.field("format").text == ENCRYPTED_FORMAT ||
            file.field("version").kind != BackupFieldKind.ABSENT ||
            file.field("storageData").kind != BackupFieldKind.ABSENT ||
            (file.field("accounts").kind == BackupFieldKind.ARRAY && file.field("transactions").kind == BackupFieldKind.ARRAY)
    }

    fun errorMessageForStorageKey(key: String): String =
        "داده‌های داخلی کلید «$key» در فایل پشتیبان آسیب دیده است؛ بازیابی متوقف شد."

    fun errorMessageForField(name: String): String = "ساختار فایل پشتیبان آسیب دیده است: بخش «$name» باید آرایه باشد."

    /**
     * `gq(t, s)`: [existingAccountNames] نام سرفصل‌های فعلی (`s.map(x => x.name)`)؛ [today] تاریخ امروز (`Rt()`) برای بازهٔ
     * بی‌تاریخ. نام null سرفصل فعلی (که در WebView `TypeError` می‌دهد) خالی حساب می‌شود.
     */
    fun analyze(file: BackupFile, existingAccountNames: List<String?>, today: String): BackupAnalysis {
        fun fail(message: String) = BackupAnalysis(
            success = false, errorMessage = message, healthVerified = false, sourceType = SOURCE_TYPE,
            sourceTitle = SHIELD_TITLE, sourceDescription = SHIELD_DESCRIPTION, transactionsCount = 0, newAccounts = emptyList(),
            existingAccountsCount = existingAccountNames.size, dateFrom = "", dateTo = "", totalTurnover = 0.0,
            detectedCurrency = "rial", samplePreviewCount = 0, rawRowCount = 0,
            encrypted = file.field("format").text == ENCRYPTED_FORMAT, legacyStorage = false, restoreMode = BackupRestoreMode.MERGE,
        )
        if (!file.validJson || file.root != BackupFieldKind.OBJECT) return fail(ERR_NOT_OBJECT)
        if (file.field("format").text == ENCRYPTED_FORMAT) return fail(ERR_ENCRYPTED)
        val version = file.field("version")
        if (version.kind != BackupFieldKind.ABSENT && version.jsString != "5.1" && version.jsNumber != 5.1 && version.jsNumber != 5.0) {
            return fail(ERR_VERSION)
        }
        val accounts = file.accounts
        val transactions = file.transactions
        if (accounts == null || transactions == null) return fail(ERR_MISSING_ARRAYS)
        for (name in OPTIONAL_ARRAYS) {
            val kind = file.field(name).kind
            if (kind != BackupFieldKind.ABSENT && kind != BackupFieldKind.NULL && kind != BackupFieldKind.ARRAY) return fail(errorMessageForField(name))
        }
        for (document in transactions) {
            if (!document.isObject) return fail(ERR_BAD_DOCUMENT)
            if (amountPresent(document.amount) && !document.amount.jsNumber.isFinite()) return fail(ERR_BAD_AMOUNT)
        }
        val storage = file.field("storageData")
        var legacy = false
        if (storage.kind != BackupFieldKind.ABSENT && storage.kind != BackupFieldKind.NULL) {
            val data = file.storageData
            if (data == null || !validateResetData(data)) return fail(ERR_STORAGE)
            legacy = isKeySet(data.keys, BackupStorageKeys.LEGACY)
            for (key in BackupStorageKeys.JSON_CHECKED) {
                val value = data[key] ?: continue
                if (value.kind == BackupFieldKind.STRING && JsText.trim(value.text.orEmpty()).isNotEmpty() && key in file.invalidJsonStorageKeys) {
                    return fail(errorMessageForStorageKey(key))
                }
            }
        }
        val existing = existingAccountNames.map { JsText.nameKey(it) }.toSet()
        val newAccounts = accounts.filter { a ->
            a.isObject && a.name.kind == BackupFieldKind.STRING && JsText.nameKey(a.name.text) !in existing
        }.map { BackupNewAccount(it.name.text.orEmpty(), it.group.text ?: it.group.takeIf { g -> g.kind != BackupFieldKind.ABSENT && g.kind != BackupFieldKind.NULL }?.jsString) }
        val dates = transactions.map { it.date }.filter { it.truthy }.map { it.jsString }.sorted()
        val turnover = transactions.fold(0.0) { sum, d -> sum + d.amount.jsNumber.let { n -> if (n.isNaN() || n == 0.0) 0.0 else n } }
        val versionText = if (version.truthy) version.jsString else "5.1"
        return BackupAnalysis(
            success = true, errorMessage = null, healthVerified = true, sourceType = SOURCE_TYPE,
            sourceTitle = SUCCESS_TITLE,
            sourceDescription = "تأییدشده توسط سپر سلامت فایل پشتیبان (نسخه $versionText)",
            transactionsCount = transactions.size, newAccounts = newAccounts, existingAccountsCount = existingAccountNames.size,
            dateFrom = dates.firstOrNull() ?: today, dateTo = dates.lastOrNull() ?: today, totalTurnover = turnover,
            detectedCurrency = if (file.field("currency").text == "toman") "toman" else "rial",
            samplePreviewCount = minOf(5, transactions.size), rawRowCount = transactions.size,
            encrypted = false, legacyStorage = legacy,
            restoreMode = if (storage.truthy) BackupRestoreMode.REPLACE else BackupRestoreMode.MERGE,
        )
    }

    /** `validateResetData` اسکریپت 108. */
    fun validateResetData(data: Map<String, BackupField>): Boolean {
        val keys = data.keys
        if (!isKeySet(keys, BackupStorageKeys.CURRENT) && !isKeySet(keys, BackupStorageKeys.LEGACY)) return false
        return data.values.all { it.kind == BackupFieldKind.NULL || it.kind == BackupFieldKind.STRING }
    }

    /**
     * `planRestore` (`src/domain/backup.js`) روی [data]؛ نامعتبر ⇒ `ok = false` و فهرست‌های خالی. Native کلید ارز را حتی اگر
     * در منبعی باشد هرگز نمی‌نویسد/پاک نمی‌کند و در [BackupRestorePlan.skipped] می‌گذارد.
     */
    fun plan(data: Map<String, BackupField>): BackupRestorePlan {
        val keys = data.keys
        val current = isKeySet(keys, BackupStorageKeys.CURRENT)
        val legacy = !current && isKeySet(keys, BackupStorageKeys.LEGACY)
        val typesOk = data.values.all { it.kind == BackupFieldKind.NULL || it.kind == BackupFieldKind.STRING }
        if ((!current && !legacy) || !typesOk) return BackupRestorePlan(false, legacy, emptyList(), emptyList(), emptyList(), emptyList())
        val writes = ArrayList<String>()
        val deletes = ArrayList<String>()
        val skipped = ArrayList<String>()
        for ((key, value) in data) {
            when {
                key == BackupStorageKeys.CURRENCY -> skipped += key
                value.kind == BackupFieldKind.NULL -> deletes += key
                else -> writes += key
            }
        }
        val untouched = BackupStorageKeys.CURRENT.filter { it !in keys }
        return BackupRestorePlan(true, legacy, writes, deletes, untouched, skipped)
    }

    /**
     * نقشهٔ خشک پشتیبان‌های کلید/مقداری (`entries` پشتیبان خودکار 000a و پشتیبان رمزگذاری‌شدهٔ 203 پس از رمزگشایی): همهٔ
     * کلیدهای `hesabno:` نوشتنی‌اند جز `hesabno:currency` که در [BackupRestorePlan.skipped] می‌ماند (WebView آن را هم
     * می‌نویسد و نمایش را ×۱۰ می‌کند؛ Native کاملاً ریالی). هیچ چیز اجرا نمی‌شود (فاز ج).
     */
    fun entriesPlan(keys: List<String>): BackupRestorePlan {
        val valid = keys.filter { it.startsWith("hesabno:") }
        return BackupRestorePlan(
            ok = valid.isNotEmpty(), legacy = false,
            writes = valid.filter { it != BackupStorageKeys.CURRENCY }, deletes = emptyList(), untouched = emptyList(),
            skipped = valid.filter { it == BackupStorageKeys.CURRENCY },
        )
    }

    private fun amountPresent(amount: BackupField): Boolean =
        amount.kind != BackupFieldKind.ABSENT && amount.kind != BackupFieldKind.NULL &&
            !(amount.kind == BackupFieldKind.STRING && amount.text == "")

    private fun isKeySet(keys: Set<String>, declared: List<String>): Boolean = keys.size == declared.size && declared.all { it in keys }
}
