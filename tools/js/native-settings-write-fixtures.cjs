/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای پنجره‌های نوشتنی «تنظیمات پایه» (فاز C، برش C-8).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود: بازهٔ `Fq=[…]` تا پیش از `,zq=` (فهرست قالب‌های ارقام `Fq`، برگهٔ `Oq`، ردیف
 * `Ql` و صفحهٔ `Rq` با پنجره‌های «قفل امنیتی برنامه»، «اعلان‌ها» و «چک وام و قسط») با یک رندرکنندهٔ کوچک شبیه React (هوک‌های
 * `useState`/`useEffect`/`useMemo`، درخت `jsx`) و `localStorage` درون‌حافظه رندر می‌شود. گام‌ها همان کنش کاربرند (`onChange`
 * کادرها و `onClick` دکمه‌ها روی عنصرهای درخت). زبانهٔ «چک وام و قسط» اسکریپت 075/076 (فهرست درون‌خطی روزها) هم با متن واقعی
 * فهرست گزینه‌ها و قاعدهٔ انتخاب آغازین 076 (از متن ردیف «اعلان‌ها») اجرا می‌شود؛ «تأیید» آن مثل 076 پنجرهٔ پنهان `checkAlert`
 * را باز می‌کند، گزینهٔ واقعی و «تأیید» واقعی 067 را می‌زند. پس از هر گام نمای پنجره، نشان ردیف‌ها، پیام‌های کوتاه و همهٔ
 * کلیدهای ذخیره ثبت می‌شوند. آزمون JVM (`SettingsWriteRulesTest`) همان گام‌ها را روی قواعد/ViewModel Native اجرا می‌کند.
 * فقط دادهٔ ساختگی؛ WebView دست نمی‌خورد. Native هرگز `hesabno:currency` را نمی‌خواند/نمی‌نویسد؛ این‌جا فقط مقدار ثابت "rial"
 * به `Rq` داده می‌شود تا برگهٔ `Oq` رندر شود.
 *
 *   node tools/js/native-settings-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-settings-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const SCRIPT_076 = path.join(root, "webview-reference/assets/src/scripts/076-hesabno-inline-check-alert-options-script.js");
const OUTPUT = path.join(root, "app/src/test/resources/settings/js-settings-write-fixtures.json");

const KEYS = ["hesabno:lock", "hesabno:pin", "hesabno:biometric", "hesabno:permissions", "hesabno:reminder", "hesabno:reminderTime",
  "hesabno:checkAlertDays", "hesabno:numFormat", "hesabno:number_format"];

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const start = text.indexOf("Fq=[{id:\"comma\"");
  const end = text.indexOf(",zq=({onBack:t", start);
  if (start < 0 || end < 0) throw new Error("Fq…Rq range not found");
  const code = text.substring(start, end);
  const t76 = fs.readFileSync(SCRIPT_076, "utf8");
  const opts = t76.substring(t76.indexOf("var options = ["), t76.indexOf("];", t76.indexOf("var options = [")) + 2);
  const selStart = t76.indexOf("var selected = ");
  const sel = t76.substring(selStart, t76.indexOf(";", selStart) + 1);
  if (!opts || selStart < 0) throw new Error("076 parts not found");
  // eslint-disable-next-line no-new-func
  const options76 = new Function(`${opts} return options;`)();
  // eslint-disable-next-line no-new-func
  const selected76 = new Function("rowText", `${sel} return selected;`);
  return { code, options76, selected76 };
}

const { code, options76, selected76 } = load();

/* ---------- رندرکنندهٔ کوچک ---------- */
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

/** یک جلسهٔ تازهٔ `Rq` با [seed] (کلید ← مقدار خام). */
function session(seed) {
  const store = new Map(Object.entries(seed));
  const invalid = new Set();
  const toasts = [];
  const bridge = [];
  const rt = makeRuntime();
  const stub = () => null;
  const document = { getElementById: (id) => ({ setAttribute: (k) => { if (k === "data-hesabno-invalid") invalid.add(id); } }) };
  const window = {
    __hesabnoRequestNotificationPermission: () => bridge.push("requestNotificationPermission"),
    __hesabnoGetReminderCustomText: () => ({ title: "t", body: "b" }),
    HnBridge: { saveDailyReminderConfig: (on, time) => bridge.push(`saveDailyReminderConfig:${on}:${time}`) },
  };
  const names = ["fg", "pb", "Xj", "rh", "Ut", "Pt", "Yr", "Zt", "X0", "dg", "J6", "Zj", "Kj"];
  const te = (t) => { if (t == null) return ""; const n = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"]; return String(t).replace(/\d/g, (a) => n[parseInt(a, 10)]); };
  // eslint-disable-next-line no-new-func
  const factory = new Function("e", "M", "$u", "te", "__safeGet", "__safeSet", "document", "window", "dl", "cl", "jk", "mk", "pk", "pg", ...names,
    `let Fq,Oq,Ql,Rq;${code};return Rq;`);
  const Rq = factory(rt.e, rt.hooks, rt.hooks, te,
    (k) => (store.has(k) ? store.get(k) : null), (k, v) => { store.set(k, String(v)); },
    document, window, { order: [] }, [], stub, stub, stub, stub, ...names.map(() => stub));
  const props = { onBack() {}, currency: "rial", onChangeCurrency() {}, hiddenAmounts: false, onToggleHiddenAmounts() {}, onToast: (t) => toasts.push(t),
    homeWidgets: null, onSaveHomeWidgets() {}, userProfile: null, onOpenProfile() {}, currentTheme: "dark", onThemeChange() {} };
  let tree = rt.run(() => rt.e.jsx(Rq, props));
  let inline = null; // زبانهٔ «چک وام و قسط» 075/076
  let tab = "daily";
  const find = (pred, what) => { const r = walk(tree, pred); if (!r.length) throw new Error(`not found: ${what}`); return r; };
  const byId = (id) => find((n) => n.props && n.props.id === id, id)[0];
  const byText = (type, t) => find((n) => n.type === type && textOf(n).trim() === t, t).pop();
  const fire = (node, name, event) => { node.props[name](event); tree = rt.run(() => rt.e.jsx(Rq, props)); };
  const target = (id, extra) => ({ ...extra, removeAttribute: (k) => { if (k === "data-hesabno-invalid") invalid.delete(id); } });
  const rows = () => walk(tree, (n) => n.type === "#component" && n.props && n.props.valueBadge !== undefined && n.props.id).map((n) => ({ id: n.props.id, badge: n.props.valueBadge }));
  const dialog = () => {
    const sec = walk(tree, (n) => n.props && n.props["data-hesabno-security-settings"] === "true")[0];
    if (sec) {
      const lock = byId("hesabno-security-lock-toggle");
      const out = { kind: "security", lock: lock.props.checked };
      if (lock.props.checked) {
        const pin = byId("hesabno-security-pin-input");
        const conf = byId("hesabno-security-pin-confirm-input");
        const bio = byId("hesabno-security-biometric-toggle");
        const msg = walk(sec, (n) => n.type === "p" && n.props.role)[0];
        const bioLabel = walk(sec, (n) => n.type === "label" && textOf(n).startsWith("حسگر اثر انگشت"))[0];
        Object.assign(out, {
          pin: pin.props.value, pinVisible: pin.props.type === "text", confirm: conf.props.value, confirmVisible: conf.props.type === "text",
          biometric: bio.props.checked, biometricDisabled: bio.props.disabled,
          biometricSubtitle: textOf(bioLabel.children[0].children[1] || bioLabel.children[0]).replace("حسگر اثر انگشت (بیومتریک)", ""),
          message: msg ? { text: textOf(msg), role: msg.props.role, tone: (msg.props.className.match(/text-(amber|emerald|rose)-400/) || [])[1] } : null,
        });
      }
      out.invalid = [...invalid].sort();
      return out;
    }
    const h3 = walk(tree, (n) => n.type === "h3").map((n) => textOf(n));
    if (h3.includes("اعلان‌ها")) {
      const box = walk(tree, (n) => n.type === "input" && n.props.type === "checkbox" && n.props.className.includes("accent-orange-500"))[0];
      const time = walk(tree, (n) => n.type === "input" && n.props.type === "time")[0];
      const out = { kind: "notifications", tab, reminder: box.props.checked, time: time ? time.props.value : null };
      if (tab === "checks") out.selected = inline;
      return out;
    }
    const h2 = walk(tree, (n) => n.type === "h2").map((n) => textOf(n));
    if (h2.includes("واحد پول و جداسازی ارقام")) {
      const preview = walk(tree, (n) => n.type === "span" && (n.props.className || "").includes("text-amber-300"))[0];
      const options = walk(tree, (n) => n.type === "div" && n.props.onClick && (n.props.className || "").includes("p-2.5 rounded-2xl"))
        .map((n) => ({ label: textOf(n.children[0]).trim(), sample: textOf(n.children[1]), selected: n.props.className.includes("bg-indigo-500/15") }));
      return { kind: "numberFormat", preview: textOf(preview), options };
    }
    return null;
  };
  const snapshot = () => {
    const storage = {};
    for (const k of KEYS) if (store.has(k)) storage[k] = store.get(k);
    return { dialog: dialog(), rows: rows(), toasts: toasts.splice(0), bridge: bridge.splice(0), storage };
  };
  const steps = {
    openSecurity: () => fire(byId("setting-row-security"), "onClick", {}),
    openNotifications: () => { fire(byId("setting-row-notifications"), "onClick", {}); tab = "daily"; inline = null; },
    openNumberFormat: () => fire(byId("setting-row-currency-format"), "onClick", {}),
    lock: (on) => fire(byId("hesabno-security-lock-toggle"), "onChange", { target: target("hesabno-security-lock-toggle", { checked: on }) }),
    pin: (v) => fire(byId("hesabno-security-pin-input"), "onChange", { target: target("hesabno-security-pin-input", { value: v }) }),
    confirm: (v) => fire(byId("hesabno-security-pin-confirm-input"), "onChange", { target: target("hesabno-security-pin-confirm-input", { value: v }) }),
    pinEye: () => fire(find((n) => n.props && n.props["data-hesabno-pin-visibility"] === "primary", "eye")[0], "onClick", {}),
    confirmEye: () => fire(find((n) => n.props && n.props["data-hesabno-pin-visibility"] === "confirmation", "eye2")[0], "onClick", {}),
    biometric: (on) => {
      const bio = byId("hesabno-security-biometric-toggle");
      if (bio.props.disabled) return; // کادر غیرفعال لمس را نمی‌گیرد
      fire(bio, "onChange", { target: target("hesabno-security-biometric-toggle", { checked: on }) });
    },
    saveSecurity: () => fire(find((n) => n.props && n.props["data-hesabno-save-security"] === "true", "save")[0], "onClick", {}),
    closeSecurity: () => {
      const sec = find((n) => n.props && n.props["data-hesabno-security-settings"] === "true", "sec")[0];
      fire(walk(sec, (n) => n.type === "button" && n.props.className === "p-1.5 rounded-lg bg-stone-800 text-stone-400")[0], "onClick", {});
    },
    reminder: (on) => fire(walk(tree, (n) => n.type === "input" && n.props.type === "checkbox" && (n.props.className || "").includes("accent-orange-500"))[0], "onChange", { target: { checked: on } }),
    time: (v) => fire(walk(tree, (n) => n.type === "input" && n.props.type === "time")[0], "onChange", { target: { value: v } }),
    saveNotifications: () => fire(byText("button", "ذخیره اعلان‌ها"), "onClick", {}),
    closeDialog: () => fire(walk(tree, (n) => n.type === "button" && (n.props.className === "p-1.5 rounded-lg bg-stone-800 text-stone-400"
      || n.props.className === "p-2 rounded-xl bg-stone-800 text-stone-400 hover:text-stone-200 transition"))[0], "onClick", {}),
    // 075: زبانه‌ها؛ 076: گزینه‌های درون‌خطی، انتخاب آغازین از متن ردیف «اعلان‌ها».
    checksTab: () => {
      tab = "checks";
      if (inline == null) inline = selected76(rows().find((r) => r.id === "setting-row-notifications").badge);
    },
    dailyTab: () => { tab = "daily"; },
    pickDays: (v) => { inline = String(v); },
    confirmDays: () => {
      // 076 «تأیید»: دکمهٔ پنهان «تنظیم هشدار چک وام و قسط» ← پنجرهٔ checkAlert، گزینهٔ واقعی و «تأیید» واقعی.
      fire(byText("button", "تنظیم هشدار چک وام و قسط"), "onClick", {});
      const label = options76.find((o) => o.value === inline).label;
      const real = walk(tree, (n) => n.type === "div" && n.props.onClick && textOf(n).trim().indexOf(label) === 0)[0];
      if (real) fire(real, "onClick", {});
      fire(byText("button", "تأیید"), "onClick", {});
      tab = "daily"; inline = null;
    },
    pickFormat: (label) => fire(walk(tree, (n) => n.type === "div" && n.props.onClick && textOf(n.children && n.children[0]).trim() === label)[0], "onClick", {}),
    saveNumberFormat: () => fire(byText("button", "تأیید و ذخیره"), "onClick", {}),
    cancelNumberFormat: () => fire(byText("button", "انصراف"), "onClick", {}),
  };
  return { steps, snapshot };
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

const perms = JSON.stringify({ storage: true, sms: false, biometrics: false, network: true });

const scenarios = [
  scenario("enable-lock", {}, [["openSecurity"], ["lock", true], ["pin", "12"], ["confirm", "1"], ["pin", "1234"], ["confirm", "123"],
    ["confirm", "1235"], ["confirm", "1234"], ["biometric", true], ["pinEye"], ["confirmEye"], ["saveSecurity"]]),
  scenario("enable-lock-persian-digits", { "hesabno:permissions": perms }, [["openSecurity"], ["lock", true], ["pin", "۱۲a۳۴۵"], ["confirm", "۱۲"],
    ["confirm", "۱۲۳۴"], ["saveSecurity"]]),
  scenario("save-short-pin", {}, [["openSecurity"], ["lock", true], ["pin", "12"], ["saveSecurity"], ["pin", "123"]]),
  scenario("save-mismatch", {}, [["openSecurity"], ["lock", true], ["pin", "1234"], ["confirm", "4321"], ["saveSecurity"], ["confirm", "432"]]),
  scenario("biometric-blocked", {}, [["openSecurity"], ["lock", true], ["biometric", true], ["pin", "1234"], ["biometric", true], ["confirm", "1234"],
    ["biometric", true], ["pin", "123"], ["saveSecurity"]]),
  scenario("disable-lock", { "hesabno:lock": "true", "hesabno:pin": "4321", "hesabno:biometric": "true", "hesabno:permissions": perms },
    [["openSecurity"], ["lock", false], ["saveSecurity"]]),
  scenario("lock-toggle-drops-biometric", { "hesabno:biometric": "true" }, [["openSecurity"], ["lock", true], ["lock", false], ["lock", true], ["saveSecurity"]]),
  scenario("off-save", { "hesabno:permissions": "not json" }, [["openSecurity"], ["saveSecurity"]]),
  scenario("notifications", {}, [["openNotifications"], ["reminder", false], ["reminder", true], ["time", "07:30"], ["saveNotifications"]]),
  scenario("notifications-off", { "hesabno:reminder": "false", "hesabno:reminderTime": "06:15" }, [["openNotifications"], ["saveNotifications"]]),
  scenario("notifications-close", {}, [["openNotifications"], ["time", "22:45"], ["closeDialog"]]),
  scenario("check-days", {}, [["openNotifications"], ["checksTab"], ["pickDays", 7], ["confirmDays"], ["openNotifications"], ["checksTab"], ["pickDays", 1],
    ["dailyTab"], ["checksTab"], ["closeDialog"]]),
  scenario("check-days-stored", { "hesabno:checkAlertDays": "5" }, [["openNotifications"], ["checksTab"], ["confirmDays"]]),
  scenario("check-days-unknown", { "hesabno:checkAlertDays": "4" }, [["openNotifications"], ["checksTab"], ["confirmDays"]]),
  scenario("number-format", {}, [["openNumberFormat"], ["pickFormat", "خط مورب اسلش (/)"], ["saveNumberFormat"], ["openNumberFormat"], ["pickFormat", "فاصله خالی (Space)"],
    ["cancelNumberFormat"], ["openNumberFormat"], ["pickFormat", "کاما انگلیسی (,)"], ["saveNumberFormat"]]),
  scenario("number-format-legacy-key", { "hesabno:number_format": "space" }, [["openNumberFormat"], ["saveNumberFormat"]]),
  scenario("number-format-unknown", { "hesabno:numFormat": "dots" }, [["openNumberFormat"], ["closeDialog"]]),
];

/** رفتارهای WebView که Native عمداً اصلاح می‌کند (B114…)؛ آزمون JVM هر کدام را صریح می‌سنجد. */
const bugs = [
  scenario("B114-close-keeps-unsaved", {}, [["openSecurity"], ["lock", true], ["pin", "1234"], ["closeSecurity"], ["openSecurity"]],
    "WebView: × بی ذخیره، قفل و PIN تایپ‌شده در state صفحه می‌مانند؛ نشان «فعال» با ذخیرهٔ false، بازگشایی همان مقادیر را نشان می‌دهد."),
  scenario("B115-unchanged-pin-needs-confirm", { "hesabno:lock": "true", "hesabno:pin": "2468" }, [["openSecurity"], ["biometric", true], ["saveSecurity"]],
    "WebView: PIN ذخیره‌شدهٔ معتبر «آماده» است و اثر انگشت روشن می‌شود، ولی «ذخیره» تکرار رمز را می‌خواهد."),
  scenario("B116-arabic-digits", {}, [["openSecurity"], ["lock", true], ["pin", "١٢٣٤"], ["confirm", "1234"]],
    "WebView: ارقام عربی-هندی (٠-٩) دور ریخته می‌شوند."),
  scenario("B117-invalid-stored-pin-ready", { "hesabno:lock": "true", "hesabno:pin": "12a4" }, [["openSecurity"], ["biometric", true]],
    "WebView: PIN ذخیره‌شدهٔ نامعتبر چهارنویسه‌ای (۱۲a۴) «آماده» شمرده و اثر انگشت روشن می‌شود."),
  scenario("B118-eleven-days-selects-one", { "hesabno:checkAlertDays": "11" }, [["openNotifications"], ["checksTab"], ["confirmDays"]],
    "WebView (076): گزینهٔ آغازین از زیررشتهٔ متن ردیف؛ «۱۱ روز» ⇒ «۱ روز» و «تأیید» بی دست‌زدن ۱ می‌نویسد."),
];

const numberFormat = (() => {
  const s = session({});
  s.steps.openNumberFormat();
  const out = {};
  for (const label of ["ویرگول فارسی (،)", "کاما انگلیسی (,)", "فاصله خالی (Space)", "خط مورب اسلش (/)"]) {
    s.steps.pickFormat(label);
    out[label] = s.snapshot().dialog;
  }
  return out;
})();

function output() {
  return `${JSON.stringify({ options76, scenarios, bugs, numberFormat }, null, 1)}\n`;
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
