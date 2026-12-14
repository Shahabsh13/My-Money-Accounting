// Synthetic seed for item 8 «ویرایش پروفایل» (Gq) references. No user data: names/numbers/emails are invented.
const { BASE: base } = require('./base.cjs');
const filled={fullName:"علی حسینی",firstName:"علی",lastName:"حسینی",mobile:"۰۹۱۲۰۰۰۱۱۲۲",email:"ali.test@example.com",accountType:"personal",avatarColor:"violet",avatarEmoji:"💼",joinDate:"1404/03/15",userCode:"HN-84920"};
const profiles={
 none:null,
 filled,
 legacy:{fullName:"رضا محمدی نژاد",mobile:"09120002233",joinDate:"1402/01/15"},   // old shape: fullName only (+ legacy joinDate m9 rewrites)
 long:{...filled,firstName:"محمدامیرحسین",lastName:"عبدالرحیم‌زاده اصفهانی",fullName:"محمدامیرحسین عبدالرحیم‌زاده اصفهانی",email:"very.long.address.for.testing@subdomain.example.com",avatarColor:"teal",avatarEmoji:"🦉"},
 twoWordFirst:{...filled,firstName:"علی رضا",lastName:"",fullName:"علی رضا"},
 stone:{...filled,avatarColor:"stone",avatarEmoji:"👤"},
 nulls:{fullName:null,firstName:null,lastName:null,mobile:null,email:null,avatarColor:"constructor",avatarEmoji:"",joinDate:"1404/12/29",userCode:null},
};
function seed(kind='filled',extra={}){const p=profiles[kind];return {...base,...(p?{"hesabno:user_profile":JSON.stringify(p)}:{}),...extra};}
module.exports={seed,profiles,base};
