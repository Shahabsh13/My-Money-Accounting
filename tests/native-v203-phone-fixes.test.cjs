'use strict';
// نسخهٔ ۲.۰.۳ — درخواست‌های مالک (۲۰۲۷-۰۱-۰۲، «بساز»؛ نمونهٔ طراحی را مالک لازم ندانست): B235 جست‌وجوی «سرفصل حساب‌ها» سرگروه
// زیرمجموعهٔ منطبق را خودکار باز و منطبق را برجسته می‌کند (پاک کردن جست‌وجو باز بودن پیشین را برمی‌گرداند)؛ N33 نوار تک‌ردیفی
// تراشه‌های باریک سنجاق‌شده‌ها (۳۶dp، نام ≤ ۱۲ نویسه با «…»، بی «×»، لمس طولانی ⇒ «برداشتن سنجاق»، محوشدن لبه، پنهان هنگام جست‌وجو،
// «N / ۱۵»)؛ B236 چرخ‌دندهٔ هم‌سبک «…» به‌جای قرص «تنظیم میانبرها ›» و نشان تعداد ویجت خانه؛ B237 «مدیریت میانبرها» بی ↑↓ و کلید،
// جابه‌جایی با لمس طولانی و کشیدن ⠿ مثل «تنظیمات صفحه اول»، `enabled` نادیده (قالب پشتیبان دست‌نخورده)؛ B238 صفحه‌کلید/فیلد مبلغ
// بی نوار تیرهٔ درونی، مبلغ کامل با قلم کوچک‌شونده، چپ‌چین، «×» سمت راست. منطق حسابداری، Room، قالب پشتیبان و `hesabno:currency`
// دست نمی‌خورند.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const read = (p) => fs.readFileSync(path.join(root, p), 'utf8');
const exists = (p) => fs.existsSync(path.join(root, p));
const app = 'app/src/main/java/com/maymoney/app';
const feature = `${app}/ui/feature`;
const host = 'app/src/debug/java/com/maymoney/app/nativepreview';
const unit = 'app/src/test/java/com/maymoney/app';
const code = (p) => read(p).split('\n').filter((l) => !/^\s*(\*|\/\/|\/\*)/.test(l)).join('\n');

test('B235: searching «سرفصل حساب‌ها» auto-expands parents of matching sub-accounts and highlights matches', () => {
  const rules = code(`${app}/domain/usecase/accounts/AccountsPageRules.kt`);
  assert.match(rules, /autoExpand: Boolean = false,\s*searchToggles: Set<LegacyId> = emptySet\(\),/);
  assert.match(rules, /val auto = matchingChildren\.isNotEmpty\(\)/);
  assert.match(rules, /val open = \(manual \|\| auto\) != toggled/);
  const vm = code(`${feature}/accounts/AccountsViewModel.kt`);
  assert.match(vm, /AccountsPageRules\.view\(items, group, query, expanded, autoExpand = true, searchToggles = searchToggles\)/);
  // لمس در حال جست‌وجو باز بودن دستی را عوض نمی‌کند ⇒ پاک کردن جست‌وجو آن را برمی‌گرداند.
  assert.match(vm, /if \(query\.trim\(\)\.isNotEmpty\(\)\) \{\s*if \(id != null\) searchToggles =/);
  assert.match(vm, /if \(text\.trim\(\)\.isEmpty\(\)\) searchToggles = emptySet\(\)/);
  const screen = code(`${feature}/accounts/AccountsScreen.kt`);
  assert.match(screen, /\.matchHighlight\(item\.matched, 11\.25\.dp\)/);
  assert.match(screen, /\.matchHighlight\(item\.matched, 15\.dp\)/);
  for (const t of ['accounts/AccountsSearchExpandRulesTest.kt', 'ui/feature/accounts/AccountsSearchPinsViewModelTest.kt', 'ui/feature/accounts/AccountsV203ScreenshotTest.kt']) {
    assert.ok(exists(`${unit}/${t}`), t);
  }
  // آزمون مرجع WebView (بی autoExpand) دست‌نخورده می‌ماند.
  assert.match(read(`${unit}/accounts/AccountsPageRulesTest.kt`), /fun searchMatchesTheWebView\(\)/);
});

test('N33: pinned strip is one scrollable row of slim 36dp chips, no ×, long-press «برداشتن سنجاق», hidden while searching', () => {
  const screen = code(`${feature}/accounts/AccountsScreen.kt`);
  assert.match(screen, /if \(state\.pinned\.isNotEmpty\(\) && state\.query\.isEmpty\(\)\) item\(key = "pinned"\)/);
  const pinned = screen.slice(screen.indexOf('private fun PinnedSection('), screen.indexOf('private fun UnpinMenu('));
  assert.match(pinned, /\.height\(36\.dp\)/);
  assert.match(pinned, /\.combinedClickable\(onClick = \{\}, onLongClick = \{ menuKey = item\.key \}\)/);
  assert.match(pinned, /BlendMode\.DstIn/);
  assert.match(pinned, /state\.pinnedCountText/);
  assert.match(pinned, /item\.chipName/);
  assert.doesNotMatch(pinned, /Lucide\.PinOff/, 'no unpin × inside the chip');
  assert.match(screen, /MenuItem\(Lucide\.PinOff, "برداشتن سنجاق"/);
  const fmt = code(`${feature}/accounts/AccountsFormatter.kt`);
  assert.match(fmt, /const val CHIP_NAME_MAX = 12/);
  assert.match(fmt, /n\.take\(CHIP_NAME_MAX\)\.trimEnd\(\) \+ "…"/);
});

test('B236: shortcuts widget header has a gear beside «…» instead of the «تنظیم میانبرها ›» pill and count badge', () => {
  const w = code(`${feature}/home/HomeQuickListWidgets.kt`);
  const shortcuts = w.slice(w.indexOf('internal fun ShortcutsWidget('), w.indexOf('private fun ShortcutTile('));
  assert.doesNotMatch(shortcuts, /WidgetHeaderAction\("تنظیم میانبرها"/);
  assert.doesNotMatch(shortcuts, /badge = /);
  assert.match(shortcuts, /onSettings = \{ onAction\(HomeAction\.ShortcutSettings\) \}/);
  const menu = code(`${feature}/home/WidgetMenu.kt`);
  assert.match(menu, /internal val WIDGET_MENU_BUTTON_SIZE = 29\.25\.dp/);
  const gear = menu.slice(menu.indexOf('internal fun WidgetSettingsButton('));
  assert.match(gear, /\.size\(WIDGET_MENU_BUTTON_SIZE\)/);
  assert.match(gear, /RoundedCornerShape\(11\.25\.dp\)/);
  assert.match(gear, /\.background\(HomeColors\.WidgetMenuButton\)/);
  assert.match(gear, /LucideIcon\(Lucide\.Settings/);
  const card = code(`${feature}/home/HomeCardWidgets.kt`);
  assert.match(card, /WidgetSettingsButton\(onSettings, Modifier\.align\(Alignment\.TopEnd\)\.padding\(top = 10\.375\.dp, end = 10\.375\.dp \+ WIDGET_MENU_BUTTON_SIZE \+ 6\.dp\)\)/);
  assert.ok(exists(`${unit}/ui/feature/home/HomeShortcutsGearScreenshotTest.kt`));
});

test('B237: «مدیریت میانبرها» has no arrows or toggle; long-press drag on ⠿ reorders like the Home widgets dialog', () => {
  const s = code(`${feature}/recurring/RecurringScreen.kt`);
  const row = s.slice(s.indexOf('private fun ShortcutRowView('));
  assert.doesNotMatch(row, /MOVE_UP|MOVE_DOWN|TOGGLE_SHORTCUT|Lucide\.ArrowUp|Lucide\.ArrowDown|ToggleOn|ToggleOff/);
  assert.match(row, /detectDragGesturesAfterLongPress\(/);
  assert.match(row, /Lucide\.GripVertical/);
  assert.match(row, /Modifier\.alpha\(0\.4f\)\.scale\(0\.98f\)/);
  assert.match(row, /HomeWidgetsPalette\.forTheme\(themeRaw\)/);
  assert.match(row, /dragColors\.DragBorder/);
  assert.match(row, /dragColors\.TargetBorder/);
  assert.doesNotMatch(row, /row\.enabled/);
  const use = code(`${app}/domain/usecase/recurring/EditShortcutsUseCase.kt`);
  assert.match(use, /suspend fun moveTo\(from: Int, to: Int\): Boolean/);
  assert.match(code(`${feature}/recurring/RecurringViewModel.kt`), /fun moveShortcutTo\(from: Int, to: Int\)/);
  assert.match(code(`${host}/NativeMigrationPreviewActivity.kt`), /onMoveShortcut = vm::moveShortcutTo,/);
  // toggle removed ⇒ every shortcut shows on Home; the stored `enabled` field is kept (backup format unchanged).
  const home = code(`${app}/domain/usecase/home/GetHomeQuickListsUseCase.kt`);
  assert.match(home, /shortcuts = shortcuts\.getAll\(\),/);
  assert.match(code(`${app}/data/mapper/ShortcutJsonMapper.kt`), /\.bool\("enabled", item\.enabled\)/);
  for (const t of ['ui/feature/recurring/ShortcutsDragScreenshotTest.kt', 'ui/feature/recurring/ShortcutMoveToViewModelTest.kt']) assert.ok(exists(`${unit}/${t}`), t);
});

test('B238: amount keypad and form amount field — no inner dark strip, whole number with shrinking font, left-aligned, × on the right', () => {
  const k = code(`${feature}/addtransaction/AmountKeypadPanel.kt`);
  const top = k.slice(k.indexOf('Row(Modifier.fillMaxWidth().height(52.dp)'));
  assert.ok(top.indexOf('Key(palette.closeBg') < top.indexOf('Display(state, palette)'), '× is the first child of the RTL row (right side)');
  const display = k.slice(k.indexOf('private fun RowScope.Display('), k.indexOf('private fun KeyRow('));
  assert.doesNotMatch(display, /palette\.valueBg/);
  assert.doesNotMatch(display, /Ellipsis/);
  assert.match(display, /FitText\(/);
  const fit = code(`${app}/ui/components/FitText.kt`);
  assert.match(fit, /contentAlignment = AbsoluteAlignment\.CenterLeft/);
  assert.match(fit, /overflow = TextOverflow\.Visible/);
  const form = code(`${feature}/addtransaction/AddTransactionScreen.kt`);
  const input = form.slice(form.indexOf('private fun AmountInput('), form.indexOf('private fun AmountPanel('));
  assert.doesNotMatch(input, /InputBg/);
  assert.doesNotMatch(input, /TextAlign\.Center/);
  assert.match(input, /contentAlignment = AbsoluteAlignment\.CenterLeft/);
  assert.match(input, /FitText\(/);
  for (const t of ['ui/components/FitTextRulesTest.kt', 'ui/feature/addtransaction/AmountFitScreenshotTest.kt']) assert.ok(exists(`${unit}/${t}`), t);
});

test('v2.0.3: Rial only — no new code touches hesabno:currency', () => {
  for (const f of [
    `${app}/domain/usecase/accounts/AccountsPageRules.kt`,
    `${feature}/accounts/AccountsScreen.kt`,
    `${feature}/accounts/AccountsFormatter.kt`,
    `${feature}/accounts/AccountsViewModel.kt`,
    `${feature}/home/WidgetMenu.kt`,
    `${feature}/recurring/RecurringScreen.kt`,
    `${feature}/recurring/ShortcutDragState.kt`,
    `${app}/domain/usecase/recurring/EditShortcutsUseCase.kt`,
    `${app}/ui/components/FitText.kt`,
    `${app}/ui/components/FitTextRules.kt`,
    `${feature}/addtransaction/AmountKeypadPanel.kt`,
  ]) assert.doesNotMatch(read(f), /hesabno:currency/, f);
});

test('v2.0.3: version 2.0.3 / 18', () => {
  const v = read('version.properties');
  assert.match(v, /^versionCode=18$/m);
  assert.match(v, /^versionName=2\.0\.3$/m);
});
