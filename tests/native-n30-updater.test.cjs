'use strict';
// N30 (تأیید مالک ۲۰۲۶-۱۲-۳۱): به‌روزرسان درون برنامه — فقط نسخهٔ نصبی؛ GitHub Releases؛ PackageInstaller بی‌پرسش روی API 31+.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');
const app = 'app/src/main/java/com/maymoney/app';
const native = 'app/src/nativeApp/java/com/maymoney/app/nativeapp';

test('N30: release source, asset convention and comparison live in pure rules', () => {
  const rules = code(`${app}/domain/usecase/update/UpdateRules.kt`);
  assert.match(rules, /const val API_URL = "https:\/\/api\.github\.com\/repos\/Shahabsh13\/My-Money-Accounting\/releases\/latest"/);
  assert.match(rules, /\^MyMoney-\(\\\\d\+\(\?:\\\\\.\\\\d\+\)\*\)-\(\\\\d\+\)\\\\\.apk\$/);
  assert.match(rules, /const val OPEN_INTERVAL_MS = 6 \* 60 \* 60 \* 1000L/);
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/update/UpdateRulesTest.kt')));
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/update/UpdateViewModelTest.kt')));
});

test('N30: downloader resumes, verifies size and installs with a PackageInstaller session only in the installed app', () => {
  const up = code(`${native}/AppUpdater.kt`);
  assert.match(up, /setRequestProperty\("Range", "bytes=\$have-"\)/);
  assert.match(up, /UpdateRules\.sizeOk\(part\.length\(\), release\.apkSize\)/);
  assert.match(up, /if \(Build\.VERSION\.SDK_INT >= 31\) setRequireUserAction\(PackageInstaller\.SessionParams\.USER_ACTION_NOT_REQUIRED\)/);
  assert.match(code(`${native}/UpdateInstallReceiver.kt`), /PackageInstaller\.STATUS_PENDING_USER_ACTION ->/);
  assert.match(code(`${native}/PackageReplacedReceiver.kt`), /Intent\.ACTION_MY_PACKAGE_REPLACED/);
  assert.match(code(`${native}/UpdateWorker.kt`), /PeriodicWorkRequestBuilder<UpdateWorker>\(24, TimeUnit\.HOURS\)/);
  const manifest = read('app/src/nativeApp/AndroidManifest.xml');
  for (const p of ['REQUEST_INSTALL_PACKAGES', 'UPDATE_PACKAGES_WITHOUT_USER_ACTION']) {
    assert.match(manifest, new RegExp(`android\\.permission\\.${p}`));
    assert.doesNotMatch(read('app/src/main/AndroidManifest.xml'), new RegExp(p), `${p} only in the installed app`);
  }
  assert.match(manifest, /\.nativeapp\.PackageReplacedReceiver/);
  assert.match(manifest, /\.nativeapp\.UpdateInstallReceiver" android:exported="false"/);
  // ui فقط رابط را می‌شناسد (debug ⇒ null).
  assert.doesNotMatch(read(`${app}/ui/feature/update/UpdateCard.kt`), /nativeapp|PackageInstaller/);
});
