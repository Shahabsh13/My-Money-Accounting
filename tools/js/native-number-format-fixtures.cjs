/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای «جداسازی ارقام» روی همهٔ مبالغ و چشم «مخفی کردن مبالغ» فهرست تراکنش‌ها (فاز C،
 * برش C-8b2).
 *
 * کد واقعی WebView بی‌تغییر اجرا یا خوانده می‌شود:
 *  - `te`/`uk`/`F0` اسکریپت 067 با `__safeGet` درون‌حافظه: کلید `hesabno:numFormat || hesabno:number_format` و قالب مبلغ برای
 *    همهٔ ترکیب‌های دو کلید (نبودن، رشتهٔ خالی، چهار قالب، مقدار ناشناخته) و چند مبلغ؛
 *  - `toLocaleString("fa-IR")` / `Intl.NumberFormat("fa-IR")` (جاهایی که اسکریپت‌ها 101/109/132/133/140/144/201/214 و `tq`/`U9` مبلغ را
 *    بی تنظیم کاربر می‌نویسند — B122)؛
 *  - شاخه‌های پنهان `x ? … : …` کامپوننت `R9` (فهرست تراکنش‌ها با `hidden:x` ریشه) به ترتیب متن: گردش روز مثبت/منفی/صفر، مبلغ
 *    کارت، کارمزد، قلم‌های مرکب «از»/«به»، مبلغ پنجرهٔ حذف؛ هر شاخه با یک `jsx` کوچک و `x = true` اجرا می‌شود. ریشه همان `x` را
 *    به `i9` (دکمهٔ چشم) و `M9` (خانه) و `R9` می‌دهد و هیچ کلیدی نمی‌نویسد؛ اسکریپت 101 گردش روز نقطه‌دار را دست نمی‌زند.
 * آزمون JVM (`NumberFormatHiddenAmountsTest`) همین‌ها را روی `NumberFormatPreference`/`Numbers`/`TransactionsFormatter` و ViewModel
 * Native می‌سنجد. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-number-format-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-number-format-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPTS = path.join(root, "webview-reference/assets/src/scripts");
const SCRIPT = path.join(SCRIPTS, "067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/settings/js-number-format-fixtures.json");

function cut(text, start, end, what) {
  const i = text.indexOf(start);
  const j = i < 0 ? -1 : text.indexOf(end, i);
  if (i < 0 || j < 0) throw new Error(`${what} not found`);
  return text.substring(i, j);
}

const text = fs.readFileSync(SCRIPT, "utf8");
// `te=…,St=…,uk=…,F0=…` تا پیش از `;le` (همان ترتیب 067).
const formatCode = cut(text, "te=t=>{if(t==null)return\"\";", "};le", "te/St/uk/F0") + "}";

function webView(store) {
  // eslint-disable-next-line no-new-func
  return new Function("__safeGet", `const ${formatCode}; return { uk, F0 };`)((k) => (Object.prototype.hasOwnProperty.call(store, k) ? store[k] : null));
}

const VALUES = [0, 7, 999, 1000, 1205000, -1234567, 71745000, 1234.5];
const STORED = [undefined, "", "comma", "standard", "space", "slash", "bogus"];

const formats = [];
for (const numFormat of STORED) {
  for (const numberFormat of STORED) {
    const store = {};
    if (numFormat !== undefined) store["hesabno:numFormat"] = numFormat;
    if (numberFormat !== undefined) store["hesabno:number_format"] = numberFormat;
    const { uk, F0 } = webView(store);
    formats.push({
      numFormat: numFormat === undefined ? null : numFormat,
      numberFormat: numberFormat === undefined ? null : numberFormat,
      separator: uk(),
      amounts: VALUES.map((v) => F0(v)),
    });
  }
}

/* `toLocaleString("fa-IR")` روی مقدار صحیح (اسکریپت‌ها پیش از آن `Math.round`/`Number` می‌کنند). */
const faLocale = [0, 7, 999, 1000, 1205000, 71745000, 3000000, -1234567].map((v) => ({
  value: v,
  text: v.toLocaleString("fa-IR"),
  intl: new Intl.NumberFormat("fa-IR").format(v),
}));

/* شاخه‌های پنهان `R9`. */
const r9 = cut(text, "R9=({transactions:t=[]", ",I9=({accounts:t=[]", "R9");
if (!/hidden:x\}\)=>/.test(r9.slice(0, 400))) throw new Error("R9 hidden prop moved");
const branches = [];
const re = /x\?((?:e\.jsx\("span",\{className:"font-mono",children:)?"(•+)"(?:\}\))?)/g;
let m;
const jsx = (type, props) => ({ type, text: [].concat(props.children).join("") });
while ((m = re.exec(r9)) !== null) {
  const before = r9.substring(Math.max(0, m.index - 260), m.index);
  // eslint-disable-next-line no-new-func
  const node = new Function("e", `return ${m[1]};`)({ jsx });
  const label =
    /children:\["\+",$/.test(before) ? "dayPositive" :
    /children:\["−",$/.test(before) ? "dayNegative" :
    /hesabno-transaction-day-total",dir:"rtl","data-hesabno-money-rtl":"true",children:$/.test(before) ? "dayZero" :
    /children:J\.sign\}\)," ",$/.test(before) ? "itemAmount" :
    /text-amber-300 font-bold text-\[9\.5px\] font-mono",children:$/.test(before) ? "fee" :
    /shrink-0 mr-1\.5",children:$/.test(before) ? "leg" :
    /font-bold font-mono text-stone-200",children:$/.test(before) ? "deleteAmount" : "unknown";
  branches.push({ label, text: typeof node === "string" ? node : node.text, mono: typeof node !== "string" });
}
if (branches.some((b) => b.label === "unknown")) throw new Error(`unlabelled R9 hidden branch: ${JSON.stringify(branches)}`);

const s101 = fs.readFileSync(path.join(SCRIPTS, "101-hesabno-transaction-day-header-fix.js"), "utf8");
const hidden = {
  branches,
  rootSharesWith: ["i9", "M9", "R9"].filter((c) => {
    const i = text.indexOf(`e.jsx(${c},{`);
    return i >= 0 && /hidden:x[,}]/.test(text.substring(i, text.indexOf("})", i) + 1));
  }),
  rootState: /\[c,u\]=M\.useState\("loans"\),\[x,f\]=M\.useState\(!1\)/.test(text),
  toggle: /onToggleHidden:\(\)=>f\(!x\)/.test(text),
  dayTotal101SkipsHidden: s101.includes("if (/[•●]/.test(currentText)) return;"),
  day101Rendered: (() => {
    // متن 101 برای گردش روز دیده‌شده (بی «+»، `toLocaleString("fa-IR")`).
    const adjusted = [71745000, -3000000, 0];
    return adjusted.map((a) => (a < 0 ? "−" : "") + Math.abs(a).toLocaleString("fa-IR") + " ریال");
  })(),
};

function output() {
  return `${JSON.stringify({ values: VALUES, formats, faLocale, hidden }, null, 1)}\n`;
}

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, output());
    console.log(`wrote ${path.relative(root, OUTPUT)}`);
  } else {
    process.stdout.write(output());
  }
}

module.exports = { OUTPUT, output };
