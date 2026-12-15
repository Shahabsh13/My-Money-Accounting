/* Synthetic data for «گزارش‌ها» (step 5h): committed fixture reports/simple-reports-reference.json, browser today 1405/09/19. */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('reports/simple-reports-reference.json');
const accounts = JSON.stringify(ref.accounts);
const base = {
  ...BASE,
  'hesabno:accounts_v5': accounts,
  'hesabno:accounts': accounts,
  'hesabno:transactions': JSON.stringify(ref.transactions),
};
/** Seed with the report page state of `view` (e.g. 'm09-exp') stored in hesabno:simpleReports_* like the WebView keeps it. */
const seedFor = (view, extra = {}) => {
  const state = { ...ref.views[view].state, ...extra };
  return { ...base, ...Object.fromEntries(Object.entries(state).map(([k, v]) => [`hesabno:simpleReports_${k}`, String(v)])) };
};

module.exports = { seedFor };
