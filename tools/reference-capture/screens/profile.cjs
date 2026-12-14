/* Item 8: «ویرایش پروفایل» (Gq) — references for the next item; the dump also carries the toast and the stored profile. */
const { seed } = require('../seeds/profile.cjs');
const { tab, click } = require('../lib/actions.cjs');
const { dump, format } = require('../lib/dump.cjs');

const ROOT = "document.querySelector('button[title=\"بازگشت\"]').closest('.min-h-screen')";
const TOAST = "document.querySelector('.hn-toast')";
const fromMore = async (page) => { await tab('بیشتر')(page); await page.locator('main section[data-hesabno-profile-button="true"]').click(); await page.waitForTimeout(1300); };
const fromHome = async (page) => { await page.locator('header button').first().click(); await page.waitForTimeout(1300); };
const fill = (placeholder, value) => async (page) => { await page.locator(`input[placeholder="${placeholder}"]`).fill(value); };
const scrollEnd = async (page) => page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight));
const stored = async (page) => `# localStorage hesabno:user_profile\n${await page.evaluate(() => localStorage.getItem('hesabno:user_profile'))}`;
const withToast = async (page) => {
  const has = await page.evaluate((t) => !!eval(t), TOAST); // eslint-disable-line no-eval
  return `${has ? `# toast\n${format(await dump(page, TOAST))}\n\n` : ''}${await stored(page)}`;
};
const job = (kind, extra = {}) => ({ seed: seed(kind), open: fromMore, target: ROOT, extra: stored, ...extra });

module.exports = {
  clock: '2026-12-13T11:00:00+03:30', // 1405/09/22 Tehran (same day as the item 7 references)
  jobs: () => ({
    'profile-empty': job('none'),
    'profile-filled': job('filled'),
    'profile-avatar': job('filled', { steps: [click('button[title="تغییر آیکون و رنگ آواتار"]')] }),
    'profile-avatar-bottom': job('filled', { steps: [click('button[title="تغییر آیکون و رنگ آواتار"]'), scrollEnd] }),
    'profile-error': job('filled', { extra: withToast, steps: [fill('مثلاً علی', ''), async (p) => p.locator('button[data-hesabno-profile-save-confirm]').click()] }),
    'profile-error-focused': job('filled', { extra: withToast, steps: [fill('مثلاً علی', ''), click('button[data-hesabno-profile-save-confirm]')] }),
    'profile-focus': job('filled', { steps: [async (p) => p.locator('input[placeholder="name@example.com"]').focus()] }),
    'profile-legacy': job('legacy'),
    'profile-long': job('long'),
    'profile-stone': job('stone'),
    'profile-nulls': job('nulls'),
    'profile-copied': job('filled', { extra: withToast, steps: [click('button[title="کپی شناسه کاربری"]')] }),
    'profile-home': job('filled', { open: fromHome }),
  }),
};
