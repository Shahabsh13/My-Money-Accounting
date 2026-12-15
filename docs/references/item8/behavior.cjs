// Behaviour probes of Gq (save/validation/back/copy) on synthetic profiles -> behavior.json (documentation for 8-1 tests).
const fs=require('fs');const {boot}=require('./boot.cjs');const {seed}=require('./seed8.cjs');
const W=ms=>new Promise(r=>setTimeout(r,ms));const FIXED_NOW=new Date('2026-12-13T07:30:00Z');
const LS=p=>p.evaluate(()=>JSON.parse(localStorage.getItem('hesabno:user_profile')||'null'));
const toast=p=>p.evaluate(()=>{const d=[...document.querySelectorAll('.hn-toast')].filter(d=>/./.test(d.innerText||''));return d.length?d.map(x=>x.innerText.trim()).join(' | '):null;});
const where=p=>p.evaluate(()=>{const h=document.querySelector('h1');return h?h.innerText.trim():null;});
const open=async p=>{await p.getByText('بیشتر',{exact:true}).last().click();await W(600);await p.locator('main section[data-hesabno-profile-button="true"]').click();await W(1000);};
const fill=async(p,ph,v)=>{await p.locator(`input[placeholder="${ph}"]`).fill(v);await W(150);};
const save=async p=>{await p.locator('button[data-hesabno-profile-save-confirm]').click();await W(250);};
const fields=p=>p.evaluate(()=>Object.fromEntries([...document.querySelectorAll('input')].map(i=>[i.placeholder,i.value])));
const moreCard=p=>p.evaluate(()=>{const s=document.querySelector('main section[data-hesabno-profile-button="true"]');if(!s)return null;const a=s.querySelector('[class*="bg-gradient"]');return {text:s.innerText.trim(),avatarClass:a&&a.className};});
async function run(kind,fn,opts={}){const s=await boot(seed(kind),{clock:FIXED_NOW,...opts});const r=await fn(s.page);if(s.errors.length)r.errors=s.errors;await s.close();return r;}
(async()=>{const out={};
 out.saveUnchanged=await run('filled',async p=>{await open(p);await save(p);return {stored:await LS(p),toast:await toast(p),pageAfter:await where(p)};});
 out.twoWordFirstName=await run('filled',async p=>{await open(p);await fill(p,'مثلاً علی','علی رضا');await fill(p,'مثلاً حسینی','');await save(p);const first=await LS(p);await W(1500);await open(p);const reopened=await fields(p);await save(p);return {firstSave:first,reopenedFields:reopened,secondSave:await LS(p)};});
 out.legacyTypeFirstName=await run('legacy',async p=>{await open(p);const before=await fields(p);const header=await where(p);await fill(p,'مثلاً علی','رضا');await save(p);return {fieldsOnOpen:before,headerOnOpen:header,stored:await LS(p)};});
 out.legacySaveWithoutTyping=await run('legacy',async p=>{await open(p);await save(p);return {toast:await toast(p),stored:await LS(p)};});
 out.spacesAndNoValidation=await run('filled',async p=>{await open(p);await fill(p,'مثلاً علی','  علی  ');await fill(p,'مثلاً حسینی',' حسینی ');await fill(p,'۰۹۱۲۳۴۵۶۷۸۹','abc-12');await fill(p,'name@example.com','not-an-email');await save(p);return {stored:await LS(p),toast:await toast(p)};});
 out.onlySpacesFirstName=await run('filled',async p=>{await open(p);await fill(p,'مثلاً علی','   ');await save(p);return {toast:await toast(p),stored:await LS(p),invalidAttr:await p.evaluate(()=>document.querySelector('input[placeholder="مثلاً علی"]').getAttribute('data-hesabno-invalid'))};});
 out.copyCode=await run('filled',async p=>{await open(p);await p.evaluate(()=>document.querySelector('button[title="کپی شناسه کاربری"]').click());await W(300);return {toast:await toast(p),icon:await p.evaluate(()=>document.querySelector('button[title="کپی شناسه کاربری"] svg').getAttribute('class')),clipboardPermission:'denied in headless (writeText rejects asynchronously)'};});
 out.backWithoutSave=await run('filled',async p=>{await open(p);await fill(p,'مثلاً علی','تغییر');await p.locator('button[title="بازگشت"]').click();await W(800);return {stored:await LS(p),pageAfter:await where(p)};});
 out.avatarTealSaved=await run('filled',async p=>{await open(p);await p.locator('button[title="تغییر آیکون و رنگ آواتار"]').click();await W(300);await p.locator('button[title="فیروزه‌ای تیره"]').click();await p.locator('button[title="🦉"]').click();await save(p);await W(1500);const more=await moreCard(p);await p.getByText('خانه',{exact:true}).last().click();await W(800);const home=await p.evaluate(()=>{const b=document.querySelector('header button');const g=b&&b.querySelector('[class*="bg-gradient"]');return g&&g.className;});return {stored:await LS(p),moreCard:more,homeHeaderAvatarClass:home};});
 out.fromHomeBack=await run('filled',async p=>{await p.locator('header button').first().click();await W(1000);const t=await where(p);await p.locator('button[title="بازگشت"]').click();await W(800);return {profileTitle:t,afterBack:await p.evaluate(()=>!!document.querySelector('nav.fixed')),h1:await where(p)};});
 out.nullsOpen=await run('nulls',async p=>{await open(p);return {header:await where(p),fields:await fields(p),stored:await LS(p)};});
 out.emptyOpenNoWrite=await run('none',async p=>{await open(p);return {stored:await LS(p),fields:await fields(p)};});
 out.legacyJoinDateRewriteOnLoad=await run('legacy',async p=>({storedRightAfterLoad:await LS(p)}));
 fs.writeFileSync('behavior.json',JSON.stringify(out,null,1));console.log('ok');process.exit(0);})();
