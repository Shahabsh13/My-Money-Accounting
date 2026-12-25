/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS نوشتن‌های «پیامبانک هوشمند» (فاز C برش C-4b بخش ۲) نباید از کد واقعی WebView عقب بیفتد.
 * `app/src/test/resources/payambank/js-payambank-write-fixtures.json` را آزمون‌های JVM `BankSmsParserTest` و `BankSmsWriteRulesTest`
 * می‌خوانند؛ اگر `005c`، `bank-sms-samples.js`، `T1`/`_0`/`ou` یا دست‌گیره‌های `zq` عوض شوند این‌جا می‌شکند:
 *   node tools/js/native-payambank-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-payambank-write-fixtures.cjs');

test('committed payambank write fixtures equal a fresh run of the real WebView code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-payambank-write-fixtures.cjs --write');
});

test('payambank fixtures pin the WebView behaviours behind B87/B88/B89 and owner rule 10', () => {
  const f = fixtures.buildFixtures();
  const op = Object.fromEntries(f.ops.map((o) => [o.name, o.result]));
  // B88: id-less messages are all toggled together and cannot be deleted.
  assert.deepEqual(op['type-no-id'].inbox.filter((m) => !m.id).map((m) => m.type), ['income', 'income']);
  assert.equal(op['delete-no-id'].inbox, null);
  // B89: the pattern sample is added even when the same text is already in the inbox.
  assert.equal(op['pattern-save-sample-duplicate'].inbox.filter((m) => m.rawText === f.inbox[0].rawText).length, 3);
  // Owner rule 10 differs from _0 only on ties; WebView shows nothing for two «بانک صادرات» accounts.
  assert.equal(f.match.find((m) => m.bankName === 'بانک صادرات').account, null);
  // B87: ou() falls back to the three samples only when no inbox is stored (009 always stores one).
  assert.deepEqual(f.samples.map((s) => s.id), ['sms-sample-1', 'sms-sample-2', 'sms-sample-3']);
  assert.ok(f.parse.length > 60);
});
