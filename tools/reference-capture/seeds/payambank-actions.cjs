/* Phase C, slice C-4b — synthetic seed for the «پیامبانک» write views: the committed fixture payambank/payambank-reference.json
 * (inbox + accounts) plus the synthetic extras in payambank/payambank-actions.json (one more bank account «صادرات» with bankName
 * «بانک صادرات ایران» so the analyzer sample «پوز صادرات» has a unique matching account, and two custom SMS patterns). */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('payambank/payambank-reference.json');
const extra = fixture('payambank/payambank-actions.json');
const accounts = JSON.stringify([...ref.accounts, ...extra.accounts]);
const base = { ...BASE, 'hesabno:accounts_v5': accounts, 'hesabno:accounts': accounts, 'hesabno:currency': ref.sms.currency };
const seed = { ...base, 'hesabno:payambank:inbox': JSON.stringify(ref.sms.inbox) };
const patternSeed = { ...seed, 'hesabno:payambank:custom_patterns': JSON.stringify(extra.patterns) };

module.exports = { seed, patternSeed };
