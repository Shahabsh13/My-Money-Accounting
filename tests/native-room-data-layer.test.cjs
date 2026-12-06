const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (file) => fs.readFileSync(path.join(root, file), 'utf8');
const appSrc = 'app/src/main/java/com/maymoney/app';
const listKt = (dir) => {
  const abs = path.join(root, dir);
  if (!fs.existsSync(abs)) return [];
  return fs.readdirSync(abs, { withFileTypes: true }).flatMap((entry) => {
    const rel = path.join(dir, entry.name);
    if (entry.isDirectory()) return listKt(rel);
    return entry.name.endsWith('.kt') ? [rel] : [];
  });
};

test('Room data layer is configured additively with KSP', () => {
  const rootGradle = read('build.gradle');
  const appGradle = read('app/build.gradle');
  assert.match(rootGradle, /id 'com\.google\.devtools\.ksp' version '2\.2\.0-[0-9.]+' apply false/);
  assert.match(appGradle, /id 'com\.google\.devtools\.ksp'/);
  assert.match(appGradle, /implementation 'androidx\.room:room-runtime:/);
  assert.match(appGradle, /ksp 'androidx\.room:room-compiler:/);
});

test('Native Room database uses its own file and never the WebView SQLite store', () => {
  const database = read(`${appSrc}/data/local/db/AppDatabase.kt`);
  const container = read(`${appSrc}/di/AppContainer.kt`);
  const mainActivity = read(`${appSrc}/MainActivity.java`);
  assert.match(database, /const val DATABASE_NAME = "maymoney_native\.db"/);
  assert.match(container, /AppDatabase\.DATABASE_NAME/);
  assert.doesNotMatch(container, /LEGACY_WEBVIEW_DATABASE_NAME|hesabno_native_store/);
  assert.match(mainActivity, /NATIVE_SQL_DB = "hesabno_native_store\.db"/);
});

test('Room data layer and DI container are not wired into any Activity or UI yet', () => {
  const sources = [
    `${appSrc}/MainActivity.java`,
    'app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt',
    ...listKt(`${appSrc}/ui`),
  ];
  for (const file of sources) {
    assert.doesNotMatch(read(file), /AppDatabase|AppContainer|com\.maymoney\.app\.data\b|com\.maymoney\.app\.di\b/,
      `${file} must not use the Room layer yet`);
  }
  assert.doesNotMatch(read('app/src/main/AndroidManifest.xml'), /maymoney_native|AppContainer/);
});

test('clean architecture: domain is pure Kotlin and dependencies point inward', () => {
  for (const file of listKt(`${appSrc}/domain`)) {
    const text = read(file);
    assert.doesNotMatch(text, /^import (android|androidx|kotlinx\.serialization|com\.maymoney\.app\.(data|di|ui))\b/m,
      `${file} must not depend on Android, Room, serialization or outer layers`);
  }
  for (const file of listKt(`${appSrc}/data`)) {
    assert.doesNotMatch(read(file), /^import com\.maymoney\.app\.(ui|di)\b/m, `${file} must not depend on ui/di`);
  }
  for (const file of listKt(`${appSrc}/domain/repository`)) {
    assert.match(read(file), /^interface \w+/m, `${file} must only declare an interface`);
  }
});

test('one top-level type per file in the new layers, named after the file', () => {
  const dirs = ['domain/model', 'domain/repository', 'domain/migration', 'domain/usecase', 'data/local/entity', 'data/local/dao',
    'data/local/db', 'data/local/query', 'data/local/legacy', 'data/migration', 'data/repository', 'di'];
  for (const dir of dirs) {
    for (const file of listKt(`${appSrc}/${dir}`)) {
      const types = [...read(file).matchAll(/^(?:data |abstract |sealed |enum )?(?:class|interface|object) (\w+)/gm)].map((m) => m[1]);
      assert.equal(types.length, 1, `${file} must declare exactly one top-level type`);
      assert.equal(`${types[0]}.kt`, path.basename(file), `${file} must be named after its type`);
    }
  }
  for (const file of listKt(`${appSrc}/data/local/entity`)) assert.match(path.basename(file), /Entity\.kt$/);
  for (const file of listKt(`${appSrc}/data/local/dao`)) assert.match(path.basename(file), /Dao\.kt$/);
  for (const file of listKt(`${appSrc}/data/repository`)) assert.match(path.basename(file), /RepositoryImpl\.kt$/);
  const useCaseRoot = path.join(root, appSrc, 'domain/usecase');
  for (const entry of fs.readdirSync(useCaseRoot, { withFileTypes: true })) {
    if (entry.isFile()) assert.match(entry.name, /UseCase\.kt$/, `domain/usecase/${entry.name} must be a *UseCase`);
  }
});

test('every Room entity keeps an extraJson column (or a raw value) so legacy fields survive', () => {
  const files = listKt(`${appSrc}/data/local/entity`);
  assert.ok(files.length >= 14, 'expected at least 14 entities');
  for (const file of files) {
    const text = read(file);
    assert.match(text, /@Entity\(/, `${file} must be a Room entity`);
    if (/StoredValueEntity|CatalogItemEntity/.test(file)) assert.match(text, /val (rawValue|valueJson): String/);
    else assert.match(text, /val extraJson: String\?/, `${file} must keep extraJson`);
  }
});

test('Room schema is exported and compound document legs live in their own indexed table', () => {
  const appGradle = read('app/build.gradle');
  const database = read(`${appSrc}/data/local/db/AppDatabase.kt`);
  const legs = read(`${appSrc}/data/local/entity/TransactionLegEntity.kt`);
  const transactions = read(`${appSrc}/data/local/entity/TransactionEntity.kt`);
  assert.match(appGradle, /arg\('room\.schemaLocation', "\$projectDir\/schemas"\)/);
  assert.match(database, /exportSchema = true/);
  assert.match(database, /TransactionLegEntity::class/);
  assert.match(legs, /tableName = "transaction_legs"/);
  assert.match(legs, /ForeignKey\([\s\S]*entity = TransactionEntity::class[\s\S]*childColumns = \["transactionId"\]/);
  assert.match(legs, /Index\("transactionId"\)/);
  assert.match(legs, /Index\("account"\)/);
  for (const column of ['date', 'account', 'destinationAccount', 'type']) {
    assert.match(transactions, new RegExp(`Index\\("${column}"\\)`), `transactions must index ${column}`);
  }
  assert.match(read(`${appSrc}/data/local/entity/InstallmentEntity.kt`), /Index\(value = \["loanId", "dueDate"\]\)/);
  assert.match(read(`${appSrc}/data/local/entity/ChequeEntity.kt`), /Index\("dueDate"\)/);
  assert.match(read(`${appSrc}/data/local/entity/BankSmsEntity.kt`), /Index\("date"\)/);
});

test('legacy migration reads the WebView store read-only and is not wired into any Activity, UI or DI yet', () => {
  const sourceFile = read(`${appSrc}/data/local/legacy/SqliteLegacyKeyValueSource.kt`);
  assert.match(sourceFile, /SQLiteDatabase\.OPEN_READONLY/);
  assert.doesNotMatch(sourceFile, /OPEN_READWRITE|CREATE_IF_NECESSARY|execSQL|\.insert|\.update|\.delete|\.replace|DROP|DELETE|INSERT|UPDATE/);
  assert.match(read(`${appSrc}/domain/migration/LegacyKeyValueSource.kt`), /^interface LegacyKeyValueSource/m);
  assert.match(read(`${appSrc}/domain/migration/LegacyDataMigrator.kt`), /^interface LegacyDataMigrator/m);
  const consumers = [
    `${appSrc}/MainActivity.java`,
    `${appSrc}/di/AppContainer.kt`,
    'app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt',
    ...listKt(`${appSrc}/ui`),
  ];
  for (const file of consumers) {
    assert.doesNotMatch(read(file), /LegacyDataMigrator|SqliteLegacyKeyValueSource|RoomNativeSnapshotWriter/,
      `${file} must not run the legacy migration yet`);
  }
});

test('ledger use cases: pure domain calculators, SQL aggregates behind a repository, background dispatchers, not wired to UI', () => {
  const ledgerDir = `${appSrc}/domain/usecase/ledger`;
  for (const name of ['JsText', 'AccountTree', 'AccountContext', 'LedgerState', 'LedgerStep', 'LedgerBalanceCalculator',
    'AccountStatementCalculator', 'TransactionSplitter', 'LedgerTotalsCalculator']) {
    assert.ok(fs.existsSync(path.join(root, ledgerDir, `${name}.kt`)), `${name}.kt must exist in domain/usecase/ledger`);
  }
  for (const file of listKt(ledgerDir)) {
    assert.doesNotMatch(read(file), /^import kotlinx\.coroutines\.Dispatchers\.(Main|IO)/m, `${file} must stay dispatcher-free`);
  }
  for (const name of ['GetAccountBalancesUseCase', 'GetAccountBalanceUseCase', 'GetAccountStatementUseCase',
    'GetMonthlyTotalsUseCase', 'GetPeriodTotalsUseCase']) {
    const text = read(`${appSrc}/domain/usecase/${name}.kt`);
    assert.match(text, new RegExp(`^class ${name}\\(`, 'm'));
    assert.doesNotMatch(text, /TransactionRepository|getAll\(\)/, `${name} must not load the full transaction list`);
  }
  assert.match(read(`${appSrc}/domain/repository/LedgerRepository.kt`), /^interface LedgerRepository/m);

  const sql = read(`${appSrc}/data/local/query/LedgerSql.kt`);
  for (const name of ['BALANCE_BUCKETS', 'BALANCE_LEG_SUMS', 'COMPOUND_SIGNATURES', 'SPLIT_SELECT', 'SPLIT_LEG_SELECT']) {
    assert.match(sql, new RegExp(`const val ${name} =[\\s\\S]*?SUM\\(`), `${name} must aggregate in SQL`);
  }
  assert.match(sql, /GROUP BY account, category/);
  assert.match(sql, /date BETWEEN :fromDate AND :toDate/);
  for (const match of sql.matchAll(/SELECT \* FROM (transactions|transaction_legs)([^"]*)"/g)) {
    assert.match(match[2], /WHERE/, `row query must be targeted, not a full-table load: ${match[0]}`);
  }
  const dao = read(`${appSrc}/data/local/dao/LedgerDao.kt`);
  assert.doesNotMatch(dao, /@Query\("/, 'LedgerDao query text lives in LedgerSql (the JVM SQL test runs the same constants)');
  const impl = read(`${appSrc}/data/repository/LedgerRepositoryImpl.kt`);
  assert.match(impl, /Dispatchers\.IO/);
  assert.match(impl, /withContext\(ioDispatcher\)/);
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/ledger/LedgerJsDifferentialTest.kt')));
  assert.ok(fs.existsSync(path.join(root, 'app/src/test/java/com/maymoney/app/ledger/LedgerSqlAggregatesTest.kt')));
  assert.match(read('app/build.gradle'), /testImplementation 'org\.xerial:sqlite-jdbc:/);

  const consumers = [
    `${appSrc}/MainActivity.java`,
    'app/src/debug/java/com/maymoney/app/nativepreview/NativeMigrationPreviewActivity.kt',
    ...listKt(`${appSrc}/ui`),
  ];
  for (const file of consumers) {
    assert.doesNotMatch(read(file), /UseCase|LedgerRepository|LedgerDao|domain\.usecase/, `${file} must not use the ledger use cases yet`);
  }
});
