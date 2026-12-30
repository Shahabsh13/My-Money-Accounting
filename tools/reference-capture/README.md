# Reference capture (WebView → Native visual comparison)

Tools that photograph the real WebView app (`webview-reference/assets`) the way Android WebView draws it, so each Native Compose
screen can be compared with it (GUIDE §۲ rule 1, §۸ and the section «مقایسهٔ تصویری»). Moved here from the per-item work
folders (owner decision 4, 2026-12-13). Nothing here runs in CI; `npm test` and Gradle never load it.

## Rules

- **Synthetic data only.** Seeds in `seeds/` are invented or come from the committed synthetic fixtures in
  `app/src/test/resources`. Never put personal data, real exports or secrets here.
- **Official reference method** (owner decision 2, 2026-12-13): mobile Chromium — `isMobile: true`, `hasTouch`,
  `--font-render-hinting=none`, viewport 393×873, deviceScaleFactor 1, `fa-IR`, `Asia/Tehran`. With `isMobile` the scrollbar
  overlays like Android WebView (content width 363), and without hinting text widths are WebView's linear advances.
- `hesabno:currency: "rial"` is written only into the throwaway reference browser so the WebView (default toman) shows «ریال»
  like Native. Native code never reads or writes that key.
- Screens with relative dates set `clock` so «امروز/دیروز» match the day the Native test data uses.

## Setup (outside the repo)

```sh
npm i --prefix /tmp/pw playwright && npx --prefix /tmp/pw playwright install chromium
export PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright
pip install pillow   # compare scripts
```

## Capture

```sh
node tools/reference-capture/capture.cjs --list                       # screens and their jobs
node tools/reference-capture/capture.cjs home --out=/tmp/ref          # all jobs, dark + light
node tools/reference-capture/capture.cjs fiscal fiscal-list --out=/tmp/ref --themes=light
```

Each job writes `<name>-<theme>.png` (the same file name the Native screenshot test writes) and `<name>-<theme>.txt`: the
computed-style dump of the job's root (box in CSS px = dp, colours, font size/weight/line-height, `font-feature-settings`,
paddings, radii …). `node tools/reference-capture/lib/colors.cjs <file>.txt` turns oklch/oklab/rgb colours into `#AARRGGBB`.

A screen is `screens/<screen>.cjs` exporting `jobs(theme)` (and optionally `clock`); a job is
`{ seed, open, steps, target, bridge, clock, full, extra }` — see `capture.cjs`. Navigation helpers are in `lib/actions.cjs`.

## Compare with Native

The CI artifact `native-screenshots` (job «Build debug APK») holds each Native screenshot and, beside it,
`<name>.bounds.txt` (`SemanticsBoundsDump`: every semantics node's box in dp).

```sh
python3 tools/reference-capture/compare/side-by-side.py /tmp/ref /tmp/native /tmp/cmp home    # cmp-*.png, reference left
python3 tools/reference-capture/compare/text-delta.py /tmp/ref /tmp/native home-dark home-light --quiet
```

`text-delta.py` pairs every Native text with the nearest reference element with the same text and reports the vertical
text-centre delta (target ≤ 2dp) and edge deltas. `--loose` also pairs a Native text that has no exact match by its text without digits,
separators, spaces and bidi marks (the dump keeps an element's own text; `font-mono` digits sit in a child) — check such pairs by eye. Look at every pair by eye as well: the script only sees texts that match exactly.
