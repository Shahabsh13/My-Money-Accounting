/* «گزارش‌ها» (step 5h) — names match ReportsScreenScreenshotTest: آذر ۱۴۰۵ expense in compare/list and daily/chart, and the day
 * 1405/09/16 income (negative total) in the chart view. Synthetic fixture reports/simple-reports-reference.json. */
const { seedFor } = require('../seeds/reports.cjs');
const { tab } = require('../lib/actions.cjs');

const open = tab('گزارش‌ها');

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    reports: { seed: seedFor('m09-exp'), open, target: 'document.body' },
    'reports-daily-chart': { seed: seedFor('m09-exp-daily-chart'), open, target: 'document.body' },
    'reports-negative': { seed: seedFor('d-inc-chart'), open, target: 'document.body' },
  }),
};
