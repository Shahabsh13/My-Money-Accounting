package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey

/** سند «صورتحساب و گردش» از [Transaction]: سند دفترکل، کلید `Qr` و فیلدهای نمایشی ردیف (بند 9-5)؛ پیوند وام/قسط برای ترازنامه (بند 9-6). */
object StatementDocumentMapper {
    fun fromTransaction(t: Transaction): StatementDocument = StatementDocument(
        report = ReportDocument(LedgerDocumentMapper.fromTransaction(t), TransactionSortKey(t.position, t.id, t.documentNumber, t.date, t.time)),
        project = t.project,
        familyMember = t.familyMember,
        notes = if (t.hasManualDescription == false) null else (t.notes ?: t.description),
        checkNumber = t.check?.number,
        reversedByDocNumber = t.reversedByDocNumber?.text,
        loanOrInstallment = TransactionExtraFields.hasLoanOrInstallmentId(t),
    )
}
