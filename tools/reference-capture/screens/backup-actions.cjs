/* Backup slice (installed build, owner decision 2026-12-29 15:48): the restore analysis panel of vq after choosing a file
 * (`window.__hesabnoAnalyzeParmisFile(File)` = the same `A` the device picker runs), the rejected-file alert, the PIN dialog
 * of a reset with an active lock (108 `requestResetPin`) and the 205 «بازگرداندن داده‌های قبل از آخرین ریست» button.
 * Synthetic data only. Names match BackupActionsScreenshotTest. */
const { seed, S } = require('../seeds/backup.cjs');
const { more, button } = require('../lib/actions.cjs');

const BOX = "[...document.querySelectorAll('h2')].find(h=>h.textContent==='پشتیبان‌گیری و بازیابی داده‌ها').closest('div.fixed')";
const PIN = "document.getElementById('hesabno-reset-pin-dialog')";
const openBackup = more('پشتیبان‌گیری و بازیابی داده‌ها');

const KEYS = [
  'hesabno:accounts_v5', 'hesabno:accounts', 'hesabno:transactions', 'hesabno:checks', 'hesabno:loans', 'hesabno:installments',
  'hesabno:recurring_rules', 'hesabno:budgets', 'hesabno:fiscal_years', 'hesabno:active_fiscal_year_id', 'hesabno:shortcuts',
  'hesabno:familyMembers', 'hesabno:family_members', 'hesabno:projects', 'hesabno:homeWidgets', 'hesabno:projectMeta',
  'hesabno:familyMemberMeta', 'hesabno:payambank:inbox', 'hesabno:payambank:custom_patterns', 'hesabno:user_profile',
  'hesabno:local_snapshots', 'hesabno:last_backup_date', 'hesabno:exported_files', 'hesabno:check_settlement_dates',
];
const accounts = S.accounts.concat([
  { id: 901, group: 'bank', code: '1099', name: 'بانک سامان', parentId: null, active: true },
  { id: 902, group: 'expense', code: '599', name: 'تعمیرات منزل', parentId: null, active: true },
]);
const transactions = [
  { id: 11, documentNumber: 1, title: 'تعمیر یخچال', amount: 3000000, date: '1405/08/15', type: 'expense', account: 'بانک سامان', category: 'تعمیرات منزل' },
  { id: 12, documentNumber: 2, title: 'حقوق آبان', amount: 46000000, date: '1405/08/01', type: 'income', account: 'ملت', category: 'حقوق' },
];
const storageData = Object.fromEntries(KEYS.map((k) => [k, null]));
storageData['hesabno:accounts_v5'] = JSON.stringify(accounts);
storageData['hesabno:transactions'] = JSON.stringify(transactions);
const FILES = {
  replace: JSON.stringify({ version: '5.1', currency: 'rial', accounts, transactions, storageData }),
  merge: JSON.stringify({ version: '5.1', accounts, transactions }),
  invalid: JSON.stringify({ version: '9.0', accounts: [], transactions: [] }),
};
const analyze = (kind) => async (page) => {
  await page.evaluate((text) => window.__hesabnoAnalyzeParmisFile(new File([text], 'My-Money-Backup.json', { type: 'application/json' })), FILES[kind]);
  await page.waitForTimeout(400);
};
const scrollTo = (text) => async (page) => page.evaluate((t) => {
  const el = [...document.querySelectorAll('button,h4,span,p')].find((e) => e.textContent.trim() === t);
  if (el) el.scrollIntoView({ block: 'start' });
}, text);
const press = (t) => async (page) => { await page.evaluate((x) => [...document.querySelectorAll('button')].find((b) => b.textContent.trim() === x).click(), t); await page.waitForTimeout(300); };
const LOCKED = { 'hesabno:lock': 'true', 'hesabno:pin': '1234' };
/* A seeded lock opens the 067 start-up lock above everything (the page underneath is inert), so the lock is written only
 * after the backup window is open: 108 `requestResetPin` reads hesabno:lock/hesabno:pin at the moment of the reset. */
const lockNow = async (page) => page.evaluate((kv) => { for (const [k, v] of Object.entries(kv)) localStorage.setItem(k, v); }, LOCKED);

module.exports = {
  files: FILES,
  clock: 'Sun 2026-12-13 11:00 AM (UTC+03:30)',
  jobs: () => ({
    'backup-analysis-replace': { seed: seed(), open: openBackup, steps: [button('بازیابی و معادل‌سازی'), analyze('replace'), scrollTo('سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓')], target: BOX },
    'backup-analysis-merge': { seed: seed(), open: openBackup, steps: [button('بازیابی و معادل‌سازی'), analyze('merge'), scrollTo('سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓')], target: BOX },
    'backup-analysis-bottom': {
      seed: seed(), open: openBackup,
      steps: [button('بازیابی و معادل‌سازی'), analyze('merge'), button('مشاهده نمونه اسناد استخراج‌شده (۲ نمونه)'), scrollTo('تأیید و ادغام اسناد در برنامه')],
      target: BOX,
    },
    'backup-rejected': { seed: seed(), open: openBackup, steps: [button('بازیابی و معادل‌سازی'), analyze('invalid')], target: BOX },
    'backup-pin': { seed: seed(), open: openBackup, steps: [lockNow, button('ریست برنامه'), press('ریست بدون پشتیبان')], target: PIN },
    'backup-pin-error': {
      seed: seed(), open: openBackup,
      steps: [lockNow, button('ریست برنامه'), press('ریست بدون پشتیبان'), async (page) => { await page.fill('#hesabno-reset-pin-input', '9999'); await page.click('[data-hesabno-reset-pin-submit]'); }],
      target: PIN,
    },
    // B152: 205 looks for the old reset titles («صفر کردن داده‌ها» …) but 078 titles the card «ریست برنامه» (and rewrites it back on
    // every DOM change), so WebView never shows the button. To photograph 205's own styling this step appends exactly the button 205
    // builds (same element, class and text) to the row 205 picks (`title.parentElement.parentElement.parentElement`).
    'backup-safety': {
      seed: seed({ extra: { 'hesabno:reset_safety_backup': JSON.stringify(storageData) } }), open: openBackup,
      steps: [async (page) => {
        await page.evaluate(() => {
          const title = [...document.querySelectorAll('h4')].find((n) => n.textContent.trim() === 'ریست برنامه');
          const row = title && title.parentElement && title.parentElement.parentElement && title.parentElement.parentElement.parentElement;
          if (!row || document.querySelector('[data-reset-safety-restore]')) return;
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.dataset.resetSafetyRestore = 'true';
          btn.className = 'mt-2 w-full rounded-xl border border-emerald-500/40 bg-emerald-500/10 px-3 py-2 text-xs font-bold text-emerald-600';
          btn.textContent = 'بازگرداندن داده‌های قبل از آخرین ریست';
          row.appendChild(btn);
        });
        await page.waitForTimeout(300);
      }],
      target: BOX,
    },
  }),
};
