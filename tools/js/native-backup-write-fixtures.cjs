#!/usr/bin/env node
/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS برای نوشتن‌های «پشتیبان‌گیری و بازیابی» (نسخهٔ نصبی، برش پشتیبان‌گیری؛ تصمیم مالک
 * ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸).
 *
 * کد واقعی WebView بی‌تغییر اجرا می‌شود (متن توابع از همان فایل‌ها بریده می‌شود؛ هیچ تابعی بازنویسی نمی‌شود):
 *   • `ge` (پاکت پشتیبان JSON)، `Pe` (نقطهٔ بازگشت محلی)، `B0` و `Te` («اعمال» بازیابی، جایگزینی/ادغام) از پنجرهٔ `vq` در 067،
 *     با `gq` واقعی برای تحلیل فایل و `Q$`/`Z$`/`Vo`/`Ho` بلوک خروجی‌ها + SheetJS 0.18.5 همان بسته؛
 *   • `captureResetData`/`validateResetData`/`restoreResetData`/`clearUserData`/`finishReset` اسکریپت 108 (ریست)، دکمهٔ 205
 *     («بازگرداندن داده‌های قبل از آخرین ریست») و `applyBackupJsonString` اسکریپت 217 (گام بازیابی اجرای اول).
 * ذخیره‌گاه یک Map ساختگی است (`__safeGet`/`__safeSet`/`__safeRemove`)؛ `Date.now`، `new Date`، `Zn`، `Rt` و `__hesabnoNextId`
 * ثابت‌اند و منطقهٔ زمانی `Asia/Tehran`. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-backup-write-fixtures.cjs --write   ← بازتولید
 *   tests/native-backup-write-fixtures.test.cjs              ← CI: فایل commit‌شده با خروجی تازه یکی است
 */
"use strict";

process.env.TZ = "Asia/Tehran";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const scripts = path.join(root, "webview-reference/assets/src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/backup/js-backup-write-fixtures.json");
const RESET_ACCOUNTS = path.join(root, "app/src/main/resources/native/reset-defaults.json");

const NOW = 1767000000000;
const TODAY = "1405/10/08";
const CREATED = "۸ دی ۱۴۰۵، ۱۳:۵۰";
const NEXT_ID = 5000;

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

const T067 = fs.readFileSync(path.join(scripts, "067-inline.js"), "utf8");
const T108 = fs.readFileSync(path.join(scripts, "108-hesabno-complete-reset-flow.js"), "utf8");
const T205 = fs.readFileSync(path.join(scripts, "205-hesabno-reset-safety-restore.js"), "utf8");
const T217 = fs.readFileSync(path.join(scripts, "217-hesabno-first-run-profile.js"), "utf8");

const VQ_START = T067.indexOf("vq=({open:t");
const src = {
  helpers: between(T067, ",te=t=>{if(t==null)", ",xk=(t,s,n=1)=>").substring(1),
  sheet: between(T067, 'var dh={};dh.version="0.18.5"', 'const Gh="hesabno:exported_files"'),
  exporters: between(T067, 'const Gh="hesabno:exported_files"', "const tU=({transactions:t=[],acc"),
  gq: between(T067, "function gq(t,s){", "const vq=("),
  ge: between(T067, "ge=()=>{", ",Ae=()=>{", VQ_START),
  pe: between(T067, "Pe=()=>{", ",A=async _e=>{", VQ_START),
  te: between(T067, "Te=()=>{", ",Fe=_e=>{", VQ_START),
  b0: between(T067, "const B0=pe=>{", ";if(M.useEffect(()=>{if(!N)return;const _e=__safeGet(\"hesabno:last_backup_date\")", VQ_START).substring(6),
  r108: between(T108, "var backupKeys", "var clean = function (value)"),
  r205: between(T205, "var data=JSON.parse(window.localStorage.getItem(KEY)||\"null\");", "}catch(e){alert("),
  r217: between(T217, "function applyBackupJsonString(rawJson) {", "window.__hesabnoFirstRunApplyBackup"),
};

/* ---------- ذخیره‌گاه و محیط ---------- */
function makeStore(init) {
  const map = new Map(Object.entries(init).filter(([, v]) => v !== null && v !== undefined));
  return {
    map,
    get: (k) => (map.has(k) ? map.get(k) : null),
    set: (k, v) => { map.set(k, String(v)); return true; },
    remove: (k) => { map.delete(k); },
    dump: () => Object.fromEntries([...map.entries()].sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0))),
  };
}

/** `new Date(NOW).toISOString()` نوشته‌شده (برخی Nodeهای محیط آزمون `toISOString` را محلی می‌کنند). */
const ISO = "2025-12-29T09:20:00.000Z";

function fakeDate() {
  class FakeDate extends Date {
    constructor(...a) { if (a.length) super(...a); else super(NOW); }
    toISOString() { return this.getTime() === NOW ? ISO : super.toISOString(); }
    static now() { return NOW; }
  }
  return FakeDate;
}

function env(init) {
  const store = makeStore(init);
  const FakeDate = fakeDate();
  const timers = [];
  const setTimeout = (fn) => { timers.push(fn); return timers.length; };
  const flush = () => { while (timers.length) timers.shift()(); };
  const helpers = new Function("__safeGet", "__safeSet", "Date", `let ${src.helpers};return {te,St,uk,Ot,Zn,Rt};`)(store.get, store.set, FakeDate);
  helpers.Zn = () => CREATED;
  helpers.Rt = () => TODAY;
  const { vn, td } = new Function(`${src.sheet};return {vn,td};`)();
  const downloads = [];
  const doc = { createElement: () => ({ click() {}, remove() {} }), body: { appendChild() {}, removeChild() {} } };
  const URLStub = { createObjectURL: (b) => { downloads.push(b); return `blob:${downloads.length}`; }, revokeObjectURL() {} };
  const window = { localStorage: { getItem: store.get, setItem: store.set, removeItem: store.remove } };
  window.__safeGet = store.get; window.__safeSet = store.set; window.__safeRemove = store.remove;
  window.__hesabnoSoftReload = () => {};
  window.setTimeout = setTimeout;
  window.__hesabnoDom = { watch() {} };
  const exp = new Function(
    "__safeGet", "__safeSet", "__safeRemove", "Date", "vn", "td", "te", "St", "uk", "Ot", "Zn", "Rt", "document", "URL", "window", "navigator", "setTimeout", "console",
    `${src.exporters.replace(/const tU=$/, "")};return {Vo,Ho,Q$,Z$};`,
  )(store.get, store.set, store.remove, FakeDate, vn, td, helpers.te, helpers.St, helpers.uk, helpers.Ot, helpers.Zn, helpers.Rt, doc, URLStub, window, undefined, setTimeout, { error() {}, log() {} });
  const r108 = new Function("window", "document", "Date", "setTimeout", "console", "btoa", "unescape", "encodeURIComponent", "Blob", "URL", "alert", "confirm",
    `${src.r108}\nreturn { backupKeys, legacyBackupKeys, captureResetData, validateResetData, restoreResetData, clearUserData, finishReset, defaultAccountsJson, downloadBackup };`)(
    window, doc, FakeDate, setTimeout, { error() {} }, (s) => Buffer.from(s, "binary").toString("base64"), unescape, encodeURIComponent, Blob, URLStub, () => {}, () => true);
  window.__hesabnoCaptureResetData = r108.captureResetData;
  window.__hesabnoValidateResetData = r108.validateResetData;
  window.__hesabnoRestoreResetData = r108.restoreResetData;
  window.__hesabnoExportAttachmentsMap = () => ({});
  window.__hesabnoStoragePersistent = true;
  const gq = new Function("window", "Rt", `${src.gq};return gq;`)(window, helpers.Rt);
  return { store, window, helpers, exp, r108, gq, downloads, flush, setTimeout, FakeDate };
}

const parse = (raw, fallback) => { try { return raw ? JSON.parse(raw) : fallback; } catch { return fallback; } };

/** `ge()` واقعی با props همان آرایه‌های ذخیره‌شده (React state = ذخیره‌گاه). */
function runGe(e) {
  const g = e.store.get;
  const props = {
    a: parse(g("hesabno:accounts_v5"), []), o: parse(g("hesabno:transactions"), []), l: parse(g("hesabno:loans"), []),
    c: parse(g("hesabno:installments"), []), u: parse(g("hesabno:budgets"), []),
  };
  return new Function("__safeGet", "window", "Zn", "Rt", "Date", "a", "o", "l", "c", "u", `const ${src.ge.replace(/^ge=/, "ge=")};return ge();`)(
    g, e.window, e.helpers.Zn, e.helpers.Rt, e.FakeDate, props.a, props.o, props.l, props.c, props.u);
}

/** «اعمال» `Te` واقعی با حالت انتخاب‌شده؛ [options] = انتخاب‌های پیش‌فرض WebView پس از تحلیل `A` (همه ساخته، بی معادل‌سازی). */
function runTe(e, fileText, mode, options = {}) {
  const g = e.store.get;
  const a = parse(g("hesabno:accounts_v5"), []);
  const o = parse(g("hesabno:transactions"), []);
  const X = JSON.parse(fileText);
  const E = e.gq(X, a);
  if (!E.success) return { analysis: E, storage: e.store.dump(), toast: null, error: E.errorMessage };
  const state = { snapshots: parse(g("hesabno:local_snapshots"), []), toast: null, error: null, restored: null, closed: false };
  const ae = new Set(options.create || E.newAccounts.map((L) => L.name.trim()));
  const ne = options.map || {};
  const H = options.groups || {};
  const re = E.detectedCurrency;
  const z = (v) => { state.snapshots = v; };
  const geFn = () => runGe(e);
  const B0 = new Function(`return ${src.b0};`)();
  const Pe = new Function("ge", "_", "B0", "__safeSet", "z", "g", "Zn", "Date", "console", `const ${src.pe};return Pe;`)(
    geFn, state.snapshots, B0, e.store.set, z, (m) => { state.toast = m; }, e.helpers.Zn, e.FakeDate, { error() {} });
  const Te = new Function(
    "E", "W", "a", "o", "Pe", "re", "ne", "ae", "H", "X", "p", "V", "B", "g", "te", "m", "n", "C", "window", "__safeSet", "__safeGet", "__hesabnoNextId", "setTimeout", "console",
    `const ${src.te};return Te;`,
  )(E, mode, a, o, Pe, re, ne, ae, H, X, (d) => { state.restored = { ...d, accounts: undefined, transactions: undefined }; }, () => {}, () => {},
    (m) => { state.toast = m; }, e.helpers.te, () => {}, () => { state.closed = true; }, (m) => { state.error = m; },
    Object.assign(e.window, { confirm: () => true }), e.store.set, e.store.get, () => NEXT_ID, e.setTimeout, { error() {} });
  Te();
  e.flush();
  return {
    analysis: { success: E.success, sourceType: E.sourceType, newAccounts: E.newAccounts.map((x) => x.name), detectedCurrency: E.detectedCurrency, transactions: E.transactions.length },
    storage: e.store.dump(), toast: state.toast, error: state.error,
  };
}

/* ---------- دادهٔ ساختگی ---------- */
const accounts = [
  { id: 1, group: "bank", code: "101", name: "بانک ملی", parentId: null, active: true, pinned: true, initialBalance: 20000000 },
  { id: 2, group: "cash", code: "102", name: "صندوق", parentId: null, active: true },
  { id: 3, group: "expense", code: "501", name: "خرید روزانه و سوپرمارکت", picture: "🛒", parentId: null, active: true, locked: true },
  { id: 4, group: "income", code: "601", name: "حقوق", parentId: null, active: true, futureField: { nested: [1, 2] } },
  { id: 5, group: "equity", code: "301", name: "سرمایه", parentId: null, active: true, system: true },
];
const transactions = [
  { id: 1, documentNumber: 1, title: "واریز حقوق", amount: 45000000, date: "1405/09/01", type: "income", account: "بانک ملی", category: "حقوق" },
  { id: 2, documentNumber: 2, title: "خرید", amount: 1250000, date: "1405/09/03", type: "expense", account: "صندوق", category: "خرید روزانه و سوپرمارکت", notes: "نقدی" },
  { id: 3, documentNumber: 3, title: "انتقال", amount: 350000, date: "1405/09/04", type: "transfer", account: "بانک ملی", destinationAccount: "صندوق", feeAmount: 5000 },
  { id: 4, documentNumber: 4, title: "مرکب", amount: 900000, date: "1405/09/10", type: "expense", isCompound: true,
    compoundSources: [{ id: "s1", account: "بانک ملی", amount: 900000 }], compoundDestinations: [{ id: "d1", account: "خرید روزانه و سوپرمارکت", amount: 900000 }] },
];
const checks = [{ id: "c1", type: "received", amount: 2000000, dueDate: "1405/10/01", status: "pending", person: "علی", bank: "ملت", sayadNumber: "1234" }];
const loans = [{ id: 9, type: "loan", title: "وام مسکن", bank: "مسکن", totalAmount: 90000000, installmentAmount: 4500000, totalInstallments: 20, paidInstallments: 2 }];
const installments = [{ id: 901, loanId: 9, installmentNumber: 1, amount: 4500000, dueDate: "1405/10/01", status: "pending" }];
const budgets = [{ id: 1, category: "خرید روزانه و سوپرمارکت", amount: 5000000 }];
const fiscalYears = [{ id: "fy-1405", title: "سال مالی 1405", startDate: "1405/01/01", endDate: "1405/12/29", isClosed: false, status: "active" }];
const shortcuts = [{ id: 1, title: "قهوه", amount: 120000, type: "expense", account: "صندوق", category: "خرید روزانه و سوپرمارکت" }];

function current() {
  return {
    "hesabno:accounts_v5": JSON.stringify(accounts),
    "hesabno:transactions": JSON.stringify(transactions),
    "hesabno:checks": JSON.stringify(checks),
    "hesabno:loans": JSON.stringify(loans),
    "hesabno:installments": JSON.stringify(installments),
    "hesabno:recurring_rules": "[]",
    "hesabno:budgets": JSON.stringify(budgets),
    "hesabno:fiscal_years": JSON.stringify(fiscalYears),
    "hesabno:active_fiscal_year_id": "fy-1405",
    "hesabno:shortcuts": JSON.stringify(shortcuts),
    "hesabno:family_members": JSON.stringify(["سارا"]),
    "hesabno:projects": JSON.stringify(["خانه"]),
    "hesabno:homeWidgets": "{\"payamBank\":false,\"checksCard\":false,\"quickAccess\":false}",
    "hesabno:projectMeta": "{\"خانه\":{\"icon\":\"🏠\"}}",
    "hesabno:payambank:inbox": "[]",
    "hesabno:user_profile": "{\"fullName\":\"کاربر نمونه\",\"mobile\":\"09000000000\"}",
    "hesabno:last_backup_date": "۲۰ آذر ۱۴۰۵، ۱۴:۳۲",
    "hesabno:exported_files": "[{\"id\":\"exp-1\",\"title\":\"قدیمی\",\"filename\":\"a.xlsx\",\"fileType\":\"excel\"}]",
    "hesabno:check_settlement_dates": "{\"c1\":\"1405/10/02\"}",
    "hesabno:theme": "light",
    "hesabno:numFormat": "comma",
    "hesabno:reminder": "true",
    "hesabno:reminderTime": "21:30",
    "hesabno:lock": "true",
    "hesabno:pin": "1234",
    "hesabno:first_run_profile_done": "1",
    "hesabno:permissions": "{\"sms\":true}",
    "hesabno:default_accounts_v2": "1",
  };
}

/** دادهٔ «دیگر» برای فایل پشتیبان: حساب تازه، سند تازه، تنظیمات متفاوت. */
function other() {
  const acc = accounts.concat([{ id: 6, group: "bank", code: "103", name: "بانک ملت", parentId: null, active: true, initialBalance: 1000000 },
    { id: 7, group: "expense", code: "502", name: "تعمیرات", parentId: null, active: true }]);
  const tx = [
    { id: 11, documentNumber: 1, title: "تعمیر یخچال", amount: 3000000, date: "1405/08/15", type: "expense", account: "بانک ملت", category: "تعمیرات", attachment: "data:image/png;base64,AAAA" },
    { id: 12, documentNumber: 2, title: "حقوق آبان", amount: 46000000, date: "1405/08/01", type: "income", account: "بانک ملت", category: "حقوق" },
  ];
  return Object.assign(current(), {
    "hesabno:accounts_v5": JSON.stringify(acc),
    "hesabno:accounts": JSON.stringify(acc),
    "hesabno:transactions": JSON.stringify(tx),
    "hesabno:checks": "[]",
    "hesabno:loans": "[]",
    "hesabno:installments": "[]",
    "hesabno:budgets": "[]",
    "hesabno:projects": JSON.stringify(["سفر"]),
    "hesabno:projectMeta": null,
    "hesabno:check_settlement_dates": null,
    "hesabno:theme": "dark",
    "hesabno:numFormat": "dot",
    "hesabno:reminderTime": "08:00",
    "hesabno:last_backup_date": "۱ آبان ۱۴۰۵، ۹:۰۰",
  });
}

const scenarios = {};

/* ۱) پاکت پشتیبان JSON (`ge` + `Q$`). */
{
  const e = env(current());
  const envelope = runGe(e);
  let status = null;
  const record = e.exp.Q$(envelope, (s) => { status = s; });
  scenarios.envelope = {
    storage: current(),
    text: JSON.stringify(envelope, null, 2),
    filename: record.filename,
    record: JSON.parse(e.store.get("hesabno:exported_files"))[0],
    status,
  };
}

/* ۲) بی هیچ داده (پایگاه تازه پس از seed: فقط سرفصل‌ها). */
{
  const init = { "hesabno:accounts_v5": JSON.stringify(accounts.slice(0, 2)), "hesabno:shortcuts": "[]", "hesabno:transactions": "[]" };
  const e = env(init);
  scenarios.envelopeMinimal = { storage: init, text: JSON.stringify(runGe(e), null, 2) };
}

/* ۳) خروجی اکسل جامع (`Z$`). */
{
  const e = env(current());
  const g = e.store.get;
  const rec = e.exp.Z$(parse(g("hesabno:accounts_v5"), []), parse(g("hesabno:transactions"), []), parse(g("hesabno:checks"), []), parse(g("hesabno:loans"), []), [], "ریال");
  scenarios.excel = {
    storage: current(),
    filename: rec.filename,
    bytes: null,
    record: JSON.parse(e.store.get("hesabno:exported_files"))[0],
  };
  scenarios.excel.__blob = e.downloads[e.downloads.length - 1];
}
{
  const init = { "hesabno:accounts_v5": JSON.stringify(accounts.slice(0, 2)), "hesabno:transactions": "[]" };
  const e = env(init);
  const rec = e.exp.Z$(accounts.slice(0, 2), [], [], [], [], "ریال");
  scenarios.excelMinimal = { storage: init, filename: rec.filename, bytes: null, record: JSON.parse(e.store.get("hesabno:exported_files"))[0] };
  scenarios.excelMinimal.__blob = e.downloads[e.downloads.length - 1];
}

/* ۴) بازیابی: پاکت کامل دیگر روی دادهٔ فعلی (جایگزینی کامل، پیش‌فرض با storageData). */
const otherEnvelope = JSON.stringify(runGe(env(other())), null, 2);
scenarios.restoreReplace = { before: current(), file: otherEnvelope, mode: "replace", ...runTe(env(current()), otherEnvelope, "replace") };

/* ۵) همان فایل در حالت «ادغام» (همهٔ حساب‌های تازه ساخته می‌شوند). */
scenarios.restoreMerge = { before: current(), file: otherEnvelope, mode: "merge", ...runTe(env(current()), otherEnvelope, "merge") };

/* ۶) فایل بی storageData (فقط آرایه‌ها؛ پیش‌فرض WebView «ادغام»). */
{
  const o = JSON.parse(otherEnvelope);
  const arraysOnly = JSON.stringify({ version: "5.1", accounts: o.accounts, transactions: o.transactions, currency: "toman" });
  scenarios.restoreArraysMerge = { before: current(), file: arraysOnly, mode: "merge", ...runTe(env(current()), arraysOnly, "merge") };
  scenarios.restoreArraysReplace = { before: current(), file: arraysOnly, mode: "replace", ...runTe(env(current()), arraysOnly, "replace") };
}

/* ۷) پشتیبان قدیمی ۲۳ کلیدی (بی hesabno:check_settlement_dates) با جایگزینی. */
{
  const o = JSON.parse(otherEnvelope);
  delete o.storageData["hesabno:check_settlement_dates"];
  delete o.settingsData;
  const legacy = JSON.stringify(o);
  scenarios.restoreLegacy = { before: current(), file: legacy, mode: "replace", ...runTe(env(current()), legacy, "replace") };
}

/* ۸) پشتیبان خراب: storageData با کلید ناشناخته (سپر سلامت رد می‌کند؛ هیچ نوشتن). */
{
  const o = JSON.parse(otherEnvelope);
  o.storageData["hesabno:unknown"] = "x";
  const bad = JSON.stringify(o);
  scenarios.restoreRejected = { before: current(), file: bad, mode: "replace", ...runTe(env(current()), bad, "replace") };
}

/* ۹) ریست بدون پشتیبان (108 `finishReset`) و سپس «بازگرداندن داده‌های قبل از آخرین ریست» (205). */
{
  const e = env(current());
  e.r108.finishReset();
  e.flush();
  const afterReset = e.store.dump();
  const data = JSON.parse(e.store.get("hesabno:reset_safety_backup"));
  let restored = false;
  const KEY = "hesabno:reset_safety_backup";
  new Function("window", "KEY", "alert", src.r205)(e.window, KEY, () => {});
  e.flush();
  restored = !e.store.map.has(KEY);
  const afterResetBoot = bootAfterReset(afterReset);
  scenarios.reset = { storage: current(), afterReset, afterResetBoot, safetyKeys: Object.keys(data), afterSafetyRestore: e.store.dump(), safetyRestored: restored };
  /* مقدارهایی که ریست + بوت دوبارهٔ WebView می‌نویسد (کلیدهای پاک‌شده یا بازنویسی‌شده)؛ Native همین‌ها را پس از پاک کردن می‌گذارد. */
  const written = {};
  const touched = new Set(e.r108.backupKeys.concat(["hesabno:accounts_v5", "hesabno:accounts", "hesabno:shortcuts"]));
  Object.keys(afterResetBoot).forEach((k) => { if (touched.has(k) || afterReset[k] !== afterResetBoot[k]) written[k] = afterResetBoot[k]; });
  scenarios.reset.__defaults = written;
}

/* ۹ب) «پشتیبان‌گیری و ریست برنامه»: فایل `downloadBackup` (108) با پل `HnBridge.saveBackup` ساختگی. */
{
  const e = env(current());
  const saved = [];
  e.window.HnBridge = { saveBackup: (name, b64) => { saved.push({ name, text: Buffer.from(b64, "base64").toString("utf8") }); return true; } };
  const ok = e.r108.downloadBackup();
  scenarios.resetBackup = { storage: current(), ok, name: saved[0].name, text: saved[0].text, iso: ISO };
}

/* ۱۰) گام بازیابی اجرای اول (217) روی دادهٔ تازهٔ اجرای اول. */
{
  const seed = JSON.parse(fs.readFileSync(path.join(root, "app/src/nativeApp/assets/native/first-run-seed.json"), "utf8"));
  const runApply = (text) => {
    const e = env(seed);
    const status = { state: null, text: "" };
    const rStatus = { setAttribute: (k, v) => { if (k === "data-state") status.state = v; }, removeAttribute() {}, set textContent(v) { status.text = v; }, get textContent() { return status.text; } };
    const input = () => ({ input: { value: "" } });
    const first = input(), last = input(), mobile = input();
    const card = { setAttribute() {} };
    const goProfileBtn = {};
    const fn = new Function("window", "rStatus", "store", "read", "DONE_KEY", "IN_PROGRESS_KEY", "PROFILE_KEY", "clean", "first", "last", "mobile", "card", "goProfileBtn",
      `let restoredFromBackup=false;${src.r217}return applyBackupJsonString;`)(
      e.window, rStatus, e.store.set, e.store.get, "hesabno:first_run_profile_done", "hesabno:first_run_profile_in_progress", "hesabno:user_profile",
      (v) => String(v || "").replace(/\s+/g, " ").trim(), first, last, mobile, card, goProfileBtn);
    const ok = fn(text);
    return { ok, status, storage: e.store.dump(), profile: { first: first.input.value, last: last.input.value, mobile: mobile.input.value } };
  };
  scenarios.onboarding = { before: seed, file: otherEnvelope, ...runApply(otherEnvelope) };
  scenarios.onboardingInvalid = { before: seed, file: "{\"version\":\"5.1\"}", ...runApply("{\"version\":\"5.1\"}") };
}

/** بوت دوبارهٔ WebView پس از ریست (`__hesabnoSoftReload`): اسکریپت‌های اجرای اول روی همان ذخیره‌گاه + پیش‌فرض‌های React. */
function bootAfterReset(storage) {
  const { JSDOM } = require("jsdom");
  const seedTool = require("./native-first-run-seed.cjs");
  const dom = new JSDOM("<!doctype html><html><body></body></html>", { runScripts: "outside-only", url: "http://localhost/" });
  dom.window.console.warn = () => {};
  dom.window.console.error = () => {};
  Object.entries(storage).forEach(([k, v]) => dom.window.localStorage.setItem(k, v));
  for (const file of seedTool.FIRST_RUN_SCRIPTS) dom.window.eval(fs.readFileSync(path.join(scripts, file), "utf8"));
  const out = {};
  const ls = dom.window.localStorage;
  for (let i = 0; i < ls.length; i += 1) out[ls.key(i)] = ls.getItem(ls.key(i));
  Object.entries(seedTool.REACT_FIRST_RUN).forEach(([k, v]) => { if (!(k in out)) out[k] = v; });
  seedTool.EXCLUDED.forEach((k) => { delete out[k]; });
  return Object.fromEntries(Object.keys(out).sort().map((k) => [k, out[k]]));
}

async function main() {
  for (const key of ["excel", "excelMinimal"]) {
    scenarios[key].bytes = Buffer.from(await scenarios[key].__blob.arrayBuffer()).toString("base64");
    delete scenarios[key].__blob;
  }
  const defaults = scenarios.reset.__defaults;
  delete scenarios.reset.__defaults;
  const out = {
    generatedBy: "tools/js/native-backup-write-fixtures.cjs",
    now: NOW, today: TODAY, createdAt: CREATED, nextId: NEXT_ID,
    backupKeys: env({}).r108.backupKeys,
    scenarios,
  };
  const text = JSON.stringify(out, null, 2) + "\n";
  const accountsText = JSON.stringify(defaults, null, 1) + "\n";
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, text);
    fs.writeFileSync(RESET_ACCOUNTS, accountsText);
  } else if (process.argv.includes("--check")) {
    const same = fs.readFileSync(OUTPUT, "utf8") === text && fs.readFileSync(RESET_ACCOUNTS, "utf8") === accountsText;
    if (!same) { console.error("fixtures are stale; run with --write"); process.exit(1); }
  } else process.stdout.write(text);
}

module.exports = { main };
if (require.main === module) main().catch((e) => { console.error(e); process.exit(1); });
