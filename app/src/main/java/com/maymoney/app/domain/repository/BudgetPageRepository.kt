package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.LedgerDocument

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «بودجه‌بندی هوشمند» (۵k). هیچ متد نوشتنی ندارد. */
interface BudgetPageRepository {
    /** همهٔ بودجه‌ها به ترتیب اصلی `hesabno:budgets`. */
    suspend fun getBudgets(): List<BudgetRecord>

    /** اسنادی که تاریخشان با [monthPrefix] (`yyyy/MM`) شروع می‌شود، به ترتیب اصلی؛ هرگز کل اسناد. */
    suspend fun getMonthDocuments(monthPrefix: String): List<LedgerDocument>
}
