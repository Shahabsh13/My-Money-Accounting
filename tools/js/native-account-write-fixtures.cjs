/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «سرفصل حساب‌ها» و انتخابگر حساب (فاز C، برش C-3).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود: کنش‌های صفحهٔ `I9` (`V` کد خودکار، `X` پیش‌نویس تازه، `ee` ذخیره، `C` سنجاق،
 * `W` فعال/غیرفعال، `ce` حذف/غیرفعال‌سازی/قفل)، فرم `wk` (تغییر بانک/شماره حساب/عنوان/کارت/شبا/مانده و «ذخیره» `ce`)،
 * `Jd`/`yk`/`fs`/`te` (نام حساب بانکی)، کنش‌های انتخابگر `Mr` (`F`، `H`، `ke`) و `_e`/`Oe` سطح App (سنجاق و ثبت حساب از
 * انتخابگر با پیام کوتاه)؛ `__hesabnoIsLocked` از `000-default-accounts.js`. هر تابع با متن خودش از فایل جدا و با متغیرهای
 * ساختگی اجرا می‌شود؛ آزمون JVM (`AccountWriteRulesTest`) باید عیناً همان نتیجه‌ها را بدهد. فقط دادهٔ ساختگی.
 *
 *   node tools/js/native-account-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-account-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const DEFAULTS_SCRIPT = path.join(root, "webview-reference/assets/src/scripts/000-default-accounts.js");
const OUTPUT = path.join(root, "app/src/test/resources/accounts/js-account-write-fixtures.json");

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return { body: text.substring(i, j), index: i };
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const te = eval(`(${between(text, "te=t=>{if(t==null)return\"\";", ",St=t=>").body.substring(3)})`); // eslint-disable-line no-eval
  const fsList = JSON.parse(between(text, "fs=[{name:\"بانک مسکن\"", "]").body.substring(3)
    .replace(/([{,])(\w+):/g, '$1"$2":') + "]");
  const yk = between(text, "function yk(t){", "function ", 10).body;
  const jd = between(text, "function Jd(t,s,n,a){", "const Pa=").body;
  // eslint-disable-next-line no-new-func
  const Jd = new Function("fs", "te", `${yk}${jd}return Jd;`)(fsList, te);
  const i9 = text.indexOf("I9=({accounts:t=[],setAccounts:s");
  const page = between(text, "V=K=>{const Q=t.filter(F=>F.group===l&&F.parentId===K)", ",re=T.filter(K=>K.pinned", i9).body;
  // eslint-disable-next-line no-new-func
  const makePage = new Function("t", "s", "l", "_", "z", "b", "m", "j", "x", "k", "S", "U", "alert", "window", "CustomEvent", "__hesabnoNextId",
    `let V,X,B,ee,C,W,ce;${page};return {V,X,B,ee,C,W,ce};`);
  const wk = text.indexOf("wk=({open:t,draft:s,group:n");
  const form = between(text, "V=K=>{T(null),f(Q=>{if(!Q)return Q;const he=Jd(", ";return e.jsxs(\"div\",{className:\"fixed inset-0 z-50", wk).body;
  // eslint-disable-next-line no-new-func
  const makeForm = new Function("x", "f", "T", "g", "y", "_", "S", "k", "j", "P", "_sas", "u", "Jd",
    `const ${form};return {V,X,B,ee,C,W,ce};`);
  const mr = text.indexOf("Mr=({open:t,title:s=");
  const picker = between(text, "F=xe=>{const Ce=a.filter(A=>A.group===U&&A.parentId===xe)", ",Ee=(xe,Ce)=>{", mr).body;
  // eslint-disable-next-line no-new-func
  const makePicker = new Function("a", "U", "re", "K", "W", "g", "ee", "E", "X", "__hesabnoNextId", `const ${picker};return {F,H,ke};`);
  const app = between(text, "_e=L=>{const se=!!L.pinned;", ",$e=()=>{re([])").body;
  // eslint-disable-next-line no-new-func
  const makeApp = new Function("K", "Q", "Pe", `const ${app};return {_e,Oe};`);
  const sl = JSON.parse(between(text, "sl=[{id:\"expense\"", "]").body.substring(3).replace(/([{,])(\w+):/g, '$1"$2":') + "]");
  const defaults = fs.readFileSync(DEFAULTS_SCRIPT, "utf8");
  const lockedCodes = JSON.parse(defaults.match(/var DEFAULTS = (\[.*?\]);\n/)[1]).map((a) => a.code);
  const isLockedSrc = between(defaults, "window.__hesabnoIsLocked = function (a) {", "};").body;
  // eslint-disable-next-line no-new-func
  const isLocked = new Function("LOCKED_CODES", "window", `${isLockedSrc}};return window.__hesabnoIsLocked;`)(lockedCodes, {});
  return { te, Jd, makePage, makeForm, makePicker, makeApp, sl, lockedCodes, isLocked };
}

const L = load();
const clone = (v) => JSON.parse(JSON.stringify(v));
/** `__hesabnoNextId` قطعی: ۹۰۰۰، ۹۰۰۱، … */
function ids(start = 9000) { let next = start; return () => next++; }

const accounts = [
  { id: 1, group: "expense", code: "501", name: "اغذیه", picture: "🍲", parentId: null, active: true, pinned: false, system: false, locked: true },
  { id: 2, group: "expense", code: "50101", name: "خرید روزانه و سوپرمارکت", picture: "🛒", parentId: 1, active: true, pinned: true, system: false, locked: true },
  { id: 3, group: "expense", code: "50102", name: "میوه و سبزیجات", picture: "🍎", parentId: 1, active: true, pinned: false, system: false, locked: true },
  { id: 4, group: "expense", code: "50109", name: "کافه", picture: "☕", parentId: 1, active: true, pinned: false, description: "قهوه", tag: "x" },
  { id: 5, group: "expense", code: "520", name: "تست", picture: "🧪", parentId: null, active: true, pinned: false },
  { id: 6, group: "expense", code: "52001", name: "تست فرزند", picture: "🧪", parentId: 5, active: false, pinned: false },
  { id: 7, group: "expense", code: "abc", name: "کد بد", picture: "🏷️", parentId: 5, active: true, pinned: false },
  { id: 8, group: "income", code: "401", name: "حقوق", picture: "💼", parentId: null, active: true, pinned: false },
  { id: 20, group: "bank", code: "12001", name: "بانک ملت (جاری) - ۱۲۳۴۵۶", picture: "🏦", parentId: null, active: true, pinned: true, bankName: "بانک ملت", accountNumber: "0099123456", customTitle: "جاری", initialBalance: 5000000, sheba: "IR12", branch: "مرکزی" },
  { id: 21, group: "bank", code: "12002", name: "بانک سامان - ۹۸۷۶", picture: "🏦", parentId: null, active: true, pinned: false, bankName: "بانک سامان", accountNumber: "9876" },
  { id: 30, group: "cash", code: "11001", name: "صندوق اصلی", picture: "💵", parentId: null, active: true, pinned: false, locked: true },
  { id: 40, group: "person", code: "13001", name: "علی رضایی", picture: "👤", parentId: null, active: true, pinned: false },
  { id: 41, group: "person", code: "13002", name: "Sara", picture: "👤", active: false, pinned: false },
  { id: 50, group: "liability", code: "206", name: "اسناد پرداختنی", picture: "📤", parentId: null, active: true, pinned: false, system: true },
  { id: 40, group: "person", code: "13003", name: "علی رضایی تکراری", picture: "👤", parentId: null, active: true, pinned: false },
];
const groupOf = (id) => L.sl.find((g) => g.id === id);

// ---------- کد خودکار (`V` صفحه و `F` انتخابگر) و پیش‌نویس تازه (`X`/`H`) ----------
function pageFns(list, group, opts = {}) {
  const state = { list: clone(list), expanded: opts.expanded ? [...opts.expanded] : [], draft: null, isNew: null, menu: "open", del: opts.del || null, alerts: [], confirms: [], events: [], undo: null };
  const set = (fn) => { state.list = typeof fn === "function" ? fn(state.list) : fn; };
  const win = {
    confirm: (m) => { state.confirms.push(m); return opts.confirm !== false; },
    alert: (m) => state.alerts.push(m),
    __hesabnoIsLocked: L.isLocked,
    dispatchEvent: (e) => state.events.push(e.type),
  };
  Object.defineProperty(win, "__hesabnoUndoAccount", { set(v) { state.undo = v; }, get() { return state.undo; } });
  class Ev { constructor(type) { this.type = type; } }
  const g = groupOf(group);
  const z = group === "expense" || group === "income";
  const T = state.list.filter((a) => a.group === group);
  const fns = L.makePage(state.list, set, group, g, z, (v) => { state.isNew = v; }, (v) => { state.draft = v; }, (v) => { state.menu = v; },
    (fn) => { state.expanded = typeof fn === "function" ? fn(state.expanded) : fn; }, state.del, (v) => { state.del = v; },
    opts.used || [], (m) => state.alerts.push(m), win, Ev, ids());
  return { fns, state, T };
}

function pickerFns(list, group) {
  const state = { list: clone(list), draft: null, saved: [], expanded: [], group, query: "x" };
  const z = group === "expense" || group === "income";
  const fns = L.makePicker(state.list, group, groupOf(group), z, (v) => { state.draft = v; }, (r) => state.saved.push(r),
    (fn) => { state.expanded = typeof fn === "function" ? fn(state.expanded) : fn; }, (v) => { state.group = v; }, (v) => { state.query = v; }, ids());
  return { fns, state };
}

const codeCases = [
  ["expense", null], ["expense", 1], ["expense", 5], ["income", null], ["income", 8], ["bank", null], ["cash", null], ["person", null], ["asset", null], ["liability", null], ["equity", null],
].map(([group, parentId]) => ({
  group, parentId,
  page: pageFns(accounts, group).fns.V(parentId),
  picker: pickerFns(accounts, group).fns.F(parentId),
}));

const drafts = [
  ["expense", null], ["expense", 1], ["income", 8], ["bank", null], ["cash", null], ["person", null], ["asset", null], ["liability", null], ["equity", null], ["bank", 20],
].map(([group, parentId]) => {
  const p = pageFns(accounts, group);
  p.fns.X(parentId);
  const q = pickerFns(accounts, group);
  q.fns.H(parentId);
  return { group, parentId, page: p.state.draft, pageIsNew: p.state.isNew, picker: q.state.draft };
});

// ---------- نام حساب بانکی (`Jd`) ----------
const bankNames = [
  ["بانک ملت", "0099123456", "", ""], ["ملت", "0099123456", "جاری", ""], ["بانک سامان", "12", "", ""], ["بانک سامان", "", "", "6037-9911-2233-4455"],
  ["بانک سامان", "", "", "603"], ["سامان", "123", "((حقوق))", "6037991122334455"], ["بانکی ناشناس", "77889900", " شخصی ", ""], ["", "1234", "x", ""],
  ["بلوبانک (سامان)", "1234567890", "", ""], ["بانک دی", "abc-1234", "", ""], ["Mellat", "١٢٣٤٥٦", "", ""],
].map(([bank, account, title, card]) => ({ bank, account, title, card, name: L.Jd(bank, account, title, card) }));

// ---------- فرم `wk` ----------
function form(draft, group, steps) {
  // مثل `useEffect` فرم: مانده و عنوان داخل پرانتز از پیش‌نویس.
  const s = clone(draft);
  let x = s;
  let j = s && s.initialBalance ? s.initialBalance.toString() : "";
  let S = "";
  if (s) {
    if (s.customTitle !== undefined && s.customTitle !== null) S = s.customTitle;
    else if (s.name) { const K = s.name.match(/\(([^)]+)\)/); S = K ? K[1] : ""; }
  }
  let error = null;
  let submitted = false;
  let saved = null;
  const P = group === "bank";
  for (const step of steps) {
    const fns = L.makeForm(x, (fn) => { x = typeof fn === "function" ? fn(x) : fn; }, (e) => { error = e; }, () => {}, () => {},
      (v) => { S = v; }, S, (v) => { j = v; }, j, P, (v) => { submitted = v; }, (r) => { saved = r; }, L.Jd);
    if (step.op === "bank") fns.V(step.value);
    else if (step.op === "account") fns.X(step.value);
    else if (step.op === "title") fns.B(step.value);
    else if (step.op === "card") fns.ee(step.value);
    else if (step.op === "sheba") fns.C(step.value);
    else if (step.op === "balance") fns.W(step.value);
    else if (step.op === "name") x = { ...x, name: step.value.slice(0, 25) };
    else if (step.op === "description") x = { ...x, description: step.value };
    else if (step.op === "branch") x = { ...x, branch: step.value };
    else if (step.op === "picture") x = { ...x, picture: step.value };
    else if (step.op === "submit") fns.ce();
  }
  return { state: clone(x), customTitle: S, balanceText: j, error, submitted, saved: saved ? clone(saved) : null, raw: saved };
}

const newExpense = pageFns(accounts, "expense").fns;
const draftOf = (group, parentId) => { const p = pageFns(accounts, group); p.fns.X(parentId); return p.state.draft; };
const forms = [
  { name: "new-detail-name-trim", group: "expense", draft: draftOf("expense", 1), steps: [{ op: "name", value: "  شیرینی‌فروشی  " }, { op: "description", value: "  " }, { op: "submit" }] },
  { name: "new-root-picture", group: "expense", draft: draftOf("expense", null), steps: [{ op: "name", value: "آموزش و فرهنگ و هنر و ورزش بلند" }, { op: "picture", value: "🎓" }, { op: "description", value: " کلاس " }, { op: "submit" }] },
  { name: "new-empty-name", group: "person", draft: draftOf("person", null), steps: [{ op: "name", value: "   " }, { op: "submit" }] },
  { name: "edit-person-keeps-unknown", group: "expense", draft: clone(accounts[3]), steps: [{ op: "name", value: "کافه و قهوه" }, { op: "description", value: "" }, { op: "submit" }] },
  { name: "bank-missing-bank", group: "bank", draft: draftOf("bank", null), steps: [{ op: "account", value: "123" }, { op: "submit" }] },
  { name: "bank-missing-account", group: "bank", draft: draftOf("bank", null), steps: [{ op: "bank", value: "بانک ملت" }, { op: "account", value: "ab-" }, { op: "submit" }] },
  { name: "bank-full", group: "bank", draft: draftOf("bank", null), steps: [
    { op: "bank", value: "بانک ملت" }, { op: "account", value: "00-99 1234 56" }, { op: "title", value: "حقوق" }, { op: "card", value: "6104 3378 9912 3456 99" },
    { op: "sheba", value: "ir12 0120-0000" }, { op: "branch", value: "  شعبه مرکزی " }, { op: "balance", value: "۱2,500,000" }, { op: "description", value: " کارت تنخواه " }, { op: "submit" }] },
  { name: "bank-sheba-without-ir", group: "bank", draft: draftOf("bank", null), steps: [{ op: "bank", value: "بانک سامان" }, { op: "sheba", value: "12abc34" }, { op: "account", value: "5566" }, { op: "submit" }] },
  { name: "bank-edit-existing", group: "bank", draft: clone(accounts[8]), steps: [{ op: "account", value: "0099654321" }, { op: "balance", value: "" }, { op: "submit" }] },
  { name: "bank-edit-title-from-name", group: "bank", draft: clone(accounts[9]), steps: [{ op: "title", value: "  پس‌انداز " }, { op: "submit" }] },
  { name: "bank-change-bank", group: "bank", draft: clone(accounts[8]), steps: [{ op: "bank", value: "بانک تجارت" }, { op: "submit" }] },
].map((c) => ({ ...c, ...form(c.draft, c.group, c.steps) }));

// ---------- ذخیره در صفحه (`ee`) ----------
const pageSaves = [
  { name: "append-new-detail", group: "expense", record: forms[0].raw, expanded: [] },
  { name: "merge-edit", group: "expense", record: forms[3].raw, expanded: [1] },
  { name: "merge-bank-drops-undefined", group: "bank", record: forms.find((f) => f.name === "bank-edit-existing").raw, expanded: [] },
  { name: "merge-duplicate-ids", group: "person", record: { ...accounts[11], name: "علی ر." }, expanded: [] },
].map((c) => {
  const p = pageFns(accounts, c.group, { expanded: c.expanded });
  // `ee` می‌گیرد همان شیء فرم را با کلیدهای `undefined` (که `{...he, ...K}` آن‌ها را برمی‌دارد).
  p.fns.ee(c.record);
  return { ...c, record: clone(c.record), result: clone(p.state.list), expandedAfter: p.state.expanded, draftAfter: p.state.draft };
});

// ---------- سنجاق (`C` صفحه، `_e` App) و فعال/غیرفعال (`W`) ----------
const fourteen = accounts.concat(Array.from({ length: 12 }, (_, i) => ({ id: 100 + i, group: "person", code: `1310${i}`, name: `p${i}`, picture: "👤", parentId: null, active: i !== 3, pinned: true })));
const pins = [
  { name: "pin", list: accounts, id: 3 },
  { name: "unpin", list: accounts, id: 2 },
  { name: "pin-duplicate-ids", list: accounts, id: 40, index: 11 },
  { name: "pin-limit", list: fourteen.concat([{ id: 199, group: "person", code: "13199", name: "q", picture: "👤", parentId: null, active: true, pinned: true }]), id: 3 },
  { name: "unpin-at-limit", list: fourteen.concat([{ id: 199, group: "person", code: "13199", name: "q", picture: "👤", parentId: null, active: true, pinned: true }]), id: 2 },
].map((c) => {
  const target = c.list[c.index === undefined ? c.list.findIndex((a) => a.id === c.id) : c.index];
  const p = pageFns(c.list, "expense");
  p.fns.C(target);
  let appList = clone(c.list);
  const toasts = [];
  L.makeApp(appList, (fn) => { appList = typeof fn === "function" ? fn(appList) : fn; }, (t) => toasts.push(t))._e(target);
  return { name: c.name, list: c.list, index: c.list.indexOf(target), page: { result: p.state.list, alerts: p.state.alerts }, app: { result: appList, toasts } };
});
const toggles = [3, 6, 40].map((id) => {
  const index = accounts.findIndex((a) => a.id === id);
  const p = pageFns(accounts, "expense");
  p.fns.W(accounts[index]);
  return { index, result: p.state.list, menuAfter: p.state.menu };
});

// ---------- حذف (`ce`) ----------
const deletes = [
  { name: "locked-parent", index: 0, used: [] },
  { name: "locked-by-code", index: 10, used: [] },
  { name: "used-deactivates-with-children", index: 4, used: ["تست فرزند"] },
  { name: "unused-deletes-with-children", index: 4, used: [] },
  { name: "unused-leaf", index: 11, used: [], note: "duplicate id 40 shares the delete" },
  { name: "used-leaf", index: 9, used: ["بانک سامان - ۹۸۷۶"] },
  { name: "system", index: 13, used: [] },
  { name: "declined", index: 4, used: [], confirm: false },
].map((c) => {
  const p = pageFns(accounts, accounts[c.index].group, { del: accounts[c.index], used: c.used, confirm: c.confirm });
  p.fns.ce();
  const afterDelete = clone(p.state.list);
  let undone = null;
  // «برگرداندن» پیام کوتاه 078 (`__hesabnoUndoAccount`) با همان setter صفحه.
  if (p.state.undo) { p.state.undo(); undone = clone(p.state.list); }
  return { name: c.name, index: c.index, used: c.used, confirm: c.confirm !== false, alerts: p.state.alerts, confirms: p.state.confirms, events: p.state.events, result: afterDelete, undone, deleteAfter: p.state.del };
});

// ---------- انتخابگر (`ke` → `Oe`) ----------
const pickerSaves = [
  { name: "new-detail", group: "expense", record: forms[0].raw },
  { name: "new-root-income", group: "income", record: { id: 9100, group: "income", parentId: null, code: "402", name: "سود", active: true, picture: "📈", pinned: false } },
  { name: "replace-existing-id", group: "person", record: { ...accounts[11], name: "علی رضایی ۲" } },
].map((c) => {
  let appList = clone(accounts);
  const toasts = [];
  const app = L.makeApp(appList, (fn) => { appList = typeof fn === "function" ? fn(appList) : fn; }, (t) => toasts.push(t));
  const state = { draft: "open", expanded: [], group: c.group, query: "x" };
  const z = c.group === "expense" || c.group === "income";
  const fns = L.makePicker(appList, c.group, groupOf(c.group), z, (v) => { state.draft = v; }, app.Oe,
    (fn) => { state.expanded = typeof fn === "function" ? fn(state.expanded) : fn; }, (v) => { state.group = v; }, (v) => { state.query = v; }, ids());
  fns.ke(c.record);
  return { ...c, result: appList, toasts, expanded: state.expanded, groupAfter: state.group, queryAfter: state.query, draftAfter: state.draft };
});

const output = JSON.stringify({
  source: "webview-reference/assets/src/scripts/067-inline.js (I9 V/X/ee/C/W/ce, wk handlers + ce, Jd/yk/fs/te, Mr F/H/ke, App _e/Oe) + 000-default-accounts.js (__hesabnoIsLocked)",
  groups: L.sl,
  lockedCodes: L.lockedCodes,
  accounts,
  codes: codeCases,
  drafts,
  bankNames,
  forms: forms.map(({ name, group, draft, steps, state, customTitle, balanceText, error, submitted, saved }) => ({ name, group, draft, steps, state, customTitle, balanceText, error, submitted, saved })),
  pageSaves,
  pins,
  toggles,
  deletes,
  pickerSaves,
}, null, 2) + "\n";

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, output);
    console.log(`wrote ${path.relative(root, OUTPUT)}`);
  } else {
    process.stdout.write(output);
  }
}

module.exports = { output: () => output, OUTPUT };
