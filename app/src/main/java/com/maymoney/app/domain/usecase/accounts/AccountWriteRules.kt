package com.maymoney.app.domain.usecase.accounts

import com.maymoney.app.domain.model.AccountDeletePlan
import com.maymoney.app.domain.model.AccountPickerGroup
import com.maymoney.app.domain.model.AccountPinOutcome
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules

/**
 * قواعد دکمه‌های نوشتن «سرفصل حساب‌ها» (`I9`) و انتخابگر حساب (`Mr`) در `067-inline.js` و قفل `000-default-accounts.js`
 * (فاز C، C-3). بی‌حالت و بی‌نوشتن؛ [EditAccountsUseCase] نتیجه را در پایگاه پیش‌نمایش Native می‌نویسد.
 *
 * WebView هر کنش را با `id` انجام می‌دهد (`map(he => he.id === K.id ? … : he)`، `filter(he => he.id !== k.id …)`)؛ Native فقط
 * همان قلم لمس‌شده را تغییر می‌دهد (B71). [samePositions] با `webView = true` رفتار WebView را برای آزمون تفاضلی نگه می‌دارد.
 */
object AccountWriteRules {
    /** سقف سنجاق (`t.filter(ae => ae.pinned).length >= 15`). */
    const val PIN_LIMIT = 15

    /** کلیدهایی که هر کنش می‌نویسد (`{...ae, pinned: …}`، `{...he, active: …}`، `{...ae, active: false, pinned: false}`). */
    val PIN_KEYS: Set<String> = setOf("pinned")
    val ACTIVE_KEYS: Set<String> = setOf("active")
    val DEACTIVATE_KEYS: Set<String> = setOf("active", "pinned")

    const val PAGE_PIN_LIMIT_ALERT = "حداکثر می‌توانید ۱۵ حساب را سنجاق فرمایید."
    const val PICKER_PIN_LIMIT_TOAST = "حداکثر ۱۵ حساب را می‌توانید سنجاق کنید."
    const val PICKER_UNPIN_TOAST = "سنجاق برداشته شد"
    const val PICKER_PIN_TOAST = "به حساب‌های سنجاق‌شده اضافه شد 📌"
    const val LOCKED_ALERT = "این سرفصل قفل است و حذف نمی‌شود. فقط می‌توانید نام آن را ویرایش کنید."
    const val USED_CONFIRM = "این حساب در اسناد استفاده شده است. غیرفعال شود؟"
    const val DELETE_CONFIRM = "آیا از حذف این حساب یا سرفصل اطمینان دارید؟"
    const val DELETED_TOAST = "حساب یا سرفصل حذف شد"

    /** پیام ثبت حساب از انتخابگر (`Oe`). */
    fun pickerSavedToast(name: String?): String = "حساب «${name.orEmpty()}» با موفقیت ثبت شد ✨"

    /** کدهای سرفصل‌های پیش‌فرض قفل‌شده (`LOCKED_CODES` = کدهای `DEFAULTS` در `000-default-accounts.js`). */
    val LOCKED_CODES: Set<String> = linkedSetOf(
        "501", "50101", "50102", "50103", "50104", "50105", "50106", "502", "50201", "50202", "50203", "50204",
        "50205", "503", "50301", "50302", "50303", "50304", "504", "50401", "50402", "50403", "50404", "50405",
        "50406", "505", "50501", "50502", "50503", "50504", "50505", "506", "50601", "50602", "50603", "507",
        "50701", "50702", "50703", "50704", "508", "50801", "50802", "50803", "509", "50901", "50902", "50903",
        "50904", "50905", "510", "51001", "51002", "51003", "51004", "511", "51101", "51102", "51103", "51104",
        "512", "51201", "51202", "51203", "51204", "513", "51301", "51302", "51303", "514", "51401", "51402",
        "51403", "515", "51501", "51502", "51503", "516", "51601", "51602", "51603", "517", "51701", "51702",
        "51703", "518", "51801", "51802", "51803", "519", "51901", "51902", "401", "40101", "40102", "40103",
        "40104", "40105", "402", "40201", "40202", "40203", "40204", "403", "40301", "40302", "40303", "40304",
        "404", "40401", "40402", "40403", "405", "40501", "40502", "40503", "40504", "406", "40601", "40602",
        "40603", "40604", "407", "40701", "40702", "40703", "40704", "408", "40801", "40802", "1401", "140101",
        "140102", "140103", "140104", "140105", "1402", "140201", "140202", "140203", "140204", "1403", "140301", "140302",
        "140303", "140304", "1404", "140401", "140402", "140403", "140404", "1405", "140501", "140502", "140503", "140504",
        "1406", "140601", "140603", "1407", "140701", "140702", "140703", "1408", "140801", "140802", "2001", "200101",
        "200102", "200103", "200104", "2002", "200201", "200202", "200203", "200204", "200205", "2003", "200301", "200302",
        "2004", "200401", "200402", "200403", "2005", "200501", "200502", "2006", "200601", "200602", "3001", "3002",
        "300201", "3003", "300301", "300302", "11001",
    )

    /** `__hesabnoIsLocked(a)`: `a.locked === true || LOCKED_CODES.indexOf(a.code) !== -1`. */
    fun isLocked(record: AccountRecord): Boolean = record.locked == true || (record.code != null && record.code in LOCKED_CODES)

    fun group(groupId: String): AccountPickerGroup = AccountPickerRules.GROUPS.firstOrNull { it.id == groupId } ?: AccountPickerRules.GROUPS[0]

    fun isHierarchical(groupId: String): Boolean = groupId == "expense" || groupId == "income"

    /** `F.parentId === K`: K null ⇒ فقط `parentId: null` صریح. */
    private fun childOf(record: AccountRecord, parentId: LegacyId?): Boolean =
        if (parentId == null) record.parentIdNull && record.parentId == null else record.parentId == parentId

    /**
     * کد خودکار (`V` صفحه = `F` انتخابگر): کد والد (یا کد گروه) + بیشینهٔ `Number(code.slice(len))` زیرمجموعه‌های هم‌گروه + ۱ با دو
     * رقم (`padStart(2, "0")`). کد ناموجود در Native ۰ نیست بلکه کنار گذاشته می‌شود (JS آن‌جا خطا می‌داد).
     */
    fun nextCode(records: List<AccountRecord>, groupId: String, parentId: LegacyId?): String {
        val siblings = records.filter { it.group == groupId && childOf(it, parentId) }
        val parent = parentId?.let { id -> records.firstOrNull { it.id == id } }
        val prefix = if (parent != null) parent.code.orEmpty() else group(groupId).code
        val numbers = siblings.mapNotNull { s -> s.code?.let { jsNumber(if (it.length > prefix.length) it.substring(prefix.length) else "") } }
            .filter { !it.isNaN() }
        val max = if (numbers.isEmpty()) 0.0 else numbers.max()
        return prefix + jsString(max + 1).padStart(2, '0')
    }

    /** شکلک پیش‌فرض حساب تازه: شکلک سرگروه، وگرنه گروه؛ «سرمایه» در صفحه 👑 و در انتخابگر ⚖️ (همان تفاوت WebView). */
    fun defaultPicture(groupId: String, parent: AccountRecord?, picker: Boolean): String {
        val inherited = parent?.picture
        if (!inherited.isNullOrEmpty()) return inherited
        return when (groupId) {
            "expense" -> "📉"
            "income" -> "📈"
            "bank" -> "🏦"
            "cash" -> "💵"
            "person" -> "👤"
            "asset" -> "💎"
            "liability" -> "🤝"
            "equity" -> if (picker) "⚖️" else "👑"
            else -> "🏷️"
        }
    }

    /**
     * پیش‌نویس «افزودن …» (`X` صفحه، `H` انتخابگر): `{id: __hesabnoNextId(), group, parentId: Q, code: V(Q), name: "", active: true,
     * picture, pinned: false}` با `Q = درختی ? parentId : null`.
     */
    fun newDraft(records: List<AccountRecord>, groupId: String, parentId: LegacyId?, id: LegacyId, picker: Boolean): AccountRecord {
        val q = if (isHierarchical(groupId)) parentId else null
        val parent = q?.let { p -> records.firstOrNull { it.id == p } }
        return AccountRecord(
            id = id,
            group = groupId,
            parentId = q,
            parentIdNull = q == null,
            code = nextCode(records, groupId, q),
            name = "",
            active = true,
            picture = defaultPicture(groupId, parent, picker),
            pinned = false,
        )
    }

    /** قلم‌هایی که کنش روی [position] به آن‌ها می‌رسد: WebView همهٔ هم‌شناسه‌ها (`===`، بی‌شناسه‌ها هم با هم)، Native فقط خودش (B71). */
    fun samePositions(records: List<AccountRecord>, position: Int, webView: Boolean = false): List<Int> {
        val target = records.firstOrNull { it.position == position } ?: return emptyList()
        if (!webView) return listOf(position)
        return records.filter { it.id == target.id }.map { it.position }
    }

    /** سنجاق (`C`/`_e`): برداشتن همیشه؛ افزودن فقط وقتی کمتر از ۱۵ قلم (حتی غیرفعال) سنجاق‌اند. */
    fun pinOutcome(records: List<AccountRecord>, position: Int): AccountPinOutcome {
        val target = records.firstOrNull { it.position == position } ?: return AccountPinOutcome.LIMIT
        if (target.pinned == true) return AccountPinOutcome.UNPINNED
        if (records.count { it.pinned == true } >= PIN_LIMIT) return AccountPinOutcome.LIMIT
        return AccountPinOutcome.PINNED
    }

    /** `{...ae, pinned: !ae.pinned}` روی [positions]. */
    fun togglePinned(records: List<AccountRecord>, positions: List<Int>): List<AccountRecord> =
        records.filter { it.position in positions }.map { it.copy(pinned = it.pinned != true) }

    /** فعال/غیرفعال‌سازی (`W`): `{...he, active: !he.active}`. */
    fun toggleActive(records: List<AccountRecord>, positions: List<Int>): List<AccountRecord> =
        records.filter { it.position in positions }.map { it.copy(active = it.active != true) }

    /**
     * قلم‌های گروه حذف (`K`): WebView `he.id === k.id || he.parentId === k.id` (بی‌شناسه ⇒ همهٔ بی‌شناسه‌ها و همهٔ بی‌والدها)؛
     * Native خود قلم و زیرمجموعه‌های مستقیمش (B71).
     */
    fun deleteGroup(records: List<AccountRecord>, position: Int, webView: Boolean = false): List<AccountRecord> {
        val target = records.firstOrNull { it.position == position } ?: return emptyList()
        if (webView) {
            return records.filter {
                it.id == target.id || if (target.id == null) it.parentId == null && !it.parentIdNull else it.parentId == target.id
            }
        }
        val id = target.id ?: return listOf(target)
        return records.filter { it.position == position || it.parentId == id }
    }

    /** «تأیید و حذف» (`ce`): سیستمی ⇒ هیچ؛ قفل ⇒ پیام؛ نام در اسناد ⇒ غیرفعال‌سازی؛ وگرنه حذف. */
    fun deletePlan(records: List<AccountRecord>, position: Int, usedNames: Set<String>, webView: Boolean = false): AccountDeletePlan {
        val target = records.firstOrNull { it.position == position } ?: return AccountDeletePlan.None
        if (target.system == true) return AccountDeletePlan.None
        val group = deleteGroup(records, position, webView)
        if (group.any(::isLocked)) return AccountDeletePlan.Locked(LOCKED_ALERT)
        val positions = group.map { it.position }
        if (group.any { it.name != null && it.name in usedNames }) return AccountDeletePlan.Deactivate(positions, USED_CONFIRM)
        return AccountDeletePlan.Delete(positions, DELETE_CONFIRM)
    }

    /** غیرفعال‌سازی گروهی پس از «بله»: `{...ae, active: false, pinned: false}`. */
    fun deactivate(records: List<AccountRecord>, positions: List<Int>): List<AccountRecord> =
        records.filter { it.position in positions }.map { it.copy(active = false, pinned = false) }

    /** سرگروه‌های باز پس از ذخیره (`K.parentId && x(Q => Q.includes(…) ? Q : [...Q, …])`): parentId truthy. */
    fun expandAfterSave(expanded: List<LegacyId>, record: AccountRecord): List<LegacyId> {
        val parent = record.parentId ?: return expanded
        if (!jsTruthy(parent)) return expanded
        return if (parent in expanded) expanded else expanded + parent
    }

    private fun jsTruthy(id: LegacyId): Boolean =
        if (id.isNumber) (id.text.toDoubleOrNull() ?: 1.0).let { it != 0.0 && !it.isNaN() } else id.text.isNotEmpty()

    /** `Number(s)` در JS برای متن کد (فاصله‌های دو سر نادیده، خالی = ۰، هگز، توان، Infinity؛ بقیه NaN). */
    fun jsNumber(raw: String): Double {
        val s = raw.trim()
        if (s.isEmpty()) return 0.0
        if (HEX.matches(s)) return s.substring(2).toLong(16).toDouble()
        if (DECIMAL.matches(s)) return s.toDouble()
        return when (s) {
            "Infinity", "+Infinity" -> Double.POSITIVE_INFINITY
            "-Infinity" -> Double.NEGATIVE_INFINITY
            else -> Double.NaN
        }
    }

    /** `String(n)` برای عدد JS: صحیح بی‌اعشار. */
    fun jsString(value: Double): String = when {
        value.isNaN() -> "NaN"
        value.isInfinite() -> if (value > 0) "Infinity" else "-Infinity"
        value == Math.floor(value) && kotlin.math.abs(value) < 1e21 -> java.math.BigDecimal(value).toPlainString()
        else -> value.toString()
    }

    private val HEX = Regex("0[xX][0-9a-fA-F]+")
    private val DECIMAL = Regex("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?")
}
