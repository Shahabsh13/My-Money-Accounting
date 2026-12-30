package com.maymoney.app.data.local.query

/**
 * متن SQL پیوند سند ⇒ سرفصل با شناسه (B155). همان متن را مهاجرت ۱ ⇒ ۲ ([com.maymoney.app.data.local.db.AppDatabaseMigrations]) روی
 * پایگاه خام و `AccountLinkDao` در زمان اجرا می‌خوانند، تا پرکردن شناسه‌ها در هر دو مسیر یکی باشد. ستون‌ها هم‌نام پارامترهای سازندهٔ
 * مدل‌های دامنه‌اند ([com.maymoney.app.domain.model.AccountLinkTarget]، `DocumentAccountRefs`، `LegAccountRef`).
 */
object AccountLinkSql {
    /** کلید فعال سرفصل‌ها (همان منبع دفترکل، `LedgerAccountsSource.ACCOUNTS_KEY`). */
    const val ACCOUNTS_KEY = "hesabno:accounts_v5"

    /** سرفصل‌های کلید فعال به ترتیب اصلی. */
    const val TARGETS =
        "SELECT jsId AS id, name, accountGroup AS `group` FROM accounts WHERE sourceKey = '$ACCOUNTS_KEY' ORDER BY position"

    /** نام‌ها و شناسه‌های سرفصل اسناد (بی شرط؛ با `WHERE` برای سطرهای مشخص). */
    const val DOCUMENTS =
        "SELECT rowId, type, hasCheck, account, destinationAccount, category, feeAccount, checkLinkedBank, accountId, " +
            "destinationAccountId, categoryId, feeAccountId, checkLinkedBankId FROM transactions"

    /** حساب اقلام سند مرکب با نوع سند والد. */
    const val LEGS =
        "SELECT l.rowId AS rowId, l.side AS side, t.type AS type, l.account AS account, l.accountId AS accountId " +
            "FROM transaction_legs l JOIN transactions t ON t.rowId = l.transactionId"

    /** شناسه‌های یک سند. */
    const val SET_DOCUMENT =
        "UPDATE transactions SET accountId = :accountId, destinationAccountId = :destinationAccountId, categoryId = :categoryId, " +
            "feeAccountId = :feeAccountId, checkLinkedBankId = :checkLinkedBankId WHERE rowId = :rowId"

    /** شناسهٔ یک قلم. */
    const val SET_LEG = "UPDATE transaction_legs SET accountId = :accountId WHERE rowId = :rowId"

    /** هم‌گام کردن نام هر فیلد با **شناسه** پس از تغییر نام سرفصل. */
    const val RENAME_ACCOUNT = "UPDATE transactions SET account = :name WHERE accountId = :id"
    const val RENAME_DESTINATION = "UPDATE transactions SET destinationAccount = :name WHERE destinationAccountId = :id"
    const val RENAME_CATEGORY = "UPDATE transactions SET category = :name WHERE categoryId = :id"
    const val RENAME_FEE_ACCOUNT = "UPDATE transactions SET feeAccount = :name WHERE feeAccountId = :id"
    const val RENAME_CHECK_LINKED_BANK = "UPDATE transactions SET checkLinkedBank = :name WHERE checkLinkedBankId = :id"
    const val RENAME_LEGS = "UPDATE transaction_legs SET account = :name WHERE accountId = :id"

    /** اسناد مرکبی که قلمی پیوندخورده به `:id` دارند. */
    const val COMPOUND_LINKED_TO =
        "SELECT * FROM transactions WHERE isCompound = 1 AND rowId IN (SELECT transactionId FROM transaction_legs WHERE accountId = :id) " +
            "ORDER BY position"

    /** اقلام یک سند. */
    const val LEGS_OF = "SELECT * FROM transaction_legs WHERE transactionId = :transactionId ORDER BY side, position"

    /** برچسب‌های خودکار سند مرکب. */
    const val SET_COMPOUND_LABELS = "UPDATE transactions SET account = :account, destinationAccount = :destinationAccount WHERE rowId = :rowId"

    /** پیشوند عنوان خودکار انتقال (`انتقال به ${E.name}`). */
    const val TRANSFER_TITLE_PREFIX = "انتقال به "

    // ── B156: عنوان خودکار سند (فقط `hasManualDescription = false`، الگوی WebView `067`) ──

    /**
     * عنوان خودکار سند ساده درآمد/هزینه = نام طرف حساب (`title: Ht || I.name`)؛ پیش از هم‌گام کردن `category` اجرا می‌شود (پس `category`
     * هنوز نام قدیم است).
     */
    const val RENAME_AUTO_TITLE_CATEGORY = "UPDATE transactions SET title = :name WHERE categoryId = :id AND hasManualDescription = 0 " +
        "AND (isCompound IS NULL OR isCompound = 0) AND type IN ('income', 'expense') AND title = category"

    /** عنوان خودکار انتقال ساده = «انتقال به » + نام مقصد؛ پیش از هم‌گام کردن `destinationAccount`. */
    const val RENAME_AUTO_TITLE_TRANSFER = "UPDATE transactions SET title = '$TRANSFER_TITLE_PREFIX' || :name WHERE destinationAccountId = :id " +
        "AND hasManualDescription = 0 AND (isCompound IS NULL OR isCompound = 0) AND type = 'transfer' " +
        "AND title = '$TRANSFER_TITLE_PREFIX' || destinationAccount"

    /** عنوان و برچسب‌های خودکار سند مرکب با هم. */
    const val SET_COMPOUND_LABELS_AND_TITLE =
        "UPDATE transactions SET account = :account, destinationAccount = :destinationAccount, title = :title WHERE rowId = :rowId"

    // ── B156: نام‌های سرفصل بیرون از اسناد ──

    const val SLOT_BUDGET_CATEGORY = "budgets.categoryId"
    const val SLOT_RECURRING_CATEGORY = "recurring_rules.categoryId"
    const val SLOT_RECURRING_FROM = "recurring_rules.fromAccountId"
    const val SLOT_RECURRING_TO = "recurring_rules.toAccountId"
    const val SLOT_SHORTCUT_FROM = "shortcuts.fromAccountId"
    const val SLOT_SHORTCUT_TO = "shortcuts.toAccountId"
    const val SLOT_LOAN_DESTINATION = "loans.destinationAccountId"
    const val SLOT_LOAN_DOWN_PAYMENT = "loans.downPaymentAccountId"
    const val SLOT_LOAN_LOTTERY = "loans.lotteryReceivedAccountId"
    const val SLOT_LOAN_UPFRONT_FEE = "loans.upfrontFeeAccountId"
    const val SLOT_INSTALLMENT_PAID_FROM = "installments.paidFromAccountId"

    /**
     * همهٔ نام‌های سرفصل بیرون از اسناد با شناسه‌شان: `slot` نام ستون شناسه (`جدول.ستون`)، `type` نوع سندی که از سطر ساخته می‌شود
     * (برای ترجیح گروه نام تکراری؛ بودجه همیشه هزینه).
     */
    const val SIDE_LINKS =
        "SELECT rowId, '$SLOT_BUDGET_CATEGORY' AS slot, 'expense' AS type, category AS name, categoryId AS id FROM budgets " +
            "UNION ALL SELECT rowId, '$SLOT_RECURRING_CATEGORY', type, category, categoryId FROM recurring_rules " +
            "UNION ALL SELECT rowId, '$SLOT_RECURRING_FROM', type, fromAccount, fromAccountId FROM recurring_rules " +
            "UNION ALL SELECT rowId, '$SLOT_RECURRING_TO', type, toAccount, toAccountId FROM recurring_rules " +
            "UNION ALL SELECT rowId, '$SLOT_SHORTCUT_FROM', type, fromAccount, fromAccountId FROM shortcuts " +
            "UNION ALL SELECT rowId, '$SLOT_SHORTCUT_TO', type, toAccount, toAccountId FROM shortcuts " +
            "UNION ALL SELECT rowId, '$SLOT_LOAN_DESTINATION', NULL, destinationAccount, destinationAccountId FROM loans " +
            "UNION ALL SELECT rowId, '$SLOT_LOAN_DOWN_PAYMENT', NULL, downPaymentAccount, downPaymentAccountId FROM loans " +
            "UNION ALL SELECT rowId, '$SLOT_LOAN_LOTTERY', NULL, lotteryReceivedAccount, lotteryReceivedAccountId FROM loans " +
            "UNION ALL SELECT rowId, '$SLOT_LOAN_UPFRONT_FEE', NULL, upfrontFeeAccount, upfrontFeeAccountId FROM loans " +
            "UNION ALL SELECT rowId, '$SLOT_INSTALLMENT_PAID_FROM', NULL, paidFromAccount, paidFromAccountId FROM installments"

    const val SET_BUDGET_CATEGORY = "UPDATE budgets SET categoryId = :id WHERE rowId = :rowId"
    const val SET_RECURRING_CATEGORY = "UPDATE recurring_rules SET categoryId = :id WHERE rowId = :rowId"
    const val SET_RECURRING_FROM = "UPDATE recurring_rules SET fromAccountId = :id WHERE rowId = :rowId"
    const val SET_RECURRING_TO = "UPDATE recurring_rules SET toAccountId = :id WHERE rowId = :rowId"
    const val SET_SHORTCUT_FROM = "UPDATE shortcuts SET fromAccountId = :id WHERE rowId = :rowId"
    const val SET_SHORTCUT_TO = "UPDATE shortcuts SET toAccountId = :id WHERE rowId = :rowId"
    const val SET_LOAN_DESTINATION = "UPDATE loans SET destinationAccountId = :id WHERE rowId = :rowId"
    const val SET_LOAN_DOWN_PAYMENT = "UPDATE loans SET downPaymentAccountId = :id WHERE rowId = :rowId"
    const val SET_LOAN_LOTTERY = "UPDATE loans SET lotteryReceivedAccountId = :id WHERE rowId = :rowId"
    const val SET_LOAN_UPFRONT_FEE = "UPDATE loans SET upfrontFeeAccountId = :id WHERE rowId = :rowId"
    const val SET_INSTALLMENT_PAID_FROM = "UPDATE installments SET paidFromAccountId = :id WHERE rowId = :rowId"

    /** متن به‌روزرسانی شناسهٔ هر `slot` (برای مهاجرت خام با پارامترهای جایگاهی `?` به همان ترتیب `:id`، `:rowId`). */
    val SIDE_SET_BY_SLOT: Map<String, String> = mapOf(
        SLOT_BUDGET_CATEGORY to SET_BUDGET_CATEGORY,
        SLOT_RECURRING_CATEGORY to SET_RECURRING_CATEGORY,
        SLOT_RECURRING_FROM to SET_RECURRING_FROM,
        SLOT_RECURRING_TO to SET_RECURRING_TO,
        SLOT_SHORTCUT_FROM to SET_SHORTCUT_FROM,
        SLOT_SHORTCUT_TO to SET_SHORTCUT_TO,
        SLOT_LOAN_DESTINATION to SET_LOAN_DESTINATION,
        SLOT_LOAN_DOWN_PAYMENT to SET_LOAN_DOWN_PAYMENT,
        SLOT_LOAN_LOTTERY to SET_LOAN_LOTTERY,
        SLOT_LOAN_UPFRONT_FEE to SET_LOAN_UPFRONT_FEE,
        SLOT_INSTALLMENT_PAID_FROM to SET_INSTALLMENT_PAID_FROM,
    )

    /** همان متن با پارامترهای جایگاهی. */
    fun positional(sql: String): String = sql.replace(Regex(":[A-Za-z]+"), "?")

    /** هم‌گام کردن نام هر ستون با **شناسه** پس از تغییر نام سرفصل (یک دستور برای هر جدول). */
    const val RENAME_BUDGETS = "UPDATE budgets SET category = :name WHERE categoryId = :id"
    const val RENAME_RECURRING = "UPDATE recurring_rules SET " +
        "category = CASE WHEN categoryId = :id THEN :name ELSE category END, " +
        "fromAccount = CASE WHEN fromAccountId = :id THEN :name ELSE fromAccount END, " +
        "toAccount = CASE WHEN toAccountId = :id THEN :name ELSE toAccount END " +
        "WHERE categoryId = :id OR fromAccountId = :id OR toAccountId = :id"
    const val RENAME_SHORTCUTS = "UPDATE shortcuts SET " +
        "fromAccount = CASE WHEN fromAccountId = :id THEN :name ELSE fromAccount END, " +
        "toAccount = CASE WHEN toAccountId = :id THEN :name ELSE toAccount END " +
        "WHERE fromAccountId = :id OR toAccountId = :id"
    const val RENAME_LOANS = "UPDATE loans SET " +
        "destinationAccount = CASE WHEN destinationAccountId = :id THEN :name ELSE destinationAccount END, " +
        "downPaymentAccount = CASE WHEN downPaymentAccountId = :id THEN :name ELSE downPaymentAccount END, " +
        "lotteryReceivedAccount = CASE WHEN lotteryReceivedAccountId = :id THEN :name ELSE lotteryReceivedAccount END, " +
        "upfrontFeeAccount = CASE WHEN upfrontFeeAccountId = :id THEN :name ELSE upfrontFeeAccount END " +
        "WHERE destinationAccountId = :id OR downPaymentAccountId = :id OR lotteryReceivedAccountId = :id OR upfrontFeeAccountId = :id"
    const val RENAME_INSTALLMENTS = "UPDATE installments SET paidFromAccount = :name WHERE paidFromAccountId = :id"

    /** اسناد بایگانی سال‌های بسته (JSON قالب WebView) با شناسه‌هایشان. */
    const val ARCHIVES = "SELECT rowId, archivedTransactionsJson AS transactionsJson, archivedAccountLinksJson AS linksJson FROM fiscal_years " +
        "WHERE archivedTransactionsJson IS NOT NULL"
    const val SET_ARCHIVE_LINKS = "UPDATE fiscal_years SET archivedAccountLinksJson = :linksJson WHERE rowId = :rowId"
    const val SET_ARCHIVE = "UPDATE fiscal_years SET archivedTransactionsJson = :transactionsJson, archivedAccountLinksJson = :linksJson " +
        "WHERE rowId = :rowId"

    /** نوشتن شناسه‌های یک سند (پارامترهای جایگاهی برای مهاجرت خام). */
    const val SET_DOCUMENT_POSITIONAL =
        "UPDATE transactions SET accountId = ?, destinationAccountId = ?, categoryId = ?, feeAccountId = ?, checkLinkedBankId = ? WHERE rowId = ?"

    /** نوشتن شناسهٔ یک قلم (پارامترهای جایگاهی برای مهاجرت خام). */
    const val SET_LEG_POSITIONAL = "UPDATE transaction_legs SET accountId = ? WHERE rowId = ?"
}
