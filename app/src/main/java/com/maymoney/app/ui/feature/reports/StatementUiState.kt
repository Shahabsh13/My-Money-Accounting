package com.maymoney.app.ui.feature.reports

/**
 * وضعیت «گزارش صورتحساب» (`mS`، بند 9-5): انتخاب (گروه یا حساب) و «مانده کل فعلی»، بازه، جست‌وجو، چیدمان، ردیف‌ها و ماندهٔ ابتدای
 * دوره، برگهٔ انتخاب حساب ([picker]) و «تنظیمات پیشرفته صورتحساب» ([settings]). همه در حافظه. فاز C (C-9b بخش ۲): فایل خروجی تازه
 * ([download]) و متن خلاصهٔ کپی ([clipboard]) برای میزبان، پیام بالای صفحه ([toast]).
 */
data class StatementUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val head: StatementHeadUi? = null,
    val periodKind: String = "month",
    val periodLabel: String = "",
    val search: String = "",
    val desc: Boolean = true,
    val rows: List<StatementRowUi> = emptyList(),
    val opening: StatementOpeningUi? = null,
    val emptyText: String? = null,
    val picker: StatementPickerUi? = null,
    val settings: StatementSettingsUi? = null,
    val download: com.maymoney.app.domain.model.ExportFile? = null,
    val clipboard: String? = null,
    val toast: String? = null,
)

/** سربرگ انتخاب: [natureText] «بد/بس/تسویه» (بانک/صندوق/اشخاص null: مانده علامت‌دار). */
data class StatementHeadUi(val icon: String, val logo: ByteArray?, val name: String, val badge: String, val balanceText: String, val natureText: String?, val natureTone: String)

/** ردیف: [amountTone] `emerald` (+ بدهکار) | `rose` (- بستانکار) | `zero`؛ [chips] برچسب‌های پروژه/عضو/اصلاحیه/چک. */
data class StatementRowUi(
    val key: String,
    val position: Int,
    val dateText: String,
    val amountText: String,
    val amountTone: String,
    val runningText: String,
    val natureText: String?,
    val natureTone: String,
    val partyIcon: String,
    val partyLogo: ByteArray?,
    val partyName: String,
    val notes: String?,
    val chips: List<StatementChipUi>,
    val reversal: Boolean,
    val invalidAmount: Boolean,
)

/** برچسب ردیف: [kind] `project` | `family` | `reversal` | `check`. */
data class StatementChipUi(val kind: String, val text: String)

data class StatementOpeningUi(val amountText: String, val amountTone: String, val runningText: String, val natureText: String?, val natureTone: String, val onTop: Boolean)

data class StatementPickerUi(val group: String, val chips: List<Pair<String, String>>, val options: List<StatementOptionUi>)

data class StatementOptionUi(val id: String, val name: String, val sub: String, val icon: String, val logo: ByteArray?, val child: Boolean, val active: Boolean)

data class StatementSettingsUi(
    val families: List<String>,
    val projects: List<String>,
    val family: String,
    val project: String,
    val showNotes: Boolean,
    val showMeta: Boolean,
    val showOpening: Boolean,
)
