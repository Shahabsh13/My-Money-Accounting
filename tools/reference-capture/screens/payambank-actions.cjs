/* Phase C, slice C-4b — write views of «پیامبانک هوشمند» (`zq` in 067-inline.js with the 004 confirm). Names match
 * PayambankActionsScreenshotTest. Synthetic seeds seeds/payambank-actions.cjs (browser today 1405/09/20). A user taps: the inbox
 * trash button (004 «آیا از پاک‌سازی …»), the «پردازش و تست پیامک» tab (empty, then the ready samples «پوز صادرات» = unique matching
 * account, «واریز ملی» = no unique account, «بلوبانک سامان» = not recognised), the «الگوهای پیامک» tab (two custom patterns), «ارسال
 * الگوی جدید» (form), «ثبت و فعال‌سازی الگو» on the empty form (keyword error ring; the toast is waited out) and the bank button
 * (full-page picker). Nothing writes storage directly. */
const { seed, patternSeed } = require('../seeds/payambank-actions.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('پیامبانک');
/** Last <button> whose whitespace-collapsed text equals or starts with `label`. */
const tap = (label, ms = 900) => async (page) => {
  await page.evaluate((l) => {
    const norm = (s) => s.replace(/\s+/g, ' ').trim();
    const b = [...document.querySelectorAll('button')].reverse().find((x) => norm(x.textContent) === l || norm(x.textContent).startsWith(l));
    if (!b) throw new Error(`no button ${l}`);
    b.click();
  }, label);
  await wait(ms);
};
const clearButton = async (page) => {
  await page.evaluate(() => document.querySelector('button[title="خالی کردن صندوق"]').click());
  await wait(900);
};
const BODY = 'document.body';
const DIALOG = "document.querySelector('[data-hn-dialog]') || document.body";

module.exports = {
  clock: 'Fri 2026-12-11 11:00 AM (UTC+03:30)', // 1405/09/20 Tehran
  jobs: () => ({
    'payambank-clear-confirm': { seed, open, steps: [clearButton], target: DIALOG },
    'payambank-analyzer': { seed, open, steps: [tap('پردازش و تست پیامک')], target: BODY },
    'payambank-analyzer-match': { seed, open, steps: [tap('پردازش و تست پیامک'), tap('پوز صادرات')], target: BODY },
    'payambank-analyzer-nomatch': { seed, open, steps: [tap('پردازش و تست پیامک'), tap('واریز ملی')], target: BODY },
    'payambank-analyzer-unknown': { seed, open, steps: [tap('پردازش و تست پیامک'), tap('بلوبانک سامان')], target: BODY },
    'payambank-patterns': { seed: patternSeed, open, steps: [tap('الگوهای پیامک')], target: BODY, full: true },
    'payambank-pattern-form': { seed: patternSeed, open, steps: [tap('الگوهای پیامک'), tap('ارسال الگوی جدید')], target: BODY },
    'payambank-pattern-invalid': {
      seed: patternSeed, open, steps: [tap('الگوهای پیامک'), tap('ارسال الگوی جدید'), tap('ثبت و فعال‌سازی الگو', 4200)], target: BODY,
    },
    'payambank-pattern-banks': {
      seed: patternSeed, open, steps: [tap('الگوهای پیامک'), tap('ارسال الگوی جدید'), tap('برای انتخاب بانک اینجا کلیک کنید')], target: "document.querySelector('[role=dialog]') || document.body",
    },
  }),
};
