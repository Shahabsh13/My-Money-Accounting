/*
 * Item 9 «گزارش‌ها: حالت پیشرفته، ریز سرفصل، بازهٔ دلخواه، tooltip روزانه، جزئیات تراکنش» — WebView references.
 * Simple mode extras (rq): account drill-down `sq`, custom range picker `ul`, custom period, daily-column bubble (+122).
 * Advanced mode (aq «پیشرفته»): menu, «خلاصه گزارش مالی» U9, «گزارش هزینه و درآمد» V9 (+164 منابع مالی), «گزارش مانده و
 * دارایی‌ها» tU, «گزارش صورتحساب و گردش» mS, «اعضای خانواده و پروژه‌ها» sU (+109), «ترازنامه آزمایشی استاندارد» tq.
 * Synthetic data: seeds/reports-advanced.cjs (today 1405/09/19 like the 5h references).
 */
const { seedFor } = require('../seeds/reports-advanced.cjs');
const { tab, wait } = require('../lib/actions.cjs');

const SIMPLE_M09 = { periodType: 'monthly', year: '1405', month: '9', activeTab: 'expense', chartMode: 'compare', breakdownView: 'list' };
const simple = (state = {}) => seedFor({ state: { ...SIMPLE_M09, ...state } });
const advanced = () => seedFor({ mode: 'advanced' });

const openReports = tab('گزارش‌ها');
/** Exact-text element (the last match unless `index`), clicked like a user tap. */
const tap = (text, index) => async (page) => {
  const all = page.getByText(text, { exact: true });
  const n = await all.count();
  await all.nth(index == null ? n - 1 : index).click();
  await wait(900);
};
/** Advanced menu entry by its title (the <h3> inside the row button). */
const report = (title) => async (page) => {
  await openReports(page);
  await page.evaluate((t) => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === t).click(), title);
  await wait(1800);
};
/** Daily column `index` (0 = first day; the chart row is dir=ltr) of the simple report chart. */
const dayColumn = (index) => async (page) => {
  await page.evaluate((i) => {
    const row = [...document.querySelectorAll('main div[dir="ltr"]')].find((d) => d.querySelectorAll(':scope > button').length > 6);
    row.querySelectorAll(':scope > button')[i].click();
  }, index);
  await wait(900);
};
/** The period label button between «دوره قبل» and «دوره بعد» (opens the period sheet). */
const periodSheet = async (page) => {
  await page.evaluate(() => document.querySelector('button[aria-label="دوره قبل"]').nextElementSibling.click());
  await wait(900);
};

/** Element by CSS selector, clicked like a user tap. */
const press = (selector) => async (page) => {
  await page.locator(selector).last().click();
  await wait(900);
};

const BODY = 'document.body';
const job = (seed, open, steps = [], extra = {}) => ({ seed, open, steps, target: BODY, stepMs: 1200, ...extra });

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    // ── simple mode extras ──
    'reports-drill': job(simple(), openReports, [tap('خوراک', 0)]),
    'reports-drill-daily': job(simple(), openReports, [tap('خوراک', 0), tap('روزانه')]),
    'reports-drill-income': job(simple({ activeTab: 'income' }), openReports, [tap('حقوق', 0)]),
    'reports-custom-sheet': job(simple(), openReports, [periodSheet, tap('بازه زمانی دلخواه')]),
    'reports-custom': job(simple({ periodType: 'custom', customRange: { start: '1405/09/05', end: '1405/09/15' } }), openReports),
    'reports-tooltip': job(simple({ chartMode: 'daily' }), openReports, [dayColumn(2)]),
    'reports-tooltip-first': job(simple({ chartMode: 'daily' }), openReports, [dayColumn(0)]),
    'reports-tooltip-last': job(simple({ chartMode: 'daily', activeTab: 'income' }), openReports, [dayColumn(29)]),
    // ── advanced mode ──
    'reports-adv-menu': job(advanced(), openReports),
    'reports-summary-empty': job(advanced(), report('خلاصه گزارش مالی')),
    'reports-summary-picker': job(advanced(), report('خلاصه گزارش مالی'), [tap('انتخاب حساب از ساختار کدینگ')]),
    'reports-summary': job(advanced(), report('خلاصه گزارش مالی'),
      [tap('انتخاب حساب از ساختار کدینگ'), tap('گزارش تجمیعی کل هزینه‌ها'), tap('تأیید و اعمال در گزارش')], { full: true }),
    'reports-pnl': job(advanced(), report('گزارش هزینه و درآمد')),
    'reports-pnl-full': job(advanced(), report('گزارش هزینه و درآمد'), [], { full: true }),
    'reports-pnl-categories': job(advanced(), report('گزارش هزینه و درآمد'), [tap('دسته‌بندی‌ها')], { full: true }),
    'reports-pnl-resources': job(advanced(), report('گزارش هزینه و درآمد'), [tap('منابع مالی')], { full: true }),
    'reports-balances': job(advanced(), report('گزارش مانده و دارایی‌ها'), [], { full: true }),
    'reports-statement-empty': job(advanced(), report('گزارش صورتحساب و گردش')),
    'reports-statement': job(advanced(), report('گزارش صورتحساب و گردش'), [tap('کل هزینه‌ها')], { full: true }),
    // B158: «مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها» ⇒ انتخابگر مشترک `Mr` (allowGroupSelection، hidePinned).
    'reports-statement-picker': job(advanced(), report('گزارش صورتحساب و گردش'), [tap('مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها')]),
    'reports-statement-picker-group': job(advanced(), report('گزارش صورتحساب و گردش'),
      [tap('مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها'), tap('کل گروه'), tap('تغییر انتخاب')]),
    'reports-projects': job(advanced(), report('اعضای خانواده و پروژه‌ها')),
    'reports-family': job(advanced(), report('اعضای خانواده و پروژه‌ها'), [tap('اعضای خانواده')]),
    'reports-trial': job(advanced(), report('ترازنامه آزمایشی استاندارد')),
    'reports-trial-4col': job(advanced(), report('ترازنامه آزمایشی استاندارد'), [tap('۴ ستونه')]),
    // ── 9-6 extra states: 109 «جزئیات «X»», trial group modal (one parent expanded) and the period FAB sheet ──
    'reports-projects-detail': job(advanced(), report('اعضای خانواده و پروژه‌ها'), [tap('بازسازی')], { full: true }),
    'reports-family-detail': job(advanced(), report('اعضای خانواده و پروژه‌ها'), [tap('اعضای خانواده'), tap('سارا')], { full: true }),
    'reports-trial-group': job(advanced(), report('ترازنامه آزمایشی استاندارد'), [tap('هزینه‌ها'), tap('خوراک')]),
    'reports-trial-period': job(advanced(), report('ترازنامه آزمایشی استاندارد'), [press('button[title="انتخاب بازه زمانی گزارش"]')]),
  }),
};
