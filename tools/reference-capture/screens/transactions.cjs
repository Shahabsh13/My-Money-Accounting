/* «دفتر تراکنش‌ها و اسناد» (step 5c) — names match TransactionsScreenScreenshotTest. Seed9, browser today 1405/09/16.
 * The Native light shot highlights the «برگشتی» chip over the full list; the reference keeps «همه» (rows identical). */
const { seed } = require('../seeds/transactions.cjs');
const { tab } = require('../lib/actions.cjs');

module.exports = {
  clock: '2026-12-07T11:00:00+03:30', // 1405/09/16 Tehran
  jobs: () => ({
    transactions: { seed, open: tab('تراکنش‌ها'), target: 'document.body' },
  }),
};
