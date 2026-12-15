// dumps visible DOM under the element found by `find` (string evaluated in page) with computed style
module.exports=async function dump(page,find){return page.evaluate((find)=>{
 const main=eval(find);const out=[];
 const walk=(el,d)=>{const cs=getComputedStyle(el);const r=el.getBoundingClientRect();
  if(cs.display==='none'||r.width===0&&r.height===0&&el.tagName!=='svg')return;
  const own=[...el.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join('').trim();
  const cls=(el.getAttribute('class')||'');
  out.push({d,tag:el.tagName.toLowerCase(),cls:cls.slice(0,220),text:own,x:+r.x.toFixed(1),y:+r.y.toFixed(1),w:+r.width.toFixed(1),h:+r.height.toFixed(1),
   color:cs.color,bg:cs.backgroundColor,bgi:cs.backgroundImage!=='none'?cs.backgroundImage:undefined,bc:cs.borderTopWidth!=='0px'?cs.borderTopColor+' '+cs.borderTopWidth+' '+cs.borderTopStyle:undefined,
   bb:cs.borderBottomWidth!=='0px'?cs.borderBottomColor+' '+cs.borderBottomWidth:undefined,
   fs:cs.fontSize,fw:cs.fontWeight,lh:cs.lineHeight,ff:cs.fontFamily.slice(0,40),ffs:cs.fontFeatureSettings!=='normal'?cs.fontFeatureSettings:undefined,pad:cs.padding,mar:cs.margin!=='0px'?cs.margin:undefined,rad:cs.borderRadius!=='0px'?cs.borderRadius:undefined,op:cs.opacity!=='1'?cs.opacity:undefined,shadow:cs.boxShadow!=='none'?cs.boxShadow:undefined,gap:cs.gap!=='normal'?cs.gap:undefined,tf:cs.transform!=='none'?cs.transform:undefined,sw:el.tagName==='svg'?(el.getAttribute('stroke-width')+' '+cs.color):undefined});
  if(el.tagName.toLowerCase()==='svg')return;
  [...el.children].forEach(c=>walk(c,d+1));};
 walk(main,0);return out;},find);};
