const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const dataDir = 'app/src/main/java/com/maymoney/app/data';

test('Room data layer is configured additively with KSP', () => {
  const rootGradle = read('build.gradle');
  const appGradle = read('app/build.gradle');
  assert.match(rootGradle, /id 'com\.google\.devtools\.ksp' version '2\.2\.0-[0-9.]+' apply false/);
  assert.match(appGradle, /id 'com\.google\.devtools\.ksp'/);
  assert.match(appGradle, /implementation 'androidx\.room:room-runtime:/);
  assert.match(appGradle, /ksp 'androidx\.room:room-compiler:/);
});

test('Native Room database uses its own file and never the WebView SQLite store', () => {
  const database = read(`${dataDir}/AppDatabase.kt`);
  const mainActivity = read('app/src/main/java/com/maymoney/app/MainActivity.java');
  assert.match(database, /const val DATABASE_NAME = "maymoney_native\.db"/);
  assert.doesNotMatch(database, /databaseBuilder\([^)]*LEGACY_WEBVIEW_DATABASE_NAME/);
  assert.match(mainActivity, /NATIVE_SQL_DB = "hesabno_native_store\.db"/);
});

test('Room data layer is not wired into any Activity or production UI yet', () => {
  const sources = [
    'app/src/main/java/com/maymoney/app/MainActivity.java',
    'app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt',
  ];
  for (const file of sources) {
    const text = read(file);
    assert.doesNotMatch(text, /AppDatabase|com\.maymoney\.app\.data/, `${file} must not use the Room layer yet`);
  }
  const manifest = read('app/src/main/AndroidManifest.xml');
  assert.doesNotMatch(manifest, /maymoney_native/);
});

test('every Room entity keeps an extraJson column (or is a verbatim value/list table) so legacy fields survive', () => {
  const entities = read(`${dataDir}/entity/Entities.kt`);
  const blocks = entities.split('@Entity(').slice(1);
  assert.ok(blocks.length >= 14, 'expected at least 14 entities');
  for (const block of blocks) {
    const name = /data class (\w+)/.exec(block)[1];
    if (name === 'StoredValueEntity' || name === 'CatalogItemEntity') {
      assert.match(block, /val (rawValue|valueJson): String/, `${name} must keep the raw value`);
    } else {
      assert.match(block, /val extraJson: String\?/, `${name} must keep extraJson`);
    }
  }
});
