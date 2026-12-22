package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CompoundLegRecord
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionEditPrefill

/**
 * ویرایش سند ساده با فرم `Vq` (`067-inline.js`): پیش‌پر کردن فرم از `editingTransaction` (اثر `useEffect`)، و رکورد ذخیره‌شده
 * (`Xs` + `onUpdate` = `Y` در `App`: `map(id === L.id ? L : …)`، همان جای آرایه).
 *
 * **اصلاح فقط Native (B39):** WebView رکورد را فقط از فیلدهای فرم از نو می‌سازد و هر کلیدی را که فرم نمی‌شناسد دور می‌ریزد
 * (`description`، `isRefundReceipt`، `refundCategoryGroup`، `reversedByDocNumber`، کارمزد سند دریافت، و همهٔ کلیدهای
 * `extraJson` مثل `loanId`/`installmentId`/`isLoanTransaction`/`refundAmount`/`refundStatus`/`smsId`)؛ مثلاً ویرایش پرداخت
 * یک قسط پیوندش با قسط را می‌بُرد. Native فقط فیلدهایی را عوض می‌کند که فرم نشان می‌دهد و بقیه را نگه می‌دارد.
 */
object TransactionEditRules {
    private const val SPACE = "[\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+"
    private val generated = listOf(
        Regex("^پرداخت$SPACE(?:چک${SPACE}به$SPACE|به$SPACE)"),
        Regex("^دریافت$SPACE(?:چک${SPACE}از$SPACE|از$SPACE)"),
        Regex("^انتقال${SPACE}به$SPACE"),
        Regex("^(?:پرداخت|دریافت|انتقال)${SPACE}مرکب"),
    )
    private val generatedPrefixes = listOf("سند مرکب", "برگشت وجه از سند", "برگشت انتقال از سند", "برگشت سند مرکب")

    /**
     * سندی که فرم Native هنوز حالتش را ندارد (برش‌های بعدی فاز C) یا null برای سندی که فرم ویرایش می‌کند. C-2: سند مرکب (غیرانتقال)
     * و سند اصلاحی (`isReversal`، سربرگ «ثبت سند اصلاحی») ویرایش‌پذیرند. `refundReceipt` رسید برگشت وجه (پنجرهٔ «ویرایش مبلغ برگشت
     * وجه» اسکریپت 132)، `check` (چک یا روش `check`، C-4)، `dependent` (سند پیوست غیر اصلاحی)، `compound` (سند مرکب انتقال که فرم
     * WebView آن را سند ساده می‌کند)، `type` (نوع ناشناخته).
     */
    fun unsupportedKind(t: Transaction, dependent: Boolean): String? = when {
        t.isRefundReceipt == true -> "refundReceipt"
        t.check != null || t.method == "check" -> "check"
        t.type != "income" && t.type != "expense" && t.type != "transfer" -> "type"
        t.isCompound == true && t.type == "transfer" -> "compound"
        t.isReversal == true -> null
        dependent -> "dependent"
        else -> null
    }

    /** `vs`: شرحی که خود فرم یا جریان‌های دیگر ساخته‌اند و شرح دستی نیست. */
    fun isGeneratedText(text: String): Boolean =
        generated.any { it.containsMatchIn(text) } || generatedPrefixes.any { text.startsWith(it) }

    /** شرح پیش‌پر فرم ویرایش (`Xs` محلی اثر فرم). */
    fun description(t: Transaction): String {
        val notes = t.notes.orEmpty().trim()
        val title = t.title.orEmpty().trim()
        val category = t.category.orEmpty().trim()
        return when (t.hasManualDescription) {
            false -> ""
            true -> notes.ifEmpty { title }
            null -> if (notes.isNotEmpty() && notes != category && !isGeneratedText(notes)) notes else ""
        }
    }

    /**
     * پیش‌پر فرم برای [t] با سرفصل‌های [accounts] (`a.find(name === …)`، اولین هم‌نام). C-2: سند مرکب غیرانتقال ردیف‌های [sources]/
     * [destinations] (قلم‌های خوانده‌شده از JSON سند)، پروژه، عضو خانواده و پیوست.
     */
    fun prefill(
        t: Transaction,
        accounts: List<Account>,
        sources: List<CompoundLegRecord> = emptyList(),
        destinations: List<CompoundLegRecord> = emptyList(),
    ): TransactionEditPrefill {
        fun find(name: String?) = name?.let { n -> accounts.firstOrNull { it.name == n } }
        val type = t.type.orEmpty()
        val transfer = type == "transfer"
        val fee = t.feeAmount?.takeIf { it != 0L }
        val compound = t.isCompound == true && !transfer
        return TransactionEditPrefill(
            type = type,
            documentKey = LinkedDocumentRules.documentNumber(t),
            party = if (transfer) find(t.account) else find(t.category),
            wallet = if (transfer) find(t.destinationAccount) else find(t.account),
            amount = t.amount,
            description = description(t),
            feeEnabled = fee != null,
            feeAmount = fee,
            date = t.date?.takeIf { it.isNotEmpty() },
            compound = compound,
            sources = if (compound) CompoundDocumentRules.drafts(sources, accounts, "src-1") else emptyList(),
            destinations = if (compound) CompoundDocumentRules.drafts(destinations, accounts, "dst-1") else emptyList(),
            project = t.project.orEmpty(),
            familyMember = t.familyMember.orEmpty(),
            attachment = t.attachment.orEmpty(),
        )
    }

    /**
     * رکورد ویرایش‌شده: فیلدهای فرم مثل `Xs` (عنوان، دسته، مبلغ، تاریخ، حساب‌ها، شرح، کارمزد پرداخت/انتقال)، `documentNumber` =
     * `f.documentNumber || f.id`، `time` = `f.time || lh()`، `method` = `f.method || "normal"`؛ بقیهٔ فیلدها همان سند اصلی (B39).
     * C-2: سند مرکب با `Bt` (ردیف‌ها، `method: "normal"`؛ کارمزد سند اصلی می‌ماند)؛ پروژه/عضو/پیوست پیش‌نویس: null = بی‌تغییر،
     * "" = پاک.
     */
    fun apply(original: Transaction, draft: TransactionDraft, time: String, today: String): Transaction {
        val project = draft.project?.let { it.ifEmpty { null } } ?: if (draft.project == null) original.project?.takeIf { it.isNotEmpty() } else null
        val member = draft.familyMember?.let { it.ifEmpty { null } } ?: if (draft.familyMember == null) original.familyMember?.takeIf { it.isNotEmpty() } else null
        val attachment = draft.attachment?.let { it.ifEmpty { null } } ?: if (draft.attachment == null) original.attachment?.takeIf { it.isNotEmpty() } else null
        if (draft.compound) {
            val rebuilt = CompoundDocumentRules.build(draft, 0, 0, time, today)
            return original.copy(
                documentNumber = LinkedDocumentRules.documentNumber(original),
                title = rebuilt.title,
                category = rebuilt.category,
                amount = rebuilt.amount,
                date = rebuilt.date,
                time = original.time?.takeIf { it.isNotEmpty() } ?: time,
                type = draft.type,
                method = "normal",
                account = rebuilt.account,
                destinationAccount = rebuilt.destinationAccount,
                notes = rebuilt.notes,
                hasManualDescription = rebuilt.hasManualDescription,
                isCompound = true,
                compoundSourcesJson = rebuilt.compoundSourcesJson,
                compoundDestinationsJson = rebuilt.compoundDestinationsJson,
                project = project,
                familyMember = member,
                attachment = attachment,
            )
        }
        val rebuilt = AddTransactionRules.build(draft, 0, 0, time, today)
        val feeShown = AddTransactionRules.feeApplies(draft.type)
        return original.copy(
            documentNumber = LinkedDocumentRules.documentNumber(original),
            title = rebuilt.title,
            category = rebuilt.category,
            amount = rebuilt.amount,
            date = rebuilt.date,
            time = original.time?.takeIf { it.isNotEmpty() } ?: time,
            method = original.method?.takeIf { it.isNotEmpty() } ?: "normal",
            account = rebuilt.account,
            destinationAccount = rebuilt.destinationAccount,
            notes = rebuilt.notes,
            hasManualDescription = rebuilt.hasManualDescription,
            feeAmount = if (feeShown) rebuilt.feeAmount else original.feeAmount,
            feeAccount = if (feeShown) rebuilt.feeAccount else original.feeAccount,
            project = project,
            familyMember = member,
            attachment = attachment,
        )
    }
}
