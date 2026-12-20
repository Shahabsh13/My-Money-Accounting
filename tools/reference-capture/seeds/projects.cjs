/* Synthetic projects and family members for «مدیریت پروژه و خانواده» (item 4): committed fixture
 * projects/projects-family-reference.json, scenarios «seed» and «empty» (the same data ProjectFamilyScreenScreenshotTest renders).
 * Values are stored exactly as the fixture holds them (strings stay raw, arrays/objects are JSON). No user data. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('projects/projects-family-reference.json');
const keys = (scenario) => Object.fromEntries(Object.entries(ref.scenarios[scenario].seed)
  .map(([k, v]) => [k, typeof v === 'string' ? v : JSON.stringify(v)]));

const seed = { ...BASE, ...keys('seed') };
const emptySeed = { ...BASE, ...keys('empty') };

module.exports = { seed, emptySeed };
