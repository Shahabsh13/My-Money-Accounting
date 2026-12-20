/* «بیشتر و امکانات» (5g, alignment A-2) — name matches MoreScreenScreenshotTest: the default variant of the committed
 * synthetic fixture more/more-page-reference.json (no profile, no last backup). */
const { BASE } = require('../seeds/base.cjs');
const { tab } = require('../lib/actions.cjs');

module.exports = {
  jobs: () => ({
    more: { seed: BASE, open: tab('بیشتر'), target: 'document.body' },
  }),
};
