/* Phase C, slice C-3 — write actions of «سرفصل حساب‌ها» (I9 + form wk + 004 alert/confirm in 067-inline.js/004). Names match
 * AccountActionsScreenshotTest. Synthetic fixture accounts/accounts-page-reference.json. A user taps «افزودن تفضیلی به «اغذیه» +»
 * (form «تعریف تفضیلی جدید»), «ذخیره سرفصل» on the empty form (name ring), the ⋮ → «ویرایش» of «تست بی‌فرزند», the bank tab's
 * «افزودن حساب جدید …» (bank form), «ذخیره و ثبت بانک» empty (pink error box), the bank picker, a filled bank form, ⋮ → «حذف»
 * (centre dialog «حذف «X»؟») and «تأیید و حذف» (004 confirm «آیا از حذف …»; WebView never deletes after «بله», B70) and the
 * lock alert of a default account. Nothing writes storage directly. */
const { seed } = require('../seeds/accounts.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('سرفصل حساب‌ها');
const tabTo = (label) => async (page) => { await page.getByText(label, { exact: true }).first().click(); await wait(700); };
const expand = (name) => async (page) => { await page.getByText(name, { exact: true }).first().click(); await wait(700); };
const textButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(700);
};
const menuOf = (name) => async (page) => {
  await page.evaluate((n) => {
    const label = [...document.querySelectorAll('main *')].find((e) => [...e.childNodes].some((c) => c.nodeType === 3 && c.textContent.trim() === n));
    let row = label;
    while (row && !(row.querySelectorAll('button').length && row.querySelector('svg.lucide-ellipsis-vertical, svg.lucide-more-vertical'))) row = row.parentElement;
    const btn = row && row.querySelector('svg.lucide-ellipsis-vertical, svg.lucide-more-vertical').closest('button');
    if (!btn) throw new Error(`no menu ${n}`);
    btn.click();
  }, name);
  await wait(700);
};
/** Sets an input the way React sees typing (the 214 amount field is read-only for the system keyboard). */
const type = (placeholder, value) => async (page) => {
  await page.evaluate(([p, v]) => {
    const input = document.querySelector(`input[placeholder="${p}"]`);
    if (!input) throw new Error(`no input ${p}`);
    Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(input, v);
    input.dispatchEvent(new Event('input', { bubbles: true }));
  }, [placeholder, value]);
  await wait(300);
};
const closeKeypad = async (page) => {
  await page.evaluate(() => { if (window.__hesabnoCloseAmountKeyboard) window.__hesabnoCloseAmountKeyboard(); });
  await wait(300);
};
const blur = async (page) => { await page.evaluate(() => document.activeElement && document.activeElement.blur && document.activeElement.blur()); await wait(300); };
const FORM = "[...document.querySelectorAll('div.fixed')].find((d) => d.className.includes('z-50') && d.querySelector('h3'))";
const TOP_FIXED = "[...document.querySelectorAll('div.fixed, [data-hn-dialog]')].pop()";

module.exports = {
  jobs: () => ({
    // «افزودن تفضیلی به «اغذیه» +» ⇒ «تعریف تفضیلی جدید» (کد ۵۰۱۰۷، شکلک سرگروه).
    'account-form-detail': { seed, open, steps: [expand('اغذیه'), textButton('افزودن تفضیلی به «اغذیه» +'), blur], target: FORM },
    // «ذخیره سرفصل» روی نام خالی: حلقهٔ صورتی کادر نام.
    'account-form-invalid': { seed, open, steps: [expand('اغذیه'), textButton('افزودن تفضیلی به «اغذیه» +'), blur, textButton('ذخیره سرفصل'), blur], target: FORM },
    // ⋮ → «ویرایش» سرگروه «تست بی‌فرزند» (کد ۵۲۰).
    'account-form-edit': { seed, open, steps: [menuOf('تست بی‌فرزند'), textButton('ویرایش'), blur], target: FORM },
    // زبانهٔ «اشخاص» → «افزودن حساب جدید به «اشخاص» +».
    'account-form-person': { seed, open, steps: [tabTo('اشخاص'), textButton('افزودن حساب جدید به «اشخاص» +'), blur], target: FORM },
    // زبانهٔ «بانک‌ها» → «افزودن حساب جدید به «بانک‌ها» +» ⇒ «تعریف حساب بانکی جدید».
    'account-bank-new': { seed, open, steps: [tabTo('بانک‌ها'), textButton('افزودن حساب جدید به «بانک‌ها» +'), blur], target: FORM },
    // «ثبت و ذخیره بانک» خالی: کادر صورتی «لطفاً بانک مورد نظر را انتخاب کنید.».
    'account-bank-invalid': { seed, open, steps: [tabTo('بانک‌ها'), textButton('افزودن حساب جدید به «بانک‌ها» +'), blur, textButton('ثبت و ذخیره بانک'), blur], target: FORM },
    // «انتخاب بانک» (فهرست ۴۲ بانک).
    'account-bank-picker': { seed, open, steps: [tabTo('بانک‌ها'), textButton('افزودن حساب جدید به «بانک‌ها» +'), blur,
      async (page) => { await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.includes('برای انتخاب بانک اینجا کلیک کنید')).click()); await wait(700); }, blur], target: TOP_FIXED },
    // بانک ملت + شماره حساب + عنوان + مانده.
    'account-bank-filled': { seed, open, steps: [tabTo('بانک‌ها'), textButton('افزودن حساب جدید به «بانک‌ها» +'), blur,
      async (page) => { await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.includes('برای انتخاب بانک اینجا کلیک کنید')).click()); await wait(700); },
      async (page) => { await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.getAttribute('aria-label') === 'انتخاب ملت').click()); await wait(700); },
      type('0123456789', '0099123456'), type('مثلاً جاری، پس‌انداز، حقوق، شخصی...', 'حقوق'), type('0', '2500000'), closeKeypad, blur], target: FORM },
    // ⋮ → «حذف» «علی رضایی» ⇒ پنجرهٔ وسط «حذف «علی رضایی»؟».
    'account-delete-dialog': { seed, open, steps: [tabTo('اشخاص'), menuOf('علی رضایی'), textButton('حذف')], target: TOP_FIXED },
    // «تأیید و حذف» ⇒ پرسش 004 «آیا از حذف این حساب یا سرفصل اطمینان دارید؟».
    'account-delete-confirm': { seed, open, steps: [tabTo('اشخاص'), menuOf('علی رضایی'), textButton('حذف'), textButton('تأیید و حذف')], target: '[...document.querySelectorAll("[data-hn-dialog]")].pop()' },
    // حذف سرفصل پیش‌فرض قفل‌شده ⇒ پیام 004 «این سرفصل قفل است …».
    'account-delete-locked': { seed, open, steps: [expand('اغذیه'), menuOf('خرید روزانه و سوپرمارکت'), textButton('حذف'), textButton('تأیید و حذف')], target: '[...document.querySelectorAll("[data-hn-dialog]")].pop()' },
  }),
};
