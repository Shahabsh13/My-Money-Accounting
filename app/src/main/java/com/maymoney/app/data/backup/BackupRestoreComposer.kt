package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * برگردان خالص بازیابی پشتیبان My Money روی نگاشت localStorage (کل پایگاه به شکل [LegacyStorageEncoder]):
 * - [restore] = «اعمال» `Te` پنجرهٔ `vq` در 067 برای فایل `sourceType: "hesabno"` (پس از `gq`)، با نقطهٔ بازگشت محلی `Pe` + `B0` پیش از
 *   جایگزینی کامل و `restoreResetData` اسکریپت 108 برای `storageData`؛
 * - [onboarding] = `applyBackupJsonString` گام بازیابی اجرای اول (217).
 *
 * اصلاح‌های فقط Native: **B148** `hesabno:currency` هرگز نوشته نمی‌شود و مبلغ‌ها تبدیل نمی‌شوند (WebView ارز فایل/انتخاب را می‌نویسد و
 * گزینهٔ ریال/تومان ×۱۰/÷۱۰ دارد)؛ **B150** همه‌چیز یا هیچ: نتیجه فقط وقتی برمی‌گردد که کل کار درست باشد (WebView نقطهٔ بازگشت را پیش از
 * اعتبارسنجی می‌نویسد و حساب‌ها/اسناد/آرایه‌ها را پیش از `restoreResetData` می‌نویسد، پس شکست میانه دادهٔ نیمه‌کاره می‌گذارد)؛ نوشتن واقعی
 * در یک تراکنش Room است. پیوست‌ها: نقشهٔ `attachments` فایل (`attref:<id>` ⇒ data URL) درون سند/چک گذاشته می‌شود چون پیوست Native
 * درون سند است (WebView آن را در ذخیره‌گاه پیوست جدا نگه می‌دارد).
 */
object BackupRestoreComposer {
    const val ERROR_APPLY = "خطا هنگام ذخیره و بازنشانی اطلاعات در حافظه دستگاه."
    const val SNAPSHOT_TOAST = "نقطه بازگردانی محلی ایجاد شد."
    private const val DONE_KEY = "hesabno:first_run_profile_done"
    private const val IN_PROGRESS_KEY = "hesabno:first_run_profile_in_progress"
    const val ONBOARDING_INVALID = "ساختار فایل پشتیبان معتبر نیست."
    const val ONBOARDING_EMPTY = "فایل انتخاب‌شده خالی است."
    const val ONBOARDING_OK = "اطلاعات نسخه پشتیبان با موفقیت بازیابی شد ✓ برای ادامه، «بعدی» را بزنید."
    const val ONBOARDING_ERROR = "خطا در خواندن فایل پشتیبان. لطفاً یک فایل JSON معتبر انتخاب کنید."

    private fun stringify(e: JsonElement) = JsJsonPrettyPrinter.compact(e)
    private fun name(o: JsonObject, key: String): String? = (o[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun obj(e: JsonElement?): JsonObject? = e as? JsonObject
    private fun arr(e: JsonElement?): JsonArray? = e as? JsonArray

    /** حالت پیش‌فرض پس از تحلیل `A`: `$e && $e.storageData ? "replace" : "merge"`. */
    fun defaultMode(file: JsonObject): BackupRestoreMode = if (truthy(file["storageData"])) BackupRestoreMode.REPLACE else BackupRestoreMode.MERGE

    /** درستی جاوااسکریپتی یک مقدار JSON. */
    fun truthy(e: JsonElement?): Boolean = when (e) {
        null, JsonNull -> false
        is JsonPrimitive -> when {
            e.isString -> e.content.isNotEmpty()
            e.content == "true" -> true
            e.content == "false" -> false
            else -> e.content.toDoubleOrNull().let { it != null && it != 0.0 && !it.isNaN() }
        }
        else -> true
    }

    /** سرفصل‌های تازهٔ فایل (`newAccounts` در `gq`): قلم‌های شیء با `name` رشته‌ای که نام trim/کوچک‌شان در سرفصل‌های فعلی نیست. */
    fun newAccounts(file: JsonObject, current: List<JsonObject>): List<JsonObject> {
        val have = current.mapNotNull { name(it, "name")?.trim()?.lowercase() }.toSet()
        return arr(file["accounts"]).orEmpty().mapNotNull { obj(it) }.filter { a -> name(a, "name")?.let { it.trim().lowercase() !in have } == true }
    }

    private fun list(storage: Map<String, String>, key: String): List<JsonObject> =
        arr(BackupEnvelopeWriter.parsed(storage, key)).orEmpty().mapNotNull { it as? JsonObject }

    private fun jsList(storage: Map<String, String>, key: String): List<JsonElement> = arr(BackupEnvelopeWriter.parsed(storage, key)).orEmpty()

    /** `{...o, key: value}` با جای کلید موجود؛ مقدار null یعنی `undefined` (کلید در JSON نوشته نمی‌شود). */
    private fun with(o: JsonObject, vararg pairs: Pair<String, JsonElement?>): JsonObject {
        val m = LinkedHashMap<String, JsonElement>(o)
        for ((k, v) in pairs) if (v == null) m.remove(k) else m[k] = v
        return JsonObject(m)
    }

    /** `B0` نرمال‌سازی قلم نقطهٔ بازگشت. */
    private fun normalizeSnapshot(e: JsonElement): JsonElement {
        val pe = obj(e) ?: return e
        val data = (pe["data"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return e
        val l = runCatching { LegacyJson.parseToJsonElement(data) as? JsonObject }.getOrNull() ?: return e
        val sd = obj(l["storageData"]) ?: return e
        val needs = sd[BackupStorageKeys.LOCAL_SNAPSHOTS] != JsonNull || sd[BackupStorageKeys.EXPORTED_FILES] != JsonNull || "accounts" in l
        if (!needs) return e
        val nsd = with(sd, BackupStorageKeys.LOCAL_SNAPSHOTS to JsonNull, BackupStorageKeys.EXPORTED_FILES to JsonNull)
        val se = LinkedHashMap<String, JsonElement>()
        se["version"] = if (truthy(l["version"])) l.getValue("version") else JsonPrimitive("5.1")
        for (k in listOf("exportDate", "shamsiDate", "timestamp", "currency", "numberFormat", "activeFiscalYearId")) l[k]?.let { se[k] = it }
        se["storageData"] = nsd
        return with(pe, "data" to JsonPrimitive(stringify(JsonObject(se))))
    }

    /** `Pe()`: نقطهٔ بازگشت تازه در ابتدای `hesabno:local_snapshots` (حداکثر ۵). */
    fun withSnapshot(storage: MutableMap<String, String>, stamp: BackupStamp) {
        val (accounts, transactions) = BackupEnvelopeWriter.counts(storage)
        val entry = JsonObject(
            linkedMapOf(
                "id" to JsonPrimitive("snap-${stamp.timestamp}"),
                "dateTime" to JsonPrimitive(stamp.createdAt),
                "accountsCount" to JsonPrimitive(accounts),
                "transactionsCount" to JsonPrimitive(transactions),
                "data" to JsonPrimitive(BackupEnvelopeWriter.snapshotData(storage, stamp)),
            ),
        )
        val old = jsList(storage, BackupStorageKeys.LOCAL_SNAPSHOTS).map(::normalizeSnapshot)
        storage[BackupStorageKeys.LOCAL_SNAPSHOTS] = stringify(JsonArray((listOf(entry) + old).take(5)))
    }

    /** نقشهٔ `attachments` فایل: شناسه ⇒ data URL. */
    private fun attachments(file: JsonObject): Map<String, String> = obj(file["attachments"]).orEmpty().mapNotNull { (k, v) ->
        (v as? JsonPrimitive)?.takeIf { it.isString && it.content.startsWith("data:") }?.let { k to it.content }
    }.toMap()

    private fun inline(e: JsonElement, map: Map<String, String>): JsonElement = when {
        map.isEmpty() -> e
        e is JsonPrimitive && e.isString && e.content.startsWith("attref:") -> map[e.content.removePrefix("attref:")]?.let { JsonPrimitive(it) } ?: e
        e is JsonObject -> JsonObject(e.mapValues { (_, v) -> inline(v, map) })
        e is JsonArray -> JsonArray(e.map { inline(it, map) })
        else -> e
    }

    private fun inlineRaw(raw: String?, map: Map<String, String>): String? {
        if (raw == null || map.isEmpty() || "attref:" !in raw) return raw
        val e = runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() ?: return raw
        return stringify(inline(e, map))
    }

    /** `Number(x)` جاوااسکریپت برای `documentNumber` (پس از `|| 0`). */
    private fun jsNumber(e: JsonElement?): Double {
        if (!truthy(e)) return 0.0
        val p = e as? JsonPrimitive ?: return Double.NaN
        if (p.content == "true") return 1.0
        val t = p.content.trim()
        if (p.isString && t.isEmpty()) return 0.0
        return t.toDoubleOrNull() ?: Double.NaN
    }

    private fun number(d: Double): JsonElement = when {
        d.isNaN() -> JsonNull
        d == Math.rint(d) && kotlin.math.abs(d) < 9e15 -> JsonPrimitive(d.toLong())
        else -> JsonPrimitive(d)
    }

    /**
     * «اعمال» پنل تحلیل (`Te`) برای پشتیبان My Money. [file] شیء JSON فایل (پیش‌تر `gq` آن را پذیرفته)؛ [current] نگاشت فعلی؛ [nextId]
     * `__hesabnoNextId()` (برای هر سند تازهٔ «ادغام» یک بار).
     */
    fun restore(
        current: Map<String, String>,
        file: JsonObject,
        choice: BackupRestoreChoice,
        stamp: BackupStamp,
        sourceTitle: String,
        nextId: () -> Long,
    ): BackupComposeResult {
        val validate = ::validateResetData
        val target = LinkedHashMap(current)
        val replace = choice.mode == BackupRestoreMode.REPLACE
        val a = list(current, "hesabno:accounts_v5")
        val o = list(current, "hesabno:transactions")
        val fresh = newAccounts(file, a)
        val ae = choice.create ?: fresh.mapNotNull { name(it, "name")?.trim() }.toSet()
        val ne = choice.map
        val h = choice.groups
        val se: List<JsonElement>
        var le: List<JsonElement>
        val incoming = arr(file["transactions"]).orEmpty()
        fun isNew(n: String?) = n != null && fresh.any { name(it, "name")?.trim() == n }
        fun remap(re: JsonElement, account: String, expense: String, income: String): JsonElement {
            val t = obj(re) ?: return re
            val acc = t["account"]
            val cat = t["category"]
            val dst = t["destinationAccount"]
            fun pick(e: JsonElement?, fallback: String): JsonElement? {
                val n = (e as? JsonPrimitive)?.content.takeIf { e is JsonPrimitive && (e as JsonPrimitive).isString }
                return when {
                    n != null && ne[n] != null -> JsonPrimitive(ne.getValue(n))
                    n != null && n !in ae && isNew(n) -> JsonPrimitive(fallback)
                    else -> e
                }
            }
            val type = name(t, "type")
            return with(
                t,
                "account" to pick(acc, account),
                "category" to pick(cat, if (type == "expense") expense else income),
                "destinationAccount" to if (truthy(dst)) pick(dst, account) else dst,
            )
        }
        if (!replace) {
            val merged = ArrayList<JsonElement>(a)
            fresh.forEach { re ->
                val tt = name(re, "name")!!.trim()
                if (tt in ae && merged.none { name(it as JsonObject, "name")?.trim()?.lowercase() == tt.lowercase() }) {
                    merged += with(re, "group" to (h[tt]?.let { JsonPrimitive(it) } ?: re["group"]))
                }
            }
            se = merged
            val bankName = a.firstOrNull { name(it, "group") == "bank" || name(it, "group") == "cash" }?.let { name(it, "name") } ?: "حساب اصلی"
            val expenseName = a.firstOrNull { name(it, "group") == "expense" }?.let { name(it, "name") } ?: "هزینه عمومی"
            val incomeName = a.firstOrNull { name(it, "group") == "income" }?.let { name(it, "name") } ?: "درآمد عمومی"
            val qe = incoming.map { remap(it, bankName, expenseName, incomeName) }
            val ie = o.fold(0.0) { m, t -> val n = jsNumber(t["documentNumber"]); if (m.isNaN() || n.isNaN()) Double.NaN else maxOf(m, n) }
            le = o + qe.mapIndexed { i, re ->
                val t = obj(re) ?: JsonObject(emptyMap())
                with(t, "id" to number((nextId() + i + 300).toDouble()), "documentNumber" to number(ie + i + 1))
            }
        } else {
            val system = a.filter { (it["system"] as? JsonPrimitive)?.content == "true" }
            val me = fresh.filter { re ->
                val n = name(re, "name")!!.trim()
                n in ae && system.none { name(it, "name")?.trim()?.lowercase() == n.lowercase() }
            }.map { re -> with(re, "group" to (h[name(re, "name")!!.trim()]?.let { JsonPrimitive(it) } ?: re["group"])) }
            var accounts: List<JsonElement> = system + me
            val fe = system.firstOrNull { name(it, "group") == "bank" || name(it, "group") == "cash" }?.let { name(it, "name") } ?: "صندوق"
            val qe = system.firstOrNull { name(it, "group") == "expense" }?.let { name(it, "name") } ?: "هزینه‌ها"
            le = incoming.map { remap(it, fe, qe, qe) }
            val fileAccounts = arr(file["accounts"])
            if (fileAccounts != null && fileAccounts.isNotEmpty() && ne.isEmpty() && h.isEmpty()) {
                accounts = fileAccounts
                le = incoming
            }
            se = accounts
            val version = file["version"]
            val needsStorage = (version is JsonPrimitive && version.isString && version.content == "5.1") || truthy(file["storageData"])
            if (needsStorage && !validate(obj(file["storageData"]))) return BackupComposeResult(null, ERROR_APPLY)
            withSnapshot(target, stamp)
        }
        val att = attachments(file)
        le = le.map { inline(it, att) }
        val accountsRaw = stringify(JsonArray(se))
        val txRaw = stringify(JsonArray(le))
        target["hesabno:accounts_v5"] = accountsRaw
        target["hesabno:transactions"] = txRaw
        if (replace) {
            listOf("checks" to "hesabno:checks", "loans" to "hesabno:loans", "installments" to "hesabno:installments", "budgets" to "hesabno:budgets",
                "fiscalYears" to "hesabno:fiscal_years", "shortcuts" to "hesabno:shortcuts").forEach { (field, key) ->
                val v = file[field]
                if (truthy(v)) target[key] = stringify(if (field == "checks") inline(v!!, att) else v!!)
            }
            obj(file["storageData"])?.takeIf { truthy(it) }?.let { sd ->
                val me = LinkedHashMap<String, JsonElement>(sd)
                me[BackupStorageKeys.LOCAL_SNAPSHOTS] = target[BackupStorageKeys.LOCAL_SNAPSHOTS]?.let { JsonPrimitive(it) } ?: JsonNull
                me[BackupStorageKeys.EXPORTED_FILES] = current[BackupStorageKeys.EXPORTED_FILES]?.let { JsonPrimitive(it) } ?: JsonNull
                me["hesabno:accounts_v5"] = JsonPrimitive(accountsRaw)
                me["hesabno:transactions"] = JsonPrimitive(txRaw)
                if (!validate(JsonObject(me))) return BackupComposeResult(null, ERROR_APPLY)
                for ((k, v) in me) {
                    if (k == BackupStorageKeys.CURRENCY) continue
                    val raw = (v as? JsonPrimitive)?.takeIf { it.isString }?.content
                    if (raw == null) target.remove(k) else target[k] = if (k == "hesabno:checks") inlineRaw(raw, att)!! else raw
                }
            }
            obj(file["settingsData"])?.forEach { (k, v) ->
                if (k != BackupStorageKeys.CURRENCY && v is JsonPrimitive && v.isString) target[k] = v.content
            }
        }
        val count = arr(file["transactions"])?.size ?: 0
        val toast = if (!replace) "تعداد ${persian(count.toString())} سند با موفقیت ادغام و افزوده شدند ✓" else "اطلاعات سیستم با موفقیت از $sourceTitle بازیابی شد ✓"
        return BackupComposeResult(target, null, toast, count)
    }

    /** `validateResetData` اسکریپت 108: شیء با دقیقاً مجموعهٔ ۲۴ یا ۲۳ کلیدی و مقدار رشته یا null. */
    fun validateResetData(o: JsonObject?): Boolean {
        if (o == null) return false
        val keys = o.keys
        fun same(declared: List<String>) = keys.size == declared.size && declared.all { it in keys }
        if (!same(BackupStorageKeys.CURRENT) && !same(BackupStorageKeys.LEGACY)) return false
        return o.values.all { it == JsonNull || (it is JsonPrimitive && it.isString) }
    }

    /** `applyBackupJsonString` (217): کلیدهای رشته‌ای `storageData`/`entries` جز کلیدهای اجرای اول + `settingsData` رشته‌ای. */
    fun onboarding(current: Map<String, String>, text: String): BackupComposeResult {
        val parsed = runCatching { LegacyJson.parseToJsonElement(text.trim()) }.getOrNull() ?: return BackupComposeResult(null, ONBOARDING_ERROR)
        val root = parsed as? JsonObject
        val att = root?.let(::attachments).orEmpty()
        val bag = root?.let { if (truthy(it["storageData"])) it["storageData"] else it["entries"] } as? JsonObject
            ?: return BackupComposeResult(null, ONBOARDING_INVALID)
        val target = LinkedHashMap(current)
        var count = 0
        for ((k, v) in bag) {
            if (v !is JsonPrimitive || !v.isString) continue
            if (k == DONE_KEY || k == IN_PROGRESS_KEY) continue
            if (k != BackupStorageKeys.CURRENCY) target[k] = if (k == "hesabno:transactions" || k == "hesabno:checks") inlineRaw(v.content, att)!! else v.content
            count += 1
        }
        obj(root!!["settingsData"])?.forEach { (k, v) ->
            if (k != BackupStorageKeys.CURRENCY && v is JsonPrimitive && v.isString) target[k] = v.content
        }
        if (count == 0) return BackupComposeResult(null, ONBOARDING_EMPTY)
        return BackupComposeResult(target, null, ONBOARDING_OK, count)
    }

    private fun persian(s: String) = buildString { for (c in s) append(if (c in '0'..'9') '۰' + (c - '0') else c) }
}
