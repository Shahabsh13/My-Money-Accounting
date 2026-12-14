/*
 * fixture آزمون‌های JVM «پشتیبان‌گیری و بازیابی» (بند ۷ فاز الف مهاجرت Native) نباید از کد واقعی WebView عقب بیفتد.
 *
 * `app/src/test/resources/backup/js-backup-fixtures.json` را `BackupFixturesTest` (JVM) می‌خواند. این آزمون همان فایل را با
 * `gq`/`U4` (067)، `validateResetData`/`backupKeys` (108)، `src/domain/backup.js` و قالب رمزگذاری 203 دوباره می‌سازد و باید
 * بایت‌به‌بایت برابر باشد؛ اگر قاعدهٔ WebView عوض شود، این‌جا می‌شکند تا fixture (و Kotlin) هم‌گام شوند:
 *   node tools/js/native-backup-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-backup-fixtures.cjs');

test('committed Kotlin backup fixtures equal a fresh run of the real WebView backup code', () => {
  const committed = fs.readFileSync(fixtures.OUTPUT, 'utf8');
  assert.equal(committed, fixtures.serialize(), 'run: node tools/js/native-backup-fixtures.cjs --write');
});

test('backup fixtures cover 5.1, legacy 23-key, auto, encrypted and corrupted files (synthetic data only)', () => {
  const data = fixtures.buildFixtures();
  assert.equal(data.backupKeys.length, 24);
  assert.equal(data.legacyBackupKeys.length, 23);
  assert.ok(!data.legacyBackupKeys.includes('hesabno:check_settlement_dates'));
  assert.ok(data.cases.length >= 20);
  const names = data.cases.map((c) => c.name);
  for (const prefix of ['manual 5.1', 'legacy 23-key', 'auto/rolling', 'encrypted', 'storageData corrupted', 'invalid amount', 'parmis-like']) {
    assert.ok(names.some((n) => n.startsWith(prefix)), prefix);
  }
  const manual = data.cases.find((c) => c.name.startsWith('manual 5.1'));
  assert.equal(manual.gq.success, true);
  assert.equal(manual.validateEnvelope.ok, true);
  assert.equal(manual.planRestore.ok, true);
  const legacy = data.cases.find((c) => c.name.startsWith('legacy 23-key'));
  assert.equal(legacy.gq.success, true);
  assert.equal(legacy.planRestore.legacy, true);
  const encrypted = data.cases.find((c) => c.name.startsWith('encrypted'));
  assert.equal(encrypted.gq.success, false);
  assert.ok(encrypted.passphrase);
  for (const c of data.cases) {
    const parsed = JSON.parse(c.text);
    const text = JSON.stringify(parsed);
    assert.ok(!/@gmail|09\d{9}|IR\d{24}/.test(text), `${c.name}: synthetic data only`);
  }
});
