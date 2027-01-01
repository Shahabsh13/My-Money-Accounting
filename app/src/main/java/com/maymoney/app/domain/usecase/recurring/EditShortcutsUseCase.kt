package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.ShortcutFormDraft
import com.maymoney.app.domain.model.ShortcutSaveResult
import com.maymoney.app.domain.repository.ShortcutEditRepository

/**
 * دکمه‌های نوشتن «مدیریت میانبرها» (`P9`، فاز C، C-7): «میانبر جدید»/مداد ⇒ فرم، «ذخیره میانبر»، کلید «فعال در داشبورد»،
 * «حرکت به بالا/پایین» و سطل با پنجرهٔ «حذف میانبر؟». فقط پایگاه پیش‌نمایش Native ([repository])؛ هر کنش با **جای** میانبر (B103).
 * [clock] زمان میلی‌ثانیه‌ای شناسه (`__hesabnoNextId`).
 */
class EditShortcutsUseCase(
    private val repository: ShortcutEditRepository,
    private val clock: () -> Long,
) {
    private var lastId = 0L

    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    suspend fun shortcutAt(position: Int): Shortcut? = repository.shortcuts().firstOrNull { it.position == position }

    /** «ذخیره میانبر» (`S`): نامعتبر ⇒ هیچ؛ تازه ⇒ انتهای آرایه؛ ویرایش ⇒ همان قلم. */
    suspend fun save(draft: ShortcutFormDraft, editingPosition: Int?): ShortcutSaveResult {
        val errors = ShortcutWriteRules.validate(draft)
        if (errors.any) return ShortcutSaveResult.Invalid(errors)
        if (editingPosition == null) {
            val shortcut = ShortcutWriteRules.record(draft, nextId(), repository.shortcuts().size)
            repository.append(shortcut)
            return ShortcutSaveResult.Saved(shortcut, edited = false)
        }
        val shortcut = ShortcutWriteRules.record(draft, null, editingPosition)
        if (!repository.replaceAt(editingPosition, shortcut)) return ShortcutSaveResult.Missing
        return ShortcutSaveResult.Saved(shortcut, edited = true)
    }

    suspend fun toggle(position: Int): Boolean = repository.toggleAt(position)

    suspend fun move(position: Int, delta: Int): Boolean = repository.move(position, delta)

    /**
     * B237 (۲۰۲۷-۰۱-۰۲): کشیدن و رها کردن — میانبر [from] به جای [to] می‌رود و بقیه یک خانه جابه‌جا می‌شوند (مثل `drop` «تنظیمات صفحه
     * اول»)، با جابه‌جایی‌های همسایهٔ پیاپی همان [move] (هر گام یک تراکنش؛ ترتیب همیشه معتبر است).
     */
    suspend fun moveTo(from: Int, to: Int): Boolean {
        if (from == to) return false
        val step = if (to > from) 1 else -1
        var at = from
        var moved = false
        while (at != to) {
            if (!repository.move(at, step)) break
            moved = true
            at += step
        }
        return moved
    }

    suspend fun delete(position: Int): Boolean = repository.deleteAt(position)
}
