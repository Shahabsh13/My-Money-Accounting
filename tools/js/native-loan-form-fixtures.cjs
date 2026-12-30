/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای فرم افزودن/ویرایش وام یا خرید اقساطی (فاز C، برش C-5b).
 *
 * کد واقعی بی‌تغییر اجرا می‌شود: کامپوننت فرم `_q` در `067-inline.js` (مقداردهی اولیهٔ `useEffect` برای «ثبت وام جدید» / «ثبت قسط
 * جدید» و ویرایش، `useEffect` قسط خودکار، `useMemo`های مبلغ/تعداد/پیش‌پرداخت/کارمزد/کل بازپرداخت، دستگیره‌های ورودی‌ها و کلیدها و
 * ارسال `we` با پیام‌های خطا و حلقه‌های نامعتبر) با یک اجراکنندهٔ کوچک React (useState/useMemo/useEffect) و JSX ساختگی که درخت را نگه
 * می‌دارد؛ «کاربر» روی همان درخت تایپ می‌کند، کلید می‌زند، حساب/تاریخ برمی‌گزیند و فرم را می‌فرستد. ذخیره با کنش‌های واقعی صفحهٔ `Sq`
 * (`yt` وام تازه + اسناد هنگام ذخیره، `gt` ویرایش) و `onAddTransaction` لایهٔ `wrapPaymentJsx` روی `Fe` ساختگی App (با بررسی سال مالی)
 * انجام می‌شود. از اسکریپت‌های وصلهٔ فرم (112/113/114/128/137/193) هیچ‌کدام در WebView امروز روی این فرم اثر رفتاری ندارد (همه عنوان‌های
 * قدیمی «ثبت وام بانکی و تسهیلات» / «ثبت خرید اقساطی کالا و خدمات» را می‌جویند که 067 دیگر نمی‌سازد؛ 193 فقط «الگوهای پرکاربرد سریع»
 * را پنهان می‌کند) ⇒ این‌جا اجرا نمی‌شوند. آزمون JVM (`LoanFormRulesTest`) باید عیناً همان نتیجه را بدهد. فقط دادهٔ ساختگی.
 *
 *   node tools/js/native-loan-form-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-loan-form-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/loans/js-loan-form-fixtures.json");

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

const TODAY = "1405/09/19";
const FISCAL_END = "1405/12/29";
const LOAN_ID = 1796977800000;
const ID_START = 1796977805000;

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const form = between(text, "_q=({open:t", ",__HesabnoLoanPurchaseTabs=").substring("_q=".length);
  const kq = between(text, ",kq=[", "],_q=").substring(",kq=".length) + "]";
  const nq = between(text, ",Nq=[", "],wq=").substring(",Nq=".length) + "]";
  const te = between(text, ",te=t=>{if(t==null)", ",St=t=>").substring(1);
  const st = between(text, ",St=t=>t==null", ",uk=()=>").substring(1);
  const ot = between(text, ",Ot=t=>{if(t==null)", ",Zn=()=>").substring(1);
  const lr = between(text, ",lr=(t,s)=>{if(!t)return Rt();", ",Ma=(t,s)=>").substring(1);
  const rn = between(text, ",rn=(t,s)=>s>=1", ",x9=(t,s,n)=>").substring(1);
  const f9 = between(text, ",f9=t=>{const s=[-61", ",rn=(t,s)=>").substring(1);
  const sq = text.indexOf("Sq=({initialTab");
  const actions = between(text, "tt=(we,Ge)=>{U(null)", ",Kt=we=>{switch", sq);
  const wrap = text.indexOf("var wrapPaymentJsx");
  const next = between(text, "var nextDocumentNumber = existingTransactions.reduce", "props = Object.assign({}, props,", wrap);
  const addStart = "onAddTransaction: function (transaction) {";
  const addEnd = "return addLoanTransaction(normalizedTransaction);";
  const addBody = between(text, addStart, addEnd, wrap).substring(addStart.length) + addEnd;
  // eslint-disable-next-line no-new-func
  const helpers = new Function(`const Rt=()=>${JSON.stringify(TODAY)};const uk=()=>"،";const ${te};const ${st};const ${ot};const ${f9};const ${rn};const ${lr};`
    + `return {te,St,Ot,lr,Rt,kq:${kq},Nq:${nq}};`)();
  const params = ["U", "z", "P", "S", "pe", "n", "o", "u", "V", "Z", "ke", "Rt", "xe", "ae", "a", "c", "H", "ne", "Ee", "s", "te", "ee",
    "updateTransactions", "C", "W", "re", "Q", "ce"];
  // eslint-disable-next-line no-new-func
  const makeActions = new Function(...params, `let tt,it,yt,gt,Et,$t,Xt,Lt,zt;${actions};return {yt,gt};`);
  // eslint-disable-next-line no-new-func
  const makeAdd = new Function("existingTransactions", "paymentDraft", "addLoanTransaction", "window",
    `${next}return function (transaction) {${addBody}};`);
  return { form, helpers, makeActions, makeAdd };
}

const { form, helpers, makeActions, makeAdd } = load();
const clone = (v) => JSON.parse(JSON.stringify(v === undefined ? null : v));

// ── اجراکنندهٔ کوچک React ───────────────────────────────────────────────────────────────────────────────────────────
function runtime() {
  const slots = [];
  let index = 0;
  let pending = [];
  let dirty = false;
  const changed = (a, b) => !a || a.length !== b.length || a.some((d, k) => !Object.is(d, b[k]));
  const M = {
    useState(init) {
      const i = index++;
      if (!(i in slots)) slots[i] = { value: typeof init === "function" ? init() : init };
      const slot = slots[i];
      return [slot.value, (v) => {
        const nextValue = typeof v === "function" ? v(slot.value) : v;
        if (!Object.is(nextValue, slot.value)) { slot.value = nextValue; dirty = true; }
      }];
    },
    useMemo(fn, deps) {
      const i = index++;
      const slot = slots[i];
      if (!slot || changed(slot.deps, deps)) slots[i] = { deps, value: fn() };
      return slots[i].value;
    },
    useEffect(fn, deps) {
      const i = index++;
      const slot = slots[i];
      if (!slot || changed(slot.deps, deps)) {
        slots[i] = { deps };
        pending.push(fn);
      }
    },
  };
  return {
    M,
    render(component, props) {
      let tree = null;
      for (let pass = 0; pass < 60; pass += 1) {
        index = 0;
        pending = [];
        dirty = false;
        tree = component(props);
        const effects = pending;
        effects.forEach((fn) => fn());
        if (!dirty) return tree;
      }
      throw new Error("render loop");
    },
  };
}

const named = new Map();
const stub = (name) => {
  if (!named.has(name)) {
    const fn = function () { return null; };
    Object.defineProperty(fn, "name", { value: name });
    named.set(name, fn);
  }
  return named.get(name);
};
const jsx = (type, props) => ({ type, props: props || {} });
const E = { jsx, jsxs: jsx, Fragment: stub("Fragment") };

function makeForm(env) {
  const provided = {
    M: env.M, e: E, St: helpers.St, Ot: helpers.Ot, te: helpers.te, lr: helpers.lr, Rt: helpers.Rt, kq: helpers.kq, Nq: helpers.Nq,
    Kr: () => "ریال", Ze: (v) => v, __safeGet: (k) => env.stored[k] ?? null, document: env.document,
  };
  const scope = new Proxy({}, {
    has: (t, key) => typeof key === "string" && (key in provided || !(key in globalThis)),
    get: (t, key) => (key in provided ? provided[key] : stub(key)),
  });
  // eslint-disable-next-line no-new-func
  return new Function("scope", `with (scope) { return (${form}); }`)(scope);
}

// ── درخت ───────────────────────────────────────────────────────────────────────────────────────────────────────────
function walk(node, visit) {
  if (node == null || node === false || node === true) return;
  if (Array.isArray(node)) { node.forEach((n) => walk(n, visit)); return; }
  if (typeof node !== "object") return;
  visit(node);
  walk(node.props.children, visit);
}
function nodes(tree) { const out = []; walk(tree, (n) => out.push(n)); return out; }
function textOf(node) {
  if (node == null || node === false || node === true) return "";
  if (Array.isArray(node)) return node.map(textOf).join("");
  if (typeof node !== "object") return String(node);
  return textOf(node.props.children);
}
const typeName = (n) => (typeof n.type === "string" ? n.type : n.type && n.type.name);

/**
 * فرم باز: [setup] props `_q` و داده. «کاربر» با [act] روی درخت کار می‌کند؛ هر کنش یک گام قابل بازپخش در Kotlin است.
 */
function session(setup) {
  const env = runtime();
  let loans = clone(setup.loans);
  let installments = clone(setup.installments);
  let transactions = clone(setup.transactions || []);
  const toasts = [];
  let closed = 0;
  let next = ID_START;
  let tree = null;
  env.stored = setup.stored || {};
  env.document = { querySelector: () => {
    const input = nodes(tree).find((n) => n.type === "input" && String(n.props.placeholder || "").includes("۱۲"));
    return input ? { value: input.props.value } : null;
  } };
  const component = makeForm(env);
  const fe = (L) => {
    if (String(L && L.date || "") > FISCAL_END) {
      toasts.push(`تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (${helpers.te(FISCAL_END)}) باشد.`);
      return false;
    }
    transactions = [L, ...transactions];
    toasts.push(`سند شماره #${helpers.te(L.documentNumber || L.id)} با موفقیت ثبت شد ✓`);
    return undefined;
  };
  const u = makeAdd(transactions, { description: "", attachment: "", attachmentName: "" }, (L) => fe({ ...L, id: next++ }), {});
  const set = (getter, setter) => (fn) => setter(typeof fn === "function" ? fn(getter()) : fn);
  const noop = () => {};
  const page = makeActions(noop, noop, noop, noop, () => false, set(() => loans, (v) => { loans = v; }),
    set(() => installments, (v) => { installments = v; }), u, noop, noop, noop, helpers.Rt, noop, null, installments, transactions, TODAY, "",
    true, loans, helpers.te, null, noop, noop, null, TODAY, "", noop);
  const editing = setup.editIndex == null ? null : loans[setup.editIndex];
  const props = {
    open: false, onClose: () => { closed += 1; }, accounts: setup.accounts || [], editingLoan: editing, existingInstallments: installments,
    targetDomain: setup.domain || "loans", initialType: setup.initialType, onSaveLoan: page.yt, onUpdateLoan: page.gt,
  };
  const rerender = () => { tree = env.render(component, props); };
  // Mounted closed first like in `Sq` (the page always renders `_q`; its account-default effect runs before the first open).
  props.open = false;
  rerender();
  props.open = true;
  rerender();
  const all = () => nodes(tree);
  const input = (ph) => {
    const n = all().find((x) => x.type === "input" && String(x.props.placeholder || "").includes(ph));
    if (!n) throw new Error(`no input ${ph}`);
    return n;
  };
  const toggleBox = (label) => {
    const n = all().filter((x) => x.type === "div" && typeof x.props.onClick === "function" && textOf(x).includes(label)).pop();
    if (!n) throw new Error(`no toggle ${label}`);
    return n;
  };
  const PLACEHOLDER = {
    name: "مثلاً", principal: "مثلاً ۵۰,۰۰۰,۰۰۰", count: "مثلاً ۱۲", installment: null, down: "مثلاً ۳,۰۰۰,۰۰۰", fee: "مثلاً ۲,۰۰۰,۰۰۰",
    seller: "مثلاً دیجی‌کالا، اسنپ‌پی", sellerOther: "مثلاً دانشگاه تهران", note: "مثلاً نوبت سوم", description: "مثلاً ضامن",
  };
  const TOGGLE = {
    spent: "مبلغ وام قبلاً خرج شده است", down: "این خرید دارای پیش‌پرداخت نقدی اولیه است", fee: "بانک در ابتدا کارمزد یا حق‌العمل کسر کرده است",
    lottery: "کل مبلغ قرعه‌کشی تا کنون دریافت شده است",
  };
  const PICKER = {
    down: "انتخاب حساب کسر پیش‌پرداخت", lottery: "انتخاب حساب واریز وجه قرعه‌کشی", destination: "انتخاب حساب واریز وام", fee: "انتخاب حساب کسر کارمزد اولیه",
  };
  const act = (step) => {
    switch (step.op) {
      case "name": {
        const n = all().find((x) => x.type === "input" && x.props.required && x.props["data-hesabno-amount-keyboard-field"] === "false");
        n.props.onChange({ target: { value: step.value } });
        break;
      }
      case "installment": {
        const n = all().find((x) => x.type === "input" && (x.props.placeholder === "مبلغ قسط" || String(x.props.placeholder).startsWith("سهم ماهانه")));
        n.props.onChange({ target: { value: step.value } });
        break;
      }
      case "seller": {
        const n = all().find((x) => x.type === "input" && (String(x.props.placeholder).startsWith(PLACEHOLDER.seller) || String(x.props.placeholder).startsWith(PLACEHOLDER.sellerOther)));
        n.props.onChange({ target: { value: step.value } });
        break;
      }
      case "principal": case "count": case "down": case "fee": case "note": case "description":
        input(PLACEHOLDER[step.op]).props.onChange({ target: { value: step.value } });
        break;
      case "toggle":
        toggleBox(TOGGLE[step.what]).props.onClick();
        break;
      case "spentConfirm": {
        const n = all().find((x) => x.type === "button" && textOf(x) === "متوجه شدم، تایید");
        if (!n) throw new Error("no spent dialog");
        n.props.onClick();
        break;
      }
      case "account": {
        const n = all().find((x) => typeName(x) === "Mr" && x.props.title === PICKER[step.which]);
        n.props.onSelect({ name: step.value });
        break;
      }
      case "date": {
        const pickers = all().filter((x) => typeName(x) === "B0");
        const n = step.which === "firstDue" ? pickers[pickers.length - 1] : step.which === "lottery" ? pickers[1] : pickers[0];
        n.props.onChange(step.value);
        break;
      }
      case "period":
        all().find((x) => x.type === "select").props.onChange({ target: { value: String(step.value) } });
        break;
      case "icon": {
        all().find((x) => x.type === "button" && textOf(x) === "تغییر آیکون").props.onClick();
        rerender();
        const n = all().find((x) => x.type === "button" && Array.isArray(x.props.children) && textOf(x.props.children[0]) === step.value);
        n.props.onClick();
        break;
      }
      case "submit": {
        const realNow = Date.now;
        Date.now = () => LOAN_ID;
        try { all().find((x) => x.type === "form").props.onSubmit({ preventDefault() {} }); } finally { Date.now = realNow; }
        break;
      }
      default: throw new Error(`op ${step.op}`);
    }
    rerender();
  };
  /** آنچه فرم نشان می‌دهد: عنوان، مقدار ورودی‌ها، کلیدها، تاریخ‌ها، پیش‌نمایش و خطا (مبالغ خام، بی قالب). */
  const view = () => {
    const list = all();
    const inputs = list.filter((x) => x.type === "input").map((x) => ({
      placeholder: x.props.placeholder || "", value: x.props.value, invalid: x.props["aria-invalid"] === "true",
    }));
    const error = list.find((x) => typeof x.props.className === "string" && x.props.className.includes("bg-rose-500/15"));
    const preview = list.find((x) => typeof x.props.className === "string" && x.props.className.startsWith("p-3.5 rounded-2xl bg-stone-850 border border-stone-750 space-y-2"));
    const rows = preview ? (Array.isArray(preview.props.children) ? preview.props.children : [preview.props.children])
      .filter((c) => c && typeof c === "object").map((c) => textOf(c)) : [];
    const toggles = {};
    for (const [key, label] of Object.entries(TOGGLE)) {
      const box = list.filter((x) => x.type === "div" && typeof x.props.onClick === "function" && textOf(x).includes(label)).pop();
      if (box) toggles[key] = !String(box.props.className).includes("bg-stone-800/40");
    }
    const accounts = {};
    for (const n of list.filter((x) => typeName(x) === "Oo")) accounts[n.props.label] = n.props.accountName;
    return {
      title: textOf(list.find((x) => x.type === "h2")),
      icon: textOf(list.find((x) => x.type === "span" && String(x.props.className).startsWith("w-10 h-10"))),
      submitLabel: textOf(list.filter((x) => x.type === "button" && typeof x.props.className === "string" && x.props.className.includes("bg-emerald-600")).pop()),
      inputs,
      dates: list.filter((x) => typeName(x) === "B0").map((x) => x.props.value),
      period: list.find((x) => x.type === "select").props.value,
      toggles,
      accounts,
      spentDialog: list.some((x) => x.type === "button" && textOf(x) === "متوجه شدم، تایید"),
      preview: rows,
      error: error ? textOf(error) : null,
    };
  };
  return { act, view, result: () => clone({ loans, installments, transactions, toasts, closed }) };
}

// ── دادهٔ ساختگی ───────────────────────────────────────────────────────────────────────────────────────────────────
const accounts = [
  { id: 101, group: "expense", name: "خوراک" },
  { id: 102, group: "bank", name: "بانک ملی" },
  { id: 103, group: "cash", name: "صندوق" },
  { id: 104, group: "bank", name: "بانک ملت" },
];
const loans = [
  { id: 1, type: "bank_loan", name: "وام مسکن", amount: 100000000, receiveDate: "1405/01/10", icon: "🏠", alreadySpent: false, destinationAccount: "بانک ملی",
    totalRepaymentAmount: 120000000, installmentsCount: 3, installmentAmount: 40000000, firstDueDate: "1405/02/10", periodInterval: 1,
    description: "ضامن: علی", reminder: true, reminderDaysBefore: 3, status: "active", createdAt: "1405/01/10", custom: "x" },
  { id: "7", type: "purchase", name: "گوشی موبایل", amount: 50000000, receiveDate: "1405/06/05", hasDownPayment: true, downPaymentAmount: 10000000,
    downPaymentAccount: "صندوق", downPaymentDate: "1405/06/05", sellerOrProvider: "دیجی‌کالا", installmentsCount: 2, installmentAmount: 20000000,
    totalRepaymentAmount: 40000000, firstDueDate: "1405/07/05", periodInterval: 1, status: "active", alreadySpent: true },
  { id: 3, type: "lottery", name: "صندوق فامیلی", amount: 60000000, installmentsCount: 2, installmentAmount: 30000000, receiveDate: "1405/04/01",
    isLotteryReceived: true, lotteryReceivedDate: "1405/05/01", lotteryReceivedAccount: "بانک ملت", lotteryRoundNote: "دور سوم", firstDueDate: "1405/05/01",
    periodInterval: 1, status: "active", alreadySpent: true },
  { id: "abc", type: "personal", name: "قرض از علی", amount: 10000000, installmentsCount: 2, installmentAmount: 5000000, receiveDate: "1405/08/01",
    firstDueDate: "1405/09/01", periodInterval: 3, status: "active" },
  { id: 5, type: "bank_loan", name: "وام ازدواج", amount: 200000000, receiveDate: "1405/03/01", hasUpfrontFee: true, upfrontFeeAmount: 2000000,
    upfrontFeeAccount: "بانک ملت", destinationAccount: "بانک ملت", installmentsCount: 4, installmentAmount: 50000000, firstDueDate: "1405/04/31",
    periodInterval: 1, status: "active" },
];
const inst = (id, loanId, name, type, n, total, amount, due, status, extra = {}) =>
  ({ id, loanId, loanName: name, loanType: type, installmentNumber: n, totalInstallments: total, amount, dueDate: due, status, ...extra });
const installments = [
  inst(101, 1, "وام مسکن", "bank_loan", 1, 3, 40000000, "1405/02/10", "paid", { paidDate: "1405/02/08", paidFromAccount: "بانک ملی" }),
  inst(102, 1, "وام مسکن", "bank_loan", 2, 3, 40000000, "1405/03/10", "pending", { notes: "یادداشت" }),
  inst(103, 1, "وام مسکن", "bank_loan", 3, 3, 40000000, "1405/04/10", "pending"),
  inst(701, "7", "گوشی موبایل", "purchase", 1, 2, 20000000, "1405/07/05", "paid", { paidDate: "1405/07/05", paidFromAccount: "صندوق" }),
  inst(702, "7", "گوشی موبایل", "purchase", 2, 2, 20000000, "1405/08/05", "pending"),
  inst(301, 3, "صندوق فامیلی", "lottery", 1, 2, 30000000, "1405/05/01", "paid", { paidDate: "1405/05/01", paidFromAccount: "بانک ملی" }),
  inst(302, 3, "صندوق فامیلی", "lottery", 2, 2, 30000000, "1405/06/01", "paid", { paidDate: "1405/06/01", paidFromAccount: "بانک ملی" }),
  inst(901, "abc", "قرض از علی", "personal", 1, 2, 5000000, "1405/09/01", "pending"),
  inst(902, "abc", "قرض از علی", "personal", 2, 2, 5000000, "1405/12/01", "pending"),
  inst(501, 5, "وام ازدواج", "bank_loan", 1, 4, 50000000, "1405/04/31", "pending"),
];
const transactions = [
  { id: 1796000000001, documentNumber: 12, amount: 5000, type: "expense", account: "صندوق", category: "خوراک", date: "1405/09/01", title: "نان" },
  { id: 1796000000002, documentNumber: 1796000000002, amount: 7000, type: "income", account: "صندوق", category: "حقوق", date: "1405/09/02" },
];
const data = { loans, installments, transactions };

/** یک مورد: [setup] + گام‌ها؛ نما پس از باز شدن (prefill) و پس از هر ارسال، و نتیجهٔ نهایی. */
function scenario(name, setup, steps) {
  const s = session({ ...data, accounts, ...setup });
  const opened = s.view();
  const views = [];
  for (const step of steps) {
    s.act(step);
    if (step.op === "submit") views.push(s.view());
  }
  return { name, setup: { domain: setup.domain || "loans", initialType: setup.initialType ?? null, editIndex: setup.editIndex ?? null,
    accounts: setup.accounts ? setup.accounts : null, stored: setup.stored || null }, steps, opened, final: s.view(), submits: views, ...s.result() };
}

const T = (what) => ({ op: "toggle", what });
const scenarios = [
  scenario("new-bank-loan-defaults-only", {}, [{ op: "submit" }]),
  scenario("new-bank-loan-full", { stored: { "hesabno:checkAlertDays": "7" } }, [
    { op: "submit" },
    { op: "name", value: "  وام خرید خودرو " },
    { op: "submit" },
    { op: "principal", value: "120,000,000" },
    { op: "submit" },
    { op: "account", which: "destination", value: "بانک ملی" },
    { op: "installment", value: "۱۱٬۰۰۰٬۰۰۰" },
    T("fee"),
    { op: "submit" },
    { op: "fee", value: "2000000" },
    { op: "account", which: "fee", value: "بانک ملت" },
    { op: "date", which: "receive", value: "1405/09/10" },
    { op: "date", which: "firstDue", value: "1405/10/31" },
    { op: "period", value: 1 },
    { op: "icon", value: "🚗" },
    { op: "description", value: "  ضامن: رضا  " },
    { op: "submit" },
  ]),
  scenario("new-bank-loan-auto-installment-and-count", {}, [
    { op: "name", value: "وام" },
    { op: "principal", value: "100000001" },
    { op: "count", value: "۷" },
    { op: "account", which: "destination", value: "صندوق" },
    { op: "period", value: 3 },
    { op: "date", which: "firstDue", value: "1405/06/31" },
    { op: "submit" },
  ]),
  scenario("new-bank-loan-count-cleared", {}, [
    { op: "name", value: "وام" },
    { op: "principal", value: "5000000" },
    { op: "count", value: "" },
    { op: "account", which: "destination", value: "صندوق" },
    { op: "submit" },
    { op: "count", value: "a0b" },
    { op: "submit" },
  ]),
  scenario("new-bank-loan-spent-dialog", {}, [
    { op: "name", value: "وام قدیمی" },
    { op: "principal", value: "30000000" },
    T("spent"),
    { op: "spentConfirm" },
    { op: "submit" },
  ]),
  scenario("new-bank-loan-spent-off-again", {}, [
    T("spent"), { op: "spentConfirm" }, T("spent"),
    { op: "name", value: "وام" }, { op: "principal", value: "30000000" }, { op: "submit" },
  ]),
  scenario("new-bank-loan-fee-hidden-by-spent", {}, [
    { op: "name", value: "وام" },
    { op: "principal", value: "30000000" },
    { op: "account", which: "destination", value: "بانک ملی" },
    T("fee"),
    { op: "fee", value: "1000000" },
    T("spent"),
    { op: "spentConfirm" },
    { op: "submit" },
  ]),
  scenario("new-bank-loan-fee-empty-hidden-by-spent", {}, [
    { op: "name", value: "وام" }, { op: "principal", value: "30000000" }, T("fee"), T("spent"), { op: "spentConfirm" }, { op: "submit" },
  ]),
  scenario("new-bank-loan-fiscal-refused", {}, [
    { op: "name", value: "وام" }, { op: "principal", value: "30000000" }, { op: "account", which: "destination", value: "بانک ملی" },
    { op: "date", which: "receive", value: "1406/01/05" }, { op: "submit" },
  ]),
  scenario("new-purchase-defaults", { domain: "purchases" }, [{ op: "submit" }, { op: "name", value: "لپ‌تاپ" }, { op: "submit" },
    { op: "principal", value: "60000000" }, { op: "submit" }]),
  scenario("new-purchase-down-payment", { domain: "purchases" }, [
    { op: "name", value: "لپ‌تاپ" },
    { op: "seller", value: " دیجی‌کالا " },
    { op: "principal", value: "60000000" },
    { op: "down", value: "60000000" },
    { op: "submit" },
    { op: "down", value: "12000000" },
    { op: "count", value: "4" },
    { op: "account", which: "down", value: "بانک ملت" },
    { op: "submit" },
  ]),
  scenario("new-purchase-no-down-manual-installment", { domain: "purchases" }, [
    { op: "name", value: "بیمه" },
    T("down"),
    { op: "principal", value: "12000000" },
    { op: "installment", value: "2500000" },
    { op: "submit" },
  ]),
  scenario("new-purchase-down-toggled-empty", { domain: "purchases" }, [
    { op: "name", value: "بیمه" }, { op: "principal", value: "12000000" }, { op: "submit" },
  ]),
  scenario("new-purchase-principal-after-manual-installment", { domain: "purchases" }, [
    { op: "name", value: "مبل" }, T("down"), { op: "installment", value: "1000000" }, { op: "principal", value: "9000000" }, { op: "submit" },
  ]),
  scenario("new-purchase-no-accounts", { domain: "purchases", accounts: [{ id: 1, group: "expense", name: "خوراک" }] }, [
    { op: "name", value: "مبل" }, { op: "principal", value: "9000000" }, { op: "down", value: "1000000" }, { op: "submit" },
  ]),
  scenario("new-initial-type-other-in-loans", { domain: "loans", initialType: "purchase" }, [{ op: "submit" }]),
  scenario("new-initial-type-personal", { domain: "loans", initialType: "personal" }, [
    { op: "name", value: "قرض" }, { op: "principal", value: "6000000" }, { op: "account", which: "destination", value: "صندوق" }, { op: "submit" },
  ]),
  scenario("new-initial-type-org", { domain: "loans", initialType: "org_loan" }, [
    { op: "name", value: "وام اداره" }, { op: "principal", value: "24000000" }, { op: "account", which: "destination", value: "صندوق" }, { op: "submit" },
  ]),
  scenario("new-initial-type-lottery", { domain: "purchases", initialType: "lottery" }, [
    { op: "submit" },
    { op: "name", value: "صندوق دوستان" },
    { op: "submit" },
    { op: "installment", value: "5000000" },
    T("lottery"),
    { op: "account", which: "lottery", value: "بانک ملت" },
    { op: "date", which: "lottery", value: "1405/09/01" },
    { op: "note", value: " نوبت سوم " },
    { op: "submit" },
  ]),
  scenario("new-initial-type-lottery-principal", { domain: "purchases", initialType: "lottery" }, [
    { op: "name", value: "صندوق" }, { op: "principal", value: "60000000" }, { op: "count", value: "8" }, { op: "submit" },
  ]),
  scenario("new-initial-type-other-installment", { domain: "purchases", initialType: "other_installment" }, [
    { op: "submit" }, { op: "name", value: "شهریه" }, { op: "submit" }, { op: "principal", value: "40000000" }, { op: "seller", value: "دانشگاه" },
    { op: "submit" },
  ]),
  scenario("edit-bank-loan-keeps-paid", { editIndex: 0 }, [
    { op: "name", value: "وام مسکن جدید" },
    { op: "count", value: "4" },
    { op: "installment", value: "35000000" },
    { op: "date", which: "firstDue", value: "1405/02/31" },
    { op: "submit" },
  ]),
  scenario("edit-bank-loan-open-only", { editIndex: 0 }, []),
  scenario("edit-bank-loan-submit-unchanged", { editIndex: 0 }, [{ op: "submit" }]),
  scenario("edit-bank-loan-fewer-installments", { editIndex: 0 }, [{ op: "count", value: "1" }, { op: "submit" }]),
  scenario("edit-purchase-string-id", { editIndex: 1 }, [{ op: "principal", value: "52000000" }, { op: "submit" }]),
  scenario("edit-lottery-completed", { editIndex: 2 }, [{ op: "submit" }]),
  scenario("edit-personal-non-numeric-id", { editIndex: 3 }, [{ op: "submit" }, { op: "account", which: "destination", value: "صندوق" }, { op: "submit" }]),
  scenario("edit-fee-loan-spent", { editIndex: 4 }, [T("spent"), { op: "spentConfirm" }, { op: "submit" }]),
];

const output = JSON.stringify({
  source: "webview-reference/assets/src/scripts/067-inline.js (_q add/edit loan form, Sq yt/gt, wrapPaymentJsx onAddTransaction)",
  today: TODAY,
  fiscalEnd: FISCAL_END,
  loanId: LOAN_ID,
  idStart: ID_START,
  icons: helpers.Nq,
  periods: helpers.kq,
  data,
  accounts,
  scenarios,
}, null, 2) + "\n";

if (process.argv.includes("--write")) {
  fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
  fs.writeFileSync(OUTPUT, output);
  console.log(`wrote ${path.relative(root, OUTPUT)}`);
} else {
  process.stdout.write(output);
}

module.exports = { output: () => output, OUTPUT };
