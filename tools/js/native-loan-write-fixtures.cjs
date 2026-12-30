/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «وام‌ها و تسهیلات» / «خرید و اقساط» (فاز C، برش C-5).
 *
 * کد واقعی بی‌تغییر اجرا می‌شود: کنش‌های صفحهٔ `Sq` در `067-inline.js` (`$t` باز کردن پنجرهٔ پرداخت، `Xt` «تایید و ثبت پرداخت قسط»،
 * `Lt` «تایید لغو پرداخت»، `zt` «تایید دریافت و واریز به حساب»، `Et` «حذف کامل»)، لایهٔ `wrapPaymentJsx` همان فایل (`onAddTransaction`
 * سند وام: شمارهٔ سند `max + 1`، عنوان = شرح، «شرح / توضیحات» و پیوست پرداخت) و `hasLinkedTransactions` اسکریپت 194 (قفل ویرایش/حذف).
 * متن هر تابع از فایل جدا و با متغیرهای ساختگی (state صفحه، `__hesabnoNextId` قطعی، `Rt` ثابت، `Fe` App با بررسی سال مالی) اجرا
 * می‌شود؛ آزمون JVM (`LoanWriteRulesTest`) باید عیناً همان آرایه‌ها را بدهد. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-loan-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-loan-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const LOCK = path.join(root, "webview-reference/assets/src/scripts/194-hesabno-loan-linked-transaction-actions.js");
const OUTPUT = path.join(root, "app/src/test/resources/loans/js-loan-write-fixtures.json");

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const sq = text.indexOf("Sq=({initialTab");
  const actions = between(text, "tt=(we,Ge)=>{U(null)", ",Kt=we=>{switch", sq);
  const te = between(text, ",te=t=>{if(t==null)", ",St=t=>").substring(1);
  const wrap = text.indexOf("var wrapPaymentJsx");
  const next = between(text, "var nextDocumentNumber = existingTransactions.reduce", "props = Object.assign({}, props,", wrap);
  const addStart = "onAddTransaction: function (transaction) {";
  const addEnd = "return addLoanTransaction(normalizedTransaction);";
  const addBody = between(text, addStart, addEnd, wrap).substring(addStart.length) + addEnd;
  const lock = fs.readFileSync(LOCK, "utf8");
  const linked = between(lock, "var hasLinkedTransactions = function (loan) {", "var findLoanForActionButton");
  const editText = between(lock, 'window.alert("این وام یا خرید اقساطی تراکنش ثبت‌شده دارد و تا', '");').substring('window.alert("'.length);
  const deleteText = between(lock, 'window.alert("این وام یا خرید اقساطی تراکنش ثبت‌شده دارد و قابل حذف', '");').substring('window.alert("'.length);
  const params = ["U", "z", "P", "S", "pe", "n", "o", "u", "V", "Z", "ke", "Rt", "xe", "ae", "a", "c", "H", "ne", "Ee", "s", "te", "ee",
    "updateTransactions", "C", "W", "re", "Q", "ce"];
  // eslint-disable-next-line no-new-func
  const makeActions = new Function(...params, `let tt,it,yt,gt,Et,$t,Xt,Lt,zt;${actions};return {yt,gt,Et,$t,Xt,Lt,zt};`);
  // eslint-disable-next-line no-new-func
  const makeTe = new Function(`const ${te};return te;`);
  // eslint-disable-next-line no-new-func
  const makeAdd = new Function("existingTransactions", "paymentDraft", "addLoanTransaction", "window",
    `${next}return function (transaction) {${addBody}};`);
  // eslint-disable-next-line no-new-func
  const makeLinked = new Function("readArray", `${linked}return hasLinkedTransactions;`);
  return { makeActions, te: makeTe(), makeAdd, makeLinked, editText, deleteText };
}

const { makeActions, te, makeAdd, makeLinked, editText, deleteText } = load();
const TODAY = "1405/09/19";
const FISCAL_END = "1405/12/29";
const clone = (v) => JSON.parse(JSON.stringify(v === undefined ? null : v));

/** `__hesabnoFiscalDateKey` ساده برای تاریخ‌های fixture (همه `yyyy/MM/dd` لاتین). */
const allowed = (date) => !(String(date || "") > FISCAL_END);

/**
 * صفحهٔ `Sq` با آرایه‌های داده‌شده. [ui] state پنجره‌ها: `ae`/`H`/`ne`/`Ee` (پرداخت)، `ee` (لغو)، `W`/`re`/`Q` (قرعه). [draft]
 * `__hesabnoInstallmentPaymentDraft`. `u` = onAddTransaction لایهٔ `wrapPaymentJsx` روی `Fe` App (`{...L, id: __hesabnoNextId()}`).
 */
function page(data, ui = {}, draft = { description: "", attachment: "", attachmentName: "" }, idStart = 1796977805000) {
  let loans = clone(data.loans);
  let installments = clone(data.installments);
  let transactions = clone(data.transactions || []);
  const toasts = [];
  const closed = [];
  let next = idStart;
  const fe = (L) => {
    if (!allowed(L && L.date)) {
      toasts.push(`تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (${te(FISCAL_END)}) باشد.`);
      return false;
    }
    transactions = [L, ...transactions];
    toasts.push(`سند شماره #${te(L.documentNumber || L.id)} با موفقیت ثبت شد ✓`);
    return undefined;
  };
  const u = makeAdd(transactions, draft, (L) => fe({ ...L, id: next++ }), {});
  const set = (getter, setter) => (fn) => setter(typeof fn === "function" ? fn(getter()) : fn);
  const n = set(() => loans, (v) => { loans = v; });
  const o = set(() => installments, (v) => { installments = v; });
  const noop = () => {};
  const fns = makeActions(noop, noop, noop, noop, () => false, n, o, u, (v) => closed.push(["delete", v]), (v) => closed.push(["pay", v]),
    noop, () => TODAY, noop, ui.ae || null, installments, transactions, ui.H || TODAY, ui.ne || "", ui.Ee !== false, loans, te, ui.ee || null,
    (L) => { transactions = L; }, (v) => closed.push(["cancel", v]), ui.W || null, ui.re || TODAY, ui.Q || "", (v) => closed.push(["lottery", v]));
  return {
    fns,
    result: () => clone({ loans, installments, transactions, toasts, closed }),
  };
}

const loans = [
  { id: 1, type: "bank_loan", name: "وام مسکن", amount: 100000000, totalRepaymentAmount: 120000000, installmentsCount: 3, installmentAmount: 40000000, receiveDate: "1405/01/10", status: "active", createdAt: "1405/01/10" },
  { id: 2, type: "purchase", name: "گوشی موبایل", amount: 50000000, hasDownPayment: true, downPaymentAmount: 10000000, installmentsCount: 2, installmentAmount: 20000000, receiveDate: "1405/06/05", status: "active", custom: "x" },
  { id: 3, type: "lottery", name: "صندوق فامیلی", amount: 60000000, installmentsCount: 2, installmentAmount: 30000000, receiveDate: "1405/04/01", isLotteryReceived: false, lotteryRoundNote: "دور سوم", status: "active" },
  { id: "4", type: "other_installment", name: "بیمه خودرو", amount: 12000000, installmentsCount: 2, installmentAmount: 6000000, receiveDate: "1404/12/01", status: "completed" },
  { id: 5, type: "personal", name: "وام", amount: 10000000, installmentsCount: 1, installmentAmount: 10000000, receiveDate: "1405/09/01", status: "active" },
];
const inst = (id, loanId, name, type, n, total, amount, due, status, extra = {}) =>
  ({ id, loanId, loanName: name, loanType: type, installmentNumber: n, totalInstallments: total, amount, dueDate: due, status, ...extra });
const installments = [
  inst(101, 1, "وام مسکن", "bank_loan", 1, 3, 40000000, "1405/02/10", "paid", { paidDate: "1405/02/08", paidFromAccount: "بانک ملی" }),
  inst(102, 1, "وام مسکن", "bank_loan", 2, 3, 40000000, "1405/03/10", "pending"),
  inst(103, 1, "وام مسکن", "bank_loan", 3, 3, 40000000, "1405/04/10", "pending", { notes: "یادداشت قسط" }),
  inst(201, 2, "گوشی موبایل", "purchase", 1, 2, 20000000, "1405/07/05", "paid", { paidDate: "1405/07/05", paidFromAccount: "صندوق", transactionId: 9002 }),
  inst(202, 2, "گوشی موبایل", "purchase", 2, 2, 20000000, "1405/08/05", "pending"),
  inst(301, 3, "صندوق فامیلی", "lottery", 1, 2, 30000000, "1405/05/01", "pending"),
  inst(302, 3, "صندوق فامیلی", "lottery", 2, 2, 30000000, "1405/06/01", "pending"),
  inst(401, "4", "بیمه خودرو", "other_installment", 1, 2, 6000000, "1405/01/01", "paid", { paidDate: "1405/01/01", paidFromAccount: "صندوق" }),
  inst(402, "4", "بیمه خودرو", "other_installment", 2, 2, 6000000, "1405/02/01", "paid", { paidDate: "1405/02/01", paidFromAccount: "صندوق" }),
  inst(501, 5, "وام", "personal", 1, 1, 10000000, "1405/10/01", "pending"),
];
const transactions = [
  { id: 1796000000001, documentNumber: 12, amount: 5000, type: "expense", account: "صندوق", category: "خوراک", date: "1405/09/01", title: "نان" },
  { id: 1796000000002, documentNumber: 1796000000002, amount: 7000, type: "income", account: "صندوق", category: "حقوق", date: "1405/09/02" },
  { id: 1796000000003, documentNumber: "15", amount: 40000000, type: "expense", account: "بانک ملی", category: "پرداخت قسط وام", date: "1405/02/08",
    description: "پرداخت قسط ۱ از ۳ وام مسکن", title: "پرداخت قسط ۱ از ۳ وام مسکن", isLoanTransaction: true, loanId: 1, installmentId: 101 },
  { id: 9002, documentNumber: 3, amount: 20000000, type: "expense", account: "صندوق", category: "قسط خرید کالا و خدمات", date: "1405/07/05", isLoanTransaction: true, loanId: 2, installmentId: "201" },
  { id: 9003, documentNumber: 4, amount: 20000000, type: "income", account: "صندوق", category: "x", date: "1405/07/05", loanId: 2, installmentId: 201 },
  { id: 9004, documentNumber: "abc", amount: 1, type: "expense", account: "صندوق", category: "خوراک", date: "1405/07/06" },
];
const data = { loans, installments, transactions };
const at = (id) => installments.find((x) => x.id === id);
const loanAt = (id) => loans.find((x) => x.id === id);

/** پرداخت: `$t(row)` سپس (پس از ویرایش state پنجره) `Xt`. */
function pay(name, dataset, row, ui, draft) {
  const p = page(dataset, { ae: row, ...ui }, draft);
  p.fns.Xt();
  return { name, kind: "pay", input: dataset === data ? null : dataset, installmentId: row.id, date: ui.H || TODAY, account: ui.ne || "", draft: draft || null, ...p.result() };
}

const pays = [
  pay("bank-loan-first-pending", data, at(102), { H: "1405/09/10", ne: "بانک ملی" }),
  pay("bank-loan-last-completes", { ...data, installments: installments.map((x) => (x.id === 102 ? { ...x, status: "paid", paidDate: "1405/03/09", paidFromAccount: "بانک ملی" } : x)) },
    { ...at(103) }, { H: "1405/09/19", ne: "صندوق" }),
  pay("purchase-category-and-draft", data, at(202), { H: "1405/08/05", ne: "صندوق" }, { description: "  پرداخت با کارت  ", attachment: "attref:abc", attachmentName: "fish.jpg" }),
  pay("lottery-category", data, at(301), { H: "1405/05/01", ne: "بانک ملی" }),
  pay("no-account-no-document", data, at(302), { H: "1405/06/01", ne: "" }),
  pay("personal-only-installment-completes", data, at(501), { H: "1405/09/18", ne: "بانک ملت" }),
  pay("guard-linked-expense", { ...data, transactions: [...transactions, { id: 9100, type: "expense", amount: 1, loanId: "1", installmentId: "102", date: "1405/09/01" }] },
    at(102), { H: "1405/09/10", ne: "بانک ملی" }),
  pay("guard-paid-same-id-text", { ...data, installments: [...installments, inst("102", 9, "x", "bank_loan", 1, 1, 1, "1405/01/01", "paid")] },
    at(102), { H: "1405/09/10", ne: "بانک ملی" }),
  pay("fiscal-refused-document", data, at(102), { H: "1406/01/05", ne: "بانک ملی" }),
  pay("whitespace-draft-ignored", data, at(102), { H: "1405/09/10", ne: "بانک ملی" }, { description: "   ", attachment: "", attachmentName: "" }),
];

function cancel(name, dataset, row) {
  const p = page(dataset, { ee: { instId: row.id, loanId: row.loanId, instNumber: row.installmentNumber } });
  p.fns.Lt();
  return { name, kind: "cancel", installmentId: row.id, ...p.result() };
}
const cancels = [
  cancel("bank-loan-paid-with-document", data, at(101)),
  cancel("purchase-string-ids-and-income-kept", data, at(201)),
  cancel("completed-loan-back-to-active", data, at(402)),
];

function lottery(name, dataset, loan, ui) {
  const p = page(dataset, { W: loan, ...ui });
  p.fns.zt();
  return { name, kind: "lottery", loanId: loan.id, date: ui.re || TODAY, account: ui.Q || "", ...p.result() };
}
const lotteries = [
  lottery("received-with-account", data, loanAt(3), { re: "1405/09/15", Q: "بانک ملی" }),
  lottery("received-without-account", data, loanAt(3), { re: "1405/09/15", Q: "" }),
  lottery("fiscal-refused-document", data, loanAt(3), { re: "1406/02/01", Q: "بانک ملی" }),
];

function remove(name, dataset, loan) {
  const p = page(dataset);
  p.fns.Et(loan.id);
  return { name, kind: "delete", loanId: loan.id, ...p.result() };
}
const deletes = [
  remove("personal-loan", data, loanAt(5)),
  remove("string-id-purchase", data, loanAt("4")),
];

const linkedOf = (dataset) => {
  const store = { "hesabno:installments": JSON.stringify(dataset.installments), "hesabno:transactions": JSON.stringify(dataset.transactions) };
  return makeLinked((key) => JSON.parse(store[key] || "[]"));
};
const locks = [
  ["by-loan-id", data, loanAt(1)],
  ["by-installment-id", { ...data, transactions: [{ id: 7, type: "expense", amount: 1, installmentId: "102" }] }, loanAt(1)],
  ["by-transaction-id", { ...data, transactions: [{ id: 9002, type: "expense", amount: 1 }] }, loanAt(2)],
  ["string-loan-id", { ...data, transactions: [{ id: 1, loanId: 4, type: "expense", amount: 1 }] }, loanAt("4")],
  ["none", data, loanAt(5)],
  ["none-only-other-loans", { ...data, transactions: [{ id: 1, loanId: 9, installmentId: 999 }] }, loanAt(3)],
].map(([name, dataset, loan]) => ({ name, loanId: loan.id, installments: dataset.installments, transactions: dataset.transactions, locked: linkedOf(dataset)(loan) }));

const output = JSON.stringify({
  source: "webview-reference/assets/src/scripts/067-inline.js (Sq $t/Xt/Lt/zt/Et, wrapPaymentJsx onAddTransaction) + 194 hasLinkedTransactions",
  today: TODAY,
  fiscalEnd: FISCAL_END,
  idStart: 1796977805000,
  lockMessages: { edit: editText, delete: deleteText },
  data,
  pays,
  cancels,
  lotteries,
  deletes,
  locks,
}, null, 2) + "\n";

if (process.argv.includes("--write")) {
  fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
  fs.writeFileSync(OUTPUT, output);
  console.log(`wrote ${path.relative(root, OUTPUT)}`);
} else {
  process.stdout.write(output);
}

module.exports = { output: () => output, OUTPUT };
