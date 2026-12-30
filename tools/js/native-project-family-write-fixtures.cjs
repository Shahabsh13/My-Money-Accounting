/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای دکمه‌های نوشتن «مدیریت پروژه و خانواده» (فاز C، برش C-7b).
 *
 * کد واقعی `077-hesabno-project-family-management.js` بی‌تغییر اجرا می‌شود: کارت «پروژه‌ها و اعضای خانواده» در صفحهٔ «بیشتر»
 * (`addCard` ← `open`)، کلیک‌های `onClick` (زبانه، «افزودن …» = `openModal(-1)`، «ویرایش» = `openModal(index)`، آیکون، «×»،
 * «save-modal» و «delete») روی یک DOM ساختگی کوچک و `localStorage` درون‌حافظه. پس از هر گام، پیام صفحه (`.hpf-status`)، پنجره
 * (`renderModal`: عنوان، مقدار نام/توضیح، آیکون فعال، خطا، متن دکمه) و همهٔ کلیدهای فهرست/فراداده ثبت می‌شوند. آزمون JVM
 * (`ProjectFamilyWriteRulesTest`) همان گام‌ها را روی ViewModel و مخزن Native اجرا می‌کند. فقط دادهٔ ساختگی.
 *
 *   node tools/js/native-project-family-write-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-project-family-write-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/077-hesabno-project-family-management.js");
const OUTPUT = path.join(root, "app/src/test/resources/projects/js-project-family-write-fixtures.json");

const KEYS = ["hesabno:projects", "hesabno:projectMeta", "hesabno:familyMembers", "hesabno:family_members", "hesabno:familyMemberMeta"];

const unescape = (s) => s.replace(/&quot;/g, '"').replace(/&#039;/g, "'").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&amp;/g, "&");

/** یک اجرای تازهٔ 077 روی DOM ساختگی با [seed] (کلید ← مقدار خام localStorage). */
function session(seed) {
  const store = new Map(Object.entries(seed));
  const localStorage = {
    getItem: (k) => (store.has(k) ? store.get(k) : null),
    setItem: (k, v) => { store.set(k, String(v)); },
  };
  const handlers = {};
  let pageRoot = null;
  let card = null;
  const nameInput = { id: "hpf-modal-name", value: "", focus() {} };
  const descriptionInput = { id: "hpf-modal-description", value: "" };
  const makeRoot = () => ({
    id: "",
    html: "",
    set innerHTML(v) { this.html = v; },
    get innerHTML() { return this.html; },
    insertAdjacentHTML(_pos, s) { this.html += s; },
    querySelector(sel) { return sel === "#hpf-modal-name" && this.html.includes('id="hpf-modal-name"') ? nameInput : null; },
    remove() { pageRoot = null; },
  });
  const target = { textContent: "دوره‌ای و میانبرهای سریع", className: "x", parentElement: { insertBefore(el) { card = el; } } };
  const document = {
    body: { appendChild(el) { pageRoot = el; } },
    addEventListener(type, fn) { handlers[type] = fn; },
    getElementById(id) {
      if (id === "hesabno-project-family-page") return pageRoot && pageRoot.id === id ? pageRoot : null;
      if (id === "hesabno-project-family-card") return null;
      if (!pageRoot || !pageRoot.html.includes('id="hpf-modal-name"')) return null;
      if (id === "hpf-modal-name") return nameInput;
      if (id === "hpf-modal-description") return descriptionInput;
      return null;
    },
    querySelector(sel) {
      if (sel === "main h1") return { textContent: "بیشتر و امکانات" };
      return null;
    },
    querySelectorAll(sel) { return sel === "main button" ? [target] : []; },
    createElement() {
      const el = makeRoot();
      el.listeners = {};
      el.addEventListener = (t, fn) => { el.listeners[t] = fn; };
      return el;
    },
  };
  const window = {
    __hesabnoDom: { watch() {} },
    dispatchEvent() {},
  };
  function CustomEvent(name) { this.type = name; }
  const code = fs.readFileSync(SCRIPT, "utf8");
  // eslint-disable-next-line no-new-func
  new Function("document", "window", "localStorage", "CustomEvent", code)(document, window, localStorage, CustomEvent);
  if (!card || !card.listeners.click) throw new Error("077 did not add its card");
  card.listeners.click();
  if (!pageRoot) throw new Error("077 did not open its page");

  /** همگام کردن ورودی‌ها با HTML تازه (مثل عنصرهای تازهٔ DOM پس از render). */
  const sync = () => {
    const html = pageRoot ? pageRoot.html : "";
    const m = html.match(/<input id="hpf-modal-name" value="([^"]*)"/);
    nameInput.value = m ? unescape(m[1]) : "";
    const d = html.match(/<textarea id="hpf-modal-description"[^>]*>([\s\S]*?)<\/textarea>/);
    descriptionInput.value = d ? unescape(d[1]) : "";
  };
  sync();
  const click = (dataset) => {
    handlers.click({ target: { closest: () => ({ dataset }) } });
    sync();
  };
  const snapshot = () => {
    const html = pageRoot ? pageRoot.html : "";
    const status = (html.match(/<div class="hpf-status" aria-live="polite">([\s\S]*?)<\/div>/) || [])[1];
    let modal = null;
    if (html.includes("data-hpf-modal-layer")) {
      modal = {
        title: unescape(html.match(/<div class="hpf-modal-header"><strong>([\s\S]*?)<\/strong>/)[1]),
        nameLabel: unescape(html.match(/<label for="hpf-modal-name">([\s\S]*?)<\/label>/)[1]),
        name: nameInput.value,
        icon: unescape((html.match(/data-hpf-icon="([^"]*)" data-active="true"/) || [, ""])[1]),
        icons: [...html.matchAll(/data-hpf-icon="([^"]*)"/g)].map((x) => x[1]),
        description: descriptionInput.value,
        error: unescape(html.match(/<div class="hpf-modal-status" aria-live="polite">([\s\S]*?)<\/div>/)[1]),
        submit: unescape(html.match(/<button class="hpf-modal-submit" data-hpf-action="save-modal">([\s\S]*?)<\/button>/)[1]),
      };
    }
    const rows = [...html.matchAll(/<div class="hpf-item-name">([\s\S]*?)<\/div>/g)].map((x) => unescape(x[1]));
    const storage = {};
    for (const k of KEYS) storage[k] = store.has(k) ? JSON.parse(store.get(k)) : null;
    return { status: status == null ? "" : unescape(status), modal, rows, storage };
  };
  const run = (step) => {
    if (step.tab) click({ hpfType: step.tab });
    else if (step.add) click({ hpfAction: "open-add" });
    else if (step.edit != null) click({ hpfAction: "edit", hpfIndex: String(step.edit) });
    else if (step.icon) click({ hpfIcon: step.icon });
    else if (step.type) {
      if (step.type.name != null) nameInput.value = step.type.name;
      if (step.type.description != null) descriptionInput.value = step.type.description;
    } else if (step.save) {
      if (step.save.name != null) nameInput.value = step.save.name;
      if (step.save.description != null) descriptionInput.value = step.save.description;
      click({ hpfAction: "save-modal" });
    } else if (step.delete != null) click({ hpfAction: "delete", hpfIndex: String(step.delete) });
    else if (step.close) click({ hpfAction: "close-modal" });
    else throw new Error(`unknown step ${JSON.stringify(step)}`);
    return snapshot();
  };
  return { snapshot, run };
}

const J = (v) => JSON.stringify(v);
/** دادهٔ نمونه: همان مرجع بند ۴ (`projects-family-reference.json`، سناریوی «seed») تا آزمون‌ها با مرجع تصویری یکی باشند. */
const reference = JSON.parse(fs.readFileSync(path.join(root, "app/src/test/resources/projects/projects-family-reference.json"), "utf8"));
const raw = (o) => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, typeof v === "string" ? v : J(v)]));
const SEED = raw(reference.scenarios.seed.seed);

const scenarios = [
  // افزودن با پاک‌سازی فاصله‌ها، آیکون انتخابی و توضیح چندخطی.
  { name: "add-project", seed: SEED, steps: [{ add: true }, { icon: "🌱" }, { save: { name: "  باغ   ویلا ", description: "درخت\n  کاری " } }] },
  // نام خالی ⇒ «نام را وارد کنید.»؛ بستن پنجره بی نوشتن.
  { name: "add-empty-then-close", seed: SEED, steps: [{ add: true }, { save: { name: "   " } }, { close: true }] },
  // نام تکراری (بی‌توجه به بزرگی حروف و فاصله).
  { name: "add-duplicate", seed: SEED, steps: [{ add: true }, { save: { name: " HOME   office" } }] },
  // ویرایش قلم استفاده‌نشده با تغییر نام: فراداده به نام تازه منتقل می‌شود.
  { name: "edit-rename-unused", seed: SEED, steps: [{ edit: 0 }, { save: { name: "آشپزخانهٔ نو", description: "کابینت" } }] },
  // ویرایش قلم استفاده‌شده با نام تازه ⇒ خطای «نامش قابل تغییر نیست».
  { name: "edit-used-rename", seed: SEED, steps: [{ edit: 1 }, { save: { name: "سفر جنوب" } }, { close: true }] },
  // ویرایش قلم استفاده‌شده بی تغییر نام: آیکون/توضیح ذخیره می‌شود.
  { name: "edit-used-keep-name", seed: SEED, steps: [{ edit: 2 }, { icon: "🏢" }, { save: { name: "شرکت آریا", description: "  حقوق  و  مزایا " } }] },
  // ویرایش قلم بی فراداده: آیکون چرخشی (اندیس ۶ ⇒ 🎓) و ذخیرهٔ آن در فراداده.
  { name: "edit-no-meta", seed: SEED, steps: [{ edit: 6 }, { save: {} }] },
  // ویرایش قلم با آیکون خالی (آیکون چرخشی ۵ ⇒ 🛒) و قلم بی آیکون (۷ ⇒ 🚗).
  { name: "edit-empty-icon", seed: SEED, steps: [{ edit: 5 }, { close: true }, { edit: 7 }, { save: { description: "" } }] },
  // حذف قلم استفاده‌نشده و تلاش برای حذف قلم استفاده‌شده.
  { name: "delete", seed: SEED, steps: [{ delete: 0 }, { delete: 0 }] },
  // اعضا: افزودن (هر دو کلید نوشته می‌شوند)، تغییر نام عضو استفاده‌نشده، حذف عضو استفاده‌نشده، تلاش برای حذف عضو استفاده‌شده.
  { name: "members", seed: SEED, steps: [{ tab: "members" }, { add: true }, { save: { name: "مریم", description: "دانشگاه" } }, { edit: 2 }, { save: { name: "سارا جان" } }, { delete: 3 }, { delete: 1 }] },
  // پیام صفحه با تغییر زبانه پاک می‌شود؛ پنجرهٔ باز با تغییر زبانه بسته می‌شود.
  { name: "tab-resets", seed: SEED, steps: [{ add: true }, { save: { name: "تازه" } }, { tab: "members" }, { add: true }, { tab: "projects" }] },
  // نام تغییرنکرده با بزرگی حروف دیگر برای قلم استفاده‌نشده (same ⇒ مجاز، نام عوض می‌شود).
  { name: "edit-case-only", seed: { "hesabno:projects": J(["Garden", "Car"]), "hesabno:projectMeta": J({ Garden: { icon: "🌱", description: "g" } }) }, steps: [{ edit: 0 }, { save: { name: "GARDEN" } }] },
  // افزودن نامی که فرادادهٔ یتیم دارد: فرادادهٔ تازه جای آن را می‌گیرد.
  { name: "add-orphan-meta", seed: { "hesabno:projects": J(["الف"]), "hesabno:projectMeta": J({ "یتیم": { icon: "🚗", description: "قدیمی" } }) }, steps: [{ add: true }, { save: { name: "یتیم" } }] },
  // قلم عددی/بولی: ویرایش عدد با همان متن آن را رشته می‌کند.
  { name: "non-string", seed: { "hesabno:projects": J([5, true, "x"]), "hesabno:projectMeta": J({ 5: { icon: "🎨", description: "عدد" } }) }, steps: [{ edit: 0 }, { save: { name: "5" } }, { edit: 1 }, { save: { name: "بله" } }] },
  // فهرست خالی: افزودن نخستین پروژه و نخستین عضو.
  { name: "empty-first", seed: {}, steps: [{ add: true }, { save: { name: "نخستین" } }, { tab: "members" }, { add: true }, { save: { name: "من" } }] },
  // فرادادهٔ غیرشیء: ویرایش آن را با شیء جایگزین می‌کند.
  { name: "meta-not-object", seed: { "hesabno:projects": J(["الف"]), "hesabno:projectMeta": J({ "الف": "رشته" }) }, steps: [{ edit: 0 }, { save: { description: "تازه" } }] },
];

/** رفتارهای WebView که Native عمداً اصلاح می‌کند (شماره‌های B در ممیزی «فاز C — C-7b»). */
const bugs = [
  // B109: کلید اصلی اعضا `[]` و کلید قدیمی پر ⇒ صفحه خالی؛ افزودن عضو هر دو کلید را فقط با عضو تازه می‌نویسد.
  { name: "B109-legacy-members-wiped", seed: { "hesabno:familyMembers": J([]), "hesabno:family_members": J(["پدر", "مادر"]), "hesabno:familyMemberMeta": J({ "پدر": { icon: "👨", description: "" } }) }, steps: [{ tab: "members" }, { add: true }, { save: { name: "خواهر" } }] },
  // B110: نام سند «home office» و قلم «Home Office»: WebView حذف و تغییر نام را می‌پذیرد.
  { name: "B110-delete-case", seed: SEED, steps: [{ delete: 4 }] },
  { name: "B110-rename-case", seed: SEED, steps: [{ edit: 4 }, { save: { name: "دفتر خانه" } }] },
  // B111: ذخیره کلیدهای ناشناختهٔ فراداده را دور می‌ریزد.
  { name: "B111-meta-extra", seed: { "hesabno:projects": J(["الف"]), "hesabno:projectMeta": J({ "الف": { icon: "🏠", description: "d", color: "#f00", budget: 5 } }) }, steps: [{ edit: 0 }, { save: { name: "ب" } }] },
  // B112: دو قلم هم‌نام؛ حذف یکی فرادادهٔ مشترک دیگری را هم پاک می‌کند.
  { name: "B112-duplicate-delete", seed: { "hesabno:projects": J(["الف", "الف", "ب"]), "hesabno:projectMeta": J({ "الف": { icon: "💻", description: "مشترک" } }) }, steps: [{ delete: 0 }] },
  // B113: نام/توضیح تایپ‌شده با لمس آیکون یا ذخیرهٔ ناموفق از نو کشیده و پاک می‌شود.
  { name: "B113-typed-lost-on-icon", seed: SEED, steps: [{ add: true }, { type: { name: "باغ", description: "درخت" } }, { icon: "🌱" }, { save: {} }] },
  { name: "B113-typed-lost-on-error", seed: SEED, steps: [{ edit: 0 }, { save: { name: "سفر شمال", description: "تازه" } }] },
];

function runAll(list) {
  return list.map((s) => {
    const sess = session(s.seed);
    const initial = sess.snapshot();
    return { name: s.name, seed: s.seed, initial, steps: s.steps.map((step) => ({ step, after: sess.run(step) })) };
  });
}

function output() {
  return `${JSON.stringify({ source: "077-hesabno-project-family-management.js (real code, fake DOM)", scenarios: runAll(scenarios), bugs: runAll(bugs) }, null, 1)}\n`;
}

if (require.main === module) {
  if (process.argv.includes("--write")) fs.writeFileSync(OUTPUT, output());
  else process.stdout.write(output());
}

module.exports = { OUTPUT, output };
