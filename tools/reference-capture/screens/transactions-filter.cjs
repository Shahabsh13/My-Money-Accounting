/* Phase C, slice C-1c — «فیلتر تراکنش» of «دفتر تراکنش‌ها و اسناد» (F9/ul in 067-inline.js; seed9, browser today 1405/09/16).
 * Names match TransactionFilterScreenshotTest. A user taps the header filter button (bottom sheet), «فیلتر پیشرفته»
 * (full-page advanced view), a date field (two-step range picker `ul`), then «اعمال فیلتر» (list with the purple
 * «N فیلتر روی لیست اسناد اعمال شده است» banner and the amber filter button). Nothing writes storage directly. */
const { seed } = require('../seeds/transactions.cjs');
const { tab, wait } = require('../lib/actions.cjs');

const open = tab('تراکنش‌ها');
const filterButton = async (page) => {
  await page.evaluate(() => {
    const b = document.querySelector('button[title="فیلتر تراکنش‌ها"], button[title^="فیلترهای فعال"]');
    if (!b) throw new Error('no filter button');
    b.click();
  });
  await wait(700);
};
const textButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(700);
};
/** Toggles the checkbox row whose label is `label` (the `z` component is a <label onClick>). */
const toggle = (label) => async (page) => {
  await page.evaluate((l) => {
    const el = [...document.querySelectorAll('label')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!el) throw new Error(`no toggle ${l}`);
    el.click();
  }, label);
  await wait(400);
};
const dateField = (label) => async (page) => {
  await page.evaluate((l) => document.querySelector(`input[aria-label="${l}"]`).parentElement.click(), label);
  await wait(800);
};
/** Taps day `d` of the shown month in the range picker. */
const day = (d) => async (page) => {
  await page.evaluate((n) => {
    const fa = String(n).replace(/\d/g, (c) => '۰۱۲۳۴۵۶۷۸۹'[c]);
    const b = [...document.querySelectorAll('[data-hesabno-range-picker] button')].find((x) => x.textContent.trim() === fa);
    if (!b) throw new Error(`no day ${n}`);
    b.click();
  }, d);
  await wait(500);
};
const scrollTopAll = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.querySelectorAll('*').forEach((el) => { el.scrollTop = 0; }); });
const scrollEndAll = async (page) => page.evaluate(() => { document.querySelectorAll('*').forEach((el) => { if (el.scrollHeight > el.clientHeight + 2) el.scrollTop = el.scrollHeight; }); });
const TOP_FIXED = "[...document.querySelectorAll('div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)', // 1405/09/16 Tehran
  jobs: () => ({
    // برگهٔ پایین «فیلتر تراکنش» با پیش‌فرض‌ها.
    'tx-filter-sheet': { seed, open, steps: [filterButton], target: TOP_FIXED },
    // نمای کامل «فیلتر پیشرفته».
    'tx-filter-advanced': { seed, open, steps: [filterButton, textButton('فیلتر پیشرفته')], target: "document.querySelector('.hesabno-advanced-filter')" },
    // انتهای نمای پیشرفته (پروژه، اعضا، پیوست). WebView: ناحیهٔ اسکرول ۵۱۰px است (B43، 087 آن را برگهٔ «انتخاب پروژه» می‌پندارد).
    'tx-filter-advanced-end': { seed, open, steps: [filterButton, textButton('فیلتر پیشرفته'), scrollEndAll], target: "document.querySelector('.hesabno-advanced-filter')" },
    // انتخابگر بازه از «از تاریخ» برگه، پس از لمس روز ۱۰ (مرحلهٔ ۲).
    'tx-filter-range': { seed, open, steps: [filterButton, dateField('از تاریخ'), day(10)], target: "document.querySelector('[data-hesabno-range-picker]')" },
    // برگه پس از «انتقال» خاموش و بازهٔ ۱۰ تا ۱۶ آذر.
    'tx-filter-sheet-filled': { seed, open, steps: [filterButton, toggle('انتقال'), dateField('از تاریخ'), day(10), day(16)], target: TOP_FIXED },
    // فهرست با دو فیلتر اعمال‌شده (نوار بنفش و دکمهٔ کهربایی).
    'tx-filter-active': { seed, open, steps: [filterButton, toggle('انتقال'), dateField('از تاریخ'), day(10), day(16), textButton('اعمال فیلتر'), scrollTopAll], target: 'document.body' },
  }),
};
