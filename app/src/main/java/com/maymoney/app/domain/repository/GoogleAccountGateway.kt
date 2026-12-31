package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.CloudAuthResult
import com.maymoney.app.domain.model.CloudTokenResult

/**
 * N20: «ورود با گوگل» نسخهٔ نصبی (Credential Manager برای هویت + `AuthorizationClient` برای دامنهٔ `drive.appdata`؛ پیاده‌سازی در
 * `src/nativeApp`). پیش‌نمایش debug و آزمون‌ها پیاده‌سازی ندارند (null). نبود سرویس‌های گوگل ⇒ پیام نرم، هرگز خطای سخت.
 */
interface GoogleAccountGateway {
    /** پنجرهٔ انتخاب حساب و رضایت (فقط با لمس کاربر). */
    suspend fun signIn(): CloudAuthResult

    /** توکن دسترسی؛ [interactive] = اجازهٔ نشان دادن پنجرهٔ رضایت (کار پس‌زمینه هرگز). */
    suspend fun accessToken(email: String, interactive: Boolean): CloudTokenResult

    /** توکنی که درایو با ۴۰۱ رد کرد از کش سرویس گوگل پاک می‌شود. */
    suspend fun invalidate(token: String)

    /** «خروج از حساب»: وضعیت Credential Manager پاک می‌شود. */
    suspend fun signOut()
}
