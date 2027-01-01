'use strict';
// نمونهٔ طراحی ۷ (UI-M7، تأیید مالک ۲۰۲۶-۱۲-۳۱): B199 پشتیبان خودکار روزانه (قابلیت تازه، فقط Native) و B200–B203 بستن شکاف‌های UI-M5
// («ریال» کم‌رنگ در کمک‌کننده‌های متن صفحه‌ها، صفر کم‌رنگ تم روشن، برگه‌های فیلتر به سبک تأییدشده، دکمه‌های ثانویهٔ باقی‌مانده).
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const app = 'app/src/main/java/com/maymoney/app';
const feature = `${app}/ui/feature`;
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('B199: the auto backup reuses the manual JSON backup, keeps 7 daily files in app-private storage and skips empty/first-run', () => {
  const rules = code(`${app}/domain/usecase/backup/AutoBackupRules.kt`);
  assert.match(rules, /const val KEEP = 7/);
  assert.match(rules, /const val DIRECTORY = "auto-backups"/);
  // N20 (owner-approved 2026-12-31): new files use the shared MyMoney_<yyyy-MM-dd>_<HH-mm>.json name; the B199 name stays recognised.
  assert.match(rules, /return "\$LEGACY_PREFIX\$y-\$mo-\$d\$SUFFIX"/);
  const use = code(`${app}/domain/usecase/backup/AutoBackupUseCase.kt`);
  assert.match(use, /backups\.manualBackup\(stamp\)/, 'same JSON envelope as «دانلود فایل پشتیبان (JSON)» so the existing restore reads it');
  assert.match(use, /OnboardingRules\.launch\(onboarding\.source\(\)\) == OnboardingLaunch\.NONE/);
  assert.match(use, /AutoBackupRules\.isEmpty\(export\.accounts, export\.documents\)/);
  assert.match(use, /BackupNameRules\.uniqueName\(stamp, files\.list\(\)\.map \{ it\.name \}\)/);
  assert.match(use, /AutoBackupRules\.retentionVictims\(files\.list\(\)\.map \{ it\.name \}\)\.forEach \{ files\.delete\(it\) \}/);
  assert.doesNotMatch(use, /recordManualBackup|markBackupDate|hesabno:/, 'never touches user data keys or the exported-files archive');
  const keys = read(`${app}/domain/model/DevicePreferenceKey.kt`);
  for (const k of ['auto_backup_enabled', 'auto_backup_last_ts', 'auto_backup_last_label']) assert.ok(keys.includes(`"${k}"`), k);
  const container = code(`${app}/di/AppContainer.kt`);
  assert.match(container, /AutoBackupFileRepositoryImpl\(java\.io\.File\(appContext\.filesDir, dir\)\)/);
  assert.match(container, /AutoBackupRules\.DIRECTORY \+ "-preview"/);
  const store = code(`${app}/data/repository/AutoBackupFileRepositoryImpl.kt`);
  assert.match(store, /File\(directory, "\$name\.tmp"\)/);
  assert.match(store, /withContext\(io\)/);
});

test('B199: WorkManager daily job only in the installed app with an app-open fallback, never on the main thread', () => {
  const gradle = read('app/build.gradle');
  assert.match(gradle, /nativeAppImplementation 'androidx\.work:work-runtime-ktx:2\.9\.1'/);
  assert.match(gradle, /releaseImplementation 'androidx\.work:work-runtime-ktx:2\.9\.1'/);
  assert.doesNotMatch(gradle, /^\s*implementation 'androidx\.work/m, 'debug/test classpath stays free of WorkManager');
  const worker = code('app/src/nativeApp/java/com/maymoney/app/nativeapp/AutoBackupWorker.kt');
  assert.match(worker, /enqueueUniquePeriodicWork\(UNIQUE_NAME, ExistingPeriodicWorkPolicy\.KEEP, request\)/);
  assert.match(worker, /PeriodicWorkRequestBuilder<AutoBackupWorker>\(24, TimeUnit\.HOURS\)/);
  assert.match(worker, /AutoBackupTrigger\.APP_OPEN/);
  const activity = code('app/src/nativeApp/java/com/maymoney/app/nativeapp/NativeAppActivity.kt');
  assert.match(activity, /AutoBackupWorker\.schedule\(applicationContext\)/);
  assert.match(activity, /reminderScope\.launch \{ AutoBackupWorker\.onAppOpened\(applicationContext\) \}/);
  for (const f of ['app/src/nativeApp/java/com/maymoney/app/nativeapp/AutoBackupWorker.kt', `${app}/domain/usecase/backup/AutoBackupUseCase.kt`,
    `${app}/data/repository/AutoBackupFileRepositoryImpl.kt`]) {
    assert.doesNotMatch(code(f), /hesabno:currency|kv_store/, f);
  }
});

test('B199: «پشتیبان خودکار» is appended at the end of the backup tab and reuses the restore and save flows', () => {
  const screen = code(`${feature}/backup/BackupScreen.kt`);
  const tab = screen.slice(screen.indexOf('private fun BackupTabContent('), screen.indexOf('private fun AutoBackupSection('));
  assert.ok(tab.indexOf('BackupSafetyButton') < tab.indexOf('AutoBackupSection(state, p, actions)'), 'new section after the reset card');
  assert.match(screen, /"پشتیبان خودکار"/);
  assert.match(screen, /AutoAction\("بازگردانی"/);
  assert.match(screen, /AutoAction\("ذخیره \/ اشتراک"/);
  const vm = code(`${feature}/backup/BackupViewModel.kt`);
  assert.match(vm, /fun restoreAuto\(name: String\)[\s\S]*?analyze\(auto\.read\(name\)\)/, 'same analyze ⇒ confirm ⇒ restore path');
  assert.match(vm, /post\(BackupRequest\.SaveJson\(name, text\)\)/);
  assert.match(vm, /if \(pendingAutoSave != null\) \{/);
  const host = code('app/src/debug/java/com/maymoney/app/nativepreview/BackupEffects.kt');
  for (const c of ['onAutoToggle = vm::toggleAuto', 'onAutoRestore = vm::restoreAuto', 'onAutoSave = vm::saveAuto']) assert.ok(host.includes(c), c);
  assert.match(read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt'), /autoBackup = container\.autoBackup,/);
});

test('B200: screen text helpers draw «ریال» like the shared amount component (smaller/lighter, zero muted)', () => {
  const design = code(`${feature}/home/HomeDesign.kt`);
  assert.match(design, /internal fun styledAmounts\(text: String, sizePx: Float, color: Color, muted: Color\): Pair<AnnotatedString, Color>/);
  assert.match(design, /internal fun amountStyled\(text: String, sizePx: Float, color: Color\): Pair<AnnotatedString, Color> =/);
  const helpers = {
    'budgets/BudgetsScreen.kt': 'CardText', 'cheques/ChequesScreen.kt': 'WrapText', 'cheques/ChequeDialogs.kt': 'Para', 'loans/LoansScreen.kt': 'WrapText',
    'fiscal/FiscalText.kt': 'FT', 'projects/ProjectFamilyScreen.kt': 'T', 'recurring/RecurringScreen.kt': 'T', 'reports/BalancesScreen.kt': 'WrapTitle',
    'reports/ExpenseIncomeScreen.kt': 'Txt', 'reports/FinancialSummaryScreen.kt': 'Para', 'reports/TrialBalanceScreen.kt': 'Text1',
    'payambank/PayambankWriteViews.kt': 'Para', 'transactions/TransactionExpandedCard.kt': 'CardText', 'transactions/TransactionActionDialogs.kt': 'DialogText',
  };
  for (const [f, fn] of Object.entries(helpers)) {
    const src = code(`${feature}/${f}`);
    const body = src.slice(src.indexOf(`fun ${fn}(`));
    assert.match(body.slice(0, 1500), /val \(amountText, amountColor\) = com\.maymoney\.app\.ui\.feature\.home\.amountStyled\(text, /, `${f} ${fn}`);
  }
  // قفل و اجرای اول رنگ و متن خودشان (بی سبک مبلغ).
  for (const f of ['lock/LaunchLockScreen.kt', 'onboarding/OnboardingScreen.kt', 'onboarding/OnboardingWizardScreen.kt']) {
    assert.match(code(`${feature}/${f}`), /LocalAmountStyling provides false/, f);
  }
});

test('B201: every rolled-out screen root provides the home palette of its own theme (zero amounts no longer dark grey on light)', () => {
  const roots = ['accounts/AccountsScreen.kt', 'addtransaction/AccountPickerSheet.kt', 'budgets/BudgetsScreen.kt', 'budgets/BudgetFormScreen.kt',
    'cheques/ChequesScreen.kt', 'cheques/ChequeDialogs.kt', 'loans/LoansScreen.kt', 'loans/LoanFormScreen.kt', 'loans/LoanDialogs.kt',
    'payambank/PayambankScreen.kt', 'recurring/RecurringScreen.kt', 'recurring/RecurringOverlays.kt', 'fiscal/FiscalYearsScreen.kt',
    'exported/ExportedFilesScreen.kt', 'projects/ProjectFamilyScreen.kt', 'settings/SettingsScreen.kt', 'settings/SettingsDialogParts.kt',
    'profile/ProfileScreen.kt', 'permissions/PermissionsScreen.kt', 'permissions/SmsSampleScreen.kt', 'homewidgets/HomeWidgetsDialog.kt', 'backup/BackupScreen.kt'];
  for (const f of roots) assert.match(code(`${feature}/${f}`), /LocalHomePalette provides com\.maymoney\.app\.ui\.feature\.home\.homePaletteFor\(/, f);
  assert.match(code(`${feature}/home/HomePalette.kt`), /val AmountMuted = pick\(0xFF5F6B7A, 0xFF9AA6B2\)/);
});

test('B202: filter sheets in the approved sheet style (soft lines, white light surface, AppButton surfaces, tonal secondary)', () => {
  const pal = code(`${feature}/transactions/TransactionFilterPalette.kt`);
  assert.doesNotMatch(pal, /0xFF39414D|0xFFC8D5DE|0xFF44403C|0xFF0075FF|0xFF99C8FF/);
  assert.match(pal, /val Sheet = pick\(0xFF181B20, 0xFFFFFFFF\)/);
  const sheet = code(`${feature}/transactions/TransactionFilterSheet.kt`);
  assert.match(sheet, /\.appButtonTonal\(palette\.AdvancedIcon, shape\)/);
  assert.match(sheet, /\.appButtonSurface\(palette\.Apply, shape\)/);
  assert.match(code(`${feature}/transactions/TransactionAdvancedFilterPage.kt`), /\.appButtonSurface\(palette\.Apply, RoundedCornerShape\(11\.25\.dp\)\)/);
  const statement = code(`${feature}/reports/StatementScreen.kt`);
  assert.match(statement, /\.softCard\(p\.isLight, RoundedCornerShape\(22\.5\.dp\), p\.Box900\)/);
  assert.match(statement, /\.appButtonSurface\(p\.ChipActive, RoundedCornerShape\(15\.dp\)\)/);
  assert.match(code(`${feature}/reports/TrialBalanceScreen.kt`), /\.softCard\(p\.light, RoundedCornerShape\(15\.dp\), p\.Card\)/);
});

test('B203: remaining cancel/secondary buttons use the approved tonal secondary style (same size, no outline)', () => {
  const sites = {
    'accounts/AccountFormScreen.kt': /\.appButtonTonal\(p\.DialogText, /, 'addtransaction/DocumentFormSections.kt': /\.appButtonTonal\(AddTransactionColors\.Label, /,
    'backup/BackupActionsUi.kt': /\.appButtonTonal\(a\.PinCancelText, /, 'backup/BackupScreen.kt': /\.appButtonTonal\(p\.CutText, /, // N20: «خروج از حساب» (the SAF «تغییر مسیر» button is gone)
    'budgets/BudgetFormScreen.kt': /\.appButtonTonal\(p\.CancelText, /, 'cheques/ChequeDialogs.kt': /\.appButtonTonal\(p\.CancelText, /,
    'exported/ExportedFilesScreen.kt': /\.appButtonTonal\(p\.CancelText, /, 'fiscal/FiscalDialogs.kt': /Modifier\.appButtonTonal\(color, /,
    'loans/LoanDialogs.kt': /\.appButtonTonal\(p\.CancelText, /, 'payambank/PayambankN31Views.kt': /\.appButtonTonal\(w\.Label, /, // N31: «انصراف» فرم تازهٔ الگو
    'recurring/RecurringOverlays.kt': /\.appButtonTonal\(p\.Sub, /, 'reports/FinancialSummaryScreen.kt': /\.appButtonTonal\(p\.CancelText, /,
    'reports/ReportRangePickerSheet.kt': /\.appButtonTonal\(extras\.CancelText, /, 'transactions/TransactionActionDialogs.kt': /\.appButtonTonal\(text, /,
  };
  for (const [f, re] of Object.entries(sites)) assert.match(code(`${feature}/${f}`), re, f);
  assert.equal((code(`${feature}/fiscal/FiscalDialogs.kt`).match(/tonal = true, onClick/g) || []).length, 3);
});
