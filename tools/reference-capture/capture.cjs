#!/usr/bin/env node
/*
 * Mobile WebView references: one PNG + one computed-style dump (.txt) per job and theme.
 *
 *   node tools/reference-capture/capture.cjs <screen> [jobPrefix] [--out=DIR] [--themes=dark,light]
 *   node tools/reference-capture/capture.cjs --list
 *
 * <screen> is a file in screens/ (without .cjs). Each screen exports `jobs(theme)` → { name: job } where a job is
 *   { seed, open?: async page => …, steps?: [async page => …], target?: <JS expression of the dump root>,
 *     bridge?, clock?, full?: boolean (full-page PNG), extra?: async page => string (appended to the dump) }.
 * Output files are `<name>-<theme>.png/.txt`, the same names the Native screenshot tests write.
 */
const fs = require('node:fs');
const path = require('node:path');
const { boot } = require('./lib/boot.cjs');
const { dump, format } = require('./lib/dump.cjs');
const { wait, BODY } = require('./lib/actions.cjs');

const args = process.argv.slice(2);
const flag = (name, fallback) => (args.find((a) => a.startsWith(`--${name}=`)) || `=${fallback}`).split('=').slice(1).join('=');
const positional = args.filter((a) => !a.startsWith('--'));
const screensDir = path.join(__dirname, 'screens');

if (args.includes('--list') || positional.length === 0) {
  for (const file of fs.readdirSync(screensDir).filter((f) => f.endsWith('.cjs')).sort()) {
    const screen = require(path.join(screensDir, file));
    console.log(`${file.replace(/\.cjs$/, '')}: ${Object.keys(screen.jobs('dark')).join(', ')}`);
  }
  process.exit(0);
}

const [screenName, only] = positional;
const out = path.resolve(flag('out', '.'));
const themes = flag('themes', 'dark,light').split(',');
const screen = require(path.join(screensDir, `${screenName}.cjs`));
fs.mkdirSync(out, { recursive: true });

async function run(name, theme, job) {
  const session = await boot(job.seed, { theme, bridge: job.bridge || null, clock: job.clock || screen.clock || null });
  const { page } = session;
  try {
    if (job.open) await job.open(page);
    for (const step of job.steps || []) { await step(page); await wait(job.stepMs || 700); }
    const file = path.join(out, `${name}-${theme}`);
    await page.screenshot({ path: `${file}.png`, fullPage: !!job.full });
    let text = format(await dump(page, job.target || screen.target || BODY));
    if (job.extra) text += `\n\n${await job.extra(page)}`;
    fs.writeFileSync(`${file}.txt`, text);
    if (session.errors.length) console.log(name, theme, 'pageerror', session.errors);
  } finally {
    await session.close();
  }
}

(async () => {
  for (const theme of themes) {
    for (const [name, job] of Object.entries(screen.jobs(theme))) {
      if (only && !name.startsWith(only)) continue;
      await run(name, theme, job);
      console.log(`${name}-${theme}`);
    }
  }
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
