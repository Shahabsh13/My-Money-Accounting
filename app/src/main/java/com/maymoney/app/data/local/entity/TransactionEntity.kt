package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Transaction]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
/**
 * ردیف‌های سند مرکب (`compoundSources`/`compoundDestinations`) در جدول جدای `transaction_legs` نگه داشته
 * می‌شوند و ستون‌های `compound...Json` فقط وقتی پر می‌شوند که مقدار قابل تفکیک نبود (مثلاً آرایه‌ای که قلم
 * غیرشیء دارد)؛ `compound...LegCount` غیر null یعنی آرایه به تعداد آن ردیف در جدول ردیف‌ها تفکیک شده است.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index("position"),
        Index("jsId"),
        Index("date"),
        Index("account"),
        Index("destinationAccount"),
        Index("type"),
        Index(value = ["type", "date"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val documentNumber: String?,
    val documentNumberIsNumber: Boolean?,
    val title: String?,
    val category: String?,
    val amount: Long?,
    val date: String?,
    val time: String?,
    val type: String?,
    val method: String?,
    val account: String?,
    val destinationAccount: String?,
    val project: String?,
    val familyMember: String?,
    val notes: String?,
    val description: String?,
    val hasManualDescription: Boolean?,
    val attachment: String?,
    val isCompound: Boolean?,
    val compoundSourcesJson: String?,
    val compoundDestinationsJson: String?,
    /** تعداد ردیف‌های مبدأ در `transaction_legs`؛ null یعنی ردیف تفکیک‌شده‌ای نیست. */
    val compoundSourcesLegCount: Int?,
    /** تعداد ردیف‌های مقصد در `transaction_legs`؛ null یعنی ردیف تفکیک‌شده‌ای نیست. */
    val compoundDestinationsLegCount: Int?,
    val isReversal: Boolean?,
    val reversalOfDocNumber: String?,
    val reversalOfDocNumberIsNumber: Boolean?,
    val reversedByDocNumber: String?,
    val reversedByDocNumberIsNumber: Boolean?,
    val feeAmount: Long?,
    val feeAccount: String?,
    val isRefundReceipt: Boolean?,
    val refundCategoryGroup: String?,
    /** true یعنی کلید `check` یک شیء بوده است. */
    val hasCheck: Boolean,
    val checkNumber: String?,
    val checkSayadiId: String?,
    val checkDueDate: String?,
    val checkBank: String?,
    val checkLinkedBank: String?,
    val checkStatus: String?,
    val checkDebtCanceled: Boolean?,
    val checkExtraJson: String?,
    val extraJson: String?,
)
