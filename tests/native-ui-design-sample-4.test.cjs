'use strict';
// نمونهٔ طراحی ۴ (UI-M4، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۵:۵۶) + B192 (N17 چیپ پروژه/عضو در ردیف تراکنش)، B193 (N16 نوار زبانه در ترازنامه)،
// B194 (N14 «۳۳» چسبیده): فهرست تراکنش‌ها با سربرگ روز چسبان و خط برچسب‌های پیمایشی، باز/بسته شدن نرم کارت، خط برچسب صورتحساب،
// ریز سرفصل و جزئیات اعضا/پروژه‌ها به قالب صورتحساب، ویجت آخرین تراکنش‌ها، ارقام متناسب در ترازنامه، فاصلهٔ رقم‌ها در خود قلم.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const ui = 'app/src/main/java/com/maymoney/app/ui';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('UI-M4: transactions list — sticky day headers, soft cards, tags on their own scrolling line, smooth expand', () => {
  const screen = code(`${ui}/feature/transactions/TransactionsScreen.kt`);
  assert.match(screen, /is TransactionListRowUi\.Day -> stickyHeader\(key = peeked\.key, contentType = "tx-day"\)/);
  assert.match(screen, /rows\.peek\(index\)/);
  assert.match(screen, /contentPadding = PaddingValues\(start = 15\.dp, end = 15\.dp, top = 0\.dp, bottom = 105\.dp\)/);
  assert.match(screen, /\.homeCard\(shape\)/);
  assert.match(screen, /LocalAmountStyling provides true/);
  assert.match(screen, /if \(row\.hasTags\) \{[\s\S]*?RowTagsLine\(transactionTags\(row, actions\)\)/);
  // عنوان همان عنوان WebView (توضیحات یا سرفصل) و بی خط خاکستری طرف حساب.
  assert.match(screen, /Text\(\s*row\.title,\s*maxLines = 2,/);
  assert.doesNotMatch(screen, /row\.head\b|counterparty/);
  // باز/بسته شدن: فقط جزئیات با AnimatedVisibility و فنر مرکزی؛ بی animateItem (عکس‌های Robolectric را می‌شکست).
  assert.match(screen, /AnimatedVisibility\(visible = expanded && shownCard != null, enter = Motion\.cardExpand\(\), exit = Motion\.cardCollapse\(\)\)/);
  assert.match(screen, /if \(card != null\) shownCard = card/);
  assert.doesNotMatch(screen, /animateItem/);
  // لمس «عطف به»/«اصلاح در» همان کار قبلی.
  assert.match(screen, /RowTag\(RowTagKind\.Reversal, it, onClick = \{ actions\.onChip\(row\.position, true\) \}\)/);
  assert.match(screen, /RowTag\(RowTagKind\.Corrected, "اصلاح در # \$it ↗", onClick = \{ actions\.onChip\(row\.position, false\) \}\)/);
  const tags = code(`${ui}/feature/home/RowTags.kt`);
  assert.match(tags, /fillMaxWidth\(\)\.horizontalScroll\(rememberScrollState\(\)\)\.testTag\(ROW_TAGS_TAG\)/);
  assert.doesNotMatch(tags, /FlowRow|softWrap = true/);
  const motion = code(`${ui}/motion/Motion.kt`);
  assert.match(motion, /fun cardExpand\(\): EnterTransition = expandVertically\(animationSpec = listSize, expandFrom = Alignment\.Top\) \+ fadeIn\(tween\(CARD_FADE_MS\)\)/);
  assert.match(motion, /fun cardCollapse\(\): ExitTransition = shrinkVertically\(animationSpec = listSize, shrinkTowards = Alignment\.Top\) \+ fadeOut\(tween\(CARD_FADE_MS\)\)/);
});

test('B192 (N17): project and family-member chips on the collapsed transaction row, from the explicit document fields', () => {
  const web = read('webview-reference/assets/src/scripts/067-inline.js');
  assert.match(web, /A\.project&&e\.jsxs\("span",\{className:"hesabno-tx-project-chip/);
  assert.match(web, /A\.familyMember&&e\.jsxs\("span",\{className:"hesabno-tx-family-chip/);
  const useCase = code('app/src/main/java/com/maymoney/app/domain/usecase/transactions/GetTransactionListUseCase.kt');
  assert.match(useCase, /project = t\.project\?\.trim\(\)\?\.takeIf \{ it\.isNotEmpty\(\) \}/);
  assert.match(useCase, /familyMember = t\.familyMember\?\.trim\(\)\?\.takeIf \{ it\.isNotEmpty\(\) \}/);
  const fmt = code(`${ui}/feature/transactions/TransactionsFormatter.kt`);
  assert.match(fmt, /project = item\.project,\s*family = item\.familyMember,/);
  const screen = code(`${ui}/feature/transactions/TransactionsScreen.kt`);
  assert.match(screen, /row\.project\?\.let \{ add\(RowTag\(RowTagKind\.Project, it, "پروژه: \$it"\)\) \}/);
  assert.match(screen, /row\.family\?\.let \{ add\(RowTag\(RowTagKind\.Family, it, "عضو خانواده: \$it"\)\) \}/);
});

test('N18: statement rows — notes line 2, chips on their own horizontally scrolling line 3', () => {
  const list = code(`${ui}/feature/reports/StatementDayList.kt`);
  assert.match(list, /if \(r\.chips\.isNotEmpty\(\)\) \{\s*Spacer\(Modifier\.height\(3\.dp\)\)\s*RowTagsLine\(r\.chips\.map\(::statementTag\)\)/);
  assert.doesNotMatch(list, /fun MiniChip/);
  assert.match(list, /"project" -> RowTag\(RowTagKind\.Project, c\.text\.removePrefix\("پروژه:"\)\.trim\(\), c\.text\)/);
});

test('UI-M4: drill-down and family/project details use the statement template (sticky day headers)', () => {
  const drill = code(`${ui}/feature/reports/ReportDrillDownScreen.kt`);
  assert.match(drill, /LazyColumn\(/);
  assert.match(drill, /statementDays\(days, chart\.themeRaw, palette\.Page, 15\.dp, onDocument, keyPrefix = "drill", notesToggle = false\)/);
  assert.doesNotMatch(drill, /verticalScroll|fun DocumentRow/);
  assert.match(drill, /invalidAmount = r\.invalidAmount/);
  const family = code(`${ui}/feature/reports/FamilyProjectScreen.kt`);
  assert.match(family, /LazyColumn\(/);
  assert.match(family, /statementDays\(familyDays\(detail\), state\.themeRaw, main, 14\.dp, onRow = null, keyPrefix = "family"\)/);
  assert.doesNotMatch(family, /fun DetailRow/);
});

test('UI-M4: Home recent-transactions widget in the card/row style', () => {
  const recent = code(`${ui}/feature/home/HomeRecentWidget.kt`);
  assert.match(recent, /RecentIconBox\(row\.icon, kindColor\(row\.kind\)\)/);
  assert.match(recent, /background\(tint\.copy\(alpha = HomeColors\.IconChipAlpha\)\)/);
  assert.doesNotMatch(recent, /homeInset|RecentLogoBorder/);
  const palette = code(`${ui}/feature/home/HomePalette.kt`);
  assert.match(palette, /val RecentDivider = pick\(0x14FFFFFF, 0x140F2A3A\)/);
});

test('B193 (N16): trial balance hides the tab bar; full-page reports colour the navigation bar like their page', () => {
  const trial = code(`${ui}/feature/reports/TrialBalanceScreen.kt`);
  assert.doesNotMatch(trial, /HomeBottomNav/);
  assert.match(trial, /object TrialBalanceScreenColors/);
  const host = code('app/src/debug/java/com/maymoney/app/nativepreview/SystemBarsHost.kt');
  assert.match(host, /val ids: Set<String> = setOf\("trialBalance", "balances", "family"\)/);
  for (const f of ['BalancesScreen.kt', 'FamilyProjectScreen.kt', 'TrialBalanceScreen.kt']) {
    assert.doesNotMatch(code(`${ui}/feature/reports/${f}`), /HomeBottomNav\(/, f);
  }
});

test('UI-M4 dark pass: card surface, stroke and soft shadow tuned for dark; every new colour has a dark value', () => {
  const palette = code(`${ui}/feature/home/HomePalette.kt`);
  assert.match(palette, /val CardSurface = pick\(0xFF19202A, 0xFFFFFFFF\)/);
  assert.match(palette, /val CardStroke: Color\? = if \(isLight\) null else Color\(0x17FFFFFF\)/);
  assert.match(palette, /val CardElevationDp: Float = if \(isLight\) 5f else 2f/);
  assert.match(palette, /val RecentMuted = pick\(0xFF8A97A8, 0xFF6B7886\)/);
});

// قلم: جدول‌های cmap (قالب ۴)، hmtx، loca و glyf را مستقیم می‌خواند.
function ttf(file) {
  const b = fs.readFileSync(path.join(root, file));
  const tables = {};
  const n = b.readUInt16BE(4);
  for (let i = 0; i < n; i += 1) {
    const r = 12 + 16 * i;
    tables[b.toString('latin1', r, r + 4)] = b.readUInt32BE(r + 8);
  }
  const metrics = b.readUInt16BE(tables.hhea + 34);
  const longLoca = b.readInt16BE(tables.head + 50) === 1;
  const glyph = (code) => {
    const cmap = tables.cmap;
    const count = b.readUInt16BE(cmap + 2);
    let sub = -1;
    for (let i = 0; i < count; i += 1) {
      const rec = cmap + 4 + 8 * i;
      if ((b.readUInt16BE(rec) === 3 && b.readUInt16BE(rec + 2) === 1) || b.readUInt16BE(rec) === 0) { sub = cmap + b.readUInt32BE(rec + 4); break; }
    }
    const segX2 = b.readUInt16BE(sub + 6);
    const ends = sub + 14; const starts = ends + segX2 + 2; const deltas = starts + segX2; const ranges = deltas + segX2;
    for (let i = 0; i < segX2 / 2; i += 1) {
      if (code > b.readUInt16BE(ends + 2 * i)) continue;
      const start = b.readUInt16BE(starts + 2 * i);
      if (code < start) return 0;
      const delta = b.readInt16BE(deltas + 2 * i);
      const ro = b.readUInt16BE(ranges + 2 * i);
      if (ro === 0) return (code + delta) & 0xffff;
      const g = b.readUInt16BE(ranges + 2 * i + ro + 2 * (code - start));
      return g === 0 ? 0 : (g + delta) & 0xffff;
    }
    return 0;
  };
  const advance = (g) => b.readUInt16BE(tables.hmtx + 4 * Math.min(g, metrics - 1));
  const bounds = (g) => {
    const off = longLoca ? b.readUInt32BE(tables.loca + 4 * g) : b.readUInt16BE(tables.loca + 2 * g) * 2;
    const at = tables.glyf + off;
    return [b.readInt16BE(at + 2), b.readInt16BE(at + 6)];
  };
  const upm = b.readUInt16BE(tables.head + 18);
  const gap = (a, c) => {
    const ga = glyph(a.codePointAt(0)); const gc = glyph(c.codePointAt(0));
    return ((advance(ga) - bounds(ga)[1]) + bounds(gc)[0]) / upm;
  };
  return { glyph, advance, gap, text: b.toString('latin1') };
}

test('B194 (N14): Persian digits carry extra side bearing in the app font so «۳۳»/«۲۳۳» never touch', () => {
  const tool = read('tools/font/space-persian-digits.py');
  assert.match(tool, /DELTA = 31/);
  assert.match(read(`${ui}/components/WebText.kt`), /const val DIGIT_SIDE_BEARING_UNITS: Int = 31/);
  for (const w of ['regular', 'medium', 'bold']) {
    const f = ttf(`app/src/main/res/font/vazirmatn_${w}.ttf`);
    for (const [a, c] of [['۳', '۳'], ['۲', '۳'], ['۳', '۲'], ['۲', '۲']]) {
      assert.ok(f.gap(a, c) >= 0.095, `${w} ${a}${c} gap ${f.gap(a, c)}`);
    }
  }
  const bold = ttf('app/src/main/res/font/vazirmatn_bold.ttf');
  assert.equal(bold.advance(bold.glyph('۳'.codePointAt(0))), 1390 + 62);
  assert.equal(bold.advance(bold.glyph('ب'.codePointAt(0))), 1832);
  assert.equal(bold.advance(bold.glyph('3'.codePointAt(0))), 1175);
});

test('UI-M4: no currency key, no data-layer access from the redesigned screens', () => {
  for (const f of [
    `${ui}/feature/transactions/TransactionsScreen.kt`, `${ui}/feature/home/RowTags.kt`, `${ui}/feature/reports/StatementDayList.kt`,
    `${ui}/feature/reports/ReportDrillDownScreen.kt`, `${ui}/feature/reports/FamilyProjectScreen.kt`, `${ui}/feature/home/HomeRecentWidget.kt`,
  ]) {
    assert.doesNotMatch(read(f), /hesabno:currency|kv_store|com\.maymoney\.app\.data\./, f);
  }
});
