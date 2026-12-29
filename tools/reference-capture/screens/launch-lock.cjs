/* Launch lock (owner decision 2026-12-29 15:48): the WebView start-up lock of 067 (`hnLockOpen`, portal
 * #hesabno-app-lock-overlay) — PIN keypad, dots, error and «بازگشایی با اثر انگشت». The lock opens on load when
 * hesabno:lock === "true" with a valid 4-digit hesabno:pin. No HnBridge: the fingerprint button reports failure
 * (`__hesabnoOnBiometricAuthResult(false)`), the same error state a failed Android BiometricPrompt gives.
 * Names match LaunchLockScreenshotTest. */
const { BASE } = require('../seeds/base.cjs');

const LOCK = "document.getElementById('hesabno-app-lock-overlay')";
const LOCKED = { ...BASE, 'hesabno:lock': 'true', 'hesabno:pin': '1234', 'hesabno:biometric': 'false' };
const BIO = { ...LOCKED, 'hesabno:biometric': 'true' };
const key = (k) => async (page) => { await page.click(`[data-hesabno-lock-key="${k}"]`); };

module.exports = {
  jobs: () => ({
    'lock-pin': { seed: LOCKED, target: LOCK },
    'lock-typing': { seed: LOCKED, steps: [key('1'), key('2')], target: LOCK },
    'lock-error': { seed: LOCKED, steps: [key('9'), key('9'), key('9'), key('9')], target: LOCK },
    'lock-biometric': { seed: BIO, target: LOCK },
    'lock-biometric-error': { seed: BIO, steps: [async (page) => { await page.click('#hesabno-biometric-unlock-btn'); }], target: LOCK },
  }),
};
