package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.TransactionDraft

/**
 * «گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)» فرم `Vq` (فاز C برش C-2): کلید یادآوری حالت باز
 * (`hesabno:always_show_more_tx_options`، در Native فقط پایگاه دادهٔ پیش‌نمایش)، فهرست انتخاب پروژه/عضو خانواده
 * (`__hesabnoReadProjects`/`__hesabnoReadFamilyMembers`) و میانبر «ذخیره به عنوان میانبر در داشبورد» (`onCreateShortcut`).
 * پروژه و عضو خانواده فقط از همین فیلدهای صریح فرم می‌آیند (قاعدهٔ مالک).
 */
object TransactionMoreOptionsRules {
    const val ALWAYS_OPEN_KEY = "hesabno:always_show_more_tx_options"
    const val SHORTCUT_TOAST = "میانبر با موفقیت در داشبورد ذخیره شد ⭐"

    /** `__safeGet(key) === "true"`. */
    fun alwaysOpen(stored: String?): Boolean = stored == "true"

    /** مقدار ذخیره‌شدهٔ کلید (`String(Ve)`). */
    fun storedValue(open: Boolean): String = open.toString()

    /** نام پروژه‌ها (`hesabno:projects`)؛ قلم‌های بی‌نام کنار می‌روند. */
    fun projects(entries: List<ProjectFamilyEntry>): List<String> = entries.mapNotNull { it.name }

    /** اعضا: `familyMembers` ناخالی، وگرنه `family_members` ناخالی، وگرنه هر کدام آرایه است (`__hesabnoReadFamilyMembers`). */
    fun familyMembers(current: List<ProjectFamilyEntry>, legacy: List<ProjectFamilyEntry>): List<String> =
        (if (current.isNotEmpty()) current else legacy).mapNotNull { it.name }

    /**
     * میانبر سند ساده: `{id, name: نام || party.name || title, type, from: حساب ردیف دوم, to: party.name, project, familyMember,
     * description: شرح خام || بی کلید, enabled: true}`.
     */
    fun simpleShortcut(draft: TransactionDraft, name: String, title: String, id: Long, position: Int): Shortcut = Shortcut(
        position = position,
        id = LegacyId(id.toString(), true),
        name = name.trim().ifEmpty { draft.party?.name?.takeIf { it.isNotEmpty() } ?: title },
        type = draft.type,
        amount = null,
        fromAccount = draft.wallet?.name,
        toAccount = draft.party?.name,
        project = draft.project?.takeIf { it.isNotEmpty() },
        familyMember = draft.familyMember?.takeIf { it.isNotEmpty() },
        description = draft.description.ifEmpty { null },
        enabled = true,
        extraJson = null,
    )

    /** میانبر سند مرکب (`type: "transfer"`، `from`/`to` نام ردیف‌ها با « + »). */
    fun compoundShortcut(draft: TransactionDraft, name: String, title: String, id: Long, position: Int): Shortcut = Shortcut(
        position = position,
        id = LegacyId(id.toString(), true),
        name = name.trim().ifEmpty { title },
        type = "transfer",
        amount = null,
        fromAccount = CompoundDocumentRules.joinedNames(draft.sources),
        toAccount = CompoundDocumentRules.joinedNames(draft.destinations),
        project = draft.project?.takeIf { it.isNotEmpty() },
        familyMember = draft.familyMember?.takeIf { it.isNotEmpty() },
        description = draft.description.ifEmpty { null },
        enabled = true,
        extraJson = null,
    )

}
