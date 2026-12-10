package com.maymoney.app.domain.model

/**
 * زبانهٔ وضعیت فهرست (اسکریپت 195): «در حال پرداخت» یا «تسویه شده». برای وام‌ها همان فیلتر `active`/`completed` و
 * برای خریدها همهٔ موارد بجز تسویه‌شده‌ها یا فقط تسویه‌شده‌ها.
 */
enum class LoanListFilter { ACTIVE, COMPLETED }
