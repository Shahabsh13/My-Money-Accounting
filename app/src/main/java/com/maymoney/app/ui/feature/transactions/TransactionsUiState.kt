package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.LinkedCancelDialog
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.TransactionListFilter

/**
 * وضعیت صفحهٔ تراکنش‌ها: زبانهٔ فعال، متن جست‌وجو، «N سند مالی ثبت‌شده در سیستم» و نشان «اصلاحی».
 * ردیف‌ها جدا و صفحه‌بندی‌شده در [TransactionsViewModel.rows] هستند.
 */
data class TransactionsUiState(
    val filter: TransactionListFilter = TransactionListFilter.All,
    val query: String = "",
    val countText: String = "",
    val reversalCount: String? = null,
    val errorMessage: String? = null,
    /** مقدار خام `hesabno:theme` (فقط "light" روشن است). */
    val themeRaw: String? = null,
    /** فاز C (C-1b): ترتیب سند کارت بازشده (`g`) و جزئیات آن. */
    val expanded: Int? = null,
    val card: TransactionCardUi? = null,
    /** درخواست نمایان کردن کارت (`H`): اندیس ردیف در `LazyColumn` و شمارهٔ درخواست. */
    val scrollIndex: Int? = null,
    val scrollRequest: Int = 0,
    /** پنجره‌ها: حذف فهرست، لغو سند وابسته (+ خطای آن)، قفل 201. */
    val deleteDialog: TransactionListDeleteUi? = null,
    val cancelDialog: LinkedCancelDialog? = null,
    val cancelPosition: Int? = null,
    val cancelError: String? = null,
    val notice: LinkedDocumentNotice? = null,
    /** پیام کوتاه تازه (پیش‌نمایش آن را برمی‌دارد و روی صفحهٔ فعلی نشان می‌دهد). */
    val toast: TransactionToastUi? = null,
    /** دکمه‌هایی که تا برش خودشان کاری نمی‌کنند (C-2: اصلاحی/برگشت وجه، پیوست؛ C-4: وضعیت چک). */
    val unwired: List<String> = emptyList(),
    val busy: Boolean = false,
    /** فاز C (C-2): پنجرهٔ «ویرایش مبلغ برگشت وجه» (132)؛ null یعنی بسته. */
    val receiptDialog: RefundReceiptDialogUi? = null,
    /** فاز C (C-1c): شمار گروه‌های فیلتر اعمال‌شده (`he`)؛ بیش از صفر دکمهٔ کهربایی و نوار بنفش. */
    val filterCount: Int = 0,
    /** متن نوار «N فیلتر روی لیست اسناد اعمال شده است» (null یعنی بی‌فیلتر). */
    val filterBanner: String? = null,
    /** «فیلتر تراکنش» باز (برگه یا نمای پیشرفته)؛ null یعنی بسته. */
    val filterPanel: TransactionFilterPanelUi? = null,
)
