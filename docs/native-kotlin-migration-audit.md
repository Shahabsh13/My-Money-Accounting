# ممیزی شروع مهاجرت کامل به Kotlin Native

## هدف نهایی

- رابط کاربری Native با Kotlin و Jetpack Compose، با حفظ ظاهر فعلی فارسی/RTL تا حد امکان.
- منطق مالی مستقل از UI و قابل‌آزمون در Kotlin.
- ذخیره‌سازی محلی Native (Room برای داده‌های ساختاریافته، DataStore برای ترجیحات، فایل‌سیستم برای پیوست‌ها/خروجی‌ها).
- بدون سرور اجباری؛ همگام‌سازی ابری موضوع جدا و اختیاری است.
- WebView فقط در دورهٔ مهاجرت به‌عنوان مسیر مقایسه/بازگشت باقی می‌ماند و پس از برابری کامل حذف می‌شود.

## وضعیت فعلیِ بررسی‌شده

نقشهٔ اولیهٔ صفحه‌ها، قابلیت‌های Android، کلیدهای داده، پشتیبان و قرارداد تاریخ در `docs/native-migration-map.md` ثبت شده است. این نقشه عمداً «اولیه» علامت‌گذاری شده، چون UI اصلی فشرده است و باید در ادامه با آزمون/استخراج بیشتر کامل شود.

- ماژول Android فعلی یک `app` است؛ `app/build.gradle` از Android Gradle Plugin 8.9.2، Java 17، `minSdk 24` و `targetSdk 35` استفاده می‌کند.
- `MainActivity.java` از `ComponentActivity` ارث می‌برد، WebView را با `WebViewAssetLoader` اجرا می‌کند و از پل JavaScript به نام `HnBridge` برای Back، ذخیرهٔ پشتیبان، مجوزها و قابلیت‌های Android استفاده می‌کند.
- UI در `app/src/main/assets/index.html` و بسته‌های JavaScript/CSS اجرا می‌شود. هستهٔ رابط در `src/scripts/067-inline.js` (حدود 4.66 MB) یک باندل فشرده است؛ سورس مستقل React/کامپوننت‌ها، اسکریپت build وب و source map در مخزن پیدا نشد. این مورد پیش از بازسازی UI باید تعیین تکلیف شود: سورس اصلی بازیابی شود یا باندل به‌صورت کنترل‌شده به اجزای قابل‌ممیزی تفکیک گردد.
- چند ماژول دامنهٔ JavaScript مستقل در `src/domain/` وجود دارد (حساب‌ها، دفترکل، اعداد، گزارش‌ها، پشتیبان و همگام‌سازی) و رجیستری کلیدهای ذخیره‌سازی در `src/storage/keys.js` است.
- دادهٔ اصلی WebView از `localStorage` و نگهبان ذخیره‌سازی عبور می‌کند. Android نیز SQLite/فایل‌سیستم بومی برای key-value، پیوست‌ها و نسخه‌های پشتیبان دارد؛ بنابراین داده و پیوست‌ها از ابتدا در یک محل واحد نیستند.
- قالب پشتیبان فعلی در دامنه نسخهٔ 5.1 است و قرارداد کلیدهای فعلی/قدیمی آزمون دارد؛ هر مهاجرت باید همین داده‌ها را بخواند و قابل‌بازیابی نگه دارد.
- Kotlin 2.2.0 و Compose به Gradle افزوده شده‌اند. یک `NativeMigrationPreviewActivity` آزمایشی فقط در source set مربوط به debug قرار دارد؛ Activity اصلی و launcher تولیدی همچنان `MainActivity`/WebView است. هیچ مسیر کاربری یا داده‌ای به این نمونه متصل نشده است.
- `app/src/main/java/com/maymoney/app/domain/JalaliDate.kt` منطق خالص تاریخ شمسی را دارد: parse/format، طول ماه/کبیسه، جمع ماه و تبدیل weekday مطابق قرارداد فعلی. `JalaliDatePickerSheet` و قواعدش در Compose افزوده شده‌اند؛ فقط preview debug آن‌ها را نشان می‌دهد و هیچ داده یا مسیر production را نمی‌خواند/نمی‌نویسد. برابری بصری روی دستگاه هنوز بررسی نشده است.
- این محیط JDK و Android SDK ندارد، بنابراین build محلی Android قابل‌اجرا نیست؛ با این حال build و آزمون‌های Android در GitHub Actions برای SHA نهایی این مرحله موفق شدند (جزئیات در بخش اعتبارسنجی). نمونهٔ Compose هنوز debug-only است و روی دستگاه از نظر ظاهری/insets/Back باید جداگانه بازبینی شود.
- در زمان این ممیزی، شاخهٔ جلسه فعال است اما درخت کاری شامل تغییرات ثبت‌نشده و فایل‌های تازه است. آن‌ها نباید با reset/checkout یا پاک‌سازی ناخواسته از بین بروند. ZIP سورس فعلی که قبلاً تهیه شد همین وضعیت را نگه می‌دارد.

## آزمون‌ها و اعتبارسنجی

خط مبنای پیش از افزودن Compose (پس از نصب وابستگی‌ها با `npm ci`):

- آزمون‌های حسابداری، دفترکل، پشتیبان، کلیدهای ذخیره‌سازی و نگهبان ذخیره‌سازی: 76 از 76 موفق.
- مجموعهٔ کامل `npm test`: 437 از 437 موفق، بدون شکست و بدون آزمون Skip.

پس از افزودن scaffold:

- آزمون‌های ساختار مهاجرت Native: 3 از 3 موفق؛ آن‌ها پیکربندی Compose، تداوم launcher قدیمی، debug-only بودن preview و جدایی انتخابگر تک‌تاریخی از مسیر production را بررسی می‌کنند.
- مجموعهٔ کامل `npm test`: 440 از 440 موفق، بدون شکست و بدون آزمون Skip (اجرای محلی در 2026-10-23).
- هر دو Android manifest با XML parser معتبرند و `git diff --check` موفق است.
- فایل‌های Kotlin با parser گرامر Kotlin بررسی شدند و خطای نحوی نداشتند؛ این فقط syntax-check است و جای type-check/کامپایل را نمی‌گیرد.
- منطق `JalaliDate.kt` با Kotlin/JS compiler 1.9.23 (به‌صورت موقت و خارج از مخزن) کامپایل و در برابر `src/domain/numbers.js` تفاضلی اجرا شد: 3,401 سالِ کبیسه، 38,868 طول ماه و 36,358 جابه‌جایی ماه؛ همه برابر شدند.
- پنج آزمون پایهٔ JVM برای leap-cycle، parse/format و جمع ماه ابتدا با compiler JVM موقت/shim محلی 5 از 5 شدند؛ این اجرای موقت جای JUnit واقعی/Gradle را نمی‌گیرد. با تبدیل Gregorian/weekday و قواعد picker، اکنون 10 آزمون JVM وجود دارد و هر 10 در Gradle/CI run `40006762681` موفق شدند.
- workflow گام‌های `testDebugUnitTest`، `assembleDebug` و upload را به‌ترتیب اجرا کرد؛ هر سه و گام `npm test` موفق شدند.
- پایهٔ Native در run **39997587860** برای commit `24d15a3be1b593f670f69251c007ce989e4755ac` موفق شد: [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/39997587860).
- برش Compose انتخابگر تکی نیز در run **40006762681** برای SHA `d097be60a8c6196eb4ed986169014866f21eb45a` سبز شد: `npm test`، هر 10 آزمون JVM، `assembleDebug` و upload: [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/40006762681). Artifact همان SHA: `my-money-debug-apk`, ID `12525366111`, digest `sha256:42e7af216915305851b8f59494ab80933257fffe292160236ab7b5a7943ffd51`.
- build محلی همچنان به‌علت نبود `JAVA_HOME`/`java` و Android SDK قابل‌اجرا نیست؛ تلاش محلی واقعاً با همین خطا متوقف شد. این محدودیت با CI برطرف شد، اما بازبینی بصری روی دستگاه (RTL، insets و Back) هنوز انجام نشده است.

## ترتیب اجرا و دروازه‌های عبور

1. **تکمیل ممیزی سورس و داده:** موجودی همهٔ صفحه‌ها، پل‌های Native، کلیدهای ذخیره‌سازی، پیوست‌ها، مجوزها و مسیرهای پشتیبان؛ تأیید اینکه آیا سورس اصلی UI وجود دارد یا نه.
2. **ثبت قرارداد رفتار و داده:** نمونه‌های طلایی دفترکل/مانده، قالب دقیق تاریخ شمسی، نسخه‌بندی مدل‌ها و معیارهای حفظ ظاهر فعلی.
3. **موفق:** پیکربندی Kotlin/Compose به‌شکل additive در CI کامپایل شد؛ آزمون‌های JVM و build debug نیز برای SHA ثبت‌شده موفق‌اند. launcher/path اصلی تغییر نکرده است.
4. **در انتظار آزمون دستگاه:** یک پوستهٔ Compose فقط در debug وجود دارد؛ RTL، رنگ‌های تیره و lifecycle آن روی emulator/دستگاه و insets/Back هنوز باید بصری بررسی شوند. نمونهٔ واقعی تقویم/تاریخ پس از ممیزی رفتارش می‌آید.
5. **دامنه و ذخیره‌سازی:** انتقال منطق به Kotlin و طراحی Room/DataStore فقط پس از تثبیت قراردادهای مالی و آزمایش مهاجرت یک‌باره از دادهٔ WebView.
6. **انتقال صفحه‌ها به‌ترتیب وابستگی:** هر صفحه پشت feature flag/مسیر آزمایشی و با آزمون برابری مستقل؛ نسخهٔ WebView تا پایان بازگشت‌پذیر بماند.
7. **تطبیق داده و انتشار آزمایشی:** بازیابی، شمارش و مانده‌ها باید با مبدأ برابر باشند؛ سپس آزمون دستگاه و CI.
8. **حذف WebView در آخر:** فقط وقتی همهٔ قابلیت‌ها، مهاجرت داده و مسیر rollback تأیید شدند.

## موارد ممنوع در این مهاجرت

- بازنویسی یک‌باره یا حذف WebView پیش از برابری رفتار.
- تغییر قواعد حسابداری صرفاً برای ساده‌کردن مدل Room.
- حذف/Skip آزمون‌های موجود.
- حذف دادهٔ قدیمی پیش از تأیید مهاجرت و قابلیت بازیابی.
- ادعای موفقیت build Android بدون اجرای آن در JDK/Android SDK واقعی یا CI.

## گزارش پیشرفت: مرحلهٔ ۱ و ۲ (اصلاح CI و لایهٔ دادهٔ Room) — 2026-12-06

این مرحله هیچ تغییری در ظاهر یا رفتار UI ندارد؛ launcher تولیدی همچنان `MainActivity`/WebView است.

- **اصلاح CI:** آزمون `tests/storage-layer.test.cjs` («Android auto-backup layer mirrors localStorage...») به‌دلیل `android:allowBackup="false"` شکست می‌خورد، در حالی که `backup_rules.xml` و `data_extraction_rules.xml` وجود داشتند و بی‌اثر بودند. روی شاخهٔ `kotlin` مقدار `allowBackup="true"` شد. هر دو فایل قواعد فقط `hesabno_native_store.db`، `hesabno_auto_backup.json` (+ `.bak`)، پوشهٔ `hesabno_attachments` و `hesabno_cloud_prefs.xml` را include می‌کنند و با انتظار آزمون هم‌خوان‌اند؛ تغییری در آن‌ها لازم نبود. دیتابیس جدید Room عمداً در این فهرست نیست، چون هنوز داده‌ای ندارد.
- **لایهٔ دادهٔ Room (additive، وصل‌نشده):** لایهٔ داده (طبق `docs/architecture.md`: `domain/model` و `domain/repository` خالص، `data/local/{db,entity,dao}`، `data/mapper`، `data/repository` و ظرف دستی `di/AppContainer`) با Room 2.7.2 و KSP `2.2.0-2.0.2` (سازگار با Kotlin 2.2.0 و AGP 8.9.2) اضافه شد. فایل دیتابیس جدید `maymoney_native.db` است و هرگز `hesabno_native_store.db` را باز نمی‌کند. هیچ Activity، preview یا مسیر داده‌ای آن یا `AppContainer` را نمی‌سازد و هیچ داده‌ای منتقل نشده است.
- جدول‌ها: `accounts` (هر دو کلید `accounts_v5` و قدیمی `accounts` با ستون `sourceKey`)، `transactions` (با سند مرکب، برگشتی، کارمزد و ستون‌های تفکیک‌شدهٔ چکِ داخل سند)، `cheques` (`hesabno:checks`)، `loans`، `installments`، `budgets`، `fiscal_years`، `shortcuts`، `catalog_items` و `catalog_meta` (پروژه‌ها/اعضای خانواده و فراداده‌شان)، `recurring_rules`، `bank_sms` (`payambank:inbox`)، `user_profile` و `stored_values` (مقدار خام کلیدهای بدون جدول اختصاصی مثل `active_fiscal_year_id`).
- قواعد مدل: هر آرایه با `position` و کلید خودکار `rowId` ذخیره می‌شود (شناسه‌های JS ممکن است تکراری یا گاهی عدد و گاهی رشته باشند؛ `jsId` + `jsIdIsNumber` نوع را نگه می‌دارد). مبالغ Long به همان واحدی که JS نوشته، تاریخ‌ها همان رشتهٔ شمسی `yyyy/MM/dd`، و هر کلید ناشناخته، null صریح یا مقدار با نوع غیرمنتظره در `extraJson` می‌ماند. نگاشت‌گرهای JSON⇄Entity خالص و بی‌اتلاف‌اند و هیچ قاعدهٔ حسابداری را تفسیر نمی‌کنند.
- بازآرایی Clean Architecture + MVVM (commit `c8f854d`): مدل‌های خالص در `domain/model`، قراردادها در `domain/repository`، و در لایهٔ داده `data/local/{db,entity,dao}`، نگاشت‌گرهای `*EntityMapper`/`*JsonMapper` در `data/mapper` و `*RepositoryImpl` در `data/repository`؛ ظرف دستی `di/AppContainer` (بدون Hilt). قواعد در `docs/architecture.md` ثبت شده‌اند.
- آزمون‌ها: 16 آزمون JVM تازه (`LegacyJsonMappersTest` 10، `EntityMappersTest` 4، `AccountRepositoryImplTest` 1، `AppDatabaseNamingTest` 1) رفت‌وبرگشت بی‌اتلاف JSON ⇄ دامنه ⇄ Entity، از جمله هر 197 سرفصل پیش‌فرض `000-default-accounts.js` را بررسی می‌کنند؛ جمع آزمون‌های JVM اکنون 32 است. آزمون ساختاری `tests/native-room-data-layer.test.cjs` (6 آزمون) خلوص دامنه، جهت وابستگی، یک نوع در هر فایل، وصل‌نبودن به UI و جدایی فایل دیتابیس را قفل می‌کند. `npm test`: 485 آزمون.
- CI: run **47620269922** (SHA `e5dbbb1`) آزمون‌های JS را سبز کرد ولی یک انتظار نادرست در آزمون JVM (null صریح `parentId` سرفصل‌های ریشه که درست در `extraJson` می‌ماند) را نشان داد؛ پس از اصلاح آزمون، run **47620505931** برای SHA `2753915988ec5d7d22e902552aac6e64b244eb42` هر دو job را سبز کرد: [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/47620505931). Artifact: `my-money-debug-apk`، ID `15975352560`، digest `sha256:d71bd69d90fbaa2611a809c726b20883f273adbba2c71a3a55c8f6877ecac281`.
- CI پس از بازآرایی: run **47622181796** (SHA `c8f854d`) برای `Build debug APK` (شامل هر 32 آزمون JVM) موفق بود، اما آزمون UI موجودِ «new fiscal period and fiscal year use one from-to range calendar» (`tests/fiscal-datepicker.test.cjs`) در آن run و دو rerun و نیز در commit فقط-سند `5f53400` (run 47621258060) شکست خورد؛ یک‌بار هم آزمون زمانی پنل «پیام‌بانک» افتاد. همان آزمون به‌صورت محلی (TZ=UTC و زیر بار CPU) پاس می‌شد و این مرحله هیچ فایل UI/asset را تغییر نداده است؛ آزمون دست نخورد. run **47624971948** برای SHA `e4429225010aa5d42ef6e9e0c6b273d3e72f3f77` هر دو job را سبز کرد: `npm test` 485 از 485، بدون Skip، و build/JUnit موفق: [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/47624971948). Artifact: `my-money-debug-apk`، ID `15977630191`، digest `sha256:0d955ac22546ecdc25858420a816d44241cbe86fcaa272f5547119cef4ff24c8`. آن آزمون UI ناپایدار (flaky) در CI است و علت ریشه‌ای‌اش باید جداگانه بررسی شود.
- باز: مهاجرت یک‌باره و قابل rollback از `kv_store` به Room، نرمال‌سازی ردیف‌های سند مرکب (فعلاً JSON خام)، export شِمای Room (فعلاً `exportSchema = false`) و اطمینان از اینکه همهٔ تاریخ‌ها دو رقمی‌اند پیش از هر query بازه‌ای روی رشتهٔ تاریخ.

## مرحلهٔ ۳: مهاجرت یک‌باره و برگشت‌پذیر `kv_store` + ردیف‌های سند مرکب + exportSchema

- **exportSchema:** در `AppDatabase` مقدار `exportSchema = true` شد و آرگومان KSP `room.schemaLocation` به `app/schemas` اشاره می‌کند. فایل `app/schemas/com.maymoney.app.data.local.db.AppDatabase/1.json` (identityHash `627ae2fed4da070a59b62fed00ab632c`) را CI تولید کرد و از artifact تازهٔ `room-schema` برداشته و commit شد. نسخهٔ دیتابیس عمداً **۱** ماند: هیچ Activity تا امروز `AppDatabase` را نساخته، پس هیچ فایل `maymoney_native.db` روی هیچ گوشی‌ای وجود ندارد و Migration لازم نبود. از این پس هر تغییر شِما باید `version` را بالا ببرد و `Migration` صریح داشته باشد.
- **جدا کردن ردیف‌های سند مرکب:** جدول تازهٔ `transaction_legs` (`TransactionLegEntity` + `TransactionLegDao`) با FK به `transactions.rowId` (حذف آبشاری) و ستون‌های `transactionId`، `side` (`source`/`destination`)، `position`، `jsId`/`jsIdIsNumber`، `account`، `amount`، `description` و `extraJson`. `TransactionLegMapper` فقط آرایه‌ای را تفکیک می‌کند که همهٔ اقلامش شیء باشند؛ در این حالت ستون‌های `compoundSourcesJson`/`compoundDestinationsJson` سند خالی می‌مانند و `compoundSourcesLegCount`/`compoundDestinationsLegCount` تعداد ردیف را نگه می‌دارند (آرایهٔ خالی = ۰). هر شکل دیگر (شیء، آرایهٔ دارای null/عدد) عیناً در ستون JSON سند می‌ماند. `TransactionRepositoryImpl` سندها را درج می‌کند، rowIdها را می‌گیرد و ردیف‌ها را در همان تراکنش می‌نویسد؛ در خواندن (`getAll` و `getBetweenDates`، با تکه‌های ۹۰۰تایی برای سقف پارامتر SQLite) JSON از ردیف‌ها بازسازی می‌شود. مدل دامنهٔ `Transaction` و `TransactionJsonMapper` تغییری نکردند.
- **ایندکس‌های کارایی:** `transactions(account)`، `(destinationAccount)`، `(type)`، `(type, date)` (کنار `date`/`jsId`/`position` قبلی)؛ `transaction_legs(transactionId)`، `(account)`، `(transactionId, side, position)`؛ `installments(loanId, dueDate)` به جای `loanId` تنها؛ `cheques(dueDate)`؛ `bank_sms(date)`.
- **مهاجر یک‌باره (وصل‌نشده):** قراردادها در `domain/migration` (`LegacyKeyValueSource`، `LegacyDataMigrator`، `LegacyMigrationReport`، `LegacyMigrationStatus`)؛ پیاده‌سازی در `data/migration` (`LegacyDataMigratorImpl`، `LegacySnapshotParser`، `LegacySnapshot`، `NativeSnapshotWriter` + `RoomNativeSnapshotWriter`، `LegacyContentHasher`، `LegacyMigrationReportCodec`، `LegacyStorageKeys`، `NativeTableNames`) و منبع `data/local/legacy/SqliteLegacyKeyValueSource` که `hesabno_native_store.db` را فقط با `OPEN_READONLY` باز می‌کند و فقط `SELECT k, v FROM kv_store` اجرا می‌کند.
  - روند: منبع خوانده می‌شود، هش SHA-256 محتوا (کلیدهای مرتب، با پیشوند طول) گرفته می‌شود، همهٔ کلیدها با `*JsonMapper`های موجود تفکیک می‌شوند (`accounts_v5` و `accounts` با `sourceKey` جدا؛ `familyMembers` و `family_members`؛ `projects`، فراداده‌ها، پروفایل، پیامک بانکی و ...)، و در **یک تراکنش Room** همهٔ جدول‌ها پاک، داده نوشته، شمارش واقعی هر جدول با شمارش مورد انتظار تطبیق و در پایان نشانگر/گزارش (`native:legacy_migration:v1` در `stored_values`: تعداد سطر هر جدول، تعداد کلید منبع، هش، کلیدهای fallback و زمان) ثبت می‌شود.
  - بی‌اتلافی: کلید بی‌جدول عیناً در `stored_values`؛ کلید شناخته‌شدهٔ خراب (JSON نامعتبر یا شکل غیرمنتظره) هم عیناً با همان نام در `stored_values`؛ آرایه‌ای که قلم غیرشیء داشت، اقلام شیء در جدول و نسخهٔ خام کامل با پیشوند `native:legacy_raw:`.
  - تکرارپذیری: با وجود نشانگر، `migrate()` چیزی نمی‌نویسد و گزارش قبلی را با وضعیت `ALREADY_MIGRATED` برمی‌گرداند؛ `migrate(force = true)` پاک و از نو منتقل می‌کند (بدون ردیف تکراری).
  - برگشت: هر استثنا (از جمله ناهمخوانی شمارش) کل تراکنش را برمی‌گرداند و نشانگری ثبت نمی‌شود؛ `clearNativeData()` همهٔ دادهٔ Native و نشانگر را در یک تراکنش پاک می‌کند. منبع قدیمی در هیچ حالتی نوشته یا پاک نمی‌شود.
  - هیچ Activity، UI یا `AppContainer` مهاجر را نمی‌سازد؛ آزمون ساختاری این را قفل می‌کند.
- **آزمون‌ها:** 10 آزمون JVM تازه: `TransactionLegMapperTest` (3) و `LegacyDataMigratorImplTest` (7: نمونهٔ کامل با هر 197 سرفصل پیش‌فرض + حساب قدیمی، سند مرکب با ردیف‌ها، وام و اقساط، چک، بودجه، سال مالی، پروژه/اعضای خانواده با هر دو کلید، پروفایل و پیامک؛ تکرارپذیری و force؛ rollback با شکست وسط نوشتن، هم روی دیتابیس خالی هم روی مهاجرت قبلی؛ rollback با ناهمخوانی شمارش؛ کلیدهای خراب/نیمه‌تفکیک‌پذیر و هش؛ `clearNativeData`؛ رمزگذاری گزارش). جمع آزمون‌های JVM: 42. آزمون ساختاری `tests/native-room-data-layer.test.cjs` از 6 به 8 آزمون رسید (پوشه‌های `domain/migration`، `data/migration` و `data/local/legacy` زیر قاعدهٔ «یک نوع در هر فایل»؛ exportSchema، جدول ردیف‌ها و ایندکس‌ها؛ فقط-خواندنی بودن منبع و وصل‌نبودن مهاجر). `npm test`: 487.
- **CI:** run **47675106067** برای SHA `9e15d823bb55ffa5eaf88cbf3a2b451078d79247`: در تلاش اول job ساخت پیش از کامپایل با خطای گذرای resolve افزونهٔ KSP (`com.google.devtools.ksp:2.2.0-2.0.2` در Plugin Portal پیدا نشد؛ پیکربندی تغییری نکرده بود) و job آزمون‌ها فقط با همان آزمون ناپایدار `tests/fiscal-datepicker.test.cjs` (486 از 487) شکست خوردند؛ پس از یک rerun هر دو job سبز شدند (`npm test` 487 از 487، بدون Skip؛ `testDebugUnitTest` و `assembleDebug` موفق): [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/47675106067). Artifactها: `my-money-debug-apk` (ID `15998604538`) و `room-schema` (ID `15998932315`).
- باز: (۱) اتصال مهاجر به برنامه (ساخت منبع با مسیر `hesabno_native_store.db`، اجرای پس‌زمینه و نمایش نتیجه) همراه با اولین صفحهٔ Native؛ (۲) پیوست‌ها (`attachments_store` و پوشهٔ `hesabno_attachments`) هنوز منتقل نمی‌شوند؛ (۳) دو رقمی بودن همهٔ تاریخ‌ها پیش از query بازه‌ای همچنان باید بررسی شود؛ (۴) آزمون ناپایدار `fiscal-datepicker`.

## مرحلهٔ ۴: use caseهای حساب‌ها، دفترکل و مانده‌ها با آزمون تفاضلی

- **قواعد منتقل‌شده (بدون تغییر):** `ledger.balancesForAll`/`accountBalance` (درخت حساب، roll-up والد/فرزند و مانده‌ی اولیه، انتقال، سند مرکب با ردیف‌ها، برگشتی، چک در جریان/تسویه/برگشتی، اسناد دریافتنی/پرداختنی، کارمزد)، `reporting.statement` (مانده‌ی روان و برش رشته‌ای بازه)، `reporting.monthly` و `reports.splitTransaction` (درآمد/هزینه/کارمزد، رسید برگشت وجه با جست‌وجوی سند اصلی). محاسبه‌گرهای خالص در `domain/usecase/ledger` و پنج use case در `domain/usecase`: `GetAccountBalancesUseCase`، `GetAccountBalanceUseCase`، `GetAccountStatementUseCase`، `GetMonthlyTotalsUseCase`، `GetPeriodTotalsUseCase` (بازه یا سال مالی). جزئیات و رفتارهای عجیب بازتولیدشده در GUIDE بخش ۵.۱.
- **کارایی:** `LedgerDao` + `LedgerSql` (در `data/local/query`) مانده‌ها و جمع‌ها را با `SUM`/`GROUP BY` روی امضای سند و `transaction_legs` می‌سازند؛ اسناد فقط برای سند مرکب نامنظم یا اسناد هدف صورت‌حساب خوانده می‌شوند. `LedgerRepositoryImpl` روی `Dispatchers.IO` و محاسبه در use case روی `Dispatchers.Default`. شِما تغییری نکرد (فقط DAO تازه؛ نسخه ۱).
- **مبلغ نامعتبر:** جایی که JS با مبلغ رشته‌ای/گم‌شده NaN یا رشتهٔ چسبیده می‌سازد، Kotlin `invalidAmount = true` می‌دهد. تفاوت‌های باقی‌مانده فقط برای دادهٔ خرابی است که اپ نمی‌نویسد (مبلغ کسری/رشته‌ای در کارمزد، مانده‌ی اولیه و ردیف مرکب؛ `Number()` در رسید برگشت وجه؛ چرخهٔ والد/فرزند).
- **آزمون‌ها:** `tools/js/native-ledger-fixtures.cjs` با اجرای کد واقعی JS فایل `app/src/test/resources/ledger/js-ledger-fixtures.json` (۵ مجموعه، ۹۴۰ سند، ۱۳۰ صورت‌حساب، شامل هر ۱۹۷ سرفصل پیش‌فرض و حالت‌های لبه: مبلغ رشته‌ای/گم‌شده، تاریخ بی‌صفر، نام با فاصله/حروف بزرگ/FEFF، سند مرکب نامنظم، نام تکراری، شناسهٔ تکراری، کارمزد منفی) را می‌سازد. JVM: `LedgerJsDifferentialTest` (5) و `LedgerSqlAggregatesTest` (3، کوئری‌های واقعی روی SQLite با sqlite-jdbc از شِمای exportشده)؛ جمع JVM: 50. JS: `tests/native-ledger-fixtures.test.cjs` (3، جلوگیری از عقب‌افتادن fixture) و یک آزمون ساختاری تازه در `native-room-data-layer.test.cjs` (پوشه‌های `domain/usecase` و `data/local/query` زیر قاعدهٔ یک نوع در هر فایل، پسوند `UseCase`، تجمیع در SQL، نبودن بارگذاری کامل جدول، Dispatcher پس‌زمینه، وصل‌نبودن به UI). `npm test`: 491.
- **CI:** run **47680549888** برای SHA `a4402fed672457d4838cc837230b1c48b521e099`: job `Build debug APK` (KSP/Room، `testDebugUnitTest` با هر 50 آزمون JVM و `assembleDebug`) در تلاش اول سبز شد. job آزمون‌ها `npm test` را 491 آزمون اجرا کرد؛ همهٔ آزمون‌های تازه سبز بودند و فقط آزمون‌های زمانی UI افتادند (تلاش اول: `fiscal-datepicker` + سه آزمون پایداری تب/پنل، 487 از 491؛ rerun: فقط `fiscal-datepicker`، 490 از 491). هیچ فایل UI/asset در این مرحله تغییر نکرده است؛ نتیجهٔ نهایی run commit همین یادداشت در گزارش مرحله ثبت می‌شود: [run](https://github.com/Shahabsh13/My-Money-Accounting/actions/runs/47680549888).
- **باز:** (۱) اتصال use caseها به صفحه‌های مرحلهٔ ۵؛ (۲) اگر `accounts_v5` خالی باشد آیا هسته به کلید قدیمی `accounts` برمی‌گردد باید هنگام اتصال بررسی شود؛ (۳) `REFUND_SOURCE_CATEGORY` ایندکس روی `documentNumber` ندارد (فقط برای رسیدهای بی‌گروه اجرا می‌شود؛ ایندکس = تغییر شِما)؛ (۴) آزمون ناپایدار `fiscal-datepicker`.

## مرحلهٔ ۰ از بخش ۵: پایدار کردن آزمون `fiscal-datepicker`

- **علت ریشه‌ای:** آزمون «new fiscal period and fiscal year use one from-to range calendar» بعد از هر کلیک زمان ثابت صبر می‌کرد. خطای CI (run 47680549888) دقیقاً روی خط «با انتخاب تاریخ پایان، بازه ثبت و تقویم بسته شود» بود: ۱۰۰ میلی‌ثانیه برای بسته شدن تقویم زیر بار runner کافی نبود. با سه پردازهٔ busy-loop به‌صورت محلی ۳ از ۳ بار بازتولید شد.
- **رفع:** تابع `waitUntil` در خود آزمون؛ هر گام اول همان تأخیر قبلی را صبر می‌کند (تا تایمرهای ذخیرهٔ اپ پیش از بستن پنجره تمام شوند) و سپس تا ۱۰ ثانیه تا رسیدن وضعیت مورد انتظار polling می‌کند. هیچ assertion حذف یا سست نشد و هیچ فایل اپ تغییر نکرد.
- **تأیید محلی:** زیر همان بار، نسخهٔ قدیم ۳ از ۳ قرمز و نسخهٔ جدید ۳ از ۳ سبز.
- **باز:** آزمون‌های زمانی پایداری تب/پنل (تلاش اول run 47680549888) هم همین الگوی انتظار ثابت را دارند و در صورت تکرار باید به همین روش اصلاح شوند.
- GUIDE: شمارهٔ run مرحلهٔ ۴ اصلاح شد (run 47682383414 هر دو job سبز).

## مرحلهٔ ۵الف: اتصال مهاجر یک‌باره به پیش‌نمایش debug

- **هدف:** اولین بار دادهٔ واقعی گوشی از WebView به Room منتقل و گزارش تعداد/هش دیده شود، بدون هیچ تغییری در launcher تولیدی.
- **مسیر:** `data/migration/LegacyDataMigratorFactory` (منبع `SqliteLegacyKeyValueSource` روی `getDatabasePath(AppDatabase.LEGACY_WEBVIEW_DATABASE_NAME)` فقط-خواندنی + `RoomNativeSnapshotWriter`) ← `AppContainer.legacyDataMigrator` (lazy) ← `ui/feature/nativemigration/` (`NativeMigrationUiState`، `NativeMigrationViewModel` با `StateFlow`، `NativeMigrationScreen`) ← کارت تازه در `NativeMigrationPreviewActivity` (فقط debug). ستون پیش‌نمایش اسکرول‌پذیر شد.
- **رفتار:** ساخت ViewModel فقط `lastReport()` را می‌خواند؛ «انتقال داده» = `migrate()` (اگر قبلاً انجام شده، چیزی نوشته نمی‌شود)، «انتقال دوباره» = `migrate(force = true)` و «پاک کردن Native» = `clearNativeData()`، هر دو با دیالوگ تأیید. هم‌زمان فقط یک عمل. خطا نمایش داده می‌شود و چون مهاجرت در یک تراکنش است، چیزی نیمه‌کاره نوشته نمی‌شود. گزارش: وضعیت، زمان (تهران)، تعداد کلید منبع، ۱۶ نویسهٔ اول هش، تعداد ردیف هر جدول و کلیدهای خام.
- **وابستگی:** `androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7`؛ آزمون: `kotlinx-coroutines-test:1.10.2`.
- **آزمون‌ها:** JVM تازه `NativeMigrationViewModelTest` (4: ساخت فقط گزارش می‌خواند و مهاجرت نمی‌کند؛ مهاجرت/تکرار/force؛ خطا گزارش قبلی را نگه می‌دارد؛ پاک کردن). آزمون‌های ساختاری `native-room-data-layer.test.cjs` که «هنوز وصل نیست» را قفل می‌کردند، به قرارداد مرحلهٔ جدید تبدیل شدند (هیچ‌کدام حذف نشد): MainActivity، manifest تولیدی و لایهٔ ui همچنان هیچ ارجاعی به Room/data/di ندارند؛ پیش‌نمایش debug فقط از راه `AppContainer`؛ ui فقط interface `LegacyDataMigrator`؛ نام فایل WebView فقط در factory؛ بلوک `init` ViewModel هرگز `migrate`/`clearNativeData` صدا نمی‌زند.
- **تست روی گوشی (Poco X7 Pro):** APK دیباگ را نصب کنید، اپ WebView را یک بار باز و ببندید، سپس آیکون جدای «پیش‌نمایش Native» را باز کنید (فقط در نسخهٔ debug؛ manifest تولیدی تغییری نکرد) و «انتقال داده» را بزنید؛ تعداد ردیف جدول‌ها باید با دادهٔ اپ بخواند (۱۹۷ سرفصل پیش‌فرض + حساب‌های شما، تعداد تراکنش‌ها و ...).
- **باز:** بررسی دو رقمی بودن تاریخ‌ها و fallback از `accounts_v5` به `accounts` روی دادهٔ واقعی؛ پیوست‌ها هنوز منتقل نمی‌شوند.

## مرحلهٔ ۵ب-۱: بالای صفحهٔ خانه (تم تیره)

- **منبع رفتار:** کامپوننت داشبورد `M9` در `067-inline.js` + اسکریپت‌های `010-hesabno-rial-default`، `090-hesabno-fixed-dashboard` و `154-hesabno-global-currency-and-signed-money`.
- **قواعد بازتولیدشده:**
  - درآمد/هزینهٔ ماه: `Cs` روی اسنادی که تاریخشان با `YYYY/MM` امروز شروع می‌شود → `GetPeriodTotalsUseCase(prefix, prefix + "/\uFFFF")` (همان splitTransaction مرحلهٔ ۴، SUM در SQL). امروز: بازهٔ یک‌روزه.
  - موجودی کل: جمع مانده‌ی سرفصل‌های `group == "bank"` و `active !== false`؛ با `hesabno:includeCashInDashboard` (پیش‌فرض true) به‌علاوهٔ `group == "cash" || type == "cash"`. `type` در مدل دامنه نیست؛ `AccountExtraFields.isCashType` از extraJson می‌خواند و از DI تزریق می‌شود.
  - ارز: هر مقدار غیر از rial/toman = rial (اسکریپت 010). در حالت toman، `me` مقدار را ×۱۰ می‌کند و اسکریپت 154 برچسب «ریال» را «تومان» می‌کند — همین رفتار عیناً بازتولید شد (ثبت برای بررسی جداگانه، چون ظاهراً نمایش ریالی با برچسب تومان است).
  - جداکنندهٔ ارقام: `hesabno:numFormat` یا `hesabno:number_format` (`uk`). دورهٔ «امروز/ماه»: `hesabno:dashboardPeriod`. نام: `firstName || fullName.split(" ")[0] || "کاربر"`. تاریخ: «روزهفته روز ماه سال» با ارقام فارسی.
  - اندازهٔ قلم موجودی برحسب طول متن (کلاس‌ها و clampهای کامپوننت با vw واقعی صفحه).
  - چشم: فقط در همین نشست (مثل `useState(false)` در WebView).
- **محدودیت شناخته‌شده:** WebView پیش از مقایسهٔ تاریخ، ارقام فارسی و `-` را نرمال می‌کند؛ مقایسهٔ Native روی رشتهٔ ذخیره‌شده است (همان مورد باز «تاریخ دو رقمی/نرمال»).
- **فایل‌ها:** `domain/model/HomeSummary`، `domain/usecase/GetHomeSummaryUseCase`، `data/mapper/AccountExtraFields`، `ui/components/LucideIcon`، `ui/feature/home/` (`HomeSettings`، `HomeFormatter`، `HomeHeroUi`، `HomeUiState`، `HomeViewModel`، `HomeColors`، `HomeScreen`). دکمهٔ «صفحهٔ خانهٔ Native (۵ب)» در پیش‌نمایش debug.
- **آزمون‌ها:** `GetHomeSummaryUseCaseTest` (SQLite واقعی: جمع ماهانه برای همهٔ ماه‌های fixtureها برابر مرجع ماهانهٔ JS؛ روزانه و فیلتر بانک/صندوق؛ خواندن دقیق `type`)، `HomeFormatterTest` (نام، تاریخ، ریال/تومان، امروز/فقط بانک‌ها/پنهان، اندازهٔ قلم)، `HomeScreenScreenshotTest` (رندر Robolectric + عکس برای مقایسه). آزمون ساختاری: فقط ViewModelها در ui به use case وابسته‌اند؛ ui و پیش‌نمایش هرگز به مخزن/DAO دفترکل.
- **وابستگی‌های آزمون:** `robolectric:4.14.1`، `compose ui-test-junit4`، `ui-test-manifest` (فقط debug)؛ `includeAndroidResources = true`.
- **بعدی (انجام‌شده در ۵ب-۲الف، پایین):** ۵ب-۲ کارت‌های چک/پیامبانک (شمارش‌های `getCheckCounts`/`getSmsCounts` در 090)، طلب و بدهی اشخاص، هزینه‌ها/درآمدهای امروز.
- **اصلاح در ۵ب-۲:** در CSS، padding داخل border است؛ hero و سه دکمه در ۵ب-۱ یک dp از هر طرف کم داشتند (دکمه ۸۴٫۴ به‌جای ۸۶). padding آن‌ها ۱ dp بیشتر شد.

## مرحلهٔ ۵ب-۲الف: کارت‌های ثابت چک/پیامبانک و نوار «طلب و بدهی اشخاص»

- **منبع رفتار:** اسکریپت `090-hesabno-fixed-dashboard` (`getCheckCounts`، `getSmsCounts`، `checkDueDate`، `jalaliToGregorian`، `isOpenCheck`، `isReceivedCheck`)، تابع `gk` و ویجت `receivablesPayables` در `067-inline.js`، اسکریپت‌های `000b`/`095` (خاموش‌کردن payamBank/checksCard/quickAccess) و تنظیم `hesabno:homeWidgets`.
- **قواعد بازتولیدشده:**
  - چک باز: شیء `check` و وضعیت غیر از cleared/bounced/refunded (بدون وضعیت = باز). سررسید نزدیک: `daysUntil <= 4` (گذشته هم حساب). پرداختی پیش‌رو: باز و `type == expense`. دریافتنی: باز و (income یا غیرهزینه با وضعیت received).
  - سررسید: `check.dueDate || check.date` (رشتهٔ خالی = نبود)، فقط ارقام فارسی نرمال و `-`→`/`، regex `^\d{4}/\d{1,2}/\d{1,2}$`؛ سال > ۱۷۰۰ میلادی، بقیه با `jalaliToGregorian` خود اسکریپت؛ سرریز ماه/روز مثل `new Date`. «امروز» تاریخ میلادی محلی دستگاه است (نه Rt تهران). جدول ۳۰ ورودی از اجرای خود تابع‌ها در Node در `HomeCardRulesTest` قفل شد.
  - پیامبانک: کل صندوق، نیازمند ثبت (`!isRegistered` با truthiness JS، مقدار غیربولی از extraJson)، ثبت‌شده.
  - طلب از اشخاص = مانده‌های مثبت سرفصل‌های person با `active` درست (truthy، نه `!== false`) + مبلغ چک‌های درآمدی با `method == check` و وضعیت in_progress/received/issued/in_bank. بدهی و اقساط = قدرمطلق مانده‌های منفی همان سرفصل‌ها + چک‌های هزینه‌ای همان وضعیت‌ها + اقساط pending/overdue.
  - مبلغ نوار اشخاص `Ze(value)` است: **بدون ضریب ×۱۰ تومان** (برخلاف hero) و با برچسب واحد اسکریپت 154؛ نبود `amount` در JS به NaN و نمایش «۰» می‌رسد؛ Native همین را با null بازتولید می‌کند. هر دو مورد برای بررسی جداگانه ثبت شد.
  - ترتیب ویجت‌ها: `K.order || cl` بدون تکرار + کلیدهای جاافتادهٔ `cl`، پرچم‌ها با truthiness و پیش‌فرض true، todayExpenses/todayIncomes یک بلوک. فعلاً فقط `receivablesPayables` بومی رسم می‌شود؛ بقیه در زیرمرحله‌های بعد.
- **داده:** فقط اسناد دارای چک خوانده می‌شوند (`TransactionDao.getWithEmbeddedCheck`، `WHERE hasCheck = 1`)، نه کل اسناد. مانده‌ی اشخاص در همان پیمایش `GetHomeSummaryUseCase` حساب می‌شود (یک‌بار `balancesForAll`).
- **محدودیت‌های شناخته‌شده:** چکی که `check` آن شیء نیست (مثلاً رشته) در JS truthy و «باز» شمرده می‌شود ولی Native آن را بدون چک می‌بیند؛ قلم غیرشیء (null) در آرایهٔ صندوق پیامک در JS در «کل» شمرده می‌شود. هر دو در دادهٔ واقعی دیده نشده‌اند. سایهٔ کارت‌ها (روی پس‌زمینهٔ تقریباً سیاه نامحسوس) رسم نشده است.
- **فایل‌ها:** `domain/model/{ChequeCounts,SmsCounts,HomeCards,ReceivablesPayables}`، `domain/usecase/home/{HomeCardRules,GetHomeCardsUseCase}`، `data/mapper/HomeExtraFields`، `TransactionRepository.getWithEmbeddedCheck`، `ui/feature/home/{HomeWidgetConfig,HomeCardsUi,HomeCardWidgets}`؛ آیکون‌های Users/CreditCard/Ellipsis.
- **آزمون‌ها:** `HomeCardRulesTest`، `GetHomeCardsUseCaseTest` (همان سناریوی مرجع WebView: ۱/۱/۱، ۳/۲/۱، ۱۲ و ۳ میلیون؛ NaN؛ اقساط؛ عدم لود کل اسناد)، `HomeWidgetConfigTest`، افزوده‌های `HomeFormatterTest`، `GetHomeSummaryUseCaseTest` (اشخاص) و `HomeScreenScreenshotTest`.
- **بعدی (انجام‌شده در ۵ب-۲ب، پایین):** ۵ب-۲ب هزینه‌ها/درآمدهای امروز (`w9` + اسکریپت‌های 150 و 208).

## مرحلهٔ ۵ب-۲ب: «هزینه‌های امروز» و «درآمدهای امروز»

- **منبع رفتار:** کامپوننت `w9` و توابع `Qr`/`tN`/`St`/`Rt` در `067-inline.js`، اسکریپت‌های `150-hesabno-today-transactions-presentation` و `208-hesabno-home-canceled-check-filter`، CSS‌های 149 و 235. ابعاد و رنگ‌ها از dump صفحهٔ واقعی (Chromium، ۳۹۳px، seed با ۵ سند امروز) گرفته شد.
- **قواعد بازتولیدشده:**
  - اسناد امروز: `(date || "").trim() === Rt()` (تاریخ شمسی تهران `yyyy/MM/dd`). هزینه: `type == expense` یا `Cs().expense !== 0` (NaN هم) وگرنه `feeAmount > 0`؛ درآمد: `type == income` یا `Cs().income > 0`. `Cs` همان TransactionSplitter مرحلهٔ ۴ است؛ سمتی که NaN مبلغ در آن می‌نشیند با همان شاخه‌ها تعیین می‌شود.
  - ترتیب: `Qr(…, "desc")` (تاریخ نرمال، زمان `tN`، `Number(St(documentNumber))`، سپس `Number(id)`). چون این مقایسه‌گر تراگذر نیست، الگوریتم مرتب‌سازی V8 (run اولیه + درج دودویی) عیناً پیاده شد؛ جدول مرجع ۱۶ قلمی با اجرای خود توابع در Node قفل شد.
  - ظاهر نهایی پس از 150: شمارهٔ سند، سرفصل، پیکان و تاریخ پنهان؛ «از »/«به » پیش از حساب (`account || "حساب مبدأ"` / `"حساب واریز"`)؛ شکلک `picture` اولین سرفصل هم‌گروه در `accounts_v5` که نام نرمال، `String(id)` یا `String(code || "")` آن با برچسب سرفصل (`category || destinationAccount || "سرفصل …"`) برابر است.
  - 208: سند هزینه‌ای با چک `debtCanceled === true` یا `returnedWithCorrection === true` یا وضعیت برگشتی (فهرست + regex) در **کل** اسناد چکی؛ ردیف امروزی که `documentNumber || id` آن (ارقام لاتین) در این فهرست است، یا بی‌شماره است و عنوانش دقیقاً با یکی از آن‌ها برابر است، پنهان می‌شود. نشان «N سند» با `toLocaleString("fa-IR")` بازنویسی و در صورت پنهان شدن همه، جعبهٔ خالی 208 (بدون CSS 235: padding ۱۵، گوشهٔ ۱۵) نشان داده می‌شود. نشان درآمد `te(length)` است.
  - خط جداکنندهٔ `divide-y` روی همهٔ ردیف‌ها جز آخرین ردیف DOM است؛ اگر آخرین ردیف پنهان شود، ردیف دیدنی آخر هنوز خط دارد (همان رفتار WebView).
  - مبالغ با `Ze` (بدون ×۱۰ تومان)؛ پنهان: «••••» و کارمزد «•••».
- **محدودیت‌های شناخته‌شده:** سندی که رشتهٔ تاریخش فاصلهٔ اضافه دارد در JS امروز حساب می‌شود ولی کوئری Native (`date BETWEEN`) آن را نمی‌بیند (مثل ۵ب-۱). `localeCompare` با مقایسهٔ ترتیبی جایگزین شد (رشته‌ها فقط رقم و `/`/`:`). برای بیش از ۶۴ سند در یک روز، V8 ادغام هم انجام می‌دهد؛ Native درج دودویی را ادامه می‌دهد (فقط با مقایسه‌گر غیرتراگذر تفاوت دارد). `isReversal` غیربولی truthy در JS «برگشتی» است ولی Native فقط `true` را می‌بیند. منوی «…» و لمس ردیف هنوز به صفحهٔ مقصد وصل نیستند (ردیف ترتیب سند را به میزبان می‌دهد).
- **فایل‌ها:** `domain/model/{TodayTransaction,TodayTransactions}`، `domain/usecase/home/{GetTodayTransactionsUseCase,TodayTransactionRules,JsArraySort}`، `HomeExtraFields.checkReturnedWithCorrection`، `ui/feature/home/{HomeTodayWidget,HomeTodayUi,TodaySectionUi,TodayRowUi,TodayEmpty}`؛ آیکون‌های RotateCcw/CircleAlert.
- **آزمون‌ها:** `TodayTransactionRulesTest` (ترتیب مرجع V8، توابع کمکی JS، شکلک، فیلتر 208)، `GetTodayTransactionsUseCaseTest` (سناریوی مرجع WebView، درآمد با کارمزد، تطبیق عنوان و ارقام فارسی، عدم لود کل اسناد)، افزوده‌های `HomeFormatterTest` و `HomeScreenScreenshotTest`.
- **بعدی (۵ب-۳الف انجام شد، پایین):** ۵ب-۳ نمودار افقی سرفصل‌ها و نمودار دایره‌ای.

## مرحلهٔ ۵ب-۳الف: «نمودار افقی سرفصل‌ها»

- **منبع رفتار:** `bg` و `j9`/`gg` در `067-inline.js`، اسکریپت `159-hesabno-horizontal-category-compound-split`، لوگوی وام `068`، CSS 070 (بخش فشرده). مرجع عددی و ابعاد از اجرای واقعی صفحه با دو داده (seed3 و seed4 با سند مرکب، برگشتی با سند اصلی، انتقال با کارمزد، سند بی‌سرفصل و سرفصل «وام»).
- **دو منبع در یک ویجت (عیناً مثل WebView):**
  - جمع بالای فهرست («مجموع هزینه‌ها/درآمدها») از `bg` هسته: «امروز» تهران (`Rt`)، روزها با `ns`، `Cs` مرحلهٔ ۴، و پنهان‌سازی با دکمهٔ چشم.
  - ردیف‌های دیدنی از اسکریپت 159: «امروز» محلی دستگاه، `totalsFor` خودش (فقط چک «bounced» حذف می‌شود، نه لغو/برگشت دیگر)، سند برگشتی با **منفی کردن کل سند اصلی** (نه مبلغ خودش)، تقسیم سند مرکب بین ردیف‌ها + کارمزد + «سایر …»، ۷ سرفصل مثبت بزرگ‌تر، درصد با `toFixed(1)` و «/». **تفاوت عمدی با WebView (درخواست کاربر، ۱۴۰۵/۰۹/۱۶):** در 159 مبلغ ردیف‌ها با «,» و ریال ثابت نوشته می‌شد و با دکمهٔ چشم پنهان نمی‌شد؛ در Native ردیف‌ها مثل جمع بالا با `Ze` (جداکننده و واحد تنظیمات) نوشته و با چشم «••••» می‌شوند. WebView دست نخورد. شکلک از `picture` اولین سرفصل هم‌نام یا هم‌شناسه (هر گروه)، وگرنه «📁»؛ نام دارای «وام/تسهیلات» لوگوی وام.
  - اگر 159 ردیفی نداشت، فهرست هسته (شمارهٔ ردیف، درصد گرد، مبلغ `Ze`) و اگر آن هم خالی بود، جعبهٔ خط‌چین «در بازه انتخابی هیچ … ثبت نشده است.».
- **زبانه‌ها:** بازه ۷/۱۴/۳۰ روزه (پیش‌فرض یک ماهه؛ «امروز (ساعتی)» با CSS پنهان است) و هزینه/درآمد؛ state محلی ViewModel و ذخیره نمی‌شود (مثل `useState`).
- **داده:** فقط اسناد بازه (`date BETWEEN`) و برای اسناد برگشتی، سند اصلی با کوئری تازهٔ `findFirstNonReversalByDocumentKey` (`documentNumber ?? jsId`، غیربرگشتی، اولین به ترتیب اصلی).
- **محدودیت‌های شناخته‌شده:** تاریخ‌های غیراستاندارد (تک‌رقمی، `-`، ارقام فارسی) که هسته/159 نرمال می‌کنند با `BETWEEN` دیده نمی‌شوند. مبلغ متنی (مثل «1,000») که 159 با `number()` می‌خواند در مدل Native null است و صفر حساب می‌شود. تصویر نشانی‌دار سرفصل (http/data:image) هنوز بومی رسم نمی‌شود (جعبهٔ خالی). مقدار غیربولی truthy برای `isReversal`/`isCompound` فقط `true` دیده می‌شود. ستون `documentNumber` هنوز ایندکس ندارد (کوئری فقط برای اسناد برگشتی بازه اجرا می‌شود).
- **فایل‌ها:** `domain/JalaliDays`، `domain/model/{CategoryPeriod,CategoryBars,CategoryBarsSide,CategoryBarItem,CoreCategoryItem}`، `domain/usecase/home/{GetCategoryBarsUseCase,CategoryScriptRules,CoreCategoryRules,SplitSides}`، `TransactionDao/Repository.findFirstNonReversalByDocumentKey`، `ui/feature/home/{HomeCategoryBarsWidget,CategoryBarsUi,CategoryBarRowUi}`، `PersianToday.currentLocal`، آیکون ChartColumn.
- **آزمون‌ها:** `GetCategoryBarsUseCaseTest` (هر دو داده‌ی مرجع، بازهٔ ۷ روزه، جابه‌جایی روز `ns` در مرز سال و کبیسه)، افزوده‌های `HomeFormatterTest` (متن‌ها، درصد، واحد 159، NaN) و `HomeScreenScreenshotTest` (زبانه‌ها).
- **بعدی:** ۵ب-۳ب نمودار دایره‌ای دسته‌ها (`N9` + اسکریپت 191).

## مرحلهٔ ۵ب-۳ب: «نمودار دایره‌ای دسته‌ها»

- **منبع رفتار:** `N9`/`gg`/`bg`/`aN` در `067-inline.js` و اسکریپت `191-hesabno-donut-category-icons`. مرجع: اجرای واقعی صفحه با seed4 (۵۳۴٬۷۰۰ ریال؛ ۵۶/۲۸/۱۳/۲/۰/۰٪).
- **داده:** فقط سرفصل‌های `bg` هسته با «امروز» تهران (بازه‌های امروز/۷/۱۴/۳۰ روزه، پیش‌فرض یک ماهه)، ۷ سرفصل اول با درصد گرد؛ نمودار فقط وقتی جمع مثبت و فهرست ناخالی است. آیکون ردیف‌ها از 191 (نام برابر یا شامل ۴+ نویسه در همان گروه، فعال؛ پیش‌فرض 🧾/💰؛ لوگوی وام).
- **دایره:** viewBox ۱۴۰ در ۱۵۰dp، شعاع ۵۲، ضخامت ۱۵ و برش انتخاب‌شده ۱۹، از بالا ساعتگرد، طول هر برش از درصد **گرد‌شده** (مثل WebView، جمع می‌تواند کمتر از ۱۰۰ باشد). درصد منفی/NaN مثل dasharray نامعتبر کل دایره را می‌کشد.
- **انتخاب برش:** لمس ردیف مرکز دایره را به نام/درصد/مبلغ آن عوض می‌کند و برش ضخیم می‌شود؛ تعویض هزینه/درآمد انتخاب را پاک می‌کند و تعویض بازه نه (مثل `useState` در `N9`).
- **اصلاح‌های عمدی نسبت به WebView (به درخواست کاربر، WebView دست نخورد):**
  - در WebView لمس هر ردیف یا برش، صفحه را سفید می‌کند (خطای React `removeChild`، چون اسکریپت‌های 238/240 ارقام متن مرکز را در span می‌پیچند). در Native انتخاب برش طبق طراحی `N9` کار می‌کند؛ ظاهر حالت انتخاب از اجرای WebView با غیرفعال کردن 191/238/240 گرفته شد.
  - مبلغ مرکز دایره در WebView با اسکریپت 240 به ۷px و ۱۰٫۵px عرض فشرده و عملاً ناخوانا می‌شود؛ در Native کامل با ۱۰px (حداکثر ۸۶dp، بریده با «…»).
- **محدودیت‌ها:** `icon`/`emoji` سرفصل (در extraJson) خوانده نمی‌شود و تصویر نشانی‌دار هنوز رسم نمی‌شود؛ تاریخ‌های غیراستاندارد مثل ۵ب-۳الف.
- **فایل‌ها:** `domain/model/{CategoryDonut,DonutSide,DonutSlice}`، `CategoryPeriod.Today`، `domain/usecase/home/{GetCategoryDonutUseCase,DonutPictureRules}`، `ui/feature/home/{HomeCategoryDonutWidget,HomeChartTabs,CategoryDonutUi,DonutSliceUi}`.
- **آزمون‌ها:** `GetCategoryBarsUseCaseTest.donutMatchesWebView` و `donutPictureMatchesScript191`، `HomeFormatterTest.categoryDonutGeometryAndTexts`، افزوده‌های `HomeScreenScreenshotTest`.
- **بعدی:** ۵ب-۴ میانبرها، تکرارشونده‌ها، وام‌ها، کارت بانک‌ها، تراکنش‌های اخیر.

## مرحلهٔ ۵ب-۴الف: «میانبرهای سریع» و «تراکنش‌های دوره‌ای و سررسیدها»

- **منبع رفتار:** موارد `shortcuts`/`recurring` در داشبورد `067-inline.js` (`oe`، `Te`، `Ji`، `hk`)، خالی‌های اسکریپت 107، عنوان فشردهٔ اسکریپت 127 و CSS آن در 060. مرجع: اجرای واقعی صفحه با seed5 (seed4 + ۵ میانبر و ۳ قاعده).
- **داده:** میانبرها `enabled === true` و قواعد با `status` تهی یا `active`، به ترتیب اصلی (`GetHomeQuickListsUseCase`). نشان تعداد با ارقام فارسی فقط وقتی فهرست ناخالی است.
- **میانبر:** رنگ/آیکون بر اساس نوع (هزینه رز و ArrowUpLeft، درآمد زمردی و ArrowDownRight، انتقال آبی و ArrowLeftRight، بقیه کهربایی و Zap)؛ زیرنویس `Ze(Number(amount))` وقتی `amount && Number(amount) > 0` (پنهان «•••»)، وگرنه «پرداخت/دریافت/انتقال/میانبر». خالی: جعبهٔ نقطه‌چین 107.
- **قاعدهٔ دوره‌ای:** کارت حداقل ۱۷۰dp با عرض محتوا، برچسب `hk(frequency)` (پیش‌فرض «ماهانه»)، «سررسید: » + `te(nextDueDate)`، مبلغ `Ze` (پنهان «••••»). عنوان ویجت چندخطی (line-height ۱٫۴) و دکمهٔ «مشاهده سررسیدها» کوچک، مثل 127. خالی: جعبهٔ ساده با «هیچ تراکنش دوره‌ای فعالی ثبت نشده است.».
- **ناوبری:** «تنظیم میانبرها» → `ShortcutSettings`، کارت/دکمهٔ سررسید → `Recurring`، کاشی میانبر → فرم همان نوع (قالب میانبر در ۵د پر می‌شود). مقصدها هنوز به صفحهٔ Native وصل نیستند.
- **محدودیت‌ها:** سایهٔ `shadow-md` مربع آیکون رسم نمی‌شود؛ `enabled` غیربولی در extraJson نادیده؛ عرض ۳۸۰dp و کمتر (فونت ۱۲ و دکمهٔ ۹px در 127) پیاده نشده.
- **فایل‌ها:** `domain/model/HomeQuickLists`، `domain/usecase/home/GetHomeQuickListsUseCase`، `ui/feature/home/{HomeQuickListWidgets,ShortcutUi,ShortcutKind,RecurringCardUi,WidgetHeaderAction}`، `WidgetCard` با نشان/دکمه/حالت فشرده، `Lucide.{Zap,Repeat,Clock}`.
- **آزمون‌ها:** `GetHomeQuickListsUseCaseTest`، `HomeFormatterTest.{shortcutTilesMatchWebView,recurringCardsMatchWebView}`، افزوده‌های `HomeScreenScreenshotTest`.
- **بعدی:** ۵ب-۴ب وام‌ها و حساب‌های بانکی، سپس آخرین تراکنش‌ها.

## مرحلهٔ ۵ب-۴ب: «کارت اقساط و وام‌های بانکی» و «حساب‌های بانکی»

- **منبع رفتار:** موارد `loansCard`/`banksCard` داشبورد `067-inline.js` (`De`، `ne`، `ze`، `Pa`، `yk`، `fs`)، لوگوی وام اسکریپت‌های 068/069، لوگوهای رسمی بانک `066-inline.js`، عنوان فشردهٔ 127. مرجع: seed6 (seed5 + بانک ملی با مانده منفی، بلوبانک، یک وام فعال و دو قسط).
- **وام‌ها:** شمار وام‌های فعال (`status` تهی یا `active`) و `ne` = همان `totalRemainingInstallments` کارت‌ها. نشان «N وام فعال» (بنفش) یا «بدون وام» (خاکستری)، ردیف «N تسهیلات بانکی جاری» یا «بدون بدهی اقساطی فعال» و «مانده کل بدهی: …» (پنهان «••••»). لوگوی وام در عنوان (۲۰dp) و در مربع سفید ردیف (۲۲dp)، مثل 069.
- **بانک‌ها:** سرفصل‌های `group == "bank"` با `active !== false` به ترتیب و مانده‌ی همان محاسبه‌گر مرحلهٔ ۴ (`HomeSummary.banks`). لوگو با `BankCatalog` (پورت `fs` + `yk` با همان ترتیب regexها) و تصویر رسمی که مستقیم از فایل `066-inline.js` خوانده می‌شود (`BankLogoRepositoryImpl`)؛ بانک ناشناخته: زمینهٔ `#F1F5F9` و آیکون پیش‌فرض. مبلغ منفی رز، بقیه زمردی، پنهان «••••••». خالی: «حساب بانکی فعالی ثبت نشده است.».
- **انحراف ثبت‌شده (اصلاح سمت Native):** نشان «N وام فعال» در WebView با یک قانون CSS ناخواسته ۷px و بریده رسم می‌شود؛ Native آن را ۱۰px و کامل مثل «بدون وام» نشان می‌دهد.
- **ناوبری:** ردیف/دکمهٔ وام → `Loans`، ردیف بانک → `BankStatement` (هنوز صفحهٔ Native ندارند).
- **محدودیت‌ها:** نمادهای SVG اختصاصی `Pa` برای بانک‌های بدون تصویر («توسعه صادرات»، «بانک مرکزی») پیاده نشده و آیکون پیش‌فرض رسم می‌شود؛ `logo` سفارشی حساب نادیده؛ سایه‌ها رسم نمی‌شوند.
- **آزمون‌ها:** `BankCatalogTest` (هم‌خوان با اجرای `yk` در Node)، `BankLogoRepositoryImplTest`، `GetHomeQuickListsUseCaseTest.countsActiveLoans`، ردیف‌های بانک در `GetHomeSummaryUseCaseTest`، `HomeFormatterTest.{loansWidgetMatchesWebView,bankRowsMatchWebView}`، افزوده‌های `HomeScreenScreenshotTest`.
- **بعدی:** ۵ب-۴ج آخرین تراکنش‌ها، سپس ۵ب-۵ تم روشن.

## مرحلهٔ ۵ب-۴ج: «آخرین تراکنش‌ها»

- **منبع رفتار:** مورد `recentTransactions` داشبورد `067-inline.js` (`Qr`، `qe`)، نشانهٔ حساب اسکریپت 189، نشانهٔ وام 069، لوگوی بانک 106، برچسب تاریخ 105 (`__hesabnoDateLabel`)، حالت خالی 107، ظاهر 235. مرجع: seed7 در Chromium (۱۶ آذر ۱۴۰۵).
- **داده:** فقط ستون‌های مرتب‌سازی همهٔ اسناد خوانده می‌شود (`TransactionDao.getSortKeys`)، با همان `Qr` و الگوریتم V8 مرتب و پنج سند اول کامل خوانده می‌شود (`getByPositions`)؛ کل اسناد بارگذاری نمی‌شود.
- **ردیف:** عنوان (سند مرکب: «سند مرکب»)، نشان «عطف به #» و «اصلاح‌شده»، `account || "حساب مبدأ"`، مبلغ «علامت + مبلغ» با رنگ `qe` (درآمد زمردی +، هزینه رز −، انتقال آسمانی ⇄، برگشتی کهربایی ↺)، پنهان «••••»، و «امروز، …»/«دیروز، …»/«شنبه، …» با منطقهٔ زمانی دستگاه.
- **نشانه:** وام (`isLoanTransaction`/`loanId`/`installmentId` یا متن قسط/وام/تسهیلات) → لوگوی وام یا 🛍️ برای خرید اقساطی؛ سند مرکب → `picture`/`icon` یا 📑؛ وگرنه سرفصل/حساب پیدا شده با `findAccount` (نام برابر یا شمول نام ≥۴ حرف): `picture`، یا 🏦/💵/📄.
- **انحراف‌های ثبت‌شده (اصلاح سمت Native):** (۱) اسکریپت 106 لوگوی بانک را از متن کل ردیف حدس می‌زند و مثلاً برای «انتقال به ملی» از حساب ملت لوگوی «ملی» می‌گذارد؛ Native لوگوی همان حساب بانکی پیداشده را نشان می‌دهد. (۲) نوعی جز income/expense/transfer (بدون برگشتی) در WebView باعث خطای `ft.icon` و از کار افتادن داشبورد می‌شود؛ Native ردیف را با رنگ خنثی و بدون علامت نشان می‌دهد.
- **ناوبری:** «مشاهده همه» → `AllTransactions`، ردیف → باز کردن سند با `position` (هنوز صفحهٔ Native ندارند).
- **محدودیت‌ها:** `bankName`/`alias`/`logo`/`icon` حساب‌ها در extraJson خوانده نمی‌شود؛ `findTransaction` اسکریپت 189 که با عنوان تکراری ممکن است سند دیگری را بگیرد پیاده نشده؛ تصویر URL حساب رسم نمی‌شود.
- **آزمون‌ها:** `GetRecentTransactionsUseCaseTest` (seed7 و نشانه‌ها)، `RelativeDateLabelTest` (هم‌خوان با اجرای 105 در Node)، `TransactionExtraFieldsTest`، `HomeFormatterTest.recentRowsMatchWebView`، افزوده‌های `HomeScreenScreenshotTest`.
- **بعدی:** ۵ب-۵ تم روشن.

## مرحلهٔ ۵ب-۵: تم روشن صفحهٔ خانه

- **منبع رفتار:** تابع `pg` و دکمهٔ تم در `067-inline.js` (کلید `hesabno:theme`؛ فقط `"light"` روشن است، هر مقدار دیگر یا نبودش تیره)، قوانین `.theme-light` در `src/styles/*.css` و اسکریپت `901-light-theme-contrast` که رنگ متن را تا کنتراست ۴٫۵ تیره می‌کند. مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳) با seed8 (seed7 + اسناد امروز، چک، اشخاص، میانبر، دوره‌ای، وام) و seed9 (چند سند امروز، بانک منفی، زبانهٔ درآمد)؛ برای هر عنصر DOM جفت computed style تیره/روشن مقایسه شد و برای حالت‌هایی که در seed نبود (خالی بانک‌ها، خالی نمودار، ردیف انتخاب‌شدهٔ دایره) همان کلاس‌ها در یک کارت آزمایشی روی صفحهٔ روشن اندازه‌گیری شد.
- **پیاده‌سازی:** `ui/feature/home/HomePalette` (دو نمونهٔ `Dark`/`Light` و `forTheme`)، `HomeTone` (نقش‌های هر خانوادهٔ رنگی: پُر، آیکون، متن نشان، مبلغ، زمینه/حاشیهٔ کم‌رنگ؛ در تیره همان `base.copy(alpha)` قبلی و در روشن رنگ مات WebView)، `HomeActionStyle` (سه دکمهٔ ثبت). `HomeColors` اکنون پالت فعلی را از `LocalHomePalette` می‌خواند و `HomeScreen` آن را از `HomeUiState.themeRaw` فراهم می‌کند؛ `HomeViewModel` مقدار خام `hesabno:theme` را مثل بقیهٔ تنظیمات از `stored_values` می‌خواند. همهٔ ویجت‌های خانه (سربرگ، خوشامد، hero، دکمه‌ها، کارت‌های ثابت، اشخاص، امروز، دو نمودار، میانبرها، دوره‌ای، وام‌ها، بانک‌ها، آخرین تراکنش‌ها، نوار پایین) فقط از پالت رنگ می‌گیرند؛ هیچ `copy(alpha)` یا رنگ تیرهٔ ثابتی در ویجت‌ها نمانده است (جز لوگوی وام و رنگ برش‌های دایره که در WebView هم ثابت‌اند).
- **تفاوت‌های ساختاری تم روشن که بازتولید شد:** hero سبز یکدست (`#2B806B`) با متن و دایره‌های سفید نیمه‌شفاف؛ مربع دکمه‌های ثبت با گرادیان ۱۳۵ درجه و آیکون سفید؛ کارت‌های ثابت با گرادیان روشن و وزن ۵۰۰ برای عنوان/برچسب/عدد (به‌جای ۹۰۰/۷۰۰)؛ متن‌های بی‌کلاس (مثل «امروز»، برچسب‌های اشخاص، «جمع کل»، «زمان‌بندی‌شده»، «صورتحساب تفصیلی»، نام حساب ردیف‌ها، خالی‌های امروز) وزن ۵۰۰؛ برچسب دکمه‌های خاکستری عنوان (تنظیم میانبرها، مشاهده سررسیدها، مشاهده همه) وزن ۵۰۰ و رنگ تیره‌تر از فلش؛ زیرنویس کاشی میانبر مات و تیره‌تر؛ نوار پایین با حاشیهٔ یک‌پیکسلی دورتادور و حاشیهٔ هر دکمه (ارتفاع ۶۵ به‌جای ۶۲)؛ آیکون ماه به‌جای خورشید در سربرگ (`Lucide.Moon`). فیروزه‌ای نمودار دایره‌ای و مسیر دایره در WebView روشن عوض نمی‌شوند و Native هم عوض نمی‌کند.
- **اصلاح هم‌زمان (هر دو تم):** خط پایین سربرگ (`border-b` یک‌پیکسلی، ارتفاع ۵۹٫۱) در Native جا افتاده بود و کل صفحه ۱dp بالاتر رسم می‌شد؛ اضافه شد. زمینهٔ ردیف‌های «آخرین تراکنش‌ها» در WebView `#20242B` (تیره) / `#F8FBFD` (روشن) است ولی Native زمینهٔ کارت را نشان می‌داد؛ اکنون مثل ردیف بانک‌ها زمینه دارد.
- **انحراف‌های ثبت‌شده:** (۱) اسکریپت 901 رنگ اصلاح‌شده را روی عنصر نگه می‌دارد؛ در WebView پس از تعویض زبانهٔ هزینه/درآمد نمودارها، برچسب زبانهٔ غیرفعال رنگ قرمز قبلی (`#893143`) و برچسب فعال خاکستری می‌ماند. Native رنگ‌های حالت اولیه را به‌صورت سازگار به کار می‌برد (فعال = رنگ نشان همان خانواده، غیرفعال `#445266`). (۲) اسکریپت 901 گاهی یک کلاس را در دو زمینه کمی متفاوت تیره می‌کند (مثلاً ارقام داخل زبانهٔ بازه `#445266` و بقیهٔ برچسب `#475569`)؛ Native برای هر متن یک رنگ دارد (اختلاف کمتر از ۳ واحد در هر کانال).
- **محدودیت‌های شناخته‌شده:** سایه‌ها (در تم روشن مثلاً `0 1px 3px rgba(0,0,0,.04)` ویجت‌ها و سایهٔ سبز hero) مثل تم تیره رسم نمی‌شوند. در تم روشن جداکنندهٔ ردیف‌های `divide-y` حاشیهٔ بالای ردیف بعدی است؛ اگر ردیف اول فهرست امروز با اسکریپت 208 پنهان شود، WebView روشن بالای اولین ردیف دیدنی خط دارد و Native نه (فقط با چک برگشتی امروز). تعویض تم از خود صفحهٔ Native هنوز ممکن نیست (دکمهٔ تم فقط `HomeAction.Theme` را به میزبان می‌دهد و چیزی نمی‌نویسد).
- **آزمون‌ها:** `HomePaletteTest` (قاعدهٔ `pg`، ثابت ماندن رنگ‌های تیره، رنگ‌ها و وزن‌های روشن برابر computed WebView، شفافیت‌ها)، `HomeScreenScreenshotTest.homeLightMatchesTheWebViewReference` (رندر Robolectric با `themeRaw = "light"`، عکس `home-light.png` در artifact `native-screenshots`، رنگ زمینهٔ main و رفتار دکمه‌ها) و بررسی پیکسل زمینهٔ main در آزمون تیره.
