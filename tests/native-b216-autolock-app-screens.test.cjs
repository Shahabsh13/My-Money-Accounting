'use strict';
// B216 (تأیید مالک ۲۰۲۶-۱۲-۳۱): «قفل خودکار: هر بار خروج از برنامه» (B212) در برگشت از صفحه‌های سیستمی‌ای که خود برنامه باز کرد
// (انتخابگر/ذخیرهٔ فایل، اشتراک، ورود/رضایت گوگل، نصب‌کننده، تنظیمات مجوز) قفل نمی‌کند. آزمون ساختاری؛ رفتار در AutoLockRulesTest.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');
const app = 'app/src/main/java/com/maymoney/app';
const host = 'app/src/debug/java/com/maymoney/app/nativepreview';

test('B216: every app-launched screen is marked and the every-exit lock skips that return', () => {
  const activity = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(activity, /override fun startActivityForResult\(intent: android\.content\.Intent, requestCode: Int, options: Bundle\?\) \{\s*ExternalFlow\.mark\(\)/);
  assert.match(activity, /override fun startIntentSenderForResult\([\s\S]*?\) \{\s*ExternalFlow\.mark\(\)/);
  assert.match(activity, /backgroundByApp = ExternalFlow\.take\(\)/);
  assert.match(activity, /onForegroundAfter\?\.invoke\(android\.os\.SystemClock\.elapsedRealtime\(\) - since, backgroundByApp\)/);
  assert.match(activity, /ExternalFlow\.clear\(\)/, 'a launch that never stopped the activity is forgotten on resume');
  assert.match(code(`${host}/ExternalFlow.kt`), /return now - at in 0\.\.WINDOW_MS/);
  assert.match(code('app/src/nativeApp/java/com/maymoney/app/nativeapp/GoogleAccountLink.kt'), /ExternalFlow\.mark\(\)\s*val credential/);
  const rules = code(`${app}/domain/usecase/lock/AutoLockRules.kt`);
  assert.match(rules, /if \(after == 0L\) return lockOn && !appOpened/);
  assert.match(code(`${app}/ui/feature/lock/LaunchLockViewModel.kt`), /AutoLockRules\.shouldRelock\(choice, start\.locked, backgroundMillis, appOpened\)/);
});
