/* Small page actions shared by the screen definitions (all act like a user tap; nothing writes storage directly). */
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

/** Bottom navigation tab by its exact label («خانه»، «تراکنش‌ها»، «گزارش‌ها»، «بیشتر»). */
const tab = (label) => async (page) => { await page.getByText(label, { exact: true }).last().click(); await wait(700); };

/** «بیشتر» tab, then the item with this exact title. */
const more = (title) => async (page) => {
  await tab('بیشتر')(page);
  await page.getByText(title, { exact: true }).first().click();
  await wait(1300);
};

/** Last <button> whose visible text contains `text`. */
const button = (text) => async (page) => {
  await page.evaluate((t) => [...document.querySelectorAll('button')].filter((b) => b.innerText.trim().includes(t)).pop().click(), text);
};

/** First element matching a CSS selector. */
const click = (selector) => async (page) => { await page.evaluate((s) => document.querySelector(s).click(), selector); };

/** Element whose own text is exactly `text` (deepest match). */
const clickText = (text) => async (page) => { await page.getByText(text, { exact: true }).last().click(); };

/** Scrolls the document and every scrollable element to the end. */
const scrollEnd = async (page) => page.evaluate(() => {
  window.scrollTo(0, document.documentElement.scrollHeight);
  document.querySelectorAll('*').forEach((el) => { if (el.scrollHeight > el.clientHeight + 2) el.scrollTop = el.scrollHeight; });
});

const scrollTop = async (page) => page.evaluate(() => { window.scrollTo(0, 0); document.scrollingElement.scrollTop = 0; });

/** Runs before navigation: extra localStorage set after the first boot (e.g. a key the app resets during first load). */
const setStorage = (entries) => async (page) => { await page.evaluate((o) => { for (const [k, v] of Object.entries(o)) localStorage.setItem(k, v); }, entries); };

/** Page-wide: returns the top-most fixed overlay (sheet/dialog) as the dump root. */
const TOP_FIXED = "[...document.querySelectorAll('div.fixed')].pop()";
const BODY = 'document.body';

module.exports = { wait, tab, more, button, click, clickText, scrollEnd, scrollTop, setStorage, TOP_FIXED, BODY };
