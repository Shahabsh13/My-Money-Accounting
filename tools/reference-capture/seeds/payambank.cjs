/* Synthetic SMS inbox for «پیامبانک» (step 5k): committed fixture payambank/payambank-reference.json (hesabno:payambank:inbox, accounts).
 * The empty view uses toman like the Native test; the currency key is written only into the throwaway reference browser. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('payambank/payambank-reference.json');
const accounts = JSON.stringify(ref.accounts);
const base = { ...BASE, 'hesabno:accounts_v5': accounts, 'hesabno:accounts': accounts };
const seed = { ...base, 'hesabno:payambank:inbox': JSON.stringify(ref.sms.inbox), 'hesabno:currency': ref.sms.currency };
const emptySeed = { ...base, 'hesabno:payambank:inbox': JSON.stringify(ref['sms-empty'].inbox), 'hesabno:currency': ref['sms-empty'].currency };

module.exports = { seed, emptySeed };
