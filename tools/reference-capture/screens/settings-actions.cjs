/* Phase C, slice C-8 — write dialogs of «تنظیمات پایه» (Rq in 067): «قفل امنیتی برنامه» (PIN + biometric), «اعلان‌ها»,
 * «چک وام و قسط» and «جداسازی ارقام» (Oq). Names match SettingsActionsScreenshotTest. Every state is reached with real taps/typing
 * on the WebView controls; nothing writes storage directly.
 *
 * Owner decision 3 (Native rial only): Native's number-format sheet has no currency section. The `numformat*` jobs therefore
 * remove the «۱. واحد پولی پایه» block and rename the title/section label in the reference DOM (step `nativeNumFormat`) so the
 * remaining layout can be compared; `numformat-webview` keeps the untouched WebView sheet for the record. */
const { BASE } = require('../seeds/base.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('تنظیمات پایه');
const tap = (selector) => async (page) => {
  await page.evaluate((s) => { const el = document.querySelector(s); if (!el) throw new Error(`no ${s}`); el.click(); }, selector);
  await wait(400);
};
const type = (selector, value) => async (page) => { await page.fill(selector, value); await wait(300); };
const blur = async (page) => { await page.evaluate(() => document.activeElement && document.activeElement.blur && document.activeElement.blur()); await wait(300); };
const security = tap('#setting-row-security');
const lock = tap('#hesabno-security-lock-toggle');
const bio = tap('#hesabno-security-biometric-toggle');
const pin = (v) => type('#hesabno-security-pin-input', v);
const confirm = (v) => type('#hesabno-security-pin-confirm-input', v);
const reminder = tap('#setting-row-notifications');
const numFormat = tap('#setting-row-currency-format');
const clickText = (text) => async (page) => {
  await page.evaluate((t) => {
    const el = [...document.querySelectorAll('button, span, label, div')].filter((n) => n.textContent.trim() === t).pop();
    if (!el) throw new Error(`no ${t}`);
    (el.closest('button') || el.closest('[class*="cursor-pointer"]') || el).click();
  }, text);
  await wait(400);
};
const nativeNumFormat = async (page) => {
  await page.evaluate(() => {
    const sheet = [...document.querySelectorAll('div.fixed')].pop();
    const label = [...sheet.querySelectorAll('span')].find((s) => s.textContent === '۱. واحد پولی پایه');
    label.closest('div.space-y-2').remove();
    sheet.querySelector('h2').textContent = 'جداسازی ارقام';
    const sec = [...sheet.querySelectorAll('span')].find((s) => s.textContent === '۲. نحوه جداسازی ۳ رقمی اعداد');
    sec.textContent = 'نحوه جداسازی ۳ رقمی اعداد';
  });
  await wait(300);
};
const TOP = "[...document.querySelectorAll('div.fixed')].pop()";
const reminderOff = { ...BASE, 'hesabno:reminder': 'false' };

module.exports = {
  jobs: () => ({
    // قفل خاموش (پیش‌فرض).
    'settings-security-off': { seed: BASE, open, steps: [security, blur], target: TOP },
    // قفل روشن، PIN خالی: اثر انگشت غیرفعال «ابتدا رمز ۴ رقمی را وارد و تأیید کنید».
    'settings-security-on': { seed: BASE, open, steps: [security, lock, blur], target: TOP },
    // PIN ۱۲۳۴ و تکرار ۱۲۳۵: «✕ رمزها مطابقت ندارند».
    'settings-security-mismatch': { seed: BASE, open, steps: [security, lock, pin('1234'), confirm('1235'), blur], target: TOP },
    // تکرار ناقص: «رمز را کامل وارد کنید» (کهربایی).
    'settings-security-incomplete': { seed: BASE, open, steps: [security, lock, pin('1234'), confirm('12'), blur], target: TOP },
    // «ذخیره» با تکرار نابرابر: کادر تکرار با حلقهٔ خطا و پیام «⚠️ رمزها یکسان نیستند…».
    'settings-security-invalid': { seed: BASE, open, steps: [security, lock, pin('1234'), confirm('4321'), tap('[data-hesabno-save-security]'), blur], target: TOP },
    // PIN و تکرار یکسان، اثر انگشت روشن: «✓ رمزها مطابقت دارند».
    'settings-security-ready': { seed: BASE, open, steps: [security, lock, pin('1234'), confirm('1234'), bio, blur], target: TOP },
    // پنجرهٔ «اعلان‌ها» (یادآوری روشن ۲۱:۰۰).
    'settings-notifications': { seed: BASE, open, steps: [reminder, blur], target: TOP },
    // یادآوری خاموش: بی ساعت.
    'settings-notifications-off': { seed: reminderOff, open, steps: [reminder, blur], target: TOP },
    // زبانهٔ «چک وام و قسط» (075) با دکمهٔ «تنظیم هشدار چک وام و قسط».
    'settings-notifications-checks': { seed: BASE, open, steps: [reminder, tap('.hesabno-notification-tab:nth-child(2)'), blur], target: TOP },
    // «تنظیم هشدار چک وام و قسط» ← «۱ هفته قبل از سررسید».
    'settings-check-alert': { seed: BASE, open, steps: [reminder, tap('.hesabno-notification-tab:nth-child(2)'), tap('.hesabno-notification-check-panel button'), clickText('۱ هفته قبل از سررسید'), blur], target: TOP },
    // «جداسازی ارقام» (بی بخش واحد پول، تصمیم ۳).
    'settings-numformat': { seed: BASE, open, steps: [numFormat, nativeNumFormat, blur], target: TOP },
    // همان با «خط مورب اسلش (/)» انتخاب‌شده.
    'settings-numformat-slash': { seed: BASE, open, steps: [numFormat, nativeNumFormat, clickText('خط مورب اسلش (/)'), blur], target: TOP },
    // برگهٔ دست‌نخوردهٔ WebView (فقط سند).
    'settings-numformat-webview': { seed: BASE, open, steps: [numFormat, blur], target: TOP },
    // صفحه پس از ذخیرهٔ قفل با PIN (نشان «فعال»).
    'settings-after-security': {
      seed: BASE, open, steps: [security, lock, pin('1234'), confirm('1234'), tap('[data-hesabno-save-security]'), wait.bind(null, 3600), blur],
      target: "document.getElementById('base-settings-back-btn').closest('div.min-h-screen')",
    },
  }),
};
