/* Synthetic seed for item 7 «پشتیبان‌گیری و بازیابی» (vq) and «فایل‌های خروجی» (yq). Exported files = committed synthetic fixture. */
const { BASE, fixture } = require('./base.cjs');
const S = require('./fiscal.cjs');

const exported = fixture('backup/exported-files-reference.json').exportedFiles;
const accounts = JSON.stringify(S.accounts);

function seed({ lastBackup = true, files = true, extra = {} } = {}) {
  return {
    ...BASE,
    'hesabno:accounts_v5': accounts,
    'hesabno:accounts': accounts,
    'hesabno:transactions': JSON.stringify(S.tx),
    ...(lastBackup ? { 'hesabno:last_backup_date': '۲۰ آذر ۱۴۰۵، ۱۴:۳۲' } : {}),
    ...(files ? { 'hesabno:exported_files': exported } : {}),
    ...extra,
  };
}

module.exports = { seed, exported, S };
