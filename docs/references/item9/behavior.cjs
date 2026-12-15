#!/usr/bin/env node
/*
 * Item 9 behaviour probes (evidence for docs/references/item9/PLAN.md, B-numbers). Writes behavior.json beside this file.
 *   PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node docs/references/item9/behavior.cjs [probe]
 * Synthetic data only (tools/reference-capture/seeds/reports-advanced.cjs). Nothing here runs in CI.
 */
const fs = require('node:fs');
const path = require('node:path');
const TOOLS = path.resolve(__dirname, '..', '..', '..', 'tools', 'reference-capture');
const { boot } = require(path.join(TOOLS, 'lib', 'boot.cjs'));
const { tab, wait } = require(path.join(TOOLS, 'lib', 'actions.cjs'));
const { seedFor, withBankName } = require(path.join(TOOLS, 'seeds', 'reports-advanced.cjs'));

const CLOCK = 'Thu 2026-12-10 11:00 AM (UTC+03:30)'; // 1405/09/19
const OUT = path.join(__dirname, 'behavior.json');
const SIMPLE = { periodType: 'monthly', year: '1405', month: '9', activeTab: 'expense', chartMode: 'compare', breakdownView: 'list' };

const lines = async (page) => (await page.evaluate(() => document.body.innerText)).split('\n').map((s) => s.trim()).filter(Boolean);
const storage = (page) => page.evaluate(() => Object.fromEntries(Object.keys(localStorage).sort().map((k) => [k, localStorage.getItem(k)])));
const openReport = async (page, title) => {
  await tab('گزارش‌ها')(page);
  page.evaluate((t) => [...document.querySelectorAll('main button')]
    .find((b) => b.querySelector('h3') && b.querySelector('h3').textContent.trim() === t).click(), title).catch(() => {});
  await wait(2500);
};
const responsive = (page) => Promise.race([page.evaluate(() => true).catch(() => false), wait(3000).then(() => false)]);
const after = (list, label, n = 1) => { const i = list.indexOf(label); return i < 0 ? null : list.slice(i + 1, i + 1 + n); };
const tapText = async (page, text) => { const all = page.getByText(text, { exact: true }); await all.nth((await all.count()) - 1).click(); await wait(1000); };

const probes = {
  /** B1: the WebView writes report state on open (no user action). */
  async openWrites() {
    const s = await boot(seedFor({ state: SIMPLE }), { clock: CLOCK });
    try {
      const before = await storage(s.page);
      await tab('گزارش‌ها')(s.page);
      const simple = await storage(s.page);
      await tapText(s.page, 'پیشرفته');
      const advanced = await storage(s.page);
      const diff = (a, b) => Object.fromEntries(Object.keys(b).filter((k) => a[k] !== b[k]).map((k) => [k, b[k]]));
      return { onOpenSimple: diff(before, simple), onSwitchAdvanced: diff(simple, advanced) };
    } finally { await s.close(); }
  },
  /** B2: «گزارش هزینه و درآمد» never renders when a bank account's name differs from its bankName. */
  async pnlFreeze() {
    const out = {};
    for (const [name, seed] of [['withBankName', withBankName(seedFor({ mode: 'advanced' }))], ['withoutBankName', seedFor({ mode: 'advanced' })]]) {
      const s = await boot(seed, { clock: CLOCK });
      try { await openReport(s.page, 'گزارش هزینه و درآمد'); out[name] = { responsive: await responsive(s.page) }; } finally { await s.close(); }
    }
    return out;
  },
  /** B3 (owner rule 4): one non-numeric amount poisons whole totals. */
  async invalidAmount() {
    const out = {};
    for (const invalid of [false, true]) {
      const key = invalid ? 'withInvalid' : 'withoutInvalid';
      out[key] = {};
      let s = await boot(seedFor({ mode: 'advanced', invalidAmount: invalid }), { clock: CLOCK });
      try {
        await openReport(s.page, 'گزارش هزینه و درآمد');
        const l = await lines(s.page);
        out[key].pnlExpense = after(l, 'هزینه‌ها', 2);
        out[key].pnlNet = after(l, 'تراز خالص', 2);
      } finally { await s.close(); }
      s = await boot(seedFor({ mode: 'advanced', invalidAmount: invalid }), { clock: CLOCK });
      try {
        await openReport(s.page, 'ترازنامه آزمایشی استاندارد');
        const l = await lines(s.page);
        out[key].trialRows = l.filter((x) => /^(هزینه‌ها|صندوق‌ها|مجموع|اختلاف تراز)/.test(x) || x.includes('\t'));
      } finally { await s.close(); }
      s = await boot(seedFor({ state: SIMPLE, invalidAmount: invalid }), { clock: CLOCK });
      try {
        await tab('گزارش‌ها')(s.page);
        const l = await lines(s.page);
        const i = l.findIndex((x) => x.startsWith('هزینه') && x.includes('آذر'));
        out[key].simpleExpense = i < 0 ? null : l.slice(i, i + 3);
      } finally { await s.close(); }
    }
    return out;
  },
  /** B4/B5/B6: family & projects overlay (script 109): totals, tab on open, detail rows. */
  async familyProjects() {
    const s = await boot(seedFor({ mode: 'advanced' }), { clock: CLOCK });
    try {
      await openReport(s.page, 'اعضای خانواده و پروژه‌ها');
      const onOpen = await lines(s.page);
      await tapText(s.page, 'بازسازی');
      const projectDetail = await lines(s.page);
      await s.page.evaluate(() => document.querySelector('[data-hfr-type="family"]').click());
      await wait(800);
      const family = await lines(s.page);
      await tapText(s.page, 'سارا');
      const familyDetail = await lines(s.page);
      const cut = (l) => l.filter((x) => !['خانه', 'تراکنش‌ها', 'گزارش‌ها', 'بیشتر'].includes(x));
      return { onOpen: cut(onOpen), projectDetail: cut(projectDetail), family: cut(family), familyDetail: cut(familyDetail) };
    } finally { await s.close(); }
  },
  /** B7: «گزارش صورتحساب و گردش» for «کل هزینه‌ها» — which canceled-check documents it lists. */
  async statementExpenses() {
    const s = await boot(seedFor({ mode: 'advanced' }), { clock: CLOCK });
    try {
      await openReport(s.page, 'گزارش صورتحساب و گردش');
      await tapText(s.page, 'کل هزینه‌ها');
      const l = await lines(s.page);
      return { lines: l.filter((x) => /چک|سند 18|سند 19|لغو|مسترد|کارمزد/.test(x)) };
    } finally { await s.close(); }
  },
  /** D1: «کل هزینه‌ها» of آذر in «خلاصه گزارش مالی» vs «گزارش هزینه و درآمد». */
  async summaryVsPnl() {
    const out = {};
    let s = await boot(seedFor({ mode: 'advanced' }), { clock: CLOCK });
    try {
      await openReport(s.page, 'خلاصه گزارش مالی');
      await tapText(s.page, 'انتخاب حساب از ساختار کدینگ');
      await tapText(s.page, 'گزارش تجمیعی کل هزینه‌ها');
      await tapText(s.page, 'تأیید و اعمال در گزارش');
      out.summaryBalance = after(await lines(s.page), 'مانده حساب', 1);
    } finally { await s.close(); }
    s = await boot(seedFor({ mode: 'advanced' }), { clock: CLOCK });
    try {
      await openReport(s.page, 'گزارش هزینه و درآمد');
      out.pnlExpense = after(await lines(s.page), 'هزینه‌ها', 1);
    } finally { await s.close(); }
    return out;
  },
};

(async () => {
  const only = process.argv[2];
  const result = fs.existsSync(OUT) ? JSON.parse(fs.readFileSync(OUT, 'utf8')) : {};
  for (const [name, probe] of Object.entries(probes)) {
    if (only && name !== only) continue;
    result[name] = await probe();
    console.log(name, JSON.stringify(result[name]).slice(0, 300));
  }
  fs.writeFileSync(OUT, `${JSON.stringify(result, null, 2)}\n`);
  process.exit(0);
})().catch((error) => { console.error(error); process.exit(1); });
