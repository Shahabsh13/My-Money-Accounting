#!/usr/bin/env node
/*
 * Owner decision 2026-12-29 15:48: the installed Native build gets the WebView first-run onboarding exactly as the WebView does.
 * Differential fixture from the REAL script src/scripts/217-hesabno-first-run-profile.js (unchanged), run in jsdom with the given
 * localStorage and driven by real clicks/typing on its own DOM:
 *   - gating: which overlay a launch shows (intro tour / wizard / none) and what it writes before any tap;
 *   - intro: «بعدی ←» ×4 and «رد کردن» (hesabno:first_run_intro_done);
 *   - profile step: validation messages, the stored hesabno:user_profile (Object.assign over the stored one) and the next step;
 *   - preferences step: initial switches/pills from storage and the keys «ورود به برنامه» writes.
 * The WebView also writes hesabno:currency on finish; the fixture records it, and the JVM test asserts Native never writes it (B146).
 *
 *   node tools/js/native-onboarding-fixtures.cjs           # rewrite app/src/test/resources/onboarding/js-onboarding-fixtures.json
 *   node tools/js/native-onboarding-fixtures.cjs --check   # exit 1 if the committed file differs
 */
const fs = require('node:fs');
const path = require('node:path');
const { JSDOM } = require('jsdom');

const ROOT = path.resolve(__dirname, '..', '..');
const SCRIPT = path.join(ROOT, 'app', 'src', 'main', 'assets', 'src', 'scripts', '217-hesabno-first-run-profile.js');
const OUT = path.join(ROOT, 'app', 'src', 'test', 'resources', 'onboarding', 'js-onboarding-fixtures.json');
const NAV_GUARD_MS = 260; // > ONBOARDING_NAV_GUARD_MS (210) of 217

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function launch(storage) {
  const dom = new JSDOM('<!doctype html><html><body></body></html>', { runScripts: 'outside-only', url: 'http://localhost/' });
  const w = dom.window;
  w.console.warn = () => {};
  w.console.error = () => {};
  w.localStorage.clear(); // jsdom shares one localStorage per origin across instances
  for (const [k, v] of Object.entries(storage)) w.localStorage.setItem(k, v);
  w.eval(fs.readFileSync(SCRIPT, 'utf8'));
  return w;
}

function snapshot(w) {
  const out = {};
  const s = w.localStorage;
  for (let i = 0; i < s.length; i += 1) out[s.key(i)] = s.getItem(s.key(i));
  const sorted = {};
  for (const k of Object.keys(out).sort()) sorted[k] = out[k];
  return sorted;
}

function screen(w) {
  const d = w.document;
  if (d.getElementById('hesabno-intro-tour')) return 'intro';
  const card = d.querySelector('#hesabno-first-run .hesabno-fr-card');
  return card ? card.getAttribute('data-hesabno-fr-active-step') : 'none';
}

async function click(w, selector) {
  w.document.querySelector(selector).click();
  await sleep(NAV_GUARD_MS);
}

function type(w, id, text) {
  const input = w.document.getElementById(id);
  input.value = text;
  input.dispatchEvent(new w.Event('input', { bubbles: true }));
}

async function toProfile(w) {
  if (screen(w) === 'intro') w.document.querySelector('[data-intro-skip]').click();
  await click(w, '[data-hesabno-fr-go-profile]');
}

async function submitProfile(w) {
  w.document.querySelector('.hesabno-fr-card').dispatchEvent(new w.Event('submit', { bubbles: true, cancelable: true }));
  await sleep(NAV_GUARD_MS);
}

const GATING = [
  { name: 'fresh-install', storage: {} },
  { name: 'intro-done', storage: { 'hesabno:first_run_intro_done': '1' } },
  { name: 'done', storage: { 'hesabno:first_run_profile_done': '1' } },
  { name: 'done-in-progress', storage: { 'hesabno:first_run_profile_done': '1', 'hesabno:first_run_profile_in_progress': 'onboarding' } },
  { name: 'profile-named', storage: { 'hesabno:user_profile': '{"firstName":"سارا"}' } },
  { name: 'profile-named-in-progress', storage: { 'hesabno:user_profile': '{"firstName":"سارا"}', 'hesabno:first_run_profile_in_progress': 'onboarding' } },
  { name: 'profile-blank-name', storage: { 'hesabno:user_profile': '{"firstName":"   ","fullName":"سارا احمدی"}' } },
  { name: 'profile-broken-json', storage: { 'hesabno:user_profile': '{oops' } },
  { name: 'in-progress-other-value', storage: { 'hesabno:user_profile': '{"firstName":"سارا"}', 'hesabno:first_run_profile_in_progress': 'yes' } },
  { name: 'intro-flag-not-1', storage: { 'hesabno:first_run_intro_done': 'true' } },
];

const PROFILE = [
  { name: 'all-empty', first: '', last: '', mobile: '' },
  { name: 'last-missing', first: 'علی', last: '  ', mobile: '' },
  { name: 'spaces-collapsed', first: '  علی   محمد ', last: ' رضایی\tنژاد ', mobile: '' },
  { name: 'persian-digits-dashes-spaces', first: 'علی', last: 'رضایی', mobile: '۰۹۱۲ ۳۴۵-۶۷۸۹' },
  { name: 'arabic-digits', first: 'علی', last: 'رضایی', mobile: '٠٩١٢٣٤٥٦٧٨٩' },
  { name: 'plus-prefix', first: 'علی', last: 'رضایی', mobile: '+989123456789' },
  { name: 'too-short', first: 'علی', last: 'رضایی', mobile: '12' },
  { name: 'seven-digits', first: 'علی', last: 'رضایی', mobile: '1234567' },
  { name: 'sixteen-digits', first: 'علی', last: 'رضایی', mobile: '1234567890123456' },
  { name: 'letters', first: 'علی', last: 'رضایی', mobile: '0912abc' },
  { name: 'plus-only', first: 'علی', last: 'رضایی', mobile: '+' },
  { name: 'first-missing-mobile-bad', first: '', last: 'رضایی', mobile: '12' },
  { name: 'merge-over-stored', first: 'علی', last: 'رضایی', mobile: '', storage: { 'hesabno:user_profile': '{"firstName":"قدیمی","email":"a@b.c","avatarEmoji":"🦊","mobile":"0935"}', 'hesabno:first_run_profile_in_progress': 'onboarding' } },
];

const PREFERENCES = [
  { name: 'defaults', storage: {}, actions: [] },
  { name: 'stored-values', storage: { 'hesabno:reminder': 'false', 'hesabno:reminderTime': ' 07:15 ', 'hesabno:checkAlertDays': '5' }, actions: [] },
  { name: 'stored-unknown-days', storage: { 'hesabno:reminderTime': '   ', 'hesabno:checkAlertDays': '11' }, actions: [] },
  { name: 'toggle-off-choose-7-time', storage: {}, actions: [['daily'], ['days', '7'], ['time', '08:30']] },
  { name: 'time-cleared', storage: {}, actions: [['time', '']] },
];

async function run() {
  const gating = [];
  for (const c of GATING) {
    const w = launch(c.storage);
    gating.push({ name: c.name, before: c.storage, screen: screen(w), after: snapshot(w) });
  }

  const intro = [];
  for (const how of ['next', 'skip']) {
    const w = launch({});
    const steps = [];
    if (how === 'next') {
      for (let i = 0; i < 4; i += 1) {
        const d = w.document;
        steps.push({ kicker: d.querySelector('[data-intro-step]').textContent, title: d.querySelector('[data-intro-title]').textContent, body: d.querySelector('[data-intro-body]').textContent, dots: d.querySelectorAll('[data-intro-dots] span').length, next: d.querySelector('[data-intro-next]').textContent, skip: d.querySelector('[data-intro-skip]').textContent });
        d.querySelector('[data-intro-next]').click();
      }
    } else {
      w.document.querySelector('[data-intro-skip]').click();
    }
    intro.push({ name: how, slides: steps, screen: screen(w), after: snapshot(w) });
  }

  const profile = [];
  for (const c of PROFILE) {
    const w = launch(c.storage || {});
    await toProfile(w);
    type(w, 'hesabno-fr-first', c.first);
    type(w, 'hesabno-fr-last', c.last);
    type(w, 'hesabno-fr-mobile', c.mobile);
    await submitProfile(w);
    const errs = [...w.document.querySelectorAll('#hesabno-first-run [data-hesabno-fr-view="profile"] .hesabno-fr-err')].map((e) => e.textContent);
    const invalid = ['hesabno-fr-first', 'hesabno-fr-last', 'hesabno-fr-mobile'].map((id) => w.document.getElementById(id).getAttribute('data-hesabno-invalid') === 'true');
    profile.push({ name: c.name, input: { first: c.first, last: c.last, mobile: c.mobile }, before: c.storage || {}, errors: errs, invalid, screen: screen(w), profile: w.localStorage.getItem('hesabno:user_profile') });
  }

  const preferences = [];
  for (const c of PREFERENCES) {
    const w = launch(c.storage);
    await toProfile(w);
    type(w, 'hesabno-fr-first', 'علی');
    type(w, 'hesabno-fr-last', 'رضایی');
    await submitProfile(w);
    await click(w, '[data-hesabno-fr-next-from-perms]');
    const d = w.document;
    const initial = {
      daily: d.querySelector('[data-hesabno-fr-daily-toggle]').getAttribute('aria-checked') === 'true',
      time: d.querySelector('[data-hesabno-fr-reminder-time]').value,
      days: [...d.querySelectorAll('[data-hesabno-fr-check-days]')].filter((b) => b.getAttribute('data-selected') === 'true').map((b) => b.getAttribute('data-hesabno-fr-check-days')),
      dayLabels: [...d.querySelectorAll('[data-hesabno-fr-check-days]')].map((b) => b.textContent),
    };
    for (const [kind, arg] of c.actions) {
      if (kind === 'daily') d.querySelector('[data-hesabno-fr-daily-toggle]').click();
      if (kind === 'days') d.querySelector(`[data-hesabno-fr-check-days="${arg}"]`).click();
      if (kind === 'time') {
        const t = d.querySelector('[data-hesabno-fr-reminder-time]');
        t.value = arg;
        t.dispatchEvent(new w.Event('change', { bubbles: true }));
      }
    }
    const before = snapshot(w);
    d.querySelector('[data-hesabno-fr-finish]').click();
    const after = snapshot(w);
    const written = {};
    for (const k of Object.keys(after)) if (before[k] !== after[k]) written[k] = after[k];
    const removed = Object.keys(before).filter((k) => !(k in after));
    preferences.push({ name: c.name, before: c.storage, actions: c.actions, initial, written, removed, screen: screen(w) });
  }
  return { gating, intro, profile, preferences };
}

async function build() {
  return `${JSON.stringify(await run(), null, 1)}\n`;
}

module.exports = { build, OUT };

if (require.main === module) {
  build().then((text) => {
    if (process.argv.includes('--check')) {
      const current = fs.existsSync(OUT) ? fs.readFileSync(OUT, 'utf8') : '';
      if (current !== text) {
        console.error(`${path.relative(ROOT, OUT)} is out of date: run node tools/js/native-onboarding-fixtures.cjs`);
        process.exit(1);
      }
      console.log('onboarding fixtures up to date');
    } else {
      fs.mkdirSync(path.dirname(OUT), { recursive: true });
      fs.writeFileSync(OUT, text);
      console.log(`wrote ${path.relative(ROOT, OUT)}`);
    }
    process.exit(0);
  }).catch((e) => { console.error(e); process.exit(1); });
}
