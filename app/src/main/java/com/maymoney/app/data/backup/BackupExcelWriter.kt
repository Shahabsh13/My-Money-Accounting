package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.usecase.exports.ExportFileRules
import com.maymoney.app.domain.usecase.exports.XlsxSheetWriter
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * «دریافت فایل اکسل» پنجرهٔ پشتیبان‌گیری = `Z$` در 067 («خروجی اکسل چندبرگی»): برگه‌های «تراکنش‌ها»، «سرفصل_حساب‌ها» و اگر داده باشد
 * «چک‌ها» و «تسهیلات_وام»، با نام `پشتیبان_جامع_اکسل_My Money_<Rt>.xlsx` و رکورد `Vo` (`reportType: "allData"`). بایت‌ها همان SheetJS 0.18.5
 * جز اصلاح B139 (برگه‌ها راست‌به‌چپ؛ [rtl] = false همان بایت‌های WebView). واحد پول همیشه «ریال».
 */
object BackupExcelWriter {
    private fun te(v: String?) = ExportFileRules.te(v)

    /** `String(x)` جاوااسکریپت برای مقدار JSON (undefined ⇒ null). */
    private fun jsString(e: JsonElement?): String? = when (e) {
        null -> null
        JsonNull -> "null"
        is JsonPrimitive -> if (e.isString) e.content else JsJsonPrettyPrinter.compact(e)
        is JsonArray -> e.joinToString(",") { if (it == JsonNull) "" else jsString(it).orEmpty() }
        is JsonObject -> "[object Object]"
    }

    private fun truthy(e: JsonElement?) = BackupRestoreComposer.truthy(e)
    private fun or(vararg es: JsonElement?): JsonElement? = es.firstOrNull { truthy(it) } ?: es.last()

    /** `a || b || ""` به رشته. */
    private fun text(vararg es: JsonElement?): String = es.firstOrNull { truthy(it) }?.let { jsString(it) } ?: ""

    /** مقدار خام برای خانه (`j.title`): undefined/null ⇒ بی خانه. */
    private fun cell(e: JsonElement?): String? = if (e == null || e == JsonNull) null else jsString(e)

    private fun s(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content

    fun rows(accounts: List<JsonObject>, transactions: List<JsonObject>, checks: List<JsonObject>, loans: List<JsonObject>, format: String?):
        List<Pair<String, List<List<Pair<String, String?>>>>> {
        fun ot(e: JsonElement?) = ExportFileRules.otText(jsString(e) ?: "undefined", format)
        val u = transactions.mapIndexed { k, j ->
            listOf(
                "ردیف" to te((k + 1).toString()),
                "تاریخ" to te(text(j["date"])),
                "شماره سند" to te(or(j["documentNumber"], j["id"])?.let { if (it == JsonNull) null else jsString(it) }),
                "عنوان" to cell(j["title"]),
                "نوع" to when (s(j, "type")) { "income" -> "درآمد"; "expense" -> "هزینه"; else -> "انتقال" },
                "مبلغ" to ot(j["amount"]),
                "سرفصل / دسته‌بندی" to text(j["category"]),
                "حساب مبدا" to text(j["account"], j["from"]),
                "حساب مقصد" to text(j["destinationAccount"], j["to"]),
                "عضو خانواده" to text(j["familyMember"]),
                "پروژه" to text(j["project"]),
                "توضیحات" to text(j["notes"], j["description"]),
            )
        }
        val f = accounts.mapIndexed { k, j ->
            val balance = j["balance"]?.takeIf { it != JsonNull } ?: j["initialBalance"]?.takeIf { it != JsonNull } ?: JsonPrimitive(0)
            listOf(
                "ردیف" to te((k + 1).toString()),
                "کد حساب" to te(text(j["code"])),
                "نام حساب" to cell(j["name"]),
                "گروه حساب" to cell(j["group"]),
                "ماهیت" to when (s(j, "nature")) { "debit" -> "بدهکار"; "credit" -> "بستانکار"; else -> "معمولی" },
                "مانده اولیه" to ot(if (truthy(j["initialBalance"])) j["initialBalance"] else JsonPrimitive(0)),
                "مانده فعلی" to ot(balance),
            )
        }
        val sheets = mutableListOf("تراکنش‌ها" to u, "سرفصل_حساب‌ها" to f)
        if (checks.isNotEmpty()) sheets += "چک‌ها" to checks.mapIndexed { k, c ->
            listOf(
                "ردیف" to te((k + 1).toString()),
                "نوع چک" to if (s(c, "type") == "received") "دریافتی" else "پرداختی",
                "شماره صیادی" to te(text(c["sayadNumber"], c["checkNumber"])),
                "طرف حساب" to text(c["person"], c["issuer"]),
                "بانک" to text(c["bank"]),
                "مبلغ" to ot(if (truthy(c["amount"])) c["amount"] else JsonPrimitive(0)),
                "تاریخ سررسید" to te(text(c["dueDate"])),
                "وضعیت" to (if (truthy(c["status"])) jsString(c["status"])!! else "جاری"),
            )
        }
        if (loans.isNotEmpty()) sheets += "تسهیلات_وام" to loans.mapIndexed { k, l ->
            listOf(
                "ردیف" to te((k + 1).toString()),
                "عنوان تسهیلات" to cell(l["title"]),
                "بانک" to text(l["bank"]),
                "مبلغ کل وام" to ot(if (truthy(l["totalAmount"])) l["totalAmount"] else JsonPrimitive(0)),
                "مبلغ هر قسط" to ot(if (truthy(l["installmentAmount"])) l["installmentAmount"] else JsonPrimitive(0)),
                "تعداد اقساط" to te(if (truthy(l["totalInstallments"])) jsString(l["totalInstallments"]) else "0"),
                "اقساط پرداخت‌شده" to te(if (truthy(l["paidInstallments"])) jsString(l["paidInstallments"]) else "0"),
            )
        }
        return sheets
    }

    private fun objects(storage: Map<String, String>, key: String): List<JsonObject> =
        (BackupEnvelopeWriter.parsed(storage, key) as? JsonArray).orEmpty().map { it as? JsonObject ?: JsonObject(emptyMap()) }

    /** فایل و رکورد `Z$` از نگاشت localStorage. */
    fun excel(
        storage: Map<String, String>,
        stamp: BackupStamp,
        rtl: Boolean = true,
        // B154: اکسل پشتیبان همیشه با «,» (WebView: `numFormat || number_format`، بی تنظیم «،»)؛ پارامتر فقط برای آزمون تفاضلی با `Z$`.
        format: String? = com.maymoney.app.core.format.NumberFormatPreference.STANDARD,
    ): ExportFile {
        val accounts = objects(storage, "hesabno:accounts_v5")
        val transactions = objects(storage, "hesabno:transactions")
        val sheets = rows(accounts, transactions, objects(storage, "hesabno:checks"), objects(storage, "hesabno:loans"), format)
        val filename = "پشتیبان_جامع_اکسل_My Money_${ExportFileRules.fileDate(stamp.shamsiDate)}.xlsx"
        val bytes = XlsxSheetWriter.workbook(sheets, rtl)
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "خروجی اکسل کامل کلیه اطلاعات My Money", filename, "excel", "allData", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), sheets[0].second, null,
            listOf("تراکنش‌ها" to "${te(transactions.size.toString())} سند", "حساب‌ها" to "${te(accounts.size.toString())} حساب", "واحد پول" to ExportFileRules.CURRENCY),
            transactions.size + accounts.size,
        )
        return ExportFile(filename, XlsxSheetWriter.MIME, bytes, record)
    }
}
