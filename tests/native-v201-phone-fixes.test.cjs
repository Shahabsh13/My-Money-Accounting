'use strict';
// نسخهٔ ۲.۰.۱ — اصلاح‌های تست گوشی مالک (۲۰۲۷-۰۱-۰۱): B222 شمار کارت پیام‌بانک خانه = صفحهٔ پیامبانک، B223/B227 فقط سربرگ
// پیامبانک ثابت، B224 پنجره‌های تأیید کارت وسط‌صفحه روی پردهٔ نیمه‌تیره، B225 دکمهٔ کامل «ارسال الگوی جدید»، B226 «آخرین پیامک
// پیدا‌شده» بسته به‌طور پیش‌فرض (+ «ساخت الگو از این نمونه» فقط برای نمونهٔ شناخته‌نشده)، B228 ردیف‌های فشرده و دسته‌ای مرکز
// اعلان‌ها، B229 «از حساب/به حساب» میانبر اختیاری. منطق حسابداری، Room، قالب پشتیبان و `hesabno:currency` دست نمی‌خورند.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const app = 'app/src/main/java/com/maymoney/app';
const feature = `${app}/ui/feature`;
const host = 'app/src/debug/java/com/maymoney/app/nativepreview';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('B222: home SMS card counts use the SMS page definition (ignored banks/suffixes out)', () => {
  const rules = code(`${app}/domain/usecase/payambank/BankSmsPageRules.kt`);
  assert.match(rules, /fun counts\(source: BankSmsPageSource\)/);
  assert.match(rules, /inbox = v\.totalCount, pending = v\.pendingCount, registered = v\.totalCount - v\.pendingCount/);
  const counts = code(`${app}/domain/usecase/payambank/GetBankSmsCountsUseCase.kt`);
  assert.match(counts, /BankSmsPageRules\.counts\(src\.copy\(matches = m\)\)/);
  const home = code(`${app}/domain/usecase/home/GetHomeCardsUseCase.kt`);
  assert.match(home, /private val smsCounts: \(suspend \(\) -> SmsCounts\)\? = null/);
  const di = code(`${app}/di/AppContainer.kt`);
  assert.match(di, /smsCounts = \{ getBankSmsCounts\(\) \}/);
  assert.match(di, /GetBankSmsCountsUseCase\(getBankSmsPage\) \{ m, a -> smsCapture\.matches\(m, a\) \}/);
});

test('B223/B227: only the header card is pinned on both payambank tabs', () => {
  const s = code(`${feature}/payambank/PayambankScreen.kt`);
  assert.match(s, /testTag\(PAYAMBANK_HEADER_TAG\)\) \{\s*Header\(state, p, onBack\)\s*\}/);
  assert.match(s, /testTag\(PAYAMBANK_PATTERNS_SCROLL_TAG\)\s*\.verticalScroll\(rememberScrollState\(\)\)/);
  assert.match(s, /\) \{\s*Tabs\(state, p, actions\)\s*Spacer\(Modifier\.height\(15\.dp\)\)\s*if \(state\.tab == PayambankTab\.PATTERNS\) PatternsTab/);
});

test('B224: confirmation dialogs are a centred card over a translucent scrim (no opaque full-screen hn-dialog left)', () => {
  const d = code(`${feature}/transactions/TransactionActionDialogs.kt`);
  assert.match(d, /fun ConfirmCardDialog\(/);
  assert.match(d, /ActionOverlay\(p\.Scrim, close\)/);
  for (const f of ['payambank/PayambankWriteViews.kt', 'accounts/AccountFormScreen.kt', 'cheques/ChequeDialogs.kt', 'loans/LoanDialogs.kt']) {
    const s = code(`${feature}/${f}`);
    assert.match(s, /ConfirmCardDialog\(/, f);
    assert.doesNotMatch(s, /background\(p\.HnScrim\)|background\(w\.HnScrim\)/, f);
  }
});

test('B225: the new-pattern button keeps its full width beside the long title', () => {
  const s = code(`${feature}/payambank/PayambankWriteViews.kt`);
  assert.match(s, /"یادگیری الگوهای پیامک بانکی",\s*modifier = Modifier\.weight\(1f\)\.testTag\("payambank-patterns-title"\),\s*maxLines = 2/);
  assert.doesNotMatch(s, /padding\(19\.75\.dp\)\.height\(33\.8\.dp\)/);
});

test('B226 + N31 tweak: latest SMS collapsed by default; «ساخت الگو از این نمونه» only for an unrecognised sample', () => {
  const s = code(`${feature}/payambank/SmsBankSettingsSection.kt`);
  assert.match(s, /var expanded by remember\(b\.bankKey\) \{ mutableStateOf\(false\) \}/);
  assert.match(s, /val sample = b\.latestBody != null && !b\.latestRecognized/);
  const use = code(`${app}/domain/usecase/payambank/SmsCaptureUseCase.kt`);
  assert.match(use, /recognized = SmsCaptureRules\.recognized\(l\.body, l\.sender, visible, catalog\)/);
  const rules = code(`${app}/domain/usecase/payambank/SmsCaptureRules.kt`);
  assert.match(rules, /fun recognized\(body: String, sender: String\?, patterns: List<SmsPattern>, banks: List<SmsBankProfile>\): Boolean/);
});

test('B228: compact notification rows, unread dot, SMS batches grouped and opening the inbox', () => {
  const p = code(`${feature}/home/NotificationCenterPanel.kt`);
  assert.doesNotMatch(p, /"خوانده‌شده" else "خوانده‌نشده", 11\.25f/);
  assert.match(p, /if \(item\.read\) Color\.Transparent else UnreadDot/);
  const vm = code(`${feature}/home/HomeViewModel.kt`);
  assert.match(vm, /NotificationGroupRules\.group\(list\)/);
  assert.match(vm, /NotificationGroupRules\.BATCH_TARGET/);
  const hostCode = code(`${host}/HomeTapsHost.kt`);
  assert.match(hostCode, /target == "payambank" -> openPayambank\(\)/);
});

test('B229: shortcut account is optional; title and counterpart stay required', () => {
  const r = code(`${app}/domain/usecase/recurring/ShortcutWriteRules.kt`);
  assert.match(r, /name = draft\.name\.trim\(\)\.isEmpty\(\),\s*to = draft\.to\?\.trim\(\)\.isNullOrEmpty\(\),\s*from = false,/);
  assert.match(r, /fromAccount = draft\.from\.orEmpty\(\)\.trim\(\)/, 'same backup key, empty string');
  const t = code(`${app}/domain/usecase/transactions/AddTransactionRules.kt`);
  assert.match(t, /val from = template\.from\?\.takeIf \{ it\.isNotBlank\(\) \}/);
});

test('B230: system bars follow the green splash and fade with it to the page colours in the same frame', () => {
  const splash = code(`${app}/ui/feature/splash/StartupSplash.kt`);
  assert.match(splash, /alpha\.animateTo\(0f, tween\(FADE_MS\)\) \{ shared\?\.floatValue = value \}/);
  const bars = code(`${host}/SystemBarsHost.kt`);
  assert.match(bars, /SystemBarStyle\.blend\(page, SystemBarChoice\.styleFor\(themeRaw = h\.themeRaw, tabBar = tabBar, splash = true\), splashAlpha\(\)\)/);
  assert.match(bars, /androidx\.compose\.runtime\.SideEffect \{/);
  assert.doesNotMatch(bars, /LaunchedEffect\(style\)/);
  const style = code(`${app}/ui/components/SystemBarStyle.kt`);
  assert.match(style, /fun blend\(page: SystemBarStyle, splash: SystemBarStyle, splashAlpha: Float\): SystemBarStyle/);
  // طراحی پرده و پوستهٔ آغاز سبز دست نخورده.
  assert.match(read('app/src/main/res/values/themes.xml'), /android:statusBarColor">#0C1F1D/);
});

test('v2.0.1: version at least 2.0.1 / 16 (2.0.2/17 checked in native-v202-phone-fixes)', () => {
  const v = read('version.properties');
  assert.ok(Number(/^versionCode=(\d+)$/m.exec(v)[1]) >= 16);
});
