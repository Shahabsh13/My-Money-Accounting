/* Synthetic loans, purchases and installments for «وام‌ها و تسهیلات» / «خرید و اقساط» (5j, alignment A-3): committed fixture
 * loans/loans-reference.json (hesabno:loans, hesabno:installments; today 1405/09/19), the same data LoansScreenScreenshotTest
 * renders. No user data. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('loans/loans-reference.json');
const seed = { ...BASE, 'hesabno:loans': JSON.stringify(ref.loans), 'hesabno:installments': JSON.stringify(ref.installments) };

module.exports = { seed };
