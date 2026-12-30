package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.FiscalYear]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "fiscal_years", indices = [Index("position"), Index("jsId")])
data class FiscalYearEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val title: String?,
    val startDate: String?,
    val endDate: String?,
    val isClosed: Boolean?,
    val status: String?,
    val previousFiscalYearId: String?,
    val previousFiscalYearIdIsNumber: Boolean?,
    val closedBy: String?,
    val closingDocNumber: String?,
    val closingDocNumberIsNumber: Boolean?,
    val summaryJson: String?,
    val archivedTransactionsJson: String?,
    val extraJson: String?,
    /**
     * B156 (نسخهٔ ۳ پایگاه): شناسه‌های سرفصل اسناد بایگانی [archivedTransactionsJson] (همان ترتیب؛ JSON داخلی Native، هرگز در پشتیبان)،
     * تا تغییر نام سرفصل نام‌های اسناد سال بسته را هم **از راه شناسه** به‌روز کند. null = هنوز پیوند نخورده یا بایگانی ندارد.
     */
    val archivedAccountLinksJson: String? = null,
)
