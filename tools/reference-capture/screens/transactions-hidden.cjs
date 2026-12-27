/* Phase C, slice C-8b2 — «دفتر تراکنش‌ها و اسناد» with the home eye on («مخفی کردن مبالغ (حالت امنیت)», `x` of the root passed to
 * `R9` as `hidden`). Seed9, browser today 1405/09/16. Names match TransactionsHiddenScreenshotTest. Like a user: tap the eye in the
 * home header, then the «تراکنش‌ها» tab (the state lives only in memory, nothing is written). The list top, the expanded card with
 * a fee (قبض برق #۷), the list delete dialog («مبلغ سند:» ••••). */
const { seed } = require('../seeds/transactions.cjs');
const { tab, wait } = require('../lib/actions.cjs');

const eyeThenList = async (page) => {
  await page.evaluate(() => {
    const b = document.querySelector('button[title^="مخفی کردن مبالغ"]');
    if (!b) throw new Error('no eye button');
    b.click();
  });
  await wait(500);
  await tab('تراکنش‌ها')(page);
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
  await wait(800);
};
const scrollTopAll = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.querySelectorAll('*').forEach((el) => { el.scrollTop = 0; }); });
const TOP_DIALOG = "[...document.querySelectorAll('[role=\"dialog\"], div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)', // 1405/09/16 Tehran
  jobs: () => ({
    'tx-hidden-list': { seed, open: eyeThenList, steps: [scrollTopAll], target: 'document.body' },
    'tx-hidden-expanded': { seed, open: eyeThenList, steps: [search('قبض'), expand(7), scrollTopAll], target: 'document.body' },
    'tx-hidden-delete': { seed, open: eyeThenList, steps: [search('قبض'), expand(7), cardButton(7, 'حذف')], target: TOP_DIALOG },
  }),
};
