#!/usr/bin/env node
/*
 * Owner decision 2026-12-29 13:55 (option A): the installed Native build (`nativeApp`) starts with exactly the data the
 * WebView creates on a fresh install, before the user enters anything.
 *
 * Source of truth = the WebView's own first-run scripts, run here in jsdom with empty storage, in index.html order:
 *   000a storage write guard, 000 default accounts (198 heads), 000b system accounts, 000c unpin default cash,
 *   094 cheque system accounts (also writes the home-widget defaults).
 * On 2026-12-29 the full app booted in mobile Chromium with empty storage produced byte-identical values for these keys.
 * The React app (067) additionally writes empty lists and the default theme on first launch; those are listed in
 * REACT_FIRST_RUN below exactly as that Chromium capture showed them. Deliberately NOT in the seed:
 *   hesabno:currency (Native is rial only and never stores it) and hesabno:first_run_profile_in_progress (the WebView
 *   onboarding state; the Native build has no onboarding screens). WebView creates no fiscal year on first launch.
 *
 *   node tools/js/native-first-run-seed.cjs           # rewrite app/src/nativeApp/assets/native/first-run-seed.json
 *   node tools/js/native-first-run-seed.cjs --check   # exit 1 if the committed file differs (used by the node test)
 */
const fs = require('node:fs');
const path = require('node:path');
const { JSDOM } = require('jsdom');

const ROOT = path.resolve(__dirname, '..', '..');
const SCRIPTS = path.join(ROOT, 'app', 'src', 'main', 'assets', 'src', 'scripts');
const OUT = path.join(ROOT, 'app', 'src', 'nativeApp', 'assets', 'native', 'first-run-seed.json');
const FIRST_RUN_SCRIPTS = [
  '000a-hesabno-storage-write-guard.js',
  '000-default-accounts.js',
  '000b-hesabno-system-accounts-early.js',
  '000c-unpin-default-cash.js',
  '094-hesabno-check-system-accounts.js',
];
const REACT_FIRST_RUN = {
  'hesabno:transactions': '[]',
  'hesabno:loans': '[]',
  'hesabno:installments': '[]',
  'hesabno:budgets': '[]',
  'hesabno:shortcuts': '[]',
  'hesabno:recurring_rules': '[]',
  'hesabno:payambank:inbox': '[]',
  'hesabno:theme': 'dark',
};
const EXCLUDED = ['hesabno:currency', 'hesabno:first_run_profile_in_progress'];

function build() {
  const dom = new JSDOM('<!doctype html><html><body></body></html>', { runScripts: 'outside-only', url: 'http://localhost/' });
  const quiet = dom.window.console;
  quiet.warn = () => {};
  quiet.error = () => {};
  for (const file of FIRST_RUN_SCRIPTS) dom.window.eval(fs.readFileSync(path.join(SCRIPTS, file), 'utf8'));
  const storage = dom.window.localStorage;
  const values = { ...REACT_FIRST_RUN };
  for (let i = 0; i < storage.length; i += 1) values[storage.key(i)] = storage.getItem(storage.key(i));
  for (const key of EXCLUDED) delete values[key];
  const sorted = {};
  for (const key of Object.keys(values).sort()) sorted[key] = values[key];
  return `${JSON.stringify(sorted, null, 1)}\n`;
}

module.exports = { build, OUT, FIRST_RUN_SCRIPTS, REACT_FIRST_RUN, EXCLUDED };

if (require.main === module) {
  const text = build();
  if (process.argv.includes('--check')) {
    const current = fs.existsSync(OUT) ? fs.readFileSync(OUT, 'utf8') : '';
    if (current !== text) {
      console.error(`${path.relative(ROOT, OUT)} is out of date: run node tools/js/native-first-run-seed.cjs`);
      process.exit(1);
    }
    console.log('first-run seed up to date');
  } else {
    fs.mkdirSync(path.dirname(OUT), { recursive: true });
    fs.writeFileSync(OUT, text);
    console.log(`wrote ${path.relative(ROOT, OUT)}`);
  }
}
