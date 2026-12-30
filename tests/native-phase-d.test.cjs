// Phase D (owner approval 2026-12-30 05:55): the installed nativeApp keeps all of its data in the native store.
// D-1: the two SharedPreferences files the native hosts still used (hesabno_cloud_prefs = Google Drive link, maymoney_native_reminders =
// reminder state) live in Room (`device_preferences`, schema v4) with a one-time import that keeps newer Room values; they stay out of the
// JSON backup (stored_values) exactly like the SharedPreferences they replace.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const strip = (text) => text.replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '');
const listKt = (dir) => {
  const abs = path.join(root, dir);
  if (!fs.existsSync(abs)) return [];
  return fs.readdirSync(abs, { withFileTypes: true }).flatMap((entry) => {
    const rel = path.join(dir, entry.name);
    if (entry.isDirectory()) return listKt(rel);
    return /\.(kt|java)$/.test(entry.name) ? [rel] : [];
  });
};
const appSrc = 'app/src/main/java/com/maymoney/app';

test('D-1: native hosts keep no data in SharedPreferences; only the one-time import in AppContainer reads the legacy files', () => {
  const files = [...listKt(`${appSrc}`), ...listKt('app/src/debug/java'), ...listKt('app/src/nativeApp/java')]
    .filter((file) => !file.endsWith('MainActivity.java'));
  const users = files.filter((file) => /getSharedPreferences/.test(strip(read(file))));
  assert.deepEqual(users, [`${appSrc}/di/AppContainer.kt`]);
  const container = strip(read(`${appSrc}/di/AppContainer.kt`));
  assert.match(container, /val devicePreferences: DevicePreferenceRepository by lazy \{\s*DevicePreferenceRepositoryImpl\(database\.devicePreferenceDao\(\)\)\.also\(::importLegacyDevicePreferences\)/);
  assert.match(container, /for \(name in DevicePreferenceKey\.LEGACY_FILES\)[\s\S]*?target\.importMissing\(values\)\s*prefs\.edit\(\)\.clear\(\)\.commit\(\)/,
    'the legacy file is cleared only after Room accepted its values');
  assert.match(container, /CloudDriveStatusRepositoryImpl \{ key -> devicePreferences\.get\(key\) \}/);
  const keys = read(`${appSrc}/domain/model/DevicePreferenceKey.kt`);
  assert.match(keys, /LEGACY_CLOUD_PREFS = "hesabno_cloud_prefs"/);
  assert.match(keys, /LEGACY_REMINDER_PREFS = "maymoney_native_reminders"/);
  assert.match(strip(read('app/src/nativeApp/java/com/maymoney/app/nativeapp/ReminderAlarms.kt')), /container\(context\)\.devicePreferences/);
  assert.match(read('app/src/debug/java/com/maymoney/app/nativepreview/BackupEffects.kt'), /fun savedUri\(prefs: DevicePreferenceRepository\)/);
});

test('D-1: schema v4 adds only device_preferences with an explicit migration; device preferences never enter the JSON backup', () => {
  const db = read(`${appSrc}/data/local/db/AppDatabase.kt`);
  assert.match(db, /DevicePreferenceEntity::class,\s*\],\s*version = 4,/);
  const migrations = read(`${appSrc}/data/local/db/AppDatabaseMigrations.kt`);
  assert.match(migrations, /val ALL: Array<Migration> = arrayOf\(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4\)/);
  assert.match(migrations, /CREATE TABLE IF NOT EXISTS `device_preferences`/);
  assert.doesNotMatch(strip(migrations), /DROP |DELETE FROM|fallbackToDestructiveMigration/);
  assert.ok(fs.existsSync(path.join(root, 'app/schemas/com.maymoney.app.data.local.db.AppDatabase/4.json')), 'schema 4.json is committed');
  for (const file of listKt(`${appSrc}/data/backup`)) {
    assert.doesNotMatch(read(file), /devicePreference|device_preferences/, `${file} must not put device preferences in a backup`);
  }
  // restore/reset replace user data only; nothing clears every table.
  for (const file of listKt(`${appSrc}`)) assert.doesNotMatch(strip(read(file)), /clearAllTables\(\)/, file);
});

test('D-2: bank logos come from the native asset (same object as the WebView reference script), never a WebView file at run time', () => {
  const { build, OUT, logos } = require('../tools/js/native-bank-logos.cjs');
  assert.equal(fs.readFileSync(OUT, 'utf8'), build(), 'run node tools/js/native-bank-logos.cjs');
  assert.ok(Object.keys(logos()).length >= 40);
  const repo = read(`${appSrc}/data/repository/BankLogoRepositoryImpl.kt`);
  assert.match(repo, /const val ASSET_PATH = "native\/bank-logos\.json"/);
  const container = strip(read(`${appSrc}/di/AppContainer.kt`));
  assert.match(container, /BankLogoRepositoryImpl \{ appContext\.assets\.open\(BankLogoRepositoryImpl\.ASSET_PATH\) \}/);
  for (const file of [...listKt(`${appSrc}`), ...listKt('app/src/debug/java'), ...listKt('app/src/nativeApp/java')]) {
    if (file.endsWith('MainActivity.java')) continue;
    assert.doesNotMatch(strip(read(file)), /"src\/(scripts|styles|domain)\/|index\.html|file:\/\/\/android_asset/, `${file} must not read WebView assets`);
  }
});
