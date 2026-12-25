package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.RecurringFormDraft
import com.maymoney.app.domain.model.RecurringFormErrors
import com.maymoney.app.domain.model.RecurringTemplate
import com.maymoney.app.domain.model.ShortcutFormDraft
import com.maymoney.app.domain.model.ShortcutFormErrors

/**
 * جعبهٔ انتخاب حساب (`Oo` در فرم دوره‌ای، دکمه‌های «پرداخت به / از حساب» فرم میانبر): نام یا null (متن راهنما)، شکلک حساب،
 * «کد N» و لوگوی رسمی بانک (`hesabno-bank-mark`، 069) با رنگ زمینه‌اش.
 */
class FormAccountUi(
    val name: String?,
    val picture: String?,
    val code: String?,
    val logo: ByteArray?,
    val logoBackground: Long?,
    val placeholder: String,
)

/**
 * فرم تمام‌صفحهٔ «تعریف تراکنش دوره‌ای جدید» / «ویرایش تراکنش دوره‌ای» (`Eq`، فاز C، C-7). [errors] زنده است و فقط پس از
 * نخستین «ثبت» ([submitted]، `_rs`) دیده می‌شود. [editingPosition] جای قاعده (null = تازه).
 */
data class RecurringFormUi(
    val editingPosition: Int?,
    val draft: RecurringFormDraft,
    val submitted: Boolean,
    val errors: RecurringFormErrors,
    val amountText: String,
    val category: FormAccountUi,
    val from: FormAccountUi,
    val to: FormAccountUi,
    val frequencyLabel: String,
    val reminderLabel: String,
    val startDate: JalaliDate,
    val dateLabel: String,
    val maxText: String,
    val currency: String,
    val dayText: String,
    val intervalText: String,
    /** الگوهای آماده (`Cq`). */
    val templates: List<RecurringTemplate> = emptyList(),
) {
    val editing: Boolean get() = editingPosition != null
}

/** پایین‌برگهٔ «میانبر جدید» / «ویرایش میانبر» (`P9`). */
data class ShortcutFormUi(
    val editingPosition: Int?,
    val draft: ShortcutFormDraft,
    val submitted: Boolean,
    val errors: ShortcutFormErrors,
    val to: FormAccountUi,
    val from: FormAccountUi,
    val amountText: String,
    val currency: String,
    /** نوع «درآمد» (`g`)؛ برچسب‌های «دریافت از:/پرداخت به:» ([toLabel]) و «به حساب:/از حساب:» ([fromLabel]). */
    val income: Boolean = false,
    val toLabel: String = "",
    val fromLabel: String = "",
) {
    val editing: Boolean get() = editingPosition != null
}

/** گزینه‌های `<select>` فرم دوره‌ای («دوره تکرار» یا «یادآوری قبل از سررسید») در برگهٔ گزینه‌ها. */
data class RecurringSelectUi(val kind: Kind, val title: String, val options: List<String>, val selected: Int) {
    enum class Kind { FREQUENCY, REMINDER }
}

/** هدف انتخابگر حساب (`Mr`). */
enum class RecurringPickerTarget { CATEGORY, FROM, TO, SHORTCUT_TO, SHORTCUT_FROM }
