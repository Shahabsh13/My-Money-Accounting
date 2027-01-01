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
- UI در `webview-reference/assets/index.html` و بسته‌های JavaScript/CSS اجرا می‌شود. هستهٔ رابط در `src/scripts/067-inline.js` (حدود 4.66 MB) یک باندل فشرده است؛ سورس مستقل React/کامپوننت‌ها، اسکریپت build وب و source map در مخزن پیدا نشد. این مورد پیش از بازسازی UI باید تعیین تکلیف شود: سورس اصلی بازیابی شود یا باندل به‌صورت کنترل‌شده به اجزای قابل‌ممیزی تفکیک گردد.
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

## مرحلهٔ ۵ج: صفحهٔ «دفتر تراکنش‌ها و اسناد» (فقط-خواندنی، تم تیره و روشن)

- **منبع رفتار:** صفحهٔ تراکنش‌های `067-inline.js` (فیلتر `ke` با جست‌وجوی `f` و زبانهٔ `p`، گروه‌بندی روز `ge` با `localeCompare` نزولی روی تاریخ نرمال‌شده و `Qr` نزولی داخل هر روز، نشانهٔ `Ee`، کارت بسته)، اسکریپت 101 (حذف اصل مبلغ چک برگشتی/مسترد/`debtCanceled` از گردش روز و نمایش `−` و `toLocaleString("fa-IR")`)، 105 (برچسب «امروز/دیروز/روز هفته»)، 207 (ظاهر سرتیتر روز)، 240 (ارقام `font-mono`)، 901 (کنتراست تم روشن) و CSSهای 080/235. مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳، seed9، امروزِ مرورگر ۱۶ آذر ۱۴۰۵) برای «همه»، چهار زبانه و پنج جست‌وجو؛ خروجی در `app/src/test/resources/transactions/seed9-list.json` ثبت شده است.
- **داده (بدون بارگذاری کامل):** `GetTransactionListUseCase` دو گام دارد: `index` فقط ستون‌های سبک را می‌خواند (`TransactionDao.getListKeys` ← `TransactionListSql.LIST_KEYS`: ترتیب، شناسه/شمارهٔ سند، تاریخ/زمان، نوع، مبلغ، کارمزد، روش، اصلاحی، وضعیت چک)، جست‌وجو را در SQL انجام می‌دهد (`TransactionListSql.SEARCH`) و زبانه، گروه روز و گردش روز را می‌سازد؛ `page` فقط اسناد همان صفحه را با `getByPositions` کامل می‌خواند. UI با Paging 3 (`paging-runtime-ktx`/`paging-compose` 3.3.5، `TransactionListPagingSource`، صفحهٔ ۳۰ ردیفی) ردیف‌ها را می‌گیرد.
- **جست‌وجو (معادل خط‌به‌خط شرط `f`):** `qRaw` (trim + کوچک) روی عنوان، شرح، سرفصل، حساب مبدأ/مقصد، پروژه، عضو خانواده و بانک چک؛ `qAsc` (ارقام لاتین) روی `documentNumber || id` (شمارهٔ سند تهی/خالی/صفر ⇒ شناسه)، عطف و شماره/صیادی چک (که مثل `St` با `REPLACE` لاتین می‌شوند)؛ `qNum` (بدون `,` `/` `٬` و فاصله) روی شمارهٔ سند — حتی خالی، که مثل `includes("")` همه را می‌پذیرد (مرجع: جست‌وجوی `/`) — و فقط وقتی ناخالی و تمام‌رقم است روی مبلغ و `floor(مبلغ/10)`. `%` و `_` و `\` گریز داده می‌شوند تا مثل `includes` حرفی باشند. `LIKE` در SQLite فقط برای حروف ASCII بی‌حساس به بزرگی است (فارسی بزرگ/کوچک ندارد).
- **صفحه:** سرصفحه و دکمهٔ فیلتر، کادر جست‌وجو با دکمهٔ پاک کردن، شش زبانه (همه، دریافت، پرداخت، انتقال، چک‌ها، اصلاحی با نشان تعداد اسناد اصلاحی)، سرتیتر روز با تقویم، برچسب نسبی، خط و گردش خالص، و کارت بسته: فلش، جعبهٔ نشانه (لوگوی بانک، شکلک `picture`/قاعدهٔ متنی یا آیکون نوع)، عنوان بدون پیشوندهای «پرداخت به/انتقال به/…» و خط‌خورده برای سند اصلاح‌شده، نشان «سند مرکب»، مبلغ «علامت + مبلغ (+ کارمزد)» با رنگ `Ee`، نشان «+کارمزد» و پانویس «عطف به #»، «اصلاح در # … ↗» و «وضعیت چک: …». نوار پایین همان نوار خانه با زبانهٔ «تراکنش‌ها» فعال است (`HomeBottomNav` اکنون `internal` و پارامتر `activeIndex` دارد).
- **تم روشن:** `TransactionsPalette` (`Dark`/`Light`، `forTheme`) مثل `HomePalette` از `hesabno:theme` در `stored_values`؛ مقادیر از جفت computed style تیره/روشن همان DOM (۴۱۷ عنصر) و زبانه‌های فعال هر نوع. تفاوت‌های روشنِ بازتولیدشده: وزن ۵۰۰ عنوان صفحه، شمارنده، گردش روز، ارقام مبلغ و برچسب «اصلاحی»؛ رنگ تیره‌تر ارقام تاریخ روز و شمارنده (span‌های `font-mono` اسکریپت 240) با `AnnotatedString`؛ زبانهٔ فعال «همه» سرمه‌ای با متن سفید و زبانه‌های رنگی با متن خاکستری. `TransactionsColors` پالت فعلی را از `LocalTransactionsPalette` می‌خواند.
- **ناوبری (پیش‌نمایش debug):** «مشاهده همه» (`HomeAction.AllTransactions`) و زبانهٔ «تراکنش‌ها» در خانهٔ Native به این صفحه می‌روند (با `refresh` نمایه)؛ «خانه» و دکمهٔ برگشت به خانه. `MainActivity` (WebView) و manifest دست‌نخورده‌اند.
- **انحراف‌های ثبت‌شده (اصلاح سمت Native):** (۱) رنگ جست‌وجوگر (caret) همان رنگ متن (currentColor) است، نه زمردی که پیش‌نویس Native داشت. (۲) نشان «وضعیت چک» در WebView حاشیهٔ یک‌پیکسلی دارد و «عطف به» ندارد؛ Native هم همین‌طور.
- **ناسازگاری‌های WebView که عیناً بازتولید شد (تغییر قاعده نیست؛ برای تصمیم بعدی):** (۱) «N سند مالی ثبت‌شده در سیستم» با زبانه و جست‌وجو عوض نمی‌شود و همیشه تعداد کل اسناد است (seed9: ۱۳ در همهٔ نماها). (۲) جست‌وجوی فقط-نشانه مثل `/` یا `,` (که `qNum` خالی می‌دهد) همهٔ اسناد را نشان می‌دهد. (۳) گردش روز «اصلاحی» را مثل درآمد/هزینه حساب می‌کند (روز ۱۶ آذر seed9: ۰ ریال).
- **خطای WebView (اصلاح سمت Native):** اسکریپت‌های 101/207 متن گردش روز را مستقیم در DOM عوض می‌کنند و React عنصر اولین سرتیتر روز را پس از تعویض زبانه یا جست‌وجو دوباره به کار می‌برد؛ در نتیجه WebView گردش کهنهٔ نمای قبلی را نشان می‌دهد (seed9: زبانهٔ «دریافت» ۷۱٬۷۴۵٬۰۰۰ به‌جای ۷۳٬۰۰۰٬۰۰۰؛ جست‌وجوی «12»، «ملت» و «/» پس از جست‌وجوی «۵۰۰۰»: −۵۰٬۰۰۰). Native همیشه `netTotal` خود کامپوننت برای همان نما (+ اصلاح 101) را نشان می‌دهد؛ آزمون مرجع این چهار مقدار را صریحاً مستثنا و با مقدار درست مقایسه می‌کند.
- **مشاهدهٔ WebView (رفع نشد، فقط ثبت):** در اجرای خودکار Chromium، پس از چند تعویض پیاپی زبانه (مثلاً دریافت ← پرداخت ← انتقال) کل صفحه خالی شد؛ باز کردن مستقیم زبانهٔ «انتقال» درست کار می‌کند. علت بررسی نشد.
- **محدودیت‌های شناخته‌شده:** (۱) جعبهٔ جست‌وجو و سرتیترهای روز در WebView `sticky` هستند؛ در Native با بقیهٔ فهرست اسکرول می‌شوند. (۲) پنل فیلتر پیشرفته (`W`: نوع، روش، بازهٔ تاریخ/مبلغ، از/به، شرح، پروژه، عضو، پیوست، رویداد) و باز شدن کارت (جزئیات، ویرایش، حذف، اصلاح) هنوز بومی نیستند؛ دکمهٔ فیلتر فقط ظاهر است و لمس کارت `position` را به میزبان می‌دهد. (۳) جست‌وجو روی `check.drawer` (در `checkExtraJson`) انجام نمی‌شود. (۴) نشان «سند مرکب» در seed9 نبود؛ رنگ‌های روشن آن تقریبی‌اند (بنفش تیره روی زمینهٔ بنفش کم‌رنگ). (۵) در تم روشن WebView رنگ برچسب‌های نوار پایین در این صفحه اثر اسکریپت 901 روی عنصرهای قبلی است («خانه» `#145B4C`، «تراکنش‌ها» فعال `#3F4B5C`)؛ Native همان رنگ‌های نوار خانه را با زبانهٔ فعال درست به کار می‌برد. (۶) شکلک‌ها در مرجع Chromium بی‌قلم رسم نشدند، پس جعبهٔ نشانه فقط از روی قاعده مقایسه شد. (۷) سایه‌ها رسم نمی‌شوند (مثل خانه).
- **آزمون‌ها:** `TransactionListWebViewReferenceTest` (ده نما در برابر خروجی WebView: ترتیب، برچسب و گردش روز، عنوان، مبلغ، خط‌خوردگی، پانویس، شمارنده؛ جست‌وجو با همان SQL روی SQLite واقعی از طریق `JdbcTransactionDao` و `TransactionListRepositoryImpl`؛ حرفی بودن `%`/`_`؛ خواندن فقط اسناد صفحه)، `TransactionListRulesTest` (زبانه‌ها، کلید روز، `qRaw/qAsc/qNum`، گردش با کارمزد، اصلاح چک برگشتی/مسترد/`debtCanceled`/متن فارسی، ترتیب گروه‌ها)، `TransactionsViewModelTest` (Paging با `paging-testing`: ترتیب، وضعیت سرصفحه، تم، زبانه و جست‌وجو، صفحه‌های دوتایی فقط اسناد خود را می‌خوانند، هیچ نوشتنی)، `TransactionsScreenScreenshotTest` (رندر Robolectric تیره و روشن، `transactions-dark.png`/`transactions-light.png` در artifact `native-screenshots`، رنگ زمینه و رفتار زبانه/کارت/نوار پایین).

## مرحلهٔ ۵د: فرم بومی ثبت سند ساده (آزمایشی، فقط پیش‌نمایش debug)

- **حالت نوشتن (پیش‌فرض در انتظار تأیید کاربر):** **آزمایشی و فقط debug** — سند فقط در پایگاه دادهٔ Native پیش‌نمایش (`maymoney_native`، جدول `transactions`) نوشته می‌شود و هرگز به `kv_store` یا دادهٔ WebView نمی‌رسد؛ WebView همچنان launcher و منبع اصلی داده است. این انتخاب از طرف کاربر و طبق توصیه انجام شد و باید تأیید شود. نتیجه: مهاجرت دوبارهٔ اجباری (`force`) در پیش‌نمایش، سندهای ثبت‌شده در Native را با دادهٔ WebView جایگزین می‌کند.
- **منبع رفتار:** کامپوننت `Vq` در `067-inline.js` (فرم ثبت/ویرایش)، `Uq` (عنوان، زیرعنوان، رنگ و دکمهٔ هر نوع)، `nt` (فهرست خطاها، شاخهٔ غیرمرکب و غیرچک)، `Xs` (شیء سند)، `ie` در `App` (شمارهٔ سند بعدی: کوچک‌ترین عدد مثبت آزاد میان `documentNumber` عددی مثبت یا `id` عددی مثبت کمتر از ۱e6)، `__hesabnoNextId` (`Date.now()` یکنوا) و `lh` (زمان `HH:mm:ss`). مرجع ظاهری: فرم واقعی «پرداخت» خانه در Chromium (۳۹۳×۸۷۳، seed9، «سند #۱۴»)، computed style هر عنصر.
- **پیاده‌سازی:** دامنه: `TransactionDraft`، `TransactionDraftError`، `AddTransactionResult`، `TransactionWriteRepository` و `AddTransactionRules`/`AddTransactionUseCase` (`usecase/transactions`)؛ داده: `TransactionWriteRepositoryImpl` (ترتیب = تعداد فعلی، سند ساده ردیف `transaction_legs` ندارد)؛ UI: `ui/feature/addtransaction` (`AddTransactionScreen`، `AddTransactionViewModel`، `AddTransactionFormatter`، `AddTransactionColors`، `AccountOptionUi`). در پیش‌نمایش debug سه دکمهٔ «دریافت/پرداخت/انتقال» خانهٔ Native فرم را با همان نوع باز می‌کنند (نوار پایین WebView دکمهٔ «+» ندارد)؛ پس از ثبت موفق به خانه برمی‌گردد و خانه/فهرست تازه‌خوانی می‌شوند.
- **قواعد اعتبارسنجی (همان متن و ترتیب WebView):** «مبلغ تراکنش مشخص نشده است.»؛ «{دریافت از:|پرداخت به:|از حساب:} انتخاب نشده است.» یا سرفصل کلی درآمد/هزینه (بی‌والد با زیرمجموعه) «سرفصل «…» سرفصل کلی است؛ …»؛ «{به حساب:|از حساب:} انتخاب نشده است.» یا «حساب مبدأ و مقصد نمی‌توانند یکسان باشند.»؛ «تاریخ سند مشخص نشده است.»؛ برای پرداخت/انتقال با کارمزد روشن «مبلغ کارمزد مشخص نشده است.». گروه‌های مجاز: دریافت ← درآمد/شخص/بدهی/سرمایه/دارایی، پرداخت ← هزینه/شخص/دارایی/بدهی/سرمایه، انتقال ← بانک/صندوق؛ ردیف دوم همیشه بانک/صندوق. حساب‌های `active == false` در انتخابگر نیستند. مثل WebView خطاها فقط پس از اولین «ثبت» نمایش داده می‌شوند و فرم ناقص هیچ نمی‌نویسد.
- **سند ساخته‌شده (همان `Xs`):** `title` = شرح یا (انتقال: «انتقال به {مقصد}»، وگرنه نام سرفصل)، `category` = «انتقال» یا نام سرفصل، `account` = انتقال: مبدأ، وگرنه حساب بانک/صندوق، `destinationAccount` فقط انتقال، `method` = normal، `notes`/`hasManualDescription` از شرح، `feeAmount` و `feeAccount` = «هزینه کارمزد و بهره» فقط برای پرداخت/انتقال با کارمزد، `time` = `HH:mm:ss`، `id` = زمان میلی‌ثانیه‌ای یکنوا. قاعدهٔ حسابداری تازه‌ای افزوده نشد.
- **انحراف‌ها و محدودیت‌ها:** (۱) صفحه‌کلید عددی سفارشی WebView (پنل پایین با ⌫، C، ۰۰۰ و «تأیید») بومی نشده؛ مبلغ با صفحه‌کلید عددی سیستم وارد می‌شود. (۲) سند مرکب، چک صیادی، پیوست تصویر، «گزینه‌ها و امکانات بیشتر» (پروژه، عضو خانواده، میانبر)، ویرایش/حذف/اصلاحیه و ساخت سرفصل تازه از انتخابگر فقط ظاهر دارند یا نیستند. (۳) انتخابگر حساب یک برگهٔ ساده از پایین است، نه انتخابگر درختی و گروه‌دار `Mr` WebView. (۴) حد تاریخ فقط «امروز» دستگاه است؛ محدودیت پایان دورهٔ مالی فعال (`__hesabnoTransactionDateLimit`) و تقویم انتخاب تاریخ هنوز وصل نیستند (فقط روز قبل/بعد). (۵) WebView خطاها را با اسکرول به فیلد نشان می‌دهد؛ Native فهرست خطاها را بالای دکمهٔ ثبت نشان می‌دهد. (۶) تم روشن این فرم هنوز بومی نیست (فقط تیره). (۷) ظاهر ردیف مبلغ کارمزد پس از روشن کردن کلید در مرجع ثبت نشد و تقریبی است. (۸) `parentId` نبود و null در دادهٔ حساب از هم جدا نمی‌شوند؛ برای سرفصل بی‌والدِ ریشه رفتار یکسان است.
- **آزمون‌ها:** `AddTransactionRulesTest` (متن و ترتیب خطاها برای سه نوع، سرفصل کلی، حساب یکسان، کارمزد، شمارهٔ سند بعدی شامل seed9 = ۱۴، رکورد نهایی)، `AddTransactionUseCaseTest` (SQLite واقعی با seed9: فرم ناقص چیزی نمی‌نویسد، فرم کامل سند #۱۴ را در ترتیب ۱۳ می‌نویسد و در فهرست و جست‌وجو دیده می‌شود)، `AddTransactionViewModelTest` (سربرگ، تاریخ و روز قبل/بعد، گزینه‌ها بدون حساب غیرفعال، خطاها، قالب مبلغ، ذخیرهٔ فقط از راه نویسندهٔ Native، هیچ نوشتن در `stored_values`)، `AddTransactionScreenScreenshotTest` (`add-expense-dark.png` در artifact `native-screenshots`).

## مرحلهٔ ۵ه-۱: انتخابگر درختی حساب در فرم ثبت سند (فقط-خواندنی)

- **منبع رفتار:** کامپوننت `Mr` در `067-inline.js` همان‌طور که فرم `Vq` از راه `W4` آن را باز می‌کند (`allowParentSelection = false`، `selectedId` حساب فعلی ردیف، `excludeId` حساب ردیف دیگر فقط در انتقال، گروه‌های مجاز `we`/`Ge`)، فهرست گروه‌ها `sl`، اسکریپت 080 (تمام‌صفحه) و 099/182 (پنهان کردن کد حساب، «N حساب تفصیلی» ← «تفصیلی N»). مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳، سرفصل‌های پیش‌فرض پس از اولین اجرا) برای «پرداخت به:» و «از حساب:»، با سرگروه باز، سنجاق‌شده، انتخاب‌شده، چهار جست‌وجو، گروه‌های ساده و خالی؛ متن دیدنی در `app/src/test/resources/transactions/picker-reference.json`.
- **قواعد (بدون تغییر):** زبانه‌ها = `sl` به ترتیب خودش فیلترشده با گروه‌های مجاز (نوار زبانه فقط با بیش از یک گروه)؛ گروه اولیه = گروه حساب انتخاب‌شده اگر مجاز است وگرنه اولین زبانه؛ والد حساب انتخاب‌شده باز. `Q` = حساب‌های `active` (truthy)، هم‌گروه، غیر از `excludeId`. هزینه/درآمد درختی: سرگروه فقط `parentId === null` **صریح** (کلید ناموجود سرگروه نیست؛ از `extraJson` با `AccountExtraFields.isExplicitRoot`)، زیرمجموعه `parentId === id`؛ لمس سرگروه فقط باز/بسته می‌کند و همیشه یکی باز است (سرگروه کلی انتخاب نمی‌شود). جست‌وجو: نام با `toLowerCase().includes`، کد با `includes`؛ سرگروهی می‌ماند که خودش یا زیرمجموعه‌اش بخورد؛ هر متن ناخالی (حتی فقط فاصله) همهٔ سرگروه‌ها را باز و زیرمجموعه‌ها را فیلتر می‌کند ولی فیلتر سرگروه/فهرست ساده فقط با `trim()` ناخالی. گروه‌های غیر درختی فهرست ساده با جست‌وجو روی نام/کد/`description`. سنجاق‌شده‌ها: `active && pinned`، هم‌گروه، غیر از `excludeId` و در هزینه/درآمد غیر سرگروه؛ فقط بدون جست‌وجو، با «N / ۱۵». تعویض زبانه جست‌وجو و سرگروه باز را پاک می‌کند. بانک (`group == bank || bankName`) با لوگوی `Pa` (۳۶dp؛ سنجاق ۱۶dp).
- **پیاده‌سازی:** دامنه: `PickerAccount`، `PickerBankLogo`، `AccountPickerGroup`، `AccountPickerParent`، `AccountPickerView`، `AccountPickerRules` و `GetPickerAccountsUseCase` (فقط-خواندنی از `accounts` پایگاه دادهٔ Native؛ `description`/`bankName`/`parentId: null` از `extraJson` با توابع تزریقی `AccountExtraFields`). UI: `AccountPickerSheet` (تمام‌صفحه، رنگ‌ها در `AccountPickerColors`)، `AccountPickerUiState`، `PickerTabUi`، `PickerItemUi`، `PickerParentUi`؛ `AccountOptionUi` و برگهٔ سادهٔ قبلی حذف شدند. `AddTransactionViewModel` (`openPicker`، `pickerTab`، `pickerSearch`، `pickerToggle`، `choose(key)`). در پیش‌نمایش debug، Back اول انتخابگر را می‌بندد. حالت نوشتن مثل ۵د: فقط پایگاه دادهٔ Native پیش‌نمایش.
- **اصلاح‌های سمت Native (ثبت‌شده):** (۱) WebView پس از تعویض زبانه شمارندهٔ «N سرفصل/حساب» را کهنه نگه می‌دارد (اسکریپت 238 ارقام را در span می‌پیچد و React دیگر آن را به‌روز نمی‌کند؛ مثلاً «دارایی‌ها» ۹۲ به‌جای ۳۶، «صندوق‌ها» ۰ به‌جای ۱)؛ Native تعداد واقعی همان گروه را نشان می‌دهد. (۲) پنهان شدن «کد …» در فهرست ساده با 099 به ترتیب اجرای اسکریپت‌ها بستگی دارد (گاهی «کد 11001» دیده می‌شود) و برای سرگروه بی‌زیرمجموعه «کد …» دیده می‌شود؛ Native طبق قاعدهٔ ثابت 099 کد را هیچ‌جا نشان نمی‌دهد و فقط «(فاقد حساب تفصیلی)» را می‌گذارد.
- **محدودیت‌ها:** فقط-خواندنی: دکمه‌های سنجاق/برداشتن سنجاق، «افزودن سرفصل/حساب/زیرمجموعه جدید …» و «+ ایجاد اولین حساب تفصیلی» مثل WebView دیده می‌شوند ولی هنوز کاری نمی‌کنند (WebView این‌ها را در `accounts_v5` می‌نویسد). نمادهای SVG اختصاصی `Pa` (بانک‌های بی‌تصویر) و `logo` سفارشی حساب رسم نمی‌شوند (آیکون پیش‌فرض). سایه‌ها و انیمیشن چرخش فلش رسم نمی‌شوند. زمینه/حاشیهٔ ردیف ساده یا سرگروه انتخاب‌شده در مرجع با CSS اپ خنثی است (اندازه‌گیری‌شده برای ردیف ساده و زیرمجموعه)؛ برای سرگروه انتخاب‌شده (فقط با `allowParentSelection`) اندازه‌گیری نشد. رنگ تراشهٔ سنجاق انتخاب‌نشده و جعبهٔ «این سرگروه هنوز حساب تفصیلی ندارد» از کلاس‌های تیلویند تخمین زده شد. تم روشن انتخابگر در ۵ه-۳.
- **آزمون‌ها:** `AccountPickerRulesTest` (برابری با مرجع WebView: زبانه‌ها، شمارنده، ۱۹ سرگروه با «تفصیلی N»، سرگروه باز، جست‌وجوهای «نان»، «بیمه»، «5» و فاصله، «دارایی‌ها» ۳۶ ردیف، بانک خالی؛ سنجاق‌شده‌ها، `excludeId`، گروه/سرگروه اولیه، حساب غیرفعال، `parentId: null` صریح)، `AddTransactionViewModelTest` (انتخاب از درخت، باز شدن دوباره با انتخاب‌شده و والد باز)، `AccountPickerScreenshotTest` (`add-picker-dark.png` در artifact `native-screenshots`، رفتار زبانه/سرگروه/انتخاب).

## مرحلهٔ ۵ه-۲: اتصال لمس‌های صفحهٔ خانه به صفحه‌های Native موجود

- **منبع رفتار:** پراپ‌های `M9` در `App` (`067-inline.js`): `onExecuteShortcut: (L, se) => J(se, L)` و `fe = we => we.type ? p(we, we.type) : P(we)`، شاخهٔ میانبر `useEffect` فرم `Vq` (`initialShortcut`)، `_0` (تطبیق بانک)، `U(xt)` ردیف بانک، `N`/`y`/`k`/`j` و منوی `fc` ویجت‌ها.
- **وصل‌شده:**
  - کاشی میانبر با نوع دریافت/پرداخت/انتقال ← فرم بومی ثبت سند با قالب میانبر، مثل `Vq`: نوع (`shortcut.type`)، مبلغ (`Ot(amount)`)، شرح (`description`)، ردیف اول = اولین حساب (فعال یا نه) هم‌نام با `to`، ردیف دوم = حساب هم‌نام با `from`، وگرنه تنها بانک منطبق `_0` (نرمال‌سازی ی/ک، حذف فاصله/نیم‌فاصله و «بانک»، «شتاب» هیچ)، وگرنه حساب بانکی موقت `{id: -999, group: "bank", code: "12099", name: from, picture: "🏦"}`. تاریخ همان حد فرم. (`TransactionTemplate` در دامنه، `AddTransactionRules.templateParty/templateWallet/matchBank`، `AddTransactionViewModel.open(type, template)`، `HomeScreen.onShortcut`.) پیش از این، لمس کاشی فقط فرم خالی همان نوع را باز می‌کرد و میانبر بی‌نوع فرم «پرداخت» را؛ هر دو اصلاح شد.
  - از قبل: سه دکمهٔ ثبت ← فرم بومی (۵د)؛ «مشاهده همه» و زبانهٔ «تراکنش‌ها» ← فهرست بومی (۵ج).
- **وصل‌نشده (صفحهٔ مقصد هنوز Native نیست؛ لمس فقط `HomeAction` را به میزبان می‌دهد و کاری نمی‌کند):**
  - ردیف «حساب‌های بانکی» ← صورتحساب اختصاصی بانک (`A9` با `U(xt)`؛ WebView این‌جا فهرست تراکنش‌های فیلترشده را باز **نمی‌کند**، پس به فهرست بومی وصل نشد).
  - کارت/دکمهٔ «کارت اقساط و وام‌های بانکی» ← صفحهٔ وام‌ها (`onOpenLoans`).
  - کارت‌ها و «مشاهده سررسیدها» در «تراکنش‌های دوره‌ای» ← صفحهٔ دوره‌ای (`onOpenRecurring`).
  - «تنظیم میانبرها» ← مدیریت میانبرها (`P9`)؛ میانبر بی‌نوع ← پنجرهٔ انتخاب نوع (`P(we)`).
  - ردیف‌های «هزینه‌ها/درآمدهای امروز» و «آخرین تراکنش‌ها» ← ویرایش سند (`onEditTransaction`؛ فرم بومی فقط ثبت تازه دارد).
  - منوی «…» همهٔ ویجت‌ها (`fc`: «مدیریت» ← پنل مدیریت ویجت‌ها، «حذف» ← نوشتن `hesabno:homeWidgets`)؛ نوشتن در دادهٔ WebView ممنوع است و پنل مدیریت بومی نیست. دکمهٔ «…» در Native هنوز منوی بازشونده ندارد.
  - کارت‌های چک و پیام‌بانک، نوار «طلب و بدهی اشخاص» (صفحهٔ حساب‌ها)، جزئیات درآمد/هزینه/موجودی hero، تقویم تاریخ، اعلان‌ها، دکمهٔ تم (نوشتن `hesabno:theme`)، زبانه‌های «گزارش‌ها» و «بیشتر».
- **آزمون‌ها:** `AddTransactionRulesTest.shortcutTemplateFillsBothRowsLikeTheWebView` (نام دقیق، `_0` با ی/ک عربی و حساب غیرفعال، «شتاب»، دو بانک هم‌نام، حساب موقت ‎-999‎)، `AddTransactionViewModelTest.shortcutTemplatePrefillsTheForm` (نوع/مبلغ/شرح/دو حساب و ذخیرهٔ فقط Native)، `HomeFormatterTest.shortcutTilesMatchWebView` (قالب فقط برای میانبر نوع‌دار)، `HomeScreenScreenshotTest` (لمس کاشی قالب را می‌دهد، نه `HomeAction.Income`).

## مرحلهٔ ۵ه-۳الف: صفحه‌کلید مبلغ بومی در فرم ثبت سند

- **منبع رفتار:** اسکریپت `214-hesabno-numeric-keyboard` (پیش‌نویس، `appendDigits`، `removeDigit`، `setDraft`، `confirmAmount`، `hideKeyboard`، لمس بیرون با پرده، `__hesabnoCloseAmountKeyboard` برای Back)، شبکهٔ بازطراحی‌شدهٔ `225-hesabno-colorful-keypad` و CSS بستهٔ 235 (تیره و روشن). مرجع: اجرای واقعی فرم «پرداخت» در Chromium (۳۹۳×۸۷۳) و تایپ ۱۲۳۴۵۶۷، computed style هر دکمه در هر دو تم (`/tmp` dump `kptyped-dark`/`kptyped-light`).
- **قواعد:** فیلد مبلغ (و مبلغ کارمزد) فقط-خواندنی است و صفحه‌کلید سیستم هرگز باز نمی‌شود؛ مثل WebView صفحه‌کلید با باز شدن فرم خودکار برای «مبلغ» باز می‌شود (فوکوس اولیه). پیش‌نویس از ارقام فعلی فیلد شروع می‌شود و فقط در نمایشگر خود صفحه‌کلید عوض می‌شود: رقم/«۰۰»/«۰۰۰» (پیش‌نویس «0» جایگزین، صفرهای ابتدایی حذف، سقف ۱۵ رقم)، ⌫ یک رقم، C پاک؛ نمایش با جداکنندهٔ «٬» و ارقام فارسی («۰» برای خالی). فقط «تأیید» پیش‌نویس را یک‌بار در فیلد می‌نویسد و می‌بندد؛ ×، لمس پرده و Back پیش‌نویس را دور می‌ریزند. باز شدن انتخابگر حساب صفحه‌کلید را می‌بندد (در WebView لمس بیرون اول صفحه‌کلید را می‌بندد).
- **ظاهر:** پنل پایین با خط بالا، نمایشگر ۵۲dp (زمینهٔ `input` مقدار ۱۸۳×۱۶٫۸ با رنگ جدا، مثل WebView)، واحد پول زمردی، دکمهٔ × رز، شبکهٔ ۴ستونی ۴۸dp با فاصلهٔ ۶ به ترتیب چپ‌به‌راست ⌫ ۱ ۲ ۳ / C ۴ ۵ ۶ / ۰۰۰ ۷ ۸ ۹ / ۰۰ ۰ «تأیید» (دوستونه، گرادیان زمردی ۱۳۵ درجه). رنگ‌ها در `AmountKeypadPalette` (`Dark`/`Light`، قاعدهٔ `pg` روی `hesabno:theme`).
- **پیاده‌سازی:** `ui/feature/addtransaction/{AmountKeypadRules,AmountKeypadUiState,AmountKeypadPalette,AmountKeypadPanel}`؛ `AddTransactionViewModel.{openKeypad,keypadDigits,keypadBackspace,keypadClear,keypadConfirm,keypadClose}` و `AddTransactionUiState.{keypad,themeRaw}`؛ پیش‌نمایش debug: Back اول صفحه‌کلید را می‌بندد. هیچ نوشتن تازه‌ای نیست (حالت نوشتن مثل ۵د).
- **محدودیت‌ها:** سایه‌ها، حالت فشرده (`hkap-pressed`، ۱۳۰ms) و انیمیشن پرده رسم نمی‌شوند؛ ورودی صفحه‌کلید سخت‌افزاری (`handleKey`) پیاده نشده است. باز شدن خودکار صفحه‌کلید کارمزد پس از روشن کردن کلید کارمزد در مرجع بررسی نشد (Native خودکار باز نمی‌کند؛ لمس فیلد باز می‌کند).
- **آزمون‌ها:** `AmountKeypadRulesTest` (هم‌خوان با اجرای توابع 214 در Node)، `AddTransactionViewModelTest.amountKeypadCommitsTheDraftOnlyOnConfirm`، `AddTransactionScreenScreenshotTest.amountKeypadMatchesTheWebViewReference` (`add-keypad-dark.png`).

## مرحلهٔ ۵ه-۳ب: انتخابگر تقویمی تاریخ و حد سال مالی در فرم ثبت سند

- **منبع رفتار:** `Nk` (تاریخ در انتظار، «تأیید تاریخ»، «امروز»، سال‌ها) و `B0` ردیف تاریخ (`tx-date-input`: لمس ردیف تقویم را باز می‌کند، روز قبل بی‌حد، روز بعد تا `maxDate`) در `067-inline.js`، CSS انتخابگر در بستهٔ 235، Back در 237؛ حد تاریخ: `__hesabnoFiscalDateKey`، `Iq`، `H4`، `__hesabnoActiveFiscalEndDate` و `__hesabnoTransactionDateLimit`. مرجع ظاهری: Chromium ۳۹۳×۸۷۳ (۱۸ آذر ۱۴۰۵) برای روزها، روز در انتظار در ماه قبل، امروزِ در انتظار‌نبوده، فهرست سال‌ها، در هر دو تم.
- **حد تاریخ (بدون تغییر قاعده):** تاریخ اولیهٔ فرم و سقف «روز بعد» و تقویم = پایان سال مالی فعال اگر (با مقایسهٔ **رشته‌ای** کلید نرمال) پیش از امروز است، وگرنه امروز. سال فعال: شناسهٔ `hesabno:active_fiscal_year_id` با `===` (پس فقط شناسهٔ رشته‌ای) و باز، وگرنه اولین سال باز `active`، وگرنه اولین؛ سال بسته/`closed` بی‌حد؛ فهرست خالی مثل `H4` (پایان سال جاری). کلیدی مثل «1404/12/31» که روز واقعی ندارد به آخرین روز اسفند نگاشته می‌شود (مقایسهٔ رشته‌ای JS همهٔ روزها را مجاز می‌داند). `GetTransactionDateLimitUseCase` فقط می‌خواند (`vS` در WebView فهرست پیش‌فرض را ذخیره می‌کند؛ Native نه).
- **انتخابگر:** `JalaliDatePickerSheet` بازنویسی شد (جزئیات در `docs/native-date-picker-contract.md`): لمس روز فقط در انتظار؛ «تأیید تاریخ» برمی‌گرداند و می‌بندد؛ «امروز» بدون بستن؛ ×/Back بی‌تغییر؛ لمس پرده بی‌اثر (مثل `stopPropagation` در `Nk`). پیش‌نمایش debug (کارت «انتخابگر تاریخ تکی») همان رفتار تازه را دارد.
- **فرم:** `AddTransactionViewModel.{openDatePicker,closeDatePicker,setDate}`، `DatePickerUiState`، `AddTransactionUiState.datePicker`؛ باز شدن تقویم صفحه‌کلید مبلغ را می‌بندد.
- **انحراف/محدودیت‌ها:** (۱) پیام خطای «تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (…) باشد.» پیاده نشد چون فرم بومی فقط ثبت تازه دارد و تاریخ از راه UI از حد نمی‌گذرد (در WebView برای ویرایش سند قدیمی لازم است). (۲) سایه‌ها، انیمیشن ورود/خروج و حالت hover رسم نمی‌شوند. (۳) در تم روشن WebView روز بیرون بازه با `opacity` ۱ و رنگ عادی (فقط بی‌زمینه) دیده می‌شود (اثر CSS 235)؛ Native همین را بازتولید کرد. (۴) ارقام عربی-هندی در `endDate` مثل `St` لاتین نمی‌شوند (فقط فارسی).
- **آزمون‌ها:** `TransactionDateLimitRulesTest` (کلید، `Iq`، شناسهٔ عددی، سال بسته، `H4`، روز ناموجود، use case بدون نوشتن)، `AddTransactionViewModelTest.fiscalLimitBoundsTheDateAndThePickerConfirmsIt`، `JalaliDatePickerSheetScreenshotTest` (در انتظار/تأیید/امروز/سال‌ها/×، تیره و روشن)؛ `JalaliDatePickerRulesTest` دست‌نخورده.

## مرحلهٔ ۵ه-۳ج: تم روشن فرم ثبت سند (و هم‌ترازی بخش کارمزد)

- **منبع:** جفت computed style تیره/روشن همان DOM فرم «پرداخت» WebView (Chromium ۳۹۳×۸۷۳؛ خالی، با کارمزد روشن، پس از «ثبت» با خطا) و رنگ پُر/لهجهٔ «دریافت» و «انتقال» در هر دو تم؛ قاعدهٔ `pg` روی `hesabno:theme` و اسکریپت 901.
- **پیاده‌سازی:** `AddTransactionPalette` (`Dark` = همان رنگ‌های ۵د، `Light`) و `LocalAddTransactionPalette`؛ `AddTransactionColors` اکنون پالت فعلی را برمی‌گرداند و `AddTransactionScreen` آن را از `AddTransactionUiState.themeRaw` فراهم می‌کند (`AddTransactionViewModel` مقدار خام `hesabno:theme` را از `stored_values` می‌خواند). چون یک رنگ تیره در روشن بسته به نقش رنگ‌های متفاوت می‌گیرد، نقش‌ها جدا شدند (مثلاً زمینهٔ مبلغ `#F8FAFB` و دکمهٔ حساب `#EEF3F6`، تاریخ `#EEF3F6` و پیوست `#E6EDF1`). وزن‌های روشن مثل WebView: برچسب زبانهٔ فعال و دکمهٔ ثبت ۵۰۰ (به‌جای ۹۰۰)، برچسب‌های کم‌رنگ ۵۰۰، زیرعنوان و placeholder ۵۰۰. صفحه‌کلید مبلغ (۵ه-۳الف) و تقویم (۵ه-۳ب) هم پالت روشن خود را دارند.
- **اصلاح‌های سمت Native (هر دو تم، هم‌خوان با WebView):** (۱) متن و آیکون زبانهٔ فعال و دکمهٔ ثبت «دریافت» در تم تیره `stone-950` (`#0C0A09`) است نه سفید. (۲) بخش «مبلغ کارمزد» پس از روشن کردن کلید مثل WebView شد: خط جداکنندهٔ بالا، برچسب «مبلغ کارمزد (ریال/تومان)» ۱۱px و فیلد تمام‌عرض ۳۳dp (قبلاً ردیف تقریبی «مبلغ کارمزد [فیلد] ریال» که در ۵د ثبت نشده بود)؛ فاصلهٔ بخش‌ها ۱۱٫۲۵. (۳) دایرهٔ کلید روشن حاشیه ندارد. (۴) روشن کردن کارمزد مثل WebView صفحه‌کلید مبلغ را برای «مبلغ کارمزد» باز می‌کند.
- **محدودیت‌ها:** فهرست خطای Native (بالای دکمهٔ ثبت) معادل WebView ندارد (WebView خطا را زیر هر فیلد می‌نویسد، روشن `#B42318`)؛ رنگ‌های روشن آن از همان رنگ متن خطا ساخته شد. آیکون‌های گیرهٔ «تصویر فیش / سند پیوست» و «گزینه‌ها و امکانات بیشتر» (زمردی) در Native نیستند (از ۵د). رنگ placeholder شرح در روشن اندازه‌گیری نشد (`#8796A3` مثل فلش ردیف حساب). سایه‌ها رسم نمی‌شوند. تم روشن انتخابگر درختی حساب در ۵ه-۳د افزوده شد.
- **آزمون‌ها:** `AddTransactionPaletteTest`، `AddTransactionScreenScreenshotTest.expenseFormLightMatchesTheWebViewReference` (`add-expense-light.png`)، افزودهٔ `AddTransactionViewModelTest` (کارمزد ← صفحه‌کلید).

## مرحلهٔ ۵ه-۳د: تم روشن انتخابگر درختی حساب

- **منبع:** جفت computed style تیره/روشن همان DOM `Mr` در WebView (Chromium ۳۹۳×۸۷۳، سرفصل‌های پیش‌فرض، `hesabno:theme = "light"` و اسکریپت 901) در نُه حالت: «پرداخت به:» باز، پس از سنجاق کردن، با زیرمجموعهٔ انتخاب‌شده، جست‌وجوی «نان»، جست‌وجوی بی‌نتیجه، «اشخاص» (خالی)، «دارایی‌ها» (فهرست ساده)، «از حساب:» بانک‌ها (خالی) و صندوق‌ها. حالت‌هایی که در دادهٔ پیش‌فرض نیستند (جعبهٔ «این سرگروه هنوز حساب تفصیلی ندارد» و دکمهٔ «+ ایجاد اولین حساب تفصیلی»، «(فاقد حساب تفصیلی)»، نام سرگروه انتخاب‌شده، حاشیهٔ لوگوی بانک `Pa`) با همان کلاس‌ها در عنصر آزمایشی داخل همان انتخابگر و در هر دو تم اندازه‌گیری شدند.
- **پیاده‌سازی:** `AccountPickerPalette` (`Dark`/`Light`، `forTheme` با قاعدهٔ `pg`)؛ `AccountPickerColors` اکنون پالت فعلی را از `LocalAccountPickerPalette` می‌خواند و `AccountPickerSheet` پارامتر `palette` (پیش‌فرض تیره) دارد که `AddTransactionScreen` از `AddTransactionUiState.themeRaw` می‌دهد. نقش‌ها جدا شدند چون یک رنگ تیره در روشن چند رنگ می‌گیرد: مثلاً `Muted` تیره (`#94A3B8`) در روشن آیکون‌ها `#475569`، برچسب زبانه `#3F4C60` و شمارنده `#445266`؛ `Faint` تیره (`#64748B`) فلش ردیف `#8796A3` ولی متن خالی/شرح `#455060`. هیچ `copy(alpha)` در انتخابگر نمانده است (شفافیت‌های تیره همان مقدار قبلی‌اند و در روشن رنگ مات WebView).
- **تفاوت‌های روشنِ بازتولیدشده:** زبانهٔ فعال `#2B8A73` با متن/آیکون سفید و زبانهٔ غیرفعال `#E1E8ED`؛ نوار شمارنده `#F1F5F9` با متن `#445266` و وزن ۵۰۰؛ جست‌وجو `#F8FAFB` با حاشیهٔ `#C3D1DB`؛ کارت فهرست ساده `#D5E0E6`؛ جعبهٔ تصویر `#E2E8F0`؛ زیرمجموعهٔ انتخاب‌شده با حاشیهٔ سبز `#9BCFBA` و نام `#065337`؛ تراشهٔ سنجاق انتخاب‌شده `#E3F1EB`/`#9BCFBA`/`#14574A`؛ دکمه‌های «افزودن …» و برچسب زبانه وزن ۵۰۰ (به‌جای ۷۰۰)؛ متن جعبهٔ سرگروه خالی وزن ۵۰۰؛ «(فاقد حساب تفصیلی)» `#57481D`.
- **اصلاح‌های سمت Native در تم تیره (هم‌خوان با اندازه‌گیری WebView):** (۱) حاشیهٔ تراشهٔ سنجاق انتخاب‌نشده `#39414D` است نه `#46515F` (در ۵ه-۱ تخمینی بود). (۲) حاشیهٔ جعبهٔ «این سرگروه هنوز حساب تفصیلی ندارد» `#46515F` است نه `#39414D`. (۳) حاشیهٔ لوگوی بانک `Pa` در انتخابگر را CSS اپ به `#39414D` می‌برد (نه `stone-200/20`).
- **محدودیت‌ها:** رنگ placeholder «جستجو» در روشن اندازه‌گیری نشد (شبه‌عنصر؛ `#8796A3`). نام انتخاب‌شده در فهرست ساده در روشن اندازه‌گیری نشد و مثل زیرمجموعه `#065337` گرفته شد (901 بسته به زمینه کمی متفاوت تیره می‌کند؛ سرگروه انتخاب‌شده `#055D39`). رنگ نام بانک‌ها با لوگو در روشن روی دادهٔ واقعی دیده نشد (دادهٔ پیش‌فرض بانک ندارد). سایه‌ها مثل قبل رسم نمی‌شوند. رفتار و قواعد انتخابگر تغییری نکرد.
- **آزمون‌ها:** `AccountPickerPaletteTest` (قاعدهٔ `pg`، ثابت ماندن رنگ‌های تیره و شفافیت‌ها، سه اصلاح تیره، رنگ‌ها و وزن‌های روشن)، `AccountPickerScreenshotTest.treePickerLightMatchesTheWebViewReference` (`add-picker-light.png` در artifact `native-screenshots`، زمینهٔ `#EEF3F6`، رفتار زبانه/سرگروه/انتخاب).

## مرحلهٔ ۵f: صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (`I9`)

### ۵f-1: قواعد دامنه و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `I9` در `067-inline.js` (زبانهٔ `accounts` که از «بیشتر» ← «سرفصل حساب‌ها» باز می‌شود؛ نوار پایین WebView در این صفحه نیست)، اسکریپت 099 («N زیرمجموعه» ← «تفصیلی N») و 182 (پنهان کردن کد حساب‌های دارای `parentId`). مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳، تیره) با سرفصل‌های پیش‌فرض و ویرایش‌های آزمون (سنجاق، غیرفعال، کلید `parentId` حذف‌شده، دو شخص، سرگروه بی‌زیرمجموعه) در ۱۸ نما: هر هشت گروه، باز کردن سرگروه، جست‌وجوهای «نان»، فاصله، «5010»، «غذ»، «خودرو» و «sa»؛ متن دیدنی هر کارت در `app/src/test/resources/accounts/accounts-page-reference.json`.
- **تصمیم:** این صفحه در WebView **مانده ندارد**؛ طبق قانون «بدون تغییر ظاهر» مانده افزوده نشد.
- **قواعد (بدون تغییر):** `T` = همهٔ حساب‌های گروه، **فعال و غیرفعال** (غیرفعال با `opacity` ۰٫۴) و شمارنده = `T.length`. زبانه‌ها همیشه هر هشت گروه `sl`، گروه اولیه «هزینه‌ها»؛ تعویض زبانه جست‌وجو و سرگروه باز را پاک می‌کند. هزینه/درآمد درختی: سرگروه فقط `parentId === null` صریح، «تفصیلی N» = همهٔ زیرمجموعه‌ها (غیرفعال هم)؛ سرگروه فقط با لمس باز می‌شود و همیشه حداکثر یکی باز است (جست‌وجو باز نمی‌کند). فیلتر سرگروه فقط با `trim()` ناخالی (نام lowercase، کد، یا یکی از زیرمجموعه‌ها)؛ زیرمجموعه‌های سرگروه باز و فهرست ساده با متن خام (`!g || …`؛ پس فقط-فاصله آن‌ها را خالی می‌کند) و فهرست ساده روی `description` جست‌وجو نمی‌کند. سنجاق‌شده‌ها (`re`): `pinned` هم‌گروه، غیرفعال هم، در درختی هر غیر سرگروه صریح (کلید ناموجود هم)، مستقل از جست‌وجو. سطر «کد X» فقط برای سرفصل بی‌والد دیده می‌شود (182 بقیه را پنهان می‌کند؛ در سرگروه فقط وقتی زیرمجموعه ندارد) — با انتخابگر ۵ه-۱ که کد را هیچ‌جا نشان نمی‌دهد فرق دارد چون این‌جا رفتار WebView ثابت و قطعی اندازه‌گیری شد.
- **پیاده‌سازی:** `domain/model/AccountsPageView`، `AccountsPageParent` و `domain/usecase/accounts/AccountsPageRules` (خالص، فقط-خواندنی). داده از همان `GetPickerAccountsUseCase` (۵ه-۱) خوانده می‌شود.
- **اصلاح سمت Native (ثبت‌شده):** WebView پس از تعویض زبانه شمارندهٔ «N سرفصل/حساب» را کهنه نگه می‌دارد (اسکریپت 238، مثل انتخابگر)؛ Native تعداد واقعی همان گروه را نشان می‌دهد. WebView حساب بانکی آزمایشی بی‌سابقه را هنگام شروع حذف کرد، پس کارت بانک با لوگو روی دادهٔ واقعی اندازه‌گیری نشد.
- **آزمون‌ها:** `AccountsPageRulesTest` (برابری با ۱۸ نمای مرجع: زبانه‌ها، شمارنده، سنجاق‌شده‌ها، سطرهای هر کارت، کم‌رنگی، باز بودن، «سیستمی»/منو، متن دکمه‌های افزودن).

### ۵f-2/۳: رابط Compose صفحه (تیره و روشن)

- **منبع:** همان `I9` و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵f-1) در نماهای «هزینه‌ها» بسته و باز، سرگروه با منوی ⋮ باز، زیرمجموعهٔ سنجاق‌شده با منوی باز، زیرمجموعهٔ غیرفعال، جست‌وجوی «نان»، «دارایی‌ها» (فهرست ساده با «کد X»، غیرفعال، منو)، «بانک‌ها» (خالی) و «اشخاص»؛ روشن با `hesabno:theme = "light"` و اسکریپت 901.
- **پیاده‌سازی:** `ui/feature/accounts/`: `AccountsScreen` (سربرگ با دکمهٔ برگشت، کارت چسبان زبانه‌ها و جست‌وجو با `stickyHeader`، سنجاق‌شده‌ها با «N / ۱۵»، «N سرفصل/حساب»، کارت سرگروه بازشونده با زیرمجموعه‌ها و «افزودن تفضیلی به «X» +»، فهرست ساده، «سیستمی»، منوی ⋮ با «ویرایش»، «غیرفعال‌سازی/فعال‌سازی» (`K.active`) و «حذف»، دکمه‌های «افزودن …»)، `AccountsViewModel` (فقط-خواندنی: همان `GetPickerAccountsUseCase` ۵ه-۱ + `hesabno:theme` از `stored_values`؛ `open`، `selectTab`، `search`، `toggle`، `toggleMenu`، `closeMenu`)، `AccountsFormatter` (نگاشت خالص `AccountsPageView` به متن‌ها)، `AccountsUiState`، `AccountRowUi`، `AccountsParentUi`، `AccountsPalette` (`Dark`/`Light`، قاعدهٔ `pg`) و `AccountsColors`. آیکون‌های تازهٔ lucide: `EllipsisVertical`، `Pencil`، `Power`، `Trash2`. هیچ کار دیتابیس یا Dispatcher در لایهٔ ui نیست.
- **پیش‌نمایش debug:** `SCREEN_ACCOUNTS`؛ نوار «طلب و بدهی اشخاص» خانه (`HomeAction.Accounts`) مثل WebView این صفحه را باز می‌کند. Back (و دکمهٔ برگشت) اول منوی ⋮ باز را می‌بندد و بعد به خانه برمی‌گردد (صفحهٔ «بیشتر» هنوز بومی نیست). مثل WebView نوار پایین در این صفحه نیست.
- **انحراف‌ها و محدودیت‌ها:**
  1. **موقت و فقط پیش‌نمایش debug:** زبانهٔ «بیشتر» نوار پایین خانه (`HomeAction.TabMore`) مستقیم «سرفصل حساب‌ها» را باز می‌کند (در WebView: «بیشتر» ← «سرفصل حساب‌ها») تا صفحهٔ «بیشتر» بومی شود.
  2. **فقط ظاهر، هیچ نوشتنی:** دکمه‌های سنجاق/برداشتن سنجاق، گزینه‌های منوی ⋮ (ویرایش/غیرفعال‌سازی/حذف؛ لمس فقط منو را می‌بندد) و همهٔ «افزودن …» کاری نمی‌کنند (WebView این‌ها را در `accounts_v5` می‌نویسد). منو بیرون از اندازهٔ ردیف رسم می‌شود؛ لمس واقعی روی بخشی از منو که بیرون از ردیف است ممکن است به کارت زیرین برسد (چون گزینه‌ها هنوز کاری نمی‌کنند، اثرش فقط بسته شدن منو یا باز/بسته شدن سرگروه است).
  3. **شمارنده:** Native تعداد زندهٔ همان گروه را نشان می‌دهد؛ WebView پس از تعویض زبانه شمارندهٔ کهنه را نگه می‌دارد (اسکریپت 238؛ مثلاً «دارایی‌ها» هم «۹۳ سرفصل/حساب»).
  4. **رنگ‌های تخمینی (اندازه‌گیری‌نشده):** کارت بانک با لوگو (WebView حساب بانکی آزمایشی را هنگام شروع حذف کرد؛ لوگو مثل انتخابگر ۵ه-۱ با حاشیهٔ `BankLogoBorder`)، رنگ شرح حساب (`Description`، از انتخابگر ۵ه-۳د) و placeholder «جستجو» در تم روشن (`#8796A3`، شبه‌عنصر).
  5. سایه‌ها، انیمیشن چرخش فلش و ورود/خروج منو رسم نمی‌شوند؛ جعبهٔ چسبان `backdrop-blur` ندارد (زمینهٔ مات همان رنگ).
  6. **بدون مانده:** مثل WebView این صفحه مانده نشان نمی‌دهد.
- **آزمون‌ها:** `AccountsViewModelTest` (نمای اولیه «هزینه‌ها» با «۹۳ سرفصل/حساب»، «۲ / ۱۵»، «تفصیلی N»، «کد 520» سرگروه بی‌فرزند، کم‌رنگی، باز کردن «اغذیه»، منوی ⋮ باز/بسته، جست‌وجوی «نان»، زبانهٔ «دارایی‌ها» و «اشخاص» با «کد X» و شرح، `open` دوباره، تم؛ هیچ نوشتن در حساب‌ها یا `stored_values`)، `AccountsScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `accounts-expense-dark.png`، `accounts-expense-light.png`، `accounts-asset-dark.png`، `accounts-asset-light.png` در artifact `native-screenshots`؛ زمینهٔ `main`، «فعال‌سازی» برای حساب غیرفعال، رفتار زبانه/منو/سرگروه).

## مرحلهٔ ۵g: صفحهٔ فقط-خواندنی «بیشتر و امکانات»

### ۵g-1: قواعد دامنه و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `jq` و ردیف `Wr` در `067-inline.js` (زبانهٔ `more`)، همراه با اسکریپت‌های 077 (کارت «پروژه‌ها و اعضای خانواده» پس از «دوره‌ای و میانبرهای سریع»)، 078 (چهار سرتیتر «مدیریت مالی»، «ابزارهای کاربردی»، «تنظیمات»، «دوره مالی و پشتیبان‌گیری» و ترتیب گزینه‌ها؛ حذف «دانلود فایل HTML مستقل نرم‌افزار»؛ «همراه: ۰۹۱۲۳۴۵۶۷۸۹» ← «پروفایل شخصی»؛ «آخرین پشتیبان: …» از `hesabno:last_backup_date`)، 147 (پنهان کردن نشان‌های گزینه‌ها)، 200 (نمایش «ویرایش» و جایگزینی «‹» کارت 077 با فلش SVG) و 212 (حذف زیرعنوان «تنظیمات پایه، تسهیلات بانکی، …»). مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳) با هشت پروفایل/مقدار پشتیبان (بی‌پروفایل، همراه + تاریخ پشتیبان، کسب‌وکار با نام خالی، همراه نمونهٔ «۰۹۱۲۳۴۵۶۷۸۹» با و بی‌فاصله، حساب شخصی با نام کسب‌وکار و نام فقط-فاصله، null صریح، کسب‌وکار بی‌نام و بی‌همراه)؛ خروجی در `app/src/test/resources/more/more-page-reference.json`.
- **قواعد (بدون تغییر):** پروفایل = `{...Lj, ...ذخیره‌شده}` و همهٔ فیلدهای کارت با `||` خوانده می‌شوند (null و رشتهٔ خالی = پیش‌فرض): نام `fullName || "کاربر"` (نام فقط-فاصله همان فاصله است)؛ زیرنویس = نام کسب‌وکار اگر `accountType === "business"` و ناخالی، وگرنه «همراه: {mobile}» اگر ناخالی، وگرنه «سیستم جامع حسابداری شخصی و کسب‌وکار»؛ سپس اگر متن (با جمع کردن فاصله‌های JS و trim) دقیقاً «همراه: ۰۹۱۲۳۴۵۶۷۸۹» باشد «پروفایل شخصی»؛ شکلک `avatarEmoji || "👤"`؛ رنگ آواتار یکی از emerald/violet/sky/amber/rose/indigo وگرنه emerald. زیرنویس «پشتیبان‌گیری و بازیابی داده‌ها» با `hesabno:last_backup_date` ناخالی «آخرین پشتیبان: {مقدار خام}». نسخه = `getAppVersionName()` trim‌شده یا «1.0.2» (ارقام فارسی در نمایش، `te`).
- **پیاده‌سازی:** `domain/model/{MoreProfileCard,MorePageItem,MorePageSection,MorePageView}`، `domain/usecase/more/MorePageRules` (خالص) و `GetMorePageUseCase` (فقط-خواندنی: `UserProfileRepository` + `stored_values`؛ برخلاف `m9` در WebView که `joinDate` پیش‌فرض را می‌نویسد، Native چیزی نمی‌نویسد)؛ `AppContainer.getMorePage`. هر گزینه شناسهٔ پایدار دارد (`accounts`، `checks`، `loans`، `budgeting`، `payambank`، `recurring`، `projects`، `baseSettings`، `permissions`، `fiscalYear`، `exportedFiles`، `backup`).
- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** فیلد پروفایل غیررشته‌ای (مثلاً `mobile` عددی) در Native به `extraJson` می‌رود و پیش‌فرض گرفته می‌شود، در حالی که JS آن را با `||` truthy می‌بیند؛ `avatarColor` با نام خاصیت‌های `Object.prototype` (مثل `constructor`) در JS کلاس نامعتبر می‌سازد و در Native زمردی است.
- **آزمون‌ها:** `MorePageRulesTest` (هشت نمای مرجع: نام، زیرنویس، شکلک، رنگ گرادیان، سرتیترها/عنوان/زیرنویس هر گزینه، نسخه؛ ترتیب شناسه‌ها؛ حالت‌های لبهٔ 078 و نسخه؛ use case بدون هیچ نوشتن).

### ۵g-2: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `jq` و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، پروفایل پیش‌فرض)؛ روشن با `hesabno:theme = "light"`، CSS 051 (در روشن فهرست کارت دربرگیرنده ندارد و هر گزینه کارت جدا با margin ۴ است؛ در تیره کارت `#202833` با حاشیهٔ `#46515F` و margin ۳) و اسکریپت 901. عکس‌ها و dumpها در `work/ref-5g` (`more-{dark,light}{,-full}.png/.json/.txt`، `NOTES-5g.md`).
- **پیاده‌سازی:** `ui/feature/more/`: `MoreScreen` (عنوان ۱۸٫۷۵/۹۰۰، کارت پروفایل ۷۷dp با گرادیان افقی شفاف ← `#292524` در تیره و سفید با حاشیهٔ `#C8D5DE` در روشن، آواتار ۴۵dp با گرادیان `to-tr` جدول `ee`، نام/زیرنویس و «ویرایش» با `PenLine`؛ چهار سرتیتر ۱۰/۹۰۰ با margin ۱۶/۴/۷؛ گزینه‌های ۶۷dp با جعبهٔ آیکون ۳۸٫۷۵dp و فلش؛ کارت 077 با جعبهٔ شکلک 👥 زمردی و ارتفاع ۷۵٫۳؛ خط نسخه «My Money · نسخه ۱.۰.۲» با ارقام جدا (`font-mono`، isolate)؛ نوار پایین مشترک با زبانهٔ «بیشتر» فعال)، `MoreViewModel` (فقط-خواندنی: `GetMorePageUseCase` + `hesabno:theme`؛ نسخه از میزبان)، `MoreFormatter` (آیکون هر گزینه، ارقام فارسی نسخه)، `MoreUiState`، `MoreSectionUi`، `MoreItemUi`، `MorePalette` (`Dark`/`Light`، قاعدهٔ `pg`). آیکون‌های تازهٔ lucide از DOM همان صفحه: `PenLine`، `FolderTree`، `MessageSquareText`، `Repeat2`، `ShieldCheck`، `CalendarRange`، `FolderArchive`، `DatabaseBackup`.
- **پیش‌نمایش debug:** `SCREEN_MORE`؛ زبانهٔ «بیشتر» نوار پایین خانه (و از این مرحله فهرست تراکنش‌ها) صفحهٔ بومی «بیشتر» را باز می‌کند و **میان‌بر موقت ۵f (زبانهٔ «بیشتر» ← «سرفصل حساب‌ها») حذف شد**. در «بیشتر»، «سرفصل حساب‌ها» صفحهٔ بومی ۵f را باز می‌کند و Back/دکمهٔ برگشت آن به «بیشتر» برمی‌گردد (مثل WebView)؛ از نوار «طلب و بدهی اشخاص» خانه همچنان به خانه. «خانه» و «تراکنش‌ها» در نوار پایین «بیشتر» کار می‌کنند؛ Back در «بیشتر» به خانه. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (مقصد هنوز Native نیست؛ لمس فقط شناسه را به میزبان می‌دهد و کاری نمی‌کند):** کارت پروفایل («ویرایش» ← `onOpenProfile`)، «چک‌ها و اسناد صیادی»، «وام و خریدهای اقساطی»، «بودجه‌بندی هوشمند»، «پیامبانک»، «دوره‌ای و میانبرهای سریع»، «پروژه‌ها و اعضای خانواده» (صفحهٔ اسکریپت 077)، «تنظیمات پایه»، «مدیریت دسترسی‌ها» (پنجرهٔ `oq`)، «سال مالی و دوره‌های مالی»، «فایل‌های خروجی و گزارش‌ها» (`yq`)، «پشتیبان‌گیری و بازیابی داده‌ها» (`vq`)، و زبانهٔ «گزارش‌ها» نوار پایین.
- **تم:** صفحهٔ «بیشتر» WebView دکمهٔ تم ندارد؛ تم فقط از `hesabno:theme` خوانده می‌شود و هیچ چیز نوشته نمی‌شود.
- **انحراف‌ها و محدودیت‌ها:** (۱) سایه‌ها (کارت پروفایل، آواتار، گزینه‌های روشن `0 1px 3px rgba(74,99,115,.1)`)، حالت hover/active و انیمیشن ورود رسم نمی‌شوند. (۲) شکلک‌ها (👤، 👥، شکلک سفارشی آواتار) در Chromium بی‌قلم مرجع رسم نشدند؛ اندازه و جای جعبه‌ها از DOM است ولی پهنای جعبهٔ 👥 در Native به پهنای واقعی شکلک بستگی دارد (WebView روی گوشی هم همین‌طور). (۳) قلم `font-mono` ارقام نسخه در Native همان وزیرمتن است (مثل بقیهٔ صفحه‌ها پس از 238). (۴) پهنای ریشهٔ WebView در Chromium ۳۸۸ است (نوار اسکرول)؛ Native مثل بقیهٔ صفحه‌ها تمام‌عرض ۳۹۳ با حاشیهٔ ۱۵ است. (۵) رنگ گرادیان آواتار برای sky/amber/indigo فقط در مرجع ۵g-1 (تیره) اندازه‌گیری شد؛ در روشن همان کلاس‌ها بی‌تغییرند. (۶) برچسب‌های نوار پایین روشن همان رنگ‌های نوار خانه‌اند (مثل ۵ج؛ WebView «بیشتر» فعال را با اثر 901 `#3F4B5C` نشان می‌دهد).
- **آزمون‌ها:** `MoreViewModelTest` (پروفایل، زیرنویس، شکلک/رنگ، گروه‌ها، آیکون‌ها، «آخرین پشتیبان»، نسخهٔ فارسی، تم، refresh؛ هیچ نوشتن در پروفایل یا `stored_values`)، `MoreScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `more-dark.png`، `more-light.png` در artifact `native-screenshots`؛ زمینهٔ `main` و کارت تیره، نبود کارت در روشن، لمس «سرفصل حساب‌ها»/«چک‌ها…»/پروفایل/«تراکنش‌ها»/«خانه»).

## مرحلهٔ ۵h: صفحهٔ فقط-خواندنی «گزارش‌ها» (حالت «ساده»، `rq`)

### ۵h-1: قواعد دامنه (محاسبهٔ گزارش و انتخاب دوره) و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `rq` (گزارش سادهٔ زبانهٔ «گزارش‌ها») و پوستهٔ `aq` (پیش‌فرض `hesabno:reportsMode` = «simple») در `067-inline.js`، همراه با `Cs`، `k0/ch/nN`، `nq`، `Vx`، `us/rn/ns/K0/te/St`. اسکریپت‌های 121/122/159/162/186/191 روی این صفحه محاسبه‌ای تغییر نمی‌دهند (159 فقط ویجت خانه، 162/186 فقط گزارش پیشرفته، 191 فقط دایره‌ای خانه)؛ 105 فقط برچسب تاریخ کامل محور نمودار روزانه/دلخواه را بازنویسی می‌کند (لایهٔ ظاهر، ۵h-2). مرجع: اجرای واقعی صفحه در Chromium (۳۹۳×۸۷۳، امروز ۱۹ آذر ۱۴۰۵) با ۳۳ سند در اسفند ۱۴۰۴ تا دی ۱۴۰۵ (کارمزد، انتقال با کارمزد، سند مرکب هزینه با ردیف شخص و مرکب درآمد، برگشتی، رسید برگشت وجه، چک `bounced` و `returned` با کارمزد، دستهٔ شخص در درآمد، دستهٔ درآمدی در هزینه، دستهٔ ناموجود، هزینهٔ بی‌دسته با `destinationAccount`) در ۱۹ نما (ماهانه/هفتگی/سالانه/روزانه/دلخواه × هزینه/درآمد × «مقایسه»/«روزانه|ماهانه» × فهرست/دایره‌ای، مرز سال و هفتهٔ آغاز سال)؛ خروجی، سرفصل‌ها و اسنادِ ذخیره‌شده پس از راه‌اندازی WebView در `app/src/test/resources/reports/simple-reports-reference.json`.
- **قواعد (بدون تغییر):** جمع هر بازه = `Cs(t, accounts)` روی اسنادی که `St(date || "").replace(/-/g, "/")` آن‌ها با مقایسهٔ **رشته‌ای** در بازه است؛ مقدار زبانه `ie`، دورهٔ قبل `J`، بعد `R`، اختلاف `Y = ie − J` (آیکون ↘ زمردی/↗ کهربایی/⇄ و رنگ مقدار: هزینه `Y ≤ 0` زمردی وگرنه کهربایی، درآمد `Y ≥ 0` زمردی وگرنه رز)؛ سهم هزینه/درآمد `le/(Ae+le)` و `Ae/(Ae+le)` (جمع ≤ ۰ ⇒ ۵۰/۵۰)؛ ستون‌های روزانه فقط مبلغ مثبت هر روز، ولی سالانه جمع **همهٔ** مبالغ هر ماه (منفی/صفر هم)؛ دلخواه/روزانه فقط روزهای دارای مبلغ با مرتب‌سازی رشته‌ای؛ میانگین `Math.round(ie / (سالانه ? ۱۲ : تعداد ستون‌ها || ۱))`؛ تفکیک `ze` (سند مرکب: ردیف‌های هم‌گروه زبانه با علامت برگشتی، کارمزد به `feeAccount || «کارمزد بانکی»`، باقی‌مانده به دسته یا «سایر هزینه‌ها/درآمدها»؛ سند ساده: کارمزد جدا و اصل به `category || destinationAccount` در هزینه و `category || account` در درآمد؛ حذف جمع صفر؛ مخرج درصد `جمع ردیف‌ها || ie || ۱`؛ مرتب‌سازی پایدار بر قدرمطلق نزولی)؛ رنگ/آیکون `nq` (کلیدواژه‌ها، وگرنه هش نام خام با عدد JS — نه int32 — روی `I4`؛ چون `rq` آرگومان دوم را `c === "expense"` می‌دهد، آیکون پیش‌فرض هزینه `trending-up` و درآمد `tag` است)؛ درصد `Vx` (`toFixed(1)`)؛ هندسه: ستون مقایسه `max(J/_e·82, 8)`، `max(ie/_e·82, 12)`، `max(R/_e·82, 8)` با `_e = max(ie, J, R, 1)`، ستون روزانه `max(a/max·68, 7)` یا نقطه، پهنای ردیف `max(درصد, 2)`، برش‌های دایره‌ای (مرکز ۸۰، شعاع ۷۰، تنها ردیف = دایرهٔ کامل).
- **انتخاب دوره:** وضعیت اولیه از هشت کلید `hesabno:simpleReports_*` با همان اعتبارسنجی (`parseInt`، سال ۱۳۰۰ تا ۱۵۰۰ انحصاری، ماه ۱..۱۲، تاریخ جاری دارای «/»، بازهٔ دلخواه JSON با `start`/`end` ناخالی) و پیش‌فرض‌ها (ماهانه، ماه جاری تهران، هزینه، مقایسه، فهرست)؛ اثر «روزانه + نمودار روزانه ⇒ مقایسه». برچسب‌ها و بازه‌ها: ماه («آذر ۱۴۰۵»، ماه قبل/دو قبل/بعد با مرز سال)، هفته از شنبه (`K0`) با برچسب «۹/۱۴ تا ۹/۲۰»، سال (`1405/01/01..1405/12/29|30`)، روز («۱۶ آذر ۱۴۰۵»، همسایه‌ها «۱۵ آذر»)، دلخواه («۰۸/۱۵ تا ۰۹/۱۰»، بی‌همسایه). «دوره قبل/بعد» مثل `H`/`ke`.
- **پیاده‌سازی:** `domain/model/{ReportPeriodType,ReportSide,ReportChartMode,ReportBreakdownView,ReportDateRange,SimpleReportSettings,ReportPeriod,ReportTotals,ReportDayAmount,ReportCategoryMeta,ReportCategory,ReportDonutSlice,SimpleReport}` و `domain/usecase/reports/{ReportCalendar,ReportPeriodRules,ReportCategoryMetaRules,SimpleReportRules,GetSimpleReportUseCase}`؛ `AppContainer.getSimpleReport`. `Cs` همان `TransactionSplitter` مرحلهٔ ۴ است با جست‌وجوی سند اصلی خاموش (`rq` آرگومان سوم را نمی‌دهد). داده: فقط **یک** `getBetweenDates` از ابتدای دورهٔ قبل تا انتهای دورهٔ بعد (هرگز کل اسناد)؛ use case هیچ چیز نمی‌نویسد (WebView هر تغییر وضعیت را با `__safeSet` ذخیره می‌کند؛ Native نه).
- **ناسازگاری‌های حسابداری WebView (فقط ثبت، بدون اصلاح):** (۱) **چک برگشتی:** `Cs` هسته (و این صفحه) اصل سند با چک `debtCanceled` یا وضعیت برگشتی (`returned`، `refunded`، … یا متن «برگشت/مسترد») را حذف و فقط کارمزد را حساب می‌کند، ولی `totalsFor` اسکریپت 159 (نمودار افقی خانه) فقط `bounced` را حذف می‌کند؛ پس سند «قبض برق» ۲٬۰۰۰٬۰۰۰ با چک `returned` در گزارش‌ها فقط ۱۰٬۰۰۰ کارمزد است ولی در نمودار خانه ۲٬۰۰۰٬۰۰۰ هزینه. (۲) **رسید برگشت وجه:** `rq` تابع `Cs` را بدون فهرست اسناد صدا می‌زند، پس رسید بی‌`refundCategoryGroup` همیشه هزینه را کم می‌کند حتی اگر سند اصلی دستهٔ درآمدی داشته باشد؛ جمع‌های ماه خانه (`GetPeriodTotalsUseCase`) سند اصلی را پیدا می‌کنند و ممکن است درآمد را افزایش دهند. (۳) درصد ردیف‌ها با جمع منفی (مثلاً فقط «اصلاح حقوق» در روز) «%۱۰۰.۰» با مبلغ منفی است و نمودار دایره‌ای آن دایرهٔ کامل.
- **محدودیت‌ها:** مثل خانه، اسناد با تاریخ غیراستاندارد (ارقام فارسی، `-`، تک‌رقمی) که JS نرمال می‌کند با `BETWEEN` خوانده نمی‌شوند؛ مبلغ غیرعددی صفر است (JS `NaN`/رشتهٔ چسبیده). بازهٔ سالانه اسناد سه سال را می‌خواند (جمع بازه در خود SQL نیست چون تفکیک و ستون‌ها به تک‌تک اسناد نیاز دارند). وضعیت انتخاب در Native ذخیره نمی‌شود.
- **آزمون‌ها:** `SimpleReportRulesTest` (۱۹ نمای مرجع: برچسب دوره، جمع، اختلاف/آیکون/رنگ، «سال مالی»، میانگین، نوار سهم، ارتفاع ستون‌ها و تعداد نقطه‌ها، برچسب محورها، عنوان، ردیف‌ها با نام/درصد/مبلغ/پهنا/رنگ/شکلک، جعبهٔ خالی، مختصات و پرچم کمان برش‌های دایره‌ای؛ یک بازهٔ خواندن؛ بدون نوشتن؛ اعتبارسنجی وضعیت ذخیره‌شده؛ جابه‌جایی دوره؛ `K0`/`ns`/`parseInt`/`Vx`/`Math.round`/هش `nq` با مقادیر Node).

### ۵h-2: رابط Compose صفحه (تیره و روشن)، نمودارها و اتصال پیش‌نمایش

- **منبع:** همان `rq` و پوستهٔ `aq` و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵h-1، آذر ۱۴۰۵) در سه نما: هزینه/مقایسه/فهرست، هزینه/روزانه/دایره‌ای و درآمد/مقایسه؛ حلقه‌های `ring-*` با `boxShadow` کامل؛ روشن با `hesabno:theme = "light"` و اسکریپت 901. عکس‌ها و dumpها در `work/ref-5h` (`ui-*-{dark,light}{,-full}.png/.json/.txt`، `NOTES-5h.md`).
- **پیاده‌سازی:** `ui/feature/reports/`: `ReportsScreen` (سربرگ «گزارش‌ها» با کلید «ساده/پیشرفته»، دکمه‌های ۳۷٫۵dp «دوره قبل/بعد» و برچسب دوره با `ChevronDown`، زبانه‌های «هزینه/درآمد» با حلقهٔ ۱px، نوار سهم با کوچک شدن نسبی فلکس، جمع ۲۲٫۵/۹۰۰ کنار عنوان، اختلاف/«سال مالی»/میانگین، کارت نمودار ۱۹۵dp با «مقایسه» (سه ستون ۷۶/۹۲/۷۶ یا ۱۲۰ سالانه، فاصلهٔ ۱۱٫۲۵، حلقهٔ ۲px ستون جاری) و «روزانه/ماهانه» (Canvas، ستون‌های flex با حداقل/حداکثر ۶/۱۶ یا ۱۴/۲۸، `justify-between`، نقطهٔ ۵٫۶dp برای صفر)، کارت «پولم کجا خرج شده؟/از کجا اومده؟» با فهرست (آیکون `nq`/شکلک سرفصل/💵، درصد، مبلغ، نوار رنگی با حداقل ۸dp) و دایره‌ای (Canvas، `viewBox 160`، شعاع ۷۰، خط ۱٫۵ `#1C1917`، یک ردیف = دایرهٔ کامل)، جعبهٔ خط‌چین خالی، برگهٔ «چطور هزینه و درآمد رو نمایش بدیم؟»، نوار پایین با «گزارش‌ها» فعال)، `ReportsViewModel` (فقط-خواندنی؛ نگاشت خالص در `ReportsViewModel.state` چون فقط ViewModel اجازهٔ استفاده از `domain.usecase` را دارد)، `ReportsUiState`، `ReportRowUi`، `ReportDayUi`، `ReportSliceUi`، `ReportsPalette` (`Dark`/`Light`، قاعدهٔ `pg`). آیکون‌های تازهٔ lucide از بستهٔ 067: `Sparkles`، `CircleMinus`، `CirclePlus`، `ArrowUpRight`، `ChartNoAxesColumn`، `ListIcon`، `HeartPulse`، `Utensils`، `ShoppingBag`، `Shirt`، `Car`، `Wrench`، `Gamepad2`، `Briefcase`، `Gift`، `GraduationCap`، `Phone`، `Building2`، `Tag`. نمودارها در همین برش رسم شدند (نیازی به برش جدا نبود).
- **پیش‌نمایش debug:** `SCREEN_REPORTS`؛ زبانهٔ «گزارش‌ها» نوار پایین از خانه، فهرست تراکنش‌ها و «بیشتر» صفحهٔ بومی را باز می‌کند؛ در «گزارش‌ها»، «خانه»، «تراکنش‌ها» و «بیشتر» کار می‌کنند؛ Back اول برگهٔ دوره را می‌بندد و بعد به خانه. دوره قبل/بعد، برگهٔ دوره (سالانه/ماهانه/هفتگی/روزانه)، زبانه، نمودار و نمای تفکیک فقط در حافظهٔ نشست تغییر می‌کنند. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر/رویداد):** «پیشرفته» (`aq` حالت advanced و همهٔ گزارش‌های پیشرفته)، لمس ردیف تفکیک و برش دایره‌ای (ریز سرفصل `sq`)، «بازه زمانی دلخواه» (انتخابگر بازهٔ `ul`؛ فقط برگه بسته می‌شود)، لمس ستون روزانه (حباب مبلغ `P` و خط نقطه‌چین)، پنجرهٔ ریز تراکنش‌های `b` (در `rq` هیچ مسیری بازش نمی‌کند).
- **انحراف‌ها و محدودیت‌ها:** (۱) **اثر CSS WebView بازتولیدشده:** ردیف برچسب‌های نمودار «مقایسه» در WebView بلوکی می‌شود و فقط سطر اول (نام دورهٔ قبل، یا برچسب وسط وقتی دورهٔ قبل نیست) در جعبهٔ `overflow-hidden` دیده می‌شود؛ برچسب‌های محور «روزانه» هم پشت‌سرهم از راست (نه دو سر) می‌نشینند؛ Native همان را رسم می‌کند. (۲) جمع و عنوان بالای آن در WebView در یک سطر‌اند (نه دو سطر کلاس‌ها)؛ Native هم. (۳) وضعیت انتخاب ذخیره نمی‌شود (WebView هشت کلید `simpleReports_*` را می‌نویسد). (۴) **رنگ‌های تخمینی (اندازه‌گیری‌نشده):** ستون روزانهٔ درآمد (تیره `#34D399`، روشن `#2B9975`)، رنگ رز مبلغ اختلاف درآمد منفی (`#FF637E`/`#9F1239`) و آیکون زمردی روشن، و همهٔ رنگ‌های برگهٔ دوره. (۵) لوگوی بانک (`Pa`) برای ردیف سرفصل بانکی رسم نمی‌شود (جعبهٔ خالی) و تشخیص نام بانک `yk` پورت نشد. (۶) سایه‌ها، `drop-shadow` دایره، انیمیشن‌های ورود/ارتفاع/عرض و hover رسم نمی‌شوند. (۷) شکلک‌ها در Chromium مرجع بی‌قلم بودند (جعبه خالی)؛ Native شکلک را با قلم سیستم رسم می‌کند. (۸) مثل صفحه‌های قبلی، محتوای Robolectric به اندازهٔ inset نوار وضعیت پایین‌تر است.
- **اصلاح پس از مقایسهٔ تصویری CI (run 48411091344، artifact `native-screenshots` 16336794123):** حلقهٔ `ring-1` زبانهٔ فعال در تم تیره زیر زمینهٔ نیمه‌شفاف `rose-500/15` به‌صورت مستطیل توپر سفید رسم می‌شد و زبانه صورتی روشن دیده می‌شد؛ حلقه اکنون فقط نوار بیرونی است (آزمون پیکسلی افزوده شد). بقیهٔ صفحه با عکس WebView منطبق است (محتوای Native مثل قبل به اندازهٔ inset نوار وضعیت پایین‌تر).
- **آزمون‌ها:** `ReportsViewModelTest` (متن‌ها برابر مرجع WebView آذر ۱۴۰۵، دوره قبل/بعد، درآمد، روزانه و میانگین، دایره‌ای، برگهٔ دوره و «دلخواه»ِ وصل‌نشده، روزانه ⇒ مقایسه و غیرفعال، سالانه و «سال مالی»، حفظ وضعیت با `open`؛ هیچ نوشتن)، `ReportsScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `reports-dark.png`، `reports-light.png`، `reports-daily-chart-dark.png`، `reports-daily-chart-light.png` در artifact `native-screenshots`؛ زمینه‌ها و رویدادهای لمس).

## مرحلهٔ ۵i: صفحهٔ فقط-خواندنی «چک‌ها و اسناد صیادی» (مدیریت چک‌ها، `B9`)

### ۵i-1: قواعد دامنه و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `B9` در `067-inline.js` (زبانهٔ `checks`، از گزینهٔ «چک‌ها و اسناد صیادی» صفحهٔ «بیشتر») همراه با لایه‌های DOM که ظاهر نهایی را می‌سازند: 115 (اصلاح متن «چک برگشت خورده است» پایین کارت و انتقال نشان «خوابیده در بانک» به ردیف متادیتای بالا)، 138 (رنگ کارت از روی متن کارت)، 140 (پنهان کردن نشان/شماره/مبلغ بالا، جعبه‌های «مبلغ چک» و «شماره چک»، «وضعیت چک: …» و یادداشت‌های حساب جایگزین/پرداخت جایگزین/اصلاحیه)، 143 (بنر قفل چک دارای `resolutionAccount`)، 069 (لوگوی متن دقیق «بانک X») و CSS 235. اسکریپت‌های 135/145 فقط کارت‌های `tx-card-` فهرست تراکنش‌ها را تغییر می‌دهند.
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ با ۱۴ چک در همهٔ وضعیت‌ها (`received`، `issued`، `in_progress`، `in_bank`، `cleared` دریافتی/پرداختی، `bounced` دریافتی/پرداختی، `refunded`، `returned` قدیمی، لغو معامله `debtCanceled`، پرداخت جایگزین، `resolutionAccount`، `returnedWithCorrection`)، یک سند پرداخت جایگزین و یک سند دارای `check` بدون `method: "check"`؛ ۱۱ نما (همه، دریافتی، پرداختی، در جریان وصول، وصول/پاس‌شده، برگشتی، دریافتی+برگشتی، سه جست‌وجو و جست‌وجوی بی‌نتیجه) در `app/src/test/resources/cheques/cheques-reference.json`. WebView هنگام بارگذاری به چک وصول‌شدهٔ بی‌`linkedBank` مقدار `linkedBank` اضافه می‌کند؛ مرجع همان دادهٔ ذخیره‌شده پس از بارگذاری است.
- **قواعد (بدون تغییر):** فهرست = اسناد `method === "check"` با شیء چک؛ زبانه روی `type`؛ «در جریان وصول» = `received/issued/in_progress/in_bank`، «وصول / پاس‌شده» = `cleared`، «برگشتی» فقط `bounced` (نه `refunded`/`returned`)؛ جست‌وجو (بدون trim) با lowercase در عنوان، `check.number`، `sayadiId` و `bank` (ارقام فارسی با شمارهٔ لاتین نمی‌خورد، مثل WebView)؛ ترتیب: سررسید (یا تاریخ سند) نزولی و سپس `documentNumber || id` نزولی. شمارندهٔ «در جریان وصول (N)» روی همهٔ چک‌ها. دکمه‌های «تایید وصول/پاس‌شدن» و «برگشت چک» فقط برای `received`/`issued`؛ بقیه «وضعیت چک: …» و «تغییر وضعیت». وضعیت ناشناخته (مثل `returned`) برچسب «در جریان» می‌گیرد. رنگ کارت (138) از متن کل کارت محاسبه می‌شود، پس عنوان یا یادداشت می‌تواند آن را عوض کند (مثلاً چک **مسترد** پرداختی به‌خاطر یادداشت «چک برگشتی از جمع هزینه خارج شد» رنگ «برگشتی» می‌گیرد ولی متن «وضعیت چک: مسترد شده»). یادداشت‌های 140 با اولین سندی (هر روشی) که ارقام `check.number` آن برابر است ساخته می‌شوند و مبلغ‌هایشان `toLocaleString("fa-IR")` (جداکنندهٔ «٬») و در حالت تومان تقسیم بر ۱۰ است، در حالی که جعبهٔ مبلغ با `Ze` (جداکنندهٔ تنظیمات، بدون تقسیم) است.
- **پیاده‌سازی:** `domain/model/{ChequeRecord,ChequeReplacementPayment,ChequeTypeFilter,ChequeStatusFilter,ChequeStatusKey,ChequeCard,ChequePageSource,ChequesPageView}`، `domain/repository/ChequePageRepository`، `domain/usecase/cheques/{ChequePageRules,GetChequePageUseCase}`؛ داده: `TransactionDao.getCheckReplacementCandidates` (فقط سطرهای دارای کلید `isCheckReplacementPayment`)، `data/mapper/ChequeRecordMapper`، `data/repository/ChequePageRepositoryImpl` (فقط `hasCheck = 1` و همان نامزدها؛ هرگز کل جدول)؛ `AppContainer.getChequePage`. شِما تغییری نکرد.
- **ناسازگاری‌ها و اشکال‌های WebView (فقط ثبت، بدون اصلاح قاعده):** (۱) **یخ زدن صفحه:** برای چک **پرداختی** برگشتی/مسترد که هم یادداشت آبی (پرداخت جایگزین یا `debtCanceled` یا حساب جایگزین) و هم یادداشت قرمز اصلاحیه دارد، دو یادداشت 140 هر بار خود را بلافاصله پس از جدول اطلاعات جابه‌جا می‌کنند و MutationObserver در حلقهٔ بی‌پایان می‌افتد؛ صفحه در Chromium هرگز رسم نشد (داده: `ref-5i/seed-freeze.json`). Native هر دو یادداشت را (اول آبی، بعد قرمز) نشان می‌دهد. (۲) **چک برگشتی:** همان تفاوت ثبت‌شده در ۵h: `Cs` هسته چک `debtCanceled` یا وضعیت برگشتی را خنثی می‌کند ولی `totalsFor` اسکریپت 159 فقط `bounced` را؛ این صفحه مبلغی جمع نمی‌زند و فقط وضعیت را نشان می‌دهد، پس اثری ندارد، ولی «برگشتی» این صفحه هم فقط `bounced` است و `refunded`/`returned` را شامل نمی‌شود. (۳) برچسب «تومان» جعبهٔ مبلغ (`Kr`) و یادداشت (140) هر دو از `hesabno:currency` می‌آیند ولی فقط یادداشت تقسیم بر ۱۰ می‌کند. (۴) متن پایین کارت 115 پیش از اصلاح همیشه «چک برگشت خورده است» است (حتی برای `in_progress`/`in_bank`/`refunded`)؛ فقط روی رنگ 138 اثر دارد.
- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** `title` یا `check.number` گم‌شده که JS در جست‌وجو با آن خطا می‌دهد در Native رشتهٔ خالی است؛ مقایسهٔ سررسید `compareTo` به جای `localeCompare` (برای تاریخ‌های `yyyy/MM/dd` یکی است)؛ `replacementPaymentsFor` وقتی سند اصلی پیدا نشود در Native همیشه خالی است.
- **آزمون‌ها:** `ChequePageRulesTest` (۱۱ نمای مرجع: ترتیب عنوان‌ها، شمارنده، جعبهٔ خالی، رنگ کارت، مبلغ/شماره/سررسید، برچسب و مقدار حساب، کلید لوگو، شناسهٔ صیاد، نشان «خوابیده در بانک»، «وضعیت چک»، بنر، یادداشت‌ها، دکمه‌های قابل دیدن، آیکون دریافتی؛ حالت تومان؛ دادهٔ یخ‌زدهٔ WebView؛ use case بدون هیچ نوشتن).

### ۵i-2: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `B9` با لایه‌های 115/138/140/143/069 و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵i-1) در نماهای همه، دریافتی، پرداختی، در جریان وصول، برگشتی و جست‌وجوی بی‌نتیجه؛ رنگ کارت‌ها و «وضعیت چک» از متغیرها و قواعد CSS 235 (جعبه‌های «مبلغ چک»/«شماره چک» شبه‌عنصرهای `::before`/`::after` جدول اطلاعات‌اند و در DOM نیستند).
- **پیاده‌سازی:** `ui/feature/cheques/`: `ChequesScreen` (سربرگ ۳۶dp با `ArrowRight` و «مدیریت چک‌ها» ۱۸٫۷۵/۹۰۰؛ جعبهٔ فیلتر با زبانه‌های «همه چک‌ها/دریافتی/پرداختی»، تراشه‌های وضعیت با اسکرول افقی و «در جریان وصول (N)»، کادر «جستجو»؛ کارت با رنگ وضعیت، آیکون `FileCheck2` سبز/قرمز، عنوان، «شناسه صیاد»، جدول ۲×۲ سررسید (`CalendarDays`)/مبلغ/شماره/حساب (`Landmark` و لوگوی «بانک X»)، یادداشت آبی با «تسویه یا لغو مانده»، یادداشت قرمز، بنر قفل 143 و پایین کارت: دو دکمهٔ «تایید وصول/پاس‌شدن» (`CircleCheck`) و «برگشت چک» (`Undo2`) یا «وضعیت چک: …» و «تغییر وضعیت» (`ChevronLeft`)؛ جعبهٔ خط‌چین «چکی با این مشخصات یافت نشد»)، `ChequesPalette` (تیره/روشن)، `ChequesUiState`، `ChequeCardUi` (متن مبلغ با `Ze`: «+ » برای دریافتی، جداکنندهٔ تنظیمات و برچسب ارز)، `ChequeUnwiredAction` و `ChequesViewModel` (یک‌بار خواندن، زبانه/فیلتر/جست‌وجو در حافظه). آیکون‌های `CalendarDays`، `CircleCheck` و `Undo2` به `LucideIcon` اضافه شد.
- **پیش‌نمایش debug:** `SCREEN_CHEQUES`؛ در «بیشتر» بومی، گزینهٔ «چک‌ها و اسناد صیادی» این صفحه را باز می‌کند؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. مثل WebView نوار پایین ندارد.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` را صدا می‌زند و هیچ نوشتنی نیست):** «تایید وصول به حساب» (انتخابگر حساب `Mr` و تغییر وضعیت به `cleared`)، «تایید پاس‌شدن و کسر از حساب» (پنجرهٔ تأیید)، «برگشت چک» (جریان برگشت 134/144)، «تغییر وضعیت» (برگهٔ وضعیت `N` با در جریان/خوابیده در بانک/…، و قفل 143)، «تسویه یا لغو مانده» (جریان 144)، «لغو ثبت پرداخت با حساب دیگر» (143)، تاریخ تسویه 142، و هر برگه/پنجرهٔ جزئیات. ثبت چک جدید در WebView از فرم ثبت است (فرم بومی ۵د هنوز فیلد چک ندارد).
- **انحراف‌ها و محدودیت‌ها:** (۱) جعبهٔ فیلتر WebView `sticky` با `backdrop-blur` است؛ Native آن را با بقیهٔ صفحه اسکرول می‌کند (در بالای صفحه یکسان). (۲) سایه‌ها، `transition` رنگ کارت و hover/active رسم نمی‌شوند. (۳) **اثرهای WebView بازتولیدشده:** پیام بنر 143 بین «وضعیت چک:» و مقدار قرار می‌گیرد چون 140 بنر را «پایین کارت» می‌گیرد؛ کارت `in_bank` ردیف متادیتای 115 را کنار ستون عنوان دارد که عنوان را کوتاه و «شناسه صیاد» را ۷px می‌کند (نسبت عرض ۴۶٫۳ به ۲۱۸٫۹ ثابت گرفته شده، نه محاسبهٔ flex-shrink). (۴) در تم تیره متغیرهای حاشیهٔ وضعیت CSS 235 در computed اعمال نمی‌شوند و همهٔ کارت‌ها حاشیهٔ `#46515F` دارند (همان اندازه‌گیری). (۵) عرض «وضعیت چک:» و مقدار در بنر تخمینی است. (۶) قلم تک‌فاصلهٔ اعداد (`font-mono`/238) جدا اعمال نشده است. (۷) دادهٔ یخ‌زدهٔ WebView (۵i-1) در Native هر دو یادداشت را نشان می‌دهد.
- **آزمون‌ها:** `ChequesViewModelTest` (عنوان‌ها برابر مرجع در همه/دریافتی/دریافتی+برگشتی/جست‌وجو، شمارنده، متن مبلغ ریال/تومان، یادداشت تومان، لوگوی «بانک ملی»، تم، refresh با حفظ انتخاب؛ هیچ نوشتن) و `ChequesScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `cheques-dark.png`، `cheques-light.png`، `cheques-bounced-dark.png`، `cheques-empty-light.png` در artifact `native-screenshots`؛ رنگ صفحه/کارت، متن‌ها و رویدادهای وصل‌نشده/زبانه/فیلتر).
- **اصلاح پس از مقایسهٔ تصویری CI (run 48425887833، artifact `native-screenshots` 16346095913):** کارت‌ها، جعبهٔ فیلتر و زبانه‌ها حدود ۲ تا ۵dp کوتاه‌تر از WebView بودند چون حاشیهٔ Compose داخل padding رسم می‌شود (در CSS بیرون آن)؛ padding همهٔ جعبه‌های حاشیه‌دار (کارت، جعبهٔ فیلتر، زبانه‌ها، تراشه‌ها، یادداشت‌ها، بنر و دکمه‌هایش، جعبه‌های اطلاعات، دکمهٔ «برگشت چک»، جعبهٔ خالی) ۱dp بیشتر شد. در بنر قفل، عرض «وضعیت چک:» و مقدار به ۳۰ و ۳۴dp کاهش یافت تا مثل WebView دو خط شوند و پیام سه خط بماند. بقیهٔ صفحه (رنگ‌ها، ترتیب، متن‌ها، جدول ۲×۲، پایین کارت‌ها) با مرجع یکی بود؛ مثل صفحه‌های قبلی محتوای Native حدود ۸dp پایین‌تر است (فاصلهٔ نوار وضعیت در Robolectric).

## تصمیم داده (2026-12-10، تصمیم صاحب پروژه)

- پس از یک مهاجرت نهایی، پایگاه دادهٔ Room بومی (`maymoney_native.db`) **تنها منبع اصلی داده** می‌شود و WebView بازنشسته می‌شود.
- تا آن جابه‌جایی، همهٔ نوشتن‌های Native فقط در پایگاه دادهٔ پیش‌نمایش می‌مانند؛ `kv_store` و دادهٔ WebView دست نمی‌خورند. این یادداشت فقط سند است و رفتاری را تغییر نمی‌دهد.

## مرحلهٔ ۵j: صفحهٔ فقط-خواندنی «وام‌ها و تسهیلات» / «خرید و اقساط» (`Sq`)

### ۵j-1: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `Sq` در `067-inline.js` (گزینهٔ «وام و خریدهای اقساطی» صفحهٔ «بیشتر») و زبانه‌های بالای `__HesabnoLoanPurchaseTabs`، همراه با لایه‌های DOM: 195 (پنهان کردن زبانه‌های «لیست/زمان‌بندی» و «همه وام‌ها»، دو زبانهٔ وضعیت «در حال پرداخت (N)/تسویه شده (N)»، پنهان کردن «N وام فعال / …»، سادهٔ «تاریخ دریافت: D • N قسط»، دکمهٔ «بازگشت به فهرست وام‌ها/خریدها»، و برای خریدها پنهان کردن کارت‌های تسویه‌شده و جعبهٔ «موردی با اقساط در حال پرداخت یافت نشد.»)، 197 (سادهٔ «تاریخ ثبت: D • N قسط|سهم»)، 105 (برچسب تاریخ «روز هفته، روز ماه سال» یا «امروز/دیروز، …») و 069 (`decorateLoanRecords`: جعبهٔ آیکون کارت/ردیف قسطِ وام = لوگوی ثابت 068 روی زمینهٔ سفید؛ خرید = شکلک `icon || 🛍️`؛ قسطی که وامی با نامش نیست = همان شمارهٔ قسط). 112/114/128/137/193 فقط فرم ثبت/ویرایش، 194 فقط قفل حذف/ویرایش وام دارای سند، 006/007 فقط مهاجرت اسناد هنگام بارگذاری‌اند و در این صفحهٔ فقط-خواندنی اثری ندارند.
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (امروز ۱۴۰۵/۰۹/۱۹) با ۷ مورد: وام بانکی با کارمزد اولیه و ۳ قسط معوق، وام سازمانی تسویه‌شده، قرض شخصی بی‌پرداخت، خرید اقساطی با پیش‌پرداخت و فروشنده و قسط معوق، صندوق قرعه‌کشی دریافت‌نشده با «نوبت» و قسط معوق، قرعه‌کشی دریافت‌شده، و سایر اقساط تسویه‌شده (۵۴ قسط)؛ ۱۲ نما (فهرست وام/خرید × در حال پرداخت/تسویه شده، زمان‌بندی وام با فیلتر وام × همه/در انتظار/سررسید گذشته/پرداخت‌شده، همهٔ وام‌ها، زمان‌بندی خرید) در `app/src/test/resources/loans/loans-reference.json`.
- **قواعد (بدون تغییر):** وام = `bank_loan/org_loan/personal`، خرید = `purchase/lottery/other_installment`؛ اقساط هر زبانه با `loanId` در شناسه‌های همان زبانه (`===`). خلاصهٔ وام: اصل = Σ`amount`، کل بازپرداخت = Σ(`totalRepaymentAmount || amount`)، پرداخت‌شده = Σ اقساط `paid`، مانده = max(0, …)، پیشرفت = `Math.round` با سقف ۱۰۰. خلاصهٔ خرید: ارزش = Σ`amount`، پیش‌پرداخت = Σ`downPaymentAmount`، تقسیط‌شده = Σ(`totalRepaymentAmount || amount − downPaymentAmount`). معوق = قسط `pending` با `Ma(dueDate, today)` (مقایسهٔ رشته‌ای پس از تبدیل ارقام). زبانهٔ «در حال پرداخت» در WebView برای وام‌ها `status === "active"` و خریدها «همه بجز `completed`» (شمارنده = کل − تسویه‌شده) است — Native اکنون برای هر دو «همه بجز `completed`» (اصلاح ۱ پایین)؛ زمان‌بندی با فیلتر وام و وضعیت، مرتب بر `dueDate`. شمارندهٔ «سررسید گذشته (N)» و «همه اقساط (N)» و بنر روی همهٔ اقساط زبانه‌اند، نه فقط وام انتخاب‌شده.
- **پیاده‌سازی:** `domain/model/{LoanPageTab,LoanListFilter,InstallmentStatusFilter,LoanTypeBadge,LoanIconKind,LoanPageSummary,LoanCard,InstallmentRow,LoanScheduleSelection,LoanScheduleView,LoanPageSource,LoansPageView}`، `domain/repository/LoanPageRepository` (بدون متد نوشتن)، `domain/usecase/loans/{LoanPageRules,GetLoanPageUseCase}`؛ داده: `data/mapper/LoanPageMapper` و `data/repository/LoanPageRepositoryImpl` (فقط `getAll` جدول‌های `loans` و `installments` روی `Dispatchers.IO`)؛ `AppContainer.getLoanPage`. شِما تغییری نکرد.
- **ناسازگاری‌های WebView (فقط ثبت، بدون اصلاح):** هیچ موردی باقی نمانده است. چهار موردی که اینجا ثبت شده بود (شمارنده/زبانهٔ «در حال پرداخت» وام‌ها، قسط بی‌مبلغ، «مانده تقسیط‌شده» قرعه‌کشی، آیکون با نام) به درخواست صریح صاحب پروژه در سمت Native اصلاح شد؛ بخش «اصلاحات ناسازگاری‌های 5j به درخواست کاربر» پایین را ببینید. WebView دست نخورده است.
- **تفاوت‌های مستند:** `dueDate` گم‌شده که JS در مرتب‌سازی با آن خطا می‌دهد در Native رشتهٔ خالی است؛ `localeCompare` با `compareTo` (برای `yyyy/MM/dd` یکی است). فیلتر نوع خرید `Fe` در `Sq` رابطی ندارد و همیشه «همه» است.
- **آزمون‌ها:** `LoanPageRulesTest` (۱۲ نمای مرجع: شمارنده‌های وضعیت، خلاصه، کارت‌ها با نشان‌ها، متن تاریخ/تعداد، جدول ۲×۲، کارمزد، جعبهٔ قرعه‌کشی، پیشرفت، پیوند و یادداشت، نوع آیکون؛ زمان‌بندی با بنر، تراشه‌ها، فهرست کشویی، ردیف‌ها با سررسید/نشانگر/مبلغ/خط‌خوردگی/دکمه؛ حالت‌های خالی، جعبهٔ فشردهٔ 195، برچسب تاریخ 105؛ use case فقط دو خواندن).

### ۵j-2: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `Sq` با لایه‌های 195/197/105/069 و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵j-1) در نماهای فهرست وام، فهرست خرید، تسویه‌شده‌ها و زمان‌بندی اقساط (`work/ref-5j`: `loans-*`، `purchases-*`، `loan-schedule-*`، `colors-*.txt`، `NOTES-5j.md`).
- **پیاده‌سازی:** `ui/feature/loans/`: `LoansScreen` (سربرگ ۳۷dp با «وام‌ها و تسهیلات»/«خرید و اقساط» ۱۵/۹۰۰ و دکمهٔ «ثبت وام جدید»/«ثبت قسط جدید»؛ زبانه‌های بالا؛ کارت خلاصه با گرادیان، چهار جعبهٔ مبلغ و نوار پیشرفت `sky/purple → emerald`؛ دو زبانهٔ وضعیت 195؛ کارت‌ها با جعبهٔ لوگوی وام (`LoanLogo` 068 روی سفید) یا شکلک، نام، نشان نوع با آیکون (`Landmark`/`Building2`/`Handshake`/`ShoppingBag`/`Ticket`/`CircleQuestionMark`)، فروشنده، «تسویه شده»، «قسط معوقه دارد»، «تاریخ دریافت/ثبت: روز هفته، … • N قسط|سهم»، دکمه‌های ویرایش/حذف، جدول ۲×۲، کارمزد اولیه، جعبهٔ قرعه‌کشی با «ثبت دریافت وجه قرعه»، پیشرفت، «مشاهده و تسویه اقساط این …» و یادداشت؛ جعبه‌های خالی؛ زمان‌بندی: «بازگشت به فهرست …»، بنر معوقه با «نمایش معوقه‌ها»، تراشه‌ها، فهرست کشویی وام، ردیف‌ها با لوگو/شکلک، «قسط N از M»، سررسید و نشانگر، مبلغ (خط‌خورده برای پرداخت‌شده) + برچسب ارز، دکمهٔ «پرداخت» یا لغو)، `LoansViewModel` (یک‌بار خواندن؛ زبانه/وضعیت/زمان‌بندی در حافظه)، `LoansUiState`، `LoanCardUi`، `InstallmentRowUi`، `LoanUnwiredAction`، `LoansPalette` (`Dark`/`Light`، قاعدهٔ `pg`). آیکون‌های تازهٔ lucide از DOM: `Info`، `Handshake`، `Ticket`، `CircleQuestionMark`.
- **پیش‌نمایش debug:** `SCREEN_LOANS`؛ در «بیشتر» بومی، گزینهٔ «وام و خریدهای اقساطی» این صفحه را (زبانهٔ وام، «در حال پرداخت») باز می‌کند؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. مثل WebView نوار پایین ندارد. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` و هیچ نوشتنی):** «ثبت وام جدید»/«ثبت قسط جدید»/«ثبت اولین …» (فرم ثبت وام با اسکریپت‌های 112/113/114/128/137/193)، ویرایش (`it`)، حذف (`V` و پنجرهٔ «حذف کامل»؛ قفل 194)، «پرداخت» قسط (`$t` و پنجرهٔ «پرداخت و تسویه قسط» با سند هزینه)، لغو پرداخت (`C`، حذف سند مرتبط)، «ثبت دریافت وجه قرعه» (`ce` و سند درآمد). برای همهٔ این‌ها بنا بر تصمیم داده، نوشتن Native فقط در پایگاه دادهٔ پیش‌نمایش خواهد بود.
- **انحراف‌ها و محدودیت‌ها:** (۱) **چیدمان ردیف‌های زمان‌بندی در WebView به‌هم‌ریخته است** (ستون متن باریک، «سررسید:» و تاریخ دو سطری با قلم ۷px اسکریپت auto-fit، دکمهٔ «پرداخت» در ردیف معوق از کارت بیرون می‌زند، برچسب «ریال» دوبار)؛ Native همان عناصر و رنگ‌ها را با چیدمان سطری پایدار و تاریخ ۷px رسم می‌کند ولی بیرون‌زدگی را بازتولید نمی‌کند. (۲) فهرست کشویی وام در WebView `select` بومی مرورگر است؛ Native یک فهرست بازشونده دارد. (۳) **رنگ‌های تخمینی (اندازه‌گیری‌نشده):** نشان وام سازمانی (teal) و قرض شخصی/سایر اقساط در روشن، «تسویه شده» در روشن و تیره (`emerald-300`)، زبانهٔ وضعیت خرید فعال در روشن، ردیف معوق (`rose-950/20`، `rose-800/40`) و دکمهٔ «ثبت قسط جدید» (`purple-600`). (۴) سایه‌ها، `animate-pulse` نشان «قسط معوقه دارد»، انیمیشن‌ها و hover رسم نمی‌شوند. (۵) شکلک‌ها در Chromium مرجع بی‌قلم بودند (جعبهٔ خالی)؛ Native شکلک را با قلم سیستم رسم می‌کند. (۶) قلم تک‌فاصلهٔ اعداد (`font-mono`) جدا اعمال نشده است. (۷) مثل صفحه‌های قبلی محتوای Robolectric به اندازهٔ inset نوار وضعیت پایین‌تر است.
- **آزمون‌ها:** `LoansViewModelTest` (خلاصه/کارت‌ها/وضعیت‌ها/زمان‌بندی/زبانهٔ خرید برابر مرجع، refresh و `open`، تومان، تم؛ هیچ نوشتن در `stored_values` و فقط خواندن مخزن) و `LoansScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `loans-dark.png`، `loans-light.png`، `purchases-dark.png`، `purchases-light.png`، `loan-schedule-dark.png`، `loan-schedule-light.png` در artifact `native-screenshots`؛ زمینهٔ صفحه، متن‌ها و رویدادهای زبانه/وضعیت/زمان‌بندی/وصل‌نشده).
- **اصلاح پس از مقایسهٔ تصویری CI (run 48641796901، artifact `native-screenshots` 16453929017):** جدول ۲×۲ کارت‌ها حدود ۱۱dp بلندتر از WebView بود (ارتفاع طبیعی سطر وزیرمتن بیش از `line-height` ۱۳٫۳)؛ خانه‌ها اکنون ارتفاع ثابت ۳۰٫۲dp دارند و متن‌ها با ارتفاع طبیعی (بدون بریدن دنبالهٔ «ی» که در run 48643426633 دیده شد) در همان جا رسم می‌شوند. دکمهٔ «ثبت قسط جدید» در تم روشن رنگ بنفش خاموش WebView (`#79618F`) را می‌گیرد. بقیهٔ صفحه (سربرگ، زبانه‌ها، خلاصه، زبانه‌های وضعیت، نشان‌ها، کارمزد، قرعه‌کشی، پیشرفت، زمان‌بندی) با مرجع منطبق بود؛ مثل صفحه‌های قبلی محتوای Native حدود ۷dp پایین‌تر است (inset نوار وضعیت در Robolectric). شکست اول CI همین برش (run 48640488234) فقط به‌خاطر نخواندن داده در ساخت ViewModel بود و در `a9fa7e6` اصلاح شد.

### اصلاحات ناسازگاری‌های 5j به درخواست کاربر

به درخواست صریح صاحب پروژه (۱۴۰۵/۰۹/۲۰) چهار ناسازگاری حسابداری صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» که در ۵j-1 فقط ثبت شده بود، **فقط در سمت Native** (`domain/usecase/loans/LoanPageRules`) اصلاح شد. اسکریپت‌ها و assetهای WebView، شاخهٔ `main`، شِمای دیتابیس و دادهٔ ذخیره‌شده دست نخورده‌اند (صفحه همچنان فقط-خواندنی است). مرجع `app/src/test/resources/loans/loans-reference.json` همان خروجی WebView است و تغییر نکرد؛ انحراف‌های عمدی در خود آزمون‌ها علامت خورده‌اند.

1. **«در حال پرداخت (N)» وام‌ها.** قبل: خریدها «کل − تسویه‌شده» و فهرست «همه بجز `completed`» بودند ولی وام‌ها فقط `status === "active"`؛ وامی با وضعیت دیگر (خالی، قدیمی یا ناشناخته) در شمارنده نبود و در **هیچ** زبانه‌ای دیده نمی‌شد. بعد: برای هر دو زبانه «در حال پرداخت» یعنی هر مورد تسویه‌نشده (`isSettled` = `status == "completed"`)؛ شمارنده = کل − تسویه‌شده = اندازهٔ فهرست، و هر مورد دقیقاً در یک زبانه است (`LoanPageSummary.activeCount` هم همین). آزمون: `LoanPageRulesTest.fix1EveryUnsettledLoanIsInProgress`. در دادهٔ مرجع همهٔ وام‌ها `active` یا `completed`اند، پس نماهای مرجع تغییری نکردند.
2. **قسط بدون مبلغ.** قبل (WebView): `reduce((s, i) => s + i.amount)` با `amount` گم‌شده `NaN` می‌شد و جمع پرداخت‌شده، مانده و درصد پیشرفت کارت/خلاصه خراب می‌شد. Native از اول صفر می‌گرفت؛ اکنون این رفتار صریح است: `LoanPageRules.amountOf` (قسط بی‌مبلغ = ۰ در همهٔ جمع‌ها و مبلغ ردیف زمان‌بندی، ولی همچنان در شمار اقساط پرداخت‌شده). آزمون: `fix2InstallmentWithoutAmountIsZero`.
3. **«مانده تقسیط‌شده» صندوق قرعه‌کشی.** بررسی WebView: در `Sq` این خانه `ft = totalRepaymentAmount || amount − (downPaymentAmount || 0)` است، یعنی مبلغ ثابت تقسیط‌شده (برای قرعه‌کشی = مبلغ کل قرعه) که هیچ‌وقت با پرداخت سهم کم نمی‌شود؛ «مانده اقساط» همان کارت `Tt = max(0, ft − Σ سهم‌های پرداخت‌شده)` است. 195/197 این خانه را تغییر نمی‌دهند. «ثبت دریافت وجه قرعه» (`zt`) فقط `isLotteryReceived` و تاریخ/حساب را می‌نویسد و یک سند **درآمد** ثبت می‌کند؛ سهم‌های باقی‌مانده همچنان بدهی‌اند. پس دریافت وجه درست است که مانده را کم نکند؛ ایراد واقعی این بود که خانه‌ای با عنوان «مانده» مبلغ کل را نشان می‌داد و با پرداخت سهم‌ها کم نمی‌شد. بعد: در کارت قرعه‌کشی (بدون پیش‌پرداخت) این خانه = مبلغی که هنوز بدهکار است = `max(0, کل − سهم‌های پرداخت‌شده)`، با همان فرمول «مانده اقساط» کارت‌های خرید؛ دریافت‌شده یا نشده بودن وجه آن را عوض نمی‌کند. خرید/سایر اقساط بدون پیش‌پرداخت همان مبلغ ثابت WebView را نگه می‌دارند (درخواست فقط برای قرعه‌کشی بود). دادهٔ مرجع: «صندوق فامیلی» ۶۰٬۰۰۰٬۰۰۰ → ۴۰٬۰۰۰٬۰۰۰ و «قرعه‌کشی همکاران» (وجه دریافت‌شده) ۱۰٬۰۰۰٬۰۰۰ → ۲٬۰۰۰٬۰۰۰ ریال. آزمون: `fix3LotteryRemainingIsAmountStillOwed`، انحراف علامت‌خورده در `everyViewMatchesWebViewReference` و `LoansViewModelTest`؛ تصویرهای `purchases-dark/light.png` همین دو عدد را تازه نشان می‌دهند.
4. **آیکون با نام.** قبل (069 `decorateLoanRecords`): آیکون کارت و ردیف قسط با **نام** اولین وام هم‌نام پیدا می‌شد، پس دو مورد هم‌نام آیکون/نوع اولی را می‌گرفتند (حتی خرید هم‌نام یک وام بانکی لوگوی وام می‌گرفت). بعد: کارت آیکون خود موردش را دارد (`visualOf`) و ردیف قسط وام را با `loanId` (مقایسهٔ `String(id)`) پیدا می‌کند؛ فقط اگر قسط `loanId` ندارد یا وامی با آن شناسه نیست به جست‌وجوی نام 069 برمی‌گردد (و بی‌وام همان شمارهٔ قسط). آزمون: `fix4IconsMatchByLoanId`.


## مرحلهٔ ۵k: صفحهٔ فقط-خواندنی «بودجه‌بندی هوشمند» (`Mq`)

### ۵k-1: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `Mq` در `067-inline.js` (زبانهٔ `budgeting`، گزینهٔ «بودجه‌بندی هوشمند» صفحهٔ «بیشتر») با `Cs` (تفکیک هسته، بدون فهرست اسناد)، `rN`/`gl` (نوادگان حساب با نام)، `Rt` (امروز تهران)، `ci` و `Ze`؛ لایه‌های DOM: 212 (پنهان کردن زیرعنوان «تعیین سقف هزینه، هشدار مصرف …» و تغییر «افزودن بودجه» به «افزودن») و 203 (فقط `aria-label` دکمهٔ برگشت). فرم `Dq` و پنجرهٔ «مدل ۵۰-۳۰-۲۰» (`he`) فقط نوشتن‌اند.
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (امروز ۱۴۰۵/۰۹/۲۰، تهران) با ۳۳ سند و ۱۵ سرفصل مرجع ۵h و ۸ بودجه (کل هزینه‌ها، «خوراک» والد «نان و لبنیات» چرخشی، اجاره با سقف ردشده به‌خاطر کارمزد، رفت‌وآمد، «پزشکی و دارو» سالانه، دستهٔ جزئی «قبض» که با `includes` به «قبض برق» می‌خورد، بودجه با `periodYear`/`periodMonth` عددی و بودجهٔ ماه قبل) و نمای خالی با تومان، در `app/src/test/resources/budgets/budgets-reference.json` (ساختار تیره و روشن یکی است؛ `work/ref-5k`).
- **قواعد (بدون تغییر):** دوره = سال/ماه رشتهٔ `Rt`؛ بودجه‌های دوره: ماهانه با `periodYear === N && periodMonth === b`، بقیه با `periodYear === N` (سالانه هم در ماه دیده می‌شود)؛ هزینهٔ سرفصل = جمع `Cs(t).expense` اسناد ماه با هزینهٔ مثبت و دستهٔ برابر/والد/فرزند/شامل؛ سقف ماه = اولین `ALL_EXPENSES` وگرنه جمع بقیه؛ درصد `Math.round`؛ سطح ≤۷۰/≤۹۰/≤۱۰۰/بیشتر؛ روزهای ماه بدون کبیسه (اسفند همیشه ۲۹)؛ سقف روزانه `Math.round(مانده / max(1, W − روز + 1))`.
- **پیاده‌سازی:** `domain/model/{BudgetRecord,BudgetStatusLevel,BudgetCard,BudgetOverview,BudgetPeriod,BudgetPageSource,BudgetPageView}`، `domain/repository/BudgetPageRepository` (بدون نوشتن)، `domain/usecase/budgets/{BudgetPageRules,GetBudgetPageUseCase}`؛ داده: `data/mapper/BudgetPageMapper` (سال/ماه رشته‌ای از `extraJson`) و `data/repository/BudgetPageRepositoryImpl` (`budgets.getAll` و اسناد ماه با `getBetweenDates('yyyy/MM', 'yyyy/MM\uFFFF')` روی `Dispatchers.IO`)؛ `AppContainer.getBudgetPage`. شِما تغییری نکرد.
- **ناسازگاری‌های WebView (فقط ثبت، بدون اصلاح):** (۱) فرم `Dq` و `he` سال/ماه را **رشته** ذخیره می‌کنند و صفحه با `===` رشته‌ای مقایسه می‌کند؛ بودجه‌ای با سال/ماه عددی (مثلاً از پشتیبان یا ویرایش دستی) هرگز نمایش داده نمی‌شود. (۲) طول ماه بدون کبیسه است (اسفند کبیسه ۲۹ روز حساب می‌شود). (۳) تطبیق دسته با `includes` است، پس بودجهٔ «قبض» هر دسته‌ای را که «قبض» در نامش دارد می‌شمارد (و بودجهٔ با دستهٔ خالی همهٔ اسناد دسته‌دار را). (۴) «مخارج واقعی» کارت کل همیشه هزینهٔ کل ماه است، حتی وقتی سقف ماه جمع سقف چند سرفصل است (درصد کل با مخرج متفاوت). (۵) چون `Cs` بدون فهرست اسناد صدا زده می‌شود، رسید برگشت وجه بی‌`refundCategoryGroup` هزینه را کم می‌کند (همان ۵h). (۶) متن ثابت «۰ ریال» زیر نوار با جایگزینی سراسری برچسب ارز در حالت تومان «۰ تومان» می‌شود.
- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** سقف گم‌شده (JS: `NaN`) صفر است؛ بودجهٔ بی‌دسته هیچ سندی نمی‌شمارد؛ روز نامعتبر در `Rt` یک روز باقی‌مانده می‌دهد؛ تاریخ سند با ارقام فارسی یا خط تیره (که `St` نرمال می‌کند) با کوئری `BETWEEN` پیدا نمی‌شود (همان محدودیت ۵h).
- **آزمون‌ها:** `BudgetPageRulesTest` (دو نمای مرجع: دوره، سقف، برچسب و رنگ سطح، مخارج/مانده، نوار، مقیاس، روزهای باقی و سقف روزانه، شمار، کارت‌ها با درصد/چرخشی/سرفصل/سقف/مانده و رنگ/نوار/مصرف، جعبهٔ خالی؛ هر چهار سطح؛ سال/ماه رشته‌ای از `extraJson` و عددی که دیده نمی‌شود؛ تطبیق دسته؛ use case فقط اسناد ماه و یک خواندن بودجه).

### ۵k-2: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `Mq` با لایه‌های 212 (پنهان کردن زیرعنوان و «افزودن بودجه» ← «افزودن») و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵k-1) در نماهای «بودجه» و «خالی» (`work/ref-5k`: `budget-*.png`، `budget-empty-*.png`، `colors-budget*.txt`، `NOTES-5k.md`).
- **پیاده‌سازی:** `ui/feature/budgets/`: `BudgetsScreen` (سربرگ ۳۵dp با `ChevronRight` و «بودجه‌بندی هوشمند» ۱۶٫۸۷۵/۹۰۰ و دکمهٔ گرادیانی «افزودن»؛ نوار «دوره فعال: آذر ۱۴۰۵» با `Calendar` و دکمهٔ «مدل ۵۰-۳۰-۲۰» (`Sparkles`)؛ کارت «وضعیت کل بودجه ماه» با گرادیان stone و دایرهٔ محو آبی، آیکون `Wallet`، «سقف ماهانه»، نشان سطح «… (N٪)»، «مخارج واقعی انجام‌شده» و «مانده مجاز تا پایان ماه»، نوار مصرف، مقیاس «۰ ریال / N٪ خرج شده / سقف» و جعبهٔ «سقف هزینه روزانه برای N روز باقیمانده» (`ShieldCheck`)؛ «سرفصل‌های بودجه‌بندی‌شده» و «N مورد»؛ کارت هر سرفصل با عنوان، نشان درصد، «چرخشی 🔄»، «سرفصل: …»، «سقف»/«مانده» رنگی، نوار، «مصرف شده»/«سقف» و پایین کارت «ثبت هزینه در این سرفصل» + ویرایش (`Pencil`) و حذف (`Trash2`)؛ جعبهٔ خالی با `ChartPie` و «تعریف سرفصل بودجه»)، `BudgetsPalette` (`Dark`/`Light` و رنگ‌های چهار سطح)، `BudgetsUiState`، `BudgetCardUi`، `BudgetUnwiredAction` و `BudgetsViewModel` (یک‌بار خواندن؛ قالب مبلغ با `Ze` و ارقام فارسی).
- **پیش‌نمایش debug:** `SCREEN_BUDGETS`؛ در «بیشتر» بومی، گزینهٔ «بودجه‌بندی هوشمند» (`budgeting`) این صفحه را باز می‌کند؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. مثل WebView نوار پایین ندارد. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` و هیچ نوشتنی):** «افزودن» و «تعریف سرفصل بودجه» (فرم `Dq` «تعریف بودجه‌بندی جدید» با سرفصل‌های پیشنهادی `Tq` و انتخابگر سرفصل)، ویرایش (همان فرم با «ویرایش بودجه‌بندی»)، حذف (`Q`، بی‌تأیید در WebView)، «مدل ۵۰-۳۰-۲۰» (پنجرهٔ توضیح و «تولید و اعمال خودکار» `he` که بودجه‌های ماه را **جایگزین** می‌کند)، «ثبت هزینه در این سرفصل» (فرم ثبت هزینه با دستهٔ پیش‌پر؛ فرم بومی ۵د هنوز پیش‌پر دسته از بیرون ندارد). بنا بر تصمیم داده، نوشتن Native این‌ها فقط در پایگاه دادهٔ پیش‌نمایش خواهد بود.
- **انحراف‌ها و محدودیت‌ها:** (۱) قلم تک‌فاصلهٔ اعداد (`font-mono` روی spanهای عددی) جدا اعمال نشده است. (۲) سایه‌ها، `transition` نوارها، hover و `active:scale` رسم نمی‌شوند؛ دایرهٔ `blur-2xl` با گرادیان شعاعی تقریب زده شده است. (۳) شکلک «🔄» در Chromium مرجع بی‌قلم بود (فقط «چرخشی»)؛ Native آن را با قلم سیستم رسم می‌کند. (۴) رنگ ارقام جدا در تم روشن (مثلاً `#3F4C60` برای عدد سقف در برابر `#475569` متن) یکی گرفته شده است. (۵) مثل صفحه‌های قبلی محتوای Robolectric به اندازهٔ inset نوار وضعیت پایین‌تر است و عرض محتوا ۳۶۳dp است (WebView ۳۵۸px به‌خاطر نوار اسکرول ۵px).
- **آزمون‌ها:** `BudgetsViewModelTest` (متن‌های مرجع دوره/سقف/مخارج/مانده/درصد/روز/سقف روزانه/شمار/کارت‌ها، refresh، تومان و تم؛ هیچ نوشتن در `stored_values`/سرفصل‌ها و فقط خواندن مخزن) و `BudgetsScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `budget-dark.png`، `budget-light.png`، `budget-empty-dark.png`، `budget-empty-light.png` در artifact `native-screenshots`؛ رنگ صفحه، متن‌ها و رویدادهای وصل‌نشده).
- **مقایسهٔ تصویری CI (run 48658817349، artifact `native-screenshots` 16461252773؛ کنار هم در `work/ref-5k/native/cmp-*.png`):** سربرگ، نوار دوره، کارت وضعیت کل (ارتفاع ۲۲۰٫۵)، کارت‌ها (۱۵۱٫۴)، رنگ‌های چهار سطح در هر دو تم و دکمهٔ حذف صورتی تم روشن با مرجع منطبق بود. اصلاح‌ها: (۱) عدد درصد در WebView داخل span جدای `font-mono` است و «٪» سمت چپ عدد می‌افتد («٪۷۲»، «(٪۷۲)»)، و «۵۰-۳۰-۲۰» چپ‌به‌راست خوانده می‌شود؛ Native اکنون عدد را با جداساز LTR (`\u2066…\u2069`) رسم می‌کند. (۲) جعبهٔ خالی حدود ۴dp بلندتر بود (ارتفاع طبیعی وزیرمتن بیش از `line-height`)؛ سطر عنوان و متن آن اکنون ارتفاع ثابت ۱۵ و ۳۳dp دارند. وزن ظاهری متن نشان سطح در تم روشن کروم کمی کم‌رنگ‌تر دیده می‌شود ولی رنگ computed یکی است (تفاوت ضدّلبه).
- **نتیجه:** پس از اصلاح، `d306ec4` در run 48660490015 ساخت debug سبز بود (artifact `native-screenshots` 16463820395) و درصدها/«۵۰-۳۰-۲۰» مثل مرجع رسم شدند.

## مرحلهٔ ۵l: صفحهٔ فقط-خواندنی «پیامبانک هوشمند» (`zq`)

### ۵l-1: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** کامپوننت `zq` در `067-inline.js` (زبانهٔ `payambank`، گزینهٔ «پیامبانک — استخراج خودکار …» صفحهٔ «بیشتر»)، زبانهٔ پیش‌فرض «صندوق پیامک‌ها» (`inbox`) با `ou` (خواندن `hesabno:payambank:inbox`)، `_0` (حساب بانکی منطبق)، `Ot`/`St`/`te`/`uk`؛ لایه‌های DOM: 105 (برچسب تاریخ کامل `receivedAt`)، 238/240 (قلم اعداد و کوچک‌سازی خودکار متن `font-mono` تا ۷px در یک خط)، 213 (فقط زبانهٔ الگوها)، 009 (صندوق خالی `[]` به جای پیامک‌های نمونه). زبانه‌های «پردازش و تست پیامک» و «الگوهای پیامک» فقط فرم/نوشتن‌اند و در این مرحله فقط ظاهرند.
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (امروز ۱۴۰۵/۰۹/۲۰، تهران) با سرفصل‌های ۵h + سه حساب بانکی (`ملت جاری` با `bankName` «بانک ملت»، دو حساب «بانک سامان») و پنج پیامک (برداشت ثبت‌نشده با متن چندخطی، واریز ثبت‌شده، «بانک شتاب» بی‌تاریخ و بی‌مانده با شناسهٔ عددی، `balance: null` با تاریخ کامل، نوع ناشناخته `transfer`)، چهار فیلتر و پنج جست‌وجو؛ نمای خالی با تومان؛ در `app/src/test/resources/payambank/payambank-reference.json` (ساختار تیره و روشن یکی است؛ `work/ref-5l`). نکته: اسکریپت `000-default-accounts.js` در اولین اجرا حساب‌های بانکیِ استفاده‌نشده را حذف می‌کند؛ مرجع با `hesabno:default_accounts_v2 = "1"` گرفته شد.
- **قواعد (بدون تغییر):** شمار «آماده ثبت» = پیامک‌های با `isRegistered` نادرست (نشان سربرگ «N پیامک آماده ثبت» و نشان زبانه وقتی > ۰)؛ فیلترها `all`/`unregistered`/`expense`/`income` (نوع ناشناخته فقط در «همه» و «آماده ثبت»)؛ جست‌وجو با `toLowerCase` و `includes` روی بانک/شرح/متن خام و `String(amount)` (ارقام لاتین؛ «۱۴۵» پیدا نمی‌کند)؛ مبلغ `(income ? "+" : "-") + Ot(String(amount))` (منفی یا بی‌رقم ← خالی)؛ «مانده: …» وقتی `balance !== undefined` (null صریح ← «مانده:» خالی)؛ `receivedAt || "پیامک بانکی"`؛ حساب منطبق `_0` فقط وقتی دقیقاً یک سرفصل `bank` با `bankName`/نام نرمال‌شده برابر باشد و هرگز برای «شتاب».
- **پیاده‌سازی:** `domain/model/{BankSmsRecord,BankSmsBankAccount,BankSmsFilter,BankSmsCard,BankSmsPageSource,BankSmsPageView}`، `domain/repository/BankSmsPageRepository` (بدون نوشتن)، `domain/usecase/payambank/{BankSmsPageRules,GetBankSmsPageUseCase}`؛ داده: `data/mapper/BankSmsPageMapper` (مقدارهای نامنتظره از `extraJson`: `String(amount)`، `balance: null`، درستی `isRegistered`؛ `bankName` سرفصل) و `data/repository/BankSmsPageRepositoryImpl` (`bank_sms` و `accounts_v5` روی `Dispatchers.IO`)؛ `AppContainer.getBankSmsPage`. شِما تغییری نکرد؛ خواندن پیامک گوشی، مجوز و تبدیل به سند بخشی از این مرحله نیست.
- **ناسازگاری‌های WebView (فقط ثبت، بدون اصلاح):** (۱) جست‌وجو با پیامکی که `bankName` یا `description` ندارد در JS خطای `toLowerCase` می‌دهد (کل صفحه می‌شکند)؛ Native آن را خالی می‌گیرد. (۲) کارت با نوع ناشناخته (مثلاً `transfer`) قرمز و «-» است ولی هیچ‌کدام از «واریز»/«پرداخت» فعال نیست. (۳) `Ot` مبلغ اعشاری را با حذف نقطه بزرگ نشان می‌دهد (`1450000.5` ← «۱۴،۵۰۰،۰۰۵») و مبلغ منفی را خالی. (۴) نام بانک تکراری (دو سرفصل «بانک سامان» یا «ملت» + `bankName` «بانک ملت») هیچ حسابی نشان نمی‌دهد. (۵) زیرعنوان سربرگ در ۳۹۳px پنهان است (`p` با کلاس پنهان‌شده در لایه‌های CSS) و دکمهٔ «پاک‌سازی» فقط آیکون دارد (`hidden sm:inline`).
- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** `String(عدد توان‌دار)` (مثلاً `1.5e21`) از متن JSON خوانده می‌شود نه قالب JS؛ `bankName`/`rawText`/`receivedAt` غیررشته نادیده گرفته می‌شود.
- **آزمون‌ها:** `BankSmsPageRulesTest` (هر دو نمای مرجع: سربرگ، نشان‌ها، زبانه‌ها، فیلترها، ابزارها، کارت‌ها با بانک/تاریخ/دکمهٔ فعال/مبلغ و رنگ/مانده/متن خام/وضعیت/حساب/دکمهٔ ثبت/کم‌رنگی ثبت‌شده، جعبهٔ خالی؛ چهار فیلتر و پنج جست‌وجوی مرجع؛ `Ot`؛ نگاشت مقدارهای نامنتظره؛ برچسب 105؛ use case فقط می‌خواند).

### ۵l-2: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `zq` (زبانهٔ «صندوق پیامک‌ها») با لایه‌های 105/238/240 و computed style تیره/روشن DOM آن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۵l-1) در نماهای «صندوق» و «خالی» (`work/ref-5l`: `sms-*.png`، `sms-empty-*.png`، `colors-sms*.txt`، `NOTES-5l.md`).
- **پیاده‌سازی:** `ui/feature/payambank/`: `PayambankScreen` (سربرگ ۶۷dp با `ArrowRight`، `MessageSquareText` و «پیامبانک هوشمند» ۱۵/۹۰۰ و نشان «N پیامک آماده ثبت»؛ نوار سه زبانه با نشان شمار؛ «جستجو»، فیلترهای «همه/آماده ثبت/برداشت/واریز»، «دریافت از گوشی» (`RefreshCw`) و دکمهٔ آیکونی «خالی کردن صندوق»؛ کارت هر پیامک با دایرهٔ `Building2` سبز/قرمز، بانک و برچسب تاریخ، دکمه‌های «واریز/پرداخت» با تیک، مبلغ ±، برچسب ارز و «مانده: …»، کادر متن خام (هم‌اندازهٔ متن؛ متن رقم‌دار بلند مثل 240 یک‌خطی با قلم کوچک‌شده تا ۷ و بریده)، وضعیت «در انتظار ثبت»/«ثبت شده ✓»، حساب منطبق (`Landmark`)، حذف و «ثبت تراکنش»/«ثبت مجدد سند»؛ پیامک ثبت‌شده با شفافیت ۰٫۸؛ جعبهٔ خالی)، `PayambankPalette` (`Dark`/`Light`)، `PayambankUiState`، `PayambankUnwiredAction` و `PayambankViewModel` (یک‌بار خواندن؛ فیلتر و جست‌وجو فقط در حافظه؛ جداکنندهٔ `uk()` از `hesabno:numFormat`). آیکون‌های `FileText` و `RefreshCw` به `LucideIcon` اضافه شدند.
- **پیش‌نمایش debug:** `SCREEN_PAYAMBANK`؛ در «بیشتر» بومی، گزینهٔ «پیامبانک» (`payambank`) این صفحه را باز می‌کند؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. مثل WebView نوار پایین ندارد. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` و هیچ نوشتنی):** زبانهٔ «پردازش و تست پیامک» (تحلیل متن با `T1`، جای‌گذاری از حافظه، افزودن به صندوق)، زبانهٔ «الگوهای پیامک» (فرم الگو و حذف الگوی سفارشی، `hesabno:payambank:custom_patterns`)، «دریافت از گوشی» (`__hesabnoSyncDeviceBankSms`، مجوز و خواندن پیامک اندروید — مرحلهٔ ۷)، «خالی کردن صندوق» (با `confirm`)، تغییر نوع «واریز/پرداخت»، تغییر دستی وضعیت ثبت، حذف پیامک، «ثبت تراکنش»/«ثبت مجدد سند» (فرم ثبت پیش‌پر با مبلغ و حساب منطبق؛ اسکریپت 119)، «بارگذاری پیامک‌های تستی شتاب» (بازنشانی صندوق با `ou()`). بنا بر تصمیم داده، نوشتن Native این‌ها فقط در پایگاه دادهٔ پیش‌نمایش خواهد بود.
- **انحراف‌ها و محدودیت‌ها:** (۱) نقطهٔ `animate-ping` نشان سربرگ رسم نمی‌شود (فقط جایش)؛ سایه‌ها، hover و transition هم. (۲) قلم تک‌فاصلهٔ `font-mono` (238) جدا اعمال نشده است. (۳) فشرده شدن آیکون‌های زبانه در flex (۱۰٫۹/۱۳٫۶/۱۰٫۷px) با اندازهٔ ثابت بازتولید شده است. (۴) مثل صفحه‌های قبلی محتوای Robolectric به اندازهٔ inset نوار وضعیت پایین‌تر است و عرض محتوا ۳۶۳dp (WebView ۳۵۸px به‌خاطر نوار اسکرول).
- **آزمون‌ها:** `PayambankViewModelTest` (متن‌های مرجع، فیلتر و جست‌وجو، refresh، تومان و تم؛ هیچ نوشتن در `stored_values` و فقط خواندن مخزن) و `PayambankScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `payambank-dark.png`، `payambank-light.png`، `payambank-empty-dark.png`، `payambank-empty-light.png` در artifact `native-screenshots`؛ رنگ صفحه، متن‌ها، فیلتر و رویدادهای وصل‌نشده).
- **مقایسهٔ تصویری CI (run 48669346589، artifact `native-screenshots` 16465868083؛ کنار هم در `work/ref-5l/native/cmp-*.png`):** سربرگ، نشان، زبانه‌ها، ابزارها، کارت‌ها (رنگ‌ها، دکمه‌های نوع، مبلغ/مانده، وضعیت، حساب منطبق، دکمهٔ ثبت) و جعبهٔ خالی با مرجع منطبق بود. اصلاح‌ها: (۱) «الگوهای پیامک» در Native یک‌خطی بود؛ عرض متن هر زبانه اکنون همان عرض WebView است تا دوخطی شود. (۲) متن خام بلند در WebView با قلم `font-mono` سنجیده می‌شود و به کف ۷px می‌رسد و کادر تمام‌عرض می‌ماند؛ Native اکنون با قلم تک‌فاصله می‌سنجد و کادر کوچک‌شده را تمام‌عرض رسم می‌کند (حروف با وزیرمتن). همچنین آزمون تم روشن روی دو دکمهٔ «ثبت مجدد سند» اصلاح شد (`af0aee0`).
- **نتیجه پس از اصلاح (`8e5372b`/`7854c6f`، run 48670525391، artifact `native-screenshots` 16466394433؛ `work/ref-5l/native/cmp2-*.png`):** ساخت debug و آزمون‌های JVM سبز؛ کادر متن خام بلند اکنون تمام‌عرض است. **باقی‌ماندهٔ تصویری (کار بعدی کوچک):** (۱) «الگوهای پیامک» در Robolectric هنوز یک‌خطی رسم می‌شود (متریک قلم Robolectric کمی باریک‌تر از Chromium است؛ پیشنهاد: شکستن صریح برچسب‌های زبانه به دو خط). (۲) متن خام دوم (واریز بانک ملی) در Native دوخطی با قلم کوچک است در حالی که WebView یک‌خطی و بریده در ۷px است (تشخیص «جا نمی‌شود» با قلم تک‌فاصلهٔ Robolectric متفاوت است؛ پیشنهاد: آستانهٔ عرض را با ضریب پهنای `font-mono` Chromium تنظیم کرد).
- **اصلاح دو اختلاف باقی‌مانده (۵l-2، ۱۴۰۵/۰۹/۲۰):** (۱) هر سه برچسب زبانه در Chromium دوخطی‌اند («صندوق | پیامک‌ها» ۷۴٫۵px، «پردازش و تست | پیامک» ۹۸٫۲px، «الگوهای | پیامک» ۶۷٫۱px در برابر جای ۶۶٫۸px — فقط ۰٫۳px بیشتر، پس به متریک قلم حساس است). اکنون شکستن خط صریح در همان نقطهٔ WebView رسم می‌شود و متن معنایی (برای دسترس‌پذیری و آزمون‌ها) همان برچسب یک‌خطی است. (۲) علت واقعی اختلاف متن خام: در WebView با `html[data-font=vazirmatn]`، `--font-mono` خودِ «Vazirmatn» است با `font-feature-settings: "tnum" 1` (۰۱۰-core-base.css)، نه قلم تک‌فاصلهٔ سیستم. سنجش با HarfBuzz روی `vazirmatn_regular.ttf`: متن یک‌خطیِ «بانک ملت» در ۱۱٫۲۵px با tnum ۴۸۴٫۴px و در ۷px ۳۰۱٫۴px؛ «بانک ملی» ۵۰۹٫۱px و در ۷px ۳۱۶٫۸px (بدون tnum: ۴۴۲٫۸ و ۴۶۷٫۳px). یعنی در WebView «بانک ملت» حدود ۷px جا می‌شود ولی «بانک ملی» در کف ۷px هم جا نمی‌شود و بریده است — دقیقاً همان مرجع. Native اکنون متن خام را با همان قلم (وزیرمتن + `fontFeatureSettings = "tnum"`) هم می‌سنجد و هم رسم می‌کند و `FontFamily.Monospace` حذف شد. نتیجهٔ CI روی `40676fa` (run 48719228967، artifact `native-screenshots` 16489387321): ساخت debug سبز؛ هر سه زبانه دوخطی شدند و متن «بانک ملی» یک‌خطی در ۷px و بریده رسم شد، اما بریدگی از سمت راست (آغاز متن) بود. در WebView کادر `rtl` با `nowrap`/`overflow: hidden` انتهای متن را از چپ می‌برد؛ پس متنِ پهن‌تر از کادر اکنون با `wrapContentWidth(Start, unbounded)` از راست چیده و کادر `clipToBounds` می‌شود.
- **نتیجهٔ نهایی ۵l-2 (`3efdf73`، run 48721781147، هر دو job سبز؛ artifact `native-screenshots` 16490877023):** زبانه‌ها دوخطی مثل WebView؛ متن خام «بانک ملت» یک‌خطی و کامل، «بانک ملی» یک‌خطی در ۷px با آغاز متن در راست و انتهای بریده در چپ («…تسویه پروژه ط»)، مطابق مرجع؛ تیره و روشن. اختلاف تصویری باقی‌مانده‌ای برای ۵l ثبت نشده است.
- **یادداشت برای بخش‌های بعدی:** هر جا WebView کلاس `font-mono` دارد (مبالغ، شماره‌ها)، قلم وزیرمتن با `tnum` است؛ Native باید `fontFeatureSettings = "tnum"` را هم داشته باشد تا عرض و کوچک‌سازی 240 یکی شود.

## بند ۳ (فاز الف): صفحهٔ فقط-خواندنی «دوره‌ای و میانبرهای سریع» (`Aq` + `P9`)

### ۳-۱: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** گزینهٔ «دوره‌ای و میانبرهای سریع» صفحهٔ «بیشتر» (`onOpenRecurring` ← مسیر `recurring`) کامپوننت `Aq` («تراکنش‌های دوره‌ای») را باز می‌کند و زبانهٔ «میانبرهای سریع» نوار مشترک `__HesabnoRecurringShortcutTabs` مسیر `shortcuts` یعنی `P9` («مدیریت میانبرها»؛ همان مقصد «تنظیم میانبرها» خانه) را؛ هر دو در `067-inline.js` با `Rt`/`Ma`/`St`/`hk`/`Ze`/`F0`/`Ot`/`Kr`/`te`. لایه‌های DOM مؤثر: 069 (لوگوی ۱۸px کنار متنی که دقیقاً «بانک X» است، یعنی حساب کارت دوره‌ای غیرانتقال) و 238 (`font-mono` اعداد). 065 فقط یک مهاجرت دادهٔ یک‌باره هنگام بارگذاری است (دستهٔ میانبر «شارژ ساختمان») و در دادهٔ مهاجرت‌شده از قبل اعمال شده؛ زیرعنوان‌های سربرگ هر دو صفحه در ۳۹۳px پنهان‌اند. فرم `Eq` (تعریف/ویرایش قاعده)، فرم میانبر، پنجرهٔ حذف میانبر و انتخابگر `Mr` فقط نوشتن‌اند.
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (امروز ۱۴۰۵/۰۹/۲۰، تهران، `hesabno:fontFamily = vazirmatn`) با ۱۲ قاعده (هر هفت تناوب و تناوب ناشناخته `custom`، سررسید گذشته/امروز/آینده، تاریخ با ارقام فارسی، متوقف، `completed` با سقف پرشده، بی‌وضعیت و بی‌تاریخ، دو انتقال، مبلغ ۱٬۰۰۰٬۰۰۱ برای گرد کردن) در پنج فیلتر و ۶ میانبر (فعال/غیرفعال، درآمد/هزینه/انتقال/بی‌نوع، بی‌مبلغ، مبلغ منفی، مبلغ با ارقام فارسی و «٬»، نام بلند)، نمای خالی با تومان، نمای تومان، و رفتارهای خراب (`quirks`: قاعدهٔ بی‌مبلغ، انتقال بی‌طرف، نوع ناشناخته) در `app/src/test/resources/recurring/recurring-reference.json` (ساختار تیره و روشن یکی است؛ `work/ref-item3`: `extract.cjs`، `quirks.cjs`).
- **قواعد (بدون تغییر):** فیلتر `j` («متوقف‌شده» فقط `paused`، متوقف فقط در «همه» هم دیده می‌شود، بقیه با `type`)؛ جمع ماهانه با ضریب تناوب (روزانه ×۳۰، هفتگی ×۴، دوهفته ×۲، فصلی ÷۳، شش‌ماهه ÷۶، سالانه ÷۱۲، بقیه ×۱) و `F0` (گرد کردن نیم‌به‌بالا)؛ سررسید = `nextDueDate <= امروز` (رشته‌ای خام) یا `Ma` (ارقام فارسی→لاتین)؛ کارت: نشان/رنگ/علامت «−/+/⇄» با `type`، «سرفصل: …»، حساب یا «مبدأ ← مقصد»، `hk` و « (روز N)» (فقط وقتی `dayOfMonth` truthy)، «اجرا شده: N از M|بار». میانبرها: همه به ترتیب اصلی، زیرنویس `Ot(amount) Kr() · سرفصل: to · حساب: from`، دکمهٔ بالا/پایین اولی/آخری غیرفعال، غیرفعال با شفافیت ۰٫۵.
- **پیاده‌سازی:** `domain/model/{RecurringRuleRecord,RecurringFilter,RecurringKind,RecurringCard,RecurringPageView,RecurringPageSource,ShortcutRecord,ShortcutRow,ShortcutRowKind,ShortcutsPageView}`، `domain/repository/RecurringPageRepository` (بدون متد نوشتن)، `domain/usecase/recurring/{RecurringPageRules,ShortcutPageRules,GetRecurringPageUseCase}` (لوگوها با `BankLogoRepository` مثل ۵i)؛ داده: `data/mapper/RecurringPageMapper` (مبلغ اعشاری/رشته‌ای، `dayOfMonth`/`maxExecutions` truthy، `enabled` غیربولی و مبلغ عددی میانبر از `extraJson`) و `data/repository/RecurringPageRepositoryImpl` (فقط `getAll` جدول‌های `recurring_rules` و `shortcuts` روی `Dispatchers.IO`)؛ `AppContainer.getRecurringPage`. شِما تغییری نکرد.
- **آزمون‌ها:** `RecurringPageRulesTest` (پنج فیلتر، خالی و تومان در برابر مرجع: جمع‌ها، بنر، برچسب/شمار و فعال بودن فیلترها، و برای هر کارت آیکون، نشان‌ها، سرفصل، حساب و لوگو، مبلغ، تناوب، سررسید و رنگش، «سررسید شده»، اجرا، دکمهٔ ثبت و آیکون توقف/پخش؛ میانبرها: نام، فعال بودن، عنوان کلید، دکمه‌های جابه‌جایی، نشان/آیکون، زیرنویس؛ ضریب‌های تناوب؛ نگاشت مقدارهای نامنتظره؛ use case فقط دو خواندن و لوگوها). هر انحراف عمدی از مرجع در خود آزمون با «اصلاح N» علامت خورده و رفتار WebView همان‌جا هم assert می‌شود (مستند).

#### اصلاحات اشکال‌های WebView در Native (به درخواست صاحب پروژه، ۱۴۰۵/۰۹/۲۰)

به دستور صاحب پروژه اشکال‌های WebView این دو صفحه به Kotlin منتقل نشدند و **فقط در سمت Native** (`RecurringPageRules`/`ShortcutPageRules`) اصلاح شدند؛ WebView، شاخهٔ `main`، شِما و دادهٔ ذخیره‌شده دست نخورده‌اند. مرجع JSON همان خروجی WebView است.

1. **نوع ناشناخته ← خرابی کل برنامه.** WebView: جدول `B[E.type]` فقط `expense/income/transfer` دارد؛ قاعده‌ای با نوع دیگر (مثلاً از پشتیبان قدیمی) `Cannot read properties of undefined (reading 'badgeColor')` می‌دهد و **کل برنامه سفید می‌شود** (مرجع `quirks.unknownType`). Native: کارت خنثی (رنگ‌های خاکستری نشان «متوقف شده»، آیکون `Repeat2`، نشان «نامشخص»، بدون علامت) و در هیچ جمعی نمی‌آید. آزمون: `fix1UnknownTypeRendersANeutralCard`.
2. **مبلغ گم‌شده جمع ماهانه را صفر می‌کرد.** WebView: `undefined * ضریب` = `NaN` و کل «هزینه‌ها/درآمدهای ماهانه دوره‌ای» «۰ ریال» می‌شود (مرجع `quirks.noAmount`: یک قاعدهٔ بی‌مبلغ کنار اجارهٔ ۱٬۰۰۰٬۰۰۰ ⇒ «۰ ریال»). Native: قاعدهٔ بی‌مبلغ صفر سهم دارد (۱٬۰۰۰٬۰۰۰ ریال) و کارتش «− ۰ ریال». همچنین مبلغ رشته‌ای که JS با `+` رشته‌ای به هم می‌چسباند، عدد خوانده می‌شود. آزمون: `fix2And3MissingAmountAndTransferSides`.
3. **«undefined ← undefined».** WebView برای انتقال بی‌`fromAccount`/`toAccount` متن خام `undefined` نشان می‌دهد. Native: طرف گم‌شده خالی (« ← »). همان آزمون.
4. **شمارندهٔ فیلتر با فهرست نمی‌خواند.** WebView: «هزینه‌ها (۷)» قاعدهٔ متوقف را هم می‌شمارد ولی فهرست «هزینه‌ها» آن را نشان نمی‌دهد (۶ کارت). Native: هر شمارنده = اندازهٔ فهرست همان فیلتر («هزینه‌ها (۶)»). آزمون: `everyRecurringFilterMatchesWebViewReference` (علامت «اصلاح ۴») و `monthlySumsUseTheFrequencyFactors`.
5. **وضعیت تهی.** ویجت خانه (`GetHomeQuickListsUseCase`، همان `status === "active" || !status` WebView) قاعدهٔ بی‌وضعیت را فعال می‌داند ولی `Aq` آن را از جمع ماهانه و بنر سررسید حذف می‌کرد در حالی که کارتش مثل فعال (با «ثبت نوبت جاری» و توقف) رسم می‌شد. Native: فعال = `status` تهی یا `active` در هر دو. آزمون: `fix5EmptyStatusIsActive`. (در دادهٔ مرجع تنها قاعدهٔ بی‌وضعیت یک انتقال بی‌تاریخ است، پس جمع‌ها و بنر مرجع تغییری نکردند.)
6. **قاعدهٔ بی‌تاریخ «سررسید شده».** WebView: `Ma(undefined)` = `"" < امروز` ⇒ کارت بی‌`nextDueDate` با حاشیهٔ کهربایی، تاریخ خالی و «سررسید شده» (و اگر فعال باشد در بنر). Native: بی‌تاریخ سررسید نیست. آزمون: علامت «اصلاح ۶» و `fix6And7DueAndCompleted`.
7. **قاعدهٔ `completed`.** WebView: پس از رسیدن به `maxExecutions`، `U` وضعیت را `completed` می‌کند ولی کارت همچنان «ثبت نوبت جاری» (که اجرای اضافه از سقف ثبت می‌کرد)، دکمهٔ توقف (که `completed` را به `paused`/`active` برمی‌گرداند) و «سررسید شده» دارد. Native: بدون دکمهٔ ثبت و توقف و هرگز سررسید نیست (ویرایش و حذف می‌مانند). آزمون: علامت «اصلاح ۷» و `fix6And7DueAndCompleted`.
8. **میانبر انتقال «هزینه».** WebView `P9` فقط درآمد/غیردرآمد می‌شناسد؛ میانبر `transfer` (که خانه آبی با `ArrowLeftRight` و فرم ثبت انتقال نشانش می‌دهد) این‌جا «هزینه» با رنگ رز است. Native: «انتقال» آبی با `ArrowLeftRight`. آزمون: علامت «اصلاح ۸» در `shortcutsMatchWebViewReference`.
9. **مبلغ نامعتبر «  ریال».** WebView: `amount ? Ot(amount) + " " + Kr() : "مبلغ متغیر"`؛ مبلغی که `Ot` خالی می‌کند (منفی یا بی‌رقم) فقط « ریال» می‌شود. Native: «مبلغ متغیر» (همان معنای مبلغ خالی در فرم). آزمون: علامت «اصلاح ۹».

- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** `id` گم‌شده کلید خالی می‌گیرد؛ `String(عدد توان‌دار)` از متن JSON خوانده می‌شود.
- **تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، اصلاح Native، `54e9d08`):** میانبر **بی‌نوع** (دادهٔ قدیمی؛ فرم همیشه `type` می‌نویسد) در WebView `P9` «هزینه» با آیکون رز `TrendingDown` است ولی ویجت خانه آن را «میانبر» کهربایی با `Zap` نشان می‌دهد و لمسش پنجرهٔ انتخاب نوع را باز می‌کند — یک داده، دو معنا. صاحب پروژه رفتار **ویجت خانه** را همه‌جا معیار گرفت. Native: `ShortcutPageRules` برای `type` تهی یا ناشناخته (همان `else -> Other` در `HomeFormatter.shortcuts`) `ShortcutRowKind.OTHER` با نشان «میانبر» و ردیف کهربایی `Zap` می‌سازد (`RecurringPalette.ShortcutOther`: تیره `amber-500/15`، `amber-500/25`، `amber-400`، نشان `amber-500/20` + `amber-300`؛ روشن همان کهربایی‌های بنر/نشان «سررسید شده» تم `pg`)؛ `expense` صریح همچنان «هزینه». انتخاب نوع فقط کار لمس در خانه است و صفحهٔ میانبرها لمس «استفاده» ندارد. آزمون‌ها: `shortcutsMatchWebViewReference` (مرجع WebView «هزینه»/`lucide-trending-down`/رز برای ردیف بی‌نوع به‌عنوان سند assert می‌شود)، `untypedShortcutIsAmberShortcutLikeHome` (بی‌نوع، `""`، نوع ناشناخته ⇒ «میانبر»؛ `expense` ⇒ «هزینه»)، `RecurringViewModelTest` (ردیف پنجم `OTHER`) و `RecurringScreenScreenshotTest` (نشان «میانبر» در `shortcuts-dark.png`).

### ۳-۲: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `Aq`/`P9` و نوار `__HesabnoRecurringShortcutTabs` با computed style تیره/روشن DOM در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۳-۱) در نماهای «دوره‌ای»، «میانبرهای سریع» و هر دو خالی (`work/ref-item3`: `recurring-*.png`، `shortcuts-*.png`، `*-empty-*.png`، `c-*.txt` با رنگ‌های sRGB، `filters.cjs` برای رنگ فیلترهای فعال).
- **پیاده‌سازی:** `ui/feature/recurring/`: `RecurringScreen` (یک صفحه با دو زبانه، چون در WebView دو مسیر با نوار زبانهٔ مشترک‌اند — «دوره‌ای»: سربرگ با `ArrowRight` و «تراکنش‌های دوره‌ای» ۱۶٫۸۷۵/۹۰۰ و دکمهٔ گرادیانی «تعریف جدید»؛ نوار زبانه (بنفش/کهربایی)؛ دو کارت جمع ماهانه با `TrendingDown`/`TrendingUp`؛ بنر کهربایی `CircleAlert` «N تراکنش دوره‌ای آماده ثبت یا سررسید شده‌اند.»؛ پنج فیلتر با اسکرول افقی و رنگ فعال هر نوع؛ کارت قاعده با جعبهٔ آیکون، عنوان، نشان نوع و «متوقف شده»، «سرفصل: …» (چندخطی مثل flex)، «·»، لوگوی بانک 069 و حساب، مبلغ ± و تناوب، جعبهٔ «سررسید بعدی:» با `Calendar`، تاریخ کهربایی/عادی، «سررسید شده» و «اجرا شده: …»، پایین کارت با «ثبت نوبت جاری» (`Zap`) و توقف/پخش، ویرایش، حذف؛ جعبهٔ خالی با `Repeat2` و «تعریف اولین تراکنش دوره‌ای» — «میانبرهای سریع»: «مدیریت میانبرها» ۱۸٫۷۵/۹۰۰ و «میانبر جدید» زمردی؛ جعبهٔ آبی `Zap`؛ ردیف میانبر با `GripVertical`، جعبهٔ آیکون، نام و نشان، زیرنویس یک‌خطی، کلید فعال‌سازی، بالا/پایین، ویرایش و حذف؛ جعبهٔ خالی خط‌چین)، `RecurringPalette` (`Dark`/`Light`، قاعدهٔ `pg`)، `RecurringUiState`، `RecurringCardUi`، `RecurringTab`، `RecurringUnwiredAction` و `RecurringViewModel` (یک‌بار خواندن؛ زبانه و فیلتر در حافظه؛ `Ze` با `hesabno:numFormat` و `hesabno:currency`). آیکون‌های تازهٔ lucide از DOM: `Pause`، `Play`، `GripVertical`. همهٔ متن‌های عددی (`font-mono` در WebView) با `fontFeatureSettings = "tnum"`.
- **پیش‌نمایش debug:** `SCREEN_RECURRING`؛ «بیشتر» بومی ← «دوره‌ای و میانبرهای سریع» (زبانهٔ «دوره‌ای»)؛ در خانه کارت‌ها/«مشاهده سررسیدها» (`HomeAction.Recurring`) زبانهٔ «دوره‌ای» و «تنظیم میانبرها» (`HomeAction.ShortcutSettings`) زبانهٔ «میانبرهای سریع» را باز می‌کنند (همان `onOpenRecurring`/`onManageShortcuts` WebView؛ پیش از این وصل نبودند). دکمهٔ برگشت مثل `onBack: () => s("more")` به «بیشتر» می‌رود و Back سیستم به صفحهٔ مبدأ («بیشتر» یا خانه). مثل WebView نوار پایین ندارد. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` و هیچ نوشتنی):** «تعریف جدید»/«تعریف اولین تراکنش دوره‌ای» (فرم `Eq`)، «ثبت نوبت جاری» (`U`: سند تازه + به‌روزرسانی `nextDueDate`/`totalExecutions`/وضعیت)، توقف/فعال‌سازی (`P`)، ویرایش قاعده، حذف قاعده (`I`، بی‌تأیید در WebView)، «میانبر جدید» و ویرایش میانبر (فرم میانبر با انتخابگر `Mr`)، کلید «فعال در داشبورد» (`z`)، حرکت به بالا/پایین (`_`)، حذف میانبر (پنجرهٔ «حذف میانبر؟»). بنا بر تصمیم داده، نوشتن Native این‌ها فقط در پایگاه دادهٔ پیش‌نمایش خواهد بود.
- **انحراف‌ها و محدودیت‌ها:** (۱) `animate-pulse` نشان «سررسید شده» رسم نمی‌شود (Native شفافیت کامل؛ مرجع در لحظهٔ عکس ≈۰٫۵۶ بود). (۲) سایه‌ها، hover/active و transition رسم نمی‌شوند. (۳) مثل صفحه‌های قبلی، عرض محتوای Native ۳۶۳dp است (WebView ۳۵۸px به‌خاطر نوار اسکرول) پس چند متن کوتاه‌شده/چندخطی کمی جای دیگری می‌شکنند، و محتوای Robolectric حدود ۲–۳dp پایین‌تر است. (۴) رنگ‌های کارت «نامشخص» (اصلاح ۱) و ردیف میانبر «انتقال» (اصلاح ۸) در WebView وجود ندارند و از نشان «متوقف شده» و کارت انتقال دوره‌ای گرفته شده‌اند. (۵) ردیف «پرداخت منفی» مرجع در Native زیرنویس بلندتر «مبلغ متغیر …» دارد (اصلاح ۹)، پس کلیدش طبق همان قاعدهٔ flex کمی جمع‌تر است.
- **آزمون‌ها:** `RecurringViewModelTest` (جمع‌ها، بنر، شمار فیلترها، متن مبلغ و لوگو، فیلتر «متوقف‌شده»، زبانهٔ میانبرها با اصلاح‌های ۸ و ۹، `open`، تومان و تم؛ هیچ نوشتن در `stored_values` و فقط خواندن مخزن) و `RecurringScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `recurring-dark.png`، `recurring-light.png`، `shortcuts-dark.png`، `shortcuts-light.png`، `recurring-empty-{dark,light}.png`، `shortcuts-empty-{dark,light}.png` در artifact `native-screenshots`؛ رنگ صفحه، متن‌ها و رویدادهای زبانه/فیلتر/وصل‌نشده).
- **مقایسهٔ تصویری CI (run 48729828844 روی `8f4c295`، artifact `native-screenshots` 16494676594؛ کنار هم در `work/ref-item3/native/cmp-*.png`):** سربرگ‌ها، نوار زبانه، کارت‌های جمع، بنر، فیلترها، کارت‌های قاعده (رنگ نوع، نشان‌ها، لوگوی بانک، مبلغ/تناوب، جعبهٔ سررسید، پایین کارت، دکمهٔ حذف صورتی تم روشن) و ردیف‌های میانبر در هر دو تم با مرجع منطبق بود. دو اختلاف اصلاح شد (`c22bf8b`): (۱) کلید فعال‌سازی میانبر در WebView `w-10` (۳۷٫۵px) است و فقط وقتی متن ردیف جا نمی‌شود تا ۲۴٫۵px (دایره) جمع می‌شود — Native همیشه دایره بود؛ اکنون یک `Layout` همان تقسیم flex-shrink را انجام می‌دهد (ردیف کوتاه ⇒ کلید کشیده). (۲) جعبه‌های خالی حدود ۳–۴dp بلندتر بودند (ارتفاع طبیعی وزیرمتن)؛ متن‌ها اکنون ارتفاع ثابت ۱۵ و ۳۳dp دارند.
- **نتیجهٔ نهایی بند ۳ (`c22bf8b`، run 48731052440، هر دو job سبز؛ artifact `native-screenshots` 16494054074؛ `work/ref-item3/native2/cmp-*.png`):** کلید کشیدهٔ ردیف کوتاه و دایرهٔ ردیف‌های بلند مثل WebView، جعبه‌های خالی هم‌ارتفاع مرجع؛ تیره و روشن. پیش از آن ۳-۱ (`c3c8b02`، run 48728905513) و ۳-۲ (`8f4c295`، run 48729828844) هم هر دو job سبز بودند. اختلاف تصویری باقی‌مانده‌ای جز موارد «انحراف‌ها» ثبت نشده است.

## گذر ناسازگاری‌های WebView (پس از بند ۳، ۱۴۰۵/۰۹/۲۰)

به دستور صاحب پروژه همهٔ ناسازگاری‌هایی که بخش‌های قبلی این ممیزی «فقط ثبت» کرده بودند دوباره بررسی شد. قاعده همان قاعدهٔ بند ۳ است: اشکال WebView به Kotlin منتقل نمی‌شود؛ اگر رفتار درست روشن است (خرابی، NaN، متن undefined، شمارنده‌ای که با فهرستش نمی‌خواند، …) **فقط در Native** اصلاح می‌شود، آزمون/مرجع WebView به‌عنوان سند می‌ماند و آزمون Native رفتار اصلاح‌شده را قفل می‌کند. WebView، شاخهٔ `main`، شِما (نسخه همچنان ۱) و دادهٔ ذخیره‌شده دست نخورده‌اند. هر جا رفتار درست دو تفسیر معقول دارد یا به قاعدهٔ حسابداری (مانده/دفترکل قفل‌شده با آزمون تفاضلی در برابر `src/domain/ledger.js`) می‌رسد، اصلاح نشد و سؤال باز صاحب پروژه شد.

### اصلاح‌شده در Native

| # | بخش | WebView (چرا اشکال است) | Native | آزمون |
|---|---|---|---|---|
| ۱ | ۵k بودجه | فرم `Dq` سال/ماه را رشته می‌نویسد و `Mq` با `===` رشته‌ای مقایسه می‌کند؛ بودجه‌ای با سال/ماه **عددی** (پشتیبان یا ویرایش دستی) هرگز دیده نمی‌شود، با این‌که داده سالم است. | `BudgetPageMapper` مقدار عددی ستون را هم به رشته می‌خواند و `BudgetPageRules.visible`/`samePart` سال و ماه را عددی مقایسه می‌کند (ارقام فارسی هم؛ `"9"` = `"09"`؛ متن غیرعددی فقط برابری رشته‌ای). بودجهٔ ۵۰۷ مرجع («عددی …»، خوراک، سقف ۹۰۰٬۰۰۰) کارت هفتم با ۱۴۳٪ است؛ «۷ مورد». | `stringPeriodIsReadFromExtraJsonAndFix1NumericPeriodIsVisible`، `checkView` (مرجع WebView بدون کارت‌های دورهٔ عددی)، `BudgetsViewModelTest`، `BudgetsScreenScreenshotTest` |
| ۲ | ۵k بودجه | طول ماه `C <= 6 ? 31 : C <= 11 ? 30 : 29` کبیسه را نمی‌شناسد؛ در اسفند سال کبیسه «روز باقیمانده» یک روز کم و سقف روزانه بیش از واقع است. | `BudgetPageRules.monthLength(year, month)` با `JalaliCalendar.daysInMonth` (اسفند ۱۴۰۳ = ۳۰)؛ `monthLength(month)` WebView برای سند مانده. | `fix2LeapEsfandHasThirtyDays` (۱۴۰۳/۱۲/۲۹: ۲ روز، WebView ۱) |
| ۳ | ۵l پیامبانک | جست‌وجو با پیامکی که `bankName` یا `description` ندارد خطای `toLowerCase` of undefined می‌دهد و **کل صفحه می‌شکند**. | فیلد گم‌شده خالی است (پیش از این گذر هم چنین بود؛ اکنون آزمون و ثبت دارد). | `fixesForSearchAmountsAndBalance` |
| ۴ | ۵l پیامبانک | مبلغ گم‌شده در جست‌وجو متن `"undefined"` است، پس «und» آن پیامک را پیدا می‌کند. | مبلغ گم‌شده خالی. | همان |
| ۵ | ۵l پیامبانک | پیامک با نوع نه `income` نه `expense` (مثلاً `transfer`) قرمز و «-» مثل برداشت است در حالی که هیچ‌کدام از «واریز/پرداخت» فعال نیست. | کارت خنثی: `BankSmsCard.neutral`، مبلغ بی‌علامت، رنگ `PayambankPalette.Neutral` (خاکستری‌های همین صفحه؛ در WebView وجود ندارد). | `checkView` (مرجع «-۵۰۰،۰۰۰» رز به‌عنوان سند)، `referenceExercisesTheQuirks` |
| ۶ | ۵l پیامبانک | `Ot` نقطهٔ اعشار را حذف می‌کند (`1450000.5` ← «۱۴،۵۰۰،۰۰۵»، ده برابر) و مبلغ منفی را خالی می‌نویسد. | `BankSmsPageRules.amountDigits`: عدد (ارقام فارسی، «,»/«٬»، «.»/«٫»، توان) گرد نیم‌به‌بالا و قدرمطلق (علامت از نوع)؛ متن غیرعددی مثل `Ot`. `ot` خود WebView برای میانبرها و سند می‌ماند. | `fixesForSearchAmountsAndBalance`، `otFollowsJs` (WebView) |
| ۷ | ۵l پیامبانک | `balance: null` (یا بی‌رقم) «مانده:» خالی می‌نویسد؛ ماندهٔ منفی هم خالی. | سطر مانده نشان داده نمی‌شود؛ ماندهٔ منفی با «-»؛ صفر «۰». | همان، `checkView` |
| ۸ | ۵ب-۲الف خانه | یک چک در جریان یا قسط pending/overdue بی‌مبلغ `N += amount` را NaN می‌کند و کل «طلب از اشخاص» / «بدهی و اقساط» نوار اشخاص (و «مانده اقساط» ویجت وام‌ها) «۰» می‌شود. | `GetHomeCardsUseCase` مبلغ گم‌شده را صفر می‌گیرد و بقیه را جمع می‌زند (هم‌سو با «قسط بی‌مبلغ = ۰» صفحهٔ وام‌ها در ۵j). مانده‌های سرفصل اشخاص (دفترکل) دست نخورد. | `missingAmountsCountAsZeroInsteadOfJavaScriptNaN` |
| ۹ | ۵ب-۳ب خانه | برش نمودار دایره‌ای با درصد منفی یا NaN یک `stroke-dasharray` نامعتبر است که **کل حلقه** را با رنگ آن برش روی بقیه می‌کشد؛ NaN شروع برش‌های بعدی را هم صفر می‌کند. | `HomeFormatter.categoryDonut`: برای آن برش کمانی رسم نمی‌شود (`DonutSliceUi.sweep` دیگر null نیست) و برش‌های بعدی پشت برش‌های مثبت قبلی می‌آیند. | `categoryDonutGeometryAndTexts`، `categoryDonutNegativeSliceDrawsNothing` |
| ۱۰ | ۵ب-۳ خانه | درصد NaN (جمع دوره NaN به‌خاطر سند با مبلغ نامعتبر) در ردیف‌های نمودار افقی و دایره‌ای «NaN٪» نوشته می‌شود و نوار افقی پهنای کامل می‌گیرد. | `HomeFormatter.percentText`: «—» (درصد نامعلوم) و کمترین پهنای نوار (۳٪). | `categoryBarsTextsMatchWebView`، `categoryDonutGeometryAndTexts` |
| ۱۱ | ۵ج دفتر تراکنش‌ها | جست‌وجوی فقط-نشانه (`/`، `,`) `qNum` خالی می‌دهد و `includes("")` شمارهٔ سند **همهٔ** اسناد را می‌پذیرد؛ کل دفتر نشان داده می‌شود. | `TransactionListSql.SEARCH` شمارهٔ سند را فقط با `qNum` ناخالی تطبیق می‌دهد؛ فقط اسنادی که متنشان آن نشانه را دارد می‌آیند (seed9: هیچ). جست‌وجوی رقمی با جداکننده دست نخورد. | `symbolOnlyQueryNoLongerMatchesEverything` (مرجع WebView ۱۳ سند به‌عنوان سند) |

ظاهر: اصلاح‌های ۵، ۹ و ۱۰ چیز تازه‌ای رسم می‌کنند که در WebView معادل ندارد (کارت خنثی پیامبانک، برش بی‌کمان، «—»)؛ دادهٔ مرجع تصویری صفحه‌ها فقط در کارت پنجم پیامبانک (نوع `transfer`) و فهرست بودجه (کارت هفتم) تغییر می‌کند و بقیهٔ نماهای مقایسه‌شده همان‌اند. میانبر بی‌نوع (تصمیم صاحب پروژه، بند ۳) ردیف پنجم `shortcuts-*.png` را کهربایی می‌کند.

### بررسی‌شده و بدون تغییر
- ۵i (۱) یخ زدن صفحهٔ چک با دو یادداشت: Native از ابتدا هر دو یادداشت را نشان می‌داد (اصلاح‌شده در ۵i).
- ۵i (۴) متن «چک برگشت خورده است» 115: دیده نمی‌شود و فقط رنگ 138 را تعیین می‌کند که در مقایسهٔ تصویری ۵i منطبق بود.
- ۵k (۶) «۰ ریال» ثابت زیر نوار در حالت تومان «۰ تومان» می‌شود: درست است (برچسب از تنظیم ارز).
- ۵ب-۳ب لمس برش که WebView را سفید می‌کند و مبلغ ناخوانای مرکز: از ۵ب-۳ب در Native اصلاح شده بود.
- برچسب‌های «NaN» تاریخ در `ReportPeriodRules`/`SimpleReportRules`: فقط برای تاریخ‌هایی که خود قواعد می‌سازند و هرگز نامعتبر نیستند؛ دست نخورد.

### سؤال‌های باز برای صاحب پروژه (اصلاح نشد)
1. **چک برگشتی (`Cs` هسته در برابر اسکریپت 159، ۵h/۵i/۵ب-۳الف):** گزارش‌ها، جمع‌ها و صفحهٔ بودجه سند با چک `debtCanceled`/`returned`/`refunded`/«مسترد» را خنثی می‌کنند (فقط کارمزد)، ولی نمودار افقی خانه فقط `bounced` را حذف می‌کند و «برگشتی» صفحهٔ چک‌ها هم فقط `bounced` است. پیشنهاد: قاعدهٔ `Cs` (همهٔ وضعیت‌های برگشت/لغو) همه‌جا.
2. **رسید برگشت وجه بی‌`refundCategoryGroup` (۵h (۲)، ۵k (۵)):** گزارش‌ها و بودجه `Cs` را بدون فهرست اسناد صدا می‌زنند و رسید همیشه هزینه را کم می‌کند؛ جمع‌های ماه خانه سند اصلی را پیدا می‌کنند و ممکن است درآمد را کم/زیاد کنند. پیشنهاد: همه‌جا سند اصلی را پیدا کن (رفتار خانه).
3. **واحد تومان (۵ب-۱، ۵ب-۲الف، ۵i (۳)):** در حالت تومان hero خانه مبلغ را ×۱۰ و با برچسب «تومان» نشان می‌دهد، نوار اشخاص و همهٔ فهرست‌ها (`Ze`) بدون ضریب، و یادداشت چک (140) ÷۱۰ — یک مبلغ با سه مقیاس. پیشنهاد: همان رفتار `Ze` (مقدار ذخیره‌شده با برچسب واحد) در hero و یادداشت چک هم؛ ولی چون به معنای واحد دادهٔ ذخیره‌شده بستگی دارد تصمیم با صاحب پروژه است.
4. **سند با مبلغ نامعتبر در جمع‌های دوره (هستهٔ `bg`/`Cs`، hero و نمودارها):** یک مبلغ غیرعددی کل جمع دوره را NaN («۰») می‌کند؛ دفترکل Native آن را با `invalidAmount` بازتولید می‌کند (قفل تفاضلی). پیشنهاد: مثل اصلاح‌های ۸ و بند ۳، مبلغ نامعتبر صفر و سند پرچم‌دار — نیازمند تأیید چون به جمع‌های دفترکل می‌رسد.
5. **شمارندهٔ «N سند مالی ثبت‌شده در سیستم» (۵ج (۱)):** با زبانه و جست‌وجو عوض نمی‌شود. متنش صراحتاً «در سیستم» است، پس شاید عمدی است. پیشنهاد: همین بماند، یا اگر شمار نتیجه مطلوب است متن هم عوض شود («N سند یافت شد»).
6. **سند «اصلاحی» در گردش روز دفتر (۵ج (۳)):** مثل درآمد/هزینه در خالص روز حساب می‌شود. پیشنهاد: همین بماند (اثر واقعی سند اصلاحی همین است)، مگر صاحب پروژه بخواهد اصلاحی جدا نشان داده شود.
7. **درصد با جمع منفی (۵h (۳)):** روزی که فقط «اصلاح حقوق» منفی دارد «%۱۰۰.۰» با مبلغ منفی و دایرهٔ کامل گزارش‌ها را نشان می‌دهد. پیشنهاد: وقتی جمع ≤ ۰ است نمودار و درصد نشان داده نشود (مثل خانه که نمودار را فقط با جمع مثبت می‌کشد).
8. **تطبیق دستهٔ بودجه با `includes` (۵k (۳)):** بودجهٔ «قبض» هر دسته‌ای را که «قبض» در نامش دارد می‌شمارد. شاید عمدی (دسته‌های هم‌خانواده). پیشنهاد: فقط برابری + نوادگان درخت حساب (`rN`)، بدون `includes`.
9. **«مخارج واقعی» کارت کل بودجه (۵k (۴)):** وقتی بودجهٔ «کل هزینه‌ها» نیست و سقف ماه جمع سقف سرفصل‌هاست، مخارج همچنان کل هزینهٔ ماه است. پیشنهاد: در آن حالت فقط هزینهٔ سرفصل‌های بودجه‌دار.
10. **نام بانک تکراری در پیامبانک (۵l (۴)):** با دو سرفصل منطبق (مثلاً «ملت» و `bankName` «بانک ملت») هیچ حسابی نشان داده نمی‌شود. پیشنهاد: اولویت با تطابق `bankName` و اگر باز هم چندتا بود، هیچ.
11. (از پیش) کارت قرعه‌کشی: «مانده تقسیط‌شده» = «مانده اقساط» (۵j).

### commitها و CI این گذر
- `54e9d08` میانبر بی‌نوع کهربایی (تصمیم صاحب پروژه، بند ۳) — run 48825237483: هر دو job سبز. `native-screenshots` (artifact 16543499827): ردیف پنجم `shortcuts-dark.png` «میانبر» کهربایی با `Zap`، هم‌رنگ کاشی کهربایی خانه.
- `afe7e05` اصلاح‌های ۱–۲ (بودجه) — run 48825946739: هر دو job سبز.
- `46d57be` اصلاح‌های ۳–۷ (پیامبانک) — run 48825966284: هر دو job سبز. کارت خنثی (پنجم) در قاب ۸۷۳dp تصویر `payambank-*.png` نمی‌افتد؛ رنگ‌هایش فقط از خاکستری‌های همین صفحه‌اند.
- `18c81f3` اصلاح‌های ۸–۱۱ (خانه و دفتر تراکنش‌ها) — run 48826535702: هر دو job سبز.

## بند ۴ (فاز الف): صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (اسکریپت 077)

### ۴-۱: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** این صفحه کامپوننت `067-inline.js` نیست؛ لایهٔ DOM اسکریپت `077-hesabno-project-family-management.js` آن را می‌سازد (صفحهٔ تمام‌صفحهٔ `#hesabno-project-family-page` روی «بیشتر»؛ CSS «050-hesabno-project-family-management» در `040-settings-and-validation.css`). لایه‌های مرتبط: 087 (متن جعبهٔ خالی «هنوز پروژه‌ای/عضو خانواده‌ای تعریف نشده است.»)، 073 (Back سیستم = دکمهٔ «‹»)، 200 (فقط فلش کارت «بیشتر»)، 238 (`font-mono` شمار)، 901 + 235 (تضاد تم روشن)، و 109 که هنگام بارگذاری اگر `hesabno:familyMembers` آرایه نباشد کلید قدیمی `hesabno:family_members` را جای آن می‌نویسد. در 067 فقط خواندن‌ها (`__hesabnoReadProjects`/`__hesabnoReadFamilyMembers` انتخابگرهای فرم سند)، صفحهٔ «گزارش اعضای خانواده و پروژه‌ها» (بند ۹) و پشتیبان/بازیابی با این کلیدها کار دارند. **تنها ورودی** صفحه کارت «پروژه‌ها و اعضای خانواده» (`#hesabno-project-family-card`، گروه «ابزارهای کاربردی» 078) در «بیشتر» است؛ خانه و صفحه‌های دیگر به آن لینک نمی‌دهند.
- **کلیدهای داده (فقط خواندن):** `hesabno:projects`، `hesabno:familyMembers`، `hesabno:family_members`، `hesabno:projectMeta`، `hesabno:familyMemberMeta` (نقشهٔ `نام → {icon, description}`) و فیلدهای `project`/`familyMember` اسناد `hesabno:transactions` (نشان «استفاده‌شده در سند»). در Native همان جدول‌های `catalog_items`/`catalog_meta` و ستون‌های `transactions.project`/`familyMember`؛ شِما تغییری نکرد (نسخه همچنان ۱؛ فقط `ProjectFamilyDao` تازه).
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (`hesabno:fontFamily = vazirmatn`) با ۹ سناریو در `app/src/test/resources/projects/projects-family-reference.json` (`work/ref-item4`: `seed.cjs`، `extract.cjs`): دادهٔ نمونه (۸ پروژه با آیکون/توضیح، آیکون خالی، بی‌فراداده، نام بلند، نام لاتین؛ ۵ عضو؛ اسناد با فاصلهٔ اضافه و حروف کوچک)، خالی، فقط کلید قدیمی اعضا، کلید اصلی `[]`/شیء/JSON نامعتبر، اقلام غیررشته‌ای، چرخش ۱۴ آیکون پیش‌فرض و تطبیق «استفاده‌شده». برای هر زبانه: عنوان، شمار، دکمهٔ افزودن، متن خالی و ردیف‌ها (نام، آیکون، توضیح، نشان، «ویرایش»/«حذف» و غیرفعال بودن حذف) و خروجی انتخابگرهای 067.
- **قواعد (بدون تغییر):** زبانهٔ پیش‌فرض «پروژه‌ها» (هر بار باز کردن)؛ ترتیب اصلی آرایه؛ آیکون = `meta[name].icon` truthy وگرنه آیکون چرخشی `icons[type][index % 12]` با اندیس آرایهٔ اصلی؛ توضیح فقط اگر truthy (در `nowrap` فاصله‌ها یکی)؛ «استفاده‌شده در سند» = نام در `project`/`familyMember` پاک‌شدهٔ اسناد، و «حذف» آن غیرفعال؛ سربرگ «مدیریت پروژه و خانواده» با «‹»؛ دکمهٔ «＋ افزودن پروژه/عضو خانواده».
- **پیاده‌سازی:** `domain/model/{ProjectFamilyEntry,ProjectFamilyMetaRecord,ProjectFamilyTab,ProjectFamilyPageSource,ProjectFamilyRow,ProjectFamilyPageView}`، `domain/repository/ProjectFamilyPageRepository` (بدون متد نوشتن)، `domain/usecase/projects/{ProjectFamilyPageRules,GetProjectFamilyPageUseCase}`؛ داده: `data/local/query/ProjectFamilySql` (`SELECT DISTINCT` ستون ناخالی؛ کل اسناد لود نمی‌شود) ← `data/local/dao/ProjectFamilyDao` (`AppDatabase.projectFamilyDao`)، `data/mapper/ProjectFamilyPageMapper` (قلم غیررشته‌ای با `String(…)` JS؛ آیکون/توضیح غیررشته‌ای فراداده از `extraJson` با truthy) و `data/repository/ProjectFamilyPageRepositoryImpl` (فقط `getBySource` و دو کوئری متمایز روی `Dispatchers.IO`)؛ `AppContainer.getProjectFamilyPage`.
- **آزمون‌ها:** `ProjectFamilyPageRulesTest` (همهٔ سناریوها در برابر مرجع؛ هر انحراف با «اصلاح N» و رفتار WebView همان‌جا assert می‌شود: `webViewUsed` همهٔ نشان‌های مرجع را بازتولید می‌کند، `webViewCountText` شمار لاتین؛ `jsString` نگاشت‌گر؛ use case فقط هفت خواندن) و `ProjectFamilySqlTest` (متن واقعی `ProjectFamilySql` روی SQLite با جدول ساخته‌شده از شِمای export‌شده + `ProjectFamilyPageRepositoryImpl` با DAOهای فهرست/فرادادهٔ فقط-خواندنی = همان نمای مرجع).

#### اصلاحات اشکال‌های WebView در Native

طبق دستور صاحب پروژه اشکال‌های WebView این صفحه به Kotlin منتقل نشدند و فقط در Native اصلاح شدند؛ WebView، شاخهٔ `main`، شِما و دادهٔ ذخیره‌شده دست نخورده‌اند و مرجع JSON همان خروجی WebView است.

| # | WebView (چرا اشکال است) | Native | آزمون |
|---|---|---|---|
| ۱ | `read` در 077 کلید اصلی `hesabno:familyMembers` را اگر رشتهٔ truthy باشد بر کلید قدیمی ترجیح می‌دهد؛ با `[]` در کلید اصلی و اعضا در کلید قدیمی، صفحه «هنوز عضو خانواده‌ای تعریف نشده است.» و «0 مورد» می‌گوید ولی انتخابگر فرم سند (`__hesabnoReadFamilyMembers` در 067: اول آرایهٔ ناخالی) همان اعضا را برای انتخاب نشان می‌دهد — یک داده، دو فهرست. (کلید اصلی غیرآرایه را 109 خودش ترمیم می‌کند.) | `ProjectFamilyPageRules.entries`: کلید اصلی اگر ناخالی، وگرنه کلید قدیمی (همان انتخابگر فرم؛ بی‌هیچ نوشتن). | `fix1FamilyMembersFallBackLikeTheDocumentFormPicker` (فهرست Native = خروجی انتخابگر در همهٔ سناریوها) |
| ۲ | قلم `null`، شیء یا آرایه (فقط از پشتیبان خراب؛ فرم همیشه رشتهٔ پاک‌شده می‌نویسد) با متن بی‌معنی «null»، «[object Object]» یا «p,q» ردیف می‌شود و در شمار می‌آید. | فهرست نمی‌شود و در شمار نیست (داده در Room دست‌نخورده می‌ماند)؛ عدد/بولی مثل WebView با `String(…)`؛ آیکون پیش‌فرض بقیه با همان اندیس آرایهٔ اصلی. | `fix2InvalidEntriesAreNotListed`، `mapperFollowsJsString` |
| ۳ | نشان «استفاده‌شده در سند» و غیرفعال شدن «حذف» با `used.has(item)`: نام **خام** قلم در برابر نام پاک‌شدهٔ اسناد و حساس به بزرگی حروف، در حالی که خود فرم ذخیره یکتایی نام را با `same` (پاک‌سازی فاصله + `toLocaleLowerCase`) می‌سنجد. «Home Office» با سند «home office» یا «  فضا  » با سند «فضا» قابل حذف می‌ماند و حذفش سند را یتیم می‌کند. | تطبیق با همان کلید `same` (`clean` + حروف کوچک) در هر دو طرف؛ نام نمایشی با `nowrap` پاک می‌شود. | `seedMatchesWebViewWithFix3ForCaseInsensitiveUse`، `fix3UsedNamesFollowTheSameNameRule`، `webViewUsedReproducesEveryReferenceBadge` (سند WebView) |
| ۴ | «N مورد» با `items.length` و ارقام **لاتین** («8 مورد»)، برخلاف همهٔ شمارنده‌های برنامه (`te`)، و با شمردن اقلام نامعتبر. | ارقام فارسی («۸ مورد») و شمار = تعداد ردیف‌های فهرست. | `check` در همهٔ آزمون‌های قواعد، `ProjectFamilyViewModelTest` |
| ۵ | ظاهر: `.hpf-list` یک grid است و نام بلند `nowrap` ستونش را باز می‌کند؛ **همهٔ** ردیف‌ها ۴۵۵px در پنل ۳۳۱px می‌شوند، دکمه‌های «ویرایش»/«حذف» از صفحه بیرون می‌افتند و `ellipsis` نام/توضیح هیچ‌وقت کار نمی‌کند (`projects-*.png` مرجع). | ردیف هم‌عرض پنل؛ نام و توضیح بلند مثل `text-overflow: ellipsis` کوتاه می‌شوند. | `fix5LongNameStaysInsideItsRow` |
| ۶ | ظاهر، فقط تم روشن: «حذف» غیرفعال (`.hpf-action:disabled { opacity: .55 }`) با قاعدهٔ عمومی تضاد `html[data-theme="light"] [data-hn-lc-opaque="1"] { opacity: 1 !important }` (235، نشانه‌گذاری 901) کاملاً پررنگ و هم‌شکل دکمهٔ فعال می‌شود؛ در تم تیره کم‌رنگ است. | در هر دو تم ۰٫۵۵ شفاف و بدون لمس. | `projectsLightRenders` (پیکسل «حذف» فعال #EDF4F7 و غیرفعال #F5F9FB) |

- **تفاوت‌های مستند (فقط دادهٔ غیرعادی):** پروژه/عضو غیررشته‌ای در **سند** (مثلاً عدد) در Native در `extraJson` می‌ماند و در نشان «استفاده‌شده» شمرده نمی‌شود (WebView `String(5)`)؛ کلید متای نمونه‌وار `constructor`/`__proto__` در WebView از prototype خوانده می‌شود.

### ۴-۲: رابط Compose صفحه (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان DOM 077 با computed style تیره/روشن در Chromium (۳۹۳×۸۷۳، دادهٔ مرجع ۴-۱) در نماهای «پروژه‌ها»، «اعضای خانواده» و هر دو خالی (`work/ref-item4`: `projects-*.png`، `members-*.png`، `*-empty-*.png`، `*.txt` با computed style؛ `colors.py` برای sRGB).
- **پیاده‌سازی:** `ui/feature/projects/`: `ProjectFamilyScreen` (سربرگ `.hpf-header` با دکمهٔ ۳۸ «‹» و «مدیریت پروژه و خانواده» ۱۵/۹۰۰ و خط پایین؛ `main` با پدینگ ۱۶/۱۶/۳۲ — در تم روشن پس‌زمینهٔ جدا؛ زبانه‌های ۴۲ در قاب ۵۴؛ پنل با عنوان ۱۳/۷۰۰ و «N مورد» ۱۰ (`font-mono` ⇒ وزیرمتن + `tnum`)؛ دکمهٔ «＋ افزودن …» ۴۲؛ ردیف با آیکون ۳۵، نام ۱۲/۸۰۰، توضیح ۹، نشان «استفاده‌شده در سند» ۸ و ستون «ویرایش»/«حذف» ۴۵×۲۹؛ جعبهٔ خالی خط‌چین)، `ProjectFamilyPalette` (`Dark`/`Light` از computed style، با رنگ‌های تضاد 901)، `ProjectFamilyUiState`، `ProjectFamilyUnwiredAction` و `ProjectFamilyViewModel` (یک‌بار خواندن؛ زبانه در حافظه؛ `open` مثل 077 همیشه روی «پروژه‌ها»).
- **پیش‌نمایش debug:** `SCREEN_PROJECT_FAMILY`؛ «بیشتر» بومی ← «پروژه‌ها و اعضای خانواده» (شناسهٔ `projects`). دکمهٔ «‹» و Back سیستم (مثل 073) به «بیشتر» برمی‌گردند؛ مثل WebView (لایهٔ تمام‌صفحه) نوار پایین ندارد. ورودی دیگری در WebView وجود ندارد. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired` و هیچ نوشتنی، هیچ نوشتنی در `kv_store`):** «＋ افزودن پروژه/عضو خانواده» (پنجرهٔ `renderModal`: نام، ۱۲ آیکون، توضیح؛ اعتبارسنجی «نام را وارد کنید.»/«این نام قبلاً ثبت شده است.»)، «ویرایش» (همان پنجره؛ تغییر نام قلم استفاده‌شده ممنوع)، «حذف» (بی‌تأیید در WebView؛ برای قلم استفاده‌شده غیرفعال) و پیام وضعیت «مورد جدید اضافه شد.»/«تغییرات ذخیره شد.»/«مورد حذف شد.». بنا بر تصمیم داده، نوشتن Native این‌ها فقط در پایگاه دادهٔ پیش‌نمایش خواهد بود (و باید هر دو کلید اعضا را با هم بنویسد).
- **انحراف‌ها و محدودیت‌ها:** (۱) سایه‌ها (زبانهٔ فعال، دکمهٔ افزودن تم روشن)، hover/focus و transition رسم نمی‌شوند. (۲) Chromium headless قلم emoji و «＋» (U+FF0B) ندارد، پس مرجع جعبه‌های آیکون را خالی و «＋» را نامرئی نشان می‌دهد؛ Native با قلم سیستم هر دو را رسم می‌کند (روی گوشی WebView هم همین‌طور). (۳) لایهٔ 077 در Chromium دسکتاپ به‌خاطر نوار اسکرول ۵px به چپ جابه‌جاست (عرض محتوا در هر دو ۳۶۱)؛ مقایسه با همان جابه‌جایی انجام شد. (۴) اصلاح‌های ۴ تا ۶ عمداً با مرجع فرق دارند.
- **آزمون‌ها:** `ProjectFamilyViewModelTest` (متن‌ها، اصلاح‌های ۳ و ۴، زبانه، `open`، تم، خالی؛ هیچ نوشتن در `stored_values` و فقط خواندن مخزن) و `ProjectFamilyScreenScreenshotTest` (Robolectric ۳۹۳×۸۷۳: `projectfamily-{projects,members}-{dark,light}.png` و `projectfamily-{projects,members}-empty-{dark,light}.png` در artifact `native-screenshots`؛ رنگ سربرگ/`main`/پس‌زمینه، رویدادهای افزودن/ویرایش/حذف/زبانه/برگشت، اصلاح‌های ۵ و ۶).
- **مقایسهٔ تصویری CI (run 48836679151 روی `11bb821`، artifact `native-screenshots` 16550904999؛ کنار هم در `work/ref-item4/native/cmp-*.png`، مرزهای افقی با `edges.py`):** سربرگ، زبانه‌ها، پنل، دکمهٔ افزودن، ردیف‌ها (آیکون، نام، توضیح، نشان، ستون دکمه‌ها) و جعبهٔ خالی در هر دو تم و هر دو زبانه با مرجع منطبق است؛ همهٔ مرزهای عمودی (سربرگ ۶۶/۶۷، زبانه‌ها ۸۹–۱۳۱، پنل ۱۵۱، ردیف‌ها، پایان پنل ۷۲۲ و `main` ۷۶۲/۳۴۵) در فاصلهٔ ۰ تا ۱dp‌اند (این صفحه آفست ۲–۳dp همیشگی Robolectric را نشان نداد). تنها اختلاف‌ها همان انحراف‌های بالا و اصلاح‌های ۴ تا ۶‌اند؛ اختلاف دیگری برای اصلاح نماند.

### تصمیم صاحب پروژه دربارهٔ «استفاده‌شده در سند» (۱۴۰۵/۰۹/۲۱ — 2026-12-12)
- **سؤال:** صفحهٔ «گزارش اعضای خانواده و پروژه‌ها» (067 + 109، بند ۹) سندی را که `project`/`familyMember` ندارد با `notes.includes(نام)`/`title.includes(نام)` به یک پروژه/عضو نسبت می‌دهد، ولی 077 (و Native) فقط فیلد صریح سند را «استفاده‌شده» می‌داند؛ پس قلمی که گزارش برایش جمع نشان می‌دهد قابل حذف بود.
- **پاسخ صاحب پروژه:** یک سند **فقط وقتی** متعلق به یک پروژه یا عضو خانواده است که همان پروژه/عضو در فیلد خود سند صریحاً انتخاب شده باشد. متن یادداشت یا عنوان **نباید** حساب شود.
- **نتیجه:** قاعدهٔ «استفاده‌شده در سند» Native همان فیلد صریح می‌ماند (بدون تغییر کد). انتساب متنی `notes`/`title` گزارش WebView اشکال است و به Native منتقل نمی‌شود؛ در GUIDE به‌عنوان قاعدهٔ الزام‌آور بند ۹ ثبت شد.

### commitها و CI بند ۴
- `f0ced67` ۴-۱ — run 48834810375: «Build debug APK» سبز؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز).
- `8ec36f3` ۴-۲ — run 48835516009: «Build debug APK» قرمز (مسیر `work/ref-item4/*.txt` در KDoc یک توضیح تودرتو باز کرد؛ آزمون‌های JS سبز)؛ در `11bb821` اصلاح شد.
- `11bb821` اصلاح همان — run 48836679151: «Build debug APK» سبز؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز).
- `8fbb4d3` آزمون‌های تصویری اصلاح‌های ۵ و ۶ — run 48838025053: هر دو job سبز.

## تصمیم‌های مالک (۱۴۰۵/۰۹/۲۰–۲۱ — 2026-12-11/12)

صاحب پروژه همهٔ پیشنهادهای ده سؤال باز «گذر ناسازگاری‌های WebView» (`7ccec50`) را پذیرفت و دربارهٔ واحد پول یک تصمیم تازه گرفت. قاعده همان قاعدهٔ گذر است: فقط Native تغییر می‌کند؛ WebView، شاخهٔ `main`، `src/domain/ledger.js`، آزمون‌های تفاضلی JS/JVM دفترکل، شِما (نسخه ۱) و دادهٔ ذخیره‌شده دست نخورده‌اند. هر جا رفتار Native با مرجع WebView فرق کرد، رفتار WebView با تابع `webView*` (یا `ownerDecisions = false`/`webViewNaN = true`) در خود آزمون به‌عنوان سند assert می‌شود و آزمون Native تازه رفتار تصمیم را قفل می‌کند. فقط بخش‌هایی که کد Native آن‌ها وجود دارد اجرا شد؛ بقیه قاعدهٔ الزام‌آور بندهای بعدی GUIDE شد.

| # | تصمیم | WebView | Native (چه عوض شد) | آزمون‌ها |
|---|---|---|---|---|
| ۱ | چک برگشتی/لغوشده همه‌جا با قاعدهٔ `Cs` | `Cs` هسته هر وضعیت برگشت/لغو (`debtCanceled`، `bounced`/`refunded`/`returned`/`returned_check`/`dishonored` یا متن «برگشت/مسترد») را خنثی می‌کند، ولی `totalsFor` اسکریپت 159 (نمودار افقی خانه) فقط `bounced` سند ساده را، `isOpenCheck` 090 فقط cleared/bounced/refunded را بسته می‌داند و «برگشتی» صفحهٔ چک‌ها (`B9`) فقط `bounced` است. | `CategoryScriptRules.totalsFor`: سند (ساده یا مرکب) با چک لغوشده طبق `LedgerStep.isCanceledCheck` فقط کارمزدش را دارد و سند مرکب لغوشده بین ردیف‌ها پخش نمی‌شود (`webViewTotalsFor` = 159). `HomeCardRules.isOpen`: باز = چک‌دار، نه `cleared` و نه لغوشده (`webViewIsOpen` = 090)؛ `isInProgressCheckDocument` چک `debtCanceled` را در جریان نمی‌داند. `ChequePageRules`: «برگشتی» = `canceled(t)` (قاعدهٔ `Cs`)، «در جریان» و شمار «در جریان وصول» چک `debtCanceled` را نمی‌شمارند (`webViewBounced` = `B9`). گزارش‌ها، بودجه، امروز و دفتر از قبل `Cs` بودند. | `GetCategoryBarsUseCaseTest.ownerDecision1CanceledChecksOnlyKeepTheirFeeInTheBars`، `HomeCardRulesTest.ownerDecision1CanceledChecksAreNeverOpen`، `ChequePageRulesTest.ownerDecision1BouncedFilterFollowsCs` (+ مرجع `bounced` با فیلتر WebView)، `ChequesViewModelTest` |
| ۲ | رسید برگشت وجه بی‌`refundCategoryGroup`: همه‌جا سند اصلی | گزارش‌ها (`rq`) و بودجه (`Mq`) `Cs` را بدون فهرست اسناد صدا می‌زنند (رسید همیشه هزینه را کم می‌کند)؛ خانه سند اصلی را پیدا می‌کند. | `GetSimpleReportUseCase` و `GetBudgetPageUseCase` دستهٔ سند اصلی همین رسیدها را با `LedgerRepository.refundSourceCategory` (همان `REFUND_SOURCE_CATEGORY` خانه) می‌گیرند و به `SimpleReportRules.report(…, refundSourceCategory)` و `BudgetPageSource.refundCategories` می‌دهند. در بودجه فقط هزینهٔ مثبت شمرده می‌شود، پس اثر عملی کم است. | `SimpleReportRulesTest.ownerDecision2RefundReceiptLooksUpTheOriginalDocument`، `BudgetPageRulesTest.ownerDecision2RefundReceiptUsesTheOriginalCategory` و `useCaseReadsOnlyTheCurrentMonthAndMatchesReference` |
| ۳ | حذف ریال/تومان؛ Native کاملاً ریالی | hero خانه در حالت تومان ×۱۰ با «تومان»، نوار اشخاص و فهرست‌ها (`Ze`) بی‌ضریب با «تومان»، یادداشت چک (140) ÷۱۰. | `hesabno:currency` در هیچ ViewModel/use case خوانده نمی‌شود: `HomeSettings` فیلد ارز ندارد، `HomeFormatter.displayValue` بی‌ضریب و `currencyLabel` همیشه «ریال»، `Numbers.CURRENCY_LABEL`/`formatMoney(value, format)`، `ChequePageSource` بی‌`toman` و یادداشت 140 بی‌÷۱۰، فرم ثبت/صفحه‌کلید مبلغ، بودجه، وام، پیامبانک، دوره‌ای، گزارش‌ها و دفتر همه «ریال». مقدار ذخیره‌شده پاک یا تبدیل نمی‌شود (مهاجرت همچنان کپی‌اش می‌کند). Native هنوز صفحهٔ تنظیمات ندارد، پس گزینه‌ای برای پنهان کردن نبود. رفتار WebView: `Numbers.webViewCurrencyLabel`/`webViewFormatMoney`، `HomeFormatter.webViewDisplayValue`، `ChequePageRules.webViewNoteAmount`. | `NumbersTest.nativeIsAlwaysRialWithTheStoredValue`، `HomeFormatterTest.heroIsAlwaysRialWithoutTheTomanMultiplier`/`peopleAmountsAreRialAndNaNShowsZero`، `ChequePageRulesTest.noteAmountsAreRialWithoutDividingByTen` و `useCaseReadsWithoutWriting`، `Budgets/Cheques/Loans/Payambank/RecurringViewModelTest` (ذخیرهٔ «toman» ⇒ «ریال»، بی‌نوشتن) |
| ۴ | مبلغ غیرعددی = ۰ و سند پرچم‌دار (فقط Native) | یک مبلغ غیرعددی جمع دورهٔ هسته (`bg`/`Cs`) را NaN («۰») می‌کند. | `CoreCategoryRules.compute`: مبلغ غیرعددی صفر (کارمزد و بقیهٔ جمع دوره می‌مانند) و موقعیت سند در `Result.invalidAmountPositions`؛ به `CategoryBarsSide`/`DonutSide.invalidAmountPositions` می‌رسد. hero و ویجت‌ها از قبل صفر می‌گرفتند. دفترکل (`LedgerStep`، `LedgerTotalsCalculator` با پرچم `invalidAmount`) و آزمون تفاضلی دست نخورد. نمایش دیداری پرچم ساخته نشد (ظاهر WebView معادلی ندارد؛ پرسش باز). | `GetCategoryBarsUseCaseTest.ownerDecision4InvalidAmountCountsAsZeroAndIsFlagged` (`webViewNaN = true` ⇒ null به‌عنوان سند) |
| ۵ | «N سند مالی ثبت‌شده در سیستم» همین بماند | — | بدون تغییر. | — |
| ۶ | سند اصلاحی در گردش روز همچنان | — | بدون تغییر. | — |
| ۷ | گزارش‌ها: جمع ≤ ۰ ⇒ بدون نمودار و درصد | روز فقط با «اصلاح حقوق» منفی: «%۱۰۰.۰»، نوار پر و دایرهٔ کامل. | `SimpleReport.sharesVisible` (`SimpleReportRules.sharesVisible`: مخرج `ze` > ۰)؛ `ReportsViewModel` در این حالت `slices` خالی و `percentText`/`widthPercent` null؛ `ReportsScreen` دایره، نشان درصد و نوار سهم را رسم نمی‌کند (نام و مبلغ می‌مانند). | `SimpleReportRulesTest.ownerDecision7SharesHiddenWhenTotalIsNotPositive`، `ReportsViewModelTest.ownerDecision7NonPositiveTotalHidesChartAndPercentages`، `ReportsScreenScreenshotTest.reportsNegativeTotalHidesDonutAndPercentages` (`reports-negative-dark.png`) |
| ۸ | دستهٔ بودجه: نام برابر + زیرحساب‌ها | `category === c || rN(category, c) || rN(c, category) || category.includes(c)`. | `BudgetPageRules.categoryMatches`: برابر یا از نوادگان دستهٔ بودجه (نه `includes`، نه والدِ دستهٔ بودجه)؛ `webViewCategoryMatches` = `Mq`. در مرجع، کارت «قبوض» (دستهٔ «قبض») دیگر «قبض برق» را نمی‌شمارد: ۰٪ (WebView ۲٪). | `BudgetPageRulesTest.ownerDecisions8CategoryMatchIsExactPlusSubAccounts`، `categoryMatchingFollowsMq`، `BudgetsViewModelTest` |
| ۹ | «مخارج واقعی» کارت کل وقتی سقف جمع سرفصل‌هاست | همیشه کل هزینهٔ ماه. | بدون بودجهٔ «کل هزینه‌ها» و با دست‌کم یک بودجهٔ سرفصلی: فقط اسنادی که به یکی از سرفصل‌های بودجه‌دار می‌خورند (هر سند یک‌بار، با قاعدهٔ ۸). بی‌هیچ بودجه‌ای همان هزینهٔ کل ماه. | `BudgetPageRulesTest.ownerDecisions9OverallSpentCountsOnlyBudgetedCategories` (۱۹٬۳۹۳٬۰۰۰ در برابر ۲۱٬۷۲۴٬۰۰۰) |
| ۱۰ | نام بانک تکراری در پیامبانک | `_0` با بیش از یک نامزد هیچ حسابی نشان نمی‌دهد. | `BankSmsPageRules.matchAccount`: اگر چند نامزد، آن‌که `bankName` برابر دارد؛ تساوی دوباره ⇒ هیچ (`webViewMatchAccount` = `_0`). مرجع: «بانک ملت» ← «ملت جاری»؛ دو «سامان» ⇒ هیچ. | `BankSmsPageRulesTest.referenceExercisesTheQuirks`، `checkView` (مرجع با `webViewMatchAccount`) |

- **ظاهر:** فقط سه جا رسم عوض می‌شود: کارت پیامک «بانک ملت» اکنون سطر حساب منطبق «ملت جاری» دارد (`payambank-*.png`)، فهرست «برگشتی» چک‌ها دو کارت بیشتر دارد (`cheques-bounced-dark.png`) و گزارش با جمع منفی بی‌دایره و بی‌درصد است (`reports-negative-dark.png`)؛ کارت «قبوض» بودجه نوار ۰٪ دارد و برچسب‌های «تومان» نماهای خالیِ تومانی اکنون «ریال»‌اند. همهٔ این‌ها از اجزای موجود همان صفحه‌اند (رنگ/اندازهٔ تازه‌ای نیامد).
- **پیرو قاعدهٔ الزام‌آور برای بندهای بعدی (GUIDE §۷):** ۱، ۲، ۴ و ۷ برای گزارش پیشرفته/ریز سرفصل/بازهٔ دلخواه و گزارش اعضا و پروژه‌ها (بند ۹)، فایل‌های خروجی (بند ۷) و سال مالی (بند ۶)؛ ۳ برای تنظیمات پایه (بند ۵: گزینهٔ ریال/تومان ساخته نمی‌شود) و مهاجرت نهایی (فاز د: پیش از هر تبدیل، ارز ذخیره‌شدهٔ دادهٔ کاربر دوم بررسی و اگر `toman` بود از صاحب پروژه پرسیده شود).

### تفسیرهای اجراشده که تأیید صاحب پروژه را می‌خواهند
1. **تصمیم ۴، «پرچم»:** پرچم فقط در داده است (`invalidAmountPositions`)؛ هیچ نشان دیداری ساخته نشد چون WebView معادلی ندارد و قانون ظاهر (GUIDE §۲) تغییر ظاهر بی‌مرجع را منع می‌کند. شکل نمایش (مثلاً نشان در دفتر یا جزئیات سند) را صاحب پروژه تعیین کند.
2. **تصمیم ۸، «فقط»:** علاوه بر `includes`، تطبیق معکوس `rN(c, category)` (سندی که دسته‌اش **والدِ** دستهٔ بودجه است) هم حذف شد، چون «نام برابر + زیرحساب‌ها» آن را شامل نمی‌شود. بودجهٔ بی‌دسته (null یا خالی) هیچ سندی نمی‌شمارد.
3. **تصمیم ۹ بی‌هیچ بودجه‌ای:** سقف صفر است و «مخارج واقعی» همان کل هزینهٔ ماه می‌ماند (مثل WebView و آزمون نمای خالی)، چون «جمع سقف سرفصل‌ها» وقتی هیچ سرفصلی نیست معنا ندارد.
4. **تصمیم ۱ و چک `debtCanceled` با وضعیت در جریان:** فقط در «برگشتی» است، نه «در جریان» و شمار «در جریان وصول»، و در خانه نه «باز» است نه «در جریان» (تا یک چک در دو فیلتر نیاید). نشان و دکمه‌های کارتش همان قبلی است.
5. **تصمیم ۷:** علاوه بر دایره و نشان درصد، نوار سهم زیر هر ردیف (که پهنایش همان درصد است) هم پنهان می‌شود؛ نام و مبلغ ردیف می‌مانند. نمودار مقایسه/روزانه دست نخورد.

### commitها و CI تصمیم‌های مالک
- `5fc2640` (docs بند ۴ + تصمیم «استفاده‌شده در سند») — run 48946008934: هر دو job سبز.
- `74e7cf1` تصمیم ۳ (ریالی) — run 48946523282: «Accounting and UI regression tests» سبز؛ «Build debug APK» قرمز فقط با یک آزمون خودم (`NumbersTest.nativeIsAlwaysRialWithTheStoredValue` ارقام لاتین برای قالب standard انتظار داشت).
- `0401ccd` اصلاح همان آزمون (`formatAmount` همیشه ارقام فارسی: «۲,۵۰۰ ریال») — run 48947435438: هر دو job سبز.
- `3a9e8bc` تصمیم‌های ۱، ۲، ۴، ۷، ۸، ۹، ۱۰ — run 48947458262: «Accounting and UI regression tests» سبز؛ «Build debug APK» قرمز فقط با `BudgetPageRulesTest.categoryMatchingFollowsMq` (بودجهٔ با دستهٔ خالی `""` با قاعدهٔ «نام برابر» همهٔ اسناد بی‌دسته را می‌شمرد).
- `a7759e5` اصلاح همان (بودجهٔ بی‌دسته هیچ سندی نمی‌شمارد) — run 48948053187: هر دو job سبز؛ artifact `native-screenshots` 16604789489.
- **مقایسهٔ تصویری** (artifact `native-screenshots` run 48947458262 با همان کد رسم؛ `work/ref-decisions/`): `payambank-dark.png` سطر حساب منطبق «ملت جاری» کارت «بانک ملت» با همان سبک «بانک ملی»؛ `cheques-bounced-dark.png` کارت‌های برگشتی (به‌علاوهٔ «چک قدیمی برگشتی» و «چک مسترد شده» پایین‌تر)؛ `reports-negative-dark.png` ردیف «حقوق −۱۳۰٬۰۰۰ ریال» بی‌نشان درصد، بی‌نوار و بی‌دایره؛ `budget-dark.png` بدون تغییر در بالای صفحه. اختلاف ناخواسته‌ای دیده نشد.

## بند ۵ (فاز الف): صفحه‌های فقط-خواندنی «تنظیمات پایه» (`Rq`) و «مدیریت دسترسی‌ها» (`oq`)

### ۵-۱: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** دو گزینهٔ گروه «تنظیمات» صفحهٔ «بیشتر» (078). «تنظیمات پایه» (`onOpenBaseSettings` ← مسیر `base-settings`) کامپوننت `Rq` با ردیف‌های `Ql` در `067-inline.js` است؛ «مدیریت دسترسی‌ها» پنجرهٔ `oq` (داده: `ub`، وضعیت: `B4`، پیش‌فرض: `vu`، نوشتن: `db`) که داخل `jq` باز می‌شود و روی ۳۹۳px با CSS تمام‌صفحه است. لایه‌های DOM مؤثر: 238 (ارقام نشان «اعلان‌ها» در `font-mono`)، CSS `030-light-settings-fixes.css`/`040-settings-and-validation.css` (تم روشن: هر ردیف کارت جدا با گوشهٔ ۱۶ و فاصلهٔ ۸) و 901/235 (تضاد تم روشن؛ وزن ۵۰۰ برای عنوان و متن‌های بدنه/دکمه‌های `oq`). 075/076/239/218 فقط پنجره‌های نوشتنی (اعلان‌ها، هشدار چک، قفل) را تغییر می‌دهند و 154 فقط پنجرهٔ «واحد پول و جداسازی ارقام» را. 010 مقدار نامعتبر `hesabno:currency` را هنگام بارگذاری `rial` می‌نویسد (کار WebView؛ Native ارز را نمی‌خواند).
- **ورودی‌ها در WebView:** «تنظیمات پایه»: (۱) «بیشتر» ← «تنظیمات پایه»؛ (۲) صفحهٔ پروفایل (`Gq`، `onOpenSecurity`) — پروفایل هنوز Native نیست (بند ۸)؛ (۳) کاشی «تنظیمات» ویجت `k9` («دسترسی سریع» خانه، `targetTab: "base-settings"`) — این ویجت در WebView با 095 حذف شده و در Native `HomeWidgetConfig.FORCED_OFF` است، پس ورودی واقعی نیست. «مدیریت دسترسی‌ها»: فقط «بیشتر» (`U(!0)`). نوار پایین در `base-settings` پنهان است و `oq` آن را می‌پوشاند.
- **کلیدهای داده (فقط خواندن از `stored_values`):** `hesabno:lock`، `hesabno:pin` (فقط برای قاعدهٔ «چهار رقم»؛ هرگز در UI)، `hesabno:reminder`، `hesabno:reminderTime`، `hesabno:checkAlertDays`، `hesabno:numFormat`، `hesabno:number_format`، `hesabno:permissions`، `hesabno:sms`، `hesabno:biometric`، `hesabno:theme`. **`hesabno:currency` خوانده، نوشته یا پاک نمی‌شود** (آزمون‌ها کلیدهای خوانده‌شده را می‌شمارند). شِما تغییری نکرد (نسخه ۱).
- **مرجع:** Chromium headless ۳۹۳×۸۷۳ (`hesabno:fontFamily = vazirmatn`) در `app/src/test/resources/settings/settings-reference.json` (`work/ref-item5`: `extract.cjs`، `boot.cjs` با گزینهٔ `bridge` که `HnBridge.has*Permission` را تزریق می‌کند): ۱۱ سناریوی تنظیمات (پیش‌فرض، قفل + یادآوری خاموش + ۷ روز + اسلش، کلید قدیمی `number_format` و ساعت ۰۶:۳۰، کاما انگلیسی با «-۲ روز» و تومان، قالب نامعتبر، « 5 »، «2.5»، و چهار حالت قفل) و ۱۵ سناریوی دسترسی (یکی بی‌پل = مرورگر، فقط سند؛ ۱۴ با پل = اندروید: بی‌مجوز، همه، ۱۰۰٪، خاموش‌کردن‌های کاربر و `hesabno:sms = "false"`، اولویت `hesabno:biometric`، `clipboard: false`، JSON نامعتبر/`null`/آرایه/عدد، پرچم‌های غیربولی، `sms: false`، حافظهٔ اندروید قدیمی بی‌مجوز، ۴ از ۷) و متن «علت استفاده/حریم خصوصی» هر هفت کارت (آکاردئون: فقط یکی باز).
- **قواعد (بدون تغییر):** نشان «اعلان‌ها» = (`reminder !== "false"` ? `te(reminderTime || "21:00")` : «خاموش») + « · چک وام و قسط » + `te(Number(checkAlertDays) || 3)` + « روز» (`Number` جاوااسکریپت: فاصله، هگز، `Infinity`، اعشار؛ «-۲» و «۲.۵» همان‌طور)؛ قالب ارقام = `numFormat || number_format` فقط slash/space/standard/comma وگرنه comma (برچسب‌های «اسلش (/)»، «فاصله»، «کاما انگلیسی»، «ویرگول فارسی»). `B4` در حالت اندروید: حافظه `hasStorage && saved.storage !== false`؛ پیامک `hasSms && saved.sms !== false && hesabno:sms !== "false"`؛ اعلان `hasNotification && saved.notifications !== false`؛ دوربین `hasCamera && saved.camera !== false`؛ بیومتریک `hesabno:biometric` اگر هست `=== "true"` وگرنه `saved.biometrics === true`؛ کلیپ‌بورد `saved.clipboardGranted === true && saved.clipboard !== false`؛ شبکه `navigator.onLine !== false && saved.network !== false`. درصد `Math.round(x/7*100)`؛ نوار ۱۰۰ زمردی، ≥۶۰ فیروزه‌ای، بقیه کهربایی؛ «ضروری سیستم» فقط حافظه؛ کارت غیرفعال `opacity-80`.
- **پیاده‌سازی:** `domain/model/{SettingsPageSource,SettingsRowKind,SettingsRow,SettingsPageView,PermissionKey,DevicePermissionState,StoredPermissions,PermissionsPageSource,PermissionCard,PermissionBarTone,PermissionsPageView}`، `domain/repository/{SettingsPageRepository,DevicePermissionRepository}` (بدون متد نوشتن)، `domain/usecase/settings/{SettingsPageRules,PermissionsPageRules,GetSettingsPageUseCase,GetPermissionsPageUseCase}`؛ داده: `data/mapper/StoredPermissionsMapper` (`JSON.parse(t) || {}` ⇒ فقط خاصیت‌های بولی شیء؛ چون `B4` فقط `=== true`/`!== false` می‌سنجد نتیجه یکی است)، `data/repository/SettingsPageRepositoryImpl` (فقط `StoredValueDao.get` روی `Dispatchers.IO`) و `data/repository/DevicePermissionRepositoryImpl` (همان قاعدهٔ `MainActivity.has*Permission`: `POST_NOTIFICATIONS` در اندروید ۱۳+ و `areNotificationsEnabled`، `READ_SMS` + `RECEIVE_SMS`، `CAMERA`، حافظه در اندروید ۱۰+ همیشه true وگرنه `WRITE_EXTERNAL_STORAGE`) — **فقط `checkSelfPermission`؛ هیچ `requestPermissions`، intent تنظیمات یا خواندن پیامک**. `AppContainer.getSettingsPage`/`getPermissionsPage`.
- **شبکه:** برنامه مجوز `INTERNET`/`ACCESS_NETWORK_STATE` ندارد و WebView اندروید بی‌آن `navigator.onLine` را true گزارش می‌دهد؛ Native `online = true` (`PermissionsPageSource`). نتیجه: «شبکه» فقط با `saved.network === false` غیرفعال است، مثل WebView.
- **آزمون‌ها:** `SettingsPageRulesTest` (هر ۱۱ سناریو در برابر مرجع با `SettingsPageRepositoryImpl` روی DAO جعلی؛ هیچ نوشتن و هیچ خواندن `hesabno:currency`؛ حالت‌های لبهٔ `Number`/قفل/قالب) و `PermissionsPageRulesTest` (۱۴ سناریوی اندرویدی: شمار، درصد، رنگ نوار، هر کارت (کلید، عنوان، زیرنویس، وضعیت، `aria-checked`، «ضروری سیستم»، شفافیت)، متن جعبه‌های توضیح، خواندن فقط سه کلید و یک‌بار وضعیت دستگاه، و اینکه WebView با باز کردن صفحه چیزی نمی‌نویسد؛ نگاشت‌گر).

#### تصمیم الزام‌آور صاحب پروژه: بدون گزینهٔ ریال/تومان (تفاوت عمدی با WebView)

| WebView | Native | آزمون |
|---|---|---|
| ردیف چهارم «واحد پول و جداسازی ارقام»، زیرنویس «ریال، تومان و تفکیک ارقام»، نشان «ریال · ویرگول فارسی» (یا «تومان · …» با `currency !== "rial"`)؛ پنجرهٔ `Oq` انتخاب ریال/تومان و قالب ارقام. | ردیف «جداسازی ارقام»، زیرنویس «تفکیک ارقام»، نشان فقط قالب ارقام («ویرگول فارسی»، «اسلش (/)»، …)؛ `hesabno:currency` نه خوانده، نه نوشته، نه پاک می‌شود (مقدار ذخیره‌شده دست‌نخورده می‌ماند و مهاجرت همچنان کپی‌اش می‌کند). متن WebView با `SettingsPageRules.webViewCurrencyFormatRow` فقط سند آزمون است. | `SettingsPageRulesTest` (هر سناریو: ردیف WebView = مرجع، ردیف Native بی‌«ریال/تومان/واحد پول»؛ `standardTomanIsHidden`)، `SettingsViewModelTest.tomanIsNeverShown`، `SettingsScreenScreenshotTest` («واحد پول و جداسازی ارقام» وجود ندارد) |

#### اصلاح اشکال WebView در Native

| # | WebView (چرا اشکال است) | Native | آزمون |
|---|---|---|---|
| ۱ | نشان «قفل امنیتی» فقط `hesabno:lock === "true"` را می‌بیند، در حالی که دروازهٔ قفل هنگام شروع (`hnLockOpen`) قفل بی‌PIN چهاررقمی را خاموش می‌کند (و `lock`/`biometric` را `false` می‌نویسد). اگر `lock = "true"` بی‌PIN معتبر پس از شروع نوشته شود (مثلاً بازیابی تنظیمات)، صفحه «فعال» می‌گوید ولی برنامه هرگز رمز نمی‌خواهد (مرجع `lockPostInvalidPin`). | «فعال» فقط با `lock === "true"` **و** PIN `^[0-9]{4}$` (همان قاعدهٔ دروازه، فقط در خواندن؛ PIN هرگز نمایش داده نمی‌شود). در حالت عادی (پس از شروع) با WebView یکی است (`lockInvalidPin`، `lockNoPin`). | `SettingsPageRulesTest.lockNeedsAFourDigitPinLikeTheStartupGate` (+ `webViewLockBadge` سند)، `SettingsViewModelTest.fix1LockWithoutAValidPinIsInactive` |

- **بررسی‌شده و بدون تغییر (دادهٔ خرابی که فرم‌ها نمی‌نویسند):** «-۲ روز»/«۲.۵ روز» برای `checkAlertDays` غیرعادی (همان `Number || 3`؛ اعلان‌ها هم همین عدد را می‌خوانند)؛ پرچم‌های غیربولی `hesabno:permissions` (مثل `"false"`) که `B4` نادیده می‌گیرد.

### ۵-۲: رابط Compose (تیره و روشن) و اتصال پیش‌نمایش

- **منبع:** همان `Rq`/`oq` با computed style تیره/روشن DOM در Chromium (۳۹۳×۸۷۳) در نماهای پیش‌فرض، مقدارها، ۴ از ۷، جعبهٔ توضیح باز و همه‌مجاز (`work/ref-item5`: `settings-*.png`، `permissions-*.png`، `c-*.txt` با رنگ‌های sRGB از `colors.py`، `capture.cjs`، `cap2.cjs`).
- **پیاده‌سازی:** `ui/feature/settings/` — `SettingsScreen` (سربرگ با دکمهٔ گرد ۳۳٫۲۵ و chevron چرخیده، «تنظیمات پایه» ۱۵/۹۰۰ و خط پایین؛ ردیف `Ql`: جعبهٔ آیکون ۴۱٫۲۵ با لایهٔ رنگی و نقطهٔ سفید، عنوان ۱۳٫۱۲۵/۷۰۰، زیرنویس ۱۱ با «…»، نشان ۱۰٫۵/۵۰۰ با `tnum`، chevron ۱۸؛ تیره: ردیف‌های پیوسته با خط پایین، روشن: کارت‌های جدا)، `SettingsPalette`، `SettingsUiState`، `SettingsUnwiredAction`، `SettingsViewModel`. `ui/feature/permissions/` — `PermissionsScreen` (سربرگ با `ArrowRight`، سپر گرادیانی و عنوان؛ کارت وضعیت با شمار/درصد `tnum`، نوار گرادیانی راست‌چین و جعبهٔ «امنیت و حریم خصوصی»؛ فهرست اسکرول‌شوندهٔ هفت کارت با `FlowRow` عنوان/نشان‌ها، زیرنویس دوخطی، کلید ۴۱٫۲۵×۲۲٫۵ و آکاردئون توضیحات؛ پایین ثابت سه‌دکمه‌ای)، `PermissionsPalette` (وزن‌های ۵۰۰ تم روشن 901)، `PermissionsUiState`، `PermissionsUnwiredAction`، `PermissionsViewModel` (فقط آکاردئون در حافظه). آیکون‌های تازهٔ lucide از DOM: `CalendarPlus`، `Coins`، `Fingerprint`، `HardDrive`، `BellRing`، `Camera`، `ClipboardPaste`، `Globe`، `Lock`، `ChevronUp`. حاشیهٔ CSS جا می‌گیرد ولی حاشیهٔ Compose روی محتوا کشیده می‌شود؛ پس پدینگ جعبه‌های حاشیه‌دار ۱dp بیشتر است (`dc1f3a6`).
- **پیش‌نمایش debug:** `SCREEN_SETTINGS` و `SCREEN_PERMISSIONS`؛ «بیشتر» بومی ← «تنظیمات پایه» (`baseSettings`) و «مدیریت دسترسی‌ها» (`permissions`). دکمهٔ برگشت و Back سیستم هر دو به «بیشتر»؛ در دسترسی‌ها «تأیید و ذخیره» هم (در WebView فقط `onClose`). هیچ‌کدام نوار پایین ندارند (مثل WebView). ورودی از پروفایل با بند ۸ وصل می‌شود. `MainActivity` و manifest تولیدی دست‌نخورده‌اند.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired`؛ هیچ نوشتن در `kv_store` یا Room):** «تنظیمات صفحه اول» (پنجرهٔ ویجت‌ها `jk`، `hesabno:homeWidgets`)، «قفل امنیتی» (پنجرهٔ PIN/اثر انگشت: `hesabno:pin`/`lock`/`biometric`/`permissions.biometrics`)، «اعلان‌ها» (یادآوری روزانه، ساعت و هشدار چک وام و قسط: `hesabno:reminder`/`reminderTime`/`checkAlertDays`، `saveDailyReminderConfig` و درخواست مجوز اعلان)، «جداسازی ارقام» (`Oq` — در فاز ج **فقط** قالب ارقام، بی‌گزینهٔ واحد پول)، و در «مدیریت دسترسی‌ها»: کلید هر کارت (خاموش ⇒ `db`؛ روشن ⇒ `__hesabnoRequestDevicePermission`)، «بازنشانی پیش‌فرض» (`db(vu)`) و «اعطای همه» (درخواست همهٔ مجوزها).
- **مجوزهای اندروید:** در این فاز **هیچ** درخواستی ساخته نمی‌شود؛ صفحه فقط وضعیت را مثل WebView نشان می‌دهد (`checkSelfPermission` + مقدارهای ذخیره‌شده). درخواست‌ها (پیامک، اعلان، دوربین، حافظهٔ اندروید ≤ ۹، کلیپ‌بورد) کار مرحلهٔ ۷/فاز ج است.
- **انحراف‌ها و محدودیت‌ها:** (۱) سایه‌ها (کارت‌های روشن، `shadow-md`)، hover/active، انیمیشن و transition رسم نمی‌شوند. (۲) عرض محتوا ۳۶۳dp در برابر ۳۵۸px WebView (نوار اسکرول Chromium): زیرنویس «اعلان‌ها» کمی بیشتر دیده می‌شود («…سررسید …» به‌جای «…سررس…») و شکست خط چند زیرنویس دوخطی کمی جابه‌جاست. (۳) «✓» نشان «مجاز» در Chromium با قلم جایگزین ریز و در Native با قلم جایگزین اندروید کمی پررنگ‌تر است. (۴) در تیره لایهٔ رنگی جعبهٔ آیکون ردیف‌ها (شفافیت ۰٫۰۳) و در روشن (۰٫۲ روی رنگ تقریباً هم‌رنگ) عملاً نامرئی است، مثل WebView. (۵) آفست عمودی Robolectric در این دو صفحه ۰–۱dp بود.
- **آزمون‌ها:** `SettingsViewModelTest` (ردیف‌ها، تصمیم صاحب پروژه، اصلاح ۱، تم، refresh؛ هیچ نوشتن و هیچ خواندن `hesabno:currency`)، `PermissionsViewModelTest` (وضعیت‌ها، آکاردئون، `open`، تم؛ هیچ نوشتن، یک خواندن وضعیت دستگاه در هر بار باز شدن)، `SettingsScreenScreenshotTest` (`settings-{dark,light}.png`، `settings-values-{dark,light}.png`؛ رنگ سربرگ/ردیف/صفحه، رویدادهای وصل‌نشده و برگشت) و `PermissionsScreenScreenshotTest` (`permissions-{dark,light}.png`، `permissions-granted-*`، `permissions-expanded-*`، `permissions-all-*`؛ رنگ پنل/کارت وضعیت، رویدادهای توضیحات/بازنشانی/اعطای همه/تأیید/برگشت) در artifact `native-screenshots`. UI-tests از مخزن جعلی بی‌`Dispatchers.IO` (همان کلیدها و نگاشت‌گر) استفاده می‌کنند.

### سؤال‌های صاحب پروژه (اجرا شده با پیشنهاد؛ تأیید می‌خواهند)
1. **شکل ردیف قالب ارقام (تصمیم ۳):** ردیف WebView هم واحد پول و هم جداسازی ارقام است. Native آن را «جداسازی ارقام / تفکیک ارقام» با نشان فقط قالب ارقام کرد (چون Native قالب ارقام را واقعاً می‌خواند و فاز ج به ورودی آن نیاز دارد). جایگزین: پنهان کردن کل ردیف. **پیشنهاد:** همین شکل فعلی.
2. **«شبکه و ارتباط اینترنتی ✓ مجاز»:** برنامه اصلاً مجوز `INTERNET` ندارد ولی WebView (و Native) آن را تا وقتی کاربر خاموشش نکرده «مجاز» نشان می‌دهند. **پیشنهاد:** فعلاً مثل WebView (یک ترجیح کاربر است، نه مجوز اندروید)؛ در مرحلهٔ ۷ اگر قابلیت شبکه‌ای واقعی آمد بازبینی شود.
3. **«اثر انگشت ✓ مجاز» بی‌قفل:** «اعطای همه» در WebView `hesabno:biometric = "true"` می‌نویسد حتی وقتی قفل/PIN نیست؛ آن‌گاه دسترسی‌ها «مجاز» و «قفل امنیتی» «غیرفعال» است. نمایش Native همان مقدار ذخیره‌شده است. **پیشنهاد:** نمایش بدون تغییر؛ در فاز ج «اعطای همه» بیومتریک را بی‌PIN معتبر روشن نکند (مثل پنجرهٔ قفل).

### commitها و CI بند ۵
- `003e793` ۵-۱ — run 48953364850: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ✅ سبز.
- `5fa8f1f` ۵-۲ — run 48954182029: «Accounting and UI regression tests» سبز؛ «Build debug APK» قرمز فقط با آزمون‌های تازهٔ ViewModel/تصویری خودم (مخزن واقعی `Dispatchers.IO` دارد و `UnconfinedTestDispatcher` حالت بارگذاری‌شده را نمی‌دید). کد Compose کامپایل شد.
- `b047384` اصلاح همان (مخزن جعلی بی‌IO در آزمون‌های UI) — run 48954814361: هر دو job ✅ سبز؛ artifact `native-screenshots` 16608667799.
- `dc1f3a6` اصلاح تصویری (پدینگ +۱dp جعبه‌های حاشیه‌دار) — run 48955364395: «Accounting and UI regression tests» سبز؛ «Build debug APK» قرمز فقط به‌خاطر شکست گذرای دانلود jar اندروید Robolectric از Maven (`MavenArtifactFetcher` … `IOException` در ۶۹ آزمون تصویری قدیمی و جدید؛ هیچ assertion شکست نخورد). توکن اجازهٔ rerun نداشت؛ commit مستندات بعدی همان کد را دوباره اجرا کرد (پایین).
- `a929e10` مستندات بند ۵ (فقط `docs/` و `GUIDE.md`؛ کد همان `dc1f3a6`) — run 48956091946: «Build debug APK» ✅ سبز (همهٔ آزمون‌های Robolectric/تصویری، از جمله ۶۹ آزمونی که در run قبلی به دانلود Maven خورده بود؛ artifact `native-screenshots` 16608538957)؛ «Accounting and UI regression tests» قرمز فقط با ۳ آزمون زمان‌بندی WebView در `tests/layout-stability.test.cjs` (۴۸۸ از ۴۹۱ سبز: «every main tab stays still after it has settled» و دو «dashboard side panel … does not keep rewriting itself» — آرام‌شدن jsdom در ۵/۶ ثانیه؛ هیچ ربطی به Native ندارد و همین کد در run 48955364395 در همین job سبز بود). Native تغییری نکرد؛ هیچ آزمونی حذف/رد/ضعیف نشد.
- **جمع‌بندی CI کد نهایی بند ۵ (`dc1f3a6`):** «Build debug APK» سبز در run 48956091946 و «Accounting and UI regression tests» سبز در run 48955364395؛ آخرین run با هر دو job سبز روی کد Native بند ۵ پیش از اصلاح تصویری: 48954814361 (`b047384`). نتیجهٔ run همین commit مستندات در پیام گزارش بعدی/بند ۶ ثبت می‌شود.

### مقایسهٔ تصویری نهایی بند ۵ (کد `dc1f3a6`، artifact 16608538957)
- **۱۲ جفت کنار هم** (`work/ref-item5/native2/cmp-*.png`: مرجع Chromium چپ، Native راست؛ تیره و روشن): `settings`، `settings-values`، `permissions`، `permissions-granted` (۴ از ۷)، `permissions-expanded` (آکاردئون حافظه باز) و `permissions-all` (۷ از ۷). همه یکی‌یکی دیده شدند. **هیچ تفاوت چیدمانی تازه‌ای پیدا نشد؛ اصلاح Native لازم نبود.** سربرگ‌ها، ارتفاع ردیف/کارت‌ها، رنگ‌ها، نشان‌ها، نوار درصد (کهربایی ۲۹٪ و ۵۷٪، زمردی ۱۰۰٪)، کلیدها، آکاردئون و پایین سه‌دکمه‌ای با مرجع می‌خوانند.
- **تفاوت‌های شناخته‌شدهٔ باقی‌مانده:** (۱) تصمیم صاحب پروژه: ردیف «جداسازی ارقام / تفکیک ارقام» با نشان فقط قالب ارقام به‌جای «واحد پول و جداسازی ارقام» (عمدی، بالا). (۲) عرض محتوا ۳۶۳dp در برابر ۳۵۸px (نوار اسکرول Chromium؛ WebView اندروید نوار اسکرول روی‌هم دارد و آن هم ۳۶۳ است): زیرنویس «اعلان‌ها» کمی بلندتر پیش از «…»، شکست «اکسل/CSV» در کارت حافظه، و **«ضروری سیستم» در Native در همان سطر عنوان و نشان «✓ مجاز» جا می‌شود** (فضای خالی ستون متن در Native فقط حدود ۲dp است و در ستون ۵dp باریک‌تر مرجع به سطر دوم می‌رود؛ ادعای پیام `dc1f3a6` که این نشان در Native هم به سطر خود می‌رود درست نبود — علتش همان عرض است، نه پدینگ)؛ به همین سبب کارت حافظه در Native حدود ۱۵dp کوتاه‌تر و کارت‌های زیرش همان‌قدر بالاترند. (۳) «✓» با قلم جایگزین اندروید کمی پررنگ‌تر. (۴) سایه‌ها و hover/active رسم نمی‌شوند. (۵) آفست عمودی ۰–۱dp.

### پیگیری بند ۵: اندازه‌گیری متن مثل WebView و مرجع موبایل (۱۴۰۵/۰۹/۲۲ — 2026-12-13)
- **CI مستندات قبلی:** `edf3c57` (فقط `docs/`) — run 48957179072: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز روی کد Native `dc1f3a6`).
- **علت واقعی ۳۶۳ در برابر ۳۵۸:** فرض «نوار اسکرول» درست بود ولی فقط نیمی از ماجرا: (۱) مرجع با Chromium **دسکتاپ** گرفته شده بود که نوار اسکرول ۵px سفارشی ریشه را جا می‌دهد (عرض محتوا ۳۵۸)، در حالی که WebView اندروید نوار روی‌هم دارد و عرض محتوا مثل Native ۳۶۳ است؛ (۲) Compose با پیش‌فرض `TextMotion.Static` (hinting و جای‌گیری روی پیکسل) متن را در اندازه‌های کسری px وب (مثلاً ۱۱٫۲۵×۳) حدود ۲٪ باریک‌تر از Blink/HarfBuzz می‌سنجد؛ پس «ضروری سیستم» در Native در سطر عنوان جا می‌شد ولی در WebView واقعی (۳۶۳ با advanceهای خطی) به سطر دوم می‌رود. پدینگ Native مقصر نبود.
- **اصلاح‌ها:** `6769bd5` — `ui/components/WebText.kt`: `WebText.Motion = TextMotion.Animated` (advanceهای خطی بدون hinting، مثل WebView) و `WebText.blinkLineBreaks` (WORD JOINER بعد از «/» تا «اکسل/CSV» مثل Blink با هم به سطر بعد برود)، فقط در `SettingsScreen.kt` و `PermissionsScreen.kt`؛ run 48958853617: «Accounting and UI regression tests» سبز، «Build debug APK» قرمز به دو دلیل: آزمون تازهٔ `WebTextTest.slashBeforeSpaceOrAtTheEndIsUnchanged` (پیوند‌دهنده پیش از «)» در «اسلش (/)» هم درج می‌شد) و شکست گذرای دانلود Maven در Robolectric (`MavenArtifactFetcher` … `IOException`). `6d13574` — قاعدهٔ درست: پیوند‌دهنده **فقط وقتی حرف یا رقم پس از «/» بیاید** (آزمون دست نخورد) — run 49071472913: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز؛ artifact `native-screenshots` 16657694995).
- **روش تازهٔ گرفتن مرجع (در انتظار تأیید صاحب پروژه):** Playwright با `isMobile: true` (+ `hasTouch`) و Chromium با `--font-render-hinting=none`، همان ۳۹۳×۸۷۳ و `deviceScaleFactor` ۱ (`work/ref-item5/mobile/boot.cjs`). با `isMobile` نوار اسکرول مثل WebView اندروید روی‌هم است (عرض محتوا ۳۶۳) و بدون hinting عرض متن همان advanceهای خطی WebView است. بندهای بعدی (از بند ۶) مرجع را با همین روش می‌گیرند؛ اگر صاحب پروژه روش دیگری خواست، مرجع‌ها دوباره گرفته می‌شوند. **`WebText.Motion` هنوز به صفحه‌های دیگر (پیش از بند ۵) اعمال نشده است** (پرسش باز صاحب پروژه) و فقط صفحه‌های تازه‌ای که مرجعشان موبایل است از آن استفاده می‌کنند.
- **مقایسهٔ تصویری با مرجع موبایل** (artifact 16657694995 در برابر `work/ref-item5/mobile/*.png`؛ کنار هم در `work/ref-item5/mobile/cmp3/cmp-*.png`، ۱۲ جفت): «ضروری سیستم» اکنون در Native هم مثل WebView زیر عنوان به سطر خودش می‌رود و «اکسل/CSV» در هر دو با هم در سطر دوم زیرنویس کارت حافظه است؛ شکست خط بقیهٔ زیرنویس‌ها، نشان‌ها، کلیدها، نوار درصد، آکاردئون و پایین سه‌دکمه‌ای در هر دو تم منطبق است و «تنظیمات پایه» (جز ردیف عمدی «جداسازی ارقام») بی‌تفاوت است. **تفاوت تازه‌سنجیده (اصلاح نشده):** با اندازه‌گیری دقیق پیکسلی (ستون x=۲۵، بیرون از گوشهٔ گرد) هر کارت دسترسی در Native حدود ۴ تا ۶dp بلندتر از WebView است (کارت پیامک: لبه تا لبه ۹۶ در مرجع، ۱۰۲ در Native؛ گام کارت‌ها ۱۰۹ در برابر ۱۱۴)؛ همین مقدار در artifact پیش از `6769bd5` هم بود، پس به `TextMotion` ربطی ندارد و در مقایسهٔ چشمی قبلی دیده نشده بود. سهم‌ها: متن عنوان ~۲dp پایین‌تر از لبهٔ بالای کارت، فاصلهٔ زیرنویس تا خط جداکننده ~۱٫۵dp و خط جداکننده تا «توضیحات و دلیل…» ~۱٫۵dp بیشتر؛ کارت وضعیت (۱۳۳) برابر است. محاسبهٔ اندازه‌های Compose (پدینگ ۱۲٫۲۵×۲ + ۴۳٫۶ + ۱۶ + ۱۵٫۷۵ = ۹۹٫۸۵) با DOM (۹۹٫۹) یکی است، پس اختلاف از ارتفاع واقعی Text در Robolectric (متریک قلم) است و باید جدا بررسی شود؛ هیچ تغییر کدی در این commit نیست.
- **علت و اصلاح ارتفاع کارت‌ها (`webLineBox`):** کاوشگرهای `6303b52` (`SemanticsBoundsDump`: جای گره‌ها به dp کنار هر عکس در `<name>.bounds.txt`؛ `TextMetricsProbeTest`: ارتفاع Text وزیرمتن با line-height کمتر از ارتفاع طبیعی) نشان دادند Compose 1.7 وقتی `lineHeight` کمتر از ارتفاع طبیعی قلم است (وزیرمتن: ascent ۲۱۰۰ + descent ۱۱۰۰ روی ۲۰۴۸ = ۱٫۵۶۲۵em) فاصلهٔ سطرها را همان `lineHeight` می‌گذارد ولی بالای سطر اول و پایین سطر آخر را با ascent/descent طبیعی می‌سازد؛ پس هر Text به‌اندازهٔ «ارتفاع طبیعی − lineHeight» بلندتر از جعبهٔ سطر CSS بود (مثلاً ۱۱٫۲۵/۱۵ ⇒ ۱۷٫۶۷ به‌جای ۱۵)، در حالی که CSS سطر را دقیقاً `line-height` می‌گیرد و فضای منفی را نیمانیم بالا و پایین می‌برد (half-leading). در کارت دسترسی سه متن روی هم ⇒ حدود ۴٫۵dp. **اصلاح (`e9b5f6e`):** `Modifier.webLineBox(fontSizeSp, lineHeightSp)` در `ui/components/WebText.kt` ارتفاع را n × lineHeight (n = شمار سطرها از ارتفاع اندازه‌گیری‌شده) گزارش می‌کند و متن را وسط همان جعبه می‌گذارد؛ وقتی lineHeight ≥ ارتفاع طبیعی است اثری ندارد. فقط روی `PermissionsScreen` (متن یک‌خطی `T` و `Paragraph`) و صفحه‌های تازهٔ سال مالی (`FiscalText`) اعمال شد؛ آزمون تازهٔ `PermissionsScreenScreenshotTest.smsCardTextsSitOnTheWebViewLineBoxes` فاصلهٔ مرکز عنوان/زیرنویس/«توضیحات…» کارت پیامک را با جعبه‌های DOM مرجع موبایل (۲۲٫۷۵ و ۳۶٫۹۵، تحمل ۰٫۷۵dp) می‌سنجد. اعمال آن به صفحه‌های پیش از بند ۵ پرسش صاحب پروژه است (همراه `WebText.Motion`).
- **مقایسهٔ دوبارهٔ دسترسی‌ها با مرجع موبایل** (artifact `native-screenshots` 16661462787 از run 49078793354؛ عکس‌های دسترسی با artifact 16661003534 از run 49078608497 بایت‌به‌بایت یکی‌اند): لبه‌ها در ستون x=۷۲ (بین جعبهٔ کلید و متن، بیرون از گوشهٔ گرد، تمام ارتفاع کارت) — کارت پیامک لبه تا لبه **۹۹٫۹ در مرجع (DOM ۹۹٫۹)، حدود ۱۰۰٫۷ در Native** (پیش از اصلاح حدود ۱۰۴٫۵)؛ گام کارت‌ها ۱۰۹٫۲ در برابر ۱۱۰٫۰ (پیش‌تر ۱۱۴)؛ کارت حافظه ۱۲۱ در برابر ۱۲۲. با روش قبلی (ستون x=۲۵ روی خم گوشه) کارت پیامک ۹۶ در برابر ۹۸ (پیش‌تر ۱۰۲). هر دو تم یکسان‌اند. **باقی‌ماندهٔ اصلاح‌نشده:** حدود ۰٫۷dp در هر کارت (۲px فیزیکی در ۳x) که در کارت پنجم به حدود ۳٫۵dp می‌رسد؛ از سنجش `bounds.txt` بیشترش میان ردیف عنوان/نشان و زیرنویس (~۰٫۴) و زیرنویس تا «توضیحات…» (~۰٫۲) است — گرد شدن اندازهٔ هر گرهٔ Compose به px صحیح در برابر چیدمان کسری CSS، نه یک فاصلهٔ اشتباه؛ زیر آستانهٔ اصلاح و بدون تغییر کد.
- **آزمون‌های زمانی ناپایدار WebView (بررسی):** در `830809a` (run 49074063315: «پیام‌بانک»، ۲۲٫۵ ثانیه) و `a5440b6` (run 49075109217: «چک‌ها» ۲۸٫۴ و «پیام‌بانک» ۲۹٫۳ ثانیه) فقط آزمون‌های `tests/layout-stability.test.cjs` قرمز شدند: «dashboard side panel «…» does not keep rewriting itself after opening» و گاهی «every main tab stays still after it has settled» (run 48956091946). شکست همیشه در `waitForQuiet` است (۴۰۰ms بی‌تغییر معنادار DOM، کف ۲ و سقف ۶ ثانیه ساعت دیواری) و همین کد در run بعد/قبل سبز است. علت محیطی است: `npm test` = `node --test tests/*.test.cjs` فایل‌ها را **موازی** در چند فرایند اجرا می‌کند و چندین بوت jsdom کامل برنامه روی چند هستهٔ runner با هم رقابت می‌کنند؛ زیر این رقابت تایمرها و MutationObserverهای صفحه کش می‌آیند و پنجرهٔ ۶ ثانیه‌ای گاهی پیش از ۴۰۰ms آرامش تمام می‌شود. ربطی به کد Native ندارد (فقط WebView/jsdom). **پیشنهاد (در انتظار تأیید صاحب پروژه؛ CI دست نخورد):** در workflow، `tests/layout-stability.test.cjs` (و آزمون‌های زمانی مشابه) در گامی جدا و سریال (`node --test --test-concurrency=1 tests/layout-stability.test.cjs`) پس از بقیهٔ آزمون‌ها اجرا شود و از گام موازی بیرون بماند؛ هیچ آزمون، assertion یا timeoutی تغییر نمی‌کند. تا تأیید، قاعدهٔ کار: اگر تنها شکست همین آزمون‌ها بود، push بعدی دوباره اجرا می‌کند (حداکثر دو بار).

## بند ۶ (فاز الف): صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (`Lq`، مسیر `fiscal-years`)

### ۶-۱: قواعد دامنه، مخزن فقط-خواندنی و آزمون در برابر WebView

- **منبع رفتار:** «بیشتر» ← «سال مالی و دوره‌های مالی» (`onOpenFiscalYear` ← مسیر `fiscal-years`) کامپوننت `Lq` در `067-inline.js` است با `vS` (خواندن `hesabno:fiscal_years`؛ فهرست خالی یا نامعتبر ⇒ `H4` = «سال مالی {سال جاری}» که **ذخیره هم می‌شود**)، `Iq` (سال فعال؛ همان `TransactionDateLimitRules.activeFiscalYear` بند ۵ه-۳ب)، `yS` (پیش‌نمایش بستن سال؛ مانده‌ها با `Nr` = `ledger.balanceOf` = `LedgerBalanceCalculator` Native)، `G4`/`Bq`/`L` (بستن خودکار/دستی، بازگشایی و تعریف دورهٔ جدید — همه نوشتنی‌اند و در این برش ساخته نمی‌شوند). لایه‌های DOM مؤثر: 105 (تاریخ‌های کارت در `main` ⇒ «شنبه، ۱ فروردین ۱۴۰۵»؛ تاریخ‌های پنجره‌ها عددی می‌مانند)، 212 (متن راهنمای «جهت مشاهده جزئیات…» پنهان)، 059 (سال نمونهٔ «سال مالی 1404» با ۱۴۲ و اسناد ۹۹۱–۹۹۳ هنگام بارگذاری حذف و بازنویسی می‌شود)، 099/182 (کد سرفصل هرگز نمایش داده نمی‌شود)، 069 (لوگوی بانک کنار نام حساب بانکی در تراز) و یکسان‌سازی قلم ارقام. نوار پایین در این مسیر پنهان است.
- **کلیدهای داده (فقط خواندن):** `hesabno:fiscal_years` (جدول `fiscal_years`؛ `closedAt`/`openingDocNumber`/`isClosed` غیربولی از `extraJson`، `summary` و `archivedTransactions` از ستون‌های JSON)، `hesabno:active_fiscal_year_id`، `hesabno:numFormat`/`hesabno:number_format`، سرفصل‌ها (`hesabno:accounts_v5`) و شمار و مانده‌های اسناد (سطل‌های تجمیعی SQL، بی‌لود همهٔ اسناد). **هیچ نوشتنی** در `kv_store` یا Room نیست و `hesabno:currency` خوانده/نوشته/پاک نمی‌شود (کاملاً ریالی). شِما تغییری نکرد (نسخه ۱).
- **مرجع:** Chromium موبایل ۳۹۳×۸۷۳ با **`isMobile: true` و `--font-render-hinting=none`** (روش تازه، در انتظار تأیید صاحب پروژه؛ «پیگیری بند ۵») در `app/src/test/resources/fiscal/fiscal-reference.json` (`work/ref-item6`: `seed.cjs`، `extract.cjs`؛ اسناد همان ۳۳ سند مرجع ۵k + شش سند گردش صفر). شش سناریو: `main` (سال فعال، سال بسته با سود و آرشیو هفت‌سندی شامل مبلغ منفی، مبلغ متنی «12a5» و سند بی‌شماره، سال بسته با زیان، دورهٔ «غیرفعال» بسته‌نشده `status = closed`، دورهٔ بی‌تاریخ شروع)، `empty` (بی‌کلید)، `loss` (زیان جاری، جداکنندهٔ اسلش)، `fallback` (شناسهٔ فعال بسته، سال نمونهٔ 059، عنوان بی‌رقم، ارقام فارسی در عنوان)، `invalidAmount` (مبلغ «abc») و `codes` (همهٔ سرفصل‌ها کددار؛ جست‌وجوی نام/کد/گروه). برای هر سناریو: شمار، کارت‌ها (عنوان، نشان «سال مالی»، وضعیت، تاریخ‌ها، پایین کارت و رنگش)، پنجرهٔ جزئیات هر دوره، تراز آزمایشی (موقت/دائم + جست‌وجو)، پنجرهٔ «بستن اتوماتیک»، چهار گام «بستن دستی»، «تعریف دوره مالی جدید»، «تراز اختتامیه» و آرشیو اسناد با جست‌وجو، و `localStorage` پس از باز کردن صفحه.
- **قواعد (بدون تغییر):** کارت‌ها: باز (`!isClosed`) پیش از بسته، سپس تاریخ شروع نزولی؛ عنوان بدون «سال مالی» با ارقام فارسی؛ وضعیت «باز- فعال جاری» فقط با `!isClosed && status !== "closed"`؛ پایین کارت باز **همیشه سود/زیان پیش‌نمایش سال فعال** است (حتی برای دورهٔ باز دیگر) و کارت بسته «سود قطعی» `summary` (بی‌`summary` = ۰). `yS`: فقط سرفصل‌های فعال؛ درآمد/هزینه با مانده‌ی مطلق ناصفر «موقت»؛ بانک/صندوق/دارایی/شخص/بدهی/سرمایه با مانده‌ی ناصفر یا (`parentId !== null` — نبودِ کلید هم — و گردش) «دائم»؛ ماهیت بدهی/سرمایه «بستانکار»، بقیه با مانده‌ی ≥ ۰ «بدهکار»؛ سود = درآمد − هزینه؛ تاریخ سند اختتامیه = پایان سال؛ سال بعد = سال شروع + ۱؛ حساب مقصد «سود (زیان) انباشته». جست‌وجوی تراز: موقت با نام/کد/برچسب گروه، دائم با نام/کد (کد پنهان هم جست‌وجو می‌شود). آرشیو: عنوان/دسته/حساب/`String(documentNumber || id)`. «سند اختتامیه: شماره» = `closingDocNumber || 142` و افتتاحیه `openingDocNumber || 1` (پیش‌فرض‌های WebView حفظ شد).
- **پیاده‌سازی:** `domain/model/{FiscalPeriodRecord,FiscalYearSummary,FiscalSummaryAccount,FiscalArchivedDocument,FiscalYearPageSource,FiscalAccountLine,FiscalYearPreview,FiscalCardTone,FiscalPeriodCard,FiscalPeriodDetail,FiscalTrialTab,FiscalYearPageView}`، `domain/repository/FiscalYearPageRepository` (فقط چهار خواندن)، `domain/usecase/fiscal/{FiscalYearPageRules,GetFiscalYearPageUseCase}` (مانده‌ها با `LedgerBalanceCalculator.fromAggregates` روی `Dispatchers.Default`؛ `AccountExtraFields.isExplicitRoot` تزریقی)؛ داده: `data/mapper/FiscalYearPageMapper` و `data/repository/FiscalYearPageRepositoryImpl` (فقط `FiscalYearDao.getAll`، `StoredValueDao.get`، `TransactionDao.count` روی `Dispatchers.IO`)؛ `AppContainer.getFiscalYearPage`. هنوز به UI وصل نیست (۶-۲).
- **آزمون‌ها:** `FiscalYearPageRulesTest` — هر سناریو در برابر مرجع (کارت‌ها، جزئیات با `followListStatus = false` = WebView، تراز و جست‌وجو با متن ردیف WebView پس از لایه‌های 099/182، بستن خودکار/دستی، دورهٔ جدید، تراز اختتامیه، آرشیو)، برابری سال فعال با `TransactionDateLimitRules`، نگاشت‌گر (truthy، سال نمونه، مبلغ غیرعددی) و آزمون‌های `fix1`…`fix6` و `provisional*`.

#### اصلاحات اشکال‌های WebView در Native

طبق دستور صاحب پروژه اشکال‌های WebView فقط در Native اصلاح شدند؛ رفتار WebView با توابع `webView*` (و `followListStatus = false`) در همان آزمون به‌عنوان سند assert می‌شود. WebView، `main`، شِما و داده دست نخورد.

| # | WebView (چرا اشکال است) | Native | آزمون |
|---|---|---|---|
| ۱ | `Ot` برای هر عدد منفی رشتهٔ خالی برمی‌گرداند: زیان سال بسته «سود قطعی: ریال» و «+ ریال»، «زیان خالص دوره»/«سود (زیان) خالص» بی‌عدد، حساب دائم منفی تراز اختتامیه «ریال»، سند منفی آرشیو «- ریال». | مبلغ علامت‌دار: `amount` («-۲،۵۰۰،۰۰۰») و برای متن‌های پیشوندی `prefixed` (پیشوند روی مقدار اعمال می‌شود: «+» با −۲٬۵۰۰٬۰۰۰ ⇒ «-۲،۵۰۰،۰۰۰»؛ هزینهٔ منفی ⇒ «+…»؛ صفر همان «-۰»). | `fix1NegativeAmountsAreShownSigned` |
| ۲ | `vS` با باز کردن صفحه (فهرست خالی/نامعتبر) دورهٔ پیش‌فرض را در `hesabno:fiscal_years` می‌نویسد (مرجع `empty`). | پیش‌فرض `H4` فقط در حافظه؛ مخزن متد نوشتنی ندارد. سال نمونهٔ 059 هم فقط پنهان می‌شود (حذف/بازنویسی نمی‌شود). | `fix2DefaultYearIsNeverWritten`، `emptyMatchesWebViewWithTheDefaultYearInMemory` |
| ۳ | جست‌وجوی «چک و بازبینی سرفصل حساب‌ها» با `fe.accountCode.includes(j)`: هر سرفصل بی‌کد (یا بی‌نام) که نامش با عبارت نخواند `TypeError` می‌دهد و **کل صفحه سفید می‌شود** (مرجع `searchCrash`: «حقوق» در `main`). | نام/کد ناموجود = ""؛ همان نتیجهٔ فیلتر بی‌خطا. | `fix3SearchNeverCrashesOnAccountWithoutCode` |
| ۴ | مبلغ غیرعددی: `Nr` حساب را NaN می‌کند؛ حساب موقت از فهرست و جمع حذف می‌شود (هزینهٔ کل ۵۰٬۵۵۷٬۰۰۰ به‌جای ۵۶٬۴۴۷٬۰۰۰) و حساب دائم با مبلغ خالی می‌آید؛ مبلغ متنی آرشیو با حذف نویسه‌های غیررقمی نمایش داده می‌شود («12a5» ⇒ «+۱۲۵»). | **تصمیم ۴:** مبلغ غیرعددی صفر، بقیهٔ گردش حساب می‌ماند و حساب/کارت/پیش‌نمایش/سند پرچم `invalidAmount` می‌گیرد (نمایش دیداری پرچم هنوز پرسش باز است). | `fix4InvalidAmountsCountAsZeroAndAreFlagged` |
| ۵ | «تعریف دوره مالی جدید» برای سال فعال بی‌رقم: `Number("") + 1 \|\| 1406` = ۱ ⇒ «سال مالی 1» از «1/01/01» (مرجع `fallback`). | عنوان بی‌رقم ⇒ همان پیش‌فرض ۱۴۰۶. | `fix5NewPeriodTitleWithoutDigitsDefaultsTo1406` |
| ۶ | کد سرفصل با 099/182 پنهان می‌شود ولی ناهمگون: سرفصل بی‌کد «کد: · هزینه»، کددار «· بانک» و زیرحساب کددار بی‌هیچ برچسب گروه. | فقط برچسب گروه (بی «کد:» و بی «·» آویزان) برای همهٔ ردیف‌ها؛ کد فقط در جست‌وجو (مثل WebView). | `fix6AccountCodeIsNeverPartOfTheRow` |

#### انتخاب‌های موقت (پرسش باز صاحب پروژه؛ با همین پیشنهاد اجرا شد)
1. **دورهٔ غیرفعال‌شدهٔ بسته‌نشده** (`isClosed: false` + `status: "closed"` — `L` هنگام تعریف دورهٔ جدید بقیه را این‌طور می‌کند): کارت «بسته - غیرفعال» است ولی WebView جزئیاتش را با `m.isClosed` «باز- فعال جاری» با پیش‌نمایش سال فعال و دکمه‌های بستن نشان می‌دهد. **Native:** جزئیات از وضعیت کارت پیروی می‌کند (نمای بسته با مبالغ `summary` یا صفر و «—»). `provisionalDeactivatedPeriodDetailFollowsTheListStatus`.
2. **زیان سال بسته:** مبلغ علامت‌دار با همان برچسب «سود قطعی» / «سود قطعی انتقال‌یافته» (برچسب عوض نشد). `fix1…`.

#### مشاهده‌شده و بدون تغییر / برای فاز ج
- WebView کارت باز دیگر (نه سال فعال) را هم با سود/زیان سال فعال نشان می‌دهد و پنجرهٔ جزئیات هر دورهٔ باز پیش‌نمایش سال فعال است (همین رفتار حفظ شد).
- زبانهٔ تراز (موقت/دائم) میان باز و بسته شدن پنجره به یاد می‌ماند (حالت React).
- عنوان گام‌های «بستن دستی» در WebView همیشه «مرحله ۱ از ۴» می‌ماند (لایهٔ یکسان‌سازی قلم ارقام گرهٔ متن React را جابه‌جا می‌کند)؛ اگر این پنجره در ۶-۲/فاز ج ساخته شود، Native شمارهٔ گام درست را نشان می‌دهد.
- «سند اختتامیه: شماره ۱۴۲» برای سال بستهٔ بی‌`closingDocNumber` پیش‌فرض WebView است (از سال نمونه)؛ حفظ شد.
- مرتب‌سازی تاریخ شروع با `localeCompare` در Native مقایسهٔ رشته‌ای است (برای تاریخ‌های لاتین یکی است).
- بستن خودکار/دستی، بازگشایی و تعریف دورهٔ جدید (`G4`/`Bq`/`L`) نوشتنی‌اند؛ پیش‌فرض‌ها و پیش‌نمایششان در دامنه هست ولی هیچ عملی انجام نمی‌شود (فاز ج).

### commitها و CI بند ۶
- `132fcb4` (مستندات «پیگیری بند ۵»؛ کد همان `6d13574`) — run 49072207876: «Accounting and UI regression tests» ✅ سبز؛ «Build debug APK» قرمز فقط با شکست گذرای resolve افزونهٔ KSP (`com.google.devtools.ksp` … `was not found`، پیش از کامپایل؛ GUIDE §۸). کد Native همان است که در run 49071472913 هر دو job سبز بود؛ commit بعدی همه را دوباره اجرا کرد.
- `fd930b3` ۶-۱ — run 49073457593: «Build debug APK» ✅ سبز (شامل `FiscalYearPageRulesTest`)؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز).
- `830809a` (مستندات ۶-۱؛ کد همان `fd930b3`) — run 49074063315: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» قرمز فقط با آزمون زمان‌بندی شناخته‌شدهٔ WebView در `tests/layout-stability.test.cjs` («dashboard side panel «پیام‌بانک» does not keep rewriting itself after opening»، ۲۲٫۵ ثانیه)؛ همین کد در run 49073457593 در هر دو job سبز بود. توکن اجازهٔ rerun ندارد (403)؛ همین commit مستندات دوباره اجرا می‌کند.
- `a5440b6` (مستندات CI و مرجع‌های ۶-۲) — run 49075109217: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» قرمز فقط با دو آزمون زمانی شناخته‌شدهٔ `tests/layout-stability.test.cjs` (پنل «چک‌ها» و «پیام‌بانک»؛ ۴۸۹ از ۴۹۱ سبز؛ «پیگیری بند ۵»).
- مرجع‌های تصویری ۶-۲ در `work/ref-item6`: `fiscal-{list,list-bottom,detail-open,detail-closed,trial-temporary,trial-permanent,closing,archive}-{dark,light}.png` با computed style در `.txt` (`capture.cjs`، Chromium موبایل).
- `6303b52` (کاوشگر ارتفاع متن، فقط آزمون) — run 49076423002: «Accounting and UI regression tests» ✅ سبز؛ «Build debug APK» قرمز: توضیح تودرتو در KDoc کاوشگر (`/*` درون توضیح) کامپایل آزمون را شکست؛ در `f80c073` اصلاح شد.
- `f80c073` ۶-۲ (رابط Compose) — run 49077752786: هر دو job ✅ سبز.
- `e9b5f6e` (`webLineBox` + عنوان پنجره) — run 49078608497: هر دو job ✅ سبز.
- `566bf0e` (سربرگ فهرست با صفحه اسکرول می‌شود؛ کد نهایی ۶-۲) — run 49078793354: هر دو job ✅ سبز (artifact `native-screenshots` 16661462787). نتیجهٔ run همین commit مستندات در گزارش پیام بعدی ثبت می‌شود.
- `cd82b16` (مستندات ۶-۲؛ کد همان `566bf0e`) — run 49079530989: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» قرمز فقط با دو آزمون زمانی شناخته‌شدهٔ `tests/layout-stability.test.cjs` (پنل «چک‌ها» ۲۶٫۱ ثانیه و «every main tab stays still after it has settled» ۲۱٫۲ ثانیه؛ ۴۸۹ از ۴۹۱ سبز)؛ همین کد در run 49078793354 هر دو job سبز بود. طبق قاعدهٔ کار، این commit مستندات دوباره اجرا می‌کند.

### ۶-۲: رابط Compose (تیره و روشن) و اتصال پیش‌نمایش

- **ورودی:** پیش‌نمایش debug، «بیشتر» بومی ← «سال مالی و دوره‌های مالی» (شناسهٔ `fiscalYear` = `onOpenFiscalYear` ← مسیر `fiscal-years`؛ `SCREEN_FISCAL_YEARS`). مثل WebView نوار پایین برنامه ندارد؛ «‹» و Back سیستم به «بیشتر»؛ Back با پنجرهٔ باز اول تراز/اختتامیه/آرشیو و بعد جزئیات را می‌بندد. `MainActivity` و manifest تولیدی دست نخوردند.
- **پیاده‌سازی (`ui/feature/fiscal/`):** `FiscalYearsScreen` (سربرگ «دوره‌های مالی» + «N دوره ثبت‌شده»، قرص خالی راهنما با آیکون زمردی (متن با 212 پنهان)، کارت‌ها با نوار رنگی چپ، عنوان `font-mono`، تاریخ‌های 105، پایین کارت سود/زیان یا قفل و «انتخاب و عملیات ›»؛ FAB زمردی و نوار بنفش ثابت «باز کردن/بستن اتوماتیک سال های مالی»)، `FiscalPeriodSheet` (جزئیات تمام‌قد با سربرگ ثابت، شاخص‌ها و «عملیات حسابداری»)، `FiscalModalSheets` (تراز آزمایشی با دو زبانه و چیپ «صفر می‌شوند»/«منتقل می‌شوند»، جست‌وجو و لوگوی بانک 069؛ تراز اختتامیه؛ آرشیو اسناد با جست‌وجو)، `FiscalText` (متن با `WebText.Motion` و `webLineBox`)، `FiscalYearsPalette` (تیره/روشن از computed style)، `FiscalYearsUiState`/`FiscalOverlay`/`*Ui` (متن‌های قالب‌خورده؛ صفحه use case وارد نمی‌کند)، `FiscalYearsViewModel` (زبانه/جست‌وجو/انتخاب فقط در حافظه). آیکون‌های تازهٔ lucide در `LucideIcon.kt`.
- **وصل‌نشده (فقط ظاهر؛ لمس فقط `onUnwired`، هیچ نوشتن در `kv_store` یا Room):** «+» (تعریف دوره مالی جدید، `L`)، نوار پایین «باز کردن/بستن اتوماتیک سال های مالی» و «بستن اتوماتیک سال مالی» (`G4`)، «بستن دستی سال مالی (گام‌به‌گام)» (`Bq`)، «بازگشایی مجدد سال مالی» (`FiscalYearsUnwiredAction`). «چک و بازبینی حساب‌ها»، «مشاهده تراز و سند اختتامیه» و «مشاهده اسناد و تراکنش‌های این سال» فقط-خواندنی و کارا هستند.
- **اصلاح‌های تصویری پس از مقایسه:** `e9b5f6e` — `webLineBox` (بالا، «پیگیری بند ۵») و عنوان پنجره‌ها که با دو وزن فشرده می‌شد؛ `566bf0e` — سربرگ فهرست داخل همان ستون اسکرول (در WebView سربرگ `sticky` عملاً با صفحه می‌رود: مرجع `fiscal-list-bottom-*` پس از اسکرول سربرگ ندارد) و زمینهٔ `main` زیر محتوای کوتاه.
- **آزمون‌ها:** `FiscalYearsViewModelTest` (فهرست و جزئیات در برابر مرجع، سال بسته با اختتامیه و آرشیو، دورهٔ غیرفعال بی‌`summary` بی‌پنجرهٔ اختتامیه، زبانه/جست‌وجو و اصلاح ۶، بستن/باز کردن لایه‌ها) و `FiscalYearsScreenScreenshotTest` (۱۶ عکس `fiscal-{list,list-bottom,detail-open,detail-closed,trial-temporary,trial-permanent,closing,archive}-{dark,light}.png` + `bounds.txt`، رنگ پیکسل‌ها و رویدادهای وصل‌نشده) در artifact `native-screenshots`.
- **مقایسهٔ تصویری نهایی** (کد `566bf0e`، artifact 16661462787 از run 49078793354 در برابر مرجع موبایل؛ کنار هم در `work/ref-item6/cmp2/cmp-*.png`، مرجع چپ، Native راست؛ ۱۶ جفت، همه یکی‌یکی دیده شد): فهرست بالا و پایین (سربرگ اکنون مثل مرجع با اسکرول می‌رود)، جزئیات باز و بسته، تراز موقت/دائم، تراز اختتامیه و آرشیو در هر دو تم منطبق‌اند: ترتیب و ارتفاع کارت‌ها، نوارهای رنگی، نشان‌ها، تاریخ‌ها، شاخص‌ها، دکمه‌های عملیات، زبانه‌ها/چیپ‌ها، جست‌وجو، لوگوی بانک ملی، ردیف‌ها و FAB/نوار پایین. جابه‌جایی‌های باقی‌مانده ≤ ۲dp (مثلاً اولین ردیف تراز ۰٫۶dp پایین‌تر در `bounds.txt`). **اصلاح تازه‌ای لازم نشد.**
- **تفاوت‌های عمدی (اصلاح اشکال‌های ۶-۱):** مبلغ‌های منفی علامت‌دار (`fix1`: «سود قطعی: -۲،۵۰۰،۰۰۰ ریال» سال ۱۴۰۳ به‌جای «ریال»؛ «وام مسکن ۵۰،۰۰۰،۰۰۰- ریال» در اختتامیه؛ سند هزینهٔ منفی آرشیو **«+۲۵۰،۰۰۰ ریال» به رنگ رز** به‌جای «- ریال» — پرسش صاحب پروژه)؛ مبلغ متنی «12a5» در آرشیو «+۰ ریال» با پرچم (`fix4`، WebView «+۱۲۵»)؛ ردیف‌های تراز فقط برچسب گروه بی «کد: ·» و زیرحساب «جاری ملت» با «بانک» (`fix6`، به همین سبب ردیف‌های تراز دائم پس از آن ~۲–۴dp پایین‌ترند).
- **مصنوعات مرجع (نادیده):** پس‌زمینهٔ روشن‌ترِ hover روی یک کارت/ردیف در مرجع‌ها (کارت ۱۴۰۴ در `fiscal-list-light`، کارت ۱۴۰۳ در `fiscal-list-bottom-light`، ردیف «سرمایه اولیه» در `fiscal-trial-permanent-light`) از جای نشانگر Playwright است، نه طراحی؛ Native hover ندارد. سایه‌ها و انیمیشن‌ها هم مثل صفحه‌های قبلی رسم نمی‌شوند.
- **انتخاب‌های موقت ۶-۱ (هنوز در انتظار تأیید):** جزئیات دورهٔ غیرفعال‌شدهٔ بسته‌نشده از وضعیت فهرست پیروی می‌کند؛ زیان سال بسته علامت‌دار با همان برچسب «سود قطعی».

## بند ۷ (فاز الف): «پشتیبان‌گیری و بازیابی داده‌ها» (`vq` + 078/108/203) و «فایل‌های خروجی و بایگانی گزارش‌ها» (`yq`)

### ۷-۱: خواندن پشتیبان‌ها، قواعد دامنه و مخزن فقط-خواندنی

- **منبع رفتار:** پنجرهٔ `vq` در `067-inline.js` (زبانهٔ پشتیبان‌گیری: `hesabno:last_backup_date`، «N سند فعال» = `transactions.length`، `readGdStatus` ← `HnBridge.getCloudDriveStatus`؛ زبانهٔ بازیابی: `U4` ← `gq` «سپر سلامت فایل پشتیبان»)، اسکریپت 078 (کارت ثابت «بررسی سلامت داده‌ها» با ۲۲ کلید، نشان «غیرقابل‌بازگشت» ریست)، 108 (`backupKeys` ۲۴ کلیدی، `legacyBackupKeys` ۲۳ کلیدی، `validateResetData`)، 203 (پشتیبان رمزگذاری‌شده: PBKDF2-SHA256 ۳۱۰٬۰۰۰ دور + AES-GCM)، ماژول خالص `src/domain/backup.js` (`validateEnvelope`/`planRestore`) و صفحهٔ `yq` (`o2` ← `hesabno:exported_files`). `MainActivity` فقط برای وضعیت درایو خوانده شد (`hesabno_cloud_prefs`: `cloud_drive_uri`/`cloud_drive_name`/`cloud_drive_last_sync`).
- **قانون ۳ GUIDE (پشتیبان‌های قدیمی):** `data/backup/{BackupFileParser,BackupStorageExtractor,BackupStorageSnapshot,EncryptedBackupDecoder}` هر چهار شکل را بی‌اتلاف می‌خوانند: 5.1 با `storageData` ۲۴ یا ۲۳ کلیدی (دستی، پیش از ریست، درایو)، پشتیبان خودکار/چرخشی با `entries` (000a)، 5.1 فقط با آرایه‌ها، و `entries` پشتیبان رمزگذاری‌شدهٔ 203 پس از رمزگشایی (PBKDF2 با `Mac` و base64 با `kotlin.io.encoding` چون `PBKDF2WithHmacSHA256`/`java.util.Base64` پیش از API 26 نیستند؛ minSdk 24). خروجی همان رشته‌های خام است تا `LegacySnapshotParser` بخواند. «سپر سلامت» Native (`domain/usecase/backup/BackupAnalysisRules` + `BackupStorageKeys`، مدل‌های `Backup*`) همان `routesToGq`/`gq`/`validateResetData`/`planRestore` است.
- **fixture تفاضلی:** `tools/js/native-backup-fixtures.cjs` با کد واقعی WebView (`gq`/`U4` از 067، 108، `backup.js`، قالب 203 با salt/iv ثابت) فایل `app/src/test/resources/backup/js-backup-fixtures.json` (۲۲ پشتیبان **مصنوعی**: دستی، ریست تومانی، ۲۳ کلیدی، بی‌`storageData`، خودکار، نسخهٔ عددی، بی‌نسخه، خالی، رمزگذاری‌شده، نسخهٔ ناپشتیبان، آرایهٔ گم‌شده/غیرآرایه، سند غیرشیء، مبلغ نامعتبر، کلید ناشناخته، مقدار غیررشته، JSON خراب/فاصله، snapshot محلی، آرایهٔ ریشه، شبه‌پارمیس) را می‌سازد؛ `tests/native-backup-fixtures.test.cjs` تازگی آن را در CI قفل می‌کند (هیچ دادهٔ کاربر؛ آزمون الگوی ایمیل/موبایل/شبا را رد می‌کند).
- **مخزن و قواعد صفحه:** `domain/repository/{BackupPageRepository,CloudDriveStatusRepository}` (فقط خواندن)، `data/repository/BackupPageRepositoryImpl` (`stored_values.get` و شمارش‌های `DataHealthDao` — DAO تازه فقط `COUNT(*)`، **بدون تغییر شِما**، نسخه ۱) و `CloudDriveStatusRepositoryImpl` (فقط `getString` از `AppContainer`؛ هیچ `edit()`)، `data/mapper/{ExportedFilesJsonMapper,ExportedHtmlReportMapper}`؛ قواعد `domain/usecase/backup/{BackupPageRules,DataHealthRules,ExportedFilesRules}` و `GetBackupPageUseCase` (+ لوگوی 069 مقدار «بانک X» خلاصهٔ نمایشگر) در `AppContainer.getBackupPage`.
- **«بررسی سلامت داده‌ها» روی Native:** همان ۲۲ کلید و همان متن («N بخش سالم است ✓» با ارقام لاتین، «خطا در N بخش»، «داده‌ای برای بررسی وجود ندارد»). مقدار خام `stored_values` با JSON سخت‌گیر (مثل `JSON.parse`؛ BOM و متن خالی نامعتبر) سنجیده می‌شود و کلید جدول‌دار با ردیف داشتن «موجود و سالم» است؛ **جدول خالی = کلید ناموجود** (Native آرایهٔ خالی `[]` را جدا نگه نمی‌دارد). پس روی دادهٔ مرجع، WebView «11 بخش سالم است ✓» (آرایه‌های خالی هم شمرده می‌شوند) و Native فقط بخش‌های ناخالی را می‌شمارد (تفاوت عمدی ثبت‌شده؛ `BackupPageRulesTest.dataHealthChecksThe22KeysOfScript078OnNativeData`).
- **آزمون‌ها:** `BackupFixturesTest` (۱۰: فهرست کلیدها = 108، هر fixture = `gq`، `validateResetData`/`planRestore`، ۲۳ کلیدی، خواندن بی‌اتلاف، ارز پاکت دست‌نخورده، آرایه‌ها، رمزگشایی و رمز اشتباه، بردار آزمون PBKDF2، معنای `String()`/`Number()`)، `BackupPageRulesTest` (۸). اجرای محلی با JDK 17 + kotlinc 2.2 (فقط domain/data): ۱۸ از ۱۸.

#### اصلاحات اشکال‌های WebView در Native (بند ۷)

طبق دستور صاحب پروژه فقط در Native؛ رفتار WebView در آزمون‌ها با مقدارهای مرجع (`backup/exported-files-reference.json` → `webView`، fixtureها) یا توابع `webView*` به‌عنوان سند assert می‌شود. WebView، `main`، شِما و داده دست نخورد.

| # | WebView (چرا اشکال است) | Native | آزمون |
|---|---|---|---|
| ۱ | شمارنده‌های زبانه‌های «همه/اکسل/PDF» و «N فایل ذخیره‌شده» همیشه «۰» می‌مانند (لایهٔ یکسان‌سازی ارقام گرهٔ متن React را جابه‌جا می‌کند و به‌روزرسانی گم می‌شود؛ مرجع `exported-*` با چهار فایل). | شمار واقعی («همه (۴)»، «اکسل (۲)»، «PDF (۱)»، «۴ فایل ذخیره‌شده»؛ پس از زبانه/جست‌وجو شمار نمایش‌داده‌شده). | `exportedFilesListMatchesYqWithRealCounters`، `listShowsRealCountersAndFormattedRows` |
| ۲ | هر غیراکسل نشان «پی‌دی‌اف PDF» و کاشی PDF می‌گیرد؛ فایل پشتیبان JSON هم «PDF» دیده می‌شود. | `fileType === "json"` یا `reportType === "backup"` ⇒ نشان بنفش **«پشتیبان JSON»** (تصمیم قطعی مالک ۱۴۰۵/۰۹/۲۳؛ کاشی/آیکون مثل WebView). | `jsonBackupGetsItsOwnBadgeInNative` |
| ۳ | پانویس نمایشگر «نام فایل: …» تاریخ داخل نام (`1405-09-22`) را با لایهٔ 105 به «امروز، ۲۲ آذر ۱۴۰۵» تبدیل می‌کند (نام واقعی فایل خراب نمایش داده می‌شود). | نام واقعی فایل. | `viewerKeepsTheRealFileNameAndParsesTheHtmlReport` |
| ۴ | جست‌وجو با `S.title.toLowerCase()`/`S.createdAt…`: قلمی بی‌عنوان یا بی‌تاریخ ایجاد `TypeError` می‌دهد و صفحه سفید می‌شود؛ مقدار JSON غیرآرایه (`a.filter`) و قلم null هم صفحه را می‌شکنند. | فیلد گم‌شده = ""؛ مقدار نامعتبر/غیرآرایه = فهرست خالی؛ قلم غیرشیء نادیده. | `searchNeverCrashesOnMissingFieldsAndInvalidValuesAreEmpty` |
| ۵ | باز کردن پنجرهٔ پشتیبان‌گیری `hesabno:local_snapshots` را با `B0` نرمال و **بازنویسی** می‌کند و `hesabno:currency` را می‌خواند (فقط با نمایش پنجره دادهٔ کاربر تغییر می‌کند). | هیچ نوشتن و هیچ خواندن ارز/snapshotها (فقط `hesabno:theme`، `hesabno:last_backup_date`، شمار اسناد). | `backupTabShowsLastBackupDocumentCountAndDriveLikeVq`، `backupTabTextsFollowVq` |
| ۶ | بازیابی `hesabno:currency` پشتیبان را هم می‌نویسد (پشتیبان تومانی ⇒ نمایش ×۱۰ کل داده). | نقشهٔ بازیابی Native (`plan`، `entriesPlan`) کلید ارز را هرگز نمی‌نویسد/پاک نمی‌کند (`skipped`)؛ مبلغ‌ها همان مقدار فایل (بی ×۱۰/÷۱۰). | `resetDataValidationAndRestorePlanMatchWebView`، `envelopeCurrencyIsPreservedUntouchedAndNeverBecomesAStorageWrite`، `encryptedBackupDecryptsLosslesslyWithItsPassphraseOnly` |
| ۷ | پشتیبان رمزگذاری‌شده در زبانهٔ بازیابی رد می‌شود و کاربر به «بخش پشتیبان رمزگذاری‌شده در تب پشتیبان‌گیری» فرستاده می‌شود که در رابط وجود ندارد (پشتیبان رمزگذاری‌شده عملاً بازیابی‌ناپذیر). | Native آن را با عبارت عبور رمزگشایی می‌کند (رمز اشتباه ⇒ خطا) و برای فاز ج نقشهٔ بی‌ارز می‌سازد. | `encryptedBackupDecryptsLosslesslyWithItsPassphraseOnly` |

### ۷-۲: رابط Compose (تیره و روشن) و اتصال پیش‌نمایش

- **ورودی:** پیش‌نمایش debug، «بیشتر» بومی ← «پشتیبان‌گیری و بازیابی داده‌ها» (`SCREEN_BACKUP`) و «فایل‌های خروجی و گزارش‌ها» (`SCREEN_EXPORTED`)؛ دو صفحه دوطرفه به هم پیوند دارند (دکمهٔ «فایل‌های خروجی» سربرگ پشتیبان‌گیری و «پشتیبان‌گیری و بازیابی اطلاعات» سربرگ خروجی‌ها)؛ بستن/بازگشت به صفحهٔ مبدأ. Back اول لایهٔ ریست/پاک‌سازی/نمایشگر را می‌بندد. `MainActivity` و manifest تولیدی دست نخوردند.
- **پیاده‌سازی:** `ui/feature/backup/` (`BackupScreen`: سربرگ، دو زبانه، کارت آخرین پشتیبان + «N سند فعال»، گوگل درایو «آماده اتصال»/«متصل به درایو ✓» با «فایل متصل: … • آخرین همگام‌سازی: دیروز، …»، JSON، اکسل، ریست با نشان «غیرقابل‌بازگشت»، زبانهٔ بازیابی (پارمیس، درایو، دستگاه)، کارت ثابت سلامت و لایهٔ هشدار ریست؛ `BackupPalette`، `BackupUiState`/`BackupTab`/`BackupUnwiredAction`، `BackupViewModel`) و `ui/feature/exported/` (`ExportedFilesScreen`، `ExportedFileViewer` با خلاصهٔ دوستونی + لوگوی 069، جدول `tableData` با اسکرول افقی و تاریخ‌های سلول با برچسب 105، **گزارش HTML ساده‌شدهٔ بومی** — کارت سفید با عنوان/زیرعنوان/کادر اطلاعات/جدول/جمع‌ها/پانویس از متن `contentHtml`، بی‌WebView و بی‌اجرای HTML — و لایهٔ «پاک‌سازی تمام فایل‌های خروجی؟»؛ `ExportedFilesPalette`، `ExportedFilesUiState`/`ExportedFileUi`/`ExportedFilesUnwiredAction`، `ExportedFilesViewModel`). متن با `WebText.Motion` و `webLineBox` (`FT` بند ۶)؛ `font-mono` = وزیرمتن + `tnum`. آیکون‌های تازهٔ lucide: `Download`، `Upload`، `FileSpreadsheet`، `TriangleAlert`.
- **فقط ظاهر (لمس فقط `onUnwired`؛ هیچ نوشتن در `kv_store`/Room/فایل، هیچ اتصال درایو؛ فاز ج):** پشتیبان‌گیری: «اتصال و ذخیره در گوگل درایو»، «همگام‌سازی فوری با گوگل درایو»، «تغییر مسیر»، «قطع»، «دانلود فایل پشتیبان (JSON)»، «دریافت فایل اکسل»، «باز کردن ابزار ورود و آنالیز پارمیس (.par)»، «انتخاب فایل پشتیبان از گوگل درایو»، «انتخاب فایل پشتیبان از دستگاه»، «پشتیبان‌گیری و ریست برنامه»، «ریست بدون پشتیبان»، «تعمیر ایمن»؛ خروجی‌ها: «ذخیره»/«ذخیره فایل»، «حذف از بایگانی» و «حذف همه». کارا و فقط-خواندنی: زبانه‌ها، «بررسی سلامت داده‌ها» (فقط شمارش)، باز/بستن لایهٔ ریست، جست‌وجو، نمایشگر، لایهٔ پاک‌سازی (بی‌حذف).
- **آزمون‌ها:** `BackupViewModelTest` (۳)، `ExportedFilesViewModelTest` (۲) و `BackupScreenScreenshotTest`/`ExportedFilesScreenScreenshotTest` (۲۴ عکس هم‌نام مرجع‌ها: `backup{,-empty,-bottom,-connected,-reset,-restore}-{dark,light}` و `exported{,-empty,-excel,-table,-html,-clear}-{dark,light}` + `bounds.txt`، رنگ پیکسل‌ها، رویدادهای وصل‌نشده و صفر نوشتن) در artifact `native-screenshots`.

- **اصلاح‌های تصویری پس از مقایسه (`f7d8c7f`، `8f78575`، `46af6d1`):** متن «فایل متصل: …» کارت درایو مثل Blink پس از «-» میان دو حرف می‌شکند (`WebText.blinkHyphenBreaks`، U+200B؛ شکست‌دهندهٔ اندروید کل نام فایل را به سطر بعد می‌برد و کارت ۱۷dp بلندتر می‌شد)؛ نشان «غیرقابل‌بازگشت» ۳dp پایین‌تر (inline-block روی خط پایهٔ جعبهٔ سطر ۲۲٫۵px؛ ستون ۴۰ مثل مرجع)؛ دکمه‌های لایهٔ ریست بی‌فاصلهٔ افقی (`padding: 9.375px 0`؛ «پشتیبان‌گیری و ریست / برنامه»)؛ ردیف راهنمای خروجی‌ها مثل مرجع (آیکون `hard-drive` با flex-shrink در جعبهٔ ۸px فشرده، متن بی‌فاصله کنار شمارندهٔ ۴۶٫۲۵dp ⇒ دو سطر نه سه)؛ نام فایل کارت با `dir="ltr"` (ترتیب bidi «22-09-1405_…ملی.pdf.html» مثل WebView، چسبیده به راست، «…» در انتها)؛ ردیف زمان/حجم ۱۴٫۱dp زیر نام فایل (فاصلهٔ اندازه‌گیری‌شدهٔ مرجع؛ هر کارت ۸٫۴dp کوتاه بود)؛ برچسب‌های خلاصهٔ نمایشگر در جعبهٔ سطر ۱۵ (خانه‌های ۳۳/۳۰)؛ گزارش HTML بومی با جعبه‌های سطر مرجع (h1 ۱۸/۲۴، زیرعنوان ۱۲/۱۶، `.meta-box` ۱۱/۱۴٫۶۷، پانویس ۱۰/۱۳٫۳۳) و تقسیم flex-shrink نسبی قلم‌های `.meta-box` (`MetaRow`)؛ برچسب تاریخ نسبی 105 («دیروز، ۲۱ آذر ۱۴۰۵» در کارت درایو، «امروز، ۲۲ آذر ۱۴۰۵» در meta گزارش) مثل span جدای WebView یک‌تکه می‌ماند (`WebText.nowrapDateLabel`، NO-BREAK SPACE). آزمون رنگ زمینهٔ سربرگ `backupDark/Light` نقطهٔ نمونه را از ۲۰۰dp (روی متن عنوان) به ۱۳۰dp (زمینهٔ سربرگ) برد؛ همان دو رنگ مورد انتظار، assertion سست نشد.
- **اصلاح فقط Native (قطعی، تصمیم مالک ۱۴۰۵/۰۹/۲۳؛ مثل «حذف» بند ۴):** دکمهٔ «تغییر مسیر» کارت درایو در تم روشن: WebView متن را slate-600 (`#475569`) می‌کند ولی زمینهٔ `bg-stone-700/80` تیره می‌ماند (کنتراست ~۱٫۳:۱، ناخوانا)؛ Native متن تم تیره (`#E5E7EB`) را روی همان زمینه می‌گذارد. سند WebView: `BackupPalette.WEBVIEW_LIGHT_CHANGE_TEXT` و `BackupPaletteTest.webViewLightChangeRouteTextIsUnreadable`؛ آزمون Native: `nativeLightChangeRouteTextIsReadableOnTheSameBackground` (کنتراست ≥ ۴٫۵).

#### مقایسهٔ تصویری ۷-۲ (۲۴ جفت، مرجع موبایل Chromium `work/ref-item7`)
- روش: artifact `native-screenshots` هر run، کنار هم در `work/ref-item7/cmp{1,2,3}/cmp-*.png` (مرجع چپ، Native راست) و اسکریپت `delta7.py` (جای مرکز هر گرهٔ متن هم‌متن در `bounds.txt` در برابر جعبهٔ DOM مرجع)؛ همهٔ ۲۴ جفت یکی‌یکی دیده شد.
- دور ۱ (کد `c0d6e53`، run 49228927486): کارت درایو متصل ۱۷dp بلند (شکست نام فایل)، نشان ریست ۲٫۴dp بالا، ردیف راهنمای خروجی‌ها سه سطری (کل فهرست ۱۷dp پایین)، ترتیب bidi نام فایل، خلاصهٔ نمایشگر ۲+۲dp بلند، گزارش HTML با جعبه‌های سطر بزرگ‌تر. ⇒ `f7d8c7f`.
- دور ۲ (کد `f7d8c7f`، run 49230603647): پشتیبان‌گیری (شش نما × دو تم) و بالای خروجی‌ها، نمایشگر جدول و سربرگ/meta گزارش HTML منطبق (≤ ۱dp)؛ هر کارت فایل ۸٫۴dp کوتاه و برچسب دوخطی دکمهٔ میانی لایهٔ ریست جای دیگری می‌شکست ⇒ `8f78575`.
- دور ۳ (کد `8f78575`، run 49231363837): همهٔ ۲۲ نمای غیر HTML با جابه‌جایی عمودی مرکز متن ≤ ۱dp (بیشینه: پشتیبان‌گیری ۰٫۸، خروجی‌ها ۱٫۰)؛ تنها تفاوت، جای شکست سطر (نه ارتفاع) برچسب تاریخ نسبی در کارت درایو و meta گزارش ⇒ `46af6d1`.
- دور ۴ (کد `46af6d1`، run 49232164982، artifact 16725537713، `work/ref-item7/cmp4`): ۲۲ نما منطبق (≤ ۱dp عمودی؛ تفاوت‌های افقی باقی‌مانده فقط جعبهٔ دکمه/سلول DOM در برابر جعبهٔ متن Native است، نه جابه‌جایی) و شکست سطرها مثل مرجع؛ در `exported-html-*` سربرگ، meta، جمع‌ها و پانویس منطبق و فقط جدول گزارش (پایین) عمداً متفاوت. **اصلاح دیگری لازم نشد.**
- **تفاوت‌های عمدی/ثبت‌شده:** شمارنده‌های واقعی («همه (۴)»… به‌جای «(۰)»؛ اصلاح ۱)، نشان بنفش «پشتیبان JSON» (اصلاح ۲، قطعی ۱۴۰۵/۰۹/۲۳)، نام واقعی فایل در پانویس نمایشگر (اصلاح ۳)؛ نمای پایین با دادهٔ مصنوعی در هر دو «11 بخش سالم است ✓» است (روی دادهٔ واقعی با جدول خالی، شمار Native کمتر است: تفاوت عمدی ۷-۱ «جدول خالی = کلید ناموجود»)، رنگ متن «تغییر مسیر» روشن (قطعی، بالا)؛ فاصلهٔ اضافهٔ WebView پیش از «،» در «تاریخ ایجاد: ۲۲ آذر ۱۴۰۵ ، ۱۰:۴۱» و تاریخ کارت‌ها کپی نشد (قطعی ۱۴۰۵/۰۹/۲۳؛ به همین سبب شکست دوخطی زیرعنوان نمایشگر کمی فرق می‌کند)؛ **گزارش HTML ساده‌شدهٔ بومی:** جدول آن پهنای ستون را از محتوا می‌گیرد و اسکرول افقی دارد، ولی WebView جدول HTML را با الگوریتم auto-layout پهن‌تر از کارت می‌کشد و بریده نشان می‌دهد (ستون «ردیف» ۱۶۲px، سلول‌های تاریخ با لایهٔ 105 تا قلم ۷px کوچک) — بازتولید نشد (بی‌اجرای HTML؛ پرسش مالک)؛ رنگ خاکستری‌آبی کم‌رنگ لایهٔ 105 روی تاریخ meta گزارش (`rgb(185, 203, 212)` روی سفید، ناخوانا) کپی نشد و تاریخ به رنگ متن گزارش است. سایه، hover و انیمیشن مثل صفحه‌های قبلی رسم نمی‌شوند.

### commitها و CI بند ۷
- `a48bc42` ۷-۱الف؛ `89a350a` گام سریال CI (`tests/layout-stability.test.cjs` با `--test-concurrency=1` پس از اجرای موازی؛ **از همین run 49223905562 فعال**، هر دو job ✅ سبز)؛ `5438dc8` ۷-۱ب (run 49225101191 هر دو job ✅ سبز).
- `4e71ccf` ۷-۲ (run 49227551086) و `2380064` اصلاح‌های ۶ و ۷ (run 49227985063): «Build debug APK» قرمز فقط با شکست گذرای resolve افزونهٔ KSP (`com.google.devtools.ksp:2.2.0-2.0.2 … was not found`، پیش از کامپایل). مصنوع روی Maven Central و Plugin Portal موجود است و `pluginManagement` از قبل `google()`، `mavenCentral()`، `gradlePluginPortal()` را به همین ترتیب دارد؛ پس تغییر پیکربندی لازم نشد.
- `c0d6e53` (نسخهٔ اول این ممیزی) — run 49228927486: «Accounting and UI regression tests» ✅ سبز؛ «Build debug APK»: **کد ۷-۲ برای نخستین بار کامپایل شد** (۴۲۸ آزمون JVM، ۲ شکست): `BackupScreenScreenshotTest.backupDark/Light` رنگ زمینهٔ سربرگ را روی متن عنوان (۲۰۰dp) نمونه می‌گرفت.
- `f7d8c7f` (اصلاح‌های تصویری دور ۱ + نقطهٔ نمونهٔ آزمون + اصلاح موقت «تغییر مسیر») — run 49230603647: **هر دو job ✅ سبز** (نخستین سبز کامل کد ۷-۲).
- `8f78575` (اصلاح‌های دور ۲) — run 49231363837: هر دو job ✅ سبز.
- `46af6d1` (اصلاح دور ۳، کد نهایی ۷-۲) — run 49232164982: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز).
- `fbc240d` (مستندات کامل بند ۷) — run 49232995720؛ نتیجهٔ آن و run همین commit (تصمیم‌های قطعی ۱۴۰۵/۰۹/۲۳) در گزارش پیام بعدی ثبت می‌شود.

## تصمیم‌های مالک (۱۴۰۵/۰۹/۲۲ — 2026-12-13) — نهایی

این تصمیم‌ها **قطعی** هستند و جای پیشنهادهای «در انتظار تأیید» بندهای ۵ و ۶ و «پیگیری بند ۵» را می‌گیرند:

1. **`WebText.Motion` و `webLineBox` برای صفحه‌های قدیمی‌تر:** اعمال می‌شود، **صفحه‌به‌صفحه** و هر صفحه با مقایسهٔ تصویری در برابر مرجع موبایل (نه یک‌جا).
2. **مرجع موبایل** (`isMobile: true`، Chromium با `--font-render-hinting=none`، ۳۹۳×۸۷۳) روش رسمی مرجع است؛ صفحه‌های بندهای ۱ تا ۴ با این مرجع دوباره سنجیده می‌شوند.
3. **گام سریال CI** برای `tests/layout-stability.test.cjs` (`--test-concurrency=1` پس از اجرای موازی): انجام شد (`89a350a`، از run 49223905562 فعال؛ هیچ آزمون، assertion یا timeout عوض نشد، نام jobها همان).
4. **اسکریپت‌های گرفتن مرجع** (`work/ref-item*/capture.cjs`، `boot.cjs`، `seed*.cjs`، `conv.cjs`، `dumpel.cjs`) به `tools/` مخزن منتقل می‌شوند (گذر بعدی).
5. **بند ۶ — دورهٔ غیرفعال‌شدهٔ بسته‌نشده:** جزئیات از وضعیت فهرست پیروی می‌کند (همان پیاده‌سازی فعلی).
6. **بند ۶ — زیان سال بسته:** علامت‌دار با همان برچسب «سود قطعی» (مثلاً «سود قطعی: -۲،۵۰۰،۰۰۰ ریال»؛ همان پیاده‌سازی فعلی).
7. **بند ۶ — سند هزینهٔ منفی در آرشیو:** به رنگ رز با «+…» («+۲۵۰،۰۰۰ ریال»؛ همان پیاده‌سازی فعلی).
8. **بند ۶ — «سند اختتامیه: شماره ۱۴۲»** برای سال بستهٔ بی‌`closingDocNumber` (پیش‌فرض WebView) می‌ماند.
9. **بند ۵:** ردیف «جداسازی ارقام» (فقط قالب ارقام، بی‌واحد پول) می‌ماند؛ «شبکه ✓ مجاز» مثل WebView می‌ماند؛ اثر انگشت بی‌PIN در فاز ج روشن نمی‌شود (مسدود).
10. **فاز د (مهاجرت):** پیش از هر تبدیل، `hesabno:currency` دادهٔ کاربر دوم بررسی می‌شود و اگر `toman` بود، پیش از هر تبدیلی از صاحب پروژه پرسیده می‌شود (همان قاعدهٔ ۳ تصمیم‌های ۱۴۰۵/۰۹/۲۰–۲۱).

**تصمیم‌های قطعی مالک برای بند ۷ (۱۴۰۵/۰۹/۲۳ — 2026-12-14، ساعت ۱۰:۴۲):** (۱) نشان بنفش «پشتیبان JSON» برای فایل پشتیبان در خروجی‌ها می‌ماند (اصلاح ۲، دیگر موقت نیست)؛ (۲) اصلاح خوانایی «تغییر مسیر» تم روشن در Native قطعی است؛ (۳) فاصلهٔ اضافهٔ WebView پیش از «،» در تاریخ ایجاد کپی نمی‌شود. **بند ۸:** ده پیشنهاد `work/ref-item8/PLAN.md` پذیرفته شد، از جمله نبودِ ورودی پروفایل ← تنظیمات پایه (در ممیزی بند ۸ ثبت می‌شود).

**هنوز در انتظار مالک (از بند ۷؛ اجرا شده با پیشنهاد):** گزارش HTML ساده‌شدهٔ بومی به‌جای بازتولید جدول بریدهٔ WebView (پیشنهاد: Native بماند؛ بازتولید auto-layout جدول HTML با سلول‌های تاریخ ۷px خود اشکال WebView است).

## گذر میانی (پس از بند ۷، ۱۴۰۵/۰۹/۲۳–۲۴ — 2026-12-14/15) — بسته شد

**دامنه (تصمیم مالک ۱۴۰۵/۰۹/۲۴ — 2026-12-15، ساعت ۰۹:۲۸):** گذر فقط برای ابزار مرجع، خانه، دفتر تراکنش‌ها، فرم ثبت (+ صفحه‌کلید مبلغ)، «سرفصل حساب‌ها» و «گزارش‌ها» انجام و بسته شد. بقیهٔ صفحه‌ها **به تعویق افتاد** تا همراه بندهای بعدی سنجیده شوند (پایین). پرچم‌های صفحه‌به‌صفحهٔ `LocalWebTextMetrics` و `LocalWebTabularDigits` **می‌مانند** (حذف نمی‌شوند) تا صفحه‌های معوق دست‌نخورده بمانند.

**روش:** مرجع موبایل (`tools/reference-capture`، تصمیم مالک ۱۴۰۵/۰۹/۲۲) و artifact `native-screenshots` (با `SemanticsBoundsDump`)؛ معیار: اختلاف مرکز عمودی متن‌ها ≤ ۲dp (`compare/text-delta.py`) و نگاه چشمی به هر جفت. کاوش رقم جدول‌وار (`font-variant-numeric` هر متن رقم‌دار در DOM مرجع) برای هر صفحه اجرا شد: در خانه، تراکنش‌ها، فرم ثبت، حساب‌ها و گزارش‌ها هر متن رقم‌دار tabular است ⇒ `LocalWebTabularDigits = true`.

**کامیت‌ها و CI:**
- `c55acf3` پایهٔ گذر (`SemanticsBoundsDump` همهٔ ریشه‌های semantics)؛ `8e4b6fb` ابزار مرجع به `tools/reference-capture` (تصمیم ۴).
- خانه: `d1809b9`، `16e0472` (دامنه: ابزار متن مشترک خانه در ۱۱ صفحهٔ دیگر هم هست ⇒ پرچم صفحه‌ای)، `a7167ad` («ریال» hero روی خط پایه)؛ run 49238396128 روی `a7167ad` قرمز (آزمون نشان وام گره ادغام‌شده را می‌خواند) ⇒ `e7ae7ff` (run 49470160306: آزمون‌ها سبز، ساخت APK قرمز) ⇒ head بعدی `93bbc64` هر دو job سبز (run 49472026765).
- تراکنش‌ها: `cbbce9b`؛ فرم ثبت و صفحه‌کلید: `d2d1e1e`، `93bbc64` (خطاهای درون‌خطی مثل WebView، ثبت مثل کاربر در job مرجع)، `7ea0a92` (۸٫۵dp زیر textarea توضیحات).
- تراکنش/خانه/فرم: `16b5f49` (نماد کارت طبق اسکریپت 129: تصویر طرف حساب، وگرنه 📉 هزینه / 📈 بقیه؛ `TransactionListRules.counterpartyIcon` + آزمون مرجع seed9؛ رقم جدول‌وار) — run 49472864190 هر دو job سبز.
- حساب‌ها: `848e718` (run 49473810119 هر دو سبز)، `d1ec295`، `14d8db0` (run 49477000390).
- گزارش‌ها: `3356ddc` (run 49474360821 هر دو سبز)، `6d6c593` (run 49475924676).
- `9d2560c`/`cde26b0` (چک‌ها/پیامبانک) پیش از تصمیم دامنه push شدند؛ کد صفحه‌ها در `54a7904` به حالت پیش از گذر برگشت (فقط jobهای مرجع `screens/seeds` چک و پیامبانک ماندند). run 49475482710 روی `54a7904`: ساخت APK فقط با 429 مخزن Maven (`nativeruntime-dist-compat`) قرمز شد — گذرا؛ headهای بعدی سبز.

**نتیجه (بیشینهٔ |ΔCy| متن‌ها، dp؛ قبل ⇐ بعد):**
| صفحه | قبل | بعد | توضیح باقی‌مانده |
|---|---|---|---|
| خانه | ۵٫۲ (hero) | ≤ ۴ تا پایین ویجت‌ها، ۸٫۹ زیر کارت وام | رانش پذیرفته‌شدهٔ Robolectric (~۰٫۶dp/ردیف دسته‌ها) + اشکال مستند نشان وام WebView (پایین) |
| تراکنش‌ها | — | ۲٫۷ پس از ۵ کارت | رانش پذیرفته‌شده |
| فرم ثبت (خطا) | ۷٫۱ (کارمزد و پایین‌تر) | ۲٫۱ | پیام خطای مبلغ دوخطی در مرجع (۲۰٫۳ در برابر ۱۵) |
| صفحه‌کلید مبلغ | ۷٫۴ | ≤ ۲٫۱ | — |
| حساب‌ها (هزینه/دارایی) | ۱۴٫۲ / ۹٫۹ (آینه‌شده) | ۶٫۱ / ۶٫۵ (run 49477000390) | ثابت ~۲dp از سربرگ چسبان تا شمار («۹۳ سرفصل/حساب»؛ پیدا نشد، هر جزء < ۱dp) + رانش ~۰٫۳–۰٫۵dp/ردیف؛ تا بالای صفحهٔ اول ≤ ۳٫۲ |
| گزارش‌ها (مقایسه/روزانه) | ۵٫۹ / ۵٫۶ | ۱٫۸ / ۲٫۱ | — |

**اشکال‌های Native که این گذر پیدا و اصلاح کرد:**
- **حساب‌ها آینه می‌شد:** `AccountsScreen` جهت و مقیاس قلم را اجباری نمی‌کرد؛ با زبان انگلیسی دستگاه/آزمون ردیف‌ها، زبانه‌ها و منوی ⋮ چپ‌به‌راست بودند و منو بیرون صفحه باز می‌شد. اکنون مثل بقیهٔ صفحه‌ها RTL و `fontScale = 1`؛ منو در `left-0` ظرف دکمه‌ها.
- **منوی ⋮ حساب غیرفعال ناپدید می‌شد:** `Modifier.alpha(0.4)` لایه‌ای به اندازهٔ کارت می‌سازد و منوی بیرون‌زده را می‌برید؛ اکنون شفافیت گروهی بی‌بُرش (`Modifier.dimmed`) و منو با ۴۰٪ روی ردیف‌های بعدی مثل WebView.
- حساب‌ها: فاصلهٔ «افزودن تفضیلی» دو برابر (Spacer درون `spacedBy`)، خط جزئیات `mt-0.5` (۴ بود) و بلوک نام با جزئیات بالا‌چین؛ گزارش‌ها: حاشیهٔ ۱px CSS بیرون padding (کارت‌ها، جعبهٔ حالت، دورهٔ وسط، تاگل) و `divide-y` داخل ردیف (۴۶٫۵dp)، `tracking-tight`؛ فرم ثبت: جای خط پایهٔ textarea.

**اشکال WebView (مستند، Native نگه داشته شد):** اسکریپت 240 (auto-fit) `flex-wrap` را نادیده می‌گیرد و نشان پیچیدهٔ «N وام فعال» کارت وام خانه را به ۷px کوچک می‌کند؛ Native همان ۱۰px/۱۵ را نگه می‌دارد (`WEBVIEW_WRAPPED_BADGE_FONT_PX` + `HomePaletteTest`؛ آزمون تصویری جعبهٔ سطر ۱۰px/۱۵ را می‌سنجد). همین اسکریپت مبلغ‌های ردیف گزارش را گاهی به ۱۰٫۵۷px کوچک می‌کند (۷۰۰،۰۰۰ تا ۲۵۰،۰۰۰ ریال، عرض ۶۶)؛ Native ۱۱px می‌ماند (اختلاف افقی ≤ ۴dp، ثبت برای بند ۹).

**اختلاف‌های شناخته‌شده (عمدی/پذیرفته):** رانش ~۰٫۶dp/ردیف Robolectric (موقت، در انتظار مالک)؛ 📈 برای انتقال/اصلاحی طبق اسکریپت 129 (موقت)؛ رنگ خطای کارمزد = رنگ خطای انتخابگر (موقت)؛ نقطهٔ پینگ متحرک نشان پیامبانک (انیمیشن) — صفحهٔ معوق؛ حساب منطبق پیامبانک با `bankName` برابر (تصمیم ۱۰، «ملت جاری») — عمدی.

**صفحه‌های معوق (تصمیم مالک ۱۴۰۵/۰۹/۲۴ — همراه بندهای بعدی سنجیده می‌شوند، پرچم‌ها خاموش):** چک‌ها، پیامبانک، دوره‌ای و میانبرها، پروژه‌ها و اعضای خانواده، انتخابگر حساب، انتخابگر تاریخ، «بیشتر»، وام‌ها و اقساط، بودجه، تنظیمات (`webLineBox`). jobهای مرجع موجود برای این کار: `screens/cheques.cjs`، `screens/payambank.cjs` (صندوق در `hesabno:payambank:inbox`)، `screens/settings.cjs`؛ سنجش‌های اولیه (پیش از هر تغییری): چک‌ها ~۱٫۵dp/کارت رو به پایین، تاریخ سررسید و جعبه‌های ::before/::after غیرجدول‌وار؛ پیامبانک ~−۲dp/کارت، همهٔ رقم‌ها جدول‌وار.

## بند ۸ (فاز الف): «ویرایش پروفایل» (`Gq`، مسیر `profile`)

اجازهٔ شروع: مالک، ۱۴۰۵/۰۹/۲۴ (2026-12-15). برنامه، مرجع‌ها و ده تصمیم پذیرفته‌شده: `docs/references/item8/PLAN.md`.

### 8-1: دامنه + مخزن فقط‌خواندنی + آزمون‌های JVM
- مدل‌ها (`domain/model`): `ProfilePageSource`، `ProfilePageView`، `ProfileForm`، `ProfileField`، `ProfileFieldError`، `ProfileAvatarColor`، `ProfileEmojiGroup`، `ProfileSavePlan`.
- `domain/repository/ProfilePageRepository` (فقط `profile()` و `theme()`؛ بی‌متد نوشتن) و `data/repository/ProfilePageRepositoryImpl` (`UserProfileDao.get`، `StoredValueDao.get("hesabno:theme")`)؛ `AppContainer.getProfilePage`. هیچ خواندن/نوشتن `hesabno:currency`.
- `domain/usecase/profile`: `ProfileAvatarColors` (۹ رنگ `mb` و سه گروه `Hq`)، `ProfilePageRules` (پورت `m9`+`Gq`، ویرایش درون‌حافظه، `webViewView` برای رفتار دقیق WebView)، `ProfileSaveRules` (اعتبارسنجی و برنامهٔ ذخیرهٔ فاز C، `webViewSaveNames`)، `GetProfilePageUseCase`.
- `MorePageRules.AVATAR_COLORS` = جدول ۹ رنگی (B10)؛ جدول ۶ رنگی WebView در `WEBVIEW_AVATAR_COLORS`/`webViewMoreAvatarColor` مستند ماند. `MorePalette` هنوز teal/purple/stone را زمردی می‌کشد تا 8-2 (بی‌تغییر دیداری در این برش).
- منابع آزمون: `test/resources/profile/profile-reference.json` و `profile-behavior.json` (کپی `docs/references/item8/`، داده ساختگی).

| # | WebView | Native (8-1) | آزمون |
|---|---|---|---|
| B1 | پروفایل فقط `fullName` ⇒ فیلدهای نام خالی | کلمهٔ اول ⇒ نام، بقیه ⇒ نام خانوادگی، فقط وقتی هر دو خالی‌اند | `fix1LegacyFullNameOnlyPrefillsBothFields`، `fix1LegacySaveWithoutTypingKeepsTheWholeName` |
| B2 | null صریح ⇒ «null null»، کد کاربر خالی | null = خالی ⇒ «کاربر»، «HN-84920» | `fix2ExplicitNullsAreEmpty` |
| B3 | نام دوکلمه‌ای ⇒ کلمهٔ دوم به نام خانوادگی، fullName هر ذخیره خراب‌تر | نام خانوادگی دقیقاً همان تایپ‌شده؛ ذخیرهٔ دوم بی‌تغییر | `fix3TwoWordFirstNameStaysStable` |
| B4 | بی‌trim | trim و اتصال با یک فاصله | `fix4NamesAreTrimmed` |
| B5 | موبایل/ایمیل بی‌اعتبارسنجی | قاعدهٔ موبایل 217 (ارقام فارسی/عربی، حذف فاصله و خط تیره، `^\+?\d{7,15}$`) و بررسی سبک ایمیل، فقط وقتی ناخالی؛ پیام‌ها «شماره موبایل معتبر نیست» / «ایمیل معتبر نیست»؛ موبایل فقط trim | `fix5MobileAndEmailValidation` |
| B6 | ذخیره همهٔ پیش‌فرض‌های `Lj` و `__invalidFirstName` | فقط کلیدهای تغییرکرده؛ `extraJson` دست‌نخورده؛ شکلک/رنگ فقط اگر عوض شده | `fix6UnknownKeysPreservedAndNoUiJunk`، `saveUnchangedWritesNothing` |
| B7/B8 | `m9` هنگام بارگذاری `joinDate` می‌نویسد؛ بی‌پروفایل هر روز «امروز» | باز شدن هرگز نمی‌نویسد؛ امروز فقط در حافظه؛ نوشتن یک‌باره در برنامهٔ ذخیره (تصمیم ۷) | `membershipDateRules`، `fix7NoProfileWritesOnlyEditedFieldsAndJoinDateOnce`، `useCase*` |
| B10 | کارت «بیشتر» ۶ رنگ | یک جدول ۹ رنگی | `fix10OneNineColourTableForProfileAndMore`، `MorePageRulesTest.avatarColoursUseTheNineColourProfileTable` |

- B9 (کپی) و B11 (حلقهٔ صورتی در تم روشن) دیداری‌اند و در 8-2 پیاده می‌شوند.
- جزئیات کوچک Native: عنوان سربرگ فاصله‌های تکراری را مثل HTML یکی می‌کند؛ رنگ ناشناخته (مثلاً `"constructor"`) در انتخابگر زمردی انتخاب‌شده نشان داده می‌شود (WebView هیچ رنگی را انتخاب‌شده نشان نمی‌دهد) و ذخیره نمی‌شود مگر کاربر عوضش کند؛ اگر چند فیلد نامعتبر باشند، همه حلقه می‌گیرند و پیام اولین خطا نمایش داده می‌شود.
- فاز A: ذخیرهٔ معتبر به هیچ نوشتنی وصل نیست؛ `ProfileSavePlan.Valid.changedKeys` را نویسندهٔ فاز C باید از `extraJson` هم بردارد (null صریح قدیمی).
- CI 8-1: `c8660cc` (run 49489239741) «Build debug APK» قرمز ⇒ اصلاح آزمون مرجع «nulls» (بی گرادیان کارت «بیشتر») در `a66c9c2` (run 49490832447) هر دو job ✅ سبز.

### 8-2: رابط Compose (تیره و روشن) و اتصال پیش‌نمایش

- **ورودی:** پیش‌نمایش debug، «بیشتر» بومی ← کارت پروفایل (`onProfile`) و خانهٔ بومی ← آواتار سربرگ (`HomeAction.Profile`، «مشاهده و ویرایش پروفایل کاربری») ⇒ `SCREEN_PROFILE`. مثل WebView نوار پایین ندارد؛ «‹» و Back سیستم (073) بی‌پرسش به صفحهٔ مبدأ («بیشتر» یا خانه، `profileReturn`) و ویرایش‌های ذخیره‌نشده کنار گذاشته می‌شوند. هیچ ورودی پروفایل ← تنظیمات پایه ساخته نشد (تصمیم ۱). `MainActivity` و manifest تولیدی دست نخوردند.
- **پیاده‌سازی (`ui/feature/profile/`):** `ProfileScreen` (سربرگ با عنوان زنده که مثل `sticky` WebView با صفحه اسکرول می‌شود؛ کارت هویت با آواتار ۵۲٫۵ و نشان مداد، نام، «کد کاربر: …» که آیکون کپی/✓ آن مثل WebView زیر متن می‌شکند، «عضویت:» و تاریخ `font-mono`؛ کارت «مشخصات فردی و هویتی»؛ دکمهٔ ثابت «ذخیره و تأیید» با `imePadding`؛ پیام کوتاه `.hn-toast` با نوار ۳ ثانیه و بستن با کشیدن ۷۰)، `ProfileAvatarPicker` (سه گروه `Hq`، ۹ رنگ `mb`)، `ProfileInput` (ورودی با آیکون راست؛ موبایل و ایمیل چپ‌چین مثل مرجع)، `ProfilePalette` (تیره/روشن از computed style؛ `ring`/`webViewRing`)، `ProfileUiState`/`ProfileToastUi`/`ProfileUnwiredAction`، `ProfileViewModel`، `ProfileClipboard`. متن با `WebText.Motion` + `webLineBox` (`FT` بند ۶)؛ هر `font-mono` = وزیرمتن + `tnum` (کد، تاریخ، موبایل، ایمیل). آیکون‌های تازهٔ lucide: `Copy`، `Mail`، `User`، `Save`.
- **فاز A (تصمیم‌های ۳ تا ۷):** نام، نام خانوادگی، موبایل، ایمیل، شکلک و رنگ فقط در حافظه؛ سربرگ و کارت زنده. «ذخیره و تأیید»: نامعتبر ⇒ حلقهٔ صورتی روی همهٔ فیلدهای نامعتبر و پیام اولین خطا («⚠️ لطفاً نام خود را وارد کنید»، «شماره موبایل معتبر نیست»، «ایمیل معتبر نیست»)، تایپ در همان فیلد خطا را پاک می‌کند؛ معتبر ⇒ **هیچ** (بی پیام، بی نوشتن؛ `ProfileUnwiredAction.SAVE`). لمس دکمه فوکوس را برمی‌دارد. «کد کاربر» با `ClipboardManager`: ✓ و «کد کاربری در کلیپ‌بورد کپی شد» فقط با `setPrimaryClip` موفق، وگرنه «کد: HN-84920». کد ناموجود «HN-84920»؛ تاریخ عضویت ناموجود/قدیمی = امروز تهران فقط در حافظه.
- **تصمیم ۸ و B10:** آواتار سربرگ خانهٔ Native شکلک و رنگ پروفایل را می‌خواند (`HomeUiState.avatarEmoji/avatarColor` در `HomeViewModel`؛ `i9` = `avatarEmoji || "👤"`، جدول `Jj`) و لمس آن صفحه را باز می‌کند. `MorePalette.avatarGradient` اکنون جدول ۹ رنگی است (teal `#009689→#00BC7D`، purple `#9810FA→#E12AFB`، stone `#44403B→#1C1917`) و در تم روشن سنگی سفید است (CSS 013، تصمیم ۹) — همین برای کارت «بیشتر»، پروفایل و خانه. WebView در `Jj` برای `avatarColor` نام خاصیت شیء (مثلاً `"constructor"`) کلاس نامعتبر می‌سازد و گرادیان ندارد؛ Native زمردی (همان قاعدهٔ `ProfileAvatarColors.of`).
- **اصلاح‌های فقط Native این برش:** B9 (پیام موفقیت کپی فقط با موفقیت واقعی؛ سند WebView: `ProfileViewModel.webViewCopyToast`، آزمون `copyShowsSuccessOnlyWhenTheClipboardReallyCopied`/`copyFailureNeverClaimsSuccess`)؛ B11 (حلقهٔ صورتی همیشه، حتی با فوکوس در تم روشن؛ سند WebView: `ProfilePalette.webViewRing`، آزمون `invalidFieldKeepsTheRoseRingEvenWhenFocused` و عکس `profile-error-focused-light`)؛ B5 در رابط (حلقه و پیام موبایل/ایمیل، `mobileAndEmailErrorsRingBothFields`). هیچ آزمون WebView حذف یا سست نشد.
- **آزمون‌ها:** `ProfileViewModelTest` (۱۰: نمای آغازین هر سناریوی مرجع، اصلاح B1/B2، ویرایش در حافظه و باز شدن دوباره، خطای نام/موبایل/ایمیل، ذخیرهٔ معتبر وصل‌نشده، کپی موفق/ناموفق و زمان ✓ ۲ ثانیه و پیام ۳ ثانیه، جایگزینی پیام، تم، حلقه)، `ProfileScreenScreenshotTest` (۲۶ عکس هم‌نام مرجع‌ها `profile-{empty,filled,avatar,avatar-bottom,error,error-focused,focus,copied,legacy,long,stone,nulls,home}-{dark,light}.png` + `bounds.txt`، رنگ پیکسل‌ها، جای سطرها، رویدادها، صفر نوشتن و صفر خواندن `hesabno:currency`؛ پیام کوتاه با ساعت دستی ۷۸۰ms مثل نوار ۰٫۷۴ مرجع؛ آواتار سربرگ خانه؛ جدول ۹ گرادیان) در artifact `native-screenshots`.

#### مقایسهٔ تصویری 8-2 (۲۶ جفت، مرجع موبایل `docs/references/item8`)
- روش: artifact `native-screenshots` (run 49496163857، کد `b1e5c87`)، `tools/reference-capture/compare/side-by-side.py` و `text-delta.py` (مرکز عمودی هر متن هم‌متن در `bounds.txt` در برابر DOM مرجع)؛ هر ۲۶ جفت یکی‌یکی دیده شد.
- **نتیجه: هر ۲۶ نما منطبق‌اند**، بیشینهٔ |ΔCy| متن‌ها ۱٫۰dp (فقط `avatar-bottom-*` ۱٫۷ برای «کد کاربر» نیمه‌بریده بالای صفحه؛ اسکرول ۱۰۵ مثل مرجع)، میانگین ≤ ۰٫۶dp: سربرگ، کارت هویت (آیکون کپی زیر متن)، انتخابگر (سه گروه، ۸ کاشی در سطر، ۹ رنگ)، کارت مشخصات، ورودی‌ها و placeholderها، دکمهٔ ثابت ذخیره، پیام کوتاه (جای، رنگ و نوار ۰٫۷۴)، حلقهٔ خطا و فوکوس، گرادیان teal و سنگی (سفید در روشن). اصلاح تصویری لازم نشد.
- **تفاوت‌های عمدی (اصلاح‌های پذیرفته‌شده):** `profile-legacy-*` فیلدهای نام پر («رضا» / «محمدی نژاد»؛ B1)، `profile-nulls-*` «کاربر» و «کد کاربر: HN-84920» به‌جای «null null» و «کد کاربر:» (B2)، `profile-error-focused-light` حلقهٔ صورتی به‌جای حلقهٔ زمردی فوکوس (B11). در `profile-focus-*` نشانگر متن Native دیده می‌شود (مرجع بی نشانگر). در `profile-error-focused-*` فوکوس پس از لمس ذخیره دوباره داده می‌شود (WebView با کلیک برنامه‌ای فوکوس را نگه می‌داشت؛ نما یکی است).
- **مصنوع محیط آزمون (نادیده):** قلم شکلک Robolectric دنباله‌های ZWJ (👨‍💼، 🧑‍💻، 🧔‍♂️، …) را جدا و 🥷/🪙 را خالی رسم می‌کند؛ جای کاشی‌ها و متن‌ها یکی است و روی گوشی قلم شکلک سیستم به کار می‌رود. سایه‌ها مثل صفحه‌های قبلی رسم نمی‌شوند.

#### commitها و CI 8-2
- `6734f8e` (کد 8-2) — run 49495274797: «Accounting and UI regression tests» ✅ سبز؛ «Build debug APK»: کد برای نخستین بار کامپایل شد (۴۹۵ آزمون JVM، ۶ شکست): آزمون عکس `empty`/`nulls`/`stone` یک متن را یکتا می‌خواست ولی عنوان سربرگ و نام کارت یک متن‌اند.
- `b1e5c87` (آزمون: «دست‌کم یک‌بار») — run 49496163857: «Build debug APK» ✅ سبز (artifact مقایسهٔ بالا).
- `75c84cc` (مستندات؛ کد همان `b1e5c87`) — run 49497309549: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. **head نهایی 8-2؛ بند ۸ کامل.**

#### تصمیم‌ها و قاعده‌های مالک (۱۴۰۵/۰۹/۲۴ — 2026-12-15)
- **(الف) پیام کوتاه:** پیام کوتاه پروفایل مثل WebView با کشیدن بیش از ۷۰dp کنار می‌رود (همان رفتار پیاده‌شده در 8-2؛ تأیید شد).
- **(ب) رنگ آواتار نامعتبر:** `avatarColor` ذخیره‌شدهٔ نامعتبر (مثلاً `"constructor"`، نام خاصیت شیء) روی آواتار سربرگ خانهٔ Native زمردی نشان داده می‌شود؛ WebView (`Jj`) کلاس نامعتبر می‌سازد و هیچ گرادیانی نمی‌کشد — اشکال فقط در Native اصلاح شد (قاعدهٔ `ProfileAvatarColors.of`).
- **(ج) CI:** head نهایی 8-2 `75c84cc` سبز، run 49497309549؛ بند ۸ کامل است.
- **(د) قاعدهٔ مالک:** «ذخیره و تأیید» پروفایل تا فاز C سیم‌کشی نمی‌شود و همراه همهٔ صفحه‌ها در فاز C وصل می‌شود.
- **(ه) قاعدهٔ مالک:** هیچ وقتی صرف اصلاح WebView نمی‌شود؛ اشکال‌های WebView فقط در Native اصلاح و در ممیزی ثبت می‌شوند.

## بند ۹ (فاز الف): «گزارش‌ها: حالت پیشرفته، ریز سرفصل، بازهٔ دلخواه، tooltip روزانه، جزئیات تراکنش» — آماده‌سازی

- برنامه، دامنه، برش‌ها (9-1 … 9-6)، اشکال‌های WebView (B1 … B12)، ناسازگاری‌ها (D1، D2) و هشت پرسش مالک با پیشنهاد: `docs/references/item9/PLAN.md`.
- **خط مبنا:** head نهایی بند ۸ `75c84cc` — run 49497309549: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. آماده‌سازی بند ۹: `34ce0c0` (تصمیم‌های بند ۸) و `7b2de93` (۴۶ مرجع + PLAN) — run 49511675963 هر دو job ✅ سبز.
- مرجع‌ها: ۲۳ نما × تیره/روشن = ۴۶ PNG + ۴۶ dump در `docs/references/item9/` با روش رسمی (`tools/reference-capture/screens/reports-advanced.cjs`، داده ساختگی `seeds/reports-advanced.cjs`)؛ کاوش رفتار `behavior.cjs` ⇒ `behavior.json`.
- یافته‌های مهم: «گزارش هزینه و درآمد» وقتی نام حساب بانکی با `bankName` آن فرق دارد هرگز رسم نمی‌شود (حلقهٔ بی‌پایان لایه‌های DOM، B2)؛ یک مبلغ غیرعددی جمع هزینهٔ ماه را «۰» و ستون تراز آزمایشی را «ناعدد» می‌کند و «اختلاف تراز: ۰» عدم‌توازن واقعی را پنهان می‌کند (B3)؛ گزارش اعضا/پروژه‌ها لایهٔ 109 است (فقط فیلد صریح، ولی چک لغوشده/مسترد را کامل می‌شمارد، B4/B9).
- ~~کد تولیدی بند ۹ تا پاسخ مالک به پرسش‌های PLAN شروع نمی‌شود.~~ مالک ۱۴۰۵/۰۹/۲۴ (2026-12-15، ساعت ۱۳:۵۸ تهران) هر ۸ پیشنهاد را پذیرفت (پایین).

### تصمیم‌های مالک بند ۹ (۱۴۰۵/۰۹/۲۴ — 2026-12-15) — هر ۸ پیشنهاد `PLAN.md` §5، دقیقاً همان پیشنهاد
1. **برش‌ها:** 9-1 … 9-6 مثل PLAN §4؛ هر برش پیش از بعدی روی هر دو job سبز.
2. **جزئیات تراکنش:** در فاز A لمس ردیف سند کاری نمی‌کند (ثبت به‌عنوان unwired)؛ فاز ج آن را به فرم Native وصل می‌کند. «جزئیات «X»» خانواده/پروژه (109) در 9-6 ساخته می‌شود. برگهٔ جزئیات تازه ساخته نمی‌شود.
3. **مرجع خانواده و پروژه‌ها = لایهٔ دیدنی 109** (ظاهر و جریان، باز شدن روی «پروژه‌ها»)، نه گزارش پنهان React `sU`. عبارت GUIDE §۷ بند ۹ اصلاح شد (D2): انتساب متنی فقط در 067 (`sU` و memo `aq`) است و هرگز دیده نمی‌شود؛ 109 فقط فیلد صریح را می‌خواند.
4. **جمع‌های خانواده/پروژه با همان قواعد بقیهٔ گزارش‌ها** (`TransactionSplitter`: چک لغوشده با `LedgerStep.isCanceledCheck`، سند اصلی برگشت وجه با `refundSourceCategory`، ردیف مرکب، برگشتی، کارمزد انتقال فقط هزینه)؛ «N سند مرتبط» = اسناد دارای فیلد (B4، B9).
5. **«این هفته» گزارش‌های پیشرفته = شنبهٔ همین هفته تا امروز**، با گذر از مرز ماه/سال، مثل «هفتگی» گزارش ساده (B7؛ در 9-1 اجرا شد).
6. **یک قاعدهٔ هزینه همه‌جا، با کارمزد بانکی** (D1)؛ اول در 9-3 با fixture تفاضلی ثابت شود، بعد «خلاصه گزارش مالی» به `TransactionSplitter` هم‌راستا شود.
7. **نشان مبلغ نامعتبر** در فهرست‌های اسناد بند ۹ (ریز سرفصل، فهرست روزها، ردیف‌های صورتحساب، جزئیات 109): ⚠ کوچک کهربایی پیش از مبلغ با توضیح دسترسی «مبلغ نامعتبر»؛ جمع‌ها آن سند را ۰ می‌شمارند (پرچم دامنه در 9-1، نشان از 9-2).
8. **حالت به‌یادمانده:** Native `hesabno:reportsMode` (و `simpleReports_*` ۵h) را می‌خواند و در فاز A هرگز نمی‌نویسد؛ جابه‌جایی فقط در حافظه؛ ماندگاری در فاز ج (در 9-1 اجرا شد).

### 9-1: دامنه + مخزن فقط‌خواندنی + آزمون‌های JVM (ریز سرفصل، بازهٔ دلخواه، حباب روزانه، پایه‌های پیشرفته)
- **مرجع:** `docs/references/item9/reference.cjs` (WebView واقعی در Chromium موبایل، ساعت ۱۴۰۵/۰۹/۱۹) ⇒ `app/src/test/resources/reports/advanced-reports-reference.json`: ۲۴ وضعیت «ریز سرفصل» (ماهانه با دورهٔ قبل/بعد و نمودار روزانه، درآمد، هفتگی، سالانه با نمودار ماهانه، دورهٔ «روزانه»، بازهٔ دلخواه از انتخابگر، مبلغ غیرعددی، و fixture B12 در آبان ۱۴۰۵: `seeds/reports-advanced.cjs → b12Documents`)، ردیف‌های گزارش سادهٔ همان ماه، ۱۱ دنبالهٔ لمس انتخابگر `ul`، ۲۸ حباب ستون (ساده ماهانه/هفتگی/سالانه، هزینه و درآمد، و ریز سرفصل)، منو و جستجوی پنهان، ۵ مقدار `reportsMode`، و بازه‌های تاریخ `tU`/`sU`/`tq`/`mS` که با برش دقیق کد 067 و توابع واقعی هسته (`te`، `St`، `us`، `f9`، `rn`) برای ۶ «امروز» × ۸ گزینه اجرا شد. همه ساختگی.
- **مدل‌ها (`domain/model`):** `ReportContribution`، `ReportDocument`، `ReportDrillDown`، `ReportDrillDownRow`، `ReportDayTooltip`، `ReportTooltipAnchor`، `ReportRangePickerState`، `ReportRangeStep`، `ReportRangeDay`، `ReportRangeDayKind`، `ReportRangeGrid`، `ReportsMode`، `AdvancedReportEntry`، `AdvancedPeriodKind`، `AdvancedPeriodRange`.
- **مخزن:** `domain/repository/ReportsAdvancedRepository` (`documentsBetween` محدود، `refundSourceCategory`، `storedValue` فقط برای `hesabno:reportsMode` و `hesabno:simpleReports_*`؛ بی‌متد نوشتن) و `data/repository/ReportsAdvancedRepositoryImpl` (`Dispatchers.IO`؛ هر کلید دیگر، از جمله `hesabno:currency`، `IllegalArgumentException`). `AppContainer.reportsAdvancedRepository`، `getReportDrillDown`، `getReportsMode`.
- **قواعد:** `SimpleReportRules.contributions` (تنها قاعدهٔ عضویت ردیف؛ `categories` از آن می‌خواند و خروجی ۵h بی‌تغییر است)، `ReportDrillDownRules` (پورت `sq`؛ `webViewAmount`/`webViewRows` = `F`/`H` WebView برای سند)، `GetReportDrillDownUseCase` (یک خواندن «دوره قبل تا دوره بعد»، جست‌وجوی سند اصلی فقط برای رسیدهای بی‌گروه)، `ReportRangePickerRules` (پورت `ul`)، `ReportDayTooltipRules` (حباب و جایگاه ثلثی 122/235؛ `webViewInlineAnchor`)، `advanced/AdvancedReportMenuRules`، `advanced/ReportsModeRules` + `GetReportsModeUseCase`، `advanced/AdvancedPeriodRules` (`ledgerFilter`، `statementFilter`، `thisWeek`، `lastWeek`، `trialYearChipLabel`، `contains`؛ `webViewWeek`).

| # | WebView (چرا اشکال) | Native (9-1) | آزمون |
|---|---|---|---|
| B12 ✅ | «ریز سرفصل» با `category === name` **یا** `account`/`destinationAccount === name` (بی‌حساسیت به حروف)، هر دو نام کارمزد، کل اصل سند مرکب برای دسته، و فهرست اسنادی که فقط طرف دیگرشان غیرصفر است (با «۰»). اثبات‌شده با fixture: درآمد «ملت» ۴۵٬۶۰۰٬۰۰۰ در برابر ردیف ۱٬۰۰۰٬۰۰۰؛ «پارکینگ» ۸۰۰٬۰۰۰/۳۰۰٬۰۰۰؛ «سایر هزینه‌ها» خالی/۲۰۰٬۰۰۰؛ «کارمزد بانکی» ۱۴٬۰۰۰/۹٬۰۰۰؛ «هزینه کارمزد و بهره» ۱۴٬۰۰۰/۵٬۰۰۰؛ «خوراک» ۱٬۲۵۰٬۰۰۰/۶۵۰٬۰۰۰. | عضویت = `SimpleReportRules.contributions` (همان سهم ردیف)؛ فقط سهم غیرصفر یا مبلغ نامعتبر فهرست می‌شود؛ جمع صفحه = مبلغ ردیف. | `ReportDrillDownRulesTest.b12DrillDownTotalEqualsTheRowItCameFrom`، `everySimpleReportRowOpensADrillDownWithTheSameTotal`، `incomeWeeklyYearlyDailyAndCustomPeriodsMatchWebView` (رسید ۱۰۸ با «۰») |
| B13 (تازه) | عنوان «هزینه آذر ۱۴۰۵» پس از «دوره قبل/بعد»، برگهٔ دوره یا بازهٔ دلخواه همان دورهٔ اول می‌ماند (برچسب، جمع و فهرست عوض می‌شوند؛ لایه‌ای گره متن React را جایگزین کرده). | `ReportDrillDown.caption` = «هزینه/درآمد» + برچسب دورهٔ جاری. | `b13CaptionFollowsTheCurrentPeriod` |
| B14 (تازه) | `reportsMode` ناشناخته (مثلاً `foo`) منوی پیشرفته را **بی هیچ دکمهٔ فعال** «ساده/پیشرفته» باز می‌کند. | فقط `advanced` پیشرفته است؛ هر مقدار دیگر «ساده» (پیش‌فرض WebView). نوشتن هنگام باز شدن نیست (B1). | `AdvancedReportsRulesTest.storedModeIsReadAndUnknownValuesOpenSimple` |
| B7 ✅ | «این هفته» `tU/tq/sU` = `max(1, روز − ۶)` تا امروز درون همان ماه (روز ۳ ⇒ ۳ روز). | شنبه تا امروز با گذر از مرز ماه/سال (تصمیم ۵)؛ `webViewWeek` سند. | `periodFiltersMatchWebViewExceptTheWeekFix`، `b7WeekStartsOnSaturdayAcrossMonthsAndYears` |
| B6 ✅ | برچسب گزینهٔ سال ترازنامه ثابت «سال ۱۴۰۵». | `trialYearChipLabel` = سال امروز تهران (بازه از قبل سال جاری بود). | `b6TrialYearChipFollowsTheCurrentYear` |
| B3/تصمیم ۴ ✅ (ریز سرفصل) | سند ۱۰۹ (`amount: "abc"`) جمع را NaN و «۰ ریال» می‌کند. | ۰ در جمع (۱٬۳۷۰٬۰۰۰)، ردیف با `invalidAmount` (نشان ⚠ در 9-2)، `invalidAmountCount`. | `ownerDecision4InvalidAmountCountsZeroAndIsFlagged` |
| تصمیم ۱ | (WebView `Cs` هم درست است) | چک `debtCanceled` در جریان (۱۰۵) فقط کارمزدش زیر «کارمزد بانکی». | `ownerDecision1CanceledCheckKeepsOnlyItsFee` |
| تصمیم ۲ / B11 (اصلاح عبارت) | `sq` و گزارش‌های پیشرفته `Cs` را بی‌فهرست اسناد صدا می‌زنند. **اصلاح PLAN:** جست‌وجوی هسته (و Native `REFUND_SOURCE_CATEGORY`) فقط سند اصلی **هزینه** را پیدا می‌کند، پس سند ۱۰۸ (اصل درآمدی ۲۶) در هر دو هزینه را کم می‌کند؛ تفاوت فقط وقتی است که سند هزینهٔ اصلی دستهٔ درآمدی دارد. | `refundSourceCategory` بی‌تغییر (قاعدهٔ مالک ۲). | `ownerDecision2RefundOfAnIncomeCategoryExpense` |

- **دیده و نگه‌داشته (هم‌ارزی):** کادر «جستجو»ی منوی پیشرفته در WebView با سبک 070 همیشه پنهان است ⇒ Native کادر ندارد (`SEARCH_VISIBLE = false`؛ پالایهٔ پنهان `webViewSearch` با مرجع سنجیده شد)؛ «میانگین» ریز سرفصل = گرد(جمع ستون‌ها / تعداد ستون‌های مثبت)؛ حباب روز منفی «۰» و خط از ۴٪؛ جایگاه حباب ثلثی (لایهٔ 122 سبک درون‌خطی React را بی‌اثر می‌کند)؛ روز دوم انتخابگر بی‌درنگ تأیید و بسته می‌کند و بازهٔ وارونه جابه‌جا می‌شود؛ میانبرها ماه تقویم را عوض نمی‌کنند؛ روزهای آینده انتخاب‌پذیرند (`maxDate` نادیده)؛ «۳ ماه اخیر» صورتحساب = از اول فصل تا امروز؛ صورتحساب دکمهٔ «week» ندارد.
- **آزمون‌ها:** `ReportDrillDownRulesTest` (۹)، `ReportRangePickerRulesTest` (۳)، `ReportDayTooltipRulesTest` (۳)، `AdvancedReportsRulesTest` (۶) + `AdvancedReportsTestData`. `SimpleReportRulesTest` ۵h بی‌تغییر می‌ماند و باید سبز بماند (بازسازی `categories` روی `contributions`). هیچ آزمونی حذف یا سست نشد.
- **commitها و CI 9-1:** `b8c22df` (مستندات تصمیم‌های مالک بند ۹، عبارت D2 در GUIDE، یادداشت‌های 9-1) و `56f6fe8` (کد دامنه + مخزن فقط‌خواندنی + آزمون‌های JVM) — run 49524459978 روی `56f6fe8`: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. **9-1 کامل.**


### 9-2: رابط Compose حالت ساده (تیره و روشن) — ریز سرفصل، برگهٔ بازهٔ دلخواه، دورهٔ دلخواه، حباب روزانه، منوی پیشرفته
- **ورودی (پیش‌نمایش debug، `SCREEN_REPORTS`):** لمس ردیف/برش گزارش ساده ⇒ «ریز سرفصل» (`ReportDrillDownScreen`؛ «بازگشت» و Back سیستم به گزارش ساده، Back اول برگهٔ دورهٔ آن را می‌بندد)؛ برگهٔ دوره ← «بازه زمانی دلخواه» ⇒ `ReportRangePickerSheet` (لایهٔ تمام‌صفحه)؛ لمس ستون نمودار روزانه ⇒ حباب + خط نقطه‌چین (`ReportTooltipUi`)؛ کلید «پیشرفته» ⇒ `AdvancedReportsMenu` (۶ ردیف بی کادر جستجو؛ ورود به هر گزارش فعلاً `onUnwired`، گزارش‌ها از 9-3). `MainActivity` و manifest تولیدی دست نخوردند.
- **پیاده‌سازی (`ui/feature/reports/`):** `ReportDrillDownScreen`/`ReportDrillDownUiState`/`ReportDrillDownRowUi` (سربرگ با نشان و نام ردیف، دوره قبل/بعد و برگهٔ دوره، عنوان B13، جمع، اختلاف/میانگین، کارت نمودار مشترک با گزارش ساده، فهرست «تراکنش‌های «X»» به سبک لایه‌های 121/139/235: سرگروه تاریخ با خط، جعبهٔ ردیف با نشان حساب/لوگوی بانک، مبلغ، «‹» و توضیح)، `ReportRangePickerSheet`/`ReportRangePickerUi` (سربرگ مرحله، دو برگهٔ «۱. از تاریخ / ۲. تا تاریخ»، سال و ماه، شبکهٔ روزها بی خطای گرد کردن ردیف، میانبرها، «انصراف»/«تأیید و اعمال بازه»)، `ReportsComponents` (نمودار مشترک، حباب)، `ReportsExtrasPalette` (تیره/روشن از computed style)، `AdvancedReportsMenu`، `ReportsUnwiredAction`؛ دامنهٔ متن ردیف‌ها `domain/usecase/reports/ReportDrillDownListRules` (+ `ReportAccountMark`). همه فقط‌خواندنی؛ دوره، بازه، حالت «ساده/پیشرفته» و حباب فقط در حافظه (تصمیم ۸ بند ۹: `hesabno:reportsMode` خوانده و هرگز نوشته نمی‌شود؛ `hesabno:currency` نه خوانده نه نوشته).
- **اصلاح‌های فقط Native این برش (WebView دست نخورد):**

| # | WebView (چرا اشکال) | Native (9-2) | آزمون |
|---|---|---|---|
| B15 (تازه) | اسکریپت 240 جمع «ریز سرفصل» را از ۲۲٫۵px به ≈۱۴px کوچک می‌کند، چون پهنای خواهرهای ستونی (عنوان و سطر اختلاف) را از جای افقی کم می‌کند؛ جا دارد و کوچک کردن بی‌دلیل است. | جمع مثل گزارش ساده ۲۲٫۵/۹۰۰ (تصمیم گذر میانی: 240 در Native نیست). پیامد: محتوای زیر جمع ۱۱٫۲dp (درآمد ۱۲٫۶dp) پایین‌تر از مرجع است. | `ReportsAdvancedScreenshotTest.drillDark/Light` (جای سطرها نسبت به جمع) |
| B16 (تازه) | توضیح ردیف سند: WebView فقط برگ‌های DOM را نامزد می‌کند و لایهٔ ارقام (238) رقم‌های عنوان را در span جدا می‌پیچد؛ از «سند 29» فقط «29» دیده می‌شود. | کل عنوان («سند 29»)؛ رفتار WebView مستند در `ReportDrillDownListRules.webViewDescription`. | `ReportDrillDownListRulesTest.rowsMatchTheWebViewLayersExceptTheFullTitle`، `b16DescriptionKeepsTheWholeTitle` |
| B13 (از 9-1) | عنوان دورهٔ اول پس از قبل/بعد/بازه می‌ماند. | عنوان = «هزینه/درآمد» + دورهٔ جاری، در رابط. | `ReportsAdvancedViewModelTest.drillDownIsReadOnlyWithItsOwnPeriodAndNativeFixes` |
| تصمیم ۷ | — | ⚠ کهربایی پیش از مبلغ نامعتبر با توضیح دسترسی «مبلغ نامعتبر»، مبلغ ۰ و جمع بی آن. | `ownerDecision7InvalidAmountRowIsFlaggedAndCountsZero`، `ReportsAdvancedScreenshotTest.invalidAmountBadge` (`reports-drill-invalid-dark.png`) |

- **دیده و نگه‌داشته (هم‌ارزی):** دستگیرهٔ برگهٔ بازه در WebView با سبک 235 (`[data-hesabno-range-picker="true"] > div > div:first-child { visibility: hidden }`) پنهان است ولی جایش می‌ماند (با Chromium موبایل و `getComputedStyle` بررسی شد) ⇒ Native فقط فاصله را می‌گذارد؛ در ردیف محور نمودار مقایسه فقط سطر اول دیده می‌شود (برچسب‌های «آذر/دی» در جعبهٔ overflow-hidden بیرون می‌افتند)؛ برچسب کناری `<button>` درون‌خطی ۷٫۸dp و برچسب میانی (دورهٔ دلخواه/سالانه) `<div>` بلوکی ۳٫۷۵dp زیر بالای ردیف؛ دورهٔ دلخواه دکمهٔ قبل/بعد ندارد؛ لمس ردیف سند فرم ویرایش WebView را باز می‌کند ⇒ در فاز A فقط `onDocument` (unwired، تصمیم ۲).
- **آزمون‌ها:** `ReportsAdvancedViewModelTest` (۶: حالت ذخیره‌شده خوانده و هرگز نوشته نمی‌شود، حباب باز/بسته با تغییر دوره/زبانه/نمودار، انتخابگر فقط با «تأیید» اعمال می‌شود، ریز سرفصل فقط‌خواندنی با دورهٔ خودش و اصلاح‌ها، لوگوی بانک و مبلغ منفی درآمد، تصمیم ۷)، `ReportDrillDownListRulesTest` (۳)، `ReportsAdvancedScreenshotTest` (۱۹ عکس هم‌نام مرجع‌ها `reports-{drill,drill-daily,drill-income,custom-sheet,custom,tooltip,tooltip-first,tooltip-last,adv-menu}-{dark,light}.png` + `reports-drill-invalid-dark.png` با `bounds.txt`، رنگ پیکسل‌ها، رویدادها، صفر نوشتن) در artifact `native-screenshots`. هیچ آزمونی حذف یا سست نشد؛ آزمون معماری `tests/native-room-data-layer.test.cjs` (لایهٔ ui فقط از راه ViewModel به use case) بی‌تغییر ماند و کد با آن هم‌راستا شد.

#### مقایسهٔ تصویری 9-2 (۱۸ جفت، مرجع موبایل `docs/references/item9`)
- روش: artifact `native-screenshots` (run 49759517364، کد `3b8b70f`)، `tools/reference-capture/compare/side-by-side.py` و `text-delta.py` (مرکز عمودی هر متن هم‌متن در `bounds.txt` در برابر DOM مرجع)؛ هر ۱۸ جفت دیده شد. جفت‌های نادرست ابزار کنار گذاشته شد (متن یکسان در جای دیگر، مثلاً «آذر» سرگروه تاریخ که در مرجع درون متن ظرف «دوشنبه، آذر» است، یا برچسب حباب «۱ آذر» که در مرجع «۱» و «آذر» جداست؛ جفت درست هر کدام جدا سنجیده شد).
- **نتیجه: هر ۱۸ نما منطبق‌اند.** بیشینهٔ |ΔCy| در صفحهٔ دیدنی: ریز سرفصل (`drill`، `drill-daily`، `drill-income`) ≤ ۰٫۶dp پس از کسر جابه‌جایی B15؛ **انتخابگر بازه (`custom-sheet`) ≤ ۰٫۹dp** (۶۲ متن: سربرگ مرحله، برگه‌ها، نام روزها، شبکه، میانبرها، دکمه‌ها)؛ دورهٔ دلخواه (`custom`) ≤ ۱٫۰dp؛ حباب (`tooltip`، `tooltip-first`، `tooltip-last`) ≤ ۱٫۰dp و جای حباب چپ/وسط/راست (ثلث‌ها) و مبلغ «۰» روز خالی دقیق؛ منوی پیشرفته ≤ ۰٫۴dp. ردیف‌های فهرست سرفصل گزارش ساده زیر y≈۸۰۰ تا ۲٫۰dp (ردیف ۹ بیرون از صفحه) پایین می‌روند: ۰٫۱۷dp در هر ردیف ۴۶٫۵dp، گرد کردن پیکسل Robolectric ۵h (پذیرفته، پرسش ۲ مالک ۲۰۲۶-۱۲-۱۵).
- **اصلاح‌های تصویری پس از مقایسه:** `b64d427` (فاصلهٔ فلکس سرگروه تاریخ، ردیف‌های شبکهٔ انتخابگر بی انباشت گرد کردن، رقم روز ۰٫۵dp بالاتر، رنگ رقم مرحلهٔ فعال در روشن) و `8ab4362` (برچسب میانی محور در `custom` ۳٫۹dp پایین بود ⇒ ۳٫۷۵dp زیر بالای ردیف مثل `<div>` بلوکی WebView؛ دستگیرهٔ انتخابگر که Native می‌کشید و WebView پنهان می‌کند ⇒ فقط فاصله).
- **تفاوت‌های عمدی:** B15 (جمع ۲۲٫۵px و محتوای زیر آن +۱۱٫۲dp، درآمد +۱۲٫۶dp)، B16 («سند 29» به‌جای «29»)؛ ردیف آخر فهرست ریز سرفصل در مرجع حالت hover دارد که بازسازی نمی‌شود؛ سایه‌ها مثل صفحه‌های قبلی رسم نمی‌شوند.

#### commitها و CI 9-2
- `2ded042` (کد 9-2) — run 49754401063: «Build debug APK» ❌ کامپایل (`Chip` ناشناخته در `ReportRangePickerSheet`)؛ «Accounting and UI regression tests» ❌ آزمون معماری `tests/native-room-data-layer.test.cjs` («only ViewModels may depend on use cases»: `ReportRangePickerSheet` از `ReportCalendar` و `ReportsUiState` از `AdvancedReportMenuRules` استفاده می‌کردند و KDoc دو فایل دیگر نام پکیج use case را داشت) — همین شکست تا `b64d427` در هر run تکرار شد.
- `46d862f` (تراشهٔ میانبر انتخابگر؛ کامپایل درست) — run 49755280757: «Build debug APK» ❌ `testDebugUnitTest` (شکست گذرای Robolectric `MavenArtifactFetcher` و ۶ ادعای آزمون عکس خود 9-2 دربارهٔ متن تکراری: جمع = اختلاف، برچسب حباب = برچسب محور).
- `bd09186` (آزمون عکس متن تکراری را می‌پذیرد) — run 49756038211: «Build debug APK» ❌ گذرا (429 از Maven Central برای `nativeruntime-dist-compat`؛ push دوبارهٔ بعدی همان اصلاح‌های تصویری بود).
- `b64d427` (اصلاح‌های تصویری) — run 49756447625: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ❌ همان آزمون معماری.
- `8ab4362` (برچسب میانی محور، دستگیره) — run 49759222267 (کد میانی؛ اصلاح آزمون معماری بلافاصله پس از آن push شد).
- `3b8b70f` (لایهٔ ui بی وابستگی به use case: ردیف‌های منو از `ReportsViewModel`، ارقام روز با `core.format.Numbers`، ارجاع KDoc متن ساده) — run 49759517364: «Build debug APK» ✅ سبز (artifact مقایسهٔ بالا).
- commit مستندات 9-2 (این بخش، HANDOFF و PLAN §4؛ کد همان `3b8b70f`): head نهایی 9-2؛ هر دو job روی آن سبز — run 49760996740 (ثبت در آغاز 9-3). **9-2 کامل.**

### 9-3: «خلاصه گزارش مالی» (`U9`) — دامنه، رابط Compose (تیره و روشن) و برگهٔ انتخاب کدینگ
- **خط مبنا:** head نهایی 9-2 = commit مستندات `5a63ce0` — run 49760996740: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز.
- **ورودی (پیش‌نمایش debug، `SCREEN_REPORTS`):** «پیشرفته» ← ردیف «خلاصه گزارش مالی» ⇒ `ReportsViewModel.openAdvancedReport("summary")` (`ReportsUiState.advancedReport`) ⇒ `FinancialSummaryScreen` با `FinancialSummaryViewModel` (هر ورود وضعیت تازه، مثل mount دوبارهٔ `U9`). «‹» و Back سیستم به منوی پیشرفته؛ Back اول برگهٔ بازه، برگهٔ کدینگ یا انتخابگر بازه را می‌بندد. ردیف‌های دیگر منو تا 9-4…9-6 فقط `onUnwired` می‌مانند. `MainActivity` و manifest تولیدی دست نخوردند.
- **دامنه (`f445266`):** مدل‌های `FinancialSummary*`، `FinancialSummaryRules` (بازه‌ها، سهم اسناد، تفکیک، دونات/ستون‌ها، مقایسه و متوسط، نشان ردیف 188، رفتن به معین/بازگشت)، `FinancialSummaryPickerRules` (برگهٔ کدینگ + لایه‌های 175/182/184)، `GetFinancialSummaryUseCase` (یک خواندن `BETWEEN` «دورهٔ قبل تا پایان دوره»، `refundSourceCategory` فقط برای رسیدهای بی‌گروه؛ بی‌نوشتن)؛ مرجع `docs/references/item9/reference-summary.cjs` ⇒ `app/src/test/resources/reports/financial-summary-reference.json` (WebView واقعی در Chromium موبایل، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی).
- **رابط (`ui/feature/reports/`):** `FinancialSummaryScreen` (قاب `px-3 pt-3 pb-24` درون `main` ۱۵/۱۰۵، سربرگ «خلاصه گزارشات» + «تغییر حساب»، «انتخاب حساب»، کارت بازه (+ ردیف بنفش «بازه دلخواه»)، حالت خالی، «مانده حساب»، «صورتحساب» ۵ ردیف + «مشاهده بیشتر اسناد ↓/بستن ریز اسناد ↑» با نشان‌های «اصلاحیه #N»/«برگشت‌خورده» و خط‌خوردگی، «مقایسه کلی» (پیام یا دونات `viewBox 100` با راهنمای ۶ ردیف)، «مقایسه جزیی» ستونی/افقی، «مقایسه با …»، «متوسط مصرف/درآمد روزانه»، برگهٔ «انتخاب حساب از ساختار کدینگ» تمام‌صفحه با جست‌وجو، ۸ زبانه، سرگروه، معین‌های بازشونده و زیرحساب‌ها، برگهٔ «انتخاب بازه زمانی گزارش» (۹ گزینه)، و همان انتخابگر بازهٔ 9-2 برای «بازه دلخواه»)، `FinancialSummaryUiState`، `FinancialSummaryPalette` (تیره/روشن از computed style؛ در روشن متن بی‌کلاس وزن ۵۰۰ است)، `FinancialSummaryViewModel`. `WebText.Motion`/`webLineBox`، `font-mono` = Vazirmatn + `tnum`. کارت‌ها و ردیف‌های برگه با چیدمان کسری روی هم می‌نشینند (`Stack`) تا گرد کردن px هر فاصلهٔ ۱۳٫۱۲۵dp جمع نشود. همه فقط‌خواندنی: انتخاب حساب، بازه، «مشاهده بیشتر»، نمای ستونی/افقی، رفتن به معین فقط در حافظه؛ `hesabno:currency` نه خوانده نه نوشته؛ هیچ نوشتنی (آزمون‌ها `writes == 0`).

#### تصمیم مالک (۲۰۲۶-۱۲-۱۷، پذیرفته‌شده): «مانده حساب» حساب‌های غیر هزینه/درآمد = گردش علامت‌دار
برای انتخاب بانک، صندوق، شخص و گروه‌های دیگر (دارایی، بدهی، سرمایه) «مانده حساب» از این پس **گردش علامت‌دار همان حساب در بازه** است (ورودی منهای خروجی)، نه جمع ناخالص WebView. پیاده‌سازی: `FinancialSummaryRules.movementParts` با گام دفترکل قفل‌شده (`LedgerStep`) روی زمینهٔ همان حساب (`movementContexts`: تفصیلی/معین = خود حساب با زیرحساب‌ها؛ سرگروه = سرفصل‌های ریشهٔ گروه، پس انتقال میان دو بانک ۰ است)؛ چک لغوشده/وصول‌نشده، کارمزد و قلم‌های سند مرکب همان قاعدهٔ دفترکل‌اند؛ مبلغ غیرعددی ۰ با پرچم. ردیف خروجی «- مبلغ» کهربایی و ورودی «+ مبلغ» سبز. قاعدهٔ WebView به‌صورت `webViewGrossParts` مستند ماند.

#### اصلاح‌های فقط Native (WebView دست نخورد)

| # | WebView (چرا اشکال) | Native | آزمون |
|---|---|---|---|
| B17 | جست‌وجوی برگهٔ کدینگ `code.includes(q)` را روی حساب بی‌کد صدا می‌زند؛ با اولین حرف جست‌وجو کل گزارش از کار می‌افتد (React صفحه را خالی می‌کند). | حساب بی‌کد فقط با نام سنجیده می‌شود؛ معین با زیرحساب منطبق هم می‌آید و باز است. | `FinancialSummaryRulesTest.pickerRowsMatchWebView`، `FinancialSummaryViewModelTest.emptyStateAndPickerMatchTheReference` |
| B18 | تفکیک «کل هزینه‌ها» همهٔ قلم‌های مقصد سند مرکب را می‌آورد، از جمله قلم شخص «علی» (۵۰۰٬۰۰۰) که در جمع نیست؛ ستون «علی» در «مقایسه جزیی». | تفکیک فقط از سهم‌های همین انتخاب؛ «کارمزد بانکی» (۲۵٬۰۰۰، تصمیم ۶) جای آن. | `expenseMonthSharesDropLegsOutsideTheSelection` |
| B19 | «این ماه/ماه قبل» اسفند را همیشه ۲۹ روز می‌گیرد (`K <= 11 ? 30 : 29`)؛ ۱۴۰۳/۱۲/۳۰ سال کبیسه بیرون می‌ماند. | طول ماه از تقویم (`rn`). | `esfandOfALeapYearHasThirtyDays` |
| B20 | «بازه دلخواه» همیشه «۳۰ روز» و دورهٔ مقایسه ۳۰ روز پیش از شروع، هر طولی که باشد. | تعداد روز واقعی (۱۴۰۵/۰۱/۰۵…۱۵ = ۱۱ روز) و دورهٔ هم‌طول پیش از آن («دوره مشابه قبل»). | `customRangeUsesItsRealLength`، `drillToParentBackToTopResetAndPeriods` |
| B21 (تصمیم مالک ۲۰۲۶-۱۲-۱۷) | «مانده حساب» بانک/صندوق/شخص/… = جمع ناخالص همهٔ مبلغ‌های سند لمس‌کننده (برداشت و واریز هر دو مثبت، چک لغوشده کامل): «ملت» آذر ۱۴۰۵ = ۱۰۴٬۸۰۴٬۰۰۰، «کل بانک‌ها» ۱۰۵٬۷۵۴٬۰۰۰ — عددی که هیچ معنای ماندهٔ حساب ندارد. | گردش علامت‌دار = تغییر ماندهٔ دفترکل در بازه: «ملت» ۲۲٬۳۷۵٬۰۰۰ (ماه قبل ۲۶٬۶۴۸٬۰۰۰)، «کل بانک‌ها» ۳۳٬۳۲۵٬۰۰۰ (= ملت + بانک ملی؛ انتقال ۱۰٬۰۰۰٬۰۰۰ میان دو بانک ۰، کارمزدش −۷٬۰۰۰)، «رضا» +۳٬۰۰۰٬۰۰۰ (قرض: در بانک −۳٬۰۰۰٬۰۰۰). | `ownerDecisionBalanceIsTheSignedMovementOfTheAccount` (برابری با `LedgerBalanceCalculator` برای ملت، بانک ملی، رضا، صندوق، کل بانک‌ها/اشخاص/صندوق‌ها و دورهٔ قبل)، `bankAndPersonUseRawAmountsWithoutCanceledChecks` (قاعدهٔ WebView با `webViewGrossParts` همهٔ ردیف‌ها و جمع WebView را دقیق می‌سازد)، `ownerDecisionMovementFlagsAnInvalidAmountAndCountsZero`، `bankBalanceIsTheSignedMovementAndInvalidAmountsAreFlagged`، عکس `reports-summary-bank-dark` |
| B22 | برچسب‌های محور «مقایسه جزیی» (`w-20 flex-col`) در WebView پشت سر هم در یک سطر چیده و بریده می‌شوند («۵۰٬۰۰۰۱۵٬۰۰۰٬۰۰۰» بالای ستون‌ها). | ستونی از بیشینه تا «۰» هم‌تراز خط‌های راهنما. | `FinancialSummaryScreenshotTest.fullDark/fullLight` (ترتیب و فاصلهٔ عمودی برچسب‌ها) |
| تصمیم ۶ (D1) ✅ اثبات | «کل هزینه‌ها» آذر ۱۴۰۵ = ۲۵٬۸۰۰٬۰۰۰ (قاعدهٔ `xe`: `expense − fee`) در حالی که گزارش ساده و «گزارش هزینه و درآمد» ۲۵٬۸۲۵٬۰۰۰. | `TransactionSplitter` با کارمزد: ۲۵٬۸۲۵٬۰۰۰؛ اختلاف دقیقاً ۲۵٬۰۰۰ = کارمزدهای بانکی ماه (۳٬۰۰۰ + ۴٬۰۰۰ + ۷٬۰۰۰ + ۱۰٬۰۰۰ + ۱٬۰۰۰). ماه قبل ۱۶٬۲۵۲٬۰۰۰ (WebView ۱۶٬۲۵۰٬۰۰۰ + ۲٬۰۰۰)، متوسط ۸۶۰٬۸۳۳ (WebView ۸۶۰٬۰۰۰). ردیف‌های اضافهٔ فقط-کارمزد: «سند 22» ۷٬۰۰۰ (انتقال)، «سند 19 - قبض برق» ۱۰٬۰۰۰ و «چک لغوشده - خوراک» ۱٬۰۰۰ (چک‌های لغوشده)، و قلم «کارمزد بانکی» ۴٬۰۰۰ سند مرکب ⇒ «۲۱ قلم» به‌جای «۱۷». | `ownerDecision6FeesIncludedLikeTheSimpleReport`، `expenseMonthMatchesWebViewExceptFees`، `expenseSummaryShowsTheFeeInclusiveTotalsAndWebViewTexts` |
| تصمیم ۱ | هزینه: درست؛ ولی «کل بانک‌ها» چک‌های برگشتی (۱۸)، مسترد (۱۹، ۱۰۷) و `debtCanceled` (۱۰۵) را کامل می‌شمارد (۷٬۳۰۰٬۰۰۰). | با `LedgerStep.isCanceledCheck` اصل چک لغوشده هیچ‌جا حساب نمی‌شود؛ فقط کارمزدش (هزینه: «کارمزد بانکی»؛ بانک: −کارمزد). | `bankAndPersonUseRawAmountsWithoutCanceledChecks`، `ownerDecisionBalanceIsTheSignedMovementOfTheAccount` |
| تصمیم ۴ / B3 | یک مبلغ غیرعددی کل «مانده حساب» را «۰ ریال» و درصد را «(NaN٪)» می‌کند. | سند ۰ با پرچم، جمع ۲۵٬۸۲۵٬۰۰۰ بی‌تغییر. | `invalidAmountCountsZeroWithAFlag` |
| تصمیم ۵ / B7 | «این هفته» = امروز − ۶ (۱۴۰۵/۰۹/۱۳ جمعه) تا امروز. | شنبه ۱۴۰۵/۰۹/۱۴ تا امروز، با گذر از مرز ماه. | `periodsMatchWebViewWithTheSaturdayWeek` |
| تصمیم ۷ | دونات وقتی سهم مثبت و منفی دارد پیام می‌دهد (درست)، ولی ستون «برگشت حمل» −۶۰۰٬۰۰۰ را با ارتفاع ۴٪ (کمینهٔ ارتفاع) مثل یک سهم مثبت می‌کشد و برای معین «حمل و نقل» (جمع سهم‌ها ۰) «۰ ریال» نشان می‌دهد، در حالی که تفصیلی‌های آن ۶۰۰٬۰۰۰ و −۶۰۰٬۰۰۰ دارند. | دونات با جمع ≤ ۰ یا سهم منفی رسم نمی‌شود؛ ستون‌ها فقط سهم‌های مثبت؛ ⚠ کهربایی پیش از مبلغ نامعتبر با توضیح دسترسی «مبلغ نامعتبر». | `parentAndTafsiliMatchWebView`، `FinancialSummaryScreenshotTest.invalidAmountBadge` (`reports-summary-invalid-dark.png`) |

- **دیده و نگه‌داشته (هم‌ارزی):** زیر تاریخ ردیف صورتحساب «• سند #N» دیده نمی‌شود (لایه‌های DOM برش می‌دارند) ⇒ Native فقط تاریخ؛ «← تفصیلی» راهنمای دونات در WebView `opacity-0` است ⇒ رسم نمی‌شود (در نمای افقی دیده می‌شود)؛ حباب بالای ستون فقط با لمس (سرگروه: لمس = رفتن به معین)؛ بازه با «انصراف» انتخابگر روی «بازه دلخواه» می‌ماند؛ ردیف صورتحساب در WebView هیچ کاری ندارد ⇒ Native لمس را فقط `ReportsUnwiredAction.DOCUMENT_ROW` ثبت می‌کند (تصمیم ۲، فاز ج)؛ نوار پایین در عکس مرجع تمام‌صفحه (۱۶۰۷) در y≈۸۱۰ است (عنصر fixed در عکس Playwright) و در Native پایین صفحه.
- **بی‌مرجع (از کلاس‌های `U9`):** برگهٔ بازه، دونات رسم‌شده، نمای افقی، زیرحساب‌های بازشده، ردیف «بازه دلخواه»؛ رنگ روشن آن‌ها از نزدیک‌ترین توکن‌های اندازه‌گیری‌شده (عکس‌های `reports-summary-{period,income,horizontal,bank}-dark.png` فقط برای بازبینی).
- **آزمون‌ها:** `FinancialSummaryRulesTest` (۱۴: ۱۲ قبلی + `ownerDecisionBalanceIsTheSignedMovementOfTheAccount`، `ownerDecisionMovementFlagsAnInvalidAmountAndCountsZero`؛ `bankAndPersonUseRawAmountsWithoutCanceledChecks` اکنون قاعدهٔ WebView را با `webViewGrossParts` دقیق‌تر می‌سنجد)، `FinancialSummaryViewModelTest` (۴)، `FinancialSummaryScreenshotTest` (۱۲ عکس: `reports-summary-{empty,picker}-{dark,light}` ۸۷۳dp، `reports-summary-{dark,light}` ۱۶۰۷dp با `@Config` روی متد، و `reports-summary-{invalid,bank,income,period,horizontal}-dark`)، `ReportsAdvancedViewModelTest` (ردیف «summary» صفحه را باز می‌کند، «pnl» هنوز unwired). هیچ آزمونی حذف یا سست نشد؛ `tests/native-room-data-layer.test.cjs` (فقط ViewModel به use case) محلی و در CI سبز.

#### مقایسهٔ تصویری 9-3 (۶ جفت، مرجع موبایل `docs/references/item9`)
- روش: artifact `native-screenshots` (run 50019542424، کد `c1e27d2`)، `tools/reference-capture/compare/side-by-side.py` و `text-delta.py` (مرکز عمودی هر متن هم‌متن در `bounds.txt` در برابر DOM مرجع)؛ هر ۶ جفت دیده شد. جفت‌های نادرست ابزار کنار گذاشته شد: در صفحهٔ کامل ردیف تازهٔ «سند 22» (تصمیم ۶) ردیف‌های ۴ و ۵ صورتحساب را یک ردیف (۴۴dp) پایین می‌برد و ابزار «خوراک»/«🍔»/«📄»/«۵۰۰،۰۰۰ ریال» را با ردیف قبلی مرجع جفت می‌کند؛ نوار پایین (مرجع y≈۸۱۰ fixed، Native پایین صفحه) و برچسب‌های محور B22 هم عمدی‌اند.
- **نتیجه: هر ۶ نما منطبق‌اند.** بیشینهٔ |ΔCy|: حالت خالی (`empty-dark/light`، ۱۳ متن) ≤ ۰٫۶dp؛ برگهٔ کدینگ (`picker-dark/light`، ۵۲ متن) ≤ ۰٫۷dp هر دو (run 50017053276: روشن ۱٫۰dp)؛ صفحهٔ کامل (`dark/light`، ۴۴ جفت درست) بالای y≈۸۰۰ ≤ ۱٫۰dp و پایین‌تر ≤ ۰٫۹dp؛ «میانگین در ۳۰ روز» −۰٫۲dp (run 50017053276: انحراف +۲٫۰dp نزدیک پایین صفحه، از انباشت گرد کردن px کارت‌ها؛ با `a02cb47`/`5de2c29` رفع شد).
- **اصلاح‌های تصویری پس از مقایسه:** `a02cb47` (کارت‌ها و ردیف‌های برگهٔ کدینگ با چیدمان کسری، ارتفاع دقیق فهرست صورتحساب و گروه‌های برگه، padding زبانه‌ها)، `5de2c29` (padding کارت بی جبران، مرز ۱dp بالای بخش برگهٔ روشن)، `c1e27d2` («میانگین در N روز» ۱٫۵dp پایین بود ⇒ هم‌خط پایهٔ مبلغ ۱۸٫۷۵px مثل مرجع).
- **تفاوت‌های عمدی:** تصمیم ۶ (ردیف «سند 22» ۷٬۰۰۰، جمع‌ها ۲۵٬۸۲۵٬۰۰۰، «۲۱ قلم»، ماه قبل ۱۶٬۲۵۲٬۰۰۰، متوسط ۸۶۰٬۸۳۳)، B22 (ستون برچسب‌های محور)، B18 (ستون «علی» حذف، «کارمزد بانکی» جای آن)، نوار پایین در پایین صفحه به‌جای y≈۸۱۰؛ سایه‌ها مثل صفحه‌های قبلی رسم نمی‌شوند.

#### commitها و CI 9-3
- `f445266` (دامنه، قواعد برگهٔ کدینگ، مولد مرجع WebView و آزمون‌های JVM)، `43d1d3f` (تصمیم مالک ۲۰۲۶-۱۲-۱۷، B21)، `018885d` (رابط Compose، ViewModel، سیم‌کشی پیش‌نمایش، B22، نشان تصمیم ۷؛ آزمون‌های ViewModel و عکس) — run 50014112797: ❌ `ClassFormatError` در Robolectric (سازندهٔ `FinancialSummaryPalette` با ۱۷۵ رنگ از سقف ۲۵۵ خانهٔ پارامتر JVM می‌گذشت؛ رنگ‌ها `Long` دو خانه‌ای‌اند).
- `0cbf5c1` (`FinancialSummaryPalette` بی سازندهٔ ۱۷۵-رنگی) — run 50015307660: هر دو job ✅ سبز.
- `a02cb47` (اصلاح‌های تصویری: چیدمان کسری کارت‌ها و ردیف‌های برگه، ارتفاع‌های دقیق، padding زبانه) — run 50017053276: هر دو job ✅ سبز؛ مقایسه: خالی ≤ ۰٫۶dp، برگه تیره ≤ ۰٫۷ / روشن ≤ ۱٫۰dp، صفحهٔ کامل +۲٫۰dp نزدیک پایین.
- `5de2c29` (padding کارت بی جبران، مرز بالای بخش برگهٔ روشن) — run 50018154884: هر دو job ✅ سبز؛ مقایسه: همه ≤ ۱٫۰dp جز «میانگین در ۳۰ روز» +۱٫۵dp.
- `c1e27d2` («میانگین در N روز» هم‌خط پایه) — run 50019542424: «Build debug APK» ✅ سبز (artifact مقایسهٔ بالا)؛ «Accounting and UI regression tests» ✅ سبز.
- `bed197e` commit مستندات 9-3 (این بخش، HANDOFF و PLAN §4/§10): head نهایی 9-3 — run 50020913986: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. **9-3 کامل.**

### 9-4: «گزارش هزینه و درآمد» (`V9`، لایه‌های 162/164/166/190) — ✅ کامل
- **خط مبنا:** head نهایی 9-3 = commit مستندات `1501140` (run 50020913986 روی `bed197e`، هر دو job ✅ سبز).
- **9-4 دامنه ✅ (`3a24866`، run 50041951870: هر دو job ✅ سبز):** مدل‌های `ExpenseIncome*` (`Report`، `Month`، `Totals`، `Day`، `DayRow`، `RowSign`، `Breakdown`، `Category`، `Source`)، `ExpenseIncomeRules` (ماه با طول واقعی تقویم، جمع‌ها با `TransactionSplitter`، ستون‌های ۳ ماهه، روزها و ردیف‌های لایه‌های 166/190، دسته‌ها و تفصیلی‌ها، منابع مالی لایهٔ 164 با `LedgerBalanceCalculator`)، `GetExpenseIncomeReportUseCase` (بی‌نوشتن)، `BankLogoRepository`. مرجع واقعی WebView: `docs/references/item9/reference-pnl.cjs` ⇒ `app/src/test/resources/reports/expense-income-reference.json` (امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی). آزمون: `ExpenseIncomeRulesTest` (۱۱ آزمون) + `ExpenseIncomeTestData`.
- **تصمیم‌ها:** ۶ (کارمزد بانکی در هزینه: ۲۵٬۸۲۵٬۰۰۰ مثل گزارش ساده و 9-3)، ۱ (چک لغوشده)، ۲ (رسید برگشت وجه بی‌گروه با دستهٔ سند اصلی)، ۴ (مبلغ غیرعددی ۰ با پرچم)، ۷ (مقدار ≤ ۰ ستون/ردیف سهم ندارد).

#### اصلاح‌های فقط Native 9-4 (WebView دست نخورد)

| # | WebView (چرا اشکال) | Native | آزمون |
|---|---|---|---|
| B3 / تصمیم ۴ | یک مبلغ غیرعددی کل هزینهٔ ماه، تراز و متوسط را «۰ ریال / کسری دوره» و ستون‌ها را بی‌ارتفاع می‌کند. | سند ۰ با پرچم؛ جمع‌ها بی‌تغییر. | `b3InvalidAmountCountsZeroWithAFlag` |
| B23 | خلاصهٔ زبانهٔ «صندوق‌های نقدی» همان اعداد بانک‌ها را نشان می‌دهد (فقط رنگ عوض می‌شود). | خلاصهٔ صندوق‌ها از گردش خود صندوق‌ها. | `sourcesMatchWebViewAndTheCashSummaryIsItsOwn` |
| B24 | پس از «ماه قبل» متوسط روزانه همان ماه قبلی (آذر) می‌ماند. | متوسط از همان ماه نمایش‌داده‌شده. | `b24DailyAveragesFollowTheMonth` |
| B25 | سهم دسته‌ها با `Cs` فقط برای مثبت و قلم خام سند مرکب؛ رسید برگشت وجه، سند اصلاحی و کارمزد سند مرکب بیرون می‌مانند (آذر ۲۶٬۷۲۱٬۰۰۰ در برابر جمع ۲۵٬۸۲۵٬۰۰۰، جمع درصدها ۱۰۳٫۵٪). | سهم‌ها از همان قاعدهٔ جمع (`SimpleReportRules.contributions`)، کارمزدها زیر «کارمزد بانکی»، فقط سهم‌های مثبت. | `b25CategoriesFollowTheMonthTotalRule` |
| B26 / تصمیم ۱ | چک لغوشدهٔ بی‌کارمزد در ردیف روز مبلغ کامل اصل چک را نشان می‌دهد («سند 18» −۳٬۰۰۰٬۰۰۰ در روزی با «جمع روز ۰»). | همیشه مبلغ شمرده‌شده (کارمزد یا ۰). | `b26CanceledChecksShowTheCountedAmount` |
| B27 | تعداد سند تفصیلی‌ها همان عدد سرفصل والد می‌ماند («تفصیلی ۵»، «(۵ سند)» حتی با یک ردیف). | تعداد تازه برای هر تفصیلی. | `drillsUseTheSameNamesAndFreshCounts` |
| B28 | رفتن به «حساب‌های بانکی» پس از «صندوق‌های نقدی» کل برنامه را از کار می‌اندازد (React `insertBefore`). | زبانه‌ها بی‌خطا عوض می‌شوند. | `webViewCrashesWhenReturningToBanks` |

- **9-4 رابط ✅ (`030c56c` … `8f3c652`):** ورود از «پیشرفته» ← ردیف «گزارش هزینه و درآمد» ⇒ `ReportsViewModel.openAdvancedReport("pnl")` (`OPEN_REPORTS = {summary, pnl}`) ⇒ `ExpenseIncomeScreen` با `ExpenseIncomeViewModel` (پیش‌نمایش debug `NativeMigrationPreviewActivity`: هر ورود `open()` = وضعیت تازه مثل mount دوبارهٔ `V9`؛ «‹» و Back سیستم به منو، Back اول برگهٔ ماه یا حباب ستون را می‌بندد؛ لوگوی بانک از `bankLogoRepository`). `MainActivity` و manifest تولیدی دست نخوردند. ردیف‌های دیگر منو تا 9-5/9-6 فقط `onUnwired`.
  - `ExpenseIncomeScreen` (قاب `main` ۱۵/۱۰۵، سربرگ «گزارش هزینه و درآمد» + «ماه جاری»، سه زبانه، کارت ماه با «ماه قبلی/بعدی» و برگهٔ «انتخاب ماه و سال گزارش»؛ «آمار و روند»: سه کارت KPI با کوچک‌شدن عدد مثل لایهٔ 186، «نمودار مقایسه درآمد و هزینه ۳ ماهه» با حباب ستون، «تراکنش‌ها به تفکیک روز» با روزهای جمع‌شونده (لایه‌های 166/190)؛ «دسته‌بندی‌ها»: تراشهٔ هزینه/درآمد، راهنما یا نوار «تفکیک تفصیلی سرفصل: X» با «بازگشت به همه سرفصل‌ها»، دونات «سهم سرفصل‌ها از کل» با راهنمای ۵ ردیف (شکلک لایهٔ 162)، فهرست کامل با نوار سهم؛ «منابع مالی» (164): «حساب‌های بانکی/صندوق‌های نقدی»، خلاصهٔ «مانده دوره/برداشتی/واریزی» و کارت هر بانک/صندوق با لوگو، «ورودی/خروجی»)، `ExpenseIncomeUiState`، `ExpenseIncomePalette` (تیره/روشن از computed style؛ سازندهٔ تک‌پارامتری، درس سقف ۲۵۵ slot در 9-3)، `ExpenseIncomeViewModel` (تنها جای use case؛ `tests/native-room-data-layer.test.cjs` سبز). `WebText.Motion`/`webLineBox`، `font-mono` = Vazirmatn + `tnum`. کارت‌ها و ردیف‌ها با چیدمان کسری (`EiStack` با ارتفاع CSS هر جزء) تا گرد کردن px هر padding/سطر جمع نشود.
  - همه فقط‌خواندنی: زبانه، ماه، حباب، جمع/باز کردن روز، طرف، تفکیک، بانک/صندوق فقط در حافظه؛ لمس ردیف سند فقط `ReportsUnwiredAction.DOCUMENT_ROW` (تصمیم ۲)؛ هیچ نوشتنی (آزمون‌ها `writes == 0`)، `hesabno:currency` نه خوانده نه نوشته؛ ⚠ کهربایی «مبلغ نامعتبر» پیش از مبلغ ردیف روز، کارت «هزینه‌ها» و کارت منبع (تصمیم ۷)؛ جمع/سهم ≤ ۰ رسم نمی‌شود.
  - **پرسش‌های مالک 9-4** (HANDOFF، ۲۰۲۶-۱۲-۱۷): تا پاسخ، رفتار WebView نگه داشته شد؛ **پاسخ مالک ۲۰۲۶-۱۲-۱۸ ساعت ۱۶:۴۴: هر سه پیشنهاد پذیرفته شد** ⇒ B29…B31 (پایین).
- **آزمون‌ها:** `ExpenseIncomeViewModelTest` (۵: متن‌های مرجع آمار، حباب/ماه/برگه/B24، دسته‌ها/تفکیک/B25/B27، منابع/B23/B28، مبلغ نامعتبر)، `ExpenseIncomeScreenshotTest` (۱۳ عکس: `reports-pnl-{dark,light}` ۸۷۳dp، `reports-pnl-full-{dark,light}` ۳۴۶۹dp، `reports-pnl-categories-{dark,light}` ۱۴۰۸dp، `reports-pnl-resources-{dark,light}` ۹۷۹dp با `@Config` روی متد، و بی‌مرجع `reports-pnl-{bubble,month-sheet,drill,cash,invalid}-dark`)، `ReportsAdvancedViewModelTest` (ردیف «balances» هنوز unwired، «pnl» و «summary» صفحه باز می‌کنند؛ آزمون سست نشد، یک assert افزوده شد). هیچ آزمونی حذف یا سست نشد.

#### تصمیم‌های مالک 9-4 (۲۰۲۶-۱۲-۱۸ ساعت ۱۶:۴۴، پذیرفته‌شده) — فقط Native، WebView دست نخورد

| # | WebView (پیش از تصمیم) | Native | آزمون |
|---|---|---|---|
| B29 / پرسش ۱ | برگشت وجه/اصلاحی درون یک دسته پنهان است و درصدها از جمع ردیف‌های مثبت: تفکیک «لوازم التحریر» آذر ۱۴۰۵ = «مصالح» ۴٬۰۰۰٬۰۰۰ (۸۳٫۳٪) + «سند 16» ۸۰۰٬۰۰۰ (۱۶٫۷٪) = ۴٬۸۰۰٬۰۰۰، در حالی که جمع سرفصل ۴٬۶۰۰٬۰۰۰ است؛ «حقوق» فقط «سند 9» ۴۵٬۰۰۰٬۰۰۰ (۱۰۰٪) با جمع ۴۴٬۸۷۰٬۰۰۰؛ ردیف‌های سرفصل‌های کل ۲۵٬۹۲۵٬۰۰۰ در برابر جمع ماه ۲۵٬۸۲۵٬۰۰۰. | ردیف منفی داخل همان دسته (منبع رسید برگشت با `LedgerRepository.refundSourceCategory`، تصمیم ۲) و جمع خالص مثل گزارش ساده: «مستقیم (لوازم التحریر)» ۴٬۸۰۰٬۰۰۰ (۱۰۴٫۳٪) + «برگشت وجه» −۲۰۰٬۰۰۰ (−۴٫۳٪) = ۴٬۶۰۰٬۰۰۰ (۱۰۰٪)؛ «حقوق»: ۴۵٬۰۰۰٬۰۰۰ (۱۰۰٫۳٪) + «اصلاح حقوق» −۱۳۰٬۰۰۰؛ سرفصل‌های کل هزینه ۹ ردیف با «فروش» −۱۰۰٬۰۰۰ آخر (رسید ۱۰۸)، جمع = ۲۵٬۸۲۵٬۰۰۰. دونات، راهنمای آن و نوار سهم فقط سهم مثبت (تصمیم ۷)؛ ردیف منفی درصد منفی «(-۴/۳٪)» بی نوار. | `b29RefundsAreNegativeRowsAndPercentagesSumTo100` (جمع ردیف‌ها = جمع و جمع درصدها ۱۰۰ برای همهٔ تفکیک‌های ۴ ماه)، `b25…` (WebView با `webViewDrill`)، `ExpenseIncomeViewModelTest.categoriesAndDrill`، عکس بی‌مرجع `reports-pnl-refund-dark` |
| B30 / پرسش ۲ | در «تراکنش‌ها به تفکیک روز» ۱۳ آذر: قلم بانک سند درآمد مرکب «ملت −۵٬۰۰۰٬۰۰۰» (قرمز، 💸) و انتقال «قرض به رضا +۳٬۰۰۰٬۰۰۰» (سبز)، در روزی با «جمع روز +۵٬۰۰۰٬۰۰۰» — ردیف‌ها با جمع روز و کارت‌های بالا نمی‌خوانند. | «ملت +۵٬۰۰۰٬۰۰۰» (سبز، 💰، پول ورودی)؛ انتقال میان حساب‌های خود (`type == transfer` بی هزینه/درآمد شمرده‌شده) خنثی: خاکستری، بی علامت «۳٬۰۰۰٬۰۰۰ ریال»، آیکن Lucide `ArrowLeftRight`، بیرون از «جمع روز» (+۵٬۰۰۰٬۰۰۰ مثل قبل). انتقال با کارمزد («سند 22») فقط کارمزدش −۷٬۰۰۰. جمع درآمد/هزینه/تراز/سند روزها = کارت‌های بالا در هر ۴ ماه (آذر: ۵۹٬۴۷۰٬۰۰۰ / ۲۵٬۸۲۵٬۰۰۰ / ۳۳٬۶۴۵٬۰۰۰). | `b30BankLegIsMoneyInTransfersAreNeutralAndDaysAgreeWithKpis`، `monthTotalsChartAndDaysMatchWebView` (WebView با `webViewDays`، Native فقط دو ردیف صریح متفاوت)، `ExpenseIncomeViewModelTest.statsMatchTheReferenceTexts`، عکس‌های `reports-pnl(-full)-{dark,light}` |
| B31 / پرسش ۳ | سند ثبت‌شده مستقیم روی خود سرفصل در تفکیک با عنوان سند: «خوراک» = «سند 11» ۷۸۰٬۰۰۰، «خوراک» (قلم مرکب) ۵۰۰٬۰۰۰، «نان و لبنیات» ۴۲۰٬۰۰۰، «سند 29» ۹۰٬۰۰۰؛ «کارمزد بانکی» ۵ ردیف «سند 19/22/20/10/چک لغوشده». | «مستقیم (X)» مثل 9-3: «خوراک» = «مستقیم (خوراک)» ۱٬۳۷۰٬۰۰۰ (۳ سند) + «نان و لبنیات» ۴۲۰٬۰۰۰؛ «کارمزد بانکی» = «مستقیم (کارمزد بانکی)» ۲۵٬۰۰۰ (۵ سند)؛ «فروش» = «مستقیم (فروش)» ۱۳٬۴۵۰٬۰۰۰. زیرحساب‌ها با نام خود؛ سهم بی‌سرفصل زیر «سایر هزینه‌ها» («سند 23») و ردیف منفی B29 با عنوان سند می‌مانند (تا برگشت دیده شود)؛ «مستقیم (X)» تصویر سرفصل X را دارد. | `b31DirectSharesAreNamedDirect`، `drillsUseTheSameNamesAndFreshCounts` (نام‌های WebView با `webViewDrill`)، عکس `reports-pnl-drill-dark` |

- رفتار پیشین با `ExpenseIncomeRules.webViewDrill` / `webViewDays` (پرچم `webView`) مستند و آزموده می‌ماند؛ هیچ آزمونی حذف یا سست نشد (assertهای قبلی روی WebView یا با تفاوت صریح). `docs/references/item9/reference-pnl.cjs` فقط یادداشت اعداد Native گرفت (JSON همان WebView).

#### مقایسهٔ تصویری 9-4 (۸ جفت، مرجع موبایل `docs/references/item9`)
- روش: artifact `native-screenshots` (run 50296930415، کد `8f3c652`)، `tools/reference-capture/compare/side-by-side.py` و `text-delta.py` (مرکز عمودی هر متن هم‌متن)؛ جفت‌های نادرست ابزار (متن تکراری مثل «-۳۸،۱۷۵،۰۰۰ ریال» در خلاصه و کارت ملت، نوار پایین fixed مرجع در y≈۸۴۷) کنار گذاشته شد.
- **نتیجه (بیشینهٔ |ΔCy|):** `reports-pnl-dark/light` (۲۸ متن، بالای نوار پایین) ≤ ۱٫۰dp (میانگین ۰٫۴۶)؛ `reports-pnl-resources-dark/light` ≤ ۱٫۱dp (برچسب «ورودی:» داخل span فلکس با آیکن؛ بقیه ≤ ۰٫۸)؛ `reports-pnl-categories-dark/light` ≤ ۰٫۹dp برای متن‌ها و ۱٫۲dp برای مبلغ راهنمای دونات (span مرجع ۱۸px بلندتر از سطر ۱۵)؛ `reports-pnl-full-dark/light` تا y≈۲۳۰۰ ≤ ۱٫۰dp (جز «۰ ریال» جمع روز ۱٫۳dp، جعبهٔ ۱۷px مرجع) و پس از آن تا −۲٫۹dp در روز آخر — تفاوت عمدی لایهٔ 240 (پایین).
- **اصلاح‌های تصویری پس از مقایسه:** `9466220` (run 50293023049 روی `030c56c`: KPI +۰٫۷، کارت‌ها تا +۲٫۷dp از گرد کردن px هر padding ۲۵٫۵px و سطر؛ ⇒ چیدمان کسری کارت KPI، نمودار، روزها، خلاصه/کارت منبع، ردیف‌های راهنما و فهرست؛ ردیف سند روز ۴۵٫۳۳ به‌جای ۴۵٫۳ (−۰٫۰۳dp در هر ردیف، −۱٫۵dp در صفحهٔ کامل)؛ درصد و «جمع روز:» بی‌فاصله کنار مبلغ مثل مرجع)، `8f3c652` (پشتهٔ کسری کمینهٔ پهنا نمی‌دهد؛ ستون «ورودی/خروجی» منابع مالی پهنای خودش را دارد).
- **دو ریسک شناخته‌شده:** (۱) تراشه‌های «دسته‌بندی‌ها» در WebView با ~۰٫۵px کمبود دو سطری‌اند؛ Native هم دو سطری است (راهنمای زیر آن +۰٫۲dp). (۲) کوچک‌شدن عدد KPI (186): Native همان ۱۱٫۶۲۵px مرجع را برمی‌گزیند؛ جابه‌جایی ۰٫۷dp کارت از گرد کردن px بود و با ارتفاع CSS ردیف (`24.5 + 16.5 + 11.25 + 13.5 + سطر عدد`) رفع شد.
- **تفاوت‌های عمدی:** B25 (فهرست دسته‌ها «کارمزد بانکی» به‌جای «حمل و نقل» برگشت‌خورده؛ ردیف «سایر هزینه‌ها» یک ردیف بالاتر، ΔCy ≈ −۵۰)، B26 (ردیف «چک مسترد»/«سند 18» «-۰ ریال»)، B23/B24/B27/B28 در نماهای بی‌مرجع، تصمیم ۶ (۲۵٬۸۲۵٬۰۰۰ همان مرجع)؛ **لایهٔ 240** فونت تاریخ سربرگ روز را ناهمزمان کوچک می‌کند (در مرجع ۱۰ روز از ۱۹ با ۱۰٫۴۵–۱۰٫۵۵px و سطر ۱۴ ⇒ سربرگ ۳۳٫۴dp، ۹ روز دیگر ۱۱٫۲۵px ⇒ ۳۳٫۸dp؛ وابسته به زمان اجرای لایه، نه به داده)؛ Native مثل تصمیم گذر میانی برای 240 اندازهٔ کامل را نگه می‌دارد و سربرگ را ۳۳٫۴۲dp (حالت صفحهٔ اول مرجع) می‌گیرد، پس صفحهٔ کامل پس از روزهای کوچک‌نشده (۱۴، ۱۱، ۹…۶، ۳…۱ آذر) هر بار ~۰٫۴dp عقب می‌افتد (تا −۲٫۹dp)؛ نوار پایین fixed مرجع (y≈۸۴۷ در عکس‌های بلند) در Native پایین صفحه؛ سایه‌ها رسم نمی‌شوند.

#### commitها و CI 9-4
- `3a24866` دامنه — run 50041951870: هر دو job ✅ سبز. `8dd30c6`/`95a9b3f` مستندات و پرسش‌های باز مالک.
- `030c56c` (رابط Compose، ViewModel، سیم‌کشی `pnl` و پیش‌نمایش، آزمون‌های ViewModel و عکس) — run 50293023049: «Build debug APK» ❌ (فقط `ExpenseIncomeScreenshotTest.cash`: assert خود آزمون با دو گرهٔ «+۰ ریال» — خلاصهٔ «واریزی» و «ورودی» کارت صندوق؛ عکس‌های دیگر بارگذاری و مقایسه شدند)، «Accounting and UI regression tests» ✅ سبز.
- `9466220` (اصلاح‌های تصویری + assert درست `cash`) — run 50295423827: «Build debug APK» ✅ سبز؛ «Accounting and UI regression tests» ❌ گذرا: آزمون WebView «Back on the idle dashboard opens the exit prompt…» پس از ۶۱ ثانیه timeout (jsdom؛ این commit هیچ JS/WebView را تغییر نداد).
- `8f3c652` (پشتهٔ کسری بی کمینهٔ پهنا) — run 50296930415: «Build debug APK» ✅ سبز (artifact مقایسهٔ بالا)؛ «Accounting and UI regression tests» ✅ سبز (هر دو job سبز؛ timeout گذرای run قبلی تکرار نشد).
- `f77033a` commit مستندات 9-4 (این بخش، HANDOFF، PLAN §4/§11): head نهایی 9-4 — run 50299081625: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. **9-4 کامل.**
- `177c026` تصمیم‌های مالک 9-4 (B29…B31، `webViewDrill`/`webViewDays`) — run 50304908097: هر دو job ✅ سبز.

### 9-5: «گزارش مانده و دارایی‌ها» (`tU`، لایه‌های 168/170/171) + «گزارش صورتحساب و گردش» (`mS`، لایهٔ 156) — ✅ کامل
- **خط مبنا:** head نهایی 9-4 = commit مستندات `f77033a` (run 50299081625، هر دو job ✅ سبز)؛ سپس `177c026` تصمیم‌های مالک 9-4 (B29…B31) — run 50304908097: هر دو job ✅ سبز.
- **9-5 دامنه + رابط (`148dd28`):** مدل‌های `BalanceGroup`، `BalanceAccountRow`، `BalanceOverlayRow`، `StatementDocument`، `StatementReport`، `StatementRow`، `StatementSelection`؛ `BalancesRules` (کارت‌های `C`، فهرست حساب‌ها با جست‌وجو و «بدون صفر»، ریز اسناد حساب؛ مانده‌ها با `LedgerBalanceCalculator`)، `StatementRules` (انتخاب گروه/حساب، «مانده کل فعلی»، گردش با `LedgerStep` روی دفترکل قفل‌شده، ابتدای دوره، جست‌وجو و چیدمان، طرف حساب `Oe`)، `GetBalancesReportUseCase`؛ `ReportsAdvancedRepository` فقط‌خواندنی (`StatementDocumentMapper`)؛ `reference-balances.cjs` + `balances-statement-reference.json` (WebView واقعی، ۱۴۰۵/۰۹/۱۹). رابط Compose تیره/روشن: `BalancesScreen`/`BalancesViewModel`/`BalancesUiState`، `StatementScreen`/`StatementViewModel`/`StatementUiState`، `LedgerReportsPalette` (سازندهٔ تک‌پارامتری)؛ ردیف‌های «balances» و «statement» منوی پیشرفته (`OPEN_REPORTS`) و پیش‌نمایش debug `NativeMigrationPreviewActivity`. `MainActivity` و manifest تولیدی دست نخوردند.
- **فقط‌خواندنی (فاز A):** بازه، جست‌وجو، «بدون صفر»، چیدمان، برگهٔ انتخاب حساب و «تنظیمات پیشرفته صورتحساب» فقط در حافظه؛ هیچ نوشتنی (آزمون‌ها `writes == 0`)، `hesabno:currency` نه خوانده نه نوشته؛ PDF/اکسل فقط `ReportsUnwiredAction.EXPORT`؛ لمس ردیف سند فقط `DOCUMENT_ROW` (تصمیم ۲). **انتخابگر تاریخ دستی** («تنظیم دستی تاریخ» در صورتحساب، «انتخاب تاریخ»/بازهٔ دستی در مانده‌ها) هنوز سیم‌کشی نشده: لمس فقط `ReportsUnwiredAction.ADVANCED_REPORT` را ثبت می‌کند و بازه عوض نمی‌شود (فاز C یا برش بعدی).
- **مشاهده (بی‌تغییر، مثل `LedgerStep`):** در صورتحساب یک گروه، انتقال میان دو حساب خود همان گروه (مثلاً دو بانک در «کل حساب‌های بانکی») خالص «۰ ریال» می‌شود (دو قلم هم‌گروه با علامت مخالف)؛ ردیف دیده می‌شود ولی مانده را عوض نمی‌کند.

#### اصلاح‌های فقط Native 9-5 (WebView دست نخورد؛ رفتار WebView با `webView*` و آزمون مستند)

| # | WebView (چرا اشکال) | Native | آزمون |
|---|---|---|---|
| B7 / تصمیم ۵ | «این هفته» در `tU`/`mS` = `max(1, روز − 6)` تا امروز درون همان ماه. | شنبهٔ همین هفته تا امروز (از مرز ماه/سال می‌گذرد)، مثل گزارش ساده. | `cardsMatchWebViewForEveryPeriod` (`AdvancedPeriodRules.thisWeek`) |
| B32 | ریشهٔ فهرست حساب‌ها با `parentId === null`؛ حساب‌هایی که فیلد `parentId` ندارند (بانک‌ها، صندوق، اشخاص، سرمایه) هرگز فهرست نمی‌شوند: زیر کارت «بانک‌ها» ۲۱۵٬۲۶۸٬۰۰۰ «۰ حساب کل». | هر حساب بی والد ریشه است؛ فهرست بانک‌ها/صندوق/اشخاص/سرمایه پر می‌شود. | `drillsMatchWebViewAndB32ListsAccountsWithoutParentField`، `BalancesViewModelTest.drillSearchNoZeroAndOverlay`، عکس `reports-balances-drill-dark` |
| B33 — **تأیید مالک ۲۰۲۶-۱۲-۱۸ ساعت ۱۷:۳۱** | با بازه، سرفصل‌های مانده‌دار (بانک، صندوق، اشخاص، دارایی، بدهی، سرمایه) «اولیه + گردش همان بازه» را نشان می‌دهند و گردش پیش از بازه دور ریخته می‌شود: «این ماه» بانک‌ها ۸۸٬۳۲۵٬۰۰۰، «امروز» ۵۵٬۰۰۰٬۰۰۰ (فقط مانده‌های اولیه). | ماندهٔ **پایان بازه** (همهٔ اسناد تا پایان بازه): بانک‌ها «این ماه» و «امروز» ۱۷۰٬۷۶۸٬۰۰۰، «امسال» ۲۱۵٬۲۶۸٬۰۰۰؛ درآمد/هزینه همان گردش بازه (مثل WebView)؛ «تمام» بی‌تغییر. | `b33StockGroupsShowTheBalanceAtThePeriodEnd` (WebView با `webViewBalances`)، عکس `reports-balances-period-dark` |
| B34 | «مانده کل فعلی» گروه در سربرگ صورتحساب همهٔ حساب‌های گروه را جمع می‌زند و زیرحساب را دو بار می‌شمارد: «کل هزینه‌ها» ۶۰٬۱۸۸٬۰۰۰ (= ۵۸٬۸۶۸٬۰۰۰ + «نان و لبنیات» ۱٬۳۲۰٬۰۰۰). | فقط ریشه‌ها: ۵۸٬۸۶۸٬۰۰۰ (همان کارت «هزینه‌ها»ی مانده‌ها). | `headerBalanceCountsSubAccountsOnce` (`webViewHeaderBalance`)، عکس `reports-statement-{dark,light}` |
| B35 / B5 | ردیف‌های صورتحساب گروه هزینه/درآمد با قاعدهٔ جدای `ze` (هر سند `expense`/`income` حتی اصلاحی/برگشتی با مبلغ کامل؛ اسناد دریافتنی/پرداختنی فقط `bounced` کنار می‌رود): «کل هزینه‌ها» ماه جاری ۲۴ ردیف، ماندهٔ پایانی ۶۶٬۷۱۸٬۰۰۰؛ «کل درآمدها» ۱۷۶٬۳۷۰٬۰۰۰. | گردش با `LedgerStep` روی دفترکل قفل‌شده (همان قاعدهٔ مانده‌ها؛ چک لغوشده خنثی، کارمزد سند مرکب جدا): ۱۵ ردیف، ماندهٔ پایانی ۵۸٬۲۷۸٬۰۰۰؛ درآمدها ۱۷۴٬۵۷۰٬۰۰۰. | `expenseGroupFollowsTheLockedLedger`، `incomeGroupFollowsTheLockedLedger`، `banksAndCashMatchWebViewRowByRow` (بانک/صندوق ردیف به ردیف مثل WebView)، `StatementViewModelTest`، عکس `reports-statement-{dark,light}` (۱۵ ردیف) |

- **آزمون‌ها:** `BalancesRulesTest` (۴)، `StatementRulesTest` (۶) در برابر `balances-statement-reference.json`؛ `BalancesViewModelTest` (۲)، `StatementViewModelTest` (۲)، `ReportsAdvancedViewModelTest` (ردیف‌های «balances»/«statement» باز می‌شوند)؛ `BalancesScreenshotTest` (۸ آزمون، ۱۴ عکس: `reports-balances-{dark,light}` ۱۰۵۴dp، `reports-statement-empty-{dark,light}` ۸۷۳dp، `reports-statement-{dark,light}` ۲۷۹۸dp با `@Config` روی متد، و بی‌مرجع `reports-balances-{drill,overlay,period}-dark`، `reports-statement-{bank,picker,settings}-dark`). `node --test tests/native-room-data-layer.test.cjs` پیش از هر push سبز (رابط نام use case را نمی‌برد).

#### مقایسهٔ تصویری 9-5 (۶ جفت، مرجع موبایل `docs/references/item9`)
- روش: artifact `native-screenshots` هر run، `tools/reference-capture/compare/side-by-side.py` و `text-delta.py` (مرکز عمودی هر متن هم‌متن). هندسهٔ اولیهٔ رابط فقط از dump سبک‌های محاسبه‌شده بود؛ مقایسهٔ تصویری run 50310074311 (`148dd28`) این‌ها را نشان داد و اصلاح شد (`f7eec5d`، `40bf13a`، `b0b7307`):
  - **مانده‌ها:** مبلغ کارت «بدهی‌ها و تعهدات» بریده می‌شد («۱۳۶،۰۰۰،۰۰»)؛ در وب ستون مبلغ `shrink-0` است و عنوان/نشان کد با flex-shrink کوچک می‌شوند ⇒ `FlexShrinkRow` (کمبود به نسبت عرض پایه) و عنوان دو سطری؛ آیکن‌های `user-plus`/`user-minus`/`badge-dollar-sign` به‌جای `users`/`circle-dollar-sign`؛ ستون مبلغ ۳۹٫۴ («مبلغ» در ۰، مبلغ در ۱۸٫۹).
  - **صورتحساب:** سربرگ ۴۷ بود (خط مرزی بیرون از ۴۶)؛ فاصلهٔ گزینه‌های بازه دو بار (`spacedBy` + `padding`) ⇒ +۷٫۳dp؛ کارت حالت خالی بی `my-4` و padding بی مرز؛ ردیف‌ها ۷۷٫۶۷ به‌جای ۷۷٫۳ (گرد کردن px هر padding؛ درس 9-4) ⇒ پشتهٔ کسری `EiStack` (اکنون `internal`) برای ستون اصلی، بلوک بازه (۸۰٫۱۲۵)، فهرست ردیف‌ها و درون کارت (۷۷٫۲۵؛ + توضیحات ۳٫۷۵ + ۲۶٫۲۲۵؛ + برچسب‌ها ۳٫۷۵ + ۲۳ یا ۲۵٫۲)؛ برچسب پروژه/عضو به شکل `meta-chip` با جداکننده، چک با آیکن `file-check-2` و «چک»/شماره جدا؛ نشان «بد/بس» با مرز (۱۶ بلند) و بی فاصله کنار مانده؛ ابتدای دوره سه‌ستونه با خط بالایی (۵۴٫۳)؛ 🏦 به‌جای آیکن بانک در حالت خالی؛ دکمهٔ بنفش تیره دو سطری (وزن ۹۰۰) و روشن یک سطری (وزن ۵۰۰)؛ وزن ۵۰۰ و رنگ‌های تم روشن از مرجع روشن.
- **نتیجه (بیشینهٔ |ΔCy|، run 50316298319 روی `b0b7307`):**
  - `reports-balances-dark/light` (۳۷ متن، بالای نوار پایین): ≤ ۰٫۸dp (میانگین واقعی ~۰٫۴؛ «مبلغ» −۰٫۸…−۰٫۴، عنوان دو سطری «بدهی‌ها و تعهدات» ۰٫۸، مبلغ‌ها ≤ ۰٫۵، نشان‌های کد ≤ ۰٫۳)؛ یک جفت نادرست ابزار («مبلغ» کارت بدهی‌ها با «مبلغ» کارت دارایی‌ها، ΔCy ۸۲) کنار گذاشته شد — مقدار واقعی −۰٫۵. نوار «بازه زمانی فعال» با جابه‌جایی قاب (۱۸۱ = ۱۰۵۴ − ۸۷۳): برچسب −۰٫۲، «تمام تراکنش‌ها» −۰٫۱.
  - `reports-statement-empty-dark/light` (۱۹/۲۰ متن): ≤ ۱٫۱dp (فقط «انتخاب حساب» کارت انتخاب، جعبهٔ ۱۷٫۶۷ bounds در برابر ۱۵ مرجع با بالای برابر؛ بقیه ≤ ۰٫۴، میانگین ۰٫۳). در روشن شکست سطر اول متن راهنما یک واژه فرق دارد («کل یک» / «کل یک گروه»؛ وزن ۵۰۰)، هر دو سه سطر و ارتفاع برابر.
  - `reports-statement-dark/light` تا ستون‌ها (۱۷ متن، y < ۲۶۲): ≤ ۰٫۴dp (میانگین ۰٫۲۴). ردیف‌ها (داده متفاوت، B35): کارت اول ۲۶۳٫۰ (مرجع ۲۶۲٫۹)، گام ۸۳٫۰/۸۲٫۶۷ (مرجع ۸۲٫۹)، کارت با چک ۱۰۴٫۰ (مرجع ۱۰۴٫۰۵)، با برچسب پروژه/عضو ۱۰۶٫۳۳ (مرجع ۱۰۶٫۲۵)؛ درون کارت نسبت به بالای کارت: تاریخ +۰٫۲، مانده +۰٫۷، نشان «بد» −۰٫۲، طرف حساب و آیکن +۰٫۵، چک +۰٫۱، برچسب پروژه +۰٫۵؛ x برچسب‌ها ≤ ۰٫۳ پس از جداکنندهٔ ۲٫۸؛ ابتدای دوره: «ابتدای دوره» +۰٫۸، مبلغ +۰٫۱، «انتقال از دوره قبل» +۰٫۲.
- **تفاوت‌های عمدی:** B34 (سربرگ ۵۸٬۸۶۸٬۰۰۰ به‌جای ۶۰٬۱۸۸٬۰۰۰)، B35/B5 (صورتحساب «کل هزینه‌ها» ۱۵ ردیف به‌جای ۲۴، پس ردیف‌ها از y≈۲۶۳ به بعد متن متفاوت دارند و فقط هندسه سنجیده شد: گام ۸۲٫۹، کارت ساده ۷۷٫۳، با چک ۱۰۴، با برچسب پروژه/عضو ۱۰۶٫۲۵ — همه برابر مرجع)؛ نوار پایین fixed مرجع در قاب ۸۷۳ (مانده‌ها: «بازه زمانی فعال» در مرجع y≈۸۱۷، در عکس بلند Native همان جا + ۱۸۱ = ۱۰۵۴ − ۸۷۳؛ صورتحساب: ناوبری پایین)؛ عرض نشان کد/تراشه‌ها در dump مرجع با padding و در bounds Native فقط متن است (مرکزها برابر).
- **ریسک شناخته‌شده:** شکست دو سطری دکمهٔ «مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها» در تیره در مرورگر از وزن ۹۰۰ است و Native آن را با شکست صریح و عرض ۲۳۴٫۵ بازسازی می‌کند (Compose همان متن را ۲۲۹dp می‌سنجد و خودش نمی‌شکند).

#### commitها و CI 9-5
- `148dd28` (دامنه + رابط + آزمون‌ها) — run 50310074311: «Build debug APK» ✅ سبز (اولین اجرای `BalancesScreenshotTest` روی CI؛ artifact مقایسهٔ اول)، «Accounting and UI regression tests» ✅ سبز.
- `f7eec5d` (اصلاح‌های تصویری اول) — run 50312972468: هر دو job ✅ سبز.
- `40bf13a` (ستون مبلغ ۳۹٫۴، عنوان دو سطری، جداکننده‌ها، نشان بی فاصله) — run 50314731044: هر دو job ✅ سبز.
- `b0b7307` (نوار پایین مانده‌ها: border-t + py-3، برچسب ۱۳٫۵ + سطر ۲۲٫۵) — run 50316298319: «Build debug APK» ✅ سبز (artifact مقایسهٔ نهایی بالا)، «Accounting and UI regression tests» ✅ سبز (هر دو job سبز؛ هیچ شکست گذرا یا تکرار push در 9-5 نبود).
- `a441c34` commit مستندات 9-5 (این بخش، HANDOFF، PLAN §4/§12؛ یادداشت تأیید B33 در KDoc `BalancesRules`): head نهایی 9-5 — run 50318218451: هر دو job («Build debug APK» و «Accounting and UI regression tests») ✅ سبز. **9-5 کامل.**
- **`tests/native-financial-reminders.test.cjs` (گزارش «محلی شکست می‌خورد»):** در CI اجرا می‌شود (job «Accounting and UI regression tests» همهٔ `tests/*.test.cjs` جز `layout-stability` را موازی می‌گیرد) و روی `177c026` (پیش از 9-5) و همهٔ runهای 9-5 سبز است. شکست محلی فقط از نبود وابستگی بود (`Cannot find module 'jsdom'` در clone بی `node_modules`)؛ پس از `npm ci` همان فایل محلی ۲/۲ سبز است. هیچ تغییری در WebView یا آزمون‌ها لازم نبود.

### 9-6: «اعضای خانواده و پروژه‌ها» (لایهٔ دیدنی اسکریپت 109) + «ترازنامه آزمایشی استاندارد» (`tq`) — ✅ کامل
- **خط مبنا:** head نهایی 9-5 = commit مستندات `a441c34` (run 50318218451، هر دو job ✅ سبز).
- **دامنه + رابط (`908b092`):** مدل‌های `FamilyProjectEntry`/`FamilyProjectRow`/`FamilyProjectChartRow`، `TrialBalanceReport`/`TrialBalanceRow`/`TrialStatementRow`؛ `FamilyProjectRules` (نام‌ها از `hesabno:projects`/`hesabno:familyMembers`، خالی ⇒ `family_members`، و فیلد صریح اسناد؛ عضویت فقط با فیلد صریح، B10؛ مبالغ با `TransactionSplitter`، تصمیم ۴) + `GetFamilyProjectReportUseCase`؛ `TrialBalanceRules` (`tq`: گردش `Nr` روی اسناد بازه با `LedgerBalanceCalculator`، مانده تا پایان بازه، ستون ماهیت، هشت سرفصل، ردیف وام‌ها زیر «وام بانکی»/۲۰۰۲، «سرمایه اولیه (تراز افتتاحیه)»، فیلترها، ریز صورتحساب) روی `GetBalancesReportUseCase`؛ `reference-family-trial.cjs` + `family-trial-reference.json` (WebView واقعی: لایهٔ 109 و `tq`، ۱۴۰۵/۰۹/۱۹) و ۸ مرجع تازه (`reports-{family,projects}-detail-*`، `reports-trial-{group,period}-*`). رابط Compose تیره/روشن: `FamilyProjectScreen`/`FamilyProjectViewModel`، `TrialBalanceScreen`/`TrialBalanceViewModel` (۲/۴ ستونه، برگهٔ «فیلتر بازه زمانی»، پنجرهٔ سرفصل با ردیف باز و زیرحساب، «ریز صورتحساب»)؛ ردیف‌های منوی پیشرفته (`OPEN_REPORTS`)، پیش‌نمایش debug و `AppContainer`. `MainActivity` و manifest تولیدی دست نخوردند.
- **فقط‌خواندنی (فاز A):** زبانه، انتخاب مورد، ستون‌ها، بازه، جست‌وجو، «بدون صفر»، باز/بسته کردن پنجره و ردیف فقط در حافظه؛ هیچ نوشتنی (آزمون‌ها `writes == 0`)، `hesabno:currency` نه خوانده نه نوشته؛ PDF/اکسل و لمس سند فقط ثبت می‌شوند.
- **«ریز صورتحساب» ترازنامه:** بی عکس مرجع؛ از منبع `tq` ساخته شد (اسناد بازه با حساب/زیرحساب در `account`/`category`/`destinationAccount`/`feeAccount`، `Qr` نزولی، اصلاحی/برگشت‌خورده) و ردیف‌ها با JSON مرجع (`statement` برای «رضا»، «اجاره خانه»، «ملت») آزموده شدند؛ عکس بی‌مرجع `reports-trial-statement-dark`.
- **«اختلاف تراز: ۱۳۷٬۰۱۴٬۰۰۰ ریال»** در دادهٔ ساختگی مرجع از خود داده است (مانده‌های اولیه و اسناد seed موازنه نیستند)؛ Native همان عدد WebView را از داده بازتولید می‌کند (`allDocumentsTwoAndFourColumnsMatchWebView`)، نه اشکال.

#### اصلاح‌های فقط Native 9-6 (WebView دست نخورد؛ رفتار WebView با `webView*` و آزمون مستند)

| # | WebView (چرا اشکال) | Native | آزمون |
|---|---|---|---|
| B1 | لایهٔ 109 هنگام باز شدن، نام‌های کلید قدیمی `family_members` را در `hesabno:familyMembers` می‌نویسد (نوشتن هنگام خواندن). | فقط می‌خواند (خالی ⇒ کلید قدیمی)، هرگز نمی‌نویسد. | `familyFallsBackToTheLegacyKeyWithoutWriting` |
| B3 / تصمیم ۴ | یک مبلغ غیرعددی ستون بستانکار را «ناعدد» و «اختلاف تراز: ۰ ریال» می‌کند و اختلاف واقعی ۱۳۷٬۰۱۴٬۰۰۰ را پنهان می‌کند. | سند ۰ شمرده می‌شود و ردیف/سرفصل پرچم می‌گیرد؛ **⚠ کهربایی پیش از ماندهٔ ردیف با توضیح «مبلغ نامعتبر»** (قاعدهٔ ثابت مالک برای همهٔ صفحه‌ها): سند ۱۰۹ (`"abc"`، صندوق ← خوراک) ⇒ «هزینه‌ها» و «صندوق‌ها» در جدول اصلی و «خوراک» در پنجره؛ جمع‌ها بی‌تغییر. | `invalidAmountCountsZeroWithAFlag`، `trialInvalidAmountMarksTheBalanceCell`، عکس بی‌مرجع `reports-trial-invalid-dark` (`trialInvalidAmountBadge`) |
| B4 / B9 (تصمیم ۴) | 109 مبلغ خام را با `type` جمع می‌زند و فقط `bounced` را کنار می‌گذارد: چک لغوشده و چک مسترد کامل شمرده می‌شوند. | `TransactionSplitter` مثل همهٔ گزارش‌ها: «بازسازی» هزینه ۵٬۵۰۱٬۰۰۰ ⇒ **۴٬۰۰۱٬۰۰۰** (خالص ۱٬۹۹۹٬۰۰۰)، «سارا» ۵٬۵۰۱٬۰۰۰ ⇒ ۴٬۰۰۱٬۰۰۰، «پدر» ۱٬۱۰۰٬۰۰۰ ⇒ ۳۰۰٬۰۰۰، جمع هزینهٔ خانواده ۶٬۶۰۱٬۰۰۰ ⇒ **۴٬۳۰۱٬۰۰۰**؛ ردیف «چک لغوشده» در جزئیات −۱٬۵۰۰٬۰۰۰ ⇒ **−۱٬۰۰۰** (فقط کارمزد). «N سند مرتبط» همهٔ اسناد دارای فیلد. | `nativeTotalsFollowTheReportRule`، `namesCountsAndWebViewTotalsMatchTheReference`، `FamilyTrialViewModelTest.familyTabsKpisAndDetailFollowTheReportRule` |
| B36 | «اشخاص» از همهٔ حساب‌های شخص (ریشه و زیرحساب) تخت ساخته می‌شود و ماندهٔ زیرحساب که در ماندهٔ والد هم هست دو بار شمرده می‌شود (fixture `b36`: بدهکار اشخاص ۱٬۸۰۰٬۰۰۰). | اشخاص مثل بقیهٔ سرفصل‌ها با ریشه و یک سطح زیرحساب: **۱٬۴۰۰٬۰۰۰**؛ بی زیرحساب شخص Native = WebView. | `b36PersonsAreBuiltWithSubAccountsOnce` |
| B37 — **تأیید مالک ۲۰۲۶-۱۲-۱۹ ساعت ۲۱:۱۸ (+۰۳:۳۰)** | ردیف وام‌ها در هر بازه با مبلغ کل وام و همهٔ اقساط پرداخت‌شده ساخته می‌شود، حتی اقساط پس از پایان بازه و وام دریافت‌شده پس از آن. | ماندهٔ وام تا پایان بازه (وام با `receiveDate` ≤ پایان، اقساط با `paidDate` ≤ پایان) و گردش در خود بازه (هم‌راستا با B33): «امروز» ماندهٔ بدهی‌ها ۱۳۶٬۰۰۰٬۰۰۰ ⇒ **۱۳۸٬۰۰۰٬۰۰۰**، گردش وام‌ها ۱۳۶٬۰۰۰٬۰۰۰/۲۷۲٬۰۰۰٬۰۰۰ ⇒ **۰/۰**؛ «تمام اسناد» یکسان. | `periodsMatchWebViewAndB37BoundsLoansToThePeriod` |
| B6 / B7 | برچسب ثابت «سال ۱۴۰۵»؛ «این هفته» = `max(1, روز − 6)` تا امروز. | برچسب سال جاری؛ هفته از شنبه (مثل 9-5). | `TrialBalanceRulesTest` |

- **آزمون‌ها:** `FamilyProjectRulesTest`، `TrialBalanceRulesTest` در برابر `family-trial-reference.json`؛ `FamilyTrialViewModelTest` (۵: زبانه‌ها/KPI/جزئیات، کلید قدیمی بی نوشتن، ستون‌ها/بازه‌ها/فیلترها، پنجره/ردیف باز/صورتحساب، ⚠ مبلغ نامعتبر)؛ `ReportsAdvancedViewModelTest` (ردیف‌های تازهٔ منو)؛ `FamilyTrialScreenshotTest` (هم‌نام ۱۶ مرجع + بی‌مرجع `reports-trial-statement-dark`، `reports-trial-invalid-dark`). `node --test tests/native-room-data-layer.test.cjs` پیش از هر push سبز.

#### مقایسهٔ تصویری 9-6 (۱۶ جفت، مرجع موبایل `docs/references/item9`)
- روش: artifact `native-screenshots` هر run، `side-by-side.py` و `text-delta.py` (جفت‌های متن/ظرف کنار گذاشته شدند) و نمونه‌برداری پیکسل.
- **اصلاح‌ها از مقایسه:** `3129876` (run 50522052731 روی `908b092`): دکمهٔ تقویم روی لبهٔ فیزیکی چپ، پهنای ستون‌های ۴ ستونه با مرز ۱px، پنجرهٔ سرفصل لبه‌به‌لبه، پانویس پنجره بی فاصله، علامت منفی خانواده سمت راست. `9729f7d`: ردیف زیرحساب باز مثل شبکهٔ مرورگر (`060-reports-and-motion.css`: `grid-template-columns: auto minmax(0,1fr) auto auto`، gap ستونی ۷٫۵، `padding-inline` ۱۱٫۲۵/۷٫۵) — نام ستون 1fr (۱۰۳٫۸) را پر می‌کند و «تفصیلی» دقیقاً جای وب است (پیش‌تر ~۵۰dp راست‌تر). `fd67eaf` (run 50523086721 روی `3129876`): پهنای ستون‌ها با همان سبک متن رسم‌شده سنجیده می‌شود (advance خطی `WebText.Motion`، `tracking` mono، وزن رسم‌شده؛ هر ستون ۴ ستونه ~۲dp تنگ بود)، جدول پنجره `table-layout: fixed` (ستون اول ۵۸٪/۳۸٪، `085-hesabno-trial-balance-layout.css`)، `padding-inline` ۷٫۵ خانه‌های عددی زیرحساب، ردیف «پایان زیرحساب‌ها» روشن ۲۳٫۵ با خط ۱px. `913420c` (run 50524352029 روی `fd67eaf`، پیکسل): خط‌های ردیف از روی ستون چسبان می‌گذرند (مرز `tr` جمع‌شده)، خط ستون‌ها با رنگ کامل، **بی سایهٔ ستون چسبان** (در جدول `border-collapse` سایهٔ خانه رسم نمی‌شود؛ عکس‌ها هیچ سایه‌ای ندارند)، ردیف‌های پنجره در روشن خانهٔ چسبان `rgb(230,237,241)` و مرز رنگ خط، نوار `border-r-4` زیرحساب به رنگ خط و نیمی بیرون جدول، وزن ۵۰۰ روشن فقط جایی که dump روشن دارد (کارت بالا و زیرعنوان پنجره؛ بقیه ۷۰۰/۹۰۰ مثل تیره). `d85c81a`: «ریال» نمودار خانواده/پروژه‌ها ۴٫۳۳ پایین‌تر از عدد مثل مرجع (جوهر ۳۹۲…۴۰۱ در برابر ۳۸۷…۳۹۴).
- **نتیجه (run 50525641745 روی `d85c81a`؛ بیشینهٔ |ΔCy| عمودی / |Δx| افقی، dp):**
  - `reports-{family,projects}-{dark,light}` و `-detail-*` (۸ نما، ۲۹…۴۵ متن): عمودی ≤ ۰٫۸، افقی ≤ ۱٫۲۵ (فقط رقم «۲»/«۱» تراشهٔ «N مورد دارای گردش» +۱٫۲)؛ «ریال» نمودار با جوهر: ≤ ۱ (بالا ۰ تیره، −۱ روشن).
  - `reports-trial-{dark,light}` و `reports-trial-period-*`: عمودی ≤ ۰٫۶، افقی ≤ ۰٫۴۵.
  - `reports-trial-4col-*`: عمودی ≤ ۰٫۶؛ افقی ≤ ۰٫۶ در دو ستون گردش (کامل در قاب)، ~−۱٫۱ در ستون سوم (نیمه‌دیدنی) و تا −۱٫۵ در ستون آخر (بیرون از قاب، اسکرول) — متن Native هر ستون ~۰٫۵ پهن‌تر از Chromium است و جمع می‌شود.
  - `reports-trial-group-dark`: عمودی ≤ ۰٫۹، افقی ≤ ۰٫۶۵؛ `-light`: عمودی ≤ ۱٫۱ (ردیف پس از «پایان زیرحساب‌ها»)، افقی ≤ ۰٫۶۵؛ «نان و لبنیات» راست ۳۴۳٫۰ (مرجع ۳۴۳٫۲)، «تفصیلی» +۰٫۳۵، مبلغ زیرحساب −۰٫۱.
- **تفاوت‌های عمدی:** B4/B9 (اعداد خانواده/پروژه‌ها و ردیف چک لغوشده)، B36/B37 (در نماهای مرجع اثری ندارند: داده بی زیرحساب شخص و «تمام اسناد»)، ⚠ مبلغ نامعتبر (در مرجع‌ها سند نامعتبر نیست)، سایهٔ ستون چسبان رسم نمی‌شود.
- **باقی‌مانده‌ها:** متن Native ~۰٫۵dp پهن‌تر از Chromium (۴ ستونه: جابه‌جایی انباشتهٔ ستون‌های اسکرولی تا ۱٫۵)؛ عدد نمودار خانواده ~۱dp پایین‌تر از جوهر مرجع (همان اختلاف `webLineBox` صفحه‌های پیشین)؛ مرز `tr` جمع‌شده در مرجع روی مرز دو ردیف (نیم px پایین‌تر) و در Native درون ردیف؛ نام زیرحساب در وب `white-space: normal` است و در Native یک سطری (نام بسیار بلند بریده می‌شود، نه شکسته)؛ پنجرهٔ ۴ ستونه و «ریز صورتحساب» مرجع تصویری ندارند (از منبع).

#### commitها و CI 9-6
- `908b092` (دامنه + رابط + آزمون‌ها + ۸ مرجع؛ run نهایی 9-5 در ممیزی) — run 50522052731: هر دو job ✅ سبز (artifact مقایسهٔ اول).
- `3129876` (اصلاح‌های تصویری اول) — run 50523086721: هر دو job ✅ سبز.
- `9729f7d` (شبکهٔ ردیف زیرحساب، ⚠ مبلغ نامعتبر + آزمون‌ها) — run 50523654952: هر دو job ✅ سبز.
- `fd67eaf` (پهنای ستون‌ها، جدول ثابت پنجره، padding زیرحساب، ردیف پایان روشن) — run 50524352029: هر دو job ✅ سبز.
- `913420c` (اصلاح‌های پیکسلی خط/سایه/رنگ/وزن) — run 50525468836: هر دو job ✅ سبز.
- `d85c81a` («ریال» نمودار خانواده) — run 50525641745: هر دو job ✅ سبز (artifact مقایسهٔ نهایی بالا).
- هیچ شکست گذرا یا push خالی در 9-6 نبود.
- commit مستندات 9-6 (این بخش، HANDOFF، PLAN §4/§13): head نهایی 9-6 `d84ded6`، run 50526629438 هر دو job سبز (ثبت ۲۰۲۶-۱۲-۱۹). **بند ۹ کامل.**
- **تصمیم مالک B31 (ادغام)، ۲۰۲۶-۱۲-۱۹ ساعت ۲۲:۴۶ +۰۳:۳۰:** پیشنهاد پذیرفته شد: اسناد مثبت نام‌دار ثبت‌شده مستقیم روی سرفصل (مثل «مصالح» زیر «لوازم التحریر»، «دارو پدر» زیر «پزشکی و دارو») در «مستقیم (X)» ادغام می‌مانند؛ رسیدهای منفی B29 با عنوان خود. **کار باقی:** به خواست مالک با حساب بعدی انجام شود: آزمون JVM این ادغام (اگر نیست) و ثبت نهایی؛ کد فعلی همین رفتار را دارد.
- **B31 نهایی (۲۰۲۶-۱۲-۱۹):** آزمون JVM `ExpenseIncomeRulesTest.b31NamedPositiveDirectDocumentsMergeIntoDirectAndNegativeRefundsKeepTheirTitle` افزوده شد: «مصالح» (سند 101) و «سند 16» در «مستقیم (لوازم التحریر)» ۴٬۸۰۰٬۰۰۰ با ۲ سند (WebView: دو ردیف با عنوان سند)، «برگشت وجه» −۲۰۰٬۰۰۰ با عنوان خود (B29)، «دارو پدر» (سند 104) و «سند 13» در «مستقیم (پزشکی و دارو)» ۲٬۸۰۰٬۰۰۰. کد تغییری نکرد. B31 بسته است.

## A-1 (هم‌ترازی `webLineBox`/`WebText.Motion`): «مدیریت چک‌ها»، «پیامبانک»، «دوره‌ای و میانبرهای سریع» — ✅ (۲۰۲۶-۱۲-۲۰)
تقسیم تأییدشدهٔ مالک (۲۰۲۶-۱۲-۱۹ ساعت ۲۳:۳۰ +۰۳:۳۰). مرجع: WebView موبایل (`isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳، تیره و روشن) با `tools/reference-capture` (صفحهٔ تازهٔ `screens/recurring.cjs` + `seeds/recurring.cjs` برای «دوره‌ای»/«میانبرها»؛ `cheques.cjs`/`payambank.cjs` از قبل). فقط Native؛ WebView، `main` و دادهٔ ذخیره‌شده دست نخورده‌اند؛ هیچ آزمونی حذف یا سست نشد (هیچ assertion اندازه‌ای در این سه آزمون تصویری عوض نشد).

**commitها و CI:**
- `09c46a3` چک‌ها: `LocalWebTextMetrics` روشن، `WrapText`/جست‌وجو با Motion + `webLineBox` — run 50534172098 هر دو job ✅.
- `a06f721` پیامبانک + دوره‌ای/میانبرها: `LocalWebTextMetrics` روشن روی هر دو صفحه؛ Motion + `webLineBox` در `T()`/`style()`/بنر، برچسب زبانه، `numberStyle`، جست‌وجو و متن حالت خالی — run 50534335738 هر دو job ✅.
- `23c3b65` پیامبانک/دوره‌ای/میانبرها (هندسه، پایین) + ابزار عکس‌برداری «دوره‌ای» — run 50535664630: APK ✅، job آزمون‌ها ✖ فقط با آزمون زمانی JS WebView «Back on the idle dashboard opens the exit prompt…» (timeout ۶۰ ثانیه؛ این commit هیچ JS/asset را عوض نکرد؛ run بعدی بی‌تغییر سبز شد).
- `ce0d7aa` چک‌ها (هندسه، پایین) — run 50535993701 هر دو job ✅.
- `90b8ef0` پیامبانک: پشتهٔ کسری کارت‌ها؛ چک‌ها: فاصلهٔ کسری کارت‌ها و tnum شناسهٔ صیاد — run 50536910347 هر دو job ✅ (artifact مقایسهٔ نهایی).
- `e61d6ac` commit مستندات A-1 (این بخش، HANDOFF، GUIDE §۷/§۸): head نهایی A-1 — run 50537899971 هر دو job ✅ (ثبت در آغاز A-2).

**اصلاح‌ها (عنصر به عنصر، با دلیل):**
- **حاشیه داخل/بیرون:** حاشیهٔ Compose داخل جعبه رسم می‌شود و حاشیهٔ CSS بیرون padding ⇒ padding = CSS + ۱dp: سربرگ پیامبانک ۱۶ (۶۷ مثل WebView، پیش‌تر ۶۵)، جعبهٔ زبانه‌ها ۶٫۶۲۵، کارت پیامک ۱۶، حالت خالی ۳۱، و `pb-3` سربرگ کارت با `border-b` ⇒ ۱۲٫۲۵. همین سه، زبانه‌ها/فیلترها را ~۳–۴dp بالاتر و هر کارت را ~۲dp کوتاه‌تر رسم می‌کردند.
- **`font-mono` = وزیرمتن + tnum** (قاعدهٔ عمومی ۵l-2): مبلغ (`tracking-tight`)، «مانده: …» و ساعت/تاریخ «امروز ۱۰:۲۵» پیامک، و «شناسه صیاد» چک؛ بی tnum مبلغ پیامک ~۲۰dp باریک‌تر بود.
- **گرد کردن px (۳x) اجزای پشت‌سرهم:** WebView جای کسری دارد و Compose هر padding/فاصله را جدا گرد می‌کرد ⇒ رانش تجمعی (پیامبانک ~۱dp، چک ~۰٫۷dp، میانبر ~۰٫۶dp در هر کارت). کارت‌های پیامک روی پشتهٔ کسری (`FracStack`، مثل `EiStack` گزارش‌ها) با ارتفاع CSS هر بخش (سربرگ ۸۷٫۲۵، متن خام = ۲۴٫۵ + سطرها × اندازه × ۱٫۶۲۵ [+ ۸٫۵ شکاف خط پایهٔ کادر کوچک‌شده]، پایین ۳۴٫۷۵)؛ اندازهٔ متن خام (اسکریپت 240) یک‌بار برای هر پیامک حساب می‌شود؛ کارت‌های چک با فاصلهٔ کسری (`CardStack`)، جدول اطلاعات چک با ارتفاع کل ۱۱۷٫۷۵ و «`mb-3` + خط + `pt-2`» یک جعبهٔ ۱۹٫۷۵؛ ستون پیکان میانبر ۴۲٫۸۷۵ و padding پایین ردیف ۱۲ (ردیف ۲۰۲px = ۶۷٫۳۳، WebView ۶۷٫۳۷۵).
- **اثرهای WebView بازتولیدشده (نه اشکال؛ همان اسکریپت روی اندروید اجرا می‌شود):** (۱) اسکریپت جا دادن (`data-hesabno-auto-fit`) «شناسه صیاد» چک و سطر مبلغ «دوره‌ای» را `inline-block` می‌کند؛ پس هر کدام روی یک سطر ۲۲٫۵ (۱۵px/۱٫۵ والد) با خط پایه می‌نشیند: بالای «شناسه صیاد» +۴ (۱۰px/۱۵) یا +۳٫۵ (۷px/۱۰٫۵) از پایان عنوان و ستون عنوان ۳۷٫۵؛ مبلغ «دوره‌ای» با علامت «−»/«+» +۴ و «ماهانه/هفتگی…» +۲۴٫۴ از بالای ستون، ولی با «⇄» انتقال +۰ و +۱۶٫۹ (پیش‌تر همه +۴ و +۲۰٫۹ ⇒ دوره‌ها ۳٫۳–۴٫۴dp بالا و انتقال‌ها ۳٫۸ پایین). (۲) ستون عنوان کارت چک در ردیف `flex items-start` وسط ردیف ۴۱٫۲۵ می‌نشیند جز کارت با بنر قفل («چک با حساب جایگزین») که بالای ردیف است (پیش‌تر ۱۳٫۶dp پایین). (۳) ردیف متادیتای 115 (`mt-1.5`) با حاشیهٔ بالای ۵٫۶۲۵ وسط‌چین می‌شود.

**مقایسهٔ تصویری نهایی** (`text-delta.py`، |ΔCy| مرکز متن، dp؛ artifact `native-screenshots` run 50536910347؛ تیره و روشن یکسان؛ «پیش» = `a06f721`):

| نما | جفت‌ها | پیش: بیشینه / میانگین | پس: بیشینه / میانگین |
|---|---|---|---|
| `cheques-dark`/`-light` | ۱۰۴ | ۱۵٫۷ / ۵٫۰۹ | **۱٫۳ / ۰٫۳۷** |
| `cheques-bounced-dark` (سه کارت مشترک بالا) | ۲۳ | ۱۳٫۶ / ۱٫۳۲ | **۱٫۲ / ۰٫۳۹** |
| `cheques-empty-light` | ۹ | ۰٫۴ / ۰٫۱۵ | ۰٫۴ / ۰٫۱۵ |
| `payambank-dark`/`-light` | ۵۳ | ۱۳٫۳ / ۷٫۲۳ | **۱٫۹ / ۰٫۶۶** |
| `payambank-empty-dark`/`-light` | ۱۲ | ۴٫۶ / ۳٫۴۳ | **۰٫۷ / ۰٫۳۲** |
| `recurring-dark`/`-light` | ۱۱۳ | ۴٫۴ / ۰٫۷۶ | **۱٫۳ / ۰٫۵۲** |
| `recurring-empty-*` | ۱۱ | ۰٫۵ / ۰٫۲۰ | ۰٫۵ / ۰٫۲۰ |
| `shortcuts-dark`/`-light` | ۱۶ | ۲٫۸ / ۰٫۸۵ | **۰٫۶ / ۰٫۲۷** |
| `shortcuts-empty-*` | ۷ | ۰٫۲ / ۰٫۰۷ | ۰٫۲ / ۰٫۰۷ |

پیش از A-1 (`27bc37a`): چک‌ها ۵۱٫۵ / ۲۱٫۰، پیامبانک ۱۳٫۰ / ۶٫۹، دوره‌ای ۱۷٫۸ / ۵٫۴۸.

**تفاوت‌های عمدی و یادداشت مقایسه:**
- پیامبانک: فقط «ریال» و «مانده: …» ۱۰px کنار مبلغ ۱٫۷–۱٫۹dp؛ Native آن‌ها را مثل WebView روی خط پایهٔ مبلغ می‌گذارد (جوهر گلیف‌ها: فاصلهٔ پایین «ریال» تا پایین مبلغ در مرجع ۳٫۰ و در Native ۲٫۷) و اختلاف از جعبهٔ inline بلینک در برابر جعبهٔ Text است؛ جابه‌جا کردنشان خط پایه را می‌شکست. بقیهٔ جفت‌ها ≤ ۱٫۲.
- چک‌ها: جفت «خوابیده در بانک» (۱۷۲٫۸) جفت‌سازی اشتباه است (در مرجع فقط نشان متادیتا متن جدا دارد؛ نشان Native ۰٫۱dp) و در آمار بالا نیست. نمای «برگشتی» Native طبق تصمیم مالک ۱ (قاعدهٔ `Cs`) دو کارت بیشتر دارد («چک قدیمی برگشتی»، «چک مسترد شده»)؛ کارت‌های پس از آن با جابه‌جایی ثابت ۵۳۴٫۸–۵۳۵٫۱dp با مرجع منطبق‌اند (±۰٫۳). حساب منطبق «ملت جاری» پیامبانک (تصمیم ۱۰) و «هزینه‌ها (۶)» دوره‌ای (اصلاح ۴ بند ۳) همان تفاوت‌های عمدی قبلی‌اند.
- نقطهٔ `animate-ping` نشان «پیامک آماده ثبت» مثل قبل رسم نمی‌شود؛ متن خام کوچک‌شدهٔ کارت دوم در Native کمی زودتر بریده می‌شود (افقی).
- **نشان ⚠ «مبلغ نامعتبر» (پرسش ۶) در این سه صفحه اضافه نشد** (دامنهٔ این سه صفحه پرچم مبلغ نامعتبر ندارد). **تصمیم مالک ۲۰۲۶-۱۲-۲۰:** این نشان برش جدای خودش است، پس از A-3 (نه در A-2/A-3).
- اشکال تازهٔ WebView پیدا نشد (شمارهٔ بعدی همچنان B38).

## A-2 (هم‌ترازی `webLineBox`/`WebText.Motion`): «پروژه‌ها/اعضا»، انتخابگر حساب، انتخابگر تاریخ، «بیشتر» — ✅ (۲۰۲۶-۱۲-۲۰)
تقسیم تأییدشدهٔ مالک (۲۰۲۶-۱۲-۱۹ ساعت ۲۳:۳۰ +۰۳:۳۰)، همان روش A-1. مرجع: WebView موبایل (`isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳، تیره و روشن) با `tools/reference-capture`؛ چهار صفحهٔ عکس‌برداری تازه (هیچ‌کدام پیش‌تر نبود): `screens/more.cjs` (`more`)، `screens/projects.cjs` + `seeds/projects.cjs` (`projectfamily-{projects,members}[-empty]`، fixture ساختگی `projects/projects-family-reference.json`، سناریوهای `seed`/`empty`)، `screens/picker.cjs` (`add-picker`: سرفصل‌های پیش‌فرض اولین اجرا، «میوه و سبزیجات» با لمس سنجاق و انتخاب، سپس باز کردن دوبارهٔ «پرداخت به:») و `screens/datepicker.cjs` (`date-picker`: تیره ۱۸ آذر ۱۴۰۵ = امروز؛ روشن زیر سال مالی فعال ساختگی تا ۱۴۰۵/۰۹/۱۰). نام‌ها همان PNGهای آزمون‌های Native. فقط Native؛ WebView، `main` و دادهٔ ذخیره‌شده دست نخوردند؛ هیچ آزمونی حذف یا سست نشد.

**commitها و CI:**
- `fbc8a46` چهار صفحه: `LocalWebTextMetrics` (Motion + `webLineBox`)، برگهٔ انتخابگر خودش RTL و fontScale ۱ می‌دهد، padding جعبهٔ سنجاق‌شده‌ها = CSS + ۱، پایین سرگروه باز ۱۱٫۲۵، tnum روی `font-mono` (شمارنده‌ها، «تفصیلی N»، روزها و سال تقویم، نسخهٔ «بیشتر»)؛ ابزار عکس‌برداری — run 50578485080 هر دو job ✅.
- `01899f7` «بیشتر»/انتخابگر: ارتفاع صریح CSS ردیف‌ها (رانش گرد کردن px) و ستون نام سرگروه بالای جعبهٔ تصویر — run 50579321168 هر دو job ✅.
- `9bc622f` انتخابگر: «تفصیلی N» روی سطر ۲۲٫۵ دکمهٔ سرگروه — run 50580088596 هر دو job ✅ (artifact مقایسهٔ نهایی).
- commit مستندات A-2 (این بخش، HANDOFF، GUIDE §۷/§۸): head نهایی A-2؛ run آن پایین ثبت می‌شود.

**اصلاح‌ها (عنصر به عنصر، با دلیل):**
- **انتخابگر حساب — جهت:** `AccountPickerSheet` RTL را از میزبان (`AddTransactionScreen`) می‌گرفت؛ آزمون تصویری که برگه را تنها رندر می‌کند آن را چپ‌به‌راست می‌کشید (زبانه‌ها، سنجاق و ردیف‌ها آینه‌ای؛ لبه‌ها تا ۴۳۰dp دور). اکنون برگه مثل `JalaliDatePickerSheet` خودش `LayoutDirection.Rtl` و `fontScale = 1` را می‌دهد؛ در اپ رفتار عوض نشد.
- **`webLineBox`/Motion (`LocalWebTextMetrics`):** «بیشتر» (عنوان ۱۸٫۷۵/۲۶٫۲۵ با ارتفاع طبیعی ۲۹٫۳ همه‌چیز را ~۳dp پایین می‌برد؛ ستون نام/زیرنویس پروفایل؛ نوار پایین مشترک؛ سطر نسخه)، انتخابگر حساب، انتخابگر تاریخ (همهٔ متن‌ها در جعبهٔ ثابت وسط‌چین؛ فقط Motion و tnum اثر دارند) و `T()` «پروژه‌ها/اعضا» (ستون نام/توضیح/نشان ۱٫۷۵dp کوتاه‌تر و وسط ردیف).
- **حاشیه داخل/بیرون (درس ۱):** جعبهٔ «سنجاق‌شده‌ها» `p-2` + حاشیه ⇒ ۸٫۵ (پیش‌تر ۷٫۵). ردیف سرگروه: بالا ۱۲٫۲۵ (حاشیهٔ کارت + `p-3`)، پایین سرگروه باز ۱۱٫۲۵ (به ناحیهٔ زیرمجموعه می‌رسد، بی حاشیه) ⇒ ۶۱/۶۲.
- **`font-mono` = tnum (درس ۲):** «۹۲ سرفصل/حساب»، «۱ / ۱۵»، «تفصیلی N»، روزهای ماه و تراشهٔ سال تقویم (پهنای «۱۰» ۸٫۳ ⇒ ۱۵٫۳ مثل مرجع ۱۶)، ارقام نسخهٔ «بیشتر». دکمه‌های فهرست سال‌ها `font-mono` ندارند (منبع `Nk`) و بی tnum ماندند.
- **رانش گرد کردن px (درس ۳):** ردیف‌های «بیشتر» با padding عمودی ۱۴٫۱۲۵ (۴۲٫۳۷۵px) در ۳x ۶۶٫۷۵ می‌شدند و فهرست ~۰٫۳۳dp در هر ردیف بالا می‌رفت (تا ۳٫۸dp)؛ اکنون ارتفاع صریح ۶۷ (شکلک ۷۵٫۲۵). انتخابگر: بالای فهرست = جمع CSS (۵۹٫۵ + فیلترها + ۲۸٫۸ = ۱۷۴٫۹؛ نوار شمارنده باقی را می‌گیرد)، جعبهٔ سنجاق ۷۴٫۱۲۵، ردیف زیرمجموعه ۴۵ (انتخاب‌شده ۴۷) — پیش‌تر هر زیرمجموعه ~۰٫۲۵dp می‌افزود.
- **اثرهای WebView بازتولیدشده (درس ۴، نه اشکال):** دکمهٔ `grow` سرگروه انتخابگر متن را بالای جعبهٔ تصویر ۳۷٫۵ می‌گذارد (نه وسط؛ پیش‌تر ۲٫۸dp پایین) و اسکریپت 182 «تفصیلی N» را `inline-block` می‌کند، پس روی سطر ۲۲٫۵ دکمه (۱۵px/۱٫۵) با خط پایه می‌نشیند: بالایش ۴٫۰ زیر نام، نه `mt-0.5` ۱٫۸۷۵ (اندازه‌گیری `getBoundingClientRect` مرجع).
- **آزمون:** `JalaliDatePickerSheetScreenshotTest.lightThemeMatchesTheWebViewReference` اکنون `value = 1405/09/10` می‌دهد (تاریخ فرم زیر سال مالی تا ۱۰ آذر همان حد است، مثل مرجع)؛ هیچ assertion عوض نشد.

**مقایسهٔ تصویری نهایی** (`text-delta.py --maxy=870`، |ΔCy| مرکز متن، dp؛ artifact `native-screenshots` run 50580088596؛ «پیش» = run 50537899971 روی `e61d6ac`؛ تیره و روشن یکسان):

| نما | جفت‌ها | پیش: بیشینه / میانگین | پس: بیشینه / میانگین |
|---|---|---|---|
| `more-dark`/`-light` | ۳۱ | ۵٫۳ / ۳٫۴۸ | **۰٫۴ / ۰٫۲۳** |
| `add-picker-dark`/`-light` | ۳۲ | ۶٫۷ / ۲٫۴۰ (و افقی آینه‌ای) | **۰٫۶ / ۰٫۲۸** |
| `date-picker-dark`/`-light` | ۴۲ | ۰٫۹ / ۰٫۴۶ | ۰٫۹ / ۰٫۴۶ (افقی: ارقام tnum مثل مرجع) |
| `projectfamily-projects-*` (بی ردیف Home Office) | ۳۹ | ۰٫۸ / ۰٫۲۶ | **۰٫۳ / ۰٫۱۹** |
| `projectfamily-members-*` | ۳۲ | ۰٫۸ / ۰٫۲۶ | **۰٫۳ / ۰٫۱۷** |
| `projectfamily-*-empty-*` | ۸ | ۰٫۶ / ۰٫۱۳ | **۰٫۲ / ۰٫۰۹** |

**تفاوت‌های عمدی و یادداشت مقایسه:**
- پروژه‌ها: اصلاح ۵ بند ۴ (WebView نام بلند را بیرون پنل می‌برد و ستون «ویرایش/حذف» همهٔ ردیف‌ها بیرون می‌افتد؛ Native ellipsis)، اصلاح ۳ (قاعدهٔ `same` ⇒ «Home Office» در Native «استفاده‌شده در سند» است و نام/توضیحش ۱۱٫۷dp بالاتر با یک سطر نشان بیشتر؛ جفت ۱۹۸dp نشان همین ردیف با نشان «شرکت آریا» جفت‌سازی اشتباه است)، شمار «۸ مورد» با ارقام فارسی («8 مورد» در WebView) و «حذف» غیرفعال کم‌رنگ در روشن (اصلاح ۶).
- انتخابگر حساب: سرگروه ساختگی «سرفصل بی‌زیرمجموعه» آزمون Native در سرفصل‌های پیش‌فرض نیست؛ جفت‌ها تا «البسه و پوشاک» است. «۹۲ سرفصل/حساب» و «جستجو» در مرجع متن جدا ندارند (span ارقام / placeholder). جعبهٔ تصویر سرگروه در روشن Native کمی روشن‌تر از مرجع دیده می‌شود (رنگ `#E2E8F0` از ۵ه-۳د؛ این برش فقط هندسه بود).
- انتخابگر تاریخ: سربرگ و روزهای هفته ثابت ‎−۰٫۷dp (برگه از پایین چیده می‌شود؛ ≤ ۰٫۹)؛ پردهٔ آزمون Native زمینهٔ ساده است (مرجع فرم را زیر پرده دارد).
- نشان ⚠ «مبلغ نامعتبر» در A-2 اضافه نشد — **تصمیم مالک ۲۰۲۶-۱۲-۲۰:** برش جدای خودش پس از A-3.
- اشکال تازهٔ WebView پیدا نشد (شمارهٔ بعدی همچنان B38).

## A-3 (هم‌ترازی `webLineBox`/`WebText.Motion`): «وام‌ها و تسهیلات/خرید و اقساط»، «بودجه‌بندی هوشمند»، «تنظیمات پایه» + رنگ جعبهٔ تصویر انتخابگر حساب + خانهٔ دوم «مبلغ کل سهم» (پرسش ۱۴) — ✅ (۲۰۲۶-۱۲-۲۰)
تقسیم تأییدشدهٔ مالک (۲۰۲۶-۱۲-۱۹ ساعت ۲۳:۳۰ +۰۳:۳۰)، همان روش A-1/A-2. commit مستندات A-2 (`94e2710`): run 50581339383 هر دو job ✅. مرجع: WebView موبایل (`isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳، تیره و روشن) با `tools/reference-capture`؛ دو صفحهٔ عکس‌برداری تازه از fixtureهای ساختگی commit‌شده: `screens/loans.cjs` + `seeds/loans.cjs` (`loans`، `purchases`، `loan-schedule`؛ `loans/loans-reference.json`، امروز ۱۴۰۵/۰۹/۱۹) و `screens/budgets.cjs` + `seeds/budgets.cjs` (`budget`، `budget-empty`؛ `budgets/budgets-reference.json`، ۱۴۰۵/۰۹/۲۰)؛ `settings.cjs` از پیش. `compare/text-delta.py` گزینهٔ تازهٔ `--loose` دارد: متن Native بی‌جفت دقیق با متن بی‌رقم/جداکننده/فاصله جفت می‌شود (dump مرجع فقط متن خود عنصر را دارد و ارقام `font-mono` در فرزند جدا هستند). فقط Native؛ WebView، `main` و دادهٔ ذخیره‌شده دست نخوردند؛ هیچ آزمونی حذف یا سست نشد.

**commitها و CI:**
- `8bc4ac2` (۰) انتخابگر حساب: رنگ جعبهٔ تصویر سرگروه با پیکسل مرجع سنجیده شد (پایین) — بی تغییر رنگ؛ دو قفل پیکسل در `AccountPickerScreenshotTest`.
- `d290b99` پرسش ۱۴: خانهٔ دوم کارت قرعه‌کشی «مبلغ کل سهم:» (پایین).
- `4221229` وام‌ها/بودجه/تنظیمات: `LocalWebTextMetrics`، tnum روی `font-mono`، خانه‌های جدول ۲×۲ وام با جعبهٔ سطر CSS، `border-t` + `pt-1` = ۳٫۷۵، ستون‌های ۳۳٫۵ زمان‌بندی؛ ابزار عکس‌برداری — run 50586108150 هر دو job ✅ (روی head؛ دو commit قبلی با همین push).
- `d176541` وام‌ها: پشتهٔ کسری (`FracColumn`) صفحه/کارت/زمان‌بندی، جدول ۹۲٫۴ با سطرهای کسری، ستون متن ردیف قسط ۵۰٫۳۷۵ — run 50586993747 هر دو job ✅.
- `a393af8` زمان‌بندی: ردیف سررسیدگذشته (B38) — run 50587648606 هر دو job ✅.
- `71fe27c` و `81d4db5` زمان‌بندی: ستون «● پرداخت در» به پهنای برچسب خودش و تاریخ پرداخت با «…» داخل آن (`LabelColumn`؛ پیش‌تر نیمی از ردیف و برچسب بریده) — runهای 50588261605 و 50588298834 (head کد؛ artifact مقایسهٔ نهایی).
- commit مستندات A-3 (این بخش، HANDOFF، GUIDE §۷/§۸): head نهایی A-3؛ run آن در آغاز کار بعدی ثبت می‌شود.

**(۰) رنگ جعبهٔ تصویر سرگروه انتخابگر حساب (پیگیری A-2، روشن):** پیکسل‌های مرجع تازه (`add-picker-light`، ۱x) و Native (artifact run 50581339383، ۳x) در داخل جعبه، بیرون شکلک، شمرده شد: مرجع جعبه `rgb(226,232,240)` = `#E2E8F0` روی سربرگ `rgb(225,232,237)` = `#E1E8ED` (computed style همان: `bg=rgb(226,232,240)` برای `bg-stone-700/60` در تم روشن)، و Native دقیقاً همان دو رنگ (`AccountPickerPalette.Light.PictureBox`/`Card`). در هر سه سرگروه (اغذیه باز، مسکن و البسه بسته) برابر است؛ تیره: مرجع `rgb(55,54,55)` و Native `rgb(56,55,55)` (توکن `0x9944403B` = همان `oklab(0.374 … / 0.6)`؛ ۱ واحد گرد کردن ترکیب آلفا). پس **هیچ توکنی عوض نشد** (تغییر آن را از مرجع دور می‌کرد)؛ «کمی روشن‌تر» A-2 از مقایسهٔ چشمی بود، نه پیکسل. برای اینکه این رنگ دیگر جابه‌جا نشود سه `assertPixel` افزوده شد (روشن: جعبه `#E2E8F0` در (۲۹۵،۳۰۰) و سربرگ `#E1E8ED` در (۲۸۵،۳۰۰)؛ تیره: `#373637`).

**(۴) پرسش ۱۴ (تصمیم مالک ۲۰۲۶-۱۲-۱۵، اجرا شد):** در کارت قرعه‌کشی بی‌پیش‌پرداخت، خانهٔ دوم جدول که از اصلاح ۳ (۵j) همان «مانده اقساط» را تکرار می‌کرد اکنون «مبلغ کل سهم:» است با مبلغ ثابت تقسیط‌شدهٔ WebView (`ft` = `totalRepaymentAmount || amount − downPaymentAmount`، همان مقداری که WebView در این خانه با عنوان «مانده تقسیط‌شده:» نشان می‌دهد)؛ فقط‌خواندنی، با پرداخت سهم یا دریافت وجه عوض نمی‌شود، و «مبلغ کل سهم − اقساط پرداخت‌شده = مانده اقساط». داده: «صندوق فامیلی» ۶۰٬۰۰۰٬۰۰۰ (پیش‌تر ۴۰٬۰۰۰٬۰۰۰) و «قرعه‌کشی همکاران» ۱۰٬۰۰۰٬۰۰۰ (پیش‌تر ۲٬۰۰۰٬۰۰۰)؛ مانده‌ها (۴۰ و ۲ میلیون) در «مانده اقساط». سبک همان خانهٔ اول (برچسب خاکستری ۱۰px، مبلغ پررنگ `font-mono`). وام، خرید و قرعه‌کشی با پیش‌پرداخت خانهٔ خود را نگه می‌دارند. کد `LoanPageRules.LOTTERY_TOTAL_SHARE_LABEL`. آزمون‌ها: تازه `LoanPageRulesTest.q14LotteryCardSecondCellIsTotalShareAmount`؛ assertionهای `fix3LotteryRemainingIsAmountStillOwed`، شبکهٔ مرجع `everyViewMatchesWebViewReference` (اکنون مقدار = مرجع و فقط عنوان متفاوت) و `LoansViewModelTest` با توضیح به‌روز شد (مانده همچنان assert می‌شود)؛ `LoansScreenScreenshotTest.purchasesDarkShowsLotteryAndSeller` وجود «مبلغ کل سهم:» را می‌سنجد.

**اصلاح‌ها (عنصر به عنصر، با دلیل):**
- **`webLineBox`/Motion (`LocalWebTextMetrics`)** روی هر سه صفحه (تنظیمات پیش‌تر فقط Motion داشت: عنوان ۱۳٫۱۲۵/۱۸٫۷۵ و زیرنویس ۱۱/۱۶٫۵ هر کدام ~۰٫۶–۰٫۹dp دور بودند). `WrapText` و متن تاریخ کارت وام هم Motion + `webLineBox` گرفتند.
- **`font-mono` = tnum (درس ۲):** وام‌ها: مبلغ‌های خلاصه و جدول ۲×۲، کارمزد، درصدها، «N از M»، «(N)» زبانه‌ها/تراشه‌ها، تاریخ و شمار اقساط، تاریخ‌ها و مبلغ ردیف قسط (پیش‌تر «۱۰۰،۰۰۰،۰۰۰ ریال» ۷۱ به‌جای ۹۶٫۵dp و تاریخ کارت خرید یک‌سطری به‌جای دوسطری مرجع). بودجه: کاوش dump نشان داد **همهٔ** ارقام صفحه `font-mono` هستند ⇒ `LocalWebTabularDigits` صفحه‌ای (و tnum روی دو Text خام).
- **جدول ۲×۲ وام:** خانه‌ها متن را با ارتفاع طبیعی از بالای جعبه می‌کشیدند (~۳٫۵dp پایین)؛ اکنون جعبهٔ سطر CSS (۱۳٫۳۳ + ۱٫۸۷۵ + ۱۵) و کل جدول ۹۲٫۴ با سطرهای کسری (۱۲٫۲۵ و ۴۹٫۹۵) — پیش‌تر ۹۳٫۰ به‌خاطر گرد کردن ۷٫۵/۳۰٫۲/۱۲٫۲۵.
- **`border-t` + `pt-1`** پایین کارت: خط جدا رسم می‌شود، پس ۳٫۷۵ نه ۴٫۷۵ (درس ۱ فقط برای حاشیهٔ خود جعبه است).
- **رانش px (درس ۳):** `FracColumn` (پشتهٔ کسری با `layoutId(Css)`) برای صفحه، هر کارت و فهرست زمان‌بندی؛ پیش‌تر هر کارت ~۱dp می‌افزود (۰٫۴ ← ۱٫۳ تا کارت دوم).
- **ردیف قسط (زمان‌بندی):** WebView «سررسید:» و «● پرداخت در» را دو سطر ۱۶٫۵ می‌کشد و تاریخ `inline-block` اسکریپت auto-fit (۷px/۱۰٫۵) بالای سطر دوم می‌نشیند ⇒ جعبهٔ ۳۳٫۵ (درس ۴)؛ ستون متن ۱۵ + ۱٫۸۷۵ + ۳۳٫۵ = ۵۰٫۳۷۵ و ردیف ۸۲٫۴ (پیش‌تر ۸۲٫۶۷ و تاریخ‌ها ۴dp پایین).

**اشکال WebView فقط در Native اصلاح شد:**
| # | WebView | چرا اشکال است | Native |
|---|---|---|---|
| B38 | ردیف قسط زمان‌بندی وام/خرید: گروه مبلغ + دکمه `shrink-0` است و ستون متن ۱۳۸dp (ردیف سررسیدگذشته ۱۰۶٫۸) می‌ماند؛ آیکون تقویم تا ۶٫۴dp فشرده می‌شود، تاریخ‌های ۷px از جعبهٔ ۵۴/۵۷dp بیرون می‌زنند و روی هم می‌افتند («۱ اردیبهشت ۱۴۰۵ ۸، …»)، و در ردیف سررسیدگذشته دکمهٔ «پرداخت» تا x=۸٫۷ از کارت بیرون می‌زند و نام/«قسط N از M»/«● سررسید گذشته» واژه‌به‌واژه می‌شکنند. | متن ناخوانا و روی‌هم، دکمه بیرون کارت (فقط چیدمان؛ داده درست است). | آیکون ۱۲dp؛ ستون «● پرداخت در» به پهنای برچسبش و ستون سررسید باقی جا، تاریخ بلند هر ستون با «…»؛ دکمه داخل کارت؛ در ردیف سررسیدگذشته «قسط N از M» و «● سررسید گذشته» اگر جا نشوند به سطر بعد می‌روند (`FlowRow`). هندسهٔ عمودی ردیف‌های پرداخت‌شده/در انتظار مثل مرجع. آزمون: `LoansScreenScreenshotTest.loanScheduleDarkShowsBannerChipsAndRows` (`loan-schedule-*.png`). |

**مقایسهٔ تصویری نهایی** (`text-delta.py --maxy=870 --loose`، |ΔCy| مرکز متن، dp؛ «پیش» = artifact run 50581339383 روی `94e2710`، «پس» = artifact run 50588298834 روی `81d4db5`؛ تیره و روشن یکسان):

| نما | جفت‌ها | پیش: بیشینه / میانگین | پس: بیشینه / میانگین |
|---|---|---|---|
| `loans-dark`/`-light` | ۳۶ | ۶٫۹ / ۲٫۰۱ | **۰٫۳ / ۰٫۱۳** |
| `purchases-dark`/`-light` | ۳۸ | ۱۳٫۸ / ۵٫۵۴ | **۰٫۳ / ۰٫۱۲** |
| `loan-schedule-*` (تا ۷۸۰dp، ردیف‌های پرداخت‌شده) | ۴۰ | ۷٫۸ / ۲٫۲۷ | **۰٫۷ / ۰٫۲۴** |
| `budget-dark`/`-light` | ۳۷ | ۱٫۵ / ۰٫۳۳ | **۰٫۴ / ۰٫۱۵** |
| `budget-empty-*` | ۲۰ | ۱٫۴ / ۰٫۲۳ | **۰٫۴ / ۰٫۰۹** |
| `settings-*` / `settings-values-*` | ۹ / ۱۰ | ۰٫۹ / ۰٫۵۱ | **۰٫۶ / ۰٫۳۲** |
| `add-picker-*` (بی تغییر هندسه) | ۳۳ | ۰٫۹ / ۰٫۳۰ | ۰٫۹ / ۰٫۳۰ |

**تفاوت‌های عمدی و یادداشت مقایسه:**
- جفت‌های ۴۶dp بودجه («ریال»/«۰ ریال») و جفت‌های «سررسید:»/«● پرداخت در» زمان‌بندی (جعبهٔ دوسطری span مرجع در برابر سطر اول Native) خطای جفت‌سازی `--loose` هستند و در جدول نیامده‌اند؛ بالای این متن‌ها با مرجع برابر است (۳۵۶٫۳۳ در برابر ۳۵۶٫۴).
- افقی: پهنای جعبهٔ زبانه/تراشه در مرجع کل دکمه است و در Native فقط متن (مرکزها برابر)؛ تراشه‌های وضعیت زمان‌بندی مثل مرجع از راست آغاز و اسکرول می‌شوند.
- ردیف سررسیدگذشتهٔ زمان‌بندی (B38) عمداً مثل مرجع نیست. «۷ مورد» بودجه (کارت هفتم، گذر ناسازگاری‌ها ۵k) و «جداسازی ارقام» تنظیمات (تصمیم ۳) همان تفاوت‌های عمدی قبلی‌اند. کارت قرعه‌کشی: عنوان «مبلغ کل سهم:» به‌جای «مانده تقسیط‌شده:» مرجع (پرسش ۱۴).
- **تصمیم مالک ۲۰۲۶-۱۲-۲۰ ساعت ۰۸:۴۹ (جایگزین تصمیم پیشین همان روز):** برش جدای نشان ⚠ «مبلغ نامعتبر» (پرسش ۶) **لغو شد**: ورود داده در Native نمی‌تواند مبلغ غیرعددی بسازد (Room مبلغ را `Long?` نگه می‌دارد) و مبلغ نامعتبر فقط از دادهٔ قدیمی WebView یا پشتیبان‌ها می‌آید. به‌جای آن در مهاجرت فاز D یک فهرست یک‌بارهٔ رکوردهای دارای مبلغ نامعتبر برای اصلاح مالک تولید می‌شود. نشان‌های موجود در صفحه‌های گزارش (بند ۹) همان‌طور می‌مانند (چیزی حذف نمی‌شود).
- اشکال تازهٔ WebView: B38 (بالا)؛ شمارهٔ بعدی B39.

## A-4 (هم‌ترازی `webLineBox`/`WebText.Motion`): «سال مالی و دوره‌ها»، «مدیریت دسترسی‌ها»، «فایل‌های خروجی»، «پشتیبان‌گیری و بازیابی»، «پروفایل» — ✅ (۲۰۲۶-۱۲-۲۰)
همان روش A-1…A-3. commit مستندات A-3 (`0ec351f`): run 50589155206 هر دو job ✅. **دامنه:** جست‌وجوی `LocalWebTextMetrics provides` پوشه‌های `backup`، `exported`، `fiscal`، `profile`، `permissions`، `nativemigration` را بی آن نشان داد؛ ولی پنج پوشهٔ اول از بند ۵–۸ با مرجع موبایل ساخته شده‌اند و متنشان از پیش با `FT`/`fiscalStyle`/`T()` محلی Motion + `webLineBox` دارد (پرچم صفحه‌ای لازم ندارند). «پروژه‌ها/اعضا» و «تنظیمات» در A-2/A-3 با `T()` محلی (Motion + `webLineBox`)، «بودجه» و «وام‌ها» در A-3 با `LocalWebTextMetrics`؛ برگه‌های درون صفحه (`ReportDrillDownScreen`، `ReportRangePickerSheet`، `AdvancedReportsMenu`، صفحه‌کلید مبلغ، انتخابگرها) زیر ریشهٔ صفحهٔ میزبان با پرچم روشن رسم می‌شوند. **`nativemigration`** (صفحهٔ مهاجرت پیش‌نمایش debug) همتای WebView ندارد ⇒ بیرون از دامنه. پس این برش، هم‌ترازی را با سنجش تازهٔ همهٔ نماهای این پنج صفحه با مرجع موبایل (`isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳، تیره و روشن؛ `screens/backup.cjs`، `fiscal.cjs`، `profile.cjs`، `settings.cjs` — همه از پیش، fixture ساختگی) و اصلاح رانش گرد کردن px (درس ۳) تمام کرد. فقط Native؛ WebView، `main` و دادهٔ ذخیره‌شده دست نخوردند؛ هیچ آزمونی حذف یا سست نشد.

**commitها و CI:**
- `14232c1` ابزار مشترک `ui/components/WebFracColumn.kt` (`WebFracColumn`، `Modifier.cssHeight`، `Modifier.cssLines`، `CssGap`) و پشتهٔ کسری سال مالی (فهرست، جزئیات، تراز آزمایشی، تراز اختتامیه، آرشیو)، دسترسی‌ها و خروجی‌ها؛ آزمون عکس دسترسی‌ها اکنون برای همهٔ نماها `bounds.txt` می‌نویسد و نمای تازهٔ `permissions-bottom-{dark,light}` (فهرست تا پایین، مثل مرجع) دارد — run 50597938305 هر دو job ✅.
- `346f6fd` خروجی‌ها: کنترل‌ها (زبانه‌ها ۳۵٫۷۵، جست‌وجو ۲۹٫۲۵) روی پشتهٔ کسری — run 50598726886 هر دو job ✅ (artifact مقایسهٔ نهایی).
- commit مستندات A-4 (این بخش، HANDOFF، GUIDE §۷/§۸): head نهایی A-4؛ run آن در آغاز کار بعدی ثبت می‌شود.

**اصلاح‌ها (عنصر به عنصر، با دلیل):**
- **`WebFracColumn` (درس ۳ برای همهٔ صفحه‌ها):** همان `FracColumn` وام‌ها/`CardStack` چک‌ها به‌صورت مشترک: جای هر فرزند جمع ارتفاع‌های CSS قبلی است و فقط هنگام گذاشتن گرد می‌شود؛ `cssHeight(h)` ارتفاع ثابت، `cssLines(line, gap)` برای متن/flex-wrap چندسطری (n از ارتفاع اندازه‌گیری‌شده) و بی‌نشان = ارتفاع اندازه‌گیری‌شده.
- **سال مالی — فهرست:** کارت ۱۷۴٫۲۵ (سطر عنوان ۱۵ + ۱٫۸۷۵ + ۲۶٫۲۵ = ۴۳٫۱۲۵، نه ۴۳٫۱) و `space-y-3`؛ پیش‌تر گام کارت ۱۸۶ به‌جای ۱۸۵٫۵ بود (کارت پنجم ۲dp پایین و نمای پایین با ۲٫۷dp جابه‌جایی چون کل صفحه ۲٫۵dp بلندتر بود). سربرگ ۶۲٫۵ و جعبهٔ راهنما ۴۲٫۳۷۵.
- **سال مالی — پنجره‌ها:** قاب لایه (سربرگ ۵۷٫۵ + خط + نوار ابزار ۱۰۴٫۵ تراز آزمایشی / ۵۵٫۵ آرشیو) روی یک پشته؛ ردیف‌های تراز/آرشیو با ارتفاع CSS (۱۸٫۷۵ + نام ۱۵ یا ۱۸ با لوگوی بانک + زیرسطر ۱٫۸۷۵ + ۱۳٫۳۳، کمینه ستون مبلغ ۲۸٫۳۳) و خط ۱؛ ردیف‌های تراز اختتامیه ۳۰ + خط (پیش‌تر ۳۱٫۳۳ با `py-2` ۲۲٫۵px)؛ جعبهٔ شماره‌های سند ۸۴٫۵؛ جزئیات دوره: جعبه‌های آمار ۶۷٫۲۵ و خالص ۶۳٫۵ (باز) / ۶۷٫۲۵ (بسته). زیرسطر خالی گروه دیگر جای خالی نمی‌گیرد (همهٔ ردیف‌های فعلی برچسب دارند؛ تغییری در نما نیست).
- **دسترسی‌ها:** کارت روی پشته (۱۲٫۲۵ + سطر سربرگ [نشان‌ها `cssLines(15.5, 5.625)` + ۱٫۸۷۵ + زیرنویس `cssLines(13.125)`] + ۷٫۵ + خط + ۷٫۵ + ۱۵٫۷۵ + ۱۲٫۲۵) و `space-y-2.5`؛ بالای ثابت (سربرگ ۴۹٫۷۵ + ۱۵ + کارت وضعیت + ۱۵). پیش‌تر هر کارت ~۰٫۷۵dp بلندتر بود (کارت هفتم ۵٫۴dp پایین).
- **خروجی‌ها:** سربرگ `py-3 border-b` محتوا را وسط ۵۶٫۲۵ بالای خط می‌گذارد (پیش‌تر وسط کل ۵۷٫۳ ⇒ ۰٫۵dp پایین)؛ کنترل‌ها و کارت‌های فایل ۱۴۵٫۸۷۵ (۱۴٫۱۲۵ + ۶۷٫۸۷۵ + ۱۱٫۲۵ + ۳۸٫۵ + ۱۴٫۱۲۵) روی پشته (پیش‌تر گام ۱۵۵ به‌جای ۱۵۵٫۲۵).
- **پشتیبان‌گیری و پروفایل:** سنجش تازه ≤ ۰٫۹dp (پشتیبان‌گیری) و ≤ ۱٫۰dp (پروفایل؛ جز نیم‌بریدهٔ بالای `profile-avatar-bottom` ۱٫۷ مثل بند ۸) ⇒ **تغییری لازم نشد**.

**مقایسهٔ تصویری** (`text-delta.py --maxy=870`، |ΔCy| مرکز متن، dp؛ «پیش» = artifact run 50589155206 روی `0ec351f`، «پس» = artifact run 50598726886 روی `346f6fd`؛ تیره و روشن یکسان؛ جفت‌های |ΔCy| > ۴۰ — متن صفحهٔ زیر لایه در dump Native با متن هم‌نام لایه — کنار گذاشته شده‌اند):

| نما | جفت‌ها | پیش: بیشینه / میانگین | پس: بیشینه / میانگین |
|---|---|---|---|
| `fiscal-list-*` | ۴۱ | ۲٫۰ / ۰٫۸۱ | **۰٫۵ / ۰٫۱۸** |
| `fiscal-list-bottom-*` | ۵۱ | ۲٫۷ / ۱٫۶۰ | **۰٫۸ / ۰٫۲۵** |
| `fiscal-detail-open-*` | ۱۷ | ۱٫۱ / ۰٫۴۸ | **۰٫۸ / ۰٫۲۲** |
| `fiscal-detail-closed-*` | ۱۷ | ۰٫۴ / ۰٫۲۵ | ۰٫۵ / ۰٫۲۱ |
| `fiscal-trial-temporary-*` | ۵۳ | ۱٫۳ / ۰٫۸۹ | **۰٫۵ / ۰٫۱۳** |
| `fiscal-trial-permanent-*` تا ردیف «جاری ملت» / ردیف‌های بعد منهای ۱٫۸۷۵ | ۱۴ / ۱۹ | ۱٫۷ / ۰٫۷۱، ۱٫۱ / ۰٫۹۱ | **۱٫۰ / ۰٫۲۸** (۱٫۰ = مبلغ همان ردیف بلندتر)، **۰٫۲ / ۰٫۱۰** |
| `fiscal-closing-*` | ۱۲ | ۱٫۸ / ۰٫۸۷ | **۰٫۵ / ۰٫۳۷** |
| `fiscal-archive-*` (بی جفت اشتباه) | ۳۹ | ۰٫۷ / ۰٫۵۴ | **۰٫۲ / ۰٫۰۹** |
| `permissions-dark`/`-light` | ۳۲ | ۴٫۹ / ۲٫۲۹ | **۰٫۶ / ۰٫۲۳** |
| `permissions-granted/-all-*` | ۳۲ | — (bounds نبود) | ۰٫۶ / ۰٫۲۳ |
| `permissions-expanded-*` | ۲۸ | — | ۰٫۷ / ۰٫۳۱ |
| `permissions-bottom-*` (تازه) | ۳۶ | — | ۰٫۷ / ۰٫۲۸ |
| `exported-*` / `-excel-*` | ۲۹ / ۱۶ | ۰٫۹ / ۰٫۳۵، ۰٫۹ / ۰٫۴۷ | **۰٫۶ / ۰٫۳۰** |
| `exported-empty-*` | ۴ | ۱٫۰ / ۰٫۸۲ | **۰٫۶ / ۰٫۴۵** |
| `exported-table-*` / `-clear-*` | ۳۳ / ۴ | ۰٫۸ / ۰٫۳۵، ۰٫۳ / ۰٫۲۰ | بی تغییر |
| `exported-html-*` (سربرگ، خلاصه، سر گزارش) | ۸ | ۰٫۸ / ۰٫۳ | ۰٫۸ / ۰٫۳ |
| `backup*-*` (شش نما) | ۱۳–۲۵ | ≤ ۰٫۹ / ≤ ۰٫۴۱ | بی تغییر |
| `profile-*` (۱۳ نما) | ۹–۵۰ | ≤ ۱٫۱ / ≤ ۰٫۴۷ (`avatar-bottom` ۱٫۷) | بی تغییر |

**تفاوت‌های عمدی و یادداشت مقایسه:**
- `fiscal-trial-permanent`: ردیف «جاری ملت» در Native زیرسطر «بانک» دارد (اصلاح ۶ بند ۶)، پس ردیف ۱٫۸۷۵dp بلندتر و ردیف‌های بعد همین مقدار پایین‌ترند (پس از کسر آن ≤ ۰٫۲۵)؛ جفت ۱۸٫۱ «صندوق» جفت‌سازی اشتباه با زیرسطر است. `fiscal-archive`: جفت ۳٫۰ «+۳۰٬۰۰۰٬۰۰۰ ریال» متن جعبهٔ آمار جزئیات زیر لایه است (dL ۲۳۶). مبلغ‌های علامت‌دار (اصلاح ۱)، «+۰ ریال» پرچم‌دار (اصلاح ۴) و پس‌زمینهٔ hover مرجع همان‌های بند ۶.
- `exported-html`: جدول گزارش HTML ساده‌شدهٔ بومی و نام واقعی فایل در پانویس همان تفاوت‌های عمدی بند ۷‌اند؛ بالای نمایشگر و سر گزارش ≤ ۰٫۸.
- دسترسی‌ها: افقی، جعبهٔ نشان مرجع کل نشان است و Native فقط متن (مرکزها برابر)؛ گلیف «✓» از قلم جایگزین.
- پروفایل: «شماره تلفن همراه:»/«آدرس ایمیل:» ‎−۰٫۷/−۱٫۰ (برچسب block تمام‌عرض مرجع)؛ شکلک‌های ZWJ مصنوع قلم Robolectric (بند ۸).
- **تصمیم‌های مالک ۲۰۲۶-۱۲-۲۰ ساعت ۱۰:۵۴:** (۱) **پرسش ۱۴:** «مبلغ کل سهم» کارت قرعه‌کشی همان تعریف WebView را نگه می‌دارد: `totalRepaymentAmount` (مبلغ کل بازپرداخت) و اگر نبود `amount − downPaymentAmount` (همان `ft` که در A-3 پیاده شد؛ تغییری در کد لازم نیست). (۲) **B38:** تاریخ‌های بلند ۷px ردیف قسط («● پرداخت در» / سررسید) همان‌طور با «…» بریده می‌مانند (رفتار A-3 نهایی است).
- اشکال تازهٔ WebView پیدا نشد (شمارهٔ بعدی همچنان **B39**).
- **پایان هم‌ترازی فاز A:** همهٔ صفحه‌های Native که همتای WebView دارند اکنون Motion + `webLineBox` دارند و با مرجع موبایل ≤ ~۱dp سنجیده شده‌اند؛ گام بعد فاز B (APK و آزمون روی گوشی) **فقط با اجازهٔ صریح مالک**.

## فاز C — C-1: ثبت، ویرایش و حذف سند ساده (اجازهٔ مالک ۲۰۲۶-۱۲-۲۱)

برنامه و فهرست کامل دکمه‌های وصل‌نشده: `docs/references/phaseC/PLAN.md` (§۱ فهرست هر صفحه با رفتار/کلید WebView، §۲ برش‌های C-1…C-9، پشتیبان‌گیری معوق تا بازبینی مالک). همهٔ نوشتن‌ها فقط در `maymoney_native.db`؛ `kv_store` و `hesabno:currency` دست نمی‌خورند.

- **سند تازه در ابتدای آرایه:** `Fe` در `App` سند را با `re(se => [L, ...se])` در ابتدای `hesabno:transactions` می‌گذارد؛ ۵د آن را به انتها (ترتیب = تعداد) می‌افزود. اکنون `TransactionWriteRepositoryImpl.append` ترتیب بقیه را یکی جلو می‌برد و سند تازه ترتیب ۰ می‌گیرد (یک تراکنش Room). مانده‌ی روان صورتحساب‌ها (ترتیب ثبت) اکنون مثل WebView است. `AddTransactionUseCaseTest` همان بررسی‌ها را با ترتیب ۰ و پیوستگی ترتیب‌ها انجام می‌دهد (آزمون سست نشد؛ انتظار به رفتار درست WebView اصلاح شد).
- **ویرایش (`Vq` با `editingTransaction` + `Y` = `onUpdate`):** پیش‌پر مثل اثر فرم: ردیف‌ها با نام (`a.find(name === …)`؛ انتقال `account`/`destinationAccount`، بقیه `category`/`account`)، شرح با قاعدهٔ `hasManualDescription` و الگوهای شرح ساخته‌شده (`پرداخت به …`، `دریافت چک از …`، `انتقال به …`، `… مرکب`، `برگشت وجه از سند` …)، کارمزد truthy، تاریخ خام (`f.date || حد تاریخ`). سربرگ «ویرایش {عنوان}»، زیرعنوان «ویرایش مشخصات و اقلام سند حسابداری شماره N»، «سند #N» (`f.documentNumber || f.id`)، دکمهٔ «ذخیره تغییرات سند #N ✓»، زبانهٔ مرکب قفل (`data-hesabno-tx-edit-mode-locked`، `opacity .38`)، صفحه‌کلید مبلغ باز (`autoFocus`). ذخیره در همان ترتیب؛ `time = f.time || lh()`، `method = f.method || "normal"`؛ تاریخ دست‌نخورده همان رشتهٔ خام (حتی `1405/9/7`) ذخیره می‌شود.
- **حذف:** سطل «حذف کامل سند» سربرگ فقط در ویرایش ← پنجرهٔ وسط‌صفحهٔ `data-hesabno-delete-confirm` («حذف سند شماره #N»، `f.title || f.category || "تراکنش"`، «بله، حذف شود»/«بازگشت به فرم»، × و پس‌زمینه فقط می‌بندند) ← `oe`: سند حذف، ترتیب بعدی‌ها یکی کم و `reversedByDocNumber === documentNumber || id` از اسناد دیگر پاک می‌شود؛ فرم بسته می‌شود.
- **قفل اسناد مرتبط (اسکریپت 201):** سندی که سند پیوست دارد (کلیدی که با `refKey` می‌خورد، مثل `reversalOfDocNumber`، `refundOfDocNumber`، `sourceTransactionId`؛ مقایسه با ارقام لاتین‌شده و trim) یا `check.resolutionAccount` دارد، باز یا حذف نمی‌شود و پنجرهٔ «این سند، سند پیوست دارد» / «این سند پرداخت جایگزین دارد» با حداکثر پنج ردیف «سند اصلاحی/برگشت وجه/پرداخت جایگزین/سند مرتبط #N» و «متوجه شدم» می‌آید. قواعد خالص 201 با fixture تفاضلی از **متن واقعی همان اسکریپت** قفل شده‌اند.
- **ورودی‌ها:** ردیف‌های «تراکنش‌های امروز» و «آخرین تراکنش‌ها» خانه و ردیف سند همهٔ گزارش‌ها (ساده/ریز، خلاصه، هزینه و درآمد، مانده‌ها، صورتحساب، ترازنامهٔ آزمایشی؛ تصمیم ۲ بند ۹) فرم Native را باز می‌کنند؛ پس از ذخیره/حذف/×/Back به همان صفحه برمی‌گردد و دادهٔ آن تازه‌خوانی می‌شود (خانه و تراکنش‌ها `refresh`، گزارش‌ها `reloadData()` با حفظ بازه/زبانه/ریز).
- **هنوز وصل نیست (ثبت در PLAN):** سند مرکب، سند چک، سند اصلاحی/رسید برگشت وجه و سند وابسته (پیوست سند دیگر) با لمس کاری نمی‌کنند (`TransactionEditOpen.Unsupported`) تا برش خودشان؛ کارت بازشوی فهرست تراکنش‌ها، پیام کوتاه و «بازگردانی» (C-1b)؛ مرجع تصویری WebView برای سربرگ ویرایش و دو پنجرهٔ تازه (C-1b؛ رنگ‌ها از نقش‌های هم‌ارز پالت فرم و رنگ‌های ثابت rose/amber).
- **تصویرها:** `edit-delete-dark.png` و `edit-notice-light.png` در artifact `native-screenshots` (`TransactionEditScreenshotTest`).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B39** | ویرایش سند رکورد را فقط از فیلدهای فرم (`Xs`) از نو می‌سازد و جایگزین می‌کند؛ هر کلیدی که فرم نمی‌شناسد دور ریخته می‌شود: `description`، `isRefundReceipt`، `refundCategoryGroup`، `reversedByDocNumber`، کارمزد سند دریافت (`de` فقط پرداخت/انتقال) و همهٔ کلیدهای اضافه (`loanId`، `installmentId`، `isLoanTransaction`، `refundAmount`/`refundStatus`، شناسهٔ پیامک …). | دادهٔ کاربر بی‌صدا از بین می‌رود (قاعدهٔ ۳ GUIDE)؛ مثلاً ویرایش مبلغ پرداخت یک قسط پیوندش با قسط را می‌بُرد و سند دریافت کارمزددار مانده‌ی بانک را عوض می‌کند. | فقط فیلدهایی که فرم نشان می‌دهد عوض می‌شوند (عنوان، دسته، مبلغ، تاریخ، حساب‌ها، شرح، کارمزد پرداخت/انتقال، `documentNumber || id`، `time`، `method`)؛ بقیه همان سند اصلی (`TransactionEditRules.apply`، آزمون `applyRebuildsFormFieldsAndKeepsEverythingElse`، `applyTimeAndFeeEdges`). |
| **B40** | قفل اسناد مرتبط 201 فقط کلیک ردیف‌های خانه (`title="برای ویرایش سند کلیک کنید"`) و دکمه‌های کارت فهرست را رهگیری می‌کند؛ لمس ردیف سند در گزارش‌ها (`onEditTransaction`) فرم ویرایش سند اصلاح‌شده را باز می‌کند و ذخیره (همراه B39) پیوند `reversedByDocNumber` را می‌بُرد. | سند دارای اصلاحیه/برگشت وجه از یک مسیر ویرایش‌پذیر است و از مسیر دیگر نه؛ پیوند اصلاحیه بی‌صدا شکسته می‌شود. | قفل در `EditTransactionUseCase.open` برای هر ورودی (خانه، گزارش‌ها، فهرست) و دوباره در «بله، حذف شود» اعمال می‌شود (آزمون `correctedDocumentIsLockedAndCorrectionsAndChecksAreNotYetNative`). |

#### آزمون‌ها
`LinkedDocumentRulesTest` (تفاضلی در برابر توابع خالص اسکریپت 201؛ fixture `app/src/test/resources/transactions/js-linked-documents-fixtures.json` از `tools/js/native-linked-documents-fixtures.cjs`؛ آزمون Node تازگی `tests/native-linked-documents-fixtures.test.cjs`)، `TransactionEditRulesTest`، `EditTransactionUseCaseTest` (SQLite واقعی، seed9: ویرایش در جا، حذف و جابه‌جایی ترتیب، قفل سند ۴ ← اصلاحیهٔ ۵، پاک شدن `reversedByDocNumber`)، `AddTransactionEditViewModelTest` (سربرگ/دکمه، ذخیره با تاریخ خام، پنجرهٔ حذف، قفل، هیچ نوشتن در `stored_values`)، `TransactionEditScreenshotTest`؛ `AddTransactionUseCaseTest` با ترتیب ۰.

#### commitها و CI
- کد `49fd3bd`: run 50737651968 — هر دو job («Build debug APK» با همهٔ آزمون‌های JVM و «Accounting and UI regression tests») ✅ در اولین اجرا. تصویرهای `edit-delete-dark`/`edit-notice-light` در artifact `native-screenshots` همان run دیده و درست رندر شدند.
- مستندات `17d0615` (PLAN، این بخش، GUIDE/HANDOFF) و این ثبت CI در commit بعدی؛ نتیجهٔ head نهایی در گزارش برش.
- شمارهٔ بعدی اشکال WebView: **B41**.

## فاز C — C-1b: کارت بازشوی فهرست تراکنش‌ها، لغو سند وابسته، پیام کوتاه و «برگرداندن»

همهٔ نوشتن‌ها فقط در `maymoney_native.db`؛ `kv_store`، `stored_values` و `hesabno:currency` دست نمی‌خورند. فیلتر پیشرفتهٔ فهرست تراکنش‌ها به برش تازهٔ **C-1c** رفت (PLAN).

- **کارت بازشده (`R9`، بخش `ie && (...)` در `067-inline.js` + 201/202/218/135/069/080):** لمس سرِ کارت (`xe`) کارت را باز/بسته می‌کند (یک کارت باز؛ پیکان ↑، قاب `emerald-500/40`، جعبهٔ نشانهٔ کهربایی، `p-3`). جزئیات از `GetTransactionCardUseCase` (فقط خواندن): ردیف «از: … | به: …» (انتقال «←»، رنگ نام دریافت/هزینه، لوگوی «بانک X» اسکریپت 069)، «شماره سند / روش (`F`: چک/نقدی/بانک) / کارمزد / پروژه / عضو / سند مرکب»، شرح، ردیف‌های مرکب، پیوست، سطرهای «سند اصلاحی/برگشت وجه عطف به #N» و «اصلاح‌شده/برگشت وجه در سند #N» با «مشاهده … ↗» (`H`: کارت هدف باز و نمایان می‌شود)، بخش چک صیادی، و دکمه‌ها: «ویرایش»، «اصلاحی / برگشت وجه» (پرداخت غیرچکی) یا «اصلاحی» یا «سند اصلاحی #N» (سند اصلاح‌شده؛ لمس ← کارت اصلاحیه)، «حذف» یا «لغو اصلاحی / لغو برگشت وجه / لغو سند پیوست» (201). سند مرکب (218)، چک (135)، اصلاحیه و سند وابسته (201) دکمهٔ «اصلاحی» ندارند. قفل 201 دکمه‌های «ویرایش»/«حذف» را نیمه‌شفاف می‌کند و لمس آن‌ها پنجرهٔ «این سند، سند پیوست دارد» را نشان می‌دهد.
- **«ویرایش» کارت** فرم ویرایش Native C-1 را باز می‌کند (قفل 201 دوباره بررسی می‌شود) و پس از ذخیره/حذف/× به فهرست برمی‌گردد.
- **«حذف» کارت (`P(A)`):** پنجرهٔ وسط‌صفحهٔ «حذف سند شماره #N» با زیرعنوان `title || category || "تراکنش"`، «مبلغ سند» (`amount + feeAmount`)، «تاریخ سند» (برچسب نسبی 105)، هشدار `rose-300/90` و «بله، حذف شود» / «انصراف». تأیید ← `oe` (همان `EditTransactionUseCase.delete` C-1: پاک شدن `reversedByDocNumber` برابر) و پیام کوتاه.
- **لغو سند وابسته (`cancelLabel`، `showCancelDialog`، `cancelLinkedDocument` اسکریپت 201):** پنجرهٔ «{برچسب}؟» با شرح (و جملهٔ بازگشت چک اصلی به «در جریان»)، ردیف «سند #N · مبلغ … ریال · پیوست به #M» (شماره‌ها خام، مبلغ `toLocaleString("fa-IR")`) و «تأیید {برچسب}» / «انصراف»؛ سند وابسته‌ای که خودش پیوست دارد فقط پنجرهٔ قفل را نشان می‌دهد. تأیید در یک تراکنش Room: برای هر سند اصلی `reversedByDocNumber` برابر پاک، برگشت وجه با رسیدهای باقی‌مانده بازمحاسبه (`refundAmount`/`refundStatus`؛ `refunded` ⇒ شمارهٔ آخرین رسید؛ بی رسید ⇒ هر دو کلید حذف)، چک برگشتی/مسترد/لغوشده بی پیوند دیگر به `in_progress` و حساب «اسناد دریافتنی/پرداختنی» با حذف کلیدهای `debtCanceled*`/`returnedWithCorrection`/`correction*`؛ سند وابسته (با ردیف‌های مرکبش) حذف و ترتیب بعدی‌ها یکی کم. ناموفق ⇒ «لغو انجام نشد؛ ابتدا اسناد وابسته به این سند را لغو کنید.» زیر پنجره. WebView پس از لغو پیام کوتاه نمی‌دهد (`__hesabnoSoftReload`)؛ Native فهرست را تازه و کارت را می‌بندد.
- **پیام کوتاه (`.hn-toast`، 078 + 235):** سراسری در پیش‌نمایش (پس از بستن فرم روی صفحهٔ مبدأ): «سند شماره #N با موفقیت ثبت شد» (سند تازه)، «سند شماره #N با موفقیت ویرایش شد» / «سند اصلاحیه #N برای سند #M با موفقیت ثبت شد» (ویرایش)، «سند شماره #N حذف شد» با «برگرداندن» (حذف از فرم یا کارت)؛ «✓»/«🗑️» پایانی مثل `__hesabnoToast` برداشته می‌شود؛ ۳ ثانیه یا با «برگرداندن» ۶ ثانیه، نوار پیشرفت ۳px از راست. کشیدن افقی برای بستن پیاده نشده (پایان زمان یا «برگرداندن» می‌بندد).
- **«برگرداندن» (`__hesabnoUndoTransaction`):** پیش از حذف، سند (با ردیف‌های مرکب) و نسخهٔ اسنادی که `reversedByDocNumber` آن‌ها پاک می‌شود گرفته می‌شود (`EditTransactionUseCase.snapshot`)؛ «برگرداندن» آن‌ها را در یک تراکنش برمی‌گرداند (B41) و صفحهٔ فعلی (فهرست، خانه یا گزارش‌ها) تازه می‌شود.
- **پنجره‌های C-1 هم‌رنگ مرجع شدند:** پنجرهٔ سطل فرم (`data-hesabno-delete-confirm`) و پنجرهٔ قفل 201 اکنون پس‌زمینهٔ بازنویسی‌شدهٔ `bg-stone-950/80` (تیره ‎rgba(2,8,23,.45)‎، روشن ‎rgba(15,23,42,.6)‎)، قاب `stone-700`/‎#E2E8F0‎ (نه rose/amber کلاس‌ها؛ 901/235 آن را بازنویسی می‌کنند)، متن ۱۱٫۲۵/۱۵ و رنگ‌های `TransactionCardPalette` را دارند (`tx-edit-delete`، `tx-locked-notice`).
- **هنوز وصل نیست (ثبت در PLAN/UI state `unwired`):** «اصلاحی / برگشت وجه» (C-2)، «مشاهده عکس» پیوست (C-2)، دکمه‌های وضعیت چک و «مشاهده در بخش چک‌ها» (C-4)؛ چیپ‌های پانویس کارت بسته («عطف به #N»، «اصلاح در # N ↗») هنوز کارت هدف را باز نمی‌کنند؛ فیلتر پیشرفته (C-1c).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B41** | `__hesabnoUndoTransaction = () => re(Se => [se, ...Se])`: «برگرداندن» سند حذف‌شده را در **ابتدای** آرایه می‌گذارد و `reversedByDocNumber` که `oe` از سند اصلی پاک کرده بود برنمی‌گردد. | ترتیب ثبت (و ماندهٔ روان صورتحساب‌ها/ترتیب هم‌روزها) پس از «برگرداندن» عوض می‌شود و پیوند اصلاحیه بی‌صدا از دست می‌رود؛ «برگرداندن» حالت پیش از حذف را برنمی‌گرداند. | سند در همان ترتیب پیشین (با ردیف‌های مرکب) و اسناد پاک‌شده به نسخهٔ پیش از حذف برمی‌گردند (`TransactionEditRepository.restoreDeleted`، آزمون‌های `undoRestoresTheDeletedDocumentAtItsOwnPositionWithItsCorrectionLink`، `undoOfTheFirstAndLastDocumentKeepsOrder`). |
| **B42** | `cancelLinkedDocument` سند را با `items.filter(item => String(item.id) !== String(child.id))` برمی‌دارد. | اگر دو سند شناسهٔ یکسان داشته باشند (دادهٔ قدیمی/بازیابی‌شده؛ شناسه‌ها `Date.now()`اند)، لغو یک سند وابسته سند دیگری را هم بی‌صدا حذف می‌کند. | فقط همان سند (با ترتیبش) حذف می‌شود؛ محاسبهٔ رسیدهای باقی‌مانده هم فقط همان ترتیب را کنار می‌گذارد (`LinkedDocumentRules.cancelPlan`، `TransactionEditRepository.cancelLinked`). |

#### آزمون‌ها
`LinkedCancelRulesTest` (تفاضلی در برابر **کد واقعی** `cancelLinkedDocument`/`showCancelDialog` اسکریپت 201 که با DOM و ذخیره‌سازی ساختگی اجرا می‌شود؛ بخش `cancels` فیکسچر `js-linked-documents-fixtures.json`، ۱۶ سند: اصلاحیه، رسید برگشت وجه جزئی/کامل با شمارهٔ فارسی، چک برگشتی با اصلاحیه، چک تسویه‌شده، سند وابستهٔ پیوست‌دار، رسید چک مسترد)، `TransactionActionsUseCaseTest` (SQLite واقعی: «برگرداندن» در همان ترتیب با پیوند، لغو برابر خروجی 201، جزئیات کارت seed9)، `TransactionsActionsViewModelTest` (باز/بسته شدن کارت، پنجرهٔ حذف، پیام و «برگرداندن»، قفل، لغو اصلاحیه؛ `writes == 0`)، `AddTransactionEditViewModelTest` (پیام‌های ویرایش و حذف)، `TransactionActionsScreenshotTest` (نام‌های مرجع، تیره/روشن). آزمون Node `tests/native-linked-documents-fixtures.test.cjs` تازگی بخش `cancels` را هم بررسی می‌کند.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/transactions-actions.cjs`، seed9، ساعت مرورگر ۱۴۰۵/۰۹/۱۶): `tx-expanded-fee/-corrected/-reversal/-transfer/-check`، `tx-delete-dialog`، `tx-cancel-dialog`، `tx-locked-notice`، `tx-undo-toast`، `tx-edit-header`، `tx-edit-delete`، `tx-edit-toast` (تیره/روشن). رنگ‌ها، اندازه‌ها، padding و شعاع‌ها از computed style همین ثبت‌ها در `TransactionCardPalette`، `TransactionExpandedCard`، `TransactionActionDialogs` و `TransactionToast` آمده‌اند. نتیجهٔ مقایسهٔ تصویر Native: پایین همین بخش.

نتیجهٔ مقایسه (artifact `native-screenshots`، `text-delta.py`، |dCy| بیشینه، تیره و روشن یکسان): `tx-expanded-fee` ۱٫۶dp، `tx-expanded-corrected` ۱٫۷، `tx-expanded-reversal` ۱٫۷، `tx-expanded-transfer` ۰٫۸، `tx-locked-notice` ۱٫۳، `tx-undo-toast` ۰٫۰، `tx-delete-dialog` ≤ ۲ (جفت‌های نادرست متن هم‌نام زیر پنجره کنار گذاشته شد)، `tx-cancel-dialog` ۲٫۶ پیش از تک‌خطی کردن ردیف مرجع (commit آخر؛ جعبهٔ سطر CSS). مرجع نشان داد کارت باز چیپ «وضعیت چک» پانویس را نگه می‌دارد ولی «عطف به»/«اصلاح در» را نه؛ Native همین شد (`tx-expanded-check`). تفاوت‌های پذیرفته: لوگوی «بانک ملی» در تصویر آزمون نیست (آزمون مخزن لوگو ندارد؛ برنامه از `BankLogoRepository` می‌خواند)؛ `tx-edit-header`/`tx-edit-delete` با تصویرهای C-1 (`edit-delete-dark`، `edit-notice-light`) و رنگ‌های همین مرجع پوشش داده شده‌اند.
پس از commit آخر: `tx-cancel-dialog` ۱٫۳dp و `tx-expanded-check` ۲٫۳dp (دو متن شبکهٔ چک؛ بقیه ≤ ۲).

#### commitها و CI
- `ac07d82` (دامنه/داده، کامپایل سبز؛ آزمون JVM تا آزمون‌های تازه شکست خورد)، `9aa3b1d` (سیم‌کشی UI و آزمون‌ها؛ فقط `TransactionActionsScreenshotTest` با sqlite-jdbc زیر Robolectric شکست خورد و به مخزن درون‌حافظه تغییر کرد)، `4eb511a`/`260f4ed`/`b226b67`/`1b4f8b3` (هر کدام هر دو job ✅؛ آخری run 50747861592).
- هیچ آزمونی حذف، رد یا سست نشد. شمارهٔ بعدی اشکال WebView: **B43**.


## فاز C — C-1c: «فیلتر تراکنش» فهرست تراکنش‌ها (برگهٔ پایین، فیلتر پیشرفته، بازهٔ تاریخ)

فیلتر فقط در حافظه است (مثل `useState` در WebView)؛ هیچ چیز در `maymoney_native.db`، `stored_values` یا `kv_store` نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (برچسب مبلغ همیشه «ریال»).

- **دکمهٔ فیلتر سرصفحه (`C(!0)`):** برگهٔ پایین «فیلتر تراکنش» (`F9`، حالت `basic`) با پیش‌نویس = فیلتر اعمال‌شده (`useEffect`: `f(n)`، `u("basic")`). با فیلتر فعال (`he > 0`) دکمه کهربایی است (`bg-amber-500/20`، قاب `amber-500/60`، حلقهٔ `ring-1` بیرون قاب، آیکون `amber-300`؛ روشن ‎#F5EFE0/#D9C28C/#986F14‎) و توضیح دسترسی «فیلترهای فعال (برای ویرایش کلیک کنید)».
- **برگهٔ پایین:** «نوع تراکنش» (دریافت/پرداخت/انتقال)، «روش تراکنش» (نقد/بانک/چک)، «نشان دادن گزارش با بازه زمانی» (دو کادر فقط‌خواندنی؛ لمس هر کدام انتخابگر بازهٔ دومرحله‌ای `ul` را از مرحلهٔ ۱ باز می‌کند — همان `ReportRangePickerSheet`/`ReportRangePickerRules` بند 9-2)، «فقط تراکنش‌های دارای پیوست» (کادر بومی کرومیوم)، «فیلتر پیشرفته» و «اعمال فیلتر». ✕ و Back پیش‌نویس را دور می‌ریزند. در WebView لایهٔ `hesabno-fullpage-layer` برگه را تمام‌صفحه می‌کند؛ Native همان (رنگ برگه تا پایین صفحه).
- **نمای پیشرفته (`.hesabno-advanced-filter`):** سربرگ «بازگشت» (← برگه، پیش‌نویس می‌ماند؛ Back هم) و «ریست» (`f(yb)`: فقط پیش‌نویس)، نوع و روش، «بازه زمانی»، «دسته‌بندی» («دریافت از:» روی `account`/`category`، «پرداخت به:» روی `destinationAccount`/`category`، شامل‌بودن بی‌حساس به بزرگی حروف، ✕ پاک کردن)، «انتخاب بازه مبلغ» (کادرها مثل `Ot` با `Numbers.parseAmountInput`: منفی/بی‌رقم ⇒ خالی، جداکنندهٔ `hesabno:numFormat`، ارقام فارسی، `font-mono`؛ برچسب «ریال»)، «توضیحات» (`description`/`title`)، «انتخاب پروژه»/«انتخاب اعضا» (گزینه‌ها = پروژه/عضو ناخالی همهٔ اسناد، یکتا، به ترتیب اسناد، مثل `useMemo` در `F9`؛ برابری دقیق فیلد صریح، قاعدهٔ مالک بند ۹)، «فیلتر پیوست» و «اعمال فیلتر» ثابت پایین.
- **اعمال (`a(x), s()`):** فهرست با شرط‌های `W` در `ke` پس از جست‌وجو و زبانه (`TransactionFilterRules.matches`؛ ستون‌های فیلتر با پرس‌وجوی سبک `TransactionListSql.FILTER_FIELDS` فقط وقتی فیلتری فعال است خوانده می‌شوند). نوار بنفش «N فیلتر روی لیست اسناد اعمال شده است» با «پاک کردن فیلترها» (`ce(yb)`) زیر کادر جست‌وجو. شمار N = `he` (هر گروه یک: نوع‌ها، روش‌ها، بازهٔ تاریخ، دریافت از، پرداخت به، بازهٔ مبلغ، توضیحات، پروژه، عضو، رویداد، پیوست). «N سند مالی ثبت‌شده در سیستم» با فیلتر عوض نمی‌شود (مرجع `tx-filter-active`: ۱۳ با ۶ سند دیده‌شده؛ همان رفتار زبانه/جست‌وجو).
- **روش سند (`R`/`Y`/`oe`):** چک = `method == "check"` یا شیء `check`؛ نقدی = غیرچک و «صندوق»/«نقد» در حساب مبدأ یا مقصد؛ بقیه بانکی.
- **قاعدهٔ مالک (مبلغ نامعتبر = ۰، بی شمارهٔ B):** WebView با `undefined < Pe` سند بی‌مبلغ را از «مبلغ از» رد نمی‌کند؛ Native آن را ۰ می‌گیرد (پس با «مبلغ از» > ۰ دیده نمی‌شود و با «مبلغ تا» دیده می‌شود). ورود Native مبلغ غیرعددی نمی‌سازد؛ این فقط دادهٔ قدیمی است (فهرست فاز D).
- **چیپ‌های پانویس کارت بسته (باقی‌ماندهٔ C-1b):** «عطف به #N» (`H(ze.id)`: سند اصلی) و «اصلاح در # N ↗» (`H(Fe.id)`: سند اصلاحی/برگشت وجه) اکنون کارت هدف را باز و نمایان می‌کنند (`TransactionsViewModel.focusLinked` با همان نقشه‌های `ae`/`Z` کارت بازشده). بی سند اصلاحی، لمس «اصلاح در» مثل WebView کارت خودش را باز/بسته می‌کند؛ هدفی که فیلتر/جست‌وجو پنهانش کرده فقط باز می‌شود (نمایان نمی‌شود)، مثل `H` که فقط وقتی کارت در DOM است اسکرول می‌کند.
- فیلد «رویداد» (`event`، `tags`/`title`) در WebView کادری ندارد؛ Native هم کادری نمی‌سازد ولی شمارش و شرط آن را دارد (`TransactionExtraFields.tags`).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B43** | اسکریپت 087 (`document-catalog-picker`) هر `.fixed.inset-0` را که متن «انتخاب پروژه» دارد برگهٔ انتخاب پروژه می‌پندارد و کلاس `hesabno-catalog-picker-overlay` می‌دهد؛ نمای «فیلتر پیشرفته» برچسب «انتخاب پروژه :» دارد، پس سبک آن ناحیهٔ اسکرول را ۵۱۰px می‌کند (`tx-filter-advanced`: ‎[0,67.5 393x510]‎). | نواری ~۲۱۵px خالی بالای «اعمال فیلتر» می‌ماند و نیمی از فیلترها (توضیحات، پروژه، اعضا، پیوست) فقط با اسکرول در پنجرهٔ ۵۱۰px دیده می‌شوند (`tx-filter-advanced-end`). | ناحیهٔ اسکرول تا بالای پایین‌صفحهٔ «اعمال فیلتر» (۸۰px) پر است (`TransactionAdvancedFilterPage`، `padding-bottom` ۱۸٫۷۵ به‌جای ۹۶ که فقط برای پایین‌صفحهٔ شناور بود). |
| **B44** | کادر خاموش `z` کلاس `text-transparent` دارد ولی در تم روشن سبک بازنویسی رنگ متن آن را ‎#1E293B‎ می‌کند (`tx-filter-sheet-filled-light`: «انتقال» خاموش با تیک تیره؛ همچنین «فقط دارای پیوست» در `tx-filter-advanced-end-light`). | کادر خاموش در تم روشن تیک‌خورده دیده می‌شود (فقط رنگ پس‌زمینه فرق دارد)؛ کاربر نمی‌فهمد فیلتر خاموش است. | کادر خاموش در هر دو تم فقط کادر است، بی تیک (`FilterCheck`؛ رنگ‌های کادر همان مرجع). |
| **B45** | `ke`: `W.startDate && ie.date && ie.date < W.startDate` (و `>` برای پایان) روی **رشتهٔ خام**. | تاریخ سند با ارقام فارسی (`۱۴۰۵/۰۹/۰۸` همیشه «بزرگ‌تر» از `1405/…`)، خط تیره (`1405-09-13` همیشه «کوچک‌تر» چون `-` < `/`) یا ماه/روز یک‌رقمی (`1405/9/5`) در جای نادرست بازه می‌افتد، در حالی که خود فهرست همین اسناد را با `Qr` درست مرتب می‌کند. | هر دو سو مثل `Qr` نرمال می‌شوند (`St`، `-` ← `/`، هر بخش دورقمی؛ `TodayTransactionRules.normalizedDate`). fixture: `start-date`، `end-date`، `range` (`webView` در برابر `native`). |

#### آزمون‌ها
- `TransactionFilterRulesTest` (تفاضلی در برابر **کد واقعی 067**: `tools/js/native-transaction-filter-fixtures.cjs` متن `yb`، `he`، بدنهٔ `ke` (بی `.sort(Qr)`)، `St`/`te`/`uk`/`Ot`، عبارت مرز مبلغ و `useMemo` گزینه‌های `F9` را از `067-inline.js` جدا و روی ۱۴ سند ساختگی و ۲۷ حالت فیلتر اجرا می‌کند؛ هر حالت `webView` و `native` (همان کد روی دادهٔ نرمال‌شده: B45 و مبلغ ناموجود = ۰) دارد؛ Native باید `native` را بدهد و دقیقاً ۶ حالت تفاوت عمدی دارند. همچنین ۸ ورودی مبلغ (`Ot` = `Numbers.parseAmountInput`)، گزینه‌های پروژه/عضو و ستون‌های فیلتر از SQL واقعی (`JdbcTransactionDao`) با `tags`). آزمون Node `tests/native-transaction-filter-fixtures.test.cjs` تازگی fixture را در برابر 067 بررسی می‌کند.
- `TransactionsFilterViewModelTest` (بی‌فیلتر ستون‌های فیلتر خوانده نمی‌شوند؛ برگه با فیلتر اعمال‌شده و گزینه‌ها؛ Back ← برگه ← بسته؛ بستن بی‌اعمال؛ انتخابگر دومرحله‌ای؛ «اعمال فیلتر»: نوار «۲ فیلتر…»، فهرست فیلترشده، «۵ سند مالی» بی‌تغییر؛ «پاک کردن فیلترها»؛ مبلغ `Ot`، پروژه، دریافت از، «ریست» فقط پیش‌نویس؛ `writes == 0`).
- `TransactionFilterScreenshotTest` (نام‌های مرجع `tx-filter-sheet`، `-sheet-filled`، `-advanced`، `-advanced-end`، `-range`، `-active`، تیره/روشن؛ لمس‌ها به کنش‌ها می‌رسند).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture`، job `56f5ef9`، seed9، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`): `tx-filter-sheet`، `-sheet-filled`، `-advanced`، `-advanced-end`، `-range`، `-active`، هر کدام تیره/روشن (`docs/references/phaseC/tx-filter-*.png|.txt`). مقایسه با artifact `native-screenshots` (run 50960366707 روی `1bfec74`)، |ΔCy| بیشینهٔ متن‌ها (dp، تیره و روشن یکسان):

| نما | نتیجه | توضیح |
|---|---|---|
| `tx-filter-sheet` / `-sheet-filled` | ۰٫۹ | — |
| `tx-filter-range` | ۰٫۹ | — |
| `tx-filter-advanced` | ۲٫۸ (پیش ۶٫۵) | ردیف‌های «انتخاب پروژه»/«انتخاب اعضا»/«فیلتر پیوست» ۶٫۵dp بالاتر از مرجع بودند: بخش «توضیحات» در WebView ۹۲px است چون `textarea` درون‌خطی روی خط پایهٔ `15px/22.5px` می‌نشیند (~۸٫۵px زیر آن)؛ اشکال Native بود نه B43 (`1bfec74`: حداقل ارتفاع ۹۲dp، همان درس «۸٫۵dp زیر textarea» فرم ثبت). باقی‌مانده رانش گرد کردن ~۰٫۵–۱٫۴dp هر بخش است (فیلدهای بالایی هم +۰٫۵ تا +۱٫۴). |
| `tx-filter-advanced-end` | ≤ ۲٫۴ پس از هم‌ترازی اسکرول (پیش ۶٫۶) | جای اسکرول عمداً فرق دارد (B43: ناحیهٔ Native تا «اعمال فیلتر» پر است و پنجرهٔ ۵۱۰px ندارد)؛ سربرگ و «اعمال فیلتر» ثابت ≤ ۰٫۵. |
| `tx-filter-active` | ۳٫۷ پس از ۶ کارت | رانش پذیرفته‌شدهٔ فهرست (~۰٫۶dp/کارت، مثل «۲٫۷ پس از ۵ کارت» فهرست تراکنش‌ها)؛ نوار بنفش، «پاک کردن فیلترها» و دکمهٔ کهربایی ≤ ۰٫۴. |

#### commitها و CI
- `56f5ef9` (jobهای مرجع؛ run 50753065365 سبز)، `0242316` (دامنه + fixture تفاضلی)، `ed3dc50` (UI، کنش‌های VM، آزمون‌ها)، `a76bf89` (لایه‌های فیلتر لمس را می‌گیرند بی ادغام semantics)، `f759c7c`، `1bfec74` (فاصلهٔ textarea).
- runهای 50955580169، 50957511141 و 50958301548 فقط با آزمون Node `date picker is a bottom sheet with the keypad-matched dim scrim` قرمز شدند (در 50957511141 ساخت هم با `testDebugUnitTest` که `a76bf89` اصلاح کرد): آزمون روز ۱ ماه فارسی (۱۴۰۵/۱۰/۰۱) روزی «غیر از امروز» در همان ماه پیدا نمی‌کرد — شکست وابسته به ساعت. **تغییر استحکام آزمون** `f759c7c` (`tests/datepicker-bottom-sheet.test.cjs`): در روز ۱ ماه، روزی از ماه قبل برگزیده می‌شود؛ هیچ ادعایی حذف یا سست نشد. run 50959746898 روی `f759c7c` و run 50960366707 روی `1bfec74`: هر دو job سبز.
- هیچ آزمونی حذف، رد یا سست نشد. شمارهٔ بعدی اشکال WebView: **B46**. **B46–B49 رزرو و بی‌استفاده‌اند**؛ برش موازی C-6 (بودجه) از **B50** به بعد شماره می‌دهد.

## فاز C — C-6: «بودجه‌بندی هوشمند» (افزودن، ویرایش، حذف، مدل ۵۰-۳۰-۲۰، «ثبت هزینه در این سرفصل»)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (جدول `budgets`، همان شکل قلم `hesabno:budgets`)؛ `kv_store` هرگز نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (برچسب سقف همیشه «ریال»). مرجع رفتار: `Mq`، فرم `Dq`، پیشنهادهای `Tq`، ذخیره `K`، حذف `Q`، مدل `he` و `onOpenAddExpense` در `067-inline.js`؛ صفحه‌کلید مبلغ 214؛ انتخابگر `Mr` با `specialOption`.

- **دامنه:** `BudgetWriteRules` (پیش‌نویس تازه/ویرایش، پیشنهادها، `limitDigits`/`limitValue` مثل `Ot`، اعتبارسنجی `C`، برچسب دوره، رکورد `he`، مدل ۵۰-۳۰-۲۰ با گرد کردن و پیش‌فرض ۳۵۰٬۰۰۰٬۰۰۰، `modelRemovals` و `webViewModelRemovals`، قالب «ثبت هزینه در این سرفصل»)، `EditBudgetUseCase` (`entryAt`، `save` = جایگزینی همان قلم یا افزودن به ابتدا، `delete`، `applyModel`)، `BudgetWriteRepository`؛ مدل‌ها `BudgetEntry`، `BudgetFormDraft`، `BudgetFormErrors`، `BudgetSaveResult`، `BudgetSuggestion`.
- **داده:** `BudgetWriteRepositoryImpl` (هر نوشتن چندردیفی در یک تراکنش Room؛ dispatcher تزریق‌پذیر `799ccd5` تا آزمون‌های VM نوشتن را روی dispatcher اصلی آزمون اجرا کنند، مثل `LedgerRepositoryImpl`)، `BudgetEntryMapper`، پرس‌وجوهای نوشتن `BudgetDao`؛ بی تغییر schema.
- **رابط:** فرم `Dq` (`BudgetFormScreen`، `BudgetFormPalette`، `BudgetFormUiState`): پیشنهادها، عنوان، سرفصل (انتخابگر `Mr` با «🌐 کل هزینه‌ها (سقف کلی ماهانه)» بالای فهرست و بی دکمه‌های «افزودن …» که WebView فقط با `onSaveAccount` می‌کشد)، سقف با صفحه‌کلید مبلغ، نوع دوره/ماه/سال، لغزندهٔ آستانه ۵۰…۹۵، Rollover، توضیحات، «ثبت و اعمال بودجه‌بندی»/«ذخیره تغییرات بودجه»؛ پنجرهٔ مدل ۵۰-۳۰-۲۰؛ کنش‌های کارت (مداد، سطل، «ثبت هزینه در این سرفصل» ← فرم هزینهٔ پیش‌پر و بازگشت)؛ پیام‌های کوتاه همان متن‌های WebView؛ سربرگ کارت و ردیف سقف روزانه مثل flex با `CssShrinkRow` کوچک/شکسته می‌شوند؛ عنوان‌های بلند کارت می‌شکنند.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B50** | پس از «ثبت» ناموفق با سقف خالی/۰، کادر سقف حلقهٔ خطا نمی‌گیرد (مرجع `budget-form-invalid`: فقط عنوان صورتی است). | کاربر نمی‌فهمد چرا ثبت نشد؛ عنوان پر و سقف خالی هیچ نشانی ندارد. | حلقهٔ خطای صورتی روی سقف هم (`BudgetFormUiState.limitInvalid`، همان سبک عنوان). |
| **B51** | انتخابگر سرفصل (`Mr`، z-index ۶۰) زیر فرم بودجه (z-index ۷۰) باز می‌شود. | انتخابگر پشت فرم پنهان است و سرفصل عملاً انتخاب‌پذیر نیست. | انتخابگر روی فرم کشیده می‌شود (ترتیب z لایه‌های `BudgetsScreen`). |
| **B52** | ویرایش و حذف با `id` (`map(o => o.id === id ? …)`، `filter(o => o.id !== id)`). | قلم‌های هم‌شناسه یا بی‌شناسه (دادهٔ قدیمی/پشتیبان) همه با هم ویرایش یا حذف می‌شوند. | فقط همان قلم لمس‌شده (جای آن در آرایه، `BudgetCard.position`). |
| **B53** | ویرایش قلم را از نو با فیلدهای فرم می‌سازد. | کلیدهایی که فرم نمی‌شناسد (افزوده‌های نسخه‌های دیگر/پشتیبان) گم می‌شوند. | کلیدهای ناشناخته از قلم قبلی می‌مانند و کلیدهای فرم جایگزین می‌شوند (`BudgetEntryMapper`). |
| **B54** | پیش‌پر ویرایش `o.limitAmount.toLocaleString()`؛ ماه عددی `9` همان‌طور. | بودجهٔ بی‌سقف (قدیمی) فرم را از کار می‌اندازد؛ ماه عددی با گزینهٔ «09» جور نمی‌شود. | کلید گم‌شده پیش‌فرض فرم تازه را می‌گیرد (سقف خالی، آستانه ۸۰، ماهانه)، ماه دو رقمی می‌شود؛ سقف با همان قالب‌گر `Ot` (جداکنندهٔ `hesabno:numFormat`) پیش‌پر می‌شود، نه `toLocaleString` وابسته به زبان دستگاه. |
| **B55** | مدل ۵۰-۳۰-۲۰ بودجه‌های همین ماه را با `===` روی رشته برمی‌دارد. | بودجهٔ ذخیره‌شده با سال/ماه عددی که صفحه آن را در همین ماه نشان می‌دهد برداشته نمی‌شود و کنار بودجه‌های مدل تکراری می‌ماند. | همان مقایسهٔ عددی صفحه (`BudgetPageRules.samePart`)؛ `webViewModelRemovals` رفتار WebView را برای آزمون تفاضلی نگه می‌دارد. |
| **B56** | پس از نوشتن (مدل/ثبت/حذف) کارت کل و سرتیتر «۰ مورد»، «(۰٪)» و «سقف ماهانه: ۰ ریال» کهنه می‌مانند (مرجع `budget-after-model`). | جمع‌ها با کارت‌های دیده‌شده نمی‌خوانند. | صفحه پس از هر نوشتن دوباره از Room ساخته می‌شود («۴ مورد»، «(۵۳٪)»، «سقف ماهانه: ۴۰٬۸۸۰٬۰۰۰ ریال»). |
| **B57** | ردیف بی حساب تفصیلی در انتخابگر `«کد »` با `code` خالی می‌نویسد. | «کد» بی مقدار آویزان است. | «کد» بی مقدار نوشته نمی‌شود؛ فقط «(فاقد حساب تفصیلی)» (افقی ~۱۷٫۶dp جابه‌جاتر، عمدی). |
| **B58** | **تصمیم مالک 2026-12-22.** پایهٔ مدل ۵۰-۳۰-۲۰ جمع `amount` همهٔ اسناد درآمد همهٔ زمان‌ها. | سقف ماهانه از درآمد چندساله ساخته می‌شود. | درآمد **ماه شمسی جاری** صفحه با تفکیک‌گر صفحه (`BudgetPageRules.monthIncome`؛ چک خنثی‌شده و برگشت‌ها بیرون)؛ ≤ ۰ ⇒ ۳۵۰٬۰۰۰٬۰۰۰ ریال. fixture: ۵۱٬۱۰۰٬۰۰۰ به‌جای ۲۱۲٬۹۰۰٬۰۰۰ WebView. |
| **B59** | **تصمیم مالک 2026-12-22.** رنگ کارت با مرزهای ثابت ۷۰/۹۰/۱۰۰ (`ae`)؛ «آستانه هشدار مصرف» ذخیره‌شده اثری ندارد. | تنظیم آستانه در فرم بی‌اثر است. | آستانهٔ ذخیره‌شده اولین رنگ هشدار را تعیین می‌کند؛ مرز ۹۰ فقط وقتی آستانه < ۹۰؛ بالای ۱۰۰ قرمز؛ بی آستانه یا بیرون ۱…۱۰۰ همان ۷۰/۹۰/۱۰۰. کارت کل همان ۷۰/۹۰/۱۰۰ می‌ماند (`BudgetPageRules.level`). |

#### آزمون‌ها
- `BudgetWriteRulesTest` (تفاضلی در برابر **کد واقعی 067**: `tools/js/native-budget-write-fixtures.cjs` متن `Dq`/`C`، `he`، `K`، `Q` را جدا و اجرا می‌کند؛ fixture `app/src/test/resources/budgets/js-budget-write-fixtures.json`؛ آزمون Node تازگی `tests/native-budget-write-fixtures.test.cjs`؛ مخزن واقعی روی DAO درون‌حافظه؛ B52…B55).
- `BudgetOwnerRulesTest` (B58/B59؛ `35e72d3`: ثابت جمع درآمد همهٔ زمان‌های WebView fixture ۲۱۲٬۹۰۰٬۰۰۰ است، نه ۲۱۳٬۹۰۰٬۰۰۰ — اصلاح عدد اشتباه خود آزمون، نه سست کردن)، `BudgetPageRulesTest` (B59 در نمای صفحه)، `BudgetActionsViewModelTest`، `BudgetActionsScreenshotTest` (نام‌های مرجع `budget-form-new`، `-invalid`، `-suggestion`، `-picker`، `-edit`، `-edit-account`، `-edit-yearly`، `budget-model-dialog`، `budget-after-model`، تیره/روشن).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/budgets-actions.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/budget-*.png|.txt` (تیره/روشن). مقایسه با artifact `native-screenshots` run 51167692099 (`35e72d3`)، |ΔCy| بیشینهٔ متن‌ها (dp؛ جفت‌های نادرست با متن هم‌نام صفحهٔ زیرین کنار گذاشته شد):

| نما | تیره | روشن | توضیح |
|---|---|---|---|
| `budget-form-new` / `-invalid` / `-suggestion` | ۱٫۰ | ۱٫۰ | رنگ‌های پیکسلی پنل/پایین‌صفحه برابر؛ سایهٔ `shadow-lg` دکمهٔ ثبت در Robolectric کشیده نمی‌شود (در کد هست). `-invalid`: حلقهٔ سقف عمدی (B50). |
| `budget-form-picker` | ۱٫۲ | ۱٫۲ | «(فاقد حساب تفصیلی)» افقی +۱۷٫۶ عمدی (B57). |
| `budget-form-edit` / `-edit-account` / `-edit-yearly` | ۰٫۷ | ۰٫۷ | جداکنندهٔ سقف پیش‌پر از `hesabno:numFormat` (B54). |
| `budget-model-dialog` | ۰٫۵ | ۰٫۵ | — |
| `budget-after-model` | ۲٫۶ | ۱۶٫۵ | مبلغ‌ها عمداً فرق دارند (B58: سقف کل ۴۰٬۸۸۰٬۰۰۰ به‌جای ۱۷۰٬۳۲۰٬۰۰۰) و سرتیتر WebView کهنه است (B56). در روشن ردیف سقف روزانهٔ WebView با مبلغ بلندترش دو خطی می‌شود (+۱۶٫۵ برای همهٔ پایین آن)؛ در تیره رانش از ارتفاع کارت‌ها با مبلغ‌های متفاوت. بالای صفحه ≤ ۰٫۵. |

#### commitها و CI
- `1e0aa37` (دامنه/داده، fixture تفاضلی، B52…B55، jobهای مرجع)، `4373b7f` (رابط، کنش‌های VM، آزمون‌ها)، `1165c49` و `240bdfc` (اصلاح کامپایل آزمون‌ها)، `799ccd5` (dispatcher تزریق‌پذیر مخزن؛ run 50965030530 هر دو job ✅)، `8c4ace6` (تصمیم‌های مالک B58/B59، +۱dp قاب CSS کادرها، انتخابگر بی دکمهٔ افزودن، `CssShrinkRow`)، `35e72d3` (ثابت آزمون B58) + commit مستندات.
- runهای 50961188880، 50963040548، 50963245723، 50964027415 و 50967589720 با `testDebugUnitTest` قرمز شدند (کامپایل آزمون، داده‌های آزمون، و در 50967589720 ثابت اشتباه ۲۱۳٬۹۰۰٬۰۰۰ در `BudgetOwnerRulesTest`)؛ همه در کد خود C-6 اصلاح شد. run 51167692099 روی `35e72d3`: «Build debug APK» ✅؛ «Accounting and UI regression tests» فقط با آزمون زمان‌بندی WebView `tests/unified-number-font.test.cjs` («اعدادی که بعداً به DOM افزوده می‌شوند…»، MutationObserver) قرمز شد — بی ربط به C-6 (اسکریپت 238 و آزمون دست نخوردند؛ همان job روی `8c4ace6` سبز بود) ⇒ گذرا.
- هیچ آزمونی حذف، رد یا سست نشد. **B46–B49** رزرو C-1c بودند (C-1c فقط B43–B45 را به کار برد؛ B46–B49 بی‌استفاده). C-6 = **B50…B59**. شمارهٔ بعدی برای C-2: **B60** (C-2 مالک B60 به بعد است).

## فاز C — C-3: «سرفصل حساب‌ها» و انتخابگر حساب (افزودن، ویرایش، فعال/غیرفعال، حذف، سنجاق)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (جدول `accounts`، همان شکل قلم `hesabno:accounts_v5`)؛ `kv_store` هرگز نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (مانده اولیه همیشه «ریال»). مرجع رفتار: صفحهٔ `I9`، فرم `wk`، نام بانک‌ها `Jd`، انتخابگر `Mr` (`H`/`ke`/`Ee`)، `_e`/`Oe` اپ اصلی در `067-inline.js`؛ قفل حساب پیش‌فرض `__hesabnoIsLocked` در `000-default-accounts.js`؛ پنجره‌های `alert`/`confirm` اسکریپت 004؛ صفحه‌کلید مبلغ 214.

- **دامنه:** `AccountWriteRules` (کد خودکار `V`/`F`، پیش‌نویس «افزودن …» `X`/`H` با تصویر پیش‌فرض صفحه/انتخابگر، سقف ۱۵ سنجاق، فعال/غیرفعال، قفل/در اسناد/حذف با برنامهٔ `AccountDeletePlan`، متن‌های پیام 067/004)، `AccountFormRules` (کنش‌های فرم `wk` و `ce`/`ee`، اعتبار نام/بانک/شماره حساب/کارت/شبا، نام‌های `Jd`)، `EditAccountsUseCase` (پیش‌نویس، ذخیره = افزودن به انتها یا جایگزینی همان قلم، سنجاق، فعال/غیرفعال، حذف/غیرفعال‌سازی، «برگرداندن»)، `AccountWriteRepository`؛ مدل‌های `AccountRecord`، `AccountFormState`، `AccountPinOutcome`، `AccountDeletePlan`، `AccountDeleteUndo`.
- **داده:** `AccountWriteRepositoryImpl` روی `AccountWriteDao` جدا (هر نوشتن چندردیفی در یک تراکنش Room؛ نام‌های در اسناد شامل کارمزد و ردیف‌های سند مرکب، B72)، `AccountRecordMapper` کلیدهای ناشناخته را نگه می‌دارد؛ بی تغییر schema.
- **رابط صفحه:** سنجاق/برداشتن سنجاق (ردیف‌ها و تراشه‌های سنجاق‌شده، سقف ۱۵ ⇒ `alert` 004)، منوی ⋮ («ویرایش»، «فعال‌سازی/غیرفعال‌سازی»، «حذف»)، دکمه‌های «افزودن سرفصل/حساب/تفضیلی …»، فرم `wk` (ساده با دسته‌های شکلک؛ بانکی با «انتخاب بانک»، شماره حساب، عنوان، شعبه، کارت، شبا، مانده اولیه با صفحه‌کلید 214)، پنجرهٔ «حذف «X»؟» + پرسش دوم 004 (قفل: «باشه»؛ در اسناد: غیرفعال‌سازی؛ وگرنه حذف)، پیام کوتاه «حساب یا سرفصل حذف شد» با «برگرداندن».
- **انتخابگر حساب فرم سند (`Mr`):** دکمه‌های سنجاق ردیف‌ها و تراشه‌ها (`_e`: «به حساب‌های سنجاق‌شده اضافه شد 📌» / «سنجاق برداشته شد» / سقف «حداکثر ۱۵ حساب را می‌توانید سنجاق کنید.»؛ فقط همان قلم، B71) و «افزودن سرفصل/حساب/زیرمجموعه …» و «+ ایجاد اولین حساب تفصیلی» (`H`) ⇒ همان فرم `wk` روی انتخابگر (پیش‌نویس انتخابگر، `⚖️` برای سرمایه)؛ پس از ذخیره (`ke` → `Oe`): پیام «حساب «…» با موفقیت ثبت شد ✨»، فهرست تازه، زبانهٔ گروه رکورد، جست‌وجوی پاک و سرگروه رکورد باز. `AccountPickerSheet` پارامترهای اختیاری `onPin`/`onAdd` گرفت (null ⇒ مثل پیش فقط ظاهر؛ انتخابگر بودجه بی‌تغییر)؛ `AddTransactionViewModel` (`pickerPin`، `pickerAdd`، `pickerAccountSaved`، وابستگی اختیاری `EditAccountsUseCase`) و `AccountsViewModel.openPickerForm`؛ میزبان پیش‌نمایش `PickerAccountFormHost` (`AccountFormOverlay`) با Back جدا.
- **تغییر مشترک:** `TransactionToastUi` (C-1b) کلید `undoKey` گرفت و `hasUndo` = `undo != null || undoKey != null`؛ «برگرداندن» حذف سرفصل را صاحب پیام (صفحهٔ حساب‌ها) اجرا می‌کند و مدت/دکمهٔ پیام‌های سند بی‌تغییر است.
- **پیش‌نمایش:** بدنهٔ لامبدای `setContent` در `NativeMigrationPreviewActivity` با میزبان صفحهٔ حساب‌ها از سقف ۶۴KB متد JVM گذشت (run 51179773463: «Method too large»)؛ میزبان به تابع جدای `AccountsHost` و کنش‌ها به `accountActionsOf` رفتند (`71b32fb`).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B70** | پس از «تأیید و حذف»، پرسش دوم 004 («آیا از حذف …» یا «… غیرفعال شود؟») با «بله» هیچ کاری نمی‌کند (مرجع `account-delete-confirm`). | حذف/غیرفعال‌سازی حساب در WebView عملاً هرگز انجام نمی‌شود. | «بله» همان برنامه را اجرا می‌کند (حذف با «برگرداندن» یا غیرفعال‌سازی)؛ قفل فقط «باشه». |
| **B71** | سنجاق، فعال/غیرفعال، ویرایش و حذف با `id` (`===`؛ بی‌شناسه‌ها هم با هم). | قلم‌های هم‌شناسه/بی‌شناسه (دادهٔ قدیمی/پشتیبان) همه با هم تغییر یا حذف می‌شوند. | فقط همان قلم لمس‌شده (جای آن در آرایه)؛ حذف سرگروه = خودش و زیرمجموعه‌های مستقیمش. صفحه و انتخابگر فرم سند. |
| **B72** | «در اسناد استفاده شده» فقط `account`/`destinationAccount`/`category`/`linkedBank` را می‌بیند. | حسابی که فقط حساب کارمزد یا حساب یک ردیف سند مرکب است حذف‌پذیر دیده می‌شود و سند بی‌حساب می‌ماند. | `feeAccount` و حساب ردیف‌های سند مرکب (`transaction_legs`) هم شمرده می‌شوند ⇒ پرسش غیرفعال‌سازی. |
| **B73** | شماره حساب/کارت/شبا با `replace(/\D/g, "")`. | ارقام فارسی/عربی تایپ‌شده بی‌صدا دور ریخته می‌شوند و کادر خالی می‌ماند. | ارقام فارسی/عربی پیش از قاعده لاتین می‌شوند. |
| **B74** | «برگرداندن» حذف قلم‌ها را به انتهای آرایه می‌افزاید. | ترتیب سرفصل‌ها/زیرمجموعه‌ها و کد خودکار بعدی به هم می‌ریزد. | قلم‌ها سر جای اصلی‌شان برمی‌گردند. |

#### آزمون‌ها
- `AccountWriteRulesTest` (تفاضلی در برابر **کد واقعی 067/000**: `tools/js/native-account-write-fixtures.cjs` متن `I9`/`wk`/`Jd`/`Mr`/`_e`/`Oe` و `__hesabnoIsLocked` را جدا و اجرا می‌کند؛ fixture `app/src/test/resources/accounts/js-account-write-fixtures.json`؛ آزمون Node تازگی `tests/native-account-write-fixtures.test.cjs`؛ مخزن واقعی روی DAO درون‌حافظه؛ B71/B72/B74).
- `AccountActionsViewModelTest` (صفحه: سنجاق، فعال/غیرفعال، افزودن تفضیلی، ویرایش با کلیدهای ناشناخته، فرم بانکی B73، حذف دو مرحله‌ای B70 و «برگرداندن» B74، قفل، سقف سنجاق)، `PickerAccountActionsViewModelTest` (انتخابگر فرم سند: سنجاق/برداشتن با پیام‌های 067، سقف ۱۵، «افزودن تفضیلی» ⇒ ذخیره، زبانه/سرگروه/جست‌وجو، گروه ساده بی سرگروه، بی use case هیچ)، `AccountActionsScreenshotTest` (نام‌های مرجع `account-form-detail`، `-invalid`، `-edit`، `-person`، `account-bank-new`، `-invalid`، `-picker`، `-filled`، `account-delete-dialog`، `-confirm`، `-locked`، تیره/روشن).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/accounts-actions.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/account-*.png|.txt` (۲۲ نما، تیره/روشن). مقایسه با artifact `native-screenshots` با `text-delta.py --loose` و `side-by-side.py`؛ |ΔCy| بیشینهٔ متن‌های فرم/پنجره (dp؛ جفت‌های نادرست با متن هم‌نام صفحهٔ زیرین فرم کنار گذاشته شد):

| نما | پیش از اصلاح (run 51445312023، `71b32fb`) | پس از اصلاح (run 51446917117، `27d1a01`) | توضیح |
|---|---|---|---|
| `account-form-detail` / `-invalid` / `-edit` / `-person` | ۰٫۳–۰٫۴ | ۰٫۳–۰٫۴ | ردیف زبانه‌های دستهٔ شکلک: لبه‌ها ~۱۰dp (عرض عنصر مرجع با padding؛ مرکزها برابر). شکلک‌ها با قلم رنگی دستگاه. |
| `account-bank-new` | ۰٫۴ | ۰٫۴ | — |
| `account-bank-invalid` | ۲٫۱ | ۰٫۵ | متن کادر خطای صورتی بی جعبهٔ سطر CSS ۱۷٫۶۷ بلند بود ⇒ همهٔ پایین آن ~۱٫۹dp پایین‌تر؛ اکنون `webLineBox(11.25, 15)`. |
| `account-bank-filled` | ۲٫۳ | ۰٫۵ | دکمهٔ بانک انتخاب‌شده ۵۸٫۳ به‌جای ۶۰٫۵ (لوگوی ۳۶ + `p-3`) ⇒ پایین آن ~۲٫۱dp بالاتر؛ اکنون ۶۰٫۵. لوگوی بانک در Robolectric آیکون پیش‌فرض است (شناخته‌شده). |
| `account-bank-picker` | ۱٫۵ | ۱٫۵ | هر ردیف بانک (۷۴ + فاصلهٔ ۷٫۵) ~۰٫۱۷dp از گرد کردن px فاصله جمع می‌شود: بالای y≈۵۲۰ ≤ ۰٫۸، پایین صفحه ۱٫۵ (درس ۳ A-1؛ پذیرفته). رنگ ردیف بانک انتخاب‌شده تقریبی (شناخته‌شده). |
| `account-delete-dialog` / `-confirm` / `-locked` | ۰٫۵ / ۰٫۵ / ۰٫۷ | همان | — |

#### commitها و CI
- `927df64` (دامنه/داده، fixture تفاضلی، B71/B72/B74)، `6d91a97` (رابط صفحه، فرم، پنجره‌ها، B70/B73/B74، مرجع‌ها و آزمون‌ها)، `71b32fb` (میزبان جدای صفحه در پیش‌نمایش)، `12593b0` (سنجاق و «افزودن …» انتخابگر حساب فرم سند)، `27d1a01` (هم‌ترازی فرم بانکی) + commit مستندات.
- run 51179773463 روی `6d91a97`: «Build debug APK» با `compileDebugKotlin` «Method too large» (لامبدای `setContent` پیش‌نمایش، نه کد اپ) قرمز شد؛ «Accounting and UI regression tests» ✅. run 51445312023 روی `71b32fb` هر دو job ✅؛ run 51446593726 روی `12593b0` هر دو job ✅؛ run 51446917117 روی `27d1a01` (head کد نهایی) هر دو job ✅ (بی rerun).
- هیچ آزمونی حذف، رد یا سست نشد. C-3 = **B70…B74** (B75–B79 رزرو C-3 و بی‌استفاده). شمارهٔ بعدی برای برش بعدی: **B80**.

## فاز C — C-2: بقیهٔ فرم سند (سند مرکب، سند اصلاحی/برگشت وجه، پیوست، «گزینه‌ها و امکانات بیشتر»)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`transactions`، ردیف‌های مرکب در `transaction_legs`، پیوست در انبار پیوست Native، کلید یادآوری در `stored_values`)؛ `kv_store` نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (همیشه «ریال»). مرجع رفتار: فرم `Vq` (شاخهٔ مرکب `fe`، `nt`/`Bt`، قالب اصلاحی `Te`، `ne`/`Ee`، `onCreateShortcut`) در `067-inline.js`، اسکریپت‌های 132/133 (رسید برگشت وجه و پنل «برگشت وجه»)، `000a-hesabno-storage-write-guard.js` (پیوست `attref:`)، 087 (برگه‌های پروژه/عضو).

- **دامنه/داده (`98aa4eb`):** `CompoundDocumentRules` (گروه‌های ردیف، جمع‌ها و جعبهٔ «تراز حسابداری سند»، خطاهای `nt`، رکورد `Bt`)، `CorrectionDocumentRules` + `CorrectionDocumentUseCase` (قالب `Te`، زبانه‌های 133، رسید 132/133، تغییر سند اصلی؛ سند اصلاحی و رسید هر کدام در یک تراکنش Room)، `AttachmentRules` (شناسهٔ محتوایی، `attref:`، آستانهٔ فشرده‌سازی)، `TransactionMoreOptionsRules` (پروژه/عضو/میانبر). fixtureهای تفاضلی از کد واقعی 067/132/133/000a؛ آزمون‌های JVM `DocumentFormRulesTest` و همراهان.
- **رابط (`22fac2e`):** زبانهٔ «پرداخت مرکب/دریافت مرکب» با ردیف‌ها، انتخابگر و صفحه‌کلید ردیف و جعبهٔ تراز؛ پیوست (انتخاب، فشرده‌سازی، پیش‌نمایش، نمای تمام‌صفحه)؛ «گزینه‌ها و امکانات بیشتر» (وضعیت باز یادآوری‌شده، برگه‌های پروژه/عضو، میانبر حتی در ویرایش)؛ «ثبت سند اصلاحی» (نشان «عطف به سند #N»، جعبهٔ «سند اصلاحی»، فیلدهای قفل، زبانه‌های «اصلاح سند/برگشت وجه»، پنل برگشت وجه، دکمهٔ کهربایی)؛ دکمهٔ کارت «اصلاحی / برگشت وجه» و «ویرایش» رسید برگشت وجه (پنجرهٔ 132) وصل شدند.
- **هم‌ترازی تصویری (`c73a4c6`، `07ecc06`، `949897c`):** شرح کلی `InputBg`؛ دکمهٔ حساب ردیف ۲۸٫۳، کادر مبلغ ردیف هم‌رنگ ردیف با متن 12px/900 و ارتفاع ۲۹٫۳؛ دکمهٔ خط‌چین ۲۸٫۳؛ خط سربرگ بخش `0xFF3F4A57`؛ سه جمع جعبهٔ تراز زیر هم در ستون باریک راست (راست/وسط/چپ، خط بالای خودش، پایین ۱۵٫۷) مثل WebView؛ حالت مرکب بی قواعد فشردهٔ `form:has(#field-amount-input)` (020-core-fixes.css): pt 15، زبانه‌ها ۴۴٫۳، تاریخ بی حاشیهٔ عمودی. پنل برگشت وجه مات `0xFF252A32`، ورودی مبلغ ۴۶٫۳ (14px/900، `0xFF181B20`/`0xFF39414D`)، «مسیر حساب‌ها» با نماد `route` (`bT` در 067) و برچسب بالای دکمه‌ها (۵۰٫۸/۳۹٫۵)، شرح 14px و ۶۴٫۵، دکمهٔ ثبت ۴۱٫۲۵، ۱۸ زیر جعبهٔ تاریخ. دکمهٔ حساب پر فرم نماد حساب (`I.picture`) را کنار نام دارد و فلش ندارد (۴۷٫۷۵ با نماد، ۳۶٫۵ بی نماد). برگهٔ پروژه/عضو وسط صفحه (`hesabno-catalog-picker-overlay` 087) با پردهٔ `rgba(2,8,23,.45)` / روشن `rgba(15,23,42,.6)` و «هنوز پروژه‌ای/عضو خانواده‌ای تعریف نشده است.»؛ بخش باز «گزینه‌ها …» ۱۵ زیر دکمه‌اش؛ نقطهٔ بخش مرکب در روشن هم `amber-400/80`.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B60** | **تصمیم مالک 2026-12-23.** پیام ناترازی «… برای تراز شدن خودکار، روی دکمه «تراز خودکار» بزنید.» | چنین دکمه‌ای وجود ندارد. | جملهٔ «تراز خودکار» حذف شد (دکمه‌ای هم ساخته نمی‌شود)؛ `webViewImbalanceMessage` برای آزمون تفاضلی. |
| **B61** | 133 زبانهٔ «برگشت وجه» را برای هر سند اصلاحی (دریافت/انتقال هم) نشان می‌دهد و ثبت با «سند پرداختی اصلی پیدا نشد.» شکست می‌خورد. | زبانه‌ای که هرگز کار نمی‌کند. | فقط برای پرداخت غیرچکی فعال (`refundable`). |
| **B62** | دکمهٔ کارت همیشه «اصلاح سند» را باز می‌کند حتی وقتی رسید برگشت وجه دارد. | اصلاح کامل آن سند مبلغ تکراری می‌سازد. | «اصلاح سند» قفل و فرم در حالت «برگشت وجه» باز می‌شود. |
| **B63** | شمارهٔ رسید 133 = `max(documentNumber || id) + 1`. | شناسهٔ زمانی (`Date.now()`) اسناد بی‌شماره شمارهٔ رسید را ۱۳ رقمی می‌کند. | مثل 132 شناسه‌های ≥ ۱e9 نادیده. |
| **B64** | تاریخ رسید با ارقام فارسی و زمان با `fa-IR`. | فیلتر/مرتب‌سازی رشته‌ای اسناد دیگر لاتین است. | تاریخ لاتین `yyyy/MM/dd` فرم و زمان `HH:mm:ss`. |
| **B65** | `nt` مرکب سرفصل کلی (درآمد/هزینهٔ بی‌والد با زیرمجموعه) را در ردیف‌ها بررسی نمی‌کند. | سند روی سرفصل کلی ثبت می‌شود در حالی که جعبه «ناتراز» است. | خطای «سرفصل کلی» مثل فرم ساده؛ جعبهٔ تراز همان قاعده. |
| **B66** | ویرایش سندی که `attref:` آن پیدا نمی‌شود: پیکسل شفاف جای پیش‌نمایش و ذخیره همان پیکسل را پیوست تازه می‌کند. | مرجع پیوست اصلی از دست می‌رود. | مرجع حل‌نشده دست‌نخورده می‌ماند (بی پیش‌نمایش). |

B67–B69 رزرو C-2 بودند و به کار نرفتند. C-3 (موازی) B70–B74 را به کار برد؛ شمارهٔ بعدی اشکال WebView: **B80**.

#### تصمیم‌های اجرایی (مثل WebView، بی پرسش از مالک)
- رسیدهای برگشت وجه مثل `all.push` به انتهای آرایه افزوده می‌شوند؛ سند اصلاحی مثل `[L, ...se]` در ابتدا.
- «همیشه در حالت گزینه‌های بیشتر …» در کلید خود Native `native:always_show_more_tx_options` (پایگاه پیش‌نمایش) نوشته می‌شود؛ خواندن: کلید Native، وگرنه مقدار مهاجرت‌شدهٔ `hesabno:always_show_more_tx_options` (فقط خواندن).
- حالت «اصلاح سند»: بلوک قفل یکجا با `opacity .62`.
- پس از «ثبت برگشت وجه» فرم بسته می‌شود و پیام کوتاهی نمی‌آید (مثل 133).
- میانبر در فرم ویرایش هم ساخته می‌شود (مثل WebView).

#### آزمون‌ها
- `DocumentFormRulesTest` (تفاضلی در برابر کد واقعی 067/132/133/000a؛ B60…B65)، آزمون‌های پیوست (B66)، `DocumentFormViewModelTest` (VM با `CorrectionDocumentUseCase`)، `DocumentFormScreenshotTest`: نماهای قبلی (`doc-compound-filled-dark`، `doc-more-attachment-light`، `doc-project-sheet-items-dark`، `doc-correction-expense-dark`، `doc-refund-amount-light`، `doc-refund-receipt-dark`) با همهٔ assertionها، به‌علاوهٔ `…LikeReference` با همان دادهٔ مرجع (تیره/روشن، با `.bounds.txt`). آزمون ویرایش C-1 به قرارداد سند اصلاحی به‌روز شد. هیچ آزمونی حذف، رد یا سست نشد.
- انجام‌نشده (اختیاری): آزمون SQLite `CorrectionDocumentUseCase` و آزمون پنجرهٔ رسید `TransactionsViewModel` (به DAO نوشتن JDBC تازه نیاز دارد؛ منطق با fixture تفاضلی و آزمون VM پوشش دارد).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/document-form.cjs`، seed9، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/doc-*.png|.txt` (تیره/روشن). مقایسه با artifact `native-screenshots` run 51449230044 (`949897c`؛ `text-delta.py`، |ΔCy| بیشینه، dp):

| نما | تیره | روشن | توضیح |
|---|---|---|---|
| `doc-compound` | ۲٫۳ | ۲٫۳ | میانگین ۰٫۹۵؛ مقدارهای جعبهٔ تراز ~۲٫۲ پایین‌تر (رویهم‌افتادگی `span` سطر ۱۸ زیر برچسب ۱۳٫۳ در WebView)؛ نوار ثبت ۳٫۰. |
| `doc-correction` | ۲٫۷ | ۲٫۷ | میانگین ۱٫۴؛ بخش حساب‌ها حدود ۲dp پایین‌تر (پنل مبلغ قفل بالای آن)؛ بقیه ≤ ۱٫۷. |
| `doc-refund` | ۱٫۴ | ۱٫۴ | میانگین ۰٫۴۵. |
| `doc-project-sheet` | ۱٫۱ | ۱٫۶ | برگه وسط صفحه مثل 087. |
| `doc-more` | ≤ ۲ نسبی | ≤ ۲ نسبی | اسکرول Native (`performScrollTo`) با `scrollIntoView` مرجع فرق دارد؛ جابه‌جایی ثابت ~۱۷۲–۱۷۴ کم شد، باقی‌مانده ≤ ۲. |

#### commitها و CI
- `98aa4eb` (دامنه/داده؛ run 51173239148 هر دو ✅)، `22fac2e` (رابط؛ run 51179257203 هر دو ✅)، `c73a4c6` (هم‌ترازی؛ run 51447103018 هر دو ✅)، `07ecc06` (run 51449094126 APK ✅)، `949897c` (run 51449230044 هر دو ✅) + commit مستندات (مرجع‌های `doc-*`، اسکریپت عکس‌برداری `document-form.cjs`).
- برش موازی C-3 در همان شاخه push کرد (`6d91a97` قرمز مال خودش بود و در `71b32fb` اصلاح شد)؛ rebaseها بی تداخل در کد.

## فاز C — C-4: «مدیریت چک‌ها» و دکمه‌های چک کارت تراکنش (وضعیت، پاس/وصول با تاریخ وصول، برگشت 134/144، قفل 143)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`transactions`: ستون‌های چک و سند پرداخت جایگزین)؛ `kv_store` نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (همیشه «ریال»). مرجع رفتار: `De` سطح App در `067-inline.js` (وضعیت، حساب، `linkedBank`، پیام‌ها)، `142-hesabno-check-settlement-date.js` (تاریخ واقعی وصول/پاس)، `143-hesabno-check-status-lock.js` (قفل تغییر وضعیت، «لغو ثبت پرداخت با حساب دیگر»، بازگرداندن چک لغو معامله‌شده)، `134-hesabno-check-return-resolution.js` («معامله / ماندهٔ بدهی لغو شده»، «ثبت پرداخت جایگزین»)، `144-hesabno-check-return-confirm.js` (پنجرهٔ «پیگیری برگشت چک»)، `135` («برگشت به در جریان»)، 004 (تأیید)، 201 (`refKey`).

- **دامنه/داده (`941cec8`):** `ChequeWriteRules` (`De`، `normalizeDate`/`settlementDefault` 142، `lockMessage`/`cancelResolution`/`resumeDebtCanceled` 143، `cancelDebt`/`replacementPayment` 134، `returnDialog`/`paymentForm` 144، `confirmTarget`)، `EditChequesUseCase`، `ChequeWriteRepository(Impl)` + `ChequeWriteMapper` (کلیدهای ناشناختهٔ `check` نگه داشته می‌شوند؛ چک و سند جایگزین در یک تراکنش Room)؛ بی تغییر شِما. fixture تفاضلی از کد واقعی WebView: مولد `tools/js/native-cheque-write-fixtures.cjs`، fixture `app/src/test/resources/cheques/js-cheque-write-fixtures.json`، آزمون تازگی `tests/native-cheque-write-fixtures.test.cjs`.
- **رابط (`af68a56`، `433d172`، `e10c71e`، `4ace0b2`، `d0e1102`):** کارت‌های صفحهٔ چک‌ها: «تایید وصول به حساب» (انتخابگر `Mr` «تایید وصول چک به حساب» با جعبهٔ «تاریخ واقعی وصول / پاس‌شدن» بالای آن)، «تایید پاس‌شدن و کسر از حساب» (پنجرهٔ تأیید با مبلغ/شماره/حساب بانکی دسته‌چک و همان جعبهٔ تاریخ؛ روز قبل/بعد و انتخابگر تاریخ با کف سررسید)، «تغییر وضعیت» (برگهٔ «وضعیت چک N» با پنج وضعیت)، «برگشت چک»/«تسویه یا لغو مانده» (صفحهٔ تمام‌قد «پیگیری برگشت چک» 144 با «معامله / ماندهٔ بدهی لغو شده» و فرم «ثبت پرداخت جایگزین»: حساب، مبلغ با سقف مانده، تاریخ، شرح)، «لغو ثبت پرداخت با حساب دیگر» (تأیید 004)، پیام کهربایی قفل 143؛ کارت بازشدهٔ فهرست تراکنش‌ها: دکمه‌های چک همان جریان‌ها، «برگشت به در جریان» (135)، پنهان شدن پاس روی چک پرداختی برگشتی، «مشاهده در بخش چک‌ها». اتصال پیش‌نمایش در `NativeMigrationPreviewActivity`. اسکریپت عکس‌برداری مرجع `tools/reference-capture/screens/cheques-actions.cjs`.
- **هم‌ترازی تصویری (`4ace0b2`، `d0e1102` و commit پایانی):** مبلغ 144 از متن مبلغ کارت لمس‌شده («+ ۱۰،۰۰۰،۰۰۰ ریال» با قالب عدد کاربر؛ از کارت تراکنش همان `toLocaleString("fa-IR")` دامنه)؛ برچسب تاریخ فرم پرداخت بی روز هفته («۱۹ آذر ۱۴۰۵»، `Intl.DateTimeFormat` با `day, month: "long", year`)؛ دکمهٔ غیرفعال «ثبت پرداخت جایگزین» کم‌رنگ نمی‌شود (مثل `disabled` بی‌سبک 144)؛ جعبهٔ سطر CSS (`webLineBox`) برای متن‌های اطلاعات/مقدمه/مانده/خطای 144، `pt-1` سربرگ، «مبلغ پرداختی» در سطر ۲۲٫۵، فاصلهٔ خط پایهٔ `textarea` (۸٫۵) و ردیف پیوست بالای جعبهٔ ۶۴ (نه وسط)؛ جعبهٔ تاریخ فرم پرداخت در روشن سفید/`#E2E8F0`.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B80** | «تایید و کسر از حساب» برای چک پرداختی بی `linkedBank` حساب سند («اسناد پرداختنی») را به‌عنوان حساب انتخابی به `De` می‌دهد. | شرط «برای پاس شدن چک، ابتدا حساب بانکی آن را مشخص کنید.» دور زده و چک با حساب سیستمی پاس می‌شود (هیچ بانکی کم نمی‌شود). | حساب سیستمی = بی انتخاب ⇒ همان پیام شرط بانک؛ پاس فقط با حساب بانکی. |
| **B81** | قفل 143 هر کلیدی را که «refund/attachment/…» در نامش دارد ارجاع به چک می‌شمارد (مثلاً `refundAmount: 14` سند «هدیه» چک #14 را قفل می‌کند). | چک بی‌ربط قفل می‌شود و تغییر وضعیتش ممکن نیست. | سند ارجاع‌دهنده با `refKey` اسکریپت 201 (`LinkedDocumentRules.linkedDocuments`) شناخته می‌شود. |
| **B82** | «برگشت خورده»/«مسترد شده» برای چک **دریافتی** هم پنجرهٔ «پیگیری برگشت چک» 144 را باز می‌کند (لغو بدهی / پرداخت جایگزین). | آن پنجره برای بدهی کاربر (چک پرداختی) است؛ برای چک دریافتی پرداخت جایگزین از حساب کاربر معنا ندارد. | چک دریافتی مستقیم با `De` وضعیت می‌گیرد؛ پرداختی همان پنجرهٔ 144. |
| **B83** | کادر خام تاریخ 142 (`data-hesabno-settlement-date-input`، `display:none`) زیر دکمهٔ تاریخ با متن «1405/09/19» کشیده می‌شود. | ورودی کمکی پنهان دیده می‌شود و تاریخ تکراری لاتین نشان می‌دهد (پنجره ~۳۸dp بلندتر). | کادر خام کشیده نمی‌شود؛ جعبهٔ تاریخ با ارتفاع CSS بی آن. |
| **B84** | 142 در صفحهٔ چک‌ها چک را نمی‌شناسد (کارت «شماره چک» بی دونقطه و بی `data-hesabno-check-number` دارد ⇒ `candidateFromArticle` تهی). | کف سررسید اعمال نمی‌شود: تاریخ وصول پیش‌فرض امروز (پیش از سررسید) و روز قبل همیشه فعال. | چک لمس‌شده مستقیم شناخته می‌شود؛ کف = سررسید (`settlementDefault`)، مثلاً «وصول: ۱۴۰۵/۱۰/۰۱» و روز قبل غیرفعال روی کف. |

B85–B89 رزرو C-4b (فرم «چک صیادی» و پیامبانک). شمارهٔ بعدی اشکال WebView: **B85** (پس از بخش ۱ C-4b: **B86**؛ پایین).

#### تصمیم‌های اجرایی (مثل WebView، بی پرسش از مالک)
- تاریخ واقعی وصول فقط برای وضعیت `cleared` در `check.settlementDate` نوشته می‌شود و وضعیت دیگر آن را برمی‌دارد (142)؛ همان وضعیت ⇒ فقط تاریخ تازه، بی پیام.
- سند پرداخت جایگزین 134 مثل WebView با `all.push` به انتهای آرایه و مبلغ حداکثر تا ماندهٔ بدهی؛ «معامله / ماندهٔ بدهی لغو شده» با تاریخ امروز.
- رنگ‌های حالت انتخاب‌شده (مثلاً ردیف وضعیت فعلی در «وضعیت چک N» و حساب انتخاب‌شده) از کلاس‌های Tailwind استنباط شده‌اند؛ مرجع فقط حالت آغازین را دارد.

#### آزمون‌ها
- `ChequeWriteRulesTest` (تفاضلی در برابر کد واقعی 067/134/142/143/144/201؛ B80/B81/B82 صریح)، `EditChequesUseCaseTest` (SQLite واقعی با `JdbcTransactionDao`)، `ChequeActionsViewModelTest`، `ChequeActionsScreenshotTest` (نماهای `cheque-pass|clear|status|confirm|lock|return|payment-{dark,light}` با `.bounds.txt`؛ B83/B84). در `e10c71e` درایور sqlite-jdbc در `@Before` درون سندباکس Robolectric ثبت شد (نخستین آزمون کلاس، `lockNoticeLight`، با «No suitable driver» شکست می‌خورد). هیچ آزمونی حذف، رد یا سست نشد.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/cheques-actions.cjs`، دادهٔ ۵i، امروز ۱۴۰۵/۰۹/۱۹، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/cheque-*.png|.txt` (تیره/روشن). `text-delta.py` متن پنجره را با کارت‌های صفحهٔ زیرین جفت می‌کند؛ پس |ΔCy| فقط در ناحیهٔ پنجره و با چشم سنجیده شد (dp، artifact `native-screenshots`):

| نما | `4ace0b2` (run 51465390619) | `d0e1102` (run 51467903828) | توضیح |
|---|---|---|---|
| `cheque-status` | ۰٫۳ | ۰٫۳ | منطبق. |
| `cheque-confirm` | ۰٫۷ | ۰٫۷ | منطبق. |
| `cheque-clear` | ۰٫۱ (سربرگ) | ۰٫۱ | جعبهٔ تاریخ Native ~۳۸dp کوتاه‌تر (B83: کادر خام کشیده نمی‌شود) و تاریخ «سه‌شنبه ۱۵ دی ۱۴۰۵»/«وصول: ۱۴۰۵/۱۰/۱۵» به‌جای امروز (B84: کف سررسید)؛ زبانه‌ها و فهرست به همان اندازه بالاتر. |
| `cheque-pass` | ۱۹٫۰ یکنواخت | ۱۹٫۰ یکنواخت | پنجره وسط صفحه است و بی کادر خام B83 ~۳۸dp کوتاه‌تر ⇒ همهٔ متن‌ها ۱۹ بالاتر؛ فاصله‌های درونی منطبق. تاریخ «۱ دی» (B84). لوگوی بانک کشیده نمی‌شود. |
| `cheque-lock` | ۱٫۴ | ۱٫۴ | پیام کهربایی منطبق (روشن از `4ace0b2` عکس دارد). |
| `cheque-return` | ۳٫۸ | ۰٫۸ | سربرگ ۳٫۷ بالاتر (بی `pt-1`)، بدنه ≤ ۲٫۴؛ در `d0e1102` اصلاح شد. |
| `cheque-payment` | ۶٫۱ | ۱٫۹ | سه اصلاح `4ace0b2` (مبلغ کارت، تاریخ بی روز هفته، دکمهٔ غیرفعال پررنگ) دیده می‌شود؛ رانش عمودی از `Text` بی جعبهٔ سطر CSS (۱۷٫۶۷ به‌جای ۱۵)، سطر ۲۲٫۵ «مبلغ پرداختی»، فاصلهٔ خط پایهٔ `textarea` و ردیف پیوست وسط‌چین؛ همه در `d0e1102` اصلاح شد؛ جعبهٔ تاریخ فرم در روشن سفید با کادر `slate-200` (نه رنگ جعبهٔ 142) در commit بعدی. |

#### معوق
- **C-4b (برش تازه):** روش «چک صیادی» در فرم سند (`zt` در `Vq`، شیء `check`، حساب‌های سیستمی «اسناد دریافتنی/پرداختنی») و همهٔ نوشتن‌های پیامبانک (ثبت سند از پیامک با قاعدهٔ مالک (۱۰)، کلیدهای درآمد/هزینه و وضعیت، حذف، پاک کردن صندوق، نمونه‌ها، الگوها). B85–B89 رزرو آن.
- تصویر فیش «ثبت پرداخت جایگزین» 144 (دکمهٔ «انتخاب تصویر» فقط ظاهر) و ویرایش پرداخت جایگزین ثبت‌شده.
- شکاف‌های شناخته‌شدهٔ تصویری: لوگوی بانک کنار «بانک ملی» در پنجرهٔ پاس کشیده نمی‌شود؛ رنگ‌های حالت انتخاب‌شده استنباطی‌اند؛ «🏦»/«＋» در مرجع خالی‌اند (Chromium عکس‌بردار قلم آن نویسه‌ها را ندارد) ولی در DOM هستند و Native می‌کشد. نمای روشن پیام قفل (`cheque-lock-light`) تا `e10c71e` به‌خاطر شکست آزمون عکس نداشت؛ از `4ace0b2` دارد.

#### commitها و CI
- `941cec8` (دامنه/داده؛ run 51459399770 هر دو ✅).
- `af68a56` (رابط؛ run 51462444303: آزمون‌ها ✅، APK ❌ چهار assertion `ChequeActionsScreenshotTest` که متن وضعیت/قفل روی کارت‌های زیرین هم هست) ⇒ `433d172` (run 51463683075: آزمون‌ها ✅، APK ❌ `lockNoticeLight` با «No suitable driver») ⇒ `e10c71e` (ثبت درایور sqlite-jdbc در سندباکس) + `4ace0b2` (سه اصلاح تصویری؛ run 51465390619 هر دو ✅).
- `d0e1102` (هم‌ترازی عمودی 144؛ run 51467060368: APK ❌ گذرا — 429 «Too Many Requests» Maven Central هنگام دریافت `nativeruntime-dist-compat` Robolectric، پیش از اجرای آزمون؛ توکن اجازهٔ rerun ندارد ⇒ push مستندات اجرای دوباره بود) ⇒ `0fe947d` (مستندات؛ run 51467903828 هر دو ✅، artifact ستون دوم جدول).
- `c6f65a7` (رنگ جعبهٔ تاریخ فرم پرداخت در روشن) + commitهای مستندات `0c5272b` و پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-4b (بخش ۱): روش «چک صیادی» در فرم سند (۲۰۲۶-۱۲-۲۵)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`transactions` با ستون‌های چک)؛ `kv_store` نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود. مرجع رفتار: شاخهٔ `zt = _ === "check" && k !== "transfer"` در `Vq` (`067-inline.js`): حساب سیستمی `Kt` «اسناد دریافتنی/پرداختنی»، خطاهای `nt`، رکورد `Xs` با شیء `check`، `lr(Rt(), n)` دکمه‌های «+۱/۲/۳/۶ ماه»، `$q`/`Pq`؛ لایه‌ها: 094 (حساب‌های سیستمی)، 096 (سررسید خالی ⇒ امروز، برداشتن نشان «چک صادرشده» در دریافتی)، 110 (پنهان کردن کادر وضعیت، «بانک و شعبه صادرکننده چک» `required` در دریافتی)، 115 (برچسب «تاریخ سررسید چک *»، کپی کادر وضعیت زیر «گزینه‌ها و امکانات بیشتر»)، 136 (بی کارمزد در فرم چک)، 235 (ظاهر نشان سررسید).

- **دامنه:** `CheckDraft`، `CheckFormRules` (`applies`، `systemAccount`، `validate`، `build`، `quickDue`، `dueBadge`، `statusLabel`)؛ `AddTransactionRules.validateAny/buildAny` شاخهٔ سوم (چک) و میانبر سند چک با `from` = حساب سند (`AddTransactionUseCase`). سند چک تازه همیشه «در جریان» است (کادر وضعیت پنهان؛ پایین)؛ حساب سند = حساب سیستمی و `linkedBank` = بانک دسته‌چک (پرداختی) یا تهی (دریافتی).
- **رابط:** زبانهٔ «عادی (نقد / واریز بانکی) / چک صیادی» (پنهان در مرکب و انتقال؛ قفل در ویرایش و فرم اصلاحی)، زیرعنوان «… (با چک صیادی)»، «مبلغ چک»، ردیف دوم «مسیر حساب‌ها» = جعبهٔ غیرفعال حساب واسط با نشان «در جریان» (در دریافتی با زیرعنوان «حساب واسط تا زمان وصول یا پاس‌شدن»)، بخش «مشخصات چک صیادی» (نشان «چک صادرشده (پرداختی)»، «تاریخ سررسید چک *» با نشان «سررسید: …»، روز قبل/بعد بی سقف، انتخابگر تاریخ، «+N ماه»، «شماره سریال چک *»، «شناسه ۱۶ رقمی صیاد (اختیاری)» با سقف ۱۶، «حساب بانکی صاحب دسته‌چک *» با انتخابگر «انتخاب بانک دسته چک» فقط گروه bank یا «بانک و شعبه صادرکننده چک (الزامی)»)، «تصویر چک»؛ اتصال پیش‌نمایش در `NativeMigrationPreviewActivity`.
- **آزمون‌ها:** `CheckFormRulesTest` (تفاضلی در برابر کد واقعی `Vq`: مولد `tools/js/native-check-form-fixtures.cjs`، fixture `app/src/test/resources/transactions/js-check-form-fixtures.json`، تازگی `tests/native-check-form-fixtures.test.cjs`)، `CheckFormViewModelTest`، `CheckFormScreenshotTest` (`check-form-{expense,section,income-section,errors}-{dark,light}`). هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B85** | 110 «بانک و شعبه صادرکننده چک» چک دریافتی را فقط با `required` مرورگر الزامی می‌کند. | فقط حباب اعتبارسنجی مرورگر دیده می‌شود: نه پیام درون‌فرم، نه خطاهای دیگر فرم؛ `Vq` خودش خطایی ندارد. | خطای `checkIssuerBank` در فهرست `nt` (پیش از تاریخ) با پیام درون‌فیلد؛ فقط رشتهٔ خالی (مثل `required`). |

شمارهٔ بعدی اشکال WebView پس از بخش ۱: **B86** (B86–B89 در بخش ۲ مصرف شدند؛ پس از C-4b: **B90**).

#### کادر «وضعیت چک» — تصمیم مالک (۲۰۲۶-۱۲-۲۵)
- 115 قصد دارد کادر «وضعیت چک» را زیر «گزینه‌ها و امکانات بیشتر» نشان دهد، ولی کپی را از کادری می‌سازد که 110 پیش‌تر `display:none` کرده؛ پس در WebView کپی هم پنهان است و کاربر نمی‌تواند سند چک تازه را «وصول شده» (یا وضعیت دیگر) ثبت کند (مرجع `check-form-more-dark` کادر را نشان نمی‌دهد؛ `check-form-status`/`check-form-cleared-*` با کلیک برنامه‌ای روی کپی پنهان گرفته شده‌اند).
- **تصمیم مالک:** کادر در Native **پنهان می‌ماند، مثل WebView (اسکریپت‌های 110/115)**؛ سند چک تازه همیشه «در جریان» است. این یک **مورد باز برای بازبینی مالک پس از همهٔ فازهاست** (در `WORKER-RULES.md`) و شمارهٔ B ندارد. شاخهٔ «وصول شده» در دامنه پیاده و آزموده شده و فقط نمایش آن منتظر بازبینی است.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/check-form.cjs`، seed تراکنش‌ها، امروز ۱۴۰۵/۰۹/۱۶، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/check-form-*`. مقایسه با artifact `native-screenshots` run 51675913927 (`84d8876`)، |ΔCy| متن‌های هم‌نام (dp): `check-form-expense` تیره/روشن بیشینه ۱٫۸، میانگین ۰٫۵. نماهای `section`/`income-section`/`errors` در مرجع اسکرول‌شده‌اند (سربرگ و دکمهٔ ثبت چسبان)؛ پس از کم کردن جابه‌جایی اسکرول بدنه ≤ ۲٫۷. تنها اختلاف: زیرعنوان «حساب واسط تا زمان وصول یا پاس‌شدن» جعبهٔ حساب واسط در چک **دریافتی** دیده می‌شود (جعبهٔ ۵۶٫۴ به‌جای ۵۰٫۸، نام و نشان در سطر ۱۵) و Native آن را نداشت ⇒ در commit بعدی افزوده شد (`CheckFormUi.systemHint`). نماهای `more`/`status`/`cleared-*` فقط برای پرسش بالا نگه داشته شده‌اند.

#### commitها و CI
- `84d8876` (دامنه + رابط + آزمون‌ها؛ run 51675913927: APK ✅).
- `6131910` (زیرعنوان جعبهٔ حساب واسط چک دریافتی + مستندات؛ run 51677458092 هر دو job ✅).


## فاز C — C-4b (بخش ۲): نوشتن‌های «پیامبانک هوشمند» (۲۰۲۶-۱۲-۲۵)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db`: صندوق در `bank_sms` (جایگاه `position`)، سند تازه در `transactions`، الگوهای سفارشی در `stored_values` با همان کلید WebView `hesabno:payambank:custom_patterns`؛ `kv_store` نوشته نمی‌شود و `hesabno:currency` خوانده نمی‌شود (برچسب ریال). مرجع رفتار: دست‌گیره‌های `zq` در `067-inline.js` (`ne` نوع، `F` وضعیت، `le` حذف، `Pe` پاک‌سازی با پنجرهٔ 004، `ou` نمونه‌ها، `xe`/`Fe` ثبت سند، `Ce` افزودن پیامک تحلیل‌شده، `ge`/`Ae` الگو، `A` ساخت الگو از پیامک ناشناخته)، پارسر `005c-bank-sms-library.js` (`HnBankSmsLibrary`) و `T1` (الگوی سفارشی پیش از کتابخانه)، مسیر 119.

- **وصل شد:** کلیدهای «واریز/پرداخت» و وضعیت («در انتظار ثبت» ⇄ «ثبت شده»)، حذف پیامک، «خالی کردن صندوق» (پنجرهٔ 004 «آیا از پاک‌سازی …»)، «بارگذاری پیامک‌های تستی شتاب» (B87)، «ثبت تراکنش» ⇒ فرم سند پیش‌پر (`J(type, {amount, from})`؛ حساب منطبق با قاعدهٔ مالک (۱۰): `bankName` برابر ترجیح دارد، تساوی ⇒ هیچ و پیام «حساب مرتبط و یکتا پیدا نشد…»؛ مبلغ غیرعددی ⇒ مبلغ خالی) و «ثبت شده» شدن پیامک فقط پس از ثبت موفق (B86)؛ زبانهٔ «پردازش و تست پیامک» (متن، «چسباندن از حافظه»، «پاک کردن متن و نتیجه»، چهار نمونهٔ آماده، کارت نتیجه با کلید نوع، حساب منطبق، «افزودن به صندوق پیامبانک»/«ثبت مستقیم تراکنش»، کادر کهربایی «این پیامک با الگوهای فعلی …» با «ارسال پیامک و ساخت الگوی هوشمند جدید»)؛ زبانهٔ «الگوهای پیامک» (فرم «ثبت و آموزش الگوی جدید …» با انتخابگر تمام‌صفحهٔ بانک و جست‌وجو، روش تشخیص نوع، کلمات کلیدی، پیامک نمونه، خطای کلمهٔ کلیدی، حذف الگو، فهرست «بانک‌های دارای نمونهٔ داخلی»).
- **وصل نشد:** «دریافت از گوشی» (خواندن پیامک گوشی، گام ۷ نقشهٔ راه؛ `PayambankUnwiredAction.FETCH_FROM_PHONE`).
- **کد:** دامنه `BankSmsParser` (درگاه 005c/`T1`)، `SmsBankCatalog`، `BankSmsWriteRules`، `EditBankSmsUseCase`، مدل‌های `ParsedSms`/`SmsPattern`/`SmsPatternDraft`/`SmsPatternWrite`/`BankSmsRegistration`/`BankSmsWrite`؛ داده `SmsPatternRepositoryImpl` + `SmsPatternJsonMapper`؛ رابط `PayambankWriteViews`، `PayambankWritePalette`، `PayambankViewModel`؛ اتصال پیش‌نمایش در `NativeMigrationPreviewActivity` (فرم ثبت سند از پیامک به «پیامبانک هوشمند» برمی‌گردد).
- **آزمون‌ها:** `BankSmsWriteRulesTest` و `BankSmsParserTest` (تفاضلی در برابر کد واقعی `zq`/005c/`T1`/`_0`/`ou`: مولد `tools/js/native-payambank-write-fixtures.cjs`، fixture `app/src/test/resources/payambank/js-payambank-write-fixtures.json`، تازگی `tests/native-payambank-write-fixtures.test.cjs`؛ B87/B88/B89 صریح)، `PayambankWriteViewModelTest` (B86/B87)، `PayambankActionsScreenshotTest` (`payambank-{clear-confirm,analyzer,analyzer-match,analyzer-nomatch,analyzer-unknown,patterns,pattern-form,pattern-invalid,pattern-banks}-{dark,light}`). هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B86** | شناسهٔ پیامک «ثبت تراکنش» (`ee(Le)` = `B`) فقط پس از ثبت موفق پاک می‌شود. | اگر کاربر فرم را بی‌ثبت ببندد، `B` می‌ماند و نخستین سند تازهٔ بعدی (حتی از خانه) همان پیامک را «ثبت شده» می‌کند. | پیامک در انتظار با بسته شدن فرم همیشه فراموش می‌شود و فقط ثبت موفق همان فرم آن را علامت می‌زند (`PayambankViewModel.formClosed`). |
| **B87** | «بارگذاری پیامک‌های تستی شتاب» `ae(ou())` را اجرا می‌کند، ولی 009 صندوق را همیشه ذخیره‌شده نگه می‌دارد و `ou()` همان صندوق فعلی را برمی‌گرداند. | هیچ نمونه‌ای افزوده نمی‌شود و پیام «… با موفقیت بازنشانی شدند» دروغ است. | سه نمونهٔ `ou()` که در صندوق نیستند (نه شناسه نه متن) به ابتدای صندوق افزوده می‌شوند و پیامک‌های کاربر می‌مانند. |
| **B88** | `ne`/`F` همهٔ پیامک‌های هم‌شناسه یا هم‌متن را تغییر می‌دهند (پیامک‌های بی‌شناسه همه با هم، `undefined === undefined`)؛ `le` پیامک بی‌شناسه را حذف نمی‌کند. | لمس یک پیامک پیامک‌های دیگر را تغییر می‌دهد و حذف پیامک بی‌شناسه کاری نمی‌کند. | فقط پیامک لمس‌شده (جایگاه آن) تغییر/حذف می‌شود؛ `Fe` فقط همان پیامک ثبت‌شده و حذف الگو فقط الگوی لمس‌شده. |
| **B89** | `ge` پیامک نمونهٔ الگو را بی بررسی تکرار به صندوق می‌افزاید (`Ce` تکرار هم‌متن را رد می‌کند). | هر ذخیرهٔ دوبارهٔ الگو یک پیامک تکراری به صندوق می‌افزاید. | پیامک هم‌متن موجود دوباره افزوده نمی‌شود. |

شمارهٔ بعدی اشکال WebView: **B90** (B85–B89 همه در C-4b مصرف شدند).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/payambank-actions.cjs` + `seeds/payambank-actions.cjs`، امروز ۱۴۰۵/۰۹/۲۰، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/payambank-*` (۹ نما × تیره/روشن). مقایسه با `text-delta.py` (|ΔCy| متن‌های هم‌نام، dp):

| نما (تیره/روشن) | پیش از اصلاح (`b38f091`، run 51705286778) بیشینه / میانگین | پس از اصلاح (`43bad93`، run 51708069255) بیشینه / میانگین |
|---|---|---|
| `clear-confirm` | ۰٫۷ / ۰٫۵ | ۰٫۷ / ۰٫۵ |
| `analyzer` | ۸٫۲ / ۳٫۸ | ۰٫۵ / ۰٫۳ |
| `analyzer-match` | ۲۸٫۷ / ۹٫۷ (روشن ۸٫۱) | تیره ۱٫۶ / ۰٫۷؛ روشن ۲۴٫۱ / ۶٫۶ (پایین) |
| `analyzer-nomatch` | ۸٫۱ / ۴٫۰ | ۲۴٫۳ / ۷٫۳ (پایین؛ بالای کارت نتیجه ≤ ۰٫۷) |
| `analyzer-unknown` | ۸٫۱ / ۴٫۲ | ۱٫۱ / ۰٫۴ |
| `patterns` | ۵٫۲ / ۱٫۲ | ۱٫۱ / ۰٫۴ |
| `pattern-form`، `pattern-invalid` | ۱۵٫۹ / ۶٫۳ | ۱٫۴ / ۰٫۴ |
| `pattern-banks` (فقط ۸۷۳dp دیدنی) | ۱٫۶ / ۱٫۱ | ۱٫۶ / ۱٫۱ |

اصلاح‌های تصویری (`7668292`، `c2ea9b3`، `43bad93`): (۱) بندها، برچسب‌های فرم الگو و سطرهای کارت الگو اکنون جعبهٔ سطر CSS دارند (`webLineBox`)؛ پیش‌تر هر برچسب ۱۷٫۶۷ به‌جای ۱۵ بود (رانش تجمعی تا ۱۵٫۹ در فرم) و زیرعنوان زبانهٔ تحلیل با «…» یک‌خطی می‌شد (عنوان ۶٫۴ پایین‌تر). (۲) سربرگ کارت نتیجه مثل `flex flex-wrap justify-between` است: مبلغ اگر جا نشود به سطر دوم می‌رود (پیش‌تر «۴۵۰،…» بریده می‌شد). (۳) فاصلهٔ جعبهٔ سطر inline زیر textareaها (تحلیل ۸٫۵، فرم الگو ۴٫۹) و فاصلهٔ اضافهٔ ۷٫۵ کارت الگوی دارای پیامک نمونه. (۴) متن پیامک نمونهٔ کارت الگو مثل CSS فاصله‌ها/سطرهای تازه را یکی می‌کند (دو سطر پیوسته به‌جای «… ۵۵…»).

**تفاوت‌های شناخته‌شده (عمدی):**
- **مبلغ کارت نتیجهٔ تحلیل:** اسکریپت 240 در WebView مبلغ را تا ۷–۸px کوچک می‌کند (`fs=7px` در مرجع)؛ Native آن را خوانا ۱۵px (Black، tnum) در همان جعبهٔ سطر ۱۵px می‌کشد. پیامد: هر جا مبلغ ۷px در WebView کنار نام بانک و کلید نوع جا می‌شود ولی ۱۵px نمی‌شود (`analyzer-nomatch` هر دو تم، `analyzer-match-light`)، Native مبلغ را به سطر دوم می‌برد و هرچه زیر سربرگ است ~۲۲٫۵dp (سطر ۱۵ + فاصلهٔ ۷٫۵) پایین‌تر است؛ در `analyzer-match-dark` مرجع هم سطر دوم دارد و ≤ ۱٫۶ است.
- متن جای‌خالی (placeholder) ورودی‌ها در مرجع حدود ۱۴٪ باریک‌تر از Native کشیده شده (مقدار تایپ‌شدهٔ همان ورودی‌ها هم‌عرض است؛ قاعدهٔ CSS اندازهٔ placeholder برای این ورودی‌ها پیدا نشد) ⇒ ثبت شد، اصلاح نشد.
- برچسب‌های تکه‌تکهٔ زبانه‌ها و دکمه‌ها (`صندوق پیامک‌ها`، `پاک کردن متن و نتیجه`، نمونه‌ها) در dump مرجع جعبهٔ دکمه/پدر را دارند ⇒ فقط Δ افقی بی‌معنا؛ عمودی ≤ ۰٫۷.

#### commitها و CI
- `b38f091` (دامنه + داده + رابط + آزمون‌ها + مرجع‌ها؛ run 51705286778 هر دو job ✅).
- `7668292` (اصلاح تصویری؛ run 51706779739: APK ❌ کامپایل — `FlowRow` بی `@OptIn(ExperimentalLayoutApi)`) ⇒ `c2ea9b3` (run 51707173550 هر دو job ✅) ⇒ `43bad93` (فاصله‌های textarea و کارت الگو؛ run 51708069255، artifact ستون سوم جدول).
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.


## فاز C — C-5: نوشتن‌های صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» (۲۰۲۶-۱۲-۲۵)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`loans`، `installments`، `transactions`؛ جایگاه `position` مثل ترتیب آرایهٔ WebView). مرجع رفتار: کنش‌های `Sq` در `067-inline.js` (`Xt` «تایید و ثبت پرداخت قسط»، `Lt` «تایید لغو پرداخت»، `zt` «تایید دریافت و واریز به حساب»، `Et` «حذف کامل»)، `onAddTransaction` لایهٔ `wrapPaymentJsx` (شمارهٔ سند `max + 1`، عنوان = شرح، «شرح / توضیحات» و پیوست فیش)، `hasLinkedTransactions` و پیام‌های قفل اسکریپت 194، `__hesabnoTransactionDateAfterFiscalEnd`/`__hesabnoFiscalDateLimitMessage`.

- **وصل شد:** «پرداخت» ردیف قسط ⇒ فرم تمام‌صفحهٔ پرداخت قسط (تاریخ با سقف امروز و انتخابگر، حساب پرداخت‌کننده با پیش‌فرض `Oe[0]`، «شرح / توضیحات»؛ سند هزینه «پرداخت قسط N از M …» با `loanId`/`installmentId`، سرفصل بر پایهٔ نوع وام، وام پس از آخرین قسط `completed`، پیام «سند شماره #N با موفقیت ثبت شد ✓»؛ نگهبان `Xt`: قسط پرداخت‌شده یا سند هزینهٔ پیوستهٔ موجود ⇒ بی‌تغییر)؛ «لغو پرداخت» (پنجرهٔ تایید؛ حذف اسناد هزینهٔ پیوسته، قسط ⇒ «در انتظار پرداخت»، وام ⇒ `active`)؛ «ثبت دریافت وجه قرعه‌کشی» (`zt`: مبلغ کل، تاریخ، حساب واریز؛ سند درآمد «دریافت کل وجه قرعه‌کشی …» با سرفصل «دریافت سهم قرعه‌کشی خانگی»)؛ «حذف» (پنجرهٔ «حذف کامل»، وام و اقساط آن) با قفل 194؛ دکمهٔ ویرایش وام دارای سند پیوسته ⇒ پنجرهٔ قفل 004 (کارت سایه‌دار CSS `0 10px 40px rgba(0,0,0,.3)`).
- **وصل نشد (⇒ C-5b):** فرم افزودن/ویرایش وام یا خرید اقساطی («ثبت وام/قسط جدید»، دکمهٔ ویرایش وام آزاد، «ثبت نخستین …» حالت خالی).
- **کد:** دامنه `LoanWriteRules`، `EditLoansUseCase`، مدل‌های `LoanDocumentDraft`/`LoanDocumentRef`/`LoanWriteOutcome`/`LoanWritePlan`/`LoanWriteSnapshot`، درگاه `LoanWriteRepository`؛ داده `LoanWriteRepositoryImpl` + `LoanWriteMapper`؛ رابط `LoanDialogs`/`LoanDialogsUi`، `LoansViewModel`؛ اتصال پیش‌نمایش در `NativeMigrationPreviewActivity`.
- **آزمون‌ها:** `LoanWriteRulesTest` (تفاضلی در برابر کد واقعی `Sq`/`wrapPaymentJsx`/194: مولد `tools/js/native-loan-write-fixtures.cjs`، fixture `app/src/test/resources/loans/js-loan-write-fixtures.json`، تازگی `tests/native-loan-write-fixtures.test.cjs`؛ B90/B92 صریح)، `LoanWriteRepositoryImplTest` (SQLite واقعی)، `LoanActionsViewModelTest`، `LoanActionsScreenshotTest` (`loan-{pay,cancel,lottery,delete,locked}-{dark,light}`). هیچ آزمونی حذف یا سست نشد؛ در `9894734` آزمون تصویری پرداخت به‌جای یک تطابق «قسط ۶ از ۱۲» دست‌کم دو تطابق (ردیف و پنجره) را می‌خواهد (سخت‌تر، نه سست‌تر).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B90** | اگر تاریخ سند پرداخت قسط یا دریافت قرعه بعد از پایان سال مالی فعال باشد، `Fe` فقط سند را رد می‌کند ولی `Xt`/`zt` قسط را «پرداخت‌شده» یا وجه قرعه را «دریافت‌شده» علامت می‌زنند. | قسط پرداخت‌شده یا قرعهٔ دریافت‌شده بی سند حسابداری می‌ماند و دفترکل با صفحهٔ وام ناهمخوان می‌شود. | کل کنش رد می‌شود (`LoanWriteOutcome.Refused`)، هیچ چیز نوشته نمی‌شود و پیام `__hesabnoFiscalDateLimitMessage` نشان داده می‌شود. |
| **B91** | تاریخ دریافت وجه قرعه در `zt` کادر متن آزاد است. | تاریخ نامعتبر یا ناقص پذیرفته و در وام و سند ذخیره می‌شود. | همان جعبه انتخابگر تقویمی را باز می‌کند (تاریخ همیشه معتبر). |
| **B92** | قفل 194 وامِ کارت را با متن کارت (نام) پیدا می‌کند. | با نام تکراری یا نامی که درون نام دیگر است، قفل روی وام دیگری سنجیده می‌شود و ویرایش/حذف وام دارای سند جا می‌افتد (یا وام آزاد قفل می‌شود). | قفل روی همان کارت لمس‌شده (جایگاه وام) سنجیده می‌شود. |

شمارهٔ بعدی اشکال WebView: **B93**.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/loans-actions.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/loan-*` (۵ نما × تیره/روشن). مقایسه با `text-delta.py` (|ΔCy| متن‌های هم‌نام، dp) روی artifact `native-screenshots`:

| نما | بیشینه / میانگین | commit / run |
|---|---|---|
| `cancel` | ۰٫۹ / ۰٫۵۹ | `c25d55e` / 51712938834 |
| `delete` | ۰٫۹ / ۰٫۶۲ | `c25d55e` / 51712938834 |
| `locked` | ۰٫۷ / ۰٫۴۱ | `c25d55e` / 51712938834 (سایهٔ کارت در `9894734`) |
| `lottery` | ≤ ۰٫۷ (متن‌های جفت‌شده) | `c25d55e` / 51712938834 |
| `pay` (فقط گره‌های فرم تمام‌صفحه؛ صفحهٔ زیر آن در درخت معنایی کنار گذاشته شد) | ۰٫۶ / ۰٫۲۹ (۱۷ متن جفت‌شده، هر دو تم) | `cf869a9` / 51854977025 |

**تفاوت‌های شناخته‌شده:**
- `lottery`: شکست سطر متن توضیح در یک واژه فرق دارد («به» در WebView ته سطر اول، در Native سر سطر دوم)؛ ارتفاع پنجره یکی است.
- جعبهٔ ایموجی 🏷️ در مرجع خالی است (فونت ایموجی در Chromium headless نیست) ⇒ فقط مرکز عمودی سنجیده شد (۰٫۲)؛ لبه‌های افقی آن و دکمهٔ «تایید و ثبت پرداخت قسط» (جعبهٔ دکمه در dump مرجع) بی‌معنا هستند.
- `pay`: متن جای‌خالی «توضیحاتی درباره این پرداخت بنویسید...» در dump مرجع نیست (placeholder) ⇒ جفت نشد؛ در تصویر هم‌جا است. دستگیرهٔ تغییر اندازهٔ textarea فقط در WebView.

#### commitها و CI
- `c25d55e` (دامنه + داده + رابط + آزمون‌ها + مرجع‌ها؛ run 51712938834: APK ❌ فقط `LoanActionsScreenshotTest.payDark/payLight` — «قسط ۶ از ۱۲» هم در ردیف و هم در پنجره است).
- `9894734` (آزمون پرداخت ≥ ۲ تطابق؛ سایهٔ کارت قفل 004؛ run 51714097190: APK ❌ گذرا — ۲۹۴ آزمون Robolectric با `MavenArtifactFetcher` / `IOException` در دریافت android-all از Maven Central، نه از تغییر کد).
- `cf869a9` (مستندات، اجرای دوباره؛ run 51854977025: APK ✅ — artifact مقایسهٔ `pay`).
- commit مستندات پایانی (عدد مقایسهٔ `pay`)؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-5b: فرم افزودن/ویرایش وام و خرید اقساطی (۲۰۲۶-۱۲-۲۶)

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`loans`، `installments`، `transactions`). مرجع رفتار: کامپوننت `_q` در `067-inline.js` (مقداردهی اولیهٔ «ثبت وام جدید» / «ثبت قسط جدید» و ویرایش، پیش‌فرض حساب‌های خالی، قسط خودکار، پیش‌نمایش زمان‌بندی، «توجه حسابداری»، پیام‌های ارسال `we` و حلقهٔ فیلدهای نامعتبر) و کنش‌های `Sq`: `yt` (وام تازه + اسناد هنگام ذخیره: واریز وام، کارمزد اولیه، پیش‌پرداخت خرید) و `gt` (ویرایش با بازسازی زمان‌بندی؛ اقساط پرداخت‌شدهٔ هم‌شماره می‌مانند). اسناد مثل C-5 از `onAddTransaction` لایهٔ `wrapPaymentJsx` (شمارهٔ `max + 1`) و نگهبان پایان سال مالی می‌گذرند.

- **وصل شد:** «ثبت وام جدید» / «ثبت قسط جدید» (زبانهٔ «خرید و اقساط») و «ثبت نخستین …» حالت خالی ⇒ `LoansViewModel.openAdd()`؛ دکمهٔ ویرایش وام آزاد ⇒ همان فرم با «ذخیره تغییرات» (وام دارای سند پیوسته همچنان پنجرهٔ قفل 004 از C-5)؛ بخش‌های مشخصات، پیش‌پرداخت، قرعه‌کشی («وضعیت و نوبت قرعه‌کشی»)، حساب بانکی و وضعیت واریز، کارمزد اولیه، «مبلغ وام قبلاً خرج شده است» با پنجرهٔ «توجه حسابداری»، اقساط و دوره، پیش‌نمایش؛ صفحه‌کلید مبلغ و انتخابگرهای حساب/تاریخ موجود.
- **یافته — اسکریپت‌های وصلهٔ مرده:** 112/113/114/128/137/193 فرم را با عنوان‌های قدیمی («ثبت وام بانکی و تسهیلات» / «ثبت خرید اقساطی کالا و خدمات») پیدا می‌کنند که 067 امروز نمی‌سازد ⇒ در WebView کنونی بی‌اثرند و پورت نشدند؛ تنها اثر زنده پنهان شدن «الگوهای پرکاربرد سریع» توسط 193 است (Native آن را نمی‌کشد). بازنویسی زمان‌بندی 112 به هر حال با ذخیرهٔ 067 برابر است (کل = قسط × تعداد). Native از `_q` در 067 و `yt`/`gt` پیروی می‌کند.
- **یافته — فیلد فروشنده:** فیلد فروشنده/طرف حساب خرید اقساطی در 067 هست ولی CSS 080 آن را پنهان می‌کند ⇒ Native هم آن را نمی‌کشد.
- **کد:** دامنه `LoanFormRules`، `EditLoansUseCase.openEditForm/submitForm`، مدل‌های `LoanFormAmounts`/`LoanFormDraft`/`LoanFormInvalid`/`LoanFormPreviewRow`/`LoanFormResult`/`LoanFormSections`؛ رابط `LoanFormScreen`/`LoanFormUi`/`LoanFormPalette`، تغییرات `LoansViewModel`/`LoansUiState`/`LoanDialogs`/`LoanDialogsUi`؛ پیش‌نمایش `NativeMigrationPreviewActivity` (افزودن و افزودن نخستین ⇒ `vm.openAdd()`).
- **آزمون‌ها:** `LoanFormRulesTest` (تفاضلی در برابر کد واقعی `_q`/`yt`/`gt`: مولد `tools/js/native-loan-form-fixtures.cjs`، fixture `app/src/test/resources/loans/js-loan-form-fixtures.json`، تازگی `tests/native-loan-form-fixtures.test.cjs`؛ B93/B94/B96 صریح)، `LoanWriteRepositoryImplTest` (SQLite واقعی)، `LoanFormViewModelTest` (صفحه‌کلید، انتخابگرها، «توجه حسابداری»، خطاها، ذخیره با اسناد، B93)، `LoanFormScreenshotTest` (`loan-form-{new,end,filled,filled-end,error,spent,spent-on,purchase,edit,lottery}-{dark,light}`). هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B93** | سندی که هنگام ذخیرهٔ وام ساخته می‌شود (واریز وام، کارمزد، پیش‌پرداخت) اگر بعد از پایان سال مالی فعال باشد، فقط همان سند رد می‌شود ولی وام و اقساط ذخیره می‌شوند. | وام «واریزشده» بی سند حسابداری می‌ماند و دفترکل با صفحهٔ وام ناهمخوان می‌شود. | کل ذخیره رد می‌شود، هیچ چیز نوشته نمی‌شود و پیام محدودیت سال مالی نشان داده می‌شود. |
| **B94** | وام با شناسهٔ غیرعددی: شناسهٔ اقساط تازه `a.id*100+n` = `NaN` ⇒ `null`. | همهٔ اقساط هم‌شناسه می‌شوند؛ پرداخت/لغو یک قسط روی دیگری اثر می‌گذارد. | شناسهٔ تازهٔ یکتا برای هر قسط. |
| **B95** | ویرایش، همهٔ وام‌های هم‌شناسه را با وام ویرایش‌شده جایگزین می‌کند. | با شناسهٔ تکراری، وام‌های دیگر بی‌صدا بازنویسی می‌شوند. | فقط همان وام لمس‌شده (جایگاه) جایگزین می‌شود. |
| **B96** | با «مبلغ وام قبلاً خرج شده است» بخش کارمزد پنهان می‌شود ولی کارمزد همچنان سنجیده (خطای فیلد پنهان)، ذخیره و سند کارمزد ساخته می‌شود. | خطای نادیدنی جلوی ذخیره را می‌گیرد یا سند کارمزد ناخواسته ثبت می‌شود. | کارمزد خاموش گرفته می‌شود. |
| **B97** | ویرایش وامی بی `installmentsCount`: `a.installmentsCount.toString()` خطای `TypeError` و فرم باز نمی‌شود. | وام‌های قدیمی/وارداتی ویرایش‌پذیر نیستند. | فرم با تعداد خالی باز می‌شود. |

شمارهٔ بعدی اشکال WebView: **B98**.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/loan-form.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، امروز ۱۴۰۵/۰۹/۱۹، seed بی‌حساب) در `docs/references/phaseC/loan-form-*` (۱۰ نما × تیره/روشن). مقایسه (|ΔCy| متن‌های هم‌نام فقط عناصر خود فرم، dp) روی artifact `native-screenshots`:

| نما | جفت‌شده | بیشینه / میانگین |ΔCy| (هر دو تم برابر) |
|---|---|---|
| `new` | ۲۶ | ۱٫۷ / ۰٫۹۹ |
| `end` | ۱۹ | ۰٫۴ / ۰٫۲۱ |
| `filled` | ۲۶ | ۲٫۹ / ۱٫۸۴ |
| `filled-end` | ۲۰ | ۰٫۹ / ۰٫۴۴ |
| `error` | ۲۴ | ۱٫۶ / ۰٫۸۹ |
| `spent` (پنجرهٔ «توجه حسابداری») | ۳ | ۰٫۹ / ۰٫۶۶ |
| `spent-on` | ۱۶ | ۰٫۷ / ۰٫۴۱ |
| `purchase` | ۲۴ | ۳٫۱ / ۲٫۰۲ |
| `edit` | ۲۷ | ۱٫۹ / ۱٫۱۱ |
| `lottery` | ۱۹ | ۲٫۳ / ۱٫۷۰ |

commit `1e0f433` / run 51866760759. سربرگ (آیکون و عنوان) ۰٫۴، دکمهٔ چسبان پایین ۰٫۳.

**تفاوت‌های شناخته‌شده:**
- حدود ۱٫۳dp از این عددها ساختگی است: جعبهٔ معنایی برچسب‌های ۱۱٫۲۵px در Native ۱۷٫۶۷dp است و در dump مرجع ۱۵px (لبهٔ بالا هم‌جا، متن وسط جعبه)؛ جابه‌جایی واقعی نوشته‌ها ≤ ~۱٫۶dp.
- در نماهای بلند (`filled`، `purchase`، `lottery`) رانش انباشتهٔ زیر ۱dp پس از هر بخش تا ته صفحه ~۱٫۵dp می‌شود (کارت پیش‌نمایش ~۲px پایین‌تر)؛ اندازه‌گیری شد و «بزرگ» نیست.
- جعبهٔ ایموجی سربرگ/آیکون و 🏷️ حساب در مرجع خالی است (فونت ایموجی در Chromium headless نیست).
- مقدار ورودی‌های مبلغ در dump مرجع نیست (value، نه گرهٔ متن) و مبلغ کارت پیش‌نمایش در مرجع دو span (عدد + «ریال») است ⇒ از جفت‌سازی کنار گذاشته شد (|Δ| > ۲۰ = جفت اشتباه).
- مقایسه فقط روی گره‌های خود فرم (زیر‌درخت لایهٔ تمام‌صفحه؛ صفحهٔ وام‌ها زیر آن کنار گذاشته شد).

#### معوق
- تصویر فیش فرم پرداخت قسط (از C-5 فقط نمایشی).
- انتخابگر نوع وام/خرید در فرم: مثل WebView نوع از زبانه/دکمهٔ آغاز تعیین می‌شود و فرم انتخابگر نوع ندارد (همان‌طور ماند).

#### commitها و CI
- `677a37e` (کد + آزمون‌ها + مرجع‌ها؛ run 51862577859: آزمون‌های رگرسیون ✅، APK ❌ گذرا — ۳۰۸ آزمون Robolectric با `MavenArtifactFetcher` / `IOException` در دریافت android-all، نه از تغییر کد).
- `e90e888` (مستندات؛ run 51863190353: APK ❌ گذرا — Maven Central `429 Too Many Requests` هنگام دریافت `nativeruntime-dist-compat-1.0.16.jar`).
- `adb9ea0` (مستندات؛ run 51864079961: آزمون‌های رگرسیون ✅، APK ❌ واقعی — ۱۲ آزمون `LoanFormScreenshotTest`: دکمهٔ «ثبت وام/قسط جدید» سربرگ و «ثبت اولین …» فقط `onUnwired` را صدا می‌زدند (نه `onAction`) پس فرم افزودن در پیش‌نمایش و آزمون باز نمی‌شد، و لایهٔ فرم با `clickable` کل فرم را در یک گرهٔ معنایی ادغام می‌کرد (اسکرول آزمون گره را نمی‌یافت). روی ARM با `GraphicsMode.LEGACY` موقت (فقط محلی، برگردانده شد) بازتولید و اصلاح شد).
- `1e0f433` (اصلاح بالا: هر دو دکمه از `onAction` با ترتیب ۱-؛ لایهٔ فرم با `pointerInput` لمس را می‌گیرد؛ run 51866760759: هر دو job ✅ — artifact مقایسه).
- `488f435` (مستندات این بخش) — run 52012700075: «Build debug APK» ❌ فقط با خطای گذرای Maven Central (429 Too Many Requests روی `robolectric:nativeruntime-dist-compat:1.0.16`)؛ تکرار با commit مستندات.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-7: نوشتن‌های «دوره‌ای و میانبرهای سریع» (۲۰۲۶-۱۲-۲۶)

> **وضعیت: ✅** (کد `54f5d79`، اصلاح‌ها `4658828`، `345ea79`). پس از ✅ شدن C-5b (ترتیب مالک C-5 → C-5b → C-7) روی `origin/kotlin` rebase و push شد؛ شماره‌های موقت B93–B103 به **B98–B108** تغییر کرد (همان ترتیب). پروژه‌ها/اعضای خانواده به **C-7b** جدا شد.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`recurring_rules`، `shortcuts` و برای «ثبت نوبت جاری» `transactions`؛ جایگاه `position` مثل ترتیب آرایهٔ WebView). مرجع رفتار: `067-inline.js` — فرم `Eq` (پیش‌فرض‌های `useEffect`، الگوهای `Cq`/`Ce`، «ثبت» `ge`)، صفحهٔ `Aq` (ذخیره `T`، توقف/فعال‌سازی `P`، حذف `I`، «ثبت نوبت جاری» `U` + `Fe` سال مالی)، تاریخ `xk`/`lr`/`ns`، و صفحهٔ `P9` (میانبر تازه `L9`، «ذخیره میانبر» `S`، جابه‌جایی `_`، کلید `z`، پنجرهٔ «حذف میانبر؟»).

- **وصل شد:** «تعریف جدید» و «تعریف اولین تراکنش دوره‌ای» ⇒ فرم تمام‌صفحهٔ `Eq` (سربرگ، الگوهای آماده، نوع هزینه/درآمد/انتقال، عنوان، مبلغ با صفحه‌کلید مبلغ 214، جعبه‌های `Oo` سرفصل/حساب/مقصد با لوگوی بانک و «کد N» و انتخابگر درختی `Mr`، جعبهٔ «زمان‌بندی دوره تکرار» با «دوره تکرار»، «روز ماه»/«فاصله تکرار»، «تاریخ شروع (شمسی)» با ردیف `B0` و انتخابگر تقویمی جلالی، «حداکثر دفعات اجرا»، جعبهٔ «نحوه ثبت و یادآوری»، توضیحات، پانویس چسبان «ثبت و فعال‌سازی …»/«ذخیره تغییرات …»؛ حلقهٔ صورتی پس از «ثبت» نامعتبر)؛ مداد کارت ⇒ «ویرایش تراکنش دوره‌ای»؛ دکمهٔ «متوقف/فعال»؛ سطل کارت (بی پنجرهٔ تایید، مثل WebView)؛ «ثبت نوبت جاری» (سند در ابتدای اسناد + قاعدهٔ بعدی در یک تراکنش، پیام کوتاه)؛ زبانهٔ میانبرها: «میانبر جدید»/مداد ⇒ فرم میانبر (درآمد/هزینه، عنوان، «پرداخت به/دریافت از»، «از حساب/به حساب» با × پاک‌کردن، مبلغ اختیاری با صفحه‌کلید، شرح، «انصراف»/«ذخیره میانبر»، «الزامی است»)، کلید «فعال در داشبورد»، «حرکت به بالا/پایین»، سطل ⇒ «حذف میانبر؟». `<select>`های «دوره تکرار» و «یادآوری قبل از سررسید» در Native برگهٔ گزینه‌اند (WebView فهرست بومی Android).
- **کد:** دامنه `RecurringWriteRules`، `ShortcutWriteRules`، `EditRecurringUseCase`، `EditShortcutsUseCase`، مدل‌های `RecurringFormDraft`/`RecurringFormErrors`/`RecurringTemplate`/`RecurringSaveResult`/`RecurringRegisterResult`/`ShortcutFormDraft`/`ShortcutFormErrors`/`ShortcutSaveResult`، درگاه‌های `RecurringWriteRepository`/`ShortcutEditRepository`؛ داده `RecurringWriteRepositoryImpl`، `ShortcutWriteRepositoryImpl` (اکنون `ShortcutEditRepository` هم)، `RecurringWriteMapper` و افزوده‌های `RecurringRuleDao`/`ShortcutDao`؛ رابط `RecurringOverlays`، `RecurringFormUi`، `RecurringAction` (جای `RecurringUnwiredAction`)، `RecurringViewModel`؛ `AppContainer` (`editRecurring`، `editShortcuts`) و `NativeMigrationPreviewActivity` (`RecurringHost` بیرون از `setContent`).
- **آزمون‌ها:** `RecurringWriteRulesTest` (تفاضلی در برابر کد واقعی 067: مولد `tools/js/native-recurring-write-fixtures.cjs`، fixture `app/src/test/resources/recurring/js-recurring-write-fixtures.json`، تازگی `tests/native-recurring-write-fixtures.test.cjs`؛ همهٔ اصلاح‌ها صریح)، `RecurringWriteRepositoryImplTest` (SQLite واقعی؛ درج/جایگزینی/حذف، «ثبت نوبت» با سند شماره‌دار در یک تراکنش، رد بی نوشتن، جابه‌جایی میانبر برابر WebView)، `RecurringActionsViewModelTest`، `RecurringActionsScreenshotTest` (`recurring-form-{new,invalid,transfer,bottom,edit}`، `recurring-after-register`، `shortcut-form-{new,invalid,edit}`، `shortcut-delete` × تیره/روشن؛ فقط CI). آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B98** | سند «ثبت نوبت جاری» (`U` ⇒ `Fe`) شمارهٔ سند ندارد. | سند بی شماره در فهرست/جست‌وجوی شماره و ارجاع‌ها گم می‌شود. | شمارهٔ سند بعدی (`ie`، کوچک‌ترین شمارهٔ آزاد) می‌گیرد. |
| **B99** | اگر امروز بعد از پایان سال مالی فعال باشد، `Fe` سند را رد می‌کند ولی `U` قاعده را جلو می‌برد (شمار اجرا، سررسید بعدی، «تکمیل‌شده»). | نوبت بی سند «اجرا شده» شمرده می‌شود. | هیچ چیز نوشته نمی‌شود و پیام سال مالی نشان داده می‌شود. |
| **B100** | قاعدهٔ بی `totalExecutions`: عنوان سند «(نوبت دوره‌ای NaN)» و شمار اجرا `NaN` (در JSON `null`). | دادهٔ خراب و متن بی‌معنا. | شمار گم‌شده صفر است (نوبت ۱). |
| **B101** | قاعدهٔ بی مبلغ عددی مثبت سند بی مبلغ/نامعتبر می‌سازد. | سند نامعتبر وارد دفتر می‌شود (قاعدهٔ مالک: Native ورودی نامعتبر نمی‌سازد). | «ثبت نوبت» رد می‌شود با پیام «مبلغ … معتبر نیست؛ ابتدا آن را ویرایش کنید.» |
| **B102** | توقف قاعدهٔ بی `status` (که فعال نمایش داده می‌شود) آن را «فعال» می‌کند. | دکمهٔ «متوقف» کاری نمی‌کند. | بی‌وضعیت مثل فعال ⇒ متوقف. |
| **B103** | ذخیره/توقف/حذف/«ثبت نوبت» قاعده و ذخیره/کلید/حذف میانبر با `id` انجام می‌شود. | قلم‌های هم‌شناسه (دادهٔ قدیمی/واردشده) همه با هم تغییر یا حذف می‌شوند. | فقط همان قلم لمس‌شده (جایگاه آن). |
| **B104** | «ذخیره تغییرات» قاعده را با رکورد فرم جایگزین می‌کند. | `project` و کلیدهای ناشناخته (مثل رنگ) از دست می‌روند. | کلیدهای خارج از فرم از قاعدهٔ قبلی می‌مانند. |
| **B105** | مداد قاعدهٔ بی مبلغ: `o.amount.toLocaleString()` فرم را از کار می‌اندازد. | قاعده ویرایش‌پذیر نیست (صفحه خطا). | مبلغ خالی و بقیهٔ کلیدهای گم‌شده با پیش‌فرض فرم تازه. |
| **B106** | میانبر قدیمی با مبلغ عددی (`amount: 50000`): «ذخیره میانبر» با `trim is not a function` از کار می‌افتد. | میانبر ویرایش‌پذیر نیست. | مبلغ عددی رشتهٔ ارقام گرفته و رشته ذخیره می‌شود. |
| **B107** | انتقال دوره‌ای بی حساب مقصد یا با مقصد برابر مبدأ ذخیره می‌شود. | «ثبت نوبت» سند انتقال نادرست می‌سازد. | فرم نامعتبر (حلقهٔ صورتی جعبهٔ مقصد). |
| **B108** | تغییر نوع (و باز کردن فرم تازه پس از نوع «درآمد») سرفصل را نگه می‌دارد. | قاعدهٔ درآمد با سرفصل هزینه (یا برعکس). | سرفصل نامتناسب با نخستین سرفصل فعال همان گروه عوض می‌شود؛ فرم تازه همیشه هزینه با سرفصل هزینه. |

شمارهٔ بعدی اشکال WebView: **B109**.

#### پرسش باز برای مالک (رفتار WebView نگه داشته شد)
- **نخستین سررسید = یک دوره پس از «تاریخ شروع»** (`xk(I, k, _)` در `ge`): قاعده‌ای با شروع امروز نخستین سررسیدش ماه/هفتهٔ بعد است، نه همان روز. Native همین را نگه داشت؛ اگر مالک می‌خواهد نخستین سررسید خودِ تاریخ شروع باشد، تصمیم لازم است.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/recurring-actions.cjs` + seed `seeds/recurring-actions.cjs` روی fixture ساختگی `recurring/recurring-actions.json`، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`، ساعت ۱۴۰۵/۰۹/۲۰) در `docs/references/phaseC/recurring-*`/`shortcut-*` (۱۰ نما × تیره/روشن). مقایسه با `formdelta.py` (|ΔCy| مرکز عمودی گره‌های متنی هم‌متن، فقط گره‌های خود فرم/پنجره؛ صفحهٔ زیر لایه کنار گذاشته شد) روی artifact `native-screenshots` و کنار هم گذاشتن تصویرها. تیره و روشن عددهای یکسان دادند:

| نما | گره جفت‌شده | بیشینه / میانگین (dp) |
|---|---|---|
| `recurring-form-new` | ۳۴ | ۵٫۴ / ۱٫۱۰ |
| `recurring-form-invalid` | ۳۴ | ۵٫۴ / ۱٫۱۰ |
| `recurring-form-transfer` | ۳۶ | ۵٫۶ / ۱٫۳۰ |
| `recurring-form-bottom` | ۲۲ | ۳٫۴ / ۰٫۷۰ |
| `recurring-form-edit` | ۲۴ | ۵٫۴ / ۱٫۶۳ |
| `recurring-after-register` | ۳۴ | ۱٫۳ / ۰٫۶۶ |
| `shortcut-form-new` | ۱۸ | ۱٫۰ / ۰٫۴۱ |
| `shortcut-form-invalid` | ۲۱ | ۱٫۰ / ۰٫۳۷ |
| `shortcut-form-edit` | ۱۹ | ۱٫۰ / ۰٫۴۱ |
| `shortcut-delete` | ۴ | ۰٫۴ / ۰٫۲۲ |

عددها از run 51999231724 روی `345ea79` (artifact 17932611007)؛ run نخست 51869517648 روی `54f5d79` (artifact 17881855625) و run 51997698350 روی `4658828` (artifact 17931022898). بیشینهٔ ۵٫۴–۵٫۶ (و ۳٫۲–۳٫۴ «کد N») فقط جعبهٔ حساب (`Oo`) است: در WebView نام و نشان بانک هم‌خط‌اند و جعبهٔ معنایی آن‌ها چند dp بالاتر گزارش می‌شود؛ در تصویر کنار هم جابه‌جایی نوشته ~۳dp است (زیر آستانه، اصلاح نشد). بقیهٔ گره‌ها ≤ ~۲٫۷dp.

**اصلاح‌ها پس از مقایسه (`4658828`، `345ea79`):**
- **فرم ویرایش با اسکرول فرم قبلی باز می‌شد:** `RecurringFormPage` و `ShortcutFormPage` در همان جای ترکیب می‌ماندند و `rememberScrollState` فرم قبلی (بستن و باز کردن در یک قاب) در فرم تازه می‌ماند؛ «ویرایش تراکنش دوره‌ای» ~۲۴۷dp پایین‌تر از بالا باز می‌شد. اکنون هر فرم با `key(editingPosition)` تازه ساخته می‌شود و از بالا شروع می‌کند.
- **آزمون `recurring-form-bottom`** فقط تا برچسب «توضیحات …» اسکرول می‌کرد (~۵۵dp کمتر از مرجع که `form.scrollTop = scrollHeight` دارد)؛ اکنون با `ScrollBy` تا ته فرم.
- **مرجع `recurring-after-register`** با `textButton` آخرین «ثبت نوبت جاری» (کارت آخر) را می‌زد، نه کارت اول (همان که آزمون Native می‌زند)؛ اسکریپت با `firstButton` اصلاح و این نما دوباره گرفته شد (اکنون اجارهٔ خانه «۱۴۰۵/۱۰/۰۱» و «اجرا شده: ۴ از ۱۲» در هر دو).
- **پایین فرم دوره‌ای ~۴–۵dp بالاتر از مرجع** (run 51997698350): فاصلهٔ پایین ستون اسکرول ۱۸٫۷۵ بود؛ در WebView پانویس چسبان داخل فرم (`pb-0`) و فاصله تا آن `space-y-4` = ۱۵ است. اکنون ۱۵dp (`345ea79`).

**تفاوت‌های شناخته‌شده:**
- در مرجع `recurring-form-invalid`/`transfer` کادر مبلغ خالی حلقهٔ صورتی ندارد (لایهٔ صفحه‌کلید 212/214 کلاس‌ها را بازنویسی می‌کند) ولی کد `Eq` آن را می‌خواهد؛ Native حلقه را نشان می‌دهد.
- `<select>`های «دوره تکرار» و «یادآوری قبل از سررسید» در Native برگهٔ گزینه‌اند (WebView فهرست بومی Android).
- لایه‌های فرم/برگه/پنجره لمس را با `pointerInput` می‌گیرند نه `clickable` (همان اصلاح C-5b `1e0f433`) تا کل فرم یک گرهٔ معنایی ادغام‌شده نشود.
- «حداکثر دفعات اجرا» هنگام بازکردن ویرایش در WebView ارقام لاتین (`String(maxExecutions)`) و پس از تایپ ارقام فارسی (`te`) دارد؛ Native همیشه فارسی.
- بنر «N تراکنش دوره‌ای آماده ثبت …» و شمارندهٔ «هزینه‌ها (N)» پس از ثبت در WebView ۳ و ۷ و در Native ۲ و ۶ است: همان اصلاح‌های ۴ و ۶/۷ بخش ۳ (شمارندهٔ فیلتر = فهرست؛ قاعدهٔ بی‌تاریخ/تکمیل‌شده سررسید نیست).
- ایموجی‌ها (الگوها، جعبهٔ سرفصل، 🏷️ حساب) در Chromium headless خالی‌اند؛ سایه‌ها رسم نمی‌شوند.

#### commitها و CI
- `54f5d79` (کد + آزمون‌ها + مرجع‌ها + مستندات؛ run 51869517648: هر دو job ✅ — artifact مقایسهٔ نخست).
- `4658828` (key فرم، اسکرول آزمون، مرجع پس از ثبت؛ run 51997698350: هر دو job ✅).
- `345ea79` (فاصلهٔ پایین فرم ۱۵dp؛ run 51999231724: هر دو job ✅).
- `488f435` (مستندات این بخش) — run 52012700075: «Build debug APK» ❌ فقط با خطای گذرای Maven Central (429 Too Many Requests روی `robolectric:nativeruntime-dist-compat:1.0.16`)؛ تکرار با commit مستندات.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-7b: نوشتن‌های «مدیریت پروژه و خانواده» (پروژه‌ها / اعضای خانواده) (۲۰۲۶-۱۲-۲۶)

> **وضعیت:** ✅ جدا شده از C-7؛ پس از ✅ شدن C-7 روی `origin/kotlin` rebase و push شد. شماره‌های B از **B109** (پس از B98–B108 در C-7).

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (`catalog_items` و `catalog_meta`؛ هرگز `kv_store`/`stored_values`). مرجع رفتار: `077-hesabno-project-family-management.js` — `openModal(index)` (تازه: آیکون اول؛ ویرایش: `items[index]`، آیکون فراداده یا آیکون چرخشی `icons[index % n]`)، `renderModal` (عنوان «افزودن/ویرایش پروژه|عضو خانواده»، «نام …»، شبکهٔ آیکون، «توضیحات»، خط خطا، «افزودن …»/«ذخیره تغییرات»)، و شاخه‌های `onClick`: «save-modal» (`clean`، «نام را وارد کنید.» ← «این نام قبلاً ثبت شده است.» با `same` ← «این مورد در اسناد استفاده شده و نامش قابل تغییر نیست.»؛ افزودن به انتها، ویرایش در همان اندیس با انتقال فراداده به نام تازه) و «delete» (فقط قلم استفاده‌نشده؛ «این مورد در اسناد استفاده شده و قابل حذف نیست.»). اعضا مثل WebView در هر دو کلید `hesabno:familyMembers` و `hesabno:family_members` نوشته می‌شوند (هر دو `catalog_items` با `sourceKey` خود، در یک تراکنش). نام‌های به‌کاررفته فقط از ستون‌های صریح `project`/`familyMember` اسناد (قاعدهٔ مالک).

- **وصل شد:** «＋ افزودن پروژه» / «＋ افزودن عضو خانواده» ⇒ پنجرهٔ `renderModal` (لایهٔ تیرهٔ تمام‌صفحه که لمس زیرین را با `pointerInput` می‌گیرد و مثل WebView با لمس بیرون بسته نمی‌شود؛ «×»؛ Enter در کادر نام = ذخیره؛ Back سیستم با پنجرهٔ باز فقط پنجره را می‌بندد)، «ویرایش» هر ردیف ⇒ همان پنجره پیش‌پر با «ذخیره تغییرات»، «حذف» ردیف (بی پنجرهٔ تایید، مثل WebView؛ غیرفعال برای قلم استفاده‌شده مثل بند ۴)؛ پیام صفحه (`.hpf-status`) زیر دکمهٔ افزودن («مورد جدید اضافه شد.»، «تغییرات ذخیره شد.»، «مورد حذف شد.»، پیام رد حذف) که با تغییر زبانه پاک می‌شود.
- **کد:** دامنه `ProjectFamilyWriteRules`، `EditProjectFamilyUseCase`، مدل‌های `ProjectFamilyCatalog`/`ProjectFamilyFormDraft`/`ProjectFamilyWriteResult`، درگاه `ProjectFamilyWriteRepository`؛ داده `ProjectFamilyWriteRepositoryImpl`، `ProjectFamilyWriteMapper` (کلیدهای ناشناختهٔ فراداده در `extraJson`)؛ رابط `ProjectFamilyFormDialog`/`ProjectFamilyFormUi`/`ProjectFamilyFormPalette`، `ProjectFamilyAction` (جای `ProjectFamilyUnwiredAction`)، `ProjectFamilyViewModel`، `ProjectFamilyScreen` (`onAction` و خط پیام)؛ `AppContainer.editProjectFamily` و `NativeMigrationPreviewActivity` (`ProjectFamilyHost` بیرون از `setContent`، سقف ۶۴KB متد).
- **آزمون‌ها:** `ProjectFamilyWriteRulesTest` (تفاضلی در برابر کد واقعی 077 روی DOM ساختگی: مولد `tools/js/native-project-family-write-fixtures.cjs`، fixture `app/src/test/resources/projects/js-project-family-write-fixtures.json`، تازگی `tests/native-project-family-write-fixtures.test.cjs`؛ ۱۶ سناریو / بیش از ۴۵ گام روی ViewModel و مخزن‌های واقعی با `catalog_items`/`catalog_meta` درون‌حافظه (`ProjectFamilyWriteTestStore`): پیام صفحه، پنجره، ردیف‌ها و همهٔ کلیدها برابر؛ B109–B113 هر کدام صریح با رفتار WebView همان fixture)، `ProjectFamilyActionsScreenshotTest` (`projectfamily-{add,add-member,edit,invalid,after-add,after-delete}-{dark,light}`)، `ProjectFamilyScreenScreenshotTest` (اکنون `onAction`: `Add`/`Edit(0)`/`Delete(0)`). آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B109** | کلید اصلی اعضا `[]` و کلید قدیمی `family_members` پر: صفحه فهرست خالی می‌خواند و افزودن یک عضو هر دو کلید را فقط با همان عضو می‌نویسد. | اعضای قدیمی بی‌صدا پاک می‌شوند. | فهرست همان است که صفحه نشان می‌دهد (اصلاح ۱ بند ۴: کلید اصلی ناخالی، وگرنه قدیمی)؛ عضو تازه به آن افزوده و هر دو کلید با کل فهرست نوشته می‌شوند. |
| **B110** | نگهبان حذف/تغییر نام نام خام قلم را با نام پاک‌شدهٔ سند دقیقاً مقایسه می‌کند؛ «Home Office» با سند «home office» حذف یا تغییر نام می‌پذیرد، هرچند صفحه آن را «استفاده‌شده در سند» نشان می‌دهد. | سند یتیم (پروژه‌ای که دیگر در فهرست نیست). | همان معیار نمایش (`same`: بی‌توجه به بزرگی حروف و فاصله‌ها) ⇒ حذف و تغییر نام رد می‌شوند. |
| **B111** | «ذخیره» شیء فراداده را از نو فقط با `icon`/`description` می‌سازد. | کلیدهای دیگر فراداده (مثل رنگ، دادهٔ واردشده) از دست می‌روند. | کلیدهای ناشناخته (از نام قبلی هنگام تغییر نام) می‌مانند؛ فقط `icon`/`description` عوض می‌شوند. |
| **B112** | دو قلم هم‌نام: حذف یکی `delete meta[name]` می‌کند. | آیکون/توضیح قلم باقی‌مانده پاک می‌شود. | فرادادهٔ نامی که قلم دیگری هنوز دارد می‌ماند. |
| **B113** | لمس آیکون و ذخیرهٔ ناموفق پنجره را با مقدار آغازین `state.modal` از نو می‌کشند. | نام و توضیح تایپ‌شده پاک می‌شوند (پس از خطا باید دوباره تایپ شود). | متن تایپ‌شده در پنجره می‌ماند؛ خطا همان متن WebView. |

شمارهٔ بعدی اشکال WebView: **B114**.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/projects-actions.cjs` روی seed بند ۴ `seeds/projects.cjs` / fixture ساختگی `projects/projects-family-reference.json`، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`) در `docs/references/phaseC/projectfamily-{add,add-member,edit,invalid,after-add,after-delete}-{dark,light}` (همه با کلیک واقعی روی دکمه‌های 077). مقایسه روی artifact `native-screenshots`: |ΔCy| متن‌های هم‌نام (dp؛ پنجره‌ها فقط زیر‌درخت خود پنجره، صفحه‌ها کل صفحه)، run 52001906409 (head `578182a`):

| نما | جفت‌شده | بیشینه / میانگین |ΔCy| (هر دو تم برابر) |
|---|---|---|
| `add` | ۱۸ | ۰٫۲ / ۰٫۰۱ |
| `add-member` | ۱۸ | ۰٫۲ / ۰٫۰۱ |
| `edit` | ۱۸ | ۰٫۲ / ۰٫۰۱ |
| `invalid` | ۱۹ | ۱٫۵ / ۰٫۰۹ (خط خطا «نام را وارد کنید.» ۱٫۵) |
| `after-add` | ۳۶ | ۱٫۳ / ۰٫۲۱ (پیام «مورد جدید اضافه شد.» ۱٫۳) |
| `after-delete` | ۳۵ | ۱٫۳ / ۰٫۲۱ (پیام «مورد حذف شد.» ۱٫۳) |

کارت پنجره در هر دو `[16,215 361×443]`، هم‌اندازهٔ مرجع. در صفحه‌های پس از نوشتن، «Home Office»/«میز و صندلی» (۱۱٫۷dp) و جفت اشتباه نشان «استفاده‌شده در سند» کنار گذاشته شدند: همان اصلاح ۳ بند ۴ (نشان «استفاده‌شده در سند» برای «Home Office» در Native)؛ شمار «۹/۷ مورد» با ارقام فارسی و ردیف بلند (اصلاح ۵) هم از بند ۴‌اند. رنگ لایهٔ تیره در هر دو تم برابر (`rgba(9,14,18,.7)`؛ تفاوت ≤ ۱۰ واحد رنگ فقط از محوشدگی). Placeholderها در dump مرجع نیستند (ویژگی `placeholder`، نه گرهٔ متن).

**تفاوت‌های شناخته‌شده:**
- محوشدگی پس‌زمینهٔ پنجره (`backdrop-filter: blur(5px)`) در Native کشیده نمی‌شود؛ لایهٔ تیره همان رنگ است.
- دستگیرهٔ تغییر اندازهٔ `textarea` («توضیحات») در Native نیست.
- ایموجی آیکون‌ها در مرجع خالی است (فونت ایموجی در Chromium headless نیست).
- بررسی «نام تکراری» قلم‌های نامعتبر (غیررشته‌ای، مثل عدد/بولی قدیمی که ردیف «نامعتبر» دارند) را مثل `same` روی متن WebView نمی‌سنجد و از آن‌ها می‌گذرد (fixture سناریوی `non-string` برابر است).

#### commitها و CI
- کد `ba89e43` (پس از ✅ شدن C-7 روی `7987159` rebase شد؛ آزمون‌های واحد محلی همه سبز جز ۳۲۴ آزمون Robolectric گرافیکی که روی ARM با `UnsatisfiedLinkError` conscrypt از کار می‌افتند — محیطی، نه کد).
- `578182a` (مستندات؛ run 52001906409: هر دو job ✅ — «Build debug APK» و «Accounting and UI regression tests»؛ artifact مقایسه).
- `488f435` (مستندات این بخش) — run 52012700075: «Build debug APK» ❌ فقط با خطای گذرای Maven Central (429 Too Many Requests روی `robolectric:nativeruntime-dist-compat:1.0.16`)؛ تکرار با commit مستندات.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-8: پنجره‌های نوشتنی «تنظیمات پایه» (قفل امنیتی، اعلان‌ها، جداسازی ارقام) (۲۰۲۶-۱۲-۲۷)

> **وضعیت:** ✅ بخش ۱ از سه بخش C-8. **تقسیم (این برش):** C-8 = سه پنجرهٔ نوشتنی «تنظیمات پایه» (این بخش)؛ **C-8b** = «تنظیمات صفحه اول» (`jk`) و ترجیح‌های نمایشی ذخیره‌شده (تم، پنهان کردن مبالغ، منوهای ویجت خانه، حالت/تنظیمات گزارش‌ها، اعمال `hesabno:numFormat` بر جداکنندهٔ مبالغ همهٔ صفحه‌ها)؛ **C-8c** = «مدیریت دسترسی‌ها» (کلیدها، بازنشانی، اعطای همه با درخواست مجوز اندروید) و ذخیرهٔ پروفایل + تاریخ عضویت یک‌باره. شماره‌های B از **B114**.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (جدول `stored_values`، همان کلیدهای WebView؛ هرگز `kv_store`؛ `hesabno:currency` نه خوانده و نه نوشته می‌شود — آزمون با خواندن/نوشتن آن می‌شکند). مرجع رفتار: `Rq`/`Oq`/`Fq` در `067-inline.js` + زبانه‌های `075-hesabno-settings-cards-notification-tabs-script.js` و فهرست درون‌خطی روزهای `076-hesabno-inline-check-alert-options-script.js`، لایهٔ تمام‌صفحهٔ `210-hesabno-fullpage-layers.js` (پنجره با کارت ≥ ۵۵٪ ارتفاع یک‌بار تمام‌صفحه می‌شود و می‌ماند).

- **وصل شد — «قفل امنیتی برنامه»** (ردیف «قفل امنیتی»): «فعال‌سازی قفل ورود» (پیام «قفل امنیتی فعال/غیرفعال شد.» مثل WebView)، «رمز عبور ۴ رقمی (PIN)» و «تکرار رمز ۴ رقمی برای تأیید» (رمز پنهان «•» با چشم «نمایش/پنهان کردن PIN»، فقط ارقام، ارقام فارسی ← لاتین، چهار رقم؛ تایپ PIN تکرار را خالی می‌کند؛ پیام «رمز را کامل وارد کنید» / «✓ رمزها مطابقت دارند» / «✕ رمزها مطابقت ندارند»)، «حسگر اثر انگشت (بیومتریک)» — **قاعدهٔ مالک: بیومتریک بدون PIN معتبر مسدود** (کادر غیرفعال و ردیف `opacity-70` با «ابتدا رمز ۴ رقمی را وارد و تأیید کنید» تا PIN چهاررقمیِ تأییدشده یا PIN ذخیره‌شدهٔ معتبرِ دست‌نخورده؛ روشن کردن قفل بی آمادگی اثر انگشت را خاموش می‌کند؛ «ذخیره» هرگز `hesabno:biometric = true` را بی PIN معتبر نمی‌نویسد)، «ذخیره تنظیمات» (PIN کوتاه ⇒ «⚠️ لطفاً رمز عبور ۴ رقمی (PIN) را کامل وارد کنید»؛ نابرابر ⇒ «⚠️ رمزها یکسان نیستند…»؛ وگرنه در یک `upsertAll`: `hesabno:pin` (فقط با قفل روشن)، `hesabno:lock`، `hesabno:biometric` = `lock && biometric` و `biometrics` درون `hesabno:permissions` (JSON نامعتبر/غیرشیء دست نمی‌خورد)، بستن و «قفل امنیتی برنامه ذخیره و فعال شد 🔒» / «قفل امنیتی غیرفعال شد»). نشان ردیف پس از ذخیره از ذخیره خوانده می‌شود (قاعدهٔ اصلاح ۱ بند ۵: «فعال» فقط با PIN چهاررقمی).
- **وصل شد — «اعلان‌ها»:** زبانه‌های «یادآوری ثبت» / «چک وام و قسط» (075)؛ «یادآوری ثبت روزانه هزینه‌ها» (کادر نارنجی؛ همان لحظه `hesabno:reminder`)، «ساعت یادآوری روزانه» (انتخابگر ساعت سیستم ۲۴ساعته؛ همان لحظه `hesabno:reminderTime` = HH:mm)، «ذخیره اعلان‌ها» (بستن + «تنظیمات اعلان‌ها ذخیره شد.»)؛ زبانهٔ «چک وام و قسط»: پنل 076 با پنج گزینه و «تأیید» (فقط این‌جا `hesabno:checkAlertDays` نوشته می‌شود؛ «تنظیمات هشدار چک وام و قسط ذخیره شد.»). پنجرهٔ جدای `checkAlert` 067 در WebView پنهان می‌ماند (076 آن را با `visibility: hidden` باز و خودکار تأیید می‌کند) و در Native ساخته نمی‌شود.
- **وصل شد — «جداسازی ارقام»** (برگهٔ `Oq`، تمام‌صفحه مثل WebView): «پیش‌نمایش ارقام:» (۲۵٬۰۰۰٬۰۰۰ ریال با جداکنندهٔ قالب)، «نحوه جداسازی ۳ رقمی اعداد» با چهار قالب `Fq` و نمونهٔ ریالی، «انصراف»/«×» (بی ذخیره)، «تأیید و ذخیره» (`hesabno:numFormat`؛ کلید قدیمی `hesabno:number_format` دست نمی‌خورد). **تصمیم الزام‌آور ۳ (Native کاملاً ریالی):** بخش «۱. واحد پولی پایه» و «تبدیل مبالغ ثبت‌شده قبلی» ساخته نمی‌شوند، عنوان «جداسازی ارقام» (هم‌نام ردیف)، برچسب بخش بی «۲.» و پیام «فرمت جداسازی ارقام با موفقیت ذخیره شد.» (WebView: «واحد پول و فرمت جداسازی ارقام با موفقیت ذخیره شد.»).
- **Back سیستم / «×»:** پنجرهٔ باز بی ذخیره بسته می‌شود (B114)؛ لایه‌ها لمس زیرین را با `pointerInput` می‌گیرند و با لمس بیرون بسته نمی‌شوند (مثل WebView).
- **وصل نشده (به ترتیب):** «تنظیمات صفحه اول» (`jk`) ⇒ C-8b (ردیف کاری نمی‌کند)؛ زمان‌بندی اعلان اندروید (`HnBridge.saveDailyReminderConfig`) ⇒ نقشهٔ راه مرحلهٔ ۷ (امکانات اندروید)؛ درخواست مجوز اعلان (`__hesabnoRequestNotificationPermission`) ⇒ C-8c؛ اعمال `hesabno:numFormat` بر نمایش مبالغ همهٔ صفحه‌ها ⇒ C-8b (اکنون فقط نشان ردیف و پیش‌نمایش برگه)؛ قفل ورود هنگام شروع برنامه و بازگشایی با اثر انگشت ⇒ مرحلهٔ ۷/فاز D (پیش‌نمایش Native صفحهٔ قفل ندارد؛ فقط تنظیم ذخیره می‌شود).
- **کد:** دامنه `SecuritySettingsRules`، `NotificationSettingsRules`، `NumberFormatRules`، `EditSettingsUseCase`، مدل‌های `SecurityDraft`/`SecuritySettingsSource`/`SecuritySaveResult`/`PinConfirmMessage`/`PinConfirmTone`/`NotificationDraft`/`CheckAlertOption`/`NumberFormatOption`، درگاه `SettingsWriteRepository`؛ داده `SettingsWriteRepositoryImpl` (`StoredValueDao.upsert/upsertAll`)، `SecurityPermissionsMapper`؛ رابط `SecurityDialog`، `NotificationsDialog`، `NumberFormatSheet`، `SettingsDialogParts`/`SettingsDialogPalette`، `*DialogUi`/`*DialogActions`، `SettingsAction` (جای `SettingsUnwiredAction`)، `SettingsViewModel` (اختیاری `edit`؛ بی آن صفحه مثل بند ۵ فقط‌خواندنی است)؛ `AppContainer.settingsWriteRepository`/`editSettings`، `NativeMigrationPreviewActivity` (`SettingsHost` بیرون از `setContent`، پیام کوتاه سراسری، Back).
- **آزمون‌ها:** `SettingsWriteRulesTest` (تفاضلی در برابر **کد واقعی** بازهٔ `Fq…Rq` اسکریپت 067 که مولد `tools/js/native-settings-write-fixtures.cjs` با یک رندرکنندهٔ کوچک شبیه React (هوک‌های `useState`/`useEffect`/`useMemo`) و `localStorage` درون‌حافظه بی‌تغییر اجرا می‌کند، به‌اضافهٔ فهرست و قاعدهٔ انتخاب واقعی 076؛ fixture `app/src/test/resources/settings/js-settings-write-fixtures.json`، تازگی `tests/native-settings-write-fixtures.test.cjs`؛ ۱۷ سناریو / ۸۷ گام و ۵ سناریوی اشکال روی ViewModel، `EditSettingsUseCase` و `SettingsWriteRepositoryImpl` واقعی با `stored_values` درون‌حافظه (`SettingsWriteTestStore`): نمای پنجره، پیام‌ها، نشان ردیف‌ها و همهٔ کلیدها برابر؛ B114–B118 هر کدام صریح با رفتار WebView همان fixture؛ قاعدهٔ مالک بیومتریک؛ JSON دسترسی‌ها)، `SettingsActionsScreenshotTest` (۱۳ نما × تیره/روشن، هم‌نام مرجع‌ها)، `SettingsScreenScreenshotTest` (اکنون `onAction`: همان چهار رویداد و «back» به همان ترتیب). آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B114** | بستن پنجرهٔ قفل با «×» (بی ذخیره) قفل/PIN/اثر انگشت تایپ‌شده را در state صفحهٔ `Rq` نگه می‌دارد: نشان ردیف «فعال» می‌شود در حالی که `hesabno:lock` هنوز false است، و بازگشایی همان مقادیر ذخیره‌نشده را نشان می‌دهد. | صفحه چیزی را نشان می‌دهد که ذخیره نشده (کاربر گمان می‌کند قفل فعال است). | هر پنجره از ذخیره باز می‌شود؛ «×»/Back هیچ اثری در صفحه نمی‌گذارد؛ نشان ردیف فقط از ذخیره. |
| **B115** | با قفل فعال و PIN معتبر ذخیره‌شده، پنجره PIN را «آماده» می‌داند (اثر انگشت روشن می‌شود) ولی «ذخیره» تکرار رمز می‌خواهد (تکرار هنگام باز شدن خالی است) و «⚠️ رمزها یکسان نیستند» می‌دهد. | تغییر اثر انگشت بی بازنویسی رمز ناممکن؛ پیام با قاعدهٔ آمادگی همان پنجره تناقض دارد. | PIN ذخیره‌شدهٔ معتبرِ دست‌نخورده (`/^\d{4}$/`) تکرار نمی‌خواهد؛ PIN تازه همچنان تکرار برابر می‌خواهد. |
| **B116** | کادرهای رمز فقط ارقام فارسی را به لاتین برمی‌گردانند؛ ارقام عربی-هندی (٠–٩) دور ریخته می‌شوند. | با صفحه‌کلید عربی هیچ رقمی وارد نمی‌شود. | ارقام عربی-هندی هم پذیرفته می‌شوند (مثل B73). |
| **B117** | PIN ذخیره‌شدهٔ نامعتبر چهارنویسه‌ای (مثلاً «12a4» از دادهٔ قدیمی) «آماده» شمرده می‌شود و اثر انگشت روشن می‌شود. | **قاعدهٔ مالک:** بیومتریک بدون PIN معتبر مسدود. | «آماده» فقط با PIN چهار رقم لاتین؛ اثر انگشت غیرفعال تا PIN تازه وارد و تأیید شود؛ ذخیره بی PIN تازه رد می‌شود. |
| **B118** | گزینهٔ آغازین فهرست روزها (076) با جست‌وجوی زیررشته در متن ردیف «اعلان‌ها» پیدا می‌شود: «۱۱ روز» ⇒ «۱ روز» (و «۲۱» ⇒ ۱، «۱۷» ⇒ ۷)؛ «تأیید» بی دست زدن ۱ می‌نویسد. | مقدار ذخیره‌شده بی‌صدا به گزینهٔ اشتباه تغییر می‌کند. | گزینه از مقدار ذخیره‌شده (`Number(checkAlertDays) || 3`) برابر یکی از گزینه‌ها، وگرنه «۳ روز (پیش‌فرض)» مثل مقدار ناشناختهٔ «۴» در WebView. |
| **B119** | نمونهٔ زیر هر قالب برگهٔ «جداسازی ارقام» (`text-[10px] font-mono`) را لایهٔ کوچک‌سازی ارقام 240 به ۷px و جعبهٔ ۴٫۶px می‌رساند؛ نمونه عملاً دیده نمی‌شود. | راهنمای انتخاب قالب ناپیداست. | نمونه با اندازهٔ نوشته‌شدهٔ ۱۰ در همان سطر ۱۰٫۵ کشیده می‌شود (ارتفاع گزینه همان ۵۰). |

شمارهٔ بعدی اشکال WebView: **B120**.

**تفاوت‌های شناخته‌شده (نه اشکال):** کادر ساعت ۲۴ساعته («21:00») است؛ Chromium مرجع «09:00 PM» نشان می‌دهد (نمایش `input type=time` به زبان دستگاه بستگی دارد). حلقهٔ خطای `data-hesabno-invalid` در مرجع موبایل دیده نمی‌شود (لایهٔ دیگری آن را پاک می‌کند)؛ Native هم حلقه نمی‌کشد ولی وضعیت خطا را مثل WebView نگه می‌دارد و با تایپ پاک می‌کند. محوشدگی پرده (`backdrop-blur-xs`) کشیده نمی‌شود. مرجع‌های `settings-numformat*` با حذف بخش واحد پول در DOM مرجع (گام `nativeNumFormat`، تصمیم ۳) گرفته شده‌اند؛ برگهٔ دست‌نخوردهٔ WebView در `settings-numformat-webview-*` برای سند می‌ماند.

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/settings-actions.cjs` روی seed پایه، ۳۹۳×۸۷۳، `isMobile:true`، `--font-render-hinting=none`، تیره و روشن) در `docs/references/phaseC/settings-{security-off,security-on,security-mismatch,security-incomplete,security-invalid,security-ready,after-security,notifications,notifications-off,notifications-checks,check-alert,numformat,numformat-slash,numformat-webview}-{dark,light}`، همه با لمس/تایپ واقعی روی کنترل‌های 067/075/076. مقایسه روی artifact `native-screenshots` با `formdelta.py` (|ΔCy| متن‌های هم‌نام، dp؛ هر دو تم برابر)، run 52010023194 (head `cd587aa`):

| نما | جفت‌شده | بیشینه / میانگین |ΔCy| |
|---|---|---|
| `security-off` (کارت وسط) | ۴ | ۰٫۸ / ۰٫۴۰ |
| `security-on` (تمام‌صفحه) | ۶ | ۱٫۲ / ۰٫۶۵ |
| `security-mismatch` / `-incomplete` / `-invalid` | ۷ | ۱٫۴ / ۰٫۷۸ |
| `security-ready` | ۸ | ۱٫۸ / ۰٫۹۱ («✓ رمزها مطابقت دارند» و ردیف اثر انگشت) |
| `after-security` (صفحه با «فعال») | ۹ | ۰٫۶ / ۰٫۳۲ |
| `notifications` (کارت وسط) | ۷ | ۰٫۳ / ۰٫۲۱ |
| `notifications-off` | ۶ | ۰٫۸ / ۰٫۳۱ |
| `notifications-checks` / `check-alert` (تمام‌صفحه) | ۶ | ۰٫۳ / ۰٫۰۷ |
| `numformat` / `-slash` (تمام‌صفحه) | ۱۴ | ۰٫۵ / ۰٫۱۵ |

جای کارت وسط (`[16.5,336.2 360×200.7]` قفل خاموش، `[16.5,249.2 360×374.6]` اعلان‌ها) و تمام‌صفحه شدن (قفل روشن، زبانهٔ «چک وام و قسط»، برگهٔ ارقام) مثل مرجع. نقطه‌های رمز در head `cd587aa` ۱۷dp راست‌تر و با گام ۶ بودند (`pl-12` در مرجع بی‌اثر است چون `px-3` چیره است؛ `tracking-widest` در رمز پنهان دیده نمی‌شود) ⇒ اصلاح `bd4a9c4` (وسط کل کادر، گام ~۴٫۷).

**تفاوت‌های عمدی/شناخته‌شده در تصویر:** کادر ساعت «21:00» در برابر «09:00 PM» مرجع (بالا)؛ نمونهٔ قالب‌ها خوانا (B119)؛ پیام کوتاه سراسری در عکس Native نیست (میزبان پیش‌نمایش نشان می‌دهد)؛ در `check-alert-light` مرجع رنگ متن گزینه‌ها وسط `transition` گرفته شده (گزینهٔ ۳ هنوز نارنجی، ۷ هنوز خاکستری)؛ سایهٔ `shadow-lg` دکمهٔ «تأیید و ذخیره» در تم روشن کشیده نمی‌شود.

#### commitها و CI
- کد `f9dbbc1` — run 52008283951: «Accounting and UI regression tests» ✅، «Build debug APK» ❌ (۱۳ آزمون `SettingsActionsScreenshotTest`: `setContent` دو بار در یک آزمون).
- `47f24be` (آزمون: یک `setContent` در هر آزمون، هر تم یک مخزن تازه با `key`) — run 52009422635: «Build debug APK» ❌ فقط با خطای گذرای Maven (`MavenArtifactFetcher` IOException، ۳۳۷ آزمون Robolectric)؛ تکرار با commit مستندات.
- `cd587aa` (مستندات) — run 52010023194: هر دو job ✅؛ artifact مقایسهٔ بالا.
- `bd4a9c4` (اصلاح نقطه‌های رمز) — run 52011175955: هر دو job ✅. بررسی پیکسلی artifact `native-screenshots` همان run (`settings-security-{ready,mismatch}-{dark,light}`، هر دو کادر رمز): چهار نقطهٔ ۳dp با مرکزهای ۱۸۹٫۵ / ۱۹۴٫۲ / ۱۹۸٫۸ / ۲۰۳٫۵ ⇒ وسط **x≈۱۹۶٫۵** (= وسط کادر `[43.3 + 306.3/2]`) و **گام ۴٫۶۷dp** مثل مرجع WebView؛ اختلاف ۱۷dp برطرف شد.
- `488f435` (مستندات این بخش) — run 52012700075: «Build debug APK» ❌ فقط با خطای گذرای Maven Central (429 Too Many Requests روی `robolectric:nativeruntime-dist-compat:1.0.16`)؛ تکرار با commit مستندات.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-8b: «تنظیمات صفحه اول» (`jk`)، منوهای «…» ویجت‌های خانه و دکمهٔ تم (۲۰۲۶-۱۲-۲۷)

> **وضعیت:** ✅ بخش ۱ از دو بخش C-8b. **تقسیم (این برش):** C-8b = پنجرهٔ «تنظیمات صفحه اول» (`jk`، از ردیف «تنظیمات پایه» و از «مدیریت» منوی «…» خانه)، منوهای «…» ویجت‌های خانه («مدیریت» / «حذف») و دکمهٔ تم سربرگ؛ **C-8b2** = وضعیت چشم (پنهان کردن مبالغ) مشترک با فهرست تراکنش‌ها، اعمال `hesabno:numFormat` بر همهٔ مبالغ (با پشتیبان کلید قدیمی `hesabno:number_format` و «٬» سخت‌نوشتهٔ گزارش خانواده/پروژه)، و حالت/تنظیمات/بازهٔ تاریخ به‌یادمانده‌ی گزارش‌ها. شماره‌های B از **B120**.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db` (جدول `stored_values`، همان کلیدهای WebView: `hesabno:homeWidgets` و `hesabno:theme`؛ هرگز `kv_store`؛ `hesabno:currency` نه خوانده و نه نوشته می‌شود). مرجع رفتار: `cl`/`dl`/`iN`/`jk`/`fc` و `ce`/`M9`/`N` خانه در `067-inline.js` + اسکریپت 095.

- **وصل شد — «تنظیمات صفحه اول»** (ردیف «تنظیمات پایه» و «مدیریت» منوی «…»): هر بار از ذخیره باز می‌شود (`{...dl, ...ذخیره}`، ذخیرهٔ نامعتبر/غیرشیء ⇒ `dl`؛ `chartTrend` حذف)، «ویجت‌های فعال در داشبورد» با شمار، شماره‌ی ردیف، «انتقال به بالا/پایین»، کشیدن با دستگیره، «حذف از داشبورد و انتقال به لیست پایین»؛ «سایر ویجت‌ها (غیرفعال)» با «افزودن»؛ پیام‌های خالی بودن هر دو بخش؛ «پیش‌فرض» (`V`، پیام «چیدمان ویجت‌ها به حالت پیش‌فرض بازنشانی شد.»)؛ «تأیید و ذخیره تنظیمات» (`hesabno:homeWidgets` = `JSON.stringify`، بستن و «تنظیمات صفحه اول با موفقیت ذخیره شد ✓» — از تنظیمات پیام سراسری، از خانه پیام کوتاه محلی خانه)؛ «×»/Back بی ذخیره می‌بندد. `todayExpenses` همیشه `todayIncomes` را هم‌راه خود روشن/خاموش می‌کند (مثل WebView).
- **وصل شد — منوی «…» ویجت خانه** (`fc`، روی هر ویجت دارای «…»): «مدیریت» (پنجرهٔ بالا) و «حذف» (`ce`: فقط همان کلید false، `order` دست نمی‌خورد؛ پیام محلی «ویجت با موفقیت از صفحه اصلی حذف شد» و خواندن دوباره‌ی خانه). لمس بیرون منو را می‌بندد.
- **وصل شد — دکمهٔ تم سربرگ خانه** (`N`): `hesabno:theme` برعکس («light»/«dark»)، پیام «تم روشن فعال شد ☀️» / «تم تیره فعال شد 🌙» و رنگ‌های خانه از همان ذخیره.
- **وصل نشده ⇒ C-8b2:** چشم پنهان کردن مبالغ (ذخیره و اشتراک با فهرست تراکنش‌ها)، اعمال `numFormat` بر همهٔ مبالغ، حالت/تنظیمات/بازهٔ تاریخ گزارش‌ها.
- **کد:** دامنه `HomeWidgetSettingsRules`، `EditHomeDisplayUseCase`، مدل‌های `HomeWidgetDraft`/`HomeWidgetLabel`/`HomeWidgetRow`/`HomeWidgetsView`/`HomeWidgetsText` (متن‌ها در مدل دامنه تا لایهٔ ui بی use case بخواندشان — قاعدهٔ `native-room-data-layer.test.cjs`)، درگاه `HomeDisplayWriteRepository`؛ داده `HomeWidgetsMapper`، `HomeDisplayWriteRepositoryImpl`؛ رابط `ui/feature/homewidgets/*` (`HomeWidgetsDialog`، `HomeWidgetsViewModel`، `HomeWidgetsPalette`، `HomeWidgetsOrigin`، …)، `home/WidgetMenu.kt`، `home/HomeToastUi.kt`، `WidgetCard(menuKey)`، `HomeViewModel` (اختیاری `editDisplay`؛ بی آن خانه فقط‌خواندنی می‌ماند)، `SettingsAction`؛ `AppContainer`، `NativeMigrationPreviewActivity` (`HomeWidgetsHost` بیرون از `setContent`).
- **آزمون‌ها:** `HomeWidgetsWriteRulesTest` (۷ آزمون؛ تفاضلی در برابر **کد واقعی** 067 که `tools/js/native-home-widgets-fixtures.cjs` با رندرکنندهٔ کوچک اجرا می‌کند؛ fixture `app/src/test/resources/home/js-home-widgets-fixtures.json` با ۹ سناریو / ۳۸ گام و ۵ مورد اشکال؛ تازگی `tests/native-home-widgets-fixtures.test.cjs`؛ ViewModel/use case/مخزن واقعی روی `stored_values` درون‌حافظه با `HomeWidgetsWriteTestStore`)، `HomeWidgetsScreenshotTest` (۵ آزمون: `homewidgets-{settings,settings-end,after-remove,all-off}-{dark,light}` + ذخیره و بستن)، `HomeWidgetMenuScreenshotTest` (`home-widget-{menu,removed}-{dark,light}` + «حذف» از منو). هر آزمون یک `setContent`. آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B120** | سه ویجت ثابت (`payamBank`، `checksCard`، `quickAccess` — جایشان کارت‌های ثابت 090 است) فقط با برچسب در فهرست پنهان می‌شوند ولی در شمار «سایر ویجت‌ها» هستند (مرجع: «۶» با سه ردیف دیده‌شده)؛ «پیش‌فرض» آن‌ها را فعال و نامرئی می‌کند و شماره‌های ردیف‌ها می‌پرند. | شمار و شماره‌ها با آنچه دیده می‌شود نمی‌خواند؛ «پیش‌فرض» کلیدهای بی‌اثر را روشن می‌کند. | این سه همیشه false‌اند، هرگز فهرست یا شمرده نمی‌شوند و «پیش‌فرض» روشنشان نمی‌کند (شمار «سایر ویجت‌ها» = ردیف‌های دیده‌شده، مثلاً «۳»). |
| **B121** | کلید بی‌برچسب (`chartTrend` حذف‌شده، `todayIncomes`، کلید ناشناخته یا تکراری در `order`) در منوی خانه با نام خام و «ویجت داشبورد» نشان داده می‌شود. | ردیف بی‌معنی و تکراری در فهرست. | فهرست نمی‌شود؛ `chartTrend` از هر دو ورودی کنار گذاشته می‌شود. |

شمارهٔ بعدی اشکال WebView: **B122**.

**تفاوت‌های شناخته‌شده (نه اشکال):** نقطهٔ سبز تپندهٔ («pulse») کنار «ویجت‌های فعال در داشبورد» ایستا کشیده می‌شود؛ لمس بیرون منوی «…» فقط منو را می‌بندد و به زیر آن (مثلاً ویجت دیگر) نمی‌رسد (WebView همان لمس را به زیر هم می‌دهد).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/home-widgets.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، تیره و روشن) در `docs/references/phaseC/{homewidgets-settings,homewidgets-settings-end,homewidgets-after-remove,homewidgets-all-off,home-widget-menu,home-widget-removed}-{dark,light}`. مقایسه روی artifact `native-screenshots` run 52016229571 (head `e6593bb`) با `formdelta.py` (|ΔCy| متن‌های هم‌نام، dp؛ هر دو تم برابر):

| نما | جفت‌شده | بیشینه / میانگین |ΔCy| |
|---|---|---|
| `homewidgets-settings` / `-settings-end` | ۳۶ (+ شمار) | ۱٫۱ / ۰٫۴۳ |
| `homewidgets-after-remove` | ۳۶ (+ شمار) | ۰٫۷ / ۰٫۲۲ |
| `homewidgets-all-off` | ۳۸ | ۰٫۵ / ۰٫۱۳ |
| `home-widget-menu` (منوی باز روی «طلب و بدهی اشخاص») | ۶ | ۰٫۶ / ۰٫۴۷ |
| `home-widget-removed` (پیام کوتاه و نوار پایین) | ۲ | ۰٫۲ / ۰٫۲ |

تنها جفت دور، شمار «سایر ویجت‌ها» است: Native «۳» / «۴» در برابر «۶» مرجع (B120، عمدی؛ ابزار آن را به شمارهٔ ردیف «۳» / «۴» جفت می‌کند: ۲۶۵٫۶ / ۱۳۱٫۵dp). در `home-widget-removed` مرجع خانه را اسکرول‌شده با seed کامل گرفته و Native خانهٔ اسکرول‌نشده با یک ویجت؛ پس فقط پیام کوتاه (مرکز ۷۷۴٫۵ در برابر ۷۷۴٫۳) و نوار پایین مقایسه‌پذیرند. همهٔ محتوای پنجره در یک صفحه جا می‌شود، پس `-settings-end` همان چیدمان `-settings` است.

#### commitها و CI
- کد `e6593bb` (rebase روی `8efcca3`) — run 52016229571: «Build debug APK» ✅، «Accounting and UI regression tests» ✅؛ artifact مقایسهٔ بالا.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-8b2: چشم «مخفی کردن مبالغ» مشترک با فهرست تراکنش‌ها و «جداسازی ارقام» بر همهٔ مبالغ (۲۰۲۶-۱۲-۲۷)

> **وضعیت:** ✅ بخش ۲ از C-8b. **تقسیم (این برش):** C-8b2 = چشم سربرگ خانه مشترک با فهرست تراکنش‌ها + اعمال `hesabno:numFormat` (با پشتیبان `hesabno:number_format`) بر همهٔ مبالغ؛ **C-8b3** = حالت/تنظیمات/بازهٔ تاریخ به‌یادماندهٔ گزارش‌ها (`hesabno:reportsMode`، `hesabno:simpleReports_*`، `hesabno:reports_dateFilter`). شماره‌های B از **B122**.

هیچ نوشتنی در این برش نیست: چشم مثل WebView فقط در حافظه است (`[x,f]=M.useState(!1)` ریشه، `onToggleHidden:()=>f(!x)`، همان `x` به `i9`/`M9`/`R9`) و با شروع دوباره مبالغ دیده می‌شوند؛ قالب ارقام فقط از `stored_values` خوانده می‌شود (`hesabno:currency` نه خوانده و نه نوشته می‌شود؛ هرگز `kv_store`). مرجع رفتار: `te`/`uk`/`F0` و `R9` در `067-inline.js` + اسکریپت‌های 101/109/132/133/140/144/201/214.

- **وصل شد — چشم مشترک:** `ui/state/AmountsVisibility` (یک نمونه برای کل برنامه، ساختهٔ `AppContainer`) در `HomeViewModel` و `TransactionsViewModel`؛ شاخه‌های پنهان `R9`: گردش روز مثبت «+•••» / منفی «−•••» / صفر «•••» (بی واحد؛ 101 متن نقطه‌دار را دست نمی‌زند)، مبلغ کارت «علامت + ••••»، کارمزد «•••»، قلم‌های مرکب «از»/«به»، «مبلغ سند:» پنجرهٔ حذف «••••».
- **وصل شد — قالب ارقام بر همهٔ مبالغ:** `core/format/NumberFormatPreference` (`resolve` = `numFormat || number_format`، رشتهٔ خالی `numFormat` هم به کلید قدیمی می‌رسد؛ `separator` = `uk()`؛ `localeSeparator` = B122) از راه `HomeSettings.numberFormat` به خانه، تراکنش‌ها، فرم سند و صفحه‌کلید مبلغ، حساب‌ها، بودجه، چک‌ها، وام‌ها، پیام بانک، دوره‌ای‌ها و همهٔ گزارش‌ها (مانده‌ها، صورتحساب، دریافت/پرداخت، خلاصهٔ مالی، تراز آزمایشی، خانواده/پروژه).
- **وصل نشده ⇒ C-8b3:** حالت/تنظیمات/بازهٔ تاریخ به‌یادماندهٔ گزارش‌ها.
- **آزمون‌ها:** `NumberFormatHiddenAmountsTest` (تفاضلی در برابر **کد واقعی** `te`/`uk`/`F0`/`R9` با `tools/js/native-number-format-fixtures.cjs`؛ fixture `app/src/test/resources/settings/js-number-format-fixtures.json`: ۴۹ ترکیب دو کلید × ۸ مبلغ، `toLocaleString`/`Intl.NumberFormat("fa-IR")`، شاخه‌های پنهان `R9`؛ تازگی `tests/native-number-format-fixtures.test.cjs`؛ چشم خانه فهرست را پنهان می‌کند و هیچ نوشتنی نیست)، `TransactionsHiddenScreenshotTest` (`tx-hidden-{list,expanded,delete}-{dark,light}`). آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B122** | جاهایی که مبلغ با `toLocaleString("fa-IR")` / `Intl.NumberFormat("fa-IR")` نوشته می‌شود تنظیم «جداسازی ارقام» را نادیده می‌گیرند و همیشه «٬» می‌کشند: گردش روز فهرست تراکنش‌ها (101)، گزارش خانواده/پروژه (109)، تراز آزمایشی (`tq`، `te`/`Ee`)، محور «مقایسه جزیی» خلاصهٔ مالی (`U9`)، پنل/پنجرهٔ برگشت وجه (132/133)، یادداشت و جریان برگشت چک (140/144)، لغو سند پیوست (201)، نمایشگر صفحه‌کلید مبلغ (214). | کاربری که «/» یا فاصله یا «,» برگزیده در همان صفحه دو جداکنندهٔ متفاوت می‌بیند؛ تنظیم «بر همهٔ مبالغ» نمی‌نشیند. | با قالب ذخیره‌شده همان جداکنندهٔ `uk()` (گروه‌بندی `F0`) در همهٔ این جاها؛ **بی هیچ قالب ذخیره‌شده** همان «٬» WebView می‌ماند (کاربر بی تنظیم همان صفحهٔ WebView را می‌بیند). |

شمارهٔ بعدی اشکال WebView: **B123**.

**تصمیم مالک (۲۰۲۶-۱۲-۲۸، به‌جای پرسش باز «٬» یا «،»):** وقتی هیچ قالبی ذخیره نشده، جاهای B122 همان «٬» WebView را نگه می‌دارند («٬» جداکنندهٔ درست هزارگان فارسی است) و تغییر کدی لازم نیست؛ یک‌دست‌سازی با «،» پیش‌فرض `uk()` بقیهٔ مبالغ، اگر روزی لازم شد، موضوع فاز D است.

**تفاوت‌های شناخته‌شده (نه اشکال):** کارت‌های فهرست Native هر کدام حدود ۰٫۵dp بلندترند، پس پایین صفحه تا ۲٫۸dp جابه‌جایی جمع می‌شود (زیر آستانهٔ ۴dp).

#### مرجع تصویری و مقایسه
مرجع موبایل WebView (`tools/reference-capture/screens/transactions-hidden.cjs`، ۳۹۳×۸۷۳، `isMobile:true`، چشم سربرگ خانه سپس زبانهٔ «تراکنش‌ها»، تیره و روشن) در `docs/references/phaseC/tx-hidden-{list,expanded,delete}-{dark,light}`. مقایسه روی artifact `native-screenshots` run 52162755680 (head `a481217`) با `formdelta.py` (|ΔCy| متن‌های هم‌نام، dp؛ هر دو تم برابر؛ برای فهرست و کارت کل صفحه، برای پنجرهٔ حذف فقط پنجره):

| نما | جفت‌شده | بیشینه / میانگین |ΔCy| |
|---|---|---|
| `tx-hidden-list` | ۲۵ (+ ۹ مبلغ پنهان) | ۲٫۸ / ۰٫۷۵ (مبالغ پنهان ≤ ۲٫۷) |
| `tx-hidden-expanded` (قبض برق #۷ با کارمزد) | ۲۹ (+ ۲ مبلغ پنهان) | ۱٫۶ / ۰٫۷۸ |
| `tx-hidden-delete` (پنجرهٔ «مبلغ سند:» ••••) | ۸ | ۰٫۵ / ۰٫۳۶ |

مرجع متن «+ ••••» را در دو span («+» و «••••») دارد؛ مبالغ پنهان با مرکز span «••••» سنجیده شدند. در run نخست ردیف‌های آزمون فهرست پس از «دیروز» روز ۱۲ را به جای روز ۱۴ («حقوق آذر») داشتند (۱۰۴٫۵dp و شکست `onNodeWithText` روی متن تکراری)؛ با ردیف‌های seed9 برطرف شد.

#### commitها و CI
- کد `fab3d8a` — run 52161939700: «Build debug APK» ❌ (`TransactionsHiddenScreenshotTest.hiddenListMatchesTheReference`: ردیف‌های آزمون با seed9 نمی‌خواند و «−•••»/«+ ••••» تکراری در `onNodeWithText`)، «Accounting and UI regression tests» ✅.
- اصلاح آزمون `a481217` (ردیف‌های seed9: روز ۱۴ «حقوق آذر»، سپس ۱۲، ۱۱، ۱۰ و ۱۴۰۵/۰۸/۰۱؛ نخستین تطابق برای متن‌های هم‌علامت و شمار «+•••» = ۲) — run 52162755680: «Build debug APK» ✅، «Accounting and UI regression tests» ✅؛ artifact مقایسهٔ بالا.
- commit مستندات پایانی؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.


## فاز C — C-8b3: ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (حالت، بازهٔ تاریخ، وضعیت گزارش ساده) (۲۰۲۶-۱۲-۲۸)

> **وضعیت:** ✅ بخش ۳ از C-8b (جداشده از C-8b2). شماره‌های B از **B123**.

نوشتن فقط در `stored_values` پایگاه پیش‌نمایش `maymoney_native.db` با همان کلیدهای WebView؛ هرگز `kv_store`، و `hesabno:currency` نه خوانده و نه نوشته می‌شود (مخزن فقط این ده کلید را می‌پذیرد). مرجع رفتار: `aq` و `rq` در `067-inline.js`.

- **`hesabno:reports_dateFilter`:** `aq` هنگام هر بار باز شدن صفحهٔ «گزارش‌ها» (هر دو حالت) مقدار خوانده‌شده را اگر یکی از `all`/`1405`/`month`/`quarter` باشد نگه می‌دارد وگرنه `1405`، و با `useEffect([p])` می‌نویسد. دکمه‌ای برای عوض کردنش در WebView نیست و نتیجهٔ فیلتر (`V`) به هیچ نمایی نمی‌رسد؛ Native فقط همان نوشتن را تکرار می‌کند (`EditReportsPreferencesUseCase.openPage`).
- **`hesabno:simpleReports_*`:** `useEffect` ذخیرهٔ `rq` هشت کلید را فقط تا وقتی گزارش ساده سوار است می‌نویسد: هنگام سوار شدن (مقدارهای نرمال‌شده؛ «روزانه + نمودار روزانه» ⇒ «مقایسه») و با هر تغییر دوره قبل/بعد، زبانه، «مقایسه»/«روزانه»، نمای فهرست/نمودار، برگهٔ دوره و «بازه زمانی دلخواه». سال/ماه با `String(...)`، `currentDateStr` خام، `customRange` با `JSON.stringify` (شیء خوانده‌شدهٔ بی‌تغییر با کلیدهای اضافه و ترتیبش فشرده دوباره نوشته می‌شود؛ `ReportsPreferencesMapper`). در حالت «پیشرفته» هیچ‌کدام نوشته نمی‌شود. «ریز سرفصل» (`sq`) فقط می‌خواند.
- **`hesabno:reportsMode`:** فقط با لمس «ساده»/«پیشرفته»، حتی دکمهٔ فعال (تصمیم ۸ بند ۹ «فقط حافظه» فاز A بود؛ ردیف C-8b3 PLAN آن را جایگزین کرد).
- **کد:** `ReportsPreferenceRules`، `EditReportsPreferencesUseCase`، `ReportsPreferencesWriteRepository`/`ReportsPreferencesWriteRepositoryImpl` (فقط کلیدهای تغییرکرده در یک `upsertAll`)، `ReportsPreferencesMapper`؛ `ReportsViewModel(editPreferences)` نوشتن‌ها را به ترتیب (Mutex) و بیرون از کار رسم لغوشدنی انجام می‌دهد؛ بی `editPreferences` هیچ نوشتنی نیست (آزمون‌های فاز A بی‌تغییر). `AppContainer.editReportsPreferences`، پیش‌نمایش. بی تغییر شِما.
- **ظاهر:** هیچ قطعهٔ تصویری تازه‌ای نیست (فقط به‌یادماندن وضعیت)، پس مرجع تصویری و مقایسهٔ تازه لازم نبود.
- **آزمون‌ها:** `ReportsPreferencesWriteRulesTest` (تفاضلی در برابر **کد واقعی** `aq`/`rq` با اجراکنندهٔ کوچک React و تاریخ‌یارهای واقعی: مولد `tools/js/native-reports-preferences-fixtures.cjs`، fixture `app/src/test/resources/reports/js-reports-preferences-fixtures.json` با ۱۱ سناریو — باز شدن تازه، حالت پیشرفته، گذر ماه ۱۲⇒۱، هفتگی/روزانه، نرمال‌سازی روزانه، بازهٔ دلخواه با میانبرها، مقدارهای نامعتبر و نرم (`" 1399.7"`⇒۱۳۹۹، `"07abc"`⇒۷، شیء بازه با کلید اضافه)، بازهٔ تاریخ؛ روی `ReportsViewModel` + use case + مخزن واقعی با `stored_values` درون‌حافظه؛ بازگشایی بی تغییر هیچ نمی‌نویسد؛ تازگی `tests/native-reports-preferences-fixtures.test.cjs`). آزمون‌های قبلی بی‌تغییر؛ هیچ آزمونی حذف یا سست نشد.
- **تفاوت شناخته‌شده:** حالت ناشناخته (مثلاً `foo`) در WebView منوی پیشرفته را بی دکمهٔ فعال نشان می‌دهد و `rq` سوار نیست (B14)؛ Native گزارش ساده را نشان می‌دهد و همان‌جا مقدارهای نرمال‌شدهٔ `simpleReports_*` را می‌نویسد (همان که WebView با لمس «ساده» می‌نویسد). تأیید دوبارهٔ همان بازهٔ دلخواه کلیدهای اضافهٔ شیء ذخیره‌شده را در Native نگه می‌دارد (WebView شیء تازه می‌سازد)؛ بی اثر بر نمایش.

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B123** | `appDate()` اسکریپت 142 (پیش‌فرض «تاریخ واقعی وصول / پاس‌شدن» و برچسب «(امروز)» آن) `hesabno:simpleReports_currentDateStr` را بر امروز تهران ترجیح می‌دهد؛ `rq` این کلید را در هر بار باز شدن گزارش ساده می‌نویسد (روز/هفتهٔ مرورشده، یا روز نخستین بازدید که دیگر عوض نمی‌شود). | پس از دیدن گزارش‌ها پیش‌فرض تاریخ وصول/پاس یک تاریخ کهنه است (مثلاً ۱۴۰۵/۰۷/۰۲ به‌جای امروز)؛ کاربر بی‌توجه چک را با تاریخ اشتباه وصول می‌کند. | `settlementDefault` (C-4) همیشه امروز تهران را می‌گیرد و این کلید را نمی‌خواند (آزمون `b123SettlementDefaultIgnoresTheReportDate` با `appDate` واقعی 142 در fixture). |

شمارهٔ بعدی اشکال WebView: **B124**.

#### commitها و CI
- کد `a413d43` — run 52167048184: «Build debug APK» ❌ گذرا (۳۴۶ آزمون Robolectric با `IOException` در `MavenArtifactFetcher`؛ هیچ شکست واقعی)، «Accounting and UI regression tests» ✅. محلی: `ReportsPreferencesWriteRulesTest` (۵)، `ReportsViewModelTest`، `ReportsAdvancedViewModelTest` سبز.
- commit مستندات پایانی (تصمیم مالک «٬» هم ثبت شد)؛ برش فقط با سبز بودن هر دو job روی head نهایی بسته شد.

## فاز C — C-8c: «مدیریت دسترسی‌ها»، درخواست مجوز «ذخیره اعلان‌ها»، «ذخیره و تأیید» پروفایل و تاریخ عضویت یک‌باره (۲۰۲۶-۱۲-۲۸)

> **وضعیت:** ✅ آخرین بخش C-8 (جداشده از C-8 در ۲۰۲۶-۱۲-۲۷). شماره‌های B از **B124**. بی تقسیم بیشتر.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db`: دسترسی‌ها در `stored_values` (`hesabno:permissions`، `hesabno:sms`، `hesabno:biometric`) و پروفایل در جدول `user_profile`؛ هرگز `kv_store`، و `hesabno:currency` نه خوانده و نه نوشته می‌شود. مرجع رفتار: `vu`، `B4`، `db`، `__hesabnoOnNativePermissionResult`، `__hesabnoRequestDevicePermission`، `ub`، `oq`، دکمهٔ «ذخیره اعلان‌ها» در `Rq` (`__hesabnoRequestNotificationPermission`) و `Lj`/`m9`/`p9`/`Gq` در `067-inline.js`؛ پل `HnBridge.has*/request*Permission` و `onRequestPermissionsResult` (کدهای ۱۰۰۳–۱۰۰۶) در `MainActivity.java` (دست نخورد).

- **کلید هر دسترسی (`m`):** روشن ⇒ `db({[key]: false})` و «دسترسی «…» غیرفعال شد.»؛ خاموش ⇒ درخواست: شبکه، کلیپ‌بورد (B127) و بیومتریک (فقط با قفل و PIN معتبر، B124) بی‌درنگ `{[key]: true, …Granted}` و «دسترسی «…» فعال شد ✓»؛ حافظه/اعلان/پیامک/دوربین وقتی مجوز گوشی داده شده همان، وگرنه پنجرهٔ مجوز سیستم (یا برای اعلان در اندروید ۸–۱۲ با اعلان‌های خاموش صفحهٔ «اعلان‌ها»ی برنامه در تنظیمات) و «درخواست مجوز «…» به گوشی ارسال شد؛ لطفاً آن را تأیید کنید.». نتیجهٔ پنجره از وضعیت واقعی گوشی پس از پاسخ (پیامک هر دو مجوز، مثل کد ۱۰۰۳) ⇒ `{[key]: ok, smsGranted/cameraGranted}` و پیام رویداد `hn-permissions-updated` («… در گوشی تأیید و فعال شد ✓» / «مجوز دسترسی «…» در گوشی تأیید نشد.»).
- **«بازنشانی پیش‌فرض» (`b`):** `db(vu)` دقیقاً مثل WebView: `{...vu, ...saved, ...vu}`، `hesabno:sms` و `hesabno:biometric` = "false"؛ «مجوزهای دسترسی به حالت پیش‌فرض بازنشانی شدند.».
- **«اعطای همه» (`p`):** هر دسترسی خاموش به ترتیب `p` درخواست می‌شود؛ پاسخ‌های بی‌درنگ همان لحظه نوشته می‌شوند و همهٔ مجوزهای اندرویدی در یک پنجره (B126)؛ «درخواست مجوزهای مورد نیاز به گوشی ارسال شد.». «تأیید و ذخیره» مثل WebView فقط می‌بندد.
- **«ذخیره اعلان‌ها»:** با یادآوری روشن، مجوز `POST_NOTIFICATIONS` (اندروید ۱۳+) یا صفحهٔ اعلان‌های برنامه (۸–۱۲ با اعلان‌های خاموش) خواسته می‌شود؛ مجوز داده‌شده ⇒ هیچ (پل `true` و هیچ نوشتنی)؛ نتیجهٔ پنجره مثل `__hesabnoOnNativePermissionResult("notifications", ok)` در `hesabno:permissions`. پیام «تنظیمات اعلان‌ها ذخیره شد.» بی‌تغییر. زمان‌بندی اعلان (`HnBridge.saveDailyReminderConfig`) وصل نیست (گام ۷ / فاز D).
- **پنجرهٔ مجوز اندروید:** فقط در پیش‌نمایش debug (`PermissionsProfileEffects`: `RequestMultiplePermissions` + `ACTION_APP_NOTIFICATION_SETTINGS`)؛ ردیف C-8c برنامه («grant all with Android runtime permission requests؛ notification-permission request») آن را در این برش خواسته است. بازگشت به برنامه (`onResume`) صفحه را دوباره می‌خواند (`__hesabnoRefreshPermissionsState`، بی نوشتن). `MainActivity` دست نخورد.
- **«ذخیره و تأیید» پروفایل (قاعدهٔ مالک (د) بند ۸):** `ProfileSaveRules.plan` فاز A (B1–B6) روی سطر همین حالای `user_profile`؛ فقط کلیدهای تغییرکرده (و همان کلیدها از `extraJson`) با یک `upsert`؛ فرم بی‌تغییر با `joinDate` موجود هیچ نمی‌نویسد (B6) ولی مثل WebView پیام «مشخصات حساب کاربری و آواتار با موفقیت ذخیره شد ✨» (پیام سراسری `.hn-toast`؛ «✨» می‌ماند چون `clean` فقط ✓/🗑 را برمی‌دارد) و بستن صفحه (`n()`) به «بیشتر» یا خانه با دادهٔ تازه. فرم نامعتبر مثل فاز A.
- **تاریخ عضویت یک‌باره (تصمیم ۷ بند ۸):** باز شدن هرگز نمی‌نویسد (B7)؛ `joinDate` خالی/پیش‌فرض قدیمی (۱۴۰۲/۰۱/۱۵) در اولین ذخیرهٔ معتبر با **همان تاریخی که صفحه نشان داده** (امروز تهران هنگام باز شدن) نوشته می‌شود و پس از آن ثابت است.
- **کد:** `PermissionsWriteRules`، `EditPermissionsUseCase`، `PermissionsWriteRepository`/`PermissionsWriteRepositoryImpl`، `PermissionsPatchMapper`، `DevicePermissionRepository.requestKind` + `DevicePermissionRepositoryImpl.manifestPermissions`، مدل‌های `DeviceRequestKind`/`PermissionDeviceRequest`/`PermissionsOutcome`، `PermissionsPageRules.title`؛ `PermissionsAction` (جای `PermissionsUnwiredAction`)، `PermissionsScreen(onToggle, onAction)`، `PermissionsViewModel(edit)` (کنش‌ها به ترتیب زیر Mutex)، `ui/state/DeviceRequestUi`، `SettingsViewModel(permissions)` + `SettingsUiState.deviceRequest`؛ `ProfileWriteRepository`/`ProfileWriteRepositoryImpl`، `EditProfileUseCase`، `ProfileViewModel(edit)` + `ProfileSavedUi` (جای `ProfileUnwiredAction`)؛ `AppContainer.editPermissions`/`editProfile`؛ پیش‌نمایش `PermissionsHost`/`ProfileHost`/`PermissionsProfileEffects` بیرون از `setContent` (سقف «Method too large»). بی تغییر شِما.
- **آزمون‌ها:** `PermissionsWriteRulesTest` و `ProfileWriteRulesTest` (تفاضلی در برابر **کد واقعی 067** با اجراکنندهٔ کوچک React و `HnBridge` جعلی هم‌رفتار `MainActivity`، `requestPermissions` هم‌زمان مثل `Activity` و `clipboard.readText` ردشده: مولد `tools/js/native-profile-permissions-fixtures.cjs`، fixture `app/src/test/resources/settings/js-profile-permissions-fixtures.json` — ۱۶ سناریوی دسترسی + ۶ سناریوی اشکال + ۶ سناریوی پروفایل، امروز ثابت ۱۴۰۵/۱۰/۰۷؛ کارت‌ها، شمار، پیام نهایی، پنجرهٔ مجوز و همهٔ کلیدهای ذخیره برابر؛ تازگی `tests/native-profile-permissions-fixtures.test.cjs`)، `PermissionsActionsScreenshotTest` (`permissions-{off-toast,after-reset}-{dark,light}`)؛ `PermissionsScreenScreenshotTest` (اکنون `onToggle`/`onAction`) و `ProfileScreenScreenshotTest` (برچسب رویداد بی enum حذف‌شده) بی سست شدن؛ آزمون‌های فاز A بی‌تغییر (ViewModel بی use case همان رفتار).
- **تفاوت‌های شناخته‌شده:** WebView گاهی دو پیام پشت هم می‌دهد (پیام رویداد و سپس `onDone`) و فقط دومی دیده می‌شود؛ Native فقط پیام نهایی را می‌دهد. `hesabno:permissions` آرایه/رشته را WebView حرف‌به‌حرف در شیء پخش می‌کند؛ Native آن را `{}` می‌گیرد. پیام‌های Android Toast خود `MainActivity` پس از پنجره («مجوز ارسال اعلان فعال شد» و …) در پیش‌نمایش نیست (پیام `.hn-toast` صفحه هست). خواندن پیامک‌های گوشی پس از مجوز پیامک (`__hesabnoSyncDeviceBankSms`) وصل نیست (گام ۷، مثل «دریافت از گوشی» پیامبانک).

#### اصلاح‌های فقط Native (WebView دست نخورد)
| # | رفتار WebView | چرا اشکال است | رفتار Native |
|---|---|---|---|
| **B124** | کلید «سنسور اثر انگشت و بیومتریک» و «اعطای همه» به شاخهٔ پایانی `__hesabnoRequestDevicePermission` می‌رسند ⇒ `db({biometrics: true})` ⇒ `hesabno:biometric = "true"` بی هیچ شرطی (fixture `B124-biometric-without-pin`: بی قفل و بی PIN). | **قاعدهٔ مالک:** بیومتریک بی PIN معتبر ممنوع؛ اثر انگشت بی رمز پشتیبان روشن می‌شود. | فقط با `hesabno:lock = "true"` و PIN ذخیره‌شدهٔ `^[0-9]{4}$` (همان شرط «ذخیره تنظیمات» قفل)؛ وگرنه هیچ نوشتنی و پیام Native «برای فعال‌سازی اثر انگشت، ابتدا قفل امنیتی را با رمز ۴ رقمی در «تنظیمات پایه» ذخیره کنید.»؛ «اعطای همه» آن را کنار می‌گذارد (`b124BiometricNeedsTheLockAndAValidPin`، `PermissionsWriteRules.webViewBiometricAllowed`). |
| **B125** | `db` همیشه `{...vu, ...saved, ...patch}` می‌نویسد و `hesabno:sms`/`hesabno:biometric` را از شیء ادغام‌شده دوباره می‌سازد. | نخستین نوشتن پیش‌فرض‌های `vu` را می‌افزاید: خاموش کردن «دوربین» پیامک و اعلانِ مجاز در گوشی را هم «غیرفعال» می‌کند (۵ از ۷ ⇒ ۲ از ۷، fixture `B125-first-write-turns-off-os-grants`)؛ و هر نوشتن اثر انگشتی را که صفحهٔ قفل هنگام شروع (PIN نامعتبر) خاموش کرده دوباره روشن می‌کند (`B125-stale-biometric-resync`، خلاف قاعدهٔ مالک). | `{...saved, ...patch}` (پیش‌فرض‌ها فقط در «بازنشانی»)؛ `hesabno:sms`/`hesabno:biometric` فقط وقتی خود وصله `sms`/`biometrics` دارد (`b125FirstWriteKeepsOtherGrantsAndNeverResyncsBiometric`، `webViewMergedKeys`). وقتی شیء ذخیره‌شده کامل و هم‌گام است خروجی بایت‌به‌بایت همان WebView است (۱۶ سناریوی `everyScenarioMatchesTheRealWebViewCode`). |
| **B126** | «اعطای همه» برای اعلان، پیامک و دوربین سه `requestPermissions` جدا می‌فرستد؛ `Activity` وقتی پنجره‌ای باز است درخواست بعدی را بی‌درنگ با نتیجهٔ خالی برمی‌گرداند. | فقط پنجرهٔ اعلان دیده می‌شود و پیامک و دوربین بی پرسش «تأیید نشد» ثبت می‌شوند (`smsGranted:false`، `cameraGranted:false`؛ fixture `B126-grant-all-concurrent-requests`). | همهٔ مجوزهای اندرویدی در یک `RequestMultiplePermissions`؛ نتیجهٔ هر کلید از وضعیت واقعی گوشی (`b126GrantAllAsksAllDevicePermissionsInOneDialog`). |
| **B127** | کلید «کلیپ‌بورد» اول `navigator.clipboard.readText` را می‌آزماید؛ `MainActivity` هیچ `WebChromeClient.onPermissionRequest` ندارد، پس درخواست `clipboard-read` رد می‌شود (فرض از کد؛ روی دستگاه آزموده نشده) و `{clipboard:false, clipboardGranted:false}` نوشته می‌شود. | کلیپ‌بورد در APK هرگز فعال نمی‌شود؛ اندروید برای خواندن کلیپ‌بورد در پیش‌زمینه مجوز زمان اجرا ندارد. | بی‌درنگ فعال (همان شاخهٔ `if(br)` خود WebView): `{clipboard:true, clipboardGranted:true}` و «دسترسی «…» فعال شد» (`b127ClipboardIsGrantedAtOnce`، شامل «اعطای همه» با مجوزهای داده‌شده). |

شمارهٔ بعدی اشکال WebView: **B128**.

#### مقایسهٔ تصویری
- قطعهٔ تازه: صفحهٔ دسترسی‌ها پس از کنش‌ها با پیام کوتاه سراسری روی آن. مرجع‌ها `docs/references/phaseC/permissions-{off-toast,after-reset}-{dark,light}` (`tools/reference-capture/screens/permissions-actions.cjs`، بی پل = گوشی «فقط حافظه»؛ `isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳).
- پس از ذخیرهٔ پروفایل قطعهٔ تصویری تازه‌ای نیست (همان پیام سراسری `.hn-toast` که از C-1b مقایسه شده و همان کارت «بیشتر»/آواتار خانه با دادهٔ تازه).

#### commitها و CI
- کد `aaddd0e` — run 52175333455: هر دو job ❌ **فقط گذرا**: «Build debug APK» با `IOException` در `MavenArtifactFetcher` در ۳۵۰ آزمون تصویری Robolectric (هیچ شکست واقعی)؛ «Accounting and UI regression tests» با یک آزمون قدیمی WebView که پس از ۶۵ ثانیه timeout شد («Back on the idle dashboard opens the exit prompt…»؛ WebView دست نخورده). محلی: `PermissionsWriteRulesTest` (۷)، `ProfileWriteRulesTest` (۵)، `SettingsWriteRulesTest`، `PermissionsViewModelTest`، `ProfileViewModelTest`، `ProfilePageRulesTest`، `ProfileSaveRulesTest` سبز؛ تازگی fixture در node سبز.
- مستندات `1ea1b62` (head نهایی C-8c، کد همان `aaddd0e`) — run 52176366115: «Build debug APK» ✅ و «Accounting and UI regression tests» ✅ (**هر دو job سبز**).
- **مقایسهٔ تصویری** (artifact `native-screenshots` همان run با `formdelta.py`): `permissions-{off-toast,after-reset}-{dark,light}` ۴ جفت، |ΔCy| بیشینه ۰٫۶dp، میانگین ۰٫۲۲dp؛ لبهٔ چپ نوار پیشرفت پیام کوتاه ۳–۶px جابه‌جاست (پذیرفتنی، بی اصلاح).
- **موارد بازبینی مالک (C-8c):** (۱) B127 (کلیپ‌بورد) از کد استنباط شده (`MainActivity` هیچ `onPermissionRequest` ندارد)، روی گوشی آزموده نشده؛ (۲) متن پیام B124 («برای فعال‌سازی اثر انگشت، ابتدا قفل امنیتی را …») نوشتهٔ خود Native است، نه WebView؛ (۳) پنجره‌های واقعی مجوز اندروید فقط در پیش‌نمایش debug باز می‌شوند (`MainActivity` دست نخورده).

## فاز C — C-9: «سال مالی و دوره‌ها» — بخش ۱: «تعریف دوره مالی جدید» و پنجره‌های تأیید بستن اتوماتیک/بازگشایی (۲۰۲۶-۱۲-۲۹)

> **وضعیت:** بخش ۱ از C-9 ✅ (run 52389628292 روی `8f07e4c` هر دو job سبز؛ C-9 در ۲۰۲۶-۱۲-۲۸ از C-9b جدا شد). شماره‌های B از **B128** (در این بخش اشکال تازه‌ای ثبت نشد). **بخش ۲** (بستن اتوماتیک، بستن دستی گام‌به‌گام با اسناد اختتامیه/افتتاحیه و بازگشایی) **منتظر تصمیم مالک** است (پرسش‌های ۱ تا ۴ پایین)، چون رفتار WebView در `G4`/`Bq` حسابداری را عوض می‌کند و درست کردنش دو تفسیر معقول دارد.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db`: جدول `fiscal_years` (جایگزینی کامل به ترتیب آرایه، مثل `Qh`) و کلید `hesabno:active_fiscal_year_id` در `stored_values` (`B2`)، هر دو در یک تراکنش Room؛ هرگز `kv_store`، و `hesabno:currency` نه خوانده و نه نوشته می‌شود. مرجع رفتار: کامپوننت `Lq` با `vS`/`H4`/`Qh`/`Iq`/`B2`/`yS` در `067-inline.js` (دکمهٔ «+»، `L`، پنجره‌های `Z`، `S` و `Y`).

- **«+» (`title="تعریف دوره مالی جدید"`):** پنجرهٔ «تعریف دوره مالی جدید» با عنوان «سال مالی {سال فعال + ۱}» و بازهٔ ۱ فروردین تا آخر اسفند همان سال (پیش‌فرض‌های نمای بند ۶؛ عنوان بی‌رقم ⇒ ۱۴۰۶، اصلاح بند ۶ — WebView «سال مالی 1»)، کادر یادداشت و «انصراف»/✕/«ثبت دوره مالی». «بازهٔ دوره مالی» انتخابگر `ul` (همان `ReportRangePickerSheet` برش 9-2/C-1c، هر بار تازه مثل `key={fiscalPicker}`) را باز می‌کند و «تأیید» دو تاریخ را در فرم می‌گذارد.
- **«ثبت دوره مالی» (`L`):** عنوان پس از `trim()` جاوااسکریپت خالی ⇒ هیچ نوشتن، حلقهٔ صورتی `ring-1 ring-rose-500/30` دور کادر (تا عنوان پر شود) و پیام «لطفاً عنوان دوره مالی را وارد کنید»؛ وگرنه دورهٔ تازه `{id: "fy-" + Date.now(), title, startDate: trim || امروز, endDate: trim || "1406/12/29", isClosed: false, status: "active", closingNotes: trim || —}` در ابتدای آرایه و **همهٔ** دوره‌های دیگر `{...We, status: "closed"}` (`isClosed` دست نمی‌خورد؛ نمایش این حالت «غیرفعال‌ولی‌بسته‌نشده» تصمیم پیشین مالک است)، سال فعال = شناسهٔ تازه، بستن پنجره، خواندن دوباره و پیام سراسری «دوره مالی جدید «…» ایجاد شد» (`clean` نشان ✓ را برمی‌دارد). فهرست پایه همان `u = vS()` است: دوره‌های ذخیره‌شده بی سال نمونهٔ 059 (که WebView هنگام بارگذاری حذف می‌کند)، یا اگر هیچ دوره‌ای نیست سال پیش‌فرض `H4` (Native آن را هنگام باز شدن نمی‌نویسد — تصمیم بند ۶ — ولی هنگام ثبت مثل WebView در فهرست می‌آید). یادداشت و حالت «ارسال‌شده» مثل `useState` های `Lq` میان «انصراف» و «+» بعدی می‌مانند و فقط ثبت موفق (یا باز شدن دوبارهٔ صفحه) پاکشان می‌کند.
- **نوار پایین «باز کردن/بستن اتوماتیک سال های مالی» و «بستن اتوماتیک سال مالی» جزئیات (`_(!0)`):** پنجرهٔ تأیید `S` برای **سال فعال `f`** (نه کارت انتخاب‌شده): شرح با عنوان سال، «سود (زیان) خالص دوره» (`+…`؛ زیان علامت‌دار — اصلاح «مبلغ منفی» بند ۶، WebView فقط « ریال»)، شمار حساب‌های موقت و دائم، «عنوان دوره مالی جدید» از پیش‌نمایش `yS` (همان `FiscalYearPreview` بند ۶)، تیک «صحت مانده‌ها و صدور اسناد را تایید می‌کنم.» که دکمهٔ «بستن و ایجاد دوره جدید» را از `opacity-40` و غیرفعال بیرون می‌آورد؛ ✕/«انصراف» تیک را پاک می‌کند.
- **«بازگشایی مجدد سال مالی» (`oe(m)`):** پنجرهٔ تأیید `Y` («بازگشایی سال مالی بسته‌شده»، عنوان همان دورهٔ بسته با رنگ کهربایی، «انصراف»/«تایید بازگشایی») روی پنجرهٔ جزئیات.
- **وصل‌نشده تا تصمیم مالک (بخش ۲):** «بستن و ایجاد دوره جدید» (`G4` خودکار)، «بستن دستی سال مالی (گام‌به‌گام)» (پنجرهٔ چهارمرحله‌ای `P` و `G4` دستی) و «تایید بازگشایی» (`Bq`) فقط نام خود را به `onUnwired` می‌دهند (`AUTO_CLOSE_CONFIRM`، `MANUAL_CLOSE`، `REOPEN_CONFIRM`) و هیچ نمی‌نویسند.
- **کد:** `FiscalPeriodWriteRules`، `EditFiscalYearsUseCase` (ساعت تزریقی `Date.now`)، `FiscalYearWriteRepository`/`FiscalYearWriteRepositoryImpl`، `FiscalYearWriteMapper` (`closingNotes` در `extraJson`، `status` غیررشته‌ای قدیمی جایگزین می‌شود)، مدل‌های `FiscalNewPeriodPlan`/`FiscalWriteResult`؛ رابط: `FiscalDialogs.kt` (`FiscalNewPeriodDialog`، `FiscalAutoCloseDialog`، `FiscalReopenDialog`، کادر تیک بومی Chromium)، `FiscalDialogPalette`، `FiscalDialogActions`، `FiscalNewPeriodUi`/`FiscalAutoCloseUi`/`FiscalReopenUi`، `FiscalYearsUiState` (+ پنجره‌ها، انتخابگر، پیام)، `FiscalYearsViewModel(edit)`، `FiscalYearsScreen(dialogs)`، `FiscalYearsUnwiredAction` (+ `AUTO_CLOSE_CONFIRM`/`REOPEN_CONFIRM`)؛ `AppContainer.fiscalYearWriteRepository`/`editFiscalYears`؛ میزبان پیش‌نمایش `FiscalYearsHost` بیرون از `setContent` (Back: انتخابگر ← پنجره ← لایه ← جزئیات ← «بیشتر»؛ پیام سراسری ۸۸dp). بی تغییر شِما.
- **آزمون‌ها:** `FiscalYearsWriteRulesTest` (تفاضلی در برابر **کد واقعی کامپوننت `Lq`** با دفترکل واقعی `gl`…`Nr` و اجراکنندهٔ کوچک React، `Rt` و `Date.now` ثابت، بی هیچ تابع جعلی (`stubs: []`): مولد `tools/js/native-fiscal-write-fixtures.cjs`، fixture `app/src/test/resources/fiscal/js-fiscal-write-fixtures.json` — ۸ سناریو: پیش‌پر و ثبت، عنوان/بازه/یادداشت دلخواه با فاصله، عنوان خالی (حلقه و پیام، بی نوشتن)، «انصراف»/✕ با یادداشت ماندگار، بی دوره (پیش‌فرض `H4`)، عنوان سال فعال بی‌رقم، پنجرهٔ بستن اتوماتیک با تیک، پنجرهٔ بازگشایی؛ پس از هر گام `hesabno:fiscal_years`، سال فعال، پیام، پنجره‌ها و فرم برابر؛ تازگی `tests/native-fiscal-write-fixtures.test.cjs`؛ به‌علاوهٔ پیش‌نمایش پنجرهٔ بستن، زیان علامت‌دار، بی use case بی نوشتن، حذف سال نمونهٔ 059 و `closingNotes`، نگاشت `status` قدیمی، `trim` جاوااسکریپت)، `FiscalActionsScreenshotTest` (۶ نما × ۲ تم با ViewModel/use case/مخزن واقعی روی جدول‌های درون‌حافظه)؛ `FiscalYearsScreenScreenshotTest` و `FiscalYearsViewModelTest` بند ۶ بی‌تغییر (نام دکمه‌ها هنوز به `onUnwired` می‌رسد).
- **تفاوت‌های شناخته‌شده:** محوشدگی پشت پنجره (`backdrop-blur-xs`) کشیده نمی‌شود (مثل C-7b). پنجره‌ها با لمس لایهٔ پشت بسته نمی‌شوند (WebView هم `onClick` روی لایه ندارد).

#### اصلاح‌های فقط Native
در این بخش اشکال تازه‌ای نیست؛ دو اصلاح قبلی بند ۶ در پنجره‌های تازه هم به کار رفت (پیش‌پر عنوان بی‌رقم ⇒ ۱۴۰۶؛ زیان علامت‌دار به‌جای مبلغ خالی). شمارهٔ بعدی اشکال WebView: **B128**.

#### پرسش‌های مالک (پیش از بخش ۲؛ اعداد از اجرای **کد واقعی** `G4`/`Bq` روی دادهٔ مرجع `main`، امروز ۱۴۰۵/۰۹/۲۲)
1. **سند افتتاحیه حساب‌ها را دوبار می‌شمارد.** `G4` مانده‌ی پایان سال هر حساب دائم را در `initialBalance` سال تازه می‌گذارد **و** یک سند انتقال زنده «سند افتتاحیه سال مالی 1406» به مبلغ جمع مانده‌های مثبت (۱۷۸٬۶۶۹٬۰۰۰) از نخستین بانک («ملت»، وگرنه «صندوق اصلی») به «سود (زیان) انباشته» ثبت می‌کند؛ پس مانده‌ی «ملت» از ۱۶۴٬۷۱۹٬۰۰۰ به **−۱۳٬۹۵۰٬۰۰۰** می‌رسد. **پیشنهاد:** مانده‌ها فقط با `initialBalance` منتقل شوند (دقیق) و سند افتتاحیه فقط به‌عنوان رکورد سال (`openingDocNumber`، `totalPermanentTransferred` در «تراز اختتامیه») بماند، نه سند زندهٔ دفتر. جایگزین: دقیقاً مثل WebView.
2. **بازگشایی اسناد سال تازه را پاک می‌کند.** `Bq` تراکنش‌ها و سرفصل‌ها را با بایگانی سال بسته **جایگزین** می‌کند: هر سندی که پس از بستن ثبت شده (و سند افتتاحیه) و هر سرفصل تازه از بین می‌رود؛ سال تازه «بسته» و بی بایگانی می‌ماند. **پیشنهاد:** بازگشایی فقط برای آخرین سال بسته و فقط وقتی سال بعدش جز سند افتتاحیه سندی ندارد؛ در آن صورت سال تازهٔ خودساخته حذف و بایگانی برگردانده می‌شود، وگرنه پیام و هیچ نوشتن. جایگزین: ادغام اسناد سال تازه با بایگانی، یا دقیقاً مثل WebView.
3. **سند اختتامیه پس از بازگشایی درآمد زنده می‌شود.** بایگانی شامل سند اختتامیه (`type: "income"` به مبلغ سود خالص روی «سود (زیان) انباشته»، دستهٔ «بستن حساب‌ها») است و `Bq` آن را به دفتر برمی‌گرداند: «سود (زیان) انباشته» ۰ ⇒ ۱۵۵٬۰۲۳٬۰۰۰ و گزارش‌ها درآمدی دوبرابر می‌بینند. **پیشنهاد:** بازگشایی سند اختتامیهٔ خود همان بستن را برمی‌دارد.
4. **حساب موقت با ماندهٔ منفی جمع مثبت می‌خورد.** `yS` برای سرفصل درآمد/هزینه `Math.abs(balance)` را جمع می‌زند؛ درآمدی که برگشتش بیشتر از خودش است درآمد شمرده می‌شود و سود را بالا می‌برد. **پیشنهاد:** مانده‌ی علامت‌دار (درآمد منفی از کل درآمد کم شود). جایگزین: مثل WebView.
- **اصلاح برنامه‌ریزی‌شده بی پرسش (بخش ۲، شمارهٔ B همان‌جا):** وقتی همهٔ دوره‌ها بسته‌اند `Iq` نخستین دوره (بسته) را «فعال» می‌دهد و نوار پایین بستن دوبارهٔ همان سال بسته را پیشنهاد می‌کند؛ Native پنجره را برای سال بسته باز نمی‌کند.

#### مقایسهٔ تصویری
- قطعه‌های تازه: پنجرهٔ «تعریف دوره مالی جدید» (پیش‌پر، و عنوان خالی با حلقه و پیام)، فهرست پس از ثبت با پیام سراسری، پنجرهٔ «بستن اتوماتیک سال مالی» (بی تیک/با تیک) و پنجرهٔ «بازگشایی سال مالی بسته‌شده». مرجع‌ها `docs/references/phaseC/fiscal-{new-period,new-period-error,new-created,auto-confirm,auto-confirm-checked,reopen-confirm}-{dark,light}` (`tools/reference-capture/screens/fiscal-actions.cjs`؛ همان seed بند ۶؛ `isMobile`، `--font-render-hinting=none`، ۳۹۳×۸۷۳؛ در نمای خطا فوکوس پیش از «ثبت» از کادر برداشته می‌شود، مثل لمس واقعی روی گوشی).
- جدول مقایسه (پس از CI سبز run 52389628292) در بخش «commitها و CI» پایین: بیشینه ۰٫۵dp.

#### commitها و CI
- کد `a216fee` — run 52387185280: «Accounting and UI regression tests» ✅؛ «Build debug APK» ❌ واقعی: `compileDebugUnitTestKotlin` (import افزونهٔ assert آزمون‌های compose در `FiscalActionsScreenshotTest`) ⇒ اصلاح `17ada05`.
- `17ada05` — run 52388136476: «Build debug APK» ❌ واقعی (`FiscalActionsScreenshotTest.autoConfirm*` سطر ۱۹۶: متن غیرفعال «بستن و ایجاد دوره جدید» در والد قابل‌لمس کارت پنجره ادغام می‌شد) ⇒ اصلاح `8f07e4c` (کارت پنجره دیگر گرهٔ قابل‌لمس نیست؛ لمس روی آن مثل پیش به لایهٔ پشت می‌رسد که کاری نمی‌کند).
- **`8f07e4c` (head نهایی کد بخش ۱) — run 52389628292: «Build debug APK» ✅ و «Accounting and UI regression tests» ✅ (هر دو job سبز).**

| نما (تیره و روشن) | جفت متن | بیشینهٔ ΔCy | میانگین | یادداشت |
|---|---|---|---|---|
| `fiscal-new-period` | ۱۰ | ۰٫۲dp | ۰٫۰۷ | دکمه‌ها: مرکز افقی ≤ ۰٫۲ (dR/dL بزرگ فقط چون مرجع جعبهٔ `button` و Native جعبهٔ متن است) |
| `fiscal-new-period-error` | ۶۳ | ۰٫۵dp | ۰٫۱۵ | حلقهٔ صورتی و پیام منطبق |
| `fiscal-new-created` | ۶۳ | ۰٫۵dp | ۰٫۱۸ | فهرست با دورهٔ تازه + پیام سراسری |
| `fiscal-auto-confirm` | ۱۲ | ۰٫۵dp | ۰٫۲۸ | ۴ جفت کاذب «سال مالی» (متن `strong` مرجع با ردیف‌های فهرست زیر لایه) کنار گذاشته شد |
| `fiscal-auto-confirm-checked` | ۱۲ | ۰٫۵dp | ۰٫۲۸ | تیک و دکمهٔ پررنگ منطبق (بازبینی چشمی side-by-side) |
| `fiscal-reopen-confirm` | ۳ (+ متن بند) | ۰٫۲dp | ۰٫۲۰ | بند «آیا از بازگشایی …» ۰٫۰dp؛ ۵ جفت کاذب «سال مالی» کنار گذاشته شد |

- **مقایسهٔ تصویری بخش ۱** (artifact `native-screenshots` همان run 52389628292، `text-delta.py --loose` + `side-by-side.py`): ۱۲ جفت، **بیشینه ۰٫۵dp**؛ هیچ ناهمخوانی بالای ~۱dp نبود، پس اصلاح تصویری لازم نشد. **C-9 بخش ۱ ✅.**

## فاز C — C-9: «سال مالی و دوره‌ها» — بخش ۲: بستن اتوماتیک، بستن دستی چهارمرحله‌ای و بازگشایی (۲۰۲۶-۱۲-۲۹)

> **وضعیت:** بخش ۲ از C-9 ✅ (head کد نهایی `9477cf8`، run 52475045746 هر دو job سبز؛ مقایسهٔ تصویری بیشینه ۰٫۸dp). شماره‌های B: **B128–B137** (شمارهٔ بعدی **B138**). **C-9 کامل است جز C-9b** (خروجی‌ها).

### تصمیم‌های مالک (۲۰۲۶-۱۲-۲۹ ساعت ۱۰:۰۱ +۰۳:۳۰ — هر چهار پیشنهاد بخش ۱ پذیرفته شد)
1. سند افتتاحیه فقط رکورد سال است (دیدنی/چاپی) و مانده‌ها فقط با `initialBalance` = ماندهٔ پایان سال هر حساب دائم منتقل می‌شوند ⇒ **B128**.
2. فقط آخرین سال بسته و فقط وقتی سال بعدش جز سند افتتاحیه چیزی ندارد بازگشایی می‌شود؛ وگرنه دکمه غیرفعال با پیام توضیحی فارسی (متن Native)؛ هیچ داده‌ای از بین نمی‌رود ⇒ **B129**.
3. بازگشایی سند اختتامیهٔ خود و رکورد افتتاحیه/وضعیت سال بعد را پاک برمی‌دارد ⇒ **B130**.
4. سود/زیان حساب‌های موقت با ماندهٔ علامت‌دار، نه `Math.abs` ⇒ **B131**.
- و اصلاح برنامه‌ریزی‌شدهٔ بخش ۱: وقتی همهٔ دوره‌ها بسته‌اند نوار/پنجره بستن سال بسته را پیشنهاد نمی‌کند ⇒ **B132**.

نوشتن فقط در پایگاه پیش‌نمایش `maymoney_native.db`، هر کنش در **یک تراکنش Room**: `fiscal_years` (جایگزینی کامل به ترتیب آرایه)، `hesabno:active_fiscal_year_id` (`stored_values`)، سرفصل‌های `hesabno:accounts_v5` (`accounts`) و `transactions`/`transaction_legs`. هرگز `kv_store`، `hesabno:currency` نه خوانده و نه نوشته می‌شود. مرجع رفتار: `G4`، `Bq`، `yS`، `Oe`، `$e`، `pe`، `_e` و پنجرهٔ `P` در کامپوننت `Lq` (`067-inline.js`).

### چه ساخته شد
- **بستن اتوماتیک («بستن و ایجاد دوره جدید»، `Oe` ⇒ `G4` با `mode: "auto"`):** فقط با تیک «صحت مانده‌ها…». سال فعال `Iq` بسته می‌شود: `isClosed: true`، `status: "closed"`، `closedAt: "<تاریخ> 23:59"`، `closedBy`، `closingDocNumber` = بیشینهٔ `documentNumber || id` + ۱، `openingDocNumber: 1`، `closingNotes` (پیش‌فرض «بستن سال مالی به صورت خودکار/دستی»)، `nextFiscalYearId`، `summary` (جمع‌ها، مقصد، `totalPermanentTransferred`، ردیف‌های دائم/موقت، تاریخ بستن)، `archivedTransactions` = همهٔ اسناد زنده (بی‌اتلاف، با ردیف‌های مرکب) + سند اختتامیه (`title: "سند اختتامیه …"`، `category: "بستن حساب‌ها"`، حساب مقصد، `|net|`، درآمد/هزینه، `23:59`، یادداشت WebView)، `archivedAccounts` = سرفصل‌های پیش از بستن؛ سال تازه `{id: "fy-<سال شروع>", title, startDate, endDate, isClosed: false, status: "active", previousFiscalYearId}` در ابتدای آرایه، سال بسته دوم، بقیه دست‌نخورده؛ سال فعال تازه؛ پیام «سال مالی با موفقیت بسته شد و «…» ایجاد گردید ✓».
- **بستن دستی چهارمرحله‌ای (`P`، برگردان دقیق رابط):** «بستن دستی سال مالی (گام‌به‌گام)» در جزئیات سال باز ⇒ پنجرهٔ تمام‌صفحه (روی ۳۹۳px کارت `max-w-lg` تمام‌صفحه است): سربرگ با `SlidersHorizontal` بنفش و «بستن دستی سال مالی · مرحله N از ۴»، زبانه‌های «۱. تاریخ و شرح / ۲. سود/زیان / ۳. حساب‌های دائم / ۴. سال جدید» با خط بنفش زیر گام جاری، گام ۱ «تاریخ سند اختتامیه:» (کادر `font-mono` چپ‌چین) و «یادداشت سند اختتامیه:» (`textarea rows=3`)، گام ۲ جعبهٔ «درآمد کل / هزینه کل / سود (زیان) خالص» و `select` «حساب مقصد سود/زیان:» با سه گزینهٔ ثابت WebView («سود (زیان) انباشته (استاندارد)»، «سرمایه اولیه»، «آورده نقدی»؛ فهرست کشویی Compose مثل C-1c)، گام ۳ فهرست حساب‌های دائم (`max-h-60` با اسکرول، لوگوی بانک 069، مبلغ `Math.abs` نمایشی مثل WebView)، گام ۴ «عنوان سال جدید:» و «بازهٔ سال مالی جدید:» (انتخابگر `ul` همان 9-2)؛ پانویس «مرحله قبل» (گام ۱ `opacity-40` بی لمس) و «مرحله بعد»/«تایید و صدور اسناد». پیش‌پرها مثل `_e` (تاریخ بستن، «بستن دستی سال مالی … و صدور اسناد اختتامیه و افتتاحیه»، عنوان/بازهٔ سال بعد)؛ مقصد (`C`) مثل `useState` میان باز شدن‌ها می‌ماند. «تایید و صدور اسناد» = `G4` با `mode: "manual"`، تاریخ/یادداشت/مقصد/عنوان/بازهٔ فرم؛ پیام «عملیات بستن دستی به پایان رسید و «…» فعال شد ✓». ✕ و Back پنجره را می‌بندند.
- **بازگشایی («تایید بازگشایی»، `pe` ⇒ `Bq` با اصلاح‌های B129/B130):** اسناد بایگانی بی سند اختتامیهٔ همان بستن به جدول اسناد برمی‌گردند (جای سند افتتاحیهٔ قدیمی WebView اگر بود)، `initialBalance` هر سرفصل از `archivedAccounts`، سال بعد خودساخته (`nextFiscalYearId`) حذف، کلیدهای بستن سال (و یادداشت پیش از بستن به جای خود) برمی‌گردند، سال فعال = سال بازگشایی‌شده؛ پیام ««…» مجدداً بازگشایی و به عنوان سال جاری تنظیم شد ✓». بستن ⇒ بازگشایی دادهٔ `fiscal_years`/`accounts`/`transactions` را دقیقاً به پیش از بستن برمی‌گرداند (آزمون).
- **پیش‌نمایش بستن (کارت‌ها، جزئیات، تراز آزمایشی، پنجرهٔ تأیید، گام ۲) همان ارقامی است که بسته می‌شود** (`FiscalYearPageRules.preview` ⇐ `FiscalCloseRules.lines/totals`)؛ رفتار `yS` WebView در `webViewPreview` برای آزمون مرجع بند ۶ می‌ماند (`view(..., webViewClosing = true)`).
- **کد:** دامنه `FiscalCloseRules`، `FiscalReopenRules`، `EditFiscalYearsUseCase.close/reopenChecks/reopen`، مدل‌های `FiscalCloseRequest`/`FiscalCloseSnapshot`/`FiscalYearArchive`/`FiscalCarriedBalance`/`FiscalCloseLine`/`FiscalCloseSummary`/`FiscalOpeningDocument`/`FiscalYearWrite`/`FiscalClosePlan`/`FiscalReopenPlan`/`FiscalReopenCheck`/`FiscalCloseDecision`؛ داده `FiscalCloseDao` (DAO تازهٔ Room روی جدول‌های موجود، بی تغییر شِما)، `FiscalCloseMapper` (کلیدهای `openingDocument`، `nativeCarriedBalances`، `nativeClosingNotesBeforeClose` در `extraJson`)، `FiscalYearWriteRepositoryImpl.closeSnapshot/applyClose/applyReopen`، `AppContainer` (`closeDao`)؛ رابط `FiscalManualCloseDialog`، `FiscalManualPalette`، `FiscalManualCloseUi`/`FiscalManualRowUi`، دکمه‌های نهایی وصل (`FiscalDialogActions.onAutoConfirm/onReopenConfirm/onManual…`)، حالت غیرفعال بازگشایی در `FiscalPeriodSheet` (`FiscalDetailUi.reopenBlocked`)، `FiscalYearsViewModel` (بستن/بستن دستی/بازگشایی/نگهبان‌ها)، میزبان پیش‌نمایش (Back: انتخابگر ← پنجره‌ها ← بستن دستی ← لایه ← جزئیات).

### اصلاح‌های فقط Native (WebView چه می‌کند / چرا اشکال است / Native چه می‌کند)
- **B128 — سند افتتاحیهٔ دوبارشمار (تصمیم مالک ۱).** WebView: `G4` ماندهٔ هر حساب دائم را در `initialBalance` می‌گذارد **و** سند انتقال زندهٔ «سند افتتاحیه» به مبلغ جمع مانده‌های مثبت (۱۷۸٬۶۶۹٬۰۰۰) از نخستین بانک به «سود (زیان) انباشته» ثبت می‌کند؛ ماندهٔ درختی را هم روی والد و هم روی فرزند می‌گذارد و حساب دائم با ماندهٔ صفر و والد ریشه را دست نمی‌زند (حرکاتش بایگانی می‌شود و `initialBalance` کهنه می‌ماند). چرا اشکال: «ملت» ۱۶۴٬۷۱۹٬۰۰۰ ⇒ −۱۳٬۹۵۰٬۰۰۰ و حساب سرمایه +۱۷۸٬۶۶۹٬۰۰۰ اضافه. Native: هیچ سند زنده‌ای نمی‌ماند؛ سند افتتاحیه (همان شکل `X` به‌علاوهٔ `lines` حساب‌های دائم) کلید `openingDocument` سال تازه است (دیدنی/چاپی؛ چاپ در C-9b)؛ هر سرفصل غیرموقت (فعال یا نه) ماندهٔ **خودش** را می‌گیرد (ماندهٔ درختی منهای ماندهٔ درختی فرزندان مستقیم) تا ماندهٔ درختی همهٔ سرفصل‌ها پس از بستن دقیقاً همان ماندهٔ پایان سال باشد، حساب مقصد `+ net`، موقت‌ها ۰؛ پیش از نوشتن با موتور دفترکل بازسنجی می‌شود و ناهمخوانی (نام تکراری، شاخهٔ موقت/دائم درهم) ⇒ هیچ نوشتن و پیام «ساختار سرفصل‌ها … سال مالی بسته نشد.».
- **B129 — بازگشایی داده را پاک می‌کرد (تصمیم مالک ۲).** WebView: `Bq` اسناد و سرفصل‌ها را با بایگانی **جایگزین** می‌کند؛ هر سند و سرفصلی که پس از بستن ثبت شده از بین می‌رود (fixture: سند ۶۰۰۱). Native: فقط آخرین سال بسته (بیشترین تاریخ شروع میان دوره‌های بسته)، فقط وقتی اسناد زنده جز سند افتتاحیهٔ قدیمی WebView نیستند و سرفصل‌های بایگانی (نام/گروه/والد) و `initialBalance` پس از بستن دست نخورده‌اند؛ وگرنه «بازگشایی مجدد سال مالی» کم‌رنگ (`opacity .4`) و بی لمس با پیام زیر آن (متن نوشتهٔ Native): «فقط آخرین سال مالی بسته‌شده («…») قابل بازگشایی است.» / «در «…» N سند ثبت شده است؛ برای حفظ اطلاعات، بازگشایی فقط وقتی ممکن است که سال بعد جز سند افتتاحیه سندی نداشته باشد.» / «سرفصل حساب‌ها پس از بستن این سال تغییر کرده است؛ برای حفظ اطلاعات، بازگشایی ممکن نیست.». نگهبان پیش از نوشتن دوباره سنجیده می‌شود. در دادهٔ مرجع `main` سال ۱۴۰۴ بسته است ولی ۱۴۰۵ ۳۹ سند دارد ⇒ بازگشایی ۱۴۰۴ غیرفعال (آزمون تفاضلی بخش ۱ این را واگرایی ثبت‌شده می‌سنجد).
- **B130 — سند اختتامیه پس از بازگشایی درآمد زنده می‌شد (تصمیم مالک ۳).** WebView: سند اختتامیهٔ بایگانی‌شده به دفتر برمی‌گردد («سود (زیان) انباشته» ۰ ⇒ ۱۵۵٬۰۲۳٬۰۰۰، درآمد گزارش‌ها دوبرابر)، سال تازه `isClosed: true` بی بایگانی می‌ماند و کلیدهای بستن روی سال بازگشایی‌شده می‌مانند. Native: سند اختتامیهٔ همان بستن (دستهٔ «بستن حساب‌ها» با شمارهٔ `closingDocNumber`) کنار گذاشته می‌شود، سال بعد خودساخته (با رکورد افتتاحیه‌اش) حذف، کلیدهای بستن پاک و یادداشت پیش از بستن برمی‌گردد، دوره‌های باز دیگر فقط `status: "closed"` (`isClosed` دست نمی‌خورد، مثل `L`).
- **B131 — `Math.abs` حساب‌های موقت (تصمیم مالک ۴).** WebView: `yS` قدرمطلق ماندهٔ هر درآمد/هزینه را جمع می‌زند؛ درآمدی که برگشتش بیشتر است درآمد شمرده می‌شود. Native: ماندهٔ علامت‌دار (ردیف‌های موقت هم علامت‌دار نمایش داده می‌شوند).
- **B132 — بستن دوبارهٔ سال بسته (برنامه‌ریزی‌شده).** WebView: وقتی همهٔ دوره‌ها بسته‌اند `Iq` نخستین دوره را می‌دهد و نوار پایین پنجرهٔ بستن همان سال بسته را باز می‌کند. Native: نوار و «بستن دستی» پنجره باز نمی‌کنند و پیام «همهٔ دوره‌های مالی بسته شده‌اند؛ برای ادامه، یک دوره مالی جدید تعریف کنید.» (متن Native) می‌دهند؛ قاعدهٔ بستن هم آن را رد می‌کند.
- **B133 — جمع والد و فرزند دوبار.** WebView: `yS` ماندهٔ درختی هر سرفصل موقت را جمع می‌زند، پس «خوراک» (۵٬۸۹۰٬۰۰۰، شامل «نان و لبنیات») و «نان و لبنیات» (۱٬۳۲۰٬۰۰۰) هر دو در هزینه می‌آیند. چرا اشکال: هزینه ۱٬۳۲۰٬۰۰۰ بیشتر و سود کمتر از واقع. Native: جمع درآمد/هزینه از ماندهٔ **خودِ** هر سرفصل (ردیف‌های تراز آزمایشی همان ماندهٔ درختی WebView را نشان می‌دهند).
- **B134 — سرفصل غیرفعال کنار گذاشته می‌شد.** WebView: `yS` سرفصل `!active` را نه در سود/زیان می‌آورد نه منتقل می‌کند، ولی `G4` اسنادش را بایگانی و موقتش را صفر می‌کند ⇒ مانده‌اش گم می‌شود («سرگرمی قدیمی» ۷۰۰٬۰۰۰). Native: همهٔ سرفصل‌ها، فعال یا نه، بسته/منتقل می‌شوند و در تراز آزمایشی می‌آیند. نتیجه روی دادهٔ مرجع: هزینه ۵۵٬۸۲۷٬۰۰۰ (WebView ۵۶٬۴۴۷٬۰۰۰)، سود ۱۵۵٬۶۴۳٬۰۰۰ (WebView ۱۵۵٬۰۲۳٬۰۰۰)، ۱۳ حساب موقت (WebView ۱۲)؛ زیان سناریوی `loss` −۲۴۴٬۳۵۷٬۰۰۰ (WebView −۲۴۴٬۹۷۷٬۰۰۰). **(B133/B134 بازبینی مالک: حسابداری «بستن همهٔ حساب‌های موقت» از کد استنباط شده؛ رقم‌های نمایشی بند ۶ هم عوض شدند.)**
- **B135 — دوره‌ای با شناسهٔ سال تازه پاک می‌شد.** WebView: `re = n.filter(he => he.id !== s.id && he.id !== T)` هر دوره‌ای با شناسهٔ `fy-<سال>` (مثلاً سال پیش‌فرض یا سال بستهٔ قبلی) را حذف می‌کند؛ کلید سند غیرعددی بیشینه را `NaN` می‌کند (شمارهٔ سند اختتامیه `null`). Native: دوره می‌ماند و سال تازه `fy-<سال>-<Date.now()>` می‌گیرد؛ کلید غیرعددی نادیده.
- **B136 — مقصد سود/زیان ناموجود.** WebView: گزینهٔ «آورده نقدی» گام ۲ حساب ندارد؛ `G4` سود را روی نامی می‌گذارد که در سرفصل‌ها نیست و از دفتر گم می‌شود (fixture). Native: هیچ نوشتن و پیام «خطا در ثبت بستن دستی: حساب «آورده نقدی» برای انتقال سود/زیان در سرفصل‌ها وجود ندارد؛ ابتدا آن را تعریف کنید.».
- **B137 — ارقام کهنهٔ متن React.** WebView روی گوشی: لایهٔ ارقام (`font-mono` روی ارقام) گرهٔ متن React را جا می‌گذارد، پس سربرگ پنجره همیشه «مرحله ۱ از ۴» و شمار «N دوره ثبت‌شده» پس از بستن/ثبت/بازگشایی کهنه می‌ماند (مرجع‌های `fiscal-manual-step2…4`، `fiscal-auto-done`؛ کد React خودش گام درست را می‌دهد — fixture). Native: گام و شمار واقعی.

### آزمون‌ها
- `FiscalCloseRulesTest` (تفاضلی در برابر **کد واقعی** `G4`/`Bq`/`Lq` با دفترکل واقعی و `__hesabnoNextId` ۵۰۰۰، بی تابع جعلی: مولد `tools/js/native-fiscal-write-fixtures.cjs` ⇒ `app/src/test/resources/fiscal/js-fiscal-close-fixtures.json`، ۷ سناریو: بستن اتوماتیک، بستن و بازگشایی، بازگشایی پس از سند تازه، بستن دستی کامل با رفت‌وبرگشت گام‌ها و ✕، مقصد ناموجود، زیان، همهٔ دوره‌ها بسته؛ تازگی و رفتار WebView در `tests/native-fiscal-write-fixtures.test.cjs`)؛ مخزن و use case واقعی روی جدول‌های درون‌حافظه (`FiscalCloseTestStore`): کلیدهای مشترک سال بسته/تازه، بایگانی بی‌اتلاف، سند اختتامیه، `archivedAccounts` و سند افتتاحیه برابر WebView؛ واگرایی‌ها صریح (۱۵۵٬۰۲۳٬۰۰۰ ⇐ ۱۵۵٬۶۴۳٬۰۰۰، «ملت» −۱۳٬۹۵۰٬۰۰۰ ⇐ ۱۶۴٬۷۱۹٬۰۰۰، سرمایه ۱۵۵٬۰۲۳٬۰۰۰ پس از بازگشایی ⇐ ۰، سند ۶۰۰۱ از بین رفته ⇐ نگه‌داشته)؛ بستن ⇒ بازگشایی دقیقاً همان JSON سال‌ها/سرفصل‌ها/اسناد؛ نگهبان‌ها؛ B132، B135، B136 و ناهمخوانی ساختار.
- `FiscalYearPageRulesTest`: آزمون مرجع بند ۶ با `webViewClosing = true` (برابری با `yS` واقعی بی‌تغییر) + آزمون تازهٔ ارقام Native (B131/B133/B134)؛ `FiscalYearsWriteRulesTest` (بخش ۱) نگهبان B129 را در سناریوی «reopen-dialog» واگرایی ثبت‌شده می‌سنجد و پیش‌نمایش پنجرهٔ تأیید را با ارقام Native؛ `FiscalYearsViewModelTest`/`FiscalYearsScreenScreenshotTest` با ارقام Native (توضیح B در خود آزمون).
- `FiscalActionsScreenshotTest`: `fiscal-{auto-confirm,auto-confirm-checked,auto-done,reopen-confirm,reopen-done,reopen-blocked,manual-step1…4,all-closed}-{dark,light}` با ViewModel/use case/مخزن واقعی (بستن، بستن دستی تا «تایید و صدور اسناد»، بازگشایی تا پیام).
- هیچ آزمونی حذف، Skip یا سست نشد.

### مقایسهٔ تصویری
- مرجع‌های تازهٔ WebView (تیره/روشن، `tools/reference-capture/screens/fiscal-actions.cjs`): `fiscal-manual-step{1,2,3,4}`، `fiscal-auto-done`، `fiscal-reopen-done`؛ `fiscal-reopen-confirm` از نو گرفته شد (پس از بستن ۱۴۰۵، چون بازگشایی ۱۴۰۴ در Native با B129 غیرفعال است). حالت‌های فقط Native بی مرجع: `fiscal-reopen-blocked`، `fiscal-all-closed`.
- تفاوت‌های عمدی داده: ارقام سود/هزینه و ردیف «سرگرمی قدیمی» (B131/B133/B134)، شمار دوره‌ها و گام سربرگ (B137)، فهرست پس از بازگشایی بی سال ۱۴۰۶ (B130). نماهای بند ۶ (`fiscal-list`، `fiscal-detail-open`، `fiscal-trial-temporary`) هم به همین دلیل ارقام/یک ردیف متفاوت دارند.
- جدول مقایسه (artifact `native-screenshots` run 52475045746 روی head نهایی `9477cf8`، `tools/reference-capture/compare/text-delta.py --loose` + بازبینی چشمی side-by-side؛ dp = px CSS):

| نما (تیره و روشن، هر دو برابر) | جفت متن | بیشینهٔ ΔCy | میانگین | یادداشت |
|---|---|---|---|---|
| `fiscal-auto-done` | ۶۳ | ۰٫۵dp | ۰٫۱۸ | فهرست با سال ۱۴۰۶ + پیام سراسری؛ عمدی: «۶ دوره ثبت‌شده» (B137، مرجع کهنه «۵») و «سود قطعی» سال بسته ۱۵۵٬۶۴۳٬۰۰۰ (B131/B133/B134) |
| `fiscal-reopen-confirm` | ۳ (+ ۶ جفت کاذب «سال مالی» با فهرست زیر لایه) | ۰٫۲dp | ۰٫۲۴ | پس از بستن ۱۴۰۵ (B129) |
| `fiscal-reopen-done` | ۵۱ | ۰٫۵dp | ۰٫۱۶ | عمدی (B130): کارت ۱۴۰۶ در Native حذف می‌شود، پس کارت‌های بعد از آن با مرجع جابه‌جاشده ۱۸۵٫۵dp (یک کارت + فاصله) سنجیده شدند (بی جابه‌جایی همه ۱۸۵٫۴)؛ «۵ دوره ثبت‌شده» و «سود جاری» ۱۵۵٬۶۴۳٬۰۰۰ |
| `fiscal-manual-step1` | ۹ | ۰٫۷dp | ۰٫۳۸ | «مرحله قبل» کم‌رنگ منطبق |
| `fiscal-manual-step2` | ۱۴ | ۰٫۸dp | ۰٫۴۴ | عمدی: هزینه «-۵۵،۸۲۷،۰۰۰» و سود «۱۵۵،۶۴۳،۰۰۰» (WebView «-۵۶،۴۴۷،۰۰۰»/«۱۵۵،۰۲۳،۰۰۰»، B131/B133/B134)؛ سربرگ «مرحله ۲ از ۴» (B137، WebView «۱ از ۴») |
| `fiscal-manual-step3` | ۲۴ | ۰٫۷dp | ۰٫۴۸ | پیش از اصلاح تا ۲٫۹dp (رانش padding ردیف‌ها، `48180e2`) و بریدن زودتر ردیف آخر (`9477cf8`) |
| `fiscal-manual-step4` | ۱۳ | ۰٫۷dp | ۰٫۲۸ | سربرگ «مرحله ۴ از ۴» (B137) |
| `fiscal-auto-confirm` / `-checked` | ۱۲ (+ ۴ کاذب) | ۰٫۵dp | ۰٫۲۶ | با ارقام Native «+۱۵۵،۶۴۳،۰۰۰ ریال» |
| `fiscal-new-period` / `-error` / `new-created` (بخش ۱، بازسنجی) | ۱۰ / ۶۳ / ۶۳ | ۰٫۵dp | ≤ ۰٫۱۸ | بی تغییر |

افقی: نزدیک‌ترین لبه/مرکز ≤ ۰٫۶dp (لبه‌های بزرگ‌تر فقط چون مرجع جعبهٔ `button`/بلوک تمام‌عرض و Native جعبهٔ متن است). نماهای فقط Native `fiscal-reopen-blocked` (دکمهٔ کم‌رنگ + پیام B129) و `fiscal-all-closed` (پیام B132) مرجع ندارند و چشمی بازبینی شدند. در نماهای «بستن دستی» فقط گره‌های خود پنجره مقایسه شدند (dump گره‌های پوشیدهٔ زیر پنجره را هم دارد). **بیشینهٔ کل ۰٫۸dp؛ هیچ ناهمخوانی ناخواستهٔ بالای ~۱dp نماند.**

### commitها و CI
- کد `b12531d` — run 52470769880: «Build debug APK» ❌ واقعی (۱۰۸۸ آزمون، ۴ شکست در `FiscalActionsScreenshotTest`): `manual*` سطر ۳۱۶ — مبلغ‌های گام ۲ («+۲۱۱،۴۷۰،۰۰۰ ریال»، «-۵۵،۸۲۷،۰۰۰ ریال») دو گره داشتند چون جزئیات دوره زیر پنجرهٔ تمام‌صفحهٔ «بستن دستی» در درخت معنایی می‌ماند؛ `reopenBlocked*` سطر ۲۸۸ — متن «بازگشایی مجدد سال مالی» غیرفعال در لایهٔ لمس‌گیر ریشهٔ جزئیات (`fiscalTap {}`) ادغام می‌شد و `OnClick` داشت (همان الگوی `8f07e4c`). «Accounting and UI regression tests» ✅.
- اصلاح (همراه مستندات در انتظار): جزئیات زیر پنجرهٔ «بستن دستی» با `clearAndSetSemantics` از درخت معنایی بیرون می‌رود (کاملاً پوشیده است) و دکمهٔ عملیات غیرفعال گرهٔ معنایی خودش است (`semantics(mergeDescendants = true)` بی لمس)؛ بی تغییر ظاهر، هیچ آزمونی تغییر نکرد — `e7e0490` run 52472147728: «Build debug APK» ✅ (همهٔ آزمون‌های Android)، «Accounting and UI regression tests» ✅.
- مقایسهٔ artifact `native-screenshots` همان run: همهٔ نماها ≤ ۰٫۸dp جز `fiscal-manual-step3` (ردیف‌های حساب‌های دائم هر کدام ۰٫۳۳dp پایین‌تر، تا ۲٫۹dp در ردیف هشتم: `padding(vertical = 7.5.dp)` در ۳x هر سو ۲۲٫۵px ⇒ ۲۳px گرد می‌شد) ⇒ اصلاح: ارتفاع صریح ردیف ۳۰ (با لوگوی بانک ۳۳) — `48180e2` run 52473604792 هر دو job ✅ (گام ۳ ≤ ۰٫۷dp)؛ گام ۳ ≤ ۰٫۷dp، ولی بازبینی چشمی side-by-side: ردیف آخرِ پیدا ۸٫۵dp زودتر بریده می‌شد (padding `p-2` بیرون ناحیهٔ اسکرول بود؛ در WebView `max-h-60 overflow-y-auto p-2` یک جعبه است) ⇒ padding درون ناحیهٔ اسکرول — **`9477cf8` run 52475045746: «Build debug APK» ✅ و «Accounting and UI regression tests» ✅ (head کد نهایی؛ جدول بالا از artifact همین run).**
- `e7e0490` run 52472147728: «Accounting and UI regression tests» هم ✅ (هر دو job سبز). commit مستندات پایانی (✅ بخش ۲) `76f3113`: **run 52476406548 هر دو job ✅** (ثبت در آغاز C-9b).
- **C-9 بخش ۲ ✅.** هیچ آزمونی حذف، Skip یا سست نشد؛ هیچ APK ساخته یا دانلود نشد.
- **تأیید مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۱:۵۲:** B133/B134 پذیرفته شد (از موارد باز حذف شد). ساعت ۱۲:۲۹: سند افتتاحیهٔ C-9 چاپ نمی‌شود (فقط در «تراز اختتامیه» دیده می‌شود). متن پیام‌های B129/B132/B136 هنوز در بازبینی مالک است.

## فاز C — C-9b: خروجی Excel/PDF گزارش‌ها و بایگانی «فایل‌های خروجی» (۲۰۲۶-۱۲-۲۹)

> **وضعیت:** C-9b ✅ (head کد نهایی `be17399`، run 52492476638 هر دو job سبز؛ مقایسهٔ تصویری بیشینه ۰٫۷۷dp در سربرگ‌ها/کادرها/پانویس‌ها). شماره‌های B: **B138–B145** (شمارهٔ بعدی **B146**). همهٔ نوشتن‌ها فقط کلید `hesabno:exported_files` در `stored_values` پایگاه پیش‌نمایش `maymoney_native.db`؛ هرگز `kv_store`، هرگز `hesabno:currency` (همیشه «ریال»). **فاز D شروع نشد** (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۱:۵۲: فقط با اجازهٔ صریح).

### تصمیم‌های مالک (۲۰۲۶-۱۲-۲۹ ساعت ۱۲:۲۹ +۰۳:۳۰)
- (الف) سند افتتاحیهٔ C-9 **چاپ نمی‌شود** (هیچ خروجی برایش ساخته نشد).
- (ب) **B142** — پیام راست برای «ذخیره»ی قلمی که محتوایش در بایگانی نیست.
- (ج) متن پیام کوتاه اندروید پس از خروجی در میزبان پیش‌نمایش debug «فایل در Downloads ذخیره شد:\n<نام فایل>» تأیید شد.
- **ساعت ۱۳:۱۱:** (۱) اسکرول افقی بدنهٔ جدول نمایشگر (بی شکستن) برای رکوردهای PDF مانده‌ها و ترازنامه هم (تصمیم شمارهٔ ۵)؛ (۲) انتخاب‌های B143–B145 پذیرفته شد.

### چه ساخته شد
- **بخش ۱ — «گزارش مانده ها» و «ترازنامه آزمایشی»:** «خروجی اکسل» (`X$`، `q$`) و «خروجی PDF» (`K$`، `Y$`) با برگردان بایت‌به‌بایت SheetJS 0.18.5 (`XlsxSheetWriter`، `XlsxPackageParts`، `ZipStoreWriter`) و همان متن HTML؛ رکورد در ابتدای `hesabno:exported_files` با `Vo` (`ExportedFilesWriteMapper.prepend`: برش `tableData` به ۲۵ ردیف، `contentHtml` فقط تا ۲۵۰۰۰ نویسه، قلم هم‌شناسه جایگزین، حداکثر ۲۵ قلم، کلیدهای ناشناخته بی‌اتلاف)؛ فایل برای میزبان debug (`ExportEffects`: Downloads با MediaStore). بایگانی: «ذخیره»/«ذخیره فایل» (SAF `CreateDocument`؛ پیام `yq` فقط پس از نوشتن موفق)، حذف یک قلم (`N`/`V$`) و «حذف همه» (`y`/`H$`). کد: `BalancesExportRules`، `TrialBalanceExportRules`، `ExportFileRules`، `EditExportedFilesUseCase`، `ExportedFilesWriteRepository(Impl)` (با `io` تزریقی)، `StoredValueDao.delete(storageKey)`، `JsJsonPrettyPrinter`، `ExportClock`/`ExportMoment`.
- **بخش ۲ — «گزارش صورتحساب»:** «خروجی اکسل (Excel)» (`G$`) و «خروجی PDF و اشتراک‌گذاری» (`W$` + `window.__hesabnoShareOrExportStatement`) روی ردیف‌های دیده‌شدهٔ صفحه: فایل، رکورد، متن خلاصه در کلیپ‌بورد میزبان (`navigator.share` در WebView اندروید نیست) و پیام بالای صفحه «خروجی … صورتحساب «…» در فایل‌های خروجی ذخیره و دانلود شد ✓»؛ بی انتخاب حساب هیچ (`if (!f) return`). کد: `StatementExportRules`، مدل‌های `StatementExportItem`، `StatementExportTotals`، `StatementShareExport`، `StatementViewModel.exportExcel/exportPdf`.
- **نمایشگر بایگانی:** رکوردهای PDF مانده‌ها (`K$`)، ترازنامه (`Y$`) و صورتحساب (`W$`) بومی نشان داده می‌شوند (HTML اجرا نمی‌شود): رنگ `.title` و خط `.header`، زیرعنوان با تاریخ 105، کادر اطلاعات (`ExportedHtmlMeta`)، سرستون‌های چندسطری با `rowspan`/`colspan` (`ExportedHtmlHeaderGrid`)، سبک هر خانه (`ExportedHtmlCell`: رنگ، پررنگ، `font-mono`، چینش)، ردیف جمع (`tr.total-row`، خط بالای ۲px)، کادر جمع‌ها و پانویس. **بدنهٔ جدول اسکرول افقی دارد** و ستون‌ها نمی‌شکنند (تصمیم مالک ۲۰۲۶-۱۲-۱۵ شمارهٔ ۵؛ برای مانده‌ها/ترازنامه تأیید مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۱۱).

### اصلاح‌های فقط Native (WebView چه می‌کند / چرا اشکال است / Native چه می‌کند)
- **B138 — «ذخیره»/خروجی در APK.** WebView در APK فایل را با `HnBridge.saveBackup` می‌نویسد: نام فارسی «_» می‌شود، نوع `application/octet-stream` و پیام «پشتیبان … ذخیره شد»؛ «ذخیره»ی بایگانی پیام را پیش از هر نوشتنی می‌دهد. چرا اشکال: فایل بی‌نام/بی‌نوع و پیام نادرست. Native: نام و نوع درست (Downloads/SAF) و پیام فقط پس از ذخیرهٔ موفق (`ExportedFilesViewModel.saveDone`).
- **B139 — برگهٔ اکسل چپ‌به‌راست.** `X$`/`q$`/`G$` فقط `sheet["!views"]` را می‌گذارند که SheetJS 0.18.5 نمی‌خواند، پس فایل چپ‌به‌راست باز می‌شود. Native: `Workbook.Views[0].RTL` ⇒ `rightToLeft="1"` (همان خروجی SheetJS با گزینهٔ درست).
- **B140 — HTML خام.** نام/کد/گروه سرفصل، شرح و طرف حساب بی گریز در HTML خروجی PDF؛ «R&D» یا «<» HTML نامعتبر می‌سازد. Native: گریز HTML (`ExportFileRules.html`).
- **B141 — حذف و آرایهٔ نامعتبر.** `filter(a => a.id !== id)` همهٔ قلم‌های هم‌شناسه یا بی‌شناسه را پاک می‌کند؛ مقدار غیرآرایه `.map` را می‌شکند و هیچ نمی‌نویسد. Native: حذف فقط قلم همان جایگاه؛ مقدار نامعتبر ⇒ فهرست خالی پیش از افزودن.
- **B142 — «ذخیره»ی قلم بی محتوا (تصمیم مالک ۱۲:۲۹).** HTML بلندتر از ۲۵۰۰۰ نویسه با `Vo` دور ریخته می‌شود (یا رکورد قدیمی محتوا ندارد)؛ WebView پیام «… در حافظه دستگاه شما ذخیره شد.» می‌دهد ولی هیچ فایلی نمی‌سازد. Native: هیچ درخواست ذخیره‌ای و پیام راست «محتوای فایل «…» در بایگانی موجود نیست؛ هیچ فایلی ذخیره نشد.».
- **B143 — ماندهٔ منفی خالی.** `Ot` هر رشتهٔ دارای «-» را «» می‌کند، پس ماندهٔ منفی صورتحساب خالی چاپ می‌شد. Native: «-» پیش از ارقام.
- **B144 — جمع‌های خالی.** `W$`/متن خلاصه `_e.totalDebits/totalCredits/balance` را می‌خوانند که وجود ندارند («جمع بدهکار:  ریال»، «۰ ریال»). Native: جمع گردش بدهکار/بستانکار بازه و ماندهٔ پایان بازه (همان رقم‌های صفحه).
- **B145 — ستون‌های ناموجود.** WebView `amount`/`to`/`from` ناموجود ردیف را می‌خواند: بدهکار/بستانکار سند درآمد/هزینه «» و انتقال «۰»، طرف حساب خالی. Native: بدهکار/بستانکار از گردش واقعی ردیف، طرف حساب از کارت ردیف، مبلغ خلاصه = max(بدهکار، بستانکار)، تاریخ‌های یک‌دست.
- **تأیید مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۱۱:** انتخاب‌های B143–B145 (علامت منفی، جمع‌های PDF = جمع گردش بدهکار/بستانکار بازه + ماندهٔ پایان بازه، طرف حساب از کارت، مبلغ خلاصه = max(بدهکار، بستانکار)، تاریخ‌های یک‌دست) پذیرفته شد؛ اسکرول افقی بدنهٔ جدول نمایشگر برای رکوردهای PDF مانده‌ها/ترازنامه هم صادق است (تصمیم شمارهٔ ۵).

### آزمون‌ها
- `ExportFileRulesTest` (۱۰؛ تفاضلی بایت‌به‌بایت با کد واقعی `067` از `tools/js/native-export-fixtures.cjs` ⇒ `app/src/test/resources/exports/js-export-fixtures.json`، پرچم‌های اصلاح خاموش)، `StatementExportRulesTest` (۳، همان روش برای `G$`/`W$`/اشتراک‌گذاری)، `ExportedHtmlReportMapperTest` (۳)، `ExportedFilesWriteViewModelTest` (۸؛ مخزن و use case واقعی روی `stored_values` درون‌حافظه)، `ExportedFilesActionsScreenshotTest` (۱۴)، `StatementExportScreenshotTest` (۴)، node `tests/native-export-fixtures.test.cjs`. `BackupPageRulesTest` و `ExportedFilesViewModelTest` فقط به مدل تازهٔ `ExportedHtmlReport` (کلید/مقدار، `headerRows`) سازگار شدند؛ هیچ assertion حذف یا سست نشد.
- مرجع‌های WebView (تیره/روشن، `tools/reference-capture/screens/exported-actions.cjs`): `docs/references/phaseC/exported-{new,new-balances-table,new-balances-html,new-trial-html,delete-done,clear-done,save-done}-*`، `statement-export-{excel,pdf}-*`.

### مقایسهٔ تصویری
جدول (artifact `native-screenshots` run 52492476638 روی `be17399`؛ `/workspace/work/c9cmp/cmp.py` = منطق `text-delta.py --loose` + بازبینی چشمی side-by-side؛ dp = px CSS؛ تیره و روشن هر نما برابر):

| نما (تیره و روشن، هر دو برابر) | جفت متن | بیشینهٔ ΔCy | میانگین | یادداشت |
|---|---|---|---|---|
| `exported-new` | ۵۳ | ۰٫۷۴dp | ۰٫۲۷ | ΔCx بزرگ فقط جعبهٔ `button`/بلوک مرجع در برابر جعبهٔ متن (مثلاً ردیف زمان با آیکن ساعت درون span مرجع؛ لبهٔ راست متن ≤ ۰٫۱) |
| `exported-new-balances-table` | ۶۸ (+ ۷ کاذب) | ۰٫۷۷dp | ۰٫۱۶ | جدول `tableData` بی تغییر از A-4 |
| `exported-new-balances-html` | ۷ سربرگ/کادر + عنوان، زیرعنوان، پانویس | ۰٫۷۷dp | ۰٫۲۵ | عنوان/زیرعنوان گزارش ۰٫۰۳؛ پانویس نسبت به پایین جدول ۳۹٫۶۷ در برابر ۳۹٫۷ (پیش از `be17399` ۸dp)؛ **بدنهٔ جدول عمدی** (اسکرول افقی بی شکستن، تصمیم ۵، تأیید ۱۳:۱۱؛ WebView سرستون‌ها را دوسطری و جدول را از لبه می‌برد ⇒ ارتفاع جدول و جای مطلق پانویس متفاوت) |
| `exported-new-trial-html` | ۸ | ۱٫۰۳dp | ۰٫۳۵ | ۱٫۰۳ = «تعداد حساب‌ها:» در برابر جعبهٔ ۱۷px `<strong>` (در برابر جعبهٔ سطر ۱۴٫۶۷ قلم ۰٫۱۸)؛ عنوان/زیرعنوان ۰٫۰۳، فاصلهٔ کادر ← جدول ۰٫۱، پانویس ۰٫۰۳ (پیش ۸dp)؛ بدنهٔ جدول عمدی |
| `exported-delete-done` | ۲۹ | ۰٫۷۴dp | ۰٫۲۹ | پیام حذف |
| `exported-clear-done` | ۸ | ۰٫۶۴dp | ۰٫۳۵ | ΔCx ۲۵٫۷ فقط جعبهٔ عنوان سربرگ (مرجع بلوک) |
| `exported-save-done` | ۳۷ | ۰٫۶۱dp | ۰٫۲۷ | پیام «ذخیره» |
| `statement-export-excel` | ۲۱ (y < ۲۵۰) | ۰٫۴۴dp | ۰٫۲۴ | پیام بالای صفحه دوسطری (پیش از `be17399` ۸٫۳dp و بریده)؛ ردیف‌های زیر داده‌های متفاوت seed دارند (مرجع دادهٔ `main`، Native دادهٔ آزمون) و فقط چشمی دیده شدند |
| `statement-export-pdf` | ۲۱ (y < ۲۵۰) | ۰٫۴۴dp | ۰٫۲۴ | همان |

**بیشینهٔ کل بیرون از تفاوت عمدی بدنهٔ جدول: ۰٫۷۷dp بین جعبه‌های متن (۱٫۰۳ فقط در برابر جعبهٔ `<strong>`)؛ هیچ ناهمخوانی ناخواستهٔ بالای ~۱dp نماند.** تفاوت عمدی دیگر: «نام فایل» پانویس نمایشگر نام واقعی را نشان می‌دهد (WebView تاریخ آن را با 105 به «امروز، …» تبدیل می‌کند؛ از A-4).

### commitها و CI
- کد بخش ۱ `315f6ff` — run 52484855903: «Build debug APK» ❌ واقعی (کامپایل آزمون‌ها: ۹ جعل درون‌حافظهٔ `StoredValueDao` متد تازهٔ `delete(storageKey)` را نداشتند) ⇒ `915f6dc` (هر جعل همان رفتار `deleteAll` خود؛ هیچ assertion عوض نشد) — run 52486091386: آزمون‌ها ✅، APK ❌ واقعی (۹ آزمون نوشتن نتیجه را بی‌درنگ می‌خواندند ولی مخزن با `Dispatchers.IO` ناهمزمان می‌نوشت).
- `1cc0e97` (مخزن با `io` تزریقی + بخش ۲ صورتحساب + B142–B145) — run 52488829428: «Accounting and UI regression tests» ✅، «Build debug APK» ❌ واقعی: ۳ آزمون `ExportedFilesWriteViewModelTest` (سطرهای ۶۱/۸۴/۲۰۳) دو خروجی پیاپی انتظار داشتند ولی ساعت ثابت آزمون به هر دو شناسهٔ `exp-1767000000000` می‌داد و `Vo` (مثل WebView) قلم هم‌شناسه را جایگزین می‌کند. پیام commit `1cc0e97` مرجع‌های `statement-export-*` و `exported-new-balances-html` را نام می‌برد که در آن commit نبودند (در `fa70576` آمدند).
- `fa70576` (نمایشگر بومی رکوردهای PDF، `ExportedHtmlReportMapperTest`، آزمون‌های تصویری `exported-new-{trial,balances}-html`، مرجع‌ها؛ ساعت آزمون پیش‌رونده `advancingClock()` + آزمون `aSecondExportWithTheSameTimestampReplacesTheRecordLikeVo`) — **run 52490238476 هر دو job ✅**. مقایسهٔ artifact آن: پیام بالای صفحهٔ صورتحساب ۸٫۳dp بالاتر و ابتدای متن بریده (`WebText` تک‌سطری؛ WebView دو سطر در ۳۱۲٫۱dp) و پانویس نمایشگر رکوردهای بی کادر جمع ۸dp بالاتر (`table { margin-bottom: 16px }` و `.footer { margin-top: 24px }` روی هم می‌افتند ⇒ ۲۴).
- `be17399` (پیام دوسطری با padding = CSS + ۱؛ فاصلهٔ ۲۴ پیش از پانویس) — **run 52492476638: «Build debug APK» ✅ و «Accounting and UI regression tests» ✅** (head کد نهایی؛ جدول بالا از artifact همین run).
- commit مستندات پایانی (✅ C-9b، با تصمیم‌های مالک ۱۲:۲۹ و ۱۳:۱۱): شمارهٔ run آن در آغاز کار بعدی اینجا ثبت می‌شود.
- **C-9b ✅.** هیچ آزمونی حذف، Skip یا سست نشد؛ هیچ APK ساخته یا دانلود نشد (فقط artifact `native-screenshots`)؛ فاز D شروع نشد.

## نسخهٔ نصبی مالک — variant `nativeApp` (۲۰۲۶-۱۲-۲۹؛ پیش از فاز D، فاز B مجاز)

### تصمیم‌های مالک
- **۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۴۰ +۰۳:۳۰:** مالک **هیچ دادهٔ موجود و هیچ نسخهٔ نصب‌شدهٔ قبلی ندارد**. یک نسخهٔ «اصلی» نصبی همین حالا می‌خواهد، **بدون** حذف WebView فاز D و **بدون** مهاجرت `kv_store`: برنامه مستقیم با صفحه‌های Compose بومی باز شود و داده را دائمی در Room نگه دارد. کد WebView دست‌نخورده در مخزن می‌ماند. **فاز D (مهاجرت، حذف WebView) همچنان شروع نشده است.** فاز B مجاز شد (ساخت APK و دانلود artifact `my-money-debug-apk` / artifact تازه توسط دستیار).
- **۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵ +۰۳:۳۰ (گزینهٔ A):** Native هیچ دادهٔ اجرای اولی نداشت؛ مالک پذیرفت دادهٔ نصب تازهٔ WebView **دقیقاً** منتقل شود (۱۹۸ سرفصل پیش‌فرض، پیش‌فرض ویجت‌ها، بی کلید ارز، بی دورهٔ مالی)، یک بار در اجرای اول و با نگاشت‌گر آزموده‌شده. **بی صفحه‌های معرفی/پروفایل اجرای اول.**

### چه ساخته شد
- **build type `nativeApp`** (`app/build.gradle`؛ `initWith release`، `matchingFallbacks = ['release']`): شناسهٔ **`com.maymoney.app`** (بی پسوند)، نام **«My Money»** (`@string/app_name` اصلی) و آیکون عادی (`@mipmap/ic_launcher`)، **debuggable نیست**، `versionName` همان `version.properties` (1.2.2، کد 14). `sourceSets.nativeApp.java.srcDirs += 'src/debug/java'`: همان میزبان Native پیش‌نمایش (همهٔ صفحه‌ها و نوشتن‌های فاز C)، بی manifest/منابع debug.
- **launcher:** `app/src/nativeApp/java/com/maymoney/app/nativeapp/NativeAppActivity.kt` (زیرکلاس `NativeMigrationPreviewActivity` که `open` شد، با `installedAppEntry = true`). `app/src/nativeApp/AndroidManifest.xml`: LAUNCHER این Activity؛ `intent-filter` LAUNCHER از `MainActivity` حذف (`tools:node="remove"`) و `exported=false` — کد WebView در APK می‌ماند ولی launcher نیست؛ گیرنده‌های `DailyReminderReceiver`/`InactivityReminderReceiver` (که `MainActivity` را باز می‌کنند و یادآوری‌های WebView را از ذخیره‌گاه WebView می‌خوانند) در این نسخه حذف‌اند. `configChanges` چرخش/اندازه تا صفحهٔ باز با چرخش گوشی به خانه برنگردد.
- **میزبان در حالت نصبی:** مستقیم `SCREEN_HOME`؛ Back از خانه = بستن برنامه؛ منوی آزمایشی پیش‌نمایش (مهاجرت از WebView، «پاک کردن دادهٔ Native»، انتخابگر تاریخ آزمایشی) دست‌نیافتنی؛ `NativeMigrationViewModel` تنبل و هرگز ساخته نمی‌شود (هیچ خواندن `hesabno_native_store.db`/`kv_store`). در debug رفتار دقیقاً مثل قبل (`installedAppEntry = false`).
- **پایگاه داده:** `AppDatabase.APP_DATABASE_NAME = "maymoney.db"` با `AppContainer.forInstalledApp(context)`؛ پیش‌نمایش debug همان `maymoney_native.db` (`AppDatabase.DATABASE_NAME`، بی تغییر). **ناهمخوانی ثبت‌شده:** `docs/architecture.md`/GUIDE §۵ `maymoney_native.db` را پایگاه نهایی تولید پس از فاز D نام می‌برند؛ دستور مالک «نه نام پایگاه پیش‌نمایش» بود ⇒ نام جدا. **قاعدهٔ الزام‌آور برای فاز D:** دادهٔ واقعی مالک در `maymoney.db` بستهٔ `com.maymoney.app` است؛ هر نسخهٔ بعدی باید همین فایل را باز کند (یا صریحاً و بی‌اتلاف منتقل کند).
- **دادهٔ اجرای اول:** `app/src/nativeApp/assets/native/first-run-seed.json` (شیء «کلید ← رشتهٔ خام» مثل localStorage) با `tools/js/native-first-run-seed.cjs`: اسکریپت‌های اجرای اول خود WebView (`000a`، `000`، `000b`، `000c`، `094`) در jsdom با ذخیره‌گاه خالی ⇒ `hesabno:accounts_v5` (۱۹۸ سرفصل: هزینه ۹۲، درآمد ۳۸، دارایی ۳۶، بدهی ۲۵، سرمایه ۶، صندوق ۱ «صندوق اصلی»؛ سرفصل‌های سیستمی «اسناد دریافتنی»/«اسناد پرداختنی»)، `hesabno:homeWidgets` = `{"payamBank":false,"checksCard":false,"quickAccess":false}`، پرچم‌های `default_accounts_v2`، `default_cash_unpinned_v2`، `check-system-accounts-v1`؛ به‌علاوهٔ کلیدهای اجرای اول React (۰۶۷): فهرست‌های خالی و `hesabno:theme = "dark"`. **سنجش:** بوت کامل WebView در Chromium موبایل با ذخیره‌گاه خالی (۲۰۲۶-۱۲-۲۹) برای همهٔ این کلیدها بایت‌به‌بایت همین مقدارها را داد؛ تنها کلیدهای کنارگذاشته `hesabno:currency` (Native کاملاً ریالی) و `hesabno:first_run_profile_in_progress` (وضعیت معرفی WebView) هستند. WebView در نصب تازه **دورهٔ مالی نمی‌سازد** ⇒ seed هم ندارد.
- **`NativeFirstRunSeeder`** (`data/migration`): فقط اگر نشانگر `native:first_run_seed:v1` نباشد و **همهٔ** جدول‌ها خالی باشند، seed را با `LegacySnapshotParser` + `RoomNativeSnapshotWriter` (همان مسیر آزمودهٔ مهاجرت) در یک تراکنش می‌نویسد، شمارش‌ها را تطبیق می‌دهد و نشانگر `seeded` می‌گذارد؛ اگر داده باشد فقط نشانگر `skipped-existing-data` (هرگز پاک‌کردن یا بازنویسی). `hesabno:currency` حتی اگر در seed باشد کنار گذاشته می‌شود. `AppContainer.seedInstalledAppFirstRun` فقط روی `maymoney.db` (`check`)؛ میزبان در حالت نصبی آن را روی IO و سپس `homeViewModel.refresh()` اجرا می‌کند.
- **امضا:** اگر `keystore.properties` باشد کلید release مالک؛ CI آن را فقط از secretهای **اختیاری** `MYMONEY_KEYSTORE_BASE64`/`MYMONEY_KEYSTORE_PASSWORD`/`MYMONEY_KEY_ALIAS`/`MYMONEY_KEY_PASSWORD` می‌سازد. **این secretها اکنون نیستند ⇒ APK با کلید debug همان runner امضا می‌شود** (`CN=Android Debug`)، که در هر run تازه ساخته می‌شود: نسخهٔ بعدی روی این نصب به‌روزرسانی نمی‌شود (امضای متفاوت) و نصب نسخهٔ تازه یعنی حذف برنامه و **از دست رفتن داده**. پیش از استفادهٔ جدی، مالک باید کلید ثابت را به secretها بدهد.
- **CI:** job سوم «Build native app APK» (موازی، دو job قبلی دست‌نخورده): `assembleNativeApp` (با lintVital)، بررسی `aapt dump badging` (شناسه، launcher، نام، نبودِ debuggable)، وجود seed و نبود ارز در آن، `apksigner verify --print-certs`، artifact **`my-money-native-apk`** (۱۴ روز).

### آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد)
- Node `tests/native-app-variant.test.cjs` (۵ آزمون): build type و شناسه و امضا، manifest (launcher، حذف launcher/گیرنده‌های WebView)، نام پایگاه و ورودی نصبی، job و artifact، و برابری seed commit‌شده با خروجی اسکریپت‌های اجرای اول WebView (بی ارز، بی دورهٔ مالی، ۱۹۸ سرفصل).
- JVM: `AppDatabaseNamingTest.installedAppDatabaseDiffersFromThePreviewAndTheWebViewStore`؛ `NativeFirstRunSeederTest` (۴ آزمون: محتوای seed با پارسر، حذف ارز، یک بار با نشانگر، هرگز روی دادهٔ موجود).

### آنچه در این نسخه هنوز کار نمی‌کند (همان وضعیت فاز C)
- پشتیبان‌گیری/بازیابی، خروجی JSON/اکسل کامل، Google Drive و ریست‌ها: صفحه فقط نمایشی (قاعدهٔ مالک)؛ `maymoney.db` در قواعد Auto Backup اندروید (`backup_rules.xml`) هم نیست ⇒ داده فقط روی گوشی است.
- خواندن/دریافت پیامک بانکی از گوشی («دریافت از گوشی»، گام ۷)؛ ثبت دستی و الگوها کار می‌کنند.
- اعلان‌های زمان‌بندی‌شده: یادآوری روزانه، ۴ روز عدم ورود، سررسید چک/قسط (تنظیمات ذخیره می‌شوند ولی هیچ زمان‌بندی‌ای نیست؛ گیرنده‌های WebView حذف‌اند).
- قفل PIN/اثر انگشت هنگام باز شدن برنامه (PIN ذخیره می‌شود ولی صفحهٔ قفل شروع ندارد)؛ ویجت صفحهٔ اصلی گوشی؛ صفحه‌های معرفی/پروفایل اجرای اول (پروفایل از «بیشتر» ویرایش می‌شود).
- مهاجرت `kv_store` و حذف WebView (فاز D) — شروع نشده.

### commitها و CI
- `dfd7526` (variant، launcher، `maymoney.db`، CI، آزمون‌ها) — **run 52499500903: «Build debug APK» ✅، «Build native app APK» ✅، «Accounting and UI regression tests» ✅** (lintVital سبز؛ badging: `com.maymoney.app`، `NativeAppActivity`، «My Money»؛ امضا `CN=Android Debug`).
- `a208db9` (دادهٔ اجرای اول، `NativeFirstRunSeeder`، ابزار و آزمون‌ها) — **run 52501232381: هر سه job ✅** (head کد نهایی؛ هیچ تلاش اصلاحی لازم نشد).
- commit مستندات (این بخش، HANDOFF، GUIDE §۵/§۷/§۸، WORKER-RULES): APK تحویلی مالک از artifact `my-money-native-apk` همین commit برداشته شد. نصب آن روی گوشی مالک (گزارش ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۳) اشکال seed را نشان داد ⇒ بخش‌های پایین.


## نسخهٔ نصبی — اصلاح seed اجرای اول (۲۰۲۶-۱۲-۲۹)

### تصمیم مالک (۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸ +۰۳:۳۰، پس از گزارش نصب ۱۵:۴۳)
گزارش مالک: نصب تازهٔ `188c3e7`/`a208db9` هیچ سرفصلی نداشت. دستور: **اصلاح seed، تکمیل اجرای اول (onboarding)، قفل شروع و پشتیبان‌گیری** برای نسخهٔ نصبی؛ فاز D همچنان شروع نشده.

### علت ریشه‌ای
`NativeFirstRunSeeder` در یک `LaunchedEffect` میزبان اجرا می‌شد، یعنی **پس از** نخستین ترکیب. ولی `ReportsViewModel` در `init` (ساخته‌شده هنگام ترکیب) کلید `hesabno:reports_dateFilter` (C-8b3) را در `stored_values` می‌نوشت. وقتی seed اجرا می‌شد، پایگاه «خالی» نبود ⇒ نشانگر `skipped-existing-data` و هیچ سرفصلی. آزمون بازتولید (`ffc1044`، `NativeFirstRunStartupOrderTest`، عمداً قرمز در run 52520291995) همین ترتیب را ثابت کرد.

### اصلاح (`49d99f1`)
- seed **هم‌زمان** در `onCreate` میزبان، پیش از ساخت هر ViewModel و پیش از `setContent`.
- «خالی» یعنی نبود ردیف حساب/سند؛ `stored_values`/پروفایل تصادفی جلوی seed را نمی‌گیرد، مقدار ذخیره‌شدهٔ موجود هرگز بازنویسی نمی‌شود و جدولی که seed پر می‌کند باید خالی باشد.
- **بازیابی:** نشانگر v1 `skipped-existing-data` بی هیچ حساب و سندی دوباره seed می‌شود؛ نشانگر تازهٔ `skipped-user-data` نهایی است. خطای seed/asset ثبت و در اجرای بعد دوباره تلاش می‌شود.
- آزمون‌ها: `NativeFirstRunStartupOrderTest` (اکنون سبز)، `tests/native-app-variant.test.cjs` (ساختاری). هیچ آزمونی حذف/سست نشد.

### CI
- `ffc1044` run 52520291995 ❌ (عمدی: بازتولید). `49d99f1` run 52520346523: تلاش اول فقط شکست گذرای Robolectric `MavenArtifactFetcher` ⇒ rerun **هر سه job ✅**.

## نسخهٔ نصبی — اجرای اول (onboarding 217) (۲۰۲۶-۱۲-۲۹)

### چه ساخته شد (`2804491`، `8ccb3e8`)
- تور معرفی ۴ اسلایدی و فرم «شروع کار» 217 (بازیابی ← مشخصات ← دسترسی‌ها ← یادآورها/ترجیح‌ها): `OnboardingRules`، `EditOnboardingUseCase`، `OnboardingRepositoryImpl`، `OnboardingViewModel`، `OnboardingScreen`/`IntroTourScreen`/`OnboardingWizardScreen`، میزبان `OnboardingHost`.
- نسخهٔ نصبی پس از seed هم‌زمان، با همان کلید WebView `hesabno:first_run_profile_done`؛ پیش‌نمایش debug از منوی آزمایشی. گام دسترسی‌ها همان `EditPermissionsUseCase` + `DeviceRequestEffect` مشترک C-8c. تاریخ عضویت = روز ورود پروفایل در اجرای اول.
- نوشتن فقط در `stored_values`/`user_profile` (هرگز `kv_store`، هرگز `hesabno:currency`).
- `8ccb3e8`: اصلاح کامپایل (پارامتر `size` دکمه `DrawScope.size` را درون `drawWithCache` می‌پوشاند؛ run 52526025736 ❌).

### اصلاح‌های فقط Native (**موقت تا تأیید مالک**)
- **B146** — WebView در گام یادآورها بخش «انتخاب واحد پول برنامه» دارد و در پایان `hesabno:currency` می‌نویسد؛ Native کاملاً ریالی است ⇒ بخش حذف و کلید هرگز نوشته/خوانده نمی‌شود. اثر دیدنی: محتوای کارت گام یادآورها بالاتر می‌نشیند (جابه‌جایی عمدی). عنوان «یادآورها و واحد پول» فعلاً بی تغییر.
- **B147** — WebView در APK درایو/فایل را برای بازیابی باز می‌کند؛ تا برش پشتیبان‌گیری، Native پیام راست «فعال نیست» می‌داد (بی ادعای دروغ). **برش پشتیبان‌گیری این را با بازیابی واقعی از فایل جایگزین می‌کند** (بخش پایین).

### آزمون‌ها
`OnboardingJsDifferentialTest` در برابر اسکریپت واقعی 217 در jsdom (`app/src/test/resources/onboarding/js-onboarding-fixtures.json`)؛ `OnboardingViewModelTest` (مسیر کامل)؛ `OnboardingScreenScreenshotTest` (۱۰ حالت × تیره/روشن)؛ مرجع‌ها `docs/references/onboarding/`.

### مقایسهٔ تصویری (artifact `native-screenshots` run 52527589524)
| نما | بیشینه |ΔCy| |
|---|---|
| تور معرفی ۱…۴ (تیره/روشن) | ≤ ۱٫۱dp |
| بازیابی | ۰٫۴dp |
| مشخصات (عادی، خطاها، خطای موبایل) | ≤ ۰٫۸dp |
| دسترسی‌ها | ۰٫۴dp |
| یادآورها/ترجیح‌ها (درون کارت) | ≤ ۱٫۱dp؛ جابه‌جایی عمدی B146 |

### CI
`eb9d393` (head کد onboarding + قفل) **run 52527589524: «Build debug APK» ✅، «Build native app APK» ✅، «Accounting and UI regression tests» ✅.**

## نسخهٔ نصبی — قفل شروع (067) (۲۰۲۶-۱۲-۲۹)

### چه ساخته شد (`eb9d393`)
- برگردان `hnLockOpen`/`hnHandlePinDigit`/`__hesabnoOnBiometricAuthResult`: `LaunchLockRules`، `LaunchLockUseCase`، `LaunchLockRepositoryImpl`، `LaunchLockViewModel`، `LaunchLockScreen`؛ میزبان `LaunchLockHost` با BiometricPrompt سیستم و همان متن‌های `MainActivity.authenticateBiometric`؛ فقط `onAuthenticationSucceeded` باز می‌کند.
- نسخهٔ نصبی `hesabno:lock`/`hesabno:pin`/`hesabno:biometric` را یک بار در عمر ViewModel می‌خواند و قفل بالای همه‌چیز (حتی اجرای اول) است؛ PIN نامعتبر با قفل روشن ⇒ `lock`/`biometric` = "false" مثل 067. پیش‌نمایش debug از منو.

### موارد بازبینی مالک
- **Back در حالت قفل برنامه را می‌بندد** (WebView: Back به WebView می‌رسید و قفل را دور نمی‌زد؛ Native به‌جای هر رفتار مبهم برنامه را می‌بندد). **تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۵:۵۱ (می‌ماند).**
- padding صفحهٔ قفل WebView کم است (حاشیهٔ بالا/پایین ندارد)؛ Native **همان** را تطبیق داده است (نه اصلاح)؛ اگر مالک حاشیه می‌خواهد، تصمیم او.

### آزمون‌ها
`LaunchLockJsDifferentialTest` (کد واقعی 067 با stub حالت React، `tools/js/native-launch-lock-fixtures.cjs` ⇒ `lock/js-launch-lock-fixtures.json`)، `LaunchLockViewModelTest`، `LaunchLockScreenshotTest` (۵ حالت × تیره/روشن)، `tests/native-launch-lock.test.cjs`؛ مرجع‌ها `docs/references/lock/` (`tools/reference-capture/screens/launch-lock.cjs`).

### مقایسهٔ تصویری و CI
همهٔ ۵ حالت × ۲ تم ≤ ۰٫۵dp. run 52527589524 هر سه job ✅. اشکال تازهٔ WebView نبود؛ شمارهٔ بعدی B: **B148**.

## نسخهٔ نصبی — پشتیبان‌گیری و بازیابی (۲۰۲۶-۱۲-۲۹)

### تصمیم مالک
۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸: پشتیبان‌گیری برای نسخهٔ نصبی کامل شود. ۱۷:۱۴ (تصمیم‌های مالک، **قطعی**): B146 تأیید شد؛ عنوان گام یادآورهای اجرای اول «یادآورها»؛ تاریخ عضویت = روز اجرای اول تأیید شد؛ بخش «جداسازی ارقام» از تنظیمات کاملاً حذف و همه‌جا «,» جداکنندهٔ هزارگان (B154، پایین)؛ ریست پس از پشتیبان همان رفتار WebView (اجرای اول برمی‌گردد، قفل برداشته می‌شود) و **مورد بازبینی مالک**؛ پارمیس (`.par`) و ورود اکسل اکنون بومی نمی‌شوند (B149، از مالک پرسیده می‌شود).

### چه ساخته شد
- **`dee873c` (WIP، run 52535366565 هر سه job ✅):** `BackupEnvelopeWriter` (پاکت JSON `ge()`/`Q$` بایت‌به‌بایت)، `BackupExcelWriter` (`Z$`)، `BackupRestoreComposer` (جایگزینی/ادغام `Te`، بازیابی اجرای اول 217)، `BackupResetComposer` (108 ریست + نقطهٔ بازگشت 205)، `LegacyStorageEncoder` (Room ⇒ نگاشت localStorage)، `RoomLegacySnapshotReader`، `BackupWriteRepositoryImpl` (هر بازنویسی کامل در یک تراکنش با بازخوانی و تطبیق؛ ناهمخوانی ⇒ استثنا ⇒ برگشت)، `BackupViewModel` نوشتنی؛ fixture تفاضلی از کد واقعی (`tools/js/native-backup-write-fixtures.cjs` ⇒ `backup/js-backup-write-fixtures.json` و `src/main/resources/native/reset-defaults.json`)؛ `BackupWriteComposerTest`، `BackupRoomRoundTripTest`.
- **`d69d36e`:** رابط: پنل تحلیل (`data-hesabno-backup-analysis-panel`: سربرگ «سپر سلامت…»، «کپی گزارش آنالیز»، «N سند»، دو خانهٔ آمار، دو حالت جایگزینی/ادغام، جعبهٔ معادل‌سازی با «معادل‌سازی هوشمند»/«ساخت همه»، ردیف هر حساب با نشان بانک 069، `select` و چهار نوع، نمونه اسناد، دکمهٔ تأیید)، هشدار «سپر سلامت فایل: فایل انتخابی رد شد»، برچسب «در حال آنالیز و بررسی ساختار فایل...» با `disabled:opacity-50`، پنجرهٔ «تأیید ریست با PIN» (108، روی لایهٔ ریست مثل WebView)، دکمهٔ 205 (B152) و «تعمیر ایمن» با پیام هر کلید (`BackupActionsUi.kt`, `BackupScreen.kt`). میزبان `BackupEffects.kt` (مشترک debug/`nativeApp`): ذخیرهٔ JSON با پنجرهٔ سیستم (`ACTION_CREATE_DOCUMENT`، رکورد بایگانی فقط پس از ذخیره)، اکسل و پشتیبان پیش از ریست در Downloads، گوگل درایو **فقط با انتخابگرهای اندروید مثل `MainActivity`** (ساخت فایل از ریشهٔ درایو با مجوز ماندگار، نوشتن «wt» و برچسب همگام‌سازی در `hesabno_cloud_prefs`، شکست همگام‌سازی ⇒ اتصال دوباره مثل `handleCloudSync`، انتخابگر برنامهٔ درایو یا پنجرهٔ «گوگل درایو در دسترس نیست»؛ هیچ رمز/حساب/OAuth)، انتخاب فایل دستگاه، پرسش/هشدار سیستم («بله»/«انصراف»، «باشه»)، کلیپ‌بورد و شروع دوبارهٔ کامل برنامه پس از بازیابی/ریست. `AppContainer.backupWriteRepository` با `BackupWriteRepositoryFactory` (DI کلاس‌های Room را نمی‌شناسد). اجرای اول: «بازیابی از گوگل درایو» (فایل متصل، وگرنه انتخابگر درایو، وگرنه پیام و پرسش سایت درایو 217) و «انتخاب فایل پشتیبان» بازیابی واقعی JSON (`onboardingRestore`، همه‌چیز یا هیچ)؛ موفقیت ⇒ پیام سبز 217، نام/موبایل از پروفایل بازیابی‌شده و «بعدی» بی پیکان. `maymoney.db` و `maymoney.db-wal` در `backup_rules.xml` و `data_extraction_rules.xml` (هر دو بخش).

### اصلاح‌های فقط Native (WebView دست نخورد)
- **B147 (جایگزین شد):** پیام موقت «بازیابی… هنوز فعال نیست» اجرای اول حذف شد؛ دکمه‌ها بازیابی واقعی‌اند (ثابت فقط به‌عنوان سند ماند؛ آزمون `OnboardingViewModelTest` به‌عنوان تفاوت عمدی به‌روز شد و آزمون تازهٔ `onboardingRestoreAppliesTheBackupAndPrefillsTheProfile`).
- **B148 کاملاً ریالی:** WebView ارز فایل/انتخاب ریال-تومان را در `hesabno:currency` می‌نویسد و ×۱۰/÷۱۰ می‌کند؛ Native هرگز ارز را نمی‌خواند/نمی‌نویسد و مبلغ‌ها همان مقدار فایل‌اند (بازیابی اجرای اول هم کلید ارز را رد می‌کند).
- **B149 پارمیس/اکسل:** WebView `.par`، اکسل، CSV و SQLite را هم تحلیل می‌کند؛ Native فقط پشتیبان JSON خود My Money را می‌پذیرد و برای بقیه و دکمهٔ «باز کردن ابزار ورود و آنالیز پارمیس» پیام راست «در این نسخه فقط فایل پشتیبان JSON خود My Money بازیابی می‌شود؛ ورود از اکسل و پارمیس (.par) هنوز فعال نیست.» می‌دهد. **پرسش از مالک:** آیا ورود پارمیس و اکسل بومی شود؟
- **B150 همه‌چیز یا هیچ:** WebView نقطهٔ بازگشت را پیش از جایگزینی می‌نویسد و نوشتن‌های پیاپی `__safeSet` می‌تواند نیمه‌کاره بماند؛ Native کل نگاشت مقصد را می‌سازد و در یک تراکنش Room با بازخوانی/تطبیق می‌نویسد؛ شکست ⇒ هیچ نوشتنی (حتی نقطهٔ بازگشت).
- **B151 تأیید ادغام:** WebView ادغام را بی پرسش اعمال می‌کند؛ Native پیش از هر بازنویسی پرسش صریح «N سند فایل به اسناد فعلی افزوده می‌شود… آیا ادامه می‌دهید؟» می‌پرسد (جایگزینی همان متن WebView).
- **B152 دکمهٔ 205:** 205 عنوان‌های قدیمی («صفر کردن داده‌ها» …) را می‌جوید و 078 عنوان کارت را «ریست برنامه» کرده و هر تغییر DOM آن را برمی‌گرداند ⇒ WebView هرگز «بازگرداندن داده‌های قبل از آخرین ریست» را نشان نمی‌دهد و نقطهٔ بازگشت ریست دست‌نیافتنی است. Native دکمه را وقتی `hesabno:reset_safety_backup` هست زیر ردیف کارت ریست با کلاس خود 205 (`mt-2 w-full … py-2 px-3 text-xs font-bold`، رنگ‌های computed همان دکمه در مرجع) و تمام‌عرض نشان می‌دهد (WebView اگر نشانش می‌داد، چون فرزند flex ردیف است، دکمهٔ ریست را دوسطری می‌فشرد — مرجع `backup-safety-*` با افزودن همان دکمهٔ 205 به همان ردیف گرفته شد؛ چیدمان تمام‌عرض تفاوت عمدی B152).
- **B153 «تعمیر ایمن»:** فقط حذف BOM ابتدای JSON معتبر؛ وگرنه پیام WebView «تعمیر بدون احتمال از دست رفتن اطلاعات ممکن نیست؛ داده‌ها تغییر نکردند.».
- مبلغ نمونه اسناد پنل تحلیل (`Ot`) با «,» (B154) و منفی با «-» (همان B143).

### موارد بازبینی مالک
- **ریست پس از پشتیبان:** رفتار WebView حفظ شد — پس از ریست اجرای اول دوباره دیده می‌شود و قفل شروع برداشته می‌شود (ترکیب `afterResetBoot` fixture). اگر مالک نگه داشتن قفل یا ردکردن اجرای اول را می‌خواهد، تصمیم او.
- ~~B149 (پارمیس/اکسل) پرسش باز.~~ **مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۵:۵۵ آن را کاملاً کنار گذاشت:** بومی نمی‌شود؛ بخش «معادل‌سازی» صفحهٔ پشتیبان‌گیری در برشی بعدی حذف می‌شود. **ریست پس از پشتیبان** (رفتار WebView) **تأیید مالک ۰۵:۵۱**.

### آزمون‌ها
`BackupActionsScreenshotTest` (۱۹: تحلیل جایگزینی/ادغام/پایین با نمونه‌ها، رد فایل، PIN خالی/خطا، 205، بی 205؛ تحلیل واقعی `BackupWriteRepositoryImpl.preview` روی همان فایل‌های مرجع `backup/backup-actions-files.json`)، `OnboardingViewModelTest` (+۱)، `BackupWriteComposerTest`، `BackupRoomRoundTripTest`، node `tests/native-backup-slice.test.cjs` (`node --check` و `--check` ابزار fixture، قواعد Auto Backup، سیم‌کشی میزبان بی اعتبارنامه، نبود `kv_store`/`hesabno:currency`، مرجع‌ها). هیچ آزمونی حذف یا تضعیف نشد.

### مقایسهٔ تصویری (artifact `native-screenshots`، head کد `520ece2`/`44a6af6`)
| نما (تیره/روشن) | بیشینه |ΔCy| | میانگین |
|---|---|---|
| پنل تحلیل: جایگزینی، ادغام، پایین با نمونه‌ها | ۰٫۸۴dp | ۰٫۲۶dp |
| همان پیش از اصلاح `520ece2` (برچسب تاریخ 105، پشتهٔ کسری ردیف‌ها) | ۵٫۰۵dp | ۱٫۸۸dp |
| فایل رد شد (`backup-rejected`) | ≤ ۰٫۸۴dp | — |
| پنجرهٔ PIN (خالی/خطا) | ≤ ۰٫۲۵dp | — |
| دکمهٔ 205 (`backup-safety`) | ۶٫۷dp — جابه‌جایی عمدی B152 (چیدمان تمام‌عرض) | — |

### CI
- `dee873c` run 52535366565: هر سه job ✅.
- `d69d36e` run 52539097722، `09ba34c` run 52541089303، `44a6af6` run 52542917795 (`520ece2` در همان push): «Build debug APK» ❌ (شکست واقعی آزمون‌ها؛ اصلاح در commit بعدی)، «Build native app APK» ✅، «Accounting and UI regression tests» ✅.
- `ba5c2ea` run 52544547939: **«Build debug APK» ✅، «Build native app APK» ✅، «Accounting and UI regression tests» ✅** (head کد نهایی B154).
- commit مستندات پس از `ba5c2ea` (همین بخش، تغییر فقط در سندها) head نهایی است و باید هر سه job سبز باشد؛ شمارهٔ run در گزارش تحویل.

### مرجع‌های WebView
`docs/references/backup/` (`tools/reference-capture/screens/backup-actions.cjs`، تیره/روشن): `backup-analysis-{replace,merge,bottom}`، `backup-rejected`، `backup-pin`، `backup-pin-error` (قفل در seed صفحهٔ قفل 067 را بالای همه می‌آورد و صفحهٔ زیر inert است ⇒ قفل پس از باز شدن پنجره در localStorage نوشته می‌شود؛ 108 آن را لحظهٔ ریست می‌خواند)، `backup-safety` (بالا، B152).

## نسخهٔ نصبی — B154 (۲۰۲۶-۱۲-۲۹)

### تصمیم مالک (۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴، قطعی)
ردیف «جداسازی ارقام» از تنظیمات کاملاً حذف شود و برنامه همه‌جا جداکنندهٔ هزارگان استاندارد «,» را بکشد. تصمیم ۲۰۲۶-۱۲-۲۸ دربارهٔ «٬» جاهای B122 با این تصمیم جایگزین شد. قاعدهٔ الزام‌آور (۱۳) در `GUIDE.md`.

### چه ساخته شد (`44a6af6`، `ba5c2ea`)
- ردیف «جداسازی ارقام» از صفحهٔ تنظیمات حذف شد (تنظیمات سه ردیف)؛ `HomeSettings.numberFormat()` و مخزن صفحهٔ سال مالی همیشه `standard` («,») برمی‌گردانند و ذخیره را نمی‌خوانند؛ ترجیح دیگر ذخیره نمی‌شود (`hesabno:numFormat`/`hesabno:number_format` نه خوانده و نه نوشته می‌شود).
- اکسل پشتیبان (`BackupExcelWriter`) با «,»؛ فیلد `numberFormat` داخل پاکت JSON پشتیبان **کپی خام** ماند تا هم‌ارزی بایت‌به‌بایت با WebView (`ge()`/`Q$`) حفظ شود.
- PDF صورتحساب و بقیهٔ خروجی‌ها و صفحه‌ها با «,».

### آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد)
- حدود ۴۵۲ رشتهٔ مورد انتظار در آزمون‌های ViewModel و عکس (`44a6af6`، ۶۳ فایل) به‌عنوان **تفاوت عمدی صریح** به «,» به‌روز شد.
- آزمون‌یار `app/src/test/java/com/maymoney/app/B154Comma.kt`: متن مرجع WebView (fixtureهای JS با «،» یا «٬») با `B154Comma.of`/`json` فقط در جداکنندهٔ میان ارقام به «,» برده می‌شود و بقیهٔ متن باید عیناً برابر بماند؛ آزمون تفاضلی اکسل پشتیبان با قالب WebView + ادعای صریح «,»؛ `SettingsViewModelTest` سه ردیف.
- پیام کامل ادعاها در گزارش آزمون‌های واحد CI.

### CI
- `44a6af6` run 52542917795: «Build debug APK» ❌ (ادعاهای B154 در آزمون‌های تفاضلی fixture)، دو job دیگر ✅ ⇒ اصلاح `ba5c2ea`.
- `ba5c2ea` run 52544547939: **«Build debug APK» ✅، «Build native app APK» ✅، «Accounting and UI regression tests» ✅** (head کد نهایی B154).
- commit مستندات پس از `ba5c2ea` (همین بخش، تغییر فقط در سندها) head نهایی است و باید هر سه job سبز باشد؛ شمارهٔ run در گزارش تحویل.


## نسخهٔ نصبی — B155 پیوند سند به سرفصل با شناسه (۲۰۲۶-۱۲-۲۹) ✅

### تصمیم مالک (۲۰۲۶-۱۲-۲۹ ساعت ۲۳:۱۶، تأیید)
اسناد به‌جای نام، با شناسهٔ پایدار سرفصل به آن ارجاع دهند. قاعدهٔ الزام‌آور (۱۴) در `GUIDE.md` §۷ و شرح فنی در §۵.

### B155 — رفتار WebView، چرا اشکال است، رفتار Native
- **WebView:** سند فقط نام سرفصل را نگه می‌دارد: `account`، `category`، `destinationAccount`، `feeAccount`، `check.linkedBank` و `account` اقلام `compoundSources`/`compoundDestinations` همه رشته‌اند (`TransactionEntity` Native تا نسخهٔ ۱ پایگاه هم همین بود). دفترکل (`ledger.js`) سند را با `nameKey(name)` به سرفصل می‌بندد.
- **چرا اشکال است:** هر سرفصل شناسه/کد دارد، ولی (۱) تغییر نام سرفصل پیوند همهٔ اسنادش را می‌شکند (سندها نام قدیم را دارند و به هیچ سرفصلی نمی‌خورند؛ در پشتیبان پارمیس تغییر نام تنها با نام ۱۰۱۲ سند از ۱۰۱۳ را بی‌صاحب می‌کرد)، و (۲) نام تکراری (مثلاً «مسکن» و «خودرو» که در ۱۹۸ سرفصل پیش‌فرض در هزینه، درآمد و دارایی هر سه هست، یا «اسناد دریافتنی» دوم پشتیبان پارمیس در همان گروه) اسناد دو سرفصل را قاطی می‌کند و تغییر نام یکی را ناممکن می‌کند.
- **Native:** سند با **شناسهٔ** سرفصل پیوند دارد. کنار هر نام، ستون شناسه (متن `id` سرفصل در `hesabno:accounts_v5`) ذخیره می‌شود؛ تغییر نام سرفصل نام تازه را فقط روی اسنادی می‌نویسد که شناسهٔ همان سرفصل را دارند (ساده، کارمزد، چک، اقلام مرکب و برچسب خودکار «الف + ب» سند مرکب). ستون نام کپی نمایشی/سازگاری می‌ماند (قالب WebView، دفترکل قفل‌شده و پشتیبان)؛ بنابراین ظاهر، گزارش‌ها و همهٔ مانده‌ها عیناً همان‌اند. قاعدهٔ حذف سرفصل بی تغییر است (نام در اسناد ⇒ غیرفعال‌سازی).

### طراحی (معماری تمیز، Room)
- **دامنه (Kotlin خالص):** `domain/usecase/ledger/AccountLinkResolver` تنها قاعدهٔ «نام ⇒ شناسه»: تطبیق `nameKey` مثل دفترکل؛ سرفصل بی‌شناسه یا با شناسهٔ تکراری پیوندپذیر نیست؛ نام تکراری با ترجیح گروه بر اساس فیلد و نوع سند جدا می‌شود (`category` سند هزینه ⇒ هزینه، درآمد ⇒ درآمد؛ `account`/`destinationAccount` ⇒ بانک/صندوق/دارایی/شخص، سپس بدهی/سرمایه، سپس هزینه/درآمد؛ `feeAccount` ⇒ بانک/صندوق/دارایی سپس هزینه؛ `check.linkedBank` ⇒ بانک؛ اقلام مرکب مثل فرم: پرداخت مبدأ کیف پول/مقصد هزینه، دریافت مبدأ درآمد/مقصد کیف پول)؛ نخستین ردیف ترجیحی که نامزد دارد باید دقیقاً یکی داشته باشد، وگرنه **مبهم ⇒ null و رفتار مثل پیش با نام**. پیوند معتبر موجود (سرفصلش هنوز همان نام را دارد) نگه داشته می‌شود. مدل‌ها: `AccountLinkTarget`، `AccountLinkField`، `DocumentAccountRefs`، `LegAccountRef`، `AccountLinkPlan`، `AccountLinkCounts`.
- **داده:** نسخهٔ ۲ پایگاه: `transactions.accountId`، `destinationAccountId`، `categoryId`، `feeAccountId`، `checkLinkedBankId` و `transaction_legs.accountId` (TEXT، nullable، هر کدام با ایندکس؛ شِمای `app/schemas/.../2.json`). `data/local/db/AppDatabaseMigrations.MIGRATION_1_2` = `SCHEMA_1_2` (ALTER TABLE/CREATE INDEX با نام‌های Room) + `backfill` (همان متن SQL `AccountLinkSql` و همان `AccountLinkResolver`)؛ در `AppContainer` با `addMigrations(*AppDatabaseMigrations.ALL)` برای `maymoney.db` نسخهٔ نصبی و `maymoney_native.db` پیش‌نمایش؛ هیچ ستون یا سطری حذف یا عوض نمی‌شود و نام‌ها دست نمی‌خورند.
- **نوشتن اسناد:** `LinkingTransactionDao`/`LinkingTransactionLegDao` (دکوراتور DAO): درج ⇒ پیوند؛ به‌روزرسانی ⇒ شناسه‌های قبلی همان سطر نگه داشته و دوباره سنجیده می‌شوند. `AppContainer` آن‌ها را به همهٔ نوشتن‌کننده‌ها می‌دهد (فرم ثبت/ویرایش/حذف/برگرداندن، سند اصلاحی/برگشت وجه، چک، وام، دوره‌ای) و `RoomNativeSnapshotWriter` (بازیابی پشتیبان، مهاجرت `kv_store`، seed اجرای اول). `AccountLinker` (`data/local/db`): `relink`/`relinkAll` و `rename` (اول اسناد بی‌پیوندی که با نام قدیم یکتا به همین سرفصل می‌رسند پیوند می‌خورند، سپس نام تازه با شناسه، سپس برچسب خودکار مرکب اگر هنوز برچسب خودکار است). `AccountWriteRepositoryImpl.replace` هنگام تغییر نام آن را صدا می‌زند؛ `FiscalYearWriteRepositoryImpl.applyReopen` پس از درج اسناد بایگانی `relinkAll`. همه درون تراکنش Room فراخواننده.
- **پشتیبان/بازیابی:** خروجی همان قالب WebView و فقط نام (شناسه‌ها هرگز در JSON نمی‌آیند؛ هم‌ارزی بایت‌به‌بایت پاکت `ge()`/`Q$` حفظ شد). ورود/بازیابی پس از نوشتن سرفصل‌ها اسناد را با همان قاعده از نام‌ها پیوند می‌دهد. دفترکل و گزارش‌ها دست نخوردند (نام‌ها هم‌گام‌اند)؛ «سرمایه افتتاحیه» دست نخورد.

### شمارش‌ها و حالت‌های لبه
- آزمون مهاجرت (۱۹۸ سرفصل واقعی اجرای اول + «اسناد دریافتنی» دوم هم‌گروه، ۷ سند ساده/چک/کارمزد/مرکب): ۱۶ نام پیوند خورد، **۱ مبهم** («اسناد دریافتنی» هم‌گروه ⇒ null، رفتار با نام)، ۳ بی سرفصل (برچسب «الف + ب»، «پرداخت مرکب»، سرفصل ناموجود). «مسکن» سند هزینه ⇒ سرفصل هزینه، سند درآمد ⇒ سرفصل درآمد، قلم مقصد سند پرداخت مرکب ⇒ هزینه.
- **پشتیبان پارمیس** (فایل شخصی بیرون از مخزن، فقط محلی بررسی شد): ۱۰۱۳ سند، ۲۴۹ قلم مرکب؛ ۲۳۵۷ نام پیوند خورد، **۰ مبهم**، ۱۶۵ بی سرفصل (فقط برچسب‌های اسناد مرکب: «پرداخت مرکب» ۷۳، «دریافت مرکب» ۶، «سند مرکب» ۳ و برچسب‌های «الف + ب»). مانده‌های هر ۲۲۶ سرفصل پس از بازیابی **عیناً برابر** خروجی کد پیش از B155؛ تغییر نام همهٔ ۲۱۸ سرفصل با نام یکتا ⇒ ۰ ماندهٔ تغییرکرده، ۰ سند با نام قدیم، برچسب هر ۸۲ سند مرکب برابر نام‌های تازهٔ اقلام؛ خروجی بی شناسه و بازیابی دوبارهٔ آن ⇒ مانده‌ها و پیوندها یکسان.
- سرفصل هم‌نام تازه (هم‌گروه): پیوند اسناد ثبت‌شده می‌ماند؛ سند تازه با آن نام مبهم ⇒ با نام. تغییر نام یکی از دو سرفصل هم‌گروه هم‌نام: اسناد مبهم دست نمی‌خورند و از آن پس یکتا به سرفصل دیگر می‌رسند (همان رفتار با نام).
- عنوان سند (`title`) متن آزاد است و با تغییر نام عوض نمی‌شود (در پارمیس ۲ سند عنوان خودکاری برابر نام قدیم داشتند).

### هنوز با نام (بیرون از این برش؛ پرسش مالک)
- **دفترکل و گزارش‌ها** هنوز با نام می‌شمارند (قفل `ledger.js` و fixtureهای تفاضلی)؛ پس دو سرفصل **هم‌نام** هنوز در مانده‌ها قاطی‌اند (مثلاً سند هزینهٔ «مسکن» در ماندهٔ «مسکن» درآمد هم اثر دارد) تا یکی تغییر نام دهد. شمردن مانده با شناسه اعداد همین حالت‌ها را عوض می‌کند ⇒ تصمیم مالک.
- نام سرفصل در جاهای دیگر هنوز رشته است و با تغییر نام نمی‌ماند: بودجه (`category`)، دوره‌ای (`category`/`fromAccount`/`toAccount`)، میانبرها (`fromAccount`/`toAccount`)، وام (`destinationAccount`، `downPaymentAccount`، `lotteryReceivedAccount`، `upfrontFeeAccount`)، قسط (`paidFromAccount`) و اسناد بایگانی سال‌های بسته (`archivedTransactionsJson`؛ پس از بازگشایی با نام دوباره پیوند می‌خورند). پیشنهاد: برش بعدی با همین الگو (شمارهٔ بعدی B156).

### آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد)
- `ledger/AccountLinkResolverTest` (JVM خالص): نام یکتا، تکراری میان گروه‌ها، مبهم/بی‌شناسه/شناسهٔ تکراری، نگه داشتن پیوند، گذر و شمارش.
- `data/local/AccountLinkSqlTest` (SQLite واقعی sqlite-jdbc، `JdbcLinkStore` با همان متن `AccountLinkSql`): پایگاه نسخهٔ ۱ از `1.json` ⇒ `SCHEMA_1_2` + `backfill` ⇒ ستون‌ها و ایندکس‌ها = `2.json`، همهٔ مقدارهای نسخهٔ ۱ دست‌نخورده، شناسه‌ها و شمارش‌ها، تکرارپذیری؛ تغییر نام (همهٔ فیلدها، اقلام و برچسب مرکب، مانده‌ها برابر، «استفاده‌شده» با نام تازه)؛ دو سرفصل هم‌نام؛ نوشتن/ویرایش سند و سند مرکب تازه.
- `data/local/AccountLinkMigrationTest` (Robolectric + Room واقعی): فایل نسخهٔ ۱ ⇒ Room با `MIGRATION_1_2` باز و شِمای نسخهٔ ۲ را می‌سنجد (همان بررسی `MigrationTestHelper.runMigrationsAndValidate`)، بی اتلاف داده، تغییر نام، هم‌نام‌ها، نوشتن، و بازیابی پشتیبان با `RoomNativeSnapshotWriter` + خروجی بی شناسه برابر ورودی.
- آزمون‌های JDBC موجود (`JdbcLedgerDao`، `JdbcTransactionDao`، وام، دوره‌ای، پروژه‌ها) جدول‌ها را از آخرین شِما (`2.json`) می‌سازند (فقط مسیر فایل).

### CI
- `89d7bc3` (کد) run 52605280854: تلاش ۱ «Build native app APK» ✅، «Accounting and UI regression tests» ✅، «Build debug APK» ❌ فقط گذرا (`MavenArtifactFetcher`: دریافت `android-all-instrumented` برای همهٔ ۴۱۹ آزمون Robolectric ناموفق؛ هیچ آزمون غیر Robolectric شکست نخورد) ⇒ rerun همان job: **«Build debug APK» ✅** (آزمون‌های واحد، از جمله `AccountLinkMigrationTest` Robolectric، و ساخت APK). **B155 ✅** (هر سه job روی head کد سبز).
- commit مستندات پس از `89d7bc3` (همین بخش، فقط سندها) head نهایی است؛ شمارهٔ run آن در گزارش تحویل.

## نسخهٔ نصبی — B156 شمردن با شناسه، پیوند شناسهٔ جدول‌های کناری و بایگانی سال بسته، عنوان خودکار پس از تغییر نام (۲۰۲۶-۱۲-۳۰) ✅

### زمینه
پاسخ سه پرسش باز B155 (ممیزی «نسخهٔ نصبی — B155»): (۱) مانده‌ها/گزارش‌ها با شناسه، (۲) پیوند شناسه برای بودجه، دوره‌ای، میانبرها، وام/قسط و بایگانی سال بسته، (۳) عنوان خودکار سند پس از تغییر نام. همهٔ قاعده‌ها فقط Native؛ WebView دست نخورد؛ ظاهر هیچ صفحه‌ای عوض نشد.

### B156 — رفتار WebView، چرا اشکال است، رفتار Native
- **WebView:** دفترکل (`ledger.js`) سند را با `nameKey(name)` به سرفصل می‌بندد؛ بودجه (`category`)، دوره‌ای (`category`/`fromAccount`/`toAccount`)، میانبر (`from`/`to`)، وام (`destinationAccount`، `downPaymentAccount`، `lotteryReceivedAccount`، `upfrontFeeAccount`)، قسط (`paidFromAccount`) و اسناد بایگانی سال بسته (`archivedTransactions`) فقط نام دارند؛ عنوان سند (`title`) با تغییر نام سرفصل هرگز عوض نمی‌شود.
- **چرا اشکال است:** (۱) دو سرفصل هم‌نام (مثلاً «مسکن» هزینه/درآمد/دارایی پیش‌فرض، «سایر» زیر دو والد) در مانده‌ها و گزارش‌ها قاطی می‌شوند: سند هزینهٔ «مسکن» در ماندهٔ «مسکن» درآمد هم اثر دارد؛ (۲) تغییر نام سرفصل بودجه، دوره‌ای، میانبر، وام/قسط و اسناد بایگانی را بی‌صاحب می‌کند (بعد از B155 اسناد زنده می‌ماندند ولی این‌ها نه)؛ (۳) عنوان خودکاری که برنامه از نام سرفصل ساخته (مثلاً «مسکن» یا «انتقال به ملت») پس از تغییر نام نام قدیم را نشان می‌دهد.
- **Native:**
  1. **شمردن با شناسه:** دفترکل (`LedgerBalanceCalculator`/`LedgerStep`/`AccountContext`/`AccountTree`)، تفکیک‌گر (`TransactionSplitter`، `SplitSides`)، گزارش‌ها (`SimpleReportRules`، `BalancesRules`، `ExpenseIncomeRules`، `FinancialSummaryRules`، `TrialBalanceRules`)، بودجه (`BudgetPageRules`) و مانده‌های افتتاحیه سند را با **شناسهٔ** سرفصل می‌شمارند؛ فقط وقتی شناسهٔ سند null است یا به هیچ سرفصلی نمی‌خورد (کهنه) با نام (همان رفتار پیشین). مسیر SQL تجمیعی (`LedgerSql`، `BalanceBucketRow`، `LegSumRow`، `CompoundSignatureRow`، `SplitBucketRow`) شناسه‌ها را هم گروه می‌کند و خروجی‌اش برابر مسیر مرجع است. اعداد فقط وقتی با رفتار با نام فرق دارند که دو سرفصل هم‌نام‌اند.
  2. **Room نسخهٔ ۳ (`MIGRATION_2_3`، شِمای `3.json`):** ستون شناسه کنار هر نام: `budgets.categoryId`؛ `recurring_rules.categoryId`/`fromAccountId`/`toAccountId`؛ `shortcuts.fromAccountId`/`toAccountId`؛ `loans.destinationAccountId`/`downPaymentAccountId`/`lotteryReceivedAccountId`/`upfrontFeeAccountId`؛ `installments.paidFromAccountId`؛ `fiscal_years.archivedAccountLinksJson` (آرایهٔ شناسه‌های هر سند بایگانی و اقلامش، هم‌ترتیب با `archivedTransactionsJson`). `backfillSide` با همان `AccountLinkResolver` B155 پر می‌کند (قاعدهٔ فیلد سندی که هر سطر می‌سازد: `SideLinkFields` — بودجه ⇒ دستهٔ هزینه، دوره‌ای ⇒ دسته/`account`/`destinationAccount` با نوع قاعده، میانبر ⇒ کیف پول و طرف حساب (دستهٔ هزینه/درآمد، مقصد انتقال)، وام/قسط ⇒ کیف پول). نوشتن‌ها (`Linking{Budget,RecurringRule,Shortcut,Loan,Installment,FiscalYear}Dao`)، بازیابی پشتیبان (`RoomNativeSnapshotWriter`) و بستن سال (`FiscalCloseMapper`) شناسه می‌نویسند؛ تغییر نام (`AccountLinker.rename`) نام همهٔ آن‌ها و اسناد بایگانی را **از راه شناسه** به‌روز می‌کند. شناسه‌ها هرگز در JSON پشتیبان نمی‌آیند (قالب WebView بی تغییر).
  3. **عنوان خودکار:** فقط وقتی `hasManualDescription === false` و عنوان دقیقاً الگوی ساختهٔ برنامه است با تغییر نام عوض می‌شود: سند هزینه/درآمد ساده عنوان = نام دسته؛ انتقال «انتقال به» + مقصد؛ سند مرکب «الف + ب» مقصدها (پرداخت) یا مبدأها (دریافت/انتقال). عنوانی که کاربر نوشته، یا سند بی پرچم (`hasManualDescription` ناموجود، مثل اسناد قدیمی/پشتیبان) هرگز.
- **بی تغییر (عمداً):** بازگشایی سال بسته وقتی سرفصلی پس از بستن تغییر نام داده همچنان مسدود است (قاعدهٔ B129 «سرفصل‌ها دست نخورده»؛ تصمیم مالک در انتظار). برچسب سند مرکب (`destinationAccount`/`account` «الف + ب») با همان قاعدهٔ فیلد B155 پیوند می‌خورد (برچسب تک‌قلمی «مسکن» پرداخت ⇒ «مسکن» دارایی، چون فیلد مقصد کیف پول/دارایی را ترجیح می‌دهد)؛ این پیوند بی اثر است: ماندهٔ سند مرکب فقط از اقلام است و تغییر نام برچسب را از اقلام بازمی‌سازد.

### جدول قدیمی `cheques` (`hesabno:checks`)
کد WebView بررسی شد: این کلید فقط در بازیابی پشتیبان نوشته (`067-inline.js`، `__safeSet("hesabno:checks", …)` در شاخهٔ جایگزینی) و فقط در خروجی اکسل جامع (`Z$`) خوانده می‌شود، و آنجا `person||issuer` («طرف حساب») و `bank` («بانک») متن نمایشی خانه‌های اکسل‌اند؛ هیچ جایی آن‌ها را با سرفصل تطبیق نمی‌دهد و Native هم جز نگاشت بی‌اتلاف (`ChequeJsonMapper`) نمی‌خواندشان. ⇒ **متن آزاد، نه ارجاع سرفصل؛ پیوند داده نشد.** (چک‌های واقعی برنامه اسناد با `check.linkedBank` هستند که از B155 پیوند دارند.)

### شمارش‌ها و اعداد
- **هیچ عدد آزمون موجودی عوض نشد:** همهٔ آزمون‌های JVM غیر Robolectric (حدود ۸۰۰ آزمون؛ محلی) بی تغییر سبز؛ fixtureهای تفاضلی دفترکل (`node tools/js/native-ledger-fixtures.cjs --write`) بایت‌به‌بایت همان‌اند (هیچ‌کدام سرفصل هم‌نام ندارد). تفاوت‌های عمدی فقط در آزمون تازهٔ `B156AccountIdLedgerTest` («با نام» در برابر «با شناسه»): «مسکن» هزینه/درآمد، «سایر» زیر دو والد، دو «اسناد دریافتنی» هم‌گروه.
- **مهاجرت ۲ ⇒ ۳ (آزمون):** ۸ نام پیوند خورد، ۱ بی سرفصل (`upfrontFeeAccount` ناموجود)، ۰ مبهم؛ قاعدهٔ درآمد ⇒ «مسکن» درآمد، میانبر هزینه ⇒ «مسکن» هزینه؛ همهٔ مقدارهای نسخهٔ ۲ دست‌نخورده؛ تکرار بی اثر.
- **پشتیبان پارمیس (فایل شخصی بیرون از مخزن، فقط محلی، هیچ چیز commit نشد):** بازیابی Native (۱۰۱۳ سند) ⇒ ۲۳۵۷ نام پیوند، ۰ مبهم، ۱۶۵ بی سرفصل (برچسب‌های مرکب، مثل B155)؛ مانده‌های هر **۲۲۶ سرفصل با شمردن B156 عیناً برابر** خروجی کد پیش از B155/B156 (اولیه، مانده، بدهکار، بستانکار، شمار)؛ دو «اسناد دریافتنی» هم‌گروه هر دو بی سند و ۰ (تفاوتی پیش نیامد).

### آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد)
- `ledger/B156AccountIdLedgerTest` (JVM): مانده، صورتحساب، جمع‌های ماهانه، بودجه و تفکیک با شناسه در برابر با نام؛ شناسهٔ کهنه ⇒ نام؛ مسیر SQL = مرجع.
- `data/local/B156SideLinkSqlTest` (sqlite-jdbc): مهاجرت ۲ ⇒ ۳ با ستون‌ها/ایندکس‌های `3.json`، بی اتلاف، شمارش‌ها، بایگانی؛ تغییر نام (جدول‌های کناری، بایگانی با ترتیب کلیدها، عنوان خودکار فقط با پرچم و الگو)؛ خروجی بی شناسه. اصلاح fixture آزمون: میانبر WebView کلیدهای `from`/`to` دارد (نه `fromAccount`/`toAccount`)؛ انتظار برچسب مرکب بایگانی با قاعدهٔ B155 هم‌سو شد.
- `data/local/B156SideLinkMigrationTest` (Robolectric + Room؛ فقط CI): فایل نسخهٔ ۲ ⇒ Room با `MIGRATION_2_3`، شِما، پیوندها، تغییر نام.
- آزمون‌های JDBC موجود جدول‌ها را از آخرین شِما (`3.json`) می‌سازند (فقط مسیر فایل و ساخت همهٔ جدول‌ها).

### CI
- ثبت در گزارش تحویل (head نهایی و run).

## نسخهٔ نصبی — B157 سرمایهٔ افتتاحیه با اشخاص، یک قاعده در گزارش مانده‌ها و ترازنامه (۲۰۲۶-۱۲-۳۰) ✅

### تصمیم مالک
۲۰۲۶-۱۲-۳۰ ساعت ۰۵:۳۸ (تأیید): «سرمایه افتتاحیه» خودکار باید = رقم ترازکنندهٔ مانده‌های اولیهٔ همهٔ سرفصل‌های دائم (با اشخاص و هر گروه دائم دیگری که WebView جا می‌اندازد) باشد، هر جا نشان داده یا به کار برده می‌شود.

### B157 — رفتار WebView، چرا اشکال است، رفتار Native
- **کجا نشان داده می‌شود:** (۱) کارت «سرمایه» (کد ۳۰۰) «گزارش مانده ها» (`C` در `tU`) و ردیف «سرمایه اولیه» در پنجرهٔ همان کارت (لایهٔ 171)؛ (۲) ردیف «سرمایه اولیه (تراز افتتاحیه)» / «کسری سرمایه اولیه (تراز افتتاحیه)» (کد ۳۰۰۲) گروه «سرمایه» «ترازنامه آزمایشی» (`tq`) و خروجی Excel/PDF آن (همان گزارش). جای دیگری نیست: بستن سال (`FiscalCloseRules`) مانده‌های خودِ سرفصل‌ها را منتقل می‌کند (B128) و رقم ترازکننده نمی‌سازد؛ تراز آزمایشی صفحهٔ سال مالی و «خلاصه گزارش مالی» هم فقط سرفصل‌های سرمایه را دارند.
- **WebView:** کارت «سرمایه» = جمع ماندهٔ سرفصل‌های سرمایهٔ فعال؛ اگر ۰ بود: `max(0, Σ اولیهٔ بانک/صندوق/دارایی فعال − Σ اولیهٔ بدهی فعال − Σ وام‌های alreadySpent)`. **گروه‌های جاافتاده: اشخاص (`person`)** — تنها گروه دائم دیگر؛ گروه‌های دائم برنامه شش‌تاست (بانک، صندوق، دارایی، اشخاص، بدهی، سرمایه) و سرمایه خودش جمع اصلی کارت است. **چرا جا افتاده:** فرمول کارت فقط «نقد/دارایی منهای بدهی» را برای حالتی نوشته که سرمایهٔ اولیه از حساب‌های پولی می‌آید؛ مانده‌ی اولیهٔ اشخاص (طلب/بدهی به اشخاص) در آن دیده نشده و کف ۰ کسری سرمایه را پنهان می‌کند. ترازنامهٔ `tq` برعکس اشخاص را می‌شمارد ولی هزینه را بدهکار و درآمد را بستانکار هم جزو «تراز افتتاحیه» می‌گیرد (حساب‌های موقت مانده‌ی افتتاحیه ندارند؛ بستن سال آن‌ها را ۰ می‌کند).
- **چرا اشکال است:** تراز افتتاحیه نمی‌خواند (بدهکار ≠ بستانکار) و دو گزارش برای یک رقم دو عدد نشان می‌دهند. پشتیبان پارمیس (فایل شخصی، فقط محلی، هیچ عدد یا داده‌ای از آن commit نشد): اشخاص بستانکارِ بزرگ ⇒ کارت WebView رقمی مثبت نشان می‌داد در حالی که سرمایهٔ افتتاحیهٔ درست منفی (کسری) است؛ اعداد پیش/پس فقط در گزارش به مالک آمده است.
- **Native:** یک قاعده `domain/usecase/reports/advanced/OpeningEquityRules.openingEquity(accounts, loans)` = Σ اولیهٔ بانک/صندوق/دارایی/اشخاص (با علامت) − Σ اولیهٔ بدهی − Σ اولیهٔ سرمایه − Σ وام‌های `alreadySpent`، روی همهٔ سرفصل‌ها (فعال و غیرفعال، چون ترازنامه ردیف سرفصل غیرفعال را هم می‌کشد)، گروه موقت/ناشناخته بیرون، بی کف ۰. ترازنامه: ردیف ۳۰۰۲ از همین رقم (مثبت ⇒ «سرمایه اولیه» بستانکار، منفی ⇒ «کسری …» بدهکار). کارت «سرمایه» = Σ ماندهٔ سرفصل‌های سرمایهٔ فعال + همین رقم (همیشه، نه فقط وقتی جمع ۰ است؛ پس با جمع گروه «سرمایه» ترازنامه یکی است) و منفی هم نشان داده می‌شود (رنگ کارت برای منفی همان قاعدهٔ موجود؛ ظاهر بی تغییر). پنجرهٔ کارت (لایهٔ 171): ردیف «سرمایه اولیه»/۳۰۰۲ وقتی همهٔ ردیف‌ها ۰اند جمع **ناصفر** را نشان می‌دهد (WebView فقط مثبت، چون کارتش کف ۰ داشت). رفتار WebView مستند در `webViewBalancesCard`/`webViewTrialBalance` (`BalancesRules.groups(webView = true)`، `TrialBalanceRules.report(webView = true)`).
- **اعداد:** پارمیس (محلی): کارت پس از اصلاح = ردیف ترازنامه = رقم درست مالک (ترازنامهٔ WebView برای این داده هم همان رقم بود چون هزینه/درآمد اولیه ندارند؛ فقط کارت اشتباه بود). دادهٔ مرجع آزمون (`advanced-reports-reference.json`، ساختگی): کارت WebView ۵۵٬۰۰۰٬۰۰۰ ⇒ Native ۵۳٬۰۰۰٬۰۰۰ (اشخاص «رضا» −۲٬۰۰۰٬۰۰۰)، برابر ردیف ۳۰۰۲ ترازنامه؛ اعداد ترازنامه بی تغییر.

### آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد)
- `BalancesRulesTest.b157OpeningEquityCountsPersonsAndMatchesTheTrialBalance` (تازه): مرجع ۵۳٬۰۰۰٬۰۰۰ در برابر WebView ۵۵٬۰۰۰٬۰۰۰ در هر بازه، برابری کارت با ردیف ۳۰۰۲ ترازنامه، دادهٔ ساختگی با اشخاص بستانکار ⇒ کسری منفی (و سرفصل غیرفعال، هزینه/درآمد اولیه که Native نمی‌شمارد).
- تفاوت‌های عمدی صریح در انتظارهای موجود: `BalancesRulesTest.cardsMatchWebViewForEveryPeriod` با `groups(webView = true)` همان مرجع WebView را می‌سنجد؛ `b33…` و `BalancesViewModelTest.cardsAndPeriods` هشت کارت اول را با WebView و کارت «سرمایه» را صریح (WebView ۵۵٬۰۰۰٬۰۰۰، Native ۵۳٬۰۰۰٬۰۰۰) می‌سنجند. `TrialBalanceRulesTest` بی تغییر سبز (محلی).

### CI
- کد `2bf4e10`: **run 52670507108 هر سه job ✅** («Build debug APK»، «Build native app APK»، «Accounting and UI regression tests»)؛ commit مستندات پس از آن فقط این خط را افزود.

## تصمیم‌های مالک ۲۰۲۶-۱۲-۳۰ (بازبینی‌های باز)
- **۰۵:۵۱ — تأیید (از فهرست باز حذف شد):** متن پیام‌های **B129/B132/B136** همین که هست می‌ماند؛ **Back در حالت قفل** برنامه را می‌بندد (می‌ماند)؛ **ریست پس از پشتیبان** رفتار WebView را نگه می‌دارد (اجرای اول برمی‌گردد و قفل شروع برداشته می‌شود).
- **۰۵:۵۵ — B149 کنار گذاشته شد:** ورود پارمیس (`.par`)/اکسل بومی نمی‌شود؛ بخش «معادل‌سازی» صفحهٔ پشتیبان‌گیری در برشی بعدی حذف می‌شود.
- **هنوز باز:** B127 (کلیپ‌بورد) در انتظار آزمون گوشی مالک؛ اینکه تغییر نام تنها بازگشایی سال بسته را مسدود کند (رفتار فعلی می‌ماند).
- شمارهٔ بعدی B: **B158**.

## نسخهٔ نصبی — B158…B165 و لمس‌های خانه (۲۰۲۶-۱۲-۳۰)

### CI بستهٔ پیشین (B158–B163)
- `6a990f1` (B158/B159) run 52674418663 هر سه job ✅؛ `e04cc02` (B160) run 52674610232 ✅.
- `374c6cd` (B161) run 52674726150، `176b032` (B162) run 52674957714 و `9f68c36` (B163) run 52675160654: job «Build debug APK» ❌ فقط
  `TrialColumnsTest.mainTableNeverNarrowsAMoneyColumnBelowItsContent` (دادهٔ حالت «جا می‌شود» ۸۰ + ۳۱۰ > ۳۶۱ بود و شاخهٔ اسکرول را
  می‌آزمود). اصلاح آزمون (`ebb40b2`، بی سست‌کردن: دادهٔ ۸۰ + ۲۸۰، شاخهٔ اسکرول جدا و صریح، ستون بلند ≥ محتوا در برابر سهم برابر ۵۴٫۱
  WebView) ⇒ **run 52675788017 هر سه job ✅**.

### B158 — انتخابگر «انتخاب حساب یا سرفصل جهت صورتحساب»
- **WebView:** `mS` همان انتخابگر مشترک `Mr` را تمام‌صفحه باز می‌کند (زبانه‌های گروه، جست‌وجو، درخت باز/بسته، ردیف «کل <گروه>» با
  173/175؛ لمس ردیف انتخاب و بستن).
- **چرا اشکال بود (Native):** برگهٔ Native پایین‌چین با سقف ۶۴۰dp، بی درخت اسکرولی کامل و ردیف گروه بود (گزارش گوشی مالک).
- **Native:** همان `AccountPickerSheet` مشترک با `allowGroupSelection`/`hidePinned`، تمام‌صفحه؛ مرجع‌های تازهٔ
  `docs/references/item9/reports-statement-picker{,-group}-{dark,light}` (`StatementPickerScreenshotTest`).

### B159 — بازگشایی سال بسته پس از تغییر نام (تصمیم مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۷:۱۸)
- **پیش (B129):** هر تغییر سرفصل‌ها از بستن به بعد (حتی فقط نام) دکمهٔ بازگشایی را غیرفعال می‌کرد.
- **اکنون:** تغییر نام به‌تنهایی مانع نیست (اسناد بایگانی از B156 با شناسه پیوند دارند)؛ حذف سرفصل، تغییر گروه یا والد و تغییر ماندهٔ
  منتقل‌شده همچنان مانع‌اند (`FiscalReopenRules.check`، آزمون `FiscalCloseRulesTest`). پرسش باز «تغییر نام و بازگشایی» بسته شد.

### B160 — حاشیهٔ نوارهای سیستم در همهٔ برنامه
- **WebView:** `MainActivity` ریشهٔ WebView را با `systemBars | displayCutout | ime` پد می‌کند و پشت نوارها #0C1F1D است.
- **چرا اشکال بود (Native):** روی اندروید ۱۵ (edge-to-edge اجباری) عنوان‌ها زیر نوار وضعیت و دکمه/جمع/برگهٔ پایین زیر نوار ناوبری می‌رفتند.
- **Native:** میزبان (`SystemBarInsets.kt`) محتوا را مثل `MainActivity` پد می‌کند و insets را مصرف می‌کند؛ `statusBars`های درون صفحه ۰
  می‌شوند (بی دوبار)؛ `SystemBarInsetsTest`. قاعدهٔ سراسری (GUIDE §۷ (۱۷)).

### B161 — پهنای ستون‌های «ترازنامه آزمایشی» (تغییر ظاهری تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۰)
- **WebView:** ستون اول ۴۰٪ و ستون‌های مبلغ برابر؛ پنجرهٔ «سرفصل / حساب» با `table-layout: fixed` ⇒ روی گوشی باریک رقم‌ها روی هم و بریده.
- **Native:** هیچ ستون مبلغی از پهنای عدد/عنوانش باریک‌تر نمی‌شود (`trialColumns`)؛ اگر جا نیست پهنای محتوا و اسکرول افقی با ستون
  نام ثابت؛ پنجره سهم CSS ستون نام را نگه می‌دارد و ستون‌های مبلغ با سربرگ هم‌گام اسکرول می‌خورند (`trialFixedFirstColumns`، `TrialColumnsTest`).

### B162 — نمودار «مقایسه» گزارش ساده
- **WebView:** لمس ستون دورهٔ قبل/بعد یا برچسب کنار آن (`H`/`ke`) آن دوره را انتخاب می‌کند.
- **چرا اشکال بود (Native):** لمس فقط حباب را نشان می‌داد و دوره عوض نمی‌شد.
- **Native:** ستون تمام‌ارتفاع و برچسب کناری دکمه‌اند و دوره را انتخاب می‌کنند (در ریز سرفصل هم)؛ آزمون در `ReportsScreenScreenshotTest`.

### B163 — حذف بخش «معادل‌سازی حساب‌های فایل» (تصمیم مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۵:۵۵، B149 کنار گذاشته شد)
- معادل‌سازی هوشمند، «ساخت همه»، «معادل با …»، چیپ‌های «نوع حساب جدید»، کنش‌های ViewModel، سیم‌کشی میزبان و
  `BackupWriteRules.similarAccount` حذف شدند (`9f68c36`)؛ پشتیبان JSON/اکسل و بازیابی JSON (جایگزینی/ادغام، تحلیل، نمونه‌ها، ریست با PIN) بی تغییر.

### B165 — متن زبانه/کارت‌های بازیابی و حذف منطق مردهٔ معادل‌سازی (تصمیم سمت مالک ۲۰۲۶-۱۲-۳۰، دنبالهٔ B149/B163)
- **WebView:** زبانه «بازیابی و معادل‌سازی»، کارت بنفش «ورود از فایل پشتیبان پارمیس (.par) — نسخه ۱۰» با دکمهٔ ابزار پارمیس، کارت
  «بازیابی و آنالیز فایل پشتیبان (پارمیس .par / اکسل / JSON)» و پیام «… بک‌آپ پارمیس انتخاب کنید».
- **چرا تغییر (حذف ویژگی تأییدشده):** ورود پارمیس/اکسل بومی نمی‌شود؛ متن‌ها چیزی را وعده می‌دادند که نیست.
- **Native (همان سبک و همان کارت‌ها):** زبانه «بازیابی اطلاعات»؛ کارت بنفش «پشتیبان My Money — JSON و اکسل» با شرح «پشتیبان کامل JSON و
  خروجی اکسل جامع در زبانهٔ «پشتیبان‌گیری» ساخته می‌شوند؛ بازیابی فقط از فایل پشتیبان JSON خود برنامه …» و دکمهٔ «فایل‌های قابل
  بازیابی» (پیام «فقط فایل پشتیبان JSON خود My Money بازیابی می‌شود.»)؛ کارت دستگاه «بازیابی و آنالیز فایل پشتیبان (JSON)»؛ پیام
  «بی سند» فایل پشتیبان JSON را می‌خواهد. منطق مرده حذف شد: `BackupRestoreChoice.map/groups`، `BackupPreviewUi.map/groups`،
  جایگزینی نام `ne` و نوع `H` در `BackupRestoreComposer.restore`، `BackupViewModel.bankLogo` و `AppContainer.bankLogo`. هیچ آزمونی
  معادل‌سازی را نمی‌آزمود (پس آزمونی حذف نشد)؛ `BackupScreenScreenshotTest` برچسب‌های تازه را لمس می‌کند. کد `e313d9b`.
  باقی: توضیح ردیف «بیشتر» «تهیه فایل پشتیبان، پارمیس و ریست داده‌ها» (مرجع `more-page-reference.json`) دست نخورد — بیرون از دامنهٔ این تصمیم.

### لمس‌های خانه (4a/4c) و B164
- **4a «موجودی کل» ⇒ `T9`:** پنجرهٔ ۳۶۳ × ۶۴۶ وسط صفحه؛ «موجودی داشبورد» (بانک + صندوق یا فقط بانک)، کلید «محاسبه داشبورد» که
  `hesabno:includeCashInDashboard` را "true"/"false" می‌نویسد و کارت hero را همان دم عوض می‌کند، زبانه‌های «بانک‌ها»/«صندوق‌ها» با
  شمار (هر بار از «بانک‌ها»)، «مانده کل …»، ردیف‌ها (بانک: لوگوی `Pa`، «کارت: ۱۲۳۴••••»/«حساب: …»/«حساب بانکی فعال»؛ صندوق:
  شکلک یا 💵 و توضیح یا «صندوق نقدینگی»)، حالت خالی هر زبانه، بستن با ✕/لمس بیرون/Back. چشم: «••••••».
- **ردیف `T9` و ردیف ویجت «حساب‌های بانکی» (4c، شناسهٔ سرفصل در `BankBalance.account` ⇒ `HomeBank.accountId` ⇒ `BankRowUi.accountId`)
  ⇒ `A9`:** سربرگ 098 (نام بانک `bankName || name`؛ «شماره حساب: …» یا «صندوق نقدینگی»/«حساب بانکی»)، چیدمان «جدید به قدیم» (هر بار)،
  سطر جمع «واریز (بدهکار)/برداشت (بستانکار)/مانده نهایی» باز/بسته (`hesabno:bankStatementSummaryExpanded`، نبودش = باز)، سرستون‌ها، کارت
  ردیف‌های 156 (همان `RowCard` «گزارش صورتحساب» با برچسب‌های فشردهٔ `pt-0.5`) و «ابتدای دوره» (پایین در «جدید به قدیم»، بالا در «قدیم به جدید»)؛
  لمس ردیف ⇒ فرم ویرایش Native (`onEditTransaction`). WebView این صفحه را روی پنجره باز می‌کند و پنجره زیر آن می‌ماند — Native هم.
- **B164 — محاسبهٔ ردیف‌ها:** **WebView** (`A9`) صورتحساب ساده‌شدهٔ خودش را می‌سازد: تطبیق با نام (`descendantsById` یا نام کوچک)،
  چک فقط با `status === "cleared"`، قاعدهٔ کارمزد خودش (حساب سند یا `linkedBank` چک وصول‌شده)، خالص اقلام سند مرکب، مبلغ غیرعددی NaN.
  **چرا اشکال است:** با «گزارش صورتحساب» و مانده‌های دفترکل دو قاعدهٔ جدا دارد (تغییر نام/هم‌نامی B155/B156، مبلغ نامعتبر، گام‌های
  دفترکل B5/B35). **Native:** ردیف‌ها، جمع‌ها و ماندهٔ پایانی از `StatementRules.report` بازهٔ «همه» (`StatementViewModel.state`)؛ برای دادهٔ
  مرجع (`seeds/home-taps.cjs`) همان اعداد WebView: «ملت» ۷ ردیف + ابتدای دوره ۵۰٬۰۰۰٬۰۰۰، واریز ۲۵٬۰۰۰٬۰۰۰، برداشت ۱۰٬۲۹۲٬۰۰۰،
  مانده ۶۴٬۷۰۸٬۰۰۰؛ «صندوق» ۳٬۷۵۰٬۰۰۰. تفاوت‌های عمدی: «,» (B154)، برچسب «عضو خانواده» نشان داده نمی‌شود (`A9` ندارد)، برچسب «اصلاح‌شده»
  هنوز نیست.
- **باقی‌مانده:** دکمهٔ «PDF / اشتراک» صورتحساب تمام‌صفحه فقط دیده می‌شود (خروجی بومی آن مثل «گزارش صورتحساب» هنوز وصل نیست)؛ ~~**4b**~~
  ✅ پایین («4b، B166 و مقایسهٔ لمس‌های خانه»).
- **مرجع‌ها:** `docs/references/phaseC/home-{balance-modal,balance-modal-cash,balance-modal-banks-only,account-statement,account-statement-collapsed,account-statement-asc,cash-statement,bank-widget-statement,breakdown-income,breakdown-expense}-{dark,light}`
  (`tools/reference-capture/screens/home-taps.cjs`، `seeds/home-taps.cjs`). آزمون: `HomeTapsScreenshotTest` (عکس‌ها + لمس کلید، زبانه،
  ردیف، بستن، چیدمان، سطر جمع، ردیف سند؛ لمس «موجودی کل» و ردیف ویجت بانک در `HomeScreen`).
- **4e:** فهرست کامل بررسی در `docs/references/phaseC/HOME-TAPS-SWEEP.md`؛ افزوده: کارت‌های ثابت «چک‌ها»/«پیامبانک» و ویجت وام‌ها ⇒
  صفحه‌های بومی (Back سیستم به خانه).
- شمارهٔ بعدی B: **B166**.

## نسخهٔ نصبی — 4b، B166 و مقایسهٔ لمس‌های خانه (۲۰۲۶-۱۲-۳۰)

### CI
- head `bb3dfa8` کامپایل نمی‌شد (run 52678090917 job‌های APK ❌: `BackupRestoreComposer.kt:214` هنوز `ne`/`h` حذف‌شده در `e313d9b` را
  می‌خواند). `c905662`: شرط به `fileAccounts.isNotEmpty()` (نقشهٔ معادل‌سازی از B165 همیشه خالی است، پس رفتار همان پیش است) ⇒
  **run 52678824170 هر سه job ✅** — یعنی `e7f2e37` (4a/4c + `HomeTapsScreenshotTest`) و `bb3dfa8` (کارت‌های ثابت/وام، مستندات) هم سبزند.
- `07c7954` (4b + B166) **run 52681389984 هر سه job ✅**؛ `e919951` (برداشتن `.kotlin/` که اشتباهی commit شد) run 52681402558 هر سه job ✅؛ `38fb0f9` (اصلاح مقایسه) **run 52682603859 هر سه job ✅**.

### 4b — «درآمد»/«هزینه» کارت hero ⇒ «هزینه‌ها و درآمدها» (`D9` + 152 + CSS 151)
- **WebView:** `Y("income"|"expense"), J(!0)` پنجرهٔ `D9` را با همان زبانه باز می‌کند: زبانه‌های «هزینه‌ها»/«درآمدها» با شمار، «امروز (روز ماه)» /
  «ماهانه (ماه)» که `hesabno:dashboardPeriod` را می‌نویسد (همان کلید کارت hero)، نوار «مجموع …» و «N تراکنش»، ردیف‌های `Cs(V) > 0` با `Qr` نزولی
  (لمس ⇒ `onEditTransaction`)، پانویس «خالص امروز/ماه (درآمد − هزینه):» (متن 152؛ `D9` «تراز …»). 152 ردیف را بازمی‌چیند: کاشی سرفصل ۳۰ با
  `picture` سرفصل گروه همان زبانه (وگرنه نقطهٔ ۵٫۶ `D9`)، سند مرکب «سند مرکب» با 🔀 و نام حساب‌های اقلام (مبلغ ≠ ۰، بی تکرار)، فقط نام حساب
  در سطر دوم (سرفصل، «|» و «← مقصد» پنهان؛ «بانک X» با نشان 069)، شماره سند پنهان، تاریخ «YYYY/MM/DD» بالای کارت فقط در «ماهانه»، کادر
  «توضیحات:» (`manualDescriptionFor`) و برچسب‌های پانویس به ترتیب مرکب، پروژه، «اصلاحیه · عطف به #…»، «عضو خانواده: …»، «چک: …»، «اصلاح‌شده».
  179 فقط متن «تفکیک سرفصل‌ها» گزارش را عوض می‌کند و در این پنجره متنی ندارد.
- **Native:** `GetHomeBreakdownUseCase` (اسناد ماه با بازهٔ رشته‌ای مثل کارت hero، `Cs` = `TransactionSplitter`/`SplitSides`، ترتیب `Qr` با
  `JsArraySort`، لوگوی «بانک X») + `HomeBreakdownRules` (قواعد 152: عنوان، حساب‌ها، تاریخ، توضیح، برچسب‌ها)، `HomeViewModel.openBreakdown/
  breakdownTab/breakdownPeriod/closeBreakdown` (بازه در `stored_values` و کارت hero همان دم)، `HomeBreakdownModal` (۳۶۳ × ۶۴۶، تیره/روشن، Back و
  لمس بیرون می‌بندند)، `HomeTaps.openBreakdown…breakdownRow`، میزبان: لمس ردیف ⇒ فرم ویرایش Native. چشم: «••••••» (جمع/مبالغ)، «••••» (خالص).
- **آزمون‌ها:** `GetHomeBreakdownUseCaseTest` روی همان دادهٔ مرجع (`seeds/home-taps.cjs`): ترتیب ۶ هزینه/۲ درآمد، `Cs` با کارمزد (۳٬۲۱۲٬۰۰۰)، جمع
  ۹٬۹۴۲٬۰۰۰ / ۲۸٬۰۰۰٬۰۰۰، انتقال بیرون، «ملت، صندوق»، «چک: ۷۷۲۱»، شکلک‌ها، لوگوی «بانک ملی»؛ قواعد 152 (تاریخ نسبی/نام ماه، توضیح دستی،
  ترتیب برچسب‌ها، عنوان = سرفصل وقتی همان توضیح است). `HomeTapsScreenshotTest.breakdownModalScreensAndTaps` (عکس‌های
  `home-breakdown-{expense,income,expense-today,empty}-{dark,light}`، اندازهٔ کارت، جای و ارتفاع ردیف‌ها ۷۰٫۸/۵۵٫۸، زبانه، بازه، ردیف، بستن) و
  `homeHeroIncomeAndExpenseOpenTheBreakdown`.
- **مقایسه (artifact run 52681402558، `text-delta.py --loose`):** هزینه‌ها تیره/روشن ۳۵ متن، بیشینه |ΔCy| ۰٫۷dp (میانگین ۰٫۲۵)؛ درآمدها پیش از
  اصلاح مدل آزمون ۳٫۹ (مدل آزمون «بانک ملی» را بی نشان بانک می‌کشید ⇒ ردیف ۴dp کوتاه‌تر؛ `38fb0f9` نشان را داد). تفاوت‌های ماندگار و عمدی: «,» (B154)
  به‌جای «،» (پهنای مبالغ)، شکلک سرفصل‌ها (Chromium مرجع قلم شکلک ندارد و کاشی خالی می‌کشد)، تاریخ بالای کارت: مرجع در سه عکس از چهار جعبهٔ
  تاریخ را ۰ یا ۸٫۳ پهنا ثبت کرده (فقط «۱۱» دیده می‌شود، اثر زمان عکس‌برداری/چیدمان `position: absolute`) و در `home-breakdown-income-light` کامل
  (۵۵٫۵)؛ Native همیشه کامل، مثل همان مرجع کامل. حالت خالی و حالت «امروز» مرجع ندارند (توکن‌های همین کارت).
- **محدودیت (همان کارت hero):** سند با تاریخ ذخیره‌شدهٔ ارقام فارسی/«-» در بازهٔ رشته‌ای نمی‌آید؛ `transaction.checkNumber` بیرون از شیء چک خوانده
  نمی‌شود (فقط `check.number`).

### B166 — متن ردیف «پشتیبان‌گیری و بازیابی داده‌ها» در «بیشتر» (پیرو B165، تصمیم مالک ۲۰۲۶-۱۲-۳۰ دربارهٔ پارمیس)
- **WebView:** بی تاریخ پشتیبان «تهیه فایل پشتیبان، پارمیس و ریست داده‌ها».
- **چرا تغییر:** ورود پارمیس با تصمیم مالک کنار گذاشته شد (B149/B163/B165)؛ متن چیزی را وعده می‌داد که نیست.
- **Native:** «تهیه فایل پشتیبان JSON و اکسل و ریست داده‌ها» (`MorePageRules.BACKUP_DESCRIPTION`)؛ با تاریخ همان «آخرین پشتیبان: …». آزمون
  `MorePageRulesTest` مرجع WebView را دست‌نخورده می‌خواند، وجود متن پارمیس در آن را می‌سنجد و فقط همین یک متن را به متن B166 نگاشت می‌کند
  (بقیهٔ ۸ حالت برابر)؛ `WEBVIEW_BACKUP_DESCRIPTION` متن WebView را نگه می‌دارد.

### مقایسهٔ عکس‌های لمس‌های خانه (4a/4c، artifact run 52681402558)
- صورتحساب تمام‌صفحه (باز/بسته، تیره/روشن): ۴۹ متن، بیشینه |ΔCy| ۰٫۹dp؛ اختلاف لبه‌ها فقط پهنای مبالغ («,» B154) و جعبهٔ شکلک.
- پنجرهٔ «موجودی نقد و بانک»: دو رانش واقعی اصلاح شد (`38fb0f9`): (۱) جعبهٔ «مانده کل …» در WebView فقط به پهنای برچسب + مبلغ و در راست است
  (۲۲۰٫۳ از ۳۳۱) — Native تمام‌عرض بود و مبلغ ۲۶٫۶dp چپ‌تر؛ (۲) ستون متن ردیف بانک در WebView ۳۷٫۵ بلند و نام از بالای آن است — ردیف‌ها
  ۲٫۲–۲٫۵dp پایین‌تر بودند. پس از آن (artifact run 52682603859): بیشینه |ΔCy| ۱٫۴dp فقط مبلغ «موجودی داشبورد» (۱٫۱) و «(بانک + صندوق)»
  (۱٫۴) که هم‌خط‌پایهٔ `p` در WebView بالاتر از وسط خط می‌نشینند ⇒ همان commit مستندات این دو را ۱٫۱/۱٫۴ بالا برد (تأیید در CI همان head).
  «(بانک + صندوق)» ۹٫۹dp افقی فقط از پهنای «68,958,000» («,» B154). «هزینه‌ها و درآمدها» پس از `38fb0f9`: هزینه‌ها ۰٫۷، درآمدها ۰٫۷ (میانگین ۰٫۳۳).
- **بررسی باقی‌مانده‌های 4e:** «دانلود فایل HTML مستقل نرم‌افزار» در WebView دیده نمی‌شود (`078-hesabno-final-polish.js` سطر ۲۷ دکمه را برمی‌دارد؛
  مرجع «بیشتر» هم ندارد) و Native ندارد ⇒ برابر. «اطلاعات ماژول» در WebView دست‌نیافتنی است (`jq`: `[T,P]=useState(null)` و تنها فراخوان `P(null)` دکمهٔ بستن؛ هیچ لمسی آن را باز نمی‌کند) — برابر، بی کار. پس باقی‌ماندهٔ واقعی فقط «PDF / اشتراک» صورتحساب تمام‌صفحه، تاریخ/تقویم سربرگ
  (116–118) و زنگ اعلان‌ها (000b) است.
- شمارهٔ بعدی B: **B167**.


## نسخهٔ نصبی — سربرگ خانه، مرکز اعلان‌ها و یادآورهای زمان‌بندی‌شده (۲۰۲۶-۱۲-۳۰)
باقی‌مانده‌های لمس‌های خانه (HOME-TAPS-SWEEP) و گام ۷ (زمان‌بندی یادآوری). فقط Native؛ کد WebView دست‌نخورده.

### «PDF / اشتراک» صورتحساب تمام‌صفحه (`8d8b325`، run 52687759243 هر سه job ✅)
`A9` ⇒ `__hesabnoShareOrExportStatement`: فایل `W$` ردیف‌های صفحه به ترتیب صفحه با جمع‌های سطر جمع، رکورد در `hesabno:exported_files` +
Downloads، متن خلاصه در کلیپ‌بورد، بی پیام در صفحه (A9 پیامی نمی‌دهد). `StatementExportRules.items/accountStatementShare`، `HomeStatementExportTest`.

### تقویم سربرگ (116؛ 117/118 در WebView غیرفعال‌اند)
- لمس تاریخ سربرگ («مشاهده تقویم و تاریخ امروز») ⇒ `HomeCalendarModal`: کارت `max-w-xs` با کاشی تقویم، نام روز (`Intl` «پنجشنبه» بی
  نیم‌فاصله)، «روز هفته:»، «ماه و سال:» (نام ماه + سال با رقم فارسی)، «تاریخ میلادی:» (`en-US` کوتاه، «Dec 7, 2026»)، دکمهٔ گرد «×» (116 + 235)؛
  دکمهٔ «بستن» React در WebView با CSS پنهان است و کشیده نمی‌شود؛ لمس پرده کاری نمی‌کند؛ Back می‌بندد. `HomeFormatter.calendar`، `HomeDialogPalette`.

### مرکز اعلان‌ها و یادآوری‌ها (زنگ سربرگ، `i9` + 000b)
- صندوق `hesabno:notification-center:v1` در `stored_values` با همان قالب WebView (`id`، `key`، `nativeId`/`nativeIds`، `title`، `body`،
  `target`، `createdAt`، `read`)؛ `NotificationCenterRepository(Impl)`، `NotificationCenterRules` (`add` با یکتاسازی `key` = عنوان|متن|مقصد|روز UTC،
  `read`، `readNative`، `readAll`)، `NotificationCenterUseCase`. دیدن فهرست چیزی را خوانده نمی‌کند (مثل WebView).
- پنجره (`NotificationCenterPanel`): «هشدارهای سررسید مالی و سیستمی»، «×»، «خواندن همه» (غیرفعال و نیمه‌کدر بی خوانده‌نشده)، «هنوز اعلانی
  دریافت نکرده‌اید.»، ردیف‌ها (خوانده‌نشده با قاب زمردی، زمان `toLocaleString("fa-IR")`)، «متوجه شدم». نقطهٔ زمردی `animate-pulse` روی زنگ با هر
  اعلان خوانده‌نشده. لمس اعلان ⇒ خوانده + مقصد: `checks` ⇒ چک‌ها، `loans` ⇒ وام‌ها، `sms:<id>` ⇒ پیامبانک، بقیه ⇒ خانه (Back به خانه).
- آزمون‌ها: `NotificationCenterRulesTest`، `HomeHeaderScreenshotTest` (عکس‌ها و لمس‌ها).

### یادآورهای زمان‌بندی‌شده (نسخهٔ نصبی؛ برگردان `MainActivity` + 218)
- قاعده‌ها `ReminderRules`/`RemindersUseCase` روی دادهٔ همان لحظهٔ پایگاه (`ReminderSourceRepositoryImpl`: چک‌ها، اقساط، وام‌ها،
  `hesabno:checkAlertDays`/`reminderTime`/`reminder`/`permissions` و متن دلخواه)؛ WebView برنامه را از localStorage در SharedPreferences کپی می‌کرد.
- `nativeapp.ReminderAlarms` + `nativeapp.ReminderReceiver` (فقط `src/nativeApp`؛ گیرنده فقط در manifest نسخهٔ نصبی با BOOT_COMPLETED، TIME_SET،
  TIMEZONE_CHANGED، MY_PACKAGE_REPLACED؛ پیش‌نمایش debug هیچ هشداری نمی‌گذارد): `onResume` ⇒ آخرین ورود + هشدار چهار روزه + هشدار روزانه،
  `onStop` ⇒ هشدار روزانه از دادهٔ تازه؛ `setAndAllowWhileIdle` بی مجوز هشدار دقیق (مثل WebView). کانال «یادآوری‌ها و اعلان‌های مالی» (شناسهٔ
  WebView)؛ اندروید ۱۳+ بی `POST_NOTIFICATIONS` چیزی فرستاده نمی‌شود (درخواست مجوز همان پنجره‌های موجود: «اعلان‌ها»، «مدیریت دسترسی‌ها»، گام
  دسترسی‌های اجرای اول — مثل WebView که هنگام شروع نمی‌پرسد). هر اعلان فرستاده در صندوق ثبت می‌شود؛ لمس اعلان سیستمی (extras
  `NotificationExtras`، `onCreate`/`onNewIntent`) ⇒ `HomeViewModel.openSystemNotification` (`readNative` + مقصد).
- آزمون: `ReminderRulesTest`.

### B167 — رقم فارسی در «تا سررسید: N روز»
- **WebView:** Java (`deliverFinancialReminders`) پیشوند را با `String` لاتین می‌سازد: «تا سررسید: 3 روز • …» کنار تاریخ فارسی متن.
- **چرا باگ:** ارقام یک اعلان دوگانه می‌شوند؛ همهٔ برنامه رقم فارسی دارد.
- **Native:** `ReminderRules.prefix` ⇒ «تا سررسید: ۳ روز • ».

### B168 — خاموش کردن «اعلان‌ها» در «مدیریت دسترسی‌ها» یادآور روزانه و چهار روزه را هم خاموش می‌کند
- **WebView:** `permissions.notifications === false` فقط برنامهٔ مالی (218) را خاموش می‌کند؛ یادآور روزانه و «حساب کتاب رفته مرخصی؟» همچنان
  (با مجوز سیستمی) فرستاده می‌شوند.
- **چرا باگ:** کاربر اعلان‌های برنامه را در خود برنامه خاموش کرده و باز اعلان می‌گیرد.
- **Native:** `ReminderRules.dailyEnabled` و `inactivity(…, allowed)` با `notificationsAllowed` = false هیچ اعلانی نمی‌فرستند.

### B169 — اعلان قسط نام وام را دارد
- **WebView:** `__hesabnoBuildInstallmentNotification` کلیدهای `title`/`lender`/`loanTitle` را می‌خواند که وام/قسط ذخیره‌شده ندارند ⇒ همیشه
  «قسط (وام و اقساط)».
- **چرا باگ:** با چند وام معلوم نیست کدام قسط سررسید است.
- **Native:** پس از همان کلیدها `loan.name`/`inst.loanName`؛ فقط بی نام «وام و اقساط».

### B170 — یادآور روزانه فقط با `hesabno:reminder` = "true"؛ عنوان پیش‌فرض «یادآوری ثبت روزانه»
- **WebView:** Java نسخهٔ جدای `daily_reminder_*` در SharedPreferences دارد که فقط «ذخیره» در تنظیمات یا گام «یادآورها» می‌نویسد؛ روشن/خاموش
  و عنوان پیش‌فرض به مسیر ذخیره بستگی دارد و می‌تواند با `hesabno:reminder` ناهمخوان باشد.
- **چرا باگ:** دو منبع حقیقت؛ کلید روشن/خاموش نمایش‌داده‌شده با رفتار واقعی فرق می‌کند.
- **Native:** تنها منبع `hesabno:reminder === "true"` (و B168)؛ عنوان بی متن دلخواه همیشه «یادآوری ثبت روزانه»، متن «وقتشه حسابامونو صاف کنیم».

### بررسی‌های فقط روی گوشی (Robolectric/CI نمی‌سنجد)
1. نصب نسخهٔ نصبی روی اندروید ۱۳+ (Poco X7 Pro): بی مجوز اعلان هیچ اعلانی نمی‌آید؛ پس از دادن مجوز («مدیریت دسترسی‌ها») اعلان‌ها می‌آیند.
2. یادآور روزانه: روشن کردن یادآور با ساعتی چند دقیقه بعد ⇒ اعلان «یادآوری ثبت روزانه» در همان ساعت (ممکن است در ذخیرهٔ باتری چند دقیقه دیر شود).
3. چک «در جریان» با سررسید امروز/۱/۲/۳ روز بعد و قسط `pending` ⇒ اعلان «یادآوری سررسید چک/قسط» با «امروز • »/«تا سررسید: ۲ روز • » و نام وام
   (B169)؛ همان قلم یک بار در روز.
4. لمس اعلان سیستمی (برنامه بسته و برنامه باز) ⇒ صفحهٔ چک‌ها/وام‌ها/خانه باز و اعلان در زنگ خوانده می‌شود؛ نقطهٔ زنگ با بازگشت به برنامه به‌روز.
5. خاموش کردن «اعلان‌ها» در «مدیریت دسترسی‌ها» ⇒ هیچ یادآوری (B168).
6. راه‌اندازی دوبارهٔ گوشی، تغییر ساعت/منطقهٔ زمانی و نصب نسخهٔ تازه روی قبلی ⇒ هشدار روزانه می‌ماند.
7. چهار روز بی باز کردن برنامه (یا جلو بردن ساعت گوشی) ⇒ «حساب کتاب رفته مرخصی؟😂».

### CI و مقایسهٔ تصویری سربرگ خانه
- `069c9f1` → `29bee3e` → `e8b9fef` (آزمون‌های سربرگ) — **run 52695943547 هر سه job ✅** روی `e8b9fef`.
- **مقایسه (artifact `native-screenshots` run 52695943547، `text-delta.py` با `docs/references/phaseC`، |ΔCy| dp):**

| نما (تیره = روشن) | بیشینه / میانگین | یادداشت |
|---|---|---|
| `home-header-read`، `home-header-unread` | ۰٫۴ / ۰٫۲۹ | ✓ |
| `home-calendar` | ۰٫۷ / ۰٫۳۳ | ✓ |
| `home-notifications-empty` | ۱٫۴ / ۰٫۹۹ | ✓ |
| `home-notifications` (دو اعلان) | ۱۱٫۲ / ۷٫۷۸ | ✖ رانش: هر ردیف اعلان ۱۱۲٫۷ به‌جای ۱۰۱٫۶ (هر سطر ۱۱٫۲۵/۱۵ ⇒ ۱۷٫۶۷ و ۱۰/۱۳٫۳ ⇒ ۱۶)، سربرگ پنجره ۳۶٫۷ به‌جای ۳۴٫۵؛ پنجره وسط‌چین است پس بالا ~۱۱ بالاتر و پایین ~۱۱ پایین‌تر |

- **اصلاح:** `NotificationCenterPanel.Paragraph` جعبهٔ سطر CSS (`webLineBox`) و سربرگ پنجره `LocalWebTextMetrics` = true. انتظار: ردیف = ۲×۱۲٫۲۵ + ۱۵ + ۷٫۵ + ۱۵ + ۷٫۵ + ۱۳٫۳ + ۳٫۷۵ + ۱۵ = ۱۰۱٫۶. **پس از اصلاح (`c87f253`، run 52697951711 هر سه job ✅، artifact همان run):** `home-notifications` ۰٫۵ / ۰٫۲۶ (تیره و روشن)،
  `home-notifications-empty` ۰٫۳ / ۰٫۱۳، `home-calendar` ۰٫۷ / ۰٫۳۳، `home-header-*` ۰٫۴ / ۰٫۲۹ — هر ده عکس ≤ ۰٫۷dp.

## نسخهٔ نصبی — گام ۷: پیامک بانکی گوشی («پیام‌بانک») و ویجت صفحهٔ اصلی گوشی (۲۰۲۶-۱۲-۳۰)
فقط Native؛ کد WebView دست‌نخورده. مرجع رفتار: `MainActivity` (`requestSmsPermission`، `readBankSmsInboxJson`، `queryBankSmsFromDevice`،
`isLikelyBankSms`، `smsReceiver` و کد ۱۰۰۳ `onRequestPermissionsResult`، `showNotificationWithTarget`) و `067-inline.js` (`i$` =
`__hesabnoIngestNativeSmsJson`، `__hesabnoOnNativeSmsFetched`/`Received`، `__hesabnoSyncDeviceBankSms`، `__hesabnoBuildSmsNotification`/
`__hesabnoSendSmsNotification`، `__hesabnoOpenSmsFromNotification`، `__hesabnoOpenAddFromSms`، `__hesabnoRequestDevicePermission("sms")`).
پارسر 005c/`T1` از C-4b (`BankSmsParser`، ۷۷ مورد تفاضلی روی همهٔ نمونه‌های `bank-sms-samples.js`) بی تغییر به کار رفت.

### ویجت صفحهٔ اصلی گوشی (AppWidget)
- **WebView هیچ AppWidget اندرویدی ندارد:** در `main` و `kotlin` نه `AppWidgetProvider`، نه `<appwidget-provider>` در `res/xml`، نه گیرندهٔ
  `APPWIDGET_UPDATE` در manifest (`git ls-tree` هر دو شاخه؛ `git log -G "appwidget-provider|AppWidgetProvider"` روی `main` خالی). «ویجت‌»های
  WebView کارت‌های داخل خانه‌اند که از فاز A/C بومی‌اند (C-8b). پس چیزی برای برگردان نیست و هیچ ویجتی ساخته نشد (ساختن ویجت تازه رفتار
  WebView نیست؛ فقط با تصمیم مالک).

### پیامک گوشی (کد)
- دامنه: `DeviceSms`، `SmsNotice`، `SmsIngest`، `SmsFetch`، `DeviceSmsRepository`، `BankSmsIngestRules` (صافی `isLikelyBankSms`، `i$`،
  «تاریخ دریافت» `toLocaleDateString("fa-IR")`، اعلان، پیام‌ها، یافتن پیامک اعلان و فرم آن)، `DeviceSmsUseCase` (دریافت از گوشی، پاسخ
  پنجرهٔ مجوز، افزودن پس از دادن مجوز، دریافت زنده، ردیف «مرکز اعلان‌ها»، `notificationOpenable`). داده: `DeviceSmsRepositoryImpl`
  (`content://sms/inbox`، ۱۲۰ پیامک بانکی تازه‌تر). ذخیره: همان `bank_sms` (= `hesabno:payambank:inbox`، شناسهٔ `native-sms-<_id>`
  یا `native-sms-<زمان>` برای پیامک زنده) و `hesabno:notification-center:v1`؛ کلید تازه‌ای نیست.
- رابط: `PayambankViewModel.fetchFromPhone`/`smsPermissionResult`/`deviceResult`/`openFromNotification`، `PayambankUiState.smsPermissionRequest`/
  `smsNotices`، `HomeViewModel.smsTargetOpenable`، `PermissionsViewModel`/`OnboardingViewModel.onSmsGranted`. میزبان: `DeviceSmsEffects`
  (پنجرهٔ مجوز READ_SMS + RECEIVE_SMS، اعلان‌ها، تازه شدن صفحه و کارت خانه)، `NotificationTargetEffect` (`sms:<id>` ⇒ فرم سند تازهٔ همان
  پیامک)، `NativeAppActivity` (گیرندهٔ `SMS_RECEIVED` فقط وقتی برنامه باز است و هر دو مجوز داده شده — `onResume`/`onPause` مثل WebView؛
  اعلان سیستمی با `ReminderAlarms.show`). پیش‌نمایش debug اعلان سیستمی نمی‌فرستد و گیرندهٔ زنده ندارد (مثل یادآورها).
- رفتار برابر WebView: «دریافت از گوشی» بی مجوز ⇒ پنجره + «لطفاً مجوز دسترسی به پیامک را در پنجره اندروید تأیید کنید.»؛ پس از پاسخ
  `{sms, smsGranted}` و «N پیامک بانکی جدید از گوشی دریافت شد ✓» / «پیامک بانکی جدیدی در صندوق گوشی یافت نشد.» (یا پیام‌های Java یکی/هیچ
  مجوز)؛ با مجوز: «… دریافت شد ✓» / «همه پیامک‌های بانکی گوشی قبلاً دریافت شده‌اند ✓» / «پیامک بانکی جدیدی در گوشی یافت نشد.». پیامک
  بی‌مبلغ یا تکراری (هم‌شناسه/هم‌متن) کنار می‌رود؛ پیامک‌های تازه به ابتدای صندوق؛ نخستین پنج پیامک تازه اعلان «پیامکش اومد؛ ثبتش
  نمیکنی؟» با نام بانک (خالی ⇒ «بانک شتاب») و مقصد `sms:<id>` می‌گیرند، هر شناسه یک بار در هر اجرای برنامه. دادن مجوز «پیامک‌ها» در
  «مدیریت دسترسی‌ها»، «اعطای همه» یا گام دسترسی‌های اجرای اول صندوق گوشی را بی پیام می‌افزاید. کارت پیامبانک خانه از همان `bank_sms`
  شمرده می‌شود (۵ب-۲الف) و پس از افزودن تازه می‌شود.
- **اصلاح هم‌ترازی (نه باگ WebView):** لمس اعلان `sms:<id>` (زنگ یا اعلان سیستمی) در Native پیش‌تر صفحهٔ پیامبانک را باز می‌کرد؛ WebView
  (`__hesabnoOpenSmsFromNotification` ⇒ `__hesabnoOpenAddFromSms`) فرم سند تازهٔ همان پیامک را باز می‌کند (نوع واریز/برداشت، مبلغ، ردیف دوم
  حساب منطبق) و پیامک با ثبت موفق «ثبت شده» می‌شود. اکنون همان؛ پیامک نبود ⇒ هیچ و اعلان خوانده نمی‌شود (`navigate && read`).

### B171 — «پیامک‌ها»ی خاموش در «مدیریت دسترسی‌ها» خواندن پیامک را متوقف می‌کند
- **WebView:** خواندن صندوق («دریافت از گوشی»، پس از پنجرهٔ مجوز) و گیرندهٔ زنده فقط مجوز اندروید را می‌سنجند؛ `saved.sms === false` یا
  `hesabno:sms === "false"` (کلید «پیامک‌ها» خاموش) نادیده است.
- **چرا باگ:** کاربر دسترسی را در خود برنامه خاموش کرده و برنامه باز هم پیامک‌هایش را می‌خواند و می‌افزاید.
- **Native:** با دسترسی خاموش هیچ خواندن/افزودنی نیست؛ «دریافت از گوشی» با مجوز اندروید داده‌شده پیام «دسترسی «پیامک‌ها (پیامبانک
  بانکی)» در «مدیریت دسترسی‌ها» خاموش است.» می‌دهد (متن تازه؛ WebView پیامی نداشت). بی مجوز اندروید همان پنجره و پس از پذیرش
  `{sms: true}` مثل WebView. پاسخی با یک مجوز از دو (`{sms: false}`) خودش دسترسی را «خاموش» نمی‌کند: B171 تنظیم پیش از همان پنجره را
  می‌سنجد و با READ_SMS صندوق مثل Java کد ۱۰۰۳ خوانده می‌شود (`DeviceSmsUseCaseTest.permissionResultTextsForPartialAndDenied`، اصلاح `9104ec2`).

### B172 — «دریافت از گوشی» هر دو مجوز پیامک را در یک پنجره می‌خواهد
- **WebView:** `readBankSmsInboxJson` فقط `READ_SMS` را می‌خواهد؛ پاسخ ۱۰۰۳ سپس «برای فعال‌شدن کامل دریافت پیامک بانکی، هر دو مجوز پیامک
  لازم است» می‌گوید، `{sms: false}` می‌نویسد و گیرندهٔ زنده ثبت نمی‌شود.
- **چرا باگ:** پنجره‌ای که خود برنامه باز کرده همیشه به پیام «هر دو مجوز لازم است» و دسترسی خاموش می‌رسد.
- **Native:** `READ_SMS` + `RECEIVE_SMS` در یک پنجره (مثل `requestSmsPermission` و «مدیریت دسترسی‌ها»).

### B173 — «اعلان‌ها»ی خاموش در «مدیریت دسترسی‌ها» اعلان پیامک تازه را هم خاموش می‌کند
- **WebView:** `__hesabnoSendSmsNotification` `saved.notifications` را نمی‌سنجد (ردیف «مرکز اعلان‌ها» + اعلان سیستمی همیشه).
- **چرا باگ:** همان B168 یادآورها: کاربر اعلان‌های برنامه را خاموش کرده و باز اعلان می‌گیرد.
- **Native:** پیامک افزوده می‌شود ولی نه اعلان سیستمی نه ردیف صندوق.

### B174 — فرم سند از اعلان پیامک بی حساب منطبق یکتا ردیف دوم را خالی می‌گذارد
- **WebView:** `__hesabnoOpenAddFromSms` بی حساب منطبق (`_0`) نام بانک پیامک را در `from` می‌گذارد (مثلاً «بلوبانک» یا «بانک صادرات» با
  دو حساب) که سرفصل نیست.
- **چرا باگ:** ردیف دوم فرم نامی دارد که هیچ حسابی نیست و سند با آن به سرفصل وصل نمی‌شود (B155).
- **Native:** حساب منطبق با قاعدهٔ مالک (۱۰)، وگرنه خالی تا کاربر انتخاب کند (`BankSmsIngestRules.notificationForm`).

### تفاوت‌های عمدی ثبت‌شده
- WebView وقتی اعلان پیامک بی `POST_NOTIFICATIONS` است پنجرهٔ مجوز اعلان را همان لحظه باز می‌کند (`showNotificationWithTarget` ⇒ کد ۱۰۰۴)؛
  Native مثل یادآورها پنجره‌ای وسط کار باز نمی‌کند (ردیف «مرکز اعلان‌ها» ثبت می‌شود؛ مجوز از «اعلان‌ها»، «مدیریت دسترسی‌ها» یا اجرای اول).
- پیام کوتاه اندروید Java («مجوز دسترسی به پیامک‌های بانکی فعال شد») کنار پیام صفحه تکرار نمی‌شود؛ پیام صفحه یا پیام «مدیریت دسترسی‌ها» می‌ماند.
- پیامک‌هایی که وقتی برنامه بسته است می‌رسند مثل WebView خودکار افزوده نمی‌شوند (گیرنده فقط در `onResume`…`onPause`)؛ با «دریافت از گوشی».

### آزمون‌ها
- `BankSmsIngestRulesTest` (تفاضلی در برابر کد واقعی WebView: مولد `tools/js/native-device-sms-fixtures.cjs`، fixture
  `app/src/test/resources/payambank/js-device-sms-fixtures.json`، تازگی `tests/native-device-sms-fixtures.test.cjs`؛ ۸ سناریوی `i$`، اعلان‌ها،
  پیام‌ها، پیامک زنده، `toLocaleDateString("fa-IR")`، باز کردن از اعلان با B174)، `DeviceSmsUseCaseTest` (B171/B172/B173، پنجرهٔ مجوز،
  تکرار جلسه). هیچ آزمونی حذف یا سست نشد.

### بررسی‌های فقط روی گوشی (Robolectric/CI نمی‌سنجد)
1. «پیامبانک» ⇒ «دریافت از گوشی» بی مجوز ⇒ پنجرهٔ اندروید با **هر دو** مجوز پیامک (B172)؛ پذیرش ⇒ پیامک‌های بانکی صندوق گوشی با تاریخ
   شمسی دریافت در صندوق و پیام «N پیامک بانکی جدید …»؛ زدن دوباره ⇒ «همه پیامک‌های بانکی گوشی قبلاً دریافت شده‌اند ✓».
2. رد پنجره ⇒ «برای خواندن خودکار پیامک‌های بانکی، مجوز پیامک لازم است»؛ فقط یکی ⇒ پیام «هر دو مجوز».
3. برنامه باز روی هر صفحه + رسیدن پیامک بانکی واقعی (یا آزمایشی) ⇒ پیامک در صندوق، کارت پیامبانک خانه یکی بیشتر، اعلان «پیامکش اومد؛
   ثبتش نمیکنی؟» با نام بانک و نقطهٔ زنگ؛ لمس اعلان (سیستمی یا زنگ) ⇒ فرم سند تازه با مبلغ و حساب؛ ثبت ⇒ پیامک «ثبت شده».
4. پیامک غیربانکی (کد تأیید، تبلیغ بی رقم) ⇒ هیچ.
5. خاموش کردن «پیامک‌ها» در «مدیریت دسترسی‌ها» ⇒ «دریافت از گوشی» پیام B171 و پیامک زنده افزوده نمی‌شود؛ روشن کردن دوباره ⇒ صندوق گوشی
   بی پیام افزوده می‌شود.
6. خاموش کردن «اعلان‌ها» در «مدیریت دسترسی‌ها» ⇒ پیامک افزوده ولی بی اعلان (B173).
7. اندروید ۱۴/۱۵ (Poco X7 Pro، HyperOS): گیرندهٔ `RECEIVER_EXPORTED` پیامک را می‌گیرد؛ MIUI/HyperOS گاهی «پیامک‌های اعلان/خدماتی» را
   مجوز جدا می‌دهد — اگر پیامک بانک خوانده نشد، مجوز «Service SMS» در تنظیمات برنامه.

شمارهٔ بعدی اشکال WebView: **B175**.

## فاز D — مهاجرت نهایی و حذف WebView از اپ (اجازهٔ صریح مالک ۲۰۲۶-۱۲-۳۰ ساعت ۰۵:۵۵)
برنامهٔ برش‌ها در `GUIDE.md` §۷ «فاز D — برنامهٔ برش‌ها». قواعد: `kotlin` همیشه سبز (برش پرریسک اول روی `ci/...`)، هیچ آزمونی حذف/Skip/سست
نمی‌شود جز آزمون‌هایی که فقط لایهٔ WebView حذف‌شده را می‌آزمایند (فهرست پایین با دلیل)، ظاهر بی تغییر، `hesabno:currency` هرگز
خوانده/نوشته/حذف نمی‌شود، بازیابی پشتیبان JSON WebView عیناً می‌ماند.

### بررسی اولیه: نسخهٔ نصبی کجا هنوز kv نگه می‌دارد؟
- **`kv_store`/localStorage WebView:** هیچ. همهٔ دادهٔ برنامه (حتی کلیدهای localStorage مثل `hesabno:theme`) از فاز C در جدول‌های Room
  `maymoney.db` است (`stored_values` برای کلیدهای ساده). `hesabno_native_store.db` فقط در منوی آزمایشی پیش‌نمایش debug (مهاجرت پیش‌نمایش)
  و فقط-خواندنی باز می‌شود؛ نسخهٔ نصبی هرگز آن را باز نمی‌کند (آزمون `native-app-variant`).
- **SharedPreferences (kv بیرون از Room):** دو فایل — `hesabno_cloud_prefs` (اتصال فایل گوگل درایو: `cloud_drive_uri`، `cloud_drive_name`،
  `cloud_drive_last_sync`؛ `DriveFiles` و وضعیت صفحهٔ پشتیبان) و `maymoney_native_reminders` (`last_app_open_ts`، `delivered_day`،
  `delivered_ids`؛ `ReminderAlarms`). هر دو به D-1 منتقل شدند.

### D-1 — تنظیم‌های دستگاه در Room (شِمای ۴)
- جدول `device_preferences` (`prefKey` کلید، `prefValue`، `extraJson`)؛ `MIGRATION_3_4` فقط `CREATE TABLE` همان متن Room (`SCHEMA_3_4` =
  `createSql` شِمای `4.json`)؛ هیچ جدول/ستون/سطر موجودی دست نمی‌خورد. جدول‌های دیگر `4.json` عیناً همان `3.json`اند (آزمون).
- `DevicePreferenceRepository` (دامنه) / `DevicePreferenceRepositoryImpl` (همهٔ جدول یک‌بار در حافظه؛ هر نوشتن هم‌زمان روی IO در Room و
  سپس حافظه، مثل `commit()` پیشین). `AppContainer.devicePreferences` در نخستین دسترسی هر دو فایل SharedPreferences را یک‌بار می‌آورد:
  فقط کلیدهایی که Room ندارد (`INSERT … OR IGNORE`؛ مقدار Room تازه‌تر است)، عدد/بولی ⇒ متن، مجموعه ⇒ سطرهای مرتب؛ فایل فقط پس از
  نوشتن موفق پاک می‌شود (شکست ⇒ اجرای بعد دوباره). گیرندهٔ یادآورها (`ReminderAlarms.container`) از همان ظرف می‌خواند، پس حتی
  `MY_PACKAGE_REPLACED` پیش از نخستین باز شدن هم دادهٔ منتقل‌شده را می‌بیند.
- **بیرون از پشتیبان مثل پیش:** `stored_values` (که پشتیبان JSON از آن ساخته می‌شود) دست نمی‌خورد؛ بازیابی/ریست به `device_preferences`
  دست نمی‌زند (مثل SharedPreferences پیشین که WebView هم بیرون از localStorage نگه می‌داشت). قاعدهٔ پشتیبان خودکار اندروید هم‌چنان
  `maymoney.db` را دارد.
- آزمون‌ها: `DevicePreferenceRepositoryImplTest` (JVM)، `DevicePreferencesMigrationTest` (Robolectric/SQLite واقعی: پایگاه نسخهٔ ۳ از
  `3.json` ⇒ ۴ با اعتبارسنجی Room و بی از دست رفتن سطر؛ انتقال SharedPreferences و برتری Room)، `tests/native-phase-d.test.cjs`؛
  آزمون‌های JDBC جدول‌ها را از آخرین شِما (`4.json`) می‌سازند. مهاجرت‌های ۱ ⇒ ۲ و ۲ ⇒ ۳ موجود اکنون تا ۴ می‌روند و با شِمای ۴ سنجیده می‌شوند.

### D-2 — لوگوی بانک‌ها از فایل بومی
- `BankLogoRepositoryImpl.ASSET_PATH` = `native/bank-logos.json` (پیش‌تر اسکریپت WebView `src/scripts/066-inline.js`). فایل = همان شیء
  `__HESABNO_OFFICIAL_BANK_LOGOS` (۴۶ لوگو، همان کلیدها به همان ترتیب و همان data URLها) با `tools/js/native-bank-logos.cjs`؛ آزمون تازگی
  Node و `BankLogoRepositoryImplTest.nativeAssetEqualsTheWebViewLogoScript`. ظاهر بی تغییر (همان بایت‌های تصویر).

### D-3 — WebView بیرون از اپ
- **جابه‌جایی (بی تغییر محتوا، `git mv`):** `app/src/main/assets/{index.html, manifest.webmanifest, src/, assets/}` ⇒ `webview-reference/assets/`،
  `app/src/main/java/com/maymoney/app/MainActivity.java` ⇒ `webview-reference/MainActivity.java`. این پوشه بیرون از ماژول `app` است، پس در
  هیچ APK بسته نمی‌شود؛ آزمون‌های Node، مولدهای fixture تفاضلی (`tools/js/*`)، ابزار bench/css و عکس‌های مرجع (`tools/reference-capture`) از
  آن می‌خوانند. همهٔ مسیرها در `tests/`، `tools/`، `app/src/test/` (cwd آزمون Gradle = `app/` ⇒ `../webview-reference/…`) و اسناد عوض شدند
  (فقط مسیر؛ مسیرهای تاریخی ممیزی هم برای یکدستی به نشانی تازه اشاره می‌کنند). در `app/src/main/assets` فقط `native/` می‌ماند.
- **manifest:** `MainActivity` و دو گیرندهٔ آن (`DailyReminderReceiver`، `InactivityReminderReceiver`) از manifest اصلی حذف شدند؛ manifest
  `nativeApp` دیگر `tools:node="remove"` ندارد. مجوزها و `<queries>` درایو دست نخوردند (میزبان بومی همان پنجره‌ها را به کار می‌برد).
- **build:** وابستگی `androidx.webkit:webkit` حذف شد. **debug** = نسخهٔ توسعهٔ بومی (شناسهٔ `.native`، launcher «پیش‌نمایش Native» با منوی
  آزمایشی و پایگاه پیش‌نمایش؛ آزمون‌های واحد CI روی همین variant)؛ منوی «مهاجرت از WebView» پیش‌نمایش (`hesabno_native_store.db` فقط-خواندنی)
  می‌ماند ولی در debug دیگر کسی آن فایل را نمی‌سازد. **release** که launcher WebView داشت اکنون همان منبع، manifest و assets نسخهٔ نصبی را
  می‌گیرد (`sourceSets.release`). **nativeApp** بی تغییر (launcher `NativeAppActivity`، `com.maymoney.app`، `maymoney.db`).
- **JS و آزمون‌های تفاضلی:** دامنهٔ JS (`webview-reference/assets/src/domain`، `067-inline.js` و …) و همهٔ fixtureهای تفاضلی سر جایشان در CI اجرا
  می‌شوند؛ هیچ fixture یا آزمون هم‌ارزی حسابداری کنار نرفت.
- **CI (نام jobها بی تغییر):** گام «Verify APK contains the updated app assets» ⇒ «Verify the debug APK carries no WebView runtime» (نه
  `assets/index.html`/`manifest.webmanifest`/`src/`/`assets/`، نه `Lcom/maymoney/app/MainActivity;` و `Landroidx/webkit/` در dex، manifest بی
  `MainActivity`، launcher = `NativeMigrationPreviewActivity`، `assets/native/bank-logos.json` با لوگوی «ملت»). همان بررسی‌ها در job «Build native
  app APK». ۷۷ جفت (فایل، متن) گام قدیمی عیناً در `tests/webview-reference-assets.test.cjs` روی مرجع.

### آزمون‌های تغییریافته در فاز D (هیچ آزمونی حذف یا Skip نشد)
| آزمون | تغییر | دلیل |
|---|---|---|
| گام CI «Verify APK contains the updated app assets» | ۷۷ بررسی ⇒ `tests/webview-reference-assets.test.cjs` (همان جفت‌ها، روی مرجع)؛ گام ⇒ «بی WebView در APK» | assets WebView دیگر در APK نیست (لایهٔ حذف‌شده)؛ محتوای مرجعی که آزمون‌های هم‌ارزی رویش اجرا می‌شوند همچنان پاسبانی می‌شود |
| `native-migration-scaffold` «the existing WebView launcher is preserved…» | ⇒ «the WebView launcher is gone from the app…»: manifest اصلی بی activity/receiver/LAUNCHER و بی `MainActivity.java` در app؛ بقیهٔ بندها (پیش‌نمایش فقط debug) بی تغییر | فقط وجود launcher WebView را می‌آزمود (لایهٔ حذف‌شده) |
| `native-app-variant` «nativeApp manifest … WebView stays but is not the launcher» | بندهای `tools:node="remove"` ⇒ نبودِ `MainActivity` در هر دو manifest و در app، وجودش در `webview-reference/` | همان |
| `release-audit-native` «privileged WebView trusts only…» | بند manifest گیرندهٔ `InactivityReminderReceiver` ⇒ کلاس در مرجع هست و manifest اپ آن را ندارد؛ بندهای کد Java بی تغییر روی مرجع | گیرندهٔ WebView از اپ حذف شد |
| `onboarding-compact` «daily reminders schedule natively…» | بند manifest `DailyReminderReceiver` WebView ⇒ نبودِ آن در manifest اصلی و گیرندهٔ بومی `nativeapp.ReminderReceiver` با همان چهار فیلتر (BOOT/TIME_SET/TIMEZONE/PACKAGE_REPLACED) در manifest نسخهٔ نصبی؛ بندهای کد Java روی مرجع بی تغییر | گیرندهٔ WebView از اپ حذف شد؛ همتای بومی پاسبانی می‌شود |
| `native-room-data-layer` (۴ آزمون) | خواندن `MainActivity.java` از `webview-reference/` + بند تازهٔ «در app نیست» | فقط مسیر |
| `native-backup-slice` «host wires every backup button…» | `"hesabno_cloud_prefs"` در میزبان ⇒ `DevicePreferenceKey.CLOUD_DRIVE_URI` و همان سه نام کلید `MainActivity` در `DevicePreferenceKey`؛ آرگومان تازهٔ `OnboardingRestoreEffects` | D-1: جای ذخیرهٔ اتصال درایو (همان کلیدها) |
| آزمون‌های JDBC (`JdbcLedgerDao`، `JdbcTransactionDao`، `LoanWriteRepositoryImplTest`، `RecurringWriteRepositoryImplTest`، `ProjectFamilySqlTest`) | `3.json` ⇒ `4.json` | قاعدهٔ «جدول‌ها از آخرین شِما» (جدول‌های مشترک عیناً یکی‌اند؛ آزمون) |
| بقیهٔ آزمون‌های Node/JVM که فایل مرجع می‌خوانند | فقط مسیر `app/src/main/assets` ⇒ `webview-reference/assets` و `MainActivity.java` ⇒ `webview-reference/` | جابه‌جایی |

### D-4 — پایان فاز D (۲۰۲۶-۱۲-۳۰)
- **CI:** D-1 + D-2: `6e1a263` (run 52716597636 روی `ci/phase-d1` قرمز در «Accounting»: آزمون `native-backup-slice` هنوز کلید SharedPreferences
  را می‌جست) ⇒ اصلاح آزمون `64d6db3` (بی سست‌کردن؛ همان کلیدها در `device_preferences`)، run 52718676500 هر سه job سبز. D-3: `93a2460` (run
  52720897040 لغو شد) + اصلاح آزمون `35ae015` (`onboarding-compact` گیرندهٔ بومی را می‌پاید)، پیش‌بررسی `ci/phase-d3` run 52721569545 سبز، سپس
  fast-forward `kotlin` ⇒ `35ae015` run 52723343943 هر سه job سبز؛ شاخهٔ `ci/phase-d3` پاک شد.
- **build `release`:** `assembleRelease` محلی روی `35ae015` (`--max-workers=1`) موفق: `com.maymoney.app`، launcher
  `com.maymoney.app.nativeapp.NativeAppActivity`، «My Money»، غیر debuggable، بی `assets/index.html`/`src/`/`assets/` WebView، بی
  `MainActivity`/`androidx.webkit` در dex و manifest، با `assets/native/bank-logos.json`. بی `keystore.properties` ⇒ unsigned. APK به کسی داده
  نشد و پاک شد. به CI اضافه نشد (کامپایل کامل variant سوم)؛ job «Build native app APK» همان منبع/manifest را با lintVital می‌سازد.
- **CI خود D-4:** `6017ebf` (GUIDE §۵) + `6d0a30c` (این بخش) run 52725109460 هر سه job سبز (دو شکست گذرای «Build debug APK»: resolve افزونهٔ KSP و 429 Maven Central برای jar Robolectric؛ هر بار فقط اجرای دوبارهٔ job، بی تغییر کد).
- **آزمون‌ها:** هیچ آزمونی حذف، Skip یا سست نشد؛ فهرست آزمون‌های تغییریافته با دلیل در جدول بالا کامل است.
- **تصمیم مالک — بی ارتقای درجای WebView ⇒ Native:** ردیف «معوق» GUIDE §۷ بسته شد. هیچ مسیری `kv_store`/localStorage یک نصب WebView را در
  `maymoney.db` نمی‌خواند (و `hesabno:currency` هیچ گوشی‌ای خوانده نمی‌شود). برنامهٔ مالک: تنها کاربر WebView پشتیبان JSON می‌گیرد، WebView را
  حذف می‌کند، نسخهٔ بومی را نصب و پشتیبان را بازیابی می‌کند. **مسیر پشتیبانی‌شده = بازیابی پشتیبان JSON** (قالب WebView؛ B148: ارز نوشته
  نمی‌شود، مبلغ تبدیل نمی‌شود؛ شناسه‌های پیوند B155/B156 از نام‌ها ساخته می‌شوند). منوی «مهاجرت از WebView» پیش‌نمایش debug فقط ابزار توسعه است.
- **باقی‌مانده:** آزمودن پشتیبان واقعی کاربر دوم (پیش از آن فیلد `currency` پاکت بررسی شود؛ «toman» ⇒ پرسش از مالک) و بررسی‌های گوشی.

## نسخهٔ نصبی — پیامک بانکی با برنامهٔ بسته (B175–B180؛ تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۱۲:۳۶–۱۲:۴۳) ✅ `9f7f90d`

**رفتار تازه، بیرون از هم‌ارزی WebView.** WebView پیامکِ رسیده وقتی برنامه بسته است را هرگز نمی‌گرفت (گیرندهٔ `smsReceiver` در `MainActivity`
فقط بین `onResume`/`onPause` ثبت بود؛ پیامک‌های دیگر فقط با «دریافت از گوشی»). مالک این قابلیت را برای `nativeApp` (و `release` که همان
manifest را دارد) خواست؛ پیش‌نمایش debug گیرنده ندارد. مرجع WebView ندارد؛ آزمون تفاضلی گام ۷ (`BankSmsIngestRulesTest`، `DeviceSmsUseCaseTest`،
`native-device-sms-fixtures`) دست نخورد و همچنان رفتار WebView «دریافت از گوشی» را می‌پاید.

| B | WebView | چرا عوض شد | Native |
|---|---|---|---|
| **B175** | پیامک با برنامهٔ بسته گرفته نمی‌شد؛ گیرندهٔ زنده فقط با برنامهٔ باز | درخواست مالک | گیرندهٔ manifest `nativeapp.BankSmsReceiver` (`SMS_RECEIVED`، `android:permission="android.permission.BROADCAST_SMS"`، `goAsync` + سقف ۸ ثانیه روی IO) ⇒ `SmsCaptureUseCase.receive`: همان پردازشگر (`BankSmsParser.analyze` با الگوهای سفارشی)، همان `i$` (بی‌مبلغ کنار، تکراری هم‌شناسه/هم‌متن کنار، شناسهٔ `native-sms-<زمان>`، «تاریخ دریافت» شمسی). گیرندهٔ زندهٔ گام ۷ در `NativeAppActivity` برداشته شد (گیرندهٔ manifest با برنامهٔ باز هم اجرا می‌شود؛ دو گیرنده = دو پردازش). خواندن-و-نوشتن صندوق `bank_sms` از همه‌جا زیر قفل سراسری `BankSmsInboxLock` (پیش‌تر بی قفل؛ گیرنده و «دریافت از گوشی» هم‌زمان می‌توانستند یکدیگر را بازنویسند). نتیجه برای Activity باز با `SmsCaptureEvents` ⇒ همان `deviceSmsResults` (پیام‌بانک و خانه تازه؛ اعلان دوباره فرستاده نمی‌شود). دسترسی «پیامک‌ها» خاموش ⇒ هیچ (B171)؛ «اعلان‌ها» خاموش ⇒ ذخیره بی اعلان و بی ردیف «مرکز اعلان‌ها» (B173)؛ اندروید ۱۳+ بی `POST_NOTIFICATIONS` ⇒ ذخیره بی اعلان سیستمی. |
| **B176** | هر پیامکی که `isLikelyBankSms` و پردازشگر می‌پذیرفت | درخواست مالک: فقط بانک‌های تعریف‌شده | فقط وقتی کاربر برای بانک پیامک حساب بانکی فعال (گروه `bank`، `active != false`) دارد (`SmsCaptureRules.definedAccounts`؛ کلید بانک `bankKey` = نام کوتاه `BankCatalog.find` تا «بانک ملی ایران» پیامک با «ملی» حساب یکی شود؛ «سایر بانک‌ها»/«شتاب» هیچ). پیامک بانک‌های دیگر، فرستنده‌های شخصی و رمز یکبارمصرف بی‌صدا کنار می‌روند (نه صندوق، نه اعلان). |
| **B177** | — | درخواست مالک | حساب پیامک (`resolveAccount`): حسابِ به خاطر سپردهٔ «بانک + چهار رقم آخر کارت/حساب پیامک» ⇒ حساب همان بانک که کارت/شماره‌حسابش به همان چهار رقم ختم می‌شود (یکتا) ⇒ حسابِ به خاطر سپردهٔ بانک ⇒ تنها حساب آن بانک ⇒ هیچ (ردیف دوم خالی، کاربر انتخاب می‌کند). پس از ثبت موفق سند از پیامک (فرم اعلان یا «ثبت تراکنش» پیام‌بانک)، حساب بانکی ردیف دوم (`AddTransactionViewModel.walletAccount()`) برای بانک (و چهار رقم آخر، اگر پیامک دارد) با **شناسهٔ حساب** (`id:<id>`، قاعدهٔ B155؛ بی شناسه `name:`) به خاطر سپرده می‌شود؛ حساب غیربانکی/ساختگی نه. جا: جدول موجود `device_preferences` (کلیدهای `sms_capture_account:bank:<کلید>[#<چهار رقم>]`؛ **بی جدول و بی migration تازه**، بیرون از پشتیبان JSON مثل بقیهٔ `device_preferences`). |
| **B178** | اعلان «پیامکش اومد؛ ثبتش نمیکنی؟» با متن نام بانک؛ فرم سند با نوع، مبلغ و حساب منطبق یکتا (B174)، بی تاریخ/ساعت/شرح پیامک | درخواست مالک | اعلان هر پیامک تازه: عنوان «بانک — برداشت/واریز مبلغ ریال» (`SmsCaptureRules.noticeTitle`، رقم فارسی و «,» = `Numbers.formatMoney(…, "standard")`، B154)، متن «حساب: …» یا «برای ثبت سند لمس کنید؛ حساب را یک بار انتخاب کنید.»؛ کانال تازهٔ «پیامک‌های بانکی» (HIGH)؛ کنش‌های «ثبت» (همان لمس) و «بعداً» (`SmsNotificationActionReceiver`، فقط بستن اعلان؛ پیامک در پیام‌بانک و ردیف «مرکز اعلان‌ها» می‌ماند). لمس/«ثبت» ⇒ `sms:<id>` ⇒ `SmsCaptureUseCase.form`: فرم سند پیش‌پر با حساب (B177)، مبلغ، نوع، **تاریخ پیامک** (دیرتر از حد تاریخ سند ⇒ همان حد)، **ساعت پیامک** (`TransactionTemplate.time` ⇒ `TransactionDraft.time` ⇒ `time` سند؛ فقط پیامک رسیدهٔ زنده/بسته که شناسه‌اش زمان دارد) و **شرح پیامک** («بلوبانک - برداشت»)؛ سرفصل را کاربر انتخاب می‌کند؛ ثبت ⇒ «ثبت شده» (همان B86). ردیف‌های `sms:` «مرکز اعلان‌ها» هم همین فرم پیش‌پر را باز می‌کنند. کنش «ثبت» اعلان را خودکار نمی‌بندد، پس میزبان با خواندن Intent اعلان همان شناسه را می‌بندد. |
| **B179** | پیامک نامفهوم بی‌صدا کنار می‌رفت | درخواست مالک | پیامک بانک حساب‌دار که پردازشگر مبلغ/نوعش را نمی‌خواند (و رمز یکبارمصرف یا بی رقم نیست) ⇒ نگه‌داری در `device_preferences` (`sms_capture_suspicious`، حداکثر ۵) و اعلان کم‌صدا (کانال «پیامک‌های بانکی نامفهوم»، LOW، بی ردیف «مرکز اعلان‌ها»): «پیامک بانک خوانده نشد». لمس ⇒ `sms-sample:<id>` ⇒ صفحهٔ تازهٔ «آموزش پیامک بانک» (`SmsSampleScreen`): متن پیامک، انتخاب مبلغ از عددهای متن (نه تاریخ/ساعت)، نوع (برداشت/واریز)، بانک و شمارهٔ فرستنده. «ذخیره» ⇒ همان کتابخانهٔ الگوی سفارشی پیام‌بانک (`SmsPattern` در `hesabno:payambank:custom_patterns`، اول فهرست مثل فرم «الگوهای پیامک»؛ پیشوند مبلغ = واژهٔ پیش از عدد، نوع خودکار با واژه‌های پیش‌فرض و در صورت نیاز یک واژهٔ خود نمونه)؛ الگو فقط وقتی ذخیره می‌شود که `parseCustom` همان مبلغ/نوع را بخواند، وگرنه پیام «… از «الگوهای پیامک» در پیام‌بانک الگو بسازید». سپس نمونه به پیام‌بانک افزوده می‌شود. شمارهٔ فرستنده (`sms_capture_senders`، فرستنده ⇒ شناسهٔ بانک کتابخانه) به `identify` افزوده می‌شود (`SmsBankCatalog.withSenders`). |
| **B180** | — | درخواست مالک (Poco X7 Pro، HyperOS) | راهنمای کوتاه زیر کارت «پیامک‌ها» در «مدیریت دسترسی‌ها» فقط روی گوشی شیائومی/ردمی/پوکو (`Build.MANUFACTURER`/`BRAND`): «شروع خودکار»، «پیامک سرویس» و «صرفه‌جویی باتری: بدون محدودیت»؛ دکمهٔ «تنظیمات برنامه» (صفحهٔ «اطلاعات برنامه» اندروید) و «شمارهٔ فرستندهٔ بانک» (همان صفحهٔ B179 بی نمونه). روی گوشی‌های دیگر صفحه عیناً مثل پیش است (عکس‌های مرجع بی تغییر). |

**پرونده‌ها:** دامنه `domain/usecase/payambank/SmsCaptureRules.kt`، `SmsCaptureUseCase.kt`، `BankSmsInboxLock.kt`؛ `domain/repository/SmsCaptureRepository.kt`؛
مدل‌ها `SuspiciousSms`، `SmsAmountChoice`، `SmsSampleBank`، `SmsSampleSource`، `SmsTeachResult`؛ فیلدهای پیش‌فرض‌دار تازه در `BankSmsBankAccount`
(شناسه، فعال، کارت/حساب)، `SmsNotice` (`quiet`، `capture`)، `TransactionTemplate` (`date`، `time`)، `TransactionDraft` (`time`)؛ پارامتر پیش‌فرض‌دار
`banks` در `BankSmsParser.analyze/parse` (پیش‌فرض همان کتابخانه) و هم‌نام شش‌پارامتری `BankSmsIngestRules.ingest(…, banks, newId)` (نسخهٔ پیشین بی تغییر به آن می‌سپارد) و `BankSmsParser.isOtp`.
داده `data/repository/SmsCaptureRepositoryImpl.kt` (روی `DevicePreferenceRepository`). رابط `ui/feature/permissions/SmsSample*`، `SmsGuideText`،
راهنمای `PermissionsScreen` (پارامترهای پیش‌فرض `smsGuide=false`). میزبان `nativeapp/BankSmsReceiver`، `SmsCaptureNotifier`، `SmsCaptureEvents`،
`SmsNotificationActionReceiver`، manifest نسخهٔ نصبی؛ `nativepreview/SmsSampleHost`، `NotificationTargetEffect` (`sms-sample:`)، صفحهٔ ۱۹.

**آزمون‌ها (تازه؛ هیچ آزمونی حذف، Skip یا سست نشد):** `SmsCaptureRulesTest` (۱۰: کلید بانک/صافی B176، ترتیب حساب و حافظه B177، چهار رقم، قالب اعلان
برابر `Numbers.formatMoney`، فرم پیش‌پر، تشخیص نامفهوم، عددهای متن، آموزش نمونه و خواندن قالب قدیم پس از آن، فرستندهٔ کاربر)، `SmsCaptureUseCaseTest`
(۷: ذخیره/اعلان/تکراری، بانک بی‌حساب و رمز، کلیدهای دسترسی، حافظهٔ حساب پس از ثبت، نامفهوم ⇒ آموزش ⇒ پذیرش بعدی، شمارهٔ فرستنده، کنار گذاشتن)،
`SmsCaptureRepositoryImplTest` (۲)، `SmsSampleViewModelTest` (۲)، `SmsPrefillViewModelTest` (۲: تاریخ/ساعت پیامک در سند، تاریخ آینده ⇒ حد، فرم عادی
ساعت ثبت)، عکس‌ها `SmsSampleScreenScreenshotTest` (`sms-sample-dark/light`، `sms-sample-sender-dark`، `permissions-sms-guide-dark`). ۱۷ آزمون دامنه
پیش از push با kotlinc + JUnit محلی سبز شدند؛ معیار نهایی CI است.
**CI:** ✅ `9f7f90d` — run 52741038725 (`ci/sms-closed-app`) و run 52743243273 (`kotlin`) هر سه job سبز. اجرای نخست (run 52739172508، `83e11a7`) در `SmsPrefillViewModelTest` دو شکست داشت: داده‌ی خود آزمون
سرگروه «خوراک» را (که زیرسرفصل «نان» دارد و انتخاب‌پذیر نیست) سرفصل داده بود، پس فرم ثبت نمی‌شد؛ آزمون زیرسرفصل «نان» را می‌دهد (هیچ assert تغییر نکرد؛ رفتار برنامه بی تغییر).

**بررسی‌های فقط روی گوشی (Poco X7 Pro، HyperOS):**
1. برنامه کاملاً بسته (از فهرست اخیر کشیده شده، نه «توقف اجباری») ⇒ پیامک بلو (حساب بلو تعریف شده) ⇒ اعلان «بلوبانک — برداشت … ریال» و پیامک در پیام‌بانک.
2. پیامک بانکی که حسابش تعریف نشده، پیامک شخصی و رمز یکبارمصرف ⇒ هیچ اعلان و هیچ ردیفی.
3. لمس اعلان ⇒ فرم پیش‌پر (حساب، مبلغ، نوع، تاریخ، ساعت، شرح)؛ انتخاب سرفصل و ثبت ⇒ پیامک «ثبت شده».
4. کنش «ثبت» فرم را باز و اعلان را می‌بندد؛ «بعداً» فقط اعلان را می‌بندد و پیامک ثبت‌نشده در پیام‌بانک و «مرکز اعلان‌ها» می‌ماند.
5. دو حساب از یک بانک ⇒ متن «حساب را یک بار انتخاب کنید»؛ انتخاب و ثبت ⇒ پیامک بعدی «حساب: …» و فرم با همان حساب.
6. «اعلان‌ها» خاموش ⇒ ذخیره بی اعلان؛ «پیامک‌ها» خاموش ⇒ هیچ؛ مجوز اعلان اندروید رد ⇒ ذخیره بی اعلان.
7. برنامه باز هنگام رسیدن پیامک ⇒ یک اعلان، پیام‌بانک/خانه تازه، بی ردیف تکراری.
8. راهنمای HyperOS زیر کارت «پیامک‌ها»؛ «تنظیمات برنامه» صفحهٔ اطلاعات برنامه را باز می‌کند؛ با «شروع خودکار» خاموش/روشن و پس از روشن کردن دوبارهٔ گوشی.
9. نامفهوم و فرستنده: در «شمارهٔ فرستندهٔ بانک» شمارهٔ گوشی دوم را برای بلو بگذارید؛ از آن گوشی «بلو / مقدار ۳۵۰٬۰۰۰ از حساب شما کم شد» بفرستید ⇒ اعلان کم‌صدا ⇒ صفحهٔ آموزش ⇒ مبلغ و «برداشت» ⇒ ذخیره ⇒ پیامک در پیام‌بانک؛ پیامک بعدی با مبلغ دیگر ⇒ اعلان عادی.
10. یادآوری اندروید: پس از «توقف اجباری» (Force stop) هیچ گیرنده‌ای تا باز کردن دوبارهٔ برنامه اجرا نمی‌شود (قاعدهٔ سیستم، نه باگ).

## نمونهٔ طراحی و حرکت (تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۲۰:۴۲ — «نمونه»؛ گسترش به همهٔ صفحه‌ها پس از دیدن APK آزمایشی) + اصلاح‌های تست گوشی B181–B184

**تغییرهای بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView؛ هیچ تغییری در منطق حسابداری، هیچ کلید ذخیره‌سازی تازه، بی `hesabno:currency`):**

| بند | چه | کجا |
|---|---|---|
| A — سامانهٔ حرکت مرکزی | یک پرونده `ui/motion/Motion.kt`: فنر نرم (میرایی ۰٫۹، سختی ۳۸۰؛ بازخورد لمس ۰٫۸۵/۹۰۰؛ برگه ۰٫۹۲/MediumLow)، بی جهش محسوس | همه |
| A1 جابه‌جایی صفحه‌ها | `AnimatedContent` روی کلید صفحه (`ScreenKey`: صفحه + گزارش پیشرفتهٔ باز). عمق ۰ زبانه‌های پایین، ۱ صفحه‌های تمام‌صفحه/گزارش پیشرفته، ۲ فرم ثبت؛ عمیق‌تر ⇒ صفحهٔ تازه با فنر از چپ (جلوی RTL) و صفحهٔ قبلی ۲۲٪ به راست و کدری ۰٫۵۵؛ برگشت برعکس | میزبان (همهٔ صفحه‌ها) |
| A2 برگه/پنجره | پردهٔ نرم (کدری با فنر) و ورود برگه از پایین با فنر؛ خروج با فنر در `MotionSheetHost` (آخرین وضعیت تا پایان خروج نگه داشته می‌شود، لمس در خروج بسته)؛ کشیدن برگه به پایین (> ۱۱۰dp یا پرتاب > ۱۲۰۰dp/s) = × | انتخابگر تاریخ (همهٔ فراخوان‌ها؛ خروج فنری در فرم ثبت)، پنجره‌های `ActionOverlay` تراکنش (خروج فنری: تأیید حذف فرم ثبت) |
| A3 فشردن | `Modifier.pressScale` (۰٫۹۷، فنر؛ بی موج لمسی) | دکمه‌های مشترک، سه دکمهٔ ثبت خانه، کارت‌های ثابت چک‌ها/پیامبانک، دکمه‌های سربرگ خانه (۰٫۹۲)، زبانه‌های پایین، دکمه‌های اجرای اول |
| A4 فهرست‌ها | ستون‌های غیر Lazy: `MotionListRow` (ردیف تازه با فنر باز و پدیدار) + `animateContentSize` (حذف نرم). **`Modifier.animateItem` (LazyColumn) در نمونه نیست:** لایهٔ `GraphicsLayer` ردیف‌های در حال ناپدید شدن روی بوم نرم‌افزاری عکس‌گیری Robolectric (`root.draw(Canvas(bitmap))`) خطای «Software rendering doesn't support drawRenderNode» می‌دهد (`TransactionActionsScreenshotTest`، run 52805116946)؛ برای گسترش به فهرست تراکنش‌ها باید روش عکس‌گیری آن آزمون‌ها عوض شود (بی سست کردن assertion) | «تراکنش‌های امروز» خانه، ردیف‌های سند مرکب |
| A5 لرزش سبک | `AppHaptics`: tick (کلیدها، زبانه، روز تقویم، «تأیید تاریخ»)، confirm (ذخیرهٔ موفق سند)، delete (حذف موفق سند) | کلیدهای اجرای اول و «مدیریت دسترسی‌ها»، نوار پایین، انتخابگر تاریخ، فرم ثبت |
| A7 زبانه‌ها و مبلغ‌ها | میان چهار زبانهٔ پایین فقط محوشدن متقاطع ۲۲۰ms؛ مبلغ‌های hero خانه (موجودی کل، درآمد/هزینهٔ ماه) با تغییر ۴۵۰ms می‌شمارند (`rememberCountUpText`؛ فقط نمایش، نخستین نمایش و «•••» بی‌درنگ) | خانه |
| A6 | حرکت پیش‌بینانهٔ Back — **رد مالک، ساخته نشد** | — |
| B نوار پایین | ۷۲dp، آیکون ۲۶dp، برچسب ۱۲sp؛ فعال: آیکون رنگ اصلی (خط ۲٫۶؛ Lucide نسخهٔ پر ندارد) روی قرص ته‌رنگ ۱۶٪، فنر کوچک ۰٫۸۶→۱ و لرزش؛ خط بالای بسیار کم‌رنگ (۳۵٪) به‌جای قاب/جعبه‌های جدا | خانه، تراکنش‌ها، گزارش‌ها (ساده و پیشرفته‌های نواردار)، «بیشتر» |
| C دکمه‌ها | `ui/components/AppButton` (`Primary` گرادیان بسیار ملایم + سایهٔ نرم، `Secondary` تُنال بی حاشیه، `Destructive` قرمز تُنال، `DestructiveConfirm` قرمز پُر فقط تأیید نهایی؛ غیرفعال کم‌رنگ بی سایه؛ ۵۲dp، گوشهٔ ۱۴)؛ کارت‌ها گوشهٔ ۱۶ (`AppButtonDefaults.CardShape`) | «ثبت/ذخیره» فرم ثبت؛ «امروز»/«تأیید تاریخ» انتخابگر تاریخ (همهٔ صفحه‌هایی که آن را باز می‌کنند)؛ «بله، حذف شود»/«بازگشت به فرم»؛ «بعدی»/«قبلی»/«ورود به برنامه» اجرای اول (ارتفاع/گوشه/فشردن؛ رنگ پالت 217 می‌ماند)؛ کارت‌های خانه (hero، سه دکمه، کارت‌های ثابت، ویجت‌ها) |
| اجرای اول | جابه‌جایی گام‌ها با همان فنر صفحه‌ها و اندازهٔ کارت با فنر | فرم شروع کار |

**اصلاح‌های تست گوشی (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B181** (N1) | کلید دسترسی 217 (`translate` CSS): دایرهٔ سفید در هر دو حالت درون قاب، روشن چپ، خاموش راست | Native دایره را با `AbsoluteAlignment.CenterLeft` + `Modifier.offset(5/23dp)` می‌گذاشت؛ `offset` در RTL آینه می‌شود ⇒ روشن ۵dp بیرون لبهٔ چپ (نیمه‌بریده)، خاموش ۲۳dp بیرون (نامرئی) | `absoluteOffset` (همیشه از چپ مثل `translate`): روشن ۵dp از چپ، خاموش ۵dp از راست؛ جابه‌جایی با فنر و لرزش. کلید «مدیریت دسترسی‌ها» بررسی شد و درست بود (فقط فنر و لرزش گرفت) |
| **B182** (N3) | ریشهٔ `MainActivity`: padding = insetهای نوارها؛ سربرگ درست زیر نوار وضعیت، نوار پایین درست بالای نوار ناوبری | B160 همان padding را روی ریشهٔ Activity گذاشت و insetها را مصرف کرد، ولی Compose insetها را جدا از ریشهٔ پنجره هم می‌خواند ⇒ `windowInsetsPadding(statusBars/navigationBars)` صفحه‌ها یک بار دیگر اعمال می‌شد: نوار خالی زیر نوار وضعیت و میان نوار پایین و نوار ناوبری | ریشهٔ محتوای Compose `consumeWindowInsets(systemBars ∪ displayCutout ∪ ime)` ⇒ paddingهای درون صفحه‌ها صفرند و فقط padding ریشه (B160) می‌ماند؛ دکمه‌های پایین برگه‌ها همچنان بالای نوار اشاره‌ای‌اند (ریشه). padding ناوبری نوار پایین و پانویس انتخابگر تاریخ و دکمهٔ ثبت برداشته شد |
| **B183** (N4) | پردهٔ آغاز تا بارگذاری صفحه می‌ماند و تور معرفی پیش از دیده شدن چیزی تصمیم گرفته می‌شد | Native مستقیم خانه را می‌کشید و `OnboardingViewModel.launch()` ناهمزمان تور را یک یا چند قاب بعد نشان می‌داد ⇒ خانه پیش از تور یک لحظه دیده می‌شد | `OnboardingUiState.startResolved` (همراه `visible`/گام در همان وضعیت)؛ پردهٔ آغاز (B184) تا آن (یا سقف ۸ ثانیه) کنار نمی‌رود |
| **B184** (N5) | `createStartupSplash` + `startStartupSplashAnimation` + `AnimatedStartupLogoView`: دو حلقهٔ تپنده، نشان متحرک، «My Money»؛ کمینه ۱۳۵۰ms، بیشینه ۸۰۰۰ms، محو ۲۴۰ms | Native پردهٔ آغاز نداشت (فقط نماد ایستای پردهٔ سیستم) | `ui/feature/splash/StartupSplash` با همان شکل و زمان‌ها (حلقه‌ها ۱۱۵۰ms، دومی ۴۳۰ms تأخیر؛ نشان ۱۲۵۰ms؛ تپش مقیاس/چرخش ۱۹۰۰ms)، فقط نسخهٔ نصبی، یک بار در عمر Activity |

**آزمون‌ها (تازه؛ هیچ آزمونی حذف، Skip یا سست نشد):** `tests/native-ui-motion-sample.test.cjs` (۷: پروندهٔ مرکزی، نبود Back پیش‌بینانه، جابه‌جایی صفحه‌ها، B182، B181، B183/B184 با زمان‌های مرجع WebView، نوار پایین/دکمه‌ها/کارت‌ها، بی کلید ارز)؛ `MotionCountUpTest` (۳)؛ `OnboardingViewModelTest.launchResolvesTheStartTogetherWithTheTour` و assert تازهٔ `startResolved` پس از «هیچ». عکس‌های مرجع Robolectric عوض شدند (نوار پایین، دکمه‌ها، گوشهٔ کارت‌ها) — تغییر عمدی تأییدشدهٔ مالک، نه رانش.

**CI:** پیش‌بررسی روی `ci/ui-motion-sample`: run 52804268920 (`2d2fa2a`) — «Build debug APK» ❌ گذرا (429 Maven Central برای `nativeruntime-dist-compat`)، دو job دیگر ✅؛ run 52805116946 (`2d2fa2a`) — «Build debug APK» ❌ واقعی: `TransactionActionsScreenshotTest.expandedCardsMatchTheReference` «Software rendering doesn't support drawRenderNode» (لایهٔ `animateItem` فهرست تراکنش‌ها روی بوم نرم‌افزاری عکس‌گیری) ⇒ `animateItem` از فهرست تراکنش‌ها برداشته شد (`6197893`؛ هیچ آزمونی عوض نشد)؛ run 52806323129 (`6197893`) هر سه job ✅. نتیجهٔ head نهایی `kotlin` در HANDOFF.

**بررسی‌های فقط روی گوشی:** (۱) باز کردن صفحه‌ها از «بیشتر» و برگشت (چپ ⇐ / راست ⇒)، جابه‌جایی چهار زبانه (محوشدن)؛ (۲) انتخابگر تاریخ: ورود/خروج فنری، کشیدن به پایین؛ (۳) حذف سند: پنجره و خروج فنری، لرزش حذف؛ (۴) ذخیرهٔ سند: لرزش؛ (۵) کلیدهای اجرای اول در هر دو حالت (B181)؛ (۶) نبود نوار خالی بالا/پایین خانه، فرم ثبت و صفحه‌های دیگر؛ دکمهٔ ثبت و برگه‌ها بالای نوار اشاره‌ای (B182)؛ (۷) نصب تازه: پردهٔ متحرک ⇒ مستقیم تور، بی دیدن خانه (B183/B184)؛ (۸) شمارش «موجودی کل» پس از ثبت سند.

## نمونهٔ طراحی ۲ (تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۲۲:۴۰ — «نمونه»؛ گسترش به همهٔ صفحه‌ها پس از دیدن APK آزمایشی) + اصلاح‌های تست گوشی B185–B189

دامنه: بیشتر خانه و نوار پایین؛ موارد ذاتاً سراسری (نوارهای سیستم، پیام کوتاه پایین صفحه، Back با لایهٔ باز) در همهٔ برنامه. **هیچ تغییری در
منطق حسابداری، هیچ کلید ذخیره‌سازی تازه، بی `hesabno:currency`؛** دکمه‌های «ثبت/ذخیره»ی UI-M1 (`AppButton`) دست نخوردند.

**تغییرهای بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView):**

| بند | چه | کجا |
|---|---|---|
| D1 نوارهای سیستم | لبه‌به‌لبه روی همهٔ نسخه‌ها (`SystemBarInsets.edgeToEdge`: `setDecorFitsSystemWindows(false)`، نوارهای شفاف، بی پردهٔ کنتراست)؛ padding ریشه همان B160/B182؛ رنگ ناحیهٔ padding: بالا نوار `TopBand` (foreground ریشه به بلندی inset بالا) = رنگ سربرگ، پایین زمینهٔ ریشه = رنگ نوار زبانه‌ها (خانه/تراکنش‌ها/گزارش‌ها/بیشتر) یا پوستهٔ صفحه؛ آیکون‌ها با روشنی رنگ (`SystemBarStyle`: روشن ⇒ آیکون تیره؛ تم تیره ⇒ نوار تیره، آیکون روشن)؛ پردهٔ آغاز #0C1F1D، قفل شروع و اجرای اول رنگ خودشان (`SystemBarChoice`) | ریشهٔ Activity (همهٔ صفحه‌ها) |
| D2 کارت‌ها | `Modifier.homeCard`: سفید با سایهٔ بسیار نرم (۵dp، #0F2A3A ۱۸٪) به‌جای حاشیه در روشن؛ تیره: #161B22 با خط ۶٪ سفید (سایه دیده نمی‌شود)؛ جعبه‌های درونی `homeInset` بی حاشیه | کارت‌های ثابت چک/پیامبانک، همهٔ ویجت‌ها (پوستهٔ `WidgetCard`، امروز، نمودارها) و جعبه‌های درونی‌شان |
| D3 «موجودی کل» | گرادیان سبز مورب ملایم، دو دایرهٔ محو + خطوط مورب بسیار کم‌رنگ، سایهٔ سبز نرم (روشن)، padding عمودی ۲۰، عدد موجودی ۱٫۳۵× قاعدهٔ اندازهٔ WebView (`balanceFontSize` دست‌نخورده) | کارت hero خانه |
| D4 صفر/خالی | مبلغ صفر کم‌رنگ (hero و «۰ ریال» ویجت‌ها)؛ جعبه‌های «هیچ … ثبت نشده است.» ⇒ `HomeEmptyState` با آیکون در دایرهٔ کم‌رنگ و پیوند «ثبت اولین هزینه»/«ثبت اولین درآمد» (فرم ثبت با همان نوع، همان `HomeAction.Expense/Income` دکمه‌های خانه؛ حالت `Filtered` بی پیوند)؛ خالی نمودارها با آیکون (بی پیوند) | ویجت امروز، نمودار افقی و دایره‌ای |
| D5 مبلغ‌ها | `WebText` خانه با `LocalAmountStyling`: «… ریال» ⇒ عدد با وزن خود، «ریال» ۸۲٪ اندازه، وزن ۵۰۰، کدری ۷۲٪؛ ارقام هم‌عرض (`tnum`، از قبل `LocalWebTabularDigits`)؛ متن همان متن ViewModel (یک `AnnotatedString`) | همهٔ مبلغ‌های خانه |
| D6 چیپ آیکون | `HomeIconChip`: ۳۰dp، گوشهٔ ۱۰، زمینهٔ ۱۲٪ (تیره ۱۶٪) هم‌رنگ آیکون، بی حاشیه، آیکون ۱۷dp | عنوان همهٔ ویجت‌ها و نوار اشخاص |
| D7 اسکلت | `HomeSkeleton`/`HomeSkeletonCards` تا دادهٔ اول (hero null و بی خطا؛ کارت‌ها null)؛ درخشش `Modifier.skeleton` (رسم در `drawWithCache`، `Motion.SHIMMER_MS` ۱۳۰۰)؛ خاموش با `LocalShimmerEnabled`، پیش‌نمایش، یا «مقیاس مدت انیمیشن» صفر (`Motion.animationsEnabled`) ⇒ رنگ ایستا | خانه |
| D8 تیره | همهٔ رنگ‌های تازه در `HomePalette` برای هر دو تم (کارت، جعبهٔ درونی، صفر، اسکلت، hero، نوار پایین، نوارهای سیستم) | همهٔ موارد بالا |

**اصلاح‌های تست گوشی (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B185** (N7) | نوار پایین ۶۲–۶۵ با زمینهٔ جدا و حاشیهٔ بالا | نوار ۷۲dp UI-M1 هم‌رنگ صفحه (جدا دیده نمی‌شد)، قرص کدر کم‌کنتراست، آیکون ۲۶ نازک، برچسب ۱۲ و نوار سیاه ناوبری زیرش | سطح جدا `NavSurface` (سفید/#141920) با سایهٔ گرادیانی ۱۰dp و خط بالا، ۶۴dp، آیکون ۲۴، برچسب ۱۱٫۵؛ قرص `NavPill` پررنگ و آیکون/برچسب `NavPillContent` (#047857/#34D399) در زبانهٔ فعال؛ رنگ نوار زیر ناوبری سیستم ادامه دارد (D1) |
| **B186** (N8) | `fc`: منو `absolute left-0 top-9` نسبت به دکمهٔ «…» (لبهٔ چپ منو = لبهٔ چپ دکمه، گوشهٔ چپ کارت) | `Modifier.offset { }` درون جعبهٔ RTL آینه می‌شود ⇒ منو از سمت راست زیر عنوان باز می‌شد و متن را می‌پوشاند | `align(AbsoluteAlignment.TopLeft)` + `absoluteOffset` (مختصات از چپ)، ۳۳٫۷۵ زیر بالای دکمه، با محدود ماندن ۸dp درون صفحه؛ آزمون جای منو در `HomeWidgetMenuScreenshotTest` |
| **B187** (N9) | جابه‌جایی گام‌های 217 بی هم‌پوشانی | `Motion.screenTransform` گام قبل را فقط ۲۲٪ عقب و تا کدری ۰٫۵۵ می‌برد و گام‌ها زمینه ندارند ⇒ فیلدهای دو گام روی هم | `Motion.stepTransform`: هر دو گام تمام پهنا (تازه از جلو، قبلی تا بیرون لبهٔ دیگر)، محو کوتاه گام قبل، `clipToBounds` + `SizeTransform(clip = true)`؛ همهٔ گام‌های فرم شروع کار از همین یک `AnimatedContent` می‌گذرند؛ تور معرفی حرکت جابه‌جایی ندارد |
| **B188** (N11) | `.hn-toast` (078): `pointermove` افقی، کدری `max(0.2, 1-|dx|/250)`، بیش از ۷۰px ⇒ بستن | Native کشیدن نداشت (فقط زمان یا دکمه) | `Modifier.swipeToDismiss` (Motion.kt): افقی بیش از ۷۰dp یا پرتاب، و رو به پایین بیش از ۳۶dp؛ کدری مثل WebView؛ زمان‌سنج می‌ماند؛ روی پیام سراسری `TransactionToast`، پیام محلی خانه `HomeToast` و پیام پروفایل |
| **B189** (N12) | هر لایه (پنجره/برگه/منو) با Back اول بسته می‌شد و صفحه می‌ماند | `BackHandler(enabled = لایه باز)` از نخستین ترکیب ثبت می‌شد؛ handler صفحه‌ای که پس از آن باز شده بود دیرتر ثبت شده و اولویت داشت (پنجرهٔ قفل اسناد مرتبط میزبان روی هر صفحه) ⇒ Back از صفحه بیرون می‌رفت؛ چند لایه هم handler نداشتند | قاعده: handler هر لایه فقط هنگام باز بودن ساخته می‌شود (`if (open) BackHandler { … }`) تا همیشه پس از handler صفحه ثبت شود (همهٔ `enabled =` میزبان: فرم ثبت، بودجه، گزارش‌ها، تراکنش‌ها، خانه، پیامبانک، حساب‌ها، پنجرهٔ قفل)؛ انتخابگر شکلک «ویرایش پروفایل»، فهرست وام «سررسیدها»؛ انتخابگر تاریخ Back را در مدت فنر خروج هم می‌گیرد؛ `DropdownMenu`ها Popup خودشان‌اند |

**آزمون‌ها (تازه؛ هیچ آزمونی حذف، Skip یا سست نشد):** `tests/native-ui-design-sample-2.test.cjs` (۸)؛ `OverlayBackTest` (۲: انتخابگر تاریخ و لایهٔ میزبان روی صفحهٔ دیرتر)؛ `ToastSwipeTest` (۳: چپ، راست، پایین)؛ assert جای منو در `HomeWidgetMenuScreenshotTest.menu`. بررسی «۷۲dp» نمونهٔ اول در `native-ui-motion-sample.test.cjs` با مقدارهای تازهٔ نوار (۶۴dp، ۲۴، ۱۱٫۵، `NavPill`) جایگزین شد — تغییر عمدی تأییدشدهٔ مالک با همان سخت‌گیری. عکس‌های Robolectric خانه عوض می‌شوند (کارت‌ها، hero، نوار پایین) — تغییر عمدی، نه رانش؛ پیکسل‌های سنجیدهٔ زمینهٔ صفحه (#0B111A/#DFE8EE) دست نخوردند.

**CI:** پیش‌بررسی روی `ci/ui-design-sample-2` (workflow_dispatch): run 52826744764 (`14dae3a`) لغو شد (سایهٔ hero برای اطمینان از پیکسل زمینهٔ صفحه نرم‌تر شد)؛ run 52826863353 (`327417b`) هر سه job ✅. نتیجهٔ head نهایی `kotlin` در HANDOFF.

**بررسی‌های فقط روی گوشی:** (۱) نوار وضعیت روشن با آیکون تیره پشت سربرگ و رنگ نوار پایین زیر ناوبری سه‌دکمه‌ای/اشاره‌ای؛ تم تیره ⇒ هر دو تیره؛ پرده/قفل/اجرای اول رنگ خودشان؛ (۲) نوار پایین تازه؛ (۳) منوی «…» کنار دکمه؛ (۴) «تأیید» گام «ورود و اطلاعات» و همهٔ «بعدی/قبلی»ها بی هم‌پوشانی؛ (۵) کشیدن پیام‌ها به چپ/راست/پایین؛ (۶) Back با هر لایه (انتخابگر تاریخ، پنجره‌ها، برگه‌های گزارش، فرم/صفحه‌کلید بودجه، منوی «…»، پنجرهٔ قفل) فقط لایه را می‌بندد؛ (۷) اسکلت هنگام باز شدن خانه؛ (۸) پیوند «ثبت اولین هزینه/درآمد».

## نمونهٔ طراحی ۳ (UI-M3؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ساعت ۰۴:۲۵ و ۰۴:۲۹ — «نمونه»، در همان APK) + اصلاح تست گوشی B190 (N13) و B191

دامنه: صورتحساب‌ها (صورتحساب تمام‌صفحهٔ بانک/صندوق خانه و «گزارش صورتحساب») و ارقام همهٔ برنامه؛ نوار وضعیت همهٔ صفحه‌ها. **هیچ تغییری در منطق
حسابداری، ترتیب ردیف‌ها، چیدمان، فیلترها، خروجی PDF/اکسل و لمس‌ها؛ بی کلید ذخیره‌سازی تازه؛ بی `hesabno:currency`.** ترتیب بخش‌های صفحه همان است.

**تغییرهای بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView):**

| بند | چه | کجا |
|---|---|---|
| M3-1 روزها | ردیف‌ها بر پایهٔ تاریخ گروه‌بندی می‌شوند (`StatementDays.group`: ردیف‌های پشت‌سرهم با یک تاریخ؛ ترتیب همان ترتیب ViewModel)؛ تاریخ یک بار در سربرگ روز (قرص سطح با آیکون تقویم + «۱۴۰۵/۰۶/۱۵ · یکشنبه»؛ روز هفته از `JalaliCalendar.toGregorian`) که **چسبان** است (`LazyColumn.stickyHeader`): زیر سطر جمع/راهنما بالای فهرست می‌ماند و سربرگ روز بعد آن را بالا می‌راند. سه ستون «تاریخ / مبلغ گردش / مانده لحظه‌ای» ⇒ راهنمای «تاریخ و طرف حساب … مبلغ گردش / مانده لحظه‌ای» در همان جعبه | `reports/StatementDayList.kt`، `AccountStatementPage.kt`، `StatementScreen.kt` (صفحه یک `LazyColumn`) |
| M3-2 ردیف فشرده | همهٔ ردیف‌های یک روز در یک کارت `homeCard` (سفید با سایهٔ نرم / تیره #161B22) با جداکنندهٔ نازک؛ هر ردیف: چیپ آیکون ۳۰dp (رنگ با نوع مبلغ) + نام طرف حساب و زیر آن توضیحات خاکستری تک‌سطری با «…» (لمس خود توضیحات ⇒ متن کامل، دوباره ⇒ کوتاه؛ جعبهٔ «توضیحات:» حذف شد)، برچسب‌های پروژه/عضو/چک/اصلاحیه چیپ کوچک هم‌خط؛ سمت مقابل مبلغ رنگی (+ سبز / − قرمز، «ریال» کوچک‌تر با `LocalAmountStyling`) و زیر آن ماندهٔ لحظه‌ای کم‌رنگ با نشان «بد/بس»؛ اصلاحیه زمینهٔ کهربایی کم‌رنگ؛ ⚠ مبلغ نامعتبر می‌ماند. ارتفاع ردیف ≈ ۴۸dp (با توضیحات ≈ ۶۲) به‌جای ۷۷٫۲۵–۱۳۷dp ⇒ حدود دو برابر ردیف در صفحه. ابتدای دوره همان کارت (`OpeningRowCard`) در همان جای قبلی. همهٔ رنگ‌ها در دو تم (`StatementListColors` از `HomePalette`) | همان |
| M3-3 ارقام متناسب (سراسری) | `tnum` وزیرمتن رقم‌های «۰/۱» را حدود ۴۰٪ پهن‌تر می‌کرد و میان رقم‌ها فاصله می‌انداخت ⇒ همهٔ متن‌های رقم‌دار (ردیف‌ها، کارت‌ها، جمع‌ها، فرم‌ها، نمایشگر صفحه‌کلید، خانه، صورتحساب، گزارش‌ها، پیامبانک، وام، بودجه، چک، سال مالی، تنظیمات…) `fontFeatureSettings = PROPORTIONAL_DIGITS` (null)؛ `LocalWebTabularDigits` و `mono` دیگر رقم را جدول‌وار نمی‌کنند. **فقط** خانه‌های عددی جدول چهار/شش‌ستونهٔ ترازنامهٔ آزمایشی (`WebText(…, tabular = true)` و سنجش پهنای ستون‌ها) `TABLE_DIGITS` («tnum») می‌گیرند. فاصلهٔ حروف مثبت عنوان کارت سال مالی (`tracking = 0.025em` روی متن رقم‌دار `mono`) برداشته شد؛ فاصله‌های منفی (صفحه‌کلید، پیامبانک، ترازنامه) می‌مانند. سنجش‌های پهنا (کوچک‌سازی مبلغ هزینه/درآمد، خلاصهٔ مالی) همان قلم رسم را می‌سنجند | `ui/components/WebText.kt` (`PROPORTIONAL_DIGITS`/`TABLE_DIGITS`) و ۲۹ فایل `ui/feature/**` |

**اصلاح‌های تست گوشی (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B190** (N13، گوشی مالک Poco X7 Pro، اندروید ۱۵/HyperOS، `f697636`) | ریشهٔ `MainActivity` با padding `systemBars` و رنگ پشت نوار؛ سربرگ درست زیر نوار وضعیت | D1 نوار رنگی بالا را `foreground` ریشه (`android.R.id.content`) کرده بود؛ اما `FrameLayout` محتوای `screen_simple` سیستم `foregroundInsidePadding=false` و `foregroundGravity=fill_horizontal\|top` دارد، پس مرز foreground از زیر padding بالا شروع می‌شد: ناحیهٔ نوار وضعیت رنگ پایین (زمینهٔ ریشه) را داشت و نوار رنگی دوم به بلندی همان inset **روی** سربرگ/محتوای همهٔ صفحه‌ها (تیره و روشن) کشیده می‌شد ⇒ «نوار خالی زیر نوار وضعیت» و محتوا زیر آن بریده به نظر می‌رسید (inset بالا عملاً دوبار) | هر دو رنگ در **زمینهٔ** ریشه (`SystemBarInsets.Bars`: کل نما رنگ پایین، `[0, inset بالا)` رنگ بالا)؛ مرز زمینه همیشه کل نماست و زیر فرزندان کشیده می‌شود، پس ناحیهٔ نوار وضعیت = رنگ سربرگ (هدف D1) و محتوا درست زیر آن؛ padding ریشه (B160) و مصرف insetها (B182) دست‌نخورده. بازبینی همهٔ صفحه‌ها/برگه‌ها/پنجره‌ها: همه درون همان ComposeView با `consumeWindowInsets` (B182) ⇒ `windowInsetsPadding(statusBars)` درون‌صفحه صفر است؛ `DropdownMenu`ها Popup لنگردار (بی padding نوار وضعیت)؛ inset دوبارهٔ دیگری نیست. پرده/قفل/اجرای اول: رنگ بالا و پایینشان (جز گرادیان فرم شروع کار که حالا سر بالایش را پشت نوار وضعیت دارد، هدف D1) یکی است، پس ظاهرشان عوض نشد |
| **B191** (UI-M3) | — | سطر جمع صورتحساب بانک: مبلغ‌های «واریز/برداشت/مانده نهایی» `WebText` تک‌سطری با برش بودند ⇒ «۱,۹۳۶,۷۱۸,۵۴۰ ریال» در ستون ⅓ عرض بریده می‌شد | `FitAmountText`: اگر در عرض خانه جا نشود اندازه پله‌پله (۰٫۲۵) تا ۷٫۵ کوچک می‌شود (`fitSizeFor`)؛ همیشه کامل |

**آزمون‌ها (تازه/به‌روز؛ هیچ آزمونی حذف، Skip یا سست نشد):** `SystemBarInsetsTest.topBarColourFillsStatusBarOnlyAndContentStartsRightBelowIt` (Robolectric، گرافیک native، همان `screen_simple` سیستم: پیکسل‌های نوار وضعیت رنگ سربرگ و درست زیر آن تا ۲× inset خود محتوا — با کد قبلی شکست می‌خورد)؛ در آزمون قبلی فقط نوع زمینه از `ColorDrawable` به `Bars` (همان رنگ #0C1F1D برای بالا و پایین) عوض شد؛ `StatementDayListTest` (۵: گروه‌بندی و روز هفته، سربرگ یک‌باره + ردیف فشرده + باز شدن توضیحات + لمس ردیف + مبلغ‌های سطر جمع بی سرریز در دو تم، چسبان ماندن سربرگ هنگام پیمایش و جایگزینی با روز بعد، ارقام متناسب باریک‌تر از جدول‌وار، `fitSizeFor`)؛ `tests/native-ui-design-sample-3.test.cjs` (۴)؛ در `native-ui-design-sample-2.test.cjs` شرط `band.height = i.top` به `bars.topHeight = i.top` + `root.background = bars` + نبود `.foreground` تبدیل شد. `HomeTapsScreenshotTest.accountStatementScreensAndTaps` بی تغییر سبز می‌ماند (ترتیب ردیف‌ها و لمس‌ها همان).

**بررسی‌های فقط روی گوشی:** (۱) نوار وضعیت در همهٔ صفحه‌ها رنگ سربرگ و بی نوار دوم (تیره/روشن)؛ (۲) چسبان ماندن سربرگ روز هنگام پیمایش صورتحساب بلند و رانده شدن نرم آن؛ (۳) فاصلهٔ رقم‌ها در مبلغ‌های خانه/تراکنش‌ها/فرم ثبت با ارقام متناسب.

## نمونهٔ طراحی ۴ (UI-M4؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ساعت ۰۵:۵۶ — «نمونه»، در همان APK) + اصلاح‌های تست گوشی B192–B194 (N14، N16، N17)

دامنه: فهرست تراکنش‌ها، ردیف‌های صورتحساب، ریز سرفصل، جزئیات «اعضای خانواده و پروژه‌ها»، ویجت «آخرین تراکنش‌ها»ی خانه، ترازنامهٔ آزمایشی، قلم برنامه و
تم تیره. **هیچ تغییری در منطق حسابداری، ترتیب ردیف‌ها، فیلترها، خروجی PDF/اکسل و لمس‌ها؛ بی کلید ذخیره‌سازی تازه؛ بی `hesabno:currency`؛ سبک دکمهٔ ثبت UI-M1 همان.**

**تغییرهای بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView):**

| بند | چه | کجا |
|---|---|---|
| M4-1 فهرست تراکنش‌ها | کارت نرم `homeCard` (بی حاشیهٔ سنگین)؛ **سربرگ روز چسبان** (`stickyHeader` روی Paging، نوع ردیف با `peek`)؛ «ریال» کم‌رنگ‌تر؛ عنوان همان عنوان WebView بی خط طرف حساب | `transactions/TransactionsScreen.kt`، `TransactionListRowUi.kt`، `TransactionsFormatter.kt` |
| M4-2 خط برچسب‌ها | زیر عنوان: سند مرکب، +کارمزد، وضعیت چک، عطف به #، اصلاح در #، پروژه، عضو — تک‌سطری با پیمایش افقی، هرگز شکسته/بریده نمی‌شود | `feature/home/RowTags.kt` (`RowTagsLine`) |
| M4-3 باز/بسته شدن نرم | `AnimatedVisibility` با `Motion.cardExpand/cardCollapse`؛ آخرین جزئیات نگه داشته می‌شود تا هنگام بسته شدن جمع شود؛ بخش بستهٔ کارت جابه‌جا نمی‌شود (بی `animateItem`) | `TransactionsScreen.kt`، `ui/motion/Motion.kt` |
| M4-4 ردیف صورتحساب (N18) | سطر ۱ نام، سطر ۲ توضیحات خاکستری تک‌سطری، سطر ۳ چیپ‌ها در خط خودشان با پیمایش افقی؛ پیشوند «پروژه:»/«عضو خانواده:» ⇒ آیکون پوشه/افراد (متن کامل در توضیح دسترس‌پذیری) | `reports/StatementDayList.kt` |
| M4-5 ریز سرفصل و جزئیات اعضا/پروژه‌ها | همان قالب صورتحساب (`statementDays` با `keyPrefix`، `onRow = null`، `notesToggle`)؛ ردیف‌ها تنبل (`LazyColumn`) ساخته می‌شوند | `reports/ReportDrillDownScreen.kt`، `FamilyProjectScreen.kt` |
| M4-6 ویجت «آخرین تراکنش‌ها» | چیپ آیکون و ردیف روی سطح کارت | `home/HomeRecentWidget.kt`، `HomePalette.kt` |
| M4-7 ترازنامه با ارقام متناسب (N15) | `TABLE_DIGITS` حذف شد؛ عددها انتهاچین تا ستون مرتب بماند؛ هیچ «tnum» در برنامه نمانده | `reports/TrialBalanceScreen.kt`، `ui/components/WebText.kt` |
| M4-8 تم تیره | سطح کارت #19202A، خط ۹٪، سایهٔ تیرهٔ نرم، `HeroCardGradient` | `home/HomePalette.kt`، `HomeScreen.kt` |

**اصلاح‌های تست گوشی (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B192** (N17) | `067-inline.js` روی ردیف بستهٔ تراکنش چیپ‌های `hesabno-tx-project-chip` و `hesabno-tx-family-chip` را از پروژه و عضو خانوادهٔ صریح سند نشان می‌دهد | Native این دو را فقط در جزئیات بازشده داشت ⇒ در فهرست بسته معلوم نبود سند به کدام پروژه/عضو خورده (ناهم‌ارزی با WebView) | `TransactionListItem.project/familyMember` (از `A.project`/`A.familyMember`؛ خالی ⇒ null) در `GetTransactionListUseCase`؛ چیپ با آیکون پوشه/افراد در خط برچسب‌های ردیف بسته؛ متن کامل در توضیح دسترس‌پذیری |
| **B193** (N16، درخواست مالک) | نوار زبانه‌ها (خانه/تراکنش‌ها/گزارش‌ها/بیشتر) روی ترازنامهٔ آزمایشی دیده می‌شد | ترازنامه صفحهٔ تمام‌صفحهٔ جدول پهن است؛ نوار زبانه جای ردیف‌ها و دکمهٔ تقویم شناور را می‌گرفت؛ نوار پایین سیستم هم در گزارش‌های تمام‌صفحه رنگ پوسته را داشت، نه رنگ پایین صفحه (لبهٔ ناهم‌رنگ) | ترازنامه بی نوار زبانه (پایین فقط جای دکمهٔ تقویم)؛ `FullPageReports` در `SystemBarsHost`: ترازنامهٔ آزمایشی، مانده‌ها و اعضا/پروژه‌ها نوار پایین سیستم را هم‌رنگ پایین صفحه می‌کنند |
| **B194** (N14) | مرورگر با `tnum` رقم‌ها را جدول‌وار و پهن می‌کشید (فاصله‌دار ولی ناهمسان، M3-3) | با ارقام متناسب سراسری (UI-M3/N15) رقم‌های فارسی وزیرمتن، به‌ویژه «۳۳» و «۲۳۳»، به هم می‌چسبیدند و خوانا نبودند | فاصلهٔ کناری ۳۱+ واحد (از ۲۰۴۸) برای هر رقم «۰»…«۹» در خود `res/font/vazirmatn_{regular,medium,bold}.ttf` با `tools/font/space-persian-digits.py`؛ بی letterSpacing روی متن، پس سنجش پهناها همان قلم رسم را می‌سنجند |

**آزمون‌ها (تازه/به‌روز؛ هیچ آزمونی حذف، Skip یا سست نشد):** تازه: `TransactionsListDesignTest` (سربرگ روز چسبان، خط برچسب‌های پیمایشی، چیپ‌های B192، باز/بسته شدن نرم بی جابه‌جایی بخش بسته)، `SystemBarChoiceTest` (B193)، `DigitSpacingFontTest` (B194: فاصلهٔ کناری رقم‌ها در هر سه قلم)، `FamilyTrialScreenshotTest.trialBalanceHidesTheTabBar`، آزمون خط چیپ‌های صورتحساب در `StatementDayListTest`، `tests/native-ui-design-sample-4.test.cjs`؛ به‌روز: `digitsAreProportionalEverywhere` (پیش‌تر استثنای ترازنامه)، آزمون ریز سرفصل در `ReportsAdvancedScreenshotTest` (قالب صورتحساب)، `tests/native-ui-design-sample-2/3.test.cjs` (شرط‌های `TABLE_DIGITS`/ردیف صورتحساب به قالب تازه).

**بررسی‌های فقط روی گوشی:** (۱) چسبان ماندن سربرگ روز در فهرست تراکنش‌ها هنگام پیمایش و بارگذاری صفحهٔ بعد Paging؛ (۲) نرمی باز/بسته شدن کارت؛ (۳) فاصلهٔ «۳۳»/«۲۳۳» در مبلغ‌ها با قلم تازه؛ (۴) نوار پایین سیستم در ترازنامه/مانده‌ها/اعضا و پروژه‌ها در دو تم؛ (۵) تم تیره.

## نمونهٔ طراحی ۵ (UI-M5؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ساعت ۰۹:۴۸) — گسترش فقط‌ظاهری زبان طراحی به همهٔ صفحه‌ها + N19 + اصلاح‌های B195–B196

دامنه: همهٔ صفحه‌های باقی‌مانده (فرم ثبت/انتخابگر حساب/صفحه‌کلید مبلغ، حساب‌ها و فرم حساب، چک‌ها، وام‌ها، بودجه، دوره‌ای، پیامبانک، نمونهٔ پیامک،
دسترسی‌ها، پروژه‌ها/اعضا، پروفایل، تنظیمات و پنجره‌هایش، پشتیبان، فایل‌های خروجی، سال‌های مالی، برگه‌های فیلتر/بازه، پنجره‌های کوچک، گزارش‌های
اصلی/مانده‌ها/هزینه و درآمد/خلاصهٔ مالی، «بیشتر»). **فقط ظاهر:** چیدمان، ترتیب بخش‌ها، متن‌ها، رفتار و قابلیت‌ها دست نخوردند (سایه و خط روی لبه کشیده
می‌شوند، نه با padding؛ اندازهٔ هیچ کارت/دکمه‌ای عوض نشد). قفل شروع و اجرای اول رنگ خودشان را نگه داشتند. منطق حسابداری، کلیدهای ذخیره‌سازی و
`hesabno:currency` دست نخوردند.

**تغییرهای بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView):**

| بند | چه | کجا |
|---|---|---|
| M5-1 کارت نرم | `softCard(isLight, shape, darkSurface, lightSurface?)`: روشن ⇒ سطح سفید بی حاشیه با سایهٔ نرم خانه؛ تیره ⇒ سطح کارت قبلی همان صفحه (روشن‌تر از زمینه) + خط ۹٪ سفید + سایهٔ تیرهٔ نرم (UI-M4). کارت چک ته‌رنگ وضعیت را نگه می‌دارد (`lightSurface`) با حاشیهٔ وضعیت نیم‌رنگ | `home/HomeDesign.kt`؛ کارت‌های همهٔ صفحه‌های بالا |
| M5-2 خطوط نرم | نقش‌های `*Border` پالت‌ها که رنگ حاشیهٔ سنگین CSS داشتند (تیره #39414D/#46515F/#3F4A57/…، روشن #C8D5DE/#C3D1DB/…) ⇒ تیره ۹٪ سفید (`0x17FFFFFF`)، روشن ۱۲٪ سرمه‌ای (`0x1F0F2A3A`)؛ رنگ‌های خطا/فعال/وضعیت دست نخوردند | همهٔ `*Palette.kt`/`*Colors.kt` جز خانه، قفل، اجرای اول |
| M5-3 دکمه‌ها | دکمه‌های اصلی به سبک دکمهٔ ثبت UI-M1: `appButtonSurface` (گرادیان عمودی ۱۰٪ و سایهٔ نرم هم‌رنگ، بی حاشیه) با همان اندازه؛ پنجره‌های تأیید «بله/انصراف» با `AppButton` (Primary/Secondary «تُنال»)؛ دکمهٔ «تأیید» صفحه‌کلید مبلغ با سایهٔ هم‌رنگ و بی حاشیه؛ دکمهٔ ثبت فرم همان `AppButton` | `components/AppButton.kt`؛ پروفایل، تنظیمات (اعلان‌ها/امنیت)، پشتیبان، سال مالی، فرم وام، فرم پروژه/عضو، ویجت‌های خانه، رسید برگشت وجه، پرداخت جایگزین چک، پیامبانک، دوره‌ای/میانبر |
| M5-4 «ریال» | `LocalAmountStyling` پیش‌فرض روشن: «ریال» ۸۲٪ و کم‌رنگ‌تر از عدد و «۰ ریال» کم‌رنگ در هر `WebText` همهٔ صفحه‌ها (پیش‌تر فقط خانه)؛ ارقام متناسب همان قاعدهٔ ۲۱ | `home/HomeDesign.kt` |
| M5-5 دستگیرهٔ برگه | دستگیرهٔ برگهٔ بازهٔ گزارش رنگ پررنگ قبلی را نگه داشت (نقش `SheetBorder` نرم شد) | `reports/ReportsComponents.kt` |
| **N19** نوار تراز سند مرکب | به‌جای جعبهٔ «تراز حسابداری سند» با «مجموع سرفصل‌ها/مجموع بانک/صندوق/وضعیت» زیر هم و نیمهٔ خالی: یک نوار باریک — تراز ⇒ سبز «⚖ سند تراز است ✓»؛ ناتراز با اختلاف ⇒ کهربایی «اختلاف X ریال» + «سرفصل‌ها بیشتر»/«بانک/صندوق بیشتر»؛ ناتراز بی اختلاف (ردیف ناقص یا هر دو جمع صفر) ⇒ «ناتراز». جمع‌ها حذف شدند (سربرگ هر بخش «جمع: …» دارد). منطق فعال/غیرفعال دکمهٔ ثبت و اعتبارسنجی (`CompoundDocumentRules`، `balance.balanced`) دست نخورد | `AddTransactionFormatter.compoundStrip`، `CompoundFormUi(stripText, stripSide)`، `DocumentFormSections.BalancePanel` |

**اصلاح‌های این برش (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B195** | نشان «تراز شد (مبلغ)» کنار عنوان «تراز حسابداری سند» در ردیف `flex justify-between` | با مبلغ بلند (مثلاً «تراز شد (۷,۰۰۰,۴۵۰ ریال)») نشان در پهنای گوشی بریده می‌شد و سه جمع در ستون باریک راست نیمهٔ جعبه را خالی می‌گذاشتند | N19: نوار تک‌سطری با متن کوتاه («سند تراز است ✓» یا «اختلاف X ریال» + طرف بزرگ‌تر)؛ مبلغ کامل دیگر در نشان نیست |
| **B196** | دکمه‌های پنجرهٔ تأیید بومی (`hn` شبیه `window.confirm`) سفید/آبی ثابت: «انصراف» `#FFFFFF` با حاشیهٔ `#D1D5DB` و متن `#374151` | رنگ بی مقدار تیره: در تم تیره روی کارت `#1F2937` یک دکمهٔ سفید درخشان می‌نشست (در حساب‌ها، چک‌ها و پیامبانک) | `HnButton` ⇒ `AppButton` (اصلی آبی پُر با سایهٔ نرم، انصراف «تُنال» آبی کم‌رنگ) که در هر دو تم خواناست؛ اندازه همان ۴۴dp |

**آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد):** تازه: `CompoundStripTest` (N19: تراز، ناتراز با هر دو طرف، ناتراز بی اختلاف)، `tests/native-ui-design-sample-5.test.cjs`
(بررسی منبع: کمک‌کننده‌های سطح نرم، نبود رنگ حاشیهٔ سنگین در نقش‌های `*Border` پالت‌ها، `softCard` در همهٔ صفحه‌ها، دکمه‌ها، N19، قفل/اجرای اول و ریالی بودن).
به‌روز: `DocumentFormViewModelTest` (متن نوار تراز و ناتراز بی اختلاف)، `DocumentFormScreenshotTest` (نوار به‌جای جعبه؛ «مجموع …» نباید باشد)، پیکسل‌های
سطح کارت روشن که سفید شدند (پروفایل، سال مالی، دسترسی‌ها، انتخابگر حساب) و پیکسل دکمهٔ ذخیرهٔ پروفایل با کسر گرادیان — با همان رواداری.

**بررسی‌های فقط روی گوشی:** سایهٔ کارت‌ها در دو تم روی هر صفحه، خوانایی خطوط ۹٪/۱۲٪ فیلدها، دکمه‌های «بله/انصراف»، نوار تراز سند مرکب.
شمارهٔ بعدی B: **B197**.

## نمونهٔ طراحی ۶ (UI-M6؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ساعت ۱۱:۴۱) — B197 (N21)، B198 (N23) و N22

دامنه: سه بند تست گوشی. منطق حسابداری، کلیدهای ذخیره‌سازی، `hesabno:currency`، چیدمان/ترتیب/متن/رفتار صفحه‌ها (جز آنچه زیر آمده) دست نخوردند.

**اصلاح‌های این برش (قالب: WebView / چرا باگ / Native):**

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B197** (N21) | قاعدهٔ ثابت مالک (099/182): کد حساب هیچ‌جا نشان داده نمی‌شود — 099 برگ‌های «کد …»/«کد ریشه …»/«کدینگ سرفصل: …» را پنهان و «N حساب تفصیلی/زیرمجموعه» را «تفصیلی N» می‌کند؛ 182 کد زیرحساب‌ها را از متن/گزینه‌ها می‌برد و نشان‌های کد کنار نام را پنهان می‌کند. ولی «کد X» سرفصل بی‌والد در «سرفصل حساب‌ها» (برگ با آیکون)، نشان «کد: X» فرم حساب، «(۲۰۰۳)»/«(۳۰۰۲)» ردیف‌های بی حساب ترازنامه و برچسب‌های بی‌مقدار («کد • ۰ زیرمجموعه») دیده می‌ماندند | Native برگردان مستقیم DOM پیش از 099/182 را داشت: کد در ردیف‌های سند مرکب (مثلاً «میلی گلد 140506»، «سود/زیان فر… 51205») کنار نام نشسته بود و نام را می‌برید؛ کد در فرم حساب، دوره‌ای، کارت‌ها/ردیف‌ها/پنجرهٔ «گزارش مانده ها»، ترازنامه و انتخابگر «خلاصه گزارش مالی» هم دیده می‌شد — خلاف قاعدهٔ «هرگز» | کد فقط دادهٔ داخلی (و پشتیبان/خروجی فایل). کمک‌کنندهٔ مشترک `core/format/AccountCodeDisplay` (`visible`: برچسب کد ⇒ پنهان، شمارش N ≥ ۱ ⇒ «تفصیلی N»؛ `detailCount`). جاهای برداشته‌شده: (۱) ردیف‌های مبدأ/مقصد سند مرکب (`DocumentFormSections.LegRow`، `CompoundLegUi.code` حذف) — نام همهٔ پهنا را می‌گیرد؛ (۲) «سرفصل حساب‌ها» «کد X» سرفصل بی‌والد (`AccountsFormatter.detail` فقط «تفصیلی N»)؛ (۳) نشان «کد: X» سربرگ فرم تعریف/ویرایش حساب (`AccountFormScreen`، `AccountFormUiState.codeText` حذف)؛ (۴) «کد N» جعبه‌های حساب فرم دوره‌ای (`RecurringOverlays.AccountBox`، ارتفاع ۶۱٫۳ ⇒ ۵۰٫۸)؛ (۵) «گزارش مانده ها»: نشان «کد X» کارت‌های سرفصل، «کدینگ سرفصل: X» سربرگ ریز، نشان کد ردیف‌ها/زیرحساب‌ها و سربرگ پنجرهٔ ریز اسناد (`BalancesScreen`، `CodeBadge`/`FlexShrinkRow` حذف؛ «N زیرمجموعه» ⇒ «تفصیلی N»)؛ (۶) ترازنامهٔ آزمایشی و پنجرهٔ سرگروه/زیرحساب: «(کد)» (`TrialBalanceScreen`، `TrialLineUi.code` همیشه null)؛ (۷) انتخابگر «خلاصه گزارش مالی»: زیرعنوان «کد X» و «کد X • ۰ زیرمجموعه» (`FinancialSummaryViewModel` + نکشیدن متن خالی)؛ (۸) «هزینه‌ها و درآمدها» شمارش دونات «N حساب تفصیلی» ⇒ «تفصیلی N». انتخابگر حساب (`AccountPickerSheet`)، چک‌ها، وام‌ها، بودجه، صورتحساب‌ها، خانه و سال مالی کد نشان نمی‌دادند (بررسی شد). جست‌وجو با کد مثل WebView می‌ماند. **خروجی‌ها مثل WebView:** فایل‌های Excel/PDF «گزارش مانده ها»/«ترازنامه آزمایشی» و اکسل پشتیبان ستون «کد حساب» را مثل `X$`/`q$`/`Z$` نگه می‌دارند (محتوای فایل، نه صفحهٔ برنامه؛ 099/182 فقط DOM صفحه را عوض می‌کنند) |
| **B198** (N23) | 214: لمس فیلد مبلغ ⇒ `dismissNativeKeyboard` (blur همهٔ input/textarea و `virtualKeyboard.hide`) و فیلد `readonly` + `inputmode=none`؛ فوکوس یک فیلد متنی دیگر هنگام باز بودن صفحه‌کلید مبلغ ⇒ `hideKeyboard(false, true)` (صفحه‌کلید مبلغ بسته، پیش‌نویس دور، صفحه‌کلید سیستم می‌ماند) | فیلد مبلغ Native قابل‌ویرایش نیست، ولی باز شدن صفحه‌کلید مبلغ فوکوس فیلد شرح را برنمی‌داشت: صفحه‌کلید سیستم روی صفحه‌کلید برنامه باز می‌ماند (دو صفحه‌کلید) | `ui/components/KeypadImeGuard` (`clearFocus(force)` + `LocalSoftwareKeyboardController.hide`) و `Modifier.closeKeypadOnTextFocus` (گذر «بی فوکوس ⇒ فوکوس» هر فیلد متنی ⇒ بستن صفحه‌کلید مبلغ) در همهٔ میزبان‌های `AmountKeypadPanel`: فرم ثبت/ویرایش (ساده، مرکب، چک)، فرم حساب (ماندهٔ اولیه؛ از «سرفصل حساب‌ها» و از انتخابگر حساب فرم سند)، بودجه، وام/پرداخت قسط/قرعه‌کشی، دوره‌ای/میانبرها. چک‌ها صفحه‌کلید مبلغ ندارند |

**تغییر بصری تأییدشدهٔ مالک (بیرون از هم‌ارزی WebView):**

| بند | چه | کجا |
|---|---|---|
| **N22** | منوی «پیشرفته» گزارش‌ها و «بیشتر» در تم تیره سنگین بودند (قاب حاشیه‌دار دربرگیرنده دور ردیف‌های حاشیه‌دار، کاشی آیکون با گرادیان و حلقهٔ رنگی ۳۰٪، نقطهٔ سفید ۳۰٪ بالای هر آیکون که فقط تزئین `absolute top-1 right-1` بود و معنایی نداشت). اکنون در **هر دو تم**: بی قاب دربرگیرنده، هر ردیف کارت نرم جدا (`softCard`: تیره #19202A + خط ۹٪ + سایهٔ نرم؛ روشن سفید با سایه) با فاصلهٔ ۷٫۵dp، کاشی آیکون فقط ته‌رنگ هم‌خانوادهٔ آیکون (منو ۱۴٪/۱۲٪، «بیشتر» `0x1FCBD5E1`/`0x1A475569`؛ شکلک 👥 بی حاشیه)، نقطه حذف، «‹» کم‌رنگ‌تر (۶۰–۷۰٪). حالت «ساده» گزارش‌ها قاب دربرگیرنده نداشت (کارت‌های UI-M5) و دست نخورد. ترتیب، متن و لمس‌ها همان | `reports/AdvancedReportsMenu.kt`، `ReportsExtrasPalette.kt`، `more/MoreScreen.kt`، `MorePalette.kt` |

**آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد):** تازه: `AccountCodeDisplayTest` (برچسب‌های کد پنهان، «تفصیلی N»، متن‌های دیگر دست‌نخورده)، `KeypadImeGuardTest` (Robolectric: باز شدن صفحه‌کلید مبلغ فوکوس شرح را برمی‌دارد و خودش را نمی‌بندد؛ فوکوس شرح صفحه‌کلید مبلغ را می‌بندد)، `tests/native-ui-m6.test.cjs` (هیچ صفحه‌ای کد نمی‌کشد، خروجی/پشتیبان مثل WebView، نگهبان در همهٔ میزبان‌ها، N22)، پیکسل سطح کارت منوی پیشرفته (تیره #19202A / روشن سفید، بیرون کارت زمینهٔ صفحه). به‌روز با همان سخت‌گیری: انتظارهای «کد …» ⇒ `assertDoesNotExist`/`assertNull`/نبودن در وضعیت (حساب‌ها، فرم حساب، دوره‌ای، مانده‌ها، ترازنامه/خانواده، خلاصهٔ مالی)، «۱ زیرمجموعه»/«۲ حساب تفصیلی» ⇒ «تفصیلی ۱»/«تفصیلی ۲» (برابر fixture WebView در `ExpenseIncomeRulesTest`)، پیکسل کنار سرتیتر «بیشتر» تیره (قاب #202833 ⇒ زمینهٔ صفحه #0B111A، مثل روشن).

**بررسی‌های فقط روی گوشی:** فرم سند مرکب با نام‌های بلند (بی کد، کامل یا با «…» فقط در انتهای نام)؛ باز کردن صفحه‌کلید مبلغ پس از نوشتن شرح (صفحه‌کلید سیستم بسته می‌شود) و لمس شرح با صفحه‌کلید مبلغ باز (فقط صفحه‌کلید سیستم)؛ «گزارش‌ها › پیشرفته» و «بیشتر» در دو تم.
شمارهٔ بعدی B: **B199**.

## نمونهٔ طراحی ۷ (UI-M7؛ تأیید مالک ۲۰۲۶-۱۲-۳۱، دو بند «۱» و «۷») — B199 پشتیبان خودکار روزانه (قابلیت تازه) و B200–B203 بستن شکاف‌های UI-M5

دامنه: (۱) قابلیت تازهٔ مالک — **پشتیبان خودکار روزانهٔ محلی** (بیرون از هم‌ارزی WebView؛ WebView هیچ پشتیبان خودکاری نداشت)؛ (۷) شکاف‌های
دیداری شناخته‌شدهٔ UI-M5 (فقط ظاهر). منطق حسابداری، کلیدهای ذخیره‌سازی دادهٔ کاربر، قالب پشتیبان JSON، چیدمان/ترتیب/متن بخش‌های موجود و
`hesabno:currency` دست نخوردند. قفل شروع و اجرای اول رنگ و متن خودشان را نگه داشتند. هیچ APK ساخته یا فرستاده نشد (دستور مالک «نساز»).

### B199 — پشتیبان خودکار روزانه (قابلیت تازهٔ تأییدشدهٔ مالک)

| B | WebView | چرا (کمبود) | Native |
|---|---|---|---|
| **B199** | فقط پشتیبان دستی (JSON/اکسل/درایو با لمس کاربر)؛ هیچ نسخهٔ خودکاری | کاربری که فراموش می‌کند پشتیبان بگیرد با خرابی/حذف اشتباه همه‌چیز را از دست می‌دهد | روزی یک بار همان متن JSON دکمهٔ «دانلود فایل پشتیبان (JSON)» (`BackupWriteRepository.manualBackup`، همان پاکت/قالب ⇒ بازیابی موجود آن را می‌خواند) در حافظهٔ خصوصی برنامه، ۷ فایل آخر |

- **زمان‌بندی:** `nativeapp/AutoBackupWorker` = کار دوره‌ای ۲۴ ساعتهٔ WorkManager (`enqueueUniquePeriodicWork`، `KEEP`، بی شرط شبکه/شارژ؛ پس از
  روشن شدن دوبارهٔ گوشی هم می‌ماند) + **جایگزین هنگام باز شدن برنامه** (`NativeAppActivity.onResume` ⇒ `onAppOpened` روی `reminderScope` IO) وقتی ۲۴
  ساعت از آخرین پشتیبان خودکار گذشته باشد. کار روزانه با فاصلهٔ ≥ ۲۰ ساعت (کار دوره‌ای اندروید گاهی کمی زودتر می‌رسد؛ یک فایل در هر روز می‌ماند)؛
  ساعت عقب‌رفته ⇒ اجرا. WorkManager فقط وابستگی `nativeAppImplementation`/`releaseImplementation` است (debug و آزمون‌های Robolectric بی آن).
  پیش‌نمایش debug زمان‌بندی نمی‌کند؛ فقط بخش صفحه را دارد (پوشهٔ جدای `auto-backups-preview`).
- **قاعده‌ها (`domain/usecase/backup/AutoBackupRules`):** نام `mymoney-auto-1405-10-10.json` با تاریخ شمسی تهران (`BackupStamp.shamsiDate`)؛ اجرای
  دوباره در همان روز همان فایل را تازه می‌کند؛ نگه‌داری ۷ فایل تازه‌تر با ترتیب تاریخ درون نام (`retentionVictims`)؛ فایل‌های دیگر پوشه هرگز
  خوانده/حذف نمی‌شوند. `AutoBackupUseCase.runIfDue`: کلید خاموش ⇒ هیچ؛ اجرای اول تمام‌نشده (`OnboardingRules.launch(...) != NONE`، بی نوشتن) ⇒
  هیچ؛ پایگاه خالی (۰ سرفصل و ۰ سند) ⇒ هیچ؛ نوشتن اتمی (`.tmp` ⇒ تغییر نام، `AutoBackupFileRepositoryImpl` روی IO)؛ قفل `Mutex` میان کار روزانه
  و باز شدن برنامه. هیچ نوشتنی در دادهٔ کاربر: نه `hesabno:last_backup_date`، نه بایگانی «فایل‌های خروجی»، نه `hesabno:currency`، نه `kv_store`.
- **حالت فقط در `device_preferences`** (`auto_backup_enabled` نبود = روشن، `auto_backup_last_ts`، `auto_backup_last_label`) — بیرون از پشتیبان JSON،
  پس بازیابی یک پشتیبان، کلید و زمان پشتیبان خودکار این گوشی را عوض نمی‌کند.
- **صفحه («پشتیبان‌گیری» › پایان زبانه):** بخش تازهٔ «پشتیبان خودکار» پس از کارت «ریست برنامه» (بخش‌های بالا و ترتیبشان دست نخوردند): کارت نرم
  (`softCard`)، آیکون `HardDrive`، توضیح «هر روز یک نسخهٔ کامل JSON در حافظهٔ گوشی ذخیره می‌شود؛ ۷ نسخهٔ آخر نگه داشته می‌شوند.»، کلید روشن/خاموش
  (روشن کردن، اگر موعد است، همان لحظه پشتیبان امروز را می‌گیرد)، «آخرین پشتیبان خودکار: …» یا «هنوز پشتیبان خودکاری گرفته نشده است»، و هر فایل
  با برچسب روز («امروز»/«دیروز»/«سه‌شنبه، ۹ دی ۱۴۰۵») و اندازه، دو دکمهٔ ثانویهٔ تُنال: **«بازگردانی»** = همان مسیر «انتخاب فایل پشتیبان از دستگاه»
  (آنالیز ⇒ زبانهٔ بازیابی ⇒ انتخاب جایگزینی/ادغام ⇒ پرسش تأیید ⇒ بازیابی و شروع دوباره) و **«ذخیره / اشتراک»** = همان پنجرهٔ ذخیرهٔ سیستم دکمهٔ JSON
  (`BackupRequest.SaveJson`؛ درایو، Downloads، …) بی ثبت «آخرین پشتیبان‌گیری کامل» و بی رکورد بایگانی. اشتراک‌گذاری مستقیم (`ACTION_SEND`) ساخته
  نشد چون برنامه FileProvider ندارد؛ پنجرهٔ ذخیرهٔ سیستم همان سازوکار موجود است.

### شکاف‌های UI-M5 (B200–B203، فقط ظاهر)

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B200** | «ریال» هم‌اندازه و هم‌رنگ عدد (WebView سبکی برای واحد ندارد) | UI-M5 «ریال» کوچک‌تر/کم‌رنگ‌تر را فقط در `WebText` مشترک داشت؛ کمک‌کننده‌های متن هر صفحه (`CardText` بودجه/تراکنش‌ها، `WrapText` چک/وام، `FT` سال مالی/پشتیبان/خروجی‌ها، `T` پروژه‌ها/دوره‌ای، `Para`/`LinePara`/`Txt`/`Text1`/`WrapTitle`/`DialogText`) «ریال» پررنگ می‌کشیدند ⇒ دو سبک در یک صفحه | `amountStyled`/`styledAmounts` (`home/HomeDesign.kt`): هر «ریال» پس از رقم (حتی وسط متن) ۸۲٪ اندازه، وزن ۵۰۰، کدری ۷۲٪؛ متنی که فقط مبلغ صفر است رنگ صفر تم. متن همان متن ViewModel. قفل و اجرای اول `LocalAmountStyling = false` |
| **B201** | — | ریشهٔ بیشتر صفحه‌ها `LocalHomePalette` نمی‌داد ⇒ پیش‌فرض پالت **تیره** ⇒ «۰ ریال» در تم روشن خاکستری تیرهٔ `#5F6B7A` (رنگ صفر تم تیره) به‌جای خنثای تأییدشدهٔ روشن `#9AA6B2` (D4، UI-M2) | ریشهٔ هر صفحه/لایه (`homePaletteFor(p.isLight)`): حساب‌ها و فرم حساب، انتخابگر حساب، بودجه و فرم/مدل، چک‌ها و پنجره‌ها، وام‌ها/فرم/پنجره‌ها، پیامبانک، دوره‌ای و لایه‌ها، سال مالی، خروجی‌ها، پروژه‌ها، تنظیمات و پنجره‌ها، پروفایل، دسترسی‌ها، نمونهٔ پیامک، ویجت‌های خانه، پشتیبان‌گیری. رنگ صفر: روشن `#9AA6B2`، تیره `#5F6B7A` (همان `HomePalette.AmountMuted`) |
| **B202** | برگه‌های فیلتر با حاشیه‌های سنگین CSS (`#39414D`/`#C8D5DE`)، کادر آبی بومی Chromium (`#0075FF`) و دکمه‌های تخت | UI-M5 فقط خطوط فیلدها را نرم کرده بود؛ جداکننده‌ها، دستگیرهٔ تقریباً نامرئی روشن (`#F8FAFC` روی `#EEF3F6`)، دکمهٔ «اعمال فیلتر» تخت، «فیلتر پیشرفته» حاشیه‌دار، کادر پیوست آبی کرومیوم و قاب/تراشه‌های حاشیه‌دار «تنظیمات پیشرفته صورتحساب» و «فیلتر بازه زمانی» ترازنامه با بقیهٔ برگه‌های تأییدشده نمی‌خواندند | **سبک برگهٔ تأییدشده:** سطح روشن سفید (مثل انتخابگر تاریخ)، تیره همان `#181B20`/`#121519`؛ جداکننده‌ها و دستگیره نرم (۹٪ سفید / ۱۲٪ سرمه‌ای؛ دستگیره ۲۰٪/۱۸٪)؛ فیلدها/ردیف‌ها زمینهٔ `#1E242D`/`#F3F6F9` با خط نرم؛ کادر «فقط دارای پیوست» همان کادر انتخاب سبز برگه؛ «اعمال فیلتر» `appButtonSurface` (گرادیان + سایهٔ نرم)؛ «فیلتر پیشرفته» تُنال بنفش بی حاشیه؛ برگهٔ «تنظیمات پیشرفته صورتحساب» و «فیلتر بازه زمانی» `softCard` با خط نرم، تراشهٔ فعال پُر بی حاشیه، غیرفعال با خط نرم، «تایید و مشاهده» `appButtonSurface`. اندازه‌ها و ترتیب همان |
| **B203** | دکمه‌های «انصراف»/«بازگشت»/«بستن»/«تغییر مسیر»/«قطع» خاکستری تخت یا حاشیه‌دار | UI-M5 فقط دکمه‌های اصلی و پنجره‌های تأیید `hn` را به سبک تازه برد؛ دکمه‌های ثانویهٔ دیگر سبک قدیم ماندند (و «انصراف» سال مالی با سطح دکمهٔ اصلی خاکستری و سایه) | سبک ثانویهٔ تأییدشده (`AppButtonKind.Secondary` = `appButtonTonal`: ته‌رنگ ۱۴٪ هم‌رنگ متن، بی حاشیه، بی سایه) با همان اندازه و رنگ متن: پنجرهٔ حذف حساب، «بستن» پیوست فرم سند، «انصراف» PIN و پنجرهٔ ریست پشتیبان، «تغییر مسیر»/«قطع» درایو، مدل ۵۰-۳۰-۲۰ بودجه (و «تولید و اعمال خودکار» با سطح اصلی)، «انصراف»/«بازگشت» چک، حذف‌همهٔ خروجی‌ها، سه «انصراف» سال مالی، تأیید وام، فرم الگوی پیامبانک، میانبر و حذف میانبر دوره‌ای، انتخابگر خلاصهٔ مالی، انتخابگر بازهٔ گزارش (و «تأیید و اعمال بازه» با سطح اصلی)، `SecondaryButton` پنجره‌های تراکنش |

**آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد):** تازه: `AutoBackupRulesTest` (نام فایل، نگه‌داری ۷ و مرز سال، تصمیم کار روزانه ۲۰h/باز شدن ۲۴h/ساعت عقب،
پیش‌فرض روشن، پایگاه خالی)، `AutoBackupUseCaseTest` (همان متن JSON دستی، یک فایل در روز، ۷ فایل آخر، خاموش/اجرای اول/پایگاه خالی، نام‌های بیگانه
هرگز خوانده/حذف نمی‌شوند، هیچ تماس `recordManualBackup`/`markBackupDate`)، `tests/native-ui-m7.test.cjs` (بررسی منبع B199–B203).

**بررسی‌های فقط روی گوشی:** (۱) پس از نصب و اجرای اول، فردا بخش «پشتیبان خودکار» یک فایل دارد (یا باز کردن برنامه پس از ۲۴ ساعت)؛ (۲) خاموش کردن
کلید ⇒ فایل تازه‌ای ساخته نمی‌شود؛ روشن کردن ⇒ اگر امروز نبود، همان لحظه؛ (۳) «بازگردانی» ⇒ پیش‌نمایش آنالیز و پرسش تأیید مثل فایل دستگاه؛
(۴) «ذخیره / اشتراک» ⇒ پنجرهٔ ذخیرهٔ سیستم؛ (۵) «ریال» کم‌رنگ و «۰ ریال» خاکستری روشن در بودجه، چک‌ها، وام‌ها، سال مالی، ترازنامه در تم روشن؛
(۶) برگهٔ فیلتر تراکنش و فیلتر پیشرفته، تنظیمات صورتحساب و «فیلتر بازه زمانی» در دو تم؛ (۷) دکمه‌های «انصراف» تُنال.
شمارهٔ بعدی B: **B204**.

## کارایی N25 (B204–B206؛ گزارش مالک «کند شدن صفحه‌ها با دادهٔ بزرگ») + سطر سازنده در «بیشتر» (تأیید مالک ۲۰۲۶-۱۲-۳۱ ۱۷:۴۱/۱۷:۴۳)

دامنه: فقط زمان باز شدن و روانی صفحه‌ها؛ **هیچ عدد، قاعدهٔ حسابداری، متن، چیدمان دادهٔ بارگذاری‌شده یا طرح پایگاه داده عوض نشد** (Room همان نسخهٔ ۴؛
بی migration، بی index تازه؛ `maymoney.db` کاربر دست نمی‌خورد). روش: محک JVM `perf/ScreenOpenBenchmarkTest` (Robolectric، همان ViewModelها و
use caseهای برنامه روی پایگاه Room واقعی) با پشتیبان ساختگی `perf/SyntheticLedgerGenerator` (×۱ = ۱۰۰۰ سند و صدها سرفصل؛ ×۵؛ ×۲۰ = ۲۰٬۰۰۰ سند) و
یک بار محلی با پشتیبان واقعی مالک («پارمیس»؛ فقط بیرون از مخزن، هیچ دادهٔ آن commit نشد). رشتهٔ اصلی با `perf/FakeMainDispatcher` اندازه گرفته
می‌شود: «کل رشتهٔ اصلی» = جمع زمان کار روی آن، «بلندترین بلوک» = طولانی‌ترین تکهٔ پیوسته (همان چیزی که قاب‌ها را می‌اندازد)، «تا محتوا» =
از کنش تا انتشار وضعیت. عددها میلی‌ثانیهٔ JVM روی ماشین ساخت‌اند (نه گوشی)؛ نسبت‌ها معنادارند، نه مقدار مطلق.

### جدول پیش/پس (ms؛ «اصلی» = کل رشتهٔ اصلی / بلندترین بلوک)

| صفحه / کنش | داده | پیش: اصلی | پیش: تا محتوا | پس: اصلی | پس: تا محتوا |
|---|---|---:|---:|---:|---:|
| صورتحساب حساب — «همهٔ زمان‌ها» | پارمیس | 35 / **35** | 37 | 0 / **0** | 32 |
| ترازنامهٔ آزمایشی — باز شدن | پارمیس | 25 / **24** | 45 | 0 / **0** | 47 |
| خانه — باز شدن | پارمیس | 17 / 4 | 56 | 1 / 1 | 49 |
| گزارش مانده‌ها — باز شدن | پارمیس | 12 / 11 | 34 | 0 / 0 | 27 |
| گزارش هزینه و درآمد — باز شدن | ×۲۰ | **13,536 / 13,534** | 13,583 | **0 / 0** | **90** |
| ترازنامهٔ آزمایشی — باز شدن | ×۲۰ | 1,147 / 1,144 | 1,766 | 0 / 0 | 1,066 |
| گزارش مانده‌ها — باز شدن | ×۲۰ | 291 / 290 | 917 | 0 / 0 | 739 |
| صورتحساب حساب — انتخاب پرتراکنش‌ترین بانک | ×۲۰ | 232 / 232 | 850 | 0 / 0 | 657 |
| صورتحساب حساب — «همهٔ زمان‌ها» | ×۲۰ | 354 / 354 | 363 | 0 / 0 | 183 |
| خانه — باز شدن (همهٔ کارت‌ها و ویجت‌ها) | ×۲۰ | 288 / 231 | 1,155 | 2 / 1 | 954 |
| گزارش ساده/ماهانه — باز شدن | ×۲۰ | 19 / 13 | 61 | 1 / 0 | 63 |
| ریز سرفصل — باز شدن | ×۲۰ | 25 / 13 | 139 | 0 / 0 | 134 |
| اعضای خانواده و پروژه‌ها — باز شدن | ×۲۰ | 31 / 29 | 647 | 0 / 0 | 680 |
| تراکنش‌ها — صفحهٔ اول (۳۰ ردیف) | ×۲۰ | 103 / 82 | 209 | 113 / 89 | 203 |

«پیش» = پیش از N25 (`PERF_BACKGROUND=0`، ۳ بار)؛ «پس» = head این برش (۳ بار). «تا محتوا»ی باقی‌مانده در ×۲۰ (خانه ~۱ ثانیه، ترازنامه ~۱٫۱، مانده‌ها ~۰٫۷) دیگر رشتهٔ اصلی را نمی‌گیرد: حرکت ورود صفحه روان است و تا رسیدن
داده اسکلت درخشان کشیده می‌شود (B206؛ خانه از D7). اجزای آن در ×۲۰: خواندن همهٔ اسناد از Room و نگاشت آن‌ها (~۶۵۰ms، مشترک ترازنامه/مانده‌ها/
صورتحساب)، جمع‌های SQL کارت بالای خانه (۵۶۶ms — `GROUP BY` روی همهٔ اسناد؛ index تازه این پیمایش کامل را کوتاه نمی‌کند و migration طرح پایگاه می‌خواهد)،
نوارهای دسته‌بندی خانه (۲۸۸ms)؛ و صفحهٔ اول فهرست تراکنش‌ها در محک (۱۱۳ms روی رشتهٔ اصلی در ×۲۰، مثل پیش — قالب‌بندی ردیف‌ها هنگام گردآوری Paging در محک؛ در پارمیس ۱۰ms). **تصمیم:** در N25 دست نخوردند (هیچ‌کدام «چند تغییر کوچک» نیست و دو تای اول به طرح/خواندن پایگاه می‌رسند)؛ اسکلت
پوشششان می‌دهد. اگر مالک روی گوشی باز هم کندی دید، برش بعدی: جمع‌های تجمیعی ذخیره‌شده (summary table) با migration غیرمخرب، نه index خالی.

### B204–B206

| B | WebView | چرا باگ بود | Native |
|---|---|---|---|
| **B204** | همهٔ محاسبهٔ گزارش‌ها درون رندر React روی تنها رشتهٔ JS (WebView رشتهٔ پس‌زمینه‌ای برای آن ندارد) | Native پیش از N25 همان الگو را بازتولید کرده بود: ViewModelها کار سنگین (خواندن همهٔ اسناد، ساختن گزارش، قالب‌بندی ردیف‌ها) را در `viewModelScope` روی رشتهٔ اصلی می‌کردند (Room فقط خود کوئری را به IO می‌برد) ⇒ با دادهٔ بزرگ قاب‌های حرکت ورود صفحه می‌افتاد (پارمیس: بلوک‌های ۳۵ و ۲۴ms = ۲ و ۱٫۵ قاب)؛ و چند مسیر الگوریتمی درجهٔ دو داشتند: «گزارش هزینه و درآمد» برای هر ردیف تفکیک سهم همهٔ اسناد ماه را از نو می‌ساخت و هر جست‌وجوی سرفصل خطی بود (ردیف × سند × سرفصل ⇒ ×۲۰: **۱۳٫۵ ثانیه** یخ‌زدگی کامل)، و `AccountContext.buildAll` برای هر حساب همهٔ حساب‌ها را می‌پیمود و نام هر کدام را از نو نرمال می‌کرد (n²) | `ui/state/BackgroundWork`: یک خط پس‌زمینهٔ **تک‌رشته‌ای** (`Dispatchers.Default.limitedParallelism(1)`) که میزبان (`NativeMigrationPreviewActivity.onCreate`، پیش از ساختن هر ViewModel) نصب می‌کند؛ ViewModelهای خانه (و صورتحساب تمام‌صفحهٔ خانه)، تراکنش‌ها (`flowOn`)، ترازنامه، مانده‌ها، صورتحساب، هزینه/درآمد، گزارش‌ها/ریز سرفصل و اعضا/پروژه‌ها وضعیت تازه را در `BackgroundWork.run` می‌سازند و فقط انتشار روی رشتهٔ اصلی است؛ وضعیت نمایش پیش از پرتاب کار عکس گرفته می‌شود و دادهٔ خوانده‌شده فقط پس از کار **لغونشده** و روی رشتهٔ اصلی نگه داشته می‌شود (بارگذاری کهنه پس از `reload` جای دادهٔ تازه را نمی‌گیرد). بی نصب (آزمون‌های JVM) همان اجرای هم‌زمان پیشین. الگوریتم: `ExpenseIncomeRules` نمایهٔ درهم سرفصل‌ها فقط درون `report` (همان «اولین منطبق به ترتیب لیست») و سهم هر سند یک بار برای همهٔ تفکیک‌ها؛ `AccountContext.buildAll` با نقشه‌های «شناسهٔ پیوند → جمع» و «نام → جمع» — خروجی‌ها بیت‌به‌بیت همان (`N25EquivalenceTest`) |
| **B205** | — (WebView با هر تغییر وضعیت رندر را از نو اجرا می‌کند) | ترازنامه و گزارش مانده‌ها با **هر** کنش (هر حرف جست‌وجو، باز کردن ردیف، بستن برگه) همهٔ اسناد را از نو می‌پیمودند (×۲۰: ~۱ ثانیه برای هر حرف) | گزارش ترازنامه و مانده‌های هر (دادهٔ بارگذاری‌شده، بازه) یک بار ساخته و نگه داشته می‌شود (کلید = همان شیء داده + بازه؛ `reload` پس از ذخیره/حذف سند دادهٔ تازه ⇒ کش تازه)؛ جست‌وجو/باز کردن فقط فیلتر و قالب‌بندی |
| **B206** | دادهٔ همگام از `localStorage` ⇒ صفحه بی مکث پر کشیده می‌شود | در Native دادهٔ صفحه ناهمگام می‌رسد و صفحه‌های گزارش تا آن لحظه **خالی** (فقط زمینه) بودند — با دادهٔ بزرگ تا یک ثانیه صفحهٔ سفید/تیرهٔ بی‌نشانه | `feature/home/ScreenSkeleton` (همان اسکلت درخشان D7 خانه: کارت سربرگ، نوار، کارت ردیف‌ها با چیپ و دو خط) تا رسیدن دادهٔ اول روی ترازنامه، مانده‌ها، هزینه/درآمد، صورتحساب و اعضا/پروژه‌ها؛ پس از رسیدن داده همان چیدمان پیشین بی هیچ جابه‌جایی |

### سطر سازنده در «بیشتر» (افزودهٔ ظاهری تأییدشدهٔ مالک، ۲۰۲۶-۱۲-۳۱ ساعت ۱۷:۴۱، اصلاح ۱۷:۴۳؛ بیرون از هم‌ارزی WebView)

درست زیر سطر نسخه: «Made by Shahab Shahroudbari» — انگلیسی و **LTR** درون چیدمان RTL، ۱۱sp (هم‌اندازهٔ سطر نسخه)، وزن متوسط، رنگ متن ثانویهٔ
معمول تم (`ItemDescription`؛ خوانا، نه کم‌رنگ‌ترین خاکستری)، وسط‌چین، یک خط. فاصلهٔ پایین ۱۵ سطر نسخه به زیر این سطر رفت، پس جای پایین فهرست بی تغییر است.

**آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد):** تازه: `perf/N25EquivalenceTest` (مانده‌های اولیهٔ `buildAll` = حلقهٔ n² پیشین، با سرفصل‌های هم‌نام
بی شناسه؛ گزارش هزینه و درآمد سه ماه = مسیر خطی بی نمایه و بی سهم پیش‌ساخته در تفکیک‌ها، ریزها با تصویر، و روزها؛ ترازنامه پایدار و دفترکل خالص =
جمع‌های SQL)، `perf/ScreenOpenBenchmarkTest` (در CI فقط ×۱ و یک بار — چند ثانیه؛ اندازه‌های بزرگ فقط محلی با `PERF_SCALES=parmis,1,5,20`،
`PERF_RUNS`، `PERF_OUT`، `PERF_PARMIS` و `PERF_BACKGROUND=0` برای «پیش»)، `perf/SyntheticLedgerGenerator`، `perf/FakeMainDispatcher`.

**بررسی‌های فقط روی گوشی:** (۱) باز کردن ترازنامه، مانده‌ها، هزینه/درآمد و صورتحساب «همهٔ زمان‌ها» ⇒ حرکت ورود روان، اسکلت کوتاه، سپس همان
عددهای پیشین؛ (۲) تایپ در جست‌وجوی ترازنامه/مانده‌ها بی مکث؛ (۳) ثبت/حذف سند و بازگشت به گزارش ⇒ عدد تازه (نه کهنه)؛ (۴) «بیشتر» ⇒ «Made by
Shahab Shahroudbari» زیر نسخه، خوانا در دو تم.
شمارهٔ بعدی B: **B207**.

## نمونهٔ طراحی ۸ (UI-M8؛ همهٔ بندها تأیید مالک ۲۰۲۶-۱۲-۳۱) — «پیام بانک» (B207/N26، N27، B208، B209)، راهنمای پیامک همهٔ گوشی‌ها (B210)، قفل (B211–B213)، «فایل‌های خروجی» (B214/N28)

دامنه: ظاهر و رفتار نمایشی شش بخش A–F و دو قابلیت تازهٔ تأییدشده («قفل خودکار»، دکمهٔ قفل خانه). **منطق حسابداری، نوشتن‌های دادهٔ کاربر، قالب
پشتیبان JSON، طرح پایگاه Room و `hesabno:currency` دست نخوردند** (بی migration؛ تنظیم تازه فقط در `device_preferences`). قاعدهٔ UI-M5 «قفل رنگ خودش
را نگه می‌دارد» برای صفحهٔ قفل به دستور مالک کنار رفت. هیچ APK ساخته نشد. Google sign-in، حرکت تغییر تم، به‌روزرسان و افزایش نسخه عمداً دست
نخوردند (کار دستیار بعدی).

### A — صفحهٔ «پیام بانک» (زبانهٔ «صندوق پیامک‌ها»)

| B/N | WebView | چرا باگ/کمبود | Native |
|---|---|---|---|
| **B207 (N26)** | نام حساب منطبق (`span` آبی با `Landmark`) کنار تراشهٔ وضعیت در ردیف پایین `flex justify-between` با سطل و «ثبت تراکنش»، بی `truncate`/`min-w-0`؛ نام بانک بی `truncate` | نام حساب بلند دکمه‌های سطل و «ثبت تراکنش» را تا هیچ می‌فشرد؛ نام بلند بانک در RTL از **آغاز** (سمت راست) بریده می‌شد چون متن بی‌شکست با عرض نامحدود چیده می‌شد | حساب منطبق در **سطر جدای خودش** (آیکون `Landmark` + نام، `weight(1f)`، یک‌سطری، `TextOverflow.Ellipsis` ⇒ «…» در **انتهای** RTL)؛ نام بانک سربرگ هم یک‌سطری با «…»؛ «ثبت تراکنش» `widthIn(min = 118.dp)` و سطل ۳۴dp ثابت |
| **N27** | کارت پیامک آیکون عمومی ساختمان (`Building2`) | بانک پیامک با یک نگاه شناخته نمی‌شد؛ لوگوهای رسمی در خود برنامه بودند | لوگوی رسمی از همان `assets/native/bank-logos.json` (کش انتخابگر بانک ViewModel) با نگاشت **شناسهٔ بانک پردازشگر** (`SmsBankLogos.BY_ID`؛ نام برابر `SmsBankCatalog` ⇒ شناسه ⇒ کلید) و سپس قاعدهٔ `resolveBank` («بانک X» ⇒ X)؛ کاشی سفید ۳۸dp؛ نبود لوگو (مثلاً «بانک شتاب»، ویپاد) ⇒ همان آیکون عمومی هم‌رنگ نوع |
| — (طراحی، بند ۳) | سربرگ: آیکون، نام، تاریخ و دکمهٔ دوتایی «واریز/پرداخت» (`TypeToggle`)؛ متن خام همیشه باز؛ ردیف پایین شلوغ | — | سربرگ = لوگو + نام بانک (یک‌سطری) + زمان نسبی (همان برچسب ۱۰۵: «امروز، …»/«دیروز، …»)؛ مبلغ بزرگ ۲۱sp رنگی (سبز واریز/قرمز برداشت)، «ریال» کوچک و ماندهٔ کوچک؛ **تراشهٔ نوع** فشرده («واریز»/«برداشت»/«نوع؟» با پیکان) که لمسش نوع دیگر را می‌نویسد (همان `onType`)؛ متن خام زیر «متن پیامک» با چِورون چرخان و باز/بسته شدن نرم (`Motion.cardExpand/cardCollapse`؛ حالت باز با کلید پیامک)؛ ردیف پایین: تراشهٔ وضعیت «در انتظار ثبت»/«ثبت شده ✓» (همان لمس)، سطل آیکونی، «ثبت تراکنش» (`appButtonSurface` رنگ نوع) |
| **B208** (بند ۴) | کل صفحه (سربرگ، زبانه‌ها، جست‌وجو، فیلترها، دکمه‌ها و کارت‌ها) یک ستون پیمایشی؛ `windowInsetsPadding(statusBars)` روی صفحه | با چند پیامک، جست‌وجو و فیلترها از دید می‌رفتند؛ پد نوار وضعیت درون صفحه بر خلاف قاعدهٔ ۱۷ (B160/B190) | در زبانهٔ صندوق سربرگ، زبانه‌ها، جست‌وجو، فیلترهای «همه / آماده ثبت / برداشت / واریز» و ردیف دریافت **ثابت**؛ فقط کارت‌ها در `LazyColumn` (`PAYAMBANK_LIST_TAG`) پیمایش می‌شوند؛ زمینهٔ خود صفحه؛ صفحه دیگر نوار وضعیت را دوباره پد نمی‌کند. دو زبانهٔ دیگر مثل پیش |
| **B209** (بند ۵) | «دریافت از گوشی» و «پاک‌سازی» دو ردیف تمام‌عرض جدا؛ پنجرهٔ تأیید پاک‌سازی با دکمهٔ آبی «بله» | دکمهٔ تأیید یک کار پاک‌کنندهٔ برگشت‌ناپذیر رنگ خطر نداشت | یک ردیف: «دریافت از گوشی» پهن + سطل آیکونی فشرده (قرمز)؛ سطل همان پنجرهٔ تأیید را باز می‌کند با **«حذف همه»** قرمز پُر (`AppButtonKind.DestructiveConfirm`) و «انصراف» تُنال؛ پس از تأیید همهٔ پیامک‌ها مثل پیش حذف می‌شوند |
| — (بند ۶) | «شمارهٔ فرستندهٔ بانک» فقط در کارت «پیامک‌ها»ی «مدیریت دسترسی‌ها» (B180) | — | پیوند کوچک «شمارهٔ فرستندهٔ بانک ›» زیر بخش ثابت «پیام بانک» ⇒ همان صفحهٔ آموزش نمونه/فرستنده (`SmsSampleViewModel.open(null)`)؛ از کارت دسترسی برداشته شد |

### B — راهنمای کارت «پیامک‌ها» در «مدیریت دسترسی‌ها»

| B | پیش | چرا باگ بود | Native |
|---|---|---|---|
| **B210** | راهنمای B180 فقط روی گوشی شیائومی/ردمی/پوکو (`isXiaomiFamily`)؛ بقیه هیچ راهنمایی نمی‌دیدند | کاربر سامسونگ (اجازهٔ پیامک خاکستری «تنظیمات محدودشده»، خواب برنامه در پس‌زمینه) راه دریافت پیامک با برنامهٔ بسته را نمی‌یافت | جعبهٔ راهنما روی **همهٔ** گوشی‌ها با دو زبانهٔ «شیائومی / پوکو» و «سامسونگ» (`SmsGuideBrand`)، زبانهٔ آغازین از `Build.MANUFACTURER`/`BRAND` (`SmsGuideText.initialBrand`: سامسونگ ⇒ «سامسونگ»، بقیه ⇒ «شیائومی / پوکو»)، جابه‌جایی با `Motion.stepTransform` و ارتفاع نرم؛ زبانهٔ شیائومی همان سه گام + «تنظیمات برنامه»؛ زبانهٔ سامسونگ سه گام تأییدشدهٔ مالک (اجازهٔ تنظیمات محدودشده، «برنامه‌های هرگز خواب‌نرفته»، باتری «بدون محدودیت») + «تنظیمات برنامه» |

### C — صفحهٔ قفل (PIN)

| B | پیش (برگردان 067) | چرا باگ بود | Native |
|---|---|---|---|
| **B211** | رنگ‌های جدای قفل (سیاه `#0C0A09`)، نماد اثر انگشت بالای لبه، فضای خالی بزرگ میان سربرگ و صفحه‌کلید چسبیده به پایین، کلیدهای مستطیل تمام‌عرض **چسبیده به لبه‌ها**، حلقهٔ فوکوس Chromium روی «۱» تا لمس اول، «بازگشایی با اثر انگشت» نوار تمام‌عرض زیر صفحه‌کلید | ناهم‌خوان با زبان طراحی تأییدشده، شکاف بزرگ، کلید چسبیده به لبه، حلقهٔ سرگردان و نوار اضافه | هر دو تم با زبان طراحی خانه (گرادیان ملایم سربرگ ⇒ بدنهٔ خانه؛ `LaunchLockPalette`)؛ چیدمان متوازن (فضای بالا وزن ۱ و میانی ۰٫۷)؛ نشان برنامه (`ic_launcher`) + «قفل امنیتی برنامه» + زیرعنوان؛ چهار نقطه با پر شدن فنری (`Motion.lockDot`) و رنگ؛ رمز نادرست ⇒ نقطه‌های صورتی، **لرزش افقی** (`Motion.lockShake`) و لرزش لمسی سبک (`AppHaptics.reject`)؛ صفحه‌کلید گرد (≤۷۴dp، حاشیهٔ کناری ≥ ۳۶dp، سطح کارت با سایهٔ نرم، فشردن ۰٫۹۲ و لرزش سبک)؛ **بی حلقهٔ فوکوس**؛ اثر انگشت (فقط با اثر انگشت روشن) و «⌫» در ردیف پایین دو سوی «۰»؛ insetها از ریشه. رفتار همان: اثر انگشت = پنجرهٔ سیستم، PIN نادرست = پاک شدن و خطا، Back = بستن برنامه |

### D — «قفل خودکار» (قابلیت تازه، بیرون از هم‌ارزی WebView)

| B | WebView | چرا (کمبود) | Native |
|---|---|---|---|
| **B212** | قفل فقط هنگام باز شدن برنامه | کاربری که برنامه را در پس‌زمینه رها می‌کند، با برگشت پس از مدت طولانی دادهٔ مالی را بی قفل می‌بیند | در پنجرهٔ «قفل امنیتی برنامه» (فقط وقتی قفل روشن است) بخش «قفل خودکار» با شش گزینهٔ تراشه‌ای: **فقط با بستن کامل برنامه** (پیش‌فرض = رفتار پیشین: قفل فقط با باز شدن تازهٔ برنامه، برگشت از پس‌زمینه قفل نمی‌کند؛ مقدار ذخیره‌شدهٔ پیشین `close` همین است) / **هر بار خروج از برنامه** (هر برگشت از پس‌زمینه، هر مدتی، بی‌درنگ ⇒ قفل) / بعد از ۱ / ۵ / ۱۵ / ۳۰ دقیقه (برگشت از پس‌زمینه پس از **بیشتر از** همان مدت ⇒ قفل) |

- قاعده‌ها خالص در `domain/usecase/lock/AutoLockRules` (`parse`، `shouldRelock`: قفل روشن با PIN معتبر و — «هر بار خروج» (`exit`، `afterMillis = 0`) ⇒ همیشه؛ گزینهٔ زمان‌دار ⇒ زمان > مدت، زمان منفی ⇒ هرگز؛ «فقط با بستن کامل» (`close`) ⇒ هرگز)؛
  ذخیره در `device_preferences` با کلید `launch_lock_auto` (`AutoLockUseCase`)، همان لحظهٔ لمس (مستقل از «ذخیره تنظیمات» PIN). تنظیم‌های قفل
  (`hesabno:lock`/`pin`/`biometric`) در پشتیبان JSON نیستند (فقط کلیدهای `BackupStorageKeys`)، پس این هم نیست؛ بازیابی آن را عوض نمی‌کند.
- زمان پس‌زمینه با ساعت یکنواخت (`SystemClock.elapsedRealtime`) از `onStop` تا `onStart` میزبان؛ چرخش گوشی (`isChangingConfigurations`) شمرده نمی‌شود؛
  فقط نسخهٔ نصبی. قفل دوباره بی‌درنگ (بی حرکت ورود، تا هیچ قابی از داده دیده نشود). `LaunchLockViewModel.onForeground`.

### E — دکمهٔ قفل سربرگ خانه (قابلیت تازه)

| B | WebView | Native |
|---|---|---|
| **B213** | — (قفل دستی نبود) | فقط وقتی قفل روشن است (`HomeUiState.lockAvailable` از `LaunchLockRules.start`، بی نوشتن) کنار دکمهٔ تم با همان اندازه/سبک (۳۳٫۷۵، گوشهٔ ۱۱٫۲۵، رنگ آیکون تم)؛ قفل باز رسم می‌شود، لمس ⇒ قلاب با فنر جهشی (`Motion.lockShackle`) پایین می‌آید و بسته می‌شود (بدنه کمی می‌تپد)، لرزش تأیید، پس از `LOCK_SHACKLE_MS` = ۴۲۰ms `LaunchLockViewModel.lockNow()` و صفحهٔ قفل با ورود نرم (محو + بزرگ‌نمایی ۰٫۹۶ ⇒ ۱، `Motion.lockEnter`) |

### F — «فایل‌های خروجی و بایگانی گزارش‌ها»

| B | پیش | چرا باگ بود | Native |
|---|---|---|---|
| **B214 (N28)** | جعبهٔ راهنما با آیکون فشردهٔ ۸dp (برگردان `flex-shrink` WebView)، متن سه‌سطری کنار ستون ۴۶dp شمارنده | آیکون ریز، متن بدشکست، «۰ فایل ذخیره‌ش…» بریده | کارت نرم: کاشی ته‌رنگ ۳۴dp با آیکون ۱۸dp، متن کوتاه دوسطری «خروجی‌های گزارش‌ها این‌جا ماندگار می‌مانند؛ هر وقت خواستید ببینید یا ذخیره کنید.»، شمار فایل‌ها در **تراشهٔ جدای** خودش (آیکون فایل + «N فایل ذخیره‌شده»، یک‌سطری، هرگز بریده)؛ هر دو تم |

**آزمون‌ها (هیچ آزمونی حذف، Skip یا سست نشد؛ انتظارهای ظاهری به ظاهر تأییدشده به‌روز شد با همان سخت‌گیری):** تازه: `lock/AutoLockRulesTest`
(شش گزینه و متن‌ها، پیش‌فرض و سازگاری مقدار پیشین `close`، «هر بار خروج» در هر برگشت، مرز «بیشتر از»، قفل خاموش، زمان منفی)، `lock/SmsBankLogosTest` (هر کلید نگاشت در فایل لوگوها هست، نام‌ها)،
`ui/feature/lock/AutoLockViewModelTest` (پیش‌فرض و `close` پیشین هرگز، «هر بار خروج» هر برگشت، ۵ دقیقه مرز، بی قفل، ذخیره فقط `device_preferences`، `lockNow`)،
`ui/feature/payambank/PayambankUiM8Test` (B207 پهنای دکمه‌ها با نام حساب/بانک بلند، «متن پیامک»، تراشهٔ نوع، دریافت، سطل، پیوند فرستنده؛ دو تم)،
`ui/feature/home/HomeLockButtonTest` (فقط با قفل، اندازهٔ دکمهٔ تم، `LockNow` پس از قلاب)، `SettingsActionsScreenshotTest.securityAutoLock`،
راهنمای دوزبانه در `SmsSampleScreenScreenshotTest`، و `tests/native-ui-m8.test.cjs` (بررسی منبع). به‌روز: `LaunchLockScreenshotTest` (زمینهٔ تازه،
حاشیهٔ کناری و گرد بودن کلیدها، اثر انگشت/«⌫» هم‌ردیف «۰»)، `PayambankScreenScreenshotTest` (کارت‌های پایین با پیمایش فهرست).

**بررسی‌های فقط روی گوشی:** در فهرست تحویل مالک (گزارش همین برش).
شمارهٔ بعدی B: **B215**.

## همگام‌سازی گوگل N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱) — ورود با گوگل + پشتیبان در پوشهٔ پنهان برنامه در گوگل درایو (`appDataFolder`)

دامنه: قابلیت تازهٔ مالک، **بیرون از هم‌ارزی WebView** (WebView فقط فایل SAF درایو داشت: `connectCloudDrive`/`syncToCloudDrive`/`pickCloudBackupToRestore`).
**منطق حسابداری، قالب پشتیبان JSON، طرح Room (بی migration) و `hesabno:currency` دست نخوردند**؛ همهٔ حالت تازه فقط در `device_preferences` (بیرون
از پشتیبان؛ پیوند حساب جزو محتوای پشتیبان نیست). به‌روزرسان، حرکت تغییر تم و افزایش نسخه عمداً دست نخوردند. هیچ APK محلی ساخته نشد. هیچ
شمارهٔ B تازه‌ای لازم نشد (اشکالی اصلاح نشد؛ همه قابلیت تازه‌اند) — شمارهٔ بعدی همچنان **B215**.

| بند | پیش | Native (N20) |
|---|---|---|
| **N20-1 نام فایل** | دستی `My-Money-Backup-<yyyy-MM-dd>_<HH-mm-ss>.json` (`Q$`)، خودکار `mymoney-auto-<yyyy-MM-dd>.json` (B199) | **همهٔ** پشتیبان‌ها (دستی، خودکار گوشی، ابر): `MyMoney_<تاریخ شمسی تهران yyyy-MM-dd>_<HH-mm>.json`، مثلاً `MyMoney_1405-10-10_17-53.json` (`domain/usecase/backup/BackupNameRules`)؛ فقط نام تکراری ⇒ ثانیه (`…_17-53-07.json`)، باز تکراری ⇒ شماره (`…_17-53-07_2.json`). نسخهٔ رمزدار همان پسوند `.json` (قرارداد 203). فایل‌های قدیمی B199 روی گوشی همچنان شناخته، فهرست و در نگه‌داری ۷تایی شمرده می‌شوند (`AutoBackupRules.legacyFileName`؛ نام قدیمی = نیمه‌شب همان روز). پشتیبان خودکار دیگر فایل همان روز را بازنویسی نمی‌کند (نام ساعت دارد)؛ آهنگ روزانه و ۷ فایل بی تغییر. برچسب فهرست «امروز • ۱۷:۵۳». آزمون مرجع WebView (`release-audit-ui`، `backup-service`) نام `Q$` را به‌عنوان مستند نگه می‌دارد. |
| **N20-2 هستهٔ همگام‌سازی** | — | `domain/usecase/cloud/CloudSyncUseCase`: متن = همان JSON «دانلود فایل پشتیبان» (`manualBackup`) تا بازیابی موجود (جایگزینی/ادغام) آن را بخواند؛ بارگذاری در `appDataFolder` با Drive REST v3 مستقیم (`data/cloud/DriveAppDataClient` روی `HttpURLConnection`؛ بی google-api-client و بی OkHttp)؛ **ابر فقط ۱۰ نسخهٔ آخر** (`CloudSyncRules.retentionVictims`؛ فقط نام‌های `MyMoney_…`؛ فایل ناشناس دست نمی‌خورد؛ شکست حذف همگام‌سازی را ناموفق نمی‌کند). همگام‌سازی **هرگز** دادهٔ کاربر را نمی‌نویسد (نه `hesabno:last_backup_date`، نه بایگانی خروجی‌ها) — وگرنه هر بارگذاری خودش تغییر تازه می‌ساخت. پیش از پایان اجرای اول هیچ بارگذاری (دادهٔ seed روی ابر نمی‌نشیند). اثر انگشت داده (SHA-256 پاکت بی `exportDate`/`timestamp`) بارگذاری تکراری بی تغییر را حذف می‌کند (مثلاً نوشتن فیلتر گزارش هنگام باز شدن). ۴۰۱ ⇒ پاک کردن توکن (`GoogleAuthUtil.clearToken`) و یک تلاش؛ دوباره ⇒ «ورود دوباره». |
| **صف آفلاین و debounce** | — | هر تغییر Room (`AppContainer.observeUserData`، همهٔ جدول‌ها **جز** `device_preferences`) بی‌درنگ `markChanged` (شمارهٔ تغییر یکنوا در `device_preferences`، پس بسته شدن برنامه گمش نمی‌کند) و ۴ ثانیه پس از آخرین تغییر (`Debouncer`) یک کار WorkManager `CloudSyncWorker` (فقط `nativeApp`/`release` مثل B199؛ قید شبکه CONNECTED؛ `APPEND_OR_REPLACE`؛ خطای شبکه/VPN/۴۲۹/۵xx ⇒ `retry` با تأخیر فزاینده از ۳۰ ثانیه؛ ورود دوباره/خطای دیگر بی تکرار). صف تا بارگذاری موفق می‌ماند؛ باز شدن برنامه با صف ناتمام ⇒ کار. خطاهای شبکه همه نرم (پیام فارسی، بی پنجرهٔ خطا). |
| **رمزگذاری اختیاری** | پشتیبان رمزدار فقط در اسکریپت 203 WebView | کلید «رمزگذاری پشتیبان ابری با گذرواژه» (≥۱۲ نویسه مثل 203). **همان قالب** `hesabno-encrypted-backup` نسخهٔ ۱ (PBKDF2-HMAC-SHA256 ۳۱۰٬۰۰۰ دور، AES-256-GCM، `entries` کلیدهای `hesabno:` = `storageData`+`settingsData` پاکت، هرگز `hesabno:currency`)؛ `data/backup/EncryptedBackupEncoder` + `CloudBackupCipherImpl`؛ رمزگشای موجود `EncryptedBackupDecoder` آن را می‌خواند (آزمون). لحظهٔ ساخت در فیلد افزودهٔ `myMoney` درون متن رمزشده؛ رمزگشایی با `BackupEnvelopeWriter.manual` همان پاکت را از نو می‌سازد (تنها فیلد بازسازی‌نشدنی `numberFormat` پاکت است که بازیابی نمی‌خواندش — قاعدهٔ ۱۳). گذرواژه در `device_preferences` همین دستگاه (کار پس‌زمینه لازمش دارد)؛ روی گوشی تازه پرسیده می‌شود و گذرواژهٔ درست رمزگذاری را با همان روشن می‌کند. |
| **N20-3 ورود با گوگل** | — | `nativeapp/GoogleAccountLink` (فقط نسخهٔ نصبی؛ وابستگی‌ها `nativeAppImplementation`/`releaseImplementation`: credentials 1.3.0، credentials-play-services-auth 1.3.0، googleid 1.1.1، play-services-auth 21.2.0): هویت با Credential Manager «Sign in with Google» (شناسهٔ کلاینت **وب** `643217085236-rgr4…` به‌عنوان serverClientId؛ ایمیل = `GoogleIdTokenCredential.id`)، مجوز با `AuthorizationClient` **فقط** `drive.appdata` (حساب ثابت با `setAccount`)؛ کار پس‌زمینه بی‌صدا، پنجرهٔ رضایت فقط با لمس. بی client secret. نبود Play Services ⇒ پیام نرم؛ کد ۱۰ (`DEVELOPER_ERROR`، APK بی کلید release) ⇒ پیام «نسخهٔ امضاشده با کلید اصلی». مجوز `INTERNET`/`ACCESS_NETWORK_STATE` فقط در manifest نسخهٔ نصبی. |
| **صفحهٔ پشتیبان‌گیری** | کارت «پشتیبان‌گیری ابری گوگل درایو» (اتصال/همگام‌سازی/تغییر مسیر/قطع با SAF) و «انتخاب فایل پشتیبان از گوگل درایو» | **پنل وضعیت** «همگام‌سازی با حساب گوگل»: تراشهٔ «متصل ✓/متصل نیست»، ایمیل (LTR)، «آخرین همگام‌سازی: امروز، ۱۷:۵۳» (شمسی تهران)، یادداشت صف/خطای نرم، «همگام‌سازی الان» (همیشه یک نسخه)، «خروج از حساب» (پرسش؛ پشتیبان‌های ابر می‌مانند)، کلید رمزگذاری؛ بی پیوند: «ورود با گوگل» (پس از ورود: ابر پشتیبان دارد ⇒ پرسش بازیابی؛ ندارد ⇒ نخستین نسخه همان لحظه). زبانهٔ بازیابی: «بازیابی آخرین پشتیبان ابری» ⇒ همان آنالیز ⇒ جایگزینی کامل/ادغام ⇒ پرسش تأیید. پیش‌نمایش debug: «ورود با گوگل فقط در نسخهٔ نصبی». سبک همان کارت/دکمه‌های صفحه در هر دو تم (`appButtonTonal(p.CutText)` برای خروج). کد SAF درایو (`DriveFiles`) برای پیش‌نمایش debug و دکمهٔ درایو اجرای اول آن ماند. |
| **اجرای اول** | «بازیابی از گوگل درایو» (SAF) | نسخهٔ نصبی: «ورود با گوگل» + «فعلاً بدون حساب گوگل ادامه می‌دهم» (= «بعدی»). بی پشتیبان ابری ⇒ فقط پیوند («ثبت‌نام»)؛ با پشتیبان ⇒ پیشنهاد «N پشتیبان ابری پیدا شد (آخرین: …)» با «جایگزینی کامل» (همان `onboardingRestore`)، «ادغام» (همان بازیابی ادغام صفحهٔ پشتیبان‌گیری) و «فعلاً نه»؛ رمزدار ⇒ پنجرهٔ گذرواژه. پیش‌نمایش debug همان دکمهٔ درایو پیشین. |

**آزمون‌ها:** JVM — `backup/BackupNameRulesTest` (نام، تکرار، ترتیب)، `AutoBackupRulesTest`/`AutoBackupUseCaseTest` (نام تازه + قدیمی، تکرار همان دقیقه)،
`cloud/CloudSyncRulesTest` (نگه‌داری ۱۰، صف، تأخیر فزاینده، debounce با زمان مجازی)، `cloud/DriveAppDataClientTest` (لایهٔ HTTP ساختگی: فهرست با صفحه‌بندی،
بارگذاری چندبخشی، دریافت/حذف، نگاشت خطا NETWORK/AUTH/SERVER، RFC 3339)، `cloud/CloudBackupCipherImplTest` (رفت‌وبرگشت = همان پاکت، سازگاری 203،
گذرواژهٔ نادرست، اثر انگشت)، `cloud/CloudSyncUseCaseTest` (صف، بی تغییر، ۱۰ نسخه، آفلاین، ۴۰۱، اجرای اول/بی پیوند، خروج، رمزگذاری و گوشی تازه، آخرین
پشتیبان). Node — `tests/native-n20-google-sync.test.cjs` (فقط `drive.appdata`، بی secret، وابستگی‌ها فقط نسخهٔ نصبی، اینترنت فقط manifest نصبی، قید
شبکه/backoff، نانوشتن دادهٔ کاربر، ناظر بی `device_preferences`). **آزمون‌های به‌روزشده (تغییر تأییدشدهٔ مالک، نه تضعیف):** `BackupScreenScreenshotTest`
(کلیک‌های SAF درایو ⇒ کنش‌های پنل گوگل)، `BackupWriteComposerTest` (نام `Q$` مرجع ⇒ نام N20)، `native-ui-m7` (نام B199 ⇒ قدیمی + `uniqueName`؛ دکمهٔ تُنال
«تغییر مسیر» ⇒ «خروج از حساب»). `native-backup-slice` دست نخورد (میزبان SAF همان است؛ کد گوگل در `CloudEffects.kt`/`src/nativeApp`).

**آزمون گوشی (مالک):** ورود با گوگل فقط با APK امضاشده با کلید release (SHA-1 `DE:60:EB:…:97:58`) کار می‌کند؛ APK با کلید debug ⇒ پیام کد ۱۰.

## یادگیری حساب پیامک N29 + B215 (تأیید مالک ۲۰۲۶-۱۲-۳۱؛ رفتار تازه، بیرون از هم‌ارزی WebView)

**مسئله (گزارش مالک):** مالک سه حساب «ملی» (دو تا از خودش)، یکی مهر، سامان و ملت دارد. پیامک «ملی» با هر سه حساب می‌خورد؛ قاعدهٔ ۱۰
(`bankName` برابر، تساوی ⇒ هیچ) هیچ حسابی نمی‌داد و فرم اعلان پیامک فقط مبلغ و شرح «بانک ملی ایران - واریز» را داشت (**B215**: «به حساب/از حساب» خالی).

**N29 — رفتار Native:** `SmsAccountLearning` (خالص): **پسوند** = ارقام شمارهٔ حساب/کارت دیده‌شده در پیامک («حساب:45004» ⇒ `45004`، کارت پوشانده
⇒ آخرین گروه رقم، «سپرده:»، «واریز به:»، سطر تنهای شماره مثل پارسیان/مهر/خاورمیانه/پاسارگاد؛ تاریخ/ساعت هرگز؛ بیش از ۶ رقم ⇒ ۶ رقم آخر).
**تطبیق** به ترتیب: بانک یا «بانک#پسوند» نادیده ⇒ `Ignored`؛ پسوند آموخته؛ حساب به خاطر سپردهٔ B177 برای چهار رقم آخر (سازگاری)؛ تنها حساب
بانک با شمارهٔ کارت/حساب ختم‌شونده به پسوند؛ تنها حساب بانک؛ بی پسوند ⇒ حساب به خاطر سپردهٔ بانک؛ وگرنه بیش از یک حساب ⇒ `Ambiguous`
(قاعدهٔ ۱۰ برای بانک‌های چندحسابی جایش را به پرسش می‌دهد — دستور مالک). کارت پیامبانک تراشهٔ «کدوم حساب؟ (…۴۵۰۰۴)» می‌گیرد؛ لمس ⇒ برگهٔ
پایین `SmsAccountSheet` (حساب‌های همان بانک با ماندهٔ کوچک و چهار رقم آخر کارت/حساب، کلید «پیامک‌های بعدی با …پسوند هم همین حساب» پیش‌فرض
روشن، «نادیده گرفتن پیامک‌های …پسوند»، «نادیده گرفتن همه پیامک‌های این بانک»). آموخته‌ها و نادیده‌ها در `device_preferences`
(`sms_capture_learned`، `sms_capture_ignored`) — مثل همهٔ تنظیم‌های پیامک بانکی (قاعدهٔ ۱۸) بیرون از پشتیبان؛ **بی جدول و بی migration Room**.
پیامک نادیده نه ذخیره می‌شود، نه اعلان می‌دهد، و موارد قبلی صندوق پنهان و نشمرده می‌شوند. پس از آموختن، کارت‌ها، متن اعلان («حساب: …») و
فرم خودکار حساب را دارند. **بی صفحهٔ تازه** (دستور مالک): بخش «بانک‌های شناخته‌شده و حساب‌های آموخته‌شده» در پایان زبانهٔ «الگوهای پیامک»
(لوگو، نام، تعداد حساب، شماره‌های فرستنده مثل `B.QMEHRIRAN`، پسوندهای آموخته با نام حساب + حذف، پسوندهای نادیده + «برگرداندن»، کلید
«نادیده گرفتن همه پیامک‌های این بانک»). `remember` (B177) در بانک چندحسابی دیگر چهار رقم آخر را بی‌صدا به خاطر نمی‌سپارد (فقط حساب بانک،
برای پیامک بی پسوند)؛ آموختن پسوند فقط با کلید برگه.

**B215 — اعلان پیامک:** لمس اعلان (یا ردیف «مرکز اعلان‌ها») ⇒ `SmsCaptureUseCase.notificationMatch`: حساب یکتا/آموخته ⇒ فرم با همان حساب در
«به حساب/از حساب»؛ مبهم ⇒ اول برگهٔ «کدوم حساب؟» (روی هر صفحه، `SmsAccountSheetRoute` در میزبان)، سپس فرم با حساب انتخابی. `TransactionTemplate.fromId`
تازه حساب‌های هم‌نام را با شناسه جدا می‌کند (`AddTransactionRules.templateWallet` اول شناسه). «ثبت تراکنش» کارت هم همین مسیر را دارد.

**آزمون‌ها (JVM):** `payambank/SmsAccountLearningTest` (پسوند در قالب‌های ملی/ملت/تجارت/رسالت/شهر/پارسیان/مهر/خاورمیانه/پاسارگاد/سامان، نبود
پسوند در بلو/ملت ****/پست‌بانک، برچسب تراشه، چندحسابی ⇒ مبهم تا آموختن، یکتا/شمارهٔ برابر، بی پسوند ⇒ حساب بانک، نادیدهٔ پسوند/بانک، جایگزینی
آموخته)، `SmsCaptureUseCaseTest.multiAccountBankAsksLearnsAndIgnoresN29` (اعلان «حساب را یک بار انتخاب کنید»، تطبیق مبهم با پسوند، پیش‌پر با
شناسه، آموختن ⇒ فرم/اعلان/کارت، بخش بانک‌ها با فرستنده، نادیده ⇒ نه ذخیره نه اعلان، فراموشی)، `SmsCaptureRepositoryImplTest.learnedAndIgnoredRoundTrip`.
آزمون‌های پیشین B175–B179 بی تغییر سبز.

## B216 — «قفل خودکار: هر بار خروج از برنامه» در برگشت از صفحه‌های سیستمی خود برنامه (تأیید مالک ۲۰۲۶-۱۲-۳۱)

**پیش:** B212 هر `onStop` را «خروج» می‌شمرد؛ باز کردن انتخابگر فایل، پنجرهٔ ذخیرهٔ سیستم، برگهٔ اشتراک، ورود/رضایت گوگل، نصب‌کننده یا تنظیمات
مجوز Activity را متوقف می‌کرد و در برگشت صفحهٔ قفل می‌آمد. **اکنون:** میزبان (`NativeMigrationPreviewActivity`) در `startActivityForResult`
(گذرگاه `startActivity`، لانچرهای Activity Result و `createChooser`) و `startIntentSenderForResult` (رضایت گوگل، نصب‌کننده) و پیش از برگهٔ
Credential Manager (`GoogleAccountLink`) `ExternalFlow.mark()` می‌زند؛ `onStop` با `ExternalFlow.take()` (حداکثر ۵ ثانیه پس از علامت) می‌پرسد که
توقف از همان باز کردن بود؛ `onResume` علامتِ بی‌توقف (پنجرهٔ شفاف مجوز، شکست) را پاک می‌کند. `AutoLockRules.shouldRelock(…, appOpened)`: گزینهٔ
«هر بار خروج» با `appOpened` قفل نمی‌کند؛ گزینه‌های زمان‌دار همچنان با مدت (ماندن بیش از N دقیقه در انتخابگر فایل قفل می‌کند)؛ «فقط با بستن
کامل» بی تغییر. **آزمون‌ها:** `AutoLockRulesTest.returningFromAnAppOpenedSystemScreenDoesNotRelockOnExit`، `tests/native-b216-autolock-app-screens.test.cjs`.

## به‌روزرسان درون برنامه N30 (تأیید مالک ۲۰۲۶-۱۲-۳۱؛ فقط نسخهٔ نصبی nativeApp/release)

**منبع:** `GET https://api.github.com/repos/Shahabsh13/My-Money-Accounting/releases/latest` (`UpdateRules.API_URL`، User-Agent، ۱۵ ثانیه؛ خواندن JSON در `data/mapper/UpdateReleaseJsonMapper`). پیش‌نویس و
پیش‌انتشار نادیده. **قرارداد انتشار (الزامی برای انتشار بعدی):** برچسب `v<versionName>` (مثلاً `v2.0.0`) و فایل APK امضاشده با کلید release مالک به
نام `MyMoney-<versionName>-<versionCode>.apk` (مثلاً `MyMoney-2.0.0-15.apk`)؛ متن انتشار (body) فارسی = یادداشت‌های کارت. بی فایل هم‌قرارداد ⇒ نخستین
`.apk` و مقایسه با نام نسخه. **تازه‌تر:** کد نسخه بزرگ‌تر (نام نسخه فقط وقتی کد نیست).

**زمان بررسی:** هنگام باز شدن برنامه حداکثر هر ۶ ساعت (`UpdateRules.due`) + کار روزانهٔ WorkManager با شبکه (`UpdateWorker`، KEEP). پاسخ سالم در
`device_preferences` (`update_latest_json`، بیرون از پشتیبان)؛ خطای شبکه/VPN بی‌صدا (نسخهٔ ذخیره‌شده).

**رابط:** نسخهٔ تازه ⇒ اعلان سیستمی «نسخهٔ X آماده است» (کار روزانه، یک بار برای هر نسخه، کانال «به‌روزرسانی برنامه»، لمس ⇒ کارت) و کارت درون
برنامه (`UpdateCard`، هر دو تم) با یادداشت‌های فارسی، «دانلود و نصب» و «بعداً». «بعداً» (و Back/لمس پرده) ⇒ ردیف «مرکز اعلان‌ها» (زنگوله) با مقصد
`update:<کد>` (یک بار) و کارت تا نسخهٔ بعد خودکار باز نمی‌شود؛ لمس ردیف ⇒ همان کارت. **دانلود درون برنامه:** `cacheDir/updates/<نام>.part` با نوار
پیشرفت «x از y مگابایت»، «لغو» (فایل نیمه می‌ماند)، «ادامهٔ دانلود» با `Range` (۲۰۶ ⇒ افزودن، ۲۰۰ ⇒ از نو)، بررسی اندازه با `size` انتشار. **نصب:**
`PackageInstaller` (MODE_FULL_INSTALL، `setRequireUserAction(USER_ACTION_NOT_REQUIRED)` روی API 31+؛ مجوزهای `REQUEST_INSTALL_PACKAGES` و
`UPDATE_PACKAGES_WITHOUT_USER_ACTION`). بار اول: بی اجازهٔ «نصب برنامه‌های ناشناس» ⇒ صفحهٔ سیستمی همان اجازه، سپس «نصب»؛ نشست
`STATUS_PENDING_USER_ACTION` ⇒ صفحهٔ تأیید سیستم (`UpdateInstallReceiver`) و کاربر «نصب» را می‌زند. اندروید فقط وقتی بی‌پرسش نصب می‌کند که خود
برنامه «نصب‌کنندهٔ ثبت‌شده» باشد — پس نخستین به‌روزرسانی (برنامه با مدیر فایل نصب شده بود) تأیید می‌خواهد و بعدی‌ها روی API 31+ بی‌پرسش‌اند.
**پس از نصب:** `MY_PACKAGE_REPLACED` (`PackageReplacedReceiver`) ⇒ اعلان «به‌روزرسانی شد — باز کنید» (لمس ⇒ برنامه) و پاک شدن فایل دانلود.
صفحه‌های سیستمی (اجازهٔ نصب، تأیید) با `ExternalFlow` علامت می‌خورند (B216: قفل «هر بار خروج» در برگشت از آن‌ها نمی‌آید).

**آزمون‌ها (JVM):** `update/UpdateRulesTest` (JSON نمونه با فایل هم‌قرارداد/ناهم‌قرارداد، پیش‌نویس/پیش‌انتشار/بی APK/http/JSON خراب/پاسخ rate limit،
مقایسهٔ کد و نام نسخه، فاصلهٔ ۶ ساعت و ساعت عقب‌رفته، اندازه، متن پیشرفت)، `update/UpdateViewModelTest` (کارت هنگام باز شدن، «بعداً» ⇒ زنگولهٔ یک‌باره
و نه کارت خودکار، باز شدن از زنگوله، اجازهٔ نصب سپس نصب، خطای نرم + «ادامهٔ دانلود»، لغو، بی gateway/بی نسخهٔ تازه). Node:
`tests/native-n30-updater.test.cjs` (کد فقط در `src/nativeApp`، مجوزها فقط manifest نصبی، قرارداد نام، USER_ACTION_NOT_REQUIRED، Range).

## حرکت تغییر تم N24 (تأیید مالک ۲۰۲۶-۱۲-۳۱؛ فقط ظاهری، بیرون از هم‌ارزی WebView)

**رفتار:** لمس دکمهٔ تم سربرگ خانه (`HomeAction.Theme`) ⇒ `ThemeReveal.start { homeViewModel.toggleTheme() }`: تصویر کل `decorView` (پیش از تغییر)
روی یک `RevealView` تمام‌صفحه (لمس‌ناپذیر برای صفحهٔ زیر) می‌نشیند، تم در قاب بعد عوض می‌شود و `LaunchedEffect(homeState.themeRaw)` پس از رسیدن
تم تازه `onThemeApplied()` را می‌زند؛ یک قاب بعد (`postOnAnimation`) دایره‌ای از مرکز دکمهٔ تم (`ThemeRevealOrigin.center`، مختصات پنجره از
`onGloballyPositioned`) تا دورترین گوشه در **۴۰۰ میلی‌ثانیه** (`ThemeRevealOrigin.DURATION_MS`، `PathInterpolator(0.4,0,0.2,1)`) باز می‌شود و تم تازه را
زیر تصویر کهنه آشکار می‌کند (`clipOutPath`؛ API<26 `Region.Op.DIFFERENCE`). هر دو جهت (تیره⇄روشن) یکسان. چون تصویر کهنه تا شروع دایره کامل روی
صفحه است چشمکی نیست؛ اگر تم تازه تا ۹۰۰ms نرسید دایره به‌هرحال باز می‌شود؛ اگر تصویر گرفته نشد (پنجرهٔ بی اندازه/خطا) تم بی حرکت عوض می‌شود.
لمس دوباره در مدت حرکت نادیده.

**نسخهٔ نصبی:** `ThemeReveal` و `NativeMigrationPreviewActivity` در `src/debug/java` هستند؛ `app/build.gradle` این پوشه را به sourceSet‌های `nativeApp` و
`release` می‌افزاید و `NativeAppActivity : NativeMigrationPreviewActivity()` ⇒ همان حرکت در برنامهٔ نصبی (کامپایل `compileNativeAppKotlin` بررسی شد).

**آزمون‌ها:** Node `tests/native-n24-theme-reveal.test.cjs` (۴۰۰ms، تصویر پیش از تغییر، دایره پس از تم تازه، جایگزین زمانی، مرکز دکمه، سیم‌کشی sourceSet).
منطق حسابداری، داده، پشتیبان، Room و `hesabno:currency` دست نخوردند.

## B217–B220 — اطمینان یادآور و پیامک بانکی (تأیید مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۰۱؛ رفتار تازه، فقط نسخهٔ نصبی nativeApp/release)

**B217 — یادآور دیر (همهٔ گوشی‌ها):** گزارش مالک — یادآور ۲۱:۰۰ ساعت ۲۳:۳۰ با وصل شدن اینترنت رسید. علت: `setAndAllowWhileIdle` نادقیق است و
Doze/ذخیرهٔ باتری آن را دسته‌بندی و عقب می‌اندازد. اصلاح: `ReminderAlarms.setAlarm` ⇒ `setExactAndAllowWhileIdle` وقتی `exactAllowed` (زیر API 31 همیشه،
API 31+ `canScheduleExactAlarms()`)؛ رد یا SecurityException ⇒ همان `setAndAllowWhileIdle`. manifest نسخهٔ نصبی: `USE_EXACT_ALARM` (API 33+، برنامهٔ
یادآور، بی پرسش) و `SCHEDULE_EXACT_ALARM` با `maxSdkVersion="32"`. `ReminderReceiver` همچنان با `BOOT_COMPLETED`، `TIME_SET`، `TIMEZONE_CHANGED`،
`MY_PACKAGE_REPLACED` و تازه `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` دوباره زمان‌بندی می‌کند.

**B218 — شروع سرد گیرندهٔ پیامک منتظر گوگل/درایو:** `ReminderAlarms.container` با برنامهٔ بسته `GoogleAccountLink.get` و `CloudAutoSync.install`
(ناظر Room و صف بارگذاری) را پیش از `smsCapture.receive` درون `withTimeoutOrNull(8000)` اجرا می‌کرد؛ مهلت تمام‌شده ⇒ بی‌صدا هیچ اعلانی. اصلاح:
`container()` فقط ظرف lazy پایگاه؛ `cloudContainer()` (گوگل + صف) فقط در `CloudSyncWorker`؛ `deferCloud(ctx, changed)` پس از کار اصلی، بی انتظار، روی
scope جدا (نصب ناظر و `CloudAutoSync.noteChange` برای تغییرِ پیش از نصب). `BankSmsReceiver` ⇒ `SmsCaptureGate.handleIncoming` (مهلت ۷ ثانیه، زیر ۱۰ ثانیهٔ
`goAsync`): اعلان اول، سپس رویداد صفحه و کار ابری. `SmsCaptureUseCase.receive(…, onRecognized)` نام بانک را پس از قاعده‌های «نادیده»، حساب تعریف‌شده،
تراکنش‌مانند بودن و «اعلان‌ها»ی روشن، پیش از کار صندوق می‌دهد؛ کار ناتمام/خطا + اعلان نرفته ⇒ `SmsCaptureNotifier.postFallback` («پیامک بانکی تازه —
بانک»، «برای دیدن و ثبت، برنامه را باز کنید.»، لمس ⇒ خانه). یادآورها و پشتیبان خودکار هم همان ظرف بی شبکه را دارند.

**B219/B220 — لایه‌های ۲ و ۳:** `SmsScanWorker` (WorkManager دوره‌ای ۱۵ دقیقه، KEEP، بی شرط) و یک خواندن هنگام باز شدن برنامه (`onResume`) و روشن شدن
گوشی (`runNow("boot")`). `SmsCaptureGate.scanInbox`: بی `READ_SMS` هیچ؛ `_id > sms_capture_scan_last_id` از `content://sms/inbox` (بی LIMIT در sortOrder)،
قاعده‌ها در `SmsInboxScanRules.plan` — اجرای اول یا صندوق از نو شماره‌گذاری‌شده ⇒ فقط نشانگر (هیچ پیامک کهنه اعلان نمی‌گیرد)، حداکثر ۵۰ ردیف، فقط تا
۳ روز. **یکتایی:** گیرنده و خواندن زیر یک `Mutex`؛ کلید = SHA-256 متن (۱۲ بایت) در `sms_capture_handled` (`h:` پردازش‌شده، `f:` فقط اعلان ساده؛ ۲۰۰
آخر)؛ کلید `h:` ⇒ پرش؛ تکراری `bank_sms` (هم‌شناسه/هم‌متن) همچنان. اعلان سادهٔ روی صفحه ⇒ اعلان کامل با همان شناسه و `setOnlyAlertOnce` (بی‌صدا)؛
اعلان سادهٔ بسته‌شده ⇒ اعلان دوباره نه (ردیف «مرکز اعلان‌ها» می‌ماند). همه در `device_preferences`، بی migration، بیرون از پشتیبان JSON.

**لایهٔ ۴:** سرویس پیش‌زمینهٔ «همیشه فعال» — تأیید ۰۸:۰۷ و لغو ۰۸:۰۸ مالک؛ ساخته نشد (آزمون Node نبودش را می‌پاید).

**آزمون‌ها:** JVM `payambank/SmsInboxScanRulesTest` (نشانگر اجرای اول/از نو، ترتیب و سقف‌ها، کلید و فهرست پردازش‌شده، حالت اعلان ساده)،
`SmsCaptureUseCaseTest.onRecognizedOnlyForAnnounceableBankSmsB218`؛ Node `tests/native-b217-b220-sms-reliability.test.cjs` (هشدار دقیق و مجوزها، ظرف بی
گوگل، ترتیب اعلان ⇒ ابر، قفل مشترک، ۱۵ دقیقه/باز شدن/روشن شدن، نبود لایهٔ ۴). منطق حسابداری، Room، قالب پشتیبان، ظاهر و `hesabno:currency` دست نخوردند.

## N31 — پیامبانک: طراحی تأییدشدهٔ مالک (۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۲۵؛ رفتار تازه، بیرون از هم‌ارزی WebView)

**مرجع:** نمونه‌های تأییدشدهٔ `n31-default/expanded/inbox/manual-parsed/manual-unknown/pattern-empty/pattern-filled` (تیره/روشن، اندازه و رنگ از
`gen.py` همان نمونه‌ها؛ فایل‌ها بیرون از مخزن). فقط اجزای موجود (کارت نرم `softCard`، `appButtonSurface`/`appButtonTonal`، جعبه‌ها و پالت‌های
پیامبانک، برگهٔ پایین هم‌سبک «کدوم حساب؟»، برگهٔ «انتخاب بانک»)؛ تنها افزوده‌ها آیکون Lucide `message-square-plus` و رنگ‌های برجسته‌سازی بخش‌ها
(`SmsFieldColors`، از نمونه).

**(۱) «بانک‌های شناخته‌شده»:** `SmsBankSettings.latest` (`SmsLatest`: فرستنده، زمان، متن) از `SmsCaptureUseCase.latestByBank`: صندوق گوشی (`deviceInbox`
= `DeviceSmsRepository.inbox(120)`، بی `READ_SMS` خالی؛ فقط متن تراکنش‌مانند و نه رمز یکبارمصرف، بانک با `identify` و شماره‌فرستنده‌های کاربر)،
پیامک‌های نامفهوم، سپس صندوق پیامبانک (تازه‌ترین؛ زمان از شناسهٔ `native-sms-<ms>`). برچسب «۱۴۰۵/۱۰/۱۰ · ۲۱:۴۷» با `SmsCaptureRules.latestLabel`.
متن تا ۳ سطر + «…» و «نمایش کامل/بستن». «افزودن شماره» ⇒ `SmsCaptureUseCase.addSender` (بی فاصله، حداکثر ۲۴ نویسه) در همان `sms_capture_senders`
(B179). «ساخت الگو از این نمونه» ⇒ `PayambankViewModel.patternFromLatest` (فرم با متن و فرستندهٔ همان پیامک).

**(۲) صندوق:** `PayambankTab { INBOX, PATTERNS }`؛ ردیف ابزار «دریافت از گوشی» | «افزودن پیامک دستی» | سطل. برگهٔ `ManualSmsSheet` (تگ
`payambank-manual-sheet`): چسباندن/تایپ ⇒ همان `setAnalyzerText`/`paste` (`EditBankSmsUseCase.analyze`)، کارت نتیجه (لوگو، بانک، واریز/پرداخت،
«مبلغ:»، «شرح / بابت:» — شرح ساختگی «بانک - نوع» ⇒ «در پیامک نیامده» —، «مانده پس از تراکنش:»، «حساب: … (…چهار رقم)») و «افزودن به صندوق»
(موفق ⇒ برگه بسته)؛ ناشناخته ⇒ کادر کهربایی + «ساخت الگو از این پیامک» (زبانهٔ الگوها، فرم تازه با همان متن) و دکمهٔ افزودن غیرفعال. «ثبت مستقیم
تراکنش» زبانهٔ پیشین در نمونهٔ تأییدشده نیست و در برگه نیامد (ثبت از کارت صندوق). متن خالی صندوق و راهنمای زبانهٔ الگوها دیگر به زبانهٔ حذف‌شده اشاره
نمی‌کنند.

**(۳) فرم «ارسال الگوی جدید»:** `PatternFormN31` — گام ۱ کادر ۵ سطری + «چسباندن از حافظه» (`pastePattern`)؛ پس از متن، `SmsPatternLayout.detect`:
تاریخ/ساعت، مانده («مانده/موجودی»)، مبلغ (برچسب‌دار، «… ریال»، سطر عدد علامت‌دار) و نوع (علامت مبلغ، وگرنه واژهٔ یک‌طرفه در سطر مبلغ/متن)، شماره/پسوند
حساب یا کارت (برچسب‌دار یا سطر عدد ≥۶ رقم یا `*1234`)، فرستنده (داده‌شده یا همان متن در صندوق گوشی، `senderOf`) و بانک (اول شمارهٔ فرستنده، سپس
`identify`)، هر کدام با جایش در متن (نرمال‌سازی هم‌طول ارقام فارسی/عربی). گام ۲ فیلدهای قابل اصلاح با نوار رنگی و «تشخیص خودکار / از فرستنده / در
پیامک پیدا نشد»؛ بانک با همان برگهٔ «انتخاب بانک». **ساخت الگو (`SmsPatternLayout.build`):** جای هر مقدار (شاید اصلاح‌شده) دوباره در متن پیدا می‌شود
(`locate`)، برای مبلغ/مانده/حساب «سطر + برچسب پیش از مقدار» و برای نوع یکی از `sign` / `keyword` / `fixed` (نوع انتخابی کاربر بر علامت چیره است) در متن
`v1;amount=1,;balance=3,مانده;account=0,,account;date=2;type=sign,expense[;desc=…]` زیر کلید `smsLayout` درون `extraJson` الگو ذخیره می‌شود؛ بقیهٔ فیلدها
همان `SmsPattern` (`bankName`، `bankKeyword` = واژهٔ بانک در متن یا نام کوتاه، `typeRule=auto`، واژه‌های پیش‌فرض، `amountPrefix` = برچسب مبلغ، نمونه).
الگو فقط وقتی ذخیره می‌شود که نمونهٔ خودش را با همان مبلغ و نوع بخواند. `BankSmsParser.parseCustom` اول `SmsPatternLayout.parse` (سطر ثبت‌شده با برچسب،
وگرنه نخستین عدد همان سطر بی تاریخ/ساعت، وگرنه همان برچسب در هر سطر) و اگر نخواند همان `extract` پیشین؛ الگوی بی `smsLayout` دقیقاً مثل قبل. ذخیره
(`EditBankSmsUseCase.saveLayoutPattern`): الگوی تازه اول فهرست (همان اولویت `ge`)، نمونه اگر با فرستنده‌اش خوانده شد و هم‌متن نبود به صندوق، و شمارهٔ فرستنده
برای همان بانک. کلید `hesabno:payambank:custom_patterns` و پشتیبان JSON بی‌تغییر (`extraJson` بی‌اتلاف). بی فیلد (متن خالی) همان قاعدهٔ پیشین (پیام و
حلقهٔ قرمز). همیشه ریال (فقط قاعدهٔ «تومان» خود متن پیامک).

**آزمون‌ها:** JVM `payambank/SmsPatternLayoutTest` (تشخیص همهٔ بخش‌های قالب مهر ایران `B.QMEHRIRAN` با جای هر بخش، ارقام فارسی، فرستنده از صندوق،
الگوی نمونه که پیامک واریز بعدی همان قالب را از `analyze` با فرستنده می‌خواند، رفت‌وبرگشت پشتیبان، الگوی واژه‌ای «برداشت/واریز:» با کارت `*5021`، مبلغ
اصلاح‌شده، مقدار نبودنی ⇒ بی الگو، نوع ثابت + شرح، الگوی قدیمی بی‌تغییر)، `SmsCaptureUseCaseTest.latestSmsPerBankSenderLookupAndAddSenderN31`،
`PayambankWriteViewModelTest` (برگهٔ دستی، `newPatternFormDetectsEditsAndSavesALayoutPattern`)، Robolectric `PayambankActionsScreenshotTest` (برگه خالی/خوانده/
ناشناخته، فرم پرشده، هر دو تم؛ تصویرها در artifact `native-screenshots`)؛ Node `tests/native-n31-payambank-design.test.cjs`. منطق حسابداری، Room،
قالب پشتیبان و `hesabno:currency` دست نخوردند؛ هیچ migration.


### B221 — یک نوع سطح‌بالا در هر فایل (۲۰۲۷-۰۱-۰۱)
CI `ff9d5c9` (run 53093876295) در آزمون Node «one top-level type per file in the new layers» شکست خورد: `domain/model/SmsBankSettings.kt` نوع
`SmsLatest` و `domain/model/SmsPatternFields.kt` نوع‌های `SmsField`/`SmsFieldSpan` را هم داشتند. هر نوع به فایل هم‌نام خود منتقل شد (همان پکیج، همان KDoc)؛
رفتار، Room و پشتیبان بی‌تغییر. این اشکال WebView نیست (فقط قاعدهٔ معماری Native).

### B222–B229 — اصلاح‌های تست گوشی مالک، نسخهٔ 2.0.1 (۲۰۲۷-۰۱-۰۱)
رفتار تازه/اصلاح Native (بیرون از هم‌ارزی WebView؛ WebView دست نخورد). منطق حسابداری، Room، قالب پشتیبان JSON و `hesabno:currency` بی‌تغییر؛ همیشه ریال.
- **B222** — ریشه: `GetHomeCardsUseCase` همهٔ ردیف‌های `bank_sms` را می‌شمرد (`inbox.size` و `isRegistered`)، ولی صفحهٔ پیامبانک (`BankSmsPageRules.view`)
  پیامک‌های بانک/پسوند «نادیده» N29 (`SmsAccountMatch.Ignored`) را کنار می‌گذارد ⇒ خانه ۴۸/۴۸/۰ و صفحه «۲۱ آماده ثبت». اکنون `BankSmsPageRules.counts`
  (همان `view`: صندوق = `totalCount`، نیازمند ثبت = `pendingCount`، ثبت‌شده = تفاضل) روی همان منبع `GetBankSmsPageUseCase` و همان `SmsCaptureUseCase.matches`
  (`GetBankSmsCountsUseCase`، تزریق اختیاری `smsCounts` در `GetHomeCardsUseCase`؛ خطای تطبیق ⇒ مثل صفحه بی تطبیق). آزمون JVM
  `BankSmsPageRulesTest.b222HomeCountsUseTheSmsPageDefinition` (۴۸ پیامک، ۲۷ نادیده ⇒ ۲۱/۱۸/۳).
- **B223/B227** — B208 (UI-M8) زبانه‌ها، جست‌وجو، فیلترها و ابزار را ثابت نگه می‌داشت و فضای کارت‌ها کم بود؛ اکنون فقط کارت سربرگ (`PAYAMBANK_HEADER_TAG`)
  بیرون پیمایش است: در صندوق، بالای فهرست نخستین ردیف همان `LazyColumn` است؛ در «الگوهای پیامک» زبانه‌ها و محتوا یک ستون پیمایشی
  (`PAYAMBANK_PATTERNS_SCROLL_TAG`). آزمون Robolectric: سربرگ پس از پیمایش در همان جا، ابزار/عنوان الگوها جابه‌جا.
- **B224** — پنجرهٔ `data-hn-dialog` اسکریپت 004 پردهٔ کاملاً کدر داشت (`HnScrim` #FFFFFF روشن / #181B20 تیره) و روی گوشی مثل صفحهٔ سفید دیده می‌شد.
  `ConfirmCardDialog` (در `TransactionActionDialogs.kt`، هم‌سبک پنجره‌های حذف: `ActionOverlay` با پردهٔ نیمه‌تیره و حرکت، `softCard`، جعبهٔ آیکون ۳۷٫۵،
  عنوان ۱۳٫۱۲۵/۹۰۰، متن ۱۱٫۲۵، `AppButton`) جای هر چهار را گرفت: پیامبانک «حذف همه» (قرمز پُر، B209)، سرفصل‌ها (`AccountHnDialog` تأیید/پیام)،
  چک‌ها (`HnConfirm`) و وام‌ها (`HnAlert`). لمس پرده = انصراف (یا بستن پیام). آزمون: کارت ≤ ۳۶۰dp و وسط صفحه، گوشه سفید نیست.
- **B225** — ردیف سربرگ الگوها ارتفاع ثابت داشت و عنوان بی وزن اول اندازه‌گیری می‌شد؛ دکمه بریده می‌شد («ال الگوی جدید»). عنوان `weight(1f)` و تا ۲ سطر،
  دکمه پهنای کامل خود (آزمون `GetTextLayoutResult`: یک سطر، بی سرریز، بی هم‌پوشانی).
- **B226** — «آخرین پیامک پیدا‌شده» پیش‌فرض بسته؛ سربرگ بخش (تاریخ · ساعت + فلش) باز/بسته می‌کند. **اصلاح تأییدشدهٔ N31:** «ساخت الگو از این نمونه» فقط
  وقتی `SmsCaptureRules.recognized` (همان معیار گیرنده: `BankSmsParser.analyze` با الگوهای دیدنی و مبلغ ناصفر) نادرست است؛ وگرنه فقط «افزودن شماره».
- **B228** — ردیف اعلان ۴ سطری (عنوان، متن، زمان، «خوانده‌شده») ⇒ فشرده: عنوان تا ۲ سطر + یک سطر متن، ساعت و تاریخ در کنار، نقطهٔ زمردی برای خوانده‌نشده
  (وضعیت در `stateDescription`). `NotificationGroupRules.group`: اعلان‌های پشت‌سرهم `sms:<id>` با عنوان «بانک — …» از یک بانک و در ۶۰ ثانیه از نخستین ⇒
  یک ردیف «N پیامک بانکی تازه — بانک» با تا سه مبلغ؛ لمس ⇒ همه خوانده و صندوق پیامبانک (`payambank`). داده و کلید صندوق اعلان‌ها بی‌تغییر.
- **B229** — `ShortcutWriteRules.validate`: «از حساب/به حساب» دیگر الزامی نیست (WebView `!from?.trim()` رد می‌کرد؛ مرجع `invalid-from` همچنان مستند است).
  ذخیره با `fromAccount: ""` (همان کلید پشتیبان)؛ `AddTransactionRules.templateWallet` رشتهٔ خالی/فاصله را «بی حساب» می‌گیرد ⇒ ردیف دوم فرم خالی.
  برچسب فرم «اختیاری».
آزمون‌ها: JVM `BankSmsPageRulesTest`، `NotificationGroupRulesTest`، `RecurringWriteRulesTest` (B229)، `AddTransactionRulesTest`، `SmsCaptureUseCaseTest` (recognized)؛
Robolectric `PayambankScreenScreenshotTest`، `PayambankActionsScreenshotTest` (حذف همه، الگوها، کارت‌های بانک، هر دو تم)، `HomeHeaderScreenshotTest`
(ردیف‌های فشرده و دسته)؛ Node `tests/native-v201-phone-fixes.test.cjs` و به‌روزرسانی `native-ui-m8`/`native-n31`/`native-ui-design-sample-5`.
- **B230** (مالک ۱۰:۱۴، اصلاح ۱۰:۱۵) — در تم روشن، نوارهای وضعیت/ناوبری پس از پردهٔ آغاز چند صد میلی‌ثانیه سبز (#0C1F1D پرده) روی خانهٔ روشن می‌ماندند و
  سپس سفید می‌شدند. ریشه: (۱) `SystemBarChoice` تا پایان کامل محو ۲۴۰ms پرده (`gone`) سبک پرده را نگه می‌داشت، در حالی که محتوای زیر پرده از آغاز محو
  دیده می‌شد؛ (۲) `SystemBarsHost` رنگ را با `LaunchedEffect(style)` می‌گذاشت که یک قاب یا بیشتر پس از بازترکیب اجرا می‌شود. اکنون `StartupSplash` کدری
  خود را در هر قاب انیمیشن محو در `LocalSplashAlpha` می‌نویسد و `SystemBarsRoute` سبک صفحهٔ زیرین (خانه، تور، قفل…) را با سبک پرده به همان نسبت
  می‌آمیزد (`SystemBarStyle.blend`؛ آیکون‌ها با روشنایی رنگ آمیخته)؛ اعمال با `SideEffect` در همان قاب و فقط با تغییر سبک. طراحی پرده، پوستهٔ آغاز
  (`values/themes.xml` سبز) و رنگ‌های تم دست نخوردند؛ تم تیره همان آمیزش. بازگشت از پس‌زمینه پرده ندارد (`rememberSaveable`) و نوارها بی‌تغییر می‌مانند.
  آزمون Robolectric `StartupSplashBarsTest` (آمیزش هر دو تم، گزارش کدری میانی در محو و صفر پس از رفتن پرده)؛ Node `native-v201-phone-fixes` (B230).
- **انتشار v2.0.1** (۲۰۲۷-۰۱-۰۱) — CI روی head کد `fb72045` (run 53103160587) هر سه job سبز بی اصلاح تازه (B231 مصرف نشد). بازبینی تصاویر
  `native-screenshots` در هر دو تم: پیامبانک (فقط سربرگ ثابت، بقیه با پیمایش)، پنجرهٔ «حذف همهٔ پیامک‌ها» (کارت وسط روی پرده)، «ارسال الگوی جدید» کامل،
  «آخرین پیامک پیدا‌شده» بسته/باز، ردیف‌های فشرده و دسته‌ای مرکز اعلان‌ها، فرم میانبر با حساب «اختیاری» — بی بریدگی یا هم‌پوشانی. برچسب `v2.0.1`
  «مای مانی ۲.۰.۱» روی head همین سند، فایل `MyMoney-2.0.1-16.apk` (com.maymoney.app، 2.0.1/16، امضای release SHA-1
  `DE:60:EB:A1:7F:FA:19:99:B6:90:9D:E8:5F:64:CB:0B:0E:C7:97:58`) از artifact `my-money-native-apk` همان run.

### B231–B234 — اصلاح‌های تست گوشی مالک، نسخهٔ 2.0.2 (۲۰۲۷-۰۱-۰۱)
رفتار تازه/اصلاح Native (بیرون از هم‌ارزی WebView؛ WebView دست نخورد). منطق حسابداری، Room، قالب پشتیبان JSON و `hesabno:currency` بی‌تغییر؛ همیشه ریال.
- **B231** — ریشه: کارت باز «تراکنش‌ها» (`expanded`/`card`) در ViewModel می‌ماند و با بازگشت از زبانهٔ دیگر هنوز باز بود. `RouteNavigator` نوع هر جابه‌جایی
  (`RouteNav.FORWARD`/`BACK`/`TAB`) را می‌داند؛ زبانه‌های پایین برای زبانهٔ ترک‌شده و مقصد `onResetTab` را صدا می‌زنند ⇒ `TransactionsViewModel.collapse()`
  (کارت، درخواست پیمایش و ژرفای نگه‌داشته پاک). برگشت از فرم ویرایش/صفحهٔ زیرین آن را صدا نمی‌زند. آزمون JVM `TransactionsActionsViewModelTest`، `RouteNavigatorTest`.
- **B232** — ریشه: میزبان Native صفحه‌ها را با `when (screen)` می‌ساخت؛ صفحهٔ ترک‌شده از ترکیب بیرون می‌رفت و `rememberLazyListState`/`rememberScrollState`
  آن از دست می‌رفت ⇒ برگشت همیشه از بالا. اکنون هر صفحه درون `RouteMemory.Remember(key)` (`SaveableStateHolder.SaveableStateProvider`، مثل `saveState` در
  `NavHost`)؛ رفتن به جلو `forget(key)` مقصد را می‌زند (تازه از بالا)، برگشت نگه می‌دارد. «تراکنش‌ها» (Paging از ابتدا می‌خواند) پس از برگشت
  `initialLoadSize = max(pageSize, keptDepth + pageSize)` (سقف ۲۰۰۰ ردیف) تا جای پیشین بارگذاری‌شده باشد. آزمون JVM `RouteMemoryTest`.
- **B233** — ریشه (ادامهٔ B218): گیرنده پیش از هر اعلانی `device_preferences` و Room (پیامک‌ها، الگوها، حساب‌ها، فرستنده‌ها، نادیده‌ها) را با `runBlocking`
  می‌خواند؛ این کار با `withTimeoutOrNull` لغوشدنی نبود و اعلان سادهٔ مهلت هم پس از همان تشخیص بود. با فرایند سرد و صفحهٔ خاموش (HyperOS) یا قفل مشترک
  در دست خواندن صندوق، کار از پنجرهٔ پخش می‌گذشت و اعلانی نمی‌رفت (خواندن صندوق هنگام باز کردن برنامه بعداً اعلان می‌داد). اکنون `SmsIncomingFlow`:
  (۱) `SmsQuickRules.decide` فقط از متن PDUها، کتابخانهٔ بانک‌ها و `SmsQuickProfile` (فایل `no_backup/sms_quick_profile.txt`: «پیامک‌ها»/«اعلان‌ها» روشن،
  بانک‌های حساب‌دار، نادیده‌ها، فرستنده‌ها؛ نوشته پس از پردازش، خواندن صندوق و باز شدن برنامه) ⇒ اعلان اول با شناسهٔ اعلان سادهٔ همان پیامک؛ (۲) پردازش
  کامل زیر همان قفل در کوروتین جدا، انتظار لغوشدنی با سقف `WORK_TIMEOUT_MS` (زیر ۱۰ ثانیهٔ `goAsync`)؛ (۳) اعلان کامل همان اعلان را بی‌صدا جایگزین
  می‌کند، تکراری/«نادیده»/خلاصهٔ کهنه ⇒ اعلان اول برداشته، مهلت ⇒ می‌ماند (بی خلاصه و بانک شناخته ⇒ اعلان سادهٔ B218)؛ کلیدهای «نشان‌داده‌شده» در
  `sms_quick_shown.txt` (۱۰۰ آخر) تا خواندن صندوق دوباره اعلان ندهد. «گزارش دریافت پیامک» (`SmsReceiveLogRules`، ۳۰ رویداد، تازه‌ترین اول): زمان،
  مسیر (گیرنده/خواندن صندوق)، سرد/گرم، بانک شناخته، مبلغ خوانده، نتیجه (اعلان، نادیده، تکراری، دیر، خطا) و دلیل — هرگز متن یا شمارهٔ فرستنده؛ فایل
  `no_backup/sms_receive_log.txt` (بیرون از Room، Auto Backup، پشتیبان JSON و ابر). کارت بازشو زیر راهنمای پیامک «مدیریت دسترسی‌ها» (`SMS_RECEIVE_LOG_TAG`).
  آزمون JVM `SmsIncomingFlowTest`، `SmsQuickAndLogRulesTest`، `SmsCaptureUseCaseTest` (خلاصه)؛ Robolectric `SmsReceiveLogScreenshotTest` (هر دو تم).
- **B234** — ریشه: منوی ⋮ درون کارت حساب (`clip` سایه و ردیف `LazyColumn`) رسم می‌شد و کارت بعدی رویش می‌افتاد؛ نزدیک پایین بریده می‌شد. اکنون
  `OverflowMenuLayer` دور محتوای صفحه و `OverflowMenuAnchor` برای هر دکمه: منو بیرون از کارت‌ها روی لایهٔ صفحه (زیر فرم‌ها و پنجره‌ها)، لبهٔ چپ = لبهٔ چپ
  دکمه، زیر دکمه و اگر جا نیست رو به بالا (`OverflowMenuPlacement.place`)؛ لمس بیرون ⇒ بستن؛ سایهٔ منوی «…» ویجت‌های خانه. آزمون Robolectric
  `AccountsOverflowMenuScreenshotTest` (ردیف اول و آخر، هر دو تم).
آزمون‌ها: Node `tests/native-v202-phone-fixes.test.cjs`، به‌روزرسانی `native-b217-b220-sms-reliability`، `native-v201-phone-fixes` و `release-audit-native` (نسخه).
شمارهٔ بعدی B: **B235**؛ N بعدی: **N32**.
- **انتشار v2.0.2** (۲۰۲۷-۰۱-۰۱) — CI روی head کد `1449cd4` (run 53185874620) هر سه job سبز. دو اصلاح آزمون پیش از آن: `native-app-variant` صفحهٔ
  آغاز را در `RouteNavigator(if (installedAppEntry) SCREEN_HOME else SCREEN_MENU, …)` می‌جوید؛ `AccountsOverflowMenuScreenshotTest` دکمهٔ ⋮ را در درخت
  ادغام‌نشده (`useUnmergedTree`) پیدا می‌کند و برای ردیف آخر قاعدهٔ واقعی `OverflowMenuPlacement` را می‌سنجد (صفحهٔ حساب‌ها نوار زبانه ندارد؛ زیر کارت «افزودن»
  جا هست ⇒ منو زیر دکمه؛ رو به بالا فقط بی جا — آزمون JVM). بازبینی تصاویر `native-screenshots` در هر دو تم بی بریدگی یا هم‌پوشانی. برچسب `v2.0.2`
  «مای مانی ۲.۰.۲»، فایل `MyMoney-2.0.2-17.apk` (com.maymoney.app، 2.0.2/17، امضای release SHA-1 `DE:60:EB:A1:7F:FA:19:99:B6:90:9D:E8:5F:64:CB:0B:0E:C7:97:58`).

### B235–B238 و N33 — درخواست‌های مالک، نسخهٔ 2.0.3 (۲۰۲۷-۰۱-۰۲)
رفتار تازه Native (بیرون از هم‌ارزی WebView؛ WebView دست نخورد). مالک «بساز» گفت و نمونهٔ طراحی را لازم ندانست؛ پیاده‌سازی با سبک‌های موجود برنامه، هر دو تم.
منطق حسابداری، طرح Room، قالب پشتیبان JSON و `hesabno:currency` بی‌تغییر؛ همیشه ریال.
- **B235** — پیش‌تر (مثل `I9` WebView) جست‌وجو فقط سرگروه‌ها را فیلتر می‌کرد و برای دیدن زیرمجموعهٔ منطبق باید سرگروه را دستی باز کرد. اکنون
  `AccountsPageRules.view(…, autoExpand = true, searchToggles)` (فقط از `AccountsViewModel`): با جست‌وجوی ناخالی، سرگروهی با زیرمجموعهٔ منطبق باز است و فقط
  زیرمجموعه‌های منطبق را نشان می‌دهد؛ سرگروهی که فقط نامش منطبق است بسته و برجسته می‌ماند (باز کردنش همهٔ زیرمجموعه‌ها را نشان می‌دهد)؛ فهرست ساده همهٔ
  منطبق‌ها را برجسته می‌کند (`AccountsPageView.highlighted` ⇒ `AccountRowUi.matched`: حاشیهٔ ۱٫۵dp و زمینهٔ سبز کم‌رنگ سنجاق فعال هر تم). لمس سرگروه در
  حال جست‌وجو فقط `searchToggles` را عوض می‌کند و `expanded` دستی دست نمی‌خورد ⇒ خالی شدن جست‌وجو (یا فقط فاصله) `searchToggles` را پاک و باز بودن پیشین را
  برمی‌گرداند. جست‌وجوی تازه وقتی فهرست پایین رفته آن را تا زیر کارت چسبان جست‌وجو بالا می‌برد. بی `autoExpand` رفتار همان `I9` (آزمون مرجع
  `AccountsPageRulesTest.searchMatchesTheWebView` دست‌نخورده). آزمون JVM `AccountsSearchExpandRulesTest`، `AccountsSearchPinsViewModelTest`.
- **N33** — «سنجاق‌شده‌ها (دسترسی سریع)» (`PinnedSection`): یک ردیف افقی اسکرولی، تراشه‌های ۳۶dp (آیکون/لوگوی بانک ۱۸dp + `chipName`: نام تا ۱۲ نویسه و «…»)،
  فاصلهٔ ۶dp (۳–۴ تراشه در ۳۹۳dp)، محوشدن نرم ۱۸dp لبه‌ای که تراشهٔ پنهان دارد (`BlendMode.DstIn` روی لایهٔ offscreen)، «×» درون تراشه برداشته شد؛ لمس
  طولانی ⇒ پنجرهٔ کوچک «برداشتن سنجاق» (`UnpinMenu`، همان سبک منوی ⋮ روی `OverflowMenuLayer`) ⇒ همان کنش سنجاق. شمارندهٔ «N / ۱۵» می‌ماند؛ نوار هنگام
  جست‌وجو پنهان است.
- **B236** — سربرگ ویجت «میانبرهای سریع»: قرص «تنظیم میانبرها ›» و نشان تعداد برداشته شد؛ `WidgetCard(onSettings = …)` چرخ‌دندهٔ `WidgetSettingsButton`
  (اندازهٔ `WIDGET_MENU_BUTTON_SIZE` ۲۹٫۲۵dp، گوشهٔ ۱۱٫۲۵، زمینهٔ `WidgetMenuButton`، آیکون `Lucide.Settings` به رنگ «…») را در همان ردیف، ۶dp کنار «…»
  می‌گذارد؛ لمس ⇒ `HomeAction.ShortcutSettings` (همان مقصد قبلی). آزمون Robolectric `HomeShortcutsGearScreenshotTest`؛ `HomeScreenScreenshotTest` دکمه را با
  توضیح محتوا می‌جوید.
- **B237** — «مدیریت میانبرها»: پیکان‌های ↑↓ و کلید فعال/غیرفعال از ردیف برداشته شد؛ دستگیرهٔ ⠿ با `detectDragGesturesAfterLongPress` (لمس طولانی، سپس
  کشیدن؛ اسکرول صفحه پیش از لمس طولانی آزاد است) و `ShortcutDragState` (همان منطق `dragStart`/`dragOver`/`dragEnd` «تنظیمات صفحه اول»)؛ سبک همان: ردیف در
  حال کشیدن شفافیت ۰٫۴، `scale 0.98`، زمینه و حاشیهٔ `DragBg`/`DragBorder`، ردیف مقصد `TargetBorder` (`HomeWidgetsPalette` هر تم). رها کردن ⇒
  `RecurringViewModel.moveShortcutTo` ⇒ `EditShortcutsUseCase.moveTo` (جابه‌جایی‌های همسایهٔ پیاپی `move`، هر گام یک تراکنش). کلید نیست ⇒ `enabled` نادیده:
  `GetHomeQuickListsUseCase` همهٔ میانبرها را می‌دهد و میانبرهای غیرفعال پیشین در خانه دیده می‌شوند، بی نوشتن در پایگاه؛ فیلد `enabled` در Room و
  پشتیبان JSON همان می‌ماند (سازگاری قالب؛ WebView: `a.filter(enabled)`). آزمون JVM `ShortcutMoveToViewModelTest`، `GetHomeQuickListsUseCaseTest` (به‌روز)؛
  Robolectric `ShortcutsDragScreenshotTest` (فهرست و حالت کشیدن، هر دو تم؛ کشیدن واقعی با لمس طولانی ترتیب مخزن را عوض می‌کند).
- **B238** — `AmountKeypadPanel`: جعبهٔ تیرهٔ ۱۸۳px `valueBg` پشت عدد برداشته شد؛ عدد با `FitText` (از ۱۴sp تا کف ۸sp با گام ۰٫۵، `FitTextRules`) همیشه
  کامل و چپ‌چین کنار خط جداکنندهٔ «ریال»؛ دکمهٔ «×» نخستین فرزند ردیف راست‌به‌چپ ⇒ سمت راست. فرم ثبت (`AmountInput`): زمینهٔ `InputBg` برداشته شد،
  «۰» و مبلغ چپ‌چین (پیش‌تر وسط)، مبلغ با `FitText` کامل. همهٔ صفحه‌کلیدهای مبلغ (فرم ثبت، حساب، بودجه، وام، دوره‌ای) همین نمایشگر را دارند. آزمون JVM
  `FitTextRulesTest`؛ Robolectric `AmountFitScreenshotTest` (مبلغ ۲۱ رقمی کامل در صفحه‌کلید و فرم، «×» سمت راست، مبلغ کوتاه در لبهٔ چپ فیلد؛ هر دو تم).
آزمون‌ها: Node `tests/native-v203-phone-fixes.test.cjs`؛ به‌روزرسانی `native-v202-phone-fixes` و `release-audit-native` (نسخه). نسخه **2.0.3/18**.
شمارهٔ بعدی B: **B239**؛ N بعدی: **N34**.
- **انتشار v2.0.3** (۲۰۲۷-۰۱-۰۲) — CI روی head کد `102e99f` (run 53203241904) هر سه job سبز. run نخست 53202476666 روی `6bd2b41` فقط در
  `HomeShortcutsGearScreenshotTest` شکست خورد: اندازهٔ چرخ‌دنده و «…» 29.333334 در برابر 29.333332 (گرد شدن px برای ۲۹٫۲۵dp)؛ `102e99f` اندازه و ردیف دو دکمه را
  با رواداری نیم‌dp می‌سنجد (کد برنامه بی‌تغییر). بازبینی تصاویر `native-screenshots` در هر دو تم بی بریدگی یا هم‌پوشانی. برچسب `v2.0.3` «مای مانی ۲.۰.۳»،
  فایل `MyMoney-2.0.3-18.apk` (com.maymoney.app، 2.0.3/18، امضای release SHA-1 `DE:60:EB:A1:7F:FA:19:99:B6:90:9D:E8:5F:64:CB:0B:0E:C7:97:58`).
