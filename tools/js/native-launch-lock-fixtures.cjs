#!/usr/bin/env node
/*
 * Owner decision 2026-12-29 15:48: the installed Native build gets the WebView start-up lock. Differential fixture from the REAL
 * code of webview-reference/assets/src/scripts/067-inline.js (unchanged): the block from `const[hnLockOpen,setHnLockOpen]=M.useState(`
 * up to `window.__hesabnoLockApp` (lock gating + PIN repair + hnHandlePinDigit) and `window.__hesabnoOnBiometricAuthResult`, run
 * with a tiny React-state stub (each render re-evaluates the block with the current state, like React) and a localStorage map.
 *   - start: which storage opens the lock and what the repair writes;
 *   - keys: a sequence of keypad presses → entered length, error, unlocked after every press;
 *   - biometric: a failed/cancelled prompt (`__hesabnoOnBiometricAuthResult(false)`) → error.
 *
 *   node tools/js/native-launch-lock-fixtures.cjs           # rewrite app/src/test/resources/lock/js-launch-lock-fixtures.json
 *   node tools/js/native-launch-lock-fixtures.cjs --check   # exit 1 if the committed file differs
 */
const fs = require('node:fs');
const path = require('node:path');

const ROOT = path.resolve(__dirname, '..', '..');
const SCRIPT = path.join(ROOT, 'webview-reference', 'assets', 'src', 'scripts', '067-inline.js');
const OUT = path.join(ROOT, 'app', 'src', 'test', 'resources', 'lock', 'js-launch-lock-fixtures.json');

function extract() {
  const src = fs.readFileSync(SCRIPT, 'utf8');
  const start = src.indexOf('const[hnLockOpen,setHnLockOpen]=M.useState(');
  const end = src.indexOf('return e.jsx(b9,', start);
  if (start < 0 || end < 0) throw new Error('067 lock block not found');
  return src.slice(start, end);
}

const BLOCK = extract();

/** One mounted lock: React-like state slots re-evaluated on every render. */
function mount(storage) {
  const store = new Map(Object.entries(storage));
  const writes = [];
  const slots = [];
  let cursor = 0;
  const M = {
    useState(init) {
      const i = cursor++;
      if (!(i in slots)) slots[i] = typeof init === 'function' ? init() : init;
      return [slots[i], (v) => { slots[i] = typeof v === 'function' ? v(slots[i]) : v; }];
    },
  };
  const window = {};
  const env = {
    M,
    window,
    __safeGet: (k) => (store.has(k) ? store.get(k) : null),
    __safeSet: (k, v) => { store.set(k, String(v)); writes.push([k, String(v)]); },
  };
  // eslint-disable-next-line no-new-func
  const render = new Function(...Object.keys(env), `${BLOCK}; return { open: hnLockOpen, pin: hnLockPin, err: hnLockErr, press: hnHandlePinDigit };`);
  const run = () => { cursor = 0; return render(...Object.values(env)); };
  let view = run();
  return {
    view: () => view,
    press(key) { view.press(key); view = run(); return view; },
    biometric(ok) { window.__hesabnoOnBiometricAuthResult(ok); view = run(); return view; },
    writes,
    store,
  };
}

const START = [
  ['locked', { 'hesabno:lock': 'true', 'hesabno:pin': '1234' }],
  ['locked-biometric', { 'hesabno:lock': 'true', 'hesabno:pin': '1234', 'hesabno:biometric': 'true' }],
  ['off', { 'hesabno:lock': 'false', 'hesabno:pin': '1234', 'hesabno:biometric': 'true' }],
  ['missing', {}],
  ['lock-not-true', { 'hesabno:lock': 'TRUE', 'hesabno:pin': '1234' }],
  ['no-pin', { 'hesabno:lock': 'true', 'hesabno:biometric': 'true' }],
  ['short-pin', { 'hesabno:lock': 'true', 'hesabno:pin': '123' }],
  ['persian-digits-pin', { 'hesabno:lock': 'true', 'hesabno:pin': '۱۲۳۴' }],
  ['five-digit-pin', { 'hesabno:lock': 'true', 'hesabno:pin': '12345' }],
  ['letters-pin', { 'hesabno:lock': 'true', 'hesabno:pin': '12a4' }],
];

const KEYS = [
  ['correct', ['1', '2', '3', '4']],
  ['wrong-then-correct', ['9', '9', '9', '9', '1', '2', '3', '4']],
  ['back-clears-error', ['1', '1', '1', '1', 'back', '1', '2']],
  ['back-on-empty', ['back', 'back', '1']],
  ['back-mid', ['1', '2', 'back', '2', '3', '4']],
  ['zero-pin', ['0', '0', '0', '0'], '0000'],
];

function main() {
  const start = START.map(([name, storage]) => {
    const m = mount(storage);
    const v = m.view();
    return { name, storage, locked: v.open, biometricButton: v.open && m.store.get('hesabno:biometric') === 'true', writes: m.writes };
  });
  const keys = KEYS.map(([name, presses, pin = '1234']) => {
    const m = mount({ 'hesabno:lock': 'true', 'hesabno:pin': pin });
    const steps = presses.map((k) => { const v = m.press(k); return { key: k, entered: v.pin, error: v.err, locked: v.open }; });
    return { name, pin, steps, writes: m.writes };
  });
  const bio = mount({ 'hesabno:lock': 'true', 'hesabno:pin': '1234', 'hesabno:biometric': 'true' });
  bio.press('1');
  const failed = bio.biometric(false);
  const biometric = [{ name: 'failed-or-cancelled', before: '1', entered: failed.pin, error: failed.err, locked: failed.open }];
  return JSON.stringify({ start, keys, biometric }, null, 1) + '\n';
}

const json = main();
if (process.argv.includes('--check')) {
  const committed = fs.existsSync(OUT) ? fs.readFileSync(OUT, 'utf8') : '';
  if (committed !== json) {
    console.error('launch lock fixtures are stale: run node tools/js/native-launch-lock-fixtures.cjs');
    process.exit(1);
  }
  console.log('launch lock fixtures up to date');
} else {
  fs.mkdirSync(path.dirname(OUT), { recursive: true });
  fs.writeFileSync(OUT, json);
  console.log(`wrote ${path.relative(ROOT, OUT)}`);
}
