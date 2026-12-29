// Owner decision 2026-12-29 15:48: the installed Native build (nativeApp) shows the WebView first-run onboarding — the 4-slide
// intro tour and the first-run wizard of src/scripts/217-hesabno-first-run-profile.js — on first launch after the first-run seed,
// gated by the same stored key (hesabno:first_run_profile_done). The debug preview reaches it from its menu. Native never
// writes hesabno:currency (B146). B147 (an honest «not active yet» restore message) was superseded by the backup slice
// (2026-12-29): the restore buttons now run the real JSON restore (tests/native-backup-slice.test.cjs); the constant stays as a record.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui/feature/onboarding';

test('committed onboarding fixture equals the real 217 script output', () => {
  const out = execFileSync(process.execPath, [path.join(root, 'tools/js/native-onboarding-fixtures.cjs'), '--check'], { encoding: 'utf8' });
  assert.match(out, /up to date/);
  const fixture = JSON.parse(read('app/src/test/resources/onboarding/js-onboarding-fixtures.json'));
  assert.ok(fixture.gating.length >= 10 && fixture.profile.length >= 13 && fixture.preferences.length >= 5);
});

test('installed host starts onboarding after the seed; the debug preview opens it from its menu', () => {
  const host = read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt');
  const seed = host.indexOf('if (installedAppEntry) seedFirstRunBeforeUi(container)');
  const launch = host.indexOf('if (installedAppEntry && savedInstanceState == null) onboardingViewModel.launch()');
  assert.ok(seed > 0 && launch > seed, 'onboarding launches only in the installed app, after the synchronous first-run seed');
  assert.match(host, /onOpenOnboarding = onboardingViewModel::previewStart/);
  assert.match(host, /OnboardingHost\(onboardingViewModel/);
  const effects = read('app/src/debug/java/com/maymoney/app/nativepreview/PermissionsProfileEffects.kt');
  assert.match(effects, /internal fun DeviceRequestEffect\(/, 'the permission-request effect is shared, not copied');
  assert.match(read('app/src/debug/java/com/maymoney/app/nativepreview/OnboardingHost.kt'), /DeviceRequestEffect\(state\.deviceRequest, vm::deviceRequestDone\)/);
});

test('onboarding never touches hesabno:currency or kv_store and keeps the WebView keys', () => {
  const rules = read('app/src/main/java/com/maymoney/app/domain/usecase/onboarding/OnboardingRules.kt');
  for (const key of ['hesabno:first_run_profile_done', 'hesabno:first_run_profile_in_progress', 'hesabno:first_run_intro_done',
    'hesabno:reminder', 'hesabno:reminderTime', 'hesabno:checkAlertDays']) {
    assert.ok(rules.includes(`"${key}"`), `${key} is the WebView key`);
  }
  const repo = read('app/src/main/java/com/maymoney/app/data/repository/OnboardingRepositoryImpl.kt');
  assert.match(repo, /require\(key in ALLOWED\)/);
  for (const file of [repo, rules, read(`${ui}/OnboardingViewModel.kt`)]) {
    assert.doesNotMatch(file.replace(/\/\*[\s\S]*?\*\/|\/\/.*$/gm, ''), /hesabno:currency|kv_store/);
  }
  assert.match(rules, /RESTORE_UNAVAILABLE = "بازیابی پشتیبان در این نسخه هنوز فعال نیست؛ برای ادامه «بعدی» را بزنید\."/);
});

test('reference captures and screenshot tests cover the 10 onboarding states in dark and light', () => {
  const names = ['intro-1', 'intro-2', 'intro-3', 'intro-4', 'restore', 'profile', 'profile-errors', 'profile-mobile-error',
    'permissions', 'preferences'];
  const shots = read('app/src/test/java/com/maymoney/app/ui/feature/onboarding/OnboardingScreenScreenshotTest.kt');
  for (const n of names) {
    for (const theme of ['dark', 'light']) {
      for (const ext of ['png', 'txt']) {
        assert.ok(fs.existsSync(path.join(root, `docs/references/onboarding/onboarding-${n}-${theme}.${ext}`)), `${n}-${theme}.${ext}`);
      }
    }
    if (n.startsWith('intro')) continue;
    assert.ok(shots.includes(`"onboarding-${n}-$theme"`), `screenshot test captures onboarding-${n}`);
  }
  assert.match(shots, /"onboarding-intro-\$i-\$theme"/);
});
