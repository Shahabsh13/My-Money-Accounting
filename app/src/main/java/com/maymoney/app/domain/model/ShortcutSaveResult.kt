package com.maymoney.app.domain.model

/** نتیجهٔ «ذخیره میانبر» (فاز C، C-7). */
sealed class ShortcutSaveResult {
    data class Invalid(val errors: ShortcutFormErrors) : ShortcutSaveResult()

    /** [shortcut] نوشته شد (ویرایش ⇒ همان جای قبلی، تازه ⇒ انتهای آرایه). */
    data class Saved(val shortcut: Shortcut, val edited: Boolean) : ShortcutSaveResult()

    data object Missing : ShortcutSaveResult()
}
