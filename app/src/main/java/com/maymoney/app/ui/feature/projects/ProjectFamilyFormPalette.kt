package com.maymoney.app.ui.feature.projects

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های پنجرهٔ «افزودن/ویرایش پروژه|عضو خانواده» (`renderModal` در 077، CSS `.hpf-modal*` با بازنویسی‌های تم تیره/روشن) از
 * computed style مرجع موبایل WebView (`docs/references/phaseC/projectfamily-{add,edit,invalid}-{dark,light}.txt`؛ placeholder از
 * پیکسل‌های PNG). فاز C، C-7b.
 */
class ProjectFamilyFormPalette(
    val Scrim: Color,
    val ModalBg: Color,
    val ModalBorder: Color,
    val ShadowColor: Color,
    val Title: Color,
    val CloseBg: Color,
    val CloseBorder: Color,
    val CloseText: Color,
    val Label: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val Placeholder: Color,
    val IconBg: Color,
    val IconBorder: Color,
    val IconText: Color,
    val IconActiveBg: Color,
    val IconActiveBorder: Color,
    val IconRing: Color,
    val Error: Color,
    val SubmitBg: Color,
    val SubmitText: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = ProjectFamilyFormPalette(
            Scrim = Color(0xB3090E12),
            ModalBg = Color(0xFF181B20),
            ModalBorder = Color(0x17FFFFFF),
            ShadowColor = Color(0x59000000),
            Title = Color(0xFFF8FAFC),
            CloseBg = Color(0xFF303A43),
            CloseBorder = Color(0x17FFFFFF),
            CloseText = Color(0xFFCBD5DC),
            Label = Color(0xFFB7C6CE),
            InputBg = Color(0xFF181B20),
            InputBorder = Color(0x17FFFFFF),
            InputText = Color(0xFFF8FAFC),
            Placeholder = Color(0xFF64748B),
            IconBg = Color(0xFF303B44),
            IconBorder = Color(0xFF485761),
            IconText = Color(0xFFF8FAFC),
            IconActiveBg = Color(0x3849B8AA),
            IconActiveBorder = Color(0xFF55CBB7),
            IconRing = Color(0x2649B8AA),
            Error = Color(0xFFFFB48F),
            SubmitBg = Color(0xFF56C8B3),
            SubmitText = Color(0xFF102522),
        )

        val Light = ProjectFamilyFormPalette(
            Scrim = Color(0xB3090E12),
            ModalBg = Color(0xFFFFFFFF),
            ModalBorder = Color(0x1F0F2A3A),
            ShadowColor = Color(0x140F172A),
            Title = Color(0xFF263746),
            CloseBg = Color(0xFFE6EFF3),
            CloseBorder = Color(0x1F0F2A3A),
            CloseText = Color(0xFF526A79),
            Label = Color(0xFF4A5463),
            InputBg = Color(0xFFF8FAFB),
            InputBorder = Color(0x1F0F2A3A),
            InputText = Color(0xFF17212B),
            Placeholder = Color(0xFF8796A3),
            IconBg = Color(0xFFEDF4F7),
            IconBorder = Color(0x1F0F2A3A),
            IconText = Color(0xFF4B6878),
            IconActiveBg = Color(0xFFD8F2ED),
            IconActiveBorder = Color(0xFF2CAA95),
            IconRing = Color(0x2649B8AA),
            Error = Color(0xFF634E4D),
            SubmitBg = Color(0xFF56C8B3),
            SubmitText = Color(0xFF102522),
        )

        /** مثل صفحه: فقط `hesabno:theme = light` روشن است. */
        fun forTheme(raw: String?): ProjectFamilyFormPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
