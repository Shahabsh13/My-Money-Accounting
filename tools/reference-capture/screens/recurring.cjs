/* «دوره‌ای و میانبرهای سریع» (item 3, alignment A-1) — names match RecurringScreenScreenshotTest: the recurring tab, the
 * shortcuts tab and both empty states. Synthetic fixture recurring/recurring-reference.json (today 1405/09/20). */
const { seed, emptySeed } = require('../seeds/recurring.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('دوره‌ای و میانبرهای سریع');
const shortcuts = async (page) => { await page.getByText('میانبرهای سریع', { exact: true }).first().click(); await wait(800); };

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    recurring: { seed, open, target: 'document.body' },
    'recurring-empty': { seed: emptySeed, open, target: 'document.body' },
    shortcuts: { seed, open, steps: [shortcuts], target: 'document.body' },
    'shortcuts-empty': { seed: emptySeed, open, steps: [shortcuts], target: 'document.body' },
  }),
};
