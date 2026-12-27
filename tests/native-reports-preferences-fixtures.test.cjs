/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، برش C-8b3) نباید از کد واقعی `067-inline.js` (`aq`
 * با `hesabno:reportsMode`/`hesabno:reports_dateFilter`، `rq` با `hesabno:simpleReports_*`) و `appDate()` اسکریپت 142 عقب بیفتد.
 * `app/src/test/resources/reports/js-reports-preferences-fixtures.json` را آزمون JVM `ReportsPreferencesWriteRulesTest` می‌خواند؛
 * اگر WebView عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-reports-preferences-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-reports-preferences-fixtures.cjs');

test('committed reports-preferences fixtures equal a fresh run of the real 067/142 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-reports-preferences-fixtures.cjs --write');
});

test('reports-preferences fixtures cover mount writes, navigation, period sheet, custom range, modes, date filter and B123', () => {
  const data = JSON.parse(fixtures.output());
  const scenario = (name) => { const s = data.scenarios.find((x) => x.name === name); assert.ok(s, name); return s; };
  const fresh = scenario('fresh-open').steps[0].after.storage;
  assert.equal(fresh['hesabno:reports_dateFilter'], '1405');
  assert.equal(fresh['hesabno:simpleReports_customRange'], '{"start":"1405/09/01","end":"1405/09/19"}');
  assert.equal(fresh['hesabno:reportsMode'], undefined, 'the mode is written only by a button');
  const adv = scenario('fresh-advanced-open').steps[0].after;
  assert.equal(adv.simpleShown, false);
  assert.equal(adv.storage['hesabno:simpleReports_year'], undefined, 'advanced mode never writes simple-report keys');
  const wrap = scenario('monthly-navigation').steps[1].after.storage;
  assert.equal(wrap['hesabno:simpleReports_year'], '1406');
  assert.equal(wrap['hesabno:simpleReports_month'], '1');
  const lenient = scenario('lenient-stored-values').steps[0].after.storage;
  assert.equal(lenient['hesabno:simpleReports_year'], '1399');
  assert.equal(lenient['hesabno:simpleReports_customRange'], '{"start":"1404/12/01","end":"1405/01/15","note":"x"}');
  assert.equal(scenario('date-filter-kept').steps[0].after.storage['hesabno:reports_dateFilter'], 'all');
  const b123 = data.bugs.find((b) => b.name.startsWith('B123'));
  assert.equal(b123.cases.find((c) => c.stored === '1405/07/02').webViewAppDate, '1405/07/02');
});
