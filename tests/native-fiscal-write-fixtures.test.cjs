/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS نوشتن‌های «سال مالی و دوره‌ها» (فاز C، برش C-9 بخش ۱) نباید از کد واقعی `067-inline.js` (کامپوننت
 * `Lq` با `L` «ثبت دوره مالی»، `vS`/`H4`/`Qh`/`B2` و پنجره‌های تأیید بستن اتوماتیک/بازگشایی) عقب بیفتد.
 * `app/src/test/resources/fiscal/js-fiscal-write-fixtures.json` را آزمون JVM `FiscalYearsWriteRulesTest` می‌خواند؛ اگر WebView عوض شود
 * این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-fiscal-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-fiscal-write-fixtures.cjs');

test('committed fiscal-write fixtures equal a fresh run of the real 067 Lq code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-fiscal-write-fixtures.cjs --write');
});

test('fiscal-write fixtures cover new period (prefilled, custom, refused, cancel, empty storage) and the confirm dialogs', () => {
  const data = JSON.parse(fixtures.output());
  assert.deepEqual(data.stubs, [], 'Lq ran without stubbed helpers');
  const scenario = (name) => { const s = data.scenarios.find((x) => x.name === name); assert.ok(s, name); return s; };
  const last = (name) => { const steps = scenario(name).steps; return steps[steps.length - 1].after; };
  const created = last('prefilled-submit');
  assert.equal(created.fiscalYears.length, 6);
  assert.deepEqual(created.fiscalYears[0], { id: `fy-${data.now}`, title: 'سال مالی 1406', startDate: '1406/01/01', endDate: '1406/12/29', isClosed: false, status: 'active' });
  assert.ok(created.fiscalYears.slice(1).every((y) => y.status === 'closed'));
  assert.equal(created.fiscalYears[1].isClosed, false, 'the old active year is marked closed but isClosed stays false');
  assert.equal(created.activeId, `fy-${data.now}`);
  assert.deepEqual(created.toasts, ['دوره مالی جدید «سال مالی 1406» ایجاد شد ✓']);
  assert.equal(last('custom-title-range-notes').fiscalYears[0].closingNotes, 'دورهٔ آزمایشی');
  const refused = scenario('empty-title-refused').steps[3].after;
  assert.deepEqual(refused.toasts, ['لطفاً عنوان دوره مالی را وارد کنید']);
  assert.equal(refused.newPeriodForm.invalid, true);
  assert.equal(refused.fiscalYears.length, 5);
  assert.equal(last('empty-storage').fiscalYears.length, 2);
  assert.equal(scenario('active-title-without-digits').steps[1].after.newPeriodForm.title, 'سال مالی 1', 'WebView prefill without digits (item-6 fix in Native: 1406)');
  assert.equal(scenario('auto-close-dialog').steps[1].after.autoCloseConfirmEnabled, false);
  assert.equal(scenario('auto-close-dialog').steps[2].after.autoCloseConfirmEnabled, true);
  assert.equal(scenario('reopen-dialog').steps[2].after.reopenTitle, 'سال مالی 1404');
});

// C-9 بخش ۲: بستن اتوماتیک/دستی (`G4`) و بازگشایی (`Bq`) کد واقعی؛ `FiscalCloseRulesTest` رفتار WebView را به‌عنوان واگرایی ثبت‌شده
// (B128–B137) و نتیجهٔ اصلاح‌شدهٔ Native را صریح می‌سنجد.
test('committed fiscal-close fixtures equal a fresh run of the real 067 G4/Bq code', () => {
  assert.equal(fs.readFileSync(fixtures.CLOSE_OUTPUT, 'utf8'), fixtures.closeOutput(), 'run: node tools/js/native-fiscal-write-fixtures.cjs --write');
});

test('fiscal-close fixtures record the WebView close/reopen behaviour the Native B-fixes correct', () => {
  const data = JSON.parse(fixtures.closeOutput());
  assert.deepEqual(data.stubs, [], 'Lq ran without stubbed helpers');
  const scenario = (name) => { const s = data.scenarios.find((x) => x.name === name); assert.ok(s, name); return s; };
  const last = (name) => { const steps = scenario(name).steps; return steps[steps.length - 1].after; };
  const balance = (after, name) => after.balances.find((b) => b[0] === name)[1];
  const auto = last('auto-close');
  assert.deepEqual(auto.toasts, ['سال مالی با موفقیت بسته شد و «سال مالی 1406» ایجاد گردید ✓']);
  assert.equal(auto.transactions.length, 1, 'WebView keeps a live opening transfer');
  assert.equal(auto.transactions[0].category, 'سند افتتاحیه');
  assert.equal(balance(auto, 'ملت'), -13950000, 'B128: WebView double-counts the opening balance (164,719,000 before)');
  assert.equal(auto.fiscalYears[1].summary.netProfitLoss, 155023000, 'B131/B133/B134: WebView abs + parent/child double count, inactive skipped');
  const reopened = last('auto-close-reopen');
  assert.equal(balance(reopened, 'سود (زیان) انباشته'), 155023000, 'B130: the archived closing document becomes live income');
  assert.equal(reopened.fiscalYears[0].isClosed, true, 'B130: the successor year stays closed without archive');
  const wiped = last('reopen-after-new-document');
  assert.ok(!wiped.transactions.some((t) => t.id === 6001), 'B129: WebView reopen drops a document recorded after the close');
  assert.equal(scenario('manual-close').steps[3].after.wizard.header, 'بستن دستی سال مالی · مرحله ۲ از ۴');
  assert.deepEqual(last('manual-close').toasts, ['عملیات بستن دستی به پایان رسید و «سال مالی ۱۴۰۶ آزمایشی» فعال شد ✓']);
  const missing = last('manual-missing-destination');
  assert.equal(balance(missing, 'سرمایه اولیه'), -20000000, 'B136: the net profit lands on a non-existent account and vanishes');
  assert.equal(last('auto-close-loss').fiscalYears[1].summary.netProfitLoss < 0, true);
  assert.equal(last('all-closed-bar').autoCloseOpen, true, 'B132: WebView offers to close an already closed year');
});
