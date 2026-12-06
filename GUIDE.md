# راهنمای پروژه مای مانی (My Money) — مهاجرت به Kotlin

> این فایل نقطهٔ شروع هر کسی (یا هر دستیار هوش مصنوعی) است که روی شاخهٔ `kotlin` کار می‌کند. قبل از هر تغییری کامل بخوانید.

## ۱. پروژه چیست
- اپ حسابداری شخصی فارسی (RTL) برای اندروید.
- شاخهٔ `main`: نسخهٔ کامل و آماده، مبتنی بر WebView. **به main دست نزنید.**
- شاخهٔ `kotlin`: بازنویسی همان اپ به‌صورت Native با Kotlin + Jetpack Compose + SQLite (Room) برای سرعت بیشتر و استفاده از امکانات اندروید.
- شاخهٔ `flutter-rewrite` قدیمی و کنارگذاشته است.

## ۲. قوانین قطعی (تخطی ممنوع)
1. **ظاهر اپ نباید هیچ تغییری کند.** هر صفحهٔ Compose باید پیکسل‌به‌پیکسل شبیه نسخهٔ WebView باشد: رنگ، فونت (Vazirmatn)، فاصله‌ها، آیکون‌ها، انیمیشن‌ها، RTL و حالت تیره. نسخهٔ WebView مرجع ظاهر است.
2. **قواعد حسابداری تغییر نمی‌کند.** منطق مانده و دفترکل در `src/domain/ledger.js` مرجع است؛ نسخهٔ Kotlin باید با آزمون تفاضلی همان خروجی را بدهد.
3. **هیچ داده‌ای از بین نرود.** دادهٔ کاربر، پیوست‌ها و پشتیبان‌های قدیمی (قالب 5.1 و 23کلیدی) باید خوانده و بازیابی شوند. دادهٔ قدیمی تا تأیید کامل مهاجرت پاک نمی‌شود.
4. **بازنویسی یک‌باره ممنوع.** کار بخش‌به‌بخش و افزایشی است؛ launcher تولیدی (`MainActivity` / WebView) تا برابری کامل همه‌چیز می‌ماند.
5. **هیچ آزمون موجودی حذف، Skip یا سست نمی‌شود.**
6. **معماری تمیز رعایت شود** (بخش ۴).
7. **ادعای موفقیت build بدون CI ممنوع.** محیط محلی معمولاً JDK/Android SDK ندارد؛ معیار، اجرای سبز GitHub Actions است.

## ۳. ساختار نسخهٔ فعلی (WebView روی main)
- UI: `app/src/main/assets/index.html` + اسکریپت‌های `src/scripts/` (هستهٔ فشرده: `067-inline.js`) + استایل‌های `src/styles/`.
- منطق دامنهٔ JS خوانا: `src/domain/` (accounts، ledger، numbers، reporting، reports، backup، sync) و کلیدهای ذخیره در `src/storage/keys.js`.
- `MainActivity.java`: میزبان WebView و پل `HnBridge` (پیامک بانکی، Google Drive، اثر انگشت، اعلان و یادآوری، پشتیبان، دوربین، Back).
- ذخیره: localStorage که در SQLite بومی `hesabno_native_store.db` (جدول‌های `kv_store` و `attachments_store`) هم نوشته می‌شود.

## ۴. معماری Kotlin (Clean Architecture + MVVM)
همه زیر `com.maymoney.app`. جهت وابستگی فقط رو به داخل: `ui → domain ← data`.

| لایه | پکیج | محتوا | وابستگی مجاز |
|---|---|---|---|
| دامنه | `domain/` | Kotlin خالص: `model/`، `repository/` (فقط interface)، `usecase/`، `JalaliDate` | هیچ؛ بدون Android/Room/serialization |
| داده | `data/` | `local/db` (AppDatabase)، `local/entity` (*Entity)، `local/dao` (*Dao)، `mapper/` (*EntityMapper و *JsonMapper)، `repository/` (*RepositoryImpl) | domain |
| تزریق وابستگی | `di/` | `AppContainer` دستی و lazy (فعلاً بدون Hilt) | domain، data |
| رابط کاربری | `ui/` | `ui/theme`، `ui/components`، `ui/feature/<صفحه>/` با `XxxScreen` + `XxxViewModel` + `XxxUiState` | domain (از طریق di) |
| کمکی | `core/` | ابزار عمومی مثل `core/format/Numbers.kt` | — |

قواعد کدنویسی:
- هر فایل یک نوع سطح‌بالا و هم‌نام آن. فایل همه‌کاره ممنوع.
- پسوندها اجباری: `Entity`، `Dao`، `Mapper`، `RepositoryImpl`، `ViewModel`، `UseCase`.
- interfaceهای عمومی KDoc دارند.
- ViewModel فقط use case یا repository صدا می‌زند؛ Composable منطق مالی ندارد. وضعیت صفحه با `StateFlow<UiState>`.
- منطق مالی فقط در `domain/usecase`.
- فیلدهای ناشناخته/قدیمی در ستون `extraJson` نگه داشته می‌شوند. مبالغ `Long` به همان واحدی که JS نوشته (ممکن است بعد از تغییر رِیال→تومان، تومانی باشد). تاریخ‌ها رشتهٔ شمسی `yyyy/MM/dd`.
- این قواعد با `tests/native-room-data-layer.test.cjs` خودکار بررسی می‌شوند.

قواعد کارایی (هدف اصلی بازنویسی سرعت زیر فشار داده است):
- ایندکس روی ستون‌های پرجست‌وجو: تاریخ، حساب، نوع تراکنش.
- مانده و جمع گزارش با `SUM`/`GROUP BY` در خود SQL؛ هرگز همهٔ ردیف‌ها را برای محاسبه در حافظه لود نکن.
- لیست‌های بلند با Paging 3 و `LazyColumn`.
- ردیف‌های سند مرکب در جدول جدا (نه JSON خام).
- همهٔ کار دیتابیس روی Dispatcher پس‌زمینه با Coroutine و `Flow`؛ هیچ کوئری روی ترد اصلی.

## ۵. پایگاه داده (Room 2.7.2)
- فایل جدید `maymoney_native.db`؛ هرگز به `hesabno_native_store.db` دست نزنید.
- ۱۵ جدول: `accounts`، `transactions`، `transaction_legs`، `cheques`، `loans`، `installments`، `budgets`، `fiscal_years`، `shortcuts`، `recurring_rules`، `bank_sms`، `user_profile`، `catalog_items`، `catalog_meta`، `stored_values`.
- ترتیب ردیف‌ها و نوع شناسه (عدد/رشته، `LegacyId`) حفظ می‌شود.
- `transaction_legs`: ردیف‌های سند مرکب (`compoundSources`/`compoundDestinations`) با FK به `transactions.rowId` (حذف آبشاری)، ستون `side` (`source`/`destination`)، `position`، `account`، `amount` و `extraJson`. در `transactions` ستون‌های `compound...LegCount` می‌گویند آرایه تفکیک شده؛ ستون `compound...Json` فقط برای مقدار تفکیک‌ناپذیر (مثلاً آرایهٔ دارای null) پر می‌شود. بازسازی JSON از نظر محتوا بی‌اتلاف است.
- ایندکس‌های کارایی: `transactions(date)`، `(account)`، `(destinationAccount)`، `(type)`، `(type, date)`؛ `transaction_legs(transactionId)`، `(account)`؛ `installments(loanId, dueDate)`؛ `cheques(dueDate)`؛ `bank_sms(date)`.
- `exportSchema = true` و شِما در `app/schemas` (آرگومان KSP `room.schemaLocation`). نسخهٔ دیتابیس هنوز **۱** است چون هیچ نصبی آن را نساخته؛ از این پس هر تغییر شِما = بالا بردن `version` + `Migration` صریح + commit فایل شِمای جدید.
- مهاجرت یک‌باره: `domain/migration` (`LegacyKeyValueSource`، `LegacyDataMigrator`، `LegacyMigrationReport`) و `data/migration` (`LegacyDataMigratorImpl`، `LegacySnapshotParser`، `RoomNativeSnapshotWriter`) + `data/local/legacy/SqliteLegacyKeyValueSource` (فقط `OPEN_READONLY`). نشانگر و گزارش در `stored_values` با کلید `native:legacy_migration:v1`. هنوز به هیچ Activity/UI/`AppContainer` وصل نیست.

## ۶. روش کار (بخش‌به‌بخش)
برای هر بخش:
1. رفتار و ظاهر همان بخش را در نسخهٔ WebView بررسی کن (اسکریپت‌ها، CSS، کلیدهای داده).
2. منطق را در `domain/usecase` با آزمون JVM بنویس؛ برای منطق مالی آزمون تفاضلی در برابر JS.
3. لایهٔ داده و repository لازم را کامل کن.
4. صفحهٔ Compose را با همان ظاهر بساز، پشت feature flag یا فقط در debug.
5. push روی `kotlin`، صبر تا سبز شدن هر دو job در CI (آزمون‌ها + ساخت APK).
6. یادداشت پیشرفت را به `docs/native-kotlin-migration-audit.md` اضافه کن و همین راهنما را اگر چیزی عوض شد به‌روز کن.
7. APK دیباگ را صاحب پروژه روی گوشی (Poco X7 Pro) تست و تأیید می‌کند؛ بعد بخش بعدی.

## ۷. نقشهٔ راه و وضعیت
| # | مرحله | وضعیت |
|---|---|---|
| 1 | پایهٔ Kotlin/Compose، تاریخ شمسی، انتخابگر تاریخ، اعداد، تم | ✅ انجام شد |
| 2 | رفع CI (`allowBackup`) + لایهٔ Room با معماری تمیز | ✅ انجام شد (CI سبز، run 47624971948) |
| 3 | مهاجرت یک‌باره و برگشت‌پذیر دادهٔ `kv_store` به Room + جدا کردن ردیف‌های سند مرکب + exportSchema | ✅ انجام شد (وصل‌نشده؛ اجرا با UI در مراحل بعد) |
| 4 | use caseهای حساب‌ها، دفترکل و مانده‌ها با آزمون تفاضلی | ⏳ بعدی |
| 5 | صفحه‌های اصلی: خانه، تراکنش‌ها، ثبت تراکنش | ⬜ |
| 6 | چک، وام و اقساط، بودجه، گزارش‌ها، سال مالی | ⬜ |
| 7 | امکانات اندروید: پیامک بانکی، اعلان، اثر انگشت، پشتیبان و Google Drive، ویجت | ⬜ |
| 8 | حذف WebView پس از برابری کامل | ⬜ |

## ۸. CI و آزمون‌ها
- workflow `.github/workflows/build-debug-apk.yml` روی شاخهٔ `kotlin`: `npm test` (آزمون‌های JS) + `testDebugUnitTest` (JVM) + `assembleDebug` و آپلود artifact با نام `my-money-debug-apk`.
- اجرای محلی آزمون‌های JS: `npm ci && npm test`.
- artifact دوم `room-schema` محتوای `app/schemas` را از CI بیرون می‌دهد تا فایل شِما commit شود (محیط محلی JDK ندارد).
- مشکل شناخته‌شده: `tests/fiscal-datepicker.test.cjs` گاهی روی CI بی‌دلیل قرمز می‌شود (flaky)؛ بررسی جداگانه لازم دارد.

## ۹. اسناد مرتبط
- `docs/architecture.md` — قواعد معماری
- `docs/native-kotlin-migration-audit.md` — ممیزی و گزارش پیشرفت
- `docs/native-migration-map.md` — نقشهٔ صفحه‌ها، داده و پل اندروید
- `docs/native-date-picker-contract.md` — قرارداد انتخابگر تاریخ
- `docs/design-tokens.md` — رنگ‌ها و توکن‌های طراحی

## ۱۰. چک‌لیست شروع برای یک نفر جدید
1. این فایل و سه سند `docs/` بالا را بخوان.
2. `git checkout kotlin` و آخرین وضعیت CI را ببین.
3. در جدول بخش ۷ اولین مرحلهٔ ⏳ را بردار.
4. قوانین بخش ۲ را هرگز نشکن.
