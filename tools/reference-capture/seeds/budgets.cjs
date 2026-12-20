/* Synthetic budgets, accounts and documents for «بودجه‌بندی هوشمند» (5k, alignment A-3): committed fixture
 * budgets/budgets-reference.json (views «budget» and «budget-empty»; today 1405/09/20), the same data BudgetsScreenScreenshotTest
 * renders. No user data. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('budgets/budgets-reference.json');
const accounts = JSON.stringify(ref.accounts);
const common = { ...BASE, 'hesabno:accounts_v5': accounts, 'hesabno:accounts': accounts, 'hesabno:transactions': JSON.stringify(ref.transactions) };
const seed = { ...common, 'hesabno:budgets': JSON.stringify(ref.budget.budgets) };
const emptySeed = { ...common, 'hesabno:budgets': JSON.stringify(ref['budget-empty'].budgets) };

module.exports = { seed, emptySeed };
