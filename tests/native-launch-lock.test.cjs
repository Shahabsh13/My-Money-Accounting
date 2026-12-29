// Owner decision 2026-12-29 15:48: the installed Native build gets the WebView start-up lock of 067 (hesabno:lock / hesabno:pin /
// hesabno:biometric, PIN keypad and the system fingerprint prompt of MainActivity.authenticateBiometric). The installed host
// checks it once per ViewModel lifetime above everything else (onboarding included); the debug preview opens it from its menu.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');

test('committed launch-lock fixture equals the real 067 lock code', () => {
  const out = execFileSync(process.execPath, [path.join(root, 'tools/js/native-launch-lock-fixtures.cjs'), '--check'], { encoding: 'utf8' });
  assert.match(out, /up to date/);
  const fixture = JSON.parse(read('app/src/test/resources/lock/js-launch-lock-fixtures.json'));
  assert.ok(fixture.start.length >= 10 && fixture.keys.length >= 6 && fixture.biometric.length >= 1);
});

test('installed host locks once after the seed and draws the lock above onboarding; prompt texts are MainActivity\'s', () => {
  const host = read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt');
  assert.match(host, /if \(installedAppEntry\) launchLockViewModel\.launchOnce\(\)/);
  assert.match(host, /onOpenLaunchLock = launchLockViewModel::previewLaunch/);
  assert.ok(host.indexOf('LaunchLockHost(launchLockViewModel') > host.indexOf('OnboardingHost(onboardingViewModel'), 'lock is drawn last (on top)');
  const main = read('app/src/main/java/com/maymoney/app/MainActivity.java');
  const rules = read('app/src/main/java/com/maymoney/app/domain/usecase/lock/LaunchLockRules.kt');
  for (const text of ['بازگشایی قفل My Money', 'اثر انگشت خود را برای ورود لمس کنید', 'استفاده از رمز ۴ رقمی']) {
    assert.ok(main.includes(text) && rules.includes(text), text);
  }
  const repo = read('app/src/main/java/com/maymoney/app/data/repository/LaunchLockRepositoryImpl.kt');
  assert.match(repo, /require\(key == LaunchLockRules\.KEY_LOCK \|\| key == LaunchLockRules\.KEY_BIOMETRIC\)/);
  assert.doesNotMatch((repo + rules).replace(/\/\*[\s\S]*?\*\/|\/\/.*$/gm, ''), /hesabno:currency|kv_store/);
});

test('reference captures and screenshot tests cover the 5 lock states in dark and light', () => {
  const shots = read('app/src/test/java/com/maymoney/app/ui/feature/lock/LaunchLockScreenshotTest.kt');
  for (const n of ['lock-pin', 'lock-typing', 'lock-error', 'lock-biometric', 'lock-biometric-error']) {
    for (const theme of ['dark', 'light']) {
      for (const ext of ['png', 'txt']) assert.ok(fs.existsSync(path.join(root, `docs/references/lock/${n}-${theme}.${ext}`)), `${n}-${theme}.${ext}`);
    }
    assert.ok(shots.includes(`"${n}-$theme"`), `screenshot test captures ${n}`);
  }
});
