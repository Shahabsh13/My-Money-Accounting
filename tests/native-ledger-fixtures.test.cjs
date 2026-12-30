/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS (مرحلهٔ ۴ مهاجرت Native) نباید از کد واقعی JS عقب بیفتد.
 *
 * `app/src/test/resources/ledger/js-ledger-fixtures.json` را آزمون JVM (`LedgerJsDifferentialTest` و
 * `LedgerSqlAggregatesTest`) می‌خواند. این آزمون همان فایل را از ledger.js/reporting.js/reports.js دوباره
 * می‌سازد و باید بایت‌به‌بایت برابر باشد؛ اگر قاعدهٔ JS عوض شود، این‌جا می‌شکند تا fixture (و Kotlin) هم‌گام شوند:
 *   node tools/js/native-ledger-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-ledger-fixtures.cjs');
const ledger = require('../webview-reference/assets/src/domain/ledger.js');
const accountsDomain = require('../webview-reference/assets/src/domain/accounts.js');

test('committed Kotlin ledger fixtures equal a fresh run of the real JS domain code', () => {
  const committed = fs.readFileSync(fixtures.OUTPUT, 'utf8');
  assert.equal(committed, fixtures.serialize(), 'run: node tools/js/native-ledger-fixtures.cjs --write');
});

test('ledger fixtures cover default accounts, transfers, compound documents, checks and edge cases', () => {
  const { cases } = fixtures.buildFixtures();
  assert.equal(cases.length, 5);
  const all = cases.flatMap((item) => item.transactions);
  assert.ok(all.some((t) => t.type === 'transfer'));
  assert.ok(all.some((t) => t.isCompound && Array.isArray(t.compoundSources) && t.compoundSources.includes(null)), 'irregular compound');
  assert.ok(all.some((t) => typeof t.amount === 'string'), 'string amount');
  assert.ok(all.some((t) => t.amount === undefined), 'missing amount');
  assert.ok(all.some((t) => /^\d{4}\/\d\//.test(t.date || '')), 'unpadded date');
  assert.ok(all.some((t) => t.isRefundReceipt && t.reversalOfDocNumber != null), 'refund lookup');
  assert.ok(all.some((t) => t.check && t.check.status === 'cleared' && t.check.linkedBank), 'cleared check with linked bank');
  assert.ok(cases.some((item) => item.accounts.length >= 197), 'default chart of accounts');
  assert.ok(cases.reduce((sum, item) => sum + item.statements.length, 0) > 100);
});

test('fixture balances agree with accountBalance (the pure per-account JS reference)', () => {
  for (const item of fixtures.buildFixtures().cases) {
    const rows = ledger.balancesForAll(item.accounts, item.transactions);
    item.accounts.forEach((account, index) => {
      const expected = accountsDomain.accountBalance(account, item.accounts, item.transactions);
      assert.equal(rows[index].transactionCount, expected.transactionCount, `${item.name} #${index}`);
      if (Number.isFinite(expected.balance)) assert.equal(rows[index].balance, expected.balance, `${item.name} #${index}`);
    });
  }
});
