// Owner decision 2026-12-29 13:40: separate installable build type `nativeApp` (applicationId com.maymoney.app) that opens
// straight into the Native host and keeps its data in the permanent Room file maymoney.db. The debug variant, its
// «پیش‌نمایش Native» launcher and the preview database maymoney_native.db stay exactly as they were. Not phase D.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');

test('nativeApp build type: main application id, not debuggable, shares the Native host, debug variant untouched', () => {
  const gradle = read('app/build.gradle');
  assert.match(gradle, /applicationId "com\.maymoney\.app"/);
  const block = gradle.match(/\n {8}nativeApp \{([\s\S]*?)\n {8}\}/);
  assert.ok(block, 'app/build.gradle declares the nativeApp build type');
  assert.match(block[1], /initWith release/);
  assert.doesNotMatch(block[1], /applicationIdSuffix|debuggable true/, 'nativeApp keeps com.maymoney.app and is not debuggable');
  assert.match(block[1], /signingConfig\(hasReleaseKey \? signingConfigs\.release : signingConfigs\.debug\)/);
  assert.match(gradle, /sourceSets \{\s*nativeApp \{\s*java\.srcDirs \+= 'src\/debug\/java'/);
  // debug variant unchanged: own id suffix and the preview launcher in the debug manifest.
  assert.match(gradle, /debug \{\s*applicationIdSuffix '\.native'\s*versionNameSuffix '-native-debug'\s*\}/);
  assert.match(read('app/src/debug/AndroidManifest.xml'), /NativeMigrationPreviewActivity[\s\S]*android\.intent\.category\.LAUNCHER/);
});

// Phase D (D-3): the WebView host is removed from the app (it was kept but not the launcher until then); its code stays in the repo
// only as the behaviour reference in webview-reference/ (outside the APK).
test('nativeApp manifest: Native host is the launcher with the normal name/icon; no WebView in the app', () => {
  const manifest = read('app/src/nativeApp/AndroidManifest.xml');
  assert.match(manifest, /android:name="\.nativeapp\.NativeAppActivity"[\s\S]*?android:label="@string\/app_name"[\s\S]*?android\.intent\.category\.LAUNCHER/);
  const merged = [manifest, read('app/src/main/AndroidManifest.xml')].map((m) => m.replace(/<!--[\s\S]*?-->/g, '')).join('\n');
  assert.doesNotMatch(merged, /MainActivity/, 'neither manifest declares the WebView host or its receivers');
  assert.doesNotMatch(manifest, /android:icon=/, 'the normal app icon comes from the main manifest');
  assert.ok(!fs.existsSync(path.join(root, 'app/src/main/java/com/maymoney/app/MainActivity.java')), 'WebView host is not compiled into the app');
  assert.ok(fs.existsSync(path.join(root, 'webview-reference/MainActivity.java')), 'WebView code stays in the repo as the reference');
});

test('nativeApp entry uses the permanent database, never the preview database or the debug menu', () => {
  const activity = read('app/src/nativeApp/java/com/maymoney/app/nativeapp/NativeAppActivity.kt');
  assert.match(activity, /class NativeAppActivity : NativeMigrationPreviewActivity\(\)/);
  assert.match(activity, /override val installedAppEntry: Boolean get\(\) = true/);
  const db = read('app/src/main/java/com/maymoney/app/data/local/db/AppDatabase.kt');
  assert.match(db, /const val DATABASE_NAME = "maymoney_native\.db"/);
  assert.match(db, /const val APP_DATABASE_NAME = "maymoney\.db"/);
  const container = read('app/src/main/java/com/maymoney/app/di/AppContainer.kt');
  assert.match(container, /fun forInstalledApp\(context: Context\): AppContainer = AppContainer\(context, AppDatabase\.APP_DATABASE_NAME\)/);
  const host = read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt');
  assert.match(host, /protected open val installedAppEntry: Boolean get\(\) = false/);
  assert.match(host, /if \(installedAppEntry\) AppContainer\.forInstalledApp\(applicationContext\) else AppContainer\(applicationContext\)/);
  // B231/B232: the start screen is the RouteNavigator's initial screen.
  assert.match(host, /RouteNavigator\(\s*if \(installedAppEntry\) SCREEN_HOME else SCREEN_MENU, TAB_BAR_SCREENS,/);
  assert.match(host, /val migrationViewModel by lazy \{ provider\[NativeMigrationViewModel::class\.java\] \}/);
  // the nativeApp sources never touch kv_store or the currency key
  const code = activity.replace(/\/\*[\s\S]*?\*\//g, '').replace(/\/\/.*$/gm, '');
  assert.doesNotMatch(code, /kv_store|hesabno:currency|legacyDataMigrator/);
});

test('CI builds and uploads the nativeApp APK in its own job, keeping the two existing jobs', () => {
  const workflow = read('.github/workflows/build-debug-apk.yml');
  assert.match(workflow, /name: Accounting and UI regression tests/);
  assert.match(workflow, /name: Build debug APK\n/);
  assert.match(workflow, /name: Build native app APK/);
  assert.match(workflow, /\.\/gradlew --no-daemon assembleNativeApp/);
  assert.match(workflow, /name: my-money-native-apk/);
  assert.match(workflow, /name: my-money-debug-apk/);
});

test('first-run seed (owner decision 2026-12-29 13:55, option A) = the WebView fresh-install output, no currency, no fiscal year', () => {
  const { build, OUT, EXCLUDED } = require('../tools/js/native-first-run-seed.cjs');
  const committed = fs.readFileSync(OUT, 'utf8');
  assert.equal(committed, build(), 'run node tools/js/native-first-run-seed.cjs');
  const seed = JSON.parse(committed);
  for (const key of EXCLUDED) assert.ok(!(key in seed), `${key} must not be in the seed`);
  assert.ok(!('hesabno:fiscal_years' in seed) && !('hesabno:active_fiscal_year_id' in seed));
  assert.equal(JSON.parse(seed['hesabno:accounts_v5']).length, 198);
  const seeder = read('app/src/main/java/com/maymoney/app/data/migration/NativeFirstRunSeeder.kt');
  assert.match(seeder, /LegacySnapshotParser\.parse\(values\)/, 'the seed goes through the tested WebView-JSON mapper');
  assert.doesNotMatch(seeder.replace(/\/\*[\s\S]*?\*\//g, ''), /clearAll\(\)/, 'the seed never clears data');
  const container = read('app/src/main/java/com/maymoney/app/di/AppContainer.kt');
  assert.match(container, /check\(databaseName == AppDatabase\.APP_DATABASE_NAME\)/, 'only the installed app database is seeded');
  assert.match(read('app/src/nativeApp/java/com/maymoney/app/nativeapp/NativeAppActivity.kt'), /"native\/first-run-seed\.json"/);
  assert.match(read('.github/workflows/build-debug-apk.yml'), /assets\/native\/first-run-seed\.json/);
});

// Owner report 2026-12-29 15:43: a fresh install of APK 188c3e7 had no account heads. The seed ran in a LaunchedEffect after
// onCreate had built every ViewModel; ReportsViewModel's init already wrote hesabno:reports_dateFilter, so the seeder saw a
// "non-empty" database. The seed must run before any ViewModel/factory exists and never inside the Compose content.
test('installed app seeds the first-run data in onCreate before any ViewModel is created', () => {
  const host = read('app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt')
    .replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '');
  const onCreate = host.slice(host.indexOf('override fun onCreate('));
  const seedAt = onCreate.indexOf('if (installedAppEntry) seedFirstRunBeforeUi(container)');
  assert.ok(seedAt > 0, 'onCreate seeds the installed app before building its UI');
  assert.ok(seedAt < onCreate.indexOf('viewModelFactory {'), 'the seed runs before the ViewModel factory');
  assert.ok(seedAt < onCreate.indexOf('ViewModelProvider('), 'the seed runs before any ViewModel is created');
  const content = onCreate.slice(onCreate.indexOf('setContent {'));
  assert.doesNotMatch(content, /seedInstalledAppFirstRun|firstRunSeedJson/, 'no seeding inside the Compose content');
  assert.match(host, /private fun seedFirstRunBeforeUi\(container: AppContainer\)[\s\S]*?runBlocking\(kotlinx\.coroutines\.Dispatchers\.IO\)[\s\S]*?seedInstalledAppFirstRun/);
  const seeder = read('app/src/main/java/com/maymoney/app/data/migration/NativeFirstRunSeeder.kt').replace(/\/\*[\s\S]*?\*\//g, '');
  assert.doesNotMatch(seeder, /countAll\(\)\.values\.any/, '"empty" means no user accounting data, not "every table is zero"');
});
