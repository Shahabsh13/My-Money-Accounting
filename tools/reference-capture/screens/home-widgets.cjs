/* Phase C, slice C-8b — «تنظیمات صفحه اول» (jk in 067) opened from «تنظیمات پایه» and from a home widget's «…» menu (fc), the menu
 * itself, and the home page right after «حذف» (the home-local toast W of M9). Names match HomeWidgetsScreenshotTest /
 * HomeWidgetMenuScreenshotTest. Every state is reached with real taps on the WebView controls; nothing writes storage directly
 * (the custom layout is a seed). WebView shows the three fixed widgets hidden by script 095 but counts them in «سایر ویجت‌ها»
 * (B120); Native counts only the rows it lists. */
const { BASE } = require('../seeds/base.cjs');
const home = require('../seeds/home.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('تنظیمات پایه');
const tap = (selector) => async (page) => {
  await page.evaluate((s) => { const el = document.querySelector(s); if (!el) throw new Error(`no ${s}`); el.click(); }, selector);
  await wait(400);
};
const blur = async (page) => { await page.evaluate(() => document.activeElement && document.activeElement.blur && document.activeElement.blur()); await wait(300); };
const homeRow = tap('#setting-row-home');
/** «حذف» of the active row whose label is [label]. */
const removeRow = (label) => async (page) => {
  await page.evaluate((t) => {
    const row = [...document.querySelectorAll('[data-widget-key]')].find((r) => r.textContent.includes(t));
    row.querySelector('button[title="حذف از داشبورد و انتقال به لیست پایین"]').click();
  }, label);
  await wait(400);
};
const scrollDialog = (where) => async (page) => {
  await page.evaluate((w) => {
    const box = [...document.querySelectorAll('div.fixed')].pop();
    [box, ...box.querySelectorAll('*')].forEach((e) => { if (e.scrollHeight > e.clientHeight + 2) e.scrollTop = w === 'end' ? e.scrollHeight : 0; });
  }, where);
  await wait(300);
};
const TOP = "[...document.querySelectorAll('div.fixed')].pop()";

const layout = (config) => {
  const c = { ...config, payamBank: false, checksCard: false, quickAccess: false };
  c.order = c.order.filter((k) => ['payamBank', 'checksCard', 'quickAccess'].indexOf(k) === -1);
  return JSON.stringify(c);
};
// شش ویجت فعال، سه غیرفعال (+ سه ثابت پنهان).
const custom = layout({
  receivablesPayables: true, todayExpenses: true, todayIncomes: true, chartCategoryBars: false, chartDonut: true, shortcuts: true, recurring: false,
  loansCard: true, banksCard: false, recentTransactions: true,
  order: ['recentTransactions', 'todayExpenses', 'chartDonut', 'receivablesPayables', 'shortcuts', 'loansCard', 'banksCard', 'chartCategoryBars', 'recurring'],
});
const allOff = layout({ receivablesPayables: false, todayExpenses: false, todayIncomes: false, chartCategoryBars: false, chartDonut: false, shortcuts: false,
  recurring: false, loansCard: false, banksCard: false, recentTransactions: false, order: [] });
const seed = (widgets) => ({ ...BASE, 'hesabno:homeWidgets': widgets });

/** «…» of the first home widget card, scrolled so the card sits at the top of the viewport. */
const homeMenu = async (page) => {
  await page.evaluate(() => {
    const btn = document.querySelector('button[aria-label="گزینه‌های ویجت"]');
    btn.closest('section').scrollIntoView({ block: 'start' });
    btn.click();
  });
  await wait(400);
};
const homeRemove = async (page) => {
  await page.evaluate(() => {
    const menu = [...document.querySelectorAll('button')].find((b) => b.textContent.trim() === 'حذف' && b.className.includes('text-rose-400'));
    menu.click();
  });
  await wait(250);
};

module.exports = {
  clock: home.clock || 'Mon 2026-12-07 11:00 AM (UTC+03:30)',
  jobs: () => ({
    // از «تنظیمات پایه»: شش فعال / سه غیرفعال، بالای پنجره.
    'homewidgets-settings': { seed: seed(custom), open, steps: [homeRow, blur], target: TOP },
    // همان، پایین پنجره (دکمهٔ «تأیید و ذخیره تنظیمات»).
    'homewidgets-settings-end': { seed: seed(custom), open, steps: [homeRow, scrollDialog('end'), blur], target: TOP },
    // پس از «حذف» ردیف «نمودار دایره‌ای دسته‌ها (دونات)».
    'homewidgets-after-remove': { seed: seed(custom), open, steps: [homeRow, removeRow('نمودار دایره‌ای'), scrollDialog('top'), blur], target: TOP },
    // هیچ ویجت فعالی نیست.
    'homewidgets-all-off': { seed: seed(allOff), open, steps: [homeRow, blur], target: TOP },
    // منوی «…» اولین ویجت خانه.
    'home-widget-menu': { seed: home.seed, open: null, steps: [homeMenu], target: 'document.body' },
    // خانه پس از «حذف» همان ویجت: پیام کوتاه محلی خانه.
    'home-widget-removed': { seed: home.seed, open: null, steps: [homeMenu, homeRemove], target: 'document.body', stepMs: 150 },
  }),
};
