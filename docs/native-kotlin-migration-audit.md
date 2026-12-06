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
