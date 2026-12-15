/* Synthetic cheques for «چک‌ها و اسناد صیادی» (step 5i): committed fixture cheques/cheques-reference.json, default accounts. */
const { BASE, fixture } = require('./base.cjs');

const seed = { ...BASE, 'hesabno:transactions': JSON.stringify(fixture('cheques/cheques-reference.json').transactions) };

module.exports = { seed };
