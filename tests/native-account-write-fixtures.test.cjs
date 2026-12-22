/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «سرفصل حساب‌ها» و انتخابگر حساب (فاز C، برش C-3) نباید از کد واقعی
 * `067-inline.js` (`I9`، فرم `wk`، `Jd`، `Mr`، `_e`/`Oe`) و `000-default-accounts.js` (`__hesabnoIsLocked`) عقب بیفتد.
 * `app/src/test/resources/accounts/js-account-write-fixtures.json` را آزمون JVM `AccountWriteRulesTest` می‌خواند؛ اگر WebView عوض
 * شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-account-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-account-write-fixtures.cjs');

test('committed account-write fixtures equal a fresh run of the real 067/000 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-account-write-fixtures.cjs --write');
});

test('account-write fixtures cover codes, bank names, form errors, pin limit, lock/use/delete and id-wide WebView actions', () => {
  const data = JSON.parse(fixtures.output());
  assert.equal(data.codes.find((c) => c.group === 'expense' && c.parentId === 1).page, '50110');
  assert.equal(data.bankNames.find((b) => b.title === 'جاری').name, 'بانک ملت (جاری) - ۱۲۳۴۵۶');
  assert.equal(data.forms.find((f) => f.name === 'bank-missing-account').saved, null);
  assert.ok(data.pins.find((p) => p.name === 'pin-limit').page.alerts.length === 1, 'the 15-pin limit alerts');
  const locked = data.deletes.find((d) => d.name === 'locked-parent');
  assert.equal(locked.result.length, data.accounts.length, 'a locked account is never deleted');
  const dup = data.deletes.find((d) => d.name === 'unused-leaf');
  assert.equal(dup.result.filter((a) => a.id === 40).length, 0, 'WebView deletes every account sharing the id (B71 in Native)');
  assert.ok(data.deletes.find((d) => d.name === 'used-deactivates-with-children').result.filter((a) => a.active === false).length >= 2);
});
