/* Phase C, slice C-4b — «چک صیادی» method of the document form (seed9, browser today 1405/09/16). Names match
 * CheckFormScreenshotTest: the new expense and income forms after tapping «چک صیادی» (096 picks today as the due date), the
 * expense form scrolled to the cheque section, the open «گزینه‌ها و امکانات بیشتر» with the moved status field (115) and the
 * «وضعیت چک» sheet, the expense form after «وصول شده» (cheque-book bank row), the income form after «وصول شده» (deposit box), and
 * an empty submit (inline errors). Everything is tapped like a user; nothing writes storage directly. */
const { seed } = require('../seeds/transactions.cjs');
const { wait } = require('../lib/actions.cjs');

const open = (label) => async (page) => { await page.getByText(label, { exact: true }).first().click(); await wait(1200); };
const closeKeypad = async (page) => {
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
};
const button = (label, scope = 'main') => async (page) => {
  await page.evaluate(([l, s]) => {
    const b = [...document.querySelectorAll(`${s} button`)].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, [label, scope]);
  await wait(800);
};
const scrollTopAll = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.querySelectorAll('*').forEach((el) => { el.scrollTop = 0; }); });
const scrollToText = (text) => async (page) => {
  await page.evaluate((t) => {
    const el = [...document.querySelectorAll('main *')].find((x) => x.children.length === 0 && x.textContent.replace(/\s+/g, ' ').trim() === t);
    if (!el) throw new Error(`no text ${t}`);
    el.scrollIntoView({ block: 'start' });
  }, text);
  await wait(500);
};
const check = [closeKeypad, button('چک صیادی'), wait.bind(null, 400), scrollTopAll];
const more = button('گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)');
const status = async (page) => {
  await page.evaluate(() => {
    const b = [...document.querySelectorAll('[data-hesabno-check-status-copy] button')][0];
    if (!b) throw new Error('no status copy');
    b.click();
  });
  await wait(700);
};
const pick = (label) => async (page) => { await button(label, 'div.fixed')(page); };
const submit = async (page) => {
  await page.evaluate(() => { const b = document.querySelector('main button[type=submit]'); b.click(); });
  await wait(900);
};
const TOP = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)', // 1405/09/16 Tehran
  jobs: () => ({
    'check-form-expense': { seed, open: open('پرداخت'), steps: check, target: 'document.body' },
    'check-form-income': { seed, open: open('دریافت'), steps: check, target: 'document.body' },
    'check-form-section': { seed, open: open('پرداخت'), steps: [...check, scrollToText('مشخصات چک صیادی')], target: 'document.body' },
    'check-form-income-section': { seed, open: open('دریافت'), steps: [...check, scrollToText('مشخصات چک صیادی')], target: 'document.body' },
    'check-form-status': { seed, open: open('پرداخت'), steps: [...check, more, status], target: TOP },
    'check-form-more': { seed, open: open('پرداخت'), steps: [...check, more, scrollToText('وضعیت چک *')], target: 'document.body' },
    'check-form-cleared-expense': {
      seed, open: open('پرداخت'), steps: [...check, more, status, pick('وصول شده'), scrollTopAll, scrollToText('مسیر حساب‌ها')], target: 'document.body',
    },
    'check-form-cleared-income': {
      seed, open: open('دریافت'), steps: [...check, more, status, pick('وصول شده'), scrollToText('مشخصات چک صیادی')], target: 'document.body',
    },
    'check-form-errors': { seed, open: open('پرداخت'), steps: [...check, submit, scrollToText('مشخصات چک صیادی')], target: 'document.body' },
  }),
};
