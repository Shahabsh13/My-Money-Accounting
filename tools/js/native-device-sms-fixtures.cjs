/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای «پیامک گوشی» در «پیامبانک» (گام ۷ نقشهٔ راه، ۲۰۲۶-۱۲-۳۰).
 *
 * کد واقعی WebView (اسکریپت‌ها دست نمی‌خورند؛ فقط دادهٔ ساختگی) اجرا می‌شود:
 * - `src/data/bank-sms-samples.js` + `005c-bank-sms-library.js` (`HnBankSmsLibrary`)؛
 * - از `067-inline.js`: `T1`، `_0`، `ou`، `vb` و بخش `_firedSmsNotifs` … `__hesabnoSyncDeviceBankSms`: `__hesabnoBuildSmsNotification`،
 *   `__hesabnoSendSmsNotification`، `__hesabnoOpenSmsFromNotification`، `i$` (`__hesabnoIngestNativeSmsJson`)،
 *   `__hesabnoOnNativeSmsFetched`، `__hesabnoOnNativeSmsReceived`، `__hesabnoSyncDeviceBankSms`؛ و `__hesabnoOpenAddFromSms`.
 * `HnBridge` (پل Java) و `HnNotificationCenter` (000b) ساختگی‌اند و فقط فراخوانی‌ها را ثبت می‌کنند. ساعت ثابت و منطقهٔ زمانی تهران
 * (`receivedAt` = `toLocaleDateString("fa-IR")`). شناسه‌های تصادفی `sms-…` با "<generated>" جایگزین می‌شوند.
 * آزمون JVM `BankSmsIngestRulesTest` باید همان نتیجه را بدهد (جز اصلاح‌های فقط Native که آزمون صریح دارند).
 *
 *   TZ=Asia/Tehran node tools/js/native-device-sms-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-device-sms-fixtures.test.cjs                             ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

process.env.TZ = "Asia/Tehran";

const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const root = path.resolve(__dirname, "..", "..");
const ASSETS = path.join(root, "webview-reference/assets");
const SCRIPTS = path.join(ASSETS, "src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/payambank/js-device-sms-fixtures.json");
const NOW = 1767100000000; // 2025-12-30 17:36:40 تهران

function between(text, from, to, includeEnd = false) {
  const start = text.indexOf(from);
  if (start < 0) throw new Error(`not found: ${from.slice(0, 60)}`);
  if (text.indexOf(from, start + 1) >= 0) throw new Error(`ambiguous: ${from.slice(0, 60)}`);
  const end = text.indexOf(to, start + from.length);
  if (end < 0) throw new Error(`end not found: ${to.slice(0, 60)}`);
  return text.substring(start, includeEnd ? end + to.length : end);
}

const text = fs.readFileSync(path.join(SCRIPTS, "067-inline.js"), "utf8");
const T1 = between(text, "function T1(t,s=vk(),sender){", "function smsBankMatches(");
const ZERO = between(text, "function _0(t,s){", "const _firedSmsNotifs=");
const OU = between(text, "function ou(){", "function vb(t){");
const VB = between(text, "function vb(t){", "const C9=");
const DEVICE = between(text, "const _firedSmsNotifs=new Set;", "const E9=({onOpenAdd");
const OPEN_ADD = between(text, "window.__hesabnoOpenAddFromSms=smsObj=>{", ";const pend=window.__hesabnoPendingNotificationTarget;");
const TE = between(text, "te=t=>{if(t==null)return\"\";", ",St=t=>");
const LIBS = ["src/data/bank-sms-samples.js", "src/scripts/005c-bank-sms-library.js"].map((p) => fs.readFileSync(path.join(ASSETS, p), "utf8"));

/** یک محیط تازه (Set اعلان‌های فرستاده هم تازه) با صندوق [inbox]، الگوهای [patterns] و پل [bridge]. */
function env({ inbox = [], patterns = [], accounts = [], bridge } = {}) {
  const store = { "hesabno:payambank:inbox": JSON.stringify(inbox), "hesabno:accounts_v5": JSON.stringify(accounts) };
  const log = { center: [], native: [], events: 0, opened: null, pending: undefined, closed: 0 };
  const RealDate = Date;
  class FixedDate extends RealDate {
    constructor(...a) { super(...(a.length ? a : [NOW])); }
    static now() { return NOW; }
  }
  const window = {
    dispatchEvent: () => { log.events += 1; },
    HnNotificationCenter: { add: (n) => { log.center.push(n); } },
  };
  if (bridge !== null) {
    window.HnBridge = Object.assign({
      showNotificationWithTarget: (title, body, target) => { log.native.push({ title, body, target }); return true; },
    }, bridge || {});
  }
  const context = { window, Date: FixedDate, Math: Object.assign(Object.create(Math), { random: () => 0.5 }), JSON, Event: class { constructor(t) { this.type = t; } }, console };
  context.globalThis = context;
  vm.createContext(context);
  LIBS.forEach((src) => vm.runInContext(src, context));
  context.__store = store;
  context.__log = log;
  vm.runInContext(
    "var __safeGet=k=>Object.prototype.hasOwnProperty.call(__store,k)?__store[k]:null;var __safeSet=(k,v)=>{__store[k]=v};" +
    "var vk=()=>__patterns;var te=" + TE + ";" + T1 + ZERO + OU + VB + DEVICE +
    // __hesabnoOpenAddFromSms داخل کامپوننت React است؛ p (بستن)، ee (پیامک در انتظار) و J (باز کردن فرم) ساختگی‌اند.
    ";var __hesabnoNextId=()=>'<next-id>';var p=()=>{__log.closed+=1},ee=v=>{__log.pending=v},J=(type,tpl)=>{__log.opened={type,tpl}};" +
    OPEN_ADD + ";",
    Object.assign(context, { __patterns: patterns }),
  );
  return context;
}

const strip = (value) => JSON.parse(JSON.stringify(value === undefined ? null : value, (key, v) => (typeof v === "string" && /(^|:)sms-\d+-/.test(v) ? v.replace(/sms-\d+-\w+/, "<generated>") : v)));
const inboxOf = (c) => strip(JSON.parse(c.__store["hesabno:payambank:inbox"]));

const MELLAT = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال";
const MELLI = "بانک ملی ایران\nواریز به حساب: ۶۰۳۷\nمبلغ: ۶۵,۰۰۰,۰۰۰ ریال\nمانده: ۸۴,۰۰۰,۰۰۰ ریال";
const BLU = "+۴٬۵۰۰٬۲۸۰ ریال — بلو کارت **** موجودی: ۱۲۵٬۰۰۰٬۰۰۰ ریال";
const AYANDEH = "بانک آینده\nواریز: ۹٬۵۰۰٬۰۰۰ ریال\nکارت: ****\nموجودی: ۱۹۵٬۰۰۰٬۰۰۰ ریال";
const TOMAN = "بانک صادرات\nبرداشت: ۲۵۰,۰۰۰ تومان\nمانده: ۱,۰۰۰,۰۰۰ تومان";
const ZERO_AMOUNT = "بانک ملت\nواریز به حساب: ۱۲۳\nمبلغ: ۰ ریال\nمانده: ۱۰ ریال";
const OTP = "رمز یکبار مصرف شما ۱۲۳۴۵۶ است. بانک ملت";
const GENERIC = "واریز ۵۰۰,۰۰۰ ریال به حساب ۱۲۳۴ مانده ۹۰۰,۰۰۰";
const SENDER_ONLY = "واریز: ۳۰۰,۰۰۰ ریال\nموجودی: ۱,۳۰۰,۰۰۰ ریال";
const CUSTOM = "سپه: مبلغ ۷۰۰,۰۰۰ ریال بستانکار شد. مانده ۸۰۰,۰۰۰";

const STORED = [
  { id: "native-sms-7", rawText: MELLAT, type: "expense", amount: 1450000, bankName: "بانک ملت", balance: 25800000, accountNumber: "۴۹۲۱", description: "بانک ملت - برداشت", receivedAt: "۱۴۰۴/۱۰/۸", isRegistered: false },
  { id: "sms-old-1", rawText: "بانک رفاه\nواریز: ۱۰۰ ریال\nمانده: ۲۰۰ ریال", type: "income", amount: 100, bankName: "بانک رفاه کارگران", isRegistered: true },
];
const PATTERNS = [
  { id: "pat-sepah", bankName: "بانک سپه", bankKeyword: "سپه", typeRule: "auto", incomeKeywords: "بستانکار", expenseKeywords: "بدهکار", amountPrefix: "مبلغ" },
];
const ACCOUNTS = [
  { id: 1, group: "bank", name: "ملت جاری", bankName: "بانک ملت" },
  { id: 2, group: "bank", name: "ملی", bankName: "بانک ملی" },
  { id: 3, group: "bank", name: "صادرات ۱", bankName: "بانک صادرات" },
  { id: 4, group: "bank", name: "صادرات ۲", bankName: "بانک صادرات" },
];

function ingestCases() {
  const cases = [
    { name: "new-and-duplicates", inbox: STORED, items: [
      { id: "native-sms-9", address: "+98700717", body: MELLI, date: NOW - 3600000 },
      { id: "native-sms-7", address: "Mellat", body: "متن دیگر با همان شناسه بانک ملت واریز مبلغ ۵ ریال مانده ۶", date: NOW },
      { id: "native-sms-8", address: "Mellat", body: MELLAT, date: NOW },
      { id: "native-sms-10", address: "BLUBANK", body: BLU, date: NOW - 86400000 * 2 },
      { id: "native-sms-11", address: "BLUBANK", body: BLU, date: NOW },
    ] },
    { name: "unparseable-zero-otp", inbox: [], items: [
      { id: "native-sms-1", address: "Mellat", body: OTP, date: NOW },
      { id: "native-sms-2", address: "Mellat", body: ZERO_AMOUNT, date: NOW },
      { id: "native-sms-3", address: "", body: "سلام", date: NOW },
      { id: "native-sms-4", address: "", date: NOW },
      null,
      { id: "native-sms-5", address: "", body: GENERIC, date: NOW },
    ] },
    { name: "toman-sender-custom-nodate", inbox: [], patterns: PATTERNS, items: [
      { id: "native-sms-20", address: "Saderat", body: TOMAN, date: NOW },
      { id: "native-sms-21", address: "AYANDEH", body: SENDER_ONLY, date: NOW },
      { id: "native-sms-22", address: "", body: SENDER_ONLY, date: NOW },
      { id: "native-sms-23", address: "", body: CUSTOM },
      { id: "", address: "AYANDEH", body: AYANDEH, date: 0 },
    ] },
    { name: "six-new-notify-five", inbox: [], items: [
      MELLAT, MELLI, BLU, AYANDEH, TOMAN, GENERIC,
    ].map((body, i) => ({ id: `native-sms-${30 + i}`, address: "", body, date: NOW - i * 60000 })) },
    { name: "no-notify", inbox: [], notify: false, items: [{ id: "native-sms-40", address: "", body: MELLI, date: NOW }] },
    { name: "string-json", inbox: STORED, raw: JSON.stringify([{ id: "native-sms-41", address: "", body: AYANDEH, date: NOW }]) },
    { name: "bad-json", inbox: STORED, raw: "not json" },
    { name: "empty", inbox: STORED, items: [] },
  ];
  return cases.map((c) => {
    const ctx = env({ inbox: c.inbox, patterns: c.patterns || [] });
    const arg = c.raw !== undefined ? c.raw : c.items;
    const count = c.notify === false ? ctx.window.__hesabnoIngestNativeSmsJson(arg, false) : ctx.window.__hesabnoIngestNativeSmsJson(arg);
    return {
      name: c.name, inbox: strip(c.inbox), patterns: c.patterns || [], items: c.raw !== undefined ? null : strip(c.items), raw: c.raw ?? null,
      notify: c.notify !== false,
      result: { count, inbox: count > 0 ? inboxOf(ctx) : null, center: strip(ctx.__log.center), native: strip(ctx.__log.native) },
    };
  });
}

function notificationCases() {
  // همان پیامک دو بار (یک بار با ingest و یک بار مستقیم): Set `_firedSmsNotifs` دومی را نمی‌فرستد. بانک خالی ⇒ «بانک شتاب».
  const ctx = env();
  const out = [];
  const sms = { id: "native-sms-50", amount: 10, bankName: "بانک ملت" };
  out.push({ name: "first", input: sms, info: strip(ctx.window.__hesabnoSendSmsNotification(sms)) });
  out.push({ name: "repeat", input: sms, info: strip(ctx.window.__hesabnoSendSmsNotification(sms)) });
  const blank = { id: "native-sms-51", amount: 10, bankName: "  " };
  out.push({ name: "blank-bank", input: blank, info: strip(ctx.window.__hesabnoBuildSmsNotification(blank)) });
  out.push({ name: "no-amount", input: { id: "x", amount: 0, bankName: "بانک ملت" }, info: strip(ctx.window.__hesabnoBuildSmsNotification({ id: "x", amount: 0, bankName: "بانک ملت" })) });
  return { cases: out, center: strip(ctx.__log.center), native: strip(ctx.__log.native) };
}

function syncCases() {
  const raw = JSON.stringify([{ id: "native-sms-60", address: "", body: MELLI, date: NOW }]);
  const dupRaw = JSON.stringify([{ id: "native-sms-61", address: "", body: MELLAT, date: NOW }]);
  const bridges = [
    { name: "new", bridge: { readBankSmsInboxJson: () => raw, hasSmsPermission: () => true } },
    { name: "already", bridge: { readBankSmsInboxJson: () => dupRaw, hasSmsPermission: () => true } },
    { name: "empty-granted", bridge: { readBankSmsInboxJson: () => "[]", hasSmsPermission: () => true } },
    { name: "empty-no-permission", bridge: { readBankSmsInboxJson: () => "[]", hasSmsPermission: () => false } },
    { name: "web", bridge: null },
  ];
  const sync = bridges.map((b) => {
    const ctx = env({ inbox: STORED, bridge: b.bridge });
    const toasts = [];
    const count = ctx.window.__hesabnoSyncDeviceBankSms((m) => toasts.push(m));
    return { name: b.name, count, toasts };
  });
  // پس از پاسخ پنجرهٔ مجوز: Java فهرست را با `__hesabnoOnNativeSmsFetched` می‌دهد و پیام با تابع آخرین «دریافت از گوشی».
  const fetched = [raw, "[]"].map((r, i) => {
    const ctx = env({ inbox: STORED });
    const toasts = [];
    ctx.window.__hesabnoLastSmsToast = (m) => toasts.push(m);
    ctx.window.__hesabnoOnNativeSmsFetched(r);
    return { name: i === 0 ? "new" : "empty", toasts };
  });
  const received = (() => {
    const ctx = env({ inbox: STORED });
    ctx.window.__hesabnoOnNativeSmsReceived("+98700717", MELLI, NOW);
    ctx.window.__hesabnoOnNativeSmsReceived("+98700717", MELLI, NOW + 1000);
    return { inbox: inboxOf(ctx), center: strip(ctx.__log.center), native: strip(ctx.__log.native) };
  })();
  return { sync, fetched, received };
}

const OPEN_INBOX = [
    { id: "native-sms-70", rawText: MELLI, type: "income", amount: 65000000, bankName: "بانک ملی", isRegistered: true },
    { id: 71, rawText: MELLAT, type: "expense", amount: 1450000, bankName: "بانک ملت", isRegistered: false },
    { id: "native-sms-72", rawText: TOMAN, type: "transfer", amount: 2500000, bankName: "بانک صادرات", isRegistered: false },
    { rawText: BLU, type: "income", amount: 4500280.6, bankName: "بلوبانک", isRegistered: false },
    { id: "native-sms-74", rawText: AYANDEH, type: "income", bankName: "", isRegistered: false },
];

function openCases() {
  const inbox = OPEN_INBOX;
  const targets = ["native-sms-70", "71", "native-sms-72", BLU, "native-sms-74", "missing", "", "sms:native-sms-70"];
  return targets.map((t) => {
    const ctx = env({ inbox, accounts: ACCOUNTS });
    const ok = ctx.window.__hesabnoOpenSmsFromNotification(t);
    return { target: t, ok, pending: ctx.__log.pending === undefined ? null : ctx.__log.pending, opened: strip(ctx.__log.opened) };
  }).concat([(() => {
    const ctx = env({ inbox: inbox.map((m) => ({ ...m, isRegistered: true })), accounts: ACCOUNTS });
    const ok = ctx.window.__hesabnoOpenSmsFromNotification("");
    return { target: "<all-registered-empty>", ok, pending: ctx.__log.pending ?? null, opened: strip(ctx.__log.opened) };
  })()]).map((r) => r);
}

function buildFixtures() {
  return {
    now: NOW,
    zone: "Asia/Tehran",
    stored: STORED,
    accounts: ACCOUNTS,
    openInbox: OPEN_INBOX,
    ingest: ingestCases(),
    notifications: notificationCases(),
    ...syncCases(),
    open: openCases(),
  };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 1) + "\n";
}

module.exports = { OUTPUT, buildFixtures, serialize };

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, serialize());
    console.log("wrote", path.relative(root, OUTPUT));
  } else {
    process.stdout.write(serialize());
  }
}
