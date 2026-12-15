/* Synthetic accounts for «سرفصل حساب‌ها» (step 5f): committed fixture accounts/accounts-page-reference.json (default accounts + edits). */
const { BASE, fixture } = require('./base.cjs');

const accounts = JSON.stringify(fixture('accounts/accounts-page-reference.json').accounts);
const seed = { ...BASE, 'hesabno:accounts_v5': accounts, 'hesabno:accounts': accounts, 'hesabno:transactions': '[]' };

module.exports = { seed };
