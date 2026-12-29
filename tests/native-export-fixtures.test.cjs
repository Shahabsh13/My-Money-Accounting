/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS خروجی‌های اکسل/PDF گزارش‌ها و بایگانی «فایل‌های خروجی» (فاز C، برش C-9b بخش ۱) نباید از کد واقعی
 * `067-inline.js` (SheetJS 0.18.5 همان بسته، `X$`/`K$`/`q$`/`Y$`/`Vo`/`V$`/`H$`/`Ho`، `F` در `tq` و `N`/`y`/`j` در `yq`) عقب بیفتد.
 * `app/src/test/resources/exports/js-export-fixtures.json` را آزمون JVM `ExportFileRulesTest` می‌خواند؛ اگر WebView عوض شود این‌جا می‌شکند:
 *   node tools/js/native-export-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-export-fixtures.cjs');

test('committed export fixtures equal a fresh run of the real 067 export code', async () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), await fixtures.output(), 'run: node tools/js/native-export-fixtures.cjs --write');
});

test('export fixtures record the WebView behaviour Native diverges from (B139, B141) and the archive messages', async () => {
  const data = JSON.parse(await fixtures.output());
  const scenario = (name) => data.scenarios.find((s) => s.name === name);
  const archive = (name) => data.archive.find((s) => s.name === name);
  const xlsx = Buffer.from(scenario('balances-excel').base64, 'base64').toString('latin1');
  assert.ok(xlsx.includes('<sheetView workbookViewId="0"/>'), 'B139: SheetJS ignores sheet["!views"] rightToLeft');
  assert.ok(Buffer.from(data.rtl.balances, 'base64').toString('latin1').includes('<sheetView workbookViewId="0" rightToLeft="1"/>'));
  assert.ok(scenario('balances-pdf').text.includes('<strong>حقوق & مزایا <ماهانه></strong>'), 'B140: account text is not escaped');
  assert.equal(scenario('vo-trim').stored.length, 25);
  assert.equal(archive('delete-idless').stored.length, 4, 'B141: deleting one id-less record deletes every id-less record');
  assert.deepEqual(archive('clear-all').toasts, ['تمام فایل‌های خروجی پاک شدند.']);
  assert.equal(archive('clear-all').stored, null);
  assert.deepEqual(archive('save-bare').toasts, ['فایل «bare.xlsx» در حافظه دستگاه شما ذخیره شد.']);
  assert.equal(archive('save-bare').filename, null, 'a record without content saves nothing but still says it was saved');
});

test('statement export fixtures record the WebView bugs Native fixes (B142–B145)', async () => {
  const data = JSON.parse(await fixtures.output());
  const scenario = (name) => data.scenarios.find((s) => s.name === name);
  const excel = scenario('statement-excel').record.tableData;
  assert.equal(excel[1]['بستانکار (کاهش)'], '', 'B145: expense row credit reads the missing amount field');
  assert.equal(excel[1]['مانده پس از تراکنش'], '', 'B143: a negative running balance prints empty');
  const share = scenario('statement-share');
  assert.ok(share.text.includes('<div><strong>جمع بدهکار:</strong>  ریال</div>'), 'B144: totals come from missing _e fields');
  assert.ok(share.summary.includes('➕ جمع بدهکار/ورودی: ۰ ریال'), 'B144: summary totals are always zero');
  assert.ok(share.summary.endsWith('واریز حقوق · ۰ ریال'), 'B145: summary rows read the missing amount field');
  assert.deepEqual(share.clipboard, [share.summary], 'the summary text is written to the clipboard');
  const archive = data.archive.find((s) => s.name === 'save-bare');
  assert.equal(archive.toasts[0], 'فایل «bare.xlsx» در حافظه دستگاه شما ذخیره شد.', 'B142: no content, nothing saved, success claimed');
});
