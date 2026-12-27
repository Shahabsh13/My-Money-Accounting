/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS «جداسازی ارقام» روی همهٔ مبالغ و چشم «مخفی کردن مبالغ» فهرست تراکنش‌ها (فاز C، برش C-8b2) نباید
 * از کد واقعی `067-inline.js` (`te`/`uk`/`F0`، شاخه‌های پنهان `R9`، `x` ریشه) و اسکریپت 101 عقب بیفتد.
 * `app/src/test/resources/settings/js-number-format-fixtures.json` را آزمون JVM `NumberFormatHiddenAmountsTest` می‌خواند؛ اگر WebView
 * عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-number-format-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const fixtures = require('../tools/js/native-number-format-fixtures.cjs');

const root = path.resolve(__dirname, '..');
const ui = path.join(root, 'app/src/main/java/com/maymoney/app/ui');

test('committed number-format fixtures equal a fresh run of the real 067/101 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-number-format-fixtures.cjs --write');
});

test('number-format fixtures cover the uk key fallback, fa-IR spots and every R9 hidden branch', () => {
  const data = JSON.parse(fixtures.output());
  const row = (a, b) => data.formats.find((f) => f.numFormat === a && f.numberFormat === b);
  assert.equal(row('', 'slash').separator, '/', 'an empty numFormat falls back to the legacy number_format (uk uses ||)');
  assert.equal(row(null, 'space').separator, ' ');
  assert.equal(row('standard', 'slash').separator, ',');
  assert.equal(row('bogus', 'slash').separator, '،');
  assert.equal(data.faLocale.find((f) => f.value === 1205000).text, '۱٬۲۰۵٬۰۰۰', 'toLocaleString("fa-IR") ignores the setting (B122)');
  assert.deepEqual(data.hidden.branches.map((b) => b.label),
    ['dayPositive', 'dayNegative', 'dayZero', 'itemAmount', 'fee', 'leg', 'leg', 'deleteAmount']);
  assert.deepEqual(data.hidden.rootSharesWith, ['i9', 'M9', 'R9'], 'the root eye state reaches the header, home and the transactions list');
  assert.ok(data.hidden.rootState && data.hidden.toggle, 'the eye state is memory-only useState in the root');
  assert.ok(data.hidden.dayTotal101SkipsHidden);
});

test('every Native screen reads the number format through HomeSettings.numberFormat (uk semantics)', () => {
  const offenders = [];
  const walk = (dir) => {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const file = path.join(dir, entry.name);
      if (entry.isDirectory()) walk(file);
      else if (entry.name.endsWith('.kt') && entry.name !== 'HomeSettings.kt') {
        if (/KEY_NUM_FORMAT|KEY_NUMBER_FORMAT|"hesabno:numFormat"|"hesabno:number_format"/.test(fs.readFileSync(file, 'utf8'))) offenders.push(path.relative(root, file));
      }
    }
  };
  walk(ui);
  assert.deepEqual(offenders, [], 'read the format with HomeSettings.numberFormat(storedValues) so an empty numFormat falls back like uk');
});
