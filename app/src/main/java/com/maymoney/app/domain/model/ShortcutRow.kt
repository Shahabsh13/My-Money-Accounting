package com.maymoney.app.domain.model

/**
 * ردیف یک میانبر در «مدیریت میانبرها» (`P9`).
 *
 * @property kind `expense` هزینه، `income` درآمد، `transfer` انتقال؛ بی‌نوع یا نوع ناشناخته «میانبر» کهربایی مثل ویجت خانه
 *   (تصمیم صاحب پروژه؛ WebView `P9` همه را جز درآمد «هزینه» نشان می‌دهد).
 * @property subtitle «مبلغ ارز · سرفصل: … · حساب: …» یا «مبلغ متغیر …» (یک خط، کوتاه‌شده با «…»).
 * @property enabled ردیف فعال؛ غیرفعال با شفافیت ۰٫۵ و کلید خاموش.
 * @property canMoveUp/canMoveDown دکمه‌های جابه‌جایی (اولی بالا و آخری پایین غیرفعال با شفافیت ۰٫۲).
 * @property toggleTitle «فعال در داشبورد» یا «غیرفعال».
 * @property position جای میانبر در آرایهٔ اصلی (فاز C، C-7).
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
    val position: Int = -1,
)
