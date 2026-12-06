package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.BankSms]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "bank_sms", indices = [Index("position"), Index("jsId"), Index("date")])
data class BankSmsEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val rawText: String?,
    val type: String?,
    val amount: Long?,
    val bankName: String?,
    val balance: Long?,
    val accountNumber: String?,
    val description: String?,
    val receivedAt: String?,
    val date: String?,
    val isRegistered: Boolean?,
    val registeredDocNumber: String?,
    val registeredDocNumberIsNumber: Boolean?,
    val extraJson: String?,
)
