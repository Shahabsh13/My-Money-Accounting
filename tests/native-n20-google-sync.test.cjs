'use strict';
// N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): ورود با گوگل + همگام‌سازی پشتیبان با پوشهٔ پنهان برنامه در گوگل درایو (appDataFolder). قواعد ساختاری:
// فقط دامنهٔ drive.appdata، بی client secret، وابستگی‌های گوگل فقط در برنامهٔ نصبی، اینترنت فقط در manifest نسخهٔ نصبی، همگام‌سازی هرگز دادهٔ
// کاربر را نمی‌نویسد، device_preferences بیرون از ناظر تغییرها، نام یکسان پشتیبان‌ها و نگه‌داری ۱۰ نسخهٔ ابری.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const app = 'app/src/main/java/com/maymoney/app';
const native = 'app/src/nativeApp/java/com/maymoney/app/nativeapp';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('N20: only the drive.appdata scope, web client id as serverClientId, no client secret, no heavy Google API client', () => {
  const link = code(`${native}/GoogleAccountLink.kt`);
  assert.match(link, /GetSignInWithGoogleOption\.Builder\(WEB_CLIENT_ID\)/);
  assert.match(link, /643217085236-rgr4uov6io9jutknorfnkapigect9okt\.apps\.googleusercontent\.com/);
  assert.match(link, /Identity\.getAuthorizationClient\(app\)\.authorize\(request\)/);
  assert.match(link, /setRequestedScopes\(listOf\(Scope\(DriveAppDataClient\.SCOPE\)\)\)/);
  assert.match(link, /isGooglePlayServicesAvailable/, 'missing Play Services is a soft message');
  const client = code(`${app}/data/cloud/DriveAppDataClient.kt`);
  assert.match(client, /const val SCOPE = "https:\/\/www\.googleapis\.com\/auth\/drive\.appdata"/);
  assert.match(client, /spaces=appDataFolder/);
  assert.match(client, /"appDataFolder"/);
  const all = [link, client, code(`${app}/data/cloud/UrlConnectionTransport.kt`)].join('\n');
  assert.doesNotMatch(all, /client_secret|clientSecret|auth\/drive"|auth\/drive\.file|googleapis\.services\.drive|google-api-client/);
  const gradle = code('app/build.gradle');
  for (const dep of ['androidx.credentials:credentials:', 'androidx.credentials:credentials-play-services-auth:',
    'com.google.android.libraries.identity.googleid:googleid:', 'com.google.android.gms:play-services-auth:']) {
    assert.match(gradle, new RegExp(`nativeAppImplementation '${dep.replace(/\./g, '\\.')}`), dep);
    assert.match(gradle, new RegExp(`releaseImplementation '${dep.replace(/\./g, '\\.')}`), dep);
    assert.doesNotMatch(gradle, new RegExp(`^\\s*implementation '${dep.replace(/\./g, '\\.')}`, 'm'), `${dep} stays out of debug/tests`);
  }
  assert.doesNotMatch(gradle, /google-api-services-drive|google-api-client|okhttp/);
});

test('N20: internet only in the installed-app manifest; WorkManager upload with network constraint and backoff', () => {
  assert.match(read('app/src/nativeApp/AndroidManifest.xml'), /android\.permission\.INTERNET/);
  assert.doesNotMatch(read('app/src/main/AndroidManifest.xml'), /android\.permission\.INTERNET/);
  const worker = code(`${native}/CloudSyncWorker.kt`);
  assert.match(worker, /setRequiredNetworkType\(NetworkType\.CONNECTED\)/);
  assert.match(worker, /BackoffPolicy\.EXPONENTIAL/);
  assert.match(worker, /ExistingWorkPolicy\.APPEND_OR_REPLACE/);
  assert.match(worker, /Result\.retry\(\)/);
  const auto = code(`${native}/CloudAutoSync.kt`);
  assert.match(auto, /Debouncer\(scope, CloudSyncRules\.DEBOUNCE_MS\)/);
  assert.match(auto, /markChanged\(\)/);
});

test('N20: sync never writes user data, state only in device_preferences, observer skips device_preferences', () => {
  const use = code(`${app}/domain/usecase/cloud/CloudSyncUseCase.kt`);
  assert.match(use, /backups\.manualBackup\(stamp\)/, 'same JSON as «دانلود فایل پشتیبان (JSON)» so the existing restore reads it');
  assert.doesNotMatch(use, /recordManualBackup|markBackupDate|restore\(|hesabno:/);
  assert.match(use, /BackupNameRules\.uniqueName\(stamp, existing\.map \{ it\.name \}\)/);
  assert.match(use, /CloudSyncRules\.retentionVictims/);
  assert.match(code(`${app}/domain/usecase/cloud/CloudSyncRules.kt`), /const val KEEP = 10/);
  const keys = read(`${app}/domain/model/DevicePreferenceKey.kt`);
  for (const k of ['cloud_google_email', 'cloud_google_last_sync_ts', 'cloud_google_change_mark', 'cloud_google_synced_mark', 'cloud_google_passphrase']) {
    assert.ok(keys.includes(`"${k}"`), k);
  }
  const container = code(`${app}/di/AppContainer.kt`);
  const tables = container.match(/USER_DATA_TABLES: Array<String> = arrayOf\(([^)]*)\)/)[1];
  assert.ok(!tables.includes('device_preferences'));
  for (const t of ['accounts', 'transactions', 'stored_values', 'bank_sms', 'user_profile']) assert.ok(tables.includes(`"${t}"`), t);
});

test('N20: one name for every backup file; encrypted cloud backups reuse the 203 format', () => {
  const names = code(`${app}/domain/usecase/backup/BackupNameRules.kt`);
  assert.match(names, /const val PREFIX = "MyMoney_"/);
  assert.match(code(`${app}/domain/usecase/backup/BackupWriteRules.kt`), /fun manualFilename\(stamp: BackupStamp\): String = BackupNameRules\.fileName\(stamp\)/);
  const enc = code(`${app}/data/backup/EncryptedBackupEncoder.kt`);
  assert.match(enc, /EncryptedBackupDecoder\.FORMAT/);
  assert.match(enc, /EncryptedBackupDecoder\.ITERATIONS/);
  assert.match(enc, /AES\/GCM\/NoPadding/);
  assert.match(code(`${app}/data/backup/CloudBackupCipherImpl.kt`), /k != BackupStorageKeys\.CURRENCY/);
});
