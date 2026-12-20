/* «بودجه‌بندی هوشمند» (5k, alignment A-3) — names match BudgetsScreenScreenshotTest: six budgets and the empty state.
 * Synthetic fixture budgets/budgets-reference.json (today 1405/09/20). */
const { seed, emptySeed } = require('../seeds/budgets.cjs');
const { more } = require('../lib/actions.cjs');

const open = more('بودجه‌بندی هوشمند');

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    budget: { seed, open, target: 'document.body' },
    'budget-empty': { seed: emptySeed, open, target: 'document.body' },
  }),
};
