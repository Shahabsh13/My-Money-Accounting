package com.maymoney.app.domain.repository

/**
 * نوشتن «مدیریت دسترسی‌ها» (فاز C، C-8c) **فقط** در `stored_values` پایگاه پیش‌نمایش Native (`maymoney_native.db`)، با همان
 * کلیدهای WebView (`hesabno:permissions`، `hesabno:sms`، `hesabno:biometric`)؛ هرگز `kv_store` و هرگز `hesabno:currency`.
 */
interface PermissionsWriteRepository {
    /**
     * `db(patch)` با اصلاح B125: شیء ذخیره‌شده + [patch] (بی ادغام پیش‌فرض‌های `vu`؛ JSON نامعتبر/غیرشیء ⇒ `{}`)، و
     * `hesabno:sms`/`hesabno:biometric` فقط وقتی [patch] خود `sms`/`biometrics` را دارد. همه در یک `upsertAll`.
     */
    suspend fun apply(patch: List<Pair<String, Boolean>>)

    /** «بازنشانی پیش‌فرض» = `db(vu)` دقیقاً مثل WebView: `{...vu, ...saved, ...vu}`، `hesabno:sms` و `hesabno:biometric` = "false". */
    suspend fun reset()
}
