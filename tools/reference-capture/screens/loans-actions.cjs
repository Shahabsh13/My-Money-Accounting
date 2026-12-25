/* Phase C, slice C-5 — write actions of «وام‌ها و تسهیلات» / «خرید و اقساط» (`Sq` in 067-inline.js with the 194 lock and the 004
 * alert). Names match LoanActionsScreenshotTest. Synthetic fixture loans/loans-reference.json (browser today 1405/09/19). A user taps:
 * «پرداخت» on the first unpaid row of «وام مسکن» (pay dialog «پرداخت و تسویه قسط»), the undo button of its first paid row
 * («لغو وضعیت پرداخت قسط»), «ثبت دریافت وجه قرعه» on «صندوق فامیلی», the trash of «قرض از علی» («حذف قرض از علی»), and the trash
 * of «وام مسکن» while a document is linked to it (194 alert through 004). Nothing writes storage directly. */
const { seed } = require('../seeds/loans.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('وام و خریدهای اقساطی');
const text = (label) => async (page) => { await page.getByText(label, { exact: true }).first().click(); await wait(900); };
/** Taps the button whose title is `title` (or exact text `label`) inside the card titled `card`. */
const cardButton = (card, { title, label }) => async (page) => {
  await page.evaluate(([c, t, l]) => {
    const heading = [...document.querySelectorAll('main *')].find((e) => [...e.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim() === c));
    const match = (b) => (t ? b.getAttribute('title') === t : b.textContent.replace(/\s+/g, ' ').trim() === l);
    let node = heading;
    while (node && ![...node.querySelectorAll('button')].some(match)) node = node.parentElement;
    const b = node && [...node.querySelectorAll('button')].find(match);
    if (!b) throw new Error(`no button ${t || l} in ${c}`);
    b.click();
  }, [card, title || null, label || null]);
  await wait(900);
};
/** First row button: «پرداخت» (exact text) or the paid-row undo (title «لغو پرداخت قسط»). */
const rowButton = ({ title, label }) => async (page) => {
  await page.evaluate(([t, l]) => {
    const b = [...document.querySelectorAll('main button')].find((x) => (t ? x.getAttribute('title') === t : x.textContent.replace(/\s+/g, ' ').trim() === l));
    if (!b) throw new Error(`no row button ${t || l}`);
    b.click();
  }, [title || null, label || null]);
  await wait(900);
};
const schedule = text('مشاهده و تسویه اقساط این وام');
const purchases = text('خرید و اقساط');
const linkedSeed = {
  ...seed,
  'hesabno:transactions': JSON.stringify([{ id: 9001, documentNumber: 1, amount: 10000000, type: 'expense', account: 'بانک ملی', category: 'پرداخت قسط وام',
    date: '1405/02/08', description: 'پرداخت قسط ۱ از ۱۲ وام مسکن', title: 'پرداخت قسط ۱ از ۱۲ وام مسکن', isLoanTransaction: true, loanId: 1, installmentId: 1000 }]),
};
const TOP = "[...document.querySelectorAll('div.fixed, [data-hn-dialog], [role=dialog]')].filter((d) => d.getBoundingClientRect().height > 120).pop() || document.body";

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    'loan-pay': { seed, open, steps: [schedule, rowButton({ label: 'پرداخت' })], target: TOP },
    'loan-cancel': { seed, open, steps: [schedule, rowButton({ title: 'لغو پرداخت قسط' })], target: TOP },
    'loan-lottery': { seed, open, steps: [purchases, cardButton('صندوق فامیلی', { label: 'ثبت دریافت وجه قرعه' })], target: TOP },
    'loan-delete': { seed, open, steps: [cardButton('قرض از علی', { title: 'حذف وام' })], target: TOP },
    'loan-locked': { seed: linkedSeed, open, steps: [cardButton('وام مسکن', { title: 'حذف وام' })], target: TOP },
  }),
};
