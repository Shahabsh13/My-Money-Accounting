'use strict';
// B217–B220 (تأیید مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۰۱): یادآور دقیق، شروع سرد پیامک بی گوگل/درایو، خواندن صندوق پیامک (۱۵ دقیقه، باز شدن، روشن شدن)
// با یکتایی مشترک. لایهٔ ۴ (سرویس پیش‌زمینهٔ «همیشه فعال») لغو مالک ۰۸:۰۸ — نباید در برنامه باشد.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const app = 'app/src/main/java/com/maymoney/app';
const native = 'app/src/nativeApp/java/com/maymoney/app/nativeapp';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');
const manifest = () => read('app/src/nativeApp/AndroidManifest.xml').replace(/<!--[\s\S]*?-->/g, '');

test('B217: reminders use exact alarms when allowed, inexact fallback, permissions only in the installed app', () => {
  const alarms = code(`${native}/ReminderAlarms.kt`);
  assert.match(alarms, /alarms\.setExactAndAllowWhileIdle\(AlarmManager\.RTC_WAKEUP, at, pi\)/);
  assert.match(alarms, /alarms\.canScheduleExactAlarms\(\)/);
  assert.match(alarms, /if \(!exact\) runCatching \{ alarms\.setAndAllowWhileIdle\(AlarmManager\.RTC_WAKEUP, at, pi\) \}/);
  const m = manifest();
  assert.match(m, /<uses-permission android:name="android\.permission\.USE_EXACT_ALARM" \/>/);
  assert.match(m, /<uses-permission android:name="android\.permission\.SCHEDULE_EXACT_ALARM" android:maxSdkVersion="32" \/>/);
  assert.doesNotMatch(read('app/src/main/AndroidManifest.xml'), /EXACT_ALARM/);
  const receiver = m.slice(m.indexOf('.nativeapp.ReminderReceiver'), m.indexOf('</receiver>', m.indexOf('.nativeapp.ReminderReceiver')));
  for (const a of ['BOOT_COMPLETED', 'TIME_SET', 'TIMEZONE_CHANGED', 'MY_PACKAGE_REPLACED', 'SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED']) {
    assert.ok(receiver.includes(a), a);
  }
});

test('B218: the background container builds no Google/Drive; the sms path notifies first and defers cloud work', () => {
  const alarms = code(`${native}/ReminderAlarms.kt`);
  const container = alarms.slice(alarms.indexOf('fun container(context: Context)'), alarms.indexOf('fun cloudContainer'));
  assert.doesNotMatch(container, /GoogleAccountLink|CloudAutoSync/);
  assert.match(alarms, /fun cloudContainer\(context: Context\): AppContainer = container\(context\)\.also \{ attachCloud\(context, it\) \}/);
  assert.match(alarms, /fun deferCloud\(context: Context, changed: Boolean\)[\s\S]*?deferredScope\.launch/);
  assert.match(code(`${native}/CloudSyncWorker.kt`), /ReminderAlarms\.cloudContainer\(applicationContext\)\.cloudSync/);
  // فقط کار همگام‌سازی ظرف ابری می‌سازد.
  for (const f of fs.readdirSync(path.join(root, native))) {
    if (f === 'CloudSyncWorker.kt' || f === 'ReminderAlarms.kt') continue;
    assert.doesNotMatch(code(`${native}/${f}`), /cloudContainer\(/, f);
  }
  const receiver = code(`${native}/BankSmsReceiver.kt`);
  assert.match(receiver, /goAsync\(\)/);
  // B233: شروع سرد/گرم برای «گزارش دریافت پیامک».
  assert.match(receiver, /SmsCaptureGate\.handleIncoming\(ctx, sender, body, ts, cold\)/);
  assert.doesNotMatch(receiver, /GoogleAccountLink|CloudAutoSync|cloudGateway/);
  const gate = code(`${native}/SmsCaptureGate.kt`);
  const incoming = gate.slice(gate.indexOf('suspend fun handleIncoming'), gate.indexOf('private fun canReadSms'));
  assert.ok(incoming.indexOf('processLocked(') < incoming.indexOf('ReminderAlarms.deferCloud('), 'notification before cloud work');
  // B233: اعلان سادهٔ مهلت (B218) اکنون در SmsIncomingFlow، پس از «اعلان اول» که پیش از پایگاه می‌رود.
  const flow = code(`${app}/domain/usecase/payambank/SmsIncomingFlow.kt`);
  assert.match(flow, /SmsInboxScanRules\.needsFallback\(fallbackBank, finished = false, posted = quickShown\)/);
  assert.match(incoming, /SmsCaptureNotifier\.postFallback\(app, bank, key\)/);
  assert.match(gate, /const val WORK_TIMEOUT_MS = 7_000L/);
  // «نادیده»/بی حساب/اعلان خاموش ⇒ onRecognized صدا زده نمی‌شود (پس اعلان ساده نیست).
  const use = code(`${app}/domain/usecase/payambank/SmsCaptureUseCase.kt`);
  const receive = use.slice(use.indexOf('suspend fun receive('), use.indexOf('private suspend fun suspicious'));
  assert.ok(receive.indexOf('isIgnored(') < receive.indexOf('onRecognized('));
  assert.ok(receive.indexOf('definedAccounts(') < receive.indexOf('onRecognized('));
  assert.match(receive, /if \(onRecognized != null && notificationsOn\(\)\) onRecognized\(bankName\.orEmpty\(\)\)/);
  // یادآورها هم پس از کارشان.
  assert.match(code(`${native}/ReminderReceiver.kt`), /ReminderAlarms\.deferCloud\(ctx,/);
});

test('B219/B220: inbox scan every 15 minutes, on app open and on boot; shared dedupe; READ_SMS only', () => {
  const worker = code(`${native}/SmsScanWorker.kt`);
  assert.match(worker, /PeriodicWorkRequestBuilder<SmsScanWorker>\(SmsInboxScanRules\.PERIOD_MINUTES, TimeUnit\.MINUTES\)/);
  assert.match(worker, /ExistingPeriodicWorkPolicy\.KEEP/);
  assert.doesNotMatch(worker, /NetworkType|cloud/i);
  assert.match(code(`${app}/domain/usecase/payambank/SmsInboxScanRules.kt`), /const val PERIOD_MINUTES = 15L/);
  const gate = code(`${native}/SmsCaptureGate.kt`);
  assert.match(gate, /Uri\.parse\("content:\/\/sms\/inbox"\)/);
  assert.match(gate, /if \(!canReadSms\(app\)\) return/);
  assert.match(gate, /Manifest\.permission\.READ_SMS/);
  assert.match(gate, /DevicePreferenceKey\.SMS_SCAN_LAST_ID/);
  assert.match(gate, /if \(SmsInboxScanRules\.isHandled\(handledText\(context\), key\)\) return null/);
  assert.equal((gate.match(/mutex\.withLock/g) || []).length, 2, 'receiver and scan share one lock');
  const activity = code(`${native}/NativeAppActivity.kt`);
  assert.match(activity, /SmsScanWorker\.schedule\(applicationContext\)/);
  assert.match(activity, /SmsCaptureGate\.scanInbox\(applicationContext, "app-open"\)/);
  const reminders = code(`${native}/ReminderReceiver.kt`);
  assert.match(reminders, /SmsScanWorker\.runNow\(ctx, "boot"\)/);
  const keys = read(`${app}/domain/model/DevicePreferenceKey.kt`);
  assert.match(keys, /SMS_SCAN_LAST_ID = "sms_capture_scan_last_id"/);
  assert.match(keys, /SMS_HANDLED = "sms_capture_handled"/);
  // بی migration: نسخهٔ پایگاه دست نخورد.
  assert.doesNotMatch(read(`${app}/data/local/db/AppDatabaseMigrations.kt`), /sms_capture/);
});

test('layer 4 (always-on foreground service) is not in the app (owner cancelled 2027-01-01 08:08)', () => {
  const m = manifest();
  assert.doesNotMatch(m, /FOREGROUND_SERVICE|REQUEST_IGNORE_BATTERY_OPTIMIZATIONS|<service\b/);
  for (const f of fs.readdirSync(path.join(root, native))) {
    assert.doesNotMatch(read(`${native}/${f}`), /startForeground|: Service\(\)|IGNORE_BATTERY_OPTIMIZATIONS|همیشه فعال/, f);
  }
});
