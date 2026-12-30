/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای قفل اسناد مرتبط (فاز C، برش C-1).
 *
 * C-1b: `cancelLinkedDocument` (لغو سند وابسته با پاک‌سازی سند اصلی: `reversedByDocNumber`، بازمحاسبهٔ برگشت وجه، بازگرداندن چک)
 * و متن‌های `showCancelDialog` از همان اسکریپت با `window`/`document` ساختگی اجرا می‌شوند (بخش `cancels`).
 *
 * توابع خالص اسکریپت واقعی `201-hesabno-linked-document-lock.js` (`documentNumber`، `sameReference`، `refKey`، `values`،
 * `linkedDocuments`، `parentsFor`، `linkedLabel`) از متن همان فایل جدا و روی مجموعه‌دادهٔ ثابت اجرا می‌شوند؛ آزمون JVM
 * (`LinkedDocumentRulesTest`) باید عیناً همان نتیجه را بدهد. فقط دادهٔ ساختگی؛ اسکریپت WebView دست نمی‌خورد.
 *
 *   node tools/js/native-linked-documents-fixtures.cjs --write   ← بازتولید فایل
 *   tests/native-linked-documents-fixtures.test.cjs              ← CI: فایل commit‌شده نباید با خروجی تازه فرق کند
 */
"use strict";

const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..", "..");
const SCRIPT = path.join(root, "webview-reference/assets/src/scripts/201-hesabno-linked-document-lock.js");
const OUTPUT = path.join(root, "app/src/test/resources/transactions/js-linked-documents-fixtures.json");

/** توابع خالص 201 (از `var clean` تا پیش از `var actionLabel`)؛ `read`/`write` تعریف می‌شوند ولی صدا زده نمی‌شوند. */
function loadRules() {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const start = text.indexOf("var clean = ");
  const end = text.indexOf("var actionLabel = ");
  if (start < 0 || end < 0) throw new Error("201 helpers not found");
  const block = text.substring(start, end);
  // eslint-disable-next-line no-new-func
  return new Function(block + "\nreturn { documentNumber, sameReference, linkedDocuments, parentsFor, linkedLabel, cancelLabel };")();
}

/** اسناد ساختگی: اصلاحیه، رسید برگشت وجه، پرداخت جایگزین چک، ارجاع آرایه/شیء، ارقام فارسی، شمارهٔ falsy، شناسهٔ تکراری. */
function documents() {
  return [
    { id: 1001, documentNumber: 1, title: "خرید نان", type: "expense", amount: 250000, date: "1405/09/10", category: "خوراک", account: "ملت", reversedByDocNumber: 2 },
    { id: 1002, documentNumber: 2, title: "اصلاحیه", type: "income", amount: 250000, date: "1405/09/11", isReversal: true, reversalOfDocNumber: 1 },
    { id: 1003, documentNumber: 3, title: "خرید کفش", type: "expense", amount: 900000, date: "1405/09/12", refundAmount: 300000, refundStatus: "partial" },
    { id: 1004, documentNumber: 4, title: "برگشت وجه", type: "income", amount: 300000, date: "1405/09/13", isReversal: true, isRefundReceipt: true, refundOfDocNumber: "۳" },
    { id: 1005, documentNumber: 5, title: "چک", type: "expense", amount: 5000000, date: "1405/09/14", method: "check",
      check: { number: "123", status: "bounced", resolutionAccount: "صندوق" } },
    { id: 1006, documentNumber: 6, title: "پرداخت جایگزین", type: "expense", amount: 5000000, date: "1405/09/14", isCheckReplacementPayment: true, sourceTransactionId: 1005 },
    { id: 1007, documentNumber: 7, title: "سند ساده", type: "expense", amount: 10000, date: "1405/09/15" },
    { id: 1008, documentNumber: 8, title: "پیوست آرایه", type: "expense", amount: 10000, date: "1405/09/15", relatedDocNumbers: [7, null, { id: 99 }] },
    { id: 1009, documentNumber: 9, title: "پیوست شیء", type: "expense", amount: 10000, date: "1405/09/15", linkedDocument: { documentNumber: "7" } },
    { id: 1010, documentNumber: 0, title: "شمارهٔ صفر", type: "expense", amount: 10000, date: "1405/09/16" },
    { id: 1011, documentNumber: 11, title: "ارجاع به شناسه", type: "expense", amount: 10000, date: "1405/09/16", parentTransactionId: "1010" },
    { id: "acc-x", title: "بی‌شماره", type: "income", amount: 10000, date: "1405/09/16" },
    { id: 1013, documentNumber: 13, title: "ارجاع رشته‌ای", type: "income", amount: 10000, date: "1405/09/16", originalDocId: " acc-x " },
    { id: 1014, documentNumber: 14, title: "کلید غیرمرجع", type: "income", amount: 10000, date: "1405/09/16", loanId: 7, installmentId: 7, note7: 7 },
    { id: 1015, documentNumber: 15, title: "ارجاع falsy", type: "income", amount: 10000, date: "1405/09/16", referenceDocNumber: 0, sourceDocId: false },
    { id: 1016, documentNumber: "16", title: "شمارهٔ رشته‌ای", type: "income", amount: 10000, date: "1405/09/16" },
    { id: 1017, documentNumber: 17, title: "ارجاع به ۱۶", type: "income", amount: 10000, date: "1405/09/16", reversalOfDocNumber: "١٦", isReversal: true },
  ];
}

/**
 * `cancelLinkedDocument` و `showCancelDialog` واقعی 201 روی [items] با ذخیره‌سازی و DOM ساختگی: `read`/`write` روی یک متغیر،
 * `document.createElement` شیء ساده با `textContent`/`children`؛ هیچ مرورگری لازم نیست.
 */
function loadCancel(items) {
  const text = fs.readFileSync(SCRIPT, "utf8");
  const helpers = text.substring(text.indexOf("var clean = "), text.indexOf("var actionLabel = "));
  const cancel = text.substring(text.indexOf("var cancelLinkedDocument = "), text.indexOf("var setLocked = "));
  let stored = JSON.stringify(items);
  let shown = null;
  const element = (tag) => {
    const node = {
      tag, children: [], textContent: "", className: "", attrs: {},
      classList: { add() {}, remove() {} },
      setAttribute(k, v) { this.attrs[k] = v; }, addEventListener() {}, focus() {}, remove() {},
      appendChild(child) { this.children.push(child); return child; },
    };
    return node;
  };
  const document = { createElement: element, querySelectorAll: () => [], body: { appendChild(node) { shown = node; } } };
  const window = { __safeGet: () => stored, __safeSet: (k, v) => { stored = v; return true; } };
  const sessionStorage = { setItem() {} };
  // eslint-disable-next-line no-new-func
  const api = new Function("window", "document", "sessionStorage", "localStorage",
    helpers + cancel + "\nreturn { cancelLinkedDocument, showCancelDialog, parentsFor, linkedDocuments, read };")(window, document, sessionStorage, null);
  return { api, stored: () => JSON.parse(stored), dialog: () => shown };
}

/** اسناد ساختگی لغو: اصلاحیه، رسیدهای برگشت وجه جزئی/کامل، چک برگشتی با اصلاحیه، چک تسویه‌شده، سند وابستهٔ پیوست‌دار. */
function cancelDocuments() {
  return [
    { id: 2001, documentNumber: 1, title: "خرید نان", type: "expense", amount: 250000, date: "1405/09/10", account: "ملت", category: "خوراک", reversedByDocNumber: 2 },
    { id: 2002, documentNumber: 2, title: "اصلاحیه نان", type: "income", amount: 250000, date: "1405/09/11", isReversal: true, reversalOfDocNumber: 1 },
    { id: 2003, documentNumber: 3, title: "خرید کفش", type: "expense", amount: 900000, date: "1405/09/12", refundAmount: 900000, refundStatus: "refunded", reversedByDocNumber: 5 },
    { id: 2004, documentNumber: 4, title: "برگشت وجه ۱", type: "income", amount: 300000, date: "1405/09/13", isReversal: true, isRefundReceipt: true, reversalOfDocNumber: 3, refundOfDocNumber: 3 },
    { id: 2005, documentNumber: 5, title: "برگشت وجه ۲", type: "income", amount: 600000, date: "1405/09/14", isReversal: true, isRefundReceipt: true, reversalOfDocNumber: 3, refundOfDocNumber: "۳" },
    { id: 2006, documentNumber: 6, title: "خرید لباس", type: "expense", amount: 400000, date: "1405/09/12", refundAmount: 100000, refundStatus: "partial" },
    { id: 2007, documentNumber: 7, title: "برگشت وجه لباس", type: "income", amount: 100000, date: "1405/09/13", isRefundReceipt: true, refundOfDocNumber: 6 },
    { id: 2008, documentNumber: 8, title: "چک اجاره", type: "expense", amount: 3000000, date: "1405/09/12", method: "check", account: "بانک",
      check: { number: "77", status: "bounced", returnedWithCorrection: true, correctionDate: "1405/09/14", correctionDescription: "برگشت", debtCanceled: true, debtCanceledDate: "1405/09/14" } },
    { id: 2009, documentNumber: 9, title: "اصلاحیه چک", type: "income", amount: 3000000, date: "1405/09/14", isReversal: true, reversalOfDocNumber: 8 },
    { id: 2010, documentNumber: 10, title: "چک تسویه‌شده", type: "income", amount: 500000, date: "1405/09/12", method: "check", account: "صندوق",
      check: { number: "78", status: "bounced", resolutionAccount: "صندوق" } },
    { id: 2011, documentNumber: 11, title: "پیوست چک", type: "income", amount: 500000, date: "1405/09/14", isReversal: true, reversalOfDocNumber: 10 },
    { id: 2012, documentNumber: 12, title: "سند میانی", type: "expense", amount: 70000, date: "1405/09/15", sourceTransactionId: 2001 },
    { id: 2013, documentNumber: 13, title: "پیوست میانی", type: "expense", amount: 1000, date: "1405/09/15", parentTransactionId: 2012 },
    { id: 2014, documentNumber: 14, title: "سند آزاد", type: "expense", amount: 1000, date: "1405/09/16" },
    { id: 2015, documentNumber: 15, title: "چک دریافتی", type: "income", amount: 800000, date: "1405/09/12", method: "check", account: "ملت",
      check: { number: "79", status: "refunded" }, reversedByDocNumber: 16 },
    { id: 2016, documentNumber: 16, title: "رسید چک", type: "expense", amount: 800000, date: "1405/09/15", isRefundReceipt: true, refundOfDocNumber: 15 },
  ];
}

function buildCancels() {
  const out = [];
  for (const child of cancelDocuments()) {
    const items = cancelDocuments();
    const run = loadCancel(items);
    const source = items.find((item) => item.id === child.id);
    const parents = run.api.parentsFor(source, items);
    let dialog = null;
    if (parents.length) {
      run.api.showCancelDialog(source, parents);
      const panel = run.dialog().children[0];
      const actions = panel.children[4];
      dialog = { title: panel.children[0].textContent, description: panel.children[1].textContent, reference: panel.children[2].textContent, confirm: actions.children[0].textContent };
    }
    const ok = run.api.cancelLinkedDocument(child.id);
    out.push({ id: String(child.id), ok, dialog, after: ok ? run.stored() : null });
  }
  return { transactions: cancelDocuments(), results: out };
}

function buildFixtures() {
  const rules = loadRules();
  const items = documents();
  const ids = (list) => list.map((t) => String(t.id));
  const cases = items.map((t) => ({
    id: String(t.id),
    documentNumber: rules.documentNumber(t) == null ? null : String(rules.documentNumber(t)),
    linked: ids(rules.linkedDocuments(t, items)),
    parents: ids(rules.parentsFor(t, items)),
    linkedLabel: rules.linkedLabel(t),
    resolutionAccount: t.check && t.check.resolutionAccount ? String(t.check.resolutionAccount) : null,
  }));
  const same = [["۱۲", "12"], [" 12 ", "12"], ["١٢", "12"], ["12", "012"], ["", ""]].map(([a, b]) => ({ a, b, equal: rules.sameReference(a, b) }));
  return { transactions: items, cases, same, cancels: buildCancels() };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 2) + "\n";
}

if (require.main === module) {
  if (process.argv.includes("--write")) fs.writeFileSync(OUTPUT, serialize());
  else process.stdout.write(serialize());
}

module.exports = { OUTPUT, buildFixtures, serialize, loadRules, loadCancel };
