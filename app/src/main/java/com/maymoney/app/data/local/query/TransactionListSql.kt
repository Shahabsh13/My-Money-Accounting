package com.maymoney.app.data.local.query

/**
 * متن SQL جست‌وجوی فهرست تراکنش‌ها، معادل شرط `f` در `067-inline.js`: `includes` روی متن کوچک‌شده با `LIKE`
 * (در SQLite برای حروف ASCII بی‌حساس به بزرگی، مثل `toLowerCase`؛ حروف فارسی بزرگ/کوچک ندارند).
 * `documentNumber || id` مثل JS: شمارهٔ سند تهی، رشتهٔ خالی یا عدد صفر ⇒ شناسه. شماره و شناسهٔ صیادی چک مثل `St`
 * پیش از مقایسه ارقام فارسی/عربی را لاتین می‌کنند. `:num` همان `qNum` است و تطبیق مبلغ فقط وقتی `qNum` ناخالی و تمام‌رقم
 * است. اصلاح Native (گذر ناسازگاری‌ها): در WebView `qNum` خالی (جست‌وجوی فقط-نشانه مثل `/` یا `,`) با `includes("")`
 * شمارهٔ **همهٔ** اسناد را می‌پذیرد و کل دفتر نشان داده می‌شود؛ Native شمارهٔ سند را با `qNum` خالی تطبیق نمی‌دهد، پس فقط
 * اسنادی می‌آیند که متنشان آن نشانه را دارد.
 */
object TransactionListSql {
    /** ستون‌های سبک همهٔ اسناد ([TransactionListKeyRow]) به ترتیب اصلی. */
    const val LIST_KEYS =
        "SELECT position, jsId, jsIdIsNumber, documentNumber, documentNumberIsNumber, date, time, type, amount, feeAmount, " +
            "method, isReversal, hasCheck, checkStatus, checkDebtCanceled FROM transactions ORDER BY position"

    /** فاز C (C-1c): ستون‌های فیلتر پیشرفته ([TransactionFilterRow]) به ترتیب اصلی. */
    const val FILTER_FIELDS =
        "SELECT position, type, method, hasCheck, account, destinationAccount, category, date, amount, title, description, project, " +
            "familyMember, attachment, extraJson FROM transactions ORDER BY position"

    private const val DOC_KEY =
        "(CASE WHEN documentNumber IS NULL OR documentNumber = '' OR (documentNumberIsNumber = 1 AND documentNumber = '0') " +
            "THEN jsId ELSE documentNumber END)"

    private const val NUM_IS_DIGITS = "(:num <> '' AND :num NOT GLOB '*[^0-9]*')"

    private const val CHECK_NUMBER =
        "REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(" +
            "REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(checkNumber, " +
            "'۰','0'),'۱','1'),'۲','2'),'۳','3'),'۴','4'),'۵','5'),'۶','6'),'۷','7'),'۸','8'),'۹','9'), " +
            "'٠','0'),'١','1'),'٢','2'),'٣','3'),'٤','4'),'٥','5'),'٦','6'),'٧','7'),'٨','8'),'٩','9')"

    private const val CHECK_SAYADI =
        "REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(" +
            "REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(checkSayadiId, " +
            "'۰','0'),'۱','1'),'۲','2'),'۳','3'),'۴','4'),'۵','5'),'۶','6'),'۷','7'),'۸','8'),'۹','9'), " +
            "'٠','0'),'١','1'),'٢','2'),'٣','3'),'٤','4'),'٥','5'),'٦','6'),'٧','7'),'٨','8'),'٩','9')"

    const val SEARCH =
        "SELECT position FROM transactions WHERE " +
            "title LIKE '%' || :raw || '%' ESCAPE '\\' OR description LIKE '%' || :raw || '%' ESCAPE '\\' OR " +
            "category LIKE '%' || :raw || '%' ESCAPE '\\' OR account LIKE '%' || :raw || '%' ESCAPE '\\' OR " +
            "destinationAccount LIKE '%' || :raw || '%' ESCAPE '\\' OR project LIKE '%' || :raw || '%' ESCAPE '\\' OR " +
            "familyMember LIKE '%' || :raw || '%' ESCAPE '\\' OR " +
            DOC_KEY + " LIKE '%' || :ascii || '%' ESCAPE '\\' OR " +
            "(:num <> '' AND " + DOC_KEY + " LIKE '%' || :num || '%' ESCAPE '\\') OR " +
            "(reversalOfDocNumber IS NOT NULL AND reversalOfDocNumber <> '' AND reversalOfDocNumber LIKE '%' || :ascii || '%' ESCAPE '\\') OR " +
            "(" + NUM_IS_DIGITS + " AND ((amount IS NOT NULL AND amount <> 0 AND CAST(amount AS TEXT) LIKE '%' || :num || '%') OR " +
            "CAST(COALESCE(amount, 0) / 10 AS TEXT) LIKE '%' || :num || '%')) OR " +
            "(hasCheck = 1 AND ((checkNumber IS NOT NULL AND checkNumber <> '' AND " + CHECK_NUMBER + " LIKE '%' || :ascii || '%' ESCAPE '\\') OR " +
            "(checkSayadiId IS NOT NULL AND checkSayadiId <> '' AND " + CHECK_SAYADI + " LIKE '%' || :ascii || '%' ESCAPE '\\') " +
            "OR (checkBank IS NOT NULL AND checkBank <> '' AND checkBank LIKE '%' || :raw || '%' ESCAPE '\\'))) " +
            "ORDER BY position"

    /** گریز `%`، `_` و `\` برای استفاده در الگوهای [SEARCH]. */
    fun escape(value: String): String = value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
