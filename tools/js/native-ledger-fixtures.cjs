/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای مانده، دفترکل و جمع‌های دوره (مرحلهٔ ۴ مهاجرت Native).
 *
 * خروجی از اجرای «کد واقعی» دامنهٔ JS (ledger.js، accounts.js، reports.js، reporting.js) روی چند
 * مجموعه‌دادهٔ ثابت ساخته می‌شود و آزمون JVM (`LedgerJsDifferentialTest`) باید عیناً همان اعداد را بدهد.
 *
 *   node tools/js/native-ledger-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-ledger-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 *
 * عددی که در JS «عدد متناهی» نیست (NaN یا رشتهٔ چسبیده از مبلغ رشته‌ای) با `invalid: true` علامت می‌خورد؛
 * Kotlin در همان حالت پرچم `invalidAmount` را روشن می‌کند (مبلغ غیرعددی در Long جا نمی‌شود).
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const domain = path.join(root, "webview-reference/assets/src/domain");
const ledger = require(path.join(domain, "ledger.js"));
const reports = require(path.join(domain, "reports.js"));
const reporting = require(path.join(domain, "reporting.js"));
const { mulberry32, makeAccounts, makeTransactions, expandAccounts } = require(path.join(root, "tests/helpers/reporting-corpus.cjs"));

const OUTPUT = path.join(root, "app/src/test/resources/ledger/js-ledger-fixtures.json");

function defaultAccounts() {
  const script = fs.readFileSync(path.join(root, "webview-reference/assets/src/scripts/000-default-accounts.js"), "utf8");
  const start = script.indexOf("var DEFAULTS = ") + "var DEFAULTS = ".length;
  return JSON.parse(script.substring(start, script.indexOf("];", start) + 1));
}

const isNum = (value) => typeof value === "number" && Number.isFinite(value);
const clone = (value) => JSON.parse(JSON.stringify(value));

function balanceRow(row) {
  const fields = [row.balance, row.initialBalance, row.totalDebits, row.totalCredits];
  if (!fields.every(isNum)) return { id: row.id === undefined ? null : row.id, invalid: true, transactionCount: row.transactionCount };
  return {
    id: row.id === undefined ? null : row.id,
    balance: row.balance,
    initialBalance: row.initialBalance,
    totalDebits: row.totalDebits,
    totalCredits: row.totalCredits,
    transactionCount: row.transactionCount,
    entriesCount: row.entriesCount,
  };
}

function statementOut(result) {
  if (result === null) return null;
  const numbers = [result.openingBalance, result.closingBalance, result.initialBalance, result.finalBalance,
    result.totalDebits, result.totalCredits];
  for (const entry of result.entries) numbers.push(entry.deltaBalance, entry.debits, entry.credits, entry.balance);
  const entries = result.entries.map((entry) => ({
    index: entry.index,
    id: entry.id === undefined ? null : entry.id,
    date: entry.date === undefined ? null : entry.date,
    type: entry.type === undefined ? null : entry.type,
    description: entry.description,
    amount: isNum(entry.amount) ? entry.amount : null,
    deltaBalance: entry.deltaBalance,
    debits: entry.debits,
    credits: entry.credits,
    balance: entry.balance,
  }));
  if (!numbers.every(isNum)) {
    return { accountId: result.account.id, invalid: true, entryIndexes: entries.map((entry) => entry.index) };
  }
  return {
    accountId: result.account.id,
    openingBalance: result.openingBalance,
    closingBalance: result.closingBalance,
    initialBalance: result.initialBalance,
    finalBalance: result.finalBalance,
    totalDebits: result.totalDebits,
    totalCredits: result.totalCredits,
    entries,
  };
}

function totalsOut(bucket) {
  if (![bucket.income, bucket.expense, bucket.fee, bucket.net].every(isNum)) {
    return { month: bucket.month, invalid: true, count: bucket.count };
  }
  return bucket;
}

/* جمع درآمد/هزینه/کارمزد اسناد یک بازه: همان splitTransaction روی اسنادی که رشتهٔ تاریخشان در بازه است
   (همان مقایسهٔ رشته‌ای صورت‌حساب)؛ جست‌وجوی سند اصلیِ برگشت وجه روی کل اسناد. */
function periodTotals(accounts, transactions, from, to) {
  const totals = { month: from + ".." + to, income: 0, expense: 0, fee: 0, net: 0, count: 0 };
  for (const transaction of transactions) {
    const date = String((transaction && transaction.date) || "");
    if (date < from || date > to) continue;
    const split = reports.splitTransaction(transaction, accounts, transactions);
    totals.income += split.income;
    totals.expense += split.expense;
    totals.fee += split.fee;
    totals.count += 1;
  }
  totals.net = totals.income - totals.expense;
  return totals;
}

function buildCase(name, accounts, transactions, statementQueries, periods) {
  const rows = ledger.balancesForAll(accounts, transactions);
  return {
    name,
    accounts: clone(accounts),
    transactions: clone(transactions),
    balances: rows.map(balanceRow),
    statements: statementQueries.map((query) => ({
      query,
      from: query.from || null,
      to: query.to || null,
      result: statementOut(reporting.statement(query.ref, accounts, transactions, { from: query.from, to: query.to })),
    })),
    monthly: reporting.monthly(accounts, transactions).map(totalsOut),
    periods: periods.map(([from, to]) => ({ from, to, totals: totalsOut(periodTotals(accounts, transactions, from, to)) })),
  };
}

function queriesFor(refs) {
  const out = [];
  for (const ref of refs) {
    out.push({ ref });
    out.push({ ref, from: "1405/04/01" });
    out.push({ ref, from: "1405/03/01", to: "1405/08/30" });
  }
  return out;
}

const PERIODS = [["1405/01/01", "1405/12/29"], ["1405/04/01", "1405/06/31"], ["1405/1/1", "1405/9"]];

/* سرفصل‌های پیش‌فرض + سندهای تصادفی با نام‌های واقعی */
function defaultCorpus(seed, count) {
  const random = mulberry32(seed);
  const pick = (list) => list[Math.floor(random() * list.length)];
  const accounts = defaultAccounts().concat([
    { id: "acc-bank", name: "بانک ملی", group: "bank", parentId: null, active: true, initialBalance: 40000000 },
    { id: "acc-bank2", name: "بانک پاسارگاد", group: "bank", parentId: null, active: true, initialBalance: 7500000 },
    { id: "acc-person", name: "رضا کریمی", group: "person", parentId: null, active: true },
  ]);
  const liquid = ["صندوق اصلی", "بانک ملی", "بانک پاسارگاد"];
  const expenses = ["خرید روزانه و سوپرمارکت", "اجاره‌بها", "بنزین و سوخت", "اغذیه", "کارمزد انتقال و خدمات بانکی", "رضا کریمی"];
  const incomes = ["حقوق ماهیانه", "سود سپرده بانکی", "حقوق", "رضا کریمی", "متفرقه"];
  const pad = (value) => String(value).padStart(2, "0");
  const transactions = [];
  for (let index = 0; index < count; index += 1) {
    const kind = random();
    const amount = Math.floor(random() * 9000000) + 500;
    const t = { id: index + 1, documentNumber: index + 1, date: `1405/${pad(1 + Math.floor(random() * 12))}/${pad(1 + Math.floor(random() * 30))}`, amount };
    if (kind < 0.3) Object.assign(t, { type: "expense", account: pick(liquid), category: pick(expenses) });
    else if (kind < 0.5) Object.assign(t, { type: "income", account: pick(liquid), category: pick(incomes) });
    else if (kind < 0.62) Object.assign(t, { type: "transfer", account: pick(liquid), destinationAccount: pick(liquid.concat(["رضا کریمی"])) });
    else if (kind < 0.75) {
      Object.assign(t, { type: random() < 0.5 ? "income" : "expense", method: "check", account: pick(["اسناد دریافتنی", "اسناد دریافتنی نزد صندوق", "بانک ملی"]),
        category: pick(["چک ها و اسناد پرداختنی", "اسناد پرداختنی نزد اشخاص", "اجاره‌بها", "حقوق ماهیانه", "رضا کریمی"]),
        check: { number: String(1000 + index), status: pick(["cleared", "in_progress", "received", "bounced", "returned", "Returned check", "issued"]), linkedBank: pick(["بانک ملی", "بانک پاسارگاد", null]) } });
      if (random() < 0.15) t.check.debtCanceled = true;
    } else if (kind < 0.88) {
      Object.assign(t, { type: "expense", isCompound: true,
        compoundSources: [{ id: "s1", account: pick(liquid), amount: Math.floor(amount / 2) }, { id: "s2", account: pick(incomes), amount: amount - Math.floor(amount / 2) }],
        compoundDestinations: [{ id: "d1", account: pick(expenses), amount: Math.floor(amount / 3) }, { id: "d2", account: pick(liquid), amount: amount - Math.floor(amount / 3) }] });
      if (random() < 0.25) t.isReversal = true;
    } else {
      Object.assign(t, { type: "expense", account: pick(liquid), category: pick(expenses), isReversal: true });
    }
    if (random() < 0.3) { t.feeAmount = Math.floor(random() * 60000) + 1; t.feeAccount = pick(["کارمزد انتقال و خدمات بانکی", "هزینه کارمزد و بهره", "بانک ملی", ""]); }
    transactions.push(t);
  }
  return { accounts, transactions };
}

/* حالت‌های لبه: مبلغ رشته‌ای/گم‌شده، تاریخ بی‌صفر، نام با فاصله/حروف بزرگ/FEFF، سند مرکب نامنظم، برگشت وجه، شناسهٔ تکراری */
function edgeCorpus() {
  const accounts = [
    { id: 1, name: "بانک ملی", group: "bank", initialBalance: 1000000 },
    { id: 2, name: "Cash Box", group: "cash", initialBalance: 50000 },
    { id: "p", name: "اسناد دریافتنی", group: "asset" },
    { id: "pc", name: "اسناد دریافتنی نزد صندوق", group: "asset", parentId: "p", initialBalance: 300 },
    { id: 3, name: "اجاره", group: "expense", parentId: null },
    { id: 4, name: "اجاره دفتر", group: "expense", parentId: 3, initialBalance: 7 },
    { id: 5, name: "فروش", group: "income" },
    { id: 6, name: "علی", group: "person", initialBalance: -2000 },
    { id: 7, name: "چک ها و اسناد پرداختنی", group: "liability" },
    { id: 8, name: "سرمایه", group: "equity", initialBalance: 999 },
    { id: 9, name: "کارمزد بانکی", group: "expense" },
    { id: 10, name: "بانک ملی", group: "income" },
    { id: 11, name: "", group: "bank", initialBalance: 5 },
    { id: 12, name: "فرزند بی‌نام", group: "expense", parentId: 11 },
    { id: 1, name: "تکراری شناسه", group: "expense" },
  ];
  const transactions = [
    { id: 1, documentNumber: 1, date: "1405/01/05", amount: 120000, type: "expense", account: " بانک ملی ", category: "اجاره دفتر", title: "اجاره" },
    { id: 2, documentNumber: 2, date: "1405/1/7", amount: 80000, type: "income", account: "cash box", category: "\uFEFFفروش", description: "فروش نقدی" },
    { id: 3, documentNumber: 3, date: "1405/02/01", amount: "150000", type: "expense", account: "بانک ملی", category: "اجاره" },
    { id: 4, documentNumber: 4, date: "1405/02/02", type: "income", account: "Cash Box", category: "فروش" },
    { id: 5, documentNumber: 5, date: "1405/02/03", amount: 5000, type: "transfer", account: "بانک ملی", destinationAccount: "علی", feeAmount: 250, feeAccount: "کارمزد بانکی" },
    { id: 6, documentNumber: 6, date: "1405/03/10", amount: 70000, type: "expense", isCompound: true,
      compoundSources: [null, { account: "بانک ملی", amount: 70000 }, 7],
      compoundDestinations: [{ account: "اجاره", amount: 40000 }, { account: "  اجاره دفتر", amount: 30000 }] },
    { id: 7, documentNumber: 7, date: "1405/03/11", amount: 9000, type: "expense", isCompound: true, isReversal: true, feeAmount: 100,
      account: "بانک ملی", compoundSources: [{ account: "بانک ملی", amount: 9000 }], compoundDestinations: [{ account: "اجاره", amount: 9000 }] },
    { id: 8, documentNumber: 8, date: "1405/03/12", amount: 3000, type: "expense", isCompound: true,
      compoundSources: [{ account: "بانک ملی" }], compoundDestinations: [{ account: "اجاره", amount: 3000 }] },
    { id: 9, documentNumber: 9, date: "1405/04/01", amount: 60000, type: "income", method: "check", account: "اسناد دریافتنی نزد صندوق", category: "فروش",
      check: { number: "1", status: "cleared", linkedBank: "بانک ملی" } },
    { id: 10, documentNumber: 10, date: "1405/04/02", amount: 45000, type: "expense", method: "check", account: "بانک ملی", category: "علی",
      check: { number: "2", status: "issued" }, feeAmount: 1200 },
    { id: 11, documentNumber: 11, date: "1405/04/03", amount: 45000, type: "expense", method: "check", account: "بانک ملی", category: "علی",
      check: { number: "3", status: "DISHONORED" } },
    { id: 12, documentNumber: 12, date: "1405/04/04", amount: 1000, type: "income", account: "بانک ملی", category: "اجاره دفتر",
      isRefundReceipt: true, reversalOfDocNumber: 1 },
    { id: 13, documentNumber: 13, date: "1405/04/05", amount: 2000, type: "income", account: "بانک ملی", category: "فروش",
      isRefundReceipt: true, refundCategoryGroup: "income" },
    { id: 14, documentNumber: 14, date: "1405/04/06", amount: 3000, type: "income", account: "بانک ملی", category: "x",
      isRefundReceipt: true, reversalOfDocNumber: "404" },
    { id: 15, date: "1405/05/01", amount: 500000, type: "income", account: "بانک ملی", category: "سرمایه" },
    { id: 16, date: "1405/05/02", amount: 1000, type: "expense", account: "بانک ملی", category: "اجاره", feeAmount: -50, isReversal: true },
    { id: 17, amount: 777, type: "expense", account: "بانک ملی", category: "اجاره" },
    { id: 18, date: "1405/06/01", amount: 4000, type: "expense", account: "بانک ملی", category: "هیچ‌کدام", feeAmount: 10, feeAccount: "" },
    { id: 19, date: "1405/06/02", amount: 6000, type: "income", account: "بانک ملی", category: "بانک ملی" },
    { id: 20, date: "1405/06/03", amount: 2500, type: "expense", isCompound: true, compoundSources: { account: "بانک ملی", amount: 2500 },
      compoundDestinations: [{ account: "اجاره", amount: 2500 }] },
  ];
  return { accounts, transactions };
}

function buildFixtures() {
  const cases = [];
  const base = makeAccounts();
  for (const seed of [21, 22]) {
    cases.push(buildCase(`reporting-corpus seed ${seed}`, base, makeTransactions(220, seed),
      queriesFor(["bank-1", "recv-docs", "pay-docs", "person-1", "exp-1", "fee-1", "inc-1", "liab-1", "eq-1", "حساب تکراری", "asset-1"]), PERIODS));
  }
  cases.push(buildCase("expanded accounts seed 23", expandAccounts(2), makeTransactions(220, 23),
    queriesFor(["bank-1-1", "recv-docs-0", "pay-child-1"]), PERIODS));
  const defaults = defaultCorpus(24, 260);
  cases.push(buildCase("default accounts seed 24", defaults.accounts, defaults.transactions,
    queriesFor([201, 147, 168, 66, 1, "acc-bank", "acc-person", 93, "صندوق اصلی"]), PERIODS));
  const edge = edgeCorpus();
  cases.push(buildCase("edge cases", edge.accounts, edge.transactions,
    queriesFor([1, "cash box", "p", 3, 6, 7, 9, 10, "ناموجود"]).concat([{ ref: 1, from: "1405/1/", to: "1405/2" }]),
    PERIODS.concat([["1405/04/01", "1405/04/30"]])));
  return { generator: "tools/js/native-ledger-fixtures.cjs", version: 1, cases };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 1) + "\n";
}

module.exports = { buildFixtures, serialize, OUTPUT };

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.writeFileSync(OUTPUT, serialize());
    console.log("wrote " + path.relative(root, OUTPUT));
  } else {
    process.stdout.write(serialize());
  }
}
