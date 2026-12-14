/* Home dashboard (step 5b) — names match HomeScreenScreenshotTest (home-dark/home-light, first screen). The dump covers the whole
 * page at scroll 0, so widgets below the fold are measured too. */
const { seed } = require('../seeds/home.cjs');

module.exports = {
  clock: '2026-12-07T11:00:00+03:30', // 1405/09/16 Tehran
  jobs: () => ({
    home: { seed, target: 'document.body' },
  }),
};
