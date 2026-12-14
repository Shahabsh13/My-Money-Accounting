/*
 * Synthetic seed for item 6 «سال مالی و دوره‌ها» (Lq) and item 7 (backup/exported). Transactions = the committed synthetic
 * budgets fixture (5k) + invented edge cases (negative/text amount, child account, persons with zero balance, closed years).
 */
const { fixture } = require('./base.cjs');
const bud=fixture('budgets/budgets-reference.json');
const accounts=[
 {id:1,name:'ملت',group:'bank',code:'101',parentId:null,active:true,initialBalance:20000000},
 {id:2,name:'بانک ملی',group:'bank',code:'102',parentId:null,active:true},
 {id:4,name:'جاری ملت',group:'bank',code:'1011',parentId:1,active:true},
 ...bud.accounts,
 {id:40,name:'وام مسکن',group:'liability',code:'207',parentId:null,active:true,initialBalance:-50000000},
 {id:41,name:'سود (زیان) انباشته',group:'equity',code:'301',parentId:null,active:true,initialBalance:0},
 {id:42,name:'سرمایه اولیه',group:'equity',code:'302',parentId:null,active:true,initialBalance:-20000000},
 {id:43,name:'کتاب و کلاس زبان',group:'expense',parentId:null,active:true},
 {id:44,name:'تاکسی اینترنتی',group:'expense',code:'512',parentId:12,active:true},
 {id:45,name:'سرگرمی قدیمی',group:'expense',code:'599',parentId:null,active:false,initialBalance:700000},
 {id:46,name:'رضا',group:'person',code:'303'},
 {id:47,name:'مریم',group:'person',code:'304',parentId:null,active:true},
 {id:48,name:'حسن',group:'person',code:'305',active:true},
];
const tx=bud.transactions;
// zero-balance accounts with entries: «جاری ملت» (child, in+out), «حسن» (no parentId key), «مریم» (explicit root)
const extraTx=[
 {id:34,documentNumber:34,type:'income',title:'واریز جاری',amount:500000,date:'1405/06/01',account:'جاری ملت',category:'فروش'},
 {id:35,documentNumber:35,type:'expense',title:'برداشت جاری',amount:500000,date:'1405/06/02',account:'جاری ملت',category:'خوراک'},
 {id:36,documentNumber:36,type:'transfer',title:'قرض به حسن',amount:300000,date:'1405/06/03',account:'صندوق',destinationAccount:'حسن'},
 {id:37,documentNumber:37,type:'transfer',title:'پس گرفتن از حسن',amount:300000,date:'1405/06/04',account:'حسن',destinationAccount:'صندوق'},
 {id:38,documentNumber:38,type:'transfer',title:'قرض به مریم',amount:200000,date:'1405/06/05',account:'صندوق',destinationAccount:'مریم'},
 {id:39,documentNumber:39,type:'transfer',title:'پس گرفتن از مریم',amount:200000,date:'1405/06/06',account:'مریم',destinationAccount:'صندوق'},
];
const archived1404=[
 {id:901,documentNumber:1,type:'income',title:'حقوق اسفند',amount:30000000,date:'1404/12/01',account:'ملت',category:'حقوق'},
 {id:902,documentNumber:2,type:'expense',title:'خرید نان',amount:450000,date:'1404/12/05',account:'صندوق',category:'نان و لبنیات'},
 {id:903,type:'expense',title:'بی‌شماره',amount:120000,date:'1404/12/10',account:'صندوق',category:'خوراک'},
 {id:904,documentNumber:4,type:'expense',title:'مبلغ منفی',amount:-250000,date:'1404/12/11',account:'ملت',category:'قبض برق'},
 {id:905,documentNumber:5,type:'income',title:'مبلغ متنی',amount:'12a5',date:'1404/12/12',account:'ملت',category:'فروش'},
 {id:906,documentNumber:6,type:'transfer',title:'انتقال',amount:1000000,date:'1404/12/13',account:'ملت',destinationAccount:'بانک ملی'},
 {id:907,documentNumber:34,title:'سند اختتامیه سال مالی 1404',category:'بستن حساب‌ها',account:'سود (زیان) انباشته',amount:29430000,type:'income',date:'1404/12/29',time:'23:59'},
];
const fy1404={id:'fy-1404',title:'سال مالی 1404',startDate:'1404/01/01',endDate:'1404/12/29',isClosed:true,status:'closed',closedAt:'1404/12/29 23:59',closedBy:'auto',closingDocNumber:34,openingDocNumber:1,nextFiscalYearId:'fy-1405',
 summary:{totalIncome:30000000,totalExpense:570000,netProfitLoss:29430000,profitDestinationAccount:'سود (زیان) انباشته',totalPermanentTransferred:49430000,
  permanentAccounts:[{accountId:1,accountName:'ملت',accountCode:'101',group:'bank',endingBalance:49430000,openingBalance:49430000,nature:'debit'},{accountId:40,accountName:'وام مسکن',accountCode:'207',group:'liability',endingBalance:-50000000,openingBalance:-50000000,nature:'credit'},{accountId:3,accountName:'صندوق',group:'cash',endingBalance:0,openingBalance:0,nature:'debit'}],
  temporaryAccounts:[],closingDate:'1404/12/29'},archivedTransactions:archived1404};
const fy1403={id:'fy-1403',title:'سال مالی 1403',startDate:'1403/01/01',endDate:'1403/12/30',isClosed:true,status:'closed',closedAt:'1403/12/30 23:59',closedBy:'manual',closingDocNumber:12,openingDocNumber:1,
 summary:{totalIncome:1000000,totalExpense:3500000,netProfitLoss:-2500000,profitDestinationAccount:'سرمایه اولیه',permanentAccounts:[{accountId:2,accountName:'بانک ملی',endingBalance:-2500000,nature:'credit'}]},archivedTransactions:[]};
const summer={id:'fy-summer',title:'دوره مالی تابستان',startDate:'1405/04/01',endDate:'1405/06/31',isClosed:false,status:'closed'};
const noStart={id:'fy-x',title:'سال مالی 1402',endDate:'1402/12/29',isClosed:true,status:'closed'};
const fy1405={id:'fy-1405',title:'سال مالی 1405',startDate:'1405/01/01',endDate:'1405/12/29',isClosed:false,status:'active',previousFiscalYearId:'fy-1404'};
const sample={id:'fy-1404',title:'سال مالی 1404',startDate:'1404/01/01',endDate:'1404/12/29',isClosed:true,status:'closed',closedBy:'auto',closingDocNumber:142,summary:{totalIncome:185000000,totalExpense:112000000,netProfitLoss:73000000},archivedTransactions:[{id:991},{id:992},{id:993}]};
module.exports={accounts,tx:[...tx,...extraTx],fy1405,fy1404,fy1403,summer,noStart,sample};
