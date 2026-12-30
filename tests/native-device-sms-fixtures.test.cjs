/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS «پیامک گوشی» در «پیامبانک» (گام ۷، ۲۰۲۶-۱۲-۳۰) نباید از کد واقعی WebView عقب بیفتد.
 * `app/src/test/resources/payambank/js-device-sms-fixtures.json` را آزمون JVM `BankSmsIngestRulesTest` می‌خواند؛ اگر `i$`،
 * `__hesabnoSyncDeviceBankSms`، `__hesabnoBuildSmsNotification`، `__hesabnoOpenSmsFromNotification`/`__hesabnoOpenAddFromSms`،
 * `T1`/`_0`، 005c یا نمونه‌های بانک عوض شوند این‌جا می‌شکند:
 *   node tools/js/native-device-sms-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-device-sms-fixtures.cjs');

test('committed device-SMS fixtures equal a fresh run of the real WebView code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-device-sms-fixtures.cjs --write');
});

test('device-SMS fixtures pin the WebView behaviours behind B173/B174 and the five-notification cap', () => {
  const f = fixtures.buildFixtures();
  const ingest = Object.fromEntries(f.ingest.map((c) => [c.name, c.result]));
  // Only the first five new messages are announced; with shouldNotify === false none.
  assert.equal(ingest['six-new-notify-five'].count, 6);
  assert.equal(ingest['six-new-notify-five'].center.length, 5);
  assert.equal(ingest['no-notify'].center.length, 0);
  // B173: WebView announces regardless of the in-app «اعلان‌ها» switch (the fixture has no such check at all).
  assert.equal(ingest['new-and-duplicates'].native.length, 2);
  // B174: without a unique account the bank name goes into the account row.
  const blu = f.open.find((o) => o.target.startsWith('+۴'));
  assert.equal(blu.opened.tpl.from, 'بلوبانک');
  // A missing id is not found and opens nothing.
  assert.equal(f.open.find((o) => o.target === 'missing').ok, false);
});
