const path=require('path');
const {chromium}=require('/tmp/pwn/node_modules/playwright');
const REPO='/workspace/projects/2f9d04e1-293c-4b50-81d7-f5374d2a7c14/work/item8-clone';
const {serve}=require(REPO+'/tools/bench/local-server.cjs');
async function boot(seed,{theme='dark',bridge=null,clock=null}={}){
  const server=await serve(REPO+'/webview-reference/assets');
  const browser=await chromium.launch({args:['--font-render-hinting=none']});
  const ctx=await browser.newContext({viewport:{width:393,height:873},deviceScaleFactor:+(process.env.DSF||1),isMobile:true,hasTouch:true,locale:'fa-IR',timezoneId:'Asia/Tehran'});
  const page=await ctx.newPage();
  if(clock) await page.clock.setFixedTime(clock);
  const errors=[];page.on('pageerror',e=>errors.push(e.message));
  await page.addInitScript(([seed,theme])=>{ if(sessionStorage.getItem('__seeded'))return; sessionStorage.setItem('__seeded','1'); localStorage.clear(); for(const[k,v] of Object.entries(seed)) localStorage.setItem(k,typeof v==='string'?v:JSON.stringify(v)); localStorage.setItem('hesabno:theme',theme);},[seed,theme]);
  if(bridge) await page.addInitScript((b)=>{window.HnBridge={hasNotificationPermission:()=>b.notifications,hasSmsPermission:()=>b.sms,hasCameraPermission:()=>b.camera,hasStoragePermission:()=>b.storage};},bridge);
  await page.goto(server.url+'/index.html');
  await page.waitForTimeout(2500);
  return {server,browser,page,errors,async close(){await browser.close();server.close&&server.close();}};
}
module.exports={boot,REPO};
