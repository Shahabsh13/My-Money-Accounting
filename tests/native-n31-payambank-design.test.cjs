'use strict';
// N31 (طراحی تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۲۵؛ نمونه‌های n31-*): «بانک‌های شناخته‌شده» با آخرین پیامک پیدا‌شده، «افزودن شماره» و
// «ساخت الگو از این نمونه»؛ حذف زبانهٔ «پردازش و تست پیامک» و برگهٔ «افزودن پیامک دستی» صندوق؛ فرم تازهٔ «ارسال الگوی جدید» با تشخیص
// خودکار و رنگ بخش‌ها؛ الگو از جای بخش‌ها (smsLayout در extraJson، همان ذخیره/اولویت/پشتیبان). همیشه ریال.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const app = 'app/src/main/java/com/maymoney/app';
const feature = `${app}/ui/feature/payambank`;
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('N31: two tabs only; the analyzer tab and every pointer to it are gone', () => {
  assert.match(code(`${feature}/PayambankTab.kt`), /enum class PayambankTab \{ INBOX, PATTERNS \}/);
  for (const f of fs.readdirSync(path.join(root, feature))) {
    assert.doesNotMatch(code(`${feature}/${f}`), /"پردازش و تست|«پردازش و تست|AnalyzerTab\(/, f);
  }
  const screen = code(`${feature}/PayambankScreen.kt`);
  assert.match(screen, /"افزودن پیامک دستی"/);
  assert.match(screen, /actions\.onManual\(true\)/);
  assert.match(screen, /if \(state\.tab == PayambankTab\.INBOX && state\.manualOpen\) ManualSmsSheet\(state, actions\)/);
  assert.match(screen, /با «افزودن پیامک دستی» وارد کنید/);
  assert.match(code(`${feature}/PayambankWriteViews.kt`), /افزودن پیامک دستی در «صندوق پیامک‌ها» به‌تنهایی الگو نمی‌سازد/);
});

test('N31: manual sheet reuses the analyzer; unknown ⇒ amber note + «ساخت الگو از این پیامک», add disabled', () => {
  const v = code(`${feature}/PayambankN31Views.kt`);
  for (const t of ['افزودن پیامک دستی', 'متن پیامک بانکی را بچسبانید؛ بقیه خودکار خوانده می‌شود.', 'افزودن به صندوق',
    'این پیامک با الگوهای فعلی شناسایی نشد', 'ساخت الگو از این پیامک', 'مانده پس از تراکنش:', 'در پیامک نیامده']) {
    assert.ok(v.includes(t), t);
  }
  assert.match(v, /if \(enabled\) Modifier\.n31Tap\(actions\.onAddAnalysis\) else Modifier/);
  const vm = code(`${feature}/PayambankViewModel.kt`);
  assert.match(vm, /parsed = if \(text\.trim\(\)\.isEmpty\(\)\) null else edit\.analyze\(text\)/, 'same analyzer as before');
});

test('N31: bank card latest sms, add sender (LTR, user senders storage) and pattern from sample', () => {
  const s = code(`${feature}/SmsBankSettingsSection.kt`);
  // B226 (۲۰۲۷-۰۱-۰۱): «نمایش کامل/بستن» سه‌سطری جای خود را به سربرگ بازشوندهٔ بخش داد (متن پیش‌فرض بسته).
  for (const t of ['آخرین پیامک پیدا‌شده', 'هنوز پیامکی از این بانک پیدا نشده', 'افزودن شماره', 'ساخت الگو از این نمونه',
    'پیامک‌های این شماره هم به همین بانک نسبت داده می‌شود.']) {
    assert.ok(s.includes(t), t);
  }
  assert.match(s, /if \(!expanded\) return/);
  assert.match(s, /Lucide\.ChevronUp else Lucide\.ChevronDown/);
  assert.match(s, /LocalLayoutDirection provides LayoutDirection\.Ltr/);
  const use = code(`${app}/domain/usecase/payambank/SmsCaptureUseCase.kt`);
  assert.match(use, /fun addSender\(bankKey: String, sender: String\): Boolean/);
  assert.match(use, /store\.setSender\(clean, profile\.id\)/, 'same device-only senders storage as B179');
});

test('N31: pattern form detects, highlights, edits and saves a layout pattern compatible with storage and backups', () => {
  const v = code(`${feature}/PayambankN31Views.kt`);
  for (const t of ['متن پیامک را بچسبانید', 'بخش‌های تشخیص‌داده‌شده', 'تشخیص خودکار', 'تشخیص خودکار از فرستنده', 'ثبت و فعال‌سازی الگو',
    'شماره/پسوند حساب', 'تاریخ و ساعت', 'اختیاری — مثلاً قسط وام']) {
    assert.ok(v.includes(t), t);
  }
  assert.match(v, /VisualTransformation \{ input ->/);
  const layout = code(`${app}/domain/usecase/payambank/SmsPatternLayout.kt`);
  assert.match(layout, /const val LAYOUT_KEY = "smsLayout"/);
  assert.match(code(`${app}/domain/usecase/payambank/BankSmsParser.kt`), /SmsPatternLayout\.parse\(text, template\) \?: result\(text, extract\(text, template\)/);
  assert.match(code(`${app}/domain/usecase/payambank/EditBankSmsUseCase.kt`), /val next = listOf\(pattern\) \+ patterns\(\)/, 'new pattern first (same priority)');
  assert.doesNotMatch(layout + v, /hesabno:currency|تومان\b.*×/);
  assert.doesNotMatch(layout, /^import (kotlinx\.serialization|android)/m);
});
