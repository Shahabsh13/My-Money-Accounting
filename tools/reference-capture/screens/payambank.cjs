/* «پیامبانک» (step 5k) — names match PayambankScreenScreenshotTest: the inbox with five messages (rial) and an empty inbox (toman).
 * Synthetic fixture payambank/payambank-reference.json. */
const { seed, emptySeed } = require('../seeds/payambank.cjs');
const { more } = require('../lib/actions.cjs');

const open = more('پیامبانک');

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    payambank: { seed, open, target: 'document.body' },
    'payambank-empty': { seed: emptySeed, open, target: 'document.body' },
  }),
};
