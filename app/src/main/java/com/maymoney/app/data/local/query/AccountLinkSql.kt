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

    /** نوشتن شناسه‌های یک سند (پارامترهای جایگاهی برای مهاجرت خام). */
    const val SET_DOCUMENT_POSITIONAL =
        "UPDATE transactions SET accountId = ?, destinationAccountId = ?, categoryId = ?, feeAccountId = ?, checkLinkedBankId = ? WHERE rowId = ?"

    /** نوشتن شناسهٔ یک قلم (پارامترهای جایگاهی برای مهاجرت خام). */
    const val SET_LEG_POSITIONAL = "UPDATE transaction_legs SET accountId = ? WHERE rowId = ?"
}
