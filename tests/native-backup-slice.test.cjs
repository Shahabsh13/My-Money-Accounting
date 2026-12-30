// Backup slice of the installed Native build (owner decision 2026-12-29 15:48): JSON/Excel export, restore replace/merge,
// reset with/without backup and its PIN, the 205 safety restore (B152), Google Drive through the Android pickers exactly like
// MainActivity (no credentials), and the onboarding restore buttons (B147 superseded). Native never touches kv_store or
// hesabno:currency; the permanent maymoney.db is in the Auto Backup rules.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const code = (file) => read(file).replace(/\/\*[\s\S]*?\*\/|\/\/.*$/gm, '');
const TOOL = path.join(root, 'tools/js/native-backup-write-fixtures.cjs');

test('fixture tool parses (node --check) and its committed output is up to date with the real WebView code', () => {
  execFileSync(process.execPath, ['--check', TOOL]);
  execFileSync(process.execPath, [TOOL, '--check'], { encoding: 'utf8' });
  const fixture = JSON.parse(read('app/src/test/resources/backup/js-backup-write-fixtures.json'));
  assert.equal(fixture.generatedBy, 'tools/js/native-backup-write-fixtures.cjs');
  for (const name of ['reset', 'restoreReplace', 'restoreArraysMerge']) assert.ok(fixture.scenarios[name], name);
  const defaults = JSON.parse(read('app/src/main/resources/native/reset-defaults.json'));
  assert.ok(defaults['hesabno:accounts'], 'reset defaults carry the default accounts');
  assert.equal(defaults['hesabno:currency'], undefined, 'reset defaults never carry a currency');
});

test('maymoney.db (and its WAL) is in both Auto Backup rule files; the older entries stay', () => {
  for (const file of ['app/src/main/res/xml/backup_rules.xml', 'app/src/main/res/xml/data_extraction_rules.xml']) {
    const xml = read(file);
    assert.match(xml, /<include domain="database" path="maymoney\.db" \/>/, file);
    assert.match(xml, /<include domain="database" path="maymoney\.db-wal" \/>/, file);
    assert.match(xml, /hesabno_auto_backup\.json/, file);
    assert.match(xml, /hesabno_cloud_prefs\.xml/, file);
  }
  const extraction = read('app/src/main/res/xml/data_extraction_rules.xml');
  assert.equal(extraction.match(/path="maymoney\.db"/g).length, 2, 'cloud-backup and device-transfer');
});

test('host wires every backup button to the ViewModel and the Android pickers like MainActivity (no credentials)', () => {
  const host = code('app/src/debug/java/com/maymoney/app/nativepreview/BackupEffects.kt');
  for (const call of ['vm.downloadJson()', 'vm.downloadExcel()', 'vm.driveSync()', 'vm.driveChange()', 'vm.driveDisconnect()',
    'vm.restoreFromDrive()', 'vm.restoreFromDevice()', 'vm.parmisTool()', 'vm.requestReset(withBackup = true)', 'vm.requestReset(withBackup = false)',
    'onRestoreSafety = vm::restoreSafety', 'onPinSubmit = vm::pinSubmit', 'onApply = vm::apply', 'onSafeRepair = vm::safeRepair']) {
    assert.ok(host.includes(call), call);
  }
  const raw = read('app/src/debug/java/com/maymoney/app/nativepreview/BackupEffects.kt');
  assert.match(raw, /Intent\.ACTION_CREATE_DOCUMENT/);
  assert.match(raw, /content:\/\/com\.google\.android\.apps\.docs\.storage\/root/);
  assert.match(raw, /setPackage\("com\.google\.android\.apps\.docs"\)/);
  // Phase D (D-1): the Drive link keys of MainActivity's hesabno_cloud_prefs now live in Room device_preferences (same key names).
  assert.match(raw, /DevicePreferenceKey\.CLOUD_DRIVE_URI/);
  const keys = read('app/src/main/java/com/maymoney/app/domain/model/DevicePreferenceKey.kt');
  assert.match(keys, /LEGACY_CLOUD_PREFS = "hesabno_cloud_prefs"/);
  for (const key of ['cloud_drive_uri', 'cloud_drive_name', 'cloud_drive_last_sync']) {
    assert.ok(keys.includes(`"${key}"`), key);
  }
  assert.doesNotMatch(host, /GoogleSignIn|AccountManager|oauth|password/i);
  const activity = read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt');
  assert.match(activity, /writes = container\.backupWriteRepository/);
  assert.match(activity, /restoreBackup = \{ text -> container\.backupWriteRepository\.onboardingRestore\(text\) \}/);
  assert.ok(activity.indexOf('OnboardingRestoreEffects(onboardingViewModel, container.devicePreferences)') >= 0);
});

test('backup writes never touch kv_store or hesabno:currency and never change the Room schema', () => {
  const files = [
    'app/src/main/java/com/maymoney/app/data/repository/BackupWriteRepositoryImpl.kt',
    'app/src/main/java/com/maymoney/app/data/backup/RoomLegacySnapshotReader.kt',
    'app/src/main/java/com/maymoney/app/ui/feature/backup/BackupViewModel.kt',
    'app/src/debug/java/com/maymoney/app/nativepreview/BackupEffects.kt',
  ];
  for (const f of files) assert.doesNotMatch(code(f), /kv_store|"hesabno:currency"/, f);
  const container = code('app/src/main/java/com/maymoney/app/di/AppContainer.kt');
  assert.match(container, /BackupWriteRepositoryFactory\.create\(/);
  assert.doesNotMatch(container, /fallbackToDestructiveMigration/);
});

test('onboarding restore buttons run the real JSON restore (B147 superseded) and the reminders step is titled «یادآورها»', () => {
  const vm = code('app/src/main/java/com/maymoney/app/ui/feature/onboarding/OnboardingViewModel.kt');
  assert.doesNotMatch(vm, /RESTORE_UNAVAILABLE/);
  assert.match(vm, /OnboardingRestoreRequest\.DRIVE/);
  assert.match(vm, /OnboardingRestoreRequest\.FILE/);
  const rules = read('app/src/main/java/com/maymoney/app/domain/usecase/onboarding/OnboardingRules.kt');
  assert.match(rules, /const val PREFERENCES_TITLE = "یادآورها"\n/);
});

test('WebView references for the new backup pieces exist in dark and light', () => {
  for (const n of ['backup-analysis-replace', 'backup-analysis-merge', 'backup-analysis-bottom', 'backup-rejected', 'backup-pin', 'backup-pin-error', 'backup-safety']) {
    for (const theme of ['dark', 'light']) {
      for (const ext of ['png', 'txt']) assert.ok(fs.existsSync(path.join(root, `docs/references/backup/${n}-${theme}.${ext}`)), `${n}-${theme}.${ext}`);
    }
  }
  const shots = read('app/src/test/java/com/maymoney/app/ui/feature/backup/BackupActionsScreenshotTest.kt');
  for (const n of ['backup-analysis-replace', 'backup-analysis-merge', 'backup-analysis-bottom', 'backup-rejected', 'backup-pin', 'backup-pin-error', 'backup-safety']) {
    assert.ok(shots.includes(`"${n}`), n);
  }
});
