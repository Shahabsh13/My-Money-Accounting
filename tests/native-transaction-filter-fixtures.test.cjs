/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS «فیلتر تراکنش» فهرست تراکنش‌ها (فاز C، برش C-1c) نباید از کد واقعی `067-inline.js` عقب بیفتد.
 * `app/src/test/resources/transactions/js-transaction-filter-fixtures.json` را آزمون JVM `TransactionFilterRulesTest` می‌خواند؛
 * اگر `yb`/`he`/`ke`/`Ot`/`F9` عوض شوند این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-transaction-filter-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-transaction-filter-fixtures.cjs');

test('committed transaction-filter fixtures equal a fresh run of the real 067 filter code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-transaction-filter-fixtures.cjs --write');
});

test('transaction-filter fixtures cover every filter group, the B45 date cases and the missing-amount rule', () => {
  const { cases, defaults, options } = fixtures.buildFixtures();
  const byName = Object.fromEntries(cases.map((c) => [c.name, c]));
  assert.equal(byName.default.count, 0);
  assert.equal(byName.default.webView.length, fixtures.buildFixtures().transactions.length);
  assert.equal(byName.everything.count, 11, 'every group counts once');
  for (const name of ['start-date', 'end-date', 'range']) assert.notDeepEqual(byName[name].webView, byName[name].native, `B45 ${name}`);
  assert.ok(byName['min-amount'].webView.includes('10') && !byName['min-amount'].native.includes('10'), 'missing amount counts as 0 in Native');
  assert.deepEqual(defaults.types, { income: true, expense: true, transfer: true });
  assert.deepEqual(options.projects, ['بازسازی', 'سفر شمال']);
  for (const c of cases) if (!['start-date', 'end-date', 'range', 'min-amount', 'amount-range', 'combined'].includes(c.name)) assert.deepEqual(c.webView, c.native, c.name);
});
