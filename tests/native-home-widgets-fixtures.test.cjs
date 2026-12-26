/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS «تنظیمات صفحه اول» و ترجیح‌های نمایشی خانه (فاز C، برش C-8b) نباید از کد واقعی `067-inline.js`
 * (`cl`/`dl`/`iN`/`jk`، `ce`/`re` خانه، `ke`/`Ce` صفحهٔ تنظیمات، دکمهٔ تم `N`) و فهرست اسکریپت 095 عقب بیفتد.
 * `app/src/test/resources/home/js-home-widgets-fixtures.json` را آزمون JVM `HomeWidgetsWriteRulesTest` می‌خواند؛ اگر WebView عوض
 * شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-home-widgets-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-home-widgets-fixtures.cjs');

test('committed home-widgets fixtures equal a fresh run of the real 067/095 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-home-widgets-fixtures.cjs --write');
});

test('home-widgets fixtures cover moves, drag, add/remove, both entry points, home removal, theme and B120/B121', () => {
  const data = JSON.parse(fixtures.output());
  const scenario = (list, name) => { const s = list.find((x) => x.name === name); assert.ok(s, name); return s; };
  const last = (list, name) => { const s = scenario(list, name); return s.steps[s.steps.length - 1].after; };
  const saved = JSON.parse(last(data.scenarios, 'settings-move-save').storage['hesabno:homeWidgets']);
  assert.deepEqual(saved.order.slice(0, 3), ['recentTransactions', 'todayExpenses', 'chartCategoryBars'], 'drag and touch drag reorder the active list');
  assert.equal(saved.loansCard, false);
  const today = JSON.parse(last(data.scenarios, 'settings-today-pair').storage['hesabno:homeWidgets']);
  assert.equal(today.todayIncomes, false, 'removing todayExpenses also turns todayIncomes off');
  const removed = scenario(data.scenarios, 'home-remove-widgets').steps[1].after;
  assert.equal(JSON.parse(removed.storage['hesabno:homeWidgets']).todayIncomes, true, 'home «حذف» of the expense section keeps incomes');
  assert.deepEqual(last(data.scenarios, 'settings-move-save').toasts.map((t) => t.text).pop(), 'تنظیمات صفحه اول با موفقیت ذخیره شد ✓');
  assert.equal(last(data.scenarios, 'home-manage-save').toasts.pop().scope, 'home');
  assert.equal(last(data.scenarios, 'theme-toggle-unknown').storage['hesabno:theme'], 'light');
  const reset = scenario(data.bugs, 'B120-fixed-widgets-counted').steps[1].after.dialog;
  assert.equal(reset.active.filter((r) => r.hidden).length, 3, 'WebView «پیش‌فرض» turns the three fixed widgets on (hidden)');
  assert.equal(scenario(data.bugs, 'B121-unknown-keys-listed').steps[0].after.dialog.active[0].key, 'chartTrend');
});
