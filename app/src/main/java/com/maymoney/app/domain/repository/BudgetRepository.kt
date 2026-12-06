package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Budget

/** مخزن [Budget]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface BudgetRepository : ListRepository<Budget> {}
