package com.maymoney.app.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * موجودیت‌های Room برای داده‌های ساختاریافتهٔ نسخهٔ WebView.
 *
 * قواعد مشترک (docs/native-kotlin-migration-audit.md):
 *  • هر آرایهٔ JS سطر به سطر با `position` (ترتیب اصلی) ذخیره می‌شود و کلید اصلی `rowId` خودکار است؛
 *    چون شناسه‌های JS ممکن است تکراری، خالی یا گاهی عدد و گاهی رشته باشند. `jsId` + `jsIdIsNumber`
 *    شناسهٔ اصلی را با نوعش نگه می‌دارند.
 *  • مبالغ Long (واحد همان واحدی که JS نوشته؛ پیش‌فرض ریال، و اگر کاربر «تومان» را با تبدیل انتخاب
 *    کرده باشد JS خودِ مبالغ را تقسیم بر ۱۰ ذخیره کرده است). تاریخ‌ها همان رشتهٔ شمسی `yyyy/MM/dd`.
 *  • هر کلید ناشناخته/قدیمی، null صریح یا مقدار با نوع غیرمنتظره در `extraJson` می‌ماند تا هیچ داده‌ای
 *    از دست نرود. آرایه/شیء‌های تودرتو در ستون‌های `...Json` به‌صورت JSON خام نگه‌داری می‌شوند.
 *  • این لایه هنوز به هیچ Activity یا UI وصل نیست و فایل دیتابیسش از SQLite فعلی WebView جداست.
 */

/** سرفصل حساب؛ از `hesabno:accounts_v5` (منبع اصلی) یا کلید قدیمی `hesabno:accounts`. */
@Entity(tableName = "accounts", indices = [Index("sourceKey", "position"), Index("jsId")])
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    @ColumnInfo(name = "accountGroup") val group: String?,
    val code: String?,
    val name: String?,
    val picture: String?,
    val parentId: String?,
    val parentIdIsNumber: Boolean?,
    val active: Boolean?,
    val pinned: Boolean?,
    val system: Boolean?,
    val locked: Boolean?,
    val initialBalance: Long?,
    val nature: String?,
    val extraJson: String?,
)

/** سند/تراکنش از `hesabno:transactions`؛ شامل سند مرکب، انتقال، برگشتی و چکِ داخل سند. */
@Entity(tableName = "transactions", indices = [Index("position"), Index("jsId"), Index("date")])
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
    val isReversal: Boolean?,
    val reversalOfDocNumber: String?,
    val reversalOfDocNumberIsNumber: Boolean?,
    val reversedByDocNumber: String?,
    val reversedByDocNumberIsNumber: Boolean?,
    val feeAmount: Long?,
    val feeAccount: String?,
    val isRefundReceipt: Boolean?,
    val refundCategoryGroup: String?,
    /** true یعنی کلید `check` یک شیء بوده است؛ ستون‌های check* از همان شیء پر می‌شوند. */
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

/** فهرست مستقل چک‌ها از `hesabno:checks` (جدا از چکِ داخل اسناد). */
@Entity(tableName = "cheques", indices = [Index("position"), Index("jsId")])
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

/** وام/خرید اقساطی/قرعه‌کشی از `hesabno:loans`. */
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
)

/** قسط از `hesabno:installments`؛ `loanId` به `jsId` وام اشاره دارد (کلید خارجی Room عمداً نیست). */
@Entity(tableName = "installments", indices = [Index("position"), Index("loanId"), Index("dueDate")])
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

/** بودجه از `hesabno:budgets`. */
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

/** سال مالی از `hesabno:fiscal_years`؛ خلاصه و اسناد بایگانی‌شده به‌صورت JSON خام. */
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
)

/** میانبر ثبت سریع از `hesabno:shortcuts`؛ `amount` در JS رشته است و رشته می‌ماند. */
@Entity(tableName = "shortcuts", indices = [Index("position"), Index("jsId")])
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val name: String?,
    val type: String?,
    val amount: String?,
    @ColumnInfo(name = "fromAccount") val from: String?,
    @ColumnInfo(name = "toAccount") val to: String?,
    val project: String?,
    val familyMember: String?,
    val description: String?,
    val enabled: Boolean?,
    val extraJson: String?,
)

/**
 * یک قلم از فهرست پروژه‌ها یا اعضای خانواده (`hesabno:projects`، `hesabno:familyMembers` و کلید
 * قدیمی `hesabno:family_members`). در JS این فهرست‌ها آرایهٔ نام (رشته) هستند؛ اگر قلمی رشته نباشد
 * مقدار خامش در `valueJson` می‌ماند.
 */
@Entity(tableName = "catalog_items", indices = [Index("sourceKey", "position")])
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val name: String?,
    val valueJson: String?,
)

/** فراداده (آیکون/توضیح) هر نام از `hesabno:projectMeta` یا `hesabno:familyMemberMeta`. */
@Entity(tableName = "catalog_meta", indices = [Index(value = ["sourceKey", "name"], unique = true)])
data class CatalogMetaEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val name: String,
    val icon: String?,
    val description: String?,
    /** وقتی مقدار این نام اصلاً شیء نبوده، JSON خامش این‌جاست. */
    val valueJson: String?,
    val extraJson: String?,
)

/** قاعدهٔ تراکنش دوره‌ای از `hesabno:recurring_rules`. */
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

/** پیامک بانکی صندوق «پیام‌بانک» از `hesabno:payambank:inbox`. */
@Entity(tableName = "bank_sms", indices = [Index("position"), Index("jsId")])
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

/** پروفایل کاربر از `hesabno:user_profile` (یک سطر با id ثابت ۱). */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val fullName: String?,
    val firstName: String?,
    val lastName: String?,
    val mobile: String?,
    val email: String?,
    val accountType: String?,
    val businessName: String?,
    val nationalId: String?,
    val businessPhone: String?,
    val jobTitle: String?,
    val avatarColor: String?,
    val avatarEmoji: String?,
    val joinDate: String?,
    val userCode: String?,
    val plan: String?,
    val bio: String?,
    val syncStatus: String?,
    val lastBackupDate: String?,
    val extraJson: String?,
) {
    companion object { const val SINGLETON_ID = 1 }
}

/**
 * مقدار خامِ کلیدهایی که جدول اختصاصی ندارند (مثلاً `hesabno:active_fiscal_year_id`،
 * `hesabno:check_settlement_dates`، `hesabno:homeWidgets`)؛ رشته دقیقاً همان مقدار localStorage است.
 */
@Entity(tableName = "stored_values")
data class StoredValueEntity(
    @PrimaryKey val storageKey: String,
    val rawValue: String,
)
