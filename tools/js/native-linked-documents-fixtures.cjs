/*
 * تولید fixture آزمون تفاضلی Kotlin ⇄ JS برای قفل اسناد مرتبط (فاز C، برش C-1).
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
const SCRIPT = path.join(root, "app/src/main/assets/src/scripts/201-hesabno-linked-document-lock.js");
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
  return { transactions: items, cases, same };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 2) + "\n";
}

if (require.main === module) {
  if (process.argv.includes("--write")) fs.writeFileSync(OUTPUT, serialize());
  else process.stdout.write(serialize());
}

module.exports = { OUTPUT, buildFixtures, serialize, loadRules };
