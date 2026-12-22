/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «بودجه‌بندی هوشمند» (فاز C، برش C-6) نباید از کد واقعی `067-inline.js` (فرم
 * `Dq`، `K`/`Q`/`he` صفحهٔ `Mq`) عقب بیفتد. `app/src/test/resources/budgets/js-budget-write-fixtures.json` را آزمون JVM
 * `BudgetWriteRulesTest` می‌خواند؛ اگر 067 عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-budget-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-budget-write-fixtures.cjs');

test('committed budget-write fixtures equal a fresh run of the real 067 form/page code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-budget-write-fixtures.cjs --write');
});

test('budget-write fixtures cover new/edit/invalid records, the 50-30-20 model, id saves and id deletes', () => {
  const data = JSON.parse(fixtures.output());
  assert.ok(data.forms.some((f) => f.record && f.record.periodMonth === undefined && f.record.period === 'yearly'), 'a yearly record without periodMonth');
  assert.ok(data.forms.filter((f) => f.record === null).length >= 3, 'invalid forms write nothing');
  const edit = data.forms.find((f) => f.name === 'edit-keeps-id-and-created').record;
  assert.equal(edit.id, 777);
  assert.equal(edit.createdAt, '1405/01/05');
  assert.equal(edit.color, undefined, 'WebView drops keys the form does not know (B53 in Native)');
  const model = data.models.find((m) => m.name === 'income-sum');
  assert.deepEqual(model.result.slice(-4).map((b) => b.limitAmount), [120000001, 37500001, 18000000, 18750000]);
  assert.equal(data.models.find((m) => m.name === 'no-income-fallback').result.slice(-4)[0].limitAmount, 280000000);
  assert.equal(data.deletes.find((d) => d.name === 'delete-duplicate-ids').result.length, 3, 'WebView deletes every budget with the id (B52 in Native)');
});
