package com.maymoney.app.ui.feature.profile

import com.maymoney.app.domain.model.ProfileAvatarColor
import com.maymoney.app.domain.model.ProfileEmojiGroup
import com.maymoney.app.domain.model.ProfileField

/**
 * وضعیت صفحهٔ «ویرایش پروفایل» (بند ۸-۲، `Gq`). همهٔ ویرایش‌ها فقط در حافظه‌اند (فاز A، تصمیم ۳): عنوان سربرگ و کارت، شکلک و
 * رنگ آواتار زنده از فرم ساخته می‌شوند. [errors] فیلدهایی که حلقهٔ صورتی دارند (B11: همیشه، حتی با فوکوس در تم روشن).
 * [colors] و [emojiGroups] جدول‌های ثابت `mb`/`Hq` به همان ترتیب.
 */
data class ProfileUiState(
    val loaded: Boolean = false,
    val isLight: Boolean = false,
    val title: String = "",
    val userCodeText: String = "",
    val membershipDate: String = "",
    val avatarEmoji: String = "",
    val avatarColorId: String = "emerald",
    val firstName: String = "",
    val lastName: String = "",
    val mobile: String = "",
    val email: String = "",
    val errors: Set<ProfileField> = emptySet(),
    val pickerOpen: Boolean = false,
    /** نماد ✓ جای آیکون کپی (۲ ثانیه)؛ فقط پس از کپی واقعی در کلیپ‌بورد (B9). */
    val copied: Boolean = false,
    val toast: ProfileToastUi? = null,
    val colors: List<ProfileAvatarColor> = emptyList(),
    val emojiGroups: List<ProfileEmojiGroup> = emptyList(),
    /** فاز C (C-8c): ذخیرهٔ معتبر انجام شد؛ میزبان پیام سراسری می‌دهد و صفحه را می‌بندد. */
    val saved: ProfileSavedUi? = null,
)
