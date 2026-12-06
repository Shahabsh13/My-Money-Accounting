package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Installment]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "installments", indices = [Index("position"), Index(value = ["loanId", "dueDate"]), Index("dueDate")])
data class InstallmentEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val loanId: String?,
    val loanIdIsNumber: Boolean?,
    val loanName: String?,
    val loanType: String?,
    val installmentNumber: Long?,
    val totalInstallments: Long?,
    val amount: Long?,
    val dueDate: String?,
    val status: String?,
    val paidDate: String?,
    val paidFromAccount: String?,
    val transactionId: String?,
    val transactionIdIsNumber: Boolean?,
    val notes: String?,
    val extraJson: String?,
)
