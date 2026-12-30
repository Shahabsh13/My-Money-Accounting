/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای «تنظیمات صفحه اول» و ترجیح‌های نمایشی خانه (فاز C، برش C-8b).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود:
 *  - `cl`/`dl` (ترتیب و پیش‌فرض ویجت‌ها) و بازهٔ `iN={…}` تا پیش از `,M9=` (برچسب‌ها و پنجرهٔ `jk`) با یک رندرکنندهٔ کوچک شبیه React
 *    (هوک‌های `useState`/`useEffect`/`useMemo`/`useRef`، درخت `jsx`) و `localStorage` درون‌حافظه؛
 *  - دو ورودی پنجره: ردیف «تنظیمات صفحه اول» صفحهٔ `Rq` (مقدار آغازین `ke` با حذف `chartTrend`، `onSave` = `Ce` با پیام سراسری
 *    «تنظیمات صفحه اول به‌روزرسانی شد.») و منوی «…» ویجت خانه ← «مدیریت» (`K = {...dl, ...ge}` با `ge` ریشه، `onSave` = `re` و
 *    پیام کوتاه محلی خانه `W`)؛
 *  - «حذف» منوی «…» خانه (`ce`) و دکمهٔ تم سربرگ (`N` ریشه با `pg` و پیام سراسری).
 * گام‌ها همان کنش کاربرند (`onClick` دکمه‌ها، کشیدن با `onDragStart`/`onDrop` و لمسی با `onTouchStart`/`onTouchMove`/`onTouchEnd`).
 * پس از هر گام نمای پنجره (ردیف‌های فعال/غیرفعال با شماره، برچسب، توضیح، وضعیت دکمه‌های بالا/پایین و ردیف‌هایی که اسکریپت 095 با
 * برچسب پنهان می‌کند)، پیام‌های کوتاه و کلیدهای ذخیره ثبت می‌شوند. آزمون JVM (`HomeWidgetsWriteRulesTest`) همان گام‌ها را روی
 * قواعد/ViewModel Native اجرا می‌کند. فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد.
 *
 *   node tools/js/native-home-widgets-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-home-widgets-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const SCRIPT_095 = path.join(root, "webview-reference/assets/src/scripts/095-hesabno-remove-fixed-widgets.js");
const OUTPUT = path.join(root, "app/src/test/resources/home/js-home-widgets-fixtures.json");

const KEYS = ["hesabno:homeWidgets", "hesabno:theme"];

function cut(text, start, end, what) {
  const i = text.indexOf(start);
  const j = i < 0 ? -1 : text.indexOf(end, i);
  if (i < 0 || j < 0) throw new Error(`${what} not found`);
  return text.substring(i, j);
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  return {
    clDl: cut(text, "const cl=[", ",Lj={", "cl/dl").replace(/^const /, ""),
    jk: cut(text, "iN={", ",M9=({hidden:t", "iN/jk"),
    // `ce`/`re` خانه (M9) تا پیش از `,K=M.useMemo(`.
    homeHandlers: cut(text, "ce=we=>{const Ge={...K", ",K=M.useMemo(", "ce/re"),
    rootInit: cut(text, "()=>{try{const L=__safeGet(\"hesabno:homeWidgets\");if(L)return{...dl,...JSON.parse(L)}}catch{}return dl}", "),le=L=>{", "root ge"),
    settingsInit: cut(text, "()=>{if(c)return c;try{const ge=__safeGet(\"hesabno:homeWidgets\")", ");$u.useMemo", "Rq ke"),
    settingsSave: cut(text, "Ce=ge=>{Ee(ge),u&&u(ge);", ";const hnSecurityPinReady", "Rq Ce"),
    themeInit: cut(text, "()=>{try{return __safeGet(\"hesabno:theme\")===\"light\"?\"light\":\"dark\"}catch{return\"dark\"}}", "),N=()=>{", "theme init"),
    themeToggle: cut(text, "N=()=>{const L=b===\"light\"?\"dark\":\"light\";", ",[y,j]=M.useState(()=>m9())", "theme toggle"),
    fixed: (() => {
      const t = fs.readFileSync(SCRIPT_095, "utf8");
      // eslint-disable-next-line no-new-func
      return new Function(`${cut(t, "var fixedKeys", "var sanitize", "095 keys")} return { keys: fixedKeys, labels: hiddenLabels };`)();
    })(),
  };
}

const src = load();

/* ---------- رندرکنندهٔ کوچک (همان C-8) ---------- */
const Fragment = Symbol("Fragment");
function makeRuntime() {
  const slots = new Map();
  const effectDeps = new Map();
  let current = null;
  let index = 0;
  let pending = [];
  let dirty = false;
  const same = (a, b) => a && b && a.length === b.length && a.every((x, i) => Object.is(x, b[i]));
  const hooks = {
    useState(init) {
      const key = current; const i = index++;
      const arr = slots.get(key) || []; slots.set(key, arr);
      if (!(i in arr)) arr[i] = typeof init === "function" ? init() : init;
      const set = (v) => { const next = typeof v === "function" ? v(arr[i]) : v; if (!Object.is(next, arr[i])) { arr[i] = next; dirty = true; } };
      return [arr[i], set];
    },
    useEffect(fn, deps) {
      const key = `${current}#${index++}`;
      const old = effectDeps.get(key);
      if (!deps || !same(old, deps)) { effectDeps.set(key, deps); pending.push(fn); }
    },
    useMemo(fn) { index++; return fn(); },
    useCallback(fn) { index++; return fn; },
    useRef(v) { const key = current; const i = index++; const arr = slots.get(key) || []; slots.set(key, arr); if (!(i in arr)) arr[i] = { current: v }; return arr[i]; },
  };
  const jsx = (type, props) => ({ type, props: props || {} });
  const e = { jsx, jsxs: jsx, Fragment };
  function render(node, p) {
    if (node == null || typeof node === "boolean") return null;
    if (Array.isArray(node)) return node.map((n, i) => render(n, `${p}.${i}`));
    if (typeof node !== "object") return String(node);
    if (node.type === Fragment) return render(node.props.children, `${p}f`);
    if (typeof node.type === "function") {
      const saved = [current, index];
      current = `${p}/${node.type.__id || (node.type.__id = Math.random().toString(36).slice(2))}`; index = 0;
      const out = node.type(node.props);
      const r = render(out, `${current}>`);
      [current, index] = saved;
      return { type: "#component", props: node.props, children: r };
    }
    return { type: node.type, props: node.props, children: render(node.props.children, `${p}>`) };
  }
  function run(rootFn) {
    let tree;
    for (let guard = 0; guard < 20; guard++) {
      dirty = false; pending = [];
      current = "root"; index = 0;
      tree = render(rootFn(), "r");
      const effects = pending; pending = [];
      effects.forEach((fn) => fn());
      if (!dirty) return tree;
    }
    throw new Error("render loop");
  }
  return { hooks, e, run };
}

function walk(node, fn, out = []) {
  if (node == null || typeof node === "string") return out;
  if (Array.isArray(node)) { node.forEach((n) => walk(n, fn, out)); return out; }
  if (fn(node)) out.push(node);
  walk(node.children, fn, out);
  return out;
}
const textOf = (node) => {
  if (node == null) return "";
  if (typeof node === "string") return node;
  if (Array.isArray(node)) return node.map(textOf).join("");
  return textOf(node.children);
};
const cls = (n) => String((n.props && n.props.className) || "");

/** یک جلسهٔ تازه با [seed] (کلید ← مقدار خام): ریشه (`ge`، `b`)، خانه (`K`, `ce`, `re`, `W`) و صفحهٔ تنظیمات (`ke`, `Ce`). */
function session(seed) {
  const store = new Map(Object.entries(seed));
  const toasts = [];
  const rt = makeRuntime();
  const stub = () => null;
  const te = (t) => { if (t == null) return ""; const n = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"]; return String(t).replace(/\d/g, (a) => n[parseInt(a, 10)]); };
  const get = (k) => (store.has(k) ? store.get(k) : null);
  const set = (k, v) => { store.set(k, String(v)); };
  const icons = ["fg", "Ut", "Zs", "rk", "ig", "og", "qA", "Js", "Pt"];
  // eslint-disable-next-line no-new-func
  const doc = {};
  const defs = new Function("e", "M", "te", "__safeGet", "document", ...icons,
    `let cl,dl,iN,jk;${src.clDl};${src.jk};return {cl,dl,iN,jk};`)(rt.e, rt.hooks, te, get, doc, ...icons.map(() => stub));
  const { cl, dl, jk } = defs;
  // eslint-disable-next-line no-new-func
  const rootInit = new Function("__safeGet", "dl", `return (${src.rootInit})();`);
  // eslint-disable-next-line no-new-func
  const settingsInit = new Function("__safeGet", "dl", "c", `return (${src.settingsInit})();`);
  // eslint-disable-next-line no-new-func
  const themeInit = new Function("__safeGet", `return (${src.themeInit})();`);

  // ---- ریشه ----
  let ge = rootInit(get, dl);
  let theme = themeInit(get);
  const Pe = (t) => toasts.push({ text: t, scope: "global" });
  const le = (L) => { ge = L; try { set("hesabno:homeWidgets", JSON.stringify(L)); } catch (x) { /* مثل WebView */ } };
  // eslint-disable-next-line no-new-func
  const toggleTheme = new Function("ctx", "__safeSet", "pg", "Pe", `let b=ctx.b;const g=(v)=>{ctx.b=v};const ${src.themeToggle};return N;`);
  const themeCtx = { get b() { return theme; }, set b(v) { theme = v; } };

  // ---- خانه (M9) ----
  const W = (t) => toasts.push({ text: t, scope: "home" });
  const home = () => {
    const K = { ...dl, ...ge };
    // eslint-disable-next-line no-new-func
    const h = new Function("K", "f", "W", "__safeSet", "JSON", `let ce,re;${src.homeHandlers};return {ce,re};`)(K, le, W, set, JSON);
    return { K, ...h };
  };

  // ---- صفحهٔ تنظیمات (Rq): `ke` یک‌بار هنگام mount ----
  let ke = null;
  const settingsSave = (ge2) => {
    // eslint-disable-next-line no-new-func
    new Function("ge", "Ee", "u", "__safeSet", "xe", "JSON", `const ${src.settingsSave};Ce(ge);`)(ge2, (v) => { ke = v; }, le, set, Pe, JSON);
  };

  // ---- پنجرهٔ jk ----
  let dialogProps = null;
  let tree = null;
  const draw = () => { tree = dialogProps ? rt.run(() => rt.e.jsx(jk, dialogProps)) : null; };
  const open = (from) => {
    if (from === "settings") {
      ke = settingsInit(get, dl, null);
      dialogProps = { open: true, onClose: () => { dialogProps = null; }, homeWidgets: ke, onSave: (v) => { settingsSave(v); dialogProps = null; }, onToast: Pe };
    } else {
      const h = home();
      dialogProps = { open: true, onClose: () => { dialogProps = null; }, homeWidgets: h.K, config: h.K, onSave: h.re, onToast: W };
    }
    draw();
  };
  const find = (pred, what) => { const r = walk(tree, pred); if (!r.length) throw new Error(`not found: ${what}`); return r; };
  const fire = (node, name, event) => { node.props[name](event); if (dialogProps) draw(); else tree = null; };
  const activeRow = (key) => find((n) => n.props && n.props["data-widget-key"] === key, `row ${key}`)[0];
  // کلید ردیف غیرفعال: از برچسب (iN) یا متن خام.
  const rowKey = (n) => {
    const label = textOf(walk(n, (s) => s.type === "span" && cls(s).includes("font-bold block truncate"))[0]);
    const hit = Object.entries(defs.iN).find(([, v]) => v.label === label);
    return hit ? hit[0] : label;
  };
  const dataTransfer = () => { const d = {}; return { setData: (k, v) => { d[k] = v; }, getData: (k) => d[k] || "", effectAllowed: "", dropEffect: "" }; };
  const scrollBox = () => find((n) => n.type === "div" && n.props.onTouchMove, "scroll box")[0];

  const dialog = () => {
    if (!tree) return null;
    const hidden = (label) => src.fixed.labels.indexOf(label.trim()) !== -1;
    const active = walk(tree, (n) => n.type === "div" && n.props["data-widget-key"]).map((n) => {
      const spans = walk(n, (s) => s.type === "span");
      const label = textOf(spans.find((s) => cls(s).includes("font-bold block truncate")));
      const desc = textOf(spans.find((s) => cls(s).includes("block line-clamp-1")));
      const number = textOf(spans.find((s) => cls(s).startsWith("w-5.5 h-5.5")));
      const buttons = walk(n, (b) => b.type === "button");
      const up = buttons.find((b) => b.props.title === "انتقال به بالا");
      const down = buttons.find((b) => b.props.title === "انتقال به پایین");
      return { key: n.props["data-widget-key"], number, label, desc, upDisabled: !!up.props.disabled, downDisabled: !!down.props.disabled, hidden: hidden(label) };
    });
    const inactiveRows = walk(tree, (n) => n.type === "div" && cls(n).startsWith("flex items-center justify-between p-2.5 rounded-2xl border border-stone-800/80"));
    const inactive = inactiveRows.map((n) => {
      const spans = walk(n, (s) => s.type === "span");
      const label = textOf(spans.find((s) => cls(s).includes("font-bold block truncate")));
      const desc = textOf(spans.find((s) => cls(s).includes("block line-clamp-1")));
      return { key: rowKey(n), label, desc, hidden: hidden(label) };
    });
    const counts = walk(tree, (n) => n.type === "span" && cls(n).includes("font-mono text-[10px] font-bold")).map(textOf);
    const empties = walk(tree, (n) => n.type === "div" && cls(n).includes("border-dashed")).map(textOf);
    return { activeCount: counts[0], inactiveCount: counts[1], active, inactive, empty: empties };
  };
  const snapshot = () => {
    const storage = {};
    for (const k of KEYS) if (store.has(k)) storage[k] = store.get(k);
    return { dialog: dialog(), toasts: toasts.splice(0), storage };
  };
  const steps = {
    openSettings: () => open("settings"),
    openHome: () => open("home"),
    up: (key) => fire(walk(activeRow(key), (b) => b.type === "button" && b.props.title === "انتقال به بالا")[0], "onClick", {}),
    down: (key) => fire(walk(activeRow(key), (b) => b.type === "button" && b.props.title === "انتقال به پایین")[0], "onClick", {}),
    remove: (key) => fire(walk(activeRow(key), (b) => b.type === "button" && b.props.title === "حذف از داشبورد و انتقال به لیست پایین")[0], "onClick", {}),
    add: (key) => {
      const row = walk(tree, (n) => n.type === "div" && cls(n).startsWith("flex items-center justify-between p-2.5 rounded-2xl border border-stone-800/80"))
        .find((n) => rowKey(n) === key);
      if (!row) throw new Error(`no inactive ${key}`);
      fire(walk(row, (b) => b.type === "button")[0], "onClick", {});
    },
    // کشیدن با موس: onDragStart روی دستگیره، onDragOver/onDrop روی ردیف مقصد.
    drag: ([from, to]) => {
      const dt = dataTransfer();
      const handle = walk(activeRow(from), (n) => n.props && n.props.draggable)[0];
      fire(handle, "onDragStart", { dataTransfer: dt });
      fire(activeRow(to), "onDragOver", { preventDefault() {}, dataTransfer: dt });
      fire(activeRow(to), "onDrop", { preventDefault() {}, dataTransfer: dt });
    },
    // کشیدن لمسی: onTouchStart دستگیره، onTouchMove جعبهٔ اسکرول (elementFromPoint ← ردیف مقصد)، onTouchEnd.
    touchDrag: ([from, to]) => {
      const handle = walk(activeRow(from), (n) => n.props && n.props.draggable)[0];
      fire(handle, "onTouchStart", {});
      doc.elementFromPoint = () => ({ closest: () => ({ getAttribute: () => to }) });
      fire(scrollBox(), "onTouchMove", { touches: [{ clientX: 0, clientY: 0 }] });
      delete doc.elementFromPoint;
      fire(scrollBox(), "onTouchEnd", {});
    },
    reset: () => fire(find((n) => n.type === "button" && n.props.title === "بازنشانی به چیدمان اولیه", "reset")[0], "onClick", {}),
    save: () => fire(find((n) => n.type === "button" && textOf(n) === "تأیید و ذخیره تنظیمات", "save")[0], "onClick", {}),
    close: () => fire(find((n) => n.type === "button" && cls(n).startsWith("p-1.5 rounded-xl bg-stone-800"), "close")[0], "onClick", {}),
    removeFromHome: (key) => home().ce(key),
    toggleTheme: () => toggleTheme(themeCtx, set, () => null, Pe)(),
  };
  return { steps, snapshot, cl, dl, iN: defs.iN };
}

/** اجرای یک سناریو: [seed] و گام‌ها `[name, arg?]`؛ هر گام با نمای پس از آن. */
function scenario(name, seed, list, note) {
  const s = session(seed);
  const start = s.snapshot();
  const out = { name, seed, start, steps: [] };
  if (note) out.note = note;
  for (const [step, arg] of list) {
    s.steps[step](arg);
    out.steps.push({ step, arg: arg === undefined ? null : arg, after: s.snapshot() });
  }
  return out;
}

/** مقدار ذخیره‌شدهٔ پس از پاک‌سازی آغازین 000b/095 (سه ویجت ثابت false و بیرون از ترتیب). */
const sanitized = (config) => {
  const c = { ...config };
  for (const k of src.fixed.keys) c[k] = false;
  if (Array.isArray(c.order)) c.order = c.order.filter((k) => src.fixed.keys.indexOf(k) === -1);
  return JSON.stringify(c);
};
const fresh = sanitized({});
const custom = sanitized({
  receivablesPayables: true, todayExpenses: true, todayIncomes: true, chartCategoryBars: false, chartDonut: true, shortcuts: true, recurring: false,
  loansCard: true, banksCard: false, recentTransactions: true,
  order: ["recentTransactions", "todayExpenses", "chartDonut", "receivablesPayables", "shortcuts", "loansCard", "banksCard", "chartCategoryBars", "recurring"],
});
const allOff = sanitized({ receivablesPayables: false, todayExpenses: false, todayIncomes: false, chartCategoryBars: false, chartDonut: false, shortcuts: false,
  recurring: false, loansCard: false, banksCard: false, recentTransactions: false });

const scenarios = [
  scenario("settings-move-save", { "hesabno:homeWidgets": fresh }, [["openSettings"], ["down", "receivablesPayables"], ["up", "chartDonut"], ["remove", "shortcuts"],
    ["add", "shortcuts"], ["remove", "loansCard"], ["drag", ["recentTransactions", "todayExpenses"]], ["touchDrag", ["chartCategoryBars", "receivablesPayables"]], ["save"]]),
  scenario("settings-custom-close", { "hesabno:homeWidgets": custom }, [["openSettings"], ["remove", "chartDonut"], ["close"], ["openSettings"]]),
  scenario("settings-today-pair", { "hesabno:homeWidgets": custom }, [["openSettings"], ["remove", "todayExpenses"], ["add", "todayExpenses"], ["remove", "todayExpenses"], ["save"]]),
  scenario("settings-all-off", { "hesabno:homeWidgets": allOff }, [["openSettings"], ["add", "banksCard"], ["add", "chartDonut"], ["up", "chartDonut"], ["save"]]),
  scenario("home-manage-save", { "hesabno:homeWidgets": custom }, [["openHome"], ["down", "recentTransactions"], ["remove", "receivablesPayables"], ["add", "recurring"], ["save"]]),
  scenario("home-remove-widgets", { "hesabno:homeWidgets": custom }, [["removeFromHome", "chartDonut"], ["removeFromHome", "todayExpenses"], ["removeFromHome", "todayIncomes"],
    ["openHome"], ["close"]]),
  scenario("theme-toggle", {}, [["toggleTheme"], ["toggleTheme"], ["toggleTheme"]]),
  scenario("theme-toggle-light", { "hesabno:theme": "light" }, [["toggleTheme"]]),
  scenario("theme-toggle-unknown", { "hesabno:theme": "sepia" }, [["toggleTheme"]]),
];

/** رفتارهای WebView که Native عمداً اصلاح می‌کند (B120…)؛ آزمون JVM هر کدام را صریح می‌سنجد. */
const bugs = [
  scenario("B120-fixed-widgets-counted", { "hesabno:homeWidgets": fresh }, [["openSettings"], ["reset"], ["remove", "todayExpenses"], ["save"]],
    "WebView: سه ویجت ثابت (پیامبانک، چک‌ها، دسترسی سریع) را 095 فقط با برچسب پنهان می‌کند؛ در شمار «سایر ویجت‌ها» هستند (پیام «تمام ویجت‌ها فعال‌اند» هرگز نمی‌آید)، «پیش‌فرض» آن‌ها را روشن و جزو «فعال» می‌کند (شماره‌ها ۱، ۴، ۵… می‌پرند) و «ذخیره» true می‌نویسد."),
  scenario("B121-unknown-keys-listed", {
    "hesabno:homeWidgets": JSON.stringify({ ...JSON.parse(fresh), chartTrend: true, todayIncomes: true,
      order: ["chartTrend", "receivablesPayables", "todayIncomes", "todayExpenses", "legacyWidget", "chartCategoryBars", "chartDonut", "shortcuts", "recurring", "loansCard", "banksCard", "recentTransactions"] }),
  }, [["openHome"], ["save"], ["openSettings"]],
    "WebView: کلید حذف‌شدهٔ chartTrend (از منوی «…» خانه)، todayIncomes و کلید ناشناخته در ترتیب ذخیره‌شده با نام خام و «ویجت داشبورد» فهرست می‌شوند؛ صفحهٔ خانه هیچ‌کدام را جدا رسم نمی‌کند."),
  scenario("B120-no-stored-value", {}, [["openSettings"], ["remove", "recentTransactions"], ["save"]],
    "WebView بی مقدار ذخیره‌شده (پیش از پاک‌سازی 000b/095): سه ویجت ثابت روشن، پنهان ولی شمرده و در ترتیب فعال‌ها؛ «ذخیره» آن‌ها را true می‌نویسد."),
  scenario("B120-broken-json", { "hesabno:homeWidgets": "{oops" }, [["openSettings"], ["down", "receivablesPayables"], ["save"]],
    "WebView: ذخیرهٔ خراب ⇒ dl؛ «پایین» نخستین ردیف آن را با ویجت ثابت پنهان «پیامبانک» جابه‌جا می‌کند (ترتیب دیدنی عوض نمی‌شود)."),
  scenario("B120-home-remove-fresh", {}, [["removeFromHome", "banksCard"], ["openSettings"]],
    "WebView: «حذف» منوی «…» بی مقدار ذخیره‌شده `{...dl}` را با سه ویجت ثابت true می‌نویسد."),
];

function output() {
  return `${JSON.stringify({ cl: session({}).cl, dl: session({}).dl, iN: session({}).iN, fixed: src.fixed, scenarios, bugs }, null, 1)}\n`;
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

module.exports = { OUTPUT, output };
