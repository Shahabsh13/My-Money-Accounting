#!/usr/bin/env node
/*
 * Phase D (D-2): the installed app reads the official bank logos from its own asset `assets/native/bank-logos.json`
 * instead of the WebView script `src/scripts/066-inline.js` (`window.__HESABNO_OFFICIAL_BANK_LOGOS = {...}`), so that no
 * WebView file is read at run time. The JSON is the exact object of that script (same keys, same order, same data URLs);
 * the WebView script stays the reference.
 *
 *   node tools/js/native-bank-logos.cjs           # rewrite app/src/main/assets/native/bank-logos.json
 *   node tools/js/native-bank-logos.cjs --check   # exit 1 if the committed file differs (used by the node test)
 */
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const ROOT = path.resolve(__dirname, '..', '..');
const SOURCE = path.join(ROOT, 'app', 'src', 'main', 'assets', 'src', 'scripts', '066-inline.js');
const OUT = path.join(ROOT, 'app', 'src', 'main', 'assets', 'native', 'bank-logos.json');

function logos() {
  const sandbox = { window: {} };
  vm.runInNewContext(fs.readFileSync(SOURCE, 'utf8'), sandbox, { filename: SOURCE });
  const value = sandbox.window.__HESABNO_OFFICIAL_BANK_LOGOS;
  if (!value || typeof value !== 'object') throw new Error('066-inline.js did not define __HESABNO_OFFICIAL_BANK_LOGOS');
  return value;
}

function build() {
  return `${JSON.stringify(logos())}\n`;
}

module.exports = { SOURCE, OUT, logos, build };

if (require.main === module) {
  const text = build();
  if (process.argv.includes('--check')) {
    const committed = fs.existsSync(OUT) ? fs.readFileSync(OUT, 'utf8') : '';
    if (committed !== text) { console.error(`${path.relative(ROOT, OUT)} is stale: run node tools/js/native-bank-logos.cjs`); process.exit(1); }
  } else {
    fs.mkdirSync(path.dirname(OUT), { recursive: true });
    fs.writeFileSync(OUT, text);
    console.log(`wrote ${path.relative(ROOT, OUT)} (${Object.keys(logos()).length} logos)`);
  }
}
