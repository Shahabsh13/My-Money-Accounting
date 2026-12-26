package com.maymoney.app.domain.model

/**
 * وضعیت پنجرهٔ «اعلان‌ها» (`b === "reminder"` در `Rq` + زبانه‌های 075 و فهرست درون‌خطی روزهای 076). [checksTab] زبانهٔ «چک وام
 * و قسط»؛ [selectedDays] گزینهٔ انتخاب‌شدهٔ فهرست درون‌خطی ("1"/"2"/"3"/"5"/"7") که فقط با «تأیید» نوشته می‌شود.
 */
data class NotificationDraft(
    val reminderOn: Boolean = true,
    val time: String = "21:00",
    val checksTab: Boolean = false,
    val selectedDays: String = "3",
)
