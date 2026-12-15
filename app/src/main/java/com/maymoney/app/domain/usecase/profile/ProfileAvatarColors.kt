package com.maymoney.app.domain.usecase.profile

import com.maymoney.app.domain.model.ProfileAvatarColor
import com.maymoney.app.domain.model.ProfileEmojiGroup

/**
 * جدول‌های ثابت صفحهٔ پروفایل: ۹ رنگ `mb` و سه گروه شکلک `Hq` از `067-inline.js`، به همان ترتیب.
 *
 * این جدول واحد (B10) برای پروفایل، کارت «بیشتر» و سربرگ خانه به کار می‌رود؛ WebView در کارت «بیشتر» فقط ۶ رنگ دارد
 * (مستند در `MorePageRules.webViewMoreAvatarColor`).
 */
object ProfileAvatarColors {
    const val DEFAULT_ID = "emerald"
    const val DEFAULT_EMOJI = "👤"

    val COLORS: List<ProfileAvatarColor> = listOf(
        ProfileAvatarColor("emerald", "سبز زمردی", "emerald-600", "teal-500"),
        ProfileAvatarColor("sky", "آبی آسمانی", "sky-600", "blue-500"),
        ProfileAvatarColor("violet", "بنفش رویال", "violet-600", "purple-500"),
        ProfileAvatarColor("amber", "طلایی گرم", "amber-600", "yellow-500"),
        ProfileAvatarColor("rose", "سرخ یاقوتی", "rose-600", "pink-500"),
        ProfileAvatarColor("indigo", "نیلی لاجوردی", "indigo-600", "cyan-500"),
        ProfileAvatarColor("teal", "فیروزه‌ای تیره", "teal-600", "emerald-500"),
        ProfileAvatarColor("purple", "ارغوانی", "purple-600", "fuchsia-500"),
        ProfileAvatarColor("stone", "نوک‌مدادی لوکس", "stone-700", "stone-900"),
    )

    val IDS: List<String> = COLORS.map { it.id }

    val EMOJI_GROUPS: List<ProfileEmojiGroup> = listOf(
        ProfileEmojiGroup("چهره‌ها و پرسونلی", listOf("👤", "👨‍💼", "👩‍💼", "🧑‍💻", "👩‍💻", "🧔‍♂️", "🧕", "🦸‍♂️", "🥷")),
        ProfileEmojiGroup(
            "کسب‌وکار، مالی و موفقیت",
            listOf("💼", "🏢", "💰", "🪙", "💳", "💎", "👑", "🌟", "🚀", "🎯", "🔥", "📈", "🏦", "⚡"),
        ),
        ProfileEmojiGroup("حیوانات و نمادها", listOf("🦁", "🦊", "🐱", "🐼", "🦉", "🐬", "🍀", "☕", "⭐")),
    )

    /** `mb.find(U => U.id === id) || mb[0]`: کلید دقیق (حساس به حروف)، وگرنه زمردی. */
    fun of(id: String?): ProfileAvatarColor = COLORS.firstOrNull { it.id == id } ?: COLORS.first()
}
