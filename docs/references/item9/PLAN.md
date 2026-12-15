# Item 9 (phase A) «گزارش‌ها: حالت پیشرفته، ریز سرفصل، بازهٔ دلخواه، tooltip روزانه، جزئیات تراکنش» — preparation and plan

Prepared on `kotlin` at `75c84cc` (item 8 complete). No production code in this commit: only this plan, the WebView references and
the capture/probe scripts. All data is synthetic (`tools/reference-capture/seeds/reports-advanced.cjs`). Binding owner rules that
apply here (GUIDE §7): (1) canceled checks = `Cs` / `LedgerStep.isCanceledCheck` (never only `bounced`), (2) refund receipt without
`refundCategoryGroup` → `LedgerRepository.refundSourceCategory`, (3) rial only, `hesabno:currency` never read/written, (4) non-numeric
amount = 0 in totals + flag, (7) a chart/percentage whose total ≤ 0 is not drawn, family/projects = explicit `project`/`familyMember`
field only (never notes/title text), WebView bugs fixed only in Native and logged in the audit.

## 1. WebView source of truth

| Piece | Where (`067-inline.js` offset) | Entry / notes |
|---|---|---|
| Reports shell `aq` | ≈ 1 491 588 | Bottom tab «گزارش‌ها». Toggle «ساده / پیشرفته» (`hesabno:reportsMode`, default `simple`). Advanced = menu `B` (6 rows, search box, «گزارشی با این عنوان یافت نشد.») → one report full page, its «‹» back to the menu. Also holds a `hesabno:reports_dateFilter` state (`all/1405/month/quarter`) that **no report receives** (B8). |
| Simple report `rq` (5h) | ≈ 1 458 761 | Already Native (5h). Item 9 adds: row/slice tap → drill-down `sq`; period sheet «بازه زمانی دلخواه» → range picker `ul` → custom period; daily-column tap → bubble `P` + dotted line (position thirds by DOM layer 122); the transaction modal `b` exists but **nothing opens it** (`g(…)` never called with an object). |
| Drill-down «ریز سرفصل» `sq` | ≈ 1 428 511 | Own period state (initial = simple report's type/tab, `hesabno:simpleReports_currentDateStr`), compare/daily chart, «تراکنش‌های «X»» list grouped by day (layers 121/190/221: date header, bank line). Row tap → `onEditTransaction` = the **edit form** (a write screen). |
| Range picker `ul` | ≈ 624 169 | Two-step calendar («مرحله ۱ از ۲: انتخاب از تاریخ»), quick chips «امروز / از اول ماه جاری / از اول امسال», «تأیید و اعمال بازه», «انصراف». Picking the end date confirms and closes at once; end < start is swapped. `maxDate` is computed and ignored. |
| «خلاصه گزارش مالی» `U9` | ≈ 633 864 | Empty state until an account/group is chosen in the coding picker sheet («انتخاب حساب از ساختار کدینگ», group chips, «گزارش تجمیعی کل …», «تأیید و اعمال در گزارش»). Then: balance, «صورتحساب» (first 5 + «مشاهده بیشتر اسناد ↓»), «مقایسه کلی», «تفکیک سرفصل‌ها» (donut hidden when adjustments make it non-positive — already the rule-7 spirit), «مقایسه جزیی». Period chips «این ماه / …» + calendar (`ul`). Money via `Cs(t, accounts)`. |
| «گزارش هزینه و درآمد» `V9` | ≈ 677 267 | Month navigation; tabs «آمار و روند» (3 KPI cards, 3-month compare chart, «تراکنش‌ها به تفکیک روز»), «دسته‌بندی‌ها» (expense/income chip, donut «سهم سرفصل‌ها از کل», drill into a parent's sub-accounts), «منابع مالی» (banks/cash `Nr` per month; layer 164). 8× `Cs`, 2× `Nr`. |
| «گزارش مانده و دارایی‌ها» `tU` | ≈ 1 173 929 | Group cards (expenses … equity) with code badges, amounts from `Nr` (ledger), period chip bar at the bottom («بازه زمانی فعال: تمام تراکنش‌ها»), drill to accounts → statement. Layers 168/170/171. PDF/Excel icons. |
| «گزارش صورتحساب و گردش» `mS` | ≈ 1 387 167 | Account/group picker, quick groups, period chips (امروز / ماه جاری / ۳ ماهه / سال جاری / همه + «تنظیم دستی تاریخ»), search, sort «جدید به قدیم», rows with running balance. 5× `Nr`; its own check rows for «اسناد دریافتنی/پرداختنی» skip only `bounced` (B5). Layers 156/173/175/188. |
| «اعضای خانواده و پروژه‌ها» | **script 109 overlay** (`#hesabno-family-project-report`) | 109 intercepts the menu click in the capture phase, so the React `sU` (≈ 1 200 834; date filters, notes/title text matching, «پروژه عمومی / جاری» bucket) is **never shown**. The overlay: tabs «پروژه‌ها / اعضای خانواده» (always opens on پروژه‌ها), overview KPIs, «مقایسه گردش» bar, list, tap → «جزئیات «X»» with document rows. Field-only matching (`project` / `familyMember`, trim + lower-case), **all time**, raw `amount` by `type`, skips only `bounced` (B4, B9). |
| «ترازنامه آزمایشی استاندارد» `tq` | ≈ 1 349 799 | «۲ ستونه / ۴ ستونه», «اختلاف تراز», «جمع تراز», search, «بدون صفر», group rows → statement, floating calendar FAB with chips (تمام اسناد / امروز / این هفته / این ماه / `سال ۱۴۰۵` hard-coded / بازه دستی). `Nr` (ledger). |
| Shared helpers | `Cs` 309 560, `Nr` (ledger `balanceOf`), `gl`, `Rt`, `te`, `St`, `us/rn/ns/K0`, `nq` 1 454 549, `Vx`, `Fh` | Ledger and `Cs` are already Native (`LedgerStep`, `TransactionSplitter`, `GetAccountStatementUseCase`, `GetAccountBalanceUseCase`). |
| DOM layers on these pages | 105, 121, 122, 139, 154, 160, 162, 164, 166, 168, 170, 171, 173, 175, 177, 179, 182, 184, 186, 188, 190, 221, 235, 240, 901 | Presentation only (labels, logos, codes, number fitting). 240 shrinks long numbers (already noted in the mid pass); 182/186/154 can loop forever (B2). |

### Keys
Read only: `hesabno:transactions`, `accounts_v5`, `loans`, `installments`, `projects`, `familyMembers` (+ legacy `family_members`),
`reportsMode`, `simpleReports_*` (5h), `theme`. **Nothing is written** (WebView writes on open, B1). `hesabno:currency` never touched.

## 2. References (`docs/references/item9/`)
Same official method as items 6–8 (`tools/reference-capture`, mobile Chromium 393×873, `isMobile`, `--font-render-hinting=none`,
DSF 1, `fa-IR`, Asia/Tehran, clock 2026-12-10 = 1405/09/19). Screen file `tools/reference-capture/screens/reports-advanced.cjs`,
seed `tools/reference-capture/seeds/reports-advanced.cjs` (5h fixture + invented bank/person/equity accounts, loans from the loans
fixture, projects «بازسازی/سفر», members «مشترک / کل خانواده/سارا/پدر», canceled checks, refund receipt of an income document,
explicit project/member fields and a member name only in notes).

23 jobs × dark/light = 46 PNG + 46 computed-style TXT:
- simple extras: `reports-drill`, `reports-drill-daily`, `reports-drill-income`, `reports-custom-sheet` (range picker open),
  `reports-custom` (1405/09/05..15), `reports-tooltip` (3rd column), `reports-tooltip-first`, `reports-tooltip-last` (income, last day);
- advanced: `reports-adv-menu`, `reports-summary-empty`, `reports-summary-picker`, `reports-summary` (full page, «کل هزینه‌ها»),
  `reports-pnl`, `reports-pnl-full`, `reports-pnl-categories`, `reports-pnl-resources`, `reports-balances` (full), `reports-statement-empty`,
  `reports-statement` (full, «کل هزینه‌ها»), `reports-projects`, `reports-family`, `reports-trial`, `reports-trial-4col`.
- `behavior.cjs` → `behavior.json`: `openWrites`, `pnlFreeze`, `invalidAmount`, `familyProjects`, `statementExpenses`, `summaryVsPnl`.

Re-capture: `PLAYWRIGHT_MODULE=/tmp/pw/node_modules/playwright node tools/reference-capture/capture.cjs reports-advanced <prefix> --out=docs/references/item9`
(one prefix per call keeps each run under two minutes), `node docs/references/item9/behavior.cjs [probe]`.

## 3. WebView bugs found (fix in Native only; WebView behaviour stays documented with `webView*` helpers/tests)

| # | WebView (why it is a bug) | Native | Evidence |
|---|---|---|---|
| B1 | Opening the reports tab writes `hesabno:reports_dateFilter = "1405"`, `simpleReports_currentDateStr`, `simpleReports_customRange`; switching mode writes `reportsMode` — writes on read. | Reads these keys (5h validation), never writes (phase A). | `behavior.json → openWrites` |
| B2 | «گزارش هزینه و درآمد» **never renders (page frozen)** when a bank account's `name` differs from its `bankName` (e.g. «ملت» / «بانک ملت»): DOM layers 182, 186, 154 … rewrite each other's text in an endless MutationObserver/microtask loop. | No DOM layers; renders normally. References use the same data without `bankName` so the page could be photographed. | `pnlFreeze` (`withBankName.responsive = false`), `seeds/reports-advanced.cjs → withBankName` |
| B3 | One non-numeric amount poisons whole totals: «گزارش هزینه و درآمد» expense «۰ ریال», net «۰ ریال / کسری دوره», daily «۰»; trial balance credit column «ناعدد» (NaN) and **«اختلاف تراز: ۰ ریال» hides a real 137 014 000 imbalance**; simple header «۰ ریال». | Owner rule 4: the document counts 0 in every total and is flagged. | `invalidAmount` |
| B4 | Family/projects overlay (109) skips only `bounced`: the `debtCanceled` check (project «بازسازی», member «سارا») and the `refunded` check (member «پدر») are counted in full (project expense 5 501 000 instead of 4 001 000; family 6 601 000 instead of 4 301 000). | Owner rule 1 (`LedgerStep.isCanceledCheck`: principal neutral, fee stays). | `familyProjects` |
| B5 | «صورتحساب و گردش» builds its own rows for «اسناد دریافتنی/پرداختنی» and excludes only `bounced` checks. | Rule 1 for those rows (same as the locked ledger, which already neutralises every canceled status). | `mS` code (`O.check.status!=="bounced"`), `statementExpenses` |
| B6 | Trial balance date chip label is the constant «سال ۱۴۰۵» while its range is the current year (from 1406 the label lies). | Label = current Tehran year. | `tq` source `{id:"year",label:\`سال ${te("1405")}\`}` |
| B7 | «این هفته» in trial balance / balances / (dead) `sU` = `max(1, day − 6) .. today` inside the current month: on the 3rd of a month the "week" has 3 days; it is not the Saturday week of the simple report either. | See Q5. | `tq`/`tU`/`sU` source |
| B8 | `aq` keeps and writes `reports_dateFilter` (`all/1405/month/quarter`) and computes filtered summaries that are discarded; no report uses them. | Not ported (no state, no key). | `aq` source |
| B9 | 109 totals use raw `amount` by `type`: compound documents by total, the reversal document of an expense counted as **income**, refund receipts as income, transfers ignored (their fee still added), every `feeAmount` added to expense, no refund-source lookup. Different numbers from every other report for the same documents. | See Q4 (recommend `TransactionSplitter` like the other reports). | `familyProjects`, 109 lines 31–41 |
| B10 | The React family/projects report `sU` (and the unused `aq` memo) assign documents by `notes.includes(name)` / `title.includes(name)` and put the rest into «مشترک / کل خانواده» / «پروژه عمومی / جاری». Invisible today behind 109, but it is the rule the owner rejected. | Explicit field only (owner rule, GUIDE §7 item 9). | `sU` source; seed doc 103 «برای سارا» is not counted for سارا |
| B11 | Every advanced report calls `Cs(t, accounts)` without the document list, so a refund receipt without `refundCategoryGroup` always reduces **expense**, even when its source document is income (seed doc 108 → doc 26 «فروش»). | Owner rule 2 (`refundSourceCategory`). | `Cs(…, s)` calls in `U9/V9/sU/sq` |
| B12 | Drill-down `sq` matches documents more widely than the list row it came from: `category === name` **or** `destinationAccount === name` (expense) / `account === name` (income), case-insensitive, while the row uses `category || destinationAccount` / `category || account`, trim only; and it lists documents whose amount on the active side is 0 (`$e !== 0 \|\| pe !== 0`). A row and its drill-down can show different totals. | Drill-down uses exactly the row's membership rule (the same split as the list) and lists only non-zero amounts. **To be proven with a fixture in 9-1** (suspected from source; the reference data does not trigger it). | `sq` source (`F`, `H`) |

Observed and kept (visual parity, not bugs): tooltip bubble anchored left/centre/right by thirds (122) and «۰» for an empty day; end-date
tap in `ul` confirms immediately and swaps a reversed range; `ul` allows future dates; custom period has no previous/next bars; the
balances header keeps its blue gradient in the light theme; summary donut replaced by a note when adjustments make it non-positive;
109 opens on «پروژه‌ها» even though the menu row says «اعضای خانواده و پروژه‌ها» (see Q3); 240 shrinking long amounts (kept at full size in
Native, as the mid pass decided for item 9).

### Discrepancies
- D1: for آذر 1405 «خلاصه گزارش مالی → کل هزینه‌ها» shows 25 800 000 while «گزارش هزینه و درآمد» and the simple report show 25 825 000;
  the difference is exactly the month's bank fees (3 000 + 4 000 + 7 000 + 10 000 + 1 000). See Q6. (`summaryVsPnl`)
- D2: GUIDE §7 item 9 attributes the text matching to «067 + 109»; 109 is actually field-only — the text matching lives only in 067
  (`sU`, `aq`), which is never visible. GUIDE wording to be corrected when Q3 is answered.

## 4. Slices (each: both CI jobs green on its final head; visual comparison against these references)
The item is about 215 KB of minified WebView UI (six full reports + four simple-mode extras), so two slices are not enough.
- **9-1 domain + JVM tests — simple-mode extras and shared advanced plumbing:** `ReportDrillDownRules` (`sq` port + B12 fix),
  custom range rules (`ul`: swap, chips, labels «۰۹/۰۵ تا ۰۹/۱۵»), daily bubble model (label, amount, anchor thirds, dotted-line
  height), advanced menu model + search, the shared advanced period filters (B6/B7), invalid-amount flags (rule 4), canceled checks
  (rule 1) and refund source (rule 2) wired through `TransactionSplitter`; read-only `ReportsAdvancedRepository` (`Dispatchers.IO`,
  bounded `BETWEEN` reads, no write method). Tests against `test/resources/reports/advanced-reports-reference.json` (generated from
  these references + new Node probes with the real JS functions), `webView*` helpers for the original behaviour.
- **9-2 UI — simple-mode extras:** drill-down screen, range picker sheet, custom period, daily bubble, «پیشرفته» toggle → advanced
  menu (dark + light), screenshot tests named like the references.
- **9-3 «خلاصه گزارش مالی»** (domain + UI, incl. the coding picker sheet).
- **9-4 «گزارش هزینه و درآمد»** (three tabs incl. «منابع مالی» 164; domain + UI).
- **9-5 «گزارش مانده و دارایی‌ها» + «گزارش صورتحساب و گردش»** (ledger-based; domain + UI).
- **9-6 «اعضای خانواده و پروژه‌ها» + «ترازنامه آزمایشی استاندارد»** (domain + UI).
Each of 9-3…9-6 may land as two commits (domain, then UI); new references, if a report needs more states, go to this folder first.
Phase A everywhere: navigation, tabs, period/range pickers, search, «بدون صفر», 2/4 columns are in memory only; PDF/Excel/export
buttons and every document-row tap that opens the edit form are visual-only (`onUnwired`) until phase C.

## 5. Owner questions (with recommendations)
1. **Slicing:** item 9 split into 9-1 … 9-6 as in §4 (each slice green before the next). *Recommend: yes.*
2. **«جزئیات تراکنش»:** WebView has no reachable read-only transaction-detail screen in reports — the dedicated modal (`b`) is dead
   code, and tapping a document row (drill-down, day lists, statement) opens the **edit form**. *Recommend: in phase A a row tap is
   visual-only (logged as unwired, opens the Native form in phase C); the reachable detail that does exist — 109's «جزئیات «X»» — is
   ported in 9-6. Alternative: build a new read-only detail sheet (new UI not in WebView).*
3. **Which family/projects report is the reference?** The visible one is script 109's overlay (field-only, all time, no date filter,
   opens on «پروژه‌ها»); the React `sU` underneath (date filters, text matching) is never shown. *Recommend: port the 109 overlay
   (look and flow, including opening on «پروژه‌ها»), not `sU`; correct GUIDE §7 item 9 (D2).*
4. **Family/projects money rule (B9):** 109 sums raw `amount` by `type`. *Recommend: use the same `TransactionSplitter` totals as the
   other reports (rule 1 canceled checks, rule 2 refund source, compound legs, reversals, transfer fee only as expense), keeping
   «N سند مرتبط» = documents carrying the field. Alternative: keep 109's raw sum and fix only rule 1.*
5. **«این هفته» (B7):** *Recommend: Saturday of the current week → today (the Iranian week, same as the simple report's «هفتگی»),
   crossing month boundaries. Alternative: the last 7 days (today − 6 … today) across months.*
6. **«کل هزینه‌ها» of «خلاصه گزارش مالی» (D1):** it leaves out the bank fees that the simple report and «گزارش هزینه و درآمد» include.
   *Recommend: verify the exact rule in 9-3 with a differential fixture; if it is the fee exclusion, align it to `TransactionSplitter`
   (fees included) so the same month shows one expense total everywhere. Alternative: keep WebView's number and document it.*
7. **Invalid-amount flag in report lists:** the warning badge beside the amount (accepted 2026-12-15, not yet implemented) — *recommend
   showing it in item 9's document lists (drill-down, day lists, statement rows, 109 details) as a small amber ⚠ before the amount
   with the accessibility label «مبلغ نامعتبر»; totals simply count 0. Alternative: postpone the badge to phase C.*
8. **Remembered mode:** *Recommend: Native reads `hesabno:reportsMode` (and 5h's `simpleReports_*`) to open the same mode as WebView,
   never writes it in phase A (switching is in memory); persistence in the Native DB comes with phase C.*

## 6. Notes
- Playwright in `/tmp/pw` (outside the repo); `npx --prefix /tmp/pw playwright install --with-deps chromium`.
- Native architecture follows GUIDE §4: `domain/model/*Report*`, `domain/usecase/reports/advanced/*`, `data/repository/*RepositoryImpl`,
  `ui/feature/reports/advanced/*`; aggregate reads in SQL where possible (ledger use cases already exist), never the whole table.
