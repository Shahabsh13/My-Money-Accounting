/* Phase C, C-9b: «فایل‌های خروجی» (yq) archive actions and new export records — names match ExportedFilesActionsScreenshotTest. */
const { seed, exported } = require('../seeds/backup.cjs');
const { fixture } = require('../seeds/base.cjs');
const { more, wait, TOP_FIXED } = require('../lib/actions.cjs');

const EXP = "[...document.querySelectorAll('h1')].find(h=>h.textContent.includes('فایل‌های خروجی و بایگانی')).closest('div.fixed')";
const openExported = more('فایل‌های خروجی و گزارش‌ها');
const firstTrash = async (page) => { await page.evaluate(() => document.querySelector('button[title="حذف از بایگانی"]').click()); await wait(400); };
const firstSave = async (page) => { await page.evaluate(() => document.querySelector('button[title="ذخیره / دریافت مجدد فایل"]').click()); await wait(400); };
const clearAll = async (page) => {
  await page.evaluate(() => document.querySelector('button[title="پاکسازی تمام فایل‌ها"]').click());
  await wait(300);
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.innerText.trim() === 'حذف همه').click());
  await wait(400);
};
const viewer = (title) => async (page) => { await page.evaluate((t) => [...document.querySelectorAll('h4')].find((h) => h.textContent === t).click(), title); await wait(300); };

// Records produced by the real X$/K$/q$/Y$ code (committed fixture of tools/js/native-export-fixtures.cjs), newest first.
const fx = fixture('exports/js-export-fixtures.json');
const rec = (name) => fx.scenarios.find((s) => s.name === name).record;
const fresh = () => JSON.stringify([rec('trial-pdf'), { ...rec('balances-excel'), id: 'exp-b' }, ...JSON.parse(exported)]);

module.exports = {
  clock: 'Sun 2026-12-13 11:00 AM (UTC+03:30)',
  jobs: () => ({
    'exported-delete-done': { seed: seed(), open: openExported, steps: [firstTrash], target: EXP },
    'exported-clear-done': { seed: seed(), open: openExported, steps: [clearAll], target: EXP },
    'exported-save-done': { seed: seed(), open: openExported, steps: [firstSave], target: EXP },
    'exported-new': { seed: seed({ extra: { 'hesabno:exported_files': fresh() } }), open: openExported, target: EXP },
    'exported-new-trial-html': { seed: seed({ extra: { 'hesabno:exported_files': fresh() } }), open: openExported, steps: [viewer('ترازنامه آزمایشی چهارستونی (PDF)')], target: TOP_FIXED },
    'exported-new-balances-table': { seed: seed({ extra: { 'hesabno:exported_files': fresh() } }), open: openExported, steps: [viewer('گزارش مانده حساب‌ها')], target: TOP_FIXED },
  }),
};

// Part 2: «گزارش صورتحساب» (mS) export buttons — the page toast `_` after «خروجی اکسل (Excel)» (`se` ⇒ G$) and «خروجی PDF و
// اشتراک‌گذاری» (`Le` ⇒ __hesabnoShareOrExportStatement ⇒ W$), names match StatementExportScreenshotTest; and the archive viewer of
// the balances PDF record (K$).
const adv = require('./reports-advanced.cjs');
const { seedFor } = require('../seeds/reports-advanced.cjs');
const advJobs = adv.jobs();
const statementJob = (button) => ({
  ...advJobs['reports-statement'],
  full: false,
  clock: adv.clock,
  steps: [...advJobs['reports-statement'].steps, async (page) => { await page.evaluate((t) => document.querySelector(`button[title="${t}"]`).click(), button); await wait(500); }],
});
const baseJobs = module.exports.jobs;
module.exports.jobs = () => ({
  ...baseJobs(),
  'statement-export-excel': statementJob('خروجی اکسل (Excel)'),
  'statement-export-pdf': statementJob('خروجی PDF و اشتراک‌گذاری'),
  'exported-new-balances-html': {
    seed: seed({ extra: { 'hesabno:exported_files': JSON.stringify([rec('balances-pdf'), ...JSON.parse(exported)]) } }),
    open: openExported, steps: [viewer('گزارش مانده حساب‌ها (PDF)')], target: TOP_FIXED,
  },
});
void seedFor;
