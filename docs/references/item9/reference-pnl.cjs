#!/usr/bin/env node
/*
 * Item 9-4 reference generator: «گزارش هزینه و درآمد» (`V9` in 067-inline.js + DOM layers 105/154/162/164/166/186/190/238) in the
 * real WebView page (mobile Chromium, same method as the screenshots, clock 1405/09/19). Writes
 * app/src/test/resources/reports/expense-income-reference.json for the JVM tests of slice 9-4:
 *   - months: one state per opened month (fresh boot, «ماه قبل/بعد» taps from آذر 1405) — header, month label and days, the three KPI
 *     cards, the 3-month compare chart (labels, bar heights), «تراکنش‌ها به تفکیک روز» (day headers, rows: icon, title, line,
 *     badges, amount and tone), the categories tab (expense and income: chips, hint, donut labels, legend, the full list) and the
 *     sources tab (banks then cash: summary cards and account cards);
 *   - drills: «دسته‌بندی‌ها» → a parent row → its sub-accounts (title, list, legend);
 *   - stale: the texts WebView leaves behind after «ماه قبل» (daily averages) and after «صندوق‌های نقدی» (summary cards);
 *   - bubble: the compare-chart bubble of each bar; sheet: the month sheet «انتخاب ماه و سال گزارش»;
 *   - invalid: آذر 1405 with the non-numeric amount document (B3).
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/reference-pnl.cjs [part] (PNL_KEYS=a,b limits months)
 * Synthetic data only (tools/reference-capture/seeds/reports-advanced.cjs). Nothing here runs in CI.
 * The JSON records WebView only. Native intentionally differs where the owner decided (2026-12-18, audit B29–B31; JVM tests
 * compare WebView numbers through ExpenseIncomeRules.webViewDrill/webViewDays and assert the Native ones separately):
 *   B29 drill «لوازم التحریر»: WebView «مصالح» 4,000,000 (83.3%) + «سند 16» 800,000 (16.7%) = 4,800,000 (refund hidden);
 *       Native «مستقیم (لوازم التحریر)» 4,800,000 (104.3%) + «برگشت وجه» −200,000 (−4.3%) = 4,600,000 (100%).
 *   B30 13 آذر: WebView «ملت» −5,000,000 (rose) and «قرض به رضا» +3,000,000 (emerald); Native «ملت» +5,000,000 (emerald) and the
 *       transfer neutral «3,000,000» (gray, no sign, transfer icon); «جمع روز» +5,000,000 in both.
 *   B31 drill «خوراک»: WebView «سند 11» 780,000, «خوراک» 500,000, «نان و لبنیات» 420,000, «سند 29» 90,000;
 *       Native «مستقیم (خوراک)» 1,370,000 (3 docs), «نان و لبنیات» 420,000.
 */
const fs = require('node:fs');
const path = require('node:path');
const TOOLS = path.resolve(__dirname, '..', '..', '..', 'tools', 'reference-capture');
const REPO = path.resolve(__dirname, '..', '..', '..');
const { boot } = require(path.join(TOOLS, 'lib', 'boot.cjs'));
const { tab, wait } = require(path.join(TOOLS, 'lib', 'actions.cjs'));
const { seedFor } = require(path.join(TOOLS, 'seeds', 'reports-advanced.cjs'));
const { clock: CLOCK } = require(path.join(TOOLS, 'screens', 'reports-advanced.cjs'));

const OUT = path.join(REPO, 'app', 'src', 'test', 'resources', 'reports', 'expense-income-reference.json');

async function openPnl(page) {
  await tab('گزارش‌ها')(page);
  await page.evaluate(() => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === 'گزارش هزینه و درآمد').click());
  await wait(1500);
}
const clickTitle = (page, title) => page.evaluate((t) => document.querySelector(`main button[title="${t}"]`).click(), title);
const clickStarts = (page, text) => page.evaluate((t) => {
  const b = [...document.querySelectorAll('main button, div.fixed button')].filter((x) => x.innerText.replace(/\s+/g, ' ').trim().startsWith(t)).pop();
  if (!b) throw new Error(`no button ${t}`);
  b.click();
}, text);

const readHead = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = document.querySelector('main');
  const h1 = main.querySelector('h1');
  const sub = h1.parentElement.querySelector('p');
  const monthButton = [...main.querySelectorAll('button')].find((b) => b.querySelector('.lucide-calendar'));
  const tabs = [...main.querySelectorAll('div.grid.grid-cols-3.p-1 > button')].map((b) => ({ label: clean(b.innerText), active: /bg-stone-750/.test(b.className) }));
  return {
    title: clean(h1.innerText),
    subtitleVisible: !!(sub && sub.offsetHeight),
    month: clean(monthButton.querySelector('.text-center').children[0].innerText),
    days: clean(monthButton.querySelector('.text-center').children[1].innerText),
    tabs,
  };
});

const readStats = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const tone = (el) => (/rose/.test(el.className) ? 'rose' : /emerald/.test(el.className) ? 'emerald' : 'plain');
  const main = document.querySelector('main');
  const grid = [...main.querySelectorAll('div.grid.grid-cols-3.gap-2')][0];
  const kpis = [...grid.children].map((c) => {
    const p = c.querySelector('p');
    return { label: clean(c.children[0].innerText), value: clean(p.innerText), tone: tone(p), fontSize: p.style.fontSize || null, caption: clean(c.children[2].innerText) };
  });
  const chartTitle = [...main.querySelectorAll('h3')].find((h) => clean(h.innerText) === 'نمودار مقایسه درآمد و هزینه ۳ ماهه');
  const chartCard = chartTitle.closest('div.rounded-2xl');
  const cols = [...chartCard.querySelectorAll('div.relative.flex-1')].map((col) => ({
    bars: [...col.children[0].children].map((b) => b.style.height),
    label: clean(col.children[1].children[0].innerText),
    caption: clean(col.children[1].children[1].innerText),
  }));
  const dayTitle = [...main.querySelectorAll('h3')].find((h) => clean(h.innerText).startsWith('تراکنش‌ها به تفکیک روز'));
  const card = dayTitle.closest('div.rounded-xl');
  const list = card.querySelector('div.space-y-2');
  const rowOf = (r) => {
    const left = r.firstElementChild;
    const icon = left.firstElementChild;
    const ps = [...left.querySelectorAll('p')];
    const badges = [...left.querySelectorAll('span')].filter((s) => s !== icon && s.offsetParent !== null && /text-\[9px\]/.test(s.className)).map((s) => clean(s.innerText));
    const amount = r.lastElementChild.querySelector('span');
    return {
      icon: clean(icon.textContent), iconLabel: icon.getAttribute('aria-label'), title: clean(ps[0].innerText), line: clean(ps[1].innerText),
      badges, struck: /line-through/.test(ps[0].className), amount: clean(amount.innerText),
      tone: /amber/.test(amount.className) ? 'amber' : /rose/.test(amount.className) ? 'rose' : 'emerald',
      kind: /amber-950/.test(r.className) ? 'reversal' : /rose-950/.test(r.className) ? 'reversed' : 'plain',
    };
  };
  const days = list ? [...list.children].map((d) => {
    const b = d.querySelector('button');
    const sum = b.children[1].children[1];
    const body = d.querySelector('div.p-1\\.5');
    const rows = body ? [...body.children].flatMap((c) => (c.classList.contains('space-y-1') ? [...c.children] : [c])).map(rowOf) : [];
    return { date: clean(b.children[0].children[1].innerText), count: clean(b.children[0].children[2].innerText), sum: clean(sum.innerText), sumTone: tone(sum), rows };
  }) : [];
  const empty = list ? null : clean(card.innerText.split('\n').pop());
  return { kpis, chart: cols, dayCount: clean(dayTitle.nextElementSibling.innerText), dayTitle: clean(dayTitle.innerText), days, empty };
});

const readCategories = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = document.querySelector('main');
  const chips = [...main.querySelectorAll('div.grid.grid-cols-2 > button')].slice(0, 2).map((b) => ({ text: clean(b.innerText), active: /\/20/.test(b.className) }));
  const h3s = [...main.querySelectorAll('h3')];
  const donutTitle = h3s.find((h) => clean(h.innerText) === 'سهم سرفصل‌ها از کل' || clean(h.innerText).startsWith('سهم تفصیلی‌های'));
  const listTitle = h3s.find((h) => clean(h.innerText).startsWith('تفکیک کامل') || clean(h.innerText).startsWith('ریز اقلام تفصیلی'));
  const donutCard = donutTitle.closest('div.rounded-xl');
  const hint = donutCard.previousElementSibling;
  const svg = donutCard.querySelector('svg');
  const out = {
    chips,
    hint: clean(hint.innerText),
    donutTitle: clean(donutTitle.innerText),
    donutCount: clean(donutTitle.nextElementSibling.innerText),
    empty: svg ? null : clean(donutCard.innerText.split('\n').pop()),
    slices: svg ? [...svg.querySelectorAll('path')].map((p) => ({ fill: p.getAttribute('fill'), d: p.getAttribute('d') })) : [],
    labels: svg ? [...svg.querySelectorAll('text')].map((t) => clean(t.textContent)) : [],
    center: svg ? clean(svg.parentElement.children[1].innerText) : null,
    legend: [...donutCard.querySelectorAll('div.grid.grid-cols-1 > div')].map((r) => ({
      icon: (r.querySelector('[data-hesabno-category-report-icon]') || {}).textContent || null,
      name: clean(r.querySelector('span.truncate').innerText), percent: clean(r.children[1].children[0].innerText), amount: clean(r.children[1].children[1].innerText),
      color: r.querySelector('span.rounded-full').style.backgroundColor,
    })),
    listTitle: clean(listTitle.innerText),
    list: [...listTitle.nextElementSibling.children].map((r) => {
      const top = r.children[0];
      const fill = r.querySelector('div.h-full');
      return {
        rank: clean(top.children[0].children[0].innerText),
        icon: (r.querySelector('[data-hesabno-category-report-icon]') || {}).textContent || null,
        name: clean(top.querySelector('span.truncate').innerText),
        count: clean([...top.children[0].children].pop().innerText),
        amount: clean(top.children[1].children[0].innerText), percent: clean(top.children[1].children[1].innerText),
        width: fill.style.width, color: fill.style.backgroundColor,
      };
    }),
  };
  return out;
});

const readSources = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = document.querySelector('main');
  const chips = [...main.querySelectorAll('div.grid.grid-cols-2 > button')].slice(0, 2).map((b) => ({ text: clean(b.innerText), active: /bg-stone-750/.test(b.className) }));
  const grid = main.querySelector('[data-hesabno-resources-summary]') || [...main.querySelectorAll('div.grid.grid-cols-3.gap-2')].pop();
  const summary = [...grid.children].map((c) => {
    const p = c.querySelector('p');
    return { label: clean(c.children[0].innerText), value: clean(p.innerText), tone: /rose/.test(p.className) ? 'rose' : 'emerald', caption: clean(c.children[2].innerText) };
  });
  const list = grid.nextElementSibling;
  const cards = [...list.children].filter((c) => c.querySelector('h4')).map((c) => {
    const head = c.children[0];
    const icon = head.children[0].children[0];
    const grid2 = c.children[1];
    return {
      heading: clean(c.querySelector('h4').innerText), line: clean(head.children[0].children[1].querySelector('p').innerText),
      icon: clean(icon.textContent), logo: !!icon.style.backgroundImage,
      balanceLabel: clean(head.children[1].children[0].innerText), balance: clean(head.children[1].children[1].innerText),
      balanceTone: /rose/.test(head.children[1].children[1].className) ? 'rose' : 'emerald',
      inflow: clean(grid2.children[0].innerText), outflow: clean(grid2.children[1].innerText),
    };
  });
  const empty = cards.length ? null : clean(list.innerText);
  return { chips, summary, cards, empty };
});

const tapTab = async (page, label) => { await clickStarts(page, label); await wait(900); };

/** One month (fresh boot): `nav` = number of «ماه قبل» (negative = «ماه بعد») taps before reading. */
async function month(seed, nav) {
  const s = await boot(seed, { clock: CLOCK });
  try {
    await openPnl(s.page);
    for (let i = 0; i < Math.abs(nav); i++) { await clickTitle(s.page, nav > 0 ? 'ماه قبلی' : 'ماه بعدی'); await wait(900); }
    const out = { head: await readHead(s.page), stats: await readStats(s.page) };
    await tapTab(s.page, 'دسته‌بندی‌ها');
    out.expense = await readCategories(s.page);
    await tapTab(s.page, 'درآمدها');
    out.income = await readCategories(s.page);
    await tapTab(s.page, 'منابع مالی');
    out.banks = await readSources(s.page);
    await tapTab(s.page, 'صندوق‌های نقدی');
    out.cash = await readSources(s.page);
    if (s.errors.length) out.errors = s.errors;
    return out;
  } finally { await s.close(); }
}

const advanced = (invalid = false) => seedFor({ mode: 'advanced', invalidAmount: invalid });

const MONTHS = { '1405/09': [0], '1405/08': [1], '1405/10': [-1], '1405/07': [2] };

async function months(previous = {}) {
  const out = { ...previous };
  const keys = (process.env.PNL_KEYS || Object.keys(MONTHS).join(',')).split(',');
  for (const key of keys) {
    out[key] = await month(advanced(), MONTHS[key][0]);
    if (process.env.DEBUG) console.error(key, JSON.stringify(out[key]).slice(0, 300));
  }
  return out;
}

async function invalid() {
  const s = await boot(advanced(true), { clock: CLOCK });
  try {
    await openPnl(s.page);
    const out = { stats: await readStats(s.page) };
    await tapTab(s.page, 'دسته‌بندی‌ها');
    out.expense = await readCategories(s.page);
    return out;
  } finally { await s.close(); }
}

/** «دسته‌بندی‌ها» → tap a top-level row → its sub-accounts. */
async function drills() {
  const out = {};
  const cases = [['expense', 'خوراک'], ['expense', 'لوازم التحریر'], ['expense', 'اجاره خانه'], ['expense', 'قبض برق'], ['income', 'فروش'], ['income', 'سود سپرده']];
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openPnl(s.page);
    await tapTab(s.page, 'دسته‌بندی‌ها');
    for (const [side, name] of cases) {
      await tapTab(s.page, side === 'expense' ? 'هزینه‌ها' : 'درآمدها');
      await s.page.evaluate((n) => {
        const h = [...document.querySelectorAll('main h3')].find((x) => x.innerText.trim().startsWith('تفکیک کامل'));
        const row = [...h.nextElementSibling.children].find((r) => r.querySelector('span.truncate').innerText.trim() === n);
        row.click();
      }, name);
      await wait(900);
      out[`${side}:${name}`] = await readCategories(s.page);
      await clickStarts(s.page, 'بازگشت به همه سرفصل‌ها');
      await wait(700);
    }
    out.backToAll = await readCategories(s.page);
  } finally { await s.close(); }
  return out;
}

/** Stale DOM texts (B-evidence): daily averages after «ماه قبل»; cash summary after «حساب‌های بانکی». */
async function stale() {

  const out = {};
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openPnl(s.page);
    out.before = (await readStats(s.page)).kpis;
    await clickTitle(s.page, 'ماه قبلی');
    await wait(1000);
    out.afterPrevious = (await readStats(s.page)).kpis;
    await tapTab(s.page, 'منابع مالی');
    out.banksAfterPrevious = await readSources(s.page);
  } finally { await s.close(); }
  const t = await boot(advanced(), { clock: CLOCK });
  try {
    await openPnl(t.page);
    await tapTab(t.page, 'منابع مالی');
    out.banks = await readSources(t.page);
    await tapTab(t.page, 'صندوق‌های نقدی');
    out.cashAfterBanks = await readSources(t.page);
    await tapTab(t.page, 'حساب‌های بانکی');
    // B-evidence: React's insertBefore fails on nodes the DOM layers moved; the whole app unmounts (no <main>).
    const alive = await t.page.evaluate(() => !!document.querySelector('main'));
    out.banksAfterCash = alive ? await readSources(t.page) : { crashed: true, errors: t.errors.slice(0, 3) };
  } finally { await t.close(); }
  return out;
}

/** Compare-chart bubble of every bar (tap) and the month sheet. */
async function bubble() {
  const out = {};
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openPnl(s.page);
    for (const [col, bar] of [[0, 0], [0, 1], [1, 0], [1, 1], [2, 0], [2, 1]]) {
      const text = await s.page.evaluate(([c, b]) => {
        const clean = (x) => String(x || '').replace(/\s+/g, ' ').trim();
        const h = [...document.querySelectorAll('main h3')].find((x) => clean(x.innerText) === 'نمودار مقایسه درآمد و هزینه ۳ ماهه');
        const card = h.closest('div.rounded-2xl');
        card.querySelectorAll('div.relative.flex-1')[c].children[0].children[b].click();
        return null;
      }, [col, bar]);
      await wait(500);
      out[`${col}:${bar}`] = await s.page.evaluate(() => {
        const clean = (x) => String(x || '').replace(/\s+/g, ' ').trim();
        const tip = document.querySelector('main div.absolute.top-2.z-50');
        if (!tip) return null;
        return { side: /right-2/.test(tip.className) ? 'right' : 'left', lines: [...tip.children].map((c) => clean(c.innerText)) };
      });
      await s.page.mouse.click(5, 5);
      await wait(400);
    }
    await s.page.evaluate(() => [...document.querySelectorAll('main button')].find((b) => b.querySelector('.lucide-calendar')).click());
    await wait(700);
    out.sheet = await s.page.evaluate(() => {
      const clean = (x) => String(x || '').replace(/\s+/g, ' ').trim();
      const root = [...document.querySelectorAll('div.fixed.inset-0')].pop();
      return {
        title: clean(root.querySelector('h3').innerText), close: clean(root.querySelector('h3').nextElementSibling.innerText),
        year: clean(root.querySelector('span.font-mono').innerText),
        months: [...root.querySelectorAll('div.grid.grid-cols-3 > button')].map((b) => ({ text: clean(b.innerText), active: /bg-emerald-500/.test(b.className) })),
      };
    });
  } finally { await s.close(); }
  return out;
}

(async () => {
  const only = process.argv[2];
  const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
  result._source = 'docs/references/item9/reference-pnl.cjs (real WebView 067 «گزارش هزینه و درآمد» V9 + DOM layers in mobile Chromium, clock 1405/09/19 Tehran; synthetic seeds tools/reference-capture/seeds/reports-advanced.cjs)';
  result.today = '1405/09/19';
  const parts = { months, drills, stale, bubble, invalid };
  for (const [name, part] of Object.entries(parts)) {
    if (only && only !== name) continue;
    result[name] = await part(result[name]);
    console.log(name, JSON.stringify(result[name]).slice(0, 400));
  }
  fs.writeFileSync(OUT, `${JSON.stringify(result, null, 1)}\n`);
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
