/* Phase C, slice C-2 — rest of the document form (seed9, browser today 1405/09/16). Names match DocumentFormScreenshotTest:
 * the compound tab («پرداخت مرکب») of a new expense form, the open «گزینه‌ها و امکانات بیشتر» section, the project sheet, and
 * the «ثبت سند اصلاحی» form opened by the card button «اصلاحی / برگشت وجه» of document #7 in correction mode and in refund
 * mode (133 panel). Everything is tapped like a user; nothing writes storage directly. */
const { seed } = require('../seeds/transactions.cjs');
const { tab, wait } = require('../lib/actions.cjs');

const openExpense = async (page) => { await page.getByText('پرداخت', { exact: true }).first().click(); await wait(1200); };
const closeKeypad = async (page) => {
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
};
/** Taps the first `button` whose normalised text is `label` (inside `scope`, default the form page). */
const button = (label, scope = 'main') => async (page) => {
  await page.evaluate(([l, s]) => {
    const b = [...document.querySelectorAll(`${s} button`)].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, [label, scope]);
  await wait(800);
};
const search = (q) => async (page) => {
  await page.locator('#transactions-global-search-input').fill(q);
  await wait(600);
};
const expand = (id) => async (page) => {
  await page.evaluate((i) => document.querySelector(`#tx-card-${i} > div`).click(), id);
  await wait(600);
};
const cardButton = (id, label) => async (page) => {
  await page.evaluate(([i, l]) => {
    const b = [...document.querySelectorAll(`#tx-card-${i} button`)].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l} in card ${i}`);
    b.click();
  }, [id, label]);
  await wait(1000);
};
const scrollTopAll = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.querySelectorAll('*').forEach((el) => { el.scrollTop = 0; }); });
const scrollToText = (text) => async (page) => {
  await page.evaluate((t) => {
    const el = [...document.querySelectorAll('main *')].find((x) => x.children.length === 0 && x.textContent.trim() === t);
    if (el) el.scrollIntoView({ block: 'start' });
  }, text);
  await wait(500);
};
const openTx = tab('تراکنش‌ها');
const correction = [search('قبض'), expand(7), cardButton(7, 'اصلاحی / برگشت وجه'), closeKeypad, scrollTopAll];
const TOP = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)', // 1405/09/16 Tehran
  jobs: () => ({
    'doc-compound': { seed, open: openExpense, steps: [closeKeypad, button('پرداخت مرکب'), scrollTopAll], target: 'document.body' },
    'doc-more': {
      seed, open: openExpense,
      steps: [closeKeypad, button('گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)'), scrollToText('تصویر فیش / سند پیوست')],
      target: 'document.body',
    },
    'doc-project-sheet': {
      seed, open: openExpense,
      steps: [closeKeypad, button('گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)'), button('بدون پروژه')],
      target: TOP,
    },
    'doc-correction': { seed, open: openTx, steps: correction, target: 'document.body' },
    'doc-refund': { seed, open: openTx, steps: [...correction, button('برگشت وجه', 'form'), scrollTopAll], target: 'document.body' },
  }),
};
