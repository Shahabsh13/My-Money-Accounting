'use strict';
// نسخهٔ ۲.۰.۲ — اصلاح‌های تست گوشی مالک (۲۰۲۷-۰۱-۰۱): B231 بسته شدن ردیف باز «تراکنش‌ها» با زبانه‌های پایین (و ماندن آن پس از
// برگشت از صفحهٔ زیرین)، B232 حافظهٔ پیمایش هر صفحه هنگام برگشت، B233 «اعلان اول» گیرندهٔ پیامک پیش از پایگاه + «گزارش دریافت پیامک»،
// B234 منوی ⋮ حساب‌ها روی لایهٔ بالای صفحه (نزدیک پایین رو به بالا). منطق حسابداری، Room، قالب پشتیبان و `hesabno:currency` دست نمی‌خورند.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const exists = (p) => fs.existsSync(path.join(root, p));
const app = 'app/src/main/java/com/maymoney/app';
const feature = `${app}/ui/feature`;
const host = 'app/src/debug/java/com/maymoney/app/nativepreview';
const native = 'app/src/nativeApp/java/com/maymoney/app/nativeapp';
const unit = 'app/src/test/java/com/maymoney/app';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('B231: bottom-tab switch collapses the expanded transaction row; back from a sub-page keeps it', () => {
  const vm = code(`${feature}/transactions/TransactionsViewModel.kt`);
  assert.match(vm, /fun collapse\(\) \{\s*keptDepth = 0\s*_state\.update \{ it\.copy\(expanded = null, card = null, scrollIndex = null\) \}/);
  const nav = code(`${app}/ui/navigation/RouteNavigator.kt`);
  assert.match(nav, /class RouteNavigator\(/);
  assert.match(nav, /private val onResetTab: \(Int\) -> Unit/);
  const h = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(h, /onResetTab = \{ s -> if \(s == SCREEN_TRANSACTIONS\) transactionsViewModel\.collapse\(\) \}/);
  assert.ok(exists(`${unit}/ui/navigation/RouteNavigatorTest.kt`));
  assert.match(read(`${unit}/ui/feature/transactions/TransactionsActionsViewModelTest.kt`), /collapse\(\)/);
});

test('B232: each route keeps its saveable state (scroll) on back; forward opens fresh', () => {
  const mem = code(`${app}/ui/navigation/RouteMemory.kt`);
  assert.match(mem, /holder\.SaveableStateProvider\(key, content\)/);
  assert.match(mem, /fun forget\(key: String\) = holder\.removeState\(key\)/);
  const h = code(`${host}/NativeMigrationPreviewActivity.kt`);
  assert.match(h, /val routes = rememberRouteMemory\(\)/);
  const vm = code(`${feature}/transactions/TransactionsViewModel.kt`);
  assert.match(vm, /val initial = maxOf\(pageSize, keptDepth \+ pageSize\)/);
  assert.match(vm, /fun keepDepth\(rows: Int\)/);
  assert.ok(exists(`${unit}/ui/navigation/RouteMemoryTest.kt`));
});

test('B233: SMS receiver notifies first from memory, before any Room work; full processing is cancellable', () => {
  const flow = code(`${app}/domain/usecase/payambank/SmsIncomingFlow.kt`);
  const quickAt = flow.indexOf('host.postQuick(');
  const processAt = flow.indexOf('host.process(');
  assert.ok(quickAt > 0 && processAt > quickAt, 'quick notification is posted before processing starts');
  assert.match(flow, /withTimeoutOrNull\(timeoutMs\) \{ work\.await\(\) \}/);
  assert.match(flow, /val work = scope\.async \{/);
  assert.match(flow, /host\.cancelQuick\(key\)/);
  assert.match(flow, /host\.postFallback\(fallbackBank, key\)/);
  const quick = code(`${app}/domain/usecase/payambank/SmsQuickRules.kt`);
  assert.match(quick, /fun decide\(sender: String\?, body: String, profile: SmsQuickProfile\?\): Decision/);
  assert.doesNotMatch(quick, /Room|Dao|runBlocking/);
  const gate = code(`${native}/SmsCaptureGate.kt`);
  assert.match(gate, /SmsIncomingFlow\(/);
  assert.match(gate, /noBackupFilesDir/);
  for (const t of ['payambank/SmsIncomingFlowTest.kt', 'payambank/SmsQuickAndLogRulesTest.kt']) assert.ok(exists(`${unit}/${t}`), t);
});

test('B233: «گزارش دریافت پیامک» keeps the last 30 events in a local no-backup file, never SMS text or sender', () => {
  const rules = code(`${app}/domain/usecase/payambank/SmsReceiveLogRules.kt`);
  assert.match(rules, /const val MAX = 30/);
  assert.match(rules, /\(listOf\(entry\) \+ list\)\.take\(MAX\)/);
  const entry = code(`${app}/domain/model/SmsReceiveLogEntry.kt`);
  assert.doesNotMatch(entry, /\bbody\b|\bsender\b\s*:/);
  const repo = code(`${app}/data/repository/SmsReceiveLogRepositoryImpl.kt`);
  assert.match(repo, /const val FILE_NAME = "sms_receive_log\.txt"/);
  const di = code(`${app}/di/AppContainer.kt`);
  assert.match(di, /appContext\.noBackupFilesDir, com\.maymoney\.app\.data\.repository\.SmsReceiveLogRepositoryImpl\.FILE_NAME/);
  const screen = code(`${feature}/permissions/PermissionsScreen.kt`);
  assert.match(screen, /const val SMS_RECEIVE_LOG_TAG = "permissions-sms-receive-log"/);
  assert.match(screen, /state\.smsLog\?\.let \{ log ->/);
  assert.ok(exists(`${unit}/ui/feature/permissions/SmsReceiveLogScreenshotTest.kt`));
});

test('B234: accounts ⋮ menu floats on the page top layer and flips up near the bottom', () => {
  const s = code(`${feature}/accounts/AccountsScreen.kt`);
  assert.match(s, /OverflowMenuLayer\(Modifier\.fillMaxSize\(\)\) \{\s*AccountsContent\(/);
  assert.match(s, /OverflowMenuAnchor\(\s*open = open,\s*onDismiss = onCloseMenu,\s*menu = \{ AccountMenu\(item, onCloseMenu\) \}/);
  assert.match(s, /if \(open && LocalOverflowMenuLayer\.current == null\)/);
  const place = code(`${app}/ui/components/OverflowMenuPlacement.kt`);
  assert.match(place, /if \(below \+ menuHeight <= limit\) return Spot\(x\.toInt\(\), below\.toInt\(\), false\)/);
  assert.match(place, /if \(above >= margin\) return Spot\(x\.toInt\(\), above\.toInt\(\), true\)/);
  assert.ok(exists(`${unit}/ui/feature/accounts/AccountsOverflowMenuScreenshotTest.kt`));
});

test('v2.0.2: Rial only — no new code touches hesabno:currency', () => {
  for (const f of [
    `${app}/domain/usecase/payambank/SmsIncomingFlow.kt`,
    `${app}/domain/usecase/payambank/SmsQuickRules.kt`,
    `${app}/domain/usecase/payambank/SmsReceiveLogRules.kt`,
    `${app}/data/repository/SmsQuickProfileRepositoryImpl.kt`,
    `${app}/data/repository/SmsReceiveLogRepositoryImpl.kt`,
    `${app}/ui/navigation/RouteNavigator.kt`,
    `${app}/ui/navigation/RouteMemory.kt`,
    `${app}/ui/components/OverflowMenuPlacement.kt`,
  ]) assert.doesNotMatch(read(f), /hesabno:currency/, f);
});

test('v2.0.2: version at least 2.0.2 / 17 (2.0.3/18 checked in native-v203-phone-fixes)', () => {
  const v = read('version.properties');
  assert.ok(Number(/^versionCode=(\d+)$/m.exec(v)[1]) >= 17);
});
