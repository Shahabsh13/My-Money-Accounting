/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «دوره‌ای و میانبرهای سریع» (فاز C، برش C-7).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود:
 * - فرم `Eq`: پیش‌فرض‌های `useEffect` (فرم تازه/ویرایش)، الگوی آماده `Ce` و «ثبت» `ge` (رکورد قاعده)؛
 * - صفحهٔ `Aq`: ذخیره `T` (جایگزینی با `id` یا افزودن به ابتدا)، توقف/فعال‌سازی `P`، حذف `I` و «ثبت نوبت جاری» `U` (سند + قاعدهٔ بعدی)؛
 * - تاریخ `xk` (با `ns`، `lr`، `rn`، `f9`)؛
 * - صفحهٔ `P9`: میانبر تازه `L9`، ذخیره `S`، جابه‌جایی `_`، کلید `z` و حذف پنجرهٔ تأیید.
 * متن هر تابع از فایل جدا و با متغیرهای ساختگی (state فرم، `setRecurringRules`، `__hesabnoNextId` قطعی، `Rt`/`lh` ثابت) اجرا
 * می‌شود؛ آزمون JVM (`RecurringWriteRulesTest`) باید عیناً همان رکوردها را بدهد (یا اصلاح B مستند را). فقط دادهٔ ساختگی؛ WebView
 * دست نمی‌خورد.
 *
 *   node tools/js/native-recurring-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-recurring-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/recurring/js-recurring-write-fixtures.json");

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return { body: text.substring(i, j), index: i };
}

const TODAY = "1405/09/20";
const NOW = "10:15:00";

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const def = (name, next) => between(text, `,${name}=`, `,${next}=`).body.substring(1);
  // تاریخ: rn/f9 (طول ماه، کبیسه)، ns (روز)، lr (ماه)، xk (دوره).
  const dates = [def("f9", "rn"), def("rn", "x9"), def("lr", "Ma"), def("ns", "xk"), def("xk", "hk")]
    .map((d) => `const ${d};`).join("\n");
  const St = "const St=t=>t==null?\"\":String(t).replace(/[۰-۹]/g,n=>String(\"۰۱۲۳۴۵۶۷۸۹\".indexOf(n))).replace(/[٬,]/g,\"\");";
  const te = "const te=t=>{if(t==null)return\"\";const s=String(t),n=[\"۰\",\"۱\",\"۲\",\"۳\",\"۴\",\"۵\",\"۶\",\"۷\",\"۸\",\"۹\"];return s.replace(/\\d/g,a=>n[parseInt(a,10)])};";
  const prelude = `${St}${te}const Rt=()=>${JSON.stringify(TODAY)};const lh=()=>${JSON.stringify(NOW)};${dates}`;

  const eqStart = text.indexOf("Eq=({isOpen:t");
  const cq = JSON.parse(between(text, "Cq=[", "],Eq=").body.substring(3).replace(/([{,])(\w+):/g, '$1"$2":').replace(/!0/g, "true") + "]");
  const effect = between(text, "if(M.useEffect(()=>{var Ae,le,Pe;", "},[o,t]),!t)return null", eqStart).body.substring("if(M.useEffect(()=>{".length);
  const template = between(text, "Ce=Ae=>{", "},ge=Ae=>", eqStart).body + "}";
  const submit = between(text, "ge=Ae=>{var ie;", ";return e.jsxs(e.Fragment", eqStart).body;
  const aqStart = text.indexOf("Aq=({recurringRules:t");
  const actions = between(text, "T=E=>{s(V=>", ";return e.jsxs(\"main\"", aqStart).body;
  const p9Start = text.indexOf("P9=({shortcuts:t");
  const l9 = between(text, "L9=()=>", ",__HesabnoRecurringShortcutTabs=").body.substring(3);
  const shortcutActions = between(text, "const S=()=>{var X,B,ee;", ";return e.jsxs(\"main\"", p9Start).body.substring(6);
  const deleteBody = between(text, "onClick:()=>{s(X=>X.filter(B=>B.id!==u))", ",x(null)}", p9Start).body.substring("onClick:()=>{".length);

  // eslint-disable-next-line no-new-func
  const makeForm = new Function("o", "a", "__hesabnoNextId", "setters",
    `${prelude}
    const [c,x,m,b,N,j,S,z,P,U,V,B,C,ce,K,he,_srs]=setters;
    const l=setters.type();
    const Ee=a.filter(Ae=>(Ae.group==="bank"||Ae.group==="cash")&&Ae.active),xe=a.filter(Ae=>(l==="income"?Ae.group==="income":Ae.group==="expense")&&Ae.active);
    const effect=()=>{${effect}};
    const Ce=${template.substring(3)};
    return {effect,Ce,Ee};`);
  // eslint-disable-next-line no-new-func
  const makeSubmit = new Function("o", "a", "__hesabnoNextId", "n", "s", "_srs", "st",
    `${prelude}
    const {l,u,f,p,g,y,k,_,T,I,E,X,ee,W,re,Q}=st;
    const Ee=a.filter(Ae=>(Ae.group==="bank"||Ae.group==="cash")&&Ae.active);
    const ge=${submit.substring(3)};return ge;`);
  // eslint-disable-next-line no-new-func
  const makeActions = new Function("s", "c", "o", "b", "N", "p", "__hesabnoNextId",
    `${prelude}const y=Rt();let T,P,I,U;${actions};return {T,P,I,U,xk};`);
  // eslint-disable-next-line no-new-func
  const makeShortcuts = new Function("l", "s", "c", "b", "u", "__hesabnoNextId",
    `const L9=${l9};let S,_,z;${shortcutActions};const del=()=>{${deleteBody}};return {L9,S,_,z,del};`);
  return { cq, makeForm, makeSubmit, makeActions, makeShortcuts, xkDef: dates };
}

const { cq, makeForm, makeSubmit, makeActions, makeShortcuts } = load();

/** `__hesabnoNextId` قطعی: ۱۰۰۰، ۱۰۰۱، … */
function ids(start = 1000) { let next = start; return () => next++; }
const clone = (v) => (v === undefined ? undefined : JSON.parse(JSON.stringify(v)));

const accounts = [
  { id: 1, name: "خوراک", group: "expense", active: true },
  { id: 2, name: "اجاره‌بها", group: "expense", active: true },
  { id: 3, name: "حقوق و دستمزد", group: "income", active: true },
  { id: 4, name: "بانک ملت", group: "bank", active: true },
  { id: 5, name: "صندوق", group: "cash", active: true },
  { id: 6, name: "بانک قدیمی", group: "bank", active: false },
  { id: 7, name: "اجاره دریافتی", group: "income", active: true },
];
const noBanks = accounts.filter((a) => a.group !== "bank" && a.group !== "cash");

const FIELDS = ["type", "title", "amount", "category", "fromAccount", "toAccount", "frequency", "intervalValue", "dayOfMonth",
  "startDate", "endDateEnabled", "endDate", "maxExecutions", "autoCreate", "remindDaysBefore", "description"];

/** پیش‌فرض‌های فرم (`useEffect`) با نوع فعلی [type]؛ state فرم یا null. */
function defaults(editing, accts, type = "expense") {
  const state = {};
  const setters = FIELDS.map((f) => (v) => { state[f] = v; });
  setters.type = () => type;
  setters.push(() => {});
  const { effect } = makeForm(editing || null, accts, ids(), setters);
  try {
    effect();
  } catch (e) {
    return { error: String(e.message || e) };
  }
  return clone(state);
}

/** الگوی آماده [i] روی state [base]. */
function template(i, base) {
  const state = { ...base };
  const setters = FIELDS.map((f) => (v) => { state[f] = v; });
  setters.type = () => base.type;
  setters.push(() => {});
  const { Ce } = makeForm(null, accounts, ids(), setters);
  Ce(cq[i]);
  return clone(state);
}

/** «ثبت» فرم با state [st]؛ رکورد یا null. */
function submit(st, editing, accts = accounts) {
  let saved = null;
  let closed = false;
  const s = {
    l: st.type, u: st.title, f: st.amount, p: st.category, g: st.fromAccount, y: st.toAccount, k: st.frequency, _: st.intervalValue,
    T: st.dayOfMonth, I: st.startDate, E: st.endDateEnabled, X: st.endDate, ee: st.maxExecutions, W: st.autoCreate, re: st.remindDaysBefore,
    Q: st.description,
  };
  const ge = makeSubmit(editing || null, accts, ids(), (r) => { saved = r; }, () => { closed = true; }, () => {}, s);
  ge({ preventDefault() {} });
  return { record: clone(saved), closed };
}

const blank = defaults(null, accounts);
const legacy = {
  id: 777, title: "اجاره خانه", type: "expense", amount: 25000000, category: "اجاره‌بها", fromAccount: "بانک ملت", frequency: "monthly",
  intervalValue: 1, dayOfMonth: 5, startDate: "1405/01/05", endDate: "1406/01/05", nextDueDate: "1405/10/05", lastExecutionDate: "1405/09/05",
  totalExecutions: 8, maxExecutions: 12, autoCreate: true, remindDaysBefore: 3, status: "paused", description: "قرارداد", createdAt: "1405/01/01",
  project: "خانه", color: "#f00",
};

const forms = [
  { name: "defaults-new", editing: null, accounts, state: blank },
  { name: "defaults-new-no-banks", editing: null, accounts: noBanks, state: defaults(null, noBanks) },
  { name: "defaults-new-income-type", editing: null, accounts, state: defaults(null, accounts, "income") },
  { name: "defaults-edit", editing: legacy, accounts, state: defaults(legacy, accounts) },
  { name: "defaults-edit-missing-amount", editing: { ...legacy, amount: undefined }, accounts, state: defaults({ ...legacy, amount: undefined }, accounts) },
].map((f) => ({ ...f, editing: clone(f.editing) }));

const templates = cq.map((t, i) => ({ name: `template-${i}`, template: t, before: blank, state: template(i, blank) }));

const submits = [
  { name: "new-expense-monthly", state: { ...blank, title: "  اجاره  ", amount: "۲۵،۰۰۰،۰۰۰", dayOfMonth: 5, description: "  قرارداد  ", maxExecutions: "۱۲" } },
  { name: "new-income-weekly", state: { ...blank, type: "income", title: "حقوق", amount: "1500000", category: "حقوق و دستمزد", frequency: "weekly", intervalValue: 2, autoCreate: true, remindDaysBefore: 0 } },
  { name: "new-transfer-quarterly", state: { ...blank, type: "transfer", title: "پس‌انداز", amount: "۳٬۰۰۰٬۰۰۰", frequency: "quarterly", startDate: "1405/11/30" } },
  { name: "new-yearly-leap", state: { ...blank, title: "بیمه", amount: "900000", frequency: "yearly", startDate: "1403/12/30" } },
  { name: "new-semiannual-31", state: { ...blank, title: "عوارض", amount: "900000", frequency: "semiannual", startDate: "1405/06/31" } },
  { name: "new-daily-month-end", state: { ...blank, title: "روزانه", amount: "1000", frequency: "daily", intervalValue: 3, startDate: "1405/12/28" } },
  { name: "new-biweekly", state: { ...blank, title: "دو هفته", amount: "1000", frequency: "biweekly", startDate: "1405/09/25" } },
  { name: "new-empty-category-and-from", state: { ...blank, title: "خالی", amount: "5000", category: "", fromAccount: "" } },
  { name: "new-max-zero", state: { ...blank, title: "صفر", amount: "5000", maxExecutions: "۰" } },
  { name: "invalid-title", state: { ...blank, title: "   ", amount: "1000" } },
  { name: "invalid-amount-zero", state: { ...blank, title: "x", amount: "۰" } },
  { name: "invalid-amount-text", state: { ...blank, title: "x", amount: "abc" } },
  { name: "edit-keeps-schedule", editing: legacy, state: { ...defaults(legacy, accounts), title: "اجاره ویرایش", amount: "۲۶،۰۰۰،۰۰۰", frequency: "monthly", startDate: "1405/02/01" } },
  { name: "edit-to-weekly-drops-day", editing: legacy, state: { ...defaults(legacy, accounts), frequency: "weekly", intervalValue: 2, endDateEnabled: false, maxExecutions: "", description: "" } },
].map((c) => ({ ...c, editing: clone(c.editing) || null, ...submit(c.state, c.editing, c.accounts || accounts) }));

const noBanksSubmit = { name: "new-no-banks-from", accounts: noBanks, state: { ...defaults(null, noBanks), title: "بی بانک", amount: "7000", fromAccount: "" } };
submits.push({ ...noBanksSubmit, editing: null, ...submit(noBanksSubmit.state, null, noBanks) });

const xkCases = [
  ["1405/09/20", "daily", 1], ["1405/06/31", "daily", 1], ["1405/12/29", "daily", 1], ["1403/12/29", "daily", 1], ["1405/09/20", "weekly", 1],
  ["1405/09/28", "weekly", 2], ["1405/09/20", "biweekly", 1], ["1405/12/25", "biweekly", 1], ["1405/06/31", "monthly", 1], ["1405/11/30", "monthly", 1],
  ["1403/11/30", "monthly", 1], ["1405/12/29", "monthly", 1], ["1405/09/20", "quarterly", 1], ["1405/11/30", "quarterly", 1], ["1405/06/31", "semiannual", 1],
  ["1403/12/30", "yearly", 1], ["1405/09/20", "yearly", 2], ["1405/09/20", "unknown", 3], ["", "monthly", 1], ["۱۴۰۵/۰۹/۲۰", "monthly", 1],
  ["1405-09-20", "weekly", 1], ["1405/09", "monthly", 1], ["abc/09/20", "monthly", 1], ["1405/12/30", "monthly", 1], ["1405/09/20", "monthly", 12],
];

/** `T`/`P`/`I`/`U` روی آرایهٔ [rules]. */
function page(rules, editing = null) {
  let list = clone(rules);
  const toasts = [];
  const docs = [];
  const set = (fn) => { list = typeof fn === "function" ? fn(list) : fn; };
  const fns = makeActions(set, (t) => toasts.push(t), (d) => docs.push(clone(d)), () => {}, () => {}, editing, ids(5000));
  return { fns, get list() { return clone(list); }, toasts, docs };
}

const rules = [
  { id: 11, title: "اجاره", type: "expense", amount: 25000000, category: "اجاره‌بها", fromAccount: "بانک ملت", frequency: "monthly", intervalValue: 1, dayOfMonth: 5, startDate: "1405/01/05", nextDueDate: "1405/09/05", totalExecutions: 8, maxExecutions: 12, autoCreate: false, remindDaysBefore: 2, status: "active", createdAt: "1405/01/01", project: "خانه" },
  { id: 12, title: "حقوق", type: "income", amount: 90000000, category: "حقوق و دستمزد", fromAccount: "بانک ملت", frequency: "monthly", intervalValue: 1, dayOfMonth: 28, startDate: "1405/01/28", nextDueDate: "1405/09/28", totalExecutions: 0, autoCreate: false, remindDaysBefore: 2, status: "paused", createdAt: "1405/01/01" },
  { id: 13, title: "پس‌انداز", type: "transfer", amount: 3000000, category: "انتقال دوره‌ای", fromAccount: "بانک ملت", toAccount: "صندوق", frequency: "weekly", intervalValue: 2, startDate: "1405/09/01", nextDueDate: "1405/09/15", totalExecutions: 1, maxExecutions: 2, autoCreate: false, remindDaysBefore: 1, status: "active", createdAt: "1405/09/01" },
  { id: 14, title: "بی‌وضعیت", type: "expense", amount: 1000, category: "خوراک", fromAccount: "صندوق", frequency: "yearly", startDate: "1404/12/30", createdAt: "1404/12/30" },
  { id: 13, title: "هم‌شناسه", type: "expense", amount: 2000, category: "خوراک", fromAccount: "صندوق", frequency: "daily", intervalValue: 1, nextDueDate: "1405/09/20", totalExecutions: 3, status: "active", createdAt: "1405/09/01" },
];

const saves = [
  (() => { const p = page(rules); const r = { ...rules[0], title: "اجاره ویرایش" }; p.fns.T(r); return { name: "replace-by-id-new-toast", record: r, editing: false, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(rules, rules[0]); const r = { ...rules[0], title: "اجاره ویرایش" }; p.fns.T(r); return { name: "replace-by-id", record: r, editing: true, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(rules, rules[2]); const r = { ...rules[4], title: "هم‌شناسه ویرایش" }; p.fns.T(r); return { name: "replace-first-duplicate-id", record: r, editing: true, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(rules); const r = { ...rules[0], id: 999, title: "تازه" }; p.fns.T(r); return { name: "prepend", record: r, editing: false, result: p.list, toasts: p.toasts }; })(),
];
const toggles = [0, 1, 3, 2].map((i) => { const p = page(rules); p.fns.P(rules[i]); return { name: `toggle-${i}`, index: i, result: p.list, toasts: p.toasts }; });
const deletes = [
  (() => { const p = page(rules); p.fns.I(12); return { name: "delete-by-id", id: 12, result: p.list, toasts: p.toasts }; })(),
  (() => { const p = page(rules); p.fns.I(13); return { name: "delete-duplicate-ids", id: 13, result: p.list, toasts: p.toasts }; })(),
];
const registers = [0, 2, 3, 4].map((i) => {
  const p = page(rules);
  p.fns.U(rules[i]);
  return { name: `register-${i}`, index: i, today: TODAY, time: NOW, idStart: 5000, documents: p.docs, result: p.list, toasts: p.toasts };
});
const xk = (() => { const p = page([]); return xkCases.map(([date, frequency, interval]) => ({ date, frequency, interval, today: TODAY, result: p.fns.xk(date, frequency, interval) })); })();

// ── میانبرها (`P9`) ──────────────────────────────────────────────────────────────────────────────────────────────────
const shortcutList = [
  { id: 21, name: "نان", type: "expense", amount: "50000", from: "صندوق", to: "خوراک", enabled: true, project: "خانه" },
  { id: 22, name: "حقوق", type: "income", from: "بانک ملت", to: "حقوق و دستمزد", enabled: false, description: "ماهانه" },
  { id: 23, name: "انتقال", type: "transfer", amount: "100", from: "بانک ملت", to: "صندوق", enabled: true },
  { id: 21, name: "هم‌شناسه", type: "expense", from: "صندوق", to: "خوراک" },
];

function shortcuts(list, form) {
  let items = clone(list);
  let draft = clone(form);
  let submitted = false;
  let deleting = null;
  const set = (fn) => { items = typeof fn === "function" ? fn(items) : fn; };
  const fns = makeShortcuts(draft, set, (v) => { draft = v; }, (v) => { submitted = v; }, null, ids(6000));
  return { fns, get list() { return clone(items); }, get draft() { return clone(draft); }, get submitted() { return submitted; }, setDeleting(id) { deleting = id; return makeShortcuts(draft, set, () => {}, () => {}, id, ids(6000)); } };
}

const newShortcut = (() => { const p = shortcuts([], null); return p.fns.L9(); })();
const shortcutSaves = [
  { name: "new-append", form: { ...newShortcut, name: "  قهوه  ", amount: " 45000 ", from: " صندوق ", to: " خوراک ", description: "  صبح  " } },
  { name: "new-no-amount", form: { ...newShortcut, type: "income", name: "اجاره", from: "بانک ملت", to: "اجاره دریافتی", description: "" } },
  { name: "edit-keeps-keys", form: { ...shortcutList[0], name: "نان بربری", amount: "", description: undefined } },
  { name: "edit-duplicate-id", form: { ...shortcutList[3], name: "هم‌شناسه ویرایش", type: "expense" } },
  { name: "edit-transfer-keeps-type", form: { ...shortcutList[2], type: shortcutList[2].type || "expense", name: "انتقال ۲" } },
  { name: "edit-numeric-amount", form: { ...shortcutList[0], amount: 50000 } },
  { name: "invalid-name", form: { ...newShortcut, name: "  ", from: "صندوق", to: "خوراک" } },
  { name: "invalid-to", form: { ...newShortcut, name: "x", from: "صندوق" } },
  { name: "invalid-from", form: { ...newShortcut, name: "x", to: "خوراک", from: "  " } },
].map((c) => {
  const p = shortcuts(shortcutList, c.form);
  let error = null;
  try { p.fns.S(); } catch (e) { error = String(e.message || e); }
  return { name: c.name, form: clone(c.form), result: p.list, closed: p.draft === null, submitted: p.submitted, error };
});
const shortcutMoves = [[0, -1], [0, 1], [2, 1], [3, 1], [1, -1]].map(([i, d]) => { const p = shortcuts(shortcutList, null); p.fns._(i, d); return { name: `move-${i}-${d}`, index: i, delta: d, result: p.list }; });
const shortcutToggles = [21, 22, 23].map((id) => { const p = shortcuts(shortcutList, null); p.fns.z(id); return { name: `toggle-${id}`, id, result: p.list }; });
const shortcutDeletes = [22, 21].map((id) => { const p = shortcuts(shortcutList, null); p.setDeleting(id).del(); return { name: `delete-${id}`, id, result: p.list }; });

const output = JSON.stringify({
  source: "webview-reference/assets/src/scripts/067-inline.js (Eq effect/Ce/ge, Aq T/P/I/U, xk/ns/lr, P9 L9/S/_/z/delete)",
  today: TODAY,
  time: NOW,
  accounts,
  templates: cq,
  forms,
  templateApplied: templates,
  submits: submits.map(({ name, state, editing, accounts: a, record, closed }) => ({ name, state, editing, noBanks: a === noBanks, record, closed })),
  xk,
  rules,
  saves,
  toggles,
  deletes,
  registers,
  shortcuts: shortcutList,
  newShortcut: { ...newShortcut, id: "<nextId>" },
  shortcutSaves,
  shortcutMoves,
  shortcutToggles,
  shortcutDeletes,
}, null, 2) + "\n";

if (process.argv.includes("--write")) {
  fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
  fs.writeFileSync(OUTPUT, output);
  console.log(`wrote ${path.relative(root, OUTPUT)}`);
} else {
  process.stdout.write(output);
}

module.exports = { output: () => output, OUTPUT };
