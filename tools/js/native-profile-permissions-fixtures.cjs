/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای «مدیریت دسترسی‌ها» و «ذخیره و تأیید» پروفایل (فاز C، برش C-8c).
 *
 * کد واقعی `067-inline.js` بی‌تغییر اجرا می‌شود:
 * - دسترسی‌ها: `vu`، `B4`، `db`، `__hesabnoOnNativePermissionResult`، `__hesabnoRequestDevicePermission`، `ub` و صفحهٔ `oq` با
 *   یک رندرکنندهٔ کوچک شبیه React و یک `HnBridge` جعلی هم‌رفتار `MainActivity` (همان `has*`/`request*`؛ `requestPermissions`
 *   هم‌زمان مثل `Activity.requestPermissions`: وقتی پنجره‌ای باز است درخواست تازه بی‌درنگ با نتیجهٔ خالی ⇒ رد برمی‌گردد؛
 *   `navigator.clipboard.readText` رد می‌شود چون `MainActivity` هیچ `onPermissionRequest` ندارد). گام‌ها لمس واقعی کلیدها،
 *   «بازنشانی پیش‌فرض»، «اعطای همه» و پاسخ کاربر به پنجرهٔ مجوز اندروید (`answer`) یا نتیجهٔ بی‌صفحهٔ `MainActivity` (`deviceResult`).
 * - پروفایل: `Lj`، `m9`، `p9`، `mb`، `Hq` و صفحهٔ `Gq`؛ `Rt` (امروز) ثابت «1405/10/07» است. ذخیره یعنی `onSaveProfile` ریشه
 *   (`p9`)؛ پیام کوتاه و برگشت ثبت می‌شوند.
 * پس از هر گام وضعیت کارت‌ها، شمار، پیام‌های کوتاه، کارهای پل و کلیدهای ذخیره ثبت می‌شوند. آزمون JVM
 * (`PermissionsProfileWriteRulesTest`) همان گام‌ها را روی ViewModel/use case/مخزن Native اجرا می‌کند. فقط دادهٔ ساختگی؛ WebView
 * دست نمی‌خورد؛ `hesabno:currency` هرگز.
 *
 *   node tools/js/native-profile-permissions-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-profile-permissions-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/067-inline.js");
const OUTPUT = path.join(root, "app/src/test/resources/settings/js-profile-permissions-fixtures.json");

const TODAY = "1405/10/07";
const KEYS = ["hesabno:permissions", "hesabno:sms", "hesabno:biometric", "hesabno:lock", "hesabno:pin", "hesabno:user_profile"];

/** بستن پرانتز/آکولاد/کروشهٔ متناظر با رشته‌ها و template literal (بی regex؛ در این بازه‌ها نیست). */
function matchClose(text, open) {
  const pairs = { "(": ")", "{": "}", "[": "]" };
  const stack = [];
  for (let i = open; i < text.length; i++) {
    const c = text[i];
    const top = stack[stack.length - 1];
    if (top === "\"" || top === "'") {
      if (c === "\\") i++;
      else if (c === top) stack.pop();
      continue;
    }
    if (top === "`") {
      if (c === "\\") i++;
      else if (c === "`") stack.pop();
      else if (c === "$" && text[i + 1] === "{") { stack.push("}"); i++; }
      continue;
    }
    if (c === "\"" || c === "'" || c === "`") { stack.push(c); continue; }
    if (pairs[c]) { stack.push(pairs[c]); continue; }
    if (c === ")" || c === "}" || c === "]") {
      if (stack.pop() !== c) throw new Error(`unbalanced at ${i}`);
      if (stack.length === 0) return i;
    }
  }
  throw new Error("no close");
}

function between(text, from, to) {
  const a = text.indexOf(from);
  const b = text.indexOf(to, a);
  if (a < 0 || b < 0) throw new Error(`range not found: ${from}`);
  return text.substring(a, b);
}

function load() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const vu = between(text, "vu={storage:!0", ";const _defRemTitle");
  const b4db = between(text, "function B4(){", "window.__hesabnoOnNativePermissionResult=function");
  const bridge = between(text, "window.__hesabnoOnNativePermissionResult=function", "window.__hesabnoGetReminderCustomText=function");
  const ubOq = between(text, "const ub=[{key:\"storage\"", ";var fb={exports:{}}");
  const lj = text.substring(text.indexOf("Lj={fullName:"), matchClose(text, text.indexOf("Lj={fullName:") + 3) + 1);
  const m9 = between(text, "m9=()=>{try{const t=__safeGet(\"hesabno:user_profile\")", ",lh=()=>");
  const mbStart = text.indexOf("mb=[{id:\"emerald\"");
  const mb = text.substring(mbStart, matchClose(text, mbStart + 3) + 1);
  const hqStart = text.indexOf("Hq=[{title:", mbStart);
  const hq = text.substring(hqStart, matchClose(text, hqStart + 3) + 1);
  const gqStart = text.indexOf("Gq=({userProfile:t");
  const body = text.indexOf("=>{", gqStart) + 2;
  const gq = text.substring(gqStart, matchClose(text, body) + 1);
  return { perms: `let vu,ub,oq;${vu};${b4db}${bridge}${ubOq.replace(/^const /, "")};return oq;`, profile: `let Lj,m9,p9,mb,Hq,Gq;${lj};${m9};${mb};${hq};${gq};return {m9,p9,Gq,mb};` };
}

const CODE = load();

/* ---------- رندرکنندهٔ کوچک (همان الگوی native-settings-write-fixtures.cjs) ---------- */
const Fragment = Symbol("Fragment");
function makeRuntime() {
  const slots = new Map();
  const effectDeps = new Map();
  let current = null;
  let index = 0;
  let pending = [];
  const same = (a, b) => a && b && a.length === b.length && a.every((x, i) => Object.is(x, b[i]));
  const hooks = {
    useState(init) {
      const key = current; const i = index++;
      const arr = slots.get(key) || []; slots.set(key, arr);
      if (!(i in arr)) arr[i] = typeof init === "function" ? init() : init;
      const set = (v) => { const next = typeof v === "function" ? v(arr[i]) : v; if (!Object.is(next, arr[i])) arr[i] = next; };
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
    current = "root"; index = 0; pending = [];
    let tree = render(rootFn(), "r");
    for (let guard = 0; guard < 5 && pending.length; guard++) {
      const effects = pending; pending = [];
      effects.forEach((fn) => fn());
      current = "root"; index = 0;
      tree = render(rootFn(), "r");
    }
    return tree;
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
const te = (t) => { if (t == null) return ""; const n = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"]; return String(t).replace(/\d/g, (a) => n[parseInt(a, 10)]); };

/** تابع با `with(scope)`: هر شناسهٔ آزاد ناشناخته (آیکون‌ها) یک تابع خالی است. */
function compile(code, given) {
  const globals = new Set(["Object", "JSON", "Boolean", "String", "Number", "Array", "Math", "Error", "Symbol", "undefined", "parseInt", "isNaN", "Promise", "console"]);
  const stub = () => null;
  const scope = new Proxy(given, {
    has: (t, k) => typeof k === "string" && !globals.has(k),
    get: (t, k) => (k === Symbol.unscopables ? undefined : (k in t ? t[k] : stub)),
  });
  // eslint-disable-next-line no-new-func
  return new Function("scope", `with(scope){${code}}`)(scope);
}

/* ---------- دسترسی‌ها ---------- */

/** پل جعلی هم‌رفتار `MainActivity` روی [device] (`sdk`، `postNotifications`، `notificationsEnabled`، `sms`، `camera`, `storage`). */
function permissionsSession(seed, deviceInit) {
  const store = new Map(Object.entries(seed));
  const device = { sdk: 34, postNotifications: false, notificationsEnabled: true, sms: false, camera: false, storage: false, ...deviceInit };
  const toasts = [];
  const log = [];
  const micro = [];
  const uiQueue = []; // runOnUiThread(requestPermissions)
  let dialog = null; // پنجرهٔ باز اندروید
  const listeners = new Map();
  const window = {
    addEventListener: (n, f) => { listeners.set(n, [...(listeners.get(n) || []), f]); },
    removeEventListener: (n, f) => { listeners.set(n, (listeners.get(n) || []).filter((x) => x !== f)); },
    dispatchEvent: (ev) => { (listeners.get(ev.type) || []).slice().forEach((f) => f(ev)); return true; },
    __hesabnoSyncDeviceBankSms: () => log.push("syncDeviceBankSms"),
  };
  const notifGranted = () => (device.sdk < 33 || device.postNotifications) && device.notificationsEnabled;
  const storageGranted = () => device.sdk >= 29 || device.storage;
  const requestPermissions = (key) => { uiQueue.push(key); log.push(`requestPermissions:${key}`); };
  window.HnBridge = {
    hasNotificationPermission: () => notifGranted(),
    requestNotificationPermission: () => {
      if (device.sdk >= 33 && !device.postNotifications) { requestPermissions("notifications"); return false; }
      if (!device.notificationsEnabled) { log.push("openAppNotificationSettings"); return false; }
      return true;
    },
    hasSmsPermission: () => device.sms,
    requestSmsPermission: () => { if (!device.sms) { requestPermissions("sms"); return false; } return true; },
    readBankSmsInboxJson: () => log.push("readBankSmsInboxJson"),
    hasCameraPermission: () => device.camera,
    requestCameraPermission: () => { if (!device.camera) { requestPermissions("camera"); return false; } return true; },
    hasStoragePermission: () => storageGranted(),
    requestStoragePermission: () => { if (!storageGranted()) { requestPermissions("storage"); return false; } return true; },
  };
  return { store, device, toasts, log, micro, uiQueue, window, get dialog() { return dialog; }, set dialog(v) { dialog = v; } };
}

function permissionsScenario(name, seed, deviceInit, steps, note) {
  const s = permissionsSession(seed, deviceInit);
  const initialDevice = { ...s.device };
  const rt = makeRuntime();
  const oq = compileOq(s, rt);
  const props = { open: true, onClose() {}, onToast: (t) => s.toasts.push(t) };
  let tree = rt.run(() => rt.e.jsx(oq, props));
  const rerender = () => { tree = rt.run(() => rt.e.jsx(oq, props)); };
  const notify = (key, granted) => { s.window.__hesabnoOnNativePermissionResult(key, granted); };
  // MainActivity: runOnUiThread(requestPermissions) پس از بازگشت JS؛ درخواست دوم با پنجرهٔ باز ⇒ نتیجهٔ خالی (رد).
  const flush = () => {
    for (let guard = 0; guard < 20 && (s.micro.length || s.uiQueue.length); guard++) {
      while (s.micro.length) s.micro.shift()();
      while (s.uiQueue.length) {
        const key = s.uiQueue.shift();
        if (s.dialog) { s.log.push(`requestIgnored:${key}`); notify(key, false); } else { s.dialog = key; s.log.push(`dialog:${key}`); }
      }
    }
    rerender();
  };
  const cards = () => walk(tree, (n) => n.props && n.props["data-hesabno-permission-key"]).map((n) => ({ key: n.props["data-hesabno-permission-key"], granted: n.props["aria-checked"] }));
  const count = () => {
    const span = walk(tree, (n) => n.type === "span" && (n.props.className || "").includes("text-cyan-400 font-black"))[0];
    return textOf(span);
  };
  const snapshot = () => {
    const storage = {};
    for (const k of KEYS) if (s.store.has(k)) storage[k] = s.store.get(k);
    return { cards: cards(), count: count(), toasts: s.toasts.splice(0), log: s.log.splice(0), dialog: s.dialog, storage };
  };
  const button = (label) => walk(tree, (n) => n.type === "button" && textOf(n).trim() === label)[0];
  const actions = {
    toggle: (key) => { walk(tree, (n) => n.props && n.props["data-hesabno-permission-key"] === key)[0].props.onClick(); },
    reset: () => button("بازنشانی پیش‌فرض").props.onClick(),
    grantAll: () => button("اعطای همه").props.onClick(),
    // پاسخ کاربر به پنجرهٔ باز اندروید (onRequestPermissionsResult ⇒ notifyPermissionResultToWeb).
    answer: (granted) => {
      const key = s.dialog; s.dialog = null;
      if (key === "notifications") s.device.postNotifications = granted;
      else s.device[key] = granted;
      notify(key, granted);
    },
    // نتیجهٔ پنجره‌ای که صفحهٔ دسترسی‌ها باز نکرده (مثلاً «ذخیره اعلان‌ها»)؛ همان notifyPermissionResultToWeb.
    deviceResult: (key, granted) => { if (key === "notifications") s.device.postNotifications = granted; notify(key, granted); },
  };
  const out = [{ step: ["open"], after: snapshot() }];
  for (const step of steps) {
    actions[step[0]](...step.slice(1));
    flush();
    out.push({ step, after: snapshot() });
  }
  return { name, seed, device: initialDevice, steps: out, ...(note ? { note } : {}) };
}

function compileOq(s, rt) {
  // e/M همان هوک‌های رندرکننده‌اند؛ factory دوباره با آن‌ها ساخته می‌شود.
  return compile(CODE.perms, {
    e: rt.e, M: rt.hooks, te, window: s.window, navigator: { onLine: true, clipboard: { readText: () => ({ then() { return { catch(g) { s.micro.push(() => { s.log.push("clipboardReadText:rejected"); g(); }); } }; } }) } },
    CustomEvent: class { constructor(type, init) { this.type = type; this.detail = init && init.detail; } },
    __safeGet: (k) => (s.store.has(k) ? s.store.get(k) : null), __safeSet: (k, v) => { s.store.set(k, String(v)); },
  });
}

const full = (o) => JSON.stringify({ storage: true, sms: false, notifications: false, camera: false, biometrics: false, clipboard: false, network: true, ...o });
const ANDROID_14 = { sdk: 34 };

/** بذر هم‌گام: شیء کامل `vu` و `hesabno:sms`/`hesabno:biometric` هم‌خوان با آن (همان حالتی که هر نوشتن WebView می‌سازد). */
const seed = (o = {}, extra = {}) => ({ "hesabno:permissions": full(o), "hesabno:sms": o.sms ? "true" : "false", "hesabno:biometric": o.biometrics ? "true" : "false", ...extra });

const permissions = [
  permissionsScenario("toggle-off-storage", seed(), { ...ANDROID_14 }, [["toggle", "storage"]]),
  permissionsScenario("toggle-off-network-keeps-extras", seed({ clipboardGranted: true, reminderTitle: "x" }), { ...ANDROID_14 }, [["toggle", "network"]]),
  permissionsScenario("reset", seed({ biometrics: true, clipboard: true, clipboardGranted: true }, { "hesabno:lock": "true", "hesabno:pin": "1234" }),
    { ...ANDROID_14 }, [["reset"]]),
  permissionsScenario("toggle-on-network", seed({ network: false }), { ...ANDROID_14 }, [["toggle", "network"]]),
  permissionsScenario("toggle-on-notifications-os-granted", seed(), { ...ANDROID_14, postNotifications: true }, [["toggle", "notifications"]]),
  permissionsScenario("toggle-on-notifications-dialog-granted", seed(), { ...ANDROID_14 }, [["toggle", "notifications"], ["answer", true]]),
  permissionsScenario("toggle-on-notifications-dialog-denied", seed(), { ...ANDROID_14 }, [["toggle", "notifications"], ["answer", false]]),
  permissionsScenario("toggle-on-notifications-settings", seed(), { sdk: 30, notificationsEnabled: false }, [["toggle", "notifications"]]),
  permissionsScenario("toggle-on-sms-dialog-granted", seed(), { ...ANDROID_14 }, [["toggle", "sms"], ["answer", true]]),
  permissionsScenario("toggle-off-sms", seed({ sms: true, smsGranted: true }), { ...ANDROID_14, sms: true }, [["toggle", "sms"]]),
  permissionsScenario("toggle-on-camera-dialog-denied", seed(), { ...ANDROID_14 }, [["toggle", "camera"], ["answer", false]]),
  permissionsScenario("toggle-on-camera-os-granted", seed(), { ...ANDROID_14, camera: true }, [["toggle", "camera"]]),
  permissionsScenario("toggle-on-storage-legacy", seed({ storage: false }), { sdk: 28 }, [["toggle", "storage"], ["answer", true]]),
  permissionsScenario("toggle-on-biometric-valid-pin", seed({}, { "hesabno:lock": "true", "hesabno:pin": "1234" }),
    { ...ANDROID_14 }, [["toggle", "biometrics"], ["toggle", "biometrics"]]),
  permissionsScenario("save-notifications-result", seed(), { ...ANDROID_14 }, [["deviceResult", "notifications", true]]),
  permissionsScenario("save-notifications-result-denied", seed(), { ...ANDROID_14 }, [["deviceResult", "notifications", false]]),
];

/** رفتارهای WebView که Native عمداً اصلاح می‌کند (B124…B127)؛ آزمون JVM هر کدام را صریح می‌سنجد. */
const permissionBugs = [
  permissionsScenario("B124-biometric-without-pin", {}, { ...ANDROID_14 }, [["toggle", "biometrics"]],
    "WebView: کلید «سنسور اثر انگشت» بی قفل و بی PIN معتبر hesabno:biometric را true می‌کند (قاعدهٔ مالک: بیومتریک بی PIN معتبر ممنوع)."),
  permissionsScenario("B125-first-write-turns-off-os-grants", {}, { ...ANDROID_14, postNotifications: true, sms: true, camera: true }, [["toggle", "camera"]],
    "WebView: نخستین نوشتن {...vu,...saved,...patch} است؛ خاموش کردن دوربین پیامک و اعلانِ مجاز در گوشی را هم «غیرفعال» می‌کند."),
  permissionsScenario("B125-stale-biometric-resync", { "hesabno:permissions": full({ biometrics: true }), "hesabno:biometric": "false", "hesabno:lock": "false", "hesabno:pin": "12" },
    { ...ANDROID_14 }, [["toggle", "network"]],
    "WebView: هر نوشتن hesabno:biometric را از permissions.biometrics دوباره می‌سازد؛ خاموش کردن «شبکه» اثر انگشتِ خاموش‌شده (قفل بی PIN معتبر) را دوباره روشن می‌کند."),
  permissionsScenario("B126-grant-all-concurrent-requests", {}, { ...ANDROID_14 }, [["grantAll"], ["answer", true]],
    "WebView: «اعطای همه» سه requestPermissions جدا می‌فرستد؛ اندروید فقط اولی را نشان می‌دهد و بقیه بی‌درنگ با نتیجهٔ خالی «رد» ثبت می‌شوند."),
  permissionsScenario("B127-clipboard-never-granted", { "hesabno:permissions": full({}) }, { ...ANDROID_14 }, [["toggle", "clipboard"]],
    "WebView (APK): navigator.clipboard.readText بی onPermissionRequest در MainActivity رد می‌شود؛ کلیپ‌بورد هرگز فعال نمی‌شود."),
  permissionsScenario("B127-grant-all-granted-os", seed({ network: false }, { "hesabno:lock": "true", "hesabno:pin": "1234" }),
    { ...ANDROID_14, postNotifications: true, sms: true, camera: true }, [["grantAll"]],
    "WebView: «اعطای همه» با مجوزهای داده‌شدهٔ گوشی همه را فعال می‌کند جز کلیپ‌بورد (readText رد می‌شود)."),
];

/* ---------- پروفایل ---------- */

function profileScenario(name, stored, steps, note) {
  const store = new Map();
  if (stored !== undefined) store.set("hesabno:user_profile", JSON.stringify(stored));
  const writes = [];
  const given = {
    __safeGet: (k) => (store.has(k) ? store.get(k) : null),
    __safeSet: (k, v) => { store.set(k, String(v)); writes.push(k); },
    Rt: () => TODAY, te, window: {}, navigator: { clipboard: { writeText() {} } }, setTimeout: () => 0,
  };
  const loadParts = (rt) => compile(CODE.profile, { ...given, e: rt.e, M: rt.hooks });
  const rt = makeRuntime();
  const { m9, p9, Gq, mb } = loadParts(rt);
  const profile = m9();
  const loadWrite = store.has("hesabno:user_profile") && writes.length ? JSON.parse(store.get("hesabno:user_profile")) : null;
  writes.splice(0);
  const toasts = [];
  let back = 0;
  const props = { userProfile: profile, onSaveProfile: (p) => p9(p), onBack: () => { back++; }, onToast: (t) => toasts.push(t), onOpenSecurity() {}, onOpenBackup() {} };
  let tree = rt.run(() => rt.e.jsx(Gq, props));
  const input = (placeholder) => walk(tree, (n) => n.type === "input" && n.props.placeholder === placeholder)[0];
  const buttonsTitled = (title) => walk(tree, (n) => n.type === "button" && n.props.title === title);
  const actions = {
    firstName: (v) => input("مثلاً علی").props.onChange({ target: { value: v } }),
    lastName: (v) => input("مثلاً حسینی").props.onChange({ target: { value: v } }),
    mobile: (v) => input("۰۹۱۲۳۴۵۶۷۸۹").props.onChange({ target: { value: v } }),
    email: (v) => input("name@example.com").props.onChange({ target: { value: v } }),
    picker: () => buttonsTitled("تغییر آیکون و رنگ آواتار")[0].props.onClick(),
    emoji: (v) => buttonsTitled(v)[0].props.onClick(),
    color: (id) => {
      const names = Object.fromEntries(mb.map((c) => [c.id, c.name]));
      const b = walk(tree, (n) => n.type === "button" && n.props.title === names[id])[0];
      if (!b) throw new Error(`no colour ${id}`);
      b.props.onClick();
    },
    save: () => walk(tree, (n) => n.type === "button" && n.props["data-hesabno-profile-save-confirm"] === "true")[0].props.onClick(),
  };
  const snap = () => ({
    stored: store.has("hesabno:user_profile") ? JSON.parse(store.get("hesabno:user_profile")) : null,
    wrote: writes.splice(0).length > 0, toasts: toasts.splice(0), back,
  });
  const out = [];
  for (const step of steps) {
    actions[step[0]](...step.slice(1));
    tree = rt.run(() => rt.e.jsx(Gq, props));
    out.push({ step, after: snap() });
  }
  return { name, stored: stored === undefined ? null : stored, loadWrite, membershipOnOpen: profile.joinDate, steps: out, ...(note ? { note } : {}) };
}

const PROFILE = {
  fullName: "علی حسینی", firstName: "علی", lastName: "حسینی", mobile: "09120001122", email: "ali.test@example.com", accountType: "personal",
  avatarColor: "violet", avatarEmoji: "💼", joinDate: "1404/03/15", userCode: "HN-55001",
};

const profile = [
  profileScenario("first-save-no-profile", undefined, [["firstName", "سارا"], ["lastName", "رضایی"], ["save"]]),
  profileScenario("edit-mobile-email-avatar", PROFILE, [["mobile", "09351112233"], ["email", "sara@example.org"], ["picker"], ["emoji", "🦉"], ["color", "teal"], ["save"]]),
  profileScenario("legacy-join-date", { ...PROFILE, joinDate: "1402/01/15" }, [["lastName", "حسینی‌پور"], ["save"]]),
  profileScenario("missing-join-date", { ...PROFILE, joinDate: "" }, [["save"]]),
  profileScenario("invalid-first-name", PROFILE, [["firstName", "   "], ["save"], ["firstName", "رضا"], ["save"]]),
  profileScenario("unchanged-save", PROFILE, [["save"]]),
];

function output() {
  return `${JSON.stringify({ today: TODAY, permissions, permissionBugs, profile }, null, 1)}\n`;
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
