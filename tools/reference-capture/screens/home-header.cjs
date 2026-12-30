/* Home header (2026-12-30): the date chip «مشاهده تقویم و تاریخ امروز» → calendar modal (067 `X` + 116 close «×» + 235 styles)
 * and the bell «مرکز اعلان‌ها و یادآوری‌ها» → notification centre panel (067 `i9` + 000b inbox). Names match
 * HomeHeaderScreenshotTest. The inbox is seeded in `hesabno:notification-center:v1` (synthetic notices, same shape as 000b). */
const { seed: base } = require('../seeds/home-taps.cjs');
const { wait } = require('../lib/actions.cjs');

const at = (iso) => new Date(iso).getTime();
const inbox = [
  { nativeId: 'n-1', nativeIds: ['n-1'], id: 'n-1', key: 'k-1', title: 'یادآوری سررسید چک', body: 'تا سررسید: ۳ روز • چک (علی) • سررسید: ۱۴۰۵/۰۹/۱۹', target: 'checks', createdAt: at('2026-12-07T10:30:00+03:30'), read: false },
  { nativeId: 'n-2', nativeIds: ['n-2'], id: 'n-2', key: 'k-2', title: 'یادآوری ثبت روزانه', body: 'وقتشه حسابامونو صاف کنیم', target: 'home', createdAt: at('2026-12-06T21:00:00+03:30'), read: true },
];
const withInbox = { ...base, 'hesabno:notification-center:v1': JSON.stringify(inbox) };
const allRead = { ...base, 'hesabno:notification-center:v1': JSON.stringify(inbox.map((n) => ({ ...n, read: true }))) };

const tapTitle = (title) => async (page) => {
  await page.evaluate((t) => { const el = document.querySelector(`[title="${t}"]`); if (!el) throw new Error(`no ${t}`); el.click(); }, title);
  await wait(500);
};
const OVERLAY = "[...document.querySelectorAll('div.fixed.inset-0')].pop().firstElementChild";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)',
  jobs: () => ({
    'home-calendar': { seed: base, steps: [tapTitle('مشاهده تقویم و تاریخ امروز')], target: OVERLAY },
    'home-notifications': { seed: withInbox, steps: [tapTitle('مرکز اعلان‌ها و یادآوری‌ها')], target: OVERLAY },
    'home-notifications-empty': { seed: base, steps: [tapTitle('مرکز اعلان‌ها و یادآوری‌ها')], target: OVERLAY },
    // سربرگ خانه با نقطهٔ «خوانده‌نشده» روی زنگ (و بی آن وقتی همه خوانده شده‌اند).
    'home-header-unread': { seed: withInbox, steps: [], target: "document.querySelector('header')" },
    'home-header-read': { seed: allRead, steps: [], target: "document.querySelector('header')" },
  }),
};
