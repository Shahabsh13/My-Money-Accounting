/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS فرم سند فاز C برش C-2 (سند مرکب، سند اصلاحی، برگشت وجه، پیوست، میانبر) نباید از کد واقعی
 * `067-inline.js`، اسکریپت‌های 132/133 و `000a` عقب بیفتد. `app/src/test/resources/transactions/js-document-form-fixtures.json` را
 * آزمون JVM `DocumentFormRulesTest` می‌خواند؛ اگر `nt`/`Bt`/`Te`/`ie` یا 132/133 عوض شوند این‌جا می‌شکند:
 *   node tools/js/native-document-form-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-document-form-fixtures.cjs');

test('committed document-form fixtures equal a fresh run of the real WebView code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-document-form-fixtures.cjs --write');
});

test('document-form fixtures cover B60, B63, B64 and B65', () => {
  const f = fixtures.buildFixtures();
  const byName = Object.fromEntries(f.compound.map((c) => [c.name, c]));
  const balance = byName['expense-unbalanced'].errors.find((e) => e.field === 'compoundBalance');
  assert.match(balance.message, /تراز خودکار/, 'B60: WebView message refers to the missing button');
  for (const name of ['expense-general', 'income-general']) {
    assert.deepEqual(byName[name].errors, [], `B65: WebView saves ${name}`);
    assert.equal(byName[name].sums.Be, false, `B65: ${name} panel is not balanced`);
    assert.ok(byName[name].record, `B65: ${name} record is written`);
  }
  assert.ok(f.refund.docNumbers.webView133 > 1e12, 'B63: 133 counts time-based ids');
  assert.ok(f.refund.docNumbers.webView132 < 1e9, 'B63: 132 ignores ids >= 1e9');
  assert.match(f.refund.receipt.date, /^[۰-۹]{4}\/[۰-۹]{2}\/[۰-۹]{2}$/, 'B64: 133 stores Persian digits');
  assert.ok(f.templates.length === 4 && f.simple.length === 3);
});
