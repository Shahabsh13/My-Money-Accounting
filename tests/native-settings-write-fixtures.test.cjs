/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS پنجره‌های نوشتنی «تنظیمات پایه» (فاز C، برش C-8) نباید از کد واقعی `067-inline.js`
 * (`Fq`/`Oq`/`Ql`/`Rq`: «قفل امنیتی برنامه»، «اعلان‌ها»، «چک وام و قسط»، «جداسازی ارقام») و فهرست/قاعدهٔ انتخاب اسکریپت 076 عقب بیفتد.
 * `app/src/test/resources/settings/js-settings-write-fixtures.json` را آزمون JVM `SettingsWriteRulesTest` می‌خواند؛ اگر WebView
 * عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-settings-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-settings-write-fixtures.cjs');

test('committed settings-write fixtures equal a fresh run of the real 067/076 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-settings-write-fixtures.cjs --write');
});

test('settings-write fixtures cover PIN/biometric rules, notifications, check-alert days, number format and B114–B118', () => {
  const data = JSON.parse(fixtures.output());
  const scenario = (list, name) => { const s = list.find((x) => x.name === name); assert.ok(s, name); return s; };
  const last = (list, name) => { const s = scenario(list, name); return s.steps[s.steps.length - 1].after; };
  const enable = last(data.scenarios, 'enable-lock');
  assert.deepEqual(enable.storage, { 'hesabno:lock': 'true', 'hesabno:pin': '1234', 'hesabno:biometric': 'true', 'hesabno:permissions': '{"biometrics":true}' });
  const blocked = scenario(data.scenarios, 'biometric-blocked').steps;
  assert.equal(blocked[2].after.dialog.biometric, false, 'biometric cannot be enabled without a ready PIN');
  assert.equal(blocked[6].after.dialog.biometric, true, 'biometric enabled once the PIN is confirmed');
  assert.deepEqual(last(data.scenarios, 'save-mismatch').storage, {}, 'a mismatched confirmation writes nothing');
  assert.equal(last(data.scenarios, 'disable-lock').storage['hesabno:pin'], '4321', 'turning the lock off keeps the stored PIN');
  assert.equal(last(data.scenarios, 'check-days').storage['hesabno:checkAlertDays'], '7');
  assert.equal(last(data.scenarios, 'number-format').storage['hesabno:numFormat'], 'standard');
  assert.equal(last(data.bugs, 'B114-close-keeps-unsaved').dialog.pin, '1234', 'WebView keeps the unsaved PIN after ×');
  assert.deepEqual(last(data.bugs, 'B115-unchanged-pin-needs-confirm').dialog.invalid, ['hesabno-security-pin-confirm-input']);
  assert.equal(last(data.bugs, 'B116-arabic-digits').dialog.pin, '');
  assert.equal(last(data.bugs, 'B117-invalid-stored-pin-ready').dialog.biometric, true);
  assert.equal(last(data.bugs, 'B118-eleven-days-selects-one').storage['hesabno:checkAlertDays'], '1');
});
