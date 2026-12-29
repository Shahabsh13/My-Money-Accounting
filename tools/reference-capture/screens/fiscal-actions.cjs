/* Phase C, slice C-9 (parts 1 and 2) — «سال مالی و دوره‌ها» (Lq in 067) write dialogs. Names match FiscalActionsScreenshotTest.
 * Same seed as the item-6 references (screens/fiscal.cjs). Every state is reached with real taps on the WebView controls; nothing
 * writes storage directly (the «ثبت دوره مالی» job lets the real `L` write `hesabno:fiscal_years`). */
const { BASE } = require('../seeds/base.cjs');
const S = require('../seeds/fiscal.cjs');
const { more, button, scrollTop, wait } = require('../lib/actions.cjs');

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
const plus = async (page) => { await page.evaluate(() => document.querySelector('button[title="تعریف دوره مالی جدید"]').click()); };
const bar = button('باز کردن/بستن اتوماتیک سال های مالی');
// پاک کردن عنوان مثل کاربر، سپس بیرون رفتن فوکوس (روی گوشی لمس «ثبت دوره مالی» فوکوس کادر را می‌برد؛ `click()` اسکریپتی نه).
const clearTitle = async (page) => {
  await page.fill('input[placeholder^="مثلاً سال مالی"]', '');
  await page.evaluate(() => document.activeElement && document.activeElement.blur());
};
const manual = button('بستن دستی سال مالی (گام‌به‌گام)');
const next = async (page) => { await button('مرحله بعد')(page); await wait(150); };
const closeAuto = [bar, async (page) => { await check(page); }, button('بستن و ایجاد دوره جدید'), async () => wait(900)];
const check = async (page) => { await page.evaluate(() => document.querySelector('div.fixed.inset-0 input[type="checkbox"]').click()); };

module.exports = {
  jobs: () => ({
    // «+»: پنجرهٔ «تعریف دوره مالی جدید» با «سال مالی 1406»، ۱۴۰۶/۰۱/۰۱ تا ۱۴۰۶/۱۲/۲۹.
    'fiscal-new-period': { seed, open, steps: [plus], target: TOP },
    // عنوان خالی + «ثبت دوره مالی»: حلقهٔ صورتی و پیام «لطفاً عنوان دوره مالی را وارد کنید».
    'fiscal-new-period-error': { seed, open, steps: [plus, clearTitle, button('ثبت دوره مالی'), async () => wait(300)] },
    // «ثبت دوره مالی»: فهرست با دورهٔ تازه در بالا و پیام «دوره مالی جدید «سال مالی 1406» ایجاد شد ✓».
    'fiscal-new-created': { seed, open, steps: [plus, button('ثبت دوره مالی'), async () => wait(300)] },
    // نوار پایین: «بستن اتوماتیک سال مالی» (تیک نخورده، دکمهٔ سبز کم‌رنگ).
    'fiscal-auto-confirm': { seed, open, steps: [bar], target: TOP },
    'fiscal-auto-confirm-checked': { seed, open, steps: [bar, check], target: TOP },
    // C-9 بخش ۲: بستن اتوماتیک ۱۴۰۵، سپس دورهٔ بستهٔ ۱۴۰۵ (کارت ۲) ⇒ «بازگشایی مجدد سال مالی» ⇒ پنجرهٔ تأیید. (بخش ۱ دورهٔ ۱۴۰۴ را
    // می‌گرفت؛ Native از B129 بازگشایی ۱۴۰۴ را که سال بعدش ۳۹ سند دارد غیرفعال می‌کند، پس مرجع با سال بازگشایی‌پذیر گرفته می‌شود.)
    'fiscal-reopen-confirm': { seed, open, steps: [...closeAuto, card(2), button('بازگشایی مجدد سال مالی')], target: TOP },
    // «تایید بازگشایی»: فهرست با پیام «… مجدداً بازگشایی …» (WebView سال ۱۴۰۶ را «بسته» نگه می‌دارد؛ Native آن را برمی‌دارد — B130).
    'fiscal-reopen-done': { seed, open, steps: [...closeAuto, card(2), button('بازگشایی مجدد سال مالی'), button('تایید بازگشایی'), async () => wait(300)] },
    // C-9 بخش ۲: «بستن دستی سال مالی (گام‌به‌گام)» از جزئیات سال فعال ۱۴۰۵ (کارت ۱؛ «دوره مالی تابستان» بالای آن است) — چهار گام.
    'fiscal-manual-step1': { seed, open, steps: [card(1), manual], target: TOP },
    'fiscal-manual-step2': { seed, open, steps: [card(1), manual, next], target: TOP },
    'fiscal-manual-step3': { seed, open, steps: [card(1), manual, next, next], target: TOP },
    'fiscal-manual-step4': { seed, open, steps: [card(1), manual, next, next, next], target: TOP },
    // «بستن و ایجاد دوره جدید» با تیک: فهرست پس از بستن اتوماتیک با پیام «سال مالی با موفقیت بسته شد …» (اعداد WebView؛ Native
    // عمداً با B128–B134 فرق دارد — فقط چیدمان مقایسه می‌شود).
    'fiscal-auto-done': { seed, open, steps: [bar, check, button('بستن و ایجاد دوره جدید'), async () => wait(300)] },
  }),
};
