/* «سرفصل حساب‌ها» (step 5f, `I9`) — names match AccountsScreenScreenshotTest: expense tree with «اغذیه» expanded and the ⋮ menu
 * of «میوه و سبزیجات» open; asset list with the ⋮ menu of «ویلا و باغ» open. Synthetic fixture accounts/accounts-page-reference.json. */
const { seed } = require('../seeds/accounts.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('سرفصل حساب‌ها');
const tabTo = (label) => async (page) => { await page.getByText(label, { exact: true }).first().click(); await wait(700); };
const expand = (name) => async (page) => { await page.getByText(name, { exact: true }).first().click(); await wait(700); };
// ⋮ of the row whose name is exactly `name`: the last button in the nearest row container holding that text.
const menuOf = (name) => async (page) => {
  await page.evaluate((n) => {
    const label = [...document.querySelectorAll('main *')].find((e) => [...e.childNodes].some((c) => c.nodeType === 3 && c.textContent.trim() === n));
    let row = label;
    while (row && !(row.querySelectorAll('button').length && row.querySelector('svg.lucide-ellipsis-vertical, svg.lucide-more-vertical'))) row = row.parentElement;
    const btn = row && row.querySelector('svg.lucide-ellipsis-vertical, svg.lucide-more-vertical').closest('button');
    if (btn) btn.click();
  }, name);
  await wait(800);
};

module.exports = {
  jobs: () => ({
    'accounts-expense': { seed, open, steps: [tabTo('هزینه‌ها'), expand('اغذیه'), menuOf('میوه و سبزیجات')], target: 'document.body' },
    'accounts-asset': { seed, open, steps: [tabTo('دارایی‌ها'), menuOf('ویلا و باغ')], target: 'document.body' },
  }),
};
