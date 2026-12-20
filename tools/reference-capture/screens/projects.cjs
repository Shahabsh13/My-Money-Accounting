/* «مدیریت پروژه و خانواده» (item 4, alignment A-2) — names match ProjectFamilyScreenScreenshotTest: the projects tab, the
 * members tab and both empty states (fixture projects/projects-family-reference.json). */
const { seed, emptySeed } = require('../seeds/projects.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('پروژه‌ها و اعضای خانواده');
const members = async (page) => { await page.getByText('اعضای خانواده', { exact: true }).first().click(); await wait(800); };

module.exports = {
  jobs: () => ({
    'projectfamily-projects': { seed, open, target: 'document.body' },
    'projectfamily-members': { seed, open, steps: [members], target: 'document.body' },
    'projectfamily-projects-empty': { seed: emptySeed, open, target: 'document.body' },
    'projectfamily-members-empty': { seed: emptySeed, open, steps: [members], target: 'document.body' },
  }),
};
