// Phase D (D-3, owner approval 2026-12-30 05:55): the WebView UI is no longer packaged in the APK. Until then the CI step
// "Verify APK contains the updated app assets" grepped these exact strings inside the debug APK's assets. The same checks now run
// against the WebView reference (webview-reference/assets), which the Node regression tests and the differential fixtures use, so
// the reference the accounting-parity tests run against keeps every fix those checks guarded. Nothing was dropped or loosened:
// each (file, literal) pair below is copied verbatim from the removed CI step.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const assets = path.resolve(__dirname, '..', 'webview-reference', 'assets');
const CHECKS = [
  [
    "index.html",
    "src/styles/235-hesabno-text-root-and-display-stability.css?v=2026103015"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "#hesabno-storage-status-card {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "display: none !important;"
  ],
  [
    "index.html",
    "src/scripts/067-inline.js?v=2026103008"
  ],
  [
    "index.html",
    "src/scripts/000c-unpin-default-cash.js?v=2026103002"
  ],
  [
    "src/scripts/000c-unpin-default-cash.js",
    "hesabno:default_cash_unpinned_v2"
  ],
  [
    "index.html",
    "src/scripts/108-hesabno-complete-reset-flow.js?v=21"
  ],
  [
    "src/scripts/108-hesabno-complete-reset-flow.js",
    "resetOnboardingState"
  ],
  [
    "src/scripts/108-hesabno-complete-reset-flow.js",
    "requestResetPin"
  ],
  [
    "index.html",
    "src/scripts/239-hesabno-security-dialog-viewport.js?v=2"
  ],
  [
    "index.html",
    "src/scripts/240-hesabno-numeric-text-auto-fit.js?v=2"
  ],
  [
    "src/scripts/240-hesabno-numeric-text-auto-fit.js",
    "data-hesabno-unified-number-font"
  ],
  [
    "src/scripts/240-hesabno-numeric-text-auto-fit.js",
    "MIN_FONT_SIZE"
  ],
  [
    "src/scripts/067-inline.js",
    "data-hesabno-security-settings"
  ],
  [
    "src/scripts/067-inline.js",
    "disabled:!hnSecurityPinReady&&!B"
  ],
  [
    "src/scripts/067-inline.js",
    "✓ رمزها مطابقت دارند"
  ],
  [
    "src/scripts/067-inline.js",
    "data-hesabno-pin-visibility"
  ],
  [
    "src/scripts/067-inline.js",
    "justify-start overflow-y-auto no-scrollbar px-6"
  ],
  [
    "src/scripts/067-inline.js",
    "paddingBottom:\"max(16px, env(safe-area-inset-bottom))\""
  ],
  [
    "src/scripts/067-inline.js",
    "style:{marginTop:\"auto\"}"
  ],
  [
    "src/scripts/067-inline.js",
    "if(enabled&&!/^\\d{4}$/.test(savedPin))"
  ],
  [
    "src/scripts/239-hesabno-security-dialog-viewport.js",
    "visualViewport"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "data-hesabno-security-card"
  ],
  [
    "index.html",
    "src/scripts/142-hesabno-check-settlement-date.js?v=26"
  ],
  [
    "index.html",
    "src/scripts/144-hesabno-check-return-confirm.js?v=24"
  ],
  [
    "index.html",
    "src/scripts/214-hesabno-numeric-keyboard.js?v=2026102801"
  ],
  [
    "index.html",
    "src/scripts/225-hesabno-colorful-keypad.js?v=6"
  ],
  [
    "src/scripts/067-inline.js",
    "style:{fontWeight:900}"
  ],
  [
    "index.html",
    "src/scripts/227-modal-scroll-lock.js?v=2026103002"
  ],
  [
    "src/scripts/227-modal-scroll-lock.js",
    "el.scrollWidth > el.clientWidth + 1"
  ],
  [
    "src/scripts/227-modal-scroll-lock.js",
    "p.getAttribute('aria-hidden') === 'true'"
  ],
  [
    "src/scripts/067-inline.js",
    "data-hesabno-account-icon-categories"
  ],
  [
    "src/scripts/067-inline.js",
    "style:{fontSize:\"9px\"}"
  ],
  [
    "src/scripts/067-inline.js",
    "clamp(0.68rem, 2.7vw, 0.82rem)"
  ],
  [
    "src/scripts/067-inline.js",
    "style:{position:\"fixed\",left:0,right:0,bottom:0,marginLeft:\"auto\",marginRight:\"auto\",zIndex:1"
  ],
  [
    "src/scripts/067-inline.js",
    "inline-block align-middle text-stone-400 text-xs leading-none"
  ],
  [
    "src/scripts/067-inline.js",
    "Q.some(ae=>ae.id===y)?\"z-40\":\"z-10\""
  ],
  [
    "src/scripts/067-inline.js",
    "${ae.id===Q[Q.length-1].id?\"bottom-9\":\"top-9\"}"
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "backdrop.style.alignItems = \"flex-end\""
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "state.sheet.style.position = \"fixed\""
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "state.sheet.style.bottom = \"0px\""
  ],
  [
    "src/scripts/067-inline.js",
    "z6().createPortal(e.jsx(Nk,"
  ],
  [
    "src/scripts/067-inline.js",
    "paddingBottom:0,boxShadow:\"0 -18px 48px rgba(0,0,0,.45)\""
  ],
  [
    "src/scripts/067-inline.js",
    "background:\"rgba(2,6,23,.36)\",touchAction:\"none\""
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "backdrop.style.background = \"rgba(2, 6, 23, 0.36)\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "overlay.style.background = \"rgba(2, 6, 23, 0.36)\";"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "html body #hesabno-return-datepicker-backdrop {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "html body #persian-datepicker-sheet,"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "html body #hesabno-return-datepicker-sheet {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "height: min(68vh, 580px) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "html body [data-hesabno-range-picker=\"true\"] {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "height: min(76vh, 600px) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "#persian-datepicker-sheet > .w-10.h-1.rounded-full.mx-auto.mb-4 {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "visibility: hidden !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "background: linear-gradient(160deg, #202a38, #19212d) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "min-height: 40px !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "html body #persian-datepicker-backdrop {"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "background: rgba(2, 6, 23, .36) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "backdrop-filter: none !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "background: rgba(248, 250, 252, .42) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "height: min(62vh, 520px) !important;"
  ],
  [
    "src/styles/235-hesabno-text-root-and-display-stability.css",
    "border: 0 !important;"
  ],
  [
    "src/scripts/067-inline.js",
    "className:\"w-10 h-1 rounded-full mx-auto mb-4\",style:{flex:\"0 0 auto\",marginTop:\"auto\""
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "state.sheet.style.display = \"flex\";"
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "footer.style.flex = \"0 0 auto\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "picker.style.display = \"flex\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "dateFooter.style.flex = \"0 0 auto\";"
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "weekdays.style.marginTop = \"auto\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "calendarCard.style.marginTop = \"auto\";"
  ],
  [
    "src/scripts/067-inline.js",
    "height:\"86vh\""
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "state.sheet.style.height = \"86vh\";"
  ],
  [
    "src/scripts/142-hesabno-check-settlement-date.js",
    "handle.style.marginTop = \"auto\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "picker.style.height = \"86vh\";"
  ],
  [
    "src/scripts/144-hesabno-check-return-confirm.js",
    "dateHandle.style.marginTop = \"auto\";"
  ],
  [
    "src/scripts/214-hesabno-numeric-keyboard.js",
    "pendingOutsideClick"
  ],
  [
    "src/scripts/067-inline.js",
    "id:\"field-check-number-input\",type:\"text\",inputMode:\"numeric\",\"data-hesabno-amount-keyboard-field\":\"false\""
  ],
  [
    "src/scripts/225-hesabno-colorful-keypad.js",
    "var isExcluded = /شماره|سریال|شناسه|"
  ]
];

test('WebView reference assets keep every literal the former APK asset check required', () => {
  assert.equal(CHECKS.length, 77);
  for (const [file, literal] of CHECKS) {
    const text = fs.readFileSync(path.join(assets, file), 'utf8');
    assert.ok(text.includes(literal), `${file} must contain ${literal}`);
  }
});
