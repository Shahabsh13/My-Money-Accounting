'use strict';
// نمونهٔ طراحی و حرکت تأییدشدهٔ مالک (۲۰۲۶-۱۲-۳۰ ۲۰:۴۲) و اصلاح‌های تست گوشی B181–B184 (N1/N3/N4/N5).
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';
const host = 'app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt';

test('one central motion file holds the springs, press scale, haptics, sheets and count-up', () => {
  const motion = read(`${ui}/motion/Motion.kt`);
  for (const name of ['object Motion', 'fun screenTransform(', 'fun Modifier.pressScale(', 'class AppHaptics', 'fun <T : Any> MotionSheetHost(',
    'fun MotionListRow(', 'fun rememberCountUpText(', 'const val PRESS_SCALE: Float = 0.97f']) {
    assert.ok(motion.includes(name), name);
  }
  // بند ۶ (حرکت پیش‌بینانهٔ Back) رد شد: هیچ‌جا نیست.
  for (const file of [host, `${ui}/motion/Motion.kt`]) assert.doesNotMatch(read(file), /PredictiveBackHandler|enableOnBackInvokedCallback/);
  assert.doesNotMatch(read('app/src/main/AndroidManifest.xml') + read('app/src/nativeApp/AndroidManifest.xml'), /enableOnBackInvokedCallback="true"/);
});

test('screens slide with springs, bottom tabs crossfade', () => {
  const activity = read(host);
  assert.match(activity, /AnimatedContent\(\s*targetState = navKey,[\s\S]*?Motion\.screenTransform\(screenDepth\(initialState\), screenDepth\(targetState\)\)/);
  assert.match(activity, /private data class ScreenKey\(val screen: Int, val advanced: String\?\)/);
  assert.doesNotMatch(activity, /\} else if \(screen == SCREEN_/, 'the screen chain reads the AnimatedContent key, not the live state');
});

test('B182: system-bar insets are applied once (Activity root), Compose paddings see zero', () => {
  const activity = read(host);
  assert.match(activity, /consumeWindowInsets\(WindowInsets\.systemBars\.union\(WindowInsets\.displayCutout\)\.union\(WindowInsets\.ime\)\)/);
  assert.match(read('app/src/debug/java/com/maymoney/app/nativepreview/SystemBarInsets.kt'), /v\.setPadding\(i\.left, i\.top, i\.right, i\.bottom\)/);
});

test('B181: the onboarding switch thumb uses an absolute offset (inside the track in both states)', () => {
  const wizard = read(`${ui}/feature/onboarding/OnboardingWizardScreen.kt`);
  assert.match(wizard, /AbsoluteAlignment\.CenterLeft\)\.absoluteOffset\(x = knobX\)/);
  assert.match(wizard, /animateDpAsState\(if \(on\) 5\.dp else 23\.dp/);
  assert.doesNotMatch(wizard, /CenterLeft\)\.offset\(/);
});

test('B183/B184: animated startup splash waits for the first-run decision', () => {
  const splash = read(`${ui}/feature/splash/StartupSplash.kt`);
  for (const v of ['MIN_MS = 1350L', 'MAX_MS = 8000L', 'FADE_MS = 240', 'RING_MS = 1150', 'RING_DELAY_MS = 430', 'ICON_MS = 1900', 'LOGO_MS = 1250']) {
    assert.ok(splash.includes(v), v);
  }
  const reference = read('webview-reference/MainActivity.java');
  assert.match(reference, /MIN_STARTUP_SPLASH_MS = 1350L/);
  assert.match(reference, /motion\.setDuration\(1250L\)/);
  const activity = read(host);
  assert.match(activity, /if \(installedAppEntry\) \{\s*val onboardingStart by onboardingViewModel\.state\.collectAsState\(\)\s*StartupSplash\(ready = onboardingStart\.startResolved\)/);
  assert.ok(activity.indexOf('StartupSplash(ready') > activity.indexOf('LaunchLockHost(launchLockViewModel'), 'the splash is drawn on top of everything');
  assert.match(read(`${ui}/feature/onboarding/OnboardingViewModel.kt`), /copy\(visible = false, startResolved = true\)/);
});

// UI-M2 (N7/B185، مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): نوار ۷۲dp نمونهٔ اول با طرح تازهٔ تأییدشده جایگزین شد (۶۴dp، آیکون ۲۴، برچسب ۱۱٫۵، قرص
// پررنگ NavPill)؛ همان بررسی‌ها با مقدارهای تازه (تغییر عمدی تأییدشده، نه سست‌تر). جزئیات در tests/native-ui-design-sample-2.test.cjs.
test('bottom tab bar 64dp (UI-M2), 24dp icons, 11.5sp labels, primary-tinted pill; shared buttons 52dp / radius 14; cards 16dp', () => {
  const home = read(`${ui}/feature/home/HomeScreen.kt`);
  assert.match(home, /internal const val NAV_HEIGHT_DP = 64/);
  assert.match(home, /\.height\(NAV_HEIGHT_DP\.dp\)/);
  assert.match(home, /LucideIcon\(icon, 24\.dp, tint/);
  assert.match(home, /WebText\(label, 11\.5f, tint/);
  assert.match(home, /background\(if \(active\) HomeColors\.NavPill else Color\.Transparent\)/);
  assert.doesNotMatch(home.slice(home.indexOf('internal fun HomeBottomNav')), /windowInsetsPadding\(WindowInsets\.navigationBars\)/);
  const button = read(`${ui}/components/AppButton.kt`);
  assert.match(button, /val Height: Dp = 52\.dp/);
  assert.match(button, /val Radius: Dp = 14\.dp/);
  assert.match(button, /val CardRadius: Dp = 16\.dp/);
  for (const kind of ['Primary', 'Secondary', 'Destructive', 'DestructiveConfirm']) assert.match(button, new RegExp(`AppButtonKind\\.${kind} ->`));
  assert.match(read(`${ui}/feature/addtransaction/AddTransactionScreen.kt`), /AppButton\(\s*state\.submitLabel/);
  assert.match(read(`${ui}/feature/transactions/TransactionActionDialogs.kt`), /kind = com\.maymoney\.app\.ui\.components\.AppButtonKind\.DestructiveConfirm/);
});

test('motion sample stays display-only: no currency key, no accounting imports in the motion layer', () => {
  for (const file of [`${ui}/motion/Motion.kt`, `${ui}/components/AppButton.kt`, `${ui}/feature/splash/StartupSplash.kt`]) {
    const code = read(file);
    assert.doesNotMatch(code, /hesabno:currency|kv_store|domain\.usecase|com\.maymoney\.app\.data/);
  }
});
