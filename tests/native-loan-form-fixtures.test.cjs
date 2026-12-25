/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS فرم افزودن/ویرایش وام یا خرید اقساطی (فاز C، برش C-5b) نباید از کد واقعی `067-inline.js`
 * (`_q`، کنش‌های `yt`/`gt` صفحهٔ `Sq` و `onAddTransaction` لایهٔ `wrapPaymentJsx`) عقب بیفتد.
 * `app/src/test/resources/loans/js-loan-form-fixtures.json` را آزمون JVM `LoanFormRulesTest` می‌خواند؛ اگر 067 عوض شود این‌جا می‌شکند:
 *   node tools/js/native-loan-form-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-loan-form-fixtures.cjs');

test('committed loan-form fixtures equal a fresh run of the real 067 form', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-loan-form-fixtures.cjs --write');
});

test('loan-form fixtures cover new/edit, documents on save and the WebView bugs B93/B94/B96', () => {
  const data = JSON.parse(fixtures.output());
  const by = (name) => data.scenarios.find((s) => s.name === name);
  const full = by('new-bank-loan-full');
  assert.deepEqual(full.transactions.slice(0, 2).map((t) => [t.category, t.documentNumber]),
    [['کارمزد و هزینه بانکی', 14], ['تسهیلات و وام بانکی', 13]], 'documents prepended in creation order, numbers max + 1 onwards');
  assert.equal(full.loans[0].reminderDaysBefore, 7);
  assert.equal(full.installments.filter((i) => i.loanId === data.loanId).length, 12);
  assert.equal(by('new-purchase-down-payment').transactions[0].description, 'پیش‌پرداخت نقدی لپ‌تاپ (دیجی‌کالا)');
  assert.equal(by('new-initial-type-lottery').transactions[0].category, 'دریافت سهم قرعه‌کشی خانگی');
  const keeps = by('edit-bank-loan-keeps-paid').installments.filter((i) => i.loanId === 1);
  assert.deepEqual(keeps.map((i) => [i.id, i.status, i.amount]), [[101, 'paid', 40000000], [102, 'pending', 35000000], [103, 'pending', 35000000], [104, 'pending', 35000000]]);
  assert.equal(by('new-bank-loan-fiscal-refused').loans.length, 6, 'WebView keeps the loan when the document is refused (B93)');
  assert.ok(by('edit-personal-non-numeric-id').installments.filter((i) => i.loanId === 'abc').every((i) => i.id === null), 'B94');
  assert.equal(by('new-bank-loan-fee-hidden-by-spent').transactions[0].category, 'کارمزد و هزینه بانکی', 'B96');
  assert.equal(by('edit-purchase-string-id').opened.accounts['حساب کسر پیش‌پرداخت نقدی:'], 'صندوق');
});
