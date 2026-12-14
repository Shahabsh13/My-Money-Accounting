/* Item 6: «سال مالی و دوره‌ها» (Lq) — names match FiscalYearsScreenScreenshotTest. */
const { BASE } = require('../seeds/base.cjs');
const S = require('../seeds/fiscal.cjs');
const { more, button, scrollTop } = require('../lib/actions.cjs');

const accounts = JSON.stringify(S.accounts);
const seed = {
  ...BASE,
  'hesabno:accounts_v5': accounts,
  'hesabno:accounts': accounts,
  'hesabno:transactions': JSON.stringify(S.tx),
  'hesabno:fiscal_years': JSON.stringify([S.fy1405, S.fy1404, S.fy1403, S.summer, S.noStart]),
  'hesabno:active_fiscal_year_id': 'fy-1405',
};
const ROOT = "[...document.querySelectorAll('h1')].find(h=>h.textContent==='دوره‌های مالی').closest('div.min-h-screen')";
const TOP = "[...document.querySelectorAll('div.fixed.inset-0')].pop()";
const card = (i) => async (page) => { await page.evaluate((n) => document.querySelectorAll('main > div.space-y-3 > div')[n].click(), i); };
const open = async (page) => { await more('سال مالی و دوره‌های مالی')(page); await scrollTop(page); };

module.exports = {
  jobs: () => ({
    'fiscal-list': { seed, open, target: ROOT },
    'fiscal-list-bottom': { seed, open, steps: [async (p) => p.evaluate(() => window.scrollTo(0, document.body.scrollHeight))], target: ROOT },
    'fiscal-detail-open': { seed, open, steps: [card(1)], target: TOP },
    'fiscal-detail-closed': { seed, open, steps: [card(2)], target: TOP },
    'fiscal-trial-temporary': { seed, open, steps: [card(1), button('چک و بازبینی حساب‌ها')], target: TOP },
    'fiscal-trial-permanent': { seed, open, steps: [card(1), button('چک و بازبینی حساب‌ها'), button('حساب‌های دائم')], target: TOP },
    'fiscal-closing': { seed, open, steps: [card(2), button('مشاهده تراز و سند اختتامیه')], target: TOP },
    'fiscal-archive': { seed, open, steps: [card(2), button('مشاهده اسناد و تراکنش‌های این سال')], target: TOP },
  }),
};
