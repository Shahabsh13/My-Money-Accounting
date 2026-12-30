/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای روش «چک صیادی» فرم سند (فاز C، برش C-4b).
 *
 * کد واقعی `067-inline.js` (`Vq`) از متن جدا و اجرا می‌شود (اسکریپت‌ها دست نمی‌خورند؛ فقط دادهٔ ساختگی):
 * - ثابت‌های فرم: `zt`، `Kt` (حساب سیستمی «اسناد دریافتنی/پرداختنی»)، `kt`/`xt`، `ft`، `Tt`، `de` و `Ne`؛
 * - خطاهای `nt` (شاخهٔ غیرمرکب، با `zt`)؛
 * - رکورد `Xs` (شاخهٔ `zt`: `account`/`linkedBank` از وضعیت، شیء `check`)؛
 * - `lr` (دکمه‌های «+۱/۲/۳/۶ ماه» = `lr(Rt(), n)`) با `rn`/`f9` و برچسب وضعیت `$q`.
 * زمان (`__hesabnoNextId`، `lh`، `Rt`) ثابت است. آزمون JVM `CheckFormRulesTest` باید همان نتیجه را بدهد (جز اصلاح فقط Native B85 که
 * آزمون صریح دارد).
 *
 *   node tools/js/native-check-form-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-check-form-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPTS = path.join(root, "webview-reference/assets/src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/transactions/js-check-form-fixtures.json");

function between(text, from, to, includeEnd = false) {
  const start = text.indexOf(from);
  if (start < 0) throw new Error(`not found: ${from.slice(0, 60)}`);
  if (text.indexOf(from, start + 1) >= 0) throw new Error(`ambiguous: ${from.slice(0, 60)}`);
  const end = text.indexOf(to, start + from.length);
  if (end < 0) throw new Error(`end not found: ${to.slice(0, 60)}`);
  return text.substring(start, includeEnd ? end + to.length : end);
}

const NOW = 1766400000000;
const TODAY = "1405/09/16";
const TIME = "11:00:00";

function loadForm() {
  const text = fs.readFileSync(path.join(SCRIPTS, "067-inline.js"), "utf8");
  const st = between(text, "St=t=>t==null?\"\":", ",uk=");
  const f9 = between(text, "f9=t=>{", ",rn=");
  const rn = between(text, "rn=(t,s)=>", ",x9=");
  const lr = between(text, "lr=(t,s)=>{if(!t)return Rt();", ",Ma=");
  const sq = between(text, "$q=t=>{switch(t){", ",Uq=");
  const pq = between(text, "Pq=[{id:\"in_progress\"", ",$q=");
  const consts = between(text, "zt=_===\"check\"&&k!==\"transfer\",", ";!zt||(ze||\"\").trim();");
  const ne = between(text, "const Ne=!I||I.group!==\"expense\"", ",ve=Ie.reduce(").substring("const ".length);
  const ntBody = between(text, "M.useMemo(()=>{const Ve=[];transactionDateOutOfRange", ",[fe,Ie,Re,ve,je,Me,k,ft").substring("M.useMemo(".length);
  let simple = between(text, "const Mt=Se===\"cleared\";let Gt=\"\",es;", ",o()};return e.jsxs(\"main\"");
  simple = simple.replace(";if(f&&m){if(m(Xs)===!1)return}else if(l(Xs)===!1)return;", ";__out.record=Xs;");
  if (!simple.includes("__out.record=Xs")) throw new Error("simple record hook");
  // eslint-disable-next-line no-new-func
  return new Function(
    `const ${st};const Rt=()=>"${TODAY}";const ${f9},${rn},${lr},${pq},${sq};\n` +
    `const __hesabnoNextId=()=>${NOW};const lh=()=>"${TIME}";\n` +
    "function form(env){const {k,_,T,Q,re,I,E,X,Se,ze,Oe,pe,se,a,ee,W,ne,Ee,Pe,Ae,R,oe,f,b}=env;" +
    "const fe=!1,Ie=[],Re=[],ve=0,je=0,Me=0,transactionDateOutOfRange=!1,window={},m=null,l=()=>{},o=()=>{};" +
    "const __out={};const c=x=>{__out.shortcut=x};" +
    `const ${consts};const ${ne};` +
    "__out.zt=zt;__out.Kt=Kt?Kt.name:null;__out.nt=(" + ntBody + ")();const dt=__out.nt.length===0;" +
    "const Ct=f?f.documentNumber||f.id:b||1;const mt=ee&&ee.includes(\"/\")?ee:Rt();if(!dt)return __out;" +
    simple + ";return __out}\n" +
    "return {form, lr, statusLabel: $q, statuses: Pq};")();
}

const BASE_ACCOUNTS = [
  { id: 1, group: "bank", code: "11001", name: "بانک ملت", picture: "🏦", parentId: null, active: true },
  { id: 2, group: "cash", code: "11101", name: "صندوق", picture: "💵", parentId: null, active: true },
  { id: 3, group: "expense", code: "501", name: "خوراک", picture: "🍞", parentId: null, active: true },
  { id: 4, group: "expense", code: "50101", name: "نان", picture: "🥖", parentId: 3, active: true },
  { id: 5, group: "expense", code: "502", name: "اجاره", picture: "🏠", parentId: null, active: true },
  { id: 6, group: "income", code: "401", name: "حقوق", picture: "💰", parentId: null, active: true },
  { id: 9, group: "person", code: "13001", name: "علی", picture: "👤", parentId: null, active: true },
  { id: 10, group: "bank", code: "11002", name: "بانک ملی", picture: "🏦", parentId: null, active: true },
];
const SYSTEM = [
  { id: 22, group: "asset", code: "106", name: "اسناد دریافتنی", picture: "📄", parentId: null, active: true, pinned: false, system: true },
  { id: 23, group: "liability", code: "206", name: "اسناد پرداختنی", picture: "🧾", parentId: null, active: true, pinned: false, system: true },
];
const ACCOUNTS = BASE_ACCOUNTS.concat(SYSTEM);
/** «اسناد پرداختنی» بی `system: true` (حساب کاربر هم‌نام): `Kt` پیدا نمی‌شود. */
const NOT_SYSTEM = BASE_ACCOUNTS.concat({ ...SYSTEM[0] }, { ...SYSTEM[1], system: false });
const acc = (name) => ACCOUNTS.find((a) => a.name === name) || null;

function cases() {
  const base = {
    _: "check", T: "۱۲،۵۰۰،۰۰۰", Q: "", re: false, I: null, E: null, X: null, Se: "in_progress", ze: "", Oe: "", pe: TODAY, se: "",
    a: ACCOUNTS, ee: TODAY, W: "", ne: "", Ee: "", Pe: "", Ae: "", R: false, oe: "", f: null, b: 14,
  };
  return [
    ["expense-valid", { ...base, k: "expense", I: acc("اجاره"), X: acc("بانک ملت"), ze: " 123456 ", Oe: " 1234567890123456 ", pe: "1405/10/16" }],
    ["expense-valid-description", { ...base, k: "expense", I: acc("علی"), X: acc("بانک ملی"), ze: "77", W: "  قسط اول  ", ne: "خانه", Ee: "پدر", R: true, oe: "" }],
    ["expense-no-bank", { ...base, k: "expense", I: acc("اجاره"), ze: "1" }],
    ["expense-empty", { ...base, k: "expense", T: "", pe: "" }],
    ["expense-general", { ...base, k: "expense", I: acc("خوراک"), X: acc("بانک ملت"), ze: "9" }],
    ["expense-blank-number", { ...base, k: "expense", I: acc("اجاره"), X: acc("بانک ملت"), ze: "   " }],
    ["expense-cleared", { ...base, k: "expense", I: acc("اجاره"), X: acc("بانک ملت"), E: acc("صندوق"), Se: "cleared", ze: "55" }],
    ["expense-no-system", { ...base, k: "expense", a: NOT_SYSTEM, I: acc("اجاره"), X: acc("بانک ملت"), ze: "1" }],
    ["expense-fee-on", { ...base, k: "expense", I: acc("اجاره"), X: acc("بانک ملت"), ze: "1", re: true, Q: "۵۰۰" }],
    ["income-valid", { ...base, k: "income", I: acc("علی"), ze: "  8899 ", se: " بانک تجارت شعبه مرکزی ", T: "300000" }],
    ["income-no-issuer-bank", { ...base, k: "income", I: acc("حقوق"), ze: "1", Oe: "   " }],
    ["income-cleared-no-deposit", { ...base, k: "income", I: acc("علی"), ze: "1", Se: "cleared" }],
    ["income-cleared", { ...base, k: "income", I: acc("علی"), E: acc("بانک ملی"), ze: "2", Se: "cleared", se: "ملی" }],
    ["income-bounced", { ...base, k: "income", I: acc("علی"), E: acc("بانک ملی"), ze: "3", Se: "bounced" }],
    ["income-no-due", { ...base, k: "income", I: acc("علی"), ze: "3", pe: "" }],
    ["transfer-check-method", { ...base, k: "transfer", I: acc("بانک ملت"), E: acc("صندوق"), ze: "1" }],
    ["normal-method", { ...base, _: "normal", k: "expense", I: acc("اجاره"), E: acc("صندوق"), ze: "1", X: acc("بانک ملت") }],
    ["edit-check", { ...base, k: "expense", I: acc("اجاره"), X: acc("بانک ملت"), ze: "5", f: { id: 77, documentNumber: 12, time: "08:00:00" } }],
  ].map(([name, env]) => ({ name, env }));
}

function buildFixtures() {
  const form = loadForm();
  const out = cases().map(({ name, env }) => {
    const r = form.form(env);
    return {
      name,
      type: env.k,
      method: env._,
      amountText: env.T,
      feeOn: env.re,
      feeText: env.Q,
      party: env.I && env.I.name,
      wallet: env.E && env.E.name,
      checkBank: env.X && env.X.name,
      status: env.Se,
      number: env.ze,
      sayadiId: env.Oe,
      dueDate: env.pe,
      issuerBank: env.se,
      systemAccounts: env.a === ACCOUNTS,
      date: env.ee,
      description: env.W,
      project: env.ne,
      familyMember: env.Ee,
      shortcut: env.R ? env.oe : null,
      editing: env.f,
      documentNumber: env.b,
      zt: r.zt,
      systemAccount: r.Kt,
      errors: r.nt.map((e) => ({ field: e.field, message: e.message })),
      record: r.record ? JSON.parse(JSON.stringify(r.record)) : null,
      shortcutRecord: r.shortcut ? JSON.parse(JSON.stringify(r.shortcut)) : null,
    };
  });
  const quick = ["1405/09/16", "1405/06/31", "1405/11/30", "1403/12/30", "1405/12/29", "", "bad"].map((d) => ({
    from: d, plus: [1, 2, 3, 6].map((n) => form.lr(d, n)),
  }));
  return {
    today: TODAY,
    accounts: ACCOUNTS,
    accountsWithoutSystem: NOT_SYSTEM,
    statuses: form.statuses,
    statusLabels: ["in_progress", "received", "issued", "in_bank", "cleared", "refunded", "bounced", "", "x"].map((s) => ({ status: s, label: form.statusLabel(s) })),
    quickDue: quick,
    cases: out,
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
