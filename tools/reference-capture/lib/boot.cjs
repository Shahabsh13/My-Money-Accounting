/*
 * Boots the real WebView app (webview-reference/assets) in mobile Chromium for visual references.
 *
 * Official reference method (owner decision 2026-12-13): Playwright Chromium with `isMobile: true` + `hasTouch`
 * (overlay scrollbar like Android WebView ⇒ content width 363 like Native, not 358) and `--font-render-hinting=none`
 * (linear glyph advances like Blink on Android), viewport 393×873 (Poco X7 Pro), deviceScaleFactor 1 (DSF env to override),
 * locale fa-IR, Asia/Tehran.
 *
 * The seed (synthetic only) is written into the throwaway browser profile's localStorage once per page load, before any app
 * script runs. Playwright is not a repo dependency: install it outside the repo (see README) and point PLAYWRIGHT_MODULE at it,
 * or have `playwright` resolvable from this folder.
 */
const path = require('node:path');

const REPO = path.resolve(__dirname, '..', '..', '..');
const ASSETS = path.join(REPO, 'webview-reference', 'assets');
const { serve } = require(path.join(REPO, 'tools', 'bench', 'local-server.cjs'));

function loadPlaywright() {
  const candidates = [process.env.PLAYWRIGHT_MODULE, 'playwright'].filter(Boolean);
  for (const id of candidates) {
    try { return require(id); } catch (error) { /* try next */ }
  }
  throw new Error('playwright not found: `npm i --prefix /tmp/pw playwright && npx --prefix /tmp/pw playwright install chromium`, '
    + 'then PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright');
}

const VIEWPORT = { width: 393, height: 873 };

/**
 * @param {Record<string,string|object>} seed localStorage entries (objects are JSON-encoded)
 * @param {{theme?: 'dark'|'light', bridge?: object|null, clock?: Date|string|null, settleMs?: number}} options
 *   bridge: HnBridge permission/cloud mocks; clock: fixed browser time (Date or ISO string) so relative dates are stable.
 */
async function boot(seed, { theme = 'dark', bridge = null, clock = null, settleMs = 2500 } = {}) {
  const { chromium } = loadPlaywright();
  const server = await serve(ASSETS);
  const browser = await chromium.launch({ args: ['--font-render-hinting=none'] });
  const context = await browser.newContext({
    viewport: VIEWPORT,
    deviceScaleFactor: +(process.env.DSF || 1),
    isMobile: true,
    hasTouch: true,
    locale: 'fa-IR',
    timezoneId: 'Asia/Tehran',
  });
  const page = await context.newPage();
  if (clock) await page.clock.setFixedTime(new Date(clock));
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.addInitScript(([entries, mode]) => {
    if (sessionStorage.getItem('__referenceSeeded')) return;
    sessionStorage.setItem('__referenceSeeded', '1');
    localStorage.clear();
    for (const [key, value] of Object.entries(entries)) localStorage.setItem(key, typeof value === 'string' ? value : JSON.stringify(value));
    localStorage.setItem('hesabno:theme', mode);
  }, [seed, theme]);
  if (bridge) {
    await page.addInitScript((b) => {
      window.HnBridge = {
        hasNotificationPermission: () => !!b.notifications,
        hasSmsPermission: () => !!b.sms,
        hasCameraPermission: () => !!b.camera,
        hasStoragePermission: () => !!b.storage,
        ...(b.cloud ? { getCloudDriveStatus: () => JSON.stringify(b.cloud) } : {}),
      };
    }, bridge);
  }
  await page.goto(`${server.url}/index.html`);
  await page.waitForTimeout(settleMs);
  return {
    page,
    errors,
    async close() {
      await browser.close();
      if (server.close) server.close();
    },
  };
}

module.exports = { boot, REPO, ASSETS, VIEWPORT };
