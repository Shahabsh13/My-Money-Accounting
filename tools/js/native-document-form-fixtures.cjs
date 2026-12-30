/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای فرم سند (فاز C، برش C-2): سند مرکب، سند اصلاحی، برگشت وجه، پیوست و میانبر.
 *
 * کد واقعی از متن اسکریپت‌های WebView جدا و اجرا می‌شود (اسکریپت‌ها دست نمی‌خورند؛ فقط دادهٔ ساختگی):
 * - `067-inline.js` (`Vq`): جمع‌ها و تراز `ve`/`je`/`Me`/`Be`، خطاهای `nt` (شاخهٔ مرکب)، رکورد `Bt` مرکب (`ea`) و ساده (`Xs`) با
 *   پروژه/عضو/پیوست، میانبر `onCreateShortcut`؛ قالب سند اصلاحی `Te` و شمارهٔ سند `ie` در `App`.
 * - `132-hesabno-payment-refund-workflow.js`: `refundEntries`، `relatedCorrection`، `refundedTotal`، `ensureIncomeAccount`، شمارهٔ رسید
 *   (`docNum`)، به‌روزرسانی رسید موجود و سند اصلی.
 * - `133-hesabno-native-payment-refund-form.js`: شمارهٔ رسید (`nextDoc`) و رسید تازه (`refund`).
 * - `000a-hesabno-storage-write-guard.js`: `computeAttachmentId`.
 *
 * شناسه‌های زمانی (`Date.now()`/`Math.random()`) با مقدار ثابت جایگزین می‌شوند. آزمون JVM `DocumentFormRulesTest` باید همان نتیجه را
 * بدهد (جز اصلاح‌های فقط Native B60/B63/B64/B65 که هر دو نتیجه در fixture هست).
 *
 *   node tools/js/native-document-form-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-document-form-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPTS = path.join(root, "webview-reference/assets/src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/transactions/js-document-form-fixtures.json");

function between(text, from, to, includeEnd = false) {
  const start = text.indexOf(from);
  if (start < 0) throw new Error(`not found: ${from.slice(0, 60)}`);
  if (text.indexOf(from, start + 1) >= 0) throw new Error(`ambiguous: ${from.slice(0, 60)}`);
  const end = text.indexOf(to, start + from.length);
  if (end < 0) throw new Error(`end not found: ${to.slice(0, 60)}`);
  return text.substring(start, includeEnd ? end + to.length : end);
}

const NOW = 1766400000000;
const TODAY = "1405/10/02";
const TIME = "12:34:56";

/** ابزارهای عددی واقعی 067 (`te`، `St`، `uk`، `F0`) و `Ze` ریالی (Native همیشه ریال است). */
function numbers(text) {
  const te = between(text, "te=t=>{if(t==null)return\"\";", ",St=");
  const st = between(text, "St=t=>t==null?\"\":", ",uk=");
  const uk = between(text, "uk=()=>{try{const t=__safeGet(\"hesabno:numFormat\")", ",F0=");
  const f0 = between(text, "F0=t=>{if(isNaN(t)", ";let fk=");
  return `const ${te},${st},${uk},${f0};const Ze=t=>F0(t)+" ریال";`;
}

function loadForm() {
  const text = fs.readFileSync(path.join(SCRIPTS, "067-inline.js"), "utf8");
  const sums = between(text, "ve=Ie.reduce((Ve,mt)=>", ",nt=M.useMemo(()=>{const Ve=[];transactionDateOutOfRange");
  const ntBody = between(text, "M.useMemo(()=>{const Ve=[];transactionDateOutOfRange", ",[fe,Ie,Re,ve,je,Me,k,ft").substring("M.useMemo(".length);
  let compound = between(text, "if(fe){const Es=Ie.map(mn=>mn.account.name)", ",o();return}", true);
  compound = compound.replace(";if(f&&m){if(m(ea)===!1)return}else if(l(ea)===!1)return;", ";__out.record=ea;");
  if (!compound.endsWith(",o();return}")) throw new Error("compound block end");
  compound = compound.slice(0, -"return}".length) + "return __out}";
  let simple = between(text, "const Mt=Se===\"cleared\";let Gt=\"\",es;", ",o()};return e.jsxs(\"main\"");
  simple = simple.replace(";if(f&&m){if(m(Xs)===!1)return}else if(l(Xs)===!1)return;", ";__out.record=Xs;");
  const te = between(text, "Te=L=>{var Ue,O;const se=L.documentNumber||L.id", ",Fe=L=>");
  const ie = between(text, "M.useMemo(()=>{const L=new Set;for(const Le of ce)", ",[ce]),J=").substring("M.useMemo(".length);
  const store = fs.readFileSync(path.join(SCRIPTS, "000a-hesabno-storage-write-guard.js"), "utf8");
  const attId = between(store, "function computeAttachmentId(dataUrl) {", "    function openAttIdb()");
  // eslint-disable-next-line no-new-func
  return new Function("__safeGet",
    numbers(text) + "\n" + attId + "\n" +
    "const window={__hesabnoSaveAttachment:d=>\"attref:\"+computeAttachmentId(d)};\n" +
    "const __hesabnoNextId=()=>" + NOW + ";const lh=()=>\"" + TIME + "\";const Rt=()=>\"" + TODAY + "\";\n" +
    "function compoundForm(env){const {k,Ie,Re,a,W,f,ne,Ee,Pe,Ae,ee,R,oe,b}=env;const fe=!0,transactionDateOutOfRange=!1,m=null,l=()=>{},o=()=>{};" +
    "const __out={};const c=x=>{__out.shortcut=x};const Ct=f?f.documentNumber||f.id:b||1;const mt=ee&&ee.includes(\"/\")?ee:Rt();" +
    "const " + sums + ";__out.nt=(" + ntBody + ")();__out.sums={ve,je,Me,Be};if(__out.nt.length>0)return __out;" + compound + "}\n" +
    "function simpleRecord(env){const {k,I,E,W,ft,Tt,de,_,ne,Ee,Pe,Ae,ee,R,oe,f,b}=env;const Se=\"in_progress\",zt=!1,X=null,Kt=null,ze=\"\",Oe=\"\",pe=\"\",se=\"\",m=null,l=()=>{},o=()=>{};" +
    "const __out={};const c=x=>{__out.shortcut=x};const Ct=f?f.documentNumber||f.id:b||1;const mt=ee&&ee.includes(\"/\")?ee:Rt();" +
    simple + ";return __out}\n" +
    "function template(L,ie){let me;const X=x=>{me=x},I=()=>{},T=()=>{};const " + te + ";Te(L);return me}\n" +
    "function nextDoc(ce){return (" + ie + ")()}\n" +
    "return {compoundForm, simpleRecord, template, nextDoc, computeAttachmentId, Ze, te};")(() => null);
}

/** کمک‌های واقعی 132 و 133 (بی DOM). */
function loadRefund() {
  const s132 = fs.readFileSync(path.join(SCRIPTS, "132-hesabno-payment-refund-workflow.js"), "utf8");
  const s133 = fs.readFileSync(path.join(SCRIPTS, "133-hesabno-native-payment-refund-form.js"), "utf8");
  const helpers = between(s132, "var clean = function (value)", "    var read = function (key, fallback)");
  const docs = between(s132, "var documentNumber = function (item)", "    var nowDate = function ()");
  const entries = between(s132, "var findTransaction = function (id, items)", "    var currentModal = null");
  const docNum132 = between(s132, "var docNum = all.reduce(function (max, item) {", "        if (oldReceipt) {");
  const edit132 = between(s132, "if (oldReceipt) {\n          oldReceipt.amount = value;", "        } else {");
  const original132 = between(s132, "var total = refundedTotal(all, originalNow);", "        write(\"hesabno:accounts_v5\", ensured.accounts);");
  const group133 = between(s133, "var sourceCategoryAccount = accounts.find(function (account) {", "        var ensured = ensureIncomeAccount(accounts);");
  const nextDoc133 = between(s133, "var nextDoc = all.reduce(function (max, item) { return Math.max(max, numberFor(documentNumber(item))); }, 0) + 1;", "\n", true);
  const refund133 = between(s133, "var refund = {\n          id: Date.now()", "\n        all.push(refund);");
  // eslint-disable-next-line no-new-func
  return new Function(
    "const Date={now:()=>" + NOW + "};const Math2=Math;" +
    helpers + docs + entries +
    "function docNum132(all){" + docNum132 + "return docNum;}\n" +
    "function nextDoc133(all){const numberFor=v=>Number(String(v||\"\").replace(/[۰-۹]/g,d=>\"۰۱۲۳۴۵۶۷۸۹\".indexOf(d)).replace(/[٠-٩]/g,d=>\"٠١٢٣٤٥٦٧٨٩\".indexOf(d)).replace(/[^0-9]/g,\"\"))||0;" + nextDoc133 + "return nextDoc;}\n" +
    "function group133(current,accounts){" + group133 + "return sourceCategoryAccount&&sourceCategoryAccount.group;}\n" +
    "function refund133(current,incomeAccount,value,nextDoc,rawDescription,refundCategoryGroup,formDate){const description=clean(rawDescription),accountName=clean(current&&current.account),relatedDoc=documentNumber(current);" +
    "const selectedDate=()=>formDate||\"\",nowDate=()=>\"۱۴۰۵/۱۰/۰۲\",nowTime=()=>\"۱۲:۳۴:۵۶\";" + refund133 + "return refund;}\n" +
    "function edit132(oldReceipt,value,accountName,incomeAccount,refundCategoryGroup){" + edit132 + "}return oldReceipt;}\n" +
    "function original132(all,originalNow){" + original132 + "return originalNow;}\n" +
    "return {clean, refundEntries, relatedCorrection, refundedTotal, ensureIncomeAccount, docNum132, nextDoc133, group133, refund133, edit132, original132, documentNumber};")();
}

const ACCOUNTS = [
  { id: 1, group: "bank", code: "11001", name: "بانک ملت", picture: "🏦", parentId: null, active: true },
  { id: 2, group: "cash", code: "11101", name: "صندوق", picture: "💵", parentId: null, active: true },
  { id: 3, group: "expense", code: "501", name: "خوراک", picture: "🍞", parentId: null, active: true },
  { id: 4, group: "expense", code: "50101", name: "نان", picture: "🥖", parentId: 3, active: true },
  { id: 5, group: "expense", code: "502", name: "اجاره", picture: "🏠", parentId: null, active: true },
  { id: 6, group: "income", code: "401", name: "حقوق", picture: "💰", parentId: null, active: true },
  { id: 7, group: "income", code: "402", name: "فروش", picture: "🛒", parentId: null, active: true },
  { id: 8, group: "income", code: "40201", name: "فروش آنلاین", picture: "🌐", parentId: 7, active: true },
  { id: 9, group: "person", code: "13001", name: "علی", picture: "👤", parentId: null, active: true },
  { id: 10, group: "bank", code: "11002", name: "بانک ملی", picture: "🏦", parentId: null, active: true },
];
const acc = (name) => ACCOUNTS.find((a) => a.name === name);
const fmt = (n) => (n ? String(n) : "");
const leg = (id, name, amount, description = "") => ({ id, account: name ? acc(name) : null, amountStr: fmt(amount), description });

/** حالت‌های سند مرکب: [env] ورودی فرم؛ هر حالت خطاها، تراز و (برای فرم معتبر) رکورد و میانبر را می‌گیرد. */
function compoundCases() {
  const base = { a: ACCOUNTS, W: "", f: null, ne: "", Ee: "", Pe: "", Ae: "", ee: "1405/10/01", R: false, oe: "", b: 42 };
  return [
    ["expense-balanced", { ...base, k: "expense", Ie: [leg("src-1", "بانک ملت", 600000), leg("src-2", "صندوق", 400000, "  نقد ")], Re: [leg("dst-1", "اجاره", 700000), leg("dst-2", "نان", 300000)] }],
    ["expense-unbalanced", { ...base, k: "expense", Ie: [leg("src-1", "بانک ملت", 600000)], Re: [leg("dst-1", "اجاره", 700000)] }],
    ["expense-empty", { ...base, k: "expense", Ie: [leg("src-1", null, 0)], Re: [leg("dst-1", null, 0)] }],
    ["expense-missing-amount", { ...base, k: "expense", Ie: [leg("src-1", "بانک ملت", 0)], Re: [leg("dst-1", "اجاره", 500)] }],
    ["expense-general", { ...base, k: "expense", Ie: [leg("src-1", "بانک ملت", 1000)], Re: [leg("dst-1", "خوراک", 1000)] }],
    ["income-general", { ...base, k: "income", Ie: [leg("src-1", "فروش", 2000)], Re: [leg("dst-1", "بانک ملی", 2000)] }],
    ["income-balanced", { ...base, k: "income", W: " تسویه دو فاکتور ", ne: "بازسازی", Ee: "مادر", Ie: [leg("src-1", "حقوق", 5000000), leg("src-9", "فروش آنلاین", 250000)], Re: [leg("dst-1", "بانک ملی", 5250000)], R: true, oe: "" }],
    ["income-shortcut-named", { ...base, k: "income", Ie: [leg("src-1", "حقوق", 10)], Re: [leg("dst-1", "صندوق", 10)], R: true, oe: " حقوق ماهانه " }],
    ["expense-attachment-no-date", { ...base, k: "expense", ee: "", Pe: "data:image/png;base64,iVBORw0KGgo=", Ae: "fish.png", Ie: [leg("src-1", "صندوق", 99)], Re: [leg("dst-1", "علی", 99)] }],
    ["edit-compound", { ...base, k: "expense", f: { id: 77, documentNumber: 12, time: "08:00:00" }, Ie: [leg("src-1", "بانک ملت", 5)], Re: [leg("dst-1", "اجاره", 5)] }],
  ].map(([name, env]) => ({ name, env }));
}

function simpleCases() {
  const base = { ee: "1405/10/01", W: "", ft: 120000, Tt: 0, de: false, _: "normal", ne: "", Ee: "", Pe: "", Ae: "", R: false, oe: "", f: null, b: 7 };
  return [
    ["expense-project", { ...base, k: "expense", I: acc("نان"), E: acc("صندوق"), ne: "بازسازی", Ee: "پدر", Pe: "data:image/jpeg;base64,/9j/4AAQ", Ae: "a.jpg", R: true, oe: "" }],
    ["income-label-only", { ...base, k: "income", I: acc("حقوق"), E: acc("بانک ملت"), Ae: "legacy-note.pdf", R: true, oe: " حقوق " , W: " بابت آذر " }],
    ["transfer-fee", { ...base, k: "transfer", I: acc("بانک ملت"), E: acc("صندوق"), de: true, Tt: 3000, R: true }],
  ].map(([name, env]) => ({ name, env }));
}

/** اسناد قالب `Te`. */
function templateOriginals() {
  return [
    { id: 1, documentNumber: 5, title: "خرید نان", category: "نان", amount: 250000, date: "1405/09/01", time: "10:00:00", type: "expense", method: "normal", account: "صندوق", project: "بازسازی", familyMember: "پدر", feeAmount: 1000, feeAccount: "هزینه کارمزد و بهره" },
    { id: 2, documentNumber: 6, title: "حقوق آذر", category: "حقوق", amount: 9000000, date: "1405/09/02", type: "income", method: "normal", account: "بانک ملت" },
    { id: 3, title: "انتقال به صندوق", category: "انتقال", amount: 500000, date: "1405/09/03", type: "transfer", method: "normal", account: "بانک ملت", destinationAccount: "صندوق", feeAmount: 2000 },
    { id: 4, documentNumber: "۱۲", title: "پرداخت مرکب", category: "پرداخت مرکب", amount: 1000, type: "expense", account: "بانک ملت + صندوق", destinationAccount: "اجاره", isCompound: true,
      compoundSources: [{ id: "src-1", account: "بانک ملت", amount: 600 }, { id: "src-2", account: "صندوق", amount: 400 }], compoundDestinations: [{ id: "dst-1", account: "اجاره", amount: 1000 }] },
  ];
}

/** اسناد ساختگی برگشت وجه: پرداخت اصلی، رسیدهای جزئی، سند اصلاحی، اسناد بی‌شماره با شناسهٔ زمانی (B63). */
function refundDocuments() {
  return [
    { id: 1766300000000, title: "بی‌شماره زمانی", type: "expense", amount: 10, account: "صندوق", category: "نان" },
    { id: 900, documentNumber: 9, title: "اجاره آذر", category: "اجاره", amount: 1000000, type: "expense", method: "normal", account: " بانک  ملت ", project: "خانه" },
    { id: 901, documentNumber: 10, title: "برگشت وجه از سند #9: اجاره آذر", category: "برگشت وجه", categoryAccountId: 77, amount: 300000, type: "income", method: "normal", account: "بانک ملت", isReversal: true, isRefundReceipt: true, refundOfDocNumber: 9, reversalOfDocNumber: 9 },
    { id: 902, documentNumber: "۱۱", title: "سند دوم", category: "نان", categoryAccountId: 4, amount: 50000, type: "expense", method: "normal", account: "صندوق" },
    { id: 903, documentNumber: 12, title: "اصلاحیه", category: "نان", amount: 50000, type: "income", account: "صندوق", isReversal: true, reversalOfDocNumber: "۱۱" },
    { id: 5000000, title: "شناسهٔ کوچک", type: "income", amount: 1, account: "صندوق" },
    { id: 904, documentNumber: 13, title: "چک", category: "اجاره", amount: 70, type: "expense", method: "check", account: "اسناد پرداختنی" },
  ];
}

function normalizeLegIds(record) {
  if (!record) return record;
  const out = JSON.parse(JSON.stringify(record));
  for (const key of ["compoundSources", "compoundDestinations"]) {
    if (Array.isArray(out[key])) out[key] = out[key].map((l) => ({ ...l, id: String(l.id).replace(/^(src|dst)-.*$/, "$1-*") }));
  }
  return out;
}

function buildFixtures() {
  const form = loadForm();
  const refund = loadRefund();
  const compound = compoundCases().map(({ name, env }) => {
    const out = form.compoundForm(env);
    return {
      name,
      type: env.k,
      description: env.W,
      project: env.ne,
      familyMember: env.Ee,
      attachment: env.Pe,
      date: env.ee,
      shortcut: env.R ? env.oe : null,
      editing: env.f,
      documentNumber: env.b,
      sources: env.Ie.map((l) => ({ id: l.id, account: l.account && l.account.name, amount: Number(l.amountStr || 0), description: l.description })),
      destinations: env.Re.map((l) => ({ id: l.id, account: l.account && l.account.name, amount: Number(l.amountStr || 0), description: l.description })),
      errors: out.nt.map((e) => ({ field: e.field, message: e.message })),
      sums: out.sums,
      record: out.record ? JSON.parse(JSON.stringify(out.record)) : null,
      shortcutRecord: out.shortcut ? JSON.parse(JSON.stringify(out.shortcut)) : null,
    };
  });
  const simple = simpleCases().map(({ name, env }) => {
    const out = form.simpleRecord(env);
    return {
      name,
      type: env.k,
      party: env.I && env.I.name,
      wallet: env.E && env.E.name,
      amount: env.ft,
      fee: env.de ? env.Tt : 0,
      description: env.W,
      project: env.ne,
      familyMember: env.Ee,
      attachment: env.Pe || env.Ae,
      date: env.ee,
      shortcut: env.R ? env.oe : null,
      documentNumber: env.b,
      record: JSON.parse(JSON.stringify(out.record)),
      shortcutRecord: out.shortcut ? JSON.parse(JSON.stringify(out.shortcut)) : null,
    };
  });
  const templates = templateOriginals().map((original) => ({ original, template: normalizeLegIds(form.template(original, 31)) }));
  const docs = refundDocuments();
  const byId = (id) => docs.find((d) => d.id === id);
  const original = byId(900);
  const second = byId(902);
  const ensured = refund.ensureIncomeAccount(ACCOUNTS);
  const withRefund = ACCOUNTS.concat({ id: 77, group: "income", code: "403", name: " برگشت  وجه", parentId: null });
  const docNumbers = { webView132: refund.docNum132(docs), webView133: refund.nextDoc133(docs), webViewIe: form.nextDoc(docs) };
  const groupOriginal = refund.group133(original, ACCOUNTS);
  const groupSecond = refund.group133(second, ACCOUNTS);
  const receipt = refund.refund133(original, ensured.account, 200000, docNumbers.webView133, "  واریز  جزئی ", groupOriginal, "۱۴۰۵/۱۰/۰۱");
  const afterNew = docs.concat(receipt);
  const originalAfterNew = refund.original132(JSON.parse(JSON.stringify(afterNew)), JSON.parse(JSON.stringify(original)));
  const full = refund.refund133(original, ensured.account, 700000, docNumbers.webView133, "", groupOriginal, "");
  const originalAfterFull = refund.original132(docs.concat(full), JSON.parse(JSON.stringify(original)));
  const edited = refund.edit132(JSON.parse(JSON.stringify(byId(901))), 450000, "بانک ملت", ensured.account, groupOriginal);
  const items = docs.map((d) => ({
    ...d,
    refundEntries: refund.refundEntries(docs, d).map((r) => r.id),
    relatedCorrection: refund.relatedCorrection(docs, d),
    refundedTotal: refund.refundedTotal(docs, d),
    refundedTotalExcept901: refund.refundedTotal(docs, d, 901),
  }));
  const ids = ["att", "data:image/png;base64,iVBORw0KGgo=", "x".repeat(70000), "تصویر ۱۲۳", ""].map((v) => ({ value: v.length > 100 ? `x*${v.length}` : v, id: form.computeAttachmentId(v) }));
  return {
    accounts: ACCOUNTS,
    money: [0, 7, 1000, 1234567, 99999999].map((n) => ({ value: n, text: form.Ze(n) })),
    compound,
    simple,
    templates,
    refund: {
      documents: items,
      ensureNew: { ...ensured.account, id: "*" },
      ensureExisting: refund.ensureIncomeAccount(withRefund).account,
      ensureTaken: { ...refund.ensureIncomeAccount(ACCOUNTS.concat({ id: 98, group: "income", code: "403", name: "سود", parentId: 6 }, { id: 99, group: "income", code: "404", name: "اجاره دریافتی", parentId: 6 })).account, id: "*" },
      docNumbers,
      groupOriginal: groupOriginal === undefined ? null : groupOriginal,
      groupSecond: groupSecond === undefined ? null : groupSecond,
      receipt: { ...receipt, id: "*", categoryAccountId: "*" },
      originalAfterPartial: { refundAmount: originalAfterNew.refundAmount, refundStatus: originalAfterNew.refundStatus, reversedByDocNumber: originalAfterNew.reversedByDocNumber === undefined ? null : originalAfterNew.reversedByDocNumber },
      originalAfterFull: { refundAmount: originalAfterFull.refundAmount, refundStatus: originalAfterFull.refundStatus, reversedByDocNumber: originalAfterFull.reversedByDocNumber === undefined ? null : originalAfterFull.reversedByDocNumber },
      edited: { ...edited, categoryAccountId: "*" },
    },
    attachmentIds: ids,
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

module.exports = { OUTPUT, buildFixtures, serialize };
