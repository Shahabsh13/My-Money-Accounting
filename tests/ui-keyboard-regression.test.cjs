const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { installSharedDomObserver } = require('./helpers/production-slices.cjs');
const { JSDOM } = require('jsdom');

const root = path.resolve(__dirname, '..');
const keypadSource = fs.readFileSync(path.join(root, 'webview-reference/assets/src/scripts/214-hesabno-numeric-keyboard.js'), 'utf8');
const geometrySource = fs.readFileSync(path.join(root, 'webview-reference/assets/src/scripts/220-hesabno-stable-tab-geometry.js'), 'utf8');
const keypadAppearance = fs.readFileSync(path.join(root, 'webview-reference/assets/src/styles/235-hesabno-text-root-and-display-stability.css'), 'utf8');

async function settleAndClose(dom) { await Promise.resolve(); await Promise.resolve(); await Promise.resolve(); }

function mount(options = {}) {
  const dom = new JSDOM(`<!doctype html><html><body><div id="root"><div><main><div id="dashboard" style="padding-top: 12px"></div><div class="grow flex flex-col" id="page-content" style="padding-top: 84px" data-hesabno-header-pad="84"><label for="amount">مبلغ تراکنش</label><input id="amount" placeholder="مبلغ" value="" /><input id="ordinary" placeholder="نام شخص" /></div></main></div></div></body></html>`, { url: 'https://app.test/', runScripts: 'outside-only', pretendToBeVisual: true });
  if (!options.legacyTouch) dom.window.PointerEvent = dom.window.MouseEvent; // jsdom lacks PointerEvent by default; emulate modern Android WebView support.
  dom.window.requestAnimationFrame = callback => { callback(); return 1; };
  dom.window.setTimeout = callback => { callback(); return 1; };
  installSharedDomObserver(dom.window);
  dom.window.eval(keypadSource);
  dom.window.eval(geometrySource);
  dom.window.document.dispatchEvent(new dom.window.Event("DOMContentLoaded", { bubbles: true }));
  return dom;
}

test('amount pointerdown is canceled before native focus while the custom keypad opens', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  const event = new window.Event('pointerdown', { bubbles: true, cancelable: true });
  input.dispatchEvent(event);
  assert.equal(event.defaultPrevented, true);
  assert.equal(window.document.getElementById('hesabno-amount-keyboard').hidden, false);
  assert.notEqual(window.document.activeElement, input);
  assert.equal(input.readOnly, true);
  assert.equal(input.getAttribute('inputmode'), 'none');
  await settleAndClose(dom);
});


test('legacy WebView touchstart fallback suppresses native focus and opens the custom keypad', async () => {
  const dom = mount({ legacyTouch: true }); const { window } = dom; const input = window.document.getElementById('amount');
  const event = new window.Event('touchstart', { bubbles: true, cancelable: true }); input.dispatchEvent(event);
  assert.equal(event.defaultPrevented, true);
  assert.equal(window.document.getElementById('hesabno-amount-keyboard').hidden, false);
  assert.equal(input.readOnly, true);
  await settleAndClose(dom);
});

test('keypad keeps digits in its own display and writes the field only on confirm', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const display = panel.querySelector('[data-hkap-value]');
  const inputEvents = [];
  input.addEventListener('input', () => inputEvents.push(input.value));

  panel.querySelector('[data-value="7"]').click();
  panel.querySelector('[data-value="00"]').click();
  assert.equal(display.value, '۷۰۰', 'رقم‌ها فقط در نمایشگر کیبورد دیده می‌شوند');
  assert.equal(input.value, '', 'تا تأیید نشدن، فیلد نباید تغییر کند');
  assert.deepEqual(inputEvents, [], 'پیش از تأیید هیچ رویداد input منتشر نمی‌شود');

  let changes = 0; input.addEventListener('change', () => changes++);
  panel.querySelector('[data-hkap-action="confirm"]').click();
  assert.equal(input.value, '700', 'تأیید مقدار پیش‌نویس را می‌نویسد');
  assert.deepEqual(inputEvents, ['700'], 'دقیقاً یک رویداد input روی تأیید');
  assert.equal(changes, 1);
  assert.equal(panel.hidden, true);
  await settleAndClose(dom);
});

test('a pointer press registers the digit immediately, without waiting for click', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const button = panel.querySelector('[data-value="3"]');
  const press = new window.MouseEvent('pointerdown', { bubbles: true, cancelable: true, detail: 1 });
  button.dispatchEvent(press);
  assert.equal(press.defaultPrevented, true, 'فشردن باید پیش‌فرض را لغو کند');
  assert.equal(panel.querySelector('[data-hkap-value]').value, '۳');
  assert.equal(input.value, '', 'هنوز تأیید نشده');
  await settleAndClose(dom);
});

test('the synthetic click after a press does not apply the digit twice', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const button = panel.querySelector('[data-value="8"]');
  button.dispatchEvent(new window.MouseEvent('pointerdown', { bubbles: true, cancelable: true, detail: 1 }));
  button.dispatchEvent(new window.MouseEvent('click', { bubbles: true, cancelable: true, detail: 1 }));
  assert.equal(panel.querySelector('[data-hkap-value]').value, '۸', 'یک ضربه = یک رقم');
  await settleAndClose(dom);
});

test('legacy touch WebView registers digits on touchstart because click is suppressed', async () => {
  const dom = mount({ legacyTouch: true }); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('touchstart', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const button = panel.querySelector('[data-value="5"]');
  const touch = new window.Event('touchstart', { bubbles: true, cancelable: true });
  button.dispatchEvent(touch);
  assert.equal(touch.defaultPrevented, true);
  assert.equal(panel.querySelector('[data-hkap-value]').value, '۵',
    'در WebViewهای قدیمی که click پس از preventDefault نمی‌آید، touchstart باید رقم را ثبت کند');
  assert.equal(input.value, '');
  /* شبیه‌سازی سوپرشن click: هیچ رویداد کلیکی نمی‌آید؛ تأیید باید با فشردن انجام شود */
  const confirm = panel.querySelector('[data-hkap-action="confirm"]');
  confirm.dispatchEvent(new window.Event('touchstart', { bubbles: true, cancelable: true }));
  assert.equal(input.value, '5', 'تأیید لمسی باید مقدار پیش‌نویس را بنویسد');
  await settleAndClose(dom);
});

test('draft starts from the current field value and supports backspace', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.value = '1200';
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const display = panel.querySelector('[data-hkap-value]');
  assert.equal(display.value, '۱٬۲۰۰', 'نمایشگر از مقدار فعلی فیلد شروع می‌کند');
  panel.querySelector('[data-hkap-action="backspace"]').click();
  assert.equal(display.value, '۱۲۰');
  assert.equal(input.value, '1200');
  panel.querySelector('[data-hkap-action="confirm"]').click();
  assert.equal(input.value, '120');
  await settleAndClose(dom);
});

test('closing the keypad without confirm discards the draft', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.value = '5000';
  const events = [];
  input.addEventListener('input', () => events.push('input'));
  input.addEventListener('change', () => events.push('change'));
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  panel.querySelector('[data-value="7"]').click();
  panel.querySelector('[data-value="000"]').click();
  assert.equal(panel.querySelector('[data-hkap-value]').value, '۵۰٬۰۰۷٬۰۰۰',
    'پیش‌نویس از مقدار فعلی فیلد ادامه می‌یابد');
  panel.querySelector('[data-hkap-action="close"]').click();
  assert.equal(panel.hidden, true);
  assert.equal(input.value, '5000', 'بستن بدون تأیید مقدار قبلی را حفظ می‌کند');
  assert.deepEqual(events, [], 'بستن هیچ رویدادی منتشر نمی‌کند');
  await settleAndClose(dom);
});

test('opening the keypad uses a lightweight dim backdrop and hides it on close', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const backdrop = window.document.getElementById('hesabno-amount-keyboard-backdrop');
  assert.ok(backdrop, 'پرده باید ساخته شود');
  assert.equal(backdrop.hidden, false, 'وقتی کیبورد باز است پرده دیده می‌شود');
  assert.ok(Number(backdrop.style.zIndex || 0) === 0, 'z-index از CSS می‌آید');
  const css = Array.from(window.document.querySelectorAll('style')).map(s => s.textContent).join('\n');
  assert.match(css, /#hesabno-amount-keyboard-backdrop\{[^}]*background:rgba\(2,6,23,\.36\)/,
    'پرده باید صفحه‌ی زیر را کمی تیره کند');
  assert.doesNotMatch(css, /backdrop-filter:\s*blur\(/,
    'صفحه‌کلید نباید برای باز و بسته شدن فرم کل صفحه را با blur سنگین دوباره نقاشی کند');
  panel.querySelector('[data-hkap-action="confirm"]').click();
  assert.equal(backdrop.hidden, true, 'پس از بستن، پرده برداشته می‌شود');
  await settleAndClose(dom);
});

test('production keypad layers avoid full-screen and panel backdrop filters', () => {
  const backdrop = keypadAppearance.match(/#hesabno-amount-keyboard-backdrop\s*\{([^}]+)\}/);
  const panel = keypadAppearance.match(/#hesabno-amount-keyboard\s*\{([^}]+)\}/);
  assert.ok(backdrop, 'the production dim layer is defined');
  assert.ok(panel, 'the production keypad panel is defined');
  assert.doesNotMatch(backdrop[1], /backdrop-filter\s*:/i,
    'the full-screen amount backdrop must not trigger a blur repaint');
  assert.match(backdrop[1], /z-index:\s*2147483645/,
    'the dismissal scrim must sit above account pickers and other page controls');
  assert.match(panel[1], /z-index:\s*2147483646/,
    'the keypad itself must remain just above its dismissal scrim');
  assert.doesNotMatch(panel[1], /backdrop-filter\s*:/i,
    'the amount panel must not composite a heavy blur layer');
});

test('tapping outside the internal keypad dismisses it without activating the underlying control', async () => {
  const dom = mount(); const { window } = dom; const document = window.document;
  const input = document.getElementById('amount');
  const accountButton = document.createElement('button');
  accountButton.textContent = 'حساب‌ها';
  document.body.appendChild(accountButton);
  let activations = 0;
  let laterDocumentCaptures = 0;
  accountButton.addEventListener('click', () => { activations += 1; });
  document.addEventListener('pointerdown', () => { laterDocumentCaptures += 1; }, true);
  document.addEventListener('click', () => { laterDocumentCaptures += 1; }, true);

  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = document.getElementById('hesabno-amount-keyboard');
  assert.equal(panel.hidden, false, 'کیبورد داخلی باید باز باشد');
  laterDocumentCaptures = 0;

  const backdrop = document.getElementById('hesabno-amount-keyboard-backdrop');
  const outsidePress = new window.Event('pointerdown', { bubbles: true, cancelable: true });
  backdrop.dispatchEvent(outsidePress);
  assert.equal(outsidePress.defaultPrevented, true, 'ضربه روی پرده باید به‌جای فعال کردن کنترل، مصرف شود');
  assert.equal(laterDocumentCaptures, 0, 'ضربهٔ بستن نباید به listenerهای بعدی سند برسد');
  assert.equal(panel.hidden, true, 'ضربهٔ بیرون باید کیبورد را ببندد');

  // Some WebViews retarget the click to the newly exposed button after the scrim hides.
  const outsideClick = new window.MouseEvent('click', { bubbles: true, cancelable: true, detail: 1 });
  accountButton.dispatchEvent(outsideClick);
  assert.equal(outsideClick.defaultPrevented, true, 'کلیک retargetشدهٔ همان لمس هم باید مسدود شود');
  assert.equal(activations, 0, 'با بستن کیبورد نباید به صفحهٔ حساب‌ها وارد شد');

  const nextPress = new window.Event('pointerdown', { bubbles: true, cancelable: true });
  accountButton.dispatchEvent(nextPress);
  assert.equal(nextPress.defaultPrevented, false, 'ضربهٔ بعدی پس از بسته‌شدن کیبورد باید عادی باشد');
  accountButton.dispatchEvent(new window.MouseEvent('click', { bubbles: true, cancelable: true, detail: 1 }));
  assert.equal(activations, 1, 'ضربهٔ بعدی باید بتواند کنترل زیرین را فعال کند');
  await settleAndClose(dom);
});

test('physical digits edit the draft and Enter commits it', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const type = (key) => panel.dispatchEvent(new window.KeyboardEvent('keydown', { key, bubbles: true, cancelable: true }));
  type('4'); type('2');
  assert.equal(input.value, '', 'ورودی فیزیکی هم تا تأیید نمی‌نشیند');
  assert.equal(panel.querySelector('[data-hkap-value]').value, '۴۲');
  type('Enter');
  assert.equal(input.value, '42');
  assert.equal(panel.hidden, true);
  await settleAndClose(dom);
});

test('ordinary text inputs keep normal pointer focus; keypad suppression is scoped', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('ordinary');
  const event = new window.Event('pointerdown', { bubbles: true, cancelable: true }); input.dispatchEvent(event);
  assert.equal(event.defaultPrevented, false);
  assert.equal(input.readOnly, false);
  await settleAndClose(dom);
});

test('non-dashboard content clears stale top padding after initial render and tab rerender, dashboard is untouched', async () => {
  const dom = mount(); const { window } = dom; const content = window.document.getElementById('page-content');
  assert.equal(content.style.paddingTop, '');
  assert.equal(content.hasAttribute('data-hesabno-header-pad'), false);
  const dashboard = window.document.getElementById('dashboard');
  assert.equal(dashboard.style.paddingTop, '12px');
  content.style.paddingTop = '72px'; content.setAttribute('data-hesabno-header-pad', '72');
  content.appendChild(window.document.createElement('section'));
  await Promise.resolve(); await Promise.resolve(); await Promise.resolve();
  assert.equal(content.style.paddingTop, '');
  assert.equal(content.hasAttribute('data-hesabno-header-pad'), false);
  assert.equal(dashboard.style.paddingTop, '12px');
  await settleAndClose(dom);
});

test('geometry script does not own keyboard events and does not add synthetic header padding', () => {
  assert.doesNotMatch(geometrySource, /addEventListener\(['"](?:pointerdown|touchstart|mousedown|focusin)['"]/);
  assert.doesNotMatch(geometrySource, /paddingTop\s*=\s*[^'"\s]/);
  assert.match(geometrySource, /content\.style\.paddingTop = ''/);
});

test('keypad syncs untouched draft when edit-mode useEffect populates input value after autoFocus, without overwriting user clear', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  // 1) Simulate React mounting #field-amount-input with autoFocus (value === "") and populating value in useEffect
  input.dispatchEvent(new window.FocusEvent('focusin', { bubbles: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  const display = panel.querySelector('[data-hkap-value]');
  assert.equal(panel.hidden, false);
  input.value = '۲،۰۰۰،۰۰۰';
  await Promise.resolve();
  assert.equal(display.value, '۲٬۰۰۰٬۰۰۰', 'مبلغ تراکنش در حالت ویرایش باید داخل نمایشگر کیبورد داخلی قرار بگیرد');

  // 2) If user presses C (clear), syncUntouchedDraft must NOT overwrite user cleared draft with input.value
  panel.querySelector('[data-hkap-action="clear"]').click();
  assert.equal(display.value, '۰', 'پاک کردن توسط کاربر نباید دوباره با مقدار قبلی فیلد پر شود');
  await Promise.resolve();
  assert.equal(display.value, '۰');
  await settleAndClose(dom);
});


test('all money categories use the internal keypad but loan counts, rates and identifiers do not', async () => {
 const dom=mount(),w=dom.window,d=w.document;
 try {
  const amounts=['مبلغ وام','مبلغ قسط','موجودی اولیه صندوق','مانده اولیه بانک','بودجه','سقف هزینه','مبلغ از','مبلغ تا','کارمزد','کل بازپرداخت','مبلغ ماهانه'];
  const ordinary=['تعداد اقساط وام','نرخ سود وام','درصد سود','شماره چک','شماره کارت','شماره موبایل','تاریخ سررسید قسط','نام حساب','عنوان وام'];
  for(const [labels,isAmount] of [[amounts,true],[ordinary,false]]) for(const label of labels){
   const wrap=d.createElement('label'),input=d.createElement('input');wrap.appendChild(d.createTextNode(label));wrap.appendChild(input);d.body.appendChild(wrap);
   const event=new w.Event('pointerdown',{bubbles:true,cancelable:true});input.dispatchEvent(event);
   assert.equal(event.defaultPrevented,isAmount,label);assert.equal(input.readOnly,isAmount,label);
   if(isAmount){assert.equal(input.getAttribute('inputmode'),'none',label);d.querySelector('[data-hkap-action="confirm"]').click();}
  }
 } finally {await settleAndClose(dom);}
});

test('loan and installment names keep text keyboard in create and populated edit mode', async () => {
  const dom = mount(); const { window } = dom;
  for (const value of ['', 'وام مسکن', 'خرید اقساطی بیمه']) {
    const field = window.document.createElement('input');
    field.type = 'text'; field.value = value;
    field.placeholder = 'مثلاً وام مسکن، تسهیلات بانک مهر...';
    field.setAttribute('data-hesabno-amount-keyboard-field', 'false');
    window.document.body.appendChild(field);
    await settleAndClose(dom);
    const event = new window.Event('pointerdown', { bubbles: true, cancelable: true });
    field.dispatchEvent(event);
    assert.equal(event.defaultPrevented, false);
    assert.equal(field.readOnly, false);
    assert.notEqual(field.getAttribute('inputmode'), 'none');
    assert.equal(field.value, value);
    field.focus();
    assert.equal(window.document.activeElement, field);
    const panel = window.document.querySelector('#hesabno-amount-keyboard');
    assert.ok(!panel || panel.hidden, 'name focus must not open the amount keypad');
    field.remove();
  }
  await settleAndClose(dom);
});

test('reopening the amount keypad invalidates a stale delayed focusout close', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  const delayed = [];
  window.setTimeout = callback => { delayed.push(callback); return delayed.length; };

  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  const panel = window.document.getElementById('hesabno-amount-keyboard');
  assert.equal(panel.hidden, false, 'first tap opens the internal keypad');

  input.dispatchEvent(new window.FocusEvent('focusout', { bubbles: true }));
  assert.equal(window.__hesabnoCloseAmountKeyboard(), true, 'simulate dismissing the keypad before the delayed blur runs');
  assert.equal(panel.hidden, true);

  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  assert.equal(panel.hidden, false, 'tapping the amount field reopens it');
  delayed.forEach(callback => callback());
  assert.equal(panel.hidden, false, 'a focusout from the prior opening must not immediately hide the reopened keypad');
  await settleAndClose(dom);
});

test('opening the keypad leaves a visible amount field still and only scrolls covered fields instantly', async () => {
  const dom = mount(); const { window } = dom; const input = window.document.getElementById('amount');
  let inputBottom = 180; const scrolls = [];
  const rect = (top, bottom) => ({ top, bottom, left: 0, right: 100, width: 100, height: bottom - top, x: 0, y: top, toJSON() {} });
  window.Element.prototype.getBoundingClientRect = function () {
    if (this === input) return rect(inputBottom - 40, inputBottom);
    if (this.id === 'hesabno-amount-keyboard') return rect(500, 768);
    return rect(0, 0);
  };
  input.scrollIntoView = options => scrolls.push(options);

  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  assert.deepEqual(scrolls, [], 'a visible transaction amount must not trigger a slow page movement');
  window.__hesabnoCloseAmountKeyboard();

  inputBottom = 620;
  input.dispatchEvent(new window.Event('pointerdown', { bubbles: true, cancelable: true }));
  assert.deepEqual(JSON.parse(JSON.stringify(scrolls)), [{ block: 'nearest', behavior: 'instant' }],
    'only a field covered by the keypad receives a minimal, immediate scroll correction');
  await settleAndClose(dom);
});
