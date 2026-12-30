# Phase C — wiring the write buttons (page by page)

Authorised by the owner on 2026-12-21. Every Native write goes **only** to the Native preview Room database
(`maymoney_native.db`); `kv_store`/WebView storage is never written and `hesabno:currency` is never read or written (Native is
rial only). WebView (`webview-reference/assets`, branch `main`) is the read-only behaviour reference; a WebView bug is fixed only in
Native and logged in the audit with the next B number. A slice is done only when both CI jobs are green on its final head.
~~The backup page («پشتیبان‌گیری و بازیابی») stays display-only until the owner review after all phases.~~ **Superseded (owner decisions 2026-12-29 15:48 / 17:14):** the backup page is wired for the installed build (see «Installed build — backup» at the end).

Below, "Room table" is where Native writes; the WebView key is what the WebView code writes for the same action (Native mirrors
its record shape, never the key itself).

## 1. Inventory of display-only / unwired write actions (state at the start of phase C, head `0665ea7`)

| Feature (Native package) | Unwired action in Native | WebView behaviour to replicate (source) | WebView key → Room table | Slice |
|---|---|---|---|---|
| **addtransaction** form | «ثبت» new simple document | `Vq` → `Xs` → `Fe`: validate `nt`, fiscal date check, prepend `[L, ...se]`, toast | `hesabno:transactions` → `transactions` | 5د (wired, experimental) → **C-1** (prepend fixed) |
| addtransaction | edit existing document (header «ویرایش …», «ذخیره تغییرات سند #N ✓») | `Vq` with `editingTransaction`, `Y` = `onUpdate` (replace in place), `isExistingTransaction` fiscal exemption | same | **C-1** (simple docs) |
| addtransaction | header trash + centre confirm «حذف سند شماره #N» | `data-hesabno-delete-confirm` (docs/TRANSACTION-DELETE-CONFIRM.md) → `oe` = `onDelete` (filter + clear `reversedByDocNumber`), toast + `__hesabnoUndoTransaction` | same | **C-1** (no toast/undo yet → C-1b) |
| addtransaction | zabane «سند مرکب» (compound form, «تراز خودکار») | `fe` branch of `Vq`, `compoundSources/Destinations` | `transactions` + `transaction_legs` | C-2 |
| addtransaction | method «چک صیادی» (check form fields, due date, bank) | `zt` branch of `Vq`, `check` object, system accounts «اسناد دریافتنی/پرداختنی» | `transactions` (check columns) | C-4b |
| addtransaction | attachment («تصویر فیش / سند پیوست») | `__hesabnoSaveAttachment` → `attref:` | `transactions.attachment` (+ attachment store, design in C-2) | C-2 |
| addtransaction | «گزینه‌ها و امکانات بیشتر» (project, family member, save as shortcut; remembered open state) | `ne`/`Ee` fields, `onCreateShortcut`, `hesabno:always_show_more_tx_options` | `transactions.project/familyMember`, `shortcuts`, `stored_values` | C-2 |
| account picker (`AccountPickerSheet`) | pin/unpin (max 15), «افزودن سرفصل», create detail account | `onTogglePin` (`_e`), `onSaveAccount` (`Oe`) | `hesabno:accounts_v5` → `accounts` | C-3 |
| **home** | rows of «تراکنش‌های امروز»/«آخرین تراکنش‌ها» → edit form | `onEditTransaction` (+ 201 lock on `title="برای ویرایش سند کلیک کنید"`) | — | **C-1** |
| home | eye toggle (hide amounts), theme toggle, widget «…» menus (remove widget), `onRemove` of today rows | `x`/`f(!x)` (memory), `hesabno:theme`, `hesabno:homeWidgets` | `stored_values` | theme + widget menus: **C-8b** ✅; eye (memory only, shared with the transactions list): **C-8b2** ✅ |
| home | navigation still to non-native targets (bank → statement, persons, hero details, calendar, notifications) | navigation only, no write | — | as pages exist (C-3/C-8b) |
| **transactions** list | card tap → expanded card (details, «ویرایش», «اصلاحی / برگشت وجه», «حذف» + centre dialog), dependent-document «لغو اصلاحی/لغو برگشت وجه/لغو سند پیوست» (201 `cancelLinkedDocument`: parent refund recalculation, check restore) | `R9` expanded card, `P(A)` dialog, 201 | `transactions` | C-1b |
| transactions | advanced filter panel (`W`, `yb`) | memory filter (no write) | — | C-1c (moved out of C-1b) |
| **reports** (simple, drill-down, summary, pnl, balances, statement, trial) | document-row tap → edit form | `onEditTransaction` (item 9 PLAN decision 2) | — | **C-1** |
| reports | Excel/PDF export buttons | build file + `hesabno:exported_files` | exported-files store | C-9b |
| reports | remembered mode / simple-report settings / date filter | `hesabno:reportsMode`, `hesabno:simpleReports_*`, `hesabno:reports_dateFilter` | `stored_values` | C-8b3 |
| **accounts** («سرفصل حساب‌ها») | pin, «افزودن سرفصل/حساب», «افزودن تفضیلی», ⋮ edit / activate-deactivate / delete | `I9` + `Oe`/`_e`, delete guarded by `usedAccountNames` | `hesabno:accounts_v5` → `accounts` | C-3 |
| **cheques** | «تایید وصول/پاس»، «برگشت چک» (134/144 flow), «تغییر وضعیت», «تسویه یا لغو مانده», «لغو ثبت پرداخت با حساب دیگر» | `De` (status), 111/134/135/142/143/144, `hesabno:checks`, `hesabno:check_settlement_dates` | `transactions` (check columns), `cheques`, `stored_values` | C-4 |
| **payambank** | register document from SMS (prefilled form, `isRegistered`), income/expense toggle, status toggle, delete, clear inbox, load samples, fetch from phone, analyzer/patterns tabs | `Fe` marks `hesabno:payambank:inbox`; 119 routing; owner rule 10 (bankName first, tie → none) | `bank_sms`, `transactions`, `stored_values` (custom patterns) | C-4b (phone SMS reading = roadmap step 7) |
| **loans** / purchases / installments | add/edit/delete loan, «پرداخت» installment (creates document), cancel payment, lottery received, «ثبت وام/قسط جدید» | loans page + 006/007 migrations, document links `loanId`/`installmentId`/`isLoanTransaction` | `loans`, `installments`, `transactions` | C-5 |
| **budgets** | add / 50-30-20 model / «ثبت هزینه در این سرفصل» (opens form prefilled) / edit / delete / define first | `Dq`, `Tq`, `Q` | `hesabno:budgets` → `budgets` | C-6 |
| **recurring / shortcuts** | add/edit/delete/toggle rule, «ثبت نوبت» (creates document), add/edit/delete/toggle/reorder shortcut | recurring page, `hesabno:recurring_rules`, `hesabno:shortcuts` | `recurring_rules`, `shortcuts`, `transactions` | C-7 |
| **projects / members** | add / edit / delete (delete only when unused) | 077 `renderModal`, `hesabno:projects`, `hesabno:family_members`/`familyMembers` | `catalog_items`/`catalog_meta` | C-7b |
| **settings** | home widgets (`jk`), security (PIN + biometric), notifications (reminder, check/loan alert days), number format (`Oq` without currency) | `hesabno:homeWidgets`, `hesabno:pin`/`hesabno:lock`/`hesabno:biometric`, `hesabno:reminder*`, `hesabno:checkAlertDays`, `hesabno:numFormat` | `stored_values` | security/notifications/number format: **C-8** ✅ (biometric blocked without a valid PIN); home widgets `jk`: **C-8b** ✅ |
| **permissions** | per-permission switch, reset defaults, grant all (Android permission requests) | `hesabno:permissions` + `HnBridge` | `stored_values` + Android runtime permissions | C-8c |
| **profile** | «ذخیره و تأیید» (valid form), one-time membership-date write (item 8 decision 7) | `Gq` save → `hesabno:user_profile` | `user_profile` | **C-8c** ✅ |
| **fiscal years** | «+» new period, auto open/close bar, auto close, manual step-by-step close (closing document), reopen | `Lq`, `G4`, `Bq`, `hesabno:fiscal_years` | `fiscal_years`, `transactions` (closing documents) | C-9 |
| **exported files** | «ذخیره» (save file), delete one, clear all | `hesabno:exported_files` | exported-files store + Android file save | C-9b |
| **backup** | Drive connect/sync/change/disconnect, JSON/Excel download, Parmis tool, restore from Drive/device, backup + reset, reset without backup, safe repair | 078/108/203 | — | **deferred** (owner review after all phases) |
| **nativemigration** (debug-only) | already writes Room on request (one-time migration) | no WebView counterpart | — | out of scope |

## 2. Slices

| Slice | Content | Status |
|---|---|---|
| **C-1** | Simple income/expense/transfer documents: new documents prepended like WebView; edit from home rows and every report document row (item 9 decision 2) with WebView prefill and in-place save; header trash + centre delete confirm; script-201 linked-document lock (notice) on every entry point; home/transactions/reports reload after save/delete. Compound, check, correction/refund and dependent documents stay unwired (logged) until their slice. | ✅ code `49fd3bd`, run 50737651968 both jobs green |
| C-1b | Transactions list: expanded card (details, «ویرایش», «اصلاحی / برگشت وجه» display, «حذف» + dialog), 201 dependent-document cancel flow with parent cleanup, global toast + Undo (`__hesabnoUndoTransaction`) after save/edit/delete; WebView reference captures for the expanded card, list dialogs, toast, edit header and the C-1 dialogs (dark/light); C-1 dialogs recoloured to match. | ✅ code `1b4f8b3` (run 50747861592 both jobs green; see §4); B41/B42 |
| C-1c | Transactions list filter (`F9` sheet + full-page advanced view, `ul` range picker, `he` amber button + purple banner, `ke` conditions; memory only, no write) with its WebView reference capture; closed-card footnote chips focus their target. | ✅ code `1bfec74` (run 50960366707 both jobs green; see §5); B43/B44/B45 |
| C-2 | Rest of the document form: compound documents (add/edit, «تراز خودکار»), correction/refund documents (`Te`, 132/133) and editing them, attachments, «گزینه‌ها و امکانات بیشتر» (project, family member, save as shortcut). | ✅ code `98aa4eb`…`949897c` (see audit «فاز C — C-2»); B60 (owner decision 2026-12-23)–B66, B67–B69 unused |
| C-3 | Accounts page + account picker: add/edit/activate/deactivate/delete account, detail accounts, pin/unpin (15 max). | ✅ code `927df64`…`27d1a01` (see §8); B70–B74 |
| C-4 | Cheques page + transaction-card cheque buttons: pass/clear with the 142 settlement date, «وضعیت چک N», 144 return flow (debt cancel, replacement payment), 143 lock + «لغو ثبت پرداخت با حساب دیگر», 135 «برگشت به در جریان», «مشاهده در بخش چک‌ها». | ✅ code `941cec8`…`c6f65a7` (see §9); B80–B84 |
| C-4b | «چک صیادی» method in the document form (`zt` branch of `Vq`, `check` object, system accounts) + payambank writes (register from SMS with owner rule 10, income/expense and status toggles, delete, inbox ops, samples, patterns). | ✅ code `84d8876`…`43bad93` (see §10); B85–B89; owner decision 2026-12-25: cheque-status field stays hidden like WebView (open item for owner review after all phases) |
| C-5 | Loans, purchases and installments: pay installment → document, cancel payment, lottery received, delete with the 194 lock, edit-button lock alert. | ✅ code `c25d55e`, `9894734` (see §11); B90–B92 |
| C-5b | Add/edit loan or instalment-purchase form (`_q` + `yt`/`gt`, documents created on save; the form patch scripts turned out dead). Pay-form receipt image deferred. | ✅ code `677a37e`, `1e0f433` (see §12); B93–B97 |
| C-6 | Budgets (add, 50-30-20 model, edit, delete, «ثبت هزینه در این سرفصل» → prefilled form; owner rules 8/9). | ✅ code `1e0aa37`…`35e72d3` (see §7); B50–B57, owner decisions B58/B59 |
| C-7 | Recurring rules and shortcuts (CRUD, toggle, reorder, register occurrence). | ✅ code `54f5d79`, `4658828`, `345ea79` (see §13); B98–B108 |
| C-7b | Projects / family members (add / edit / delete only when unused; 077 `renderModal`, `catalog_items`/`catalog_meta`). Split off C-7. | ✅ code `ba89e43` (see §14); B109–B113 |
| C-8 | «تنظیمات پایه» write dialogs: security PIN + biometric (biometric blocked without a valid PIN), notifications (reminder toggle/time, 075 tabs, 076 inline check-alert days), number format (`Oq` without currency). Split into C-8 / C-8b / C-8c on 2026-12-27 (too big for one slice). | ✅ code `f9dbbc1` (see §15); B114–B119 |
| C-8b | Home widgets dialog (`jk` «تنظیمات صفحه اول», from «تنظیمات پایه» and from «مدیریت» of the widget menu), home widget «…» menus («مدیریت»/«حذف» `ce`), header theme toggle. Split off C-8; split again into C-8b / C-8b2 on 2026-12-27. | ✅ code `e6593bb` (see §16); B120–B121 |
| C-8b2 | Eye (hidden amounts, memory only like WebView) shared with the transactions list; `hesabno:numFormat` applied to every amount (incl. the legacy `hesabno:number_format` fallback and the hardcoded «٬» spots, B122). Split off C-8b; reports state moved to C-8b3. | ✅ code `fab3d8a`, test fix `a481217` (see §17); B122 |
| C-8b3 | Remembered reports mode / simple-report settings / date filter (`hesabno:reportsMode`, `hesabno:simpleReports_*`, `hesabno:reports_dateFilter`). Split off C-8b2. | ✅ code `a413d43` (see §18); B123 |
| C-8c | Permissions page (per-permission switch, reset defaults, grant all with Android runtime permission requests; notification-permission request of «ذخیره اعلان‌ها») + profile «ذخیره و تأیید» + one-time membership-date write (item 8 decision 7). Split off C-8. | ✅ code `aaddd0e` (see §19); B124–B127 |
| C-9 | Fiscal years: «+» new period, auto-close bar, auto close, manual step-by-step close (closing + opening documents), reopen. Split on 2026-12-28 (exports moved to C-9b). **Part 1** ✅ («+» new period write + auto-close/reopen confirm dialogs, §20). **Part 2** (auto close, manual 4-step close, reopen writes): owner approved all four proposals on 2026-12-29 10:01 (B128–B131, + B132). | ✅ part 1 + part 2 (`9477cf8`, run 52475045746 both green; docs `76f3113` run 52476406548 both green; §21); B133/B134 confirmed by the owner 2026-12-29 11:52 |
| C-9b | Report Excel/PDF exports + the exported-files archive («ذخیره» save file, delete one, clear all). Split off C-9. Part 1 balances/trial-balance exports + archive actions; part 2 statement exports + native archive viewer for PDF records. | ✅ code `315f6ff`, `915f6dc`, `1cc0e97`, `fa70576`, `be17399` (run 52492476638 both green; §22); B138–B145 |
| — | Backup/restore page | deferred to the owner review |

## 3. C-1 — what was built
- **Domain:** `TransactionEditRules` (prefill = the form's `useEffect`: party/wallet by name per type, description rule with
  `hasManualDescription`/generated-text patterns, fee, raw date; record = `Xs` fields + `documentNumber || id`, `time || lh()`,
  `method || "normal"`; unsupported kinds), `LinkedDocumentRules` (script 201 `refKey`, `values`, `sameReference`,
  `linkedDocuments`, `parentsFor`, `linkedLabel`, `showNotice` texts), `EditTransactionUseCase` (open/update/delete),
  `TransactionEditRepository`; models `TransactionEditOpen`, `TransactionEditPrefill`, `TransactionDeleteResult`,
  `LinkedDocumentNotice`, `TransactionReferenceFields`.
- **Data:** `TransactionWriteRepositoryImpl` now also implements `TransactionEditRepository`; new DAO queries (`getAt`,
  `getReferenceCandidates`, `getByDocumentKeys`, `update`, `shiftPositions`, `deleteAt`) — no schema change (version stays 1);
  multi-row changes run in one Room transaction. `TransactionExtraFields.references` reads link keys from `extraJson`.
- **New documents are prepended** (`Fe`: `re(se => [L, ...se])`): position 0, the rest shift by one (5د appended at the end).
- **UI:** form edit mode (title «ویرایش {عنوان}», subtitle «ویرایش مشخصات و اقلام سند حسابداری شماره N», badge, submit
  «ذخیره تغییرات سند #N ✓», trash `w-9 h-9`, compound tab at `opacity .38`), `TransactionDeleteConfirmDialog`,
  `LinkedDocumentNoticeDialog`; the debug preview routes home rows and every report document row to the form, returns to the
  origin page and reloads it (`reloadData()` on the report view models keeps their period/tab/drill state).
- **WebView bugs fixed in Native only:** B39 (edit drops every key the form does not know), B40 (report document rows bypass
  the 201 lock). See the audit «فاز C — C-1».
- **Tests:** `LinkedDocumentRulesTest` (differential vs the real script 201 helpers, fixture
  `app/src/test/resources/transactions/js-linked-documents-fixtures.json`, generator `tools/js/native-linked-documents-fixtures.cjs`,
  freshness test `tests/native-linked-documents-fixtures.test.cjs`), `TransactionEditRulesTest`, `EditTransactionUseCaseTest`
  (real SQLite, seed9), `AddTransactionEditViewModelTest`, `TransactionEditScreenshotTest` (`edit-delete-dark.png`,
  `edit-notice-light.png`); `AddTransactionUseCaseTest` now expects the prepended position 0 (same checks plus contiguous positions).
- **Known gaps (next slices):** no toast/Undo after save/delete (C-1b); the transactions list card is still not expandable
  (C-1b); dialogs and the edit header have no WebView reference picture yet (C-1b captures them); compound/check/correction/
  dependent documents do nothing on tap (C-2/C-4/C-1b).

## 4. C-1b — what was built
- **Domain:** `GetTransactionCardUseCase` (expanded-card details of `R9`: maps `ae`/`Z`, method `F`, 201 lock/dependent/cancel label,
  218/135 no «اصلاحی», 069 bank marks); `LinkedDocumentRules.cancelLabel`/`cancelDialog`/`cancelPlan` (port of 201
  `cancelLinkedDocument`/`showCancelDialog`); `EditTransactionUseCase.snapshot`/`restore` (undo), `lockNotice`, `cancelOpen`/`cancel`;
  models `TransactionCardDetails`, `TransactionCardLeg`, `TransactionDeleteUndo`, `LinkedCancel*`.
- **Data:** `TransactionWriteRepositoryImpl.getWithLegsAt`/`restoreDeleted`/`cancelLinked` (one Room transaction each, compound legs
  kept/removed), `LinkedCancelApplier` (parent mutations in `extraJson`/check), `TransactionLegDao.deleteForTransaction`;
  `TransactionExtraFields.references` also reads `refundAmount`/`refundStatus` and `check.returnedWithCorrection`.
- **UI:** expanded card (`TransactionExpandedCard`, `TransactionCardPalette`), list delete dialog, 201 cancel dialog and notice
  (`TransactionActionDialogs`), `.hn-toast` (`TransactionToast`); `TransactionsViewModel` actions; `AddTransactionViewModel` save/edit/
  delete toasts; C-1 form dialogs now use the captured colours; debug preview: global toast with «برگرداندن», list «ویرایش» →
  `openEdit(position, SCREEN_TRANSACTIONS)`.
- **WebView bugs fixed in Native only:** B41 (undo puts the document first and loses the cleared correction link), B42 (cancel removes
  every document sharing the child's id). Next B number: **B43**.
- **Tests:** `LinkedCancelRulesTest` (differential vs the real 201 cancel code), `TransactionActionsUseCaseTest` (real SQLite),
  `TransactionsActionsViewModelTest`, `AddTransactionEditViewModelTest` (toasts), `TransactionActionsScreenshotTest` (capture names).
- **Still unwired:** ~~«اصلاحی / برگشت وجه» and attachment view (C-2)~~ (C-2 ✅), check status buttons and «مشاهده در بخش چک‌ها» (C-4), collapsed-card
  footnote chips do not focus their target yet, toast swipe-to-dismiss, advanced filter (C-1c).

## 5. C-1c — what was built
- **Domain:** `TransactionAdvancedFilter` (`yb`), `TransactionFilterFields` (filter columns), `TransactionFilterOptions` (`F9` project/member
  options), `TransactionFilterRules` (`activeCount` = `he`, `amountBound`, `matches` = `W` part of `ke` with B45 normalised dates and the
  owner rule missing amount = 0, `options`); `GetTransactionListUseCase.index(filter, query, advanced)` reads the filter columns only when a
  filter is active, `filterOptions()`; `TransactionListRepository.getFilterFields()` (default empty so fakes compile).
- **Data:** `TransactionListSql.FILTER_FIELDS` + `TransactionDao.getFilterFields` (`TransactionFilterRow`), `TransactionExtraFields.tags`;
  no schema change.
- **UI:** `TransactionFilterSheet` (basic sheet, full screen like `hesabno-fullpage-layer`), `TransactionAdvancedFilterPage` (B43: scroll
  area fills down to the fixed «اعمال فیلتر» footer), `FilterCheck` (B44: no tick when off), `TransactionFilterPalette`, the reused
  `ReportRangePickerSheet`, amber header button and purple banner with «پاک کردن فیلترها» in `TransactionsScreen`; `TransactionsViewModel`
  filter/picker actions (`openFilter`, `filterBack`, `toggleFilter`, `filterText` with `Numbers.parseAmountInput`, `applyFilter`,
  `clearFilters`, `range*`) and `focusLinked` for the closed-card chips «عطف به #N»/«اصلاح در # N ↗»; debug preview wiring + Back.
- **Tests:** `TransactionFilterRulesTest` (differential vs the real 067 `yb`/`he`/`ke`/`Ot`/`F9` code: generator
  `tools/js/native-transaction-filter-fixtures.cjs`, fixture `app/src/test/resources/transactions/js-transaction-filter-fixtures.json`,
  freshness test `tests/native-transaction-filter-fixtures.test.cjs`), `TransactionsFilterViewModelTest`, `TransactionFilterScreenshotTest`
  (capture names `tx-filter-sheet`, `-sheet-filled`, `-advanced`, `-advanced-end`, `-range`, `-active`). References in
  `docs/references/phaseC/` (`tx-filter-*`).
- **Not built (same as WebView):** the `event` filter has no input in WebView (only counted/applied); the project/member `select` opens a
  Compose dropdown instead of the system picker. Next B number: **B46** (B46–B49 reserved/unused; the parallel C-6 budgets slice uses **B50+**).
- **Visual check:** description section keeps WebView's 92px (textarea inline-block baseline gap, `1bfec74`); project/members rows went from
  6.5dp to ≤ 2.8dp off the reference. Numbers in the audit «فاز C — C-1c».

## 6. Owner questions
None for C-1: every behaviour follows WebView except B39/B40, which are clear data-safety fixes under the standing rule.

## 7. C-6 — what was built
- **Domain:** `BudgetWriteRules` (new/edit draft = `Dq` `useEffect`, `Tq` suggestions, `limitDigits`/`limitValue` like `Ot`, validation `C`,
  period label, record `he`, 50-30-20 `model` with rounding and the 350,000,000 fallback, `modelRemovals`/`webViewModelRemovals`,
  `expenseTemplate` for «ثبت هزینه در این سرفصل»), `EditBudgetUseCase` (`entryAt`, `save` = replace that entry or prepend, `delete`,
  `applyModel`), `BudgetWriteRepository`; models `BudgetEntry`, `BudgetFormDraft`, `BudgetFormErrors`, `BudgetSaveResult`, `BudgetSuggestion`.
  `BudgetPageRules.monthIncome` (B58) and `BudgetPageRules.level(percent, threshold)` (B59).
- **Data:** `BudgetWriteRepositoryImpl` (one Room transaction per multi-row write, injectable io dispatcher), `BudgetEntryMapper` (keeps
  unknown keys, B53), `BudgetDao` writes; no schema change.
- **UI:** `BudgetFormScreen`/`BudgetFormPalette`/`BudgetFormUiState` (form, suggestions, picker with «🌐 کل هزینه‌ها» on top and without
  add buttons, amount keypad, period/month/year, threshold slider, rollover, notes, error rings), 50-30-20 dialog, card actions
  (edit, delete, «ثبت هزینه در این سرفصل» → prefilled expense form and back), toasts with the WebView texts, `CssShrinkRow` (card header
  and daily-cap row shrink/wrap like CSS flex), page rebuilt from Room after every write (B56).
- **WebView bugs fixed in Native only:** B50 (limit error ring), B51 (picker above the form), B52 (edit/delete only the tapped entry),
  B53 (edit keeps unknown keys), B54 (legacy entry without limit/threshold/period opens with defaults, month two-digit), B55 (model
  removes numerically stored current-month budgets), B56 (no stale «۰ مورد»/«(۰٪)»/«سقف ماهانه: ۰» after a write), B57 (no dangling
  «کد» in the picker). **Owner decisions 2026-12-22:** B58 (model on the current Persian month's income), B59 (saved threshold drives the
  card colour). Next B number: **B60** (owned by C-2).
- **Tests:** `BudgetWriteRulesTest` (differential vs the real 067 `Dq`/`he`/`K`/`Q`: generator `tools/js/native-budget-write-fixtures.cjs`,
  fixture `app/src/test/resources/budgets/js-budget-write-fixtures.json`, freshness test `tests/native-budget-write-fixtures.test.cjs`),
  `BudgetOwnerRulesTest`, `BudgetPageRulesTest`, `BudgetActionsViewModelTest`, `BudgetActionsScreenshotTest`.
- **Visual check:** references `docs/references/phaseC/budget-*` (dark/light); form views ≤ 1.0dp, picker ≤ 1.2dp, edit ≤ 0.7dp, model
  dialog ≤ 0.5dp; `budget-after-model` differs on purpose (B56/B58 amounts). Numbers in the audit «فاز C — C-6».

## 8. C-3 — what was built
- **Domain/data:** `AccountWriteRules` (auto code `V`/`F`, «افزودن …» draft `X`/`H` with the page/picker default picture, 15-pin limit,
  activate/deactivate, lock/used/delete plan, 067/004 texts), `AccountFormRules` (`wk` handlers + `ce`/`ee` submit, `Jd` bank names),
  `EditAccountsUseCase`, `AccountWriteRepository(Impl)` on a separate `AccountWriteDao` (multi-row writes in one Room transaction; used
  names incl. fee account and compound legs, B72), `AccountRecordMapper` keeps unknown keys; no schema change.
- **Accounts page:** pin/unpin (rows + pinned chips; limit ⇒ 004 alert), ⋮ edit / activate-deactivate / delete, «افزودن …» buttons, form
  `wk` (plain with emoji categories; bank with bank picker, IBAN/card/branch, opening balance via the 214 keypad), delete dialog + 004
  confirm/alert (B70), delete toast with undo in place (B74; shared `TransactionToastUi.undoKey`/`hasUndo`), Persian/Arabic digits kept (B73).
- **Account picker of the document form (`Mr`):** pin/unpin on rows and chips (`_e` toasts incl. the 15 limit, tapped account only — B71)
  and «افزودن سرفصل/حساب/زیرمجموعه …» / «+ ایجاد اولین حساب تفصیلی» (`H`) ⇒ the same `wk` form over the picker
  (`AccountsViewModel.openPickerForm`); after save (`ke` → `Oe`) toast «حساب «…» با موفقیت ثبت شد ✨», picker reloads, switches to the
  record's group, clears the search and opens its parent. `AccountPickerSheet` gained optional `onPin`/`onAdd` (null ⇒ display only, so
  the budget picker is unchanged); `AddTransactionViewModel` gained `pickerPin`/`pickerAdd`/`pickerAccountSaved` and an optional
  `EditAccountsUseCase` (additive; C-2 owns the rest of the form).
- **Preview:** the accounts host moved out of the `setContent` lambda (`AccountsHost`, `accountActionsOf`, `PickerAccountFormHost`) after
  run 51179773463 failed with «Method too large» (JVM 64KB method limit).
- **WebView bugs fixed in Native only:** B70 (004 «بله» never deleted/deactivated), B71 (id-shared writes), B72 (in-use check ignored fee
  and compound legs), B73 (Persian/Arabic digits dropped in account/card/IBAN), B74 (undo appended at the end). B75–B79 reserved by C-3 and
  unused. Next B number: **B80**.
- **Tests:** `AccountWriteRulesTest` (differential vs the real 067/000: generator `tools/js/native-account-write-fixtures.cjs`, fixture
  `app/src/test/resources/accounts/js-account-write-fixtures.json`, freshness test `tests/native-account-write-fixtures.test.cjs`),
  `AccountActionsViewModelTest`, `PickerAccountActionsViewModelTest`, `AccountActionsScreenshotTest`.
- **Visual check:** references `docs/references/phaseC/account-*` (22 views, dark/light); forms and dialogs ≤ 0.7dp after the bank-form fix
  (`27d1a01`: error banner line box, selected-bank button 60.5dp); bank list ≤ 1.5dp at the bottom (px rounding of the 7.5dp gap); bank
  logos (Robolectric fallback icon) and the selected-bank row colour are known approximations. Numbers in the audit «فاز C — C-3».

## 9. C-4 — what was built
- **Domain/data (`941cec8`):** `ChequeWriteRules` (`De` status/account/`linkedBank` and its toasts, 142 `normalizeDate`/`settlementDefault`,
  143 `lockMessage`/`cancelResolution`/`resumeDebtCanceled`, 134 `cancelDebt`/`replacementPayment`, 144 `returnDialog`/`paymentForm`,
  `confirmTarget`), `EditChequesUseCase`, `ChequeWriteRepository(Impl)` + `ChequeWriteMapper` (unknown `check` keys kept; cheque and
  replacement document in one Room transaction); no schema change.
- **UI (`af68a56`…`c6f65a7`):** cheques page cards: «تایید وصول به حساب» (`Mr` picker with the settlement-date box), «تایید پاس‌شدن و کسر از
  حساب» (confirm dialog + settlement date, prev/next day, date picker floored at the due date), «تغییر وضعیت» (sheet «وضعیت چک N»),
  «برگشت چک»/«تسویه یا لغو مانده» (full-page 144 «پیگیری برگشت چک»: «معامله / ماندهٔ بدهی لغو شده», «ثبت پرداخت جایگزین» form), 004
  confirm for «لغو ثبت پرداخت با حساب دیگر», amber 143 lock notice; expanded transaction card: the same flows, 135 «برگشت به در جریان», pass
  hidden on returned paid cheques, «مشاهده در بخش چک‌ها». Preview wiring in `NativeMigrationPreviewActivity`.
- **WebView bugs fixed in Native only:** B80 (no-bank pass guard bypassed with the system account), B81 (143 lock matched any
  refund/attachment-like key; now 201 `refKey`), B82 (received cheque «برگشت خورده»/«مسترد شده» opened the 144 debt dialog; now direct
  `De`), B83 (hidden raw settlement-date input drawn), B84 (142 cannot identify the cheque on the cheques page ⇒ no due-date floor).
  B85–B89 reserved for C-4b (all used there, see §10).
- **Tests:** `ChequeWriteRulesTest` (differential vs the real 067/134/142/143/144/201: generator `tools/js/native-cheque-write-fixtures.cjs`,
  fixture `app/src/test/resources/cheques/js-cheque-write-fixtures.json`, freshness test `tests/native-cheque-write-fixtures.test.cjs`),
  `EditChequesUseCaseTest` (real SQLite), `ChequeActionsViewModelTest`, `ChequeActionsScreenshotTest` (capture names
  `cheque-{pass,clear,status,confirm,lock,return,payment}-{dark,light}`; registers the sqlite-jdbc driver in the Robolectric sandbox).
- **Visual check:** references `docs/references/phaseC/cheque-*` (14 views); numbers in the audit «فاز C — C-4». Known gaps: bank logo in the
  pass dialog, inferred selected-state colours.
- **Deferred:** 144 receipt image and editing a recorded replacement payment; «چک صیادی» form method and payambank writes ⇒ **C-4b**.

## 10. C-4b — what was built
- **Part 1, «چک صیادی» form method (`84d8876`, `6131910`):** `CheckDraft`, `CheckFormRules` (`applies`, `systemAccount`, `validate`,
  `build`, `quickDue`, `dueBadge`, `statusLabel`), third branch of `AddTransactionRules.validateAny/buildAny`; method tabs, system-account
  box with «در جریان» badge (received: «حساب واسط تا زمان وصول یا پاس‌شدن»), «مشخصات چک صیادی» section (due date with ±day, picker and
  «+N ماه», serial, 16-digit Sayad id, cheque-book bank picker / issuer bank). B85 (issuer bank required for received cheques, in-form error).
  **Owner decision 2026-12-25:** the «وضعیت چک» field stays hidden as in WebView 110/115; new cheques are always «در جریان»; open item for owner
  review after all phases (no B number). Tests: `CheckFormRulesTest` (differential vs `Vq`), `CheckFormViewModelTest`, `CheckFormScreenshotTest`.
- **Part 2, payambank writes (`b38f091`, `7668292`, `c2ea9b3`, `43bad93`):** domain `BankSmsParser` (port of 005c `HnBankSmsLibrary` + `T1` custom patterns),
  `SmsBankCatalog`, `BankSmsWriteRules`, `EditBankSmsUseCase`; data `SmsPatternRepositoryImpl` (`stored_values`
  `hesabno:payambank:custom_patterns`, never `kv_store`); UI `PayambankWriteViews`/`PayambankWritePalette`/`PayambankViewModel`: type and
  status toggles, delete, 004 clear confirm, samples, register from SMS (owner rule 10; SMS marked only after a successful save), analyzer tab,
  custom-pattern tab with the full-page bank picker. Not wired: «دریافت از گوشی» (roadmap step 7).
- **WebView bugs fixed in Native only:** B86 (pending SMS id kept after closing the form ⇒ the next unrelated save marked it), B87 («بارگذاری
  پیامک‌های تستی شتاب» loads nothing and still reports success), B88 (type/status toggles hit every SMS with the same id/text, id-less ones all
  together; delete no-op for id-less SMS), B89 (saving a pattern re-adds a duplicate sample SMS). Next B number: **B90**.
- **Tests:** `BankSmsWriteRulesTest`, `BankSmsParserTest` (differential vs the real `zq`/005c/`T1`/`_0`/`ou`: generator
  `tools/js/native-payambank-write-fixtures.cjs`, fixture `app/src/test/resources/payambank/js-payambank-write-fixtures.json`, freshness test
  `tests/native-payambank-write-fixtures.test.cjs`), `PayambankWriteViewModelTest`, `PayambankActionsScreenshotTest`.
- **Visual check:** references `docs/references/phaseC/check-form-*` and `payambank-*`; numbers in the audit «فاز C — C-4b». Known difference:
  the WebView analyzer amount is shrunk to 7–8px by script 240; Native draws it at 15px inside the same 15px line box, so where WebView's 7px amount still fits beside the header Native wraps it to a second row (+~22.5dp below; `analyzer-nomatch`, `analyzer-match-light`). Other views ≤ 1.6dp after `43bad93`.
- **Next:** C-5 (loans, purchases and installments).

## 11. C-5 — what was built
- **Domain/data/UI:** `LoanWriteRules` (port of `Sq` `Xt`/`Lt`/`zt`/`Et`, `wrapPaymentJsx` `onAddTransaction` document number `max + 1`,
  194 `hasLinkedTransactions` and lock texts, fiscal-end check), `EditLoansUseCase`, `LoanWriteRepository`/`LoanWriteRepositoryImpl` +
  `LoanWriteMapper` (`loans`, `installments`, `transactions`), `LoanDialogs`/`LoanDialogsUi`, `LoansViewModel`; preview wiring in
  `NativeMigrationPreviewActivity`.
- **Wired:** «پرداخت» → full-page pay form (date capped at today + picker, paying account default `Oe[0]`, notes) creating the linked expense
  document; «لغو پرداخت» confirm; «ثبت دریافت وجه قرعه‌کشی» (income document); «حذف کامل» with the 194 lock; edit button on a linked loan → 004
  lock alert. **Not wired (C-5b):** add/edit loan form, empty-state «ثبت نخستین …»; pay-form receipt image is display-only.
- **WebView bugs fixed in Native only:** B90 (document after the active fiscal year end: WebView still marks the installment paid / lottery
  received without a document; Native refuses the whole action), B91 (lottery date free-text box; Native opens the date picker), B92 (194 lock
  found the loan by card text, so duplicate/contained names skipped or misplaced the lock; Native checks the tapped card). Next B number: **B93**.
- **Tests:** `LoanWriteRulesTest` (differential: generator `tools/js/native-loan-write-fixtures.cjs`, fixture
  `app/src/test/resources/loans/js-loan-write-fixtures.json`, freshness `tests/native-loan-write-fixtures.test.cjs`), `LoanWriteRepositoryImplTest`
  (real SQLite), `LoanActionsViewModelTest`, `LoanActionsScreenshotTest` (`loan-{pay,cancel,lottery,delete,locked}-{dark,light}`).
- **Visual check:** references `docs/references/phaseC/loan-*`; numbers in the audit «فاز C — C-5».
- **Next:** C-5b.

## 12. C-5b — what was built
- **Domain/UI:** `LoanFormRules` (port of `_q` in 067: add/edit init, empty-account defaults, auto installment, preview memos, «توجه حسابداری»,
  `we` submit messages and invalid-field rings; `Sq` `yt` new loan with documents on save — disbursement, upfront fee, purchase down payment —
  and `gt` edit rebuilding the schedule while keeping paid installments), `EditLoansUseCase.openEditForm/submitForm`, models
  `LoanFormAmounts`/`LoanFormDraft`/`LoanFormInvalid`/`LoanFormPreviewRow`/`LoanFormResult`/`LoanFormSections`, `LoanFormScreen`/`LoanFormUi`/
  `LoanFormPalette`, `LoansViewModel` wiring; preview add/add-first → `vm.openAdd()`.
- **Findings:** form patch scripts 112/113/114/128/137/193 look for headings 067 no longer renders ⇒ dead in today's WebView (only 193's hiding
  of «الگوهای پرکاربرد سریع» is live); not ported. The purchase seller field is hidden by 080 CSS ⇒ not drawn.
- **WebView bugs fixed in Native only:** B93 (document after fiscal end refuses the whole save), B94 (non-numeric loan id → fresh unique
  installment ids instead of `null`), B95 (edit replaces only the tapped loan), B96 («مبلغ وام قبلاً خرج شده است» ⇒ hidden fee off),
  B97 (edit of a loan without `installmentsCount` opens instead of a TypeError). Next B number: **B98**.
- **Tests:** `LoanFormRulesTest` (differential: generator `tools/js/native-loan-form-fixtures.cjs`, fixture
  `app/src/test/resources/loans/js-loan-form-fixtures.json`, freshness `tests/native-loan-form-fixtures.test.cjs`), `LoanWriteRepositoryImplTest`,
  `LoanFormViewModelTest`, `LoanFormScreenshotTest` (`loan-form-*-{dark,light}`, 10 views).
- **Deferred:** pay-form receipt image; no type selector inside the form (same as WebView).
- **Visual check:** references `docs/references/phaseC/loan-form-*`; |ΔCy| of the form's own texts max 0.4–3.1 / mean 0.2–2.0 dp (≈1.3 dp of it is the
  17.67 dp vs 15 px label line box; real glyph offset ≤ ~1.6 dp), run 51866760759; table in the audit «فاز C — C-5b».
- **Fix during CI:** `1e0f433` — header «ثبت وام/قسط جدید» and empty-state «ثبت اولین …» only reached `onUnwired`, so the add form never opened;
  the form layer's `clickable` merged the whole form into one semantics node (now `pointerInput`).
- **Next:** C-7.

## 13. C-7 — what was built ✅
- **Domain/data/UI:** `RecurringWriteRules` (port of `Eq` defaults/`Cq` templates/`ge` record, `Aq` `T`/`P`/`I`/`U`, `xk`/`lr`/`ns`),
  `ShortcutWriteRules` (`P9` `L9`/`S`, labels and picker groups), `EditRecurringUseCase`, `EditShortcutsUseCase`,
  `RecurringWriteRepository`/`RecurringWriteRepositoryImpl`, `ShortcutEditRepository` (on `ShortcutWriteRepositoryImpl`), `RecurringWriteMapper`;
  `RecurringOverlays`/`RecurringFormUi`/`RecurringAction`, `RecurringViewModel`; `AppContainer.editRecurring`/`editShortcuts`, preview
  `RecurringHost`.
- **Wired:** every write button of the recurring page and the shortcuts tab (see audit «فاز C — C-7»). Native writes only to
  `recurring_rules`, `shortcuts` and (register) `transactions`.
- **WebView bugs fixed in Native only:** B98 register document number, B99 fiscal refusal writes
  nothing, B100 missing run count = 0, B101 invalid amount refused, B102 pause a status-less rule, B103 actions only on the tapped item,
  B104 edit keeps project/unknown keys, B105 edit form without amount, B106 legacy numeric shortcut amount, B107 transfer needs a distinct
  destination, B108 type switch resets a mismatched category. Next B number: **B109**.
- **Tests:** `RecurringWriteRulesTest` (differential: generator `tools/js/native-recurring-write-fixtures.cjs`, fixture
  `app/src/test/resources/recurring/js-recurring-write-fixtures.json`, freshness `tests/native-recurring-write-fixtures.test.cjs`),
  `RecurringWriteRepositoryImplTest` (real SQLite), `RecurringActionsViewModelTest`, `RecurringActionsScreenshotTest`
  (`recurring-form-{new,invalid,transfer,bottom,edit}`, `recurring-after-register`, `shortcut-form-{new,invalid,edit}`, `shortcut-delete`).
- **Visual check:** references `docs/references/phaseC/recurring-*`/`shortcut-*`; |ΔCy| of the form's own texts max 0.4–5.6 / mean 0.2–1.6 dp
  (the 5.4–5.6 is the bank name in the account box, ~3 dp in the images); table in the audit «فاز C — C-7».
- **Fixes after the comparison:** `4658828` — form pages keyed by the edited position (a new/edit form kept the previous form's scroll);
  `recurring-form-bottom` test scrolls to the end; reference `recurring-after-register` now registers the first card. `345ea79` — form
  scroll bottom padding 15 dp (sticky footer inside the WebView form).
- **Known differences:** WebView empty amount has no pink ring (keypad layer overrides it); selects are option sheets; overlay layers block
  touches with `pointerInput`; max-runs field always Persian digits.
- **Owner question (WebView kept):** first due date = one period after the start date.
- **Next:** C-7b (projects / family members).

## 14. C-7b — what was built
- **Domain/data/UI:** `ProjectFamilyWriteRules` (port of 077 `openModal`, `renderModal` texts, «save-modal» and «delete»),
  `EditProjectFamilyUseCase`, `ProjectFamilyCatalog`/`ProjectFamilyFormDraft`/`ProjectFamilyWriteResult`, `ProjectFamilyWriteRepository`/
  `ProjectFamilyWriteRepositoryImpl`, `ProjectFamilyWriteMapper`; `ProjectFamilyFormDialog`/`ProjectFamilyFormUi`/`ProjectFamilyFormPalette`,
  `ProjectFamilyAction` (replaces `ProjectFamilyUnwiredAction`), `ProjectFamilyViewModel`; `AppContainer.editProjectFamily`, preview
  `ProjectFamilyHost` (outside `setContent`, method size).
- **Wired:** «＋ افزودن پروژه/عضو خانواده», «ویرایش», «حذف» (unused items only) and the page status line. Native writes only to
  `catalog_items`/`catalog_meta`; members go to both `hesabno:familyMembers` and `hesabno:family_members` like WebView, in one transaction.
- **WebView bugs fixed in Native only:** B109 old-key members kept when adding, B110 in-use guard case/space-insensitive (same as the
  badge), B111 unknown meta keys kept on save, B112 meta shared by a same-name item kept on delete, B113 typed name/description survive an
  icon tap or a failed save. Next B number: **B114**.
- **Tests:** `ProjectFamilyWriteRulesTest` (differential: generator `tools/js/native-project-family-write-fixtures.cjs`, fixture
  `app/src/test/resources/projects/js-project-family-write-fixtures.json`, freshness `tests/native-project-family-write-fixtures.test.cjs`;
  real repositories on in-memory `catalog_items`/`catalog_meta` via `ProjectFamilyWriteTestStore`), `ProjectFamilyActionsScreenshotTest`
  (`projectfamily-{add,add-member,edit,invalid,after-add,after-delete}`), `ProjectFamilyScreenScreenshotTest` (now `onAction`).
- **Visual check:** references `docs/references/phaseC/projectfamily-*`; |ΔCy| modal texts max 0.2 dp (error line 1.5), page after add/delete
  max 1.3 / mean 0.21 dp (run 52001906409); table in the audit «فاز C — C-7b».
- **Known differences:** no modal backdrop blur; no textarea resize grip; emoji blank in the references; invalid (non-string) items are
  skipped in the duplicate check.
- **Next:** C-8.

## 15. C-8 — what was built
- **Split (2026-12-27):** C-8 was too big for one slice ⇒ C-8 (the three «تنظیمات پایه» write dialogs, this section), C-8b (home widgets `jk`
  + persisted display preferences + app-wide number separator), C-8c (permissions page + profile save + membership date). Recorded in GUIDE §7,
  HANDOFF and WORKER-RULES.
- **Domain/data/UI:** `SecuritySettingsRules` (open/sanitize/ready/toggle/save of `Rq` «قفل امنیتی برنامه»), `NotificationSettingsRules` («اعلان‌ها» +
  075 tabs + 076 options/selection), `NumberFormatRules` (`Oq`/`Fq` without currency, decision 3), `EditSettingsUseCase`, `SettingsWriteRepository`/
  `SettingsWriteRepositoryImpl` (`stored_values` only, one `upsertAll` per security save), `SecurityPermissionsMapper` (`permissions.biometrics`);
  `SecurityDialog`, `NotificationsDialog`, `NumberFormatSheet`, `SettingsDialogParts`/`SettingsDialogPalette`, `*DialogUi`/`*DialogActions`,
  `SettingsAction` (replaces `SettingsUnwiredAction`), `SettingsViewModel` (optional `edit`); `AppContainer.editSettings`, preview `SettingsHost`
  (outside `setContent`, method size) with the global toast and Back.
- **Wired:** «قفل امنیتی» (lock toggle, PIN + confirmation with eye, biometric only with a valid confirmed PIN or an unchanged valid stored PIN,
  «ذخیره تنظیمات»), «اعلان‌ها» (reminder toggle and time written at once, «ذخیره اعلان‌ها», «چک وام و قسط» tab with five options and «تأیید»),
  «جداسازی ارقام» (four formats, preview, cancel/save). Keys: `hesabno:lock`/`pin`/`biometric`/`permissions`, `hesabno:reminder`/`reminderTime`/
  `checkAlertDays`, `hesabno:numFormat`. Never `kv_store`, never `hesabno:currency`.
- **Not wired (deferred):** «تنظیمات صفحه اول» (C-8b); applying `numFormat` to all amounts (C-8b); notification permission request (C-8c);
  Android reminder scheduling `HnBridge.saveDailyReminderConfig` and the start-up lock screen / biometric unlock (roadmap step 7 / phase D).
- **WebView bugs fixed in Native only:** B114 (× keeps the unsaved lock/PIN in the page), B115 (unchanged valid stored PIN still demands a
  confirmation), B116 (Arabic-Indic digits dropped), B117 (invalid stored PIN «12a4» counts as ready ⇒ biometric), B118 (076 initial day by
  substring: «۱۱ روز» ⇒ «۱ روز»), B119 (format samples shrunk to 7px by 240). Next B number: **B120**.
- **Tests:** `SettingsWriteRulesTest` (differential vs the real 067 `Fq…Rq` code run by a tiny React-like renderer + the real 076 options/rule:
  generator `tools/js/native-settings-write-fixtures.cjs`, fixture `app/src/test/resources/settings/js-settings-write-fixtures.json`, freshness
  `tests/native-settings-write-fixtures.test.cjs`; real ViewModel/use case/repository on in-memory `stored_values` via `SettingsWriteTestStore`),
  `SettingsActionsScreenshotTest` (`settings-{security-off,security-on,security-mismatch,security-incomplete,security-invalid,security-ready,
  after-security,notifications,notifications-off,notifications-checks,check-alert,numformat,numformat-slash}-{dark,light}`), `SettingsScreenScreenshotTest`
  (now `onAction`).
- **Visual check:** references `docs/references/phaseC/settings-*` (`tools/reference-capture/screens/settings-actions.cjs`); numbers in the audit
  «فاز C — C-8».
- **Next:** C-8b.

## 16. C-8b — what was built
- **Split (2026-12-27):** C-8b ⇒ C-8b (home widgets dialog + widget menus + theme toggle, this section) and C-8b2 (eye state shared with the
  transactions list; `numFormat` on all amounts incl. the legacy `hesabno:number_format` fallback and the hardcoded «٬» in the family/project
  report; remembered reports mode/settings/date filter). Recorded in GUIDE §7, HANDOFF and WORKER-RULES.
- **Domain/data/UI:** `HomeWidgetSettingsRules` (merge `{...dl, ...stored}`, rows `N`/`y`, move/add/remove rebuilding `order = [...N, ...y]`,
  `todayExpenses` ⇔ `todayIncomes`, `removeFromHome` of `ce`, theme toggle), `EditHomeDisplayUseCase`, models `HomeWidgetDraft`/`HomeWidgetLabel`/
  `HomeWidgetRow`/`HomeWidgetsView`/`HomeWidgetsText` (texts in the domain model so the ui layer reaches no use case),
  `HomeDisplayWriteRepository`/`HomeDisplayWriteRepositoryImpl` + `HomeWidgetsMapper` (`stored_values` only); `ui/feature/homewidgets/*`
  (`HomeWidgetsDialog`, `HomeWidgetsViewModel`, palette, origin SETTINGS/HOME), `home/WidgetMenu.kt`, `home/HomeToastUi.kt`, `WidgetCard(menuKey)`,
  `HomeViewModel` (optional `editDisplay`), `SettingsAction`; `AppContainer`, preview `HomeWidgetsHost` (outside `setContent`).
- **Wired:** «تنظیمات صفحه اول» (up/down/drag, remove/add, «پیش‌فرض», «تأیید و ذخیره تنظیمات» ⇒ `hesabno:homeWidgets`; × / Back without saving;
  global toast from settings, local home toast from the widget menu), widget «…» menu («مدیریت», «حذف» ⇒ only that key false + local toast),
  header theme toggle (`hesabno:theme` + toast). Never `kv_store`, never `hesabno:currency`.
- **Not wired (deferred):** eye state, app-wide `numFormat`, remembered reports state (C-8b2).
- **WebView bugs fixed in Native only:** B120 (three fixed widgets `payamBank`/`checksCard`/`quickAccess` hidden but counted in «سایر ویجت‌ها»
  and turned on by «پیش‌فرض»), B121 (unlabelled keys — removed `chartTrend`, `todayIncomes`, unknown/duplicate `order` keys — listed with raw
  names). Next B number: **B122**.
- **Known differences:** static pulse dot; an outside tap closes the widget menu but does not pass through to what is below.
- **Tests:** `HomeWidgetsWriteRulesTest` (differential vs the real 067 code: generator `tools/js/native-home-widgets-fixtures.cjs`, fixture
  `app/src/test/resources/home/js-home-widgets-fixtures.json`, freshness `tests/native-home-widgets-fixtures.test.cjs`; real ViewModel/use case/
  repository on in-memory `stored_values` via `HomeWidgetsWriteTestStore`), `HomeWidgetsScreenshotTest`
  (`homewidgets-{settings,settings-end,after-remove,all-off}-{dark,light}` + save), `HomeWidgetMenuScreenshotTest` (`home-widget-{menu,removed}-{dark,light}`).
- **Visual check:** references `docs/references/phaseC/homewidgets-*` / `home-widget-*` (`tools/reference-capture/screens/home-widgets.cjs`);
  numbers in the audit «فاز C — C-8b» (≤ 1.1 dp; only the «سایر ویجت‌ها» count differs, by B120).
- **Next:** C-8b2.

## 17. C-8b2 — what was built
- **Split (2026-12-27):** C-8b2 ⇒ C-8b2 (eye + `numFormat` on all amounts, this section) and C-8b3 (remembered reports mode / simple-report
  settings / date filter). Recorded in GUIDE §7, HANDOFF and WORKER-RULES.
- **Eye:** `ui/state/AmountsVisibility` (one in-memory instance from `AppContainer`, nothing written — WebView keeps `x` only in root state and
  passes it to `i9`/`M9`/`R9`), used by `HomeViewModel` and `TransactionsViewModel`; `R9` hidden branches in `TransactionsFormatter` (day total
  «+•••»/«−•••»/«•••», card amount «sign ••••», fee «•••», compound legs, delete dialog «••••»).
- **Number format:** `core/format/NumberFormatPreference` (`resolve` = `numFormat || number_format`, empty `numFormat` falls back; `separator` = `uk()`;
  `localeSeparator` for B122) reaching every amount through `HomeSettings.numberFormat` (home, transactions, add-transaction form + amount keypad,
  accounts, budgets, cheques, loans, payambank, recurring, all reports incl. family/project). Never `kv_store`, never `hesabno:currency`.
- **WebView bug fixed in Native only:** B122 (`toLocaleString("fa-IR")` / `Intl.NumberFormat("fa-IR")` spots — 101 day totals, 109 family/project,
  `tq` trial balance, `U9` comparison axis, 132/133 refund, 140/144 cheques, 201 linked cancel, 214 keypad — ignore the stored separator; Native uses it,
  and keeps «٬» only when no format is stored). Next B number: **B123**.
- **Owner decision (2026-12-28):** with no format stored the B122 spots KEEP «٬» (same as WebView; «٬» is the correct Persian thousands separator); unifying, if ever, is a phase D topic.
- **Tests:** `NumberFormatHiddenAmountsTest` (differential vs the real 067 `te`/`uk`/`F0`/`R9`: generator `tools/js/native-number-format-fixtures.cjs`,
  fixture `app/src/test/resources/settings/js-number-format-fixtures.json`, freshness `tests/native-number-format-fixtures.test.cjs`),
  `TransactionsHiddenScreenshotTest` (`tx-hidden-{list,expanded,delete}-{dark,light}`).
- **Visual check:** references `docs/references/phaseC/tx-hidden-*` (`tools/reference-capture/screens/transactions-hidden.cjs`); numbers in the audit
  «فاز C — C-8b2» (list ≤ 2.8 dp, expanded card ≤ 1.6 dp, delete dialog ≤ 0.5 dp).
- **Next:** C-8b3.

## 18. C-8b3 — what was built
- **Keys (`stored_values` only, never `kv_store`, never `hesabno:currency`):** `hesabno:reports_dateFilter` on every page open (`aq`: kept when
  `all`/`1405`/`month`/`quarter`, else `1405`; no button changes it and the filter reaches no view), `hesabno:simpleReports_*` while the simple report
  is shown (`rq` save effect: mount with normalised values + every period/side/chart/breakdown/sheet/custom change; `String(year/month)`, raw
  `currentDateStr`, `JSON.stringify(customRange)` keeping an unchanged stored object; nothing in advanced mode; drill-down `sq` only reads),
  `hesabno:reportsMode` on every «ساده»/«پیشرفته» tap incl. the active one (replaces the phase-A memory-only decision 8).
- **Code:** `ReportsPreferenceRules`, `EditReportsPreferencesUseCase`, `ReportsPreferencesWriteRepository`/`ReportsPreferencesWriteRepositoryImpl`
  (only changed keys, one `upsertAll`; rejects any other key), `ReportsPreferencesMapper`; `ReportsViewModel(editPreferences)` (ordered writes under a
  Mutex outside the cancellable render job; none without the use case); `AppContainer.editReportsPreferences`, preview wiring. No schema change.
- **WebView bug fixed in Native only:** B123 (142 `appDate()` prefers `hesabno:simpleReports_currentDateStr` over today ⇒ stale default settlement
  date after visiting reports; Native `settlementDefault` keeps Tehran today). Next B number: **B124**.
- **Known difference:** unknown stored mode (B14) shows the simple report in Native, so its normalised keys are written at open (WebView writes them
  on the «ساده» tap).
- **Tests:** `ReportsPreferencesWriteRulesTest` (differential vs the real 067 `aq`/`rq` + 142 `appDate`: generator
  `tools/js/native-reports-preferences-fixtures.cjs`, fixture `app/src/test/resources/reports/js-reports-preferences-fixtures.json`, freshness
  `tests/native-reports-preferences-fixtures.test.cjs`; real ViewModel/use case/repository on in-memory `stored_values` via
  `ReportsPreferencesWriteTestStore`).
- **Visual check:** no new visual piece (state persistence only) ⇒ no new reference capture.
- **Next:** C-8c.

## 19. C-8c — what was built
- **Scope (no further split):** permissions page writes, the notification-permission request of «ذخیره اعلان‌ها», profile «ذخیره و تأیید» and the
  one-time membership date. C-8 is complete.
- **Keys / tables:** `hesabno:permissions`, `hesabno:sms`, `hesabno:biometric` in `stored_values` (one `upsertAll` per action); profile in `user_profile`
  (one `upsert`, only changed keys, the same keys removed from `extraJson`). Never `kv_store`, never `hesabno:currency`.
- **Permissions:** switch on ⇒ `db({k:false})`; switch off ⇒ request (network/clipboard/biometric at once, device-backed keys at once when the OS
  already grants them, else the Android dialog or, for notifications on Android 8–12 with notifications off, the app notification settings);
  dialog result from the real device state ⇒ `{k: ok, smsGranted/cameraGranted}` + the `hn-permissions-updated` toast; «بازنشانی پیش‌فرض» = exact
  `db(vu)`; «اعطای همه» in `p` order with every Android permission in one dialog; «تأیید و ذخیره» only closes. The dialog is launched only by the debug
  preview host (`PermissionsProfileEffects`, `RequestMultiplePermissions`); `MainActivity` untouched; `onResume` re-reads the page.
- **«ذخیره اعلان‌ها»:** with the reminder on, `POST_NOTIFICATIONS` (13+) or the app notification settings (8–12, notifications off); result written like
  `__hesabnoOnNativePermissionResult("notifications", ok)`. Reminder scheduling (`HnBridge.saveDailyReminderConfig`) stays roadmap step 7 / phase D.
- **Profile:** `ProfileSaveRules.plan` (phase A B1–B6) on the current row; unchanged form with a stored `joinDate` writes nothing (B6) but still shows the
  global toast and closes to More/Home; `joinDate` empty/legacy is written once at the first valid save with the date the page showed (decision 7);
  opening never writes (B7).
- **Code:** `PermissionsWriteRules`, `EditPermissionsUseCase`, `PermissionsWriteRepository(Impl)`, `PermissionsPatchMapper`,
  `DevicePermissionRepository.requestKind`, `DevicePermissionRepositoryImpl.manifestPermissions`, `DeviceRequestKind`/`PermissionDeviceRequest`/
  `PermissionsOutcome`; `PermissionsAction` (replaces `PermissionsUnwiredAction`), `PermissionsViewModel(edit)`, `ui/state/DeviceRequestUi`,
  `SettingsViewModel(permissions)`; `ProfileWriteRepository(Impl)`, `EditProfileUseCase`, `ProfileViewModel(edit)` + `ProfileSavedUi` (replaces
  `ProfileUnwiredAction`); `AppContainer.editPermissions`/`editProfile`; preview `PermissionsHost`/`ProfileHost`/`PermissionsProfileEffects` outside
  `setContent` (method size). No schema change.
- **WebView bugs fixed in Native only:** B124 (biometric switch / grant all without lock + valid PIN), B125 (first write merges `vu` ⇒ other OS grants
  shown off; `hesabno:sms`/`hesabno:biometric` re-derived on every write ⇒ biometric re-enabled), B126 (grant all = three concurrent
  `requestPermissions` ⇒ SMS/camera recorded denied unasked), B127 (clipboard never granted in the APK: `readText` rejected, no `onPermissionRequest`;
  assumption from code, not verified on device). Next B number: **B128**.
- **Tests:** `PermissionsWriteRulesTest`, `ProfileWriteRulesTest` (differential vs the real 067 code with a `MainActivity`-like fake bridge: generator
  `tools/js/native-profile-permissions-fixtures.cjs`, fixture `app/src/test/resources/settings/js-profile-permissions-fixtures.json`, freshness
  `tests/native-profile-permissions-fixtures.test.cjs`; real ViewModels/use cases/repositories on in-memory `stored_values` via
  `PermissionsWriteTestStore` and an in-memory `user_profile`), `PermissionsActionsScreenshotTest` (`permissions-{off-toast,after-reset}-{dark,light}`).
- **Visual check:** references `docs/references/phaseC/permissions-{off-toast,after-reset}-*` (`tools/reference-capture/screens/permissions-actions.cjs`);
  numbers in the audit «فاز C — C-8c». Profile save adds no new visual piece (existing global toast + More card).
- **Deferred:** reading phone SMS after an SMS grant (`__hesabnoSyncDeviceBankSms`, roadmap step 7); `MainActivity`'s own Android Toasts after a dialog;
  reminder scheduling and the start-up lock screen (step 7 / phase D).
- **Next:** C-9.

## 20. C-9 (part 1) — what was built
- **Scope:** «+» «تعریف دوره مالی جدید» dialog with the `ul` range picker and «ثبت دوره مالی»; the auto-close confirm dialog (bottom bar «باز کردن/بستن
  اتوماتیک سال های مالی» and the detail button «بستن اتوماتیک سال مالی») and the reopen confirm dialog. Their final buttons («بستن و ایجاد دوره جدید»,
  «تایید بازگشایی») and «بستن دستی سال مالی (گام‌به‌گام)» stay unwired (name only to `onUnwired`) until the owner answers the questions below.
- **Keys / tables:** `fiscal_years` (full replace in array order, like `Qh`) + `hesabno:active_fiscal_year_id` in `stored_values` (`B2`), one Room
  transaction. Never `kv_store`, never `hesabno:currency`. No schema change.
- **Exact port of `L`:** JS-`trim()` title or refuse (pink `ring-1 ring-rose-500/30`, toast «لطفاً عنوان دوره مالی را وارد کنید», no write); new period
  `{id: "fy-" + Date.now(), title, startDate: trim || today, endDate: trim || "1406/12/29", isClosed: false, status: "active", closingNotes?}` first, every other
  period `{...We, status: "closed"}` (`isClosed` untouched); base list = `vS()` (stored periods without the 059 sample, else the `H4` default); active id
  = new id; toast «دوره مالی جدید «…» ایجاد شد ✓» (cleaned). Notes and the "submitted" flag survive cancel/✕ like the `Lq` `useState`s. Prefill = item-6
  view defaults (title without digits ⇒ 1406, item-6 fix). Auto-close dialog = active year `f` + the item-6 `yS` preview (loss signed, item-6 fix).
- **Code:** `FiscalPeriodWriteRules`, `EditFiscalYearsUseCase`, `FiscalYearWriteRepository(Impl)`, `FiscalYearWriteMapper`, `FiscalNewPeriodPlan`,
  `FiscalWriteResult`; UI `FiscalDialogs.kt`, `FiscalDialogPalette`, `FiscalDialogActions`, `FiscalNewPeriodUi`/`FiscalAutoCloseUi`/`FiscalReopenUi`,
  `FiscalYearsViewModel(edit)`, `FiscalYearsScreen(dialogs)`, `FiscalYearsUnwiredAction` (+ `AUTO_CLOSE_CONFIRM`, `REOPEN_CONFIRM`);
  `AppContainer.editFiscalYears`; preview `FiscalYearsHost` outside `setContent`.
- **WebView bugs fixed in Native only:** none new in part 1 (next B number stays **B128**).
- **Tests:** `FiscalYearsWriteRulesTest` (differential vs the real full `Lq` component with the real ledger `gl`…`Nr`, no stubbed helper: generator
  `tools/js/native-fiscal-write-fixtures.cjs`, fixture `app/src/test/resources/fiscal/js-fiscal-write-fixtures.json` (8 scenarios), freshness
  `tests/native-fiscal-write-fixtures.test.cjs`; real ViewModel/use case/repository on in-memory DAOs via `FiscalYearsWriteTestStore`),
  `FiscalActionsScreenshotTest` (`fiscal-{new-period,new-period-error,new-created,auto-confirm,auto-confirm-checked,reopen-confirm}-{dark,light}`).
- **Visual check:** references `docs/references/phaseC/fiscal-*` (`tools/reference-capture/screens/fiscal-actions.cjs`); numbers in the audit «فاز C — C-9».
- **Owner questions (block part 2; numbers from running the real `G4`/`Bq` on the item-6 `main` data):**
  1. Opening document double-counts: `G4` sets every permanent account's `initialBalance` to its closing balance **and** posts a live transfer «سند افتتاحیه»
     of the sum of positive balances (178,669,000) from the first bank to «سود (زیان) انباشته» ⇒ «ملت» 164,719,000 → −13,950,000. Proposal: carry balances
     only through `initialBalance`; keep the opening document as a year record (`openingDocNumber`, summary) not a live ledger document.
  2. Reopen replaces transactions/accounts with the archive: every document and account created after the close (incl. the opening document) is lost and
     the new year stays «closed» without archive. Proposal: reopen only the latest closed year and only while its successor holds nothing but the opening
     document (then remove that auto-created successor); otherwise a message and no write.
  3. The archived closing document (`type: "income"` of the net profit on «سود (زیان) انباشته») becomes a live income after reopen (equity 0 → 155,023,000;
     reports double the income). Proposal: reopen drops its own closing document.
  4. `yS` sums `Math.abs(balance)` of temporary accounts: an income account whose refunds exceed it is counted as income. Proposal: signed balances.
  - Planned fix without a question (part 2, B number then): with every period closed `Iq` returns a closed year and the bar offers to close it again; Native
    will not open the dialog for a closed year.
- **CI:** code `a216fee` + test fixes `17ada05`, `8f07e4c`; **`8f07e4c` run 52389628292 both jobs ✅**. Visual comparison (12 pairs incl. both auto-confirm views):
  max |ΔCy| 0.5dp (table in the audit). Part 1 ✅.
- **Owner decisions 2026-12-29 10:01 — all four proposals approved:** (1) B128 balances carry only through `initialBalance`; the opening document is a year
  record (viewable/printable), not a live ledger document; (2) B129 reopen only the latest closed year and only while its successor holds nothing but the
  opening document, else the button is disabled with a Persian explanation; no data lost; (3) B130 reopen removes its own closing document and the
  successor's opening record/year state; (4) B131 signed temporary balances (no `Math.abs`); plus the planned B132 (no close offer for a closed year).
- **Next:** C-9 part 2 (in progress: auto close `G4`, manual 4-step wizard `P` + `G4`, reopen `Bq`, with B128–B132), then C-9b.

## 21. C-9 (part 2) ✅ — what was built (code `b12531d` + fixes `e7e0490`, `48180e2`, `9477cf8`; run 52475045746 both jobs green)
- **Scope:** auto close («بستن و ایجاد دوره جدید», `Oe` ⇒ `G4` auto), the full-screen 4-step manual close wizard (exact port of `P`; «تایید و صدور
  اسناد» ⇒ `G4` manual) and reopen («تایید بازگشایی», `pe` ⇒ `Bq`), each write in one Room transaction on `fiscal_years`,
  `hesabno:active_fiscal_year_id`, `hesabno:accounts_v5` (`accounts`) and `transactions`/`transaction_legs` of the preview DB. Never `kv_store`/`hesabno:currency`.
- **Fixes (audit «فاز C — C-9: … بخش ۲»):** B128 opening document = record `openingDocument` on the new year; balances only via `initialBalance`
  = own balance (tree balance minus direct children) of every non-temporary account, destination + net, temporaries 0, verified with the
  ledger engine (mismatch ⇒ refuse); B129 reopen guard (latest closed year only; next year holds only opening docs; accounts unchanged) with
  disabled button + Persian message; B130 reopen drops its closing document, the auto-created next year and the closing keys (close ⇒ reopen
  restores the exact data); B131 signed temporary balances; B132 no close for a closed active year (toast); B133 P/L from own balances (WebView
  counts parent + child twice); B134 inactive accounts closed/carried too; B135 an existing `fy-<year>` period is kept (unique id), non-numeric doc
  keys skipped; B136 missing profit destination ⇒ refuse; B137 real wizard step / period count (WebView's digit layer leaves them stale).
  Next B number: **B138**.
- **Code:** `FiscalCloseRules`, `FiscalReopenRules`, `EditFiscalYearsUseCase.close/reopenChecks/reopen`, models `FiscalCloseRequest`,
  `FiscalCloseSnapshot`, `FiscalYearArchive`, `FiscalCarriedBalance`, `FiscalCloseLine`, `FiscalCloseSummary`, `FiscalOpeningDocument`, `FiscalYearWrite`,
  `FiscalClosePlan`, `FiscalReopenPlan`, `FiscalReopenCheck`, `FiscalCloseDecision`; `FiscalCloseDao` (new DAO, no schema change), `FiscalCloseMapper`,
  `FiscalYearWriteRepositoryImpl.closeSnapshot/applyClose/applyReopen`; UI `FiscalManualCloseDialog`, `FiscalManualPalette`, `FiscalManualCloseUi`,
  `FiscalManualRowUi`, `FiscalDetailUi.reopenBlocked`, wired final buttons; `FiscalYearPageRules.preview` now Native (B131/B133/B134), `webViewPreview` kept.
- **Tests:** `FiscalCloseRulesTest` (11, differential vs the real `G4`/`Bq`: `js-fiscal-close-fixtures.json`, 7 scenarios), `FiscalYearPageRulesTest`
  (+1 Native preview test; reference test uses `webViewClosing = true`), `FiscalYearsWriteRulesTest` (B129 divergence recorded), `FiscalActionsScreenshotTest`
  (`fiscal-{auto-done,reopen-done,reopen-blocked,manual-step1..4,all-closed}`), node `tests/native-fiscal-write-fixtures.test.cjs` (+2).
- **References:** `docs/references/phaseC/fiscal-{manual-step1..4,auto-done,reopen-done}-{dark,light}` new, `fiscal-reopen-confirm` recaptured after closing 1405.
- **CI / comparison:** `b12531d` run 52470769880 APK job ❌ (4 real `FiscalActionsScreenshotTest` failures: duplicate step-2 amount nodes from the detail sheet under
  the full-screen wizard; disabled reopen text merged into the sheet's tap-absorbing root) ⇒ `e7e0490` (semantics only) run 52472147728 both ✅; side-by-side
  showed step-3 row drift up to 2.9dp (padding rounding) ⇒ `48180e2` (explicit row heights) run 52473604792 both ✅, and the last row clipped 8.5dp early ⇒
  `9477cf8` (padding inside the scroll area) run 52475045746 both ✅. Comparison (artifact of 52475045746): all new views ≤ 0.8dp (table in audit);
  intended differences: B131/B133/B134 numbers, B137 header/period count, list after reopen without the 1406 card (B130).
- **Owner review:** B133/B134 **confirmed by the owner 2026-12-29 11:52**; Native wording of B129/B132/B136 messages still awaits review. Owner 2026-12-29 12:29: the opening document is not printed.
- **Next:** C-9b ✅ (§22). Docs commit `76f3113`: run 52476406548 both jobs green.

## 22. C-9b ✅ — what was built (code `315f6ff`, `915f6dc`, `1cc0e97`, `fa70576`, `be17399`; run 52492476638 both jobs green)
- **Scope:** only `hesabno:exported_files` in `stored_values` of the preview DB (never `kv_store`, never `hesabno:currency`; always rial).
  Part 1: «گزارش مانده ها» Excel/PDF (`X$`/`K$`) and «ترازنامه آزمایشی» Excel/PDF (`q$`/`Y$`) as a byte-exact port of SheetJS 0.18.5
  (`XlsxSheetWriter`, `XlsxPackageParts`, `ZipStoreWriter`) + the HTML builders; record prepended with `Vo`; archive «ذخیره» (SAF in the debug host,
  toast only after success), delete one, clear all. Part 2: «گزارش صورتحساب» Excel / «PDF و اشتراک‌گذاری» (`G$`/`W$`/`__hesabnoShareOrExportStatement`:
  file, record, clipboard summary, page toast); native archive viewer for `K$`/`Y$`/`W$` PDF records (title/accent colour, meta box, rowspan/colspan
  header grid, per-cell style, total rows, totals box; table body scrolls horizontally per owner decision 2026-12-15 #5).
- **Fixes (audit «فاز C — C-9b»):** B138 correct file name/type + toast only after a successful save; B139 RTL sheet (`Workbook.Views[0].RTL`); B140 HTML
  escaping of user text; B141 delete only that record / invalid array ⇒ empty list; B142 truthful message when a record's content was dropped (owner
  2026-12-29 12:29); B143 negative balance keeps «-»; B144 statement PDF/summary totals = period debit/credit movement + end balance; B145 debit/credit
  from the real row movement, counterparty from the card, summary amount = max(debit, credit), normalised dates. Next B number: **B146**.
- **Tests:** `ExportFileRulesTest` (10) and `StatementExportRulesTest` (3) differential vs the real `067` (`tools/js/native-export-fixtures.cjs` ⇒
  `js-export-fixtures.json`), `ExportedHtmlReportMapperTest` (3), `ExportedFilesWriteViewModelTest` (8), `ExportedFilesActionsScreenshotTest` (14),
  `StatementExportScreenshotTest` (4), node `tests/native-export-fixtures.test.cjs`.
- **References:** `docs/references/phaseC/exported-{new,new-balances-table,new-balances-html,new-trial-html,delete-done,clear-done,save-done}-*`,
  `statement-export-{excel,pdf}-*` (`tools/reference-capture/screens/exported-actions.cjs`).
- **CI / comparison:** `315f6ff` run 52484855903 ❌ (9 test DAO fakes lacked `delete`) ⇒ `915f6dc` run 52486091386 ❌ (async IO writes) ⇒ `1cc0e97`
  run 52488829428 APK ❌ (fixed test clock merged two exports via `Vo` same-id replacement) ⇒ `fa70576` run 52490238476 both ✅; side-by-side: statement toast
  clipped/one line (8.3dp) and viewer footer 8dp high ⇒ `be17399` run 52492476638 both ✅. Max deviation 0.77dp outside the intended table-body difference (table in audit).
- **Owner decisions 2026-12-29 13:11:** viewer horizontal scroll (no wrapping) applies to balances/trial-balance PDF records too (decision #5); B143–B145 choices approved.
- **Phase C is complete** except the recorded deferrals (backup page after all phases, roadmap step 7). **Phase D starts only on the owner's explicit go-ahead.**

## Installed build — backup and B154 (2026-12-29; after phase C, before phase D)
- **Backup («پشتیبان‌گیری و بازیابی»)**: JSON envelope (`ge()`/`Q$` byte-exact), Excel (`Z$`), restore replace/merge (`Te`) with the analysis panel, onboarding restore (217), reset (108) with PIN + 205 safety restore, Drive through the Android pickers only (no OAuth/secrets), `maymoney.db` (+WAL) in the Auto Backup rules. Code `dee873c`, `d69d36e`, `09ba34c` (test), `520ece2` (panel parity). Fixes B147 (superseded), B148–B153. References `docs/references/backup/`.
- **B154 (owner 2026-12-29 17:14):** «جداسازی ارقام» row removed from Settings; everything uses «,»; preference never read or saved; backup JSON `numberFormat` stays a raw copy. Code `44a6af6` (+ test follow-ups).
- **Owner decisions 17:14:** B146 confirmed, reminders step title «یادآورها», membership date = first-run day, B147 superseded, B154. **Open owner review:** B149 (Parmis/Excel import not ported), reset-after-backup keeps WebView behaviour. **Next B: B155. Phase D not started.**

