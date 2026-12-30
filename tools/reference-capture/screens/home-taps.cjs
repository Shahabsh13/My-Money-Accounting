/* Home taps (2026-12-30, tasks 4a/4b/4c) — names match HomeTapsScreenshotTest. Every state is reached with real taps on the
 * WebView controls (hero «موجودی کل» T9, a T9 row → A9 full-page statement, the hero income/expense D9 breakdown, a «حساب‌های بانکی»
 * widget row → A9). The toggle job taps the T9 switch (writes hesabno:includeCashInDashboard through the app itself). */
const { seed } = require('../seeds/home-taps.cjs');
const { wait } = require('../lib/actions.cjs');

const tapTitle = (title) => async (page) => {
  await page.evaluate((t) => { const el = document.querySelector(`[title="${t}"]`); if (!el) throw new Error(`no ${t}`); el.scrollIntoView({ block: 'center' }); el.click(); }, title);
  await wait(500);
};
const hero = tapTitle('مشاهده موجودی کل و تفکیک بانک‌ها و صندوق‌ها (به ریال)');
const toggle = tapTitle('تغییر نحوه محاسبه موجودی در صفحه داشبورد');
const cashTab = async (page) => { await page.evaluate(() => [...document.querySelectorAll('[data-hesabno-dashboard-hero-modal-card] button')].find((b) => b.textContent.includes('صندوق‌ها')).click()); await wait(400); };
const firstRow = (kind) => async (page) => { await page.evaluate((k) => document.querySelector(`[data-hesabno-liquidity-row="${k}"]`).click(), kind); await wait(700); };
const heroSide = (label) => async (page) => {
  await page.evaluate((l) => {
    const el = [...document.querySelectorAll('div.cursor-pointer')].find((d) => d.children.length && d.textContent.trim().startsWith(l) && d.closest('[class*="hero"]') !== null)
      || [...document.querySelectorAll('div.cursor-pointer')].find((d) => d.textContent.trim().startsWith(l));
    el.click();
  }, label);
  await wait(500);
};
const bankWidgetRow = async (page) => {
  await page.evaluate(() => { const el = document.querySelector('[title="مشاهده صورتحساب این بانک در پنل اختصاصی"]'); el.scrollIntoView({ block: 'center' }); el.click(); });
  await wait(700);
};
const TOP = "document.querySelector('[data-hesabno-dashboard-hero-modal-card]')";
const PAGE = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)',
  jobs: () => ({
    'home-balance-modal': { seed, steps: [hero], target: TOP },
    'home-balance-modal-cash': { seed, steps: [hero, cashTab], target: TOP },
    'home-balance-modal-banks-only': { seed, steps: [hero, toggle], target: TOP },
    'home-account-statement': { seed, steps: [hero, firstRow('bank')], target: PAGE },
    'home-cash-statement': { seed, steps: [hero, cashTab, firstRow('cash')], target: PAGE },
    'home-breakdown-income': { seed, steps: [heroSide('درآمد')], target: TOP },
    'home-breakdown-expense': { seed, steps: [heroSide('هزینه')], target: TOP },
    'home-bank-widget-statement': { seed, steps: [bankWidgetRow], target: PAGE },
    // سطر جمع گردش بسته (`m` ⇒ hesabno:bankStatementSummaryExpanded = false) و چیدمان «قدیم به جدید».
    'home-account-statement-collapsed': { seed, steps: [hero, firstRow('bank'), tapTitle('بستن این سطر')], target: PAGE },
    'home-account-statement-asc': { seed, steps: [hero, firstRow('bank'), tapTitle('مرتب‌سازی: جدید به قدیم')], target: PAGE },
  }),
};
