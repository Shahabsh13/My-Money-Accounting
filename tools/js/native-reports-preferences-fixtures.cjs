/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، برش C-8b3).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود:
 *  - صفحهٔ `aq` (حالت `hesabno:reportsMode` با دکمه‌های «ساده»/«پیشرفته» و `useEffect` بازهٔ `hesabno:reports_dateFilter` هنگام
 *    باز شدن) و گزارش سادهٔ `rq` (هشت `useState` با کلیدهای `hesabno:simpleReports_*`، `useEffect` «روزانه + روزانه ⇒ مقایسه» و
 *    `useEffect` ذخیرهٔ همهٔ کلیدها)، هر کدام با یک اجراکنندهٔ کوچک React (useState/useMemo/useEffect) و JSX ساختگی که درخت را نگه
 *    می‌دارد؛ تاریخ‌یارهای واقعی (`te`, `St`, `rn`, `us`, `ns`, `K0`, `lr`…) با `Rt` ثابت؛
 *  - `rq` فقط وقتی سوار است که `aq` آن را رسم کند (حالت «ساده»)؛ «باز کردن دوباره» هر دو را از ذخیره از نو سوار می‌کند.
 * «کاربر» روی همان درخت دکمه‌ها را می‌زند (دوره قبل/بعد، زبانه‌ها، «مقایسه»/«روزانه»، نمای فهرست/نمودار، برگهٔ دوره و گزینه‌هایش،
 * `onConfirm` انتخابگر `ul`). پس از هر گام کلیدهای ذخیره ثبت می‌شوند. آزمون JVM (`ReportsPreferencesWriteRulesTest`) همان گام‌ها را
 * روی `ReportsViewModel` + `EditReportsPreferencesUseCase` + `ReportsPreferencesWriteRepositoryImpl` واقعی اجرا می‌کند.
 * B123: `appDate()` اسکریپت 142 (پیش‌فرض «تاریخ واقعی وصول/پاس») کلید `hesabno:simpleReports_currentDateStr` را بر امروز ترجیح می‌دهد.
 * فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-reports-preferences-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-reports-preferences-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const SCRIPT_142 = path.join(root, "webview-reference/assets/src/scripts/142-hesabno-check-settlement-date.js");
const OUTPUT = path.join(root, "app/src/test/resources/reports/js-reports-preferences-fixtures.json");

const TODAY = "1405/09/19";
const KEYS = [
  "hesabno:reportsMode",
  "hesabno:reports_dateFilter",
  "hesabno:simpleReports_periodType",
  "hesabno:simpleReports_year",
  "hesabno:simpleReports_month",
  "hesabno:simpleReports_currentDateStr",
  "hesabno:simpleReports_customRange",
  "hesabno:simpleReports_activeTab",
  "hesabno:simpleReports_chartMode",
  "hesabno:simpleReports_breakdownView",
];

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const helpers = between(text, ",te=t=>{if(t==null)", ",xk=(t,s,n=1)=>").substring(1);
  const rt = between(helpers, "Rt=()=>{var t,s,n;", ",lr=(t,s)=>");
  const rq = between(text, "rq=({transactions:t=[],accounts:s=[],onEditTransaction", ",aq=({transactions").substring(3);
  const aq = between(text, "aq=({transactions:t=[],accounts:s=[],loans:n=[]", ",vu={storage").substring(3);
  const t142 = fs.readFileSync(SCRIPT_142, "utf8");
  const appDate = between(t142, "var transactionKey", "window.__hesabnoJalaliMonthLength");
  return { helpers: helpers.replace(rt, `Rt=()=>${JSON.stringify(TODAY)}`), rq, aq, appDate };
}

const src = load();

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
        const next = typeof v === "function" ? v(slot.value) : v;
        if (!Object.is(next, slot.value)) { slot.value = next; dirty = true; }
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
      if (!slot || changed(slot.deps, deps)) { slots[i] = { deps }; pending.push(fn); }
    },
    useRef(v) { const i = index++; if (!(i in slots)) slots[i] = { current: v }; return slots[i]; },
    useCallback(fn) { index++; return fn; },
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
    Object.defineProperty(fn, "name", { value: String(name) });
    named.set(name, fn);
  }
  return named.get(name);
};
const jsx = (type, props) => ({ type, props: props || {} });
const E = { jsx, jsxs: jsx, Fragment: stub("Fragment") };

function walk(node, visit) {
  if (node == null || node === false || node === true) return;
  if (Array.isArray(node)) { node.forEach((n) => walk(n, visit)); return; }
  if (typeof node !== "object") return;
  visit(node);
  walk(node.props.children, visit);
}
function textOf(node) {
  if (node == null || node === false || node === true) return "";
  if (Array.isArray(node)) return node.map(textOf).join("");
  if (typeof node !== "object") return String(node);
  return textOf(node.props.children);
}
const typeName = (n) => (typeof n.type === "string" ? n.type : n.type && n.type.name);

function compile(code, store, M) {
  const get = (k) => (store.has(k) ? store.get(k) : null);
  const set = (k, v) => { store.set(k, String(v)); };
  // eslint-disable-next-line no-new-func
  const helpers = new Function("__safeGet", "__safeSet",
    `let ${src.helpers};return {te,St,rn,us,ns,K0,Rt,x9,f9,lr,Ma,h9};`)(get, set);
  const provided = { M, e: E, ...helpers, __safeGet: get, __safeSet: set, gk: () => ({}) };
  const scope = new Proxy({}, {
    has: (t, key) => typeof key === "string" && (key in provided || !(key in globalThis)),
    get: (t, key) => (key in provided ? provided[key] : stub(key)),
  });
  // eslint-disable-next-line no-new-func
  return new Function("scope", `with (scope) { return (${code}); }`)(scope);
}

/** یک صفحهٔ «گزارش‌ها» روی [seed]؛ [act] گام‌ها را اجرا می‌کند و پس از هر گام کلیدهای ذخیره را برمی‌گرداند. */
function session(seed) {
  const store = new Map(Object.entries(seed));
  let page = null;
  let simple = null;
  const props = { transactions: [], accounts: [], loans: [], installments: [] };

  const renderSimple = () => { simple.tree = simple.env.render(simple.component, props); };
  const renderPage = () => {
    page.tree = page.env.render(page.component, props);
    let showsSimple = false;
    walk(page.tree, (n) => { if (typeName(n) === "rq") showsSimple = true; });
    if (showsSimple && !simple) {
      const env = runtime();
      simple = { env, component: compile(src.rq, store, env.M), tree: null };
      renderSimple();
    } else if (!showsSimple) {
      simple = null;
    }
  };
  const mount = () => {
    const env = runtime();
    page = { env, component: compile(src.aq, store, env.M), tree: null };
    simple = null;
    renderPage();
  };
  const buttons = (tree) => {
    const out = [];
    walk(tree, (n) => { if (n.type === "button" && n.props.onClick) out.push(n); });
    return out;
  };
  const clickWhere = (tree, pred, what) => {
    const b = buttons(tree).find(pred);
    if (!b) throw new Error(`button not found: ${what}`);
    b.props.onClick();
  };
  const needSimple = (what) => { if (!simple) throw new Error(`${what}: simple report not mounted`); };
  const actions = {
    open: () => mount(),
    mode: (arg) => {
      clickWhere(page.tree, (b) => textOf(b) === (arg === "advanced" ? "پیشرفته" : "ساده"), `mode ${arg}`);
      renderPage();
    },
    previous: () => {
      needSimple("previous");
      clickWhere(simple.tree, (b) => String(b.props.onClick).includes("ns(L,-7)") && textOf(b) === "", "previous");
      renderSimple();
    },
    next: () => {
      needSimple("next");
      clickWhere(simple.tree, (b) => String(b.props.onClick).includes("ns(L,7)") && textOf(b) === "", "next");
      renderSimple();
    },
    side: (arg) => {
      needSimple("side");
      clickWhere(simple.tree, (b) => textOf(b) === (arg === "income" ? "درآمد" : "هزینه"), `side ${arg}`);
      renderSimple();
    },
    chart: (arg) => {
      needSimple("chart");
      clickWhere(simple.tree, (b) => String(b.props.onClick).includes(`f("${arg}")`) && !String(b.props.onClick).includes("k("), `chart ${arg}`);
      renderSimple();
    },
    breakdown: (arg) => {
      needSimple("breakdown");
      clickWhere(simple.tree, (b) => String(b.props.onClick).replace(/\s/g, "") === `()=>p("${arg}")`, `breakdown ${arg}`);
      renderSimple();
    },
    period: (arg) => {
      needSimple("period");
      clickWhere(simple.tree, (b) => String(b.props.onClick).replace(/\s/g, "") === "()=>_(!0)", "period sheet");
      renderSimple();
      clickWhere(simple.tree, (b) => String(b.props.onClick).includes(`k("${arg}")`), `period ${arg}`);
      renderSimple();
    },
    custom: (arg) => {
      needSimple("custom");
      let picker = null;
      walk(simple.tree, (n) => { if (typeName(n) === "ul") picker = n; });
      if (!picker) throw new Error("ul not found");
      picker.props.onConfirm(arg.start, arg.end);
      renderSimple();
    },
  };
  const snapshot = () => {
    const out = {};
    KEYS.forEach((k) => { if (store.has(k)) out[k] = store.get(k); });
    return out;
  };
  return {
    act(name, arg) {
      if (!actions[name]) throw new Error(`unknown action ${name}`);
      actions[name](arg);
      return { simpleShown: !!simple, storage: snapshot() };
    },
  };
}

function scenario(name, seed, steps) {
  const s = session(seed);
  return {
    name,
    seed,
    steps: steps.map(([action, arg]) => ({ action, arg: arg === undefined ? null : arg, after: s.act(action, arg) })),
  };
}

function build() {
  const scenarios = [
    scenario("fresh-open", {}, [["open"]]),
    scenario("fresh-advanced-open", { "hesabno:reportsMode": "advanced" }, [["open"], ["mode", "simple"], ["mode", "advanced"]]),
    scenario("monthly-navigation", { "hesabno:simpleReports_year": "1405", "hesabno:simpleReports_month": "12" }, [
      ["open"], ["next"], ["next"], ["previous"], ["previous"], ["previous"], ["side", "income"], ["chart", "daily"], ["breakdown", "chart"],
      ["open"], ["breakdown", "list"], ["chart", "compare"], ["side", "expense"],
    ]),
    scenario("weekly-and-daily", { "hesabno:simpleReports_currentDateStr": "1405/9/3" }, [
      ["open"], ["period", "weekly"], ["previous"], ["next"], ["next"], ["period", "daily"], ["previous"], ["previous"],
      ["chart", "daily"], ["period", "yearly"], ["previous"], ["chart", "daily"], ["period", "daily"], ["period", "monthly"],
    ]),
    scenario("daily-chart-normalised", {
      "hesabno:simpleReports_periodType": "daily",
      "hesabno:simpleReports_chartMode": "daily",
      "hesabno:simpleReports_currentDateStr": "1405/01/01",
    }, [["open"], ["previous"], ["next"], ["next"]]),
    scenario("custom-range", {}, [
      ["open"], ["period", "weekly"],
      ["custom", { chip: "yearStart", start: "1405/01/01", end: TODAY }],
      ["previous"], ["next"],
      ["open"],
      ["custom", { chip: "today", start: TODAY, end: TODAY }],
      ["period", "monthly"],
    ]),
    scenario("invalid-stored-values", {
      "hesabno:reportsMode": "foo",
      "hesabno:reports_dateFilter": "week",
      "hesabno:simpleReports_periodType": "bogus",
      "hesabno:simpleReports_year": "abc",
      "hesabno:simpleReports_month": "13",
      "hesabno:simpleReports_currentDateStr": "1405-09-01",
      "hesabno:simpleReports_customRange": "{broken",
      "hesabno:simpleReports_activeTab": "Income",
      "hesabno:simpleReports_chartMode": "weekly",
      "hesabno:simpleReports_breakdownView": "grid",
    }, [["open"], ["mode", "simple"], ["mode", "simple"]]),
    scenario("lenient-stored-values", {
      "hesabno:reportsMode": "simple",
      "hesabno:reports_dateFilter": "quarter",
      "hesabno:simpleReports_periodType": "yearly",
      "hesabno:simpleReports_year": " 1399.7",
      "hesabno:simpleReports_month": "07abc",
      "hesabno:simpleReports_currentDateStr": "1404/12/29",
      "hesabno:simpleReports_customRange": "{ \"start\" : \"1404/12/01\", \"end\" : \"1405/01/15\", \"note\": \"x\" }",
      "hesabno:simpleReports_activeTab": "income",
      "hesabno:simpleReports_chartMode": "daily",
      "hesabno:simpleReports_breakdownView": "chart",
    }, [["open"], ["next"], ["period", "monthly"], ["mode", "advanced"], ["open"], ["mode", "simple"]]),
    scenario("date-filter-kept", { "hesabno:reports_dateFilter": "all", "hesabno:reportsMode": "advanced" }, [["open"], ["open"]]),
    scenario("date-filter-month", { "hesabno:reports_dateFilter": "month" }, [["open"]]),
    scenario("date-filter-empty", { "hesabno:reports_dateFilter": "" }, [["open"]]),
  ];

  // B123: `appDate()` در 142.
  const appDate = (stored) => {
    // eslint-disable-next-line no-new-func
    const window = { __safeGet: (k) => (k === "hesabno:simpleReports_currentDateStr" ? stored : null), __safeSet: () => {} };
    return new Function("window", "Intl", `${src.appDate} return appDate();`)(
      window,
      { DateTimeFormat: function () { return { formatToParts: () => [{ type: "year", value: "1405" }, { type: "month", value: "09" }, { type: "day", value: "19" }] }; } },
    );
  };
  const bugs = [
    {
      name: "B123-settlement-default-follows-report-date",
      today: TODAY,
      cases: [null, "1405/07/02", "1404/12/29", "1405/9/3", "bad"].map((stored) => ({ stored, webViewAppDate: appDate(stored) })),
    },
  ];
  return { today: TODAY, keys: KEYS, scenarios, bugs };
}

function output() {
  return `${JSON.stringify(build(), null, 2)}\n`;
}

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, output());
    console.log(`wrote ${path.relative(root, OUTPUT)}`);
  } else {
    process.stdout.write(output());
  }
}

module.exports = { OUTPUT, output, build };
