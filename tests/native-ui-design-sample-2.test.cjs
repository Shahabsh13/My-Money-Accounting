'use strict';
// نمونهٔ طراحی ۲ (UI-M2، تأیید مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): D1–D8 و اصلاح‌های تست گوشی B185–B189 (N7, N8, N9, N11, N12).
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';
const preview = 'app/src/debug/java/com/maymoney/app/nativepreview';
const host = `${preview}/NativeMigrationPreviewActivity.kt`;

test('D1: edge-to-edge bars coloured like the header and the tab bar, icons follow the colour, B160/B182 root padding kept', () => {
  const insets = read(`${preview}/SystemBarInsets.kt`);
  assert.match(insets, /v\.setPadding\(i\.left, i\.top, i\.right, i\.bottom\)/);
  assert.match(insets, /WindowCompat\.setDecorFitsSystemWindows\(window, false\)/);
  assert.match(insets, /isNavigationBarContrastEnforced = false/);
  assert.match(insets, /isAppearanceLightStatusBars = style\.darkStatusIcons/);
  assert.match(insets, /isAppearanceLightNavigationBars = style\.darkNavigationIcons/);
  // N13/B190: نوار بالا در زمینهٔ ریشه (مرزش کل نما)، نه foreground (که در `screen_simple` زیر padding بالا می‌افتاد).
  assert.match(insets, /bars\.topHeight = i\.top/);
  assert.match(insets, /root\.background = bars/);
  assert.doesNotMatch(insets, /\.foreground\b/);
  const choice = read(`${preview}/SystemBarsHost.kt`);
  // UI-M4 (B193): صفحهٔ بی نوار زبانه که زمینهٔ پایین خودش را دارد (گزارش‌های تمام‌صفحه) همان رنگ را می‌گیرد؛ پیش‌فرض همان پوسته.
  assert.match(choice, /SystemBarStyle\(top = home\.HeaderBackground, bottom = if \(tabBar\) home\.NavSurface else bottom \?: home\.ShellBackground\)/);
  assert.match(choice, /val ids: Set<String> = setOf\("trialBalance", "balances", "family"\)/);
  const activity = read(host);
  assert.match(activity, /SystemBarInsets\.edgeToEdge\(window\)\s*applySystemBarInsetsLikeWebView\(\)/);
  assert.match(activity, /SystemBarsRoute\(\s*this@NativeMigrationPreviewActivity, homeViewModel, onboardingViewModel, launchLockViewModel,\s*tabBar = screen in TAB_BAR_SCREENS && fullReport == null/);
  assert.match(activity, /bottom = \{ theme -> fullReport\?\.let \{ FullPageReports\.bottom\(it, theme\) \} \}/);
  assert.match(activity, /TAB_BAR_SCREENS = setOf\(SCREEN_HOME, SCREEN_TRANSACTIONS, SCREEN_REPORTS, SCREEN_MORE\)/);
  const style = read(`${ui}/components/SystemBarStyle.kt`);
  assert.match(style, /val darkStatusIcons: Boolean get\(\) = isLight\(top\)/);
});

test('N7/B185: tab bar is a separate surface with a soft top shadow, 64dp, primary pill', () => {
  const home = read(`${ui}/feature/home/HomeScreen.kt`);
  const nav = home.slice(home.indexOf('internal fun HomeBottomNav'));
  assert.match(nav, /background\(HomeColors\.NavSurface\)/);
  assert.match(nav, /Brush\.verticalGradient\(listOf\(Color\.Transparent, shadow\)\)/);
  assert.doesNotMatch(nav, /windowInsetsPadding\(WindowInsets\.navigationBars\)/);
  const palette = read(`${ui}/feature/home/HomePalette.kt`);
  assert.match(palette, /val NavSurface = pick\(0xFF141920, 0xFFFFFFFF\)/);
  assert.match(palette, /val NavPillContent = pick\(0xFF34D399, 0xFF047857\)/);
});

test('N8/B186: widget menu anchored with absolute coordinates next to the ⋯ button', () => {
  const menu = read(`${ui}/feature/home/WidgetMenu.kt`);
  assert.match(menu, /\.align\(AbsoluteAlignment\.TopLeft\)\s*\.absoluteOffset \{ IntOffset\(x, y\) \}/);
  assert.doesNotMatch(menu, /Modifier\.offset \{ IntOffset\(x, y\) \}/);
  assert.match(read('app/src/test/java/com/maymoney/app/ui/feature/home/HomeWidgetMenuScreenshotTest.kt'), /N8\/B186/);
});

test('N9/B187: onboarding steps slide full width in a clipped container', () => {
  const wizard = read(`${ui}/feature/onboarding/OnboardingWizardScreen.kt`);
  assert.match(wizard, /modifier = Modifier\.fillMaxWidth\(\)\.clipToBounds\(\)/);
  assert.match(wizard, /Motion\.stepTransform\(initialState\.ordinal, targetState\.ordinal\)\s*\.using\(androidx\.compose\.animation\.SizeTransform\(clip = true\)/);
  const motion = read(`${ui}/motion/Motion.kt`);
  assert.match(motion, /fun stepTransform\(from: Int, to: Int, rtl: Boolean = true\): ContentTransform/);
  assert.match(motion, /slideOutHorizontally\(screenOffset\) \{ w -> -dir \* w \}/);
});

test('N11/B188: bottom toasts swipe away (horizontal like WebView 078, and down), timers kept', () => {
  const motion = read(`${ui}/motion/Motion.kt`);
  assert.match(motion, /const val TOAST_DISMISS_DP: Float = 70f/);
  assert.match(motion, /fun Modifier\.swipeToDismiss\(key: Any\?, onDismiss: \(\) -> Unit\): Modifier/);
  assert.match(read('webview-reference/assets/src/scripts/078-hesabno-final-polish.js'), /Math\.abs\(dx\)>70/);
  assert.match(read(`${ui}/feature/transactions/TransactionToast.kt`), /\.swipeToDismiss\(toast\.id, onDone\)/);
  assert.match(read(`${ui}/feature/home/WidgetMenu.kt`), /Modifier\.swipeToDismiss\(toast\.id, onDismiss\)/);
  assert.match(read(host), /HomeToast\(homeToast, homeState\.themeRaw, onDismiss = \{ home\.consumeHomeToast\(homeToast\.id\) \}\)/);
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/ui/feature/transactions/ToastSwipeTest.kt')));
});

test('N12/B189: overlay Back handlers exist only while the overlay is open (registered after the screen handler)', () => {
  for (const file of [host, `${preview}/PermissionsProfileEffects.kt`, `${preview}/BackupEffects.kt`, `${preview}/SmsSampleHost.kt`]) {
    assert.doesNotMatch(read(file), /BackHandler\(enabled =/, `${file}: use \`if (open) BackHandler { … }\``);
  }
  const activity = read(host);
  assert.match(activity, /if \(notice != null\) BackHandler \{ notice = null \}/);
  assert.match(activity, /if \(homeState\.widgetMenu != null\) BackHandler \{ homeViewModel\.widgetMenu\(null\) \}/);
  assert.match(read(`${preview}/PermissionsProfileEffects.kt`), /if \(state\.pickerOpen\) BackHandler \{ vm\.togglePicker\(\) \}/);
  assert.match(read(`${ui}/datepicker/JalaliDatePickerSheet.kt`), /BackHandler \{ if \(!closing\) onDismiss\(\) \}/);
  assert.match(read(`${ui}/feature/loans/LoansScreen.kt`), /androidx\.activity\.compose\.BackHandler \{ open = false \}/);
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/ui/datepicker/OverlayBackTest.kt')));
});

test('D2–D7: home cards, chips, empty states, amounts and skeleton', () => {
  const design = read(`${ui}/feature/home/HomeDesign.kt`);
  for (const name of ['fun Modifier.homeCard(', 'fun HomeIconChip(', 'fun HomeEmptyState(', 'fun styledAmount(', 'fun HomeSkeleton(']) assert.ok(design.includes(name), name);
  const today = read(`${ui}/feature/home/HomeTodayWidget.kt`);
  assert.match(today, /TODAY_EMPTY_EXPENSE_LINK = "ثبت اولین هزینه"/);
  assert.match(today, /onAction\(HomeAction\.Expense\)/);
  const home = read(`${ui}/feature/home/HomeScreen.kt`);
  assert.match(home, /LocalAmountStyling provides true/);
  assert.match(home, /if \(hero != null\) HeroCard\(hero, onHomeAction\) else if \(loading\) HomeSkeleton\(heroOnly = true\)/);
  const skeleton = read(`${ui}/components/Skeleton.kt`);
  assert.match(skeleton, /LocalShimmerEnabled\.current && !LocalInspectionMode\.current && remember\(context\) \{ Motion\.animationsEnabled\(context\) \}/);
  for (const file of ['HomeCardWidgets.kt', 'HomeTodayWidget.kt', 'HomeCategoryBarsWidget.kt', 'HomeCategoryDonutWidget.kt']) {
    assert.match(read(`${ui}/feature/home/${file}`), /homeCard\(shape\)/, file);
  }
});

test('design sample 2 stays display-only: no currency key, no accounting imports', () => {
  for (const file of [`${ui}/feature/home/HomeDesign.kt`, `${ui}/components/Skeleton.kt`, `${ui}/components/SystemBarStyle.kt`,
    `${preview}/SystemBarsHost.kt`, `${preview}/SystemBarInsets.kt`, `${ui}/motion/Motion.kt`]) {
    assert.doesNotMatch(read(file), /hesabno:currency|kv_store|domain\.usecase|com\.maymoney\.app\.data/, file);
  }
});
