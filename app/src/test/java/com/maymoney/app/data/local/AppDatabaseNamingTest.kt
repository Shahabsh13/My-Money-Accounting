package com.maymoney.app.data.local

import com.maymoney.app.data.local.db.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** دیتابیس Native نباید هرگز فایل SQLite نسخهٔ WebView را باز کند. */
class AppDatabaseNamingTest {
    @Test
    fun nativeDatabaseUsesItsOwnFileAndNeverTheWebViewStore() {
        assertEquals("maymoney_native.db", AppDatabase.DATABASE_NAME)
        assertNotEquals(AppDatabase.DATABASE_NAME, AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME)
    }

    /** نسخهٔ نصبی مالک (variant `nativeApp`، تصمیم ۲۰۲۶-۱۲-۲۹): پایگاه دائمی جدا از پایگاه پیش‌نمایش و از فایل WebView. */
    @Test
    fun installedAppDatabaseDiffersFromThePreviewAndTheWebViewStore() {
        assertEquals("maymoney.db", AppDatabase.APP_DATABASE_NAME)
        assertNotEquals(AppDatabase.DATABASE_NAME, AppDatabase.APP_DATABASE_NAME)
        assertNotEquals(AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME, AppDatabase.APP_DATABASE_NAME)
    }
}
