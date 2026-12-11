package com.maymoney.app.domain.model

/**
 * ردیف یک میانبر در «مدیریت میانبرها» (`P9`).
 *
 * @property kind `income` درآمد، `transfer` انتقال، هر چیز دیگر (و بی‌نوع، مثل فرم که پیش‌فرض را `expense` می‌گذارد) هزینه.
 * @property subtitle «مبلغ ارز · سرفصل: … · حساب: …» یا «مبلغ متغیر …» (یک خط، کوتاه‌شده با «…»).
 * @property enabled ردیف فعال؛ غیرفعال با شفافیت ۰٫۵ و کلید خاموش.
 * @property canMoveUp/canMoveDown دکمه‌های جابه‌جایی (اولی بالا و آخری پایین غیرفعال با شفافیت ۰٫۲).
 * @property toggleTitle «فعال در داشبورد» یا «غیرفعال».
 */
data class ShortcutRow(
    val key: String,
    val name: String,
    val kind: ShortcutRowKind,
    val badge: String,
    val subtitle: String,
    val enabled: Boolean,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val toggleTitle: String,
)
