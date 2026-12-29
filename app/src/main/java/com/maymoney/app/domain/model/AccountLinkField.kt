package com.maymoney.app.domain.model

/**
 * فیلدهای سند که نام سرفصل نگه می‌دارند و از B155 شناسهٔ سرفصل هم کنارشان ذخیره می‌شود. گروه‌های ترجیحی هر فیلد (با نوع سند)
 * برای جدا کردن نام‌های تکراری میان گروه‌ها در [com.maymoney.app.domain.usecase.ledger.AccountLinkResolver] است.
 */
enum class AccountLinkField {
    /** `account` (کیف پول/حساب مبدأ). */
    ACCOUNT,

    /** `destinationAccount` (مقصد انتقال). */
    DESTINATION,

    /** `category` (سرفصل هزینه/درآمد یا طرف حساب). */
    CATEGORY,

    /** `feeAccount`. */
    FEE_ACCOUNT,

    /** `check.linkedBank`. */
    CHECK_LINKED_BANK,

    /** حساب قلم `compoundSources`. */
    SOURCE_LEG,

    /** حساب قلم `compoundDestinations`. */
    DESTINATION_LEG,
}
