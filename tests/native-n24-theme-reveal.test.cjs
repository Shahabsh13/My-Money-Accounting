'use strict';
// N24 (تأیید مالک ۲۰۲۶-۱۲-۳۱): تغییر تم با دایرهٔ آشکارسازی از دکمهٔ تم سربرگ خانه، ۴۰۰ میلی‌ثانیه، هر دو جهت، بی چشمک.
// آزمون ساختاری: تصویر کهنهٔ پنجره پیش از تغییر تم روی صفحه می‌نشیند، دایره فقط پس از رسیدن تم تازه (یا جایگزین زمانی) باز می‌شود،
// و میزبان (src/debug/java) در variantهای nativeApp/release هم کامپایل می‌شود تا برنامهٔ نصبی همین حرکت را داشته باشد.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');
const app = 'app/src/main/java/com/maymoney/app';
const host = 'app/src/debug/java/com/maymoney/app/nativepreview';

test('N24: 400 ms reveal from the theme button, snapshot first, reveal only after the new theme lands', () => {
  const origin = code(`${app}/ui/motion/ThemeRevealOrigin.kt`);
  assert.match(origin, /const val DURATION_MS = 400L/);
  const reveal = code(`${host}/ThemeReveal.kt`);
  // تصویر پنجره پیش از تغییر تم، سپس تغییر در قاب بعد (بی چشمک).
  assert.match(reveal, /v\.draw\(Canvas\(it\)\)[\s\S]*root\.addView\(view[\s\S]*view\.post \{ switch\(\) \}/);
  assert.match(reveal, /duration = ThemeRevealOrigin\.DURATION_MS/);
  assert.match(reveal, /clipOutPath\(path\)/);
  assert.match(reveal, /postDelayed\(\{ onThemeApplied\(\) \}, FALLBACK_MS\)/);
  assert.match(reveal, /if \(root == null \|\| bitmap == null\) \{\s*switch\(\)/, 'no snapshot ⇒ plain switch, never a lost toggle');
  const home = code(`${app}/ui/feature/home/HomeScreen.kt`);
  assert.match(home, /ThemeRevealOrigin\.center = it\.boundsInWindow\(\)\.center/);
  const activity = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(activity, /HomeAction\.Theme -> themeReveal\.start \{ homeViewModel\.toggleTheme\(\) \}/);
  assert.match(activity, /LaunchedEffect\(homeState\.themeRaw\) \{ themeReveal\.onThemeApplied\(\) \}/);
});

test('N24: the installed app (nativeApp/release) compiles the same host', () => {
  const gradle = read('app/build.gradle');
  assert.match(gradle, /nativeApp \{\s*java\.srcDirs \+= 'src\/debug\/java'/);
  assert.match(gradle, /release \{\s*java\.srcDirs \+= \['src\/debug\/java', 'src\/nativeApp\/java'\]/);
  assert.match(code('app/src/nativeApp/java/com/maymoney/app/nativeapp/NativeAppActivity.kt'), /class NativeAppActivity : NativeMigrationPreviewActivity\(\)/);
});
