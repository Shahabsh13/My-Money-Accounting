package com.maymoney.app.ui.feature.fiscal

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/*
 * سه لایهٔ `fixed inset-0 z-60` روی پنجرهٔ جزئیات (روی ۳۹۳px تمام‌صفحه): «چک و بازبینی سرفصل حساب‌ها» (تراز آزمایشی)،
 * «تراز اختتامیه و اسناد انتقال دوره …» و «تراکنش‌های دوره مالی …». همه فقط-خواندنی‌اند؛ جست‌وجو و زبانه فقط در حافظه.
 */

/** قاب لایه: سربرگ `p-4 border-b` (آیکون ۲۰، عنوان ۱۳٫۱۲۵/۹۰۰، دکمهٔ `X` ۲۰ با `p-1`)، محتوا و نوار خالی پایین (`p-3 border-t`). */
@Composable
private fun ModalFrame(
    icon: Lucide,
    iconColor: Color,
    title: String,
    p: FiscalYearsPalette,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(p.Panel).fiscalTap {}) {
        Row(Modifier.fillMaxWidth().height(57.5.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(icon, 20.dp, iconColor)
            Spacer(Modifier.width(7.5.dp))
            FT(title, 13.125f, p.Title, FontWeight.Black, 18.75f, mono = true, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(27.5.dp).clip(CircleShape).fiscalTap(onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 20.dp, p.Muted)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        Column(Modifier.weight(1f).fillMaxWidth(), content = content)
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        Box(Modifier.fillMaxWidth().height(22.5.dp).background(p.Panel))
    }
}

/** کادر جست‌وجو `pr-9 pl-3 py-2 rounded-xl` (۳۳) با `Search` ۱۴ در راست و جای‌نگهدار «جستجو». */
@Composable
private fun SearchField(query: String, p: FiscalYearsPalette, onQuery: (String) -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(33.dp).fiscalBox(p.InputBg, p.InputBorder, RoundedCornerShape(11.25.dp)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.padding(start = 12.25.dp)) { LucideIcon(Lucide.Search, 14.dp, p.Placeholder) }
        Box(Modifier.fillMaxWidth().padding(start = 34.75.dp, end = 12.25.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) FT("جستجو", 12f, p.Placeholder, FontWeight.Normal, 16f)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = fiscalStyle(12f, p.Title, FontWeight.Normal, 16f),
                cursorBrush = SolidColor(p.Sky),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "جستجو" },
            )
        }
    }
}

/** فهرست ردیف‌ها با خط جداکنندهٔ میانشان (`divide-y`) یا متن خالی `text-center py-8`. */
@Composable
private fun <T> RowList(items: List<T>, emptyText: String, divider: Color, p: FiscalYearsPalette, row: @Composable (T) -> Unit) {
    if (items.isEmpty()) {
        FT(emptyText, 11.25f, p.RowMeta, FontWeight.Normal, 15f, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp))
        return
    }
    items.forEachIndexed { index, item ->
        if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
        row(item)
    }
}

/** نشان لوگوی بانک 069 (۱۸dp، گوشهٔ ۶، حاشیهٔ ۱dp، تصویر ۱۶ با padding ۲). */
@Composable
private fun BankMark(logo: ByteArray, label: String, p: FiscalYearsPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
    val shape = RoundedCornerShape(6.dp)
    Box(Modifier.size(18.dp).clip(shape).background(p.BankMarkBg).border(1.dp, p.BankMarkBorder, shape).padding(3.dp)) {
        if (bitmap != null) Image(bitmap, label, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/**
 * «چک و بازبینی سرفصل حساب‌ها»: دو زبانهٔ «حساب‌های موقت · صفر می‌شوند» و «حساب‌های دائم · منتقل می‌شوند»، جست‌وجو و ردیف‌ها
 * (نام ۱۱٫۲۵/۷۰۰، فقط برچسب گروه ۱۰ — اصلاح ۶ — و مبلغ با «مانده پس از بستن: ۰» یا «انتقال به سال جدید (…)»).
 */
@Composable
internal fun FiscalTrialSheet(
    state: FiscalYearsUiState,
    p: FiscalYearsPalette,
    onTab: (FiscalTrialTab) -> Unit,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
) {
    ModalFrame(Lucide.BookOpenCheck, p.Sky, "چک و بازبینی سرفصل حساب‌ها", p, onClose) {
        Column(Modifier.fillMaxWidth().background(p.ToolBg).padding(11.25.dp)) {
            Row(
                Modifier.fillMaxWidth().height(41.5.dp).fiscalBox(p.TabsBg, p.Line, RoundedCornerShape(15.dp)).padding(4.75.dp),
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                Tab(state.trialTab == FiscalTrialTab.TEMPORARY, "حساب‌های موقت", p.TempActiveBg, p.TempActiveBorder, p.TempActiveText, p.TempInactiveText, "صفر می‌شوند", p.TempChipBg, p.TempChipText) {
                    onTab(FiscalTrialTab.TEMPORARY)
                }
                Tab(state.trialTab == FiscalTrialTab.PERMANENT, "حساب‌های دائم", p.PermActiveBg, p.PermActiveBorder, p.PermActiveText, p.PermInactiveText, "منتقل می‌شوند", p.PermChipBg, p.PermChipText) {
                    onTab(FiscalTrialTab.PERMANENT)
                }
            }
            Spacer(Modifier.height(7.5.dp))
            SearchField(state.trialQuery, p, onQuery)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp)) {
            val temporary = state.trialTab == FiscalTrialTab.TEMPORARY
            RowList(state.trialRows, state.trialEmptyText, p.RowDivider, p) { row ->
                val groupColor = when {
                    !temporary -> p.PermGroup
                    row.income -> p.TrialIncome
                    else -> p.TrialExpense
                }
                Row(Modifier.fillMaxWidth().background(p.RowBg).padding(vertical = 9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val logo = row.logo
                            if (logo != null) {
                                BankMark(logo, row.name, p)
                                Spacer(Modifier.width(4.dp))
                            }
                            FT(row.name, 11.25f, p.RowName, FontWeight.Bold, 15f)
                        }
                        Spacer(Modifier.height(1.875.dp))
                        FT(row.groupText, 10f, groupColor, FontWeight.Normal, 13.3333f)
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        FT(row.amountText, 11.25f, if (temporary) groupColor else p.PermAmount, FontWeight.Bold, 15f, mono = true)
                        FT(row.subText, 10f, if (temporary) p.RowMeta else p.Transfer, FontWeight.Normal, 13.3333f, mono = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Tab(
    active: Boolean,
    label: String,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    inactiveText: Color,
    chip: String,
    chipBg: Color,
    chipText: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier.weight(1f).fillMaxHeight()
            .fiscalBox(if (active) activeBg else null, if (active) activeBorder else null, RoundedCornerShape(11.25.dp))
            .fiscalTap(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FT(label, 11.25f, if (active) activeText else inactiveText, FontWeight.Bold, 15f)
        Spacer(Modifier.width(5.625.dp))
        Box(Modifier.fiscalBox(chipBg, null, CircleShape).padding(horizontal = 5.625.dp)) {
            FT(chip, 10f, chipText, FontWeight.Bold, 13.3333f)
        }
    }
}

/** «تراز اختتامیه و اسناد انتقال دوره …»: جعبهٔ شماره‌های سند و حساب مقصد، و «حساب‌های دائم منتقل‌شده:». */
@Composable
internal fun FiscalClosingSheet(closing: FiscalClosingUi, p: FiscalYearsPalette, onClose: () -> Unit) {
    ModalFrame(Lucide.Receipt, p.Purple, closing.title, p, onClose) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp)) {
            Column(
                Modifier.fillMaxWidth().fiscalBox(p.ClosingBoxBg, p.Line, RoundedCornerShape(15.dp)).padding(12.25.dp),
                verticalArrangement = Arrangement.spacedBy(7.5.dp),
            ) {
                InfoLine("سند اختتامیه:", closing.closingDocText, p.ClosingValue, mono = true, p = p)
                InfoLine("سود منتقل شده به:", closing.destination, p.ClosingDestination, mono = false, p = p)
                InfoLine("سند افتتاحیه دوره بعد:", closing.openingDocText, p.ClosingValue, mono = true, p = p)
            }
            Spacer(Modifier.height(15.dp))
            FT("حساب‌های دائم منتقل‌شده:", 11.25f, p.SectionTitle, FontWeight.Bold, 15f)
            Spacer(Modifier.height(7.5.dp))
            Column(Modifier.fillMaxWidth().fiscalBox(p.ClosingBoxBg, p.Line, RoundedCornerShape(15.dp)).padding(8.5.dp)) {
                closing.accounts.forEachIndexed { index, (name, amount) ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(p.ListDivider))
                    Row(Modifier.fillMaxWidth().background(p.RowBg).padding(vertical = 7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        FT(name, 11.25f, p.RowName, FontWeight.Normal, 15f)
                        Spacer(Modifier.weight(1f))
                        FT(amount, 11.25f, p.ClosingDestination, FontWeight.Bold, 15f, mono = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, color: Color, mono: Boolean, p: FiscalYearsPalette) {
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        FT(label, 11.25f, p.ClosingLabel, FontWeight.Normal, 15f)
        Spacer(Modifier.weight(1f))
        FT(value, 11.25f, color, FontWeight.Bold, 15f, mono = mono)
    }
}

/** «تراکنش‌های دوره مالی …»: جست‌وجو و اسناد بایگانی‌شده (عنوان، «سند #N · حساب · تاریخ»، مبلغ با علامت نوع). */
@Composable
internal fun FiscalArchiveSheet(state: FiscalYearsUiState, p: FiscalYearsPalette, onQuery: (String) -> Unit, onClose: () -> Unit) {
    ModalFrame(Lucide.FileText, p.Sky, state.archiveTitle, p, onClose) {
        Box(Modifier.fillMaxWidth().background(p.ToolBg).padding(11.25.dp)) {
            SearchField(state.archiveQuery, p, onQuery)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp)) {
            RowList(state.archiveRows, state.archiveEmptyText, p.ListDivider, p) { row ->
                Row(Modifier.fillMaxWidth().background(p.RowBg).padding(vertical = 9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        FT(row.title, 11.25f, p.RowName, FontWeight.Bold, 15f)
                        Spacer(Modifier.height(1.875.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            row.metaParts.forEachIndexed { index, part ->
                                if (index > 0) {
                                    Spacer(Modifier.width(7.5.dp))
                                    FT("·", 10f, p.ArchiveMeta, FontWeight.Normal, 13.3333f)
                                    Spacer(Modifier.width(7.5.dp))
                                }
                                FT(part, 10f, p.ArchiveMeta, FontWeight.Normal, 13.3333f, mono = index != 1)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    FT(row.amountText, 11.25f, if (row.income) p.TrialIncome else p.TrialExpense, FontWeight.Bold, 15f, mono = true)
                }
            }
        }
    }
}
