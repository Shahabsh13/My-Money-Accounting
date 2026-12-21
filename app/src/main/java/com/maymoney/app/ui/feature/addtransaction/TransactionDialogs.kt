package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.runtime.Composable
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.ui.feature.transactions.FormDeleteConfirmDialog
import com.maymoney.app.ui.feature.transactions.LinkedNoticeDialog
import com.maymoney.app.ui.feature.transactions.TransactionCardPalette

/**
 * دو پنجرهٔ وسط‌صفحهٔ فرم ثبت/ویرایش (فاز C، C-1؛ رنگ‌ها در C-1b با مرجع موبایل WebView `tx-edit-delete` و `tx-locked-notice`
 * هم‌سان شدند: پس‌زمینهٔ `bg-stone-950/80` بازنویسی‌شدهٔ تم، قاب `stone-700`، متن‌های `stone-300`/`stone-400`):
 * - [TransactionDeleteConfirmDialog]: `data-hesabno-delete-confirm` فرم ویرایش («بله، حذف شود» / «بازگشت به فرم»).
 * - [LinkedDocumentNoticeDialog]: `showNotice` قفل اسناد مرتبط اسکریپت 201 («متوجه شدم»).
 * لمس پس‌زمینه یا × فقط می‌بندد.
 */
@Composable
fun TransactionDeleteConfirmDialog(
    ui: TransactionDeleteConfirmUi,
    themeRaw: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = FormDeleteConfirmDialog(ui.title, ui.subtitle, TransactionCardPalette.forTheme(themeRaw), onConfirm, onDismiss)

@Composable
fun LinkedDocumentNoticeDialog(notice: LinkedDocumentNotice, themeRaw: String?, onDismiss: () -> Unit) =
    LinkedNoticeDialog(notice, TransactionCardPalette.forTheme(themeRaw), onDismiss)
