package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Shortcut

/** افزودن میانبر به انتهای `shortcuts` پایگاه دادهٔ Native (`ae(se => [...se, L])`؛ فاز C برش C-2). */
interface ShortcutWriteRepository {
    /** تعداد میانبرها (ترتیب میانبر تازه). */
    suspend fun count(): Int

    /** [shortcut] را با ترتیب [Shortcut.position] درج می‌کند. */
    suspend fun append(shortcut: Shortcut)
}
