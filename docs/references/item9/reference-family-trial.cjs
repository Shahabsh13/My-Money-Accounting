#!/usr/bin/env node
/*
 * Item 9-6 reference generator: «اعضای خانواده و پروژه‌ها» (the visible script-109 overlay `#hesabno-family-project-report`, owner
 * decision 3) and «ترازنامه آزمایشی استاندارد» (`tq` in 067-inline.js) in the real WebView page (mobile Chromium, same method as
 * the screenshots, clock 1405/09/19). Writes app/src/test/resources/reports/family-trial-reference.json for the JVM tests of 9-6:
 *   - family: both tabs (title, KPIs, badge, chart rows with bar widths, list rows) and «جزئیات «X»» of every name (count, KPIs, rows);
 *   - trial: the main table in 2 and 4 columns for every period chip (all/today/week/month/year), imbalance line, totals, «بدون صفر»
 *     and a search, each group modal (rows, child rows after expanding, footer) and the «ریز صورتحساب X» overlay of some accounts;
 *   - b36: the trial persons row with a person sub-account (seed variant, evidence for the double count).
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/reference-family-trial.cjs [part]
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

const OUT = path.join(REPO, 'app', 'src', 'test', 'resources', 'reports', 'family-trial-reference.json');
const advanced = () => seedFor({ mode: 'advanced' });

/**
 * B36 seed: a person parent «همکاران» with the sub-account «مهدی» and one 400,000 transfer from «ملت» to «مهدی». Exported so the
 * JVM test can rebuild the same documents/accounts.
 */
const B36_ACCOUNTS = [
  { id: 44, name: 'همکاران', group: 'person', active: true, parentId: null, code: '1310' },
  { id: 45, name: 'مهدی', group: 'person', active: true, parentId: 44, code: '1311' },
];
const B36_DOCS = [{ id: 301, documentNumber: 301, type: 'transfer', title: 'قرض به مهدی', amount: 400000, date: '1405/09/14', account: 'ملت', destinationAccount: 'مهدی' }];
const b36Seed = () => {
  const seed = advanced();
  const accounts = JSON.stringify([...JSON.parse(seed['hesabno:accounts_v5']), ...B36_ACCOUNTS]);
  return { ...seed, 'hesabno:accounts_v5': accounts, 'hesabno:accounts': accounts, 'hesabno:transactions': JSON.stringify([...JSON.parse(seed['hesabno:transactions']), ...B36_DOCS]) };
};

async function openReport(page, title) {
  await tab('گزارش‌ها')(page);
  await page.evaluate((t) => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === t).click(), title);
  await wait(1500);
}

// ── family & projects (109) ──
const readFamily = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const root = document.getElementById('hesabno-family-project-report');
  const q = (s) => root.querySelector(s);
  const kpis = [...root.querySelectorAll('.hfr-kpi')].map((k) => ({ tone: k.dataset.tone, label: clean(k.querySelector('span').innerText), value: clean(k.querySelector('strong').innerText) }));
  const chart = [...root.querySelectorAll('.hfr-chart-row')].map((r) => ({
    name: clean(r.querySelector('.hfr-chart-label span').innerText), value: clean(r.querySelector('.hfr-chart-label strong').innerText),
    total: r.querySelector('.hfr-chart-total').style.width, income: r.querySelector('.hfr-bar-income').style.width, expense: r.querySelector('.hfr-bar-expense').style.width,
  }));
  const items = [...root.querySelectorAll('.hfr-item')].map((b) => ({
    name: clean(b.querySelector('strong').innerText), count: clean(b.querySelector('small').innerText), icon: clean(b.querySelector('.hfr-icon').innerText),
    income: clean(b.querySelector('.hfr-income').innerText), expense: clean(b.querySelector('.hfr-expense').innerText),
  }));
  const detail = q('.hfr-detail') ? {
    title: clean(q('.hfr-detail h2').innerText), count: clean(q('.hfr-detail-count').innerText),
    kpis: [...root.querySelectorAll('.hfr-detail-kpis > div')].map((k) => ({ tone: k.dataset.tone, label: clean(k.querySelector('small').innerText), value: clean(k.querySelector('strong').innerText) })),
    rows: [...root.querySelectorAll('.hfr-row')].map((r) => ({ line: clean(r.querySelector('span').innerText), amount: clean(r.querySelector('strong').innerText) })),
    empty: q('.hfr-detail .hfr-empty') ? clean(q('.hfr-detail .hfr-empty').innerText) : null,
  } : null;
  return {
    title: clean(q('h1').innerText), sub: clean(q('.hfr-sub').innerText),
    tabs: [...root.querySelectorAll('.hfr-tab')].map((t) => ({ label: clean(t.innerText), active: t.dataset.active })),
    overviewTitle: clean(q('.hfr-overview-head strong').innerText), badge: clean(q('.hfr-overview-badge').innerText),
    kpis, chart, chartEmpty: q('.hfr-chart-empty') ? clean(q('.hfr-chart-empty').innerText) : null,
    listTitle: clean(q('.hfr-title span').innerText), listCount: clean(q('.hfr-count').innerText), items,
    listEmpty: q('.hfr-list .hfr-empty') ? clean(q('.hfr-list .hfr-empty').innerText) : null, detail,
  };
});

async function family() {
  const out = {};
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openReport(s.page, 'اعضای خانواده و پروژه‌ها');
    for (const type of ['project', 'family']) {
      await s.page.evaluate((t) => document.querySelector(`#hesabno-family-project-report [data-hfr-type="${t}"]`).click(), type);
      await wait(500);
      const view = await readFamily(s.page);
      view.details = {};
      for (const item of view.items) {
        await s.page.evaluate((n) => [...document.querySelectorAll('#hesabno-family-project-report .hfr-item')].find((b) => b.dataset.hfrName === n).click(), item.name);
        await wait(500);
        view.details[item.name] = (await readFamily(s.page)).detail;
      }
      out[type] = view;
    }
  } finally { await s.close(); }
  return out;
}

// ── trial balance (tq) ──
const readTrial = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const h1 = [...document.querySelectorAll('main h1')].find((h) => clean(h.textContent) === 'ترازنامه آزمایشی');
  const card = h1.closest('div.rounded-2xl');
  const root = card.parentElement;
  const table = root.querySelector('table');
  const head = [...table.querySelectorAll('thead th')].map((t) => clean(t.innerText));
  const rows = [...table.querySelectorAll('tbody tr')].map((r) => [...r.children].map((c) => clean(c.innerText)));
  const foot = [...table.querySelectorAll('tfoot td')].map((c) => clean(c.innerText));
  const line = card.lastElementChild;
  return {
    chip: clean(card.querySelector('button span.truncate').innerText),
    status: clean(line.firstElementChild.innerText), total: clean(line.lastElementChild.innerText), head, rows, foot,
  };
});
const readModal = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const box = [...document.querySelectorAll('div.fixed.inset-0')].map((d) => d.querySelector('h3')).filter((h) => h && clean(h.innerText).startsWith('ترازنامه '))[0].closest('div.rounded-3xl');
  const table = box.querySelector('table');
  return {
    title: clean(box.querySelector('h3').innerText), sub: clean(box.querySelector('h3').nextElementSibling.innerText),
    head: [...table.querySelectorAll('thead th')].map((t) => clean(t.innerText)),
    rows: [...table.querySelectorAll('tbody tr')].map((r) => [...r.children].map((c) => clean(c.innerText))),
    foot: clean(box.lastElementChild.innerText),
  };
});
const readStatementOverlay = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const h = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((x) => clean(x.innerText).startsWith('ریز صورتحساب'));
  if (!h) return null;
  const box = h.closest('div.rounded-3xl');
  const list = box.children[1];
  return {
    title: clean(h.innerText), sub: clean(h.nextElementSibling.innerText),
    rows: [...list.children].filter((r) => r.classList.contains('border')).map((r) => ({
      badges: [...r.querySelectorAll('span.rounded')].map((x) => clean(x.innerText)), title: clean(r.querySelector('span.font-bold.truncate').innerText),
      line: clean(r.querySelector('p').innerText), amount: clean(r.lastElementChild.innerText),
      tone: (r.lastElementChild.querySelector('span').className.match(/text-(rose|emerald|amber|stone)-\d+/) || [''])[0],
    })),
    empty: clean((list.querySelector('div.p-6') || {}).innerText) || null,
  };
});
const clickRow = (page, name, scope) => page.evaluate(([n, sc]) => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  let rows;
  if (sc === 'modal') {
    const box = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((h) => clean(h.innerText).startsWith('ترازنامه ')).closest('div.rounded-3xl');
    rows = [...box.querySelectorAll('tbody tr')];
  } else rows = [...document.querySelectorAll('main table tbody tr')];
  const row = rows.find((r) => r.children[0] && r.children[0].querySelector('span.font-bold, span.font-medium') && clean(r.children[0].querySelector('span.font-bold, span.font-medium').innerText) === n);
  if (!row) throw new Error(`no row ${n}`);
  row.click();
}, [name, scope]);
const closeModal = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const h = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((x) => clean(x.innerText).startsWith('ترازنامه '));
  h.closest('div.rounded-3xl').querySelector('button.rounded-full').click();
});
const closeOverlay = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const h = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((x) => clean(x.innerText).startsWith('ریز صورتحساب'));
  h.closest('div.rounded-3xl').querySelector('button.rounded-full').click();
});
const setPeriod = async (page, label) => {
  await page.evaluate(() => document.querySelector('button[title="انتخاب بازه زمانی گزارش"]').click());
  await wait(500);
  await page.evaluate((l) => [...document.querySelectorAll('div.fixed.inset-0 div.grid button')].find((b) => b.innerText.trim() === l).click(), label);
  await wait(700);
};
const columns = async (page, label) => {
  await page.evaluate((l) => [...document.querySelectorAll('main button')].find((b) => b.innerText.trim() === l).click(), label);
  await wait(500);
};
const typeSearch = async (page, text, scope) => {
  const input = scope === 'modal' ? page.locator('div.fixed.inset-0 input[placeholder="جستجو"]').last() : page.locator('main input[placeholder="جستجو"]').first();
  await input.fill(text);
  await wait(500);
};

async function trial() {
  const out = { periods: {}, modals: {}, overlays: {}, filters: {} };
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openReport(s.page, 'ترازنامه آزمایشی استاندارد');
    out.periods['all|2'] = await readTrial(s.page);
    await columns(s.page, '۴ ستونه');
    out.periods['all|4'] = await readTrial(s.page);
    out.chips = await s.page.evaluate(async () => {
      document.querySelector('button[title="انتخاب بازه زمانی گزارش"]').click();
      await new Promise((r) => setTimeout(r, 500));
      const list = [...document.querySelectorAll('div.fixed.inset-0 div.grid button')].map((b) => b.innerText.trim());
      const h = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((x) => x.innerText.trim() === 'فیلتر بازه زمانی');
      h.parentElement.parentElement.querySelector('button').click();
      return list;
    });
    await wait(400);
    for (const [key, label] of [['today', 'امروز'], ['week', 'این هفته'], ['month', 'این ماه'], ['year', 'سال ۱۴۰۵'], ['all', 'تمام اسناد']]) {
      await setPeriod(s.page, label);
      out.periods[`${key}|4`] = await readTrial(s.page);
    }
    await columns(s.page, '۲ ستونه');
    // modals of every group that has rows
    const groups = out.periods['all|2'].rows.map((r) => r[0]);
    for (const g of groups) {
      await clickRow(s.page, g, 'main');
      await wait(600);
      const opened = await s.page.evaluate(() => !![...document.querySelectorAll('div.fixed.inset-0 h3')].find((x) => x.innerText.trim().startsWith('ترازنامه ')));
      if (!opened) { out.modals[g] = null; continue; }
      const modal = await readModal(s.page);
      // expand each parent that has children (the open set holds one at a time)
      modal.expanded = {};
      const parents = await s.page.evaluate(() => {
        const clean = (x) => String(x || '').replace(/\s+/g, ' ').trim();
        const box = [...document.querySelectorAll('div.fixed.inset-0 h3')].find((h) => clean(h.innerText).startsWith('ترازنامه ')).closest('div.rounded-3xl');
        return [...box.querySelectorAll('tbody tr')].filter((r) => r.querySelector('span.rounded-full')).map((r) => clean(r.querySelector('span.font-bold').innerText));
      });
      for (const p of parents) {
        await clickRow(s.page, p, 'modal');
        await wait(400);
        modal.expanded[p] = (await readModal(s.page)).rows;
        await clickRow(s.page, p, 'modal');
        await wait(300);
      }
      await columns(s.page, '۴ ستونه').catch(() => {});
      modal.four = await readModal(s.page);
      await columns(s.page, '۲ ستونه').catch(() => {});
      out.modals[g] = modal;
      await closeModal(s.page);
      await wait(400);
    }
    // statement overlays: persons → رضا, expenses → اجاره خانه, banks → ملت
    for (const [g, account] of [['اشخاص', 'رضا'], ['هزینه‌ها', 'اجاره خانه'], ['بانک‌ها', 'ملت'], ['صندوق‌ها', 'صندوق']]) {
      await clickRow(s.page, g, 'main');
      await wait(600);
      await clickRow(s.page, account, 'modal');
      await wait(600);
      out.overlays[account] = await readStatementOverlay(s.page);
      await closeOverlay(s.page);
      await wait(300);
      await closeModal(s.page);
      await wait(400);
    }
    // filters on the main table
    await typeSearch(s.page, 'ملت', 'main');
    out.filters.search = (await readTrial(s.page)).rows;
    await typeSearch(s.page, '', 'main');
    await s.page.evaluate(() => [...document.querySelectorAll('main button')].find((b) => b.innerText.trim() === 'بدون صفر').click());
    await wait(500);
    out.filters.noZero = (await readTrial(s.page)).rows;
  } finally { await s.close(); }
  return out;
}

async function b36() {
  const s = await boot(b36Seed(), { clock: CLOCK });
  try {
    await openReport(s.page, 'ترازنامه آزمایشی استاندارد');
    await columns(s.page, '۴ ستونه');
    const main = await readTrial(s.page);
    await clickRow(s.page, 'اشخاص', 'main');
    await wait(600);
    const modal = await readModal(s.page);
    return { accounts: B36_ACCOUNTS, documents: B36_DOCS, main, modal };
  } finally { await s.close(); }
}

/** Project and family-member names the seed stored (the 9-1 fixture holds only transactions and accounts). */
async function stored() {
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    return await s.page.evaluate(() => ({
      projects: JSON.parse(localStorage.getItem('hesabno:projects') || '[]'),
      familyMembers: JSON.parse(localStorage.getItem('hesabno:familyMembers') || '[]'),
    }));
  } finally { await s.close(); }
}

if (require.main === module) {
  (async () => {
    const only = process.argv[2];
    const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
    result._source = 'docs/references/item9/reference-family-trial.cjs (real WebView: script 109 overlay + 067 tq in mobile Chromium, clock 1405/09/19 Tehran; synthetic seeds tools/reference-capture/seeds/reports-advanced.cjs)';
    result.today = '1405/09/19';
    const parts = { family, trial, b36, stored };
    for (const [name, fn] of Object.entries(parts)) {
      if (only && only !== name) continue;
      result[name] = await fn();
      console.log(name, 'ok');
    }
    fs.writeFileSync(OUT, `${JSON.stringify(result, null, 1)}\n`);
  })().catch((e) => { console.error(e); process.exit(1); });
}

module.exports = { B36_ACCOUNTS, B36_DOCS };
