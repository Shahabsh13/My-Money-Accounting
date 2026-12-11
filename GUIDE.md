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
| دامنه | `domain/` | Kotlin خالص: `model/`، `repository/` (فقط interface)، `usecase/` (`*UseCase` + محاسبه‌گرهای خالص در `usecase/ledger`)، `JalaliDate` | هیچ؛ بدون Android/Room/serialization |
| داده | `data/` | `local/db` (AppDatabase)، `local/entity` (*Entity)، `local/dao` (*Dao)، `local/query` (متن SQL و سطرهای تجمیعی)، `mapper/` (*EntityMapper و *JsonMapper)، `repository/` (*RepositoryImpl) | domain |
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
- مهاجرت یک‌باره: `domain/migration` (`LegacyKeyValueSource`، `LegacyDataMigrator`، `LegacyMigrationReport`) و `data/migration` (`LegacyDataMigratorImpl`، `LegacySnapshotParser`، `RoomNativeSnapshotWriter`) + `data/local/legacy/SqliteLegacyKeyValueSource` (فقط `OPEN_READONLY`). نشانگر و گزارش در `stored_values` با کلید `native:legacy_migration:v1`. از مرحلهٔ ۵الف: `data/migration/LegacyDataMigratorFactory` (تنها جایی که مسیر دیتابیس WebView را می‌سازد) ← `AppContainer.legacyDataMigrator` ← `ui/feature/nativemigration` (`NativeMigrationViewModel` فقط interface دامنه را می‌شناسد) ← کارت «مهاجرت داده به Native» در پیش‌نمایش debug. باز کردن صفحه فقط گزارش قبلی را می‌خواند؛ مهاجرت، انتقال دوباره (`force`) و پاک کردن دادهٔ Native فقط با دکمه (دو مورد آخر با تأیید). `MainActivity` و manifest تولیدی هیچ ارجاعی ندارند.

### تصمیم داده (۱۴۰۵/۰۹/۱۹ — 2026-12-10، تصمیم صاحب پروژه)
- پس از **یک مهاجرت نهایی** از `kv_store`، پایگاه دادهٔ Room بومی (`maymoney_native.db`) **تنها منبع اصلی داده** می‌شود و WebView کنار می‌رود.
- تا آن زمان هر نوشتن Native فقط در پایگاه دادهٔ پیش‌نمایش (همان `maymoney_native.db` در نسخهٔ debug) است و دادهٔ WebView (`kv_store`) دست نمی‌خورد.

## ۵.۱ دفترکل، مانده‌ها و جمع‌ها (مرحلهٔ ۴)
مرجع قواعد: `src/domain/ledger.js` (+ `accounts.js`)، `reporting.js` (`statement`، `monthly`) و `reports.js` (`splitTransaction`). نسخهٔ Kotlin خط‌به‌خط همان است و با آزمون تفاضلی قفل شده؛ هیچ قاعده‌ای «اصلاح» نشده است.

**use caseها** (`domain/usecase`، هنوز به UI وصل نیستند؛ فقط در `AppContainer` ساخته می‌شوند):
| use case | خروجی | معادل JS |
|---|---|---|
| `GetAccountBalancesUseCase` | مانده، مانده‌ی اولیه، بدهکار، بستانکار و تعداد سند همهٔ سرفصل‌ها (با roll-up والد/فرزند) | `ledger.balancesForAll` |
| `GetAccountBalanceUseCase` | ردیف یک حساب با شناسه | `ledger.balanceOf` |
| `GetAccountStatementUseCase` | صورت‌حساب با مانده‌ی روان، مانده‌ی ابتدا/انتهای بازه | `reporting.statement` |
| `GetMonthlyTotalsUseCase` | درآمد/هزینه/کارمزد/خالص هر ماه (`YYYY/MM`) | `reporting.monthly` |
| `GetPeriodTotalsUseCase` | همان جمع برای یک بازه یا سال مالی (`startDate..endDate`) | `splitTransaction` روی اسناد بازه |

**محاسبه‌گرهای خالص** (`domain/usecase/ledger`، پیاده‌سازی مرجع): `JsText` (trim و `nameKey` دقیق JS)، `AccountTree`، `AccountContext`، `LedgerStep` (گام سند = `applyTransaction`)، `LedgerBalanceCalculator`، `AccountStatementCalculator`، `TransactionSplitter`، `LedgerTotalsCalculator`، `LedgerAccountsSource` (سرفصل‌های `hesabno:accounts_v5`) و `RefundSourceResolver`.

قواعد و رفتارهای عجیبِ عمداً بازتولیدشده:
- تطبیق حساب با `nameKey` = trim + lowercase؛ مجموعهٔ نام حساب والد شامل همهٔ نوادگان؛ مانده‌ی اولیه = جمع حساب و نوادگان (و هر حساب با همان شناسه). حساب بی‌نام والد می‌شود ولی فرزند/نام‌دار نیست. برای نام تکراری، `accountGroup` آخرین حساب را برمی‌گرداند (مثلاً بانکی هم‌نام یک حساب درآمد در تفکیک «درآمد» حساب می‌شود).
- چک: bank/cash/asset فقط سند بدون چک یا `cleared` را می‌بینند؛ حساب bank/cash/asset که نامش «اسناد دریافتنی» دارد با **هر** چک درآمدی و liability با «اسناد پرداختنی» با **هر** چک هزینه‌ای لمس می‌شود؛ چک برگشتی/مسترد (`debtCanceled` یا متن/وضعیت برگشتی) اصل سند را خنثی می‌کند ولی کارمزد می‌ماند؛ در تفکیک فقط `bounced` حذف می‌شود.
- کارمزد: bank/cash/asset (غیربرگشتی: حساب سند یا بانک چک؛ برگشتی: `feeAccount`)، هزینه‌ها با `feeAccount` یا نام‌های ثابت کارمزد؛ سند مرکب با `feeAccount || account`. در تفکیک `fee = feeAmount × علامت` حتی اگر منفی باشد.
- برش بازه و تاریخ: مقایسهٔ **رشته‌ای**؛ تاریخ بی‌صفر مثل `1405/1/7` کلید ماه `1405/1/` می‌گیرد و در بازهٔ `1405/01/01..` نمی‌افتد (همان JS). ترتیب مانده‌ی روان = ترتیب ثبت (`position`) نه تاریخ.
- مبلغ‌ها Long ریالی‌اند (تبدیل ریال/تومان فقط نمایش است). مبلغ غیرعددی (رشته‌ای یا گم‌شده) که JS با آن NaN یا رشتهٔ چسبیده می‌سازد، در Kotlin پرچم `invalidAmount` را روشن می‌کند.
- تفاوت‌های مستندشده با JS (فقط دادهٔ خرابی که اپ هرگز نمی‌نویسد): مبلغ کسری/رشته‌ای در `feeAmount`، `initialBalance` یا ردیف‌های مرکب، و `Number("123")` در رسید برگشت وجه؛ نام حساب یا `isCompound` غیررشته/غیربولی؛ چرخهٔ والد/فرزند (JS سرریز پشته می‌دهد، Kotlin قطع می‌کند).

**کوئری‌های تجمیعی** (`data/local/query/LedgerSql` ← `LedgerDao` ← `LedgerRepositoryImpl` روی `Dispatchers.IO`): چون اثر هر سند خطیِ مبلغ است و «لمس حساب» فقط به امضای سند بستگی دارد، اسناد با `GROUP BY` روی امضا (حساب، طرف، مقصد، کارمزد، نوع، روش، وضعیت چک، برگشتی، کارمزد مثبت) و `SUM(amount)` جمع می‌شوند و همان `LedgerStep` با وزن تعداد سند اعمال می‌شود:
- `BALANCE_BUCKETS` (اسناد ساده)، `BALANCE_LEG_SUMS` (جمع `transaction_legs` بر حساب/طرف/برگشتی)، `COMPOUND_SIGNATURES` (`group_concat` حساب‌های ردیف برای شمارش و کارمزد سند مرکب)؛
- `SPLIT_BUCKETS[_BETWEEN]` و `SPLIT_LEG_SUMS[_BETWEEN]` (با تاریخ؛ بازه با `date BETWEEN` روی ایندکس `date`)؛
- سند مرکب نامنظم (JSON تفکیک‌نشده) تک‌به‌تک؛ صورت‌حساب فقط اسنادی را می‌خواند که نام خامشان به حساب می‌خورد (`REFERENCED_NAMES` ← `DOCUMENTS_REFERENCING` تکه‌های ۱۵۰تایی) + سندهای چکی/کارمزددار در صورت نیاز؛ `REFUND_SOURCE_CATEGORY` فقط برای رسیدهای برگشت وجه بی‌گروه.
- هیچ کوئری‌ای کل جدول اسناد را لود نمی‌کند (آزمون ساختاری قفل می‌کند). شِما تغییری نکرد (نسخه همچنان ۱).

**گردش کار آزمون:**
- `node tools/js/native-ledger-fixtures.cjs --write` با کد واقعی JS فایل `app/src/test/resources/ledger/js-ledger-fixtures.json` را می‌سازد (۵ مجموعه: دو بذر corpus گزارش‌ها، حساب‌های بسط‌یافته، هر ۱۹۷ سرفصل پیش‌فرض با انتقال/مرکب/چک/کارمزد، و حالت‌های لبه). `tests/native-ledger-fixtures.test.cjs` در CI بررسی می‌کند فایل commit‌شده با خروجی تازه یکی است؛ هر تغییر قاعدهٔ JS ⇒ بازتولید fixture و هم‌گام کردن Kotlin.
- JVM: `LedgerJsDifferentialTest` (مرجع خالص Kotlin = خروجی JS) و `LedgerSqlAggregatesTest` (کوئری‌های واقعی `LedgerSql` روی SQLite با sqlite-jdbc و جدول‌های ساخته‌شده از شِمای exportشده + `LedgerRepositoryImpl` + use caseها = مرجع خالص = JS).
- اجرای محلی بدون Android SDK ممکن است: JDK 17 + `kotlinc` و jarهای coroutines، serialization، room-common، junit و sqlite-jdbc (فقط فایل‌های domain و data غیر Android).

## ۶. روش کار (بخش‌به‌بخش)
برای هر بخش:
1. رفتار و ظاهر همان بخش را در نسخهٔ WebView بررسی کن (اسکریپت‌ها، CSS، کلیدهای داده).
2. منطق را در `domain/usecase` با آزمون JVM بنویس؛ برای منطق مالی آزمون تفاضلی در برابر JS.
3. لایهٔ داده و repository لازم را کامل کن.
4. صفحهٔ Compose را با همان ظاهر بساز، پشت feature flag یا فقط در debug.
5. push روی `kotlin`، صبر تا سبز شدن هر دو job در CI (آزمون‌ها + ساخت APK).
6. یادداشت پیشرفت را به `docs/native-kotlin-migration-audit.md` اضافه کن و همین راهنما را اگر چیزی عوض شد به‌روز کن.
7. بخش بعدی را از فهرست «کارهای باقی‌مانده» (بخش ۷) بردار. APK دیباگ فقط وقتی ساخته و برای تست روی گوشی (Poco X7 Pro) تحویل می‌شود که **همهٔ بخش‌های ظاهری** کامل شده باشند (قانون APK، درخواست صاحب پروژه).

## ۷. نقشهٔ راه و وضعیت
| # | مرحله | وضعیت |
|---|---|---|
| 1 | پایهٔ Kotlin/Compose، تاریخ شمسی، انتخابگر تاریخ، اعداد، تم | ✅ انجام شد |
| 2 | رفع CI (`allowBackup`) + لایهٔ Room با معماری تمیز | ✅ انجام شد (CI سبز، run 47624971948) |
| 3 | مهاجرت یک‌باره و برگشت‌پذیر دادهٔ `kv_store` به Room + جدا کردن ردیف‌های سند مرکب + exportSchema | ✅ انجام شد (وصل‌نشده؛ اجرا با UI در مراحل بعد) |
| 4 | use caseهای حساب‌ها، دفترکل و مانده‌ها با آزمون تفاضلی | ✅ انجام شد (وصل‌نشده؛ بخش ۵.۱؛ build و JVM در run 47680549888 سبز، ولی job آزمون JS آن run فقط با آزمون‌های زمانی UI قرمز بود؛ هر دو job سبز: run 47682383414) |
| 5 | صفحه‌های اصلی: خانه، تراکنش‌ها، ثبت تراکنش | ⏳ در حال انجام: ۰ (پایدارسازی آزمون fiscal-datepicker) ✅؛ ۵الف (اتصال مهاجر به پیش‌نمایش debug) ✅؛ ۵ب خانه: ۵ب-۱ (سربرگ، خوشامد/تاریخ، hero، سه دکمه، نوار پایین؛ تم تیره) ✅؛ ۵ب-۲الف (کارت‌های ثابت چک/پیامبانک، نوار طلب و بدهی اشخاص، ترتیب ویجت‌ها) ✅؛ ۵ب-۲ب (هزینه‌ها/درآمدهای امروز) ✅؛ ۵ب-۳ (نمودار افقی و دایره‌ای) ✅ کد، ۵ب-۴الف (میانبرها، دوره‌ای) ✅، ۵ب-۴ب (وام‌ها، بانک‌ها) ✅، ۵ب-۴ج (آخرین تراکنش‌ها) ✅، ۵ب-۵ (تم روشن خانه با `hesabno:theme`، `HomePalette`) ✅؛ ۵ج (دفتر تراکنش‌ها: فقط-خواندنی، Paging 3، جست‌وجوی SQL، تم تیره/روشن، از «مشاهده همه»/زبانهٔ تراکنش‌ها در پیش‌نمایش debug) ✅؛ ۵د (فرم ثبت سند ساده؛ **آزمایشی و فقط debug**: ذخیره فقط در پایگاه دادهٔ Native، نه `kv_store`؛ پیش‌فرض در انتظار تأیید کاربر) ✅؛ ۵ه-۱ (انتخابگر درختی حساب `Mr` در فرم ثبت، فقط-خواندنی) ✅؛ ۵ه-۲ (لمس میانبرهای خانه ← فرم پیش‌پر؛ مقصدهای غیر Native فهرست شده در ممیزی) ✅؛ ۵ه-۳الف (صفحه‌کلید مبلغ بومی 214) ✅؛ ۵ه-۳ب (تقویم `Nk` با «تأیید تاریخ» و حد سال مالی) ✅؛ ۵ه-۳ج (تم روشن فرم ثبت) ✅؛ ۵ه-۳د (تم روشن انتخابگر درختی حساب، `AccountPickerPalette`) ✅؛ ۵f صفحهٔ فقط-خواندنی «سرفصل حساب‌ها» (`I9`، بدون مانده مثل WebView): ۵f-1 (قواعد دامنه `AccountsPageRules` + آزمون مرجع WebView) ✅؛ ۵f-2/۳ (رابط Compose تیره و روشن، فقط-خواندنی؛ در پیش‌نمایش debug از نوار اشخاص و از «بیشتر» بومی؛ سنجاق/منوی ⋮/«افزودن …» فقط ظاهر) ✅؛ ۵g صفحهٔ فقط-خواندنی «بیشتر و امکانات»: ۵g-1 (قواعد دامنه `MorePageRules` + آزمون مرجع WebView) ✅؛ ۵g-2 (رابط Compose تیره و روشن، فقط-خواندنی؛ زبانهٔ «بیشتر» در پیش‌نمایش debug ← «بیشتر» بومی ← «سرفصل حساب‌ها»؛ بقیهٔ گزینه‌ها فقط ظاهر) ✅؛ ۵h صفحهٔ فقط-خواندنی «گزارش‌ها» (حالت ساده `rq`): ۵h-1 (قواعد دامنه `SimpleReportRules`/`ReportPeriodRules` + آزمون مرجع WebView، `Cs` بدون جست‌وجوی سند اصلی) ✅؛ ۵h-2 (رابط Compose تیره و روشن با نمودارهای مقایسه/روزانه/دایره‌ای روی Canvas، فقط-خواندنی؛ زبانهٔ «گزارش‌ها» در پیش‌نمایش debug؛ «پیشرفته»، ریز سرفصل و بازهٔ دلخواه فقط ظاهر) ✅؛ ۵i صفحهٔ فقط-خواندنی «چک‌ها و اسناد صیادی» (`B9` + 115/138/140/143): ۵i-1 (قواعد دامنه `ChequePageRules` + آزمون مرجع WebView) ✅؛ ۵i-2 (رابط Compose تیره و روشن، فقط-خواندنی؛ «بیشتر» بومی ← «چک‌ها و اسناد صیادی»؛ دکمه‌های تغییر وضعیت فقط ظاهر) ✅؛ ۵j صفحهٔ فقط-خواندنی «وام‌ها و تسهیلات» / «خرید و اقساط» (`Sq` + 195/197/105/069): ۵j-1 (قواعد دامنه `LoanPageRules` + `LoanPageRepositoryImpl` + آزمون مرجع WebView) ✅؛ ۵j-2 (رابط Compose تیره و روشن، فقط-خواندنی؛ «بیشتر» بومی ← «وام و خریدهای اقساطی»؛ ثبت/ویرایش/حذف/پرداخت فقط ظاهر) ✅؛ اصلاح چهار ناسازگاری 5j به درخواست کاربر، فقط Native (در حال پرداخت = هر تسویه‌نشده، قسط بی‌مبلغ = ۰، مانده قرعه‌کشی = کل − سهم‌های پرداخت‌شده، آیکون با شناسهٔ وام؛ ممیزی: «اصلاحات ناسازگاری‌های 5j به درخواست کاربر») ✅؛ ۵k صفحهٔ فقط-خواندنی «بودجه‌بندی هوشمند» (`Mq` + 212): ۵k-1 (قواعد دامنه `BudgetPageRules` + `BudgetPageRepositoryImpl` + آزمون مرجع WebView، `1b9b9b8`) ✅ کد؛ ۵k-2 (رابط Compose تیره و روشن، فقط-خواندنی؛ «بیشتر» بومی ← «بودجه‌بندی هوشمند»؛ افزودن/ویرایش/حذف/مدل ۵۰-۳۰-۲۰/ثبت هزینه فقط ظاهر؛ مقایسهٔ تصویری و اصلاح `d306ec4`) ✅؛ ۵l صفحهٔ فقط-خواندنی «پیامبانک هوشمند» (`zq`، زبانهٔ صندوق): ۵l-1 (قواعد دامنه `BankSmsPageRules` + `BankSmsPageRepositoryImpl` روی `bank_sms` + آزمون مرجع WebView) ✅ کد؛ ۵l-2 (رابط Compose تیره و روشن، فقط-خواندنی؛ «بیشتر» بومی ← «پیامبانک»؛ زبانه‌های تحلیل/الگو، دریافت از گوشی، نوع/وضعیت/حذف/ثبت فقط ظاهر) ✅ کد، مقایسهٔ تصویری و اصلاح انجام شد |
| 6 | چک، وام و اقساط، بودجه، گزارش‌ها، سال مالی | ⏳ چک (۵i) ✅، وام و اقساط (۵j) ✅، گزارش‌های ساده (۵h) ✅، بودجه (۵k) ✅، پیامبانک فقط-خواندنی (۵l) ✅؛ سال مالی و گزارش پیشرفته مانده (فهرست پایین) |
| 7 | امکانات اندروید: پیامک بانکی، اعلان، اثر انگشت، پشتیبان و Google Drive، ویجت | ⬜ |
| 8 | حذف WebView پس از برابری کامل | ⬜ |

### کارهای باقی‌مانده به ترتیب (به‌روز: ۱۴۰۵/۰۹/۲۰ — 2026-12-11، پایان ۵l)
**فاز الف: صفحه‌های ظاهری (فقط-خواندنی، هر کدام از «بیشتر» بومی وصل می‌شود؛ هر صفحه حدود دو برش domain + UI):**
1. ~~بودجه‌بندی هوشمند~~ ✅ (۵k؛ CI سبز روی `d306ec4`، run 48660490015).
2. ~~پیامبانک (۵l)~~ ✅ (۵l-1 `f39632d`، ۵l-2 `629836a` + اصلاح‌های `56e4208`/`af0aee0`/`8e5372b`؛ مقایسهٔ تصویری در ممیزی ۵l-2). اگر CI آخرین head قرمز بود: لاگ job «Build debug APK» را ببین و فقط همان را اصلاح کن. دو اختلاف تصویری کوچک (شکستن دوخطی «الگوهای پیامک» و کوچک‌سازی متن خام) اصلاح شد: برچسب‌های زبانه با شکست خط صریح، و متن خام با قلم واقعی `font-mono` در WebView یعنی وزیرمتن + `tnum` (ممیزی ۵l-2). **قاعدهٔ عمومی:** هر `font-mono` در WebView = وزیرمتن با `tnum`؛ در Native `fontFeatureSettings = "tnum"` بگذار. اصلاح نهایی `40676fa`/`3efdf73`، CI سبز (run 48721781147) و مقایسه منطبق — ✅ کامل. **بند بعدی: بند ۳.**
3. دوره‌ای و میانبرهای سریع
4. پروژه‌ها و اعضای خانواده
5. تنظیمات پایه + مدیریت دسترسی‌ها
6. سال مالی و دوره‌های مالی
7. فایل‌های خروجی و گزارش‌ها + پشتیبان‌گیری و بازیابی
8. ویرایش پروفایل
9. گزارش‌ها: حالت پیشرفته، ریز سرفصل، بازهٔ دلخواه، tooltip روزانه، جزئیات تراکنش

**فاز ب:** ساخت و تحویل APK دیباگ فقط پس از کامل شدن همهٔ فاز الف؛ تست روی گوشی.

**فاز ج: وصل کردن دکمه‌های نوشتن، صفحه‌به‌صفحه** طبق «تصمیم داده» (بخش ۵): تا مهاجرت نهایی فقط در پایگاه دادهٔ پیش‌نمایش. دکمه‌های فعلاً فقط-ظاهر در ممیزی هر صفحه فهرست شده‌اند (خانه، حساب‌ها، گزارش‌ها، چک‌ها، وام‌ها و …).

**فاز د:** مهاجرت نهایی، Room تنها منبع داده، حذف WebView (مرحلهٔ ۸).

**تصمیم‌های در انتظار صاحب پروژه:** انتخابگر تاریخ به‌صورت لایهٔ درون‌صفحه؛ تأیید اصلاح رنگ‌های Native در ۵ه-۳ج/۵ه-۳د؛ ناسازگاری چک برگشتی (`Cs` در هسته در برابر اسکریپت 159)؛ حالت ذخیرهٔ ۵د؛ گزارش تست گوشی ۵الف؛ در کارت قرعه‌کشی، «مانده تقسیط‌شده» اکنون با «مانده اقساط» یکی است (نمایش مبلغ کل سهم در خانهٔ دوم؟).

**نکتهٔ عملی:** JDK محلی نیست؛ Kotlin فقط در CI کامپایل می‌شود. مرجع WebView با Playwright/Chromium headless در 393×873 گرفته می‌شود (یادداشت‌های هر صفحه در ممیزی).

## ۸. CI و آزمون‌ها
- workflow `.github/workflows/build-debug-apk.yml` روی شاخهٔ `kotlin`: `npm test` (آزمون‌های JS) + `testDebugUnitTest` (JVM) + `assembleDebug` و آپلود artifact با نام `my-money-debug-apk`.
- اجرای محلی آزمون‌های JS: `npm ci && npm test`.
- fixture تفاضلی دفترکل: `node tools/js/native-ledger-fixtures.cjs --write` (بخش ۵.۱)؛ آزمون JVM کوئری‌ها به `testImplementation 'org.xerial:sqlite-jdbc'` نیاز دارد.
- artifact دوم `room-schema` محتوای `app/schemas` را از CI بیرون می‌دهد تا فایل شِما commit شود (محیط محلی JDK ندارد).
- `tests/fiscal-datepicker.test.cjs` قبلاً روی CI گاهی قرمز می‌شد: علت، انتظار با زمان ثابت (`wait(100)`) پس از انتخاب تاریخ پایان بود که زیر بار CPU برای بسته شدن تقویم کافی نبود. اکنون هر گام تا رسیدن به وضعیت مورد انتظار polling می‌کند (کف همان تأخیر قبلی، سقف ۱۰ ثانیه)؛ assertionها دست نخورده‌اند. برای آزمون‌های UI تازه هم به جای `wait(ms)` ثابت، منتظر وضعیت بمانید. resolve افزونهٔ KSP هم گاهی گذرا شکست می‌خورد؛ یک rerun کافی است.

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


## مقایسهٔ تصویری صفحه‌های Native با WebView (از مرحلهٔ ۵ب)

- **مرجع:** صفحهٔ واقعی WebView با Chromium headless در 393×873 (اندازهٔ Poco X7 Pro) و دادهٔ نمونهٔ ثابت عکس‌برداری می‌شود؛ رنگ‌ها، اندازه‌ها، فاصله‌ها و شعاع‌ها از computed style همان صفحه برداشته می‌شوند (rem برنامه = 15px؛ CSS px = dp). رنگ‌های oklch/oklab تیلویند به sRGB تبدیل می‌شوند.
- **Native:** آزمون‌های Robolectric (`HomeScreenScreenshotTest` و از ۵ج `TransactionsScreenScreenshotTest`، گرافیک native، `sdk = 34` چون SDK 35 در Robolectric به JDK 21 نیاز دارد) همان صفحه را با همان داده رندر و در `app/build/home-screenshots` ذخیره می‌کند؛ CI آن را با نام `native-screenshots` منتشر می‌کند.
- اندازهٔ قلم صفحه‌های Native مثل WebView (textZoom ثابت) با بزرگ‌نمایی متن سیستم تغییر نمی‌کند (`fontScale = 1`).
- آیکون‌ها همان مسیرهای SVG lucide هستند (`ui/components/LucideIcon.kt`).
- قرار: تا وقتی ظاهر همهٔ بخش‌های یک صفحه کامل نشده، نسخهٔ دیباگ برای تست روی گوشی معرفی نمی‌شود (درخواست کاربر).
