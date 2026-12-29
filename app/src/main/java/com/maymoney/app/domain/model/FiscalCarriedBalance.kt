package com.maymoney.app.domain.model

/** `initialBalance` سرفصل [accountId] درست پس از بستن سال در Native (null یعنی کلید ننوشت؛ B129). */
data class FiscalCarriedBalance(val accountId: LegacyId?, val initialBalance: Long?)
