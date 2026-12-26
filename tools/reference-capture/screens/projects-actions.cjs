/* Phase C, slice C-7b — write actions of «مدیریت پروژه و خانواده» (script 077: `openModal`/`renderModal`, «save-modal», «delete»).
 * Names match ProjectFamilyActionsScreenshotTest. Synthetic fixture projects/projects-family-reference.json (scenario «seed»).
 * A user taps «افزودن پروژه» / «افزودن عضو خانواده» (modal), «ویرایش» of a row (modal prefilled), «افزودن پروژه» on an empty
 * name (modal error), a different icon, then saves a new project (page with status «مورد جدید اضافه شد.») or deletes an unused
 * project (status «مورد حذف شد.»). Everything goes through the real 077 click handler; nothing writes storage directly. */
const { seed } = require('../seeds/projects.cjs');
const { more, wait } = require('../lib/actions.cjs');

const open = more('پروژه‌ها و اعضای خانواده');
const act = (selector) => async (page) => {
  await page.evaluate((s) => { const b = document.querySelectorAll(s); if (!b.length) throw new Error(`no ${s}`); b[0].click(); }, selector);
  await wait(500);
};
const members = act('[data-hpf-type="members"]');
const add = act('[data-hpf-action="open-add"]');
const save = act('[data-hpf-action="save-modal"]');
const editAt = (i) => act(`[data-hpf-action="edit"][data-hpf-index="${i}"]`);
const deleteAt = (i) => act(`[data-hpf-action="delete"][data-hpf-index="${i}"]`);
const icon = (i) => async (page) => {
  await page.evaluate((n) => document.querySelectorAll('[data-hpf-icon]')[n].click(), i);
  await wait(400);
};
const type = (selector, value) => async (page) => {
  await page.evaluate(([s, v]) => { document.querySelector(s).value = v; }, [selector, value]);
};
const blur = async (page) => { await page.evaluate(() => document.activeElement && document.activeElement.blur && document.activeElement.blur()); await wait(300); };
const MODAL = "document.querySelector('[data-hpf-modal-layer]')";

module.exports = {
  jobs: () => ({
    // «افزودن پروژه»: پنجرهٔ خالی، آیکون اول فعال.
    'projectfamily-add': { seed, open, steps: [add, blur], target: MODAL },
    // «افزودن عضو خانواده» در زبانهٔ اعضا.
    'projectfamily-add-member': { seed, open, steps: [members, add, blur], target: MODAL },
    // «ویرایش» ردیف اول (🏠، «کابینت، کاشی و لوازم»).
    'projectfamily-edit': { seed, open, steps: [editAt(0), blur], target: MODAL },
    // «افزودن پروژه» بی نام: «نام را وارد کنید.»؛ آیکون سوم انتخاب شده.
    'projectfamily-invalid': { seed, open, steps: [add, icon(2), save, blur], target: MODAL },
    // پس از ذخیرهٔ پروژهٔ تازه «باغ» با آیکون 🌱: پیام «مورد جدید اضافه شد.» و ردیف آخر.
    'projectfamily-after-add': {
      seed, open, steps: [add, icon(11), type('#hpf-modal-name', 'باغ'), type('#hpf-modal-description', 'درختکاری'), save, blur],
      target: 'document.body',
    },
    // پس از «حذف» ردیف اول (استفاده‌نشده): «مورد حذف شد.».
    'projectfamily-after-delete': { seed, open, steps: [deleteAt(0), blur], target: 'document.body' },
  }),
};
