'use strict';
// نمونهٔ طراحی ۸ (UI-M8، تأیید مالک ۲۰۲۶-۱۲-۳۱): «پیام بانک» (B207/N26، N27، B208، B209، A6)، راهنمای پیامک همهٔ گوشی‌ها (B210)، بازطراحی
// قفل (B211)، «قفل خودکار» (B212)، دکمهٔ قفل خانه (B213) و جعبهٔ راهنمای «فایل‌های خروجی» (B214/N28). فقط ظاهر و قابلیت‌های تازهٔ
// تأییدشده؛ منطق حسابداری و `hesabno:currency` دست نمی‌خورند.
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

test('A (B207/N26, B208→B223, B209, A6): bank-SMS inbox pins only its header, scrolls tools with the cards and never squeezes the card buttons', () => {
  const screen = code(`${feature}/payambank/PayambankScreen.kt`);
  assert.doesNotMatch(screen, /windowInsetsPadding\(WindowInsets\.statusBars\)/, 'B208: no second status-bar strip (root insets, B160/B190)');
  // B223 (۲۰۲۷-۰۱-۰۱): فقط سربرگ بیرون فهرست؛ زبانه‌ها و ابزار نخستین ردیف همان LazyColumn.
  assert.match(screen, /InboxList\(state, p, actions, Modifier\.weight\(1f\)\) \{\s*Tabs\(state, p, actions\)/);
  assert.match(screen, /item\(key = "top", contentType = "top"\) \{ Column\(Modifier\.fillMaxWidth\(\)\) \{ top\(\) \} \}/);
  assert.match(screen, /LazyColumn\(\s*modifier = modifier\.fillMaxWidth\(\)\.testTag\(PAYAMBANK_LIST_TAG\)/);
  // B207: حساب منطبق در سطر خودش، یک‌سطری با «…» در انتها؛ «ثبت تراکنش» کمینهٔ پهنا دارد.
  assert.match(screen, /WebText\(account, 11\.25f, p\.Account, FontWeight\.Medium, lineHeight = 16\.5f, modifier = Modifier\.weight\(1f\), overflow = TextOverflow\.Ellipsis\)/);
  assert.match(screen, /WebText\(card\.bankName, [^\n]*overflow = TextOverflow\.Ellipsis\)/);
  assert.match(screen, /Modifier\.widthIn\(min = 118\.dp\)\.height\(34\.dp\)/);
  // کارت: تراشهٔ نوع (لمس ⇒ نوع دیگر) جای دکمهٔ دوتایی؛ متن خام جمع‌شده با حرکت مرکزی.
  assert.match(screen, /actions\.onType\(card\.position, if \(card\.incomeSelected\) "expense" else "income"\)/);
  assert.doesNotMatch(screen, /ToggleButton\(|FracStack\(|rememberRawFits/);
  assert.match(screen, /AnimatedVisibility\(open, enter = Motion\.cardExpand\(\), exit = Motion\.cardCollapse\(\)\)/);
  // A5/A6: «دریافت از گوشی» پهن + سطل فشرده در یک ردیف؛ پیوند «شمارهٔ فرستندهٔ بانک».
  assert.match(screen, /Modifier\.weight\(1f\)\.fillMaxHeight\(\)\.pressScale\(fetchSource\)/);
  assert.match(screen, /WebText\(SmsGuideText\.SENDER, /);
  const write = code(`${feature}/payambank/PayambankWriteViews.kt`);
  // B224: همان تأیید قرمز «حذف همه» + «انصراف»، اکنون در کارت وسط‌صفحهٔ مشترک `ConfirmCardDialog`.
  assert.match(write, /confirmLabel = "حذف همه",\s*onConfirm = actions\.onConfirmClear,\s*onDismiss = actions\.onDismissClear,\s*destructive = true/);
  const activity = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(activity, /PayambankHost\(payambankViewModel, payambankState, openMore, onSenderSetup = \{ smsSampleViewModel\.open\(null\) \}\)/);
});

test('N27: SMS cards carry official bank logos from the existing asset, mapped by the parser bank id', () => {
  const logos = code(`${app}/domain/usecase/payambank/SmsBankLogos.kt`);
  const asset = JSON.parse(read('app/src/main/assets/native/bank-logos.json'));
  const ids = [...logos.matchAll(/"([a-z-]+)" to "([^"]+)"/g)];
  assert.ok(ids.length >= 22);
  for (const [, , key] of ids) assert.ok(Object.prototype.hasOwnProperty.call(asset, key), key);
  assert.match(logos, /return ChequePageRules\.bankLogoKey\(name\)/);
  const vm = code(`${feature}/payambank/PayambankViewModel.kt`);
  assert.match(vm, /SmsBankLogos\.keyFor\(c\.bankName\)/);
  assert.match(vm, /logoCache\[k\] = runCatching \{ repo\.logo\(k\) \}\.getOrNull\(\)/);
  assert.match(code(`${feature}/payambank/PayambankScreen.kt`), /LucideIcon\(Lucide\.Building2, 19\.dp, tone\.icon\)/, 'generic fallback icon');
});

test('B210: SMS background guide on every device with Xiaomi/POCO and Samsung tabs, preselected by the manufacturer', () => {
  const text = code(`${feature}/permissions/SmsGuideText.kt`);
  for (const s of ['اطلاعات برنامه ← منوی ⋮ ← «اجازهٔ تنظیمات محدودشده»', '«برنامه‌های هرگز خواب‌نرفته»، مای مانی را اضافه کنید', 'باتری برنامه را «بدون محدودیت» بگذارید']) {
    assert.ok(text.includes(s), s);
  }
  assert.match(read(`${feature}/permissions/SmsGuideBrand.kt`), /XIAOMI\("شیائومی \/ پوکو"\),\s*SAMSUNG\("سامسونگ"\)/);
  const screen = code(`${feature}/permissions/PermissionsScreen.kt`);
  assert.match(screen, /if \(card\.key == PermissionKey\.SMS\) \{\s*CssGap\(7\.5f\)\s*SmsBackgroundGuide\(p, smsGuideBrand, onSmsAppSettings\)/);
  assert.match(screen, /Motion\.stepTransform\(initialState\.ordinal, targetState\.ordinal\)/);
  assert.doesNotMatch(screen, /SmsGuideText\.SENDER|onSmsSender/, 'A6: the sender button moved to the bank-SMS screen');
  const effects = code(`${host}/PermissionsProfileEffects.kt`);
  assert.match(effects, /smsGuideBrand = com\.maymoney\.app\.ui\.feature\.permissions\.SmsGuideText\.initialBrand\(android\.os\.Build\.MANUFACTURER, android\.os\.Build\.BRAND\)/);
});

test('B211: lock screen in both themes, round keypad with side margins, no focus ring, biometric and backspace beside 0', () => {
  const screen = code(`${feature}/lock/LaunchLockScreen.kt`);
  assert.match(screen, /LocalAmountStyling provides false/);
  assert.match(screen, /painterResource\(R\.mipmap\.ic_launcher\)/);
  assert.match(screen, /Modifier\.fillMaxSize\(\)\.padding\(horizontal = 36\.dp, vertical = 20\.dp\)/);
  assert.doesNotMatch(screen, /FocusInner|FocusOuter|ring = pristine/);
  assert.match(screen, /id\.isEmpty\(\) && biometric -> RoundKey\(size, p, solid = false, description = t\.biometricButton, onClick = onBiometric\)/);
  assert.match(screen, /LucideIcon\(Lucide\.Delete, 24\.dp, p\.KeyIcon\)/);
  assert.match(screen, /haptics\.reject\(\)/);
  assert.match(screen, /shake\.animateTo\(0f, Motion\.lockShake\(\)\)/);
  assert.doesNotMatch(screen, /spring\(|tween\(|keyframes/, 'rule 19: springs/timings only in Motion.kt');
  assert.match(code(`${app}/ui/motion/Motion.kt`), /fun lockShake\(\): FiniteAnimationSpec<Float>/);
  const palette = read(`${feature}/lock/LaunchLockPalette.kt`);
  assert.match(palette, /val PageTop = if \(light\) Color\(0xFFEEF3F6\) else Color\(0xFF181B20\)/);
  // رفتار همان: Back برنامه را می‌بندد، اثر انگشت همان پنجرهٔ سیستم.
  assert.match(code(`${host}/LaunchLockHost.kt`), /BackHandler \{ onExit\(\) \}/);
});

test('B212: auto-lock timer lives in device_preferences, default = previous behaviour, every-exit relocks always, timed relocks only after more than the chosen time', () => {
  const rules = code(`${app}/domain/usecase/lock/AutoLockRules.kt`);
  assert.match(rules, /val DEFAULT: AutoLockChoice = ON_CLOSE/);
  assert.match(rules, /return lockOn && backgroundMillis >= 0 && backgroundMillis > after/);
  assert.match(rules, /val ON_CLOSE = AutoLockChoice\("close", "فقط با بستن کامل برنامه", null\)/, 'stored key stays backward compatible');
  assert.match(rules, /val ON_EXIT = AutoLockChoice\("exit", "هر بار خروج از برنامه", 0L\)/);
  assert.match(rules, /if \(after == 0L\) return lockOn/, 'every exit relocks on every return');
  for (const label of ['فقط با بستن کامل برنامه', 'هر بار خروج از برنامه', 'بعد از ۱ دقیقه', 'بعد از ۵ دقیقه', 'بعد از ۱۵ دقیقه', 'بعد از ۳۰ دقیقه']) assert.ok(rules.includes(`"${label}"`), label);
  assert.doesNotMatch(rules + code(`${app}/domain/usecase/lock/AutoLockUseCase.kt`), /hesabno:/);
  assert.match(read(`${app}/domain/model/DevicePreferenceKey.kt`), /const val LOCK_AUTO = "launch_lock_auto"/);
  assert.doesNotMatch(read(`${app}/domain/usecase/backup/BackupStorageKeys.kt`), /launch_lock_auto|hesabno:lock/, 'lock settings are not in the JSON backup');
  const activity = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(activity, /backgroundSince = if \(isChangingConfigurations\) null else android\.os\.SystemClock\.elapsedRealtime\(\)/);
  assert.match(activity, /if \(installedAppEntry\) onForegroundAfter = launchLockViewModel::onForeground/);
  assert.match(activity, /autoLock = container\.autoLock,/);
  assert.match(code(`${feature}/settings/SecurityDialog.kt`), /if \(ui\.autoLockOptions\.isNotEmpty\(\)\) \{/);
  assert.match(code(`${feature}/settings/SettingsViewModel.kt`), /if \(a == null \|\| !d\.lock\) base else base\.copy\(/);
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/lock/AutoLockRulesTest.kt')));
});

test('B213: home header lock button only with a lock, same size as the theme toggle, shackle animation then the lock screen', () => {
  const home = code(`${feature}/home/HomeScreen.kt`);
  assert.match(home, /if \(state\.lockAvailable\) HeaderLockButton \{ onAction\(HomeAction\.LockNow\) \}/);
  assert.match(home, /\.size\(33\.75\.dp\)\s*\.clip\(RoundedCornerShape\(11\.25\.dp\)\)\s*\.background\(HomeColors\.HeaderButtonBg\)\s*\.clickable\(interactionSource = source, indication = null\) \{\s*if \(busy\)/);
  assert.match(home, /closed\.animateTo\(1f, com\.maymoney\.app\.ui\.motion\.Motion\.lockShackle\(\)\)/);
  assert.match(code(`${feature}/home/HomeViewModel.kt`), /LaunchLockRules\.start\(LaunchLockSource\(raw\(LaunchLockRules\.KEY_LOCK\), raw\(LaunchLockRules\.KEY_PIN\), null\)\)\.locked/);
  assert.match(code(`${host}/NativeMigrationPreviewActivity.kt`), /HomeAction\.LockNow -> launchLockViewModel\.lockNow\(\)/);
  assert.match(code(`${feature}/lock/LaunchLockViewModel.kt`), /fun lockNow\(\) = open\(animated = true\)/);
});

test('B214 (N28): exported-files info box with a real icon size, short text and an untruncated count chip', () => {
  const screen = code(`${feature}/exported/ExportedFilesScreen.kt`);
  assert.doesNotMatch(screen, /LucideIcon\(Lucide\.HardDrive, 8\.dp|Modifier\.width\(46\.25\.dp\)/);
  assert.match(screen, /LucideIcon\(Lucide\.HardDrive, 18\.dp, p\.TitleIcon\)/);
  assert.match(screen, /FT\(state\.savedLabel, 11\.25f, p\.InfoCount, FontWeight\.Bold, 16f\)/);
  assert.match(screen, /softCard\(p\.isLight, RoundedCornerShape\(15\.dp\), p\.InfoBg\)/);
});

test('UI-M8 stays Rial-only and display-only', () => {
  for (const f of ['payambank/PayambankScreen.kt', 'lock/LaunchLockScreen.kt', 'permissions/PermissionsScreen.kt', 'exported/ExportedFilesScreen.kt', 'home/HomeScreen.kt']) {
    assert.doesNotMatch(read(`${feature}/${f}`), /hesabno:currency|تومان/, f);
  }
});
