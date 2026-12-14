/*
 * Keys every reference seed starts from: first-run screens done, default accounts created, Vazirmatn.
 * `hesabno:currency: "rial"` is set ONLY inside the throwaway reference browser so the WebView (whose default is toman)
 * shows «ریال» like Native, which is always rial (owner decision 3, 2026-12-11). Native code never reads or writes this key.
 * All seeds in this folder are synthetic (invented names/amounts or the committed synthetic test fixtures); no user data.
 */
const fs = require('node:fs');
const path = require('node:path');

const BASE = {
  'hesabno:first_run_intro_done': '1',
  'hesabno:first_run_profile_done': '1',
  'hesabno:default_accounts_v2': '1',
  'hesabno:fontFamily': 'vazirmatn',
  'hesabno:currency': 'rial',
};

const FIXTURES = path.resolve(__dirname, '..', '..', '..', 'app', 'src', 'test', 'resources');
/** Reads a committed synthetic test fixture (app/src/test/resources/<rel>). */
const fixture = (rel) => JSON.parse(fs.readFileSync(path.join(FIXTURES, rel), 'utf8'));

/** Tehran wall-clock time on a Jalali day used by a fixture (Date for page.clock). */
const tehran = (iso) => new Date(iso);

module.exports = { BASE, fixture, tehran };
