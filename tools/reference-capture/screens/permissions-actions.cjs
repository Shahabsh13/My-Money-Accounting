/* Phase C, slice C-8c — «مدیریت دسترسی‌ها» (oq in 067) after its write buttons. Names match PermissionsActionsScreenshotTest.
 * No HnBridge (same as the item-5 references): the Android equivalent is «storage only granted». Every state is reached with real
 * taps on the WebView controls; nothing writes storage directly. */
const { BASE } = require('../seeds/base.cjs');
const { more, wait } = require('../lib/actions.cjs');

const PERM = "document.querySelector('[aria-label=\"بازگشت از مدیریت دسترسی‌ها\"]').closest('div.fixed')";
const granted = {
  'hesabno:permissions': JSON.stringify({ storage: true, sms: false, notifications: false, camera: false, biometrics: true, clipboard: true, clipboardGranted: true, network: true }),
  'hesabno:biometric': 'true',
};
const open = more('مدیریت دسترسی‌ها');
const toggle = (key) => async (page) => { await page.evaluate((k) => document.querySelector(`[data-hesabno-permission-key="${k}"]`).click(), key); };
const button = (text) => async (page) => {
  await page.evaluate((t) => [...document.querySelectorAll('button')].find((b) => b.innerText.trim() === t).click(), text);
};

module.exports = {
  jobs: () => ({
    // کلید «حافظه» خاموش: «(۱ از ۷ فعال)» و پیام کوتاه «دسترسی «حافظه و ذخیره‌سازی فایل‌ها» غیرفعال شد.» (۳۰۰ms پس از لمس).
    'permissions-off-toast': { seed: BASE, open, steps: [toggle('storage'), async () => wait(300)], target: PERM },
    // «بازنشانی پیش‌فرض» از ۴ از ۷: پس از رفتن پیام (۳٫۶ ثانیه) «(۲ از ۷ فعال)».
    'permissions-after-reset': { seed: { ...BASE, ...granted }, open, steps: [button('بازنشانی پیش‌فرض'), async () => wait(3600)], target: PERM },
  }),
};
