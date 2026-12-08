package com.maymoney.app.domain.model

/**
 * یک سرفصل در انتخابگر درختی حساب (`Mr` در `067-inline.js`) با فیلدهایی که انتخابگر از شیء JS می‌خواند ولی در
 * [Account] ستون ندارند.
 *
 * @property explicitRoot معادل `parentId === null` (null صریح؛ نبودن کلید ریشه نیست).
 * @property description `description` رشته‌ای حساب یا null.
 * @property bankName `bankName` رشته‌ای حساب (برای تطبیق بانک `_0`) یا null.
 * @property bankLogo برای `group == "bank" || bankName`: لوگوی `Pa` (رنگ زمینه و بایت‌های تصویر)؛ وگرنه null.
 */
class PickerAccount(
    val account: Account,
    val explicitRoot: Boolean,
    val description: String?,
    val bankLogo: PickerBankLogo?,
    val bankName: String? = null,
)
