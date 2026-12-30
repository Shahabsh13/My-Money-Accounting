/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «مدیریت چک‌ها» (فاز C، برش C-4).
 *
 * کد واقعی WebView بی‌تغییر اجرا می‌شود (فقط کپی متن در حافظه؛ فایل‌های `webview-reference/assets` دست نمی‌خورند):
 *  - `De` سطح App در `067-inline.js` (تغییر وضعیت چک، پیام‌های کوتاه، شرط «ابتدا حساب بانکی …»)؛
 *  - `142-hesabno-check-settlement-date.js`: `normalizeDate`، `clampSettlementDate` و `remember`/`forget` + بستهٔ `__safeSet`
 *    (`mergeStoredSettlements`) که `check.settlementDate` را فقط برای چک وصول‌شده نگه می‌دارد؛
 *  - `134-hesabno-check-return-resolution.js`: `__hesabnoResolveReturnedCheck` («معامله / ماندهٔ بدهی لغو شده» و «ثبت پرداخت
 *    جایگزین»)؛
 *  - `143-hesabno-check-status-lock.js`: قفل تغییر وضعیت (`linkedCheck` + `lockLabel`)، «لغو ثبت پرداخت با حساب دیگر»
 *    (`cancelAccount`) و بازگرداندن چک لغو معامله‌شده به «در جریان» (شاخهٔ `debtCanceled` شنوندهٔ کلیک).
 * برای دسترسی به توابع درونی هر IIFE، پیش از `})();` پایانی یک خط `window.__fixture = {...}` به **کپی** متن افزوده می‌شود. زمان
 * (`Date`) و `Math.random` ساختگی و ثابت‌اند. آزمون JVM (`ChequeWriteRulesTest`) باید عیناً همان نتیجه‌ها را بدهد (جز اصلاح‌های
 * فقط Native B80/B81/B82 که آزمون صریح دارند). فقط دادهٔ ساختگی.
 *
 *   node tools/js/native-cheque-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-cheque-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPTS = path.join(root, "webview-reference/assets/src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/cheques/js-cheque-write-fixtures.json");
/** «امروز» ثابت: ۱۴۰۵/۰۹/۲۰ ساعت ۱۲:۰۰:۰۵ تهران. */
const NOW = Date.UTC(2026, 11, 11, 8, 30, 5);

function read(name) { return fs.readFileSync(path.join(SCRIPTS, name), "utf8"); }

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

/** `Date` ساختگی: `new Date()` و `Date.now()` همان [NOW]؛ بقیه مثل `Date` واقعی. */
class FixedDate extends Date {
  constructor(...args) { if (args.length === 0) super(NOW); else super(...args); }
  static now() { return NOW; }
}
const fixedMath = Object.assign(Object.create(Math), { random: () => 0 });

/** IIFE اسکریپت با خط صادرکنندهٔ [exports] پیش از `})();` پایانی، اجرا با `window`/`document` ساختگی. */
function runScript(name, exports, store) {
  const text = read(name);
  const end = text.lastIndexOf("})();");
  if (end < 0) throw new Error(`no IIFE end in ${name}`);
  const source = text.substring(0, end) + `\nwindow.__fixture = { ${exports.join(", ")} };\n` + text.substring(end);
  const listeners = [];
  const document = {
    querySelectorAll: () => [], querySelector: () => null, body: null,
    addEventListener: (type, fn) => listeners.push(fn), createElement: () => ({ setAttribute() {}, style: {} }),
  };
  const window = {
    __safeGet: (key) => (key in store ? store[key] : null),
    __safeSet: (key, value) => { store[key] = value; return true; },
    __hesabnoSoftReload() {}, setTimeout() {}, setInterval() {}, addEventListener() {}, dispatchEvent() {},
    confirm: () => true,
  };
  window.__hesabnoJalaliMonthLength = (year, month) => (month <= 6 ? 31 : month <= 11 ? 30 : 29);
  const sessionStorage = { getItem: () => null, setItem() {}, removeItem() {} };
  // eslint-disable-next-line no-new-func
  new Function("window", "document", "sessionStorage", "localStorage", "Date", "Math", "CustomEvent", "MutationObserver", source)(
    window, document, sessionStorage, null, FixedDate, fixedMath, function CustomEvent() {}, function MutationObserver() { this.observe = () => {}; });
  return window;
}

/** `De` واقعی App روی آرایهٔ [items]؛ نتیجه آرایهٔ تازه و پیام کوتاه (یا null). */
function makeDe() {
  const text = read("067-inline.js");
  const body = between(text, "De=(L,se,Le)=>{", ",ze=Array.from(new Set((ce||[])").substring(3);
  return (items, id, status, chosen) => {
    let next = items;
    let toast = null;
    // eslint-disable-next-line no-new-func
    const De = new Function("ce", "re", "Pe", `return ${body};`)(items, (fn) => { next = fn(next); }, (m) => { toast = m; });
    De(id, status, chosen);
    return { items: next, toast };
  };
}

const clone = (v) => JSON.parse(JSON.stringify(v));

/** اسناد ساختگی: چک‌های دریافتی/پرداختی در هر وضعیت، چک دارای پرداخت جایگزین، حساب جایگزین قدیمی، لغو معامله و اصلاحیه. */
function documents() {
  return [
    { id: 3001, documentNumber: 1, title: "چک فروش", type: "income", amount: 12000000, date: "1405/09/01", category: "فروش", account: "اسناد دریافتنی", method: "check",
      check: { number: "100", sayadiId: "1234567890123456", dueDate: "1405/09/15", bank: "بانک ملت", status: "received" } },
    { id: 3002, documentNumber: 2, title: "چک اجاره", type: "expense", amount: 8000000, date: "1405/09/02", category: "اجاره", account: "اسناد پرداختنی", method: "check",
      check: { number: "200", dueDate: "1405/09/25", bank: "بانک صادرات", linkedBank: "بانک صادرات", status: "issued" } },
    { id: 3003, documentNumber: 3, title: "چک بی‌بانک", type: "expense", amount: 500000, date: "1405/09/03", category: "خرید", account: "اسناد پرداختنی", method: "check",
      check: { number: "300", dueDate: "1405/09/10", status: "issued" } },
    { id: 3004, documentNumber: 4, title: "چک وصول‌شده", type: "income", amount: 3000000, date: "1405/08/20", category: "فروش", account: "بانک ملت", method: "check",
      check: { number: "400", dueDate: "1405/08/25", bank: "بانک تجارت", linkedBank: "بانک ملت", status: "cleared", settlementDate: "1405/08/26" } },
    { id: 3005, documentNumber: 5, title: "چک برگشتی", type: "expense", amount: 6000000, date: "1405/09/05", category: "خرید", account: "اسناد پرداختنی", method: "check",
      project: "خانه", check: { number: "500", dueDate: "1405/09/12", linkedBank: "بانک ملی", status: "bounced" } },
    { id: 3006, documentNumber: 6, title: "چک لغو معامله", type: "expense", amount: 2000000, date: "1405/09/06", category: "خرید", account: "اسناد پرداختنی", method: "check",
      check: { number: "600", dueDate: "1405/09/12", linkedBank: "بانک ملی", status: "bounced", debtCanceled: true, debtCanceledDate: "۱۴۰۵/۰۹/۱۴", debtCanceledDescription: "توافق" } },
    { id: 3007, documentNumber: 7, title: "چک حساب جایگزین", type: "expense", amount: 900000, date: "1405/09/07", category: "خرید", account: "صندوق", method: "check",
      check: { number: "700", dueDate: "1405/09/12", linkedBank: "صندوق", status: "cleared", resolutionAccount: "صندوق", resolutionOriginalAccount: "اسناد پرداختنی", resolutionOriginalStatus: "bounced", returnedWithCorrection: true } },
    { id: 3008, documentNumber: 8, title: "چک با پرداخت", type: "expense", amount: 4000000, date: "1405/09/08", category: "خرید", account: "اسناد پرداختنی", method: "check",
      check: { number: "800", dueDate: "1405/09/12", linkedBank: "بانک ملی", status: "bounced" } },
    { id: 3009, documentNumber: 9, title: "هزینه جایگزین سند #8: چک با پرداخت", type: "expense", amount: 1500000, date: "1405/09/13", time: "۱۰:۰۰:۰۰",
      feeAmount: 0, category: "خرید", account: "صندوق", method: "normal", description: "پرداخت از حساب «صندوق» بابت چک برگشتی #8 · چک با پرداخت",
      hasManualDescription: false, relatedCheckDocNumber: 8, relatedCheckId: 3008, isCheckReplacementPayment: true },
    { id: 3010, documentNumber: 10, title: "چک اصلاح‌شده", type: "income", amount: 700000, date: "1405/09/09", category: "فروش", account: "اسناد دریافتنی", method: "check",
      reversedByDocNumber: 11, check: { number: "1000", dueDate: "1405/09/12", status: "bounced" } },
    { id: 3011, documentNumber: 11, title: "اصلاحیه", type: "expense", amount: 700000, date: "1405/09/12", isReversal: true, reversalOfDocNumber: 10 },
    { id: 3012, documentNumber: 12, title: "چک خوابیده", type: "income", amount: 1100000, date: "1405/09/10", category: "فروش", account: "اسناد دریافتنی", method: "check",
      check: { number: "1200", dueDate: "1405/09/30", bank: "بانک سپه", status: "in_bank" } },
    { id: 3013, documentNumber: 13, title: "هدیه", type: "income", amount: 25, date: "1405/09/10", category: "هدیه", account: "صندوق", refundAmount: 14 },
    { id: 3014, documentNumber: 14, title: "چک با سند کلید پهن", type: "expense", amount: 300000, date: "1405/09/10", category: "خرید", account: "اسناد پرداختنی", method: "check",
      check: { number: "1400", dueDate: "1405/09/12", linkedBank: "بانک ملی", status: "issued" } },
    { id: 3015, documentNumber: 15, title: "چک دریافتی بی‌بانک", type: "income", amount: 400000, date: "1405/09/10", category: "فروش", account: "اسناد دریافتنی", method: "check",
      check: { number: "1500", dueDate: "1405/09/12", status: "received" } },
  ];
}

/** تغییر وضعیت `De` + تاریخ وصول 142 (کلیک تأیید: `remember`؛ گزینهٔ وضعیت غیر وصول: `forget`). */
function statusCases(De) {
  const cases = [
    { id: 3001, status: "cleared", chosen: "بانک ملت", settlement: "1405/09/18", note: "income received → cleared via picker" },
    { id: 3002, status: "cleared", chosen: "بانک صادرات", settlement: "", note: "expense issued → passed (dialog), default date" },
    { id: 3002, status: "cleared", chosen: "بانک صادرات", settlement: "1405/09/01", note: "settlement before due date is clamped" },
    { id: 3003, status: "cleared", chosen: "اسناد پرداختنی", settlement: "1405/09/20", note: "B80: pass dialog sends the system account" },
    { id: 3015, status: "cleared", chosen: undefined, settlement: "", note: "guard: no bank" },
    { id: 3004, status: "in_bank", note: "cleared → in bank (settlement removed)" },
    { id: 3004, status: "in_progress", note: "cleared → in progress" },
    { id: 3004, status: "cleared", chosen: "بانک ملت", settlement: "", note: "same status: no change" },
    { id: 3005, status: "in_progress", note: "bounced → in progress" },
    { id: 3001, status: "bounced", note: "pending income → bounced (cheques page button)" },
    { id: 3002, status: "bounced", note: "pending expense → bounced" },
    { id: 3012, status: "refunded", note: "B82: income in bank → refunded" },
    { id: 3012, status: "in_progress", note: "in bank → in progress" },
  ];
  return cases.map((c) => {
    const store = {};
    const items = documents();
    store["hesabno:transactions"] = JSON.stringify(items);
    const s142 = runScript("142-hesabno-check-settlement-date.js", ["normalizeDate", "clampSettlementDate", "remember", "forget", "appDate"], store);
    const api = s142.__fixture;
    const item = items.find((t) => t.id === c.id);
    let settlementDate = null;
    if (c.status === "cleared") {
      const minimum = api.normalizeDate(item.check && item.check.dueDate) || "";
      settlementDate = api.clampSettlementDate(c.settlement, minimum);
      api.remember({ id: item.id, number: String(item.check.number) }, settlementDate);
    } else {
      api.forget({ id: item.id, number: String(item.check.number) });
    }
    const current = JSON.parse(store["hesabno:transactions"]);
    const result = De(current, c.id, c.status, c.chosen);
    // نوشتن React از `re(...)` با `__safeSet` بستهٔ 142 (ادغام تاریخ وصول).
    s142.__safeSet("hesabno:transactions", JSON.stringify(result.items));
    const after = JSON.parse(store["hesabno:transactions"]);
    const changed = JSON.stringify(after) !== JSON.stringify(documents());
    return { ...c, chosen: c.chosen == null ? null : c.chosen, settlementDate, toast: result.toast, changed,
      after: after.find((t) => t.id === c.id) };
  });
}

/** `__hesabnoResolveReturnedCheck` 134 («لغو معامله» و «پرداخت جایگزین»). */
function resolveCases() {
  const cases = [
    { id: 3005, action: "cancelDebt", date: "۱۴۰۵/۰۹/۲۰", amount: 0, description: "", note: "cancel debt (today, Persian digits like 144)" },
    { id: 3008, action: "cancelDebt", date: "۱۴۰۵/۰۹/۲۰", amount: 0, description: "", note: "cancel remaining debt after a partial payment" },
    { id: 3006, action: "cancelDebt", date: "۱۴۰۵/۰۹/۲۰", amount: 0, description: "", note: "already canceled" },
    { id: 3010, action: "cancelDebt", date: "۱۴۰۵/۰۹/۲۰", amount: 0, description: "", note: "income + reversedBy" },
    { id: 3001, action: "cancelDebt", date: "۱۴۰۵/۰۹/۲۰", amount: 0, description: "", note: "income cheque" },
    { id: 3005, action: "account", account: "بانک ملت", date: "۱۴۰۵/۰۹/۱۸", amount: "۲٬۰۰۰٬۰۰۰", notes: "  قسط اول ", note: "partial replacement payment" },
    { id: 3008, action: "account", account: "صندوق", date: "1405/09/20", amount: "2500000", notes: "", note: "pays the rest" },
    { id: 3008, action: "account", account: "صندوق", date: "1405/09/20", amount: "2500001", notes: "", note: "more than remaining" },
    { id: 3005, action: "account", account: "بانک ملت", date: "1405/09/04", amount: "1000", notes: "", note: "before the cheque date" },
    { id: 3005, action: "account", account: "بانک ملت", date: "1405/09/21", amount: "1000", notes: "", note: "after today" },
    { id: 3005, action: "account", account: "بانک ملت", date: "1405/13/01", amount: "1000", notes: "", note: "invalid date" },
    { id: 3005, action: "account", account: "  ", date: "1405/09/18", amount: "1000", notes: "", note: "blank account" },
    { id: 3006, action: "account", account: "بانک ملت", date: "1405/09/18", amount: "1000", notes: "", note: "debt canceled" },
    { id: 3015, action: "account", account: "بانک ملت", date: "1405/09/18", amount: "1000", notes: "", note: "income cheque" },
    { id: 3005, action: "account", account: "بانک ملت", date: "1405/09/18", amount: "0", notes: "", note: "zero amount" },
  ];
  return cases.map((c) => {
    const store = { "hesabno:transactions": JSON.stringify(documents()) };
    const w = runScript("134-hesabno-check-return-resolution.js", ["resolve"], store);
    const ok = w.__fixture.resolve(c.id, c.action, c.account || "", c.date, c.amount, c.description || "", { notes: c.notes || "" });
    const after = JSON.parse(store["hesabno:transactions"]);
    return { ...c, ok, after: ok ? after : null };
  });
}

/** 143: قفل/متن قفل، «لغو ثبت پرداخت با حساب دیگر» و بازگرداندن چک لغو معامله‌شده به «در جریان». */
function lockCases() {
  const items = documents();
  const store = { "hesabno:transactions": JSON.stringify(items) };
  const w = runScript("143-hesabno-check-status-lock.js", ["linkedCheck", "lockLabel", "linkedDocumentsFor"], store);
  const api = w.__fixture;
  const locks = items.filter((t) => t.check).map((t) => ({
    id: t.id, locked: api.linkedCheck(t, items), label: api.linkedCheck(t, items) ? api.lockLabel(t, items) : null,
  }));
  const cancel = (() => {
    const s = { "hesabno:transactions": JSON.stringify(documents()) };
    const ww = runScript("143-hesabno-check-status-lock.js", ["cancelAccount"], s);
    ww.__fixture.cancelAccount(3007);
    return JSON.parse(s["hesabno:transactions"]).find((t) => t.id === 3007);
  })();
  const resume = (() => {
    const text = read("143-hesabno-check-status-lock.js");
    const snippet = between(text, "var updatedItems = read();", "try { sessionStorage.setItem(\"hesabno:check-resolution-resume\", \"checks\"); } catch (error) {}\n        window.__hesabnoSoftReload();\n        return;\n      }");
    const s = { "hesabno:transactions": JSON.stringify(documents()) };
    const helpers = between(text, "var read = function", "var documentNumber = function");
    // eslint-disable-next-line no-new-func
    new Function("window", "item", "notice", helpers + snippet)({ __safeGet: (k) => s[k], __safeSet: (k, v) => { s[k] = v; } }, { id: 3006 }, () => {});
    return JSON.parse(s["hesabno:transactions"]).find((t) => t.id === 3006);
  })();
  return { locks, cancelAccount: cancel, resume };
}

function buildFixtures() {
  const De = makeDe();
  return {
    today: "1405/09/20",
    transactions: documents(),
    status: statusCases(De),
    resolve: resolveCases(),
    lock: lockCases(),
  };
}

function serialize() { return JSON.stringify(buildFixtures(), null, 2) + "\n"; }

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, serialize());
    console.log(`wrote ${path.relative(root, OUTPUT)}`);
  } else {
    process.stdout.write(serialize());
  }
}

module.exports = { OUTPUT, buildFixtures, serialize };
