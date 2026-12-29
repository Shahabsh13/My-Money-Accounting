package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * یک ردیف سند مرکب (قلم `compoundSources` یا `compoundDestinations` نسخهٔ WebView) به‌صورت سطر جدا.
 *
 * [transactionId] به `transactions.rowId` اشاره می‌کند؛ [side] یکی از [SIDE_SOURCE]/[SIDE_DESTINATION] است و
 * [position] ترتیب قلم در آرایهٔ اصلی. نام حساب در [account] است (همان رشته‌ای که JS نوشته) و کلیدهای
 * ناشناختهٔ قلم در [extraJson] می‌مانند تا بازسازی JSON بی‌اتلاف باشد.
 */
@Entity(
    tableName = "transaction_legs",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["rowId"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("transactionId"), Index("account"), Index(value = ["transactionId", "side", "position"]), Index("accountId")],
)
data class TransactionLegEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val transactionId: Long,
    val side: String,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val account: String?,
    val amount: Long?,
    val description: String?,
    val extraJson: String?,
    /** B155 (نسخهٔ ۲ پایگاه): شناسهٔ پایدار سرفصل [account]؛ null = پیوند ندارد (رفتار با نام). */
    val accountId: String? = null,
) {
    companion object {
        /** قلم آرایهٔ `compoundSources`. */
        const val SIDE_SOURCE = "source"

        /** قلم آرایهٔ `compoundDestinations`. */
        const val SIDE_DESTINATION = "destination"
    }
}
