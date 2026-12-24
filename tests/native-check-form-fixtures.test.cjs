/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS روش «چک صیادی» فرم سند (فاز C برش C-4b) نباید از کد واقعی `067-inline.js` عقب بیفتد.
 * `app/src/test/resources/transactions/js-check-form-fixtures.json` را آزمون JVM `CheckFormRulesTest` می‌خواند؛ اگر `zt`/`Kt`/`nt`/`Xs`/
 * `lr`/`$q`/`Pq` عوض شوند این‌جا می‌شکند:
 *   node tools/js/native-check-form-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-check-form-fixtures.cjs');

test('committed check-form fixtures equal a fresh run of the real WebView code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-check-form-fixtures.cjs --write');
});

test('check-form fixtures cover the check branch, 136 and B85', () => {
  const f = fixtures.buildFixtures();
  const byName = Object.fromEntries(f.cases.map((c) => [c.name, c]));
  assert.equal(byName['expense-valid'].record.account, 'اسناد پرداختنی');
  assert.equal(byName['expense-valid'].record.check.linkedBank, 'بانک ملت');
  assert.equal(byName['income-cleared'].record.account, 'بانک ملی');
  assert.deepEqual(byName['expense-no-system'].errors.map((e) => e.field), ['systemCheckAccount']);
  assert.equal(byName['expense-fee-on'].record.feeAmount, 500, '136 hides the fee toggle; the raw form would still write it');
  assert.deepEqual(byName['income-no-issuer-bank'].errors, [], 'B85: Vq has no issuer-bank error (110 relies on the browser bubble)');
  assert.equal(byName['transfer-check-method'].zt, false);
});
