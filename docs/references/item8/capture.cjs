// Visual references for item 8 «ویرایش پروفایل» (Gq in 067-inline.js) — mobile Chromium 393x873, isMobile + --font-render-hinting=none.
// Each job: <name>-<theme>.png + computed-style dump <name>-<theme>.txt (+ toast dump and localStorage profile after the steps).
const fs=require('fs');const {boot}=require('./boot.cjs');const dump=require('./dumpel.cjs');const {seed}=require('./seed8.cjs');
const fmt=n=>n.map(e=>'  '.repeat(e.d)+`<${e.tag}> "${e.text}" [${e.x},${e.y} ${e.w}x${e.h}] c=${e.color} bg=${e.bg}${e.bgi?' bgi='+e.bgi:''}${e.bc?' b='+e.bc:''}${e.bb?' bb='+e.bb:''} fs=${e.fs}/${e.fw}/${e.lh} ff=${e.ff}${e.ffs?' ffs='+e.ffs:''} p=${e.pad}${e.mar?' m='+e.mar:''}${e.gap?' gap='+e.gap:''}${e.rad?' r='+e.rad:''}${e.op?' op='+e.op:''}${e.tf?' tf='+e.tf:''}${e.sw?' sw='+e.sw:''}${e.shadow?' sh='+e.shadow:''} .${e.cls}`).join('\n');
const W=ms=>new Promise(r=>setTimeout(r,ms));
const ROOT=`document.querySelector('button[title="بازگشت"]').closest('.min-h-screen')`;
const TOAST=`document.querySelector('.hn-toast')`;
const FIXED_NOW=new Date('2026-12-13T07:30:00Z'); // 1405/09/22 Tehran (same day as item 7 refs)
const input=ph=>`[...document.querySelectorAll('input')].find(i=>i.placeholder===${JSON.stringify(ph)})`;
const fill=(ph,v)=>async p=>{await p.locator(`input[placeholder="${ph}"]`).fill(v);};
const click=sel=>async p=>{await p.evaluate(s=>document.querySelector(s).click(),sel);};
const scrollEnd=async p=>p.evaluate(()=>window.scrollTo(0,document.documentElement.scrollHeight));
async function go(name,theme,{kind='filled',from='more',steps=[],toast=false,full=false}){
 const s=await boot(seed(kind),{theme,clock:FIXED_NOW});const p=s.page;
 if(from==='more'){await p.getByText('بیشتر',{exact:true}).last().click();await W(700);await p.locator('main section[data-hesabno-profile-button="true"]').click();}
 else{await p.locator('header button').first().click();}
 await W(1300);
 for(const st of steps){await st(p);await W(700);}
 await p.screenshot({path:name+'.png',fullPage:full});
 let out=fmt(await dump(p,ROOT));
 if(toast){const has=await p.evaluate(t=>!!eval(t),TOAST);if(has)out+='\n\n# toast\n'+fmt(await dump(p,TOAST));}
 out+='\n\n# localStorage hesabno:user_profile\n'+await p.evaluate(()=>localStorage.getItem('hesabno:user_profile'));
 fs.writeFileSync(name+'.txt',out);
 if(s.errors.length)console.log(name,'ERR',s.errors);await s.close();}
const only=process.argv[2];
(async()=>{for(const theme of (process.env.THEMES||'dark,light').split(',')){const T=n=>`profile-${n}-${theme}`;
 const jobs={
  'empty':()=>go(T('empty'),theme,{kind:'none'}),
  'filled':()=>go(T('filled'),theme,{}),
  'avatar':()=>go(T('avatar'),theme,{steps:[click('button[title="تغییر آیکون و رنگ آواتار"]')]}),
  'avatar-bottom':()=>go(T('avatar-bottom'),theme,{steps:[click('button[title="تغییر آیکون و رنگ آواتار"]'),scrollEnd]}),
  'error':()=>go(T('error'),theme,{toast:true,steps:[fill('مثلاً علی',''),async p=>p.locator('button[data-hesabno-profile-save-confirm]').click()]}),
  'error-focused':()=>go(T('error-focused'),theme,{toast:true,steps:[fill('مثلاً علی',''),click('button[data-hesabno-profile-save-confirm]')]}),
  'focus':()=>go(T('focus'),theme,{steps:[async p=>p.locator('input[placeholder="name@example.com"]').focus()]}),
  'legacy':()=>go(T('legacy'),theme,{kind:'legacy'}),
  'long':()=>go(T('long'),theme,{kind:'long'}),
  'stone':()=>go(T('stone'),theme,{kind:'stone'}),
  'nulls':()=>go(T('nulls'),theme,{kind:'nulls'}),
  'copied':()=>go(T('copied'),theme,{toast:true,steps:[click('button[title="کپی شناسه کاربری"]')]}),
  'home':()=>go(T('home'),theme,{from:'home'}),
 };
 for(const [k,f] of Object.entries(jobs)){ if(only&&k!==only)continue; await f(); }
 console.log(theme,'done');}
 process.exit(0)})();
