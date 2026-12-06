package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Budget]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "budgets", indices = [Index("position"), Index("jsId")])
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val title: String?,
    val category: String?,
    val period: String?,
    val periodYear: Long?,
    val periodMonth: Long?,
    val periodLabel: String?,
    val limitAmount: Long?,
    val alertThresholdPercent: Long?,
    val rollover: Boolean?,
    val notes: String?,
    val status: String?,
    val createdAt: String?,
    val extraJson: String?,
)
