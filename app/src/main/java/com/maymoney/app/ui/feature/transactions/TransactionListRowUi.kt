package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionListIcon

/** یک ردیف فهرست صفحه‌بندی‌شدهٔ تراکنش‌ها: سرتیتر روز یا کارت سند. */
sealed interface TransactionListRowUi {
    /** کلید پایدار برای `LazyColumn`. */
    val key: String

    /** سرتیتر روز (اسکریپت 207): تاریخ نسبی، خط و گردش خالص. */
    data class Day(val date: String, val label: String, val balanceText: String) : TransactionListRowUi {
        override val key: String get() = "day:$date"
    }

    /** کارت بستهٔ یک سند. */
    data class Item(
        val position: Int,
        val title: String,
        val struck: Boolean,
        val kind: RecentKind,
        val amountText: String,
        val fee: Boolean,
        val compound: Boolean,
        val reversalText: String?,
        val correctedNumber: String?,
        val checkText: String?,
        val icon: TransactionListIcon,
        /** B192 (N17): چیپ‌های پروژه و عضو خانوادهٔ ردیف بسته (مثل `hesabno-tx-project-chip`/`-family-chip` WebView). */
        val project: String? = null,
        val family: String? = null,
    ) : TransactionListRowUi {
        /** UI-M4: آیا خط برچسب‌های زیر عنوان (سند مرکب، کارمزد، چک، عطف/اصلاح، پروژه، عضو) چیزی دارد. */
        val hasTags: Boolean
            get() = compound || fee || checkText != null || reversalText != null || correctedNumber != null || project != null || family != null

        override val key: String get() = "tx:$position"
    }
}
