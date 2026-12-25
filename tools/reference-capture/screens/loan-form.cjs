/* Phase C, slice C-5b — add/edit form of «وام‌ها و تسهیلات» / «خرید و اقساط» (`_q` in 067-inline.js; of the loan-form patch
 * scripts 112/113/114/128/137/193 only 193's «الگوهای پرکاربرد سریع» hiding is live, the others look for form headings 067 no longer
 * renders). Names match LoanFormScreenshotTest. Synthetic fixture loans/loans-reference.json (browser today 1405/09/19, no accounts).
 * A user taps «ثبت وام جدید» / «ثبت خرید / قسط جدید», types into the fields (React value setter + input event, like typing), toggles
 * boxes, taps the submit button or the edit button of «قرض از علی». Nothing writes storage directly. */
const { seed } = require('../seeds/loans.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('وام و خریدهای اقساطی');
const purchases = async (page) => { await page.getByText('خرید و اقساط', { exact: true }).first().click(); await wait(900); };
const add = async (page) => {
  await page.evaluate(() => [...document.querySelectorAll('main button')].find((b) => /ثبت (وام|قسط) جدید/.test(b.textContent)).click());
  await wait(1200);
};
const edit = (card) => async (page) => {
  await page.evaluate((c) => {
    const heading = [...document.querySelectorAll('main *')].find((e) => [...e.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim() === c));
    let node = heading;
    while (node && !node.querySelector('button[title="ویرایش وام"], button[title="ویرایش"]')) node = node.parentElement;
    const b = node && (node.querySelector('button[title="ویرایش وام"]') || node.querySelector('button[title="ویرایش"]'));
    if (!b) throw new Error(`no edit button in ${c}`);
    b.click();
  }, card);
  await wait(1200);
};
/** Types `value` into the form input whose placeholder contains `placeholder`. */
const type = (placeholder, value) => async (page) => {
  await page.evaluate(([ph, v]) => {
    const input = [...document.querySelectorAll('div.fixed input')].find((i) => (i.placeholder || '').includes(ph));
    if (!input) throw new Error(`no input ${ph}`);
    const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
    setter.call(input, v);
    input.dispatchEvent(new Event('input', { bubbles: true }));
  }, [placeholder, value]);
  await wait(250);
};
/** Taps the toggle box whose text contains `text`. */
const toggle = (text) => async (page) => {
  await page.evaluate((t) => {
    const box = [...document.querySelectorAll('div.fixed div.cursor-pointer')].filter((d) => d.textContent.includes(t)).pop();
    if (!box) throw new Error(`no toggle ${t}`);
    box.click();
  }, text);
  await wait(500);
};
const confirm = async (page) => {
  await page.evaluate(() => [...document.querySelectorAll('div.fixed button')].find((b) => b.textContent.trim() === 'متوجه شدم، تایید').click());
  await wait(500);
};
const submit = async (page) => {
  await page.evaluate(() => [...document.querySelectorAll('div.fixed button')].find((b) => b.className.includes('bg-emerald-600')).click());
  await wait(600);
};
/** Scrolls the form's scroll area to the end, or so that the element with `text` is at its top. */
const scroll = (text) => async (page) => {
  await page.evaluate((t) => {
    const form = document.querySelector('div.fixed form');
    if (!t) { form.scrollTop = form.scrollHeight; return; }
    const el = [...form.querySelectorAll('span')].find((s) => s.textContent.trim() === t);
    form.scrollTop += el.getBoundingClientRect().top - form.getBoundingClientRect().top - 15;
  }, text);
  await wait(400);
};

const FORM = "[...document.querySelectorAll('div.fixed.inset-0')].filter((d) => d.getBoundingClientRect().height > 500).pop()";
const TOP = "[...document.querySelectorAll('div.fixed.inset-0')].pop()";
const filled = [
  type('وام مسکن', 'وام خرید خودرو'),
  type('۵۰,۰۰۰,۰۰۰', '120000000'),
  type('مبلغ قسط', '11000000'),
  toggle('بانک در ابتدا کارمزد'),
  type('۲,۰۰۰,۰۰۰', '2000000'),
];

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    'loan-form-new': { seed, open, steps: [add], target: FORM },
    'loan-form-end': { seed, open, steps: [add, scroll(null)], target: FORM },
    'loan-form-filled': { seed, open, steps: [add, ...filled, scroll('حساب بانکی و وضعیت واریز')], target: FORM },
    'loan-form-filled-end': { seed, open, steps: [add, ...filled, scroll(null)], target: FORM },
    'loan-form-error': { seed, open, steps: [add, submit], target: FORM },
    'loan-form-spent': { seed, open, steps: [add, toggle('مبلغ وام قبلاً خرج شده است')], target: TOP },
    'loan-form-purchase': {
      seed, open, steps: [purchases, add, type('۵۰,۰۰۰,۰۰۰', '60000000'), type('۳,۰۰۰,۰۰۰', '12000000'), scroll('پیش‌پرداخت نقدی اولیه')], target: FORM,
    },
    'loan-form-spent-on': { seed, open, steps: [add, toggle('مبلغ وام قبلاً خرج شده است'), confirm, scroll('حساب بانکی و وضعیت واریز')], target: FORM },
    'loan-form-lottery': { seed, open, steps: [purchases, edit('صندوق فامیلی'), toggle('کل مبلغ قرعه‌کشی'), scroll('وضعیت و نوبت قرعه‌کشی')], target: FORM },
    'loan-form-edit': { seed, open, steps: [edit('قرض از علی')], target: FORM },
  }),
};
