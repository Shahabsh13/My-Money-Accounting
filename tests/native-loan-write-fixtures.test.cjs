/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «وام‌ها و تسهیلات» / «خرید و اقساط» (فاز C، برش C-5) نباید از کد واقعی
 * `067-inline.js` (`Sq`: `Xt`/`Lt`/`zt`/`Et` و `onAddTransaction` لایهٔ `wrapPaymentJsx`) و اسکریپت 194 عقب بیفتد.
 * `app/src/test/resources/loans/js-loan-write-fixtures.json` را آزمون JVM `LoanWriteRulesTest` می‌خواند؛ اگر 067/194 عوض شود این‌جا
 * می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-loan-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-loan-write-fixtures.cjs');

test('committed loan-write fixtures equal a fresh run of the real 067/194 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-loan-write-fixtures.cjs --write');
});

test('loan-write fixtures cover pay/cancel/lottery/delete and the 194 lock', () => {
  const data = JSON.parse(fixtures.output());
  const first = data.pays.find((p) => p.name === 'bank-loan-first-pending');
  assert.equal(first.transactions[0].documentNumber, 16, 'max(documentNumber) + 1 skipping timestamp fallbacks');
  assert.equal(first.transactions[0].title, first.transactions[0].description);
  assert.equal(first.transactions[0].category, 'پرداخت قسط وام');
  const draft = data.pays.find((p) => p.name === 'purchase-category-and-draft').transactions[0];
  assert.equal(draft.notes, 'پرداخت با کارت');
  assert.equal(draft.hasManualDescription, true);
  assert.equal(data.pays.find((p) => p.name === 'bank-loan-last-completes').loans[0].status, 'completed');
  const refused = data.pays.find((p) => p.name === 'fiscal-refused-document');
  assert.equal(refused.installments.find((i) => i.id === 102).status, 'paid', 'WebView marks the installment paid without its document (B90 in Native)');
  assert.equal(refused.transactions.length, data.data.transactions.length);
  assert.equal(data.pays.find((p) => p.name === 'guard-linked-expense').closed.length, 0, 'guard keeps the dialog open');
  assert.equal(data.cancels.find((c) => c.name === 'purchase-string-ids-and-income-kept').transactions.some((t) => t.id === 9003), true);
  assert.deepEqual(data.locks.map((l) => l.locked), [true, true, true, true, false, false]);
});
