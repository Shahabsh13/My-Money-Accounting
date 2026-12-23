/* Phase C, slice C-4 — write actions of «مدیریت چک‌ها» (B9 in 067-inline.js with 142/143/144 and the 004 confirm). Names match
 * ChequeActionsScreenshotTest. Synthetic fixture cheques/cheques-reference.json (browser today 1405/09/19). A user taps a card
 * button: «تایید پاس‌شدن و کسر از حساب» (pass dialog + 142 date row), «تایید وصول به حساب» (`Mr` picker + 142 row), «تغییر وضعیت»
 * («وضعیت چک N»), «تغییر وضعیت» on the locked cheque (amber 143 notice), «تسویه یا لغو مانده» (144 «پیگیری برگشت چک»), its
 * «ثبت پرداخت جایگزین» form and «لغو ثبت پرداخت با حساب دیگر» (004 confirm). Nothing writes storage directly. */
const { seed } = require('../seeds/cheques.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('چک‌ها و اسناد صیادی');
/** Taps the button labelled `label` (exact text) in the card whose title is `title`. */
const cardButton = (title, label) => async (page) => {
  await page.evaluate(([t, l]) => {
    const heading = [...document.querySelectorAll('main *')].find((e) => [...e.childNodes].some((c) => c.nodeType === 3 && c.textContent.trim() === t));
    let card = heading;
    while (card && ![...card.querySelectorAll('button')].some((b) => b.textContent.replace(/\s+/g, ' ').trim() === l)) card = card.parentElement;
    const b = card && [...card.querySelectorAll('button')].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l} in ${t}`);
    b.click();
  }, [title, label]);
  await wait(900);
};
const anyButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim().startsWith(l));
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(900);
};
const TOP = "[...document.querySelectorAll('div.fixed, [data-hn-dialog], [role=dialog]')].filter((d) => d.getBoundingClientRect().height > 200).pop() || document.body";

module.exports = {
  clock: 'Thu 2026-12-10 11:00 AM (UTC+03:30)', // 1405/09/19 Tehran
  jobs: () => ({
    'cheque-pass': { seed, open, steps: [cardButton('چک اجاره دی', 'تایید پاس‌شدن و کسر از حساب')], target: TOP },
    'cheque-clear': { seed, open, steps: [cardButton('چک فروش به علی', 'تایید وصول به حساب')], target: TOP },
    'cheque-status': { seed, open, steps: [cardButton('چک رضا', 'تغییر وضعیت')], target: TOP },
    'cheque-lock': { seed, open, steps: [cardButton('چک با حساب جایگزین', 'تغییر وضعیت')], target: 'document.body' },
    'cheque-return': { seed, open, steps: [cardButton('چک برگشتی خرید', 'تسویه یا لغو مانده')], target: TOP },
    'cheque-payment': { seed, open, steps: [cardButton('چک برگشتی خرید', 'تسویه یا لغو مانده'), anyButton('ثبت پرداخت جایگزین')], target: TOP },
    'cheque-confirm': { seed, open, steps: [cardButton('چک با حساب جایگزین', 'لغو ثبت پرداخت با حساب دیگر')], target: TOP },
  }),
};
