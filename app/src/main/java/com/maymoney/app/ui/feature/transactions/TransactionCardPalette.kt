package com.maymoney.app.ui.feature.transactions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های کارت بازشدهٔ فهرست تراکنش‌ها، پنجرهٔ حذف فهرست، پنجرهٔ لغو سند وابسته (201) و پیام کوتاه (فاز C، C-1b)، از
 * computed style مرجع موبایل WebView (`tools/reference-capture/screens/transactions-actions.cjs`، seed9، تیره/روشن) پس از
 * 080 (`data-hesabno-action-kind`)، 201، 202، 235 و 901. در تم روشن WebView وزن متن دکمه‌ها و برچسب‌ها ۵۰۰ می‌شود.
 */
class TransactionCardPalette private constructor(val isLight: Boolean) {
    private fun pick(dark: Long, light: Long) = Color(if (isLight) light else dark)
    private fun pick(dark: Color, light: Color) = if (isLight) light else dark
    private fun weight(dark: FontWeight, light: FontWeight) = if (isLight) light else dark

    // کارت باز: قاب زمردی ۴۰٪ و جعبهٔ نشانهٔ کهربایی (`border ${J.bg}` پس از 129/235).
    val ExpandedBorder = Emerald500.copy(alpha = 0.4f)
    val ExpandedIconBg = pick(0xFF2B2117, 0xFFFFF7ED)
    val ExpandedIconBorder = pick(0xFF92400E, 0xFFFDBA74)
    val DetailsRule = pick(0xFF46515F, 0xFFC8D5DE)
    val ActionsRule = pick(0xFF3F4A57, 0xFFC8D5DE)

    // جعبهٔ «از: … | به: …».
    val FlowBg = pick(0xFF181B20, 0xFFEEF3F6)
    val FlowBorder = pick(0xFF46515F, 0xFFC8D5DE)
    val Label = pick(0xFF94A3B8, 0xFF475569)
    val LabelWeight = weight(FontWeight.Normal, FontWeight.Medium)
    val Name = pick(0xFFF8FAFC, 0xFF26343E)
    val Pipe = pick(0xFF57534D, 0xFF454E5E)
    val ExpenseName = pick(0xFFFFA1AD, 0xFF9B1B33)
    val IncomeName = pick(0xFF5EE9B5, 0xFF055D39)
    val TransferArrow = pick(0xFF00BCFF, 0xFF26536F)
    val BankMarkBg = pick(0xFFD9EEF7, 0xFFE1F5FE)
    val BankMarkBorder = pick(Color(0xFF94A3B8).copy(alpha = 0.45f), Color(0xFF94A3B8).copy(alpha = 0.35f))

    // جعبهٔ «شماره سند / روش / کارمزد / پروژه / عضو».
    val MetaBg = pick(0xFF181B20, 0xFFEEF3F6)
    val MetaBorder = pick(0xFF3F4A57, 0xFFC8D5DE)
    val DocNumber = pick(0xFFFFD230, 0xFF614C1D)
    val MetaValue = pick(0xFFCBD5E1, 0xFF26343E)

    /** نشان روش (`F`): متن، زمینه، حاشیه. */
    val MethodCash = ChipColors(pick(Emerald500.copy(alpha = 0.1f), Color(0xFFE3F1EB)), pick(0xFF00D492, 0xFF14574A), pick(Emerald500.copy(alpha = 0.2f), Color(0xFF9BCFBA)), FontWeight.Bold)
    val MethodBank = ChipColors(pick(Sky500.copy(alpha = 0.1f), Color(0xFFE8F1F6)), pick(0xFF00BCFF, 0xFF26536F), pick(Sky500.copy(alpha = 0.2f), Color(0xFFB6CCD9)), FontWeight.Bold)
    val MethodCheck = ChipColors(pick(Amber500.copy(alpha = 0.1f), Color(0xFFF5EFE0)), pick(0xFFFFB900, 0xFF614C1D), pick(Amber500.copy(alpha = 0.2f), Color(0xFFD9C28C)), FontWeight.Bold)
    val Fee = ChipColors(pick(Amber500.copy(alpha = 0.15f), Color(0xFFF5EFE0)), pick(0xFFFFD230, 0xFF614C1D), pick(Amber500.copy(alpha = 0.3f), Color(0xFFD9C28C)), FontWeight.Bold)
    val Compound = ChipColors(pick(Violet500.copy(alpha = 0.15f), Color(0xFFEDE7FB)), pick(0xFFC4B4FF, 0xFF5B3BA8), pick(Violet500.copy(alpha = 0.3f), Color(0xFFC9B6F2)), FontWeight.Bold)

    // شرح، ردیف‌های مرکب و پیوست (در seed9 نیستند؛ از کلاس‌های تیل‌ویند R9 و پالت روشن هم‌نقش).
    val NoteBg = pick(Color(0xFF181B20).copy(alpha = 0.6f), Color(0xFFEEF3F6))
    val NoteBorder = pick(Color(0xFF46515F).copy(alpha = 0.4f), Color(0xFFC8D5DE))
    val NoteInnerBg = pick(Color(0xFF0B111A).copy(alpha = 0.4f), Color(0xFFF8FAFB))
    val NoteText = pick(0xFFCBD5E1, 0xFF334155)
    val Attachment = pick(0xFF00D492, 0xFF14574A)

    // سطر عطف/اصلاح (`data-hesabno-footnote-kind`، 202/235).
    val ReversalNote = ChipColors(pick(0xFF332B20, 0xFFFFF7E8), pick(0xFFF2C77C, 0xFF8A5C16), pick(0xFF6C5637, 0xFFE7C995), FontWeight.ExtraBold)
    val CorrectedNote = ChipColors(pick(0xFF342327, 0xFFFFF1F2), pick(0xFFF0B1BA, 0xFF9F3844), pick(0xFF70464D, 0xFFF0C2C7), FontWeight.ExtraBold)
    val NoteTextWeight = weight(FontWeight.Normal, FontWeight.Medium)

    // دکمه‌های پایین کارت (080: `data-hesabno-action-kind`).
    val Edit = ActionColors(pick(0xFF123A2C, 0xFFE8F8EF), pick(0xFF267653, 0xFF86EFAC), pick(0xFFA7F3D0, 0xFF075B4A), pick(0xFF00D492, 0xFF007B40))
    val Correction = ActionColors(pick(0xFF422D16, 0xFFFFF7ED), pick(0xFFA16207, 0xFFFDBA74), pick(0xFFFCD9A0, 0xFF834113), pick(0xFFFFB900, 0xFF986F14))
    val Delete = ActionColors(pick(0xFF451B24, 0xFFFFF1F2), pick(0xFF9F384B, 0xFFFDA4AF), pick(0xFFFECDD3, 0xFFA41339), pick(0xFFFF637E, 0xFFC91C36))
    /** «سند اصلاحی #N» (سند اصلاح‌شده): `bg-amber-500/10`، `rounded-lg`، `font-bold`. */
    val Linked = ActionColors(pick(Amber500.copy(alpha = 0.1f), Color(0xFFFFF7ED)), pick(Amber500.copy(alpha = 0.3f), Color(0xFFFDBA74)), pick(0xFFFFD230, 0xFF834113), pick(0xFFFFB900, 0xFF986F14))
    val ActionWeight = weight(FontWeight.ExtraBold, FontWeight.Medium)
    val LinkedWeight = weight(FontWeight.Bold, FontWeight.Medium)

    // بخش چک (فقط نمایش؛ دکمه‌ها در C-4).
    val CheckBg = pick(Amber500.copy(alpha = 0.05f), Color(0xFFF5EFE0))
    val CheckBorder = pick(Amber500.copy(alpha = 0.2f), Color(0xFFD9C28C))
    val CheckTitle = pick(0xFFFFB900, 0xFF614C1D)
    val CheckIcon = pick(0xFFFFB900, 0xFF986F14)
    val CheckGridBg = pick(0xFF181B20, 0xFFEEF3F6)
    val CheckGridBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val CheckDue = pick(0xFFFFD230, 0xFF614C1D)
    val CheckBank = pick(0xFFE5E7EB, 0xFF475569)
    val CheckLinked = pick(0xFF00D492, 0xFF055D39)
    val CheckPass = ActionColors(pick(Emerald500.copy(alpha = 0.2f), Color(0xFFE3F1EB)), pick(Emerald500.copy(alpha = 0.3f), Color(0xFF9BCFBA)), pick(0xFF5EE9B5, 0xFF14574A), pick(0xFF00D492, 0xFF167257))
    val CheckBounce = ActionColors(pick(0xFF422D16, 0xFFFFF7ED), pick(0xFFA16207, 0xFFFDBA74), pick(0xFFFCD9A0, 0xFF933313), pick(0xFFFFB900, 0xFF9A3412))
    val CheckOpen = pick(0xFFFFB900, 0xFF614C1D)
    val CheckOpenIcon = pick(0xFFFFB900, 0xFF986F14)

    /** وضعیت چک (`A.check.status`): متن، زمینه، حاشیه. */
    fun checkStatus(status: String?): ChipColors = when (status) {
        "cleared" -> ChipColors(pick(Emerald500.copy(alpha = 0.1f), Color(0xFFE3F1EB)), pick(0xFF00D492, 0xFF14574A), pick(Emerald500.copy(alpha = 0.3f), Color(0xFF9BCFBA)), FontWeight.Bold)
        "bounced" -> ChipColors(pick(Rose500.copy(alpha = 0.1f), Color(0xFFF7E8E9)), pick(0xFFFF637E, 0xFF9F3844), pick(Rose500.copy(alpha = 0.3f), Color(0xFFE2B4BA)), FontWeight.Bold)
        "in_bank" -> ChipColors(pick(Sky500.copy(alpha = 0.1f), Color(0xFFE8F1F6)), pick(0xFF00BCFF, 0xFF26536F), pick(Sky500.copy(alpha = 0.3f), Color(0xFFB6CCD9)), FontWeight.Bold)
        "refunded" -> ChipColors(pick(Purple500.copy(alpha = 0.1f), Color(0xFFEDE7FB)), pick(0xFFC27AFF, 0xFF5B3BA8), pick(Purple500.copy(alpha = 0.3f), Color(0xFFC9B6F2)), FontWeight.Bold)
        else -> ChipColors(pick(Amber500.copy(alpha = 0.1f), Color(0xFFF5EFE0)), pick(0xFFFFB900, 0xFF614C1D), pick(Amber500.copy(alpha = 0.3f), Color(0xFFD9C28C)), FontWeight.Bold)
    }

    // پنجره‌های وسط‌صفحه (پنجرهٔ حذف فهرست `P(A)`، فرم `data-hesabno-delete-confirm`، قفل `showNotice`).
    val Scrim = pick(Color(0xFF020817).copy(alpha = 0.45f), Color(0xFF0F172A).copy(alpha = 0.6f))
    val DialogBg = pick(0xFF181B20, 0xFFFFFFFF)
    val FormDialogBg = pick(0xFF181B20, 0xFFEEF3F6)
    val DialogBorder = pick(0xFF39414D, 0xFFE2E8F0)
    val DialogTitle = pick(0xFFF8FAFC, 0xFF26343E)
    val DialogMuted = pick(0xFF94A3B8, 0xFF475569)
    val DialogMutedWeight = weight(FontWeight.Normal, FontWeight.Medium)
    val DialogIconBg = pick(Rose500.copy(alpha = 0.15f), Color(0xFFF7E8E9))
    val DialogIconBorder = pick(Rose500.copy(alpha = 0.3f), Color(0xFFE2B4BA))
    val DialogIcon = pick(0xFFFF637E, 0xFFB23A4B)
    val DialogBoxBg = pick(0xFF101214, 0xFFF1F5F9)
    val DialogBoxBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val DialogAmount = pick(0xFFE5E7EB, 0xFF475569)
    val DialogDate = pick(0xFFB9CBD4, 0xFF475569)
    val DialogWarning = pick(Color(0xFFFFA1AD).copy(alpha = 0.9f), Color(0xFF6F4E5E))
    val DialogWarningWeight = weight(FontWeight.Medium, FontWeight.Medium)
    val DialogText = pick(0xFFCBD5E1, 0xFF475569)
    val DialogTextWeight = weight(FontWeight.Normal, FontWeight.Medium)
    val Confirm = Color(0xFFEC003F)
    val ConfirmTextWeight = weight(FontWeight.Bold, FontWeight.Medium)
    val CancelBg = pick(0xFF252A32, 0xFFE1E8ED)
    val CancelText = pick(0xFFCBD5E1, 0xFF475569)

    // پنجرهٔ قفل 201.
    val NoticeBg = pick(0xFF181B20, 0xFFFFFFFF)
    val NoticeBorder = pick(Amber500.copy(alpha = 0.3f), Color(0xFFE2E8F0))
    val NoticeTitle = pick(0xFFFEE685, 0xFF575545)
    val NoticeText = pick(0xFFCBD5E1, 0xFF4B5A68)
    val NoticeListBg = pick(0xFF101214, 0xFFF1F5F9)
    val NoticeListBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val NoticeListText = pick(0xFFCBD5E1, 0xFF455362)
    val NoticeButtonBg = pick(0xFF44403B, 0xFF0F172A)
    val NoticeButtonText = pick(0xFFF8FAFC, 0xFFFFFFFF)

    // پنجرهٔ لغو سند وابسته (201 + 235 `--hesabno-linked-cancel-*`).
    val CancelPanelBg = pick(0xFF1C1917, 0xFFF8FBFD)
    val CancelPanelBorder = pick(Color(0xFFF43F5E).copy(alpha = 0.45f), Color(0xFFE2B4BA))
    val CancelTitle = pick(0xFFFECDD3, 0xFFB23A4B)
    val CancelDesc = pick(0xFFD6D3D1, 0xFF526675)
    val CancelRefBg = pick(0xFF0C0A09, 0xFFEDF2F5)
    val CancelRefBorder = pick(0xFF57534E, 0xFFC8D5DE)
    val CancelRefText = pick(0xFFE7E5E4, 0xFF334155)
    val CancelError = pick(0xFFFDA4AF, 0xFFB23A4B)
    val CancelConfirm = pick(0xFFEC003F, 0xFFC75C6C)
    val CancelCloseBg = pick(0xFF44403C, 0xFFE1E8ED)
    val CancelCloseText = pick(0xFFF5F5F4, 0xFF334155)

    companion object {
        private val Emerald500 = Color(0xFF00BC7D)
        private val Amber500 = Color(0xFFFE9A00)
        private val Sky500 = Color(0xFF00A6F4)
        private val Rose500 = Color(0xFFFF2056)
        private val Violet500 = Color(0xFF8E51FF)
        private val Purple500 = Color(0xFFAD46FF)

        val Dark = TransactionCardPalette(isLight = false)
        val Light = TransactionCardPalette(isLight = true)

        /** فقط "light" روشن است (`pg`). */
        fun forTheme(themeRaw: String?): TransactionCardPalette = if (themeRaw == "light") Light else Dark
    }
}
