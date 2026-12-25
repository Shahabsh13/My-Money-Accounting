/* Synthetic accounts, rules and shortcuts for the C-7 write views of «دوره‌ای و میانبرهای سریع»: committed fixture
 * recurring/recurring-actions.json (rules/shortcuts of recurring-reference.json + invented accounts). No user data. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('recurring/recurring-actions.json');
const accounts = JSON.stringify(ref.accounts);
const seed = {
  ...BASE,
  'hesabno:accounts_v5': accounts,
  'hesabno:accounts': accounts,
  'hesabno:transactions': JSON.stringify(ref.transactions),
  'hesabno:recurring_rules': JSON.stringify(ref.rules),
  'hesabno:shortcuts': JSON.stringify(ref.shortcuts),
};

module.exports = { seed };
