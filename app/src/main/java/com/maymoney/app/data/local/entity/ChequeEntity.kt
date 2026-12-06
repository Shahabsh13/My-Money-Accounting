package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Cheque]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "cheques", indices = [Index("position"), Index("jsId"), Index("dueDate")])
data class ChequeEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val type: String?,
    val sayadNumber: String?,
    val checkNumber: String?,
    val person: String?,
    val issuer: String?,
    val bank: String?,
    val amount: Long?,
    val dueDate: String?,
    val status: String?,
    val extraJson: String?,
)
