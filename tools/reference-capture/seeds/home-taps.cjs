/*
 * Synthetic seed for the home taps (4a hero «موجودی کل» → balance modal → account statement, 4b income/expense breakdown,
 * 4c bank widget row → statement). Two banks and a cash box with real movement: opening balances, income/expense on «ملت»
 * (one with a bank fee), a transfer «ملت» → «صندوق», a compound document touching «ملت», a cleared cheque on «ملت» and a cheque
 * still in progress (excluded). Clock 1405/09/16 (same as the home reference).
 */
const { BASE } = require('./base.cjs');

const TODAY = '1405/09/16';
const accounts = [
  { id: 1, name: 'ملت', group: 'bank', active: true, bankName: 'بانک ملت', cardNumber: '6104337712345678', initialBalance: 50000000 },
  { id: 2, name: 'بانک ملی', group: 'bank', active: true, bankName: 'بانک ملی', accountNumber: '0101234567', initialBalance: -2500000 },
  { id: 3, name: 'صندوق', group: 'cash', active: true, initialBalance: 2500000 },
  { id: 10, name: 'خوراک', group: 'expense', active: true, picture: '🍔' },
  { id: 11, name: 'حقوق', group: 'income', active: true, picture: '💰' },
  { id: 12, name: 'حمل و نقل', group: 'expense', active: true },
  { id: 13, name: 'هزینه کارمزد و بهره', group: 'expense', active: true },
  { id: 20, name: 'علی', group: 'person', active: true },
  { id: 22, group: 'asset', code: '106', name: 'اسناد دریافتنی', picture: '📄', parentId: null, active: true, system: true },
  { id: 23, group: 'liability', code: '206', name: 'اسناد پرداختنی', picture: '🧾', parentId: null, active: true, system: true },
];
const transactions = [
  { id: 1, documentNumber: 1, type: 'income', title: 'حقوق آذر', amount: 25000000, account: 'ملت', category: 'حقوق', date: '1405/09/01' },
  { id: 2, documentNumber: 2, type: 'expense', title: 'خرید ماهانه', amount: 3200000, account: 'ملت', category: 'خوراک', date: '1405/09/05', feeAmount: 12000 },
  { id: 3, documentNumber: 3, type: 'transfer', title: 'برداشت نقدی', amount: 2000000, account: 'ملت', destinationAccount: 'صندوق', date: '1405/09/08' },
  { id: 4, documentNumber: 4, type: 'expense', method: 'check', title: 'چک اجاره', amount: 4000000, account: 'ملت', category: 'خوراک', date: '1405/09/10', check: { number: '7720', status: 'cleared', dueDate: '1405/09/12', bank: 'ملت', linkedBank: 'ملت' } },
  { id: 5, documentNumber: 5, type: 'expense', method: 'check', title: 'چک در جریان', amount: 900000, account: 'اسناد پرداختنی', category: 'خوراک', date: '1405/09/11', check: { number: '7721', status: 'issued', dueDate: '1405/10/12', bank: 'ملت' } },
  { id: 6, documentNumber: 6, type: 'expense', isCompound: true, title: 'سند مرکب خرید', amount: 1500000, date: '1405/09/14',
    compoundSources: [{ account: 'ملت', amount: 1000000 }, { account: 'صندوق', amount: 500000 }], compoundDestinations: [{ account: 'خوراک', amount: 1000000 }, { account: 'حمل و نقل', amount: 500000 }] },
  { id: 101, documentNumber: 7, type: 'expense', title: 'ناهار', amount: 250000, account: 'صندوق', category: 'خوراک', date: TODAY, time: '13:10' },
  { id: 102, documentNumber: 8, type: 'expense', title: 'تاکسی', amount: 80000, account: 'ملت', category: 'حمل و نقل', date: TODAY, time: '09:20' },
  { id: 103, documentNumber: 9, type: 'income', title: 'پاداش', amount: 3000000, account: 'بانک ملی', category: 'حقوق', date: TODAY, time: '08:00' },
];
const json = JSON.stringify;
const seed = {
  ...BASE,
  'hesabno:accounts_v5': json(accounts),
  'hesabno:accounts': json(accounts),
  'hesabno:transactions': json(transactions),
};
module.exports = { seed, accounts, transactions, TODAY };
