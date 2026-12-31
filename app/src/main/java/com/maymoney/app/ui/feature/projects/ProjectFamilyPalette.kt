package com.maymoney.app.ui.feature.projects

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های صفحهٔ «مدیریت پروژه و خانواده» (بند ۴) در دو تم، از computed style تیره/روشن DOM WebView (اسکریپت 077، CSS
 * `050-hesabno-project-family-management` در `040-settings-and-validation.css` و تنظیم‌های تضاد تم روشن 901؛ Chromium ۳۹۳px،
 * مرجع `work/ref-item4`، فایل‌های txt). در تم روشن `main` پس‌زمینهٔ جدا دارد و زیر آن رنگ `.hpf-shell` است؛ در تیره `main` شفاف است.
 */
class ProjectFamilyPalette(
    val Shell: Color,
    val HeaderBg: Color,
    val HeaderBorder: Color,
    val BackBg: Color,
    val BackBorder: Color,
    val BackText: Color,
    val Title: Color,
    val MainBg: Color,
    val TabsBg: Color,
    val TabsBorder: Color,
    val TabActiveBg: Color,
    val TabActiveText: Color,
    val TabIdleText: Color,
    val PanelBg: Color,
    val PanelBorder: Color,
    val PanelTitle: Color,
    val Count: Color,
    val CountWeight: FontWeight,
    val AddBg: Color,
    val AddBorder: Color,
    val AddText: Color,
    val PlusWeight: FontWeight,
    val ItemBg: Color,
    val ItemBorder: Color,
    val IconBg: Color,
    val Name: Color,
    val Description: Color,
    val UsedBorder: Color,
    val UsedText: Color,
    val UsedWeight: FontWeight,
    val ActionBg: Color,
    val ActionBorder: Color,
    val ActionText: Color,
    val DangerText: Color,
    val EmptyBorder: Color,
    val EmptyText: Color,
    /** `.hpf-status` (پیام صفحه پس از نوشتن، C-7b؛ مرجع `projectfamily-after-*`). */
    val StatusText: Color = Color(0xFFF5B98B),
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = ProjectFamilyPalette(
            Shell = Color(0xFF20262D),
            HeaderBg = Color(0xFF252D35),
            HeaderBorder = Color(0xFF3B4650),
            BackBg = Color(0xFF303A43),
            BackBorder = Color(0x17FFFFFF),
            BackText = Color(0xFFCBD5DC),
            Title = Color(0xFFE6EDF2),
            MainBg = Color(0xFF20262D),
            TabsBg = Color(0xFF2A333C),
            TabsBorder = Color(0x17FFFFFF),
            TabActiveBg = Color(0xFFDFF1F3),
            TabActiveText = Color(0xFF17222A),
            TabIdleText = Color(0xFFAEBBC4),
            PanelBg = Color(0xFF28323B),
            PanelBorder = Color(0x17FFFFFF),
            PanelTitle = Color(0xFFE6EDF2),
            Count = Color(0xFF93A4AF),
            CountWeight = FontWeight.Normal,
            AddBg = Color(0x293EAA97),
            AddBorder = Color(0xFF3F9F91),
            AddText = Color(0xFFC9FFF5),
            PlusWeight = FontWeight.Black,
            ItemBg = Color(0xFF222B33),
            ItemBorder = Color(0x17FFFFFF),
            IconBg = Color(0xFF33414A),
            Name = Color(0xFFEDF4F5),
            Description = Color(0xFF91A2AD),
            UsedBorder = Color(0xFFB77A45),
            UsedText = Color(0xFFF6C28E),
            UsedWeight = FontWeight.Normal,
            ActionBg = Color(0xFF303B44),
            ActionBorder = Color(0xFF485660),
            ActionText = Color(0xFFBDCBD2),
            DangerText = Color(0xFFFFB2AC),
            EmptyBorder = Color(0x17FFFFFF),
            EmptyText = Color(0xFF9CABB4),
        )

        val Light = ProjectFamilyPalette(
            Shell = Color(0xFFEDF4F7),
            HeaderBg = Color(0xFFF7FBFC),
            HeaderBorder = Color(0xFFC0D0D9),
            BackBg = Color(0xFFE6EFF3),
            BackBorder = Color(0x1F0F2A3A),
            BackText = Color(0xFF526A79),
            Title = Color(0xFF263746),
            MainBg = Color(0xFFDFE8EE),
            TabsBg = Color(0xFFDFE9EE),
            TabsBorder = Color(0x1F0F2A3A),
            TabActiveBg = Color(0xFFFFFFFF),
            TabActiveText = Color(0xFF24404D),
            TabIdleText = Color(0xFF3B4C5E),
            PanelBg = Color(0xFFF7FBFC),
            PanelBorder = Color(0x1F0F2A3A),
            PanelTitle = Color(0xFF17212B),
            Count = Color(0xFF475868),
            CountWeight = FontWeight.Medium,
            AddBg = Color(0xFFD9F2ED),
            AddBorder = Color(0xFF53A999),
            AddText = Color(0xFF155653),
            PlusWeight = FontWeight.Medium,
            ItemBg = Color(0xFFFFFFFF),
            ItemBorder = Color(0x1F0F2A3A),
            IconBg = Color(0xFFE3EDF1),
            Name = Color(0xFF263746),
            Description = Color(0xFF475868),
            UsedBorder = Color(0xFFB77A45),
            UsedText = Color(0xFF60534D),
            UsedWeight = FontWeight.Medium,
            ActionBg = Color(0xFFEDF4F7),
            ActionBorder = Color(0x1F0F2A3A),
            ActionText = Color(0xFF3C5465),
            DangerText = Color(0xFF3C5465),
            EmptyBorder = Color(0x1F0F2A3A),
            EmptyText = Color(0xFF475868),
            StatusText = Color(0xFF60504C),
        )

        /** مثل بقیهٔ صفحه‌ها: فقط `hesabno:theme = light` روشن است. */
        fun forTheme(raw: String?): ProjectFamilyPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
