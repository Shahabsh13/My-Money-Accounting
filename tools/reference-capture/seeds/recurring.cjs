/* Synthetic rules and shortcuts for «دوره‌ای و میانبرهای سریع» (item 3): committed fixture recurring/recurring-reference.json
 * (hesabno:recurring_rules, hesabno:shortcuts). The empty views store empty lists. No user data. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('recurring/recurring-reference.json');
const seed = { ...BASE, 'hesabno:recurring_rules': JSON.stringify(ref.rules), 'hesabno:shortcuts': JSON.stringify(ref.shortcuts) };
const emptySeed = { ...BASE, 'hesabno:recurring_rules': '[]', 'hesabno:shortcuts': '[]' };

module.exports = { seed, emptySeed };
