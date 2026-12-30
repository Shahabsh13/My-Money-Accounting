package com.maymoney.app.data.repository

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ReminderCheck
import com.maymoney.app.domain.model.ReminderInstallment
import com.maymoney.app.domain.model.ReminderSource
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.ReminderSourceRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * ورودی یادآورها (`218-native-financial-reminders.js`): اسناد چک‌دار، اقساط با وام والد (`loanId` برابر) و کلیدهای
 * `hesabno:checkAlertDays`/`hesabno:reminderTime`/`hesabno:reminder`/`hesabno:permissions` از `stored_values`. کلیدهایی که WebView
 * می‌خواند ولی ستون ندارند (`title`/`lender` وام، `loanTitle`/`title` قسط) از `extraJson`. هرگز نمی‌نویسد.
 */
class ReminderSourceRepositoryImpl(
    private val transactions: TransactionRepository,
    private val installments: InstallmentRepository,
    private val loans: LoanRepository,
    private val stored: StoredValueRepository,
) : ReminderSourceRepository {
    override suspend fun load(): ReminderSource {
        val loanList = loans.getAll()
        val loanById = loanList.filter { it.id != null }.associateBy { it.id!!.text }
        val checks = transactions.getWithEmbeddedCheck().map { t ->
            ReminderCheck(
                id = t.id.js(), method = t.method, hasCheck = t.check != null, checkNumber = t.check?.number, checkStatus = t.check?.status,
                checkDueDate = t.check?.dueDate, date = t.date, category = t.category, destinationAccount = t.destinationAccount,
                firstCompoundDestination = firstAccount(t.compoundDestinationsJson), firstCompoundSource = firstAccount(t.compoundSourcesJson),
                account = t.account, title = t.title,
            )
        }
        val items = installments.getAll().map { i ->
            val loan = i.loanId?.let { loanById[it.text] }
            ReminderInstallment(
                id = i.id.js(), loanId = i.loanId?.text, installmentNumber = i.installmentNumber?.takeIf { it != 0L }?.toString(),
                status = i.status, dueDate = i.dueDate, date = extra(i.extraJson, "date"), instLoanTitle = extra(i.extraJson, "loanTitle"),
                instTitle = extra(i.extraJson, "title"), instLoanName = i.loanName, loanFound = loan != null, loanStatus = loan?.status,
                loanTitle = extra(loan?.extraJson, "title"), loanLender = extra(loan?.extraJson, "lender"), loanName = loan?.name,
                loanReminder = loan?.reminder,
            )
        }
        val perms = runCatching { LegacyJson.parseToJsonElement(raw(KEY_PERMISSIONS) ?: "{}") as? JsonObject }.getOrNull()
        return ReminderSource(
            checks = checks,
            installments = items,
            alertDaysRaw = raw(KEY_ALERT_DAYS),
            reminderTimeRaw = raw(KEY_REMINDER_TIME),
            reminderRaw = raw(KEY_REMINDER),
            notificationsAllowed = (perms?.get("notifications") as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull != false,
            customTitle = (perms?.get("reminderTitle") as? JsonPrimitive)?.takeIf { it.isString }?.content,
            customBody = (perms?.get("reminderBody") as? JsonPrimitive)?.takeIf { it.isString }?.content,
        )
    }

    private suspend fun raw(key: String): String? = stored.get(key)?.rawValue

    /** `String(tx.id)` با `||`: شناسهٔ عددی ۰ falsy است. */
    private fun LegacyId?.js(): String? = this?.takeIf { !(it.isNumber && it.text.toDoubleOrNull() == 0.0) }?.text

    private fun extra(json: String?, key: String): String? =
        runCatching { (LegacyJson.parseToJsonElement(json ?: return null) as? JsonObject)?.get(key) as? JsonPrimitive }.getOrNull()
            ?.takeIf { it.isString }?.content

    private fun firstAccount(json: String?): String? =
        runCatching { ((LegacyJson.parseToJsonElement(json ?: return null) as? JsonArray)?.firstOrNull() as? JsonObject)?.get("account") as? JsonPrimitive }
            .getOrNull()?.takeIf { it.isString }?.content

    companion object {
        const val KEY_ALERT_DAYS = "hesabno:checkAlertDays"
        const val KEY_REMINDER_TIME = "hesabno:reminderTime"
        const val KEY_REMINDER = "hesabno:reminder"
        const val KEY_PERMISSIONS = "hesabno:permissions"
    }
}
