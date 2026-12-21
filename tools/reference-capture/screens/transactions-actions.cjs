/* Phase C, slice C-1b — «دفتر تراکنش‌ها و اسناد» write actions (seed9, browser today 1405/09/16). Names match
 * TransactionActionsScreenshotTest. Each job narrows the list with the search box (a user typing) so one card fills the top of
 * the page, then taps it like a user: expanded card, list delete dialog («حذف سند شماره #N»), 201 cancel dialog («لغو اصلاحی؟»),
 * toast with «برگرداندن» after a delete, the edit form header («ویرایش …») opened by «ویرایش», its header-trash confirm
 * (`data-hesabno-delete-confirm`) and the 201 notice («این سند، سند پیوست دارد»). Nothing writes storage directly. */
const { seed } = require('../seeds/transactions.cjs');
const { tab, wait } = require('../lib/actions.cjs');

/** Types `q` into the list search box (React onChange via the native value setter + input event). */
const search = (q) => async (page) => {
  await page.locator('#transactions-global-search-input').fill(q);
  await wait(600);
};
/** Taps the collapsed card of document `id` (its header row). */
const expand = (id) => async (page) => {
  await page.evaluate((i) => document.querySelector(`#tx-card-${i} > div`).click(), id);
  await wait(600);
};
/** Taps the button in card `id` whose label is `label` (exact, after 201 relabels). */
const cardButton = (id, label) => async (page) => {
  await page.evaluate(([i, l]) => {
    const b = [...document.querySelectorAll(`#tx-card-${i} button`)].find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no button ${l} in card ${i}`);
    b.click();
  }, [id, label]);
  await wait(800);
};
const dialogButton = (label) => async (page) => {
  await page.evaluate((l) => {
    const b = [...document.querySelectorAll('[role="dialog"] button, .fixed button')].reverse().find((x) => x.textContent.replace(/\s+/g, ' ').trim() === l);
    if (!b) throw new Error(`no dialog button ${l}`);
    b.click();
  }, label);
  await wait(900);
};
/** The amount keypad (225/235) opens by itself on the form; a user closes it (×) to see the whole form. */
const closeKeypad = async (page) => {
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
};
/** Header trash of the edit form («حذف کامل سند»). */
const headerTrash = async (page) => {
  await page.evaluate(() => { const b = document.querySelector('button[title="حذف کامل سند"], button[aria-label="حذف کامل سند"]'); if (!b) throw new Error('no header trash'); b.click(); });
  await wait(800);
};
/** Submit of the edit form («ذخیره تغییرات سند #N ✓»). */
const saveEdit = async (page) => {
  await page.evaluate(() => { const b = [...document.querySelectorAll('button')].find((x) => x.textContent.includes('ذخیره تغییرات سند')); if (!b) throw new Error('no save'); b.click(); });
  await wait(400);
};
const scrollTopAll = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.querySelectorAll('*').forEach((el) => { el.scrollTop = 0; }); });
const open = tab('تراکنش‌ها');
const TOP_DIALOG = "[...document.querySelectorAll('[role=\"dialog\"], div.fixed')].pop()";

module.exports = {
  clock: 'Mon 2026-12-07 11:00 AM (UTC+03:30)', // 1405/09/16 Tehran
  jobs: () => ({
    // سند ساده با کارمزد (قبض برق #۷): جزئیات، «ویرایش»، «اصلاحی / برگشت وجه»، «حذف».
    'tx-expanded-fee': { seed, open, steps: [search('قبض'), expand(7), scrollTopAll], target: 'document.body' },
    // سند اصلاح‌شده (تاکسی #۴) و اصلاحیه (#۵): قفل 201، «سند اصلاحی #۵»، «لغو اصلاحی».
    'tx-expanded-corrected': { seed, open, steps: [search('تاکسی'), expand(4), scrollTopAll], target: 'document.body' },
    'tx-expanded-reversal': { seed, open, steps: [search('تاکسی'), expand(5), scrollTopAll], target: 'document.body' },
    // انتقال (#۳) و چک (#۱۰).
    'tx-expanded-transfer': { seed, open, steps: [search('انتقال به ملی'), expand(3), scrollTopAll], target: 'document.body' },
    'tx-expanded-check': { seed, open, steps: [search('چک اجاره'), expand(10), scrollTopAll], target: 'document.body' },
    // پنجرهٔ حذف فهرست، پنجرهٔ لغو اصلاحی 201، پیام کوتاه با «برگرداندن».
    'tx-delete-dialog': { seed, open, steps: [search('قبض'), expand(7), cardButton(7, 'حذف')], target: TOP_DIALOG },
    'tx-cancel-dialog': { seed, open, steps: [search('تاکسی'), expand(5), cardButton(5, 'لغو اصلاحی')], target: TOP_DIALOG },
    'tx-locked-notice': { seed, open, steps: [search('تاکسی'), expand(4), cardButton(4, 'ویرایش')], target: TOP_DIALOG },
    'tx-undo-toast': {
      seed, open, steps: [search('قبض'), expand(7), cardButton(7, 'حذف'), dialogButton('بله، حذف شود'), async () => wait(300)],
      target: "document.querySelector('.hn-toast')",
    },
    // فرم ویرایش از «ویرایش» کارت (#۷)، پنجرهٔ سطل سربرگ و پیام پس از ذخیره.
    'tx-edit-header': { seed, open, steps: [search('قبض'), expand(7), cardButton(7, 'ویرایش'), closeKeypad, scrollTopAll], target: 'document.body' },
    'tx-edit-delete': { seed, open, steps: [search('قبض'), expand(7), cardButton(7, 'ویرایش'), closeKeypad, headerTrash], target: TOP_DIALOG },
    'tx-edit-toast': {
      seed, open, steps: [search('قبض'), expand(7), cardButton(7, 'ویرایش'), closeKeypad, saveEdit],
      target: "document.querySelector('.hn-toast')",
    },
  }),
};
