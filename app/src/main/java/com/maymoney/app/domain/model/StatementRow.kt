package com.maymoney.app.domain.model

/**
 * ردیف «صورتحساب و گردش» (کارت لایهٔ 156): [debit]/[credit] گردش بدهکار/بستانکار همین ردیف برای انتخاب، [running] مانده پس از ردیف
 * (جهت طبیعی گروه مثبت)، [nature] `bed` | `bes` | `zero`، [party] طرف حساب کارت و [partyAccount] حساب آن (شکلک یا لوگوی بانک)،
 * [fee] ردیف کارمزد جدای سند، و فیلدهای برچسب‌ها (پروژه، عضو، چک، اصلاحیه، توضیحات).
 */
data class StatementRow(
    val key: String,
    val position: Int,
    val documentNumber: String?,
    val date: String,
    val type: String?,
    val title: String,
    val party: String,
    val partyAccount: Account?,
    val fee: Boolean,
    val debit: Long,
    val credit: Long,
    val running: Long,
    val nature: String,
    val notes: String?,
    val project: String?,
    val familyMember: String?,
    val checkNumber: String?,
    val reversal: Boolean,
    val reversalOf: String?,
    val invalidAmount: Boolean,
)
