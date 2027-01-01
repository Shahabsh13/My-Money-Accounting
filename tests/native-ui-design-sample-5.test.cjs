'use strict';
// نمونهٔ طراحی ۵ (UI-M5، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۹:۴۸): گسترش فقط‌ظاهری زبان طراحی UI-M2..M4 به همهٔ صفحه‌های باقی‌مانده (کارت نرم با سایه
// بی حاشیهٔ سنگین، دکمه‌ها به سبک دکمهٔ ثبت UI-M1، خطوط نرم فیلدها، «ریال» کوچک‌تر/کم‌رنگ‌تر همه‌جا) + N19 (نوار باریک تراز سند مرکب).
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';
const feature = `${ui}/feature`;
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('UI-M5: shared soft-surface helpers (card, outline, field, button surface) and global Rial styling', () => {
  const design = code(`${feature}/home/HomeDesign.kt`);
  assert.match(design, /internal fun Modifier\.softCard\(isLight: Boolean, shape: Shape, darkSurface: Color\?, elevationScale: Float = 1f, lightSurface: Color\? = null\): Modifier/);
  assert.match(design, /\.background\(if \(isLight\) lightSurface \?: p\.CardSurface else darkSurface \?: p\.CardSurface\)/);
  assert.match(design, /internal fun softOutline\(isLight: Boolean\): Color = if \(isLight\) Color\(0x1F0F2A3A\) else Color\(0x17FFFFFF\)/);
  // «ریال» کوچک‌تر و کم‌رنگ‌تر در همهٔ صفحه‌ها (پیش‌تر فقط خانه).
  assert.match(design, /val LocalAmountStyling = staticCompositionLocalOf \{ true \}/);
  const button = code(`${ui}/components/AppButton.kt`);
  assert.match(button, /fun Modifier\.appButtonSurface\(color: Color, shape: androidx\.compose\.ui\.graphics\.Shape, enabled: Boolean = true\): Modifier/);
  assert.match(button, /Brush\.verticalGradient\(listOf\(lerp\(color, Color\.White, 0\.10f\), color\)\)/);
});

test('UI-M5: no heavy CSS outline colours left on border roles of the rolled-out palettes (dark #39414D/#46515F, light #C8D5DE)', () => {
  const dir = path.join(root, feature);
  const skip = new Set(['home', 'lock', 'onboarding']);
  for (const pkg of fs.readdirSync(dir)) {
    if (skip.has(pkg)) continue;
    for (const f of fs.readdirSync(path.join(dir, pkg)).filter((n) => /Palette.*\.kt$|Colors\.kt$/.test(n))) {
      const src = code(`${feature}/${pkg}/${f}`);
      const heavy = src.match(/\b\w*Border\w*\s*=\s*(?:Color|c|pick)\([^)]*(?:0xFF39414D|0xFF46515F|0xFFC8D5DE|0x39414D|0x46515F|0xC8D5DE)\b[^)]*\)/g) || [];
      assert.deepEqual(heavy.filter((h) => !/Error/.test(h)), [], `${pkg}/${f}`);
    }
  }
});

test('UI-M5: cards of every rolled-out screen are soft surfaces (shadow, no heavy outline)', () => {
  const files = [
    'addtransaction/AddTransactionScreen.kt', 'addtransaction/DocumentFormSections.kt', 'addtransaction/CheckFormSections.kt', 'addtransaction/AccountPickerSheet.kt',
    'accounts/AccountsScreen.kt', 'accounts/AccountFormScreen.kt',
    'cheques/ChequesScreen.kt', 'cheques/ChequeDialogs.kt', 'loans/LoansScreen.kt', 'loans/LoanFormScreen.kt', 'loans/LoanDialogs.kt',
    'budgets/BudgetsScreen.kt', 'recurring/RecurringScreen.kt', 'recurring/RecurringOverlays.kt',
    'payambank/PayambankScreen.kt', 'payambank/PayambankWriteViews.kt', 'permissions/PermissionsScreen.kt',
    'projects/ProjectFamilyScreen.kt', 'profile/ProfileScreen.kt',
    'settings/SettingsScreen.kt', 'settings/NotificationsDialog.kt', 'settings/SettingsDialogParts.kt', 'backup/BackupScreen.kt', 'backup/BackupActionsUi.kt', 'exported/ExportedFilesScreen.kt',
    'fiscal/FiscalYearsScreen.kt', 'fiscal/FiscalDialogs.kt',
    'reports/ReportRangePickerSheet.kt', 'transactions/TransactionActionDialogs.kt',
    'reports/ReportsScreen.kt', 'reports/ReportsComponents.kt', 'reports/BalancesScreen.kt', 'reports/ExpenseIncomeScreen.kt', 'reports/FinancialSummaryScreen.kt',
    'more/MoreScreen.kt',
  ];
  for (const f of files) assert.match(code(`${feature}/${f}`), /\.softCard\(\w+\.isLight, /, f);
  // کارت چک: ته‌رنگ وضعیت می‌ماند (lightSurface) و حاشیهٔ وضعیت نیم‌رنگ.
  assert.match(code(`${feature}/cheques/ChequesScreen.kt`), /\.softCard\(p\.isLight, shape, bg, lightSurface = bg\)\.border\(1\.dp, border\.copy\(alpha = border\.alpha \* 0\.5f\), shape\)/);
});

test('UI-M5: primary buttons in the UI-M1 submit style, confirm dialogs use AppButton', () => {
  // B224 (۲۰۲۷-۰۱-۰۱): پنجره‌های `data-hn-dialog` این سه صفحه به کارت مشترک `ConfirmCardDialog` رفتند که همان AppButton را دارد.
  for (const f of ['accounts/AccountFormScreen.kt', 'cheques/ChequeDialogs.kt', 'payambank/PayambankWriteViews.kt']) {
    const src = code(`${feature}/${f}`);
    assert.match(src, /ConfirmCardDialog\(/, f);
    assert.doesNotMatch(src, /Color\(0xFFD1D5DB\)/, f);
  }
  const card = code(`${feature}/transactions/TransactionActionDialogs.kt`);
  assert.match(card, /fun ConfirmCardDialog\([\s\S]*?com\.maymoney\.app\.ui\.components\.AppButton\(\s*confirmLabel, onConfirm/);
  const surfaced = {
    'profile/ProfileScreen.kt': /\.appButtonSurface\(p\.SaveBg, RoundedCornerShape\(15\.dp\)\)/,
    'settings/SettingsDialogParts.kt': /\.appButtonSurface\(bg, RoundedCornerShape\(11\.25\.dp\)\)/,
    'backup/BackupScreen.kt': /\.appButtonSurface\(bg, RoundedCornerShape\(11\.25\.dp\)\)/,
    'fiscal/FiscalDialogs.kt': /\.appButtonSurface\(bg, RoundedCornerShape\(11\.25\.dp\), enabled\)/,
    'loans/LoanFormScreen.kt': /\.appButtonSurface\(p\.Submit, RoundedCornerShape\(15\.dp\)\)/,
    'projects/ProjectFamilyFormDialog.kt': /\.appButtonSurface\(p\.SubmitBg, RoundedCornerShape\(13\.dp\)\)/,
    'homewidgets/HomeWidgetsDialog.kt': /\.appButtonSurface\(p\.SaveBg, RoundedCornerShape\(15\.dp\)\)/,
    'transactions/RefundReceiptDialog.kt': /\.appButtonSurface\(p\.EmeraldSolid, RoundedCornerShape\(11\.25\.dp\)\)/,
    'cheques/ChequeDialogs.kt': /\.appButtonSurface\(p\.SaveBg, RoundedCornerShape\(11\.25\.dp\), f\.canSave\)/,
    'payambank/PayambankN31Views.kt': /\.appButtonSurface\(w\.Primary, RoundedCornerShape\(11\.25\.dp\)\)/, // N31: «افزودن به صندوق» برگهٔ «افزودن پیامک دستی»
  };
  for (const [f, re] of Object.entries(surfaced)) assert.match(code(`${feature}/${f}`), re, f);
  // دکمهٔ تأیید صفحه‌کلید مبلغ: سایهٔ نرم هم‌رنگ و بی حاشیهٔ سنگین؛ اندازه همان ۴۸dp.
  const keypad = code(`${feature}/addtransaction/AmountKeypadPanel.kt`);
  assert.match(keypad, /\.height\(48\.dp\)\s*\.shadow\(6\.dp, shape, clip = false, ambientColor = palette\.confirmTo\.copy\(alpha = 0\.35f\)/);
  assert.doesNotMatch(keypad, /\.border\(1\.dp, palette\.confirmBorder, shape\)/);
  // دکمهٔ ثبت فرم همان AppButton UI-M1.
  assert.match(code(`${feature}/addtransaction/AddTransactionScreen.kt`), /AppButton\(\s*state\.submitLabel/);
});

test('N19: compound document balance is one slim strip (balanced green / unbalanced amber with the larger side), totals dropped', () => {
  const sections = code(`${feature}/addtransaction/DocumentFormSections.kt`);
  assert.match(sections, /private fun BalancePanel\(form: CompoundFormUi, p: DocumentFormPalette\)/);
  assert.match(sections, /LucideIcon\(if \(form\.balanced\) Lucide\.Scale else Lucide\.TriangleAlert, 15\.dp, tint\)/);
  assert.match(sections, /WebText\(form\.stripText, 11\.25f, tint, FontWeight\.Bold/);
  assert.match(sections, /form\.stripSide\?\.let \{ WebText\(it, 10\.5f, tint/);
  assert.doesNotMatch(sections, /fun BalanceTotal|firstLabel|secondValue|statusText/);
  const ui = code(`${feature}/addtransaction/CompoundFormUi.kt`);
  assert.match(ui, /val stripText: String,\s*val stripSide: String\? = null,/);
  assert.doesNotMatch(ui, /badge|firstLabel|statusBalanced/);
  const fmt = code(`${feature}/addtransaction/AddTransactionFormatter.kt`);
  assert.match(fmt, /balanced -> "سند تراز است ✓" to null/);
  assert.match(fmt, /headsTotal == banksTotal -> "ناتراز" to null/);
  assert.match(fmt, /\("اختلاف " \+ money\(kotlin\.math\.abs\(headsTotal - banksTotal\)\)\) to \(if \(headsTotal > banksTotal\) "سرفصل‌ها بیشتر" else "بانک\/صندوق بیشتر"\)/);
  const vm = code(`${feature}/addtransaction/AddTransactionViewModel.kt`);
  assert.match(vm, /headsTotal = if \(expense\) balance\.destinationTotal else balance\.sourceTotal/);
  assert.match(vm, /banksTotal = if \(expense\) balance\.sourceTotal else balance\.destinationTotal/);
  assert.doesNotMatch(vm, /مجموع سرفصل‌ها:|مجموع بانک\/صندوق:|کاملاً تراز/);
  // منطق دکمهٔ ثبت همان: برچسب «تراز شده» فقط با valid.
  assert.match(vm, /valid -> if \(expense\) "ثبت نهایی پرداخت مرکب \(تراز شده\) ✓" else "ثبت نهایی دریافت مرکب \(تراز شده\) ✓"/);
});

test('UI-M5: lock and onboarding keep their own colours; Rial only (no hesabno:currency in the rollout)', () => {
  for (const f of ['lock/LaunchLockPalette.kt', 'onboarding/OnboardingPalette.kt']) {
    assert.doesNotMatch(code(`${feature}/${f}`), /isLight: Boolean get\(\) = this === Light/, f);
  }
  for (const f of ['home/HomeDesign.kt', 'addtransaction/AddTransactionFormatter.kt', 'addtransaction/DocumentFormSections.kt']) {
    assert.doesNotMatch(read(`${feature}/${f}`), /hesabno:currency/, f);
  }
});
