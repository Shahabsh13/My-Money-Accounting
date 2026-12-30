/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای «فیلتر تراکنش» فهرست «دفتر تراکنش‌ها و اسناد» (فاز C، برش C-1c).
 *
 * کد واقعی کامپوننت `R9`/`F9` در `067-inline.js` از متن همان فایل جدا و اجرا می‌شود: پیش‌فرض `yb`، شمارش گروه‌های فعال `he`،
 * بدنهٔ فیلتر `ke` (بدون `.sort(Qr)`؛ جست‌وجو خالی و زبانه «همه»)، `St`/`te`/`uk`/`Ot` (کادر مبلغ) و گزینه‌های پروژه/عضو
 * `useMemo` در `F9`. آزمون JVM `TransactionFilterRulesTest` باید همان نتیجه را بدهد. فقط دادهٔ ساختگی؛ اسکریپت WebView دست نمی‌خورد.
 *
 * هر حالت دو نتیجه دارد: `webView` (کد واقعی روی دادهٔ خام) و `native` (همان کد واقعی روی دادهٔ نرمال‌شده: تاریخ سند و مرز بازه با
 * نرمال‌سازی `Qr` — اصلاح فقط Native **B45** — و مبلغ ناموجود = ۰ طبق قاعدهٔ مالک). Native باید `native` را بدهد.
 *
 *   node tools/js/native-transaction-filter-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-transaction-filter-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/transactions/js-transaction-filter-fixtures.json");

/** متن میان [from] (شامل) و [to] (نه شامل) که باید دقیقاً یک بار در اسکریپت باشد. */
function between(text, from, to, offset = 0) {
  const start = text.indexOf(from, offset);
  if (start < 0) throw new Error(`not found: ${from}`);
  if (text.indexOf(from, start + 1) >= 0 && offset === 0) throw new Error(`ambiguous: ${from}`);
  const end = text.indexOf(to, start + from.length);
  if (end < 0) throw new Error(`end not found: ${to}`);
  return text.substring(start, end);
}

/** توابع واقعی 067 به صورت تابع‌های جاوااسکریپت. */
function loadRules() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const te = between(text, "te=t=>{if(t==null)return\"\";", ",St=");
  const st = between(text, "St=t=>t==null?\"\":", ",uk=");
  const uk = between(text, "uk=()=>{try{const t=__safeGet(\"hesabno:numFormat\")", ",F0=");
  const ot = between(text, "Ot=t=>{if(t==null)return\"\";", ",Zn=");
  const yb = between(text, "yb={types:{income:!0", ",F9=");
  const heFn = between(text, "he=M.useMemo(()=>{let Pe=0;", ",[W]),ae=").substring("he=M.useMemo(".length);
  let keFn = between(text, "ke=M.useMemo(()=>{const Pe=W.minAmount", ",[t,f,p,W]),Ee=").substring("ke=M.useMemo(".length);
  const sort = ".sort((ie,J)=>Qr(ie,J,\"desc\"))";
  if (!keFn.endsWith(sort + "}")) throw new Error("ke sort not found");
  keFn = keFn.substring(0, keFn.length - sort.length - 1) + "}";
  const bound = between(text, "const Pe=W.minAmount&&", ",A=W.maxAmount").substring("const Pe=".length);
  const optionsFn = between(text, "M.useMemo(()=>{const T=new Set,P=new Set,I=new Set,U=new Set;", ",[o]);if(!t)return null").substring("M.useMemo(".length);
  // eslint-disable-next-line no-new-func
  return new Function("__safeGet",
    `const ${te},${st},${uk},${ot};const ${yb};\n` +
    `const he=(W)=>(${heFn})();\n` +
    `const ke=(t,W)=>{const f="",p="all";return (${keFn})();};\n` +
    `const bound=(W)=>${bound};\n` +
    `const options=(o)=>(${optionsFn})();\n` +
    "return { te, St, Ot, yb, he, ke, bound, options };")(() => null);
}

/** نرمال‌سازی تاریخ `Qr` (همان عبارت `Qr`). */
function normalizeDate(rules, value) {
  return rules.St(value || "").replace(/-/g, "/").split("/").map((g) => g.padStart(2, "0")).join("/");
}

/** اسناد ساختگی: نوع‌ها، روش‌ها (چک با method/شیء check، نقدی با مبدأ/مقصد)، تاریخ‌های B45، مبلغ ناموجود، پروژه/عضو، پیوست، برچسب. */
function documents() {
  return [
    { id: 1, documentNumber: 1, title: "حقوق آذر", type: "income", amount: 50000000, date: "1405/09/14", account: "ATM Mellat", category: "حقوق", project: "بازسازی", familyMember: "مادر" },
    { id: 2, documentNumber: 2, title: "خرید نان", type: "expense", amount: 250000, date: "1405/09/15", account: "صندوق", category: "خوراک", description: "نان سنگک", attachment: "" },
    { id: 3, documentNumber: 3, title: "انتقال", type: "transfer", amount: 2000000, date: "1405/09/16", account: "ملت", destinationAccount: "بانک ملی" },
    { id: 4, documentNumber: 4, title: "چک اجاره", type: "expense", amount: 3000000, date: "1405/09/12", method: "check", account: "ملت", category: "اجاره", check: { number: "77", status: "pending" } },
    { id: 5, documentNumber: 5, title: "چک دریافتی", type: "income", amount: 800000, date: "1405/09/13", account: "ملت", check: { number: "78" } },
    { id: 6, documentNumber: 6, title: "واریز نقد", type: "transfer", amount: 600000, date: "1405/09/11", account: "ملت", destinationAccount: "صندوق نقد" },
    { id: 7, documentNumber: 7, title: "فیش فارسی", type: "expense", amount: 90000, date: "۱۴۰۵/۰۹/۰۸", account: "ملت", category: "قبوض" },
    { id: 8, documentNumber: 8, title: "تاریخ خط‌تیره", type: "expense", amount: 120000, date: "1405-09-13", account: "ملت", category: "تاکسی", project: "سفر شمال" },
    { id: 9, documentNumber: 9, title: "روز تک‌رقمی", type: "income", amount: 70000, date: "1405/9/5", account: "ملت", category: "سود" },
    { id: 10, documentNumber: 10, title: "بی‌مبلغ", type: "expense", date: "1405/09/10", account: "ملت", category: "متفرقه" },
    { id: 11, documentNumber: 11, title: "بی‌تاریخ", type: "expense", amount: 15000, account: "ملت", category: "متفرقه" },
    { id: 12, documentNumber: 12, title: "پیوست‌دار", type: "expense", amount: 450000, date: "1405/09/16", account: "ملت", category: "پزشکی", attachment: "attref:abc", familyMember: "پدر" },
    { id: 13, documentNumber: 13, title: "سفر کیش", type: "expense", amount: 9000000, date: "1405/09/17", account: "Bank Saman", category: "سفر", tags: ["Travel", "تعطیلات"], project: "بازسازی", familyMember: "مادر" },
    { id: 14, documentNumber: 14, title: "دریافت از علی", type: "income", amount: 1000000, date: "1405/09/17", account: "علی", category: "اشخاص", destinationAccount: "صندوق" },
  ];
}

/** حالت‌های فیلتر روی `yb` (کلید `amount` متن خام کاربر است و مثل کادر با `Ot` قالب‌بندی می‌شود). */
function filterCases(rules) {
  const base = () => JSON.parse(JSON.stringify(rules.yb));
  const ot = (v) => rules.Ot(v);
  const cases = [
    ["default", {}],
    ["no-income", { types: { income: false } }],
    ["only-income", { types: { expense: false, transfer: false } }],
    ["no-transfer", { types: { transfer: false } }],
    ["no-cash", { methods: { cash: false } }],
    ["no-bank", { methods: { bank: false } }],
    ["no-check", { methods: { check: false } }],
    ["only-check", { methods: { cash: false, bank: false } }],
    ["start-date", { startDate: "1405/09/10" }],
    ["end-date", { endDate: "1405/09/12" }],
    ["range", { startDate: "1405/09/10", endDate: "1405/09/16" }],
    ["received-from", { receivedFrom: "atm" }],
    ["received-category", { receivedFrom: "حقوق" }],
    ["paid-to", { paidTo: "صندوق" }],
    ["min-amount", { minAmount: ot("100000") }],
    ["max-amount", { maxAmount: ot("۵۰۰۰۰۰") }],
    ["amount-range", { minAmount: ot("100000"), maxAmount: ot("3000000") }],
    ["amount-zero", { minAmount: ot("0") }],
    ["description", { description: "سنگک" }],
    ["description-title", { description: "چک" }],
    ["project", { project: "بازسازی" }],
    ["member", { member: "پدر" }],
    ["attachment", { hasAttachmentOnly: true }],
    ["event-tag", { event: "travel" }],
    ["event-title", { event: "کیش" }],
    ["combined", { types: { transfer: false }, startDate: "1405/09/10", endDate: "1405/09/16", minAmount: ot("100000"), project: "" }],
    ["everything", { types: { income: false }, methods: { check: false }, startDate: "1405/09/01", receivedFrom: "ملت", paidTo: "x", minAmount: ot("1"), description: "a", project: "p", member: "m", event: "e", hasAttachmentOnly: true }],
  ];
  return cases.map(([name, patch]) => {
    const f = base();
    for (const [k, v] of Object.entries(patch)) {
      if (k === "types" || k === "methods") Object.assign(f[k], v);
      else f[k] = v;
    }
    return { name, filter: f };
  });
}

/** همان کد روی دادهٔ نرمال‌شدهٔ Native: تاریخ‌ها با `Qr`، مبلغ ناموجود ⇒ ۰. */
function nativeInputs(rules, items, filter) {
  const docs = items.map((t) => ({
    ...t,
    date: t.date ? normalizeDate(rules, t.date) : t.date,
    amount: typeof t.amount === "number" && Number.isFinite(t.amount) ? t.amount : 0,
  }));
  const f = { ...filter };
  if (f.startDate) f.startDate = normalizeDate(rules, f.startDate);
  if (f.endDate) f.endDate = normalizeDate(rules, f.endDate);
  return { docs, f };
}

function buildFixtures() {
  const rules = loadRules();
  const items = documents();
  const ids = (list) => list.map((t) => String(t.id));
  const cases = filterCases(rules).map(({ name, filter }) => {
    const n = nativeInputs(rules, items, filter);
    return {
      name,
      filter,
      count: rules.he(filter),
      min: rules.bound(filter),
      webView: ids(rules.ke(items, filter)),
      native: ids(rules.ke(n.docs, n.f)),
    };
  });
  const amounts = ["", "0", "۱۲۳۴۵۶۷", "12,345", "۱۲٬۳۴۵", "-500", "1۲3abc", "۰۰۷"].map((raw) => {
    const shown = rules.Ot(raw);
    return { raw, shown, bound: rules.bound({ minAmount: shown }) };
  });
  const options = rules.options(items);
  return {
    defaults: rules.yb,
    transactions: items,
    cases,
    amounts,
    options: { projects: options.projects, members: options.members },
  };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 2) + "\n";
}

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.writeFileSync(OUTPUT, serialize());
    console.log(`wrote ${path.relative(root, OUTPUT)}`);
  } else {
    process.stdout.write(serialize());
  }
}

module.exports = { OUTPUT, buildFixtures, serialize, loadRules };
