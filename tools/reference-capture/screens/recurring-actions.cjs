/* Phase C, slice C-7 — write actions of «دوره‌ای و میانبرهای سریع» (Aq/Eq/P9 in 067-inline.js + 212/214). Names match
 * RecurringActionsScreenshotTest. Synthetic fixture recurring/recurring-actions.json (today 1405/09/20). A user taps «تعریف جدید»
 * (full-screen form Eq), «ثبت و فعال‌سازی …» on the empty form (validation rings), the template «پس‌انداز منظم» (transfer,
 * weekly), scrolls the form, the pencil of the first card (edit form), «ثبت نوبت جاری» of the first card (page after it), and on
 * the shortcuts tab «میانبر جدید» (bottom-sheet form), «ذخیره میانبر» on the empty form, «درآمد», the pencil of the first row
 * and the trash of the first row (confirm dialog). Nothing writes storage directly. */
const { seed } = require('../seeds/recurring-actions.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('دوره‌ای و میانبرهای سریع');
const shortcutsTab = async (page) => { await page.getByText('میانبرهای سریع', { exact: true }).first().click(); await wait(800); };
const textButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(700);
};
// «ثبت نوبت جاری» کارت اول (textButton آخرین دکمهٔ هم‌متن را می‌زد، یعنی کارت آخر).
const firstButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(700);
};
const titled = (title, index = 0) => async (page) => {
  await page.evaluate(([t, i]) => {
    const b = [...document.querySelectorAll(`button[title="${t}"]`)][i];
    if (!b) throw new Error(`no ${t}`);
    b.click();
  }, [title, index]);
  await wait(700);
};
const closeKeypad = async (page) => {
  await page.evaluate(() => { if (window.__hesabnoCloseAmountKeyboard) window.__hesabnoCloseAmountKeyboard(); document.activeElement && document.activeElement.blur && document.activeElement.blur(); });
  await wait(400);
};
const scrollForm = async (page) => {
  await page.evaluate(() => { const f = document.querySelector('form'); f.scrollTop = f.scrollHeight; });
  await wait(400);
};
const submit = async (page) => {
  await page.evaluate(() => document.querySelector('form button[type="submit"]').click());
  await wait(700);
};
const FORM = "[...document.querySelectorAll('div.fixed')].find((d) => d.className.includes('z-50') && d.querySelector('form'))";
const SHEET = "document.querySelector('.hesabno-shortcut-form-page').parentElement";
const TOP_FIXED = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    // فرم «تعریف تراکنش دوره‌ای جدید» با پیش‌فرض‌ها.
    'recurring-form-new': { seed, open, steps: [textButton('تعریف جدید'), closeKeypad], target: FORM },
    // «ثبت و فعال‌سازی تراکنش دوره‌ای» روی فرم خالی: حلقهٔ صورتی عنوان و مبلغ.
    'recurring-form-invalid': { seed, open, steps: [textButton('تعریف جدید'), closeKeypad, submit, closeKeypad], target: FORM },
    // الگوی «پس‌انداز منظم» (انتقال هفتگی: «به حساب مقصد»، «فاصله تکرار»).
    'recurring-form-transfer': { seed, open, steps: [textButton('تعریف جدید'), closeKeypad, textButton('🪙پس‌انداز منظم'), closeKeypad], target: FORM },
    // پایین فرم (نحوه ثبت و یادآوری، توضیحات، دکمهٔ ثبت).
    'recurring-form-bottom': { seed, open, steps: [textButton('تعریف جدید'), closeKeypad, scrollForm], target: FORM },
    // «ویرایش تراکنش دوره‌ای» کارت اول.
    'recurring-form-edit': { seed, open, steps: [titled('ویرایش', 0), closeKeypad], target: FORM },
    // صفحه پس از «ثبت نوبت جاری» کارت اول (پیام کوتاه رفته).
    'recurring-after-register': { seed, open, steps: [firstButton('ثبت نوبت جاری'), async () => { await wait(5000); }], target: 'document.body' },
    // پایین‌برگهٔ «میانبر جدید».
    'shortcut-form-new': { seed, open, steps: [shortcutsTab, textButton('میانبر جدید'), closeKeypad], target: SHEET },
    // «ذخیره میانبر» روی فرم خالی: «الزامی است» و حاشیه‌های صورتی.
    'shortcut-form-invalid': { seed, open, steps: [shortcutsTab, textButton('میانبر جدید'), closeKeypad, textButton('ذخیره میانبر'), closeKeypad], target: SHEET },
    // «ویرایش میانبر» ردیف دوم (درآمد با مبلغ و شرح).
    'shortcut-form-edit': { seed, open, steps: [shortcutsTab, titled('ویرایش', 1), closeKeypad], target: SHEET },
    // پنجرهٔ «حذف میانبر؟».
    'shortcut-delete': { seed, open, steps: [shortcutsTab, titled('حذف', 0)], target: TOP_FIXED },
  }),
};
