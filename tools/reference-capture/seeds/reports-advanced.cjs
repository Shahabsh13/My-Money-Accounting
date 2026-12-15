/*
 * Synthetic data for item 9 (advanced reports, account drill-down, custom range, daily tooltip, transaction details).
 * Starts from the committed synthetic fixture reports/simple-reports-reference.json (today 1405/09/19) and adds invented
 * bank/person accounts, loans/installments from loans/loans-reference.json, projects, family members and a few documents
 * that exercise the owner rules: canceled checks (rule 1), refund receipt without refundCategoryGroup (rule 2), a
 * non-numeric amount (rule 4), explicit project/familyMember fields vs. names only in notes/title (family & projects rule),
 * and a day whose income total is negative (rule 7). No personal data.
 */
const { BASE, fixture } = require('./base.cjs');

const ref = fixture('reports/simple-reports-reference.json');
const loansRef = fixture('loans/loans-reference.json');

const extraAccounts = [
  { id: 40, name: 'ملت', group: 'bank', active: true, initialBalance: 50000000, code: '1101' },
  { id: 41, name: 'بانک ملی', group: 'bank', active: true, bankName: 'بانک ملی', initialBalance: 5000000, code: '1102' },
  { id: 42, name: 'رضا', group: 'person', active: true, initialBalance: -2000000 },
  { id: 43, name: 'سرمایه اولیه', group: 'equity', active: true },
];

const extraTransactions = [
  // explicit project + family member fields (the only ownership the owner accepts)
  { id: 101, documentNumber: 101, type: 'expense', title: 'مصالح', amount: 4000000, date: '1405/09/04', account: 'ملت', category: 'لوازم التحریر', project: 'بازسازی', familyMember: 'سارا' },
  { id: 102, documentNumber: 102, type: 'income', title: 'پیش‌پرداخت', amount: 6000000, date: '1405/09/05', account: 'ملت', category: 'فروش', project: 'بازسازی' },
  { id: 103, documentNumber: 103, type: 'expense', title: 'کلاس سارا', amount: 700000, date: '1405/09/06', account: 'صندوق', category: 'کتاب و کلاس زبان', notes: 'برای سارا' },
  { id: 104, documentNumber: 104, type: 'expense', title: 'دارو پدر', amount: 300000, date: '1405/09/07', account: 'صندوق', category: 'پزشکی و دارو', familyMember: 'پدر' },
  // canceled checks (owner rule 1: debtCanceled and every returned status, never only `bounced`)
  { id: 105, documentNumber: 105, type: 'expense', title: 'چک لغوشده', amount: 1500000, date: '1405/09/08', account: 'ملت', category: 'خوراک', method: 'check', check: { status: 'in_progress', dueDate: '1405/10/05', number: '113', debtCanceled: true }, project: 'بازسازی', familyMember: 'سارا', feeAmount: 1000 },
  { id: 106, documentNumber: 106, type: 'income', title: 'چک وصول‌شده', amount: 2500000, date: '1405/09/09', account: 'ملت', category: 'فروش', method: 'check', check: { status: 'cleared', dueDate: '1405/09/09', number: '114' } },
  { id: 107, documentNumber: 107, type: 'expense', title: 'چک مسترد', amount: 800000, date: '1405/09/10', account: 'ملت', category: 'حمل و نقل', method: 'check', check: { status: 'refunded', dueDate: '1405/09/25', number: '115' }, familyMember: 'پدر' },
  // refund receipt without refundCategoryGroup whose source document is income (owner rule 2)
  { id: 108, documentNumber: 108, type: 'income', title: 'برگشت وجه فروش', amount: 100000, date: '1405/09/11', account: 'ملت', category: 'فروش', isRefundReceipt: true, reversalOfDocNumber: 26 },
  // non-numeric amount (owner rule 4)
  { id: 109, documentNumber: 109, type: 'expense', title: 'مبلغ خراب', amount: 'abc', date: '1405/09/12', account: 'صندوق', category: 'خوراک' },
  // person debt
  { id: 110, documentNumber: 110, type: 'transfer', title: 'قرض به رضا', amount: 3000000, date: '1405/09/13', account: 'ملت', destinationAccount: 'رضا' },
];

const accounts = JSON.stringify([...ref.accounts, ...extraAccounts]);
const transactions = JSON.stringify([...ref.transactions, ...extraTransactions]);

const base = {
  ...BASE,
  'hesabno:accounts_v5': accounts,
  'hesabno:accounts': accounts,
  'hesabno:transactions': transactions,
  'hesabno:loans': JSON.stringify(loansRef.loans),
  'hesabno:installments': JSON.stringify(loansRef.installments),
  'hesabno:projects': JSON.stringify(['بازسازی', 'سفر']),
  'hesabno:familyMembers': JSON.stringify(['مشترک / کل خانواده', 'سارا', 'پدر']),
};

/**
 * B-freeze evidence only: the same data with `bankName: "بانک ملت"` on «ملت» (name ≠ bankName). «گزارش هزینه و درآمد» never
 * renders with it (DOM layers 182/186/154/… rewrite each other's text in an endless MutationObserver loop), so the
 * reference seeds above leave bankName out.
 */
const withBankName = (seed) => {
  const list = JSON.parse(seed['hesabno:accounts_v5']).map((a) => (a.id === 40 ? { ...a, bankName: 'بانک ملت' } : a));
  return { ...seed, 'hesabno:accounts_v5': JSON.stringify(list), 'hesabno:accounts': JSON.stringify(list) };
};

/**
 * Seed with the simple-report state (hesabno:simpleReports_*) and the reports mode. The non-numeric amount (id 109) is
 * left out unless `invalidAmount` (B-evidence: in WebView it turns the whole period's expense total into NaN, shown «۰»).
 */
const seedFor = ({ mode = 'simple', state = {}, extra = {}, invalidAmount = false } = {}) => ({
  ...base,
  ...(invalidAmount ? {} : { 'hesabno:transactions': JSON.stringify(JSON.parse(transactions).filter((t) => t.id !== 109)) }),
  'hesabno:reportsMode': mode,
  ...Object.fromEntries(Object.entries(state).map(([k, v]) => [`hesabno:simpleReports_${k}`, typeof v === 'string' ? v : JSON.stringify(v)])),
  ...extra,
});

/**
 * B12 fixture (item 9-1): the reference documents plus آبان 1405 documents whose drill-down membership differs from the
 * breakdown row they come from in WebView `sq` (category vs. `account`/`destinationAccount`, the «سایر هزینه‌ها» fallback,
 * the two fee row names, a compound document whose category gets the whole principal, and a document listed with 0).
 */
const b12Documents = [
  { id: 201, documentNumber: 201, type: 'income', title: 'دریافت بی‌دسته', amount: 1000000, date: '1405/08/03', account: 'ملت', category: '' },
  { id: 202, documentNumber: 202, type: 'income', title: 'فروش نقدی', amount: 2000000, date: '1405/08/04', account: 'ملت', category: 'فروش' },
  { id: 203, documentNumber: 203, type: 'expense', title: 'پارک بی‌دسته', amount: 300000, date: '1405/08/05', account: 'صندوق', category: '', destinationAccount: 'پارکینگ' },
  { id: 204, documentNumber: 204, type: 'expense', title: 'غذای پارکینگ', amount: 500000, date: '1405/08/06', account: 'صندوق', category: 'خوراک', destinationAccount: 'پارکینگ' },
  { id: 205, documentNumber: 205, type: 'expense', title: 'بی‌دسته', amount: 200000, date: '1405/08/07', account: 'صندوق' },
  { id: 206, documentNumber: 206, type: 'expense', title: 'خوراک با کارمزد', amount: 150000, date: '1405/08/08', account: 'ملت', category: 'خوراک', feeAmount: 5000, feeAccount: 'هزینه کارمزد و بهره' },
  { id: 207, documentNumber: 207, type: 'expense', title: 'حمل با کارمزد', amount: 250000, date: '1405/08/09', account: 'ملت', category: 'حمل و نقل', feeAmount: 7000 },
  { id: 208, documentNumber: 208, type: 'expense', title: 'واریز به ملت', amount: 400000, date: '1405/08/11', account: 'صندوق', category: '', destinationAccount: 'ملت' },
  { id: 209, documentNumber: 209, type: 'expense', title: 'مرکب خوراک', amount: 600000, date: '1405/08/12', category: 'خوراک', isCompound: true, compoundSources: [{ account: 'ملت', amount: 600000 }], compoundDestinations: [{ account: 'حمل و نقل', amount: 600000 }] },
];
const b12Transactions = () => [...JSON.parse(transactions).filter((t) => t.id !== 109), ...b12Documents];

module.exports = { seedFor, withBankName, extraAccounts, extraTransactions, b12Documents, b12Transactions };
