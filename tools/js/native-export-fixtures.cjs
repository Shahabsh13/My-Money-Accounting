/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای خروجی‌های اکسل/PDF گزارش‌ها و بایگانی «فایل‌های خروجی» (فاز C، برش C-9b بخش ۱).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود: کتابخانهٔ کامل SheetJS 0.18.5 همان بسته (`vn`، `td`)، بلوک خروجی‌ها (`o2`، `Vo`،
 * `V$`، `H$`، `Ua`، `Ho`، `q$`، `Y$`، `X$`، `K$` …) با یاری‌گرهای `te`/`St`/`uk`/`Ot`/`Zn`/`Rt`، تابع `F` (تخت کردن درخت تراز
 * آزمایشی در `tq`) و سه کنش صفحهٔ `yq` («ذخیره» `j`، حذف `N`، «حذف همه» `y`) که متنشان از همان فایل بریده می‌شود. `Ua` (دانلود)
 * فقط Blob را نگه می‌دارد تا بایت‌های فایل ثبت شوند؛ `Date.now`، `new Date` و `Rt` ثابت‌اند و منطقهٔ زمانی `Asia/Tehran`.
 * آزمون JVM (`ExportFileRulesTest`) همان ورودی‌ها را به سازنده‌های Kotlin می‌دهد و بایت‌ها، نام فایل، رکورد ذخیره‌شده و پیام‌ها را
 * برابر می‌سنجد. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 * بخش ۲: خروجی‌های «گزارش صورتحساب» (`G$`، `W$`، `window.__hesabnoShareOrExportStatement` با کلیپ‌بورد ساختگی) روی اقلام هم‌شکل `$e`
 * صفحهٔ `mS` (آزمون JVM `StatementExportRulesTest`): اشکال‌های B143 (ماندهٔ منفی خالی)، B144 (جمع‌ها از فیلدهای ناموجود `_e`) و B145
 * (ستون‌ها و مبلغ خلاصه از `amount` ناموجود) همین‌جا ثبت می‌شوند.
 *
 *   node tools/js/native-export-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-export-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

process.env.TZ = "Asia/Tehran";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/exports/js-export-fixtures.json");

const NOW = 1767000000000; // 1404/10/08 13:50 تهران
const TODAY = "1405/09/22";
const KEY = "hesabno:exported_files";

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const helpers = between(text, ",te=t=>{if(t==null)", ",xk=(t,s,n=1)=>").substring(1);
  const rt = between(helpers, "Rt=()=>{var t,s,n;", ",lr=(t,s)=>");
  const sheet = between(text, 'var dh={};dh.version="0.18.5"', 'const Gh="hesabno:exported_files"');
  const exporters = between(text, 'const Gh="hesabno:exported_files"', "const tU=({transactions:t=[],acc");
  const flatten = between(text, "F=()=>{const ie=[],J=R=>{R.forEach(Y=>{", ",H=()=>{const ie=F()").substring(2);
  const yq = between(text, "yq=({onBack:t,onToast:s,onOpenBackup:n})=>{", "return e.jsxs(\"div\",{className:\"w-full flex flex-col space-y-4 pb-24\"");
  const action = (name, end) => between(yq, `${name}=`, end).substring(name.length + 1);
  return {
    helpers: helpers.replace(rt, `Rt=()=>${JSON.stringify(TODAY)}`),
    sheet,
    exporters,
    flatten,
    remove: action("N", ",y=()=>{"),
    clear: action("y", ",j=(S,_)=>{"),
    save: action("j", ",k=a.filter("),
  };
}

const src = load();

function environment(seed, extra = {}) {
  const store = new Map([...(seed === undefined ? [] : [[KEY, seed]]), ...Object.entries(extra).filter(([k]) => !k.startsWith("__"))]);
  const downloads = [];
  const get = (k) => (store.has(k) ? store.get(k) : null);
  const set = (k, v) => { store.set(k, String(v)); };
  const remove = (k) => { store.delete(k); };
  const FakeDate = function (...a) { return a.length ? new Date(...a) : new Date(NOW); };
  FakeDate.now = () => NOW;
  const helpers = new Function("__safeGet", "__safeSet", "Date", `let ${src.helpers};return {te,St,uk,Ot,Zn,Rt};`)(get, set, FakeDate);
  const { vn, td } = new Function(`${src.sheet};return {vn,td};`)();
  const doc = { createElement: () => ({ click() {} }), body: { appendChild() {}, removeChild() {} } };
  const URLStub = { createObjectURL: (b) => { downloads.push({ blob: b }); return `blob:${downloads.length}`; }, revokeObjectURL() {} };
  const window = {};
  const clipboard = [];
  const navigator = extra.__clipboard ? { clipboard: { writeText: (t) => { clipboard.push(t); return Promise.resolve(); } } } : undefined;
  const names = [];
  const exporters = new Function(
    "__safeGet", "__safeSet", "__safeRemove", "Date", "vn", "td", "te", "St", "uk", "Ot", "Zn", "Rt", "document", "URL", "window", "navigator", "setTimeout", "console", "UaHook",
    `${src.exporters.replace(/const tU=$/, "")
      .replace("function Ua(t,s){", "function Ua(t,s){UaHook(s);")};return {o2,Vo,V$,H$,Ho,q$,Y$,X$,K$,G$,W$,share:window.__hesabnoShareOrExportStatement};`,
  )(get, set, remove, FakeDate, vn, td, helpers.te, helpers.St, helpers.uk, helpers.Ot, helpers.Zn, helpers.Rt, doc, URLStub, window, navigator, () => {}, { error() {}, log() {} }, (n) => names.push(n));
  return { store, downloads, names, helpers, vn, td, exp: exporters, clipboard };
}

async function bytes(blob) { return Buffer.from(await blob.arrayBuffer()); }

function stored(env) {
  const raw = env.store.get(KEY);
  return raw === undefined ? null : JSON.parse(raw);
}

// ── ورودی‌های ساختگی ─────────────────────────────────────────────────────────────────────────────────────────────────
const BALANCE_ACCOUNTS = [
  { id: 1, code: "1001", name: "ملت", group: "bank", nature: "debit", balance: 164719000 },
  { id: 2, code: "1101", name: "صندوق اصلی", group: "cash", balance: -2500000 },
  { id: 3, code: "2101", name: "علی رضایی", group: "person", balance: 0 },
  { id: 4, code: "3001", name: "سرمایه", group: "equity", nature: "credit", balance: 155023000 },
  { id: 5, code: 4001, name: "حقوق & مزایا <ماهانه>", group: "income", balance: -211470000 },
  { id: 6, code: "", name: "خوراک", group: "expense", groupName: "هزینه‌های جاری", balance: 5890000 },
  { id: 7, name: "بدهکاران قدیمی", group: "debtors", balance: 1200 },
  { id: 8, code: "2002", name: "وام بانکی", group: "liability", nature: "credit", balance: -138000000 },
];

const TRIAL_TREE = [
  { id: "assets", name: "دارایی‌ها", level: 1, children: [
    { id: "parent-1", code: "1001", name: "ملت", level: 2, totalDebits: 230000000, totalCredits: 65281000, debitBalance: 164719000, creditBalance: 0, children: [] },
    { id: "parent-9", code: "1100", name: "بانک‌ها", level: 2, totalDebits: 0, totalCredits: 0, debitBalance: 1500, creditBalance: 0, children: [
      { id: "acc-10", code: "1101", name: "سپه", level: 3, totalDebits: 1500, totalCredits: 0, debitBalance: 1500, creditBalance: 0 },
    ] },
  ] },
  { id: "liabilities", name: "بدهی‌ها", level: 1, children: [] },
  { id: "income", name: "درآمدها", level: 1, children: [
    { id: "parent-5", code: "4001", name: "حقوق & مزایا", level: 2, totalDebits: 0, totalCredits: 211470000, debitBalance: 0, creditBalance: 211470000, children: [] },
  ] },
];

// اقلام `$e` صفحهٔ `mS` (همان کلیدهای `_e.items`: بی `amount`/`to`/`from`، با `debit`/`credit`/`runningBalance`)، به ترتیب «جدید به قدیم».
const STATEMENT_ITEMS = [
  { id: "77-fee", documentNumber: 77, date: "1405/09/20", rawDate: "14050920", title: "کارمزد بانکی (خرید <لوازم> & ابزار)", category: "کارمزد بانکی", fromText: "ملت", toText: "هزینه کارمزد بانکی", type: "expense", debit: 0, credit: 7200, netChange: -7200, runningBalance: -2507200, balanceNature: "bes", notes: undefined },
  { id: 77, documentNumber: 77, date: "1405/09/20", rawDate: "14050920", title: "خرید <لوازم> & ابزار", category: "لوازم", fromText: "ملت", toText: "لوازم", type: "expense", debit: 0, credit: 3500000, netChange: -3500000, runningBalance: -2500000, balanceNature: "bes", notes: "قسطی \"دوم\"" },
  { id: 76, documentNumber: "", date: "1405/09/12", rawDate: "14050912", title: "", category: "", fromText: "صندوق اصلی", toText: "ملت", type: "transfer", debit: 1000000, credit: 0, netChange: 1000000, runningBalance: 1000000, balanceNature: "bed", notes: "" },
  { id: "75-dest-0", documentNumber: 75, date: "1405/09/02", rawDate: "14050902", title: "حقوق آذر", category: "ملت", fromText: "حقوق", toText: "ملت", type: "income", debit: 0, credit: 0, netChange: 0, runningBalance: 0, balanceNature: "zero" },
  { id: 74, documentNumber: 74, date: "1405/09/01", rawDate: "14050901", title: "واریز حقوق", category: "حقوق", fromText: "حقوق", toText: "ملت", type: "income", debit: 45000000, credit: 0, netChange: 45000000, runningBalance: 45000000, balanceNature: "bed" },
  { id: 73, documentNumber: 73, date: "1405/08/30", rawDate: "14050830", title: "تراکنش", category: "", fromText: "ملت", toText: "علی", type: "transfer", debit: 0, credit: 250, netChange: -250, runningBalance: 1200, balanceNature: "bed" },
];
// قلم‌های فراخوان دیگر (صورتحساب تمام‌صفحه): `amount`/`type`/`runningBalance` واقعی.
const STATEMENT_AMOUNT_ITEMS = [
  { id: 12, documentNumber: 12, date: "1405/09/01", title: "واریز حقوق", category: "ملت", type: "income", amount: 45000000, runningBalance: 43750000 },
  { id: 13, documentNumber: 13, date: "1405/09/03", title: "", description: "خرید سوپرمارکت", category: "", to: "سوپرمارکت", type: "expense", amount: 1250000, runningBalance: -1250000 },
  { id: 14, date: "1405/09/04", type: "transfer", isDebit: true, amount: 0 },
];

function trialRows(tree) {
  const Q = tree;
  // eslint-disable-next-line no-new-func
  return new Function("Q", `const F=${src.flatten};return F();`)(Q);
}

// ── سناریوها ─────────────────────────────────────────────────────────────────────────────────────────────────────────
async function exportScenario(name, run, seed, extra) {
  const env = environment(seed, extra);
  const record = run(env);
  const blob = env.downloads[env.downloads.length - 1].blob;
  const data = await bytes(blob);
  return {
    name,
    filename: env.names[env.names.length - 1],
    mime: blob.type,
    size: data.length,
    base64: data.toString("base64"),
    text: blob.type.startsWith("text/") ? data.toString("utf8") : undefined,
    record,
    stored: stored(env),
  };
}

function bigRecord(i, extra = {}) {
  return { id: `exp-old-${i}`, title: `قدیمی ${i}`, filename: `old_${i}.xlsx`, fileType: i % 2 ? "pdf" : "excel", reportType: "balances", createdAt: "۱ آذر ۱۴۰۵، ۱۰:۰۰", timestamp: 1760000000000 + i, sizeFormatted: "۲ کیلوبایت", ...extra };
}

async function rtlWorkbook(rows, sheetName) {
  const env = environment();
  const o = env.vn.book_new();
  const l = env.vn.json_to_sheet(rows);
  l["!views"] = [{ rightToLeft: true }];
  o.Workbook = { Views: [{ RTL: true }] };
  env.vn.book_append_sheet(o, l, sheetName);
  return Buffer.from(env.td(o, { bookType: "xlsx", type: "array" })).toString("base64");
}

async function build() {
  const scenarios = [];
  scenarios.push(await exportScenario("balances-excel", (env) => env.exp.X$(BALANCE_ACCOUNTS, "ریال")));
  scenarios.push(await exportScenario("balances-pdf", (env) => env.exp.K$(BALANCE_ACCOUNTS, "ریال")));
  scenarios.push(await exportScenario("balances-excel-empty", (env) => env.exp.X$([], "ریال")));
  const rows = trialRows(TRIAL_TREE);
  const balanced = { totalDebitFlow: 230001500, totalCreditFlow: 276751000, totalDebitBalance: 164720500, totalCreditBalance: 164720500 };
  const unbalanced = { totalDebitFlow: 230001500, totalCreditFlow: 276751000, totalDebitBalance: 164720500, totalCreditBalance: 211470000 };
  scenarios.push(await exportScenario("trial-excel", (env) => env.exp.q$(rows, balanced, "ریال")));
  scenarios.push(await exportScenario("trial-pdf", (env) => env.exp.Y$(rows, unbalanced, "ریال")));
  scenarios.push(await exportScenario("trial-excel-slash", (env) => env.exp.q$(rows, balanced, "ریال"), undefined, { "hesabno:number_format": "slash" }));
  scenarios.push(await exportScenario("balances-pdf-space", (env) => env.exp.K$(BALANCE_ACCOUNTS, "ریال"), undefined, { "hesabno:numFormat": "space", "hesabno:number_format": "slash" }));
  scenarios.push(await exportScenario("trial-pdf-balanced", (env) => env.exp.Y$(rows, balanced, "ریال")));
  // صورتحساب (`mS`): `se` ⇒ `G$(name, $e, cur)`؛ `Le` ⇒ `__hesabnoShareOrExportStatement(name, $e, cur, {totalDebit: _e.totalDebits, …})` با
  // فیلدهای ناموجود `_e` (undefined)؛ و فراخوان تمام‌صفحه با جمع‌های واقعی (مانده منفی).
  const missing = { totalDebit: undefined, totalCredit: undefined, finalBalance: undefined };
  const real = { totalDebit: 46000000, totalCredit: 3507450, finalBalance: -2507200 };
  scenarios.push(await exportScenario("statement-excel", (env) => env.exp.G$("بانک ملت", STATEMENT_ITEMS, "ریال")));
  scenarios.push(await exportScenario("statement-excel-slash", (env) => env.exp.G$("بانک/ملت:*?", STATEMENT_AMOUNT_ITEMS, "ریال"), undefined, { "hesabno:number_format": "slash" }));
  for (const [name, account, items, totals] of [
    ["statement-share", "بانک ملت", STATEMENT_ITEMS, missing],
    ["statement-share-real", "صندوق <اصلی> & فرعی", STATEMENT_AMOUNT_ITEMS, real],
  ]) {
    const toasts = [];
    const scenario = await exportScenario(name, (env) => {
      const out = env.exp.share(account, items, "ریال", totals);
      env.lastShare = out;
      return out.file;
    }, undefined, { __clipboard: true });
    scenarios.push({ ...scenario, account, totals, summary: undefined });
  }
  for (const s of scenarios.filter((x) => x.name.startsWith("statement-share"))) {
    const env = environment(undefined, { __clipboard: true });
    const toasts = [];
    // `Le` در `mS` آرگومان پنجم (`o`، پیام) را نمی‌دهد.
    const out = env.exp.share(s.account, s.name === "statement-share" ? STATEMENT_ITEMS : STATEMENT_AMOUNT_ITEMS, "ریال", s.totals);
    await Promise.resolve();
    s.summary = out.summaryText;
    s.clipboard = env.clipboard;
    s.toasts = toasts;
  }
  scenarios.push(await exportScenario("statement-pdf-no-totals", (env) => env.exp.W$("بانک ملت", STATEMENT_AMOUNT_ITEMS, "ریال")));

  // نوشتن Vo روی بایگانی پر: ۲۶ قلم قدیمی (یکی با جدول ۳۰ ردیفی، یکی با HTML بلندتر از ۲۵۰۰۰، یکی هم‌شناسه با قلم تازه، یکی tableData غیرآرایه).
  const seed = [];
  for (let i = 0; i < 26; i += 1) seed.push(bigRecord(i));
  seed[1] = bigRecord(1, { tableData: Array.from({ length: 30 }, (_, r) => ({ ردیف: String(r + 1), مقدار: `v${r}` })) });
  seed[2] = bigRecord(2, { contentHtml: "<p>" + "ا".repeat(25001) + "</p>" });
  seed[3] = bigRecord(3, { contentHtml: "<p>کوتاه</p>", unknownKey: { nested: [1, 2.5, null, true] } });
  seed[4] = { ...bigRecord(4), id: `exp-${NOW}` };
  seed[5] = bigRecord(5, { tableData: null });
  scenarios.push(await exportScenario("vo-trim", (env) => env.exp.q$(rows, balanced, "ریال"), JSON.stringify(seed)));

  // بایگانی: حذف یکی، حذف همه، «ذخیره».
  const archive = [];
  const recordsEnv = environment();
  const html = recordsEnv.exp.K$(BALANCE_ACCOUNTS, "ریال");
  const table = { ...recordsEnv.exp.X$(BALANCE_ACCOUNTS, "ریال"), id: "exp-table" };
  const bare = { id: "exp-bare", title: "بی‌محتوا", filename: "bare.xlsx", fileType: "excel", createdAt: "x" };
  const tableWithTypes = { id: "exp-types", title: "انواع", filename: "types.xlsx", fileType: "excel", createdAt: "x", tableData: [{ a: "ab\"c\\\n\t\u0001\u2028", b: 12, c: 1.5, d: null, e: true, f: { g: [1, "x"] }, h: [] }, {}] };
  const archiveSeed = JSON.stringify([html, table, bare, tableWithTypes, { title: "بی‌شناسه ۱", filename: "a.xlsx", fileType: "excel", createdAt: "x" }, { title: "بی‌شناسه ۲", filename: "b.xlsx", fileType: "excel", createdAt: "x" }]);
  const yq = (env, toasts) => {
    const s = (t) => toasts.push(t);
    let f = null;
    const m = (v) => { f = v; };
    const b = () => {};
    const g = () => {};
    const ctx = { V$: env.exp.V$, H$: env.exp.H$, Ua: (blob, name) => { env.downloads.push({ blob, name }); } };
    const N = new Function("V$", "g", "f", "m", "s", `return ${src.remove};`)(ctx.V$, g, f, m, s);
    const y = new Function("H$", "g", "b", "m", "s", `return ${src.clear};`)(ctx.H$, g, b, m, s);
    const j = new Function("Ua", "s", "Blob", `return ${src.save};`)(ctx.Ua, s, Blob);
    return { N, y, j };
  };
  for (const [name, act] of [
    ["delete-html", (a) => a.N(JSON.parse(archiveSeed)[0].id, JSON.parse(archiveSeed)[0].title, { stopPropagation() {} })],
    ["delete-idless", (a) => a.N(undefined, "بی‌شناسه ۱", { stopPropagation() {} })],
    ["clear-all", (a) => a.y()],
  ]) {
    const env = environment(archiveSeed);
    const toasts = [];
    act(yq(env, toasts));
    archive.push({ name, toasts, stored: stored(env) });
  }
  for (const [name, index] of [["save-html", 0], ["save-table", 1], ["save-bare", 2], ["save-table-types", 3]]) {
    const env = environment(archiveSeed);
    const toasts = [];
    const before = env.downloads.length;
    yq(env, toasts).j(JSON.parse(archiveSeed)[index], { stopPropagation() {} });
    const d = env.downloads.slice(before)[0];
    const data = d ? await bytes(d.blob) : null;
    archive.push({ name, index, toasts, filename: d ? d.name : null, mime: d ? d.blob.type : null, text: data ? data.toString("utf8") : null, stored: stored(env) });
  }

  const env = environment();
  const sizes = [0, 1, 1023, 1024, 1075, 1076, 10188, 16201, 1048575, 1048576, 1101005, 5452595].map((n) => [n, env.exp.Ho(n)]);
  const zn = [Date.UTC(2026, 2, 20, 20, 35), Date.UTC(2026, 11, 29, 20, 29), Date.UTC(2027, 2, 20, 9, 37), NOW]
    .map((t) => [t, new Intl.DateTimeFormat("fa-IR", { dateStyle: "medium", timeStyle: "short" }).format(new Date(t))]);
  return {
    now: NOW,
    today: TODAY,
    balanceAccounts: BALANCE_ACCOUNTS,
    trialTree: TRIAL_TREE,
    statementItems: STATEMENT_ITEMS,
    statementAmountItems: STATEMENT_AMOUNT_ITEMS,
    trialRows: rows,
    totals: { balanced, unbalanced },
    scenarios,
    archiveSeed: JSON.parse(archiveSeed),
    archive,
    sizes,
    createdAt: zn,
    rtl: {
      balances: await rtlWorkbook(scenarios.find((x) => x.name === "balances-excel").record.tableData, "مانده حساب‌ها"),
      trial: await rtlWorkbook(scenarios.find((x) => x.name === "trial-excel").record.tableData, "ترازنامه آزمایشی"),
    },
  };
}

async function output() { return `${JSON.stringify(await build(), null, 2)}\n`; }

module.exports = { OUTPUT, output };

if (require.main === module) {
  output().then((text) => {
    if (process.argv.includes("--write")) {
      fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
      fs.writeFileSync(OUTPUT, text);
      console.log(`wrote ${path.relative(root, OUTPUT)}`);
    } else process.stdout.write(text);
  });
}
