/* Owner decision 2026-12-29 15:48 — first-run onboarding of the installed Native build, exactly like the WebView fresh install:
 * the 4-slide intro tour (#hesabno-intro-tour) and the first-run wizard (#hesabno-first-run: restore → profile → permissions →
 * preferences) of src/scripts/217-hesabno-first-run-profile.js, styles in 235. Empty storage = a fresh install (the seed is only the
 * theme the boot helper writes). Every state is reached with real taps/typing; nothing writes storage directly. No HnBridge (same as
 * the C-8c permission references: only «فایل‌ها و پشتیبان» reads as granted). Names match OnboardingScreenshotTest. */
const INTRO = "document.getElementById('hesabno-intro-tour')";
const WIZARD = "document.getElementById('hesabno-first-run')";
const tap = (selector) => async (page) => { await page.click(selector); };
const next = tap('[data-intro-next]');
const intro = (n) => Array.from({ length: n - 1 }, () => next);
const toRestore = intro(5);
const toProfile = [...toRestore, tap('[data-hesabno-fr-go-profile]')];
const type = (id, text) => async (page) => { await page.fill(id, text); };
const submit = tap('[data-hesabno-fr-submit-profile]');
const filled = [type('#hesabno-fr-first', 'علی'), type('#hesabno-fr-last', 'رضایی')];
const toPermissions = [...toProfile, ...filled, type('#hesabno-fr-mobile', '09123456789'), submit];

module.exports = {
  jobs: () => ({
    'onboarding-intro-1': { seed: {}, steps: intro(1), target: INTRO },
    'onboarding-intro-2': { seed: {}, steps: intro(2), target: INTRO },
    'onboarding-intro-3': { seed: {}, steps: intro(3), target: INTRO },
    'onboarding-intro-4': { seed: {}, steps: intro(4), target: INTRO },
    'onboarding-restore': { seed: {}, steps: toRestore, target: WIZARD },
    'onboarding-profile': { seed: {}, steps: toProfile, target: WIZARD },
    // «بعدی» با فیلدهای خالی: «نام را وارد کنید» / «نام خانوادگی را وارد کنید» زیر فیلدها.
    'onboarding-profile-errors': { seed: {}, steps: [...toProfile, submit], target: WIZARD },
    // موبایل «12»: «شماره موبایل معتبر نیست» (فوکوس روی دکمهٔ «بعدی»).
    'onboarding-profile-mobile-error': { seed: {}, steps: [...toProfile, ...filled, type('#hesabno-fr-mobile', '12'), submit], target: WIZARD },
    'onboarding-permissions': { seed: {}, steps: toPermissions, target: WIZARD },
    'onboarding-preferences': { seed: {}, steps: [...toPermissions, tap('[data-hesabno-fr-next-from-perms]')], target: WIZARD },
  }),
};
