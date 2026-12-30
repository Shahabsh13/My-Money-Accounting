/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای نوشتن‌های «پیامبانک هوشمند» (فاز C، برش C-4b بخش ۲).
 *
 * کد واقعی WebView (اسکریپت‌ها دست نمی‌خورند؛ فقط دادهٔ ساختگی) اجرا می‌شود:
 * - `src/data/bank-sms-samples.js` + `005c-bank-sms-library.js` (`HnBankSmsLibrary`: `normalize`، `identify`، `parse`،
 *   `parseCustom`، `names`)؛
 * - از `067-inline.js`: `T1` (الگوی سفارشی پیش از کتابخانه)، `_0` (حساب منطبق)، `ou` (پیامک‌های نمونهٔ «بارگذاری پیامک‌های
 *   تستی شتاب» وقتی صندوق ذخیره نشده) و دست‌گیره‌های `zq`: `ne` (نوع)، `F` (وضعیت)، `le` (حذف)، `Pe` (پاک‌سازی)، `xe` (ثبت)،
 *   `Ce` (افزودن به صندوق)، `ge` (ذخیرهٔ الگو)، `Ae` (حذف الگو)، `A` (ساخت الگو از پیامک ناشناخته).
 * شناسه‌های تصادفی `sms-…` با "<generated>" جایگزین می‌شوند. آزمون JVM `BankSmsWriteRulesTest`/`BankSmsParserTest` باید همان
 * نتیجه را بدهد (جز اصلاح‌های فقط Native B86–B88 که آزمون صریح دارند).
 *
 *   node tools/js/native-payambank-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-payambank-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const root = path.resolve(__dirname, "..", "..");
const ASSETS = path.join(root, "webview-reference/assets");
const SCRIPTS = path.join(ASSETS, "src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/payambank/js-payambank-write-fixtures.json");
const NOW = 1766400000000;

function between(text, from, to, includeEnd = false) {
  const start = text.indexOf(from);
  if (start < 0) throw new Error(`not found: ${from.slice(0, 60)}`);
  if (text.indexOf(from, start + 1) >= 0) throw new Error(`ambiguous: ${from.slice(0, 60)}`);
  const end = text.indexOf(to, start + from.length);
  if (end < 0) throw new Error(`end not found: ${to.slice(0, 60)}`);
  return text.substring(start, includeEnd ? end + to.length : end);
}

function load() {
  const context = { window: {}, Date: { now: () => NOW }, Math };
  context.globalThis = context;
  vm.createContext(context);
  for (const p of ["src/data/bank-sms-samples.js", "src/scripts/005c-bank-sms-library.js"]) {
    vm.runInContext(fs.readFileSync(path.join(ASSETS, p), "utf8"), context);
  }
  const text = fs.readFileSync(path.join(SCRIPTS, "067-inline.js"), "utf8");
  const t1 = between(text, "function T1(t,s=vk(),sender){", "function smsBankMatches(");
  const zero = between(text, "function _0(t,s){", "const _firedSmsNotifs=");
  const ou = between(text, "function ou(){", "function vb(t){");
  const handlers = between(text, "const Z=R=>{z(R),S9(R)},ne=(R,Y)=>", ",ie=u.filter(R=>!R.isRegistered).length;");
  vm.runInContext(
    "var __safeGet=()=>null;var vk=()=>[];" + t1 + zero + ou +
    "this.T1=T1;this._0=_0;this.ou=ou;" +
    "this.zq=function(env){let u=env.inbox,_=env.patterns||[],k=env.parsed||null;" +
    "const out={toasts:[],opened:null,tab:null,inbox:null,patterns:null,patternForm:null};" +
    "const ae=R=>{out.inbox=R;u=R},z=R=>{_=R},S9=R=>{out.patterns=R},o=m=>out.toasts.push(m),a=(...x)=>{out.opened=x}," +
    "c=t=>{out.tab=t},j=()=>{},S=()=>{},setPasteStatus=()=>{},navigator={},document={getElementById:()=>null};" +
    "const P=v=>{},U=v=>{},K=v=>{out.patternForm=v},_sps=()=>{},he=v=>{out.formOpen=v};" +
    "const form=env.form||{};const T=form.bankName||'',I=form.bankKeyword||'',E=form.typeRule||'auto'," +
    "X=form.incomeKeywords==null?'واریز, بستانکار, سود':form.incomeKeywords,ee=form.expenseKeywords==null?'برداشت, خرید, کسر':form.expenseKeywords," +
    "W=form.amountPrefix==null?'مبلغ':form.amountPrefix,re=form.sampleSms||'';const n=env.accounts||[],p='all',f='';" +
    "const M={useMemo:g=>g()};const window={confirm:()=>env.confirm!==false};" +
    handlers + ";" +
    "const h={ne,F,le,Pe,xe,Ce,ge,Ae,A};const fn=h[env.action];" +
    "if(env.action==='ge')fn({preventDefault(){}});else fn(...(env.args||[]));return out;};",
    context,
  );
  return context;
}

const strip = (value) => JSON.parse(JSON.stringify(value, (key, v) => (key === "id" && typeof v === "string" && /^sms-\d+-/.test(v) ? "<generated>" : v)));

const ACCOUNTS = [
  { id: 1, group: "bank", name: "بانک ملت", bankName: "بانک ملت" },
  { id: 2, group: "bank", name: "ملی جاری", bankName: "بانک ملی" },
  { id: 3, group: "bank", name: "صادرات", bankName: "بانک صادرات" },
  { id: 4, group: "bank", name: "صادرات ۲", bankName: "بانک صادرات" },
  { id: 5, group: "cash", name: "بلوبانک" },
  { id: 6, group: "bank", name: "حساب بلو", bankName: "بلوبانک" },
];

const INBOX = [
  { id: "sms-a", rawText: "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال", type: "expense", amount: 1450000, bankName: "بانک ملت", description: "خرید", receivedAt: "امروز ۱۰:۲۵", isRegistered: false },
  { id: "sms-b", rawText: "بانک ملی\nواریز\nمبلغ: ۶۵,۰۰۰,۰۰۰ ریال", type: "income", amount: 65000000, bankName: "بانک ملی", description: "واریز", receivedAt: "دیروز", isRegistered: true },
  { rawText: "بی‌شناسه ۱", type: "expense", amount: 1000, bankName: "بانک صادرات", description: "", isRegistered: false },
  { rawText: "بی‌شناسه ۲", type: "income", amount: 2000, bankName: "بلوبانک", description: "", isRegistered: true },
  { id: "sms-c", rawText: "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال", type: "expense", amount: 1450000, bankName: "بانک ملت", description: "تکراری", isRegistered: false },
];

const PATTERN = { id: "pat-1", bankName: "بانک گردشگری", bankKeyword: "گردشگری", typeRule: "auto", incomeKeywords: "واریز, بستانکار", expenseKeywords: "برداشت, کسر", amountPrefix: "مبلغ", sampleSms: "", createdAt: "امروز" };

function parseCases(lib) {
  const cases = [];
  for (const bank of lib.window.HnBankSmsSamples) {
    bank.samples.forEach((s, i) => cases.push({ name: `${bank.id}-${i}`, text: s.text, sender: s.sender || null, patterns: [] }));
  }
  const analyzer = [
    ["analyzer-mellat", "بانک ملت\nبرداشت از حساب: ۲۹۴۱\nمبلغ: ۲,۸۰۰,۰۰۰ ریال\nمانده: ۱۸,۵۰۰,۰۰۰ ریال\nبابت: خرید هایپراستار"],
    ["analyzer-melli", "بانک ملی ایران\nواریز به حساب: ۶۰۳۷\nمبلغ: ۹۵,۰۰۰,۰۰۰ ریال\nمانده: ۱۱۰,۰۰۰,۰۰۰ ریال\nبابت: تسویه فاکتور فروش"],
    ["analyzer-blu", "بلوبانک\nانتقال کارت به کارت\nمبلغ: ۶,۵۰۰,۰۰۰ ریال\nمانده: ۱۴,۰۰۰,۰۰۰ ریال"],
    ["analyzer-saderat", "بانک صادرات ایران\nخرید پایانه فروشگاهی\nمبلغ: ۴۵۰,۰۰۰ ریال\nمانده: ۵,۲۰۰,۰۰۰ ریال"],
  ];
  analyzer.forEach(([name, text]) => cases.push({ name, text, sender: null, patterns: [] }));
  const edge = [
    ["short", "abc"],
    ["otp", "بانک ملت\nرمز یکبار مصرف: 123456\nمبلغ: 1000 ریال"],
    ["toman", "بانک سپه\nبرداشت\nمبلغ: ۱۲۰,۰۰۰ تومان\nمانده: ۵۰۰,۰۰۰ تومان"],
    ["generic", "واریز به حساب 1234\nمبلغ: 5000 ریال\nمانده: 9000 ریال"],
    ["unknown", "سلام دوست عزیز، جلسه فردا ساعت ده است"],
    ["ambiguous-direction", "بانک ملت\nمبلغ: 5000 ریال\nواریز و برداشت"],
    ["signed-plus", "بانک ملت\n+5,000\nمانده: 12,000"],
    ["signed-minus-suffix", "بانک ملت\n5,000-\nمانده: 7,000"],
    ["decimal", "بانک ملت\nبرداشت\nمبلغ: 12.5 ریال"],
    ["zero", "بانک ملت\nبرداشت\nمبلغ: 0 ریال"],
    ["balance-negative", "بانک ملت\nبرداشت\nمبلغ: 300 ریال\nمانده: -200"],
    ["account-after-balance", "بانک ملت\nبرداشت\nمانده حساب: 900\nمبلغ: 300 ریال\nحساب: 0101/22"],
    ["card", "بانک ملت\nخرید\nکارت: 6104****1234\nمبلغ: 700 ریال"],
    ["arabic-digits", "بانک ملت\nبرداشت\nمبلغ: ٢٥٠ ریال"],
    ["mellat-shape", "حساب: 1234567890\nبرداشت 300000\n05/09/16-10:20\nمانده: 1000"],
    ["pasargad-shape", "برداشت 300000 از 215.110.1234567.1\nمانده: 1000"],
    ["two-keywords", "بانک ملت و بانک ملی\nبرداشت\nمبلغ: 100 ریال"],
    ["sender-only", "برداشت\nمبلغ: 100 ریال\nمانده: 50 ریال"],
  ];
  edge.forEach(([name, text]) => cases.push({ name, text, sender: null, patterns: [] }));
  cases.push({ name: "sender-only-sender", text: "برداشت\nمبلغ: 100 ریال\nمانده: 50 ریال", sender: "BankMellat", patterns: [] });
  // الگوی سفارشی (T1): نام بانک کتابخانه یا کلمهٔ کلیدی؛ نوع ثابت؛ پیشوند مبلغ؛ کلمات کلیدی.
  const custom = { ...PATTERN };
  cases.push({ name: "custom-keyword", text: "پیام گردشگری\nواریز\nمقدار: 9000 ریال", sender: null, patterns: [{ ...custom, amountPrefix: "مقدار" }] });
  cases.push({ name: "custom-keyword-words", text: "گردشگری\nمقدار: 9000\nکسر شد", sender: null, patterns: [{ ...custom, amountPrefix: "مقدار" }] });
  cases.push({ name: "custom-fixed-income", text: "گردشگری\nبرداشت\nمبلغ: 4000 ریال", sender: null, patterns: [{ ...custom, typeRule: "income" }] });
  cases.push({ name: "custom-library-bank", text: "بانک ملت\nبرداشت\nمبلغ: 4000 ریال", sender: null, patterns: [{ ...custom, id: "pat-2", bankName: "بانک ملت", bankKeyword: "zzz" }] });
  cases.push({ name: "custom-blocks-fallback", text: "گردشگری\nسلام", sender: null, patterns: [custom] });
  cases.push({ name: "custom-no-bankname", text: "گردشگری\nبرداشت\nمبلغ: 4000 ریال", sender: null, patterns: [{ ...custom, bankName: 5 }] });
  cases.push({ name: "custom-rafah-canonical", text: "بانک رفاه\nواریز حقوق\nمبلغ: 85,000,000 ریال", sender: null, patterns: [{ ...custom, id: "pat-3", bankName: "بانک رفاه کارگران", bankKeyword: "" }] });
  return cases;
}

function opCases() {
  const parsed = { id: "sms-1766400000000-abc123", rawText: "بلوبانک\nانتقال کارت به کارت\nمبلغ: ۶,۵۰۰,۰۰۰ ریال", bankName: "بلوبانک", description: "بلوبانک - برداشت", isCustomPattern: false, matchedPatternId: "builtin-blu", receivedAt: "امروز", isRegistered: false, type: "expense", amount: 6500000, balance: 14000000 };
  return [
    { name: "type-income", action: "ne", args: [INBOX[0], "income"] },
    { name: "type-expense", action: "ne", args: [INBOX[1], "expense"] },
    { name: "type-no-id", action: "ne", args: [INBOX[2], "income"] },
    { name: "status-to-registered", action: "F", args: [INBOX[0]] },
    { name: "status-to-pending", action: "F", args: [INBOX[1]] },
    { name: "status-no-id", action: "F", args: [INBOX[2]] },
    { name: "delete", action: "le", args: [INBOX[1].id] },
    { name: "delete-no-id", action: "le", args: [INBOX[2].id] },
    { name: "clear-yes", action: "Pe", args: [], confirm: true },
    { name: "clear-no", action: "Pe", args: [], confirm: false },
    { name: "register", action: "xe", args: [INBOX[0]], accounts: ACCOUNTS },
    { name: "register-income", action: "xe", args: [INBOX[1]], accounts: ACCOUNTS },
    { name: "register-tie", action: "xe", args: [INBOX[2]], accounts: ACCOUNTS },
    { name: "register-name-vs-bankname", action: "xe", args: [INBOX[3]], accounts: ACCOUNTS },
    { name: "register-no-id", action: "xe", args: [{ ...INBOX[2], bankName: "بانک ملت" }], accounts: ACCOUNTS },
    { name: "add-parsed", action: "Ce", args: [], parsed },
    { name: "add-duplicate", action: "Ce", args: [], parsed: { ...parsed, rawText: INBOX[0].rawText } },
    { name: "pattern-save", action: "ge", form: { bankName: " بانک گردشگری ", bankKeyword: " گردشگری ", incomeKeywords: " واریز ", expenseKeywords: "", amountPrefix: " ", sampleSms: "" } },
    { name: "pattern-save-sample", action: "ge", form: { bankName: "بانک گردشگری", bankKeyword: "گردشگری", sampleSms: " گردشگری\nواریز\nمبلغ: 9000 ریال " } },
    { name: "pattern-save-sample-duplicate", action: "ge", form: { bankName: "بانک ملت", bankKeyword: "ملت", sampleSms: INBOX[0].rawText } },
    { name: "pattern-save-sample-unparsed", action: "ge", form: { bankName: "بانک گردشگری", bankKeyword: "گردشگری", sampleSms: "گردشگری سلام" } },
    { name: "pattern-save-missing", action: "ge", form: { bankName: "بانک گردشگری", bankKeyword: "  " } },
    { name: "pattern-delete", action: "Ae", args: ["pat-1"], patterns: [PATTERN, { ...PATTERN, id: "pat-2", bankName: "بانک ملت" }] },
    { name: "pattern-from-unknown", action: "A", args: ["متن ناشناخته"] },
  ];
}

function buildFixtures() {
  const lib = load();
  const library = lib.window.HnBankSmsLibrary;
  const parse = parseCases(lib).map((c) => ({ ...c, result: strip(lib.T1(c.text, c.patterns, c.sender == null ? undefined : c.sender)) }));
  const ops = opCases().map((c) => {
    const env = { inbox: INBOX, patterns: c.patterns || [PATTERN], parsed: c.parsed || null, form: c.form || null, accounts: c.accounts || ACCOUNTS, confirm: c.confirm, action: c.action, args: c.args || [] };
    const out = lib.zq(env);
    return { name: c.name, action: c.action, args: strip(c.args || []), parsed: c.parsed || null, form: c.form || null, patterns: env.patterns, confirm: c.confirm == null ? null : c.confirm, result: strip(out) };
  });
  return strip({
    now: NOW,
    banks: lib.window.HnBankSmsSamples.map((b) => ({ id: b.id, name: b.name, keywords: b.keywords, senders: b.senders })),
    names: library.names(),
    normalize: ["  ۱۲۳٬۴۵۶،۷۸۹,0 ", "ي ك\u200c\u200e", "٠١٢٣٤٥٦٧٨٩"].map((v) => ({ input: v, output: library.normalize(v) })),
    samples: lib.ou(),
    accounts: ACCOUNTS,
    inbox: INBOX,
    match: ["بانک ملت", "بانک ملی", "بانک صادرات", "بلوبانک", "شتاب", "", "ملت"].map((b) => ({ bankName: b, account: (lib._0(b, ACCOUNTS) || {}).name || null })),
    parse,
    ops,
  });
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

module.exports = { OUTPUT, buildFixtures, serialize };
