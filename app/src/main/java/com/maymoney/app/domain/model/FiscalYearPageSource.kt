package com.maymoney.app.domain.model

/**
 * دادهٔ خام فقط-خواندنی صفحهٔ «سال مالی و دوره‌ها» (بند ۶، کامپوننت `Lq`).
 *
 * @property periods سطرهای `fiscal_years` به ترتیب اصلی (بدون پیش‌فرض؛ پیش‌فرض `H4` را قواعد فقط در حافظه می‌سازند).
 * @property activeIdRaw `hesabno:active_fiscal_year_id`.
 * @property accounts سرفصل‌ها (`hesabno:accounts_v5`) به ترتیب اصلی.
 * @property balances مانده‌ی هر سرفصل (`Nr` = `ledger.balanceOf`) هم‌ترتیب با [accounts].
 * @property explicitRootPositions موقعیت سرفصل‌هایی که `parentId === null` صریح دارند.
 * @property documentCount تعداد کل اسناد (`a.length`).
 * @property today امروز تهران `yyyy/MM/dd` (`Rt`).
 * @property numberFormat `hesabno:numFormat || hesabno:number_format` (جداکنندهٔ ارقام `uk`).
 * @property bankLogos لوگوی بانک (069، `resolveBank`) برای هر نام سرفصل «بانک X» که در فهرست لوگوهای رسمی هست؛ کلید = X (بند ۶-۲).
 */
data class FiscalYearPageSource(
    val periods: List<FiscalPeriodRecord>,
    val activeIdRaw: String?,
    val accounts: List<Account>,
    val balances: List<AccountBalance>,
    val explicitRootPositions: Set<Int>,
    val documentCount: Int,
    val today: String,
    val numberFormat: String?,
    val bankLogos: Map<String, ByteArray> = emptyMap(),
)
