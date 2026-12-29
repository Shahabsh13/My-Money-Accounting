package com.maymoney.app.domain.model

/**
 * همهٔ آن‌چه بستن/بازگشایی سال مالی از پایگاه پیش‌نمایش می‌خواند (فاز C، C-9 بخش ۲): دوره‌ها به ترتیب اصلی، `hesabno:active_fiscal_year_id`،
 * سرفصل‌های `hesabno:accounts_v5` به ترتیب اصلی، همهٔ اسناد زنده (با ردیف‌های سند مرکب) و بایگانی هر دورهٔ بسته با کلید جای آن در
 * [periods]. [balances] مانده‌ی هر سرفصل (`Nr`) هم‌ترتیب با [accounts] روی همین اسناد و [explicitRoots] جای سرفصل‌های `parentId === null` صریح.
 */
data class FiscalCloseSnapshot(
    val periods: List<FiscalPeriodRecord>,
    val activeIdRaw: String?,
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val archives: Map<Int, FiscalYearArchive>,
    val balances: List<AccountBalance>,
    val explicitRoots: Set<Int>,
)
