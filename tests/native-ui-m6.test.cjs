'use strict';
// UI-M6 (تأیید مالک ۲۰۲۶-۱۲-۳۱ ۱۱:۴۱): B197 (N21) کد حساب هیچ‌جا نشان داده نمی‌شود؛ B198 (N23) فقط یک صفحه‌کلید (مبلغ برنامه یا سیستم)؛
// N22 «گزارش‌ها» (منوی پیشرفته) و «بیشتر» بی قاب دربرگیرنده، کارت‌های نرم جدا و کاشی آیکون ته‌رنگ بی حلقه/نقطه.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';
const feature = `${ui}/feature`;
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

const walk = (dir) => fs.readdirSync(path.join(root, dir), { withFileTypes: true }).flatMap((e) =>
  e.isDirectory() ? walk(`${dir}/${e.name}`) : e.name.endsWith('.kt') ? [`${dir}/${e.name}`] : []);

test('B197: the WebView 099/182 rules are mirrored by a shared display helper', () => {
  const helper = code('app/src/main/java/com/maymoney/app/core/format/AccountCodeDisplay.kt');
  assert.match(helper, /fun visible\(text: String\?\): String\?/);
  assert.match(helper, /fun detailCount\(count: Int\): String = "تفصیلی "/);
  assert.match(helper, /حساب تفصیلی\|زیرمجموعه/);
  // 099 لایه‌ها همچنان مرجع‌اند.
  assert.match(read('webview-reference/assets/src/scripts/099-hesabno-hide-account-code-metadata.js'), /کد حساب هیچ‌جا به کاربر نشان داده نمی‌شود/);
});

test('B197: no screen renders an account code (badges, «کد X», «کدینگ سرفصل», «(code)») anywhere in the native UI', () => {
  for (const f of walk(feature)) {
    const src = code(f);
    assert.doesNotMatch(src, /"کد \$|"کد: " \+|"کدینگ سرفصل: |"کد \$\{|CodeBadge\(/, f);
    assert.doesNotMatch(src, /WebText\("\(\$it\)"/, f);
    assert.doesNotMatch(src, /\.code\?\.(?:takeIf|let)\s*\{[^}]*WebText/, f);
    assert.doesNotMatch(src, /codeText\b/, f);
  }
  // فرم سند مرکب: ردیف‌ها نام کامل بی کد (N21: «میلی گلد 140506»).
  assert.doesNotMatch(code(`${feature}/addtransaction/CompoundLegUi.kt`), /val code/);
  assert.doesNotMatch(code(`${feature}/addtransaction/DocumentFormSections.kt`), /leg\.code/);
  // سرفصل حساب‌ها: فقط «تفصیلی N».
  const accounts = code(`${feature}/accounts/AccountsFormatter.kt`);
  assert.match(accounts, /if \(childCount > 0\) AccountCodeDisplay\.detailCount\(childCount\) else null/);
  assert.doesNotMatch(accounts, /showsCode/);
  // ترازنامه: کد ردیف null.
  assert.match(code(`${feature}/reports/TrialBalanceViewModel.kt`), /null, \/\/ B197/);
  assert.doesNotMatch(code(`${feature}/reports/TrialBalanceScreen.kt`), /line\.code/);
  // «N حساب تفصیلی» / «N زیرمجموعه» ⇒ «تفصیلی N» و زیرعنوان «کد X» انتخابگر خلاصهٔ مالی پنهان.
  assert.match(code(`${feature}/reports/ExpenseIncomeViewModel.kt`), /donutCount = AccountCodeDisplay\.visible\(/);
  assert.match(code(`${feature}/reports/BalancesViewModel.kt`), /AccountCodeDisplay\.visible\("\$\{ReportCalendar\.fa\(r\.children\.size\)\} زیرمجموعه"\)/);
  assert.match(code(`${feature}/reports/FinancialSummaryViewModel.kt`), /subtitle = AccountCodeDisplay\.visible\(r\.subtitle\)\.orEmpty\(\)/);
});

test('B197: exports and backups keep the account code exactly like WebView (file content, not app UI)', () => {
  assert.match(code('app/src/main/java/com/maymoney/app/domain/usecase/exports/BalancesExportRules.kt'), /"کد حساب" to te\(m\.code\.orEmpty\(\)\)/);
  assert.match(code('app/src/main/java/com/maymoney/app/domain/usecase/exports/TrialBalanceExportRules.kt'), /"کد حساب" to te\(p\.code\.orEmpty\(\)\)/);
  assert.match(code('app/src/main/java/com/maymoney/app/data/backup/BackupExcelWriter.kt'), /"کد حساب" to te\(text\(j\["code"\]\)\)/);
});

test('B198: the app keypad and the system IME are never open together (WebView 214 dismissNativeKeyboard / handleFocusIn)', () => {
  const guard = code(`${ui}/components/KeypadImeGuard.kt`);
  assert.match(guard, /focus\.clearFocus\(force = true\)/);
  assert.match(guard, /keyboard\?\.hide\(\)/);
  assert.match(guard, /if \(now && !last\[0\] && isOpen\) close\(\)/);
  const hosts = {
    'addtransaction/AddTransactionScreen.kt': /closeKeypadOnTextFocus\(state\.keypad != null, onKeypadClose\)/,
    'accounts/AccountsScreen.kt': /closeKeypadOnTextFocus\(state\.keypad != null, actions\.onKeypadClose\)/,
    'budgets/BudgetsScreen.kt': /closeKeypadOnTextFocus\(state\.keypad != null, actions\.onKeypadClose\)/,
    'loans/LoansScreen.kt': /closeKeypadOnTextFocus\(state\.keypad != null\) \{ dialogs\?\.keypadClose\?\.invoke\(\) \}/,
    'recurring/RecurringScreen.kt': /closeKeypadOnTextFocus\(state\.keypad != null\) \{ dialogs\?\.keypadClose\?\.invoke\(\) \}/,
  };
  for (const [f, re] of Object.entries(hosts)) {
    const src = code(`${feature}/${f}`);
    assert.match(src, /KeypadImeGuard\(state\.keypad != null\)/, f);
    assert.match(src, re, f);
  }
  // هر میزبان صفحه‌کلید مبلغ نگهبان دارد.
  for (const f of walk(feature)) {
    if (!/AmountKeypadPanel\(\s*$/m.test(code(f)) || f.endsWith('AmountKeypadPanel.kt')) continue;
    const host = f.replace(/LoanDialogs\.kt$/, 'LoansScreen.kt').replace(/RecurringOverlays\.kt$/, 'RecurringScreen.kt')
      .replace(/BudgetFormScreen\.kt$/, 'BudgetsScreen.kt');
    assert.match(code(host), /KeypadImeGuard\(/, host);
  }
  // فیلد مبلغ فرم ثبت TextField نیست (فقط لمس ⇒ صفحه‌کلید برنامه).
  assert.match(code(`${feature}/addtransaction/AddTransactionScreen.kt`), /AmountPanel\(state, fieldErrors\["amount"\], check != null\) \{ onOpenKeypad\(1\) \}/);
});

test('N22: advanced reports menu and «بیشتر» have no outer frame, soft separate cards and tinted icon tiles without rings/dots', () => {
  const menu = code(`${feature}/reports/AdvancedReportsMenu.kt`);
  assert.match(menu, /Column\(Modifier\.fillMaxWidth\(\), verticalArrangement = Arrangement\.spacedBy\(MENU_GAP\)\)/);
  assert.match(menu, /\.softCard\(extras\.isLight, RoundedCornerShape\(14\.dp\), extras\.MenuRow\)/);
  assert.doesNotMatch(menu, /MenuCard|MenuBorders|Color\.White\.copy\(alpha = 0\.3f\)|\.border\(/);
  const extras = code(`${feature}/reports/ReportsExtrasPalette.kt`);
  assert.match(extras, /MenuCard = null, MenuCardBorder = null, MenuRow = Color\(0xFF19202A\)/);
  const more = code(`${feature}/more/MoreScreen.kt`);
  assert.match(more, /Column\(Modifier\.fillMaxWidth\(\)\) \{\n\s*sections\.forEachIndexed/);
  assert.doesNotMatch(more, /palette\.ListCard|IconBoxBorder|EmojiBoxBorder/);
  const palette = code(`${feature}/more/MorePalette.kt`);
  assert.equal((palette.match(/ListCard = null, ListBorder = null/g) || []).length, 2);
  assert.equal((palette.match(/ItemGap = 7\.5f/g) || []).length, 2);
});
