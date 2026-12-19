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
| B12 ✅ proven in 9-1 (§7) | Drill-down `sq` matches documents more widely than the list row it came from: `category === name` **or** `destinationAccount === name` (expense) / `account === name` (income), case-insensitive, while the row uses `category || destinationAccount` / `category || account`, trim only; and it lists documents whose amount on the active side is 0 (`$e !== 0 \|\| pe !== 0`). A row and its drill-down can show different totals. | Drill-down uses exactly the row's membership rule (the same split as the list) and lists only non-zero amounts. **To be proven with a fixture in 9-1** (suspected from source; the reference data does not trigger it). | `sq` source (`F`, `H`) |

Observed and kept (visual parity, not bugs): tooltip bubble anchored left/centre/right by thirds (122) and «۰» for an empty day; end-date
tap in `ul` confirms immediately and swaps a reversed range; `ul` allows future dates; custom period has no previous/next bars; the
balances header keeps its blue gradient in the light theme; summary donut replaced by a note when adjustments make it non-positive;
109 opens on «پروژه‌ها» even though the menu row says «اعضای خانواده و پروژه‌ها» (see Q3); 240 shrinking long amounts (kept at full size in
Native, as the mid pass decided for item 9).

### Discrepancies
- D1: for آذر 1405 «خلاصه گزارش مالی → کل هزینه‌ها» shows 25 800 000 while «گزارش هزینه و درآمد» and the simple report show 25 825 000;
  the difference is exactly the month's bank fees (3 000 + 4 000 + 7 000 + 10 000 + 1 000). See Q6. (`summaryVsPnl`)
- D2: GUIDE §7 item 9 attributed the text matching to «067 + 109»; 109 is actually field-only — the text matching lives only in 067
  (`sU`, `aq`), which is never visible. **Corrected in GUIDE on 2026-12-15 (decision 3).**

## 4. Slices (each: both CI jobs green on its final head; visual comparison against these references)
The item is about 215 KB of minified WebView UI (six full reports + four simple-mode extras), so two slices are not enough.
- ✅ **9-1 domain + JVM tests — simple-mode extras and shared advanced plumbing** (`56f6fe8`, run 49524459978 green)**:** `ReportDrillDownRules` (`sq` port + B12 fix),
  custom range rules (`ul`: swap, chips, labels «۰۹/۰۵ تا ۰۹/۱۵»), daily bubble model (label, amount, anchor thirds, dotted-line
  height), advanced menu model + search, the shared advanced period filters (B6/B7), invalid-amount flags (rule 4), canceled checks
  (rule 1) and refund source (rule 2) wired through `TransactionSplitter`; read-only `ReportsAdvancedRepository` (`Dispatchers.IO`,
  bounded `BETWEEN` reads, no write method). Tests against `test/resources/reports/advanced-reports-reference.json` (generated from
  these references + new Node probes with the real JS functions), `webView*` helpers for the original behaviour.
- ✅ **9-2 UI — simple-mode extras** (`2ded042` … `3b8b70f`; build job of run 49759517364 green, artifact compared)**:** drill-down screen, range picker sheet, custom period, daily bubble, «پیشرفته» toggle → advanced
  menu (dark + light), screenshot tests named like the references. All 18 views match (picker ≤ 0.9dp); new WebView bugs B15/B16
  fixed in Native only (§9).
- ✅ **9-3 «خلاصه گزارش مالی»** (`f445266` … `c1e27d2` + the docs commit; both jobs green)**:** domain (`U9` port, decision 6
  proved with a differential fixture and applied: fees included, 25,825,000 like the simple report), owner decision 2026-12-17 (§6a,
  B21), Compose UI dark + light (empty state, full page, coding picker sheet, period sheet, the 9-2 range picker for «بازه دلخواه»),
  WebView bugs B17–B22 fixed in Native only; all 6 reference views match (§10).
- ✅ **9-4 «گزارش هزینه و درآمد»** (`3a24866` domain, `030c56c` … `8f3c652` UI + the docs commit)**:** domain (`V9` port, layers
  164/166/190, decision 6 fees included), Compose UI dark + light (three tabs incl. «منابع مالی» 164, month sheet, bar bubble, day
  lists, categories drill), WebView bugs B3/B23–B28 fixed in Native only; all 8 reference views match (§11).
- ✅ **9-5 «گزارش مانده و دارایی‌ها» + «گزارش صورتحساب و گردش»** (`148dd28` domain + UI, `f7eec5d`, `40bf13a`, `b0b7307` visual fixes + the
  docs commit; both jobs green)**:** ledger-based domain (`tU`/`mS` ports on the locked ledger), Compose UI dark + light (balances
  cards, account drill, document overlay, period chips; statement selection card, period block, empty state, rows with meta/check
  chips, opening card, account picker and settings sheets), WebView bugs B7/B32–B35 fixed in Native only, B33 owner-approved; all 6
  reference views match (§12).
- ✅ **9-6 «اعضای خانواده و پروژه‌ها» + «ترازنامه آزمایشی استاندارد»** (`908b092` domain + UI, `3129876`, `9729f7d`, `fd67eaf`,
  `913420c`, `d85c81a` fixes + the docs commit; both jobs green)**:** script-109 overlay and `tq` ports, Compose UI dark + light
  (tabs, KPIs, chart, detail; 2/4 columns, period sheet, group modal with expanded row, statement overlay), WebView bugs
  B1/B3/B4/B9/B36/B37 fixed in Native only, B37 owner-approved; all 16 reference views match (§13). **Item 9 complete.**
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

## 6. Owner decisions (2026-12-15 13:58 Tehran, 1405/09/24) — all 8 accepted exactly as recommended
1. **Slicing:** 9-1 … 9-6 as in §4; each slice green on both CI jobs before the next.
2. **Transaction details:** in phase A a document-row tap does nothing (logged as unwired, `onUnwired`); phase C connects it to the
   Native form. The reachable detail 109 «جزئیات «X»» of family/projects is built in 9-6. No new read-only detail sheet.
3. **Family & projects reference = the visible script-109 overlay** (look and flow, opens on «پروژه‌ها»), not the hidden React `sU`.
   GUIDE §7 item 9 wording corrected (D2): the notes/title text matching lives only in 067 (`sU`, `aq` memo), never visible; 109 is
   field-only.
4. **Family & projects sums use the same rules as every other report** (`TransactionSplitter`: canceled checks via
   `LedgerStep.isCanceledCheck`, refund source via `refundSourceCategory`, compound legs, reversals, transfer fee only as expense);
   «N سند مرتبط» = documents carrying the field (B4, B9).
5. **«این هفته» in advanced filters = Saturday of the current week → today**, crossing month/year boundaries (same as the simple
   report's «هفتگی»). Implemented in 9-1: `AdvancedPeriodRules.thisWeek` (B7).
6. **One expense rule everywhere, bank fees included** (D1): prove with a differential fixture at the start of 9-3, then align
   «خلاصه گزارش مالی» to `TransactionSplitter`.
7. **Invalid-amount badge** in item-9 document lists (drill-down, day lists, statement rows, 109 details): a small amber ⚠ before the
   amount, content description «مبلغ نامعتبر»; totals count the document as 0. Domain flag in 9-1 (`ReportDrillDownRow.invalidAmount`),
   badge drawn from 9-2.
8. **Remembered mode:** Native reads `hesabno:reportsMode` (and 5h's `simpleReports_*`) and never writes them in phase A; switching
   is in memory; persistence comes with phase C. Implemented in 9-1: `ReportsModeRules`, `GetReportsModeUseCase`.

## 6a. Owner decision (2026-12-17, slice 9-3) — accepted
- **«مانده حساب» of a non income/expense selection** (bank, cash box, person and the other groups — asset, liability, equity) in
  «خلاصه گزارش مالی» is the **signed ledger movement of that account in the period** (in minus out), not WebView's gross sum of every
  amount of a touching document (B21). Implemented as `FinancialSummaryRules.movementParts` with the locked ledger step
  (`LedgerStep`) on the account's own context (tafsili/moein = the account and its sub-accounts; a group header = the root heads of
  the group, so a transfer between two banks is 0); canceled/unpaid checks, fees and compound legs follow the ledger; a non-numeric
  amount counts 0 with the flag. WebView's rule stays documented and tested as `webViewGrossParts`.

## 7. Slice 9-1 (domain + JVM tests) — what was built and found
**Status: ✅ done** — `b8c22df` (decision docs) + `56f6fe8` (code + tests); CI run 49524459978 on `56f6fe8`, both jobs green.
- Reference generator `docs/references/item9/reference.cjs` → `app/src/test/resources/reports/advanced-reports-reference.json`
  (real WebView in mobile Chromium, clock 1405/09/19): 24 drill-down states (incl. the B12 fixture `seeds/reports-advanced.cjs →
  b12Documents`, آبان 1405), 11 range-picker tap sequences, 28 daily bubbles (simple monthly/weekly/yearly expense+income and the
  drill-down), menu rows + hidden search, 5 stored modes, and the period filters of `tU`/`sU`/`tq`/`mS` evaluated from the exact
  source slices of 067 with the real core helpers (`te`, `St`, `us`, `f9`, `rn`) for 6 «today»s × 8 kinds.
- **B12 proven** (all six sub-cases differ from their row in WebView; Native drill-down total = row total):
  income «ملت» 45 600 000 vs row 1 000 000 (any document whose `account` is «ملت», incl. the bank leg of a compound expense and an
  expense listed with «۰»); «پارکینگ» 800 000 vs 300 000 (another category with the same `destinationAccount`); «سایر هزینه‌ها» empty
  vs 200 000; «کارمزد بانکی» 14 000 vs 9 000 and «هزینه کارمزد و بهره» 14 000 vs 5 000 (both fee names match every fee); «خوراک»
  1 250 000 vs 650 000 (a compound document whose category gets the whole principal).
- **New WebView bugs (fixed in Native only):**
  - **B13** «ریز سرفصل» keeps the caption of the period it opened with («هزینه آذر ۱۴۰۵») after «دوره قبل/بعد», the period sheet or
    a custom range, while the label, total and list change (a DOM layer replaced React's text node). Native: caption = side + current
    period label.
  - **B14** a stored `hesabno:reportsMode` other than `simple`/`advanced` (e.g. `foo`) opens the advanced menu with **neither**
    «ساده» nor «پیشرفته» highlighted. Native: only `advanced` opens advanced; anything else opens simple (the WebView default).
- **Observed and kept:** the advanced menu's «جستجو» box is always hidden by style 070
  (`main:has(.hesabno-report-mode-tabs > button:nth-child(2).bg-amber-400) .relative:has(input[placeholder*="جستجو"])`), so Native
  draws no search box (the hidden filter is documented as `AdvancedReportMenuRules.webViewSearch`); the drill-down's own
  «میانگین» = round(sum of columns / number of positive columns) (different from the simple report's divisor); a negative drill-down
  day shows «۰» in the bubble; `mS` «۳ ماه اخیر» = start of the quarter → today; `mS` has no «week» chip (its unreachable `week` is
  today only; Native gives the B7 week).
- **Correction to B11:** the advanced reports do call `Cs` without the document list, but the core lookup (`Cs(t, s, all)`, and Native
  `REFUND_SOURCE_CATEGORY`) only searches **expense** originals. Seed doc 108 (original 26 is income) is therefore treated the same
  way by WebView and Native (the refund reduces expense). The difference only appears when the original expense document has an
  income-group category (proved in `ReportDrillDownRulesTest.ownerDecision2RefundOfAnIncomeCategoryExpense`). Owner rule 2 is
  applied unchanged.

## 8. Notes
- Playwright in `/tmp/pw` (outside the repo); `npx --prefix /tmp/pw playwright install --with-deps chromium`.
- Native architecture follows GUIDE §4: `domain/model/*Report*`, `domain/usecase/reports/advanced/*`, `data/repository/*RepositoryImpl`,
  `ui/feature/reports/advanced/*`; aggregate reads in SQL where possible (ledger use cases already exist), never the whole table.

## 9. Slice 9-2 (Compose UI, simple-mode extras) — what was built and found
**Status: ✅ done** — `2ded042`, `46d862f`, `bd09186`, `b64d427`, `8ab4362`, `3b8b70f` (code) + the docs commit; details, CI runs and the
visual comparison in the audit («9-2»).
- **B15** script 240 shrinks the drill-down total from 22.5px to ≈14px (it subtracts the column siblings' widths although there is
  room). Native keeps 22.5px like the simple report; everything below the total sits +11.2dp lower (+12.6dp income) than the reference.
- **B16** the drill-down row description shows only the digits of the title («29» for «سند 29»): WebView only considers DOM leaves
  and layer 238 wraps the digits in their own span. Native shows the whole title (`ReportDrillDownListRules.webViewDescription`
  documents WebView).
- **Observed and kept:** the range picker handle is `visibility: hidden` (style 235, `[data-hesabno-range-picker="true"] > div >
  div:first-child`) but keeps its space; the centre compare-axis label (custom period, yearly) is a block `<div>` 3.75dp below the
  row top while the side labels are inline `<button>`s 7.8dp below; only the first axis row is visible.
- **Comparison (run 49759517364, `3b8b70f`, 18 pairs):** all match; max |ΔCy| drill-down ≤ 0.6dp (after the B15 shift), range picker
  ≤ 0.9dp, custom ≤ 1.0dp, bubbles ≤ 1.0dp, advanced menu ≤ 0.4dp; the 5h category list drifts 0.17dp per row (Robolectric pixel
  rounding, accepted 2026-12-15). Intended differences: B15, B16, the hovered last row of the reference, shadows.

## 10. Slice 9-3 («خلاصه گزارش مالی», domain + Compose UI) — what was built and found
**Status: ✅ done** — `f445266`, `43d1d3f`, `018885d`, `0cbf5c1`, `a02cb47`, `5de2c29`, `c1e27d2` (code) + the docs commit; details, CI
runs and the visual comparison in the audit («9-3»).
- **Decision 6 (D1) proved:** WebView's `xe` rule is `expense − fee`: «کل هزینه‌ها» آذر 1405 = 25,800,000 vs 25,825,000 in the simple
  report and «گزارش هزینه و درآمد»; the 25,000 difference is exactly the month's bank fees. Native uses `TransactionSplitter` (fees
  included): extra fee-only rows «سند 22» 7,000, «سند 19 - قبض برق» 10,000, «چک لغوشده - خوراک» 1,000 and the compound leg
  «کارمزد بانکی» 4,000 ⇒ «۲۱ قلم» instead of «۱۷»; previous month 16,252,000, daily average 860,833.
- **B17** coding-sheet search calls `code.includes(q)` on accounts without a code and the whole report crashes on the first letter;
  Native matches those by name only. **B18** the expense breakdown lists every destination leg of a compound document, incl. the
  person «علی» (500,000) that is not in the total; Native only uses this selection's shares («کارمزد بانکی» takes its place).
  **B19** Esfand is always 29 days in «این ماه/ماه قبل»; Native uses the calendar. **B20** «بازه دلخواه» is always «۳۰ روز» with a
  30-day comparison period; Native uses the real length and an equal-length previous period. **B21** gross «مانده حساب» of
  bank/cash/person (owner decision §6a). **B22** the «مقایسه جزیی» axis labels are laid out in one clipped row in WebView; Native
  stacks them from the maximum down to «۰» aligned with the grid lines.
- **Decision 7:** WebView draws the −600,000 «برگشت حمل» bar at 4% (minimum height) like a positive share and shows «۰ ریال» for the
  parent «حمل و نقل»; Native draws no donut with a sum ≤ 0 or a negative share, columns only for positive shares, and the amber ⚠ before
  invalid amounts.
- **Observed and kept:** the «• سند #N» line under statement dates is clipped by the DOM layers (Native shows only the date); the donut
  legend's «← تفصیلی» hint is `opacity-0`; the bar bubble only on tap; a statement-row tap does nothing in WebView (Native logs
  `ReportsUnwiredAction.DOCUMENT_ROW`, decision 2); the full-page reference has the fixed bottom bar at y≈810 (Playwright full-page
  capture), Native at the page bottom.
- **Comparison (final artifact):** empty ≤ 0.6dp, coding picker ≤ 0.7dp (dark and light), full page ≤ 1.0dp above y≈800 and ≤ 1dp below
  after `a02cb47`/`5de2c29` (fractional card stacking; run 50017053276 still drifted +2.0dp near the bottom) and `c1e27d2` (the
  «میانگین در N روز» baseline). Intended differences: decision 6 (row «سند 22», 25,825,000, «۲۱ قلم»), B22, B18, the bottom bar.
- **JVM limit:** a Kotlin constructor with 175 `Color` (`Long`, two slots each) parameters exceeds the JVM's 255 parameter slots
  (`ClassFormatError` under Robolectric, run 50014112797); `FinancialSummaryPalette` is built without such a constructor (`0cbf5c1`).

## 11. Slice 9-4 («گزارش هزینه و درآمد», domain + Compose UI) — what was built and found
**Status: ✅ done** — `3a24866` (domain), `030c56c`, `9466220`, `8f3c652` (UI) + the docs commit; details, CI runs and the visual
comparison in the audit («9-4»).
- **Domain:** `ExpenseIncomeRules` + `GetExpenseIncomeReportUseCase` (month with the real calendar length, totals via
  `TransactionSplitter` with fees — decision 6, 3-month columns, day rows of layers 166/190, categories and sub-account drills,
  «منابع مالی» 164 via `LedgerBalanceCalculator`), tested against `expense-income-reference.json` (real WebView, 1405/09/19).
- **WebView bugs fixed in Native only:** B3 (one non-numeric amount zeroes every total), B23 (cash summary repeats the banks'
  numbers), B24 (daily averages stay on the first month after navigation), B25 (category shares miss refunds/corrections/compound
  fees; percentages add up to 103.5%), B26 (canceled check without fee shows its full principal in a day row), B27 (sub-account
  counts keep the parent's count), B28 (returning from «صندوق‌های نقدی» to «حساب‌های بانکی» crashes the app).
- **UI:** `ExpenseIncomeScreen`, `ExpenseIncomeViewModel`, `ExpenseIncomeUiState`, `ExpenseIncomePalette` (single-parameter
  constructor); opened from the advanced menu row «pnl» and the debug preview; everything in memory, document-row taps only logged
  (decision 2), amber ⚠ «مبلغ نامعتبر» (decision 7). Cards and rows are stacked fractionally with their CSS heights (`EiStack`):
  rounding each 25.5px padding / 49.5px line to whole pixels had shifted cards by up to 2.7dp.
- **Observed and kept:** layer 186 shrinks the KPI values to 11.625px (Native picks the same size); layer 240 shrinks the day-header
  date asynchronously (10 of 19 headers in the reference, 33.4 vs 33.8dp; not data-dependent) — Native keeps the full size (mid-pass
  decision for 240) with the 33.42dp header of the first screen, so the full-page reference drifts to −2.9dp at the last day.
- **Owner questions (asked 2026-12-17) — answered 2026-12-18 16:44, all three recommendations accepted (Native only, audit B29–B31):**
  B29 refunds/corrections inside a category are negative rows, category totals net, percentages sum to 100% (donut/bars still skip
  shares ≤ 0): drill «لوازم التحریر» WebView 4,000,000 (83.3%) + 800,000 (16.7%) → Native «مستقیم (لوازم التحریر)» 4,800,000 (104.3%)
  + «برگشت وجه» −200,000 (−4.3%) = 4,600,000; B30 day list: the compound income's bank leg is money in («ملت +5,000,000» instead of
  −5,000,000), own-account transfers neutral (gray, no sign, `ArrowLeftRight`, out of «جمع روز»), day sums = KPI cards; B31 direct
  postings in a drill are «مستقیم (X)» (drill «خوراک»: «مستقیم (خوراک)» 1,370,000 instead of «سند 11»/«خوراک»/«سند 29»). The old
  behaviour stays as `ExpenseIncomeRules.webViewDrill` / `webViewDays` with tests.
- **Comparison (run 50296930415, `8f3c652`):** first screen ≤ 1.0dp, «منابع مالی» ≤ 1.1dp, «دسته‌بندی‌ها» ≤ 0.9dp (legend amounts
  1.2dp, an 18px reference span), full page ≤ 1.0dp above y≈2300; intended: B25 list, B26, the 240 day headers, the fixed bottom bar.

## 12. Slice 9-5 («گزارش مانده و دارایی‌ها» + «گزارش صورتحساب و گردش», domain + Compose UI) — what was built and found
**Status: ✅ done** — `148dd28` (domain + UI + tests), `f7eec5d`, `40bf13a`, `b0b7307` (visual fixes) + the docs commit; details, CI runs and the
visual comparison in the audit («9-5»).
- **Domain:** `BalancesRules` (`tU` cards `C`, account drill with search/«بدون صفر», document overlay; balances via
  `LedgerBalanceCalculator`) + `GetBalancesReportUseCase`; `StatementRules` (`mS`: group/account selection, header balance, flows via
  `LedgerStep` on the locked ledger, opening balance, search/sort, counterparty `Oe`); read-only repository additions; tested against
  `balances-statement-reference.json` (real WebView via `reference-balances.cjs`, 1405/09/19).
- **WebView bugs fixed in Native only:** B7 («این هفته» from Saturday), B32 (drill lists show «۰ حساب کل» for accounts without a
  `parentId` field — banks, cash, persons, equity), B33 (with a period, stock groups show opening + period flows only, e.g. banks this
  month 88,325,000; Native shows the balance at the end of the period, 170,768,000 — **approved by the owner 2026-12-18 17:31**), B34
  (statement header «کل هزینه‌ها» 60,188,000 counts the sub-account twice; Native 58,868,000), B35/B5 (expense/income statements built
  by a separate rule: month expense 24 rows closing 66,718,000 vs Native 15 rows 58,278,000; income 176,370,000 vs 174,570,000). The
  WebView behaviour stays as `webView*` helpers with tests.
- **UI:** `BalancesScreen`/`BalancesViewModel`, `StatementScreen`/`StatementViewModel`, `LedgerReportsPalette`; opened from the
  advanced menu rows «balances»/«statement» and the debug preview; everything in memory, export buttons and document rows only
  logged. The manual date picker («تنظیم دستی تاریخ»/«انتخاب تاریخ») is not wired yet: a tap only records `ADVANCED_REPORT`.
  Statement stacks use the fractional `EiStack` (now `internal`) at the CSS heights.
- **Observed and kept:** an own-account transfer inside one statement group nets to «۰ ریال» (both legs in the group).
- **Comparison:** see the audit; intended: B34/B35 data, the fixed bottom bars of the 873 viewport.
- **Open owner question:** whether named positive direct postings (e.g. «مصالح», «دارو پدر») should stay merged into «مستقیم (X)»
  (B31, current) while negative refunds keep their title (B29).

## 13. Slice 9-6 («اعضای خانواده و پروژه‌ها» + «ترازنامه آزمایشی استاندارد», domain + Compose UI) — what was built and found
**Status: ✅ done** — `908b092` (domain + UI + tests + 8 new references), `3129876`, `9729f7d`, `fd67eaf`, `913420c`, `d85c81a`
(visual/pixel fixes, invalid-amount badge) + the docs commit; details, CI runs and the comparison in the audit («9-6»). **Item 9 is complete.**
- **Domain:** `FamilyProjectRules` (script 109 overlay: names from `hesabno:projects`/`familyMembers` → legacy `family_members`,
  explicit field only, `TransactionSplitter` totals) + `GetFamilyProjectReportUseCase`; `TrialBalanceRules` (`tq`: flows in the
  period, balances to the period end, nature columns, eight groups, loans under «وام بانکی», opening equity, filters, statement);
  tested against `family-trial-reference.json` (real WebView via `reference-family-trial.cjs`, 1405/09/19).
- **WebView bugs fixed in Native only:** B1 (109 writes `familyMembers` on open; Native only reads), B3 (one non-numeric amount
  turns the credit column into NaN and hides the real 137,014,000 imbalance; Native counts 0 and draws the amber ⚠ «مبلغ نامعتبر»
  before the row balance — standing owner rule for every screen), B4/B9 (109 sums raw amounts and only skips `bounced`: project
  «بازسازی» expense 5,501,000 → 4,001,000, family 6,601,000 → 4,301,000, canceled-check row −1,500,000 → −1,000), B36 (persons
  counted with their sub-accounts twice: 1,800,000 → 1,400,000), B37 (**approved by the owner 2026-12-19 21:18 +03:30**: loans
  bounded to the period — today liabilities 136,000,000 → 138,000,000, loan flows 136,000,000/272,000,000 → 0/0), B6/B7.
- **UI:** `FamilyProjectScreen`/`FamilyProjectViewModel`, `TrialBalanceScreen`/`TrialBalanceViewModel`; opened from the advanced
  menu and the debug preview; everything in memory, export buttons and document rows only logged. The statement overlay has no
  reference picture and was built from the `tq` source.
- **Layout facts learned (for the alignment work):** the trial modal table is `table-layout: fixed` (58%/38% first column) and its
  child row is a CSS grid (`auto minmax(0,1fr) auto auto`) from `060-reports-and-motion.css`; cell `box-shadow` is not painted in a
  `border-collapse` table; collapsed `tr` borders cross the sticky column; column widths must be measured with the drawn text style
  (linear advances + mono tracking), otherwise Compose measures ~2% narrow.
- **Comparison:** all 16 views ≤ ~1dp vertically (≤ 1.1 in the light group modal), horizontally ≤ 0.65 except the 4-column table
  (≤ 0.6 in the two fully visible columns, ~1.1 in the half-visible third, up to 1.5 in the scrolled-out last one: Native text is
  ~0.5dp wider per column) and the family count chip digit (1.2).
- **Open owner question:** B31 merge (unchanged, see 9-5).

