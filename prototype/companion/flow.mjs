// PROTOTYPE. node flow.mjs <playwright-core> : keyboard and pairing flow, TV focus without traps, contrast, names for a screen reader
import {createRequire} from "node:module";
const {chromium}=createRequire(import.meta.url)(process.argv[2]),b=await chromium.launch({executablePath:"/usr/bin/google-chrome",args:["--no-sandbox"]}),U=f=>`file://${import.meta.dirname}/out/${f}`;let bad=0,n=0;const ok=(c,t)=>{n++;if(!c){bad++;console.log("FAILED",t)}};
const tvp=async()=>{const p=await b.newPage();p.on("pageerror",e=>ok(0,e.message));await p.goto(U("tv.html"));
 const r=await p.evaluate(()=>{const o=[],C=(c,t)=>o.push([!!c,t]),mk=x=>{const d=document.createElement("div");d.style.width="960px";document.body.append(d);return TV(d,x)};
  for(const c of [{n:0},{n:1},{n:2},{n:3},{n:5},{n:6},{n:3,on:false},{scr:"add"},{scr:"old"},{scr:"allow"}]){const t=mk(c),L=t.names(),seen=[t.el.dataset.focus];for(let i=0;i<12;i++){t.key("ArrowDown");seen.push(t.el.dataset.focus)}const tag=JSON.stringify(c);C(new Set(seen).size==L.length,"reach "+tag);C(t.el.querySelectorAll(".i.f").length==1,"one focus "+tag);
   const R=t.el.getBoundingClientRect(),k=R.width/1920;for(const e of t.el.querySelectorAll(".i,.n,.p,.st,.h1,.qr")){const q=e.getBoundingClientRect();C((q.bottom-R.top)/k<=1027&&(q.right-R.left)/k<=1825,"safe area "+tag+" "+e.textContent.slice(0,30))}
   if(c.scr){t.key("Escape");C(t.S.scr=="phones","back "+tag)}}
  let t=mk({n:3});t.key("ArrowDown");t.key("ArrowDown");t.key("Enter");C(t.el.dataset.focus=="Keep it"&&t.el.querySelector(".dg .f")?.textContent=="Keep it","safe first, and visible");t.key("Enter");C(t.S.L.length==3,"keep");t.key("Enter");t.key("ArrowDown");t.key("Enter");C(t.S.L.length==2,"remove one");
  for(let i=0;i<9;i++)t.key("ArrowDown");C(t.el.dataset.focus=="Remove all phones","last");t.key("Enter");t.key("ArrowDown");t.key("Enter");C(t.S.L.length==0&&t.el.dataset.focus=="Add a phone","remove all");
  t=mk({scr:"allow"});C(t.el.dataset.focus=="Don’t allow","approval starts on no");return o});r.forEach(x=>ok(...x));
 await p.click("#go");await p.keyboard.press("Tab");await p.locator("#ph .bt.w").click();ok(await p.evaluate(()=>tv.S.scr=="allow"&&ph.S.scr=="number"),"both show the number");
 ok(await p.evaluate(()=>tv.el.textContent.includes("Robin’s phone wants")),"name on the TV");await p.focus("#tv");await p.keyboard.press("ArrowDown");await p.keyboard.press("Enter");ok(await p.evaluate(()=>ph.S.scr=="done"&&tv.S.scr=="phones"&&tv.S.L[0][0]=="Robin’s phone"),"allowed");
 await p.click("#go");await p.locator("#ph .bt.w").click();await p.focus("#tv");await p.keyboard.press("Enter");ok(await p.evaluate(()=>ph.S.scr=="refused"),"refused");
 await p.click("#go");await p.locator("#ph .bt.w").click();await p.locator("#ph .bt").click();ok(await p.evaluate(()=>ph.S.scr=="unpaired"&&tv.S.scr=="phones"),"phone cancels");await p.close()};
const php=async()=>{const p=await b.newPage({viewport:{width:390,height:664}});p.on("pageerror",e=>ok(0,e.message));await p.goto(U("phone.html")+"#v=A&q=la");
 const F=()=>p.evaluate(()=>{const a=document.activeElement;return(a.getAttribute("aria-label")||a.textContent||a.labels?.[0]?.textContent||"").trim()});
 // sort with the keyboard only
 const press=async t=>{for(let i=0;i<60;i++){await p.keyboard.press("Tab");if((await F()).startsWith(t))return p.keyboard.press("Enter")}ok(0,"cannot reach "+t)};
 await press("Edit home");ok(await p.evaluate(()=>ph.S.scr=="edit"&&document.activeElement.matches("h1")),"title has focus on a new page");await press("Series");await press("Up");ok(await p.evaluate(()=>ph.M.home[0]=="Series"),"up");ok((await F())=="Down","focus stays at the item");await press("Remove");ok(await p.evaluate(()=>!ph.M.home.includes("Series")),"remove");await press("Undo");ok(await p.evaluate(()=>ph.M.home[0]=="Series"),"undo");
 await p.keyboard.press("Escape");ok(await p.evaluate(()=>ph.S.scr=="main"),"escape goes back");
 // the phone gets no private title
 ok(!await p.evaluate(()=>{ph.go("watching");return/Lantern|Orchard|Winters/.test(ph.el.textContent)}),"no titles");
 // contrast of every text against its nearest filled parent
 const c=await p.evaluate(()=>{const L=c=>{const v=c.match(/[\d.]+/g).slice(0,3).map(x=>(x/=255)<=.03928?x/12.92:((x+.055)/1.055)**2.4);return .2126*v[0]+.7152*v[1]+.0722*v[2]},o=[];let lo=99;
  for(const s of ["main","apps","films","edit","add","greeting","name","days","own","watching","wait",...ph.CONN]){ph.go(s);ph.S.sel=s=="edit"?ph.M.home[1]:"f0";ph.draw();for(const e of ph.el.querySelectorAll("*")){if(![...e.childNodes].some(n=>n.nodeType==3&&n.data.trim())||e.closest(".vh"))continue;let q=e;while(q&&/, 0\)$|transparent/.test(getComputedStyle(q).backgroundColor))q=q.parentElement;const a=L(getComputedStyle(e).color),z=L(q?getComputedStyle(q).backgroundColor:"rgb(0,0,0)"),r=(Math.max(a,z)+.05)/(Math.min(a,z)+.05);lo=Math.min(lo,r);if(r<4.5)o.push(s+": "+e.textContent.slice(0,20)+" "+r.toFixed(1))}}return{o,lo}});ok(!c.o.length,"contrast "+c.o.slice(0,4));console.log("lowest text contrast on the phone "+c.lo.toFixed(1)+":1");
 const ax=await p.evaluate(()=>{const o=[];for(const s of ["main","apps","films","edit","days","number","pair"]){ph.go(s);if(ph.el.querySelectorAll("h1").length!=1)o.push(s+" h1");if(!ph.el.querySelector("main"))o.push(s+" main")}ph.go("number");if(!ph.el.querySelector(".num .vh")?.textContent.includes("4 7"))o.push("number");return o});ok(!ax.length,"structure "+ax);await p.close()};
await Promise.all([tvp(),php()]);console.log(`${n} checks, ${bad} failed`);await b.close();
