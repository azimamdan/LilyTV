// PROTOTYPE. node check.mjs <path to playwright-core> [variant] : overflow, touch size, field size at each width, two browsers' worth of work in parallel
import {createRequire} from "node:module";
const {chromium}=createRequire(import.meta.url)(process.argv[2]),vs=(process.argv[3]||"A,B,C").split(",");
const SC=["main","apps","films","edit","add","greeting","name","days","own","watching","wait","pair","number","done","unpaired","old","refused","removed","lost"];
// width, height inside the browser bars, text %. The low heights are with the keyboard open
const SZ=[[320,454,100],[360,596,100],[390,664,100],[430,848,100],[320,230,100],[390,330,100],[320,454,200],[390,664,200]];
const b=await chromium.launch({executablePath:"/usr/bin/google-chrome",args:["--no-sandbox"]});let bad=0,n=0;
const work=async(list)=>{const p=await b.newPage();const er=[];p.on("pageerror",e=>er.push(e.message));p.on("console",m=>m.type()=="error"&&er.push(m.text()));
 for(const[v,w,h,t]of list){await p.setViewportSize({width:w,height:h});await p.goto("about:blank");await p.goto(`file://${import.meta.dirname}/out/phone.html#v=${v}&size=${t}&q=la`);
  for(const s of SC){const r=await p.evaluate(s=>{ph.S.sel=null;ph.go(s);if(s=="edit"){ph.S.sel=ph.M.home[1];ph.draw()}if(s=="films"){ph.S.sel="f0";ph.draw()}const o=[],W=innerWidth,a=ph.el;
   const sc=a.querySelector(".scroll");if(sc.scrollWidth>sc.clientWidth+1)o.push("scrolls sideways "+sc.scrollWidth);
   for(const e of a.querySelectorAll("button,input,select")){const q=e.getBoundingClientRect();if(!q.width)continue;if(q.width<44||q.height<44)o.push(`small ${e.textContent.slice(0,20)||e.ariaLabel} ${q.width|0}x${q.height|0}`);if(e.matches("input,select")&&parseFloat(getComputedStyle(e).fontSize)<16)o.push("field text");if(q.left<-1||q.right>W+1)o.push("outside "+e.textContent.slice(0,20));if(!(e.textContent.trim()||e.ariaLabel||e.labels?.length))o.push("no name")}
   for(const e of a.querySelectorAll("b,h1,h2,p,.nm")){if(e.scrollWidth>e.clientWidth+1&&!e.closest(".mini")&&!e.matches(".vh")&&getComputedStyle(e).display!="inline")o.push("cut "+e.textContent.slice(0,24))}
   return[...new Set(o)]},s);n++;if(r.length){bad++;console.log(v,w+"x"+h,t+"%",s,r.slice(0,4).join(" | "))}}}
 if(er.length){bad++;console.log("ERRORS",er.slice(0,3))}await p.close()};
const all=vs.flatMap(v=>SZ.map(s=>[v,...s]));await Promise.all([0,1].map(i=>work(all.filter((_,k)=>k%2==i))));
console.log(`${n} screens checked, ${bad} with a problem`);await b.close();
