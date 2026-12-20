/* «وام‌ها و تسهیلات» / «خرید و اقساط» (5j, alignment A-3) — names match LoansScreenScreenshotTest: the loans list, the purchases
 * tab and the schedule of the first loan («وام مسکن»). Synthetic fixture loans/loans-reference.json (today 1405/09/19). */
const { seed } = require('../seeds/loans.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('وام و خریدهای اقساطی');
const purchases = async (page) => { await page.getByText('خرید و اقساط', { exact: true }).first().click(); await wait(800); };
const schedule = async (page) => { await page.getByText('مشاهده و تسویه اقساط این وام', { exact: true }).first().click(); await wait(800); };

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    loans: { seed, open, target: 'document.body' },
    purchases: { seed, open, steps: [purchases], target: 'document.body' },
    'loan-schedule': { seed, open, steps: [schedule], target: 'document.body' },
  }),
};
