package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Loan]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "loans", indices = [Index("position"), Index("jsId")])
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val type: String?,
    val name: String?,
    val amount: Long?,
    val receiveDate: String?,
    val icon: String?,
    val alreadySpent: Boolean?,
    val destinationAccount: String?,
    val hasDownPayment: Boolean?,
    val downPaymentAmount: Long?,
    val downPaymentAccount: String?,
    val downPaymentDate: String?,
    val sellerOrProvider: String?,
    val isLotteryReceived: Boolean?,
    val lotteryReceivedDate: String?,
    val lotteryReceivedAccount: String?,
    val lotteryRoundNote: String?,
    val hasUpfrontFee: Boolean?,
    val upfrontFeeAmount: Long?,
    val upfrontFeeAccount: String?,
    val totalRepaymentAmount: Long?,
    val installmentsCount: Long?,
    val installmentAmount: Long?,
    val firstDueDate: String?,
    val periodInterval: Long?,
    val description: String?,
    val reminder: Boolean?,
    val reminderDaysBefore: Long?,
    val status: String?,
    val createdAt: String?,
    val extraJson: String?,
    /**
     * B156 (نسخهٔ ۳ پایگاه): شناسهٔ پایدار سرفصل (متن `id` آن در `hesabno:accounts_v5`) کنار نام سرفصل این سطر؛ نام کپی نمایشی/سازگاری با
     * قالب WebView است که با تغییر نام سرفصل **از راه شناسه** به‌روز می‌شود. null = پیوند ندارد (نام مبهم، سرفصل ناموجود یا متن آزاد) و
     * رفتار مثل پیش با نام است. هرگز در پشتیبان/خروجی JSON نوشته نمی‌شود.
     */
    val destinationAccountId: String? = null,
    val downPaymentAccountId: String? = null,
    val lotteryReceivedAccountId: String? = null,
    val upfrontFeeAccountId: String? = null,
)
