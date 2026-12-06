# معماری کد Native (Clean Architecture + MVVM)

این سند قواعد ساختار کد Kotlin را در دورهٔ مهاجرت از WebView ثبت می‌کند. تا پایان مهاجرت، launcher تولیدی همچنان `MainActivity`/WebView است و ظاهر برنامه نباید تغییر کند.

## لایه‌ها (زیر `com.maymoney.app`)

| لایه | پکیج | مسئولیت | مجاز است وابسته باشد به |
|---|---|---|---|
| دامنه | `domain/` | Kotlin خالص: مدل‌ها، قراردادهای مخزن، منطق تاریخ شمسی و (بعداً) use caseها | هیچ لایهٔ دیگری؛ بدون Android/Room/serialization |
| داده | `data/` | Room، نگاشت‌گرها و پیاده‌سازی مخزن‌ها | `domain` |
| تزریق وابستگی | `di/` | ظرف دستی `AppContainer` که پیاده‌سازی‌ها را به قراردادها وصل می‌کند | `domain`، `data` |
| رابط کاربری | `ui/` | Compose؛ بعداً `ui/feature/<screen>/` با `Screen` + `ViewModel` | `domain` (مخزن‌ها را از `di` می‌گیرد) |

جهت وابستگی همیشه رو به داخل است: `ui → domain ← data`. دامنه هیچ‌چیز از بیرون نمی‌شناسد.

## ساختار فعلی

- `domain/model/`: مدل‌های ساده (`Account`، `Transaction`، `EmbeddedCheck`، `Cheque`، `Loan`، `Installment`، `Budget`، `FiscalYear`، `Shortcut`، `RecurringRule`، `BankSms`، `UserProfile`، `CatalogItem`، `CatalogMeta`، `StoredValue`) و `LegacyId` برای شناسه‌هایی که در JS گاهی عدد و گاهی رشته‌اند.
- `domain/repository/`: فقط interface (`ListRepository<T>` پایه و یک مخزن برای هر مدل).
- `domain/JalaliDate.kt` و `JalaliDatePickerRules.kt`: منطق تاریخ شمسی، بدون تغییر.
- `domain/usecase/`: use caseهای دفترکل (`Get*UseCase`) و محاسبه‌گرهای خالص مرجع در `domain/usecase/ledger/` (مرحلهٔ ۴؛ GUIDE بخش ۵.۱).
- `data/local/db/`: `AppDatabase` (فایل جدید `maymoney_native.db`)، `TransactionRunner` و `RoomTransactionRunner`.
- `data/local/entity/`: موجودیت‌های Room با پسوند `Entity`.
- `data/local/dao/`: DAOها با پسوند `Dao`.
- `data/local/query/`: متن کوئری‌های تجمیعی (`LedgerSql`) و سطرهای نتیجه (`*Row`)؛ DAO و آزمون JVM همان ثابت‌ها را اجرا می‌کنند.
- `data/mapper/`: `*EntityMapper` (Entity ⇄ دامنه، به‌صورت extension) و `*JsonMapper` (JSON نسخهٔ WebView ⇄ دامنه)؛ ابزار مشترک JSON در `data/mapper/json/`.
- `data/repository/`: `*RepositoryImpl` که interfaceهای دامنه را پیاده می‌کنند.
- `di/AppContainer.kt`: همه‌چیز lazy؛ هنوز هیچ Activity آن را نمی‌سازد.

## قواعد

1. هر فایل یک نوع سطح‌بالا دارد و هم‌نام آن است؛ فایل همه‌کاره ممنوع.
2. interfaceهای عمومی KDoc دارند.
3. دادهٔ قدیمی بی‌اتلاف می‌ماند: هر کلید ناشناخته، null صریح یا مقدار با نوع غیرمنتظره در `extraJson` نگه داشته می‌شود. مبالغ Long به همان واحدی‌اند که JS نوشته و تاریخ‌ها رشتهٔ شمسی `yyyy/MM/dd`.
4. نگاشت‌گرها و مخزن‌ها هیچ قاعدهٔ حسابداری را تفسیر یا اصلاح نمی‌کنند؛ قواعد مانده در `src/domain/ledger.js` مرجع‌اند تا با آزمون تفاضلی به `domain/usecase` منتقل شوند.
5. Hilt فعلاً اضافه نمی‌شود؛ DI دستی ساده‌تر است و CI را در خطر نمی‌گذارد. اگر تعداد ViewModelها زیاد شد دوباره بررسی می‌شود.
6. هیچ کد جدیدی نباید فایل `hesabno_native_store.db` یا مسیرهای WebView را تغییر دهد.

این قواعد با `tests/native-room-data-layer.test.cjs` (خلوص دامنه، جهت وابستگی، یک نوع در هر فایل، پسوندها و وصل‌نبودن به UI) و آزمون‌های JVM زیر `app/src/test/java/com/maymoney/app/data` بررسی می‌شوند.
