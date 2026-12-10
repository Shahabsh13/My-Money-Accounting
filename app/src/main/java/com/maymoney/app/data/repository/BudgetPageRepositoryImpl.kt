package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.mapper.BudgetPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی جدول `budgets` و اسناد یک ماه برای صفحهٔ «بودجه‌بندی هوشمند» (۵k). هیچ متد نوشتنی صدا زده
 * نمی‌شود. اسناد ماه با `date BETWEEN 'yyyy/MM' AND 'yyyy/MM\uFFFF'` روی ایندکس `date` خوانده می‌شوند (هرگز کل جدول)؛
 * تاریخ با ارقام فارسی یا خط تیره (که JS با `St` نرمال می‌کند) این‌جا پیدا نمی‌شود — همان محدودیت گزارش‌ها (۵h).
 */
class BudgetPageRepositoryImpl(
    private val budgets: BudgetDao,
    private val transactions: TransactionRepository,
) : BudgetPageRepository {
    override suspend fun getBudgets(): List<BudgetRecord> =
        withContext(Dispatchers.IO) { budgets.getAll().map(BudgetPageMapper::record) }

    override suspend fun getMonthDocuments(monthPrefix: String): List<LedgerDocument> =
        withContext(Dispatchers.IO) {
            transactions.getBetweenDates(monthPrefix, monthPrefix + "\uFFFF").map(LedgerDocumentMapper::fromTransaction)
        }
}
