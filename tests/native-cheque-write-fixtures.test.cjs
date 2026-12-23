/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «مدیریت چک‌ها» (فاز C، برش C-4) نباید از کد واقعی WebView عقب بیفتد.
 * `app/src/test/resources/cheques/js-cheque-write-fixtures.json` را آزمون JVM `ChequeWriteRulesTest` می‌خواند؛ اگر `De` (067)،
 * 134، 142 یا 143 عوض شوند این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-cheque-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-cheque-write-fixtures.cjs');

test('committed cheque write fixtures equal a fresh run of the real WebView code (De, 134, 142, 143)', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-cheque-write-fixtures.cjs --write');
});

test('cheque write fixtures cover every status, the bank guard, settlement dates, debt cancel, replacement payments and locks', () => {
  const f = fixtures.buildFixtures();
  const toasts = f.status.map((c) => c.toast);
  assert.ok(toasts.some((t) => t && t.includes('وصول شد ✓')), 'income cleared');
  assert.ok(toasts.some((t) => t && t.includes('پاس شد ✓')), 'expense passed');
  assert.ok(toasts.includes('برای پاس شدن چک، ابتدا حساب بانکی آن را مشخص کنید.'), 'bank guard');
  for (const s of ['برگشت‌خورده', 'خوابیده در بانک', 'مسترد شده', 'در جریان']) assert.ok(toasts.some((t) => t && t.includes(s)), s);
  assert.ok(f.status.some((c) => c.toast === null), 'same status: no toast');
  assert.ok(f.status.some((c) => c.after.check.settlementDate === '1405/09/25'), 'settlement date clamped to the due date');
  assert.ok(f.resolve.some((c) => c.action === 'cancelDebt' && c.ok), 'debt cancel');
  assert.ok(f.resolve.some((c) => c.action === 'account' && c.ok), 'replacement payment');
  assert.ok(f.resolve.filter((c) => !c.ok).length >= 8, 'rejected resolutions');
  assert.ok(f.lock.locks.some((l) => l.locked && l.label.includes('حساب جایگزین')), 'resolution account lock');
  assert.ok(f.lock.locks.some((l) => l.locked && l.label.includes('پرداخت جایگزین شماره')), 'replacement payment lock');
  assert.ok(f.lock.locks.some((l) => !l.locked), 'free cheque');
  assert.equal(f.lock.cancelAccount.check.resolutionAccount, undefined);
  assert.equal(f.lock.resume.check.debtCanceled, undefined);
});
