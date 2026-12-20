/* Calendar date picker `Nk` of the add form (5e-3b, alignment A-2) — names match JalaliDatePickerSheetScreenshotTest:
 * today 1405/09/18 with today pending (dark), and the same picker under an active fiscal year ending 1405/09/10, so the form's
 * date and the picker's limit are 1405/09/10 (light; days after it disabled). Synthetic seed, no user data. */
const { BASE } = require('../seeds/base.cjs');
const { wait } = require('../lib/actions.cjs');

const limited = {
  ...BASE,
  'hesabno:fiscal_years': JSON.stringify([{ id: 'fy-1405', title: 'سال مالی ۱۴۰۵', startDate: '1405/01/01', endDate: '1405/09/10', status: 'open' }]),
  'hesabno:active_fiscal_year_id': 'fy-1405',
};
const open = async (page) => {
  await page.getByText('پرداخت', { exact: true }).first().click(); await wait(1200);
  await page.evaluate(() => { const k = [...document.querySelectorAll('[data-hesabno-amount-keyboard-ui] button')].find((b) => b.textContent.trim() === '×'); if (k) k.click(); });
  await wait(700);
  await page.locator('#tx-date-input').click(); // the date row (B0) opens the calendar on a user tap
  await wait(900);
};

module.exports = {
  clock: 'Wed 2026-12-09 11:00 AM (UTC+03:30)', // 1405/09/18 Tehran
  jobs: (theme) => ({
    'date-picker': { seed: theme === 'light' ? limited : BASE, open, target: "[...document.querySelectorAll('div.fixed')].pop()" },
  }),
};
