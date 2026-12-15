/* «مدیریت چک‌ها» (step 5i) — names match ChequesScreenScreenshotTest: all cheques, the «برگشتی» filter and a search with no
 * result («zzz», light). Synthetic fixture cheques/cheques-reference.json. */
const { seed } = require('../seeds/cheques.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('چک‌ها و اسناد صیادی');
const chip = (label) => async (page) => { await page.getByText(label, { exact: true }).first().click(); await wait(700); };
const search = (q) => async (page) => { await page.locator('input').first().fill(q); await wait(700); };

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    cheques: { seed, open, target: 'document.body' },
    'cheques-bounced': { seed, open, steps: [chip('برگشتی')], target: 'document.body' },
    'cheques-empty': { seed, open, steps: [search('zzz')], target: 'document.body' },
  }),
};
