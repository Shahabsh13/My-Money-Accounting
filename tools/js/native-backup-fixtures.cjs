#!/usr/bin/env node
/*
 * fixture آزمون‌های JVM «پشتیبان‌گیری و بازیابی» (بند ۷ فاز الف مهاجرت Native).
 *
 * همهٔ پشتیبان‌ها **مصنوعی**‌اند (هیچ دادهٔ کاربر). خروجی با کد واقعی WebView ساخته می‌شود:
 *   • `gq` و مسیریابی JSON در `U4` از `067-inline.js` (تحلیل «سپر سلامت فایل پشتیبان» در زبانهٔ بازیابی)،
 *   • `validateResetData`/`backupKeys` از `108-hesabno-complete-reset-flow.js` (۲۴ و ۲۳ کلید)،
 *   • `validateEnvelope`/`planRestore` ماژول خالص `src/domain/backup.js`،
 *   • قالب رمزگذاری‌شدهٔ اسکریپت 203 (PBKDF2-SHA256 ۳۱۰٬۰۰۰ دور + AES-GCM) با salt/iv ثابت تا خروجی قطعی بماند.
 * آزمون `tests/native-backup-fixtures.test.cjs` بررسی می‌کند فایل commit‌شده با اجرای تازه یکی است:
 *   node tools/js/native-backup-fixtures.cjs --write
 */
"use strict";
const fs = require("fs");
const path = require("path");
const vm = require("vm");
const crypto = require("crypto");

const root = path.resolve(__dirname, "..", "..");
const scripts = path.join(root, "webview-reference/assets/src/scripts");
const OUTPUT = path.join(root, "app/src/test/resources/backup/js-backup-fixtures.json");
const TODAY = "1405/09/22";

function slice(text, start, end) {
  const from = text.indexOf(start);
  const to = text.indexOf(end, from + start.length);
  if (from < 0 || to < 0) throw new Error("not found: " + start + " … " + end);
  return text.slice(from, to);
}

/** `backupKeys` و `validateResetData` واقعی 108 (فقط تعریف‌ها، بدون DOM). */
function load108() {
  const text = fs.readFileSync(path.join(scripts, "108-hesabno-complete-reset-flow.js"), "utf8");
  const head = slice(text, "var backupKeys", "var resetStateKeys");
  const validate = slice(text, "var matchesDeclaredKeys", "var restoreResetData");
  const context = {};
  vm.runInNewContext(head + validate + "\nthis.out = { backupKeys: backupKeys, legacyBackupKeys: legacyBackupKeys, validateResetData: validateResetData };", context);
  return context.out;
}

/** `gq` و `U4` واقعی 067 با `Rt` ثابت؛ `U4` فقط برای تشخیص «پشتیبان My Money» صدا زده می‌شود. */
function load067(validateResetData) {
  const text = fs.readFileSync(path.join(scripts, "067-inline.js"), "utf8");
  const gq = slice(text, "function gq(t,s){", "const vq=(");
  const u4 = slice(text, "async function U4(t,s,n){", "async function ");
  const route = u4.slice(u4.indexOf("const isParmisJson="), u4.indexOf("return gq(o,s);"));
  const context = { window: { __hesabnoValidateResetData: validateResetData }, Rt: () => TODAY };
  vm.runInNewContext(gq + "\nthis.gq = gq;\nthis.routesToGq = function (o) { " + route + "return true; return false; };", context);
  return context;
}

const backupJs = require(path.join(root, "webview-reference/assets/src/domain/backup.js"));

/* ---------- دادهٔ مصنوعی ---------- */
const accounts = [
  { id: 1, group: "bank", code: "101", name: "بانک ملی", parentId: null, active: true, initialBalance: 20000000 },
  { id: 2, group: "cash", code: "102", name: "صندوق", parentId: null, active: true },
  { id: 3, group: "expense", code: "501", name: "خرید روزانه و سوپرمارکت", picture: "🛒", parentId: null, active: true, locked: true },
  { id: 4, group: "income", code: "601", name: "حقوق", parentId: null, active: true, futureField: { nested: [1, 2] } },
  { id: "acc-x", group: "person", name: "حساب نمونه جدید", parentId: null },
];
const existing = [{ name: "بانک ملی" }, { name: " صندوق " }, { name: "حقوق" }];
const transactions = [
  { id: 1, documentNumber: 1, title: "واریز حقوق", amount: 45000000, date: "1405/09/01", type: "income", account: "بانک ملی", category: "حقوق" },
  { id: 2, documentNumber: 2, title: "خرید", amount: 1250000, date: "1405/09/03", type: "expense", account: "صندوق", category: "خرید روزانه و سوپرمارکت", notes: "نقدی" },
  { id: "tx-3", documentNumber: "3", amount: "350000", date: "1405/08/30", type: "transfer", account: "بانک ملی", destinationAccount: "صندوق", feeAmount: 5000 },
  { id: 4, documentNumber: 4, amount: 900000, date: "1405/09/10", type: "expense", isCompound: true,
    compoundSources: [{ id: "s1", account: "بانک ملی", amount: 900000 }], compoundDestinations: [{ id: "d1", account: "خرید روزانه و سوپرمارکت", amount: 900000 }] },
  { id: 5, documentNumber: 5, amount: 2000000, date: "1405/09/12", type: "income", method: "check", check: { number: "77", status: "pending" }, account: "حساب نمونه جدید" },
];
const checks = [{ id: "c1", type: "received", amount: 2000000, dueDate: "1405/10/01", status: "pending" }];
const loans = [{ id: 9, type: "purchase", name: "یخچال", amount: 90000000, installmentsCount: 2 }];
const installments = [{ id: 901, loanId: 9, installmentNumber: 1, amount: 45000000, dueDate: "1405/10/01", status: "pending" }];
const budgets = [{ id: 1, category: "خرید روزانه و سوپرمارکت", amount: 5000000 }];
const fiscalYears = [{ id: "fy-1405", title: "سال مالی 1405", startDate: "1405/01/01", endDate: "1405/12/29", isClosed: false }];
const shortcuts = [{ id: 1, title: "قهوه", amount: 120000, type: "expense", account: "صندوق", category: "خرید روزانه و سوپرمارکت" }];
const projects = ["خانه"];
const familyMembers = ["سارا"];

function storage(overrides) {
  const keys = load108().backupKeys;
  const values = {
    "hesabno:accounts_v5": JSON.stringify(accounts),
    "hesabno:accounts": JSON.stringify(accounts),
    "hesabno:transactions": JSON.stringify(transactions),
    "hesabno:checks": JSON.stringify(checks),
    "hesabno:loans": JSON.stringify(loans),
    "hesabno:installments": JSON.stringify(installments),
    "hesabno:recurring_rules": "[]",
    "hesabno:budgets": JSON.stringify(budgets),
    "hesabno:fiscal_years": JSON.stringify(fiscalYears),
    "hesabno:active_fiscal_year_id": "fy-1405",
    "hesabno:shortcuts": JSON.stringify(shortcuts),
    "hesabno:familyMembers": JSON.stringify(familyMembers),
    "hesabno:family_members": null,
    "hesabno:projects": JSON.stringify(projects),
    "hesabno:homeWidgets": "[\"todayExpenses\",\"recent\"]",
    "hesabno:projectMeta": "{\"خانه\":{\"icon\":\"🏠\"}}",
    "hesabno:familyMemberMeta": null,
    "hesabno:payambank:inbox": "[{\"id\":\"s1\",\"date\":\"1405/09/01\",\"body\":\"برداشت ۱۲۰۰۰۰۰\"}]",
    "hesabno:payambank:custom_patterns": null,
    "hesabno:user_profile": "{\"fullName\":\"کاربر نمونه\",\"plan\":\"free\"}",
    "hesabno:local_snapshots": null,
    "hesabno:last_backup_date": "۲۰ آذر ۱۴۰۵، ۱۴:۳۲",
    "hesabno:exported_files": null,
    "hesabno:check_settlement_dates": "{\"c1\":\"1405/10/02\"}",
  };
  const out = {};
  keys.forEach((key) => { out[key] = values[key]; });
  return Object.assign(out, overrides || {});
}

function manualEnvelope(extra) {
  const storageData = storage();
  return Object.assign({
    version: "5.1", exportDate: "۲۲ آذر ۱۴۰۵، ۱۰:۱۵", shamsiDate: TODAY, timestamp: 1765609000000, currency: "rial", numberFormat: "comma",
    accounts, transactions, checks, loans, installments, budgets, fiscalYears, activeFiscalYearId: "fy-1405", shortcuts, familyMembers, projects,
    storageData,
    settingsData: { "hesabno:reminder": "true", "hesabno:reminderTime": "21:00", "hesabno:checkAlertDays": null, "hesabno:currency": "rial",
      "hesabno:theme": "dark", "hesabno:calendar": null, "hesabno:numFormat": "comma", "hesabno:dashboardPeriod": null,
      "hesabno:includeCashInDashboard": null, "hesabno:always_show_more_tx_options": null },
    attachments: {},
  }, extra || {});
}

function legacyStorage() {
  const data = storage();
  delete data["hesabno:check_settlement_dates"];
  return data;
}

function encrypted() {
  const passphrase = "synthetic-test-passphrase";
  const salt = Buffer.from("000102030405060708090a0b0c0d0e0f", "hex");
  const iv = Buffer.from("a0a1a2a3a4a5a6a7a8a9aaab", "hex");
  const entries = [["hesabno:accounts_v5", JSON.stringify(accounts)], ["hesabno:transactions", JSON.stringify(transactions)], ["hesabno:currency", "toman"], ["hesabno:theme", "light"]];
  const plaintext = JSON.stringify({ version: 1, createdAt: "2026-12-13T07:00:00.000Z", entries });
  const key = crypto.pbkdf2Sync(passphrase, salt, 310000, 32, "sha256");
  const cipher = crypto.createCipheriv("aes-256-gcm", key, iv);
  const body = Buffer.concat([cipher.update(Buffer.from(plaintext, "utf8")), cipher.final(), cipher.getAuthTag()]);
  return {
    passphrase, entries,
    envelope: { format: "hesabno-encrypted-backup", version: 1, kdf: { name: "PBKDF2", hash: "SHA-256", iterations: 310000, salt: salt.toString("base64") },
      cipher: { name: "AES-GCM", iv: iv.toString("base64") }, ciphertext: body.toString("base64") },
  };
}

function cases() {
  const enc = encrypted();
  const auto = {
    version: "5.1", updatedAt: 1765609000000, timestamp: 1765609000000, currency: "rial", accounts, transactions, storageData: storage(),
    entries: Object.assign(Object.fromEntries(Object.entries(storage()).filter((e) => e[1] !== null)), { "hesabno:currency": "rial", "hesabno:theme": "dark" }), attachments: {},
  };
  return [
    { name: "manual 5.1 (vq ge, 24 keys)", file: manualEnvelope() },
    { name: "reset backup 5.1 (108, toman, snapshots kept)", file: Object.assign(manualEnvelope({ currency: "toman" }), {
      shamsiDate: undefined, settingsData: undefined, storageData: storage({ "hesabno:local_snapshots": "[{\"id\":\"snap-1\",\"data\":\"{}\"}]", "hesabno:exported_files": "[]" }) }) },
    { name: "legacy 23-key storageData", file: manualEnvelope({ storageData: legacyStorage() }) },
    { name: "5.1 without storageData", file: { version: "5.1", exportDate: "1404/12/01", accounts, transactions } },
    { name: "auto/rolling backup (000a, entries)", file: auto },
    { name: "numeric version 5 and null storageData", file: Object.assign(manualEnvelope({ version: 5, storageData: null })) },
    { name: "numeric version 5.1, no dates", file: { version: 5.1, accounts, transactions: [{ id: 1, amount: 100 }, { id: 2, amount: "" }, { id: 3, amount: null }, { id: 4 }] } },
    { name: "no version, arrays only", file: { accounts: [], transactions: [{ id: 1, amount: 5, date: "1405/01/01" }] } },
    { name: "empty backup", file: { version: "5.1", accounts: [], transactions: [] } },
    { name: "encrypted (203)", file: enc.envelope },
    { name: "unsupported version", file: Object.assign(manualEnvelope({ version: "4.0" })) },
    { name: "missing transactions", file: { version: "5.1", accounts } },
    { name: "checks not an array", file: manualEnvelope({ checks: { a: 1 } }) },
    { name: "non-object document", file: manualEnvelope({ transactions: [transactions[0], "bad"] }) },
    { name: "invalid amount", file: manualEnvelope({ transactions: [transactions[0], { id: 9, amount: "12a5" }] }) },
    { name: "storageData unknown key", file: manualEnvelope({ storageData: Object.assign(storage(), { "hesabno:other": "x" }) }) },
    { name: "storageData non-string value", file: manualEnvelope({ storageData: storage({ "hesabno:budgets": 5 }) }) },
    { name: "storageData corrupted JSON", file: manualEnvelope({ storageData: storage({ "hesabno:budgets": "[{bad" }) }) },
    { name: "storageData whitespace JSON", file: manualEnvelope({ storageData: storage({ "hesabno:loans": "   " }) }) },
    { name: "local snapshot data (envelope without arrays)", file: { version: "5.1", exportDate: "x", currency: "rial", storageData: storage() } },
    { name: "top-level array", file: [1, 2] },
    { name: "parmis-like json", file: { accounts: [{ id: 1, title: "ملی" }], transactions: [] } },
  ].map((c) => Object.assign(c, { passphrase: c.name.startsWith("encrypted") ? enc.passphrase : undefined }));
}

function clean(value) {
  return JSON.parse(JSON.stringify(value === undefined ? null : value));
}

function buildFixtures() {
  const r108 = load108();
  const js = load067(r108.validateResetData);
  const opts = { keys: r108.backupKeys, legacyKeys: r108.legacyBackupKeys };
  const out = cases().map((c) => {
    const file = clean(c.file);
    const routed = js.routesToGq(file);
    const analysis = routed ? js.gq(file, existing) : null;
    const isObject = !!file && typeof file === "object" && !Array.isArray(file);
    const validation = isObject ? backupJs.validateEnvelope(file, opts) : null;
    const storageData = isObject ? file.storageData : undefined;
    const plan = isObject && storageData && typeof storageData === "object" ? backupJs.planRestore({}, storageData, opts) : null;
    return {
      name: c.name,
      text: JSON.stringify(file, null, 2),
      passphrase: c.passphrase || null,
      routesToGq: routed,
      gq: analysis && clean({
        success: analysis.success, errorMessage: analysis.errorMessage || null, healthVerified: analysis.healthVerified || false,
        sourceType: analysis.sourceType, sourceTitle: analysis.sourceTitle, sourceDescription: analysis.sourceDescription,
        transactionsCount: analysis.transactions.length, newAccounts: analysis.newAccounts.map((a) => ({ name: a.name, group: a.group === undefined ? null : a.group })),
        existingAccountsCount: analysis.existingAccountsCount, dateRange: analysis.dateRange, totalTurnover: analysis.totalTurnover,
        detectedCurrency: analysis.detectedCurrency, samplePreviewCount: analysis.samplePreview.length, rawRowCount: analysis.rawRowCount,
      }),
      validateResetData: isObject && storageData !== undefined && storageData !== null ? r108.validateResetData(storageData) : null,
      validateEnvelope: validation && {
        ok: validation.ok, errors: validation.errors.map((e) => e.code), warnings: validation.warnings.map((w) => w.code),
        accounts: validation.stats.accounts, transactions: validation.stats.transactions, storageKeys: validation.stats.storageKeys, legacy: validation.stats.legacy,
      },
      planRestore: plan && { ok: plan.ok, legacy: plan.legacy, writes: plan.writes.map((w) => w.key), deletes: plan.deletes, untouched: plan.untouched },
    };
  });
  return {
    generator: "tools/js/native-backup-fixtures.cjs", version: 1, today: TODAY,
    backupKeys: r108.backupKeys, legacyBackupKeys: r108.legacyBackupKeys, existingAccounts: existing.map((a) => a.name),
    encryptedEntries: encrypted().entries, cases: out,
  };
}

function serialize() {
  return JSON.stringify(buildFixtures(), null, 1) + "\n";
}

module.exports = { buildFixtures, serialize, OUTPUT };

if (require.main === module) {
  if (process.argv.includes("--write")) {
    fs.mkdirSync(path.dirname(OUTPUT), { recursive: true });
    fs.writeFileSync(OUTPUT, serialize());
    console.log("wrote " + path.relative(root, OUTPUT));
  } else {
    process.stdout.write(serialize());
  }
}
