/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «بودجه‌بندی هوشمند» (فاز C، برش C-6).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود: تابع «ثبت» فرم `Dq` (`C=W=>{…}` که رکورد بودجه را می‌سازد) و سه تابع صفحهٔ `Mq`
 * (`K` ذخیره: جایگزینی با `id` یا افزودن به ابتدا؛ `Q` حذف با `id`؛ `he` مدل ۵۰-۳۰-۲۰). متن هر تابع از فایل جدا و با متغیرهای
 * ساختگی (state فرم، `setBudgets`، `__hesabnoNextId` قطعی، `Rt` ثابت) اجرا می‌شود؛ آزمون JVM (`BudgetWriteRulesTest`) باید عیناً
 * همان رکوردها را بدهد. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-budget-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-budget-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/budgets/js-budget-write-fixtures.json");

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return { body: text.substring(i, j), index: i };
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const ci = JSON.parse(between(text, ",ci=[", "]").body.substring(4) + "]");
  const dqStart = text.indexOf("Dq=({isOpen:t");
  const submit = between(text, "C=W=>{W.preventDefault(),_sbs(!0);", "};return e.jsxs(e.Fragment", dqStart).body + "}";
  const mqStart = text.indexOf("Mq=({budgets:t");
  const actions = between(text, "K=ne=>{s(F=>", ",ae=ne=>ne<=70", mqStart).body;
  const St = (t) => (t == null ? "" : String(t).replace(/[۰-۹]/g, (n) => String("۰۱۲۳۴۵۶۷۸۹".indexOf(n))).replace(/[٬,]/g, ""));
  // eslint-disable-next-line no-new-func
  const makeSubmit = new Function("_sbs", "_", "u", "k", "g", "y", "o", "T", "I", "E", "f", "n", "s", "ci", "St", "Rt", "__hesabnoNextId",
    `const C=${submit.substring(2)};return C;`);
  // eslint-disable-next-line no-new-func
  const makeActions = new Function("s", "c", "_", "S", "a", "N", "b", "u", "ci", "T", "__hesabnoNextId",
    `let K,Q,he;${actions};return {K,Q,he};`);
  return { ci, St, makeSubmit, makeActions };
}

const { ci, St, makeSubmit, makeActions } = load();
const TODAY = "1405/09/20";

/** `__hesabnoNextId` قطعی: ۱۰۰۰، ۱۰۰۱، … */
function ids(start = 1000) { let next = start; return () => next++; }

/** اجرای «ثبت» فرم با state داده‌شده؛ رکورد ذخیره‌شده یا null (نامعتبر). */
function submit(state, editing) {
  let saved = null;
  let closed = false;
  const C = makeSubmit(() => {}, state.limit, state.title, state.month, state.period, state.year, editing || null,
    state.threshold, state.rollover, state.notes, state.category, (r) => { saved = r; }, () => { closed = true; },
    ci, St, () => TODAY, ids());
  C({ preventDefault() {} });
  return saved ? JSON.parse(JSON.stringify({ record: saved, closed })) : { record: null, closed };
}

const base = { title: "", category: "ALL_EXPENSES", period: "monthly", year: "1405", month: "09", limit: "", threshold: 80, rollover: false, notes: "" };
const legacy = { id: 777, title: "قدیمی", category: "خوراک", period: "monthly", periodYear: "1405", periodMonth: "08", periodLabel: "آبان 1405",
  limitAmount: 500000, alertThresholdPercent: 70, rollover: true, notes: "یادداشت", status: "active", createdAt: "1405/01/05", color: "#10b981", icon: "Utensils" };

const forms = [
  { name: "new-monthly", state: { ...base, title: "  بودجه سوپرمارکت  ", category: "خوراک", limit: "۱،۵۰۰،۰۰۰", rollover: true, notes: "  میوه  " } },
  { name: "new-all-expenses", state: { ...base, title: "سقف کل هزینه‌های ماهانه", limit: "30000000", threshold: 85 } },
  { name: "new-yearly", state: { ...base, title: "درمان", category: "پزشکی و دارو", period: "yearly", month: "07", limit: "۲,۰۰۰,۰۰۰" } },
  { name: "new-quarterly", state: { ...base, title: "قبوض فصل", category: "قبض برق", period: "quarterly", year: "1406", limit: "900000", threshold: 50 } },
  { name: "new-month-name", state: { ...base, title: "اسفند", category: "خوراک", month: "12", limit: "1", threshold: 95 } },
  { name: "invalid-title", state: { ...base, title: "   ", limit: "1000" } },
  { name: "invalid-limit-zero", state: { ...base, title: "x", limit: "۰" } },
  { name: "invalid-limit-text", state: { ...base, title: "x", limit: "abc" } },
  { name: "edit-keeps-id-and-created", editing: legacy, state: { ...base, title: "قدیمی ویرایش", category: "خوراک", month: "08", limit: "۶۰۰،۰۰۰", threshold: 70, rollover: true, notes: "" } },
  { name: "edit-to-yearly", editing: legacy, state: { ...base, title: "قدیمی", category: "خوراک", period: "yearly", year: "1405", month: "08", limit: "500000", threshold: 70, rollover: false, notes: "یادداشت" } },
].map((c) => ({ ...c, today: TODAY, ...submit(c.state, c.editing) }));

/** `K`/`Q`/`he` روی آرایهٔ [budgets] با تراکنش‌های [transactions] برای دورهٔ N/b. */
function page(budgets, transactions, N = "1405", b = "09", editing = null) {
  let list = JSON.parse(JSON.stringify(budgets));
  const toasts = [];
  const set = (fn) => { list = typeof fn === "function" ? fn(list) : fn; };
  const fns = makeActions(set, (t) => toasts.push(t), () => {}, editing, transactions, N, b, TODAY, ci, () => {}, ids(5000));
  return { fns, get list() { return JSON.parse(JSON.stringify(list)); }, toasts };
}

const budgets = [
  { id: 501, title: "سقف کل", category: "ALL_EXPENSES", period: "monthly", periodYear: "1405", periodMonth: "09", periodLabel: "آذر 1405", limitAmount: 30000000, alertThresholdPercent: 80, rollover: false, status: "active", createdAt: "1405/09/01" },
  { id: 502, title: "خوراک", category: "خوراک", period: "monthly", periodYear: "1405", periodMonth: "08", periodLabel: "آبان 1405", limitAmount: 1500000, alertThresholdPercent: 80, rollover: true, status: "active", createdAt: "1405/08/01" },
  { id: 503, title: "درمان سالانه", category: "پزشکی و دارو", period: "yearly", periodYear: "1405", periodLabel: "1405", limitAmount: 2000000, alertThresholdPercent: 80, rollover: false, status: "active", createdAt: "1405/09/01" },
  { id: 504, title: "قبوض", category: "قبض", period: "monthly", periodYear: "1405", periodMonth: "09", periodLabel: "آذر 1405", limitAmount: 500000, alertThresholdPercent: 80, rollover: false, status: "active", createdAt: "1405/09/01" },
];
const income = [
  { id: 1, type: "income", amount: 100000000, date: "1405/09/01" },
  { id: 2, type: "expense", amount: 7000000, date: "1405/09/02" },
  { id: 3, type: "income", amount: 50000001, date: "1405/07/03" },
  { id: 4, type: "transfer", amount: 9000000, date: "1405/09/04" },
];

const models = [
  { name: "income-sum", transactions: income, budgets, N: "1405", b: "09" },
  { name: "no-income-fallback", transactions: income.filter((t) => t.type !== "income"), budgets, N: "1405", b: "09" },
  { name: "odd-income-rounding", transactions: [{ type: "income", amount: 333333333 }], budgets: [], N: "1405", b: "12" },
  { name: "other-month-kept", transactions: [{ type: "income", amount: 1000 }], budgets, N: "1405", b: "08" },
].map((m) => {
  const p = page(m.budgets, m.transactions, m.N, m.b);
  p.fns.he();
  return { ...m, today: TODAY, idStart: 5000, result: p.list, toasts: p.toasts };
});

const saves = [
  (() => { const p = page(budgets, []); const r = { ...budgets[1], title: "خوراک ویرایش" }; p.fns.K(r); return { name: "replace-by-id-new-toast", record: r, editing: false, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(budgets, [], "1405", "09", budgets[1]); const r = { ...budgets[1], title: "خوراک ویرایش" }; p.fns.K(r); return { name: "replace-by-id", record: r, editing: true, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(budgets, []); const r = { ...budgets[0], id: 999, title: "تازه" }; p.fns.K(r); return { name: "prepend", record: r, editing: false, result: p.list, toasts: p.toasts }; })(),
];
const deletes = [
  (() => { const p = page(budgets, []); p.fns.Q(503); return { name: "delete-by-id", id: 503, result: p.list, toasts: p.toasts }; })(),
  (() => { const dup = [...budgets, { ...budgets[3], title: "قبوض تکراری" }]; const p = page(dup, []); p.fns.Q(504); return { name: "delete-duplicate-ids", budgets: dup, id: 504, result: p.list, toasts: p.toasts }; })(),
];

const output = JSON.stringify({
  source: "webview-reference/assets/src/scripts/067-inline.js (Dq submit C, Mq K/Q/he)",
  today: TODAY,
  forms: forms.map(({ name, state, editing, today, record, closed }) => ({ name, state, editing: editing || null, today, record, closed })),
  models,
  saves,
  deletes,
}, null, 2) + "\n";

if (process.argv.includes("--write")) {
  fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
  fs.writeFileSync(OUTPUT, output);
  console.log(`wrote ${path.relative(root, OUTPUT)}`);
} else {
  process.stdout.write(output);
}

module.exports = { output: () => output, OUTPUT };
