/* Item 5: «تنظیمات پایه» (Rq) and «مدیریت دسترسی‌ها» (oq) — names match SettingsScreenScreenshotTest / PermissionsScreenScreenshotTest. */
const { BASE } = require('../seeds/base.cjs');
const { more, setStorage } = require('../lib/actions.cjs');

const SETTINGS = "document.getElementById('base-settings-back-btn').closest('div.min-h-screen')";
const PERM = "document.querySelector('[aria-label=\"بازگشت از مدیریت دسترسی‌ها\"]').closest('div.fixed')";
const granted = {
  'hesabno:permissions': JSON.stringify({ storage: true, sms: false, notifications: false, camera: false, biometrics: true, clipboard: true, clipboardGranted: true, network: true }),
  'hesabno:biometric': 'true',
};
const expand = async (page) => { await page.getByText('توضیحات و دلیل نیاز به این دسترسی').first().click(); };
const scrollList = async (page) => page.evaluate(() => { const g = [...document.querySelectorAll('div.grow.overflow-y-auto')].pop(); g.scrollTop = g.scrollHeight; });
const all = { notifications: true, sms: true, camera: true, storage: true };

module.exports = {
  jobs: () => ({
    settings: { seed: BASE, open: more('تنظیمات پایه'), target: SETTINGS },
    'settings-values': {
      seed: { ...BASE, 'hesabno:pin': '1234', 'hesabno:reminder': 'false', 'hesabno:checkAlertDays': '7', 'hesabno:numFormat': 'slash' },
      open: async (page) => { await setStorage({ 'hesabno:lock': 'true' })(page); await more('تنظیمات پایه')(page); },
      target: SETTINGS,
    },
    permissions: { seed: BASE, open: more('مدیریت دسترسی‌ها'), target: PERM },
    'permissions-granted': { seed: { ...BASE, ...granted }, open: more('مدیریت دسترسی‌ها'), target: PERM },
    'permissions-expanded': { seed: BASE, open: more('مدیریت دسترسی‌ها'), steps: [expand], target: PERM },
    'permissions-bottom': { seed: { ...BASE, ...granted }, open: more('مدیریت دسترسی‌ها'), steps: [scrollList], target: PERM },
    'permissions-all': {
      seed: { ...BASE, 'hesabno:permissions': JSON.stringify({ clipboardGranted: true }), 'hesabno:biometric': 'true' },
      bridge: all, open: more('مدیریت دسترسی‌ها'), target: PERM,
    },
  }),
};
