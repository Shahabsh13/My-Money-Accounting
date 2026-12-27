# Phase C worker rules and handoff

Context: Shahab's native Kotlin rewrite of "My Money", repo github.com/Shahabsh13/My-Money-Accounting, branch `kotlin`; work in a local clone (git pull first). PHASE C (wire write buttons page by page) is authorised. Slice plan + inventory: docs/references/phaseC/PLAN.md. Read docs/HANDOFF.md, GUIDE.md §5/§7/§8, audit docs/native-kotlin-migration-audit.md (grep only; see «فاز C» sections). WebView reference: app/src/main/assets (READ ONLY), mainly src/scripts/*.js and src/domain/*.js.
HARD RULES:
- Never touch branch main or app/src/main/assets. WebView bugs fixed only in Native and logged in audit with next B number (see audit/HANDOFF for current next number).
- Native writes only to preview Room DB maymoney_native.db; never kv_store. Never read/write hesabno:currency; always rial.
- Never delete/skip/weaken tests; add JVM tests (differential vs JS for financial logic). No secrets/user data committed (public repo).
- Biometric blocked without valid PIN. Backup page («پشتیبان‌گیری») stays display-only (owner review after all phases).
- Owner rules: cheque Cs neutralises doc (fee remains); refund receipt finds source via refundSourceCategory; non-numeric amount → 0 + flagged, Native input never creates one; charts/percent hidden when sum ≤ 0; budget category match = exact name + sub-accounts; bank SMS match prefers bankName, tie → none; project/family member only from explicit field.
- Page appearance must stay at phase-A parity; new visual pieces need WebView reference capture (tools/reference-capture, isMobile:true, --font-render-hinting=none, 393x873) and comparison noted in audit.
- Kotlin is verified in CI (a local JDK is optional). Before every push: `node --test tests/native-room-data-layer.test.cjs`. Commit with `git -c user.name=Shahab -c user.email=56503744+Shahabsh13@users.noreply.github.com commit`. Avoid git grep. Push: `git push https://github.com/Shahabsh13/My-Money-Accounting.git kotlin` (use your own credential; never print or commit tokens).
- Slice done only when both CI jobs ("Build debug APK", "Accounting and UI regression tests") green on final head (check via public api.github.com actions/runs?branch=kotlin, jobs, check-run annotations). Up to two reruns only for transient errors. Don't download APKs. No scheduled tasks. If looping >2 times on the same failure, stop and report.
- Update audit (section «فاز C — <slice>»), GUIDE §7, HANDOFF status, PLAN.md progress.
REPORT (concise English): final head SHA, CI run id + both conclusions, what was wired, what deferred, B numbers logged, next B number, any genuine owner decision needed (only if truly ambiguous; else follow WebView).


## Open items for the next session (as of 2026-12-28, after C-8b3)
- Phase C done: C-1, C-1b, C-1c, C-2, C-3, C-6, C-4 (cheques), C-4b («چک صیادی» form method + payambank writes, B85–B89; see audit «فاز C — C-4b»), C-5 (loan page writes: pay/cancel/lottery/delete + 194 locks, B90–B92; see audit «فاز C — C-5»), C-5b (add/edit loan form, B93–B97; see audit «فاز C — C-5b»), C-7 (recurring rules + shortcuts, B98–B108; code `54f5d79`, `4658828`, `345ea79`; see audit «فاز C — C-7»). C-7b (projects / family members, B109–B113; code `ba89e43`; see audit «فاز C — C-7b»). C-8 («تنظیمات پایه» write dialogs: security PIN + biometric, notifications, number format; B114–B119; code `f9dbbc1`; see audit «فاز C — C-8»). C-8b (home widgets dialog «تنظیمات صفحه اول» `jk`, widget «…» menus, theme toggle; B120–B121; code `e6593bb`; see audit «فاز C — C-8b»). C-8b2 (eye shared with the transactions list, memory only; `numFormat || number_format` on every amount; B122; code `fab3d8a`, `a481217`; see audit «فاز C — C-8b2»; owner decision 2026-12-28: with no stored format the B122 spots keep «٬» like WebView; unifying, if ever, is phase D). C-8b3 (remembered reports mode / date filter / simple-report state in `stored_values`; B123; code `a413d43`; see audit «فاز C — C-8b3»). Remaining: **C-8c** (next: permissions page + profile save + one-time membership date), C-9 (see PLAN.md). Next WebView bug number: **B124**.
- C-8 deferred: Android reminder scheduling (`HnBridge.saveDailyReminderConfig`) and the start-up lock screen / biometric unlock (roadmap step 7 / phase D); notification-permission request of «ذخیره اعلان‌ها» goes with C-8c.
- C-5b deferred: pay-form receipt image (display-only).
- C-4 deferred: 144 receipt image («انتخاب تصویر» display-only) and editing a recorded replacement payment.
- CI note: Robolectric tests that use sqlite-jdbc must load `org.sqlite.JDBC` inside the sandbox (`Class.forName` in `@Before`); Maven Central 429 while resolving Robolectric artifacts is transient (push again; token cannot rerun).
- Parallel slices were allowed by the owner (separate clones, rebase before push, don't touch another slice's files; each slice gets its own reserved B range of 10).
- Owner question open (C-7, WebView kept): first due date of a recurring rule = one period after the start date.
- Owner review pending: date-picker test change in `f759c7c` (fallback to previous month on 1st of Persian month; no assertion removed).
- Owner review after all phases: backup page («پشتیبان‌گیری»); owner has a change for it.
- Owner review after all phases: the hidden «وضعیت چک» field of the «چک صیادی» form (owner decision 2026-12-25: stays hidden as in WebView 110/115; new cheques always «در جریان»; no B number; the «وصول شده» branch is implemented and tested in the domain, only its display waits). See audit «فاز C — C-4b (بخش ۱)».
- Payambank «دریافت از گوشی» (reading phone SMS) stays unwired until roadmap step 7.
- Phase D: final migration, Room as sole source, remove WebView and preview/debug launcher; list invalid-amount records once; check second user's `hesabno:currency` for "toman" only after asking owner.
- Owner decisions so far are in GUIDE §7 «قواعد الزام‌آور» and in the audit (B58/B59 2026-12-22, B60 2026-12-23).
- Reports to owner in Persian.
