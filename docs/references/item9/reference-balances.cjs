#!/usr/bin/env node
/*
 * Item 9-5 reference generator: «گزارش مانده و دارایی‌ها» (`tU` in 067-inline.js + DOM layers 168/170/171) and «گزارش صورتحساب و
 * گردش» (`mS` + layers 156/173/175/188) in the real WebView page (mobile Chromium, same method as the screenshots, clock
 * 1405/09/19). Writes app/src/test/resources/reports/balances-statement-reference.json for the JVM tests of slice 9-5:
 *   - balances: the nine group cards for each period of the period sheet (all/today/week/month/year), each group's account list
 *     (header total and count, parents with code/amount, children after expanding), and the account statement overlay of some
 *     accounts (final balance, rows with title, date line, amount and badges);
 *   - statement: the empty state, then «کل …» quick groups and accounts chosen in the picker for several periods (header
 *     balance + nature, rows: date, signed amount, running balance + nature, counterparty icon/name, badges, notes; opening row).
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/reference-balances.cjs [part]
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

const OUT = path.join(REPO, 'app', 'src', 'test', 'resources', 'reports', 'balances-statement-reference.json');
const advanced = () => seedFor({ mode: 'advanced' });

async function openReport(page, title) {
  await tab('گزارش‌ها')(page);
  await page.evaluate((t) => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === t).click(), title);
  await wait(1500);
}
const clickText = (page, text, scope = 'main, div.fixed') => page.evaluate(([t, s]) => {
  const clean = (x) => String(x || '').replace(/\s+/g, ' ').trim();
  const all = [...document.querySelectorAll(`${s.split(',').map((x) => `${x.trim()} *`).join(',')}`)].filter((e) => clean(e.innerText) === t && e.offsetParent !== null);
  const el = all.pop();
  if (!el) throw new Error(`no element ${t}`);
  (el.closest('button,[class*="cursor-pointer"]') || el).click();
}, [text, scope]);

// ── balances (tU) ──
const readCards = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = [...document.querySelectorAll('main')].find((m) => [...m.querySelectorAll('h1')].some((h) => clean(h.textContent) === 'گزارش مانده ها'));
  const cards = [...main.querySelectorAll('div.px-4.space-y-2\\.5 > div')].map((c) => {
    const p = c.lastElementChild.querySelector('p');
    return { title: clean(c.querySelector('h3').innerText), code: clean(c.querySelector('h3').nextElementSibling.innerText), amount: clean(p.innerText), color: (p.className.match(/text-(rose|emerald|sky|stone|amber|purple|orange|teal)-\d+/) || [''])[0] };
  });
  const period = [...document.querySelectorAll('div.fixed.bottom-0 span')].map((s) => clean(s.innerText));
  return { cards, period };
});
const readDrill = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const main = [...document.querySelectorAll('main')].find((m) => [...m.querySelectorAll('h1')].some((h) => clean(h.textContent).startsWith('گزارش مانده ها')));
  const h1 = main.querySelector('h1');
  const label = [...main.querySelectorAll('span')].find((s) => clean(s.textContent) === 'مانده کل سرفصل:');
  const list = main.querySelector('div.px-4 > div.rounded-3xl');
  const rows = [...list.children].filter((r) => r.querySelector('h4')).map((r) => {
    const head = r.firstElementChild;
    const kids = r.children[1] ? [...r.children[1].children].filter((k) => k.querySelector('span.font-mono, span')).map((k) => ({ text: clean(k.innerText) })) : [];
    return { name: clean(r.querySelector('h4').innerText), code: clean(r.querySelector('h4').previousElementSibling.innerText), sub: clean((head.querySelector('span.block') || {}).innerText), amount: clean(head.lastElementChild.innerText), children: kids };
  });
  return {
    title: clean(h1.innerText), code: clean(h1.parentElement.querySelector('p').innerText),
    total: clean(label.parentElement.querySelector('p').innerText), count: clean(label.parentElement.nextElementSibling.innerText),
    rows, empty: rows.length ? null : clean(list.innerText),
  };
});
const readOverlay = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const root = [...document.querySelectorAll('div.fixed.inset-0')].pop();
  const head = root.querySelector('h3');
  const bal = [...root.querySelectorAll('span')].find((s) => clean(s.textContent) === 'مانده نهایی این حساب:');
  const list = root.querySelector('div.overflow-y-auto');
  const rows = [...list.children].filter((r) => r.classList.contains('border')).map((r) => ({
    title: clean(r.querySelector('span.font-bold').innerText),
    badges: [...r.querySelectorAll('span.rounded')].map((s) => clean(s.innerText)).filter((t) => t && !/^\d|^[۰-۹]/.test(t)),
    line: clean(r.firstElementChild.children[1].innerText),
    amount: clean(r.lastElementChild.innerText),
    color: (r.lastElementChild.querySelector('span').className.match(/text-(rose|emerald|amber|stone)-\d+/) || [''])[0],
    party: (r.querySelector('[data-hesabno-counterparty-account]') || { dataset: {} }).dataset.hesabnoCounterpartyAccount || null,
  }));
  return { name: clean(head.innerText), sub: clean(head.closest('div.text-right').querySelector('p').innerText), balance: clean(bal.nextElementSibling.innerText), rows, empty: rows.length ? null : clean(list.innerText) };
});

async function balances() {
  const out = { periods: {}, drills: {}, overlays: {} };
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openReport(s.page, 'گزارش مانده و دارایی‌ها');
    out.periods.all = await readCards(s.page);
    for (const [key, label] of [['today', 'امروز'], ['week', 'این هفته'], ['month', 'این ماه'], ['year', 'امسال'], ['all2', 'تمام تراکنش ها']]) {
      await s.page.evaluate(() => document.querySelector('div.fixed.bottom-0 div.cursor-pointer').click());
      await wait(500);
      await clickText(s.page, label, 'div.fixed');
      await wait(700);
      out.periods[key] = await readCards(s.page);
    }
    const titles = out.periods.all.cards.map((c) => c.title);
    for (const title of titles) {
      await s.page.evaluate((t) => [...document.querySelectorAll('main div.px-4.space-y-2\\.5 > div')].find((c) => c.querySelector('h3').textContent.trim() === t).click(), title);
      await wait(800);
      // expand every parent that has children (one at a time; the open set holds only the last one).
      const drill = await readDrill(s.page);
      for (let i = 0; i < drill.rows.length; i += 1) {
        if (!drill.rows[i].sub) continue;
        await s.page.evaluate((idx) => {
          const main = document.querySelector('main');
          const rows = [...main.querySelector('div.px-4 > div.rounded-3xl').children].filter((r) => r.querySelector('h4'));
          rows[idx].firstElementChild.click();
        }, i);
        await wait(400);
        const open = await readDrill(s.page);
        drill.rows[i].children = open.rows[i].children;
      }
      out.drills[title] = drill;
      await s.page.evaluate(() => document.querySelector('main button[title="بازگشت به سرفصل‌های اصلی"]').click());
      await wait(600);
    }
    for (const [title, account] of [['بانک‌ها', 'ملت'], ['هزینه‌ها', 'اجاره خانه'], ['بدهکاران', 'رضا'], ['صندوق‌ها', 'صندوق'], ['درآمدها', 'حقوق']]) {
      await s.page.evaluate((t) => [...document.querySelectorAll('main div.px-4.space-y-2\\.5 > div')].find((c) => c.querySelector('h3').textContent.trim() === t).click(), title);
      await wait(700);
      const ok = await s.page.evaluate((a) => {
        const main = document.querySelector('main');
        const row = [...main.querySelector('div.px-4 > div.rounded-3xl').children].find((r) => r.querySelector('h4') && r.querySelector('h4').textContent.trim() === a);
        if (!row) return false;
        row.firstElementChild.click();
        return true;
      }, account);
      await wait(700);
      if (ok) out.overlays[account] = await s.page.evaluate(() => !!document.querySelector('div.fixed.inset-0 h3')) ? await readOverlay(s.page) : { note: 'expanded (has children)' };
      await s.page.mouse.click(5, 5);
      await wait(400);
      await s.page.evaluate(() => document.querySelector('main button[title="بازگشت به سرفصل‌های اصلی"]').click());
      await wait(600);
    }
  } finally { await s.close(); }
  return out;
}

// ── statement (mS) ──
const readStatement = (page) => page.evaluate(() => {
  const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
  const root = document.querySelector('[data-hesabno-report-statement-section]');
  const head = [...document.querySelectorAll('div')].find((d) => /cursor-pointer/.test(d.className) && d.querySelector('.text-xs.font-black'));
  const cards = root ? [...root.querySelectorAll('[data-hesabno-statement-card]')].map((c) => {
    const grid = c.querySelector('.grid');
    const amount = grid.children[1].querySelector('span');
    const run = grid.children[2].querySelectorAll('span');
    const party = c.querySelector('.hesabno-statement-counterparty');
    return {
      doc: c.dataset.hesabnoStatementDocument, from: c.dataset.hesabnoFromText, to: c.dataset.hesabnoToText,
      date: clean(grid.children[0].innerText), amount: clean(amount.innerText), tone: (amount.className.match(/text-(rose|emerald|stone)-\d+/) || [''])[0],
      running: clean(run[0] && run[0].innerText), nature: clean(run[1] && run[1].innerText),
      icon: party ? clean(party.querySelector('.hesabno-statement-counterparty-icon').textContent) : null,
      image: party ? !!party.querySelector('img') : false,
      party: party ? clean(party.querySelector('.hesabno-statement-counterparty-name').textContent) : null,
      notes: clean((c.querySelector('.hesabno-statement-description-value') || {}).textContent) || null,
      chips: [...c.querySelectorAll('[data-hesabno-statement-metadata] > span')].filter((x) => !x.dataset.hesabnoStatementMetadataDivider && getComputedStyle(x).display !== 'none').map((x) => clean(x.innerText)),
      reversal: /amber-950/.test(c.className),
    };
  }) : [];
  const opening = root ? root.querySelector('.hesabno-statement-opening-balance') : null;
  const empty = root ? [...root.querySelectorAll('p')].map((p) => clean(p.innerText)).filter((t) => t.startsWith('تراکنشی')) : [];
  const spans = head ? [...head.querySelectorAll('span')].map((x) => clean(x.innerText)).filter(Boolean) : [];
  const period = [...document.querySelectorAll('span')].find((x) => clean(x.textContent) === 'بازه زمانی:');
  return {
    head: spans, period: period ? clean(period.nextElementSibling.innerText) : null,
    opening: opening ? clean(opening.innerText) : null, cards, empty,
  };
});

async function statement() {
  const out = { empty: null, groups: {}, accounts: {} };
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    await openReport(s.page, 'گزارش صورتحساب و گردش');
    out.empty = await s.page.evaluate(() => [...document.querySelectorAll('h3, h4, p, button')].map((x) => String(x.innerText || '').replace(/\s+/g, ' ').trim()).filter(Boolean).slice(0, 40));
    for (const g of ['کل هزینه‌ها']) {
      await clickText(s.page, g, 'main, div');
      await wait(900);
      for (const [key, label] of [['month', 'ماه جاری'], ['today', 'امروز'], ['quarter', '۳ ماهه'], ['year', 'سال جاری'], ['all', 'همه']]) {
        await s.page.evaluate((l) => [...document.querySelectorAll('button')].find((b) => String(b.innerText).replace(/\s+/g, ' ').trim() === l).click(), label);
        await wait(700);
        out.groups[`${g}|${key}`] = await readStatement(s.page);
      }
      await s.page.evaluate(() => [...document.querySelectorAll('button')].find((b) => String(b.innerText).replace(/\s+/g, ' ').trim() === 'جدید به قدیم').click());
      await wait(500);
      out.groups[`${g}|all|asc`] = await readStatement(s.page);
    }
  } finally { await s.close(); }
  // other quick groups (fresh page each: month)
  for (const g of ['کل درآمدها', 'کل حساب‌های بانکی', 'کل صندوق‌ها و نقدینگی']) {
    const t = await boot(advanced(), { clock: CLOCK });
    try {
      await openReport(t.page, 'گزارش صورتحساب و گردش');
      await clickText(t.page, g, 'main, div');
      await wait(900);
      out.groups[`${g}|month`] = await readStatement(t.page);
      await t.page.evaluate(() => [...document.querySelectorAll('button')].find((b) => String(b.innerText).replace(/\s+/g, ' ').trim() === 'همه').click());
      await wait(700);
      out.groups[`${g}|all`] = await readStatement(t.page);
    } finally { await t.close(); }
  }
  return out;
}

/** Loans and installments the seed stored (the 9-1 fixture holds only transactions and accounts). */
async function stored() {
  const s = await boot(advanced(), { clock: CLOCK });
  try {
    return await s.page.evaluate(() => ({
      loans: JSON.parse(localStorage.getItem('hesabno:loans') || '[]'),
      installments: JSON.parse(localStorage.getItem('hesabno:installments') || '[]'),
    }));
  } finally { await s.close(); }
}

(async () => {
  const only = process.argv[2];
  const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
  result._source = 'docs/references/item9/reference-balances.cjs (real WebView 067 tU/mS + DOM layers in mobile Chromium, clock 1405/09/19 Tehran; synthetic seeds tools/reference-capture/seeds/reports-advanced.cjs)';
  result.today = '1405/09/19';
  const parts = { balances, statement, stored };
  for (const [name, fn] of Object.entries(parts)) {
    if (only && only !== name) continue;
    result[name] = await fn();
    console.log(name, 'ok');
  }
  fs.writeFileSync(OUT, `${JSON.stringify(result, null, 1)}\n`);
})().catch((e) => { console.error(e); process.exit(1); });
