// WebView open-state reference of Gq per synthetic profile -> profile-reference.json (draft for app/src/test/resources/profile/ in 8-1).
const fs=require('fs');const {boot}=require('./boot.cjs');const {seed,profiles}=require('./seed8.cjs');
const W=ms=>new Promise(r=>setTimeout(r,ms));const FIXED_NOW=new Date('2026-12-13T07:30:00Z');
(async()=>{const out={fixedNow:'2026-12-13T07:30:00Z (1405/09/22 Asia/Tehran)',scenarios:{}};
 for(const kind of Object.keys(profiles)){const s=await boot(seed(kind),{clock:FIXED_NOW});const p=s.page;
  await p.getByText('بیشتر',{exact:true}).last().click();await W(600);
  const more=await p.evaluate(()=>{const c=document.querySelector('main section[data-hesabno-profile-button="true"]');const a=c&&c.querySelector('[class*="bg-gradient"]');return {text:c&&c.innerText.trim().split('\n').filter(Boolean),gradient:a&&(a.className.match(/from-\S+ to-\S+/)||[])[0]};});
  await p.locator('main section[data-hesabno-profile-button="true"]').click();await W(1000);
  const r=await p.evaluate(()=>{const root=document.querySelector('button[title="بازگشت"]').closest('.min-h-screen');const av=root.querySelector('button[title="تغییر آیکون و رنگ آواتار"]');
   return {headerTitle:root.querySelector('h1').innerText,cardName:root.querySelector('h2').innerText,avatarEmoji:av.innerText,avatarGradient:(av.className.match(/from-\S+ to-\S+/)||[])[0],
    userCodeText:root.querySelector('button[title="کپی شناسه کاربری"] span').innerText,membershipDate:root.querySelector('[data-hesabno-membership-date]').innerText,
    fields:Object.fromEntries([...root.querySelectorAll('input')].map(i=>[i.placeholder,i.value]))};});
  r.moreCard=more;r.storedAfterOpen=await p.evaluate(()=>localStorage.getItem('hesabno:user_profile'));r.stored=profiles[kind];
  if(s.errors.length)r.errors=s.errors;out.scenarios[kind]=r;await s.close();}
 fs.writeFileSync('profile-reference.json',JSON.stringify(out,null,1));console.log('ok');process.exit(0);})();
