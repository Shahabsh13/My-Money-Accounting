#!/usr/bin/env node
/*
 * Item 9-1 reference generator: runs the real WebView page (mobile Chromium, same method as the screenshots) and writes
 * app/src/test/resources/reports/advanced-reports-reference.json for the JVM tests of slice 9-1:
 *   - drillDowns:  «ریز سرفصل» `sq` states (period, totals, rows, daily columns), incl. the B12 fixture (seed `b12`);
 *   - rangePicker: `ul` tap sequences (steps, swap, quick chips, month navigation, grid);
 *   - tooltips:    daily-column bubble of `rq` and `sq` (label, amount, anchor after layer 122/235, dotted line);
 *   - menu:        advanced menu rows and search (`aq` B);
 *   - modes:       which screen opens for a stored `hesabno:reportsMode`;
 *   - simpleRows:  the simple report's breakdown rows of the B12 month (name + amount text), the rows the drill-down comes from.
 * Advanced period filters (B6/B7) are evaluated by periodFilters() with the exact source slices of `tU`, `sU`, `tq` and `mS`
 * cut out of 067-inline.js (no browser needed).
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/reference.cjs [part]
 * Synthetic data only (tools/reference-capture/seeds/reports-advanced.cjs). Nothing here runs in CI.
 */
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const TOOLS = path.resolve(__dirname, '..', '..', '..', 'tools', 'reference-capture');
const REPO = path.resolve(__dirname, '..', '..', '..');
const { boot } = require(path.join(TOOLS, 'lib', 'boot.cjs'));
const { tab, wait } = require(path.join(TOOLS, 'lib', 'actions.cjs'));
const { seedFor, b12Transactions } = require(path.join(TOOLS, 'seeds', 'reports-advanced.cjs'));

const CLOCK = 'Thu 2026-12-10 11:00 AM (UTC+03:30)'; // 1405/09/19
const OUT = path.join(REPO, 'app', 'src', 'test', 'resources', 'reports', 'advanced-reports-reference.json');
const M09 = { periodType: 'monthly', year: '1405', month: '9', activeTab: 'expense', chartMode: 'compare', breakdownView: 'list' };
const M08 = { ...M09, month: '8' };

const tapText = async (page, text, index) => {
  const all = page.getByText(text, { exact: true });
  const n = await all.count();
  await all.nth(index == null ? n - 1 : index).click();
  await wait(900);
};
const stored = (page) => page.evaluate(() => ({
  transactions: JSON.parse(localStorage.getItem('hesabno:transactions') || '[]'),
  accounts: JSON.parse(localStorage.getItem('hesabno:accounts_v5') || '[]'),
}));

/** Header, totals, rows and (when visible) the daily columns of the open drill-down `sq`. */
const readDrill = (page) => page.evaluate(() => {
  const prev = document.querySelector('button[aria-label="دوره قبل"]');
  const label = prev.nextElementSibling.innerText.trim();
  const caption = document.querySelector('main div.pt-1.text-center > span');
  const amount = caption && caption.nextElementSibling ? caption.nextElementSibling.innerText.trim() : null;
  const diffLine = caption && caption.nextElementSibling && caption.nextElementSibling.nextElementSibling
    ? caption.nextElementSibling.nextElementSibling.innerText.replace(/\s+/g, ' ').trim() : null;
  const h2 = [...document.querySelectorAll('main h2')].find((h) => h.innerText.includes('تراکنش‌های «'));
  const card = h2.closest('div.rounded-3xl');
  const count = card.querySelector('span.rounded-full') ? card.querySelector('span.rounded-full').innerText.trim() : null;
  const list = card.querySelector('.divide-y');
  const rows = list ? [...list.children].map((r) => r.innerText.split('\n').map((x) => x.trim()).filter(Boolean)) : [];
  const empty = list ? null : card.innerText.split('\n').pop().trim();
  const row = [...document.querySelectorAll('main div[dir="ltr"]')].find((d) => d.querySelectorAll(':scope > button').length > 0);
  const columns = row ? [...row.querySelectorAll(':scope > button')].map((b) => {
    const bar = [...b.children].find((c) => c.style && c.style.height && !c.classList.contains('absolute'));
    return bar ? bar.style.height : '0';
  }) : null;
  const compare = row ? null : [...document.querySelectorAll('main div.rounded-2xl')].filter((d) => d.style && d.style.height).map((d) => d.style.height);
  const average = [...document.querySelectorAll('main div')].find((d) => d.children.length === 2 && /^میانگین/.test(d.innerText.trim()));
  return {
    label, caption: caption ? caption.innerText.trim() : null, amount, diffLine, count, rows, empty, columns, compare,
    average: average ? average.innerText.replace(/\s+/g, ' ').trim() : null,
  };
});

/** Opens the simple report, taps the breakdown row `name` (first exact match) and reads the drill-down after `steps`. */
async function drill(seed, name, steps = []) {
  const s = await boot(seed, { clock: CLOCK });
  try {
    await tab('گزارش‌ها')(s.page);
    await tapText(s.page, name, 0);
    const out = { open: await readDrill(s.page) };
    for (const [key, step] of steps) {
      await step(s.page);
      out[key] = await readDrill(s.page);
    }
    if (s.errors.length) out.errors = s.errors;
    return out;
  } finally { await s.close(); }
}

const prevPeriod = async (page) => { await page.click('button[aria-label="دوره قبل"]'); await wait(900); };
const nextPeriod = async (page) => { await page.click('button[aria-label="دوره بعد"]'); await wait(900); };
const daily = async (page) => { await tapText(page, 'روزانه'); };
const monthlyChart = async (page) => { await tapText(page, 'ماهانه'); };
const sheet = async (page) => { await page.evaluate(() => document.querySelector('button[aria-label="دوره قبل"]').nextElementSibling.click()); await wait(900); };
const pickType = (label) => async (page) => { await sheet(page); await tapText(page, label); };
const pickerDay = (day) => async (page) => {
  await page.evaluate((d) => {
    const root = document.querySelector('[data-hesabno-range-picker]');
    [...root.querySelectorAll('button')].find((b) => b.className.includes('h-10') && b.innerText.split('\n')[0].trim() === d).click();
  }, day);
  await wait(700);
};
const customRange = (from, to) => async (page) => { await sheet(page); await tapText(page, 'بازه زمانی دلخواه'); await pickerDay(from)(page); await pickerDay(to)(page); };

async function drillDownsA() {
  const out = {};
  out.expenseFood = await drill(seedFor({ state: M09 }), 'خوراک', [['daily', daily], ['previous', prevPeriod], ['next', nextPeriod]]);
  out.incomeSalary = await drill(seedFor({ state: { ...M09, activeTab: 'income' } }), 'حقوق', [['daily', daily]]);
  out.incomeSales = await drill(seedFor({ state: { ...M09, activeTab: 'income' } }), 'فروش');
  out.expenseWeekly = await drill(seedFor({ state: { ...M09, periodType: 'weekly', currentDateStr: '1405/09/19' } }), 'تاکسی اینترنتی', [['daily', daily]]);
  out.expenseYearly = await drill(seedFor({ state: { ...M09, periodType: 'yearly' } }), 'اجاره خانه', [['monthly', monthlyChart], ['previous', prevPeriod]]);
  out.expenseDailyType = await drill(seedFor({ state: M09 }), 'خوراک', [['daily', pickType('روزانه')], ['previous', prevPeriod]]);
  out.expenseCustom = await drill(seedFor({ state: M09 }), 'خوراک', [['custom', customRange('۱۵', '۳')]]);
  out.invalidAmount = await drill(seedFor({ state: M09, invalidAmount: true }), 'خوراک');
  return out;
}

async function drillDownsB() {
  const out = {};
  const b12 = seedFor({ state: M08, extra: { 'hesabno:transactions': JSON.stringify(b12Transactions()) } });
  const b12Income = seedFor({ state: { ...M08, activeTab: 'income' }, extra: { 'hesabno:transactions': JSON.stringify(b12Transactions()) } });
  out.b12IncomeBank = await drill(b12Income, 'ملت');
  out.b12ExpenseDestination = await drill(b12, 'پارکینگ');
  out.b12ExpenseOther = await drill(b12, 'سایر هزینه‌ها');
  out.b12ExpenseBankFee = await drill(b12, 'کارمزد بانکی');
  out.b12ExpenseFeeAccount = await drill(b12, 'هزینه کارمزد و بهره');
  out.b12ExpenseFood = await drill(b12, 'خوراک');
  return out;
}

/** The simple report rows (name + amount) of a seed, i.e. the rows a drill-down is opened from. */
async function simpleRows() {
  const out = {};
  for (const [key, side] of [['b12Expense', 'expense'], ['b12Income', 'income']]) {
    const s = await boot(seedFor({ state: { ...M08, activeTab: side }, extra: { 'hesabno:transactions': JSON.stringify(b12Transactions()) } }), { clock: CLOCK });
    try {
      await tab('گزارش‌ها')(s.page);
      out[key] = await s.page.evaluate(() => {
        const h = [...document.querySelectorAll('main h2, main h3')].find((x) => /پولم/.test(x.innerText));
        const card = h.closest('div.rounded-3xl') || h.parentElement.parentElement;
        return card.innerText.split('\n').map((x) => x.trim()).filter(Boolean);
      });
      out.b12Stored = await stored(s.page);
    } finally { await s.close(); }
  }
  return out;
}

const readPicker = (page) => page.evaluate(() => {
  const root = document.querySelector('[data-hesabno-range-picker]');
  if (!root) return { open: false };
  const h2 = root.querySelector('h2').innerText.trim();
  const cards = [...root.querySelectorAll('.grid-cols-2 > button')].map((b) => b.innerText.split('\n').map((x) => x.trim()).filter(Boolean));
  const year = root.querySelector('[data-hesabno-range-year]').innerText.trim();
  const month = root.querySelector('span.min-w-\\[75px\\]').innerText.trim();
  const grid = root.querySelectorAll('.grid-cols-7')[1];
  const cells = [...grid.children].map((c) => {
    if (c.tagName !== 'BUTTON') return null;
    const k = c.className;
    const state = k.includes('bg-purple-600') ? 'start' : k.includes('bg-blue-600') ? 'end' : k.includes('bg-purple-500/20') ? 'inRange'
      : k.includes('border-emerald-500/60') ? 'today' : k.includes('text-rose-400') ? 'friday' : 'plain';
    return [c.innerText.split('\n')[0].trim(), state];
  });
  return { open: true, step: h2, cards, year, month, leadingBlanks: cells.findIndex((c) => c !== null), cells: cells.filter(Boolean) };
});

const readPeriodLabel = (page) => page.evaluate(() => document.querySelector('button[aria-label="دوره قبل"]')
  ? document.querySelector('button[aria-label="دوره قبل"]').nextElementSibling.innerText.trim()
  : [...document.querySelectorAll('main button')].map((b) => b.innerText.trim()).find((t) => t.includes(' تا ')) || null);

async function rangePicker() {
  const sequences = {
    endAfterStart: [['day', '۵'], ['day', '۱۵']],
    endBeforeStart: [['day', '۱۵'], ['day', '۳']],
    startAfterEnd: [['day', '۲۰'], ['day', '۲۵']],
    startAfterEndConfirm: [['day', '۲۵'], ['confirm']],
    cards: [['card', 1], ['prev'], ['card', 0], ['day', '۲'], ['day', '۴']],
    monthNavigation: [['prev'], ['prev'], ['next'], ['day', '۱۰'], ['next'], ['day', '۲']],
    chipToday: [['chip', 'امروز'], ['confirm']],
    chipMonth: [['chip', 'از اول ماه جاری'], ['confirm']],
    chipYear: [['chip', 'از اول امسال'], ['confirm']],
    cancel: [['day', '۸'], ['cancel']],
    yearBoundary: [['prev'], ['prev'], ['prev'], ['prev'], ['prev'], ['prev'], ['prev'], ['prev'], ['prev'], ['day', '۲۸'], ['next'], ['next'], ['day', '۱']],
  };
  const out = {};
  for (const [name, seq] of Object.entries(sequences)) {
    const s = await boot(seedFor({ state: M09 }), { clock: CLOCK });
    try {
      await tab('گزارش‌ها')(s.page);
      await sheet(s.page);
      await tapText(s.page, 'بازه زمانی دلخواه');
      const states = [{ action: ['open'], picker: await readPicker(s.page) }];
      for (const action of seq) {
        const [kind, arg] = action;
        if (process.env.DEBUG) console.error(name, action);
        if (kind === 'day') await pickerDay(arg)(s.page);
        else if (kind === 'card') await s.page.evaluate((i) => document.querySelectorAll('[data-hesabno-range-picker] .grid-cols-2 > button')[i].click(), arg);
        else if (kind === 'prev') await s.page.click('[data-hesabno-range-picker] button[title="ماه قبل"]');
        else if (kind === 'next') await s.page.click('[data-hesabno-range-picker] button[title="ماه بعد"]');
        else if (kind === 'chip') await s.page.evaluate((t) => [...document.querySelectorAll('[data-hesabno-range-picker] button')].find((b) => b.innerText.trim() === t).click(), arg);
        else if (kind === 'confirm') await s.page.evaluate(() => [...document.querySelectorAll('[data-hesabno-range-picker] button')].find((b) => b.innerText.includes('تأیید و اعمال بازه')).click());
        else if (kind === 'cancel') await s.page.evaluate(() => [...document.querySelectorAll('[data-hesabno-range-picker] button')].find((b) => b.innerText.trim() === 'انصراف').click());
        await wait(600);
        states.push({ action, picker: await readPicker(s.page), periodLabel: await readPeriodLabel(s.page) });
      }
      out[name] = states;
    } finally { await s.close(); }
  }
  return out;
}

const readTooltip = (page) => page.evaluate(() => {
  const row = [...document.querySelectorAll('main div[dir="ltr"]')].find((d) => d.querySelectorAll(':scope > button').length > 0);
  const buttons = [...row.querySelectorAll(':scope > button')];
  const index = buttons.findIndex((b) => b.querySelector('div.whitespace-nowrap'));
  if (index < 0) return null;
  const bubble = buttons[index].querySelector('div.whitespace-nowrap');
  const line = buttons[index].querySelector('div.border-dotted');
  const text = bubble.innerText.split('\n').map((x) => x.trim()).filter(Boolean);
  return {
    index, columns: buttons.length, text,
    position: bubble.getAttribute('data-hesabno-daily-tooltip-position'),
    inline: { bottom: bubble.style.bottom, left: bubble.style.left, right: bubble.style.right, transform: bubble.style.transform },
    computed: (() => { const c = getComputedStyle(bubble); return { left: c.left, right: c.right, transform: c.transform }; })(),
    line: { bottom: line.style.bottom, height: line.style.height },
  };
});

async function tooltips() {
  const out = {};
  const cases = [
    ['expense', { ...M09, chartMode: 'daily' }, null, [0, 1, 2, 9, 10, 15, 19, 20, 28, 29]],
    ['income', { ...M09, chartMode: 'daily', activeTab: 'income' }, null, [0, 15, 29]],
    ['weekly', { ...M09, chartMode: 'daily', periodType: 'weekly', currentDateStr: '1405/09/19' }, null, [0, 2, 3, 4, 5, 6]],
    ['yearly', { ...M09, chartMode: 'daily', periodType: 'yearly' }, null, [0, 3, 4, 8, 11]],
    ['drillFood', M09, 'خوراک', [0, 2, 11, 29]],
  ];
  for (const [name, state, drillName, indexes] of cases) {
    const s = await boot(seedFor({ state }), { clock: CLOCK });
    try {
      await tab('گزارش‌ها')(s.page);
      if (drillName) { await tapText(s.page, drillName, 0); await daily(s.page); }
      out[name] = [];
      for (const i of indexes) {
        await s.page.evaluate((k) => {
          const row = [...document.querySelectorAll('main div[dir="ltr"]')].find((d) => d.querySelectorAll(':scope > button').length > 0);
          row.querySelectorAll(':scope > button')[k].click();
        }, i);
        await wait(500);
        out[name].push(await readTooltip(s.page));
      }
      // second tap on the same column closes the bubble
      await s.page.evaluate((k) => {
        const row = [...document.querySelectorAll('main div[dir="ltr"]')].find((d) => d.querySelectorAll(':scope > button').length > 0);
        row.querySelectorAll(':scope > button')[k].click();
      }, indexes[indexes.length - 1]);
      await wait(500);
      out[`${name}Closed`] = await readTooltip(s.page);
    } finally { await s.close(); }
  }
  return out;
}

async function menu() {
  const s = await boot(seedFor({ mode: 'advanced' }), { clock: CLOCK });
  const out = {};
  try {
    await tab('گزارش‌ها')(s.page);
    const read = () => s.page.evaluate(() => {
      const list = document.querySelector('main div.divide-y');
      return [...list.children].map((r) => r.innerText.split('\n').map((x) => x.trim()).filter(Boolean));
    });
    out.searchBoxDisplay = await s.page.evaluate(() => getComputedStyle(document.querySelector('main input[placeholder="جستجو"]').closest('.relative')).display);
    out[''] = await read();
    for (const q of ['گزارش', 'خانواده', 'تراز', 'دفتر', 'مراکز', ' ', 'گزارش ', 'xyz']) {
      // the box is hidden by style 070 in advanced mode, so the value is typed through React's input event
      await s.page.evaluate((v) => {
        const input = document.querySelector('main input[placeholder="جستجو"]');
        Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(input, v);
        input.dispatchEvent(new Event('input', { bubbles: true }));
      }, q);
      await wait(400);
      out[q] = await read();
    }
  } finally { await s.close(); }
  return out;
}

async function modes() {
  const out = {};
  for (const raw of [null, '', 'simple', 'advanced', 'foo']) {
    const extra = raw == null ? {} : { 'hesabno:reportsMode': raw };
    const seed = seedFor({ state: M09, extra });
    if (raw == null) delete seed['hesabno:reportsMode'];
    const s = await boot(seed, { clock: CLOCK });
    try {
      await tab('گزارش‌ها')(s.page);
      out[String(raw)] = await s.page.evaluate(() => {
        const toggles = [...document.querySelectorAll('main button')].filter((b) => ['ساده', 'پیشرفته'].includes(b.innerText.trim()));
        return {
          active: toggles.filter((b) => b.className.includes('bg-amber-400')).map((b) => b.innerText.trim()),
          menu: !!document.querySelector('main input[placeholder="جستجو"]'),
          simple: !!document.querySelector('button[aria-label="دوره قبل"]'),
          storedAfterOpen: localStorage.getItem('hesabno:reportsMode'),
        };
      });
    } finally { await s.close(); }
  }
  return out;
}

/** Cuts `from` … `to` (inclusive) out of 067 and checks it is unique. */
function slice(src, from, to) {
  const i = src.indexOf(from);
  if (i < 0 || src.indexOf(from, i + 1) >= 0 && from.length < 40) throw new Error(`slice start not unique: ${from}`);
  const j = src.indexOf(to, i);
  if (j < 0) throw new Error(`slice end missing: ${to}`);
  return src.slice(i, j + to.length);
}

function periodFilters() {
  const src = fs.readFileSync(path.join(REPO, 'app', 'src', 'main', 'assets', 'src', 'scripts', '067-inline.js'), 'utf8');
  // The real core helpers of 067 (te, St, ci/us, f9, rn), cut out of the bundle and evaluated together.
  const def = (start, end) => slice(src, start, end).slice(0, -end.length);
  const core = ['var ' + def('te=t=>{if(t==null)', ',St='), 'var ' + def('St=t=>t==null?', ',uk='), 'var ' + def('ci=["فروردین"', ',u9='),
    'var ' + def('us=t=>{const s=typeof t', ',f9='), 'var ' + def('f9=t=>{const s=[-61', ',rn='), 'var ' + def('rn=(t,s)=>s>=1', ',x9=')].join(';\n');
  const helpers = {};
  vm.runInNewContext(`${core};this.te=te;this.St=St;this.us=us;this.rn=rn;`, helpers);
  // tU (balances), sU (React family/projects) and tq (trial balance) share the same chip set; mS (statement) has its own.
  const bodies = {
    balances: [slice(src, 'X=M.useMemo(()=>{const F=St(x)', 'label:"تمام تراکنش‌ها"}},[f,y,k,x])'), 'x', 'f', 'y', 'k'],
    familyReact: [slice(src, 'E=M.useMemo(()=>{const ne=St(N)', 'label:"تمام تراکنش‌ها"}},[y,T,I,N])'), 'N', 'y', 'T', 'I'],
    trialBalance: [slice(src, 're=M.useMemo(()=>{const ie=St(z)', 'label:"تمام اسناد مالی"}},[T,X,ee,z])'), 'z', 'T', 'X', 'ee'],
    statement: [slice(src, 'R=M.useMemo(()=>{const O=St(K)', 'label:"همه زمان‌ها"}},[Q,ae,ne,K])'), 'K', 'Q', 'ae', 'ne'],
  };
  const todays = ['1405/09/03', '1405/09/19', '1405/09/30', '1405/12/29', '1406/01/02', '1403/12/30'];
  const kinds = ['all', 'today', 'week', 'month', 'quarter', 'year', 'custom', 'bogus'];
  const out = { todays, kinds, custom: { start: '1405/09/05', end: '1405/۰۹/۱۵' }, reports: {} };
  for (const [name, [body, today, kind, from, to]] of Object.entries(bodies)) {
    const memo = body.slice(body.indexOf('M.useMemo(') + 'M.useMemo('.length, body.lastIndexOf(',['));
    const fn = vm.runInNewContext(`(function(${today},${kind},${from},${to}){return (${memo})();})`, helpers);
    out.reports[name] = {};
    for (const t of todays) {
      out.reports[name][t] = {};
      for (const k of kinds) out.reports[name][t][k] = fn(t, k, out.custom.start, out.custom.end);
    }
  }
  // tq chip labels (B6): the year chip is the constant «سال ۱۴۰۵».
  out.trialChips = JSON.parse(vm.runInNewContext(`JSON.stringify(${slice(src, '[{id:"all",label:"تمام اسناد"},{id:"today"', '{id:"custom",label:"بازه دستی"}]')})`, helpers));
  return out;
}

(async () => {
  const only = process.argv[2];
  const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
  result._source = 'docs/references/item9/reference.cjs (real WebView 067 in mobile Chromium, clock 2026-12-10 11:00 Tehran = 1405/09/19; synthetic seeds tools/reference-capture/seeds/reports-advanced.cjs)';
  result.today = '1405/09/19';
  const parts = { periodFilters, menu, modes, tooltips, rangePicker, simpleRows, drillDownsA, drillDownsB };
  if (!only || only === 'stored') {
    const s = await boot(seedFor({ state: M09 }), { clock: CLOCK });
    try { result.stored = await stored(s.page); } finally { await s.close(); }
    const t = await boot(seedFor({ state: M09, invalidAmount: true }), { clock: CLOCK });
    try { result.storedInvalid = (await stored(t.page)).transactions.filter((x) => x.id === 109); } finally { await t.close(); }
  }
  for (const [name, part] of Object.entries(parts)) {
    if (only && only !== name) continue;
    if (name.startsWith('drillDowns')) result.drillDowns = { ...(result.drillDowns || {}), ...(await part()) };
    else result[name] = await part();
    console.log(name, JSON.stringify(result[name] || result.drillDowns).slice(0, 400));
  }
  fs.writeFileSync(OUT, `${JSON.stringify(result, null, 1)}\n`);
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
