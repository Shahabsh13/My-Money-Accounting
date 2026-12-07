package com.maymoney.app.ui.feature.transactions

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListItem

/**
 * Paging 3 روی نمایهٔ تخت فهرست تراکنش‌ها: کلید = اندیس شروع در [entries]. هر صفحه فقط اسناد همان بازه را با
 * [loadItems] (یعنی `getByPositions`) کامل می‌خواند؛ سرتیترهای روز از خود نمایه ساخته می‌شوند. همیشه از ابتدا
 * بارگذاری و فقط به انتها اضافه می‌شود (بدون prepend)، تا ترتیب ثابت بماند.
 */
class TransactionListPagingSource(
    private val entries: List<TransactionListEntry>,
    private val loadItems: suspend (List<Int>) -> List<TransactionListItem>,
    private val toRow: (TransactionListEntry, TransactionListItem?) -> TransactionListRowUi?,
) : PagingSource<Int, TransactionListRowUi>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, TransactionListRowUi> {
        val from = (params.key ?: 0).coerceIn(0, entries.size)
        val to = minOf(entries.size, from + params.loadSize)
        return try {
            val slice = entries.subList(from, to)
            val positions = slice.filterIsInstance<TransactionListEntry.Item>().map { it.position }
            val items = loadItems(positions).associateBy { it.position }
            val rows = slice.mapNotNull { entry ->
                when (entry) {
                    is TransactionListEntry.Header -> toRow(entry, null)
                    is TransactionListEntry.Item -> items[entry.position]?.let { toRow(entry, it) }
                }
            }
            LoadResult.Page(data = rows, prevKey = null, nextKey = if (to >= entries.size) null else to)
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }

    /** بارگذاری دوباره همیشه از ابتدا. */
    override fun getRefreshKey(state: PagingState<Int, TransactionListRowUi>): Int? = null
}
