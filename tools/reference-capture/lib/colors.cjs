/*
 * Converts oklch()/oklab()/rgb()/rgba() in a dump to #AARRGGBB (straight alpha), the form Native palettes use.
 * Usage: node tools/reference-capture/lib/colors.cjs <dump.txt>
 */
const fs = require('node:fs');

const lin2s = (x) => { const v = Math.max(0, Math.min(1, x)); return v <= 0.0031308 ? 12.92 * v : 1.055 * (v ** (1 / 2.4)) - 0.055; };
function oklab(L, a, b) {
  const l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3;
  const m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3;
  const s = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3;
  return [4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s].map(lin2s);
}
const hex = (r, g, b, a) => `#${[a, r, g, b].map((v) => Math.round(Math.max(0, Math.min(1, v)) * 255).toString(16).padStart(2, '0')).join('').toUpperCase()}`;

function convert(text) {
  return text
    .replace(/oklch\(([\d.]+) ([\d.]+) ([\d.]+)(?: \/ ([\d.]+))?\)/g, (m, L, C, H, A) => {
      const h = (H * Math.PI) / 180;
      const [r, g, b] = oklab(+L, C * Math.cos(h), C * Math.sin(h));
      return hex(r, g, b, A === undefined ? 1 : +A);
    })
    .replace(/oklab\(([\d.]+) ([-\d.]+) ([-\d.]+)(?: \/ ([\d.]+))?\)/g, (m, L, a, b, A) => {
      const [r, g, bb] = oklab(+L, +a, +b);
      return hex(r, g, bb, A === undefined ? 1 : +A);
    })
    .replace(/rgba?\((\d+), (\d+), (\d+)(?:, ([\d.]+))?\)/g, (m, r, g, b, A) => hex(r / 255, g / 255, b / 255, A === undefined ? 1 : +A));
}

module.exports = { convert };
if (require.main === module) process.stdout.write(convert(fs.readFileSync(process.argv[2], 'utf8')));
