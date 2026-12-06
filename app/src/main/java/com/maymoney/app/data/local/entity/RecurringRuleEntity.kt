package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.RecurringRule]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "recurring_rules", indices = [Index("position"), Index("jsId"), Index("nextDueDate")])
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val title: String?,
    val type: String?,
    val amount: Long?,
    val category: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val project: String?,
    val frequency: String?,
    val intervalValue: Long?,
    val dayOfMonth: Long?,
    val startDate: String?,
    val endDate: String?,
    val nextDueDate: String?,
    val lastExecutionDate: String?,
    val totalExecutions: Long?,
    val maxExecutions: Long?,
    val autoCreate: Boolean?,
    val remindDaysBefore: Long?,
    val status: String?,
    val description: String?,
    val createdAt: String?,
    val extraJson: String?,
)
