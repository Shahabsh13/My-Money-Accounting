package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Shortcut

/**
 * نوشتن‌های صفحهٔ «مدیریت میانبرها» (`P9`، فاز C، C-7) در جدول `shortcuts` پایگاه پیش‌نمایش Native؛ هرگز `kv_store`. هر کنش
 * فقط همان قلم لمس‌شده (جای آن در آرایه) را تغییر می‌دهد (B103؛ WebView با `id`).
 */
interface ShortcutEditRepository {
    /** همهٔ میانبرها به ترتیب آرایهٔ اصلی. */
    suspend fun shortcuts(): List<Shortcut>

    /** میانبر تازه در انتهای آرایه (`[...C, W]`). */
    suspend fun append(shortcut: Shortcut)

    /**
     * ویرایش میانبر [position] (`{...l, name, type, amount, from, to, description}`): کلیدهای فرم از [shortcut] و بقیهٔ کلیدها
     * (شناسه، `enabled`، پروژه، عضو خانواده، ناشناخته‌ها) از قلم قبلی. false یعنی نبود.
     */
    suspend fun replaceAt(position: Int, shortcut: Shortcut): Boolean

    /** کلید «فعال در داشبورد» (`enabled: !enabled`، درستی JS). */
    suspend fun toggleAt(position: Int): Boolean

    /** جابه‌جایی قلم [position] با همسایهٔ [delta] (±۱)؛ بیرون از آرایه ⇒ false و بی تغییر. */
    suspend fun move(position: Int, delta: Int): Boolean

    suspend fun deleteAt(position: Int): Boolean
}
