package com.maymoney.app.domain.model

/**
 * وضعیت پنجرهٔ «قفل امنیتی برنامه» (state های `V`/`B`/`C`/`hnSecurityPinConfirm`/… در `Rq`). [storedPin] مقدار ذخیره‌شدهٔ
 * `hesabno:pin` هنگام باز شدن است (برای قاعدهٔ «آماده» و B115؛ نمایش داده نمی‌شود). [pinInvalid]/[confirmInvalid] همان
 * `data-hesabno-invalid` کادرها پس از «ذخیره» ناموفق.
 */
data class SecurityDraft(
    val lock: Boolean = false,
    val biometric: Boolean = false,
    val pin: String = "",
    val confirm: String = "",
    val pinVisible: Boolean = false,
    val confirmVisible: Boolean = false,
    val pinInvalid: Boolean = false,
    val confirmInvalid: Boolean = false,
    val storedPin: String = "",
)
