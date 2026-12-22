package com.maymoney.app.ui.feature.accounts

/**
 * پنجره‌های صفحهٔ «سرفصل حساب‌ها»: [Delete] پنجرهٔ وسط `I9` («حذف «X»؟» با «تأیید و حذف»)، [Confirm] پرسش `confirm` اسکریپت 004
 * («بله»/«انصراف») و [Alert] پیام `alert` 004 («باشه»).
 */
sealed interface AccountDialogUi {
    data class Delete(val key: Int, val name: String) : AccountDialogUi

    data class Confirm(val message: String) : AccountDialogUi

    data class Alert(val message: String) : AccountDialogUi
}
