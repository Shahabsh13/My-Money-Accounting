package com.maymoney.app.ui.feature.more

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.MorePageView
import com.maymoney.app.ui.components.Lucide

/** نگاشت خالص [MorePageView] به [MoreUiState]: آیکون هر گزینه (همان `Icon` در `jq`) و نسخه با ارقام فارسی. */
object MoreFormatter {
    const val VERSION_PREFIX = "My Money · نسخه "

    fun state(view: MorePageView, themeRaw: String?): MoreUiState = MoreUiState(
        loaded = true,
        themeRaw = themeRaw,
        name = view.profile.name,
        subtitle = view.profile.subtitle,
        avatarEmoji = view.profile.avatarEmoji,
        avatarColor = view.profile.avatarColor,
        sections = view.sections.map { section ->
            MoreSectionUi(section.heading, section.items.map { MoreItemUi(it.id, it.title, it.description, iconFor(it.id)) })
        },
        versionPrefix = VERSION_PREFIX,
        versionNumber = Numbers.toPersianDigits(view.version),
    )

    /** آیکون lucide هر گزینه؛ «پروژه‌ها و اعضای خانواده» شکلک 👥 دارد. */
    fun iconFor(id: String): Lucide? = when (id) {
        "accounts" -> Lucide.FolderTree
        "checks" -> Lucide.FileCheck2
        "loans" -> Lucide.Landmark
        "budgeting" -> Lucide.ChartPie
        "payambank" -> Lucide.MessageSquareText
        "recurring" -> Lucide.Repeat2
        "baseSettings" -> Lucide.SlidersHorizontal
        "permissions" -> Lucide.ShieldCheck
        "fiscalYear" -> Lucide.CalendarRange
        "exportedFiles" -> Lucide.FolderArchive
        "backup" -> Lucide.DatabaseBackup
        else -> null
    }
}
