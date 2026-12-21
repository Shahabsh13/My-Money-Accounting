/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS قفل اسناد مرتبط (فاز C، برش C-1) نباید از اسکریپت واقعی 201 عقب بیفتد.
 * `app/src/test/resources/transactions/js-linked-documents-fixtures.json` را آزمون JVM `LinkedDocumentRulesTest` می‌خواند؛
 * اگر 201 عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-linked-documents-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-linked-documents-fixtures.cjs');

test('committed linked-document fixtures equal a fresh run of the real script 201 helpers', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.serialize(), 'run: node tools/js/native-linked-documents-fixtures.cjs --write');
});

test('linked-document fixtures cover corrections, refunds, check replacements, nested references and falsy numbers', () => {
  const { cases } = fixtures.buildFixtures();
  const labels = new Set(cases.map((c) => c.linkedLabel));
  for (const label of ['سند اصلاحی', 'برگشت وجه', 'پرداخت جایگزین', 'سند مرتبط']) assert.ok(labels.has(label), label);
  assert.ok(cases.some((c) => c.linked.length >= 2), 'a document with several linked documents');
  assert.ok(cases.some((c) => c.resolutionAccount), 'a check settled with a replacement account');
  assert.ok(cases.some((c) => c.linked.length === 0 && c.parents.length === 0), 'a free document');
});
