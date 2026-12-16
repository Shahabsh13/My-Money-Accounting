#!/usr/bin/env node
/*
 * Item 9-3 reference generator: «خلاصه گزارش مالی» (`U9` in 067-inline.js + DOM layers 175/177/179/182/184/188/105) in the real
 * WebView page (mobile Chromium, same method as the screenshots, clock 1405/09/19). Writes
 * app/src/test/resources/reports/financial-summary-reference.json for the JVM tests of slice 9-3:
 *   - summaries: one state per (selection, period) — selection label, period label/sub label/days, «مانده حساب», statement
 *     rows (all, after «مشاهده بیشتر اسناد ↓»), «مقایسه کلی» (donut legend or the not-drawn message), «مقایسه جزیی» bars
 *     (name, percent, amount, height) and the horizontal list, «مقایسه با …» and «متوسط … روزانه»;
 *   - d1: the owner-decision-6 fixture — the same آذر 1405 read by the summary (fees left out) and by the simple report;
 *   - picker: the coding picker sheet per group tab (rows, subtitles, badges), an expanded parent and the search box.
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/reference-summary.cjs [part]
 * Synthetic data only (tools/reference-capture/seeds/reports-advanced.cjs). Nothing here runs in CI.
 */
const fs = require('node:fs');
const path = require('node:path');
const TOOLS = path.resolve(__dirname, '..', '..', '..', 'tools', 'reference-capture');
const REPO = path.resolve(__dirname, '..', '..', '..');
const { boot } = require(path.join(TOOLS, 'lib', 'boot.cjs'));
const { tab, wait } = require(path.join(TOOLS, 'lib', 'actions.cjs'));
const { seedFor } = require(path.join(TOOLS, 'seeds', 'reports-advanced.cjs'));
const { clock: CLOCK } = require(path.join(TOOLS, 'screens', 'reports-advanced.cjs'));

const OUT = path.join(REPO, 'app', 'src', 'test', 'resources', 'reports', 'financial-summary-reference.json');

const tapText = async (page, text, index) => {
  const all = page.getByText(text, { exact: true });
  const n = await all.count();
  if (!n) throw new Error(`no element with text ${text}`);
  await all.nth(index == null ? n - 1 : index).click();
  await wait(700);
};
const clickButton = (page, text) => page.evaluate((t) => {
  const b = [...document.querySelectorAll('button')].filter((x) => x.innerText.replace(/\s+/g, ' ').trim() === t).pop();
  if (!b) throw new Error(`no button ${t}`);
  b.click();
}, text);

async function openSummary(page) {
  await tab('گزارش‌ها')(page);
  await page.evaluate(() => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === 'خلاصه گزارش مالی').click());
  await wait(1500);
}

/** Opens the coding picker (empty state button or the selection row). */
async function openPicker(page) {
  await page.evaluate(() => {
    const empty = [...document.querySelectorAll('main button')].find((b) => b.innerText.trim() === 'انتخاب حساب از ساختار کدینگ');
    if (empty) { empty.click(); return; }
    [...document.querySelectorAll('main button')].find((b) => b.innerText.trim().startsWith('انتخاب حساب')).click();
  });
  await wait(900);
}

/** Selection steps inside the picker: ['group', label] | ['top'] | ['parent', name] | ['child', parent, name] | ['account', name]. */
async function select(page, steps) {
  await openPicker(page);
  for (const [kind, a, b] of steps) {
    if (kind === 'group') await clickButton(page, a);
    else if (kind === 'top') await page.evaluate(() => [...document.querySelectorAll('div.fixed.inset-0 span')].find((s) => s.innerText.trim().startsWith('گزارش تجمیعی کل')).closest('div.cursor-pointer').click());
    else if (kind === 'parent') await page.evaluate((n) => [...document.querySelectorAll('div.fixed.inset-0 span.truncate')].find((s) => s.innerText.trim() === n).closest('div.cursor-pointer').querySelector('button').click(), a);
    else if (kind === 'child') {
      await page.evaluate((n) => [...document.querySelectorAll('div.fixed.inset-0 span.truncate')].find((s) => s.innerText.trim() === n).closest('div.cursor-pointer').click(), a);
      await wait(500);
      await page.evaluate((n) => [...document.querySelectorAll('div.fixed.inset-0 span.truncate')].filter((s) => s.innerText.trim() === n).pop().closest('div.cursor-pointer').click(), b);
    } else if (kind === 'account') await page.evaluate((n) => [...document.querySelectorAll('div.fixed.inset-0 span.truncate')].find((s) => s.innerText.trim() === n).closest('div.cursor-pointer').click(), a);
    await wait(500);
  }
  await clickButton(page, 'تأیید و اعمال در گزارش');
  await wait(1200);
}

const pickerDay = (day) => async (page) => {
  await page.evaluate((d) => {
    const root = document.querySelector('[data-hesabno-range-picker]');
    [...root.querySelectorAll('button')].find((b) => b.className.includes('h-10') && b.innerText.split('\n')[0].trim() === d).click();
  }, day);
  await wait(700);
};

/** Period sheet «انتخاب بازه زمانی گزارش» → option; custom → range picker days (Persian digits) in the current month. */
async function period(page, label, days) {
  await page.evaluate(() => [...document.querySelectorAll('main button')].find((b) => b.innerText.includes('بازه زمانی')).click());
  await wait(700);
  await clickButton(page, label);
  await wait(900);
  if (days) for (const d of days) await pickerDay(d)(page);
  await wait(900);
}

const readSummary = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = document.querySelector('main');
  const buttons = [...main.querySelectorAll('button')];
  const selectionButton = buttons.find((b) => b.children.length === 2 && clean(b.children[0].innerText) === 'انتخاب حساب');
  const periodButton = buttons.find((b) => b.children.length === 2 && clean(b.children[0].innerText) === 'بازه زمانی');
  const periodRow = periodButton.nextElementSibling;
  const out = {
    selection: clean(selectionButton.children[1].innerText),
    periodLabel: clean(periodButton.children[1].innerText),
    periodSub: clean(periodRow.children[0].innerText),
    days: clean(periodRow.children[1].innerText),
    changeAccount: !!main.querySelector('[title="ریست انتخاب حساب"]'),
  };
  const h3 = (t) => [...main.querySelectorAll('h3')].find((h) => clean(h.innerText) === t || clean(h.innerText).startsWith(t));
  const balance = [...main.querySelectorAll('span')].find((s) => clean(s.innerText) === 'مانده حساب');
  if (!balance) {
    const h2 = main.querySelector('h2');
    out.empty = h2 ? clean(h2.innerText) : null;
    return out;
  }
  out.balance = clean(balance.nextElementSibling.innerText);
  const st = h3('صورتحساب').parentElement.parentElement;
  out.statementCount = clean(h3('صورتحساب').nextElementSibling.innerText);
  const list = st.querySelector('.divide-y');
  out.statementEmpty = list ? null : clean(st.innerText.split('\n').pop());
  out.rows = list ? [...list.children].filter((r) => !r.querySelector('button')).map((r) => {
    const p = r.querySelector('p');
    const icon = r.querySelector('.hesabno-summary-account-icon');
    const amount = r.children[1].querySelector('span');
    const badges = [...r.children[0].children[0].querySelectorAll(':scope > span')].map((s) => clean(s.innerText));
    return {
      title: clean(p.title || p.innerText), shown: clean(p.innerText), icon: icon ? (icon.tagName === 'IMG' ? icon.src : icon.textContent) : null,
      badges, date: clean(r.children[0].children[1].innerText), amount: clean(amount.innerText),
      tone: /amber/.test(amount.className) ? 'amber' : /emerald/.test(amount.className) ? 'emerald' : 'plain',
      reversal: /bg-amber-500\/5/.test(r.className), struck: /line-through/.test(p.className),
    };
  }) : [];
  const more = list && [...list.querySelectorAll('button')].pop();
  out.moreButton = more ? clean(more.innerText) : null;
  const cmp = h3('مقایسه کلی').closest('div.rounded-2xl');
  const head = h3('مقایسه کلی').parentElement.nextElementSibling;
  out.overall = { name: clean(head.children[0].innerText), amount: clean(head.children[1].innerText) };
  const hint = cmp.children[1] && !cmp.children[1].querySelector('svg') && cmp.children[1].className.includes('rounded-lg') ? clean(cmp.children[1].innerText) : null;
  out.overall.hint = hint;
  const msg = [...cmp.querySelectorAll('div.py-8')].pop();
  out.overall.message = msg ? clean(msg.innerText) : null;
  out.overall.legend = [...cmp.querySelectorAll('div.grid > div')].map((d) => clean(d.innerText));
  out.overall.labels = [...cmp.querySelectorAll('svg text')].map((t) => clean(t.textContent));
  const det = h3('مقایسه جزیی').closest('div.rounded-2xl');
  const detMsg = det.querySelector('div.py-8');
  out.detail = { message: detMsg ? clean(detMsg.innerText) : null };
  const root = det.querySelector('[data-hesabno-column-chart-root], .h-64');
  if (root) {
    out.detail.axis = [...root.children[0].children].map((s) => clean(s.innerText));
    out.detail.bars = [...root.children[1].children[1].children].map((bar) => ({
      name: clean(bar.children[2].innerText), height: bar.children[1].firstElementChild.style.height,
      color: bar.children[1].firstElementChild.style.backgroundColor, tip: clean(bar.children[0].innerText),
    }));
  }
  const prev = [...main.querySelectorAll('h3')].find((h) => clean(h.innerText).startsWith('مقایسه با'));
  const pc = prev.parentElement.nextElementSibling;
  out.compare = {
    title: clean(prev.innerText),
    previous: [clean(pc.children[0].children[0].innerText), clean(pc.children[0].children[1].innerText)],
    current: [clean(pc.children[1].children[0].innerText), clean(pc.children[1].children[1].innerText)],
    change: clean(pc.children[2].children[0].children[0].innerText), percent: clean(pc.children[2].children[0].children[1].innerText),
    tone: /rose/.test(pc.children[2].children[0].children[0].className) ? 'rose' : /emerald/.test(pc.children[2].children[0].children[0].className) ? 'emerald' : 'neutral',
  };
  const avg = [...main.querySelectorAll('span')].find((s) => /^متوسط .* روزانه$/.test(clean(s.innerText)));
  out.average = { title: clean(avg.innerText), amount: clean(avg.nextElementSibling.children[0].innerText), days: clean(avg.nextElementSibling.children[1].innerText) };
  return out;
});

const readHorizontal = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const h = [...document.querySelectorAll('main h3')].find((x) => clean(x.innerText) === 'مقایسه جزیی');
  const card = h.closest('div.rounded-2xl');
  const wrap = card.querySelector('div.space-y-3.pt-2');
  if (!wrap) return null;
  return [...wrap.children].map((r) => {
    const fill = r.querySelector('div.h-full');
    return { text: clean(r.children[0].innerText), width: fill ? fill.style.width : null };
  });
});

async function summary(seed, steps, { horizontal = false } = {}) {
  const s = await boot(seed, { clock: CLOCK });
  try {
    await openSummary(s.page);
    const out = {};
    for (const step of steps) await step(s.page);
    // «مشاهده بیشتر اسناد ↓» lists every row
    await s.page.evaluate(() => { const b = [...document.querySelectorAll('main button')].find((x) => x.innerText.includes('مشاهده بیشتر اسناد')); if (b) b.click(); });
    await wait(600);
    Object.assign(out, await readSummary(s.page));
    if (horizontal && out.balance) {
      await clickButton(s.page, 'افقی');
      await wait(500);
      out.horizontal = await readHorizontal(s.page);
    }
    if (s.errors.length) out.errors = s.errors;
    return out;
  } finally { await s.close(); }
}

const sel = (...steps) => async (page) => select(page, steps);
const per = (label, days) => async (page) => period(page, label, days);
const advanced = (extra = {}, invalidAmount = false) => seedFor({ mode: 'advanced', extra, invalidAmount });

const expense = sel(['top']);
const SUMMARY_CASES = {
  empty: [[]],
  expenseMonth: [[expense], { horizontal: true }],
  incomeMonth: [[sel(['group', 'درآمدها'], ['top'])], { horizontal: true }],
  parentFood: [[sel(['parent', 'خوراک'])], { horizontal: true }],
  childBread: [[sel(['child', 'خوراک', 'نان و لبنیات'])]],
  parentTransport: [[sel(['parent', 'حمل و نقل'])]],
  incomeSales: [[sel(['group', 'درآمدها'], ['parent', 'فروش'])]],
  bankGroup: [[sel(['group', 'بانک‌ها'], ['top'])], { horizontal: true }],
  bankMellat: [[sel(['group', 'بانک‌ها'], ['account', 'ملت'])]],
  personReza: [[sel(['group', 'اشخاص'], ['account', 'رضا'])]],
  expense_today: [[expense, per('امروز')]],
  expense_yesterday: [[expense, per('دیروز')]],
  expense_thisWeek: [[expense, per('این هفته')]],
  expense_lastWeek: [[expense, per('هفته قبل')]],
  expense_lastMonth: [[expense, per('ماه قبل')]],
  expense_thisYear: [[expense, per('امسال')]],
  expense_lastYear: [[expense, per('سال قبل')]],
  expense_custom: [[expense, per('بازه دلخواه', ['۵', '۱۵'])]],
  invalidAmount: [[expense], {}, true],
};

/** `SUMMARY_KEYS=a,b` limits the run (each boot ≈ 13 s); results are merged into the existing file. */
async function summaries(previous = {}) {
  const out = { ...previous };
  const keys = (process.env.SUMMARY_KEYS || Object.keys(SUMMARY_CASES).join(',')).split(',');
  for (const key of keys) {
    const [steps, options = {}, invalid = false] = SUMMARY_CASES[key];
    out[key] = await summary(advanced({}, invalid), steps, options);
    if (process.env.DEBUG) console.error(key, JSON.stringify(out[key]).slice(0, 300));
  }
  return out;
}

/** D1 / owner decision 6: the summary's «کل هزینه‌ها» of آذر 1405 vs the simple report's expense of the same month. */
async function d1() {
  const out = {};
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openSummary(s.page);
    await select(s.page, [['top']]);
    out.summaryExpense = (await readSummary(s.page)).balance;
  } finally { await s.close(); }
  const t = await boot(seedFor({ state: { periodType: 'monthly', year: '1405', month: '9', activeTab: 'expense', chartMode: 'compare', breakdownView: 'list' } }), { clock: CLOCK });
  try {
    await tab('گزارش‌ها')(t.page);
    out.simpleExpense = await t.page.evaluate(() => {
      const c = document.querySelector('main div.pt-1.text-center > span');
      return c && c.nextElementSibling ? c.nextElementSibling.innerText.replace(/\s+/g, ' ').trim() : null;
    });
  } finally { await t.close(); }
  out.fees = JSON.parse(advanced()['hesabno:transactions']).filter((x) => String(x.date).startsWith('1405/09') && x.feeAmount)
    .map((x) => ({ id: x.id, fee: x.feeAmount, check: x.check ? x.check.status : null }));
  return out;
}

const readPicker = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const root = [...document.querySelectorAll('div.fixed.inset-0')].pop();
  const tabs = [...root.querySelectorAll('div.overflow-x-auto > button')].map((b) => ({ label: clean(b.innerText), active: !/bg-stone-850/.test(b.className) }));
  const body = root.querySelector('div.overflow-y-auto');
  const top = body.children[0] ? clean(body.children[0].innerText) : null;
  const section = body.children[1];
  const heading = section ? clean(section.querySelector(':scope > span') && section.querySelector(':scope > span').innerText) : null;
  const rows = section ? [...section.querySelectorAll(':scope > div')].map((r) => {
    const lines = r.innerText.split('\n').map(clean).filter(Boolean);
    const children = [...r.querySelectorAll(':scope > div:nth-child(2) > div')].map((c) => c.innerText.split('\n').map(clean).filter(Boolean));
    return { lines, children };
  }) : [];
  const footer = clean(root.querySelector('div.border-t') ? [...root.querySelectorAll('div.border-t')].pop().innerText : '');
  return { title: clean(root.querySelector('h3').innerText), subtitle: clean(root.querySelector('h3').nextElementSibling.innerText), tabs, top, heading, rows, footer };
});

async function picker() {
  const out = {};
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openSummary(s.page);
    await openPicker(s.page);
    out['هزینه‌ها'] = await readPicker(s.page);
    await s.page.evaluate(() => [...document.querySelectorAll('div.fixed.inset-0 span.truncate')].find((x) => x.innerText.trim() === 'خوراک').closest('div.cursor-pointer').click());
    await wait(500);
    out.expandedFood = await readPicker(s.page);
    await s.page.evaluate(() => [...document.querySelectorAll('div.fixed.inset-0 span')].find((x) => x.innerText.trim().startsWith('گزارش تجمیعی کل')).closest('div.cursor-pointer').click());
    await wait(400);
    out.topSelected = await readPicker(s.page);
    for (const label of ['درآمدها', 'بانک‌ها', 'صندوق‌ها', 'اشخاص', 'دارایی‌ها', 'بدهی‌ها', 'سرمایه']) {
      await clickButton(s.page, label);
      await wait(500);
      out[label] = await readPicker(s.page);
    }
  } finally { await s.close(); }
  for (const q of ['خو', '501']) {
    const t = await boot(advanced(), { clock: CLOCK });
    try {
      await openSummary(t.page);
      await openPicker(t.page);
      await t.page.evaluate((v) => {
        const input = [...document.querySelectorAll('div.fixed.inset-0')].pop().querySelector('input');
        Object.getOwnPropertyDescriptor(Object.getPrototypeOf(input), 'value').set.call(input, v);
        input.dispatchEvent(new Event('input', { bubbles: true }));
      }, q);
      await wait(700);
      const open = await t.page.evaluate(() => document.querySelectorAll('div.fixed.inset-0').length);
      // B-evidence: the search filter calls `account.code.includes(q)`; an account without a code throws and React unmounts the
      // whole report (picker and summary disappear).
      out[`search:${q}`] = open ? await readPicker(t.page)
        : { crashed: true, errors: t.errors.slice(0, 3), page: await t.page.evaluate(() => (document.querySelector('main') || document.body).innerText.replace(/\s+/g, ' ').slice(0, 160)) };
    } finally { await t.close(); }
  }
  return out;
}

(async () => {
  const only = process.argv[2];
  const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
  result._source = 'docs/references/item9/reference-summary.cjs (real WebView 067 «خلاصه گزارش مالی» U9 + DOM layers in mobile Chromium, clock 1405/09/19 Tehran; synthetic seeds tools/reference-capture/seeds/reports-advanced.cjs)';
  result.today = '1405/09/19';
  const parts = { d1, picker, summaries };
  for (const [name, part] of Object.entries(parts)) {
    if (only && only !== name) continue;
    result[name] = await part(result[name]);
    console.log(name, JSON.stringify(result[name]).slice(0, 600));
  }
  fs.writeFileSync(OUT, `${JSON.stringify(result, null, 1)}\n`);
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
