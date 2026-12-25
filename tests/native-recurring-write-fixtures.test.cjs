/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «دوره‌ای و میانبرهای سریع» (فاز C، برش C-7) نباید از کد واقعی
 * `067-inline.js` (`Eq` effect/`Ce`/`ge`، `Aq` `T`/`P`/`I`/`U`، `xk`/`ns`/`lr`، `P9` `L9`/`S`/`_`/`z`/حذف) عقب بیفتد.
 * `app/src/test/resources/recurring/js-recurring-write-fixtures.json` را آزمون JVM `RecurringWriteRulesTest` می‌خواند؛ اگر 067 عوض
 * شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-recurring-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-recurring-write-fixtures.cjs');

test('committed recurring-write fixtures equal a fresh run of the real 067 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-recurring-write-fixtures.cjs --write');
});

test('recurring-write fixtures cover the form, page actions, xk and shortcuts', () => {
  const data = JSON.parse(fixtures.output());
  assert.equal(data.templates.length, 6);
  assert.equal(data.forms.find((f) => f.name === 'defaults-edit-missing-amount').state.error !== undefined, true, 'WebView edit form crashes without amount (B105 in Native)');
  const monthly = data.submits.find((s) => s.name === 'new-expense-monthly').record;
  assert.equal(monthly.amount, 25000000);
  assert.equal(monthly.totalExecutions, 0);
  assert.equal(data.submits.find((s) => s.name === 'invalid-title').record, null);
  const reg = data.registers.find((r) => r.name === 'register-0');
  assert.equal(reg.documents.length, 1);
  assert.equal(reg.documents[0].documentNumber, undefined, 'WebView register document has no documentNumber (B98 in Native)');
  assert.match(data.registers.find((r) => r.name === 'register-3').documents[0].title, /NaN/, 'missing totalExecutions → NaN (B100 in Native)');
  assert.equal(data.deletes.find((d) => d.name === 'delete-duplicate-ids').result.length, data.rules.length - 2, 'WebView deletes every same-id rule (B103 in Native)');
  assert.equal(data.shortcutSaves.find((s) => s.name === 'edit-numeric-amount').error, 're.trim is not a function', 'B106 in Native');
});
