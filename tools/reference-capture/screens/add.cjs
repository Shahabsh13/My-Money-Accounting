/* Add-transaction form (steps 5d/5e) — names match AddTransactionScreenScreenshotTest: expense form with the «amount missing»
 * error (seed9, doc #14, today 1405/09/17) and the amount keypad with «1234567» typed (empty data, doc #1, today 1405/09/18). */
const { BASE } = require('../seeds/base.cjs');
const { seed } = require('../seeds/transactions.cjs');
const { wait } = require('../lib/actions.cjs');

const openExpense = async (page) => { await page.getByText('پرداخت', { exact: true }).first().click(); await wait(1200); };
// The keypad (225/235) opens by itself and covers the submit bar, so a user closes it (×) before tapping «ثبت». A JS click on the
// covered button does not show the errors. After the failed submit 067 focuses the amount input, which opens the keypad again; it
// is closed once more so the form with its inline errors (amount section, «پرداخت به:», «از حساب:») is photographed.
const closeKeypad = async (page) => {
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
};
const submit = async (page) => { await closeKeypad(page); await page.getByRole('button', { name: 'ثبت سند هزینه' }).click(); await wait(1200); await closeKeypad(page); };
// The keypad (225/235) opens by itself on a new form; its digit keys are tapped like a user would.
const keypad = async (page) => {
  for (const d of '۱۲۳۴۵۶۷') {
    await page.evaluate((k) => [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === k).click(), d);
    await wait(120);
  }
};

module.exports = {
  jobs: () => ({
    'add-expense': { seed, clock: '2026-12-08T11:00:00+03:30', open: openExpense, steps: [submit], target: 'document.body' },
    'add-keypad': { seed: BASE, clock: '2026-12-09T11:00:00+03:30', open: openExpense, steps: [keypad], target: 'document.body' },
  }),
};
