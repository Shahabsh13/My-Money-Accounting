/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای نوشتن‌های «سال مالی و دوره‌ها» (فاز C، برش C-9 بخش ۱).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود: کامپوننت کامل `Lq` با `vS`/`H4`/`Qh`/`Iq`/`B2`/`yS`/`G4`/`Bq` (بلوک `bS=…`)، دفترکل
 * واقعی (`gl`…`Nr`) و تاریخ‌یارها (`te`, `St`, `rn`, `Ot`…) با `Rt` و `Date.now` ثابت، روی یک اجراکنندهٔ کوچک React (useState/useMemo/
 * useEffect) و JSX ساختگی که درخت را نگه می‌دارد. «کاربر» روی همان درخت دکمه‌ها را می‌زند: «+» (`title="تعریف دوره مالی جدید"`)،
 * کادر عنوان (`onChange`)، انتخابگر بازه (`ul.onConfirm`)، یادداشت، «انصراف»/✕ و «ثبت دوره مالی» (`L`)، نوار «باز کردن/بستن
 * اتوماتیک…» و تیک «صحت مانده‌ها…»، و «بازگشایی مجدد سال مالی». پس از هر گام: `hesabno:fiscal_years`، `hesabno:active_fiscal_year_id`،
 * پیام‌ها (`onToast`)، پنجره‌های باز و پیش‌پرهای فرم ثبت می‌شوند. آزمون JVM (`FiscalYearsWriteRulesTest`) همان گام‌ها را روی
 * `FiscalYearsViewModel` + `EditFiscalYearsUseCase` + مخزن حافظه‌ای اجرا می‌کند. فقط دادهٔ ساختگی (سناریوی `main` fixture بند ۶)؛
 * WebView دست نمی‌خورد.
 *
 *   node tools/js/native-fiscal-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-fiscal-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "app/src/main/assets/src/scripts/067-inline.js");
const REFERENCE = path.join(root, "app/src/test/resources/fiscal/fiscal-reference.json");
const OUTPUT = path.join(root, "app/src/test/resources/fiscal/js-fiscal-write-fixtures.json");

const KEY_YEARS = "hesabno:fiscal_years";
const KEY_ACTIVE = "hesabno:active_fiscal_year_id";
const NOW = 1767000000000;

function between(text, start, end, from = 0) {
  const i = text.indexOf(start, from);
  if (i < 0) throw new Error(`not found: ${start}`);
  const j = text.indexOf(end, i + start.length);
  if (j < 0) throw new Error(`not found: ${end}`);
  return text.substring(i, j);
}

function load(today) {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const helpers = between(text, ",te=t=>{if(t==null)", ",xk=(t,s,n=1)=>").substring(1);
  const rt = between(helpers, "Rt=()=>{var t,s,n;", ",lr=(t,s)=>");
  const ledger = between(text, "sN=new WeakMap,gl=", ",v9=(t,s)=>{const n=new Map;for(const a ");
  const fiscal = between(text, 'bS="hesabno:fiscal_years"', ",Pq=[{");
  return { helpers: helpers.replace(rt, `Rt=()=>${JSON.stringify(today)}`), ledger, fiscal };
}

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
const stubsUsed = new Set();
const stub = (name) => {
  if (!named.has(name)) {
    const fn = function () { stubsUsed.add(String(name)); return null; };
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

function compile(src, store, M) {
  const get = (k) => (store.has(k) ? store.get(k) : null);
  const set = (k, v) => { store.set(k, String(v)); };
  // eslint-disable-next-line no-new-func
  const helpers = new Function("__safeGet", "__safeSet", `let ${src.helpers};return {te,St,rn,Rt,Ot,uk,Ze};`)(get, set);
  // eslint-disable-next-line no-new-func
  const ledger = new Function(`let ${src.ledger};return {gl,Nr};`)();
  let nextId = 5000;
  const FakeDate = function (...a) { return a.length ? new Date(...a) : new Date(NOW); };
  FakeDate.now = () => NOW;
  const provided = {
    M, e: E, ...helpers, ...ledger, __safeGet: get, __safeSet: set, __hesabnoNextId: () => nextId++, Date: FakeDate,
    console: { error: () => {}, log: () => {} },
  };
  const scope = new Proxy({}, {
    has: (t, key) => typeof key === "string" && (key in provided || !(key in globalThis)),
    get: (t, key) => (key in provided ? provided[key] : stub(key)),
  });
  // eslint-disable-next-line no-new-func
  return new Function("scope", `with (scope) { let ${src.fiscal}; return Lq; }`)(scope);
}

const reference = JSON.parse(fs.readFileSync(REFERENCE, "utf8")).scenarios;

/** صفحهٔ «دوره‌های مالی» روی سناریوی [base] با کلیدهای [seed]؛ [act] گام‌ها را اجرا و پس از هر گام وضعیت را برمی‌گرداند. */
function session(base, seed) {
  const src = load(base.today);
  const store = new Map(Object.entries(seed));
  const toasts = [];
  const props = {
    onBack: () => {},
    currency: "rial",
    accounts: base.accounts,
    transactions: base.transactions,
    onUpdateAccounts: () => { throw new Error("C-9 part 1 never updates accounts"); },
    onUpdateTransactions: () => { throw new Error("C-9 part 1 never updates transactions"); },
    onToast: (t) => toasts.push(t),
  };
  const env = runtime();
  const component = compile(src, store, env.M);
  let tree = null;
  const render = () => { tree = env.render(component, props); };
  const all = (pred) => { const out = []; walk(tree, (n) => { if (pred(n)) out.push(n); }); return out; };
  const one = (pred, what) => { const n = all(pred)[0]; if (!n) throw new Error(`not found: ${what}`); return n; };
  const button = (text) => one((n) => n.type === "button" && n.props.onClick && textOf(n).trim() === text, text);
  const dialog = (title) => all((n) => n.type === "h3" && textOf(n) === title).length > 0;
  const titleInput = () => all((n) => n.type === "input" && String(n.props.placeholder || "").startsWith("مثلاً سال مالی"))[0] || null;
  const notesInput = () => all((n) => n.type === "textarea" && n.props.placeholder === "توضیحات اختیاری...")[0] || null;
  const rangeButton = () => all((n) => n.type === "button" && n.props["data-fiscal-date-range"] === "manual")[0] || null;
  const actions = {
    open: () => render(),
    plus: () => { one((n) => n.type === "button" && n.props.title === "تعریف دوره مالی جدید", "+").props.onClick(); render(); },
    title: (v) => { titleInput().props.onChange({ target: { value: v } }); render(); },
    notes: (v) => { notesInput().props.onChange({ target: { value: v } }); render(); },
    range: (arg) => {
      rangeButton().props.onClick();
      render();
      one((n) => typeName(n) === "ul", "ul").props.onConfirm(arg.start, arg.end);
      render();
    },
    submit: () => { button("ثبت دوره مالی").props.onClick(); render(); },
    cancel: () => { button("انصراف").props.onClick(); render(); },
    close: () => {
      // ✕ سربرگ پنجرهٔ باز (دکمهٔ بی‌متن کنار عنوان).
      const header = one((n) => n.type === "div" && String(n.props.className || "").includes("border-b border-stone-800 pb-3"), "dialog header");
      let x = null;
      walk(header, (n) => { if (n.type === "button") x = n; });
      x.props.onClick();
      render();
    },
    bar: () => { button("باز کردن/بستن اتوماتیک سال های مالی").props.onClick(); render(); },
    check: (v) => { one((n) => n.type === "input" && n.props.type === "checkbox", "checkbox").props.onChange({ target: { checked: v } }); render(); },
    card: (i) => {
      const cards = all((n) => n.type === "div" && n.props.onClick && String(n.props.className || "").includes("cursor-pointer") && String(n.props.className || "").includes("rounded-2xl"));
      cards[i].props.onClick();
      render();
    },
    detailAutoClose: () => { button("بستن اتوماتیک سال مالیصفر شدن حساب‌های موقت، انتقال مانده‌های دائم و صدور اسناد").props.onClick(); render(); },
    reopen: () => { button("بازگشایی مجدد سال مالیباز کردن دوره جهت اصلاح فاکتورها و اسناد").props.onClick(); render(); },
  };
  const snapshot = () => {
    const raw = store.get(KEY_YEARS);
    const input = titleInput();
    const notes = notesInput();
    const range = rangeButton();
    let rangeText = null;
    if (range) {
      const spans = [];
      walk(range, (n) => { if (n.type === "span" && String(n.props.className || "").includes("font-mono")) spans.push(textOf(n)); });
      rangeText = spans;
    }
    return {
      fiscalYears: raw == null ? null : JSON.parse(raw),
      activeId: store.has(KEY_ACTIVE) ? store.get(KEY_ACTIVE) : null,
      toasts: toasts.splice(0),
      newPeriodOpen: dialog("تعریف دوره مالی جدید"),
      newPeriodForm: input ? {
        title: input.props.value,
        invalid: input.props["aria-invalid"] === "true",
        range: rangeText,
        notes: notes ? notes.props.value : null,
      } : null,
      autoCloseOpen: dialog("بستن اتوماتیک سال مالی"),
      autoCloseConfirmEnabled: dialog("بستن اتوماتیک سال مالی") ? !button("بستن و ایجاد دوره جدید").props.disabled : null,
      reopenOpen: dialog("بازگشایی سال مالی بسته‌شده"),
      reopenTitle: dialog("بازگشایی سال مالی بسته‌شده")
        ? textOf(one((n) => n.type === "strong" && String(n.props.className || "").includes("text-amber-300"), "reopen title"))
        : null,
    };
  };
  return {
    act(name, arg) {
      if (!actions[name]) throw new Error(`unknown action ${name}`);
      actions[name](arg);
      return snapshot();
    },
  };
}

function scenario(name, baseName, seed, steps) {
  const base = reference[baseName];
  const s = session(base, seed);
  return {
    name,
    base: baseName,
    today: base.today,
    seed,
    steps: steps.map(([action, arg]) => ({ action, arg: arg === undefined ? null : arg, after: s.act(action, arg) })),
  };
}

function mainSeed(overrides = {}) {
  const m = reference.main;
  return { [KEY_YEARS]: JSON.stringify(m.fiscalYears), [KEY_ACTIVE]: m.activeId, ...overrides };
}

function build() {
  const scenarios = [
    // «+» با پیش‌پر «سال مالی 1406» ⇒ «ثبت دوره مالی»: دورهٔ تازه در ابتدای آرایه، بقیه `status: "closed"` (isClosed دست نمی‌خورد)،
    // سال فعال = شناسهٔ تازه، پیام موفقیت.
    scenario("prefilled-submit", "main", mainSeed(), [["open"], ["plus"], ["submit"]]),
    // عنوان با فاصله، بازهٔ انتخابگر و یادداشت.
    scenario("custom-title-range-notes", "main", mainSeed(), [
      ["open"], ["plus"], ["title", "  دوره مالی تابستان ۱۴۰۶  "], ["range", { start: "1406/04/01", end: "1406/06/31" }],
      ["notes", "  دورهٔ آزمایشی  "], ["submit"],
    ]),
    // عنوان خالی/فقط فاصله ⇒ حلقهٔ صورتی و پیام، هیچ نوشتن؛ سپس عنوان درست ⇒ ثبت.
    scenario("empty-title-refused", "main", mainSeed(), [
      ["open"], ["plus"], ["title", "   "], ["submit"], ["title", ""], ["title", "دوره ۲"], ["submit"],
    ]),
    // «انصراف»/✕ چیزی نمی‌نویسد؛ یادداشت و حالت «ارسال‌شده» تا ثبت موفق می‌مانند، عنوان و بازه با «+» دوباره پیش‌پر می‌شوند.
    scenario("cancel-keeps-notes", "main", mainSeed(), [
      ["open"], ["plus"], ["title", ""], ["submit"], ["notes", "یادداشت مانده"], ["cancel"], ["plus"], ["title", ""], ["close"], ["plus"], ["submit"],
    ]),
    // بی هیچ دوره‌ای: `vS` پیش‌فرض `H4` را می‌سازد (و در WebView ذخیره می‌کند)؛ دورهٔ تازه + پیش‌فرض بسته‌شده.
    scenario("empty-storage", "main", {}, [["open"], ["plus"], ["submit"]]),
    // سال فعال بی‌رقم در عنوان (پیش‌فرض WebView «سال مالی 1» — اصلاح بند ۶ در Native: ۱۴۰۶).
    scenario("active-title-without-digits", "main", mainSeed({ [KEY_ACTIVE]: "fy-summer-open" , [KEY_YEARS]: JSON.stringify([
      { id: "fy-summer-open", title: "دوره مالی تابستان", startDate: "1405/04/01", endDate: "1405/06/31", isClosed: false, status: "active" },
      ...reference.main.fiscalYears.filter((y) => y.id !== "fy-1405"),
    ]) }), [["open"], ["plus"]]),
    // نوار پایین و «بستن اتوماتیک» جزئیات: پنجرهٔ تأیید؛ تیک دکمه را فعال می‌کند؛ ✕/«انصراف» تیک را پاک می‌کند (هیچ نوشتن).
    scenario("auto-close-dialog", "main", mainSeed(), [
      ["open"], ["bar"], ["check", true], ["cancel"], ["bar"], ["check", true], ["close"], ["card", 1], ["detailAutoClose"],
    ]),
    // دورهٔ بسته ⇒ «بازگشایی مجدد سال مالی» ⇒ پنجرهٔ تأیید با عنوان همان دوره؛ «انصراف» هیچ نمی‌نویسد.
    scenario("reopen-dialog", "main", mainSeed(), [["open"], ["card", 2], ["reopen"], ["cancel"]]),
  ];
  return { now: NOW, keys: [KEY_YEARS, KEY_ACTIVE], scenarios, stubs: [...stubsUsed].filter((n) => /^[a-z]/i.test(n)).sort() };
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
