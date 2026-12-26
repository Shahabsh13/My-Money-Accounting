/*
 * fixture آزمون تفاضلی Kotlin ⇄ JS دکمه‌های نوشتن «مدیریت پروژه و خانواده» (فاز C، برش C-7b) نباید از کد واقعی
 * `077-hesabno-project-family-management.js` (`openModal`، `renderModal`، `save-modal`، `delete`، `isUsed`) عقب بیفتد.
 * `app/src/test/resources/projects/js-project-family-write-fixtures.json` را آزمون JVM `ProjectFamilyWriteRulesTest` می‌خواند؛
 * اگر WebView عوض شود این‌جا می‌شکند تا fixture و Kotlin هم‌گام شوند:
 *   node tools/js/native-project-family-write-fixtures.cjs --write
 */
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const fixtures = require('../tools/js/native-project-family-write-fixtures.cjs');

test('committed project/family-write fixtures equal a fresh run of the real 077 code', () => {
  assert.equal(fs.readFileSync(fixtures.OUTPUT, 'utf8'), fixtures.output(), 'run: node tools/js/native-project-family-write-fixtures.cjs --write');
});

test('project/family-write fixtures cover add, errors, in-use guard, members dual key and the B109–B113 WebView behaviours', () => {
  const data = JSON.parse(fixtures.output());
  const last = (list, name) => {
    const s = list.find((x) => x.name === name);
    assert.ok(s, name);
    return s.steps[s.steps.length - 1].after;
  };
  const add = last(data.scenarios, 'add-project');
  assert.equal(add.status, 'مورد جدید اضافه شد.');
  assert.equal(add.rows[add.rows.length - 1], 'باغ ویلا', 'the name is trimmed and inner spaces collapse');
  assert.equal(last(data.scenarios, 'add-duplicate').modal.error, 'این نام قبلاً ثبت شده است.');
  assert.equal(last(data.scenarios, 'delete').status, 'این مورد در اسناد استفاده شده و قابل حذف نیست.');
  const members = data.scenarios.find((s) => s.name === 'members').steps[2].after.storage;
  assert.deepEqual(members['hesabno:familyMembers'], members['hesabno:family_members'], 'adding a member writes both keys');
  assert.deepEqual(last(data.bugs, 'B109-legacy-members-wiped').storage['hesabno:family_members'], ['خواهر'], 'WebView drops old-key members (B109 in Native)');
  assert.deepEqual(last(data.bugs, 'B112-duplicate-delete').storage['hesabno:projectMeta'], {}, 'WebView drops shared meta (B112 in Native)');
});
