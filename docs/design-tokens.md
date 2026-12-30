# توکن‌های بصری استخراج‌شده از CSS برنامه (فاز ۲)

هدف: ظاهر نسخهٔ Kotlin/Compose با همان چیزی که امروز در `main` (WebView) دیده می‌شود یکی شود.
این سند منبع هر مقدار را ثبت می‌کند تا بعداً قابل بازبینی و اصلاح باشد.

## ۱. منبع

همهٔ مقادیر از `webview-reference/assets/src/styles/*.css` استخراج شده‌اند (بدون حدس):

| گروه | مقدار | منبع در CSS |
|---|---|---|
| تم تیره: پس‌زمینه | `#0E1117` | `--bg` |
| تم تیره: سطح | `#171B24` | `--card` |
| تم تیره: سطح دوم | `#1F2430` | `--card2` |
| تم تیره: متن | `#EEF1F6` | `--fg` |
| تم روشن: پس‌زمینه | `#F8FAFC` | پرتکرارترین مقدار `background` (۲۳ بار) |
| تم روشن: سطح | `#FFFFFF` | `background: #fff` |
| تم روشن: سطح دوم | `#F1F5F9` | `background: #f1f5f9` (۸ بار) |
| تم روشن: متن اصلی | `#0F172A` | `color:#0f172a` (۱۴ بار) |
| تم روشن: متن ثانویه | `#64748B` | `color:#64748b` (۱۸ بار) |
| تم روشن: حاشیه | `#E2E8F0` | `#e2e8f0` (۱۷ بار) |
| لهجه/موفقیت | `#047857` / `#10B981` / `#34D399` | emerald-700/500/400 در استایل‌ها |
| خطر | `#DC2626` | `#dc2626` |
| شعاع گوشه | `12/13/14/16px` و `999px` | `border-radius` پرتکرار |
| فاصله | مقیاس ۴dp | `--spacing: .25rem` + `padding/gap` |
| اندازهٔ متن | 9/10/11/12/13/14/20px | `font-size` پرتکرار |
| ارتفاع خط | ~۱٫۵ | `line-height` پیش‌فرض بدنه |

## ۲. فونت

- برنامه با `Vazirmatn` (وزن ۴۰۰/۵۰۰/۷۰۰) رندر می‌شود: `@font-face` در `styles/010-core-base.css` و فایل‌ها در `assets/assets/fonts/*.woff2`.
- Compose فایل WOFF2 را نمی‌خواند، بنابراین همان فایل‌ها با `fontTools` به TTF تبدیل شدند:
  `app/src/main/res/font/vazirmatn_regular.ttf`، `vazirmatn_medium.ttf`، `vazirmatn_bold.ttf` (هرکدام ~۱۲۰KB).
- بازتولید:
  ```bash
  python3 -m venv /tmp/fontenv && /tmp/fontenv/bin/pip install fonttools brotli
  /tmp/fontenv/bin/python - <<'PY'
  from fontTools.ttLib import TTFont
  for src, dst in [("Vazirmatn-400", "regular"), ("Vazirmatn-500", "medium"), ("Vazirmatn-700", "bold")]:
      f = TTFont(f"webview-reference/assets/assets/fonts/{src}.woff2")
      f.flavor = None
      f.save(f"app/src/main/res/font/vazirmatn_{dst}.ttf")
  PY
  ```

## ۳. نگاشت به Compose

| CSS | Compose |
|---|---|
| `--bg` / `background` | `colorScheme.background` |
| `--card` | `colorScheme.surface` |
| `--card2` | `colorScheme.surfaceVariant` |
| `--fg` / متن اصلی | `colorScheme.onBackground` / `onSurface` |
| متن ثانویه `#64748B` | `colorScheme.onSurfaceVariant` |
| حاشیه `#E2E8F0` | `colorScheme.outline` |
| emerald لهجه | `colorScheme.primary` |
| `border-radius: 12/14/16/20` | `MayMoneyShapes.Small/Medium/Large/Card` |
| `padding/gap` مقیاس ۴ | `MayMoneySpacing.Xs..Xxl` |
| `font-size` 20/16/14/13/12/10 | `typography.titleLarge/titleMedium/bodyLarge/bodyMedium/bodySmall/labelSmall` |

پیاده‌سازی: `app/src/main/java/com/maymoney/app/ui/theme/AppTheme.kt` (`MayMoneyPalette`, `MayMoneySpacing`, `MayMoneyShapes`, `Vazirmatn`, `MayMoneyTheme`).

## ۴. پورت اعداد

- `app/src/main/java/com/maymoney/app/core/format/Numbers.kt` پورت یک‌به‌یک `src/domain/numbers.js` است:
  ارقام فارسی، نرمال‌سازی (فقط U+06F0..U+06F9)، جداکننده‌ها، گرد کردن نیم‌به‌بالا، ورودی منفی/خالی، جمع ماه با clamp.
- کبیسه/طول ماه از `JalaliCalendar` استفاده می‌کند تا دو پیاده‌سازی از هم جدا نشوند.
- آزمون: `app/src/test/java/com/maymoney/app/core/format/NumbersTest.kt` با بردارهای طلایی تولیدشده از اجرای واقعی JS.

## ۵. چیزهایی که هنوز یکسان نیستند

1. انیمیشن‌ها و انتقال صفحه‌ها (CSS transition) هنوز پیاده نشده‌اند.
2. آیکون‌ها و تصاویر SVG/PNG از `assets/icon` به `res/drawable` منتقل نشده‌اند.
3. تفاوت‌های دقیق سایه/بلور پس‌زمینه (backdrop blur) در Compose نیاز به معادل دستی دارد.
4. تأیید بصری روی دستگاه انجام نشده؛ مقایسهٔ اسکرین‌شات در فازهای ۸ و ۹ انجام می‌شود.
