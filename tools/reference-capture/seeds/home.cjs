/*
 * Synthetic seed for the Home dashboard reference, shaped like HomeScreenScreenshotTest's state (the WebView scenarios
 * seed2/seed3 of step 5b): cheque card 1/1/1, SMS card 3/2/1, receivable 12M / payable 3M (cheques), today: three visible
 * expenses (one with a fee) + a bounced cheque that the dashboard hides + one income, two shortcuts, one active loan,
 * one recurring rule. Bank + cash = 0 (hero «۰» like the Native test; documents go through a person account). Clock 1405/09/16. Amount texts differ from the Native test state; the row/widget structure matches.
 */
const { BASE } = require('./base.cjs');

const TODAY = '1405/09/16';
const accounts = [
  { id: 1, name: 'ملت', group: 'bank', active: true },
  { id: 2, name: 'بانک ملی', group: 'bank', active: true, initialBalance: -2500000 },
  { id: 3, name: 'صندوق', group: 'cash', active: true, initialBalance: 2500000 },
  { id: 10, name: 'خوراک', group: 'expense', active: true, picture: '🍔' },
  { id: 11, name: 'حقوق', group: 'income', active: true, picture: '💰' },
  { id: 12, name: 'حمل و نقل', group: 'expense', active: true },
  { id: 13, name: 'هزینه کارمزد و بهره', group: 'expense', active: true },
  { id: 20, name: 'علی', group: 'person', active: true },
  { id: 21, name: 'کیف پول', group: 'person', active: true },
  { id: 22, group: 'asset', code: '106', name: 'اسناد دریافتنی', picture: '📄', parentId: null, active: true, system: true },
  { id: 23, group: 'liability', code: '206', name: 'اسناد پرداختنی', picture: '🧾', parentId: null, active: true, system: true },
];
const transactions = [
  { id: 1, documentNumber: 1, type: 'income', title: 'حقوق آذر', amount: 25000000, account: 'کیف پول', category: 'حقوق', date: '1405/09/01' },
  { id: 2, documentNumber: 2, type: 'income', method: 'check', title: 'چک دریافتی علی', amount: 12000000, account: 'اسناد دریافتنی', category: 'علی', date: '1405/09/05', check: { number: '4411', status: 'received', dueDate: '1405/10/20', bank: 'ملت' } },
  { id: 3, documentNumber: 3, type: 'expense', method: 'check', title: 'چک اجاره', amount: 3000000, account: 'کیف پول', category: 'خوراک', date: '1405/09/10', check: { number: '7720', status: 'issued', dueDate: '1405/09/18', bank: 'ملت' } },
  { id: 4, documentNumber: 4, type: 'expense', title: 'خرید', amount: 40000, account: 'کیف پول', category: 'خوراک', date: '1405/09/14' },
  { id: 101, documentNumber: 5, type: 'expense', title: 'ناهار با همکاران', amount: 250000, account: 'کیف پول', category: 'خوراک', date: TODAY, time: '13:10', feeAmount: 5000 },
  { id: 102, documentNumber: 6, type: 'expense', title: 'تاکسی', amount: 80000, account: 'کیف پول', category: 'حمل و نقل', date: TODAY, time: '09:20' },
  { id: 103, documentNumber: 7, type: 'expense', title: 'اصلاح خرید', amount: 40000, account: 'کیف پول', category: 'خوراک', date: TODAY, time: '10:05' },
  { id: 104, documentNumber: 8, type: 'expense', method: 'check', title: 'چک برگشتی', amount: 900000, account: 'کیف پول', category: 'خوراک', date: TODAY, check: { number: '9001', status: 'bounced', dueDate: TODAY } },
  { id: 105, documentNumber: 9, type: 'income', title: 'حقوق آذر', amount: 30000000, account: 'کیف پول', category: 'حقوق', date: TODAY, time: '08:00' },
];
const sms = [
  { id: 'sms-h1', rawText: 'بانک ملت\nبرداشت مبلغ: ۸۰,۰۰۰ ریال', type: 'expense', amount: 80000, bankName: 'بانک ملت', date: TODAY, isRegistered: false },
  { id: 'sms-h2', rawText: 'بانک ملی واریز مبلغ: ۲۰۰,۰۰۰ ریال', type: 'income', amount: 200000, bankName: 'بانک ملی', date: TODAY, isRegistered: true },
  { id: 'sms-h3', rawText: 'بانک سامان انتقال وجه مبلغ ۵۰۰,۰۰۰', type: 'expense', amount: 500000, bankName: 'بانک سامان', date: '1405/09/15' },
];
const loans = [{ id: 1, type: 'bank_loan', name: 'وام مسکن', amount: 100000000, totalRepaymentAmount: 120000000, installmentsCount: 12, installmentAmount: 10000000, receiveDate: '1405/01/10', firstDueDate: '1405/02/10', icon: '🏠', status: 'active' }];
const installments = Array.from({ length: 12 }, (_, i) => ({
  id: 1000 + i, loanId: 1, loanName: 'وام مسکن', loanType: 'bank_loan', installmentNumber: i + 1, totalInstallments: 12, amount: 10000000,
  dueDate: `1405/${String(2 + i > 12 ? 12 : 2 + i).padStart(2, '0')}/10`, status: i < 11 ? 'paid' : 'pending',
}));
const rules = [{ id: 701, title: 'اجاره خانه', type: 'expense', amount: 15000000, category: 'خوراک', fromAccount: 'ملت', toAccount: '', frequency: 'monthly', intervalValue: 1, dayOfMonth: 1, startDate: '1405/06/01', nextDueDate: '1405/10/01', totalExecutions: 3, autoCreate: false, remindDaysBefore: 3, status: 'active' }];
const shortcuts = [
  { id: 101, name: 'قهوه', type: 'expense', amount: '45000', to: 'خوراک', from: 'صندوق', enabled: true },
  { id: 102, name: 'حقوق ماهانه', type: 'income', amount: '300', to: 'حقوق', from: 'ملت', enabled: true },
];

const json = JSON.stringify;
const seed = {
  ...BASE,
  'hesabno:accounts_v5': json(accounts),
  'hesabno:accounts': json(accounts),
  'hesabno:transactions': json(transactions),
  'hesabno:payambank:inbox': json(sms),
  'hesabno:loans': json(loans),
  'hesabno:installments': json(installments),
  'hesabno:recurring_rules': json(rules),
  'hesabno:shortcuts': json(shortcuts),
};

module.exports = { seed, accounts, transactions, TODAY };
