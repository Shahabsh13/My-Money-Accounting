'use strict';
// نمونهٔ طراحی ۳ (UI-M3، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۴:۲۵ و ۰۴:۲۹) + اصلاح تست گوشی N13/B190 و B191:
// صورتحساب با روزهای چسبان و ردیف‌های فشرده، مبلغ‌های سطر جمع بی بریدگی، ارقام متناسب سراسری، نوار وضعیت بی نوار دوم.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';

function listKt(dir) {
  return fs.readdirSync(path.join(root, dir), { withFileTypes: true }).flatMap((e) => {
    const rel = `${dir}/${e.name}`;
    if (e.isDirectory()) return listKt(rel);
    return e.name.endsWith('.kt') ? [rel] : [];
  });
}

test('UI-M3: statement rows grouped by day with sticky date headers in both statement pages', () => {
  const list = read(`${ui}/feature/reports/StatementDayList.kt`);
  // UI-M4: کلید با پیشوند (پیش‌فرض «day») تا ریز سرفصل و جزئیات اعضا/پروژه‌ها هم همین فهرست را به کار ببرند.
  assert.match(list, /stickyHeader\(key = "\$keyPrefix-h-\$index-\$\{day\.dateText\}"/);
  assert.match(list, /keyPrefix: String = "day"/);
  assert.match(list, /homeCard\(RoundedCornerShape\(16\.dp\)\)/);
  assert.match(list, /maxLines = if \(expanded\) Int\.MAX_VALUE else 1/);
  assert.match(list, /LocalAmountStyling provides true/);
  assert.doesNotMatch(list, /hesabno:currency|kv_store|domain\.usecase|com\.maymoney\.app\.data/);
  const page = read(`${ui}/feature/reports/AccountStatementPage.kt`);
  assert.match(page, /LazyColumn\(/);
  assert.match(page, /statementDays\(days, ui\.themeRaw, s\.page, 7\.5\.dp, onRow\)/);
  assert.doesNotMatch(page, /\bRowCard\(|verticalScroll/);
  const report = read(`${ui}/feature/reports/StatementScreen.kt`);
  assert.match(report, /statementDays\(StatementDays\.group\(state\.rows\), state\.themeRaw, p\.Page, ROWS_INSET, onDocument\)/);
  assert.doesNotMatch(report, /fun RowCard|fun OpeningCard/);
});

test('B191: statement summary amounts shrink to fit instead of clipping', () => {
  const page = read(`${ui}/feature/reports/AccountStatementPage.kt`);
  const cell = page.slice(page.indexOf('SummaryCell(label: String'));
  assert.match(cell, /FitAmountText\(value, 11\.25f, color, weight, lineHeight = 15f\)/);
});

// UI-M4 (N15): استثنای ترازنامه برداشته شد؛ همان آزمون سخت‌تر شد: هیچ‌جا «tnum» و ثابت TABLE_DIGITS نیست.
test('UI-M3/UI-M4: proportional digits everywhere, no tabular exception left (trial balance included)', () => {
  const code = (f) => read(f).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');
  const offenders = listKt(ui).filter((f) => /"tnum"/.test(code(f)));
  assert.deepEqual(offenders, []);
  const text = read(`${ui}/components/WebText.kt`);
  assert.match(text, /val PROPORTIONAL_DIGITS: String\? = null/);
  assert.doesNotMatch(text, /TABLE_DIGITS/);
  const users = listKt(ui).filter((f) => /TABLE_DIGITS|tabular = true/.test(code(f))).map((f) => path.basename(f)).sort();
  assert.deepEqual(users, []);
  assert.match(read(`${ui}/feature/home/HomeScreen.kt`), /fontFeatureSettings = PROPORTIONAL_DIGITS,/);
  const trial = read(`${ui}/feature/reports/TrialBalanceScreen.kt`);
  assert.match(trial, /letterSpacingPx = MONO_TRACKING\)/);
  assert.match(trial, /fontFeatureSettings = PROPORTIONAL_DIGITS, textMotion = WebMetrics\.Motion/);
});

test('N13/B190: SystemBarInsets test renders the real screen_simple content frame', () => {
  const t = read('app/src/test/java/com/maymoney/app/nativepreview/SystemBarInsetsTest.kt');
  assert.match(t, /getIdentifier\("screen_simple", "layout", "android"\)/);
  assert.match(t, /topBarColourFillsStatusBarOnlyAndContentStartsRightBelowIt/);
});
