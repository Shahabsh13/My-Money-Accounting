package com.maymoney.app.data.mapper

import com.maymoney.app.data.entity.AccountEntity
import com.maymoney.app.data.entity.BankSmsEntity
import com.maymoney.app.data.entity.BudgetEntity
import com.maymoney.app.data.entity.CatalogItemEntity
import com.maymoney.app.data.entity.CatalogMetaEntity
import com.maymoney.app.data.entity.ChequeEntity
import com.maymoney.app.data.entity.FiscalYearEntity
import com.maymoney.app.data.entity.InstallmentEntity
import com.maymoney.app.data.entity.LoanEntity
import com.maymoney.app.data.entity.RecurringRuleEntity
import com.maymoney.app.data.entity.ShortcutEntity
import com.maymoney.app.data.entity.TransactionEntity
import com.maymoney.app.data.entity.UserProfileEntity
import com.maymoney.app.data.json.DataJson
import com.maymoney.app.data.json.JsObjectReader
import com.maymoney.app.data.json.JsObjectWriter
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * نگاشت خالص و بی‌اتلاف «شیء JSON نسخهٔ WebView ⇄ موجودیت Room».
 *
 * قرارداد: برای هر شیء `o`، `toJson(fromJson(o))` از نظر محتوا برابر `o` است (ترتیب کلیدها ممکن است
 * فرق کند). این نگاشت هیچ قاعدهٔ حسابداری را تفسیر یا اصلاح نمی‌کند؛ فقط شکل ذخیره را عوض می‌کند.
 * هنوز هیچ مسیر تولیدی از این کد استفاده نمی‌کند (مهاجرت داده مرحلهٔ بعد است).
 */

/** نتیجهٔ خواندن یک آرایهٔ JS: اقلامی که شیء نبودند (null، عدد، ...) جدا گزارش می‌شوند تا گم نشوند. */
data class MappedList<T>(val items: List<T>, val skipped: List<JsonElement>)

/** آرایهٔ JSON را می‌خواند؛ اگر ورودی آرایه نباشد استثنا می‌دهد تا مهاجرت آینده بی‌صدا داده را رد نکند. */
fun <T> mapArray(json: String, map: (JsonObject, Int) -> T): MappedList<T> {
    val parsed = DataJson.parseToJsonElement(json)
    require(parsed is JsonArray) { "expected a JSON array" }
    val items = ArrayList<T>(parsed.size)
    val skipped = ArrayList<JsonElement>()
    parsed.forEachIndexed { index, element ->
        if (element is JsonObject) items += map(element, index) else skipped += element
    }
    return MappedList(items, skipped)
}

fun toArrayJson(objects: List<JsonObject>): String = JsonArray(objects).toString()

object AccountMapper {
    fun fromJson(o: JsonObject, position: Int, sourceKey: String = "hesabno:accounts_v5"): AccountEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        val parent = r.key("parentId")
        return AccountEntity(
            sourceKey = sourceKey, position = position,
            jsId = id?.text, jsIdIsNumber = id?.isNumber,
            group = r.string("group"), code = r.string("code"), name = r.string("name"),
            picture = r.string("picture"),
            parentId = parent?.text, parentIdIsNumber = parent?.isNumber,
            active = r.bool("active"), pinned = r.bool("pinned"), system = r.bool("system"),
            locked = r.bool("locked"), initialBalance = r.long("initialBalance"), nature = r.string("nature"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: AccountEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber)
        .string("group", e.group).string("code", e.code).string("name", e.name).string("picture", e.picture)
        .key("parentId", e.parentId, e.parentIdIsNumber)
        .bool("active", e.active).bool("pinned", e.pinned).bool("system", e.system).bool("locked", e.locked)
        .long("initialBalance", e.initialBalance).string("nature", e.nature)
        .extra(e.extraJson).build()
}

object TransactionMapper {
    fun fromJson(o: JsonObject, position: Int): TransactionEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        val doc = r.key("documentNumber")
        val reversalOf = r.key("reversalOfDocNumber")
        val reversedBy = r.key("reversedByDocNumber")
        val check = r.obj("check")
        val c = check?.let { JsObjectReader(it) }
        return TransactionEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            documentNumber = doc?.text, documentNumberIsNumber = doc?.isNumber,
            title = r.string("title"), category = r.string("category"), amount = r.long("amount"),
            date = r.string("date"), time = r.string("time"), type = r.string("type"), method = r.string("method"),
            account = r.string("account"), destinationAccount = r.string("destinationAccount"),
            project = r.string("project"), familyMember = r.string("familyMember"),
            notes = r.string("notes"), description = r.string("description"),
            hasManualDescription = r.bool("hasManualDescription"), attachment = r.string("attachment"),
            isCompound = r.bool("isCompound"),
            compoundSourcesJson = r.nested("compoundSources"),
            compoundDestinationsJson = r.nested("compoundDestinations"),
            isReversal = r.bool("isReversal"),
            reversalOfDocNumber = reversalOf?.text, reversalOfDocNumberIsNumber = reversalOf?.isNumber,
            reversedByDocNumber = reversedBy?.text, reversedByDocNumberIsNumber = reversedBy?.isNumber,
            feeAmount = r.long("feeAmount"), feeAccount = r.string("feeAccount"),
            isRefundReceipt = r.bool("isRefundReceipt"), refundCategoryGroup = r.string("refundCategoryGroup"),
            hasCheck = check != null,
            checkNumber = c?.string("number"), checkSayadiId = c?.string("sayadiId"),
            checkDueDate = c?.string("dueDate"), checkBank = c?.string("bank"),
            checkLinkedBank = c?.string("linkedBank"), checkStatus = c?.string("status"),
            checkDebtCanceled = c?.bool("debtCanceled"), checkExtraJson = c?.remainingJson(),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: TransactionEntity): JsonObject {
        val check = if (e.hasCheck) JsObjectWriter()
            .string("number", e.checkNumber).string("sayadiId", e.checkSayadiId).string("dueDate", e.checkDueDate)
            .string("bank", e.checkBank).string("linkedBank", e.checkLinkedBank).string("status", e.checkStatus)
            .bool("debtCanceled", e.checkDebtCanceled).extra(e.checkExtraJson).build() else null
        return JsObjectWriter()
            .key("id", e.jsId, e.jsIdIsNumber).key("documentNumber", e.documentNumber, e.documentNumberIsNumber)
            .string("title", e.title).string("category", e.category).long("amount", e.amount)
            .string("date", e.date).string("time", e.time).string("type", e.type).string("method", e.method)
            .string("account", e.account).string("destinationAccount", e.destinationAccount)
            .string("project", e.project).string("familyMember", e.familyMember)
            .string("notes", e.notes).string("description", e.description)
            .bool("hasManualDescription", e.hasManualDescription).string("attachment", e.attachment)
            .bool("isCompound", e.isCompound)
            .nested("compoundSources", e.compoundSourcesJson).nested("compoundDestinations", e.compoundDestinationsJson)
            .bool("isReversal", e.isReversal)
            .key("reversalOfDocNumber", e.reversalOfDocNumber, e.reversalOfDocNumberIsNumber)
            .key("reversedByDocNumber", e.reversedByDocNumber, e.reversedByDocNumberIsNumber)
            .long("feeAmount", e.feeAmount).string("feeAccount", e.feeAccount)
            .bool("isRefundReceipt", e.isRefundReceipt).string("refundCategoryGroup", e.refundCategoryGroup)
            .obj("check", check)
            .extra(e.extraJson).build()
    }
}

object ChequeMapper {
    fun fromJson(o: JsonObject, position: Int): ChequeEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        return ChequeEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            type = r.string("type"), sayadNumber = r.string("sayadNumber"), checkNumber = r.string("checkNumber"),
            person = r.string("person"), issuer = r.string("issuer"), bank = r.string("bank"),
            amount = r.long("amount"), dueDate = r.string("dueDate"), status = r.string("status"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: ChequeEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("type", e.type).string("sayadNumber", e.sayadNumber)
        .string("checkNumber", e.checkNumber).string("person", e.person).string("issuer", e.issuer)
        .string("bank", e.bank).long("amount", e.amount).string("dueDate", e.dueDate).string("status", e.status)
        .extra(e.extraJson).build()
}

object LoanMapper {
    fun fromJson(o: JsonObject, position: Int): LoanEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        return LoanEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            type = r.string("type"), name = r.string("name"), amount = r.long("amount"),
            receiveDate = r.string("receiveDate"), icon = r.string("icon"), alreadySpent = r.bool("alreadySpent"),
            destinationAccount = r.string("destinationAccount"), hasDownPayment = r.bool("hasDownPayment"),
            downPaymentAmount = r.long("downPaymentAmount"), downPaymentAccount = r.string("downPaymentAccount"),
            downPaymentDate = r.string("downPaymentDate"), sellerOrProvider = r.string("sellerOrProvider"),
            isLotteryReceived = r.bool("isLotteryReceived"), lotteryReceivedDate = r.string("lotteryReceivedDate"),
            lotteryReceivedAccount = r.string("lotteryReceivedAccount"), lotteryRoundNote = r.string("lotteryRoundNote"),
            hasUpfrontFee = r.bool("hasUpfrontFee"), upfrontFeeAmount = r.long("upfrontFeeAmount"),
            upfrontFeeAccount = r.string("upfrontFeeAccount"), totalRepaymentAmount = r.long("totalRepaymentAmount"),
            installmentsCount = r.long("installmentsCount"), installmentAmount = r.long("installmentAmount"),
            firstDueDate = r.string("firstDueDate"), periodInterval = r.long("periodInterval"),
            description = r.string("description"), reminder = r.bool("reminder"),
            reminderDaysBefore = r.long("reminderDaysBefore"), status = r.string("status"),
            createdAt = r.string("createdAt"), extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: LoanEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("type", e.type).string("name", e.name).long("amount", e.amount)
        .string("receiveDate", e.receiveDate).string("icon", e.icon).bool("alreadySpent", e.alreadySpent)
        .string("destinationAccount", e.destinationAccount).bool("hasDownPayment", e.hasDownPayment)
        .long("downPaymentAmount", e.downPaymentAmount).string("downPaymentAccount", e.downPaymentAccount)
        .string("downPaymentDate", e.downPaymentDate).string("sellerOrProvider", e.sellerOrProvider)
        .bool("isLotteryReceived", e.isLotteryReceived).string("lotteryReceivedDate", e.lotteryReceivedDate)
        .string("lotteryReceivedAccount", e.lotteryReceivedAccount).string("lotteryRoundNote", e.lotteryRoundNote)
        .bool("hasUpfrontFee", e.hasUpfrontFee).long("upfrontFeeAmount", e.upfrontFeeAmount)
        .string("upfrontFeeAccount", e.upfrontFeeAccount).long("totalRepaymentAmount", e.totalRepaymentAmount)
        .long("installmentsCount", e.installmentsCount).long("installmentAmount", e.installmentAmount)
        .string("firstDueDate", e.firstDueDate).long("periodInterval", e.periodInterval)
        .string("description", e.description).bool("reminder", e.reminder)
        .long("reminderDaysBefore", e.reminderDaysBefore).string("status", e.status).string("createdAt", e.createdAt)
        .extra(e.extraJson).build()
}

object InstallmentMapper {
    fun fromJson(o: JsonObject, position: Int): InstallmentEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        val loanId = r.key("loanId")
        val txId = r.key("transactionId")
        return InstallmentEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            loanId = loanId?.text, loanIdIsNumber = loanId?.isNumber,
            loanName = r.string("loanName"), loanType = r.string("loanType"),
            installmentNumber = r.long("installmentNumber"), totalInstallments = r.long("totalInstallments"),
            amount = r.long("amount"), dueDate = r.string("dueDate"), status = r.string("status"),
            paidDate = r.string("paidDate"), paidFromAccount = r.string("paidFromAccount"),
            transactionId = txId?.text, transactionIdIsNumber = txId?.isNumber,
            notes = r.string("notes"), extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: InstallmentEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).key("loanId", e.loanId, e.loanIdIsNumber)
        .string("loanName", e.loanName).string("loanType", e.loanType)
        .long("installmentNumber", e.installmentNumber).long("totalInstallments", e.totalInstallments)
        .long("amount", e.amount).string("dueDate", e.dueDate).string("status", e.status)
        .string("paidDate", e.paidDate).string("paidFromAccount", e.paidFromAccount)
        .key("transactionId", e.transactionId, e.transactionIdIsNumber).string("notes", e.notes)
        .extra(e.extraJson).build()
}

object BudgetMapper {
    fun fromJson(o: JsonObject, position: Int): BudgetEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        return BudgetEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            title = r.string("title"), category = r.string("category"), period = r.string("period"),
            periodYear = r.long("periodYear"), periodMonth = r.long("periodMonth"), periodLabel = r.string("periodLabel"),
            limitAmount = r.long("limitAmount"), alertThresholdPercent = r.long("alertThresholdPercent"),
            rollover = r.bool("rollover"), notes = r.string("notes"), status = r.string("status"),
            createdAt = r.string("createdAt"), extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: BudgetEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("title", e.title).string("category", e.category)
        .string("period", e.period).long("periodYear", e.periodYear).long("periodMonth", e.periodMonth)
        .string("periodLabel", e.periodLabel).long("limitAmount", e.limitAmount)
        .long("alertThresholdPercent", e.alertThresholdPercent).bool("rollover", e.rollover)
        .string("notes", e.notes).string("status", e.status).string("createdAt", e.createdAt)
        .extra(e.extraJson).build()
}

object FiscalYearMapper {
    fun fromJson(o: JsonObject, position: Int): FiscalYearEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        val previous = r.key("previousFiscalYearId")
        val closingDoc = r.key("closingDocNumber")
        return FiscalYearEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            title = r.string("title"), startDate = r.string("startDate"), endDate = r.string("endDate"),
            isClosed = r.bool("isClosed"), status = r.string("status"),
            previousFiscalYearId = previous?.text, previousFiscalYearIdIsNumber = previous?.isNumber,
            closedBy = r.string("closedBy"),
            closingDocNumber = closingDoc?.text, closingDocNumberIsNumber = closingDoc?.isNumber,
            summaryJson = r.nested("summary"), archivedTransactionsJson = r.nested("archivedTransactions"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: FiscalYearEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("title", e.title).string("startDate", e.startDate)
        .string("endDate", e.endDate).bool("isClosed", e.isClosed).string("status", e.status)
        .key("previousFiscalYearId", e.previousFiscalYearId, e.previousFiscalYearIdIsNumber)
        .string("closedBy", e.closedBy).key("closingDocNumber", e.closingDocNumber, e.closingDocNumberIsNumber)
        .nested("summary", e.summaryJson).nested("archivedTransactions", e.archivedTransactionsJson)
        .extra(e.extraJson).build()
}

object ShortcutMapper {
    fun fromJson(o: JsonObject, position: Int): ShortcutEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        return ShortcutEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            name = r.string("name"), type = r.string("type"), amount = r.string("amount"),
            from = r.string("from"), to = r.string("to"), project = r.string("project"),
            familyMember = r.string("familyMember"), description = r.string("description"),
            enabled = r.bool("enabled"), extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: ShortcutEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("name", e.name).string("type", e.type).string("amount", e.amount)
        .string("from", e.from).string("to", e.to).string("project", e.project)
        .string("familyMember", e.familyMember).string("description", e.description).bool("enabled", e.enabled)
        .extra(e.extraJson).build()
}

object RecurringRuleMapper {
    fun fromJson(o: JsonObject, position: Int): RecurringRuleEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        return RecurringRuleEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            title = r.string("title"), type = r.string("type"), amount = r.long("amount"),
            category = r.string("category"), fromAccount = r.string("fromAccount"), toAccount = r.string("toAccount"),
            project = r.string("project"), frequency = r.string("frequency"), intervalValue = r.long("intervalValue"),
            dayOfMonth = r.long("dayOfMonth"), startDate = r.string("startDate"), endDate = r.string("endDate"),
            nextDueDate = r.string("nextDueDate"), lastExecutionDate = r.string("lastExecutionDate"),
            totalExecutions = r.long("totalExecutions"), maxExecutions = r.long("maxExecutions"),
            autoCreate = r.bool("autoCreate"), remindDaysBefore = r.long("remindDaysBefore"),
            status = r.string("status"), description = r.string("description"), createdAt = r.string("createdAt"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: RecurringRuleEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("title", e.title).string("type", e.type).long("amount", e.amount)
        .string("category", e.category).string("fromAccount", e.fromAccount).string("toAccount", e.toAccount)
        .string("project", e.project).string("frequency", e.frequency).long("intervalValue", e.intervalValue)
        .long("dayOfMonth", e.dayOfMonth).string("startDate", e.startDate).string("endDate", e.endDate)
        .string("nextDueDate", e.nextDueDate).string("lastExecutionDate", e.lastExecutionDate)
        .long("totalExecutions", e.totalExecutions).long("maxExecutions", e.maxExecutions)
        .bool("autoCreate", e.autoCreate).long("remindDaysBefore", e.remindDaysBefore)
        .string("status", e.status).string("description", e.description).string("createdAt", e.createdAt)
        .extra(e.extraJson).build()
}

object BankSmsMapper {
    fun fromJson(o: JsonObject, position: Int): BankSmsEntity {
        val r = JsObjectReader(o)
        val id = r.key("id")
        val doc = r.key("registeredDocNumber")
        return BankSmsEntity(
            position = position, jsId = id?.text, jsIdIsNumber = id?.isNumber,
            rawText = r.string("rawText"), type = r.string("type"), amount = r.long("amount"),
            bankName = r.string("bankName"), balance = r.long("balance"), accountNumber = r.string("accountNumber"),
            description = r.string("description"), receivedAt = r.string("receivedAt"), date = r.string("date"),
            isRegistered = r.bool("isRegistered"),
            registeredDocNumber = doc?.text, registeredDocNumberIsNumber = doc?.isNumber,
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: BankSmsEntity): JsonObject = JsObjectWriter()
        .key("id", e.jsId, e.jsIdIsNumber).string("rawText", e.rawText).string("type", e.type)
        .long("amount", e.amount).string("bankName", e.bankName).long("balance", e.balance)
        .string("accountNumber", e.accountNumber).string("description", e.description)
        .string("receivedAt", e.receivedAt).string("date", e.date).bool("isRegistered", e.isRegistered)
        .key("registeredDocNumber", e.registeredDocNumber, e.registeredDocNumberIsNumber)
        .extra(e.extraJson).build()
}

object UserProfileMapper {
    fun fromJson(o: JsonObject): UserProfileEntity {
        val r = JsObjectReader(o)
        return UserProfileEntity(
            fullName = r.string("fullName"), firstName = r.string("firstName"), lastName = r.string("lastName"),
            mobile = r.string("mobile"), email = r.string("email"), accountType = r.string("accountType"),
            businessName = r.string("businessName"), nationalId = r.string("nationalId"),
            businessPhone = r.string("businessPhone"), jobTitle = r.string("jobTitle"),
            avatarColor = r.string("avatarColor"), avatarEmoji = r.string("avatarEmoji"),
            joinDate = r.string("joinDate"), userCode = r.string("userCode"), plan = r.string("plan"),
            bio = r.string("bio"), syncStatus = r.string("syncStatus"), lastBackupDate = r.string("lastBackupDate"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(e: UserProfileEntity): JsonObject = JsObjectWriter()
        .string("fullName", e.fullName).string("firstName", e.firstName).string("lastName", e.lastName)
        .string("mobile", e.mobile).string("email", e.email).string("accountType", e.accountType)
        .string("businessName", e.businessName).string("nationalId", e.nationalId)
        .string("businessPhone", e.businessPhone).string("jobTitle", e.jobTitle)
        .string("avatarColor", e.avatarColor).string("avatarEmoji", e.avatarEmoji)
        .string("joinDate", e.joinDate).string("userCode", e.userCode).string("plan", e.plan)
        .string("bio", e.bio).string("syncStatus", e.syncStatus).string("lastBackupDate", e.lastBackupDate)
        .extra(e.extraJson).build()
}

/** فهرست پروژه/اعضای خانواده (آرایهٔ نام) و نقشهٔ فرادادهٔ آن‌ها. */
object CatalogMapper {
    fun itemsFromJson(json: String, sourceKey: String): List<CatalogItemEntity> {
        val parsed = DataJson.parseToJsonElement(json)
        require(parsed is JsonArray) { "expected a JSON array" }
        return parsed.mapIndexed { index, element ->
            val asString = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
            CatalogItemEntity(
                sourceKey = sourceKey, position = index, name = asString,
                valueJson = if (asString == null) element.toString() else null,
            )
        }
    }

    fun itemsToJson(items: List<CatalogItemEntity>): String = JsonArray(
        items.sortedBy { it.position }.map { item ->
            item.name?.let { JsonPrimitive(it) } ?: DataJson.parseToJsonElement(item.valueJson ?: "null")
        },
    ).toString()

    fun metaFromJson(json: String, sourceKey: String): List<CatalogMetaEntity> {
        val parsed = DataJson.parseToJsonElement(json)
        require(parsed is JsonObject) { "expected a JSON object" }
        return parsed.entries.mapIndexed { index, (name, value) ->
            if (value is JsonObject) {
                val r = JsObjectReader(value)
                CatalogMetaEntity(
                    sourceKey = sourceKey, position = index, name = name,
                    icon = r.string("icon"), description = r.string("description"),
                    valueJson = null, extraJson = r.remainingJson(),
                )
            } else {
                CatalogMetaEntity(
                    sourceKey = sourceKey, position = index, name = name,
                    icon = null, description = null, valueJson = value.toString(), extraJson = null,
                )
            }
        }
    }

    fun metaToJson(meta: List<CatalogMetaEntity>): String = JsonObject(
        LinkedHashMap<String, JsonElement>().apply {
            meta.sortedBy { it.position }.forEach { m ->
                put(
                    m.name,
                    m.valueJson?.let { DataJson.parseToJsonElement(it) }
                        ?: JsObjectWriter().string("icon", m.icon).string("description", m.description)
                            .extra(m.extraJson).build(),
                )
            }
        },
    ).toString()
}
