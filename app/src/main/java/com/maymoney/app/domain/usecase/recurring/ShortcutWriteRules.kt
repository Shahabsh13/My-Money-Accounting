package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.ShortcutFormDraft
import com.maymoney.app.domain.model.ShortcutFormErrors

/**
 * قواعد خالص نوشتن «مدیریت میانبرها» (`P9` در `067-inline.js`، فاز C، C-7): میانبر تازه `L9`، فرم ویرایش
 * (`{...X, type: X.type || "expense"}`)، «ذخیره میانبر» `S`، گروه‌های انتخابگر و برچسب‌های «پرداخت به/دریافت از».
 *
 * اصلاح‌های فقط Native: B103 ویرایش/کلید/جابه‌جایی/حذف فقط همان قلم (WebView با `id`)؛ B106 مبلغ عددی میانبر قدیمی (`amount: 50000`)
 * در WebView `S` را با `trim is not a function` از کار می‌اندازد، Native آن را رشتهٔ ارقام می‌گیرد.
 */
object ShortcutWriteRules {
    /** `L9`: `{id: __hesabnoNextId(), name: "", type: "expense", enabled: true}`. */
    fun newDraft(): ShortcutFormDraft = ShortcutFormDraft(name = "", type = "expense", amountDigits = "", from = null, to = null, description = "")

    /** فرم ویرایش؛ مبلغ عددی قدیمی را لایهٔ داده رشتهٔ ارقام می‌دهد (B106). */
    fun editDraft(shortcut: Shortcut): ShortcutFormDraft = ShortcutFormDraft(
        name = shortcut.name.orEmpty(),
        type = shortcut.type?.takeIf { it.isNotEmpty() } ?: "expense",
        amountDigits = shortcut.amount?.let(::digits).orEmpty(),
        from = shortcut.fromAccount?.takeIf { it.isNotEmpty() },
        to = shortcut.toAccount?.takeIf { it.isNotEmpty() },
        description = shortcut.description.orEmpty(),
    )

    /** `onChange` مبلغ (`replace(/\D/g, "")`)؛ ارقام فارسی/عربی لاتین می‌شوند (صفحه‌کلید 214 Native). */
    fun digits(text: String): String = RecurringWriteRules.digits(text)

    fun isIncome(draft: ShortcutFormDraft): Boolean = draft.type == "income"

    /** `N`: «دریافت از:» / «پرداخت به:». */
    fun toLabel(draft: ShortcutFormDraft): String = if (isIncome(draft)) "دریافت از:" else "پرداخت به:"

    /** `y`: «به حساب:» / «از حساب:». */
    fun fromLabel(draft: ShortcutFormDraft): String = if (isIncome(draft)) "به حساب:" else "از حساب:"

    /** گروه‌های انتخابگر «پرداخت به/دریافت از». */
    fun toGroups(draft: ShortcutFormDraft): List<String> =
        if (isIncome(draft)) listOf("income", "debtors", "creditors", "person") else listOf("expense", "creditors", "debtors", "person")

    /** گروه‌های انتخابگر «از حساب/به حساب». */
    val FROM_GROUPS: List<String> = listOf("bank", "cash", "asset")

    /**
     * WebView `!name?.trim() || !to?.trim() || !from?.trim()`. B229 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): «از حساب/به حساب» دیگر الزامی نیست
     * ([ShortcutFormErrors.from] همیشه false)؛ میانبر بی حساب با `fromAccount: ""` (همان کلید و قالب پشتیبان) ذخیره می‌شود و فرم
     * تراکنش را با حساب خالی باز می‌کند تا کاربر انتخاب کند. عنوان و «پرداخت به/دریافت از» همچنان الزامی‌اند.
     */
    fun validate(draft: ShortcutFormDraft): ShortcutFormErrors = ShortcutFormErrors(
        name = draft.name.trim().isEmpty(),
        to = draft.to?.trim().isNullOrEmpty(),
        from = false,
    )

    /**
     * کلیدهای فرم `S`: `name` trim، `type || "expense"`، `amount?.trim() || undefined`، `from`/`to` trim، `description?.trim() ||
     * undefined`. شناسه و `enabled` میانبر تازه از `L9` ([newId]، true)؛ در ویرایش بقیهٔ کلیدها از قلم قبلی (لایهٔ داده).
     */
    fun record(draft: ShortcutFormDraft, newId: Long?, position: Int): Shortcut = Shortcut(
        position = position,
        id = newId?.let { LegacyId(it.toString(), true) },
        name = draft.name.trim(),
        type = draft.type.ifEmpty { "expense" },
        amount = draft.amountDigits.trim().ifEmpty { null },
        fromAccount = draft.from.orEmpty().trim(),
        toAccount = draft.to.orEmpty().trim(),
        project = null,
        familyMember = null,
        description = draft.description.trim().ifEmpty { null },
        enabled = if (newId != null) true else null,
        extraJson = null,
    )

    const val DELETE_TITLE = "حذف میانبر؟"
    const val DELETE_BODY = "این میانبر از داشبورد صفحه اصلی نیز حذف خواهد شد."
}
