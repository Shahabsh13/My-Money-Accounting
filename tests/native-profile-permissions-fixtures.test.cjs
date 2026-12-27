/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS «مدیریت دسترسی‌ها» و «ذخیره و تأیید» پروفایل (فاز C، برش C-8c) نباید از کد واقعی
 * `067-inline.js` (`vu`/`B4`/`db`/`__hesabnoOnNativePermissionResult`/`__hesabnoRequestDevicePermission`/`ub`/`oq` و
 * `Lj`/`m9`/`p9`/`mb`/`Hq`/`Gq`) عقب بیفتد. `app/src/test/resources/settings/js-profile-permissions-fixtures.json` را آزمون‌های JVM
 * `PermissionsWriteRulesTest` و `ProfileWriteRulesTest` می‌خوانند؛ اگر WebView عوض شود این‌جا می‌شکند:
 *   node tools/js/native-profile-permissions-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-profile-permissions-fixtures.cjs');

test('committed profile/permissions fixtures equal a fresh run of the real 067 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-profile-permissions-fixtures.cjs --write');
});

test('profile/permissions fixtures cover toggles, reset, device results, profile save and B124–B127', () => {
  const data = JSON.parse(fixtures.output());
  const find = (list, name) => { const s = list.find((x) => x.name === name); assert.ok(s, name); return s; };
  const last = (list, name) => { const s = find(list, name); return s.steps[s.steps.length - 1].after; };
  assert.equal(JSON.parse(last(data.permissions, 'toggle-off-storage').storage['hesabno:permissions']).storage, false);
  assert.equal(last(data.permissions, 'reset').storage['hesabno:biometric'], 'false');
  assert.equal(find(data.permissions, 'toggle-on-notifications-dialog-granted').steps[1].after.dialog, 'notifications');
  assert.deepEqual(find(data.permissions, 'toggle-on-notifications-settings').steps[1].after.log, ['openAppNotificationSettings']);
  assert.equal(last(data.permissionBugs, 'B124-biometric-without-pin').storage['hesabno:biometric'], 'true', 'WebView enables biometric without a PIN');
  assert.equal(last(data.permissionBugs, 'B125-first-write-turns-off-os-grants').count, '(۲ از ۷ فعال)');
  assert.equal(last(data.permissionBugs, 'B125-stale-biometric-resync').storage['hesabno:biometric'], 'true');
  assert.ok(find(data.permissionBugs, 'B126-grant-all-concurrent-requests').steps[1].after.log.includes('requestIgnored:sms'));
  assert.equal(JSON.parse(last(data.permissionBugs, 'B127-clipboard-never-granted').storage['hesabno:permissions']).clipboardGranted, false);
  const first = last(data.profile, 'first-save-no-profile');
  assert.equal(first.stored.joinDate, data.today);
  assert.equal(first.back, 1);
  assert.equal(find(data.profile, 'legacy-join-date').loadWrite.joinDate, data.today, 'm9 rewrites the legacy join date on load (B7)');
  assert.deepEqual(find(data.profile, 'invalid-first-name').steps[1].after.toasts, ['⚠️ لطفاً نام خود را وارد کنید']);
});
