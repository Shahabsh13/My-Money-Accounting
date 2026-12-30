package com.maymoney.app.data.local.query

/**
 * متن کوئری‌های تجمیعی دفترکل. هم `LedgerDao` (Room) و هم آزمون JVM روی SQLite واقعی همین ثابت‌ها را اجرا
 * می‌کنند، پس SQL آزمون‌شده همان SQL تولید است. فقط امکانات SQLite 3.9 (اندروید 7) به کار رفته است.
 *
 * دسته‌بندی سندها:
 * - ساده: `isCompound` نه true؛
 * - مرکب منظم: `isCompound = 1` و ردیف‌ها در `transaction_legs` (ستون‌های JSON خالی)؛
 * - مرکب نامنظم: `isCompound = 1` با ستون JSON پر (آرایهٔ دارای null/غیرشیء)؛ تک‌به‌تک خوانده می‌شود.
 *
 * `group_concat` با جداکنندهٔ `char(31)` نام خام ردیف‌ها را کنار هم می‌گذارد؛ ترتیبش مهم نیست چون امضای
 * متفاوتِ یک مجموعه فقط سطل جدا می‌سازد و جمع را عوض نمی‌کند.
 *
 * **B156:** ستون‌های شناسهٔ پیوند سرفصل (B155) هم در امضای سطل‌ها می‌آیند تا قواعد سند را با شناسه به سرفصل ببندند (نام فقط وقتی
 * شناسه null است). `legAccountIds` جفت «نام char(30) شناسه» هر قلم را با `char(31)` کنار هم می‌گذارد تا ترتیب نام و شناسه یکی باشد.
 */
object LedgerSql {
    const val SIMPLE = "(isCompound IS NULL OR isCompound = 0)"
    const val REGULAR_COMPOUND = "(t.isCompound = 1 AND t.compoundSourcesJson IS NULL AND t.compoundDestinationsJson IS NULL)"
    const val IRREGULAR_COMPOUND = "(isCompound = 1 AND (compoundSourcesJson IS NOT NULL OR compoundDestinationsJson IS NOT NULL))"
    const val NOT_IRREGULAR = "(isCompound IS NULL OR isCompound = 0 OR (compoundSourcesJson IS NULL AND compoundDestinationsJson IS NULL))"

    /** جداکنندهٔ نام حساب‌ها در `legAccounts`. */
    const val LEG_SEPARATOR = '\u001F'

    /** B156: جداکنندهٔ نام و شناسهٔ هر قلم در `legAccountIds`. */
    const val LEG_ID_SEPARATOR = '\u001E'

    const val BALANCE_BUCKETS = "SELECT account, category, destinationAccount, feeAccount, type, method, hasCheck, checkStatus, " +
        "checkLinkedBank, checkDebtCanceled, accountId, categoryId, destinationAccountId, feeAccountId, checkLinkedBankId, " +
        "CASE WHEN isReversal = 1 THEN 1 ELSE 0 END AS reversalFlag, " +
        "SUM(amount) AS amountSum, SUM(CASE WHEN amount IS NULL THEN 1 ELSE 0 END) AS missingAmountCount, " +
        "SUM(CASE WHEN feeAmount > 0 THEN feeAmount ELSE 0 END) AS feeSum, COUNT(*) AS documentCount " +
        "FROM transactions WHERE " + SIMPLE + " " +
        "GROUP BY account, category, destinationAccount, feeAccount, type, method, hasCheck, checkStatus, checkLinkedBank, " +
        "checkDebtCanceled, accountId, categoryId, destinationAccountId, feeAccountId, checkLinkedBankId, " +
        "CASE WHEN isReversal = 1 THEN 1 ELSE 0 END, CASE WHEN feeAmount > 0 THEN 1 ELSE 0 END"

    const val BALANCE_LEG_SUMS = "SELECT l.account AS account, l.accountId AS accountId, l.side AS side, " +
        "CASE WHEN t.isReversal = 1 THEN 1 ELSE 0 END AS reversalFlag, SUM(l.amount) AS amountSum, " +
        "SUM(CASE WHEN l.amount IS NULL THEN 1 ELSE 0 END) AS missingAmountCount, NULL AS date, 0 AS hasCheck, " +
        "NULL AS checkStatus, NULL AS checkDebtCanceled " +
        "FROM transaction_legs l INNER JOIN transactions t ON t.rowId = l.transactionId WHERE " + REGULAR_COMPOUND + " " +
        "GROUP BY l.account, l.accountId, l.side, CASE WHEN t.isReversal = 1 THEN 1 ELSE 0 END"

    const val COMPOUND_SIGNATURES = "SELECT legAccounts, legAccountIds, reversalFlag, feeAccountRef, feeAccountRefId, " +
        "SUM(positiveFee) AS positiveFeeSum, COUNT(*) AS documentCount FROM (SELECT CASE WHEN t.isReversal = 1 THEN 1 ELSE 0 END AS reversalFlag, " +
        "COALESCE(NULLIF(t.feeAccount, ''), NULLIF(t.account, ''), '') AS feeAccountRef, " +
        "CASE WHEN NULLIF(t.feeAccount, '') IS NOT NULL THEN t.feeAccountId WHEN NULLIF(t.account, '') IS NOT NULL THEN t.accountId " +
        "ELSE NULL END AS feeAccountRefId, " +
        "CASE WHEN t.feeAmount > 0 THEN t.feeAmount ELSE 0 END AS positiveFee, " +
        "CASE WHEN t.feeAmount > 0 THEN 1 ELSE 0 END AS feeFlag, " +
        "(SELECT group_concat(l.account, char(31)) FROM transaction_legs l WHERE l.transactionId = t.rowId) AS legAccounts, " +
        "(SELECT group_concat(COALESCE(l.account, '') || char(30) || COALESCE(l.accountId, ''), char(31)) FROM transaction_legs l " +
        "WHERE l.transactionId = t.rowId) AS legAccountIds " +
        "FROM transactions t WHERE " + REGULAR_COMPOUND + ") " +
        "GROUP BY legAccounts, legAccountIds, reversalFlag, feeAccountRef, feeAccountRefId, feeFlag"

    private const val SPLIT_SELECT = "SELECT date, type, category, categoryId, CASE WHEN isCompound = 1 THEN 1 ELSE 0 END AS compoundFlag, " +
        "CASE WHEN isReversal = 1 THEN 1 ELSE 0 END AS reversalFlag, hasCheck, checkStatus, checkDebtCanceled, " +
        "CASE WHEN isRefundReceipt = 1 THEN 1 ELSE 0 END AS refundFlag, refundCategoryGroup, reversalOfDocNumber, " +
        "reversalOfDocNumberIsNumber, SUM(amount) AS amountSum, SUM(CASE WHEN amount IS NULL THEN 1 ELSE 0 END) AS missingAmountCount, " +
        "SUM(COALESCE(feeAmount, 0)) AS feeSum, COUNT(*) AS documentCount FROM transactions WHERE " + NOT_IRREGULAR

    private const val SPLIT_GROUP = " GROUP BY date, type, category, categoryId, CASE WHEN isCompound = 1 THEN 1 ELSE 0 END, " +
        "CASE WHEN isReversal = 1 THEN 1 ELSE 0 END, hasCheck, checkStatus, checkDebtCanceled, " +
        "CASE WHEN isRefundReceipt = 1 THEN 1 ELSE 0 END, refundCategoryGroup, reversalOfDocNumber, reversalOfDocNumberIsNumber, " +
        "CASE WHEN feeAmount > 0 THEN 1 ELSE 0 END"

    const val SPLIT_BUCKETS = SPLIT_SELECT + SPLIT_GROUP
    const val SPLIT_BUCKETS_BETWEEN = SPLIT_SELECT + " AND date BETWEEN :fromDate AND :toDate" + SPLIT_GROUP

    private const val SPLIT_LEG_SELECT = "SELECT t.date AS date, l.side AS side, l.account AS account, l.accountId AS accountId, " +
        "CASE WHEN t.isReversal = 1 THEN 1 ELSE 0 END AS reversalFlag, SUM(l.amount) AS amountSum, " +
        "SUM(CASE WHEN l.amount IS NULL THEN 1 ELSE 0 END) AS missingAmountCount, t.hasCheck AS hasCheck, " +
        "t.checkStatus AS checkStatus, t.checkDebtCanceled AS checkDebtCanceled " +
        "FROM transaction_legs l INNER JOIN transactions t ON t.rowId = l.transactionId WHERE " + REGULAR_COMPOUND

    private const val SPLIT_LEG_GROUP = " GROUP BY t.date, l.side, l.account, l.accountId, CASE WHEN t.isReversal = 1 THEN 1 ELSE 0 END, " +
        "t.hasCheck, t.checkStatus, t.checkDebtCanceled"

    const val SPLIT_LEG_SUMS = SPLIT_LEG_SELECT + SPLIT_LEG_GROUP
    const val SPLIT_LEG_SUMS_BETWEEN = SPLIT_LEG_SELECT + " AND t.date BETWEEN :fromDate AND :toDate" + SPLIT_LEG_GROUP

    const val IRREGULAR_DOCUMENTS = "SELECT * FROM transactions WHERE " + IRREGULAR_COMPOUND + " ORDER BY position"
    const val IRREGULAR_DOCUMENTS_BETWEEN = "SELECT * FROM transactions WHERE " + IRREGULAR_COMPOUND +
        " AND date BETWEEN :fromDate AND :toDate ORDER BY position"

    const val REFERENCED_NAMES = "SELECT account AS name FROM transactions WHERE account IS NOT NULL " +
        "UNION SELECT category FROM transactions WHERE category IS NOT NULL " +
        "UNION SELECT destinationAccount FROM transactions WHERE destinationAccount IS NOT NULL " +
        "UNION SELECT feeAccount FROM transactions WHERE feeAccount IS NOT NULL " +
        "UNION SELECT checkLinkedBank FROM transactions WHERE checkLinkedBank IS NOT NULL " +
        "UNION SELECT account FROM transaction_legs WHERE account IS NOT NULL"

    const val DOCUMENTS_REFERENCING = "SELECT * FROM transactions WHERE account IN (:names) OR category IN (:names) " +
        "OR destinationAccount IN (:names) OR feeAccount IN (:names) OR checkLinkedBank IN (:names) " +
        "OR rowId IN (SELECT transactionId FROM transaction_legs WHERE account IN (:names)) ORDER BY position"

    const val CHECK_DOCUMENTS = "SELECT * FROM transactions WHERE method = 'check' AND hasCheck = 1 ORDER BY position"
    const val POSITIVE_FEE_DOCUMENTS = "SELECT * FROM transactions WHERE feeAmount > 0 ORDER BY position"

    const val LEGS_FOR = "SELECT * FROM transaction_legs WHERE transactionId IN (:transactionIds) ORDER BY transactionId, side, position"

    const val REFUND_SOURCE_CATEGORY = "SELECT category FROM transactions WHERE (isReversal IS NULL OR isReversal = 0) " +
        "AND type = 'expense' AND COALESCE(documentNumber, jsId) = :documentNumber ORDER BY position LIMIT 1"
}
