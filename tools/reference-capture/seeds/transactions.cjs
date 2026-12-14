/* Synthetic seed9 (step 5c) for «دفتر تراکنش‌ها و اسناد» and the add-transaction form: committed fixture transactions/seed9-list.json. */
const { BASE, fixture } = require('./base.cjs');

const seed9 = fixture('transactions/seed9-list.json');
const accounts = JSON.stringify(seed9.accounts);
const seed = {
  ...BASE,
  'hesabno:accounts_v5': accounts,
  'hesabno:accounts': accounts,
  'hesabno:transactions': JSON.stringify(seed9.transactions),
};

module.exports = { seed, seed9 };
