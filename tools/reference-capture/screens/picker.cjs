/* Tree account picker «پرداخت به:» (5e-1/5e-3d, alignment A-2) — name matches AccountPickerScreenshotTest: default chart of
 * accounts (created by the app on first run), «میوه و سبزیجات» pinned and chosen, then the picker opened again (selected row,
 * pinned chip, «اغذیه» open). The Native test's extra synthetic parent «سرفصل بی‌زیرمجموعه» is not in the default chart, so only
 * the rows down to «البسه و پوشاک» pair. All taps act like a user's (pin writes only the throwaway browser's storage). */
const { BASE } = require('../seeds/base.cjs');
const { wait } = require('../lib/actions.cjs');

const seed = { ...BASE };
delete seed['hesabno:default_accounts_v2']; // let the WebView create its default chart of accounts

const sheet = "[...document.querySelectorAll('div.fixed')].pop()";
const closeKeypad = async (page) => {
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
};
const openPicker = async (page) => {
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => /انتخاب سرفصل \/ شخص|میوه و سبزیجات/.test(b.innerText) && !b.closest('div.fixed')).click());
  await wait(1000);
};
const row = (name) => `[...${sheet}.querySelectorAll('p')].filter((p) => p.innerText.trim() === '${name}').pop().closest('div.cursor-pointer')`;
const open = async (page) => {
  await page.getByText('پرداخت', { exact: true }).first().click(); await wait(1200);
  await closeKeypad(page);
  await openPicker(page);
  await page.evaluate(`[...${sheet}.querySelectorAll('button')].find((b) => b.innerText.includes('اغذیه')).click()`); await wait(800);
  await page.evaluate(`${row('میوه و سبزیجات')}.querySelector('button[title="سنجاق‌کردن"]').click()`); await wait(800);
  await page.evaluate(`${row('میوه و سبزیجات')}.click()`); await wait(1000);
  await closeKeypad(page);
  await openPicker(page);
};

module.exports = {
  clock: 'Wed 2026-12-09 11:00 AM (UTC+03:30)',
  jobs: () => ({
    'add-picker': { seed, open, target: sheet },
  }),
};
