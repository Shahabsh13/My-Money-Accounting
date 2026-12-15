# Item 8 (phase A) «ویرایش پروفایل» — preparation and plan

Prepared read-only on a fresh clone of `kotlin` at `c0d6e53` (`work/item8-clone`, nothing committed or pushed).
Main clone untouched. All data below is synthetic.

## 1. WebView source of truth

| Piece | Where | Notes |
|---|---|---|
| Page component | `Gq` in `067-inline.js` (≈ offset 2 069 390; tables `mb` = 9 avatar colours, `Hq` = 3 emoji groups just before it) | Route `profile`; bottom nav hidden on this route (list in `Wq`). |
| Load | `m9()` (`hesabno:user_profile` → `{...Lj, ...stored}`) | **Writes on load**: if `joinDate` is missing or the placeholder `1402/01/15` / `۱۴۰۲/۰۱/۱۵`, sets `Rt()` (today, Tehran, Latin digits) and saves the *whole merged object* (all `Lj` defaults incl. subscription junk). With no key at all it returns `{...Lj, joinDate: Rt()}` **without writing** (so a user with no profile sees "today" as membership date every day). Locked by `tests/profile-membership-date.test.cjs`. |
| Save | `k = L => { j(L); p9(L) }` → `p9` = `__safeSet("hesabno:user_profile", JSON.stringify(L))` | Only write path of the page. |
| Defaults `Lj` | `fullName:"", firstName:"", lastName:"", mobile:"", email:"", accountType:"personal", …, avatarColor:"emerald", avatarEmoji:"👤", joinDate:"", userCode:"HN-84920", plan:"free", subscription*…, bio, syncStatus:"local", lastBackupDate:"امروز"` | `userCode` is the same constant for every user. |
| Entries | Home header avatar (`i9`, button `title="مشاهده و ویرایش پروفایل کاربری"`, `l("home")`), More profile card (`jq`, `l("more")`; 200 makes the section a button "ویرایش پروفایل …") | Back (`onBack = s(o)`) returns to the page that opened it; Android Back goes through 073/079 (clicks `button[title="بازگشت"]`). |
| Base settings from profile | `Gq` receives `onOpenSecurity` (→ `base-settings`) and `onOpenBackup`, **but never renders anything that calls them**. `Rq` receives `onOpenProfile` and never uses it either. | **There is no profile → base-settings entry in the WebView UI.** GUIDE §7 item 5 ("ورودی پروفایل با بند ۸") assumed one. See Q1. |
| DOM layers that touch it | 073/079 (Back stack, `__hesabnoHoldBackNavigation` after save), 198 (aria labels; required-field highlighting does not apply — no field is marked required), 235 CSS (`button.hesabno-sticky-page-submit` fixed at bottom: `bottom = kb-offset + max(12px, safe-area)`, width `min(100% − 32px, 28rem)` = 361, shadow `0 10px 30px rgba(0,0,0,.35)`; `main` padding-bottom 96; `input[data-hesabno-invalid]` rose ring), `.hn-toast` (078 toast layer, bottom, strips trailing emoji ✓), light-theme CSS (030/050/901). 217 (first-run profile) writes the same key with stricter validation but is a different screen. |

### Screen anatomy (393×873, rem = 15px)
- Header 56.8 (padding 11.25/15, border-bottom): round back button 33.25 (chevron-left rotated 180, 22), title `fullName || "کاربر"` 13.125/900. `sticky` but scrolls away with the page (same as fiscal, see `profile-avatar-bottom-*`).
- Card 1 (363×97.9, r 22.5, p 15, gap 13.125): avatar button 52.5 (r 15, `bg-gradient-to-tr` of the selected `mb` colour, emoji 22.5/900) + pen badge 18.75 (circle, `stone-900`, border `stone-700`, emerald `PenLine` 11); name `h2` 13.125/700 truncate; «کد کاربر: HN-84920» `font-mono` 11 + `Copy` 11 (copy icon **wraps under the text**, button 25.7 high — reproduce); «عضویت:» 10.5 `stone-500` + date `font-mono tabular-nums` LTR, Persian digits (`te`).
- Avatar picker (toggled by avatar or pen badge, in-flow under card 1): «انتخاب آواتار و نماد کاربری:» + emerald «نمایش زنده در بالای صفحه»; three groups (titles 10.5/500) of 36×36 emoji tiles r 11.25 (selected: emerald 25% bg, 2px emerald border, scale 1.05); divider; «رنگ پس‌زمینه آیکون:» + 9 swatches 26.25 r 11.25 (selected ring-2 white, scale 1.1, white check 12; others opacity .6).
- Card 2 «مشخصات فردی و هویتی» (user icon emerald 15, 11.25/700): 2-col grid gap 9.375 (نام: / نام خانوادگی: labels 11.25/500, inputs 36.8 high, r 11.25, padding 9.375/33.75/9.375/11.25, **font 12px**, icon 14 at right 11.25), then «شماره تلفن همراه:» (`tel`, `font-mono`, Phone 15, placeholder «۰۹۱۲۳۴۵۶۷۸۹») and «آدرس ایمیل:» (`email`, LTR, left-aligned, `font-mono`, Mail 15, placeholder `name@example.com`). Focus: emerald border.
- Fixed bottom «ذخیره و تأیید» (Save 16 + text 11.25/700, py 11.25, r 15): dark `emerald-500` / text `stone-950`; light `rgb(43,138,115)` / white.
- Light theme: page `#EEF3F6`, cards `#E6EDF1` border `#C8D5DE` with light shadow, inputs `#F8FAFB` border `#C3D1DB`, text `#26343E`/`#17212B`. Exact values in `profile-*-light.txt`.

### States
empty (no key: «کاربر», placeholders, today as membership date), filled, avatar picker open (+ scrolled), first-name error (rose ring + bottom toast «⚠️ لطفاً نام خود را وارد کنید»; header becomes the last name only), focused input, copied (check icon + toast «کد کاربری در کلیپ‌بورد کپی شد»), legacy fullName-only, long names/email, explicit nulls, stone colour.

### Buttons
| Button | WebView | Phase A in Native |
|---|---|---|
| Back (header) / system Back | `s(o)` to opener (home/more), no unsaved-change prompt | **Wired** (navigation only) |
| Avatar / pen badge | toggles picker | **Wired** (in-memory UI) |
| Emoji tile / colour swatch | updates in-memory form; header avatar previews live | **Wired in memory only** (Q3) |
| Text fields | in-memory form; header title live | **Editable in memory only** (Q3) |
| «کد کاربر» copy | `navigator.clipboard.writeText` + success toast + check icon 2 s | visual-only by default; Q4 |
| «ذخیره و تأیید» | validate first name → `p9` write, toast «مشخصات حساب کاربری و آواتار با موفقیت ذخیره شد ✨», `__hesabnoHoldBackNavigation`, back | **Visual-only** (`onUnwired`); with Q3 = yes it may show the first-name error state first. Never a write. |
| Subscription modal (`j`/`I`, prices with `Kr()`) | dead: nothing opens it and `I` returns early «خرید اشتراک فعلاً در دسترس نیست» | **Not ported** (also reads `hesabno:currency` via `Kr()`/`d9`). |

### Keys
Read only: `hesabno:user_profile` (Room `user_profile`, already migrated by `UserProfileJsonMapper`; subscription fields live in `extraJson`) and `hesabno:theme` (`stored_values`). Nothing else. **`hesabno:currency` is never read, written or cleared** (the only WebView use on this page is the dead subscription modal).

## 2. WebView bugs found (fix in Native only; WebView behaviour stays documented in tests via `webView*` helpers)

| # | WebView (why it is a bug) | Proposed Native behaviour | Evidence |
|---|---|---|---|
| B1 | Legacy profile with only `fullName` (older versions/backups): because `Lj` makes `firstName`/`lastName` always defined (`""`), the split-fullName fallback in `Gq` is dead → name fields open **empty** while the header shows the name; saving without typing fails with «لطفاً نام…», typing a first name drops the rest of the old name (`fullName: "رضا"`). | When both `firstName` and `lastName` are empty/absent and `fullName` is non-blank: prefill first = first word, last = rest (the intent of `Gq`'s own fallback). Header unchanged. | `profile-legacy-*`, `behavior.json → legacyTypeFirstName`, `legacySaveWithoutTyping` |
| B2 | Explicit `null` name fields: `t.firstName !== void 0` keeps `null` → header and card show **«null null»** (More card shows «کاربر» for the same data); `userCode: null` → «کد کاربر: » blank. | null = empty; header/card fall back to «کاربر» (same as More); `userCode` null/blank → `Lj` default «HN-84920» (Q6). | `profile-nulls-*`, `profile-reference.json → nulls` |
| B3 | Two-word first name + empty last name: save sets `lastName = U.split(" ").slice(1)` → stored `{firstName:"علی رضا", lastName:"رضا"}`; next save makes `fullName "علی رضا رضا"` (name corrupts on every save). | Save plan (phase C, rules written in 8-1): last name is exactly what was typed; `fullName = "$first $last".trim()`. | `behavior.json → twoWordFirstName` |
| B4 | No trimming: `"  علی  "` / `" حسینی "` stored as typed, `fullName "علی    حسینی"`. | Trim first/last; single space join. | `spacesAndNoValidation` |
| B5 | Mobile/email saved without any validation (`"abc-12"`, `"not-an-email"`), while first-run (217) rejects a mobile not matching `^\+?\d{7,15}$` after Persian→Latin digits and removing spaces/dashes. The More card then shows «همراه: abc-12». | Same rule as 217 for a non-empty mobile; email only checked if non-empty. Needs new error visuals → Q5. | `spacesAndNoValidation`, 217 lines 749-781 |
| B6 | Save persists UI junk `__invalidFirstName: false` and copies all `Lj` defaults (subscription fields, `bio`, `lastBackupDate:"امروز"`, …) into storage. | Save plan writes only the edited fields over the stored object; unknown keys preserved via `extraJson`; never `__invalidFirstName`. | `saveUnchanged` |
| B7 | `m9` writes `hesabno:user_profile` merely by loading the app (legacy joinDate) — a write on read (same class as fiscal fix 2). | Read-only: never written on open; display rule in B8. | `legacyJoinDateRewriteOnLoad` |
| B8 | No profile key → membership date is computed as "today" on every load and never stored, so it changes daily. | Phase A displays the same as WebView on that day (today, Tehran) without writing; persisting it once is a phase C/D decision (Q7). | `profile-empty-*`, `emptyOpenNoWrite` |
| B9 | Copy: `writeText` returns a promise; rejection is not caught (`pageerror`), yet the success toast and check icon are shown — the user is told the code was copied when it was not. | Success toast/icon only after `ClipboardManager.setPrimaryClip` succeeds; else fallback toast «کد: {userCode}» (the existing `catch` text). | `copyCode` |
| B10 | Avatar colours `teal`/`purple`/`stone` are offered here and used by the Home header (`Jj`, 9 colours) but the More card table has only 6 → More shows emerald for them. (Native `MorePageRules.AVATAR_COLORS` copies the 6-colour bug.) | One 9-colour table (`ProfileAvatarColors`) used by profile, More card and (if Q8) Home header. Changes `MorePageRules` (keep `webViewMoreAvatarColor` as documentation). | `avatarTealSaved`, `profile-reference.json → long/stone` |
| B11 | Light theme: invalid first name is invisible while the field is focused (emerald focus ring wins) — only unfocused shows the rose ring. | Native shows the rose ring whenever invalid. (Visual; small.) | `profile-error-focused-light` vs `profile-error-light` |

Observed and kept as-is (visual parity / not bugs): copy icon wrapping under the code; header that scrolls away; save success state `N` (green + check) is never visible because the page navigates back immediately; Back discards unsaved edits without a prompt; `stone` swatch/avatar in light theme renders as a plain white tile (light CSS drops the stone gradient) — Q9; emoji glyphs depend on the system emoji font.

Data-sensitive points: personal data (name, mobile, email) — only synthetic fixtures, never logged; no currency anywhere; Room schema unchanged (version 1); `user_profile` has one row; the existing `UserProfileRepository` has a `save()` → the page must use a new read-only repository.

## 3. References captured (`work/ref-item8`)
Mobile Chromium 393×873, `isMobile`+`hasTouch`, `--font-render-hinting=none`, DSF 1, `fa-IR`, `Asia/Tehran`, clock fixed at 2026-12-13 07:30Z (= 1405/09/22). Same method as `ref-item7`; `boot.cjs` serves **this clone** (not the main clone) and adds `clock`.
- 26 PNG + 26 computed-style dumps: `profile-{empty,filled,avatar,avatar-bottom,error,error-focused,focus,copied,legacy,long,stone,nulls,home}-{dark,light}.png/.txt` (dumps end with the toast dump where relevant and `localStorage hesabno:user_profile` after the steps).
- `profile-reference.json` — open-state per scenario (header, card name, emoji, gradient class, code text, membership date, field values, More card text/gradient, stored-after-open) → draft for `app/src/test/resources/profile/profile-reference.json`.
- `behavior.json` — save/validation/back/copy probes (B1–B10 evidence).
- Scripts: `seed8.cjs` (7 synthetic profiles), `capture.cjs`, `extract.cjs`, `behavior.cjs`, `boot.cjs`, `dumpel.cjs`. Run: `node capture.cjs [job]`, `node extract.cjs`, `node behavior.cjs` (Playwright in `/tmp/pwn`, `npx playwright install-deps chromium`).

## 4. Slices

### 8-1 domain + read-only repository + JVM tests
- `domain/model/`: `ProfilePageSource` (profile + theme + today), `ProfileAvatarColor` (id, name, gradient start/end ids), `ProfileEmojiGroup`, `ProfileForm` (first, last, mobile, email, emoji, colorId), `ProfilePageView` (header title, card name, code text, membership date, form, prefilled-from-fullName flag), `ProfileFieldError`, `ProfileSavePlan` (normalized values + changed keys or errors; **not wired**).
- `domain/repository/ProfilePageRepository` (KDoc; only `profile()` and `storedValue(key)`/`theme()` — no write method).
- `domain/usecase/profile/`: `ProfilePageRules` (port of `Gq` derivation + B1/B2/B8/B10, `webView*` helpers for the original), `ProfileAvatarColors` (the 9 `mb` entries, Hq groups), `ProfileSaveRules` (validation = `Gq` `P` + B3–B6, Q5-dependent mobile/email rules; pure), `GetProfilePageUseCase(repo, today)`.
- `data/repository/ProfilePageRepositoryImpl` (`UserProfileDao.get`, `StoredValueDao.get`, `Dispatchers.IO`); `AppContainer.getProfilePage`. Change `MorePageRules` avatar colour to the shared table (B10).
- Tests: `test/java/com/maymoney/app/profile/ProfilePageRulesTest` (every scenario of `profile-reference.json`; WebView = `webView*`, Native fixes `fix1…`), `ProfileSaveRulesTest` (behavior.json cases: unchanged, two-word, legacy, spaces, only-spaces, invalid mobile/email; asserts no `__invalidFirstName`, unknown keys preserved through `UserProfileJsonMapper`), `ProfileTestData`; `MorePageRulesTest` updated for B10 with the WebView 6-colour behaviour kept as a documented assertion. Fake DAO counts reads; asserts zero writes and that `hesabno:currency` is never read. Resource: `test/resources/profile/profile-reference.json` (+ optionally `profile-behavior.json`).

### 8-2 Compose screen (dark + light) + preview wiring
- `ui/feature/profile/`: `ProfileScreen` (header, card 1, picker, card 2, fixed save button with `imePadding`), `ProfileAvatarPicker`, `ProfileField` (input with right icon, 12sp, LTR variant), `ProfilePalette` (`Dark`/`Light` from the dumps; the 9 gradients from `mb` oklch→sRGB), `ProfileUiState`, `ProfileUnwiredAction` (Save, Copy if Q4 = no), `ProfileViewModel` (in-memory form/picker, `today: () -> JalaliDate` from `PersianToday`). Text via `WebText.Motion` + `webLineBox` (`FT` of items 6/7); every `font-mono` = Vazirmatn + `fontFeatureSettings = "tnum"` (code, date, mobile, email). Lucide icons to add (paths from the DOM `svg` of the references): `Copy`, `Mail`, `User`, `Save` (`Check`, `Phone`, `PenLine`, `ChevronLeft` already exist in `LucideIcon.kt`).
- Preview: `SCREEN_PROFILE` with return target (`profileReturn` = `SCREEN_MORE` / `SCREEN_HOME`); More card `onProfile` → profile; Home header avatar → new `HomeAction.Profile` → profile; Back/«‹» → opener. No bottom nav. `MainActivity`/manifest untouched.
- Tests: `ProfileViewModelTest` (states, in-memory edit, picker, validation display, zero writes, theme), `ProfileScreenScreenshotTest` — 26 images named like the references (+ `bounds.txt`), pixel colours, events (back, unwired save/copy), a line-box test for one input row.
- Visual comparison against `work/ref-item8` after CI (`native-screenshots` artifact), as in items 6/7.

## 5. Owner questions (with recommendations)
1. **Profile → base settings entry:** WebView has none (`onOpenSecurity` unused). Recommend: add nothing (rule 1), correct GUIDE §7 item 5 and record in the audit.
2. **Legacy fullName-only prefill (B1):** recommend first word / rest, only when both parts are empty.
3. **Phase A interactivity:** recommend fields, emoji and colour editable in memory with live header (like WebView before save) and the first-name error shown on «ذخیره و تأیید»; a valid save stays unwired (no toast, no write). Alternative: everything frozen.
4. **Copy code in phase A:** not a data write. Recommend wiring it (ClipboardManager, toast only on success, B9). Alternative: visual-only.
5. **Mobile/email validation (B5):** recommend 217's mobile rule and a light email check, error shown like the first-name ring + toast «شماره موبایل معتبر نیست» / «ایمیل معتبر نیست»; store mobile as typed (no digit conversion) to keep the More subtitle unchanged. Alternative: keep WebView (no validation).
6. **`userCode`:** every install has «HN-84920». Recommend show stored value, null/blank → «HN-84920» (WebView default); generating a real code is a phase C/D product decision.
7. **Membership date with no profile/placeholder (B7/B8):** recommend phase A shows today in memory; in phase C the first Native save (or the final migration) writes it once.
8. **Native Home header avatar** is still a static 👤 emerald, while WebView `i9` shows the profile emoji and colour (9-colour `Jj`). Recommend fixing it in 8-2 (read-only) together with B10.
9. **Light-theme `stone` avatar = white tile:** recommend reproducing it (visual parity) and listing it as a known WebView look; fix only if the owner wants.
10. **B11 (light invalid+focused):** recommend the Native fix (rose ring always), tiny visual difference.

## 6. Discrepancies noted
- GUIDE §7 item 5 and audit §5-1 say the profile reaches base settings via `onOpenSecurity`; the prop is never rendered (Q1).
- Native `MorePageRules.AVATAR_COLORS` intentionally copied the 6-colour WebView table (5g); B10 proposes changing it — touches an earlier item's code and test.
- Emoji now render in the reference (Noto Color Emoji installed by `install-deps`); 5g references had no emoji glyphs.

## Owner decisions (2026-12-14 10:42)
All 10 recommendations above ACCEPTED as written (1 no base-settings entry, GUIDE corrected; 2 fullName split only when both empty; 3 in-memory editing, save unwired; 4 copy wired, toast only on success; 5 first-run mobile rule + light email check; 6 keep HN-84920 default; 7 join date in memory now, written once in phase C/migration; 8 Native Home avatar reads profile; 9 light stone avatar as WebView; 10 rose ring always when invalid).
