/* Phase C, slice C-6 — write actions of «بودجه‌بندی هوشمند» (Mq/Dq in 067-inline.js + 212/214). Names match
 * BudgetActionsScreenshotTest. Synthetic fixture budgets/budgets-reference.json (today 1405/09/20). A user taps «افزودن»
 * (full-screen form Dq), «ثبت و اعمال بودجه‌بندی» on the empty form (validation rings), a suggestion chip, the category
 * field (account picker Mr with the «کل هزینه‌ها» special option), the pencil of the first card (edit form), «مدل ۵۰-۳۰-۲۰»
 * (centre dialog) and «تولید و اعمال خودکار» (page after the model). Nothing writes storage directly. */
const { seed, emptySeed } = require('../seeds/budgets.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('بودجه‌بندی هوشمند');
const textButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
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
/** Closes the 214 amount keypad if it opened (focus on the limit field). */
const closeKeypad = async (page) => {
  await page.evaluate(() => { if (window.__hesabnoCloseAmountKeyboard) window.__hesabnoCloseAmountKeyboard(); document.activeElement && document.activeElement.blur && document.activeElement.blur(); });
  await wait(400);
};
const categoryField = async (page) => {
  await page.evaluate(() => {
    const label = [...document.querySelectorAll('label')].find((x) => x.textContent.trim() === 'سرفصل تحت پوشش بودجه');
    const b = label && label.parentElement.querySelector('button');
    if (!b) throw new Error('no category field');
    b.click();
  });
  await wait(900);
  // WebView: the form layer (`hesabno-fullpage-layer`, z-index 70) covers the picker (`z-60`), so the picker is open but
  // invisible (B51). Capture only: lower the form layer so the picker the user should see is photographed.
  await page.evaluate(() => { document.querySelector('.hesabno-fullpage-layer').style.setProperty('z-index', '40', 'important'); });
  await wait(300);
};
const FORM = "[...document.querySelectorAll('div.fixed')].find((d) => d.className.includes('z-50') && d.querySelector('form'))";
const TOP_FIXED = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    // فرم «تعریف بودجه‌بندی جدید» با پیش‌فرض‌ها.
    'budget-form-new': { seed, open, steps: [textButton('افزودن'), closeKeypad], target: FORM },
    // «ثبت و اعمال بودجه‌بندی» روی فرم خالی: حلقهٔ صورتی عنوان و سقف.
    'budget-form-invalid': { seed, open, steps: [textButton('افزودن'), closeKeypad, textButton('ثبت و اعمال بودجه‌بندی'), closeKeypad], target: FORM },
    // پس از لمس پیشنهاد «رستوران و فست‌فود».
    'budget-form-suggestion': { seed, open, steps: [textButton('افزودن'), closeKeypad, textButton('رستوران و فست‌فود'), closeKeypad], target: FORM },
    // انتخابگر سرفصل با گزینهٔ ویژهٔ «کل هزینه‌ها».
    'budget-form-picker': { seed, open, steps: [textButton('افزودن'), closeKeypad, categoryField], target: TOP_FIXED },
    // «ویرایش بودجه‌بندی» کارت اول.
    'budget-form-edit': { seed, open, steps: [titled('ویرایش', 0), closeKeypad], target: FORM },
    // ویرایش «خوراک و سوپرمارکت» (حساب با شکلک 🍔، چرخشی روشن).
    'budget-form-edit-account': { seed, open, steps: [titled('ویرایش', 1), closeKeypad], target: FORM },
    // ویرایش «درمان سالانه» (دورهٔ سالانه: بی «ماه شمسی»).
    'budget-form-edit-yearly': { seed, open, steps: [titled('ویرایش', 4), closeKeypad], target: FORM },
    // پنجرهٔ «مدل استاندارد بودجه ۵۰-۳۰-۲۰».
    'budget-model-dialog': { seed, open, steps: [textButton('مدل ۵۰-۳۰-۲۰')], target: TOP_FIXED },
    // صفحه پس از «تولید و اعمال خودکار» (خالی ⇒ چهار بودجهٔ مدل).
    'budget-after-model': { seed: emptySeed, open, steps: [textButton('مدل ۵۰-۳۰-۲۰'), textButton('تولید و اعمال خودکار'), async (p) => { await wait(3500); }], target: 'document.body' },
  }),
};
