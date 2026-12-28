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
