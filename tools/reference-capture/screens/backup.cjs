/* Item 7: «پشتیبان‌گیری و بازیابی» (vq) and «فایل‌های خروجی» (yq) — names match Backup/ExportedFilesScreenScreenshotTest. */
const { seed } = require('../seeds/backup.cjs');
const { more, button, TOP_FIXED } = require('../lib/actions.cjs');

const BOX = "[...document.querySelectorAll('h2')].find(h=>h.textContent==='پشتیبان‌گیری و بازیابی داده‌ها').closest('div.fixed')";
const EXP = "[...document.querySelectorAll('h1')].find(h=>h.textContent.includes('فایل‌های خروجی و بایگانی')).closest('div.fixed')";
const scrollBox = async (page) => page.evaluate(() => {
  const h = [...document.querySelectorAll('h2')].find((x) => x.textContent === 'پشتیبان‌گیری و بازیابی داده‌ها');
  const box = h.closest('.rounded-none');
  [box, ...box.querySelectorAll('*')].forEach((e) => { if (e.scrollHeight > e.clientHeight + 2) e.scrollTop = e.scrollHeight; });
});
const none = { notifications: false, sms: false, camera: false, storage: false };
const openBackup = more('پشتیبان‌گیری و بازیابی داده‌ها');
const openExported = more('فایل‌های خروجی و گزارش‌ها');
const viewer = (title) => async (page) => page.evaluate((t) => [...document.querySelectorAll('h4')].find((h) => h.textContent === t).click(), title);

module.exports = {
  clock: '2026-12-13T11:00:00+03:30', // 1405/09/22 Tehran: «دیروز/امروز» labels as in the item 7 references
  jobs: () => ({
    backup: { seed: seed(), open: openBackup, target: BOX },
    'backup-empty': { seed: seed({ lastBackup: false }), open: openBackup, target: BOX },
    'backup-bottom': { seed: seed(), open: openBackup, steps: [async (p) => p.evaluate(() => document.querySelector('[data-health-check]').click()), scrollBox], target: BOX },
    'backup-connected': {
      seed: seed(), open: openBackup, target: BOX,
      bridge: { ...none, cloud: { connected: true, fileName: 'MyMoney-GoogleDrive-Backup.json', lastSync: '1405/09/21 22:10' } },
    },
    'backup-reset': { seed: seed(), open: openBackup, steps: [button('ریست برنامه')], target: BOX },
    'backup-restore': { seed: seed(), open: openBackup, steps: [button('بازیابی و معادل‌سازی')], target: BOX },
    exported: { seed: seed(), open: openExported, target: EXP },
    'exported-empty': { seed: seed({ files: false }), open: openExported, target: EXP },
    'exported-excel': { seed: seed(), open: openExported, steps: [button('اکسل (')], target: EXP },
    'exported-table': { seed: seed(), open: openExported, steps: [viewer('صورتحساب بانک ملی')], target: TOP_FIXED },
    'exported-html': { seed: seed(), open: openExported, steps: [viewer('صورتحساب بانک ملی (PDF)')], target: TOP_FIXED },
    'exported-clear': { seed: seed(), open: openExported, steps: [async (p) => p.evaluate(() => document.querySelector('button[title="پاکسازی تمام فایل‌ها"]').click())], target: TOP_FIXED },
  }),
};
