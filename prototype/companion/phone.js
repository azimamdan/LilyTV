// PROTOTYPE, throwaway. Phone(el,{v,scr,...}) draws the companion in el. M is the invented TV.
const esc=t=>String(t).replace(/[&<>"]/g,c=>`&#${c.charCodeAt(0)};`);
const P=(d,b=48,w=b)=>`<svg viewBox="0 0 ${w} ${b}" aria-hidden="true">${d}</svg>`;
const pts=c=>[...(G[c.toUpperCase()]||"")].flatMap((r,y)=>{const v=parseInt(r,32);return[0,1,2,3,4].filter(b=>v>>(4-b)&1).map(x=>[x,y])});
const dotText=s=>{let x=0,o="";for(const c of s){const w=c==":"?1:5;for(const[a,y]of pts(c))o+=`<circle cx="${x+a-(w==1?2:0)+.5}" cy="${y+.5}" r=".4"/>`;x+=w+1}return P(o,7,x-1)};
const dotArt=a=>P(a.flatMap((r,y)=>[...r].map((c,x)=>c=="#"?`<circle cx="${x+.5}" cy="${y+.5}" r=".4"/>`:c=="o"?`<circle cx="${x+.5}" cy="${y+.5}" r=".16"/>`:"")).join(""),a.length,a[0].length);
const SYM={tv:["###########","#.........#","#.........#","#.........#","###########","....###....",".#########."],
 gone:["ooooooooooo","o.........o","o.........o","o.........o","ooooooooooo","....ooo....",".ooooooooo."],
 phone:["#####","#...#","#...#","#...#","#...#","#.#.#","#####"],
 ok:[".........","........#",".......#.","#.....#..",".#...#...","..#.#....","...#....."],
 old:["#######",".#...#.","..#.#..","...#...","..#.#..",".#...#.","#######"]};
const IC={home:P([7,24,41].map((y,j)=>(j==2?[7,24,41]:j==0?[7]:[]).map(x=>`<circle cx="${x}" cy="${y}" r="5"/>`).join("")).join("")),
 tv:dotArt(["#######","#.....#","#.....#","#.....#","#######","..###..","......."]),
 all:P([7,24,41].map(y=>[7,24,41].map(x=>`<circle cx="${x}" cy="${y}" r="5"/>`).join("")).join("")),
 find:dotArt([".###...","#...#..","#...#..","#...#..",".###...","....#..",".....#."]),
 set:P([11,24,37].map((y,j)=>[5,12.6,20.2,27.8,35.4,43].map((x,i)=>`<circle cx="${x}" cy="${y}" r="${i==[3,1,4][j]?6:2.8}"/>`).join("")).join("")),
 back:dotArt(["...#...","..#....",".#.....","#######",".#.....","..#....","...#..."]),
 grip:P([14,24,34].map(y=>[17,31].map(x=>`<circle cx="${x}" cy="${y}" r="3.6"/>`).join("")).join(""))};
const SH=['<path d="M17 13l19 11-19 11z"/>','<circle cx="24" cy="24" r="11"/>','<path d="M13 13h22v22H13z"/>','<path d="M12 34L24 12l12 22z"/>','<path d="M12 18h24v5H12zM12 27h16v5H12z"/>','<path d="M24 11a13 13 0 1 0 13 13H24z"/>','<path d="M12 12h10v24H12zM26 20h10v16H26z"/>','<circle cx="18" cy="24" r="8"/><circle cx="32" cy="24" r="5"/>','<path d="M11 24q6.500-14 13 0t13 0v5q-6.500 14-13 0t-13 0z"/>'];
const HU=["#b3261e","#1b5fc1","#127a43","#e0a100","#5b3cc4","#e8e8e8","#0b7285","#c2410c","#222","#a61e5d"];
const APPS="Anthill TV,Arcade Shelf,Atlas Maps:p,Backyard Birds,Bistro:x,Blue Kettle,Board Games,Calm Rain,Cartoon Barn,Chess Corner,Cinema Paradox,City Radio,Clock Tower:p,Cooking Daily,Desert Drive,Early News,Family Photos,Films,Fireplace,Garden Year,Harbour Live,Internet Speed:x,Jazz Cellar,Kids Corner,Kite,Language Lab:p,Live TV,Match Day,Music,National Library of Short Films and Documentaries,Night Sky,Notes:p,Ocean Cam,Photos,Podcasts,Quiz Night,Radio,Recipe Box:p,Series,Sleep Sounds,Snow Report,Tennis,Videos,Weather Map".split(",").map((t,k)=>{const[n,f]=t.split(":");return{n,p:f=="p",x:f=="x",k}});
const app=n=>APPS.find(a=>a.n==n);
const ci=n=>{const a=app(n),h=HU[a.k*7%10];return a.x?`<span class="ci">${P(pts(a.n[0]).map(([x,y])=>`<circle cx="${12+x*6}" cy="${6+y*6}" r="2.5"/>`).join("")).replace("<svg",'<svg style="width:44%;height:44%"')}</span>`:`<span class="ci"><span class="art" style="width:100%">${P(`<path fill="${h}" d="M0 0h48v48H0z"/><g fill="${h=="#e8e8e8"?"#222":"#fff"}">${SH[a.k%9]}</g>`)}</span></span>`};
const MON="January,February,March,April,May,June,July,August,September,October,November,December".split(",");
// all films and series are invented
const FILMS=[["Lanterns of Brack Hill","Series, 2021","A village keeps a light in each window. One night, one window stays dark."],["The Lantern Maker","Film, 2009","A craftsman takes his last order and travels with it across a frozen lake."],["Nine Slow Winters","Film, 2018","Two sisters run a mountain hotel that nobody visits."],["The Tin Orchard","Series, 2024","A town plants metal trees and waits for the first fruit."],["Paper Harbour","Film, 2016","A postman finds a ship that is not on any map."],["Paper Harbour","Film, 1974","The first version of the story, in black and white."],["Salt and Signal","Series, 2019","Four people operate a radio station on an empty coast."],["Late Bus to Meridian","Film, 2022","The last passengers find out that the bus has no driver."],["Small Hours at the Observatory","Film, 2012","A night guard learns the name of each star."]];
const mkM=()=>({home:["Films","Series","Music","Videos","Live TV","Photos","Radio"],greet:true,name:"Sam & Robin",ms:false,cw:true,cwPerm:false,hidden:3,nuvio:true,net:true,free:"3.2 GB free",ver:"Version 1.1.0",upd:false,
 days:[["New Year","1 January"],["Chinese New Year","6 February"],["Hari Raya Aidilfitri","10 March",1],["Hari Raya Aidiladha","17 May",1],["Merdeka Day","31 August"],["Malaysia Day","16 September"],["Deepavali","28 October",1],["Christmas","25 December"]].map(d=>({n:d[0],d:d[1],mv:!!d[2],on:true,sh:0})),own:[{t:"Happy birthday, Mia",d:14,m:5,y:true}]});
const shift=(s,n)=>{const[d,m]=s.split(" "),x=new Date(Date.UTC(2027,MON.indexOf(m),+d+n));return x.toLocaleDateString("en-GB",{weekday:"long",day:"numeric",month:"long",timeZone:"UTC"}).replace(",","")};
const greetText=M=>M.greet?(M.ms?"Selamat malam":"Good evening")+(M.name?", "+M.name:""):"";
let PN=0;
function Phone(el,o={}){
 const M=o.M||mkM(),id="p"+ ++PN+"-",S={v:"A",scr:"main",sel:null,q:"",q2:"",busy:null,os:"iPhone",own:0,stack:[],...o};
 el.classList.add("app");el.innerHTML='<div class="body" style="display:contents"></div><div class="msg" role="status"></div><div class="lay"></div>';
 const body=el.querySelector(".body"),msgE=el.querySelector(".msg"),lay=el.querySelector(".lay");let mt,bt;
 const msg=(t,undo)=>{clearTimeout(mt);msgE.innerHTML=`<span>${esc(t)}</span>`+(undo?'<button class="tx" data-a="undo">Undo</button>':"");S.undo=undo;mt=setTimeout(()=>msgE.innerHTML="",undo?8000:4000)};
 const A=(a,x="")=>`data-a="${a}" data-x="${esc(x)}"`;
 const li=(a,x,t,s,more="",pre="",cls="")=>`<li><button class="li ${cls}" ${A(a,x)}>${'<i class="red"></i>'}${pre}<span class="t"><b>${esc(t)}</b>${s?`<span class="s">${esc(s)}</span>`:""}</span>${more}</button></li>`;
 const sw=(a,x,t,on,s)=>li(a,x,t,(on?"On":"Off")+(s?". "+s:""),'<span class="sw"></span>').replace("<button",`<button role="switch" aria-checked="${!!on}"`);
 const head=(t,s,back=true)=>`<div class="hd">${back?`<button class="bk" ${A("back")} aria-label="Back">${IC.back}</button>`:""}<h1 tabindex="-1">${esc(t)}</h1>${s?`<p class="s">${esc(s)}</p>`:""}</div>`;
 const pg=(h,low)=>`<main class="scroll${low?" low":""}">${h}</main>`;
 const status=()=>M.upd?"Update ready. Install it on the TV.":`${M.free}. ${M.ver}`;
 const q=(sym,t,p,b,x="")=>`<main class="scroll low q"><div class="sym ${sym=="num"?"num":""}">${sym=="num"?`<span class="vh">4 7</span>${dotText("47")}`:dotArt(SYM[sym])}</div><h1 tabindex="-1">${t}</h1><p>${p}</p>${x}<div class="gap"></div>${b.map(([a,l],i)=>`<button class="bt ${i?"":"w"}" ${A(a)}>${l}</button>`).join("")}</main>`;
 const appRow=n=>li("open",n,n,S.busy==n?"Opening on the TV":"","",ci(n),S.busy==n?"on":"");
 const films=()=>{const k=S.q.trim().toLowerCase();if(!k)return`<p class="s note">Type a part of the name.</p>`;
  if(!M.net)return`<div role="alert"><h2>The TV has no internet</h2><p class="s">The film search needs it. You can still open apps and change the home screen.</p><div style="height:16px"></div><button class="bt" ${A("again")}>Try again</button></div>`;
  if(S.load)return`<p class="s note">Searching</p>`;
  const r=FILMS.map((f,i)=>[...f,i]).filter(f=>f[0].toLowerCase().includes(k));
  if(!r.length)return`<h2>Nothing found</h2><p class="s">Check the spelling, or type only one word of the name.</p>`;
  return`<ul aria-label="Films and series">`+r.map(([t,y,d,i])=>S.sel==="f"+i?li("sel","f"+i,t,y,"","","on").replace("</li>",`<div class="exp"><p>${d}</p><button class="bt" ${A("nuvio",i)}>${S.busy=="f"+i?"Opening on the TV":"Open in Nuvio on the TV"}</button></div></li>`).replace("<button",'<button aria-expanded="true"'):li("sel","f"+i,t,y).replace("<button",'<button aria-expanded="false"')).join("")+`</ul>`};
 const tmdb=()=>`<div class="tmdb s">${TMDB}<p class="s">This product uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.</p><p class="s">The TV sends the words you type to TMDB.</p></div>`;
 const fld=(k,l,v,ex="")=>`<label class="fl s" for="${id+k}">${l}</label><input class="fi" id="${id+k}" data-i="${k}" value="${esc(v)}" autocomplete="off" ${ex}>`;
 const appFilter=()=>{const k=S.q2.trim().toLowerCase(),L=APPS.filter(a=>a.n.toLowerCase().includes(k)),t=L.filter(a=>!a.p),p=L.filter(a=>a.p);
  return(t.length?`<ul>${t.map(a=>appRow(a.n)).join("")}</ul>`:"")+(p.length?`<section class="grp"><h2>Made for phones</h2><ul>${p.map(a=>appRow(a.n)).join("")}</ul></section>`:"")+(L.length?"":`<h2>No app with this name</h2><p class="s">Install apps on the TV, in the Play Store.</p>`)};
 const mini=()=>{const g=greetText(M);return`<div class="mini" role="img" aria-label="The home screen of the TV. ${esc(g)}. Apps: ${esc(M.home.join(", "))}">${g?`<div class="g">${esc(g)}</div>`:""}<div class="ck">${dotText("20:47")}</div><div class="rw">${M.home.map(ci).join("")}</div></div>`};
 const editRows=()=>M.home.map((n,i)=>{const on=S.sel==n;return`<li data-n="${esc(n)}"><div class="row ${on?"on":""}"><button class="li ${on?"on":""}" ${A("pick",n)} aria-expanded="${on}"><i class="red"></i>${ci(n)}<span class="t"><b>${esc(n)}</b></span></button><span class="hn" data-drag="${esc(n)}" aria-hidden="true">${IC.grip}</span></div>${on?`<div class="acts"><button class="bt" ${A("up",n)} ${i?"":"disabled"}>Up</button><button class="bt" ${A("down",n)} ${i<M.home.length-1?"":"disabled"}>Down</button><button class="bt" ${A("rm",n)}>Remove</button></div>`:""}</li>`}).join("");
 const V={
 main(){
  if(S.v=="A")return pg(`<h1 class="vh" tabindex="-1">LilyTV</h1>${mini()}<div style="height:26px"></div>${M.home.length?`<ul class="grid" aria-label="Open on the TV">${M.home.map(n=>`<li><button class="${S.busy==n?"on":""}" ${A("open",n)}>${ci(n)}<span class="nm">${esc(n)}</span></button></li>`).join("")}</ul>`:`<p class="s">No apps on the home screen.</p>`}<div style="height:20px"></div><button class="tx" ${A("go","edit")}>Edit home screen</button><p class="s" style="margin-top:4px">${status()}</p>`);
  if(S.v=="B")return pg(`<div><h1 tabindex="-1">${esc(greetText(M)||"LilyTV")}</h1><p class="s" style="margin-top:4px">${status()}</p></div><div class="gap"></div>
   <button class="big" ${A("go","apps")}><i class="red"></i><b>Open an app</b><span class="s">${APPS.length} apps on the TV</span></button>${M.nuvio?`<button class="big" ${A("go","films")}><i class="red"></i><b>Find a film</b><span class="s">Opens in Nuvio</span></button>`:""}<button class="big" ${A("go","edit")}><i class="red"></i><b>Edit home screen</b><span class="s">${M.home.length} of 12 apps</span></button>`,1);
  return pg(`<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px"><h1 tabindex="-1">Open on the TV</h1><button class="bk" style="margin:0 -12px 0 0!important;justify-content:center" ${A("go","edit")} aria-label="Edit home screen">${IC.set.replace("<svg",'<svg style="width:24px;height:24px;color:#fff"')}</button></div><div class="res">${V.cres()}</div>`)+`<div class="dock">${fld("one",M.nuvio?"Find an app, film or series":"Find an app",S.q,'type="search" enterkeyhint="search"')}</div>`},
 cres(){const k=S.q.trim().toLowerCase();if(!k)return`<ul>${M.home.map(appRow).join("")}</ul><section class="grp"><h2>All apps</h2><ul>${APPS.filter(a=>!M.home.includes(a.n)).map(a=>appRow(a.n)).join("")}</ul></section><p class="s note">${status()}</p>`;
  const L=APPS.filter(a=>a.n.toLowerCase().includes(k));return(L.length?`<ul>${L.map(a=>appRow(a.n)).join("")}</ul>`:"")+(M.nuvio?`<section class="grp"><h2>Films and series</h2>${films()}</section>${tmdb()}`:"")},
 apps:()=>pg(head("All apps","",S.v!="A")+fld("app","Find an app",S.q2,'type="search" enterkeyhint="search"')+`<div style="height:16px"></div><div class="res">${appFilter()}</div>`),
 films:()=>pg(head("Films and series","",S.v!="A")+fld("film","Name",S.q,'type="search" enterkeyhint="search"')+`<div style="height:16px"></div><div class="res">${films()}</div>${tmdb()}`),
 edit:()=>pg(head("Home screen","The TV changes immediately.")+(S.v=="A"?mini()+'<div style="height:24px"></div>':"")+`<section><h2 style="display:flex;justify-content:space-between">Apps<span class="s" style="font-weight:400;line-height:1.5rem">${M.home.length} of 12</span></h2><ul class="ed">${editRows()}</ul>${M.home.length?"":'<p class="s">No apps yet.</p>'}<div style="height:10px"></div><button class="bt" ${A("go","add")}>Add an app</button></section><section class="grp"><ul>${li("go","greeting","Greeting",greetText(M)||"Off")}${li("go","watching","Continue watching",M.cwPerm?"Needs permission":M.cw?"On":"Off")}</ul></section>`),
 add:()=>pg(head("Add an app",`${M.home.length} of 12`)+`<ul>${APPS.map(a=>{const i=M.home.indexOf(a.n);return li("tog",a.n,a.n,i>=0?"On the home screen":"",i>=0?'<span class="s">Remove</span>':'<span class="s">Add</span>',ci(a.n))}).join("")}</ul>`)+`<div class="dock"><button class="bt w" ${A("back")}>Done</button></div>`,
 greeting:()=>pg(head("Greeting")+`<ul>${sw("gr","","Show a greeting",M.greet)}${M.greet?li("go","name","Household name",M.name||"None")+li("lang","","Language",M.ms?"Bahasa Melayu":"English")+li("go","days","Special days",M.days.filter(d=>d.on).length+" of "+M.days.length+" on"):""}</ul>${M.greet?'<p class="s note">The greeting and the date use this language.</p>':""}`),
 name:()=>pg(head("Household name")+fld("name","Name",M.name,'maxlength="24" enterkeyhint="done"')+`<p class="s note">Up to 24 characters. It can be empty.</p><p class="note" data-prev>${esc(greetText(M))}</p><div style="height:24px"></div><button class="bt w" ${A("savename")}>Save</button>`),
 days:()=>pg(head("Special days")+`<button class="bt" ${A("own","-1")}>Add your own day</button><div style="height:12px"></div><ul>${M.own.map((d,i)=>li("own",i,d.t,`${d.d} ${MON[d.m-1]}, ${d.y?"every year":"one time"}`)).join("")}${M.days.map((d,i)=>d.mv?li("day",i,d.n,(d.on?"On. ":"Off. ")+shift(d.d,d.sh)+(d.sh?" (changed)":"")):sw("dayt",i,d.n,d.on,shift(d.d,0))).join("")}</ul>`),
 own(){const d=M.own[S.own]||S.nd;return pg(head("Your own day")+fld("own","Greeting",d.t,'maxlength="40" enterkeyhint="done"')+`<p class="s note">Up to 40 characters, for example: Happy birthday, Mia. The TV shows it as you write it.</p><div class="two"><div><label class="fl s" for="${id}dd">Day</label><select class="fi" id="${id}dd" data-i="dd">${Array.from({length:31},(_,i)=>`<option ${d.d==i+1?"selected":""}>${i+1}</option>`).join("")}</select></div><div><label class="fl s" for="${id}mm">Month</label><select class="fi" id="${id}mm" data-i="mm">${MON.map((m,i)=>`<option value="${i+1}" ${d.m==i+1?"selected":""}>${m}</option>`).join("")}</select></div></div><ul style="margin-top:16px">${sw("every","","Every year",d.y)}</ul><div style="height:20px"></div><button class="bt w" ${A("saveown")}>Save</button>${S.own>=0?`<button class="bt" ${A("rmown")}>Remove</button>`:""}`)},
 watching:()=>pg(head("Continue watching")+(M.cwPerm?`<p>The TV needs permission to show the titles. Allow it on the TV: Settings, Continue watching.</p>`:`<ul>${sw("cw","","Show on the home screen",M.cw)}${M.cw&&M.hidden?li("unhide","","Show hidden titles again",M.hidden+" hidden"):""}</ul><p class="s note">Everyone who uses the TV can see these titles. This phone never shows them.</p>`)),
 // connection
 wait:()=>`<main class="scroll q"><div class="sym">${dotArt(SYM.gone)}</div><h1 tabindex="-1">Connecting to the TV</h1></main>`,
 pair:()=>pg(`<div class="sym">${dotArt(SYM.phone)}</div><h1 tabindex="-1">Connect this phone to the TV?</h1><p style="margin:12px 0 28px">It can then open apps, find films and change the home screen.</p>${fld("phone","Name of this phone",S.pn??(S.os=="iPhone"?"iPhone":"Android phone"),'maxlength="24" enterkeyhint="done"')}<p class="s note">The TV shows this name.</p><div class="gap"></div><button class="bt w" ${A("ask")}>Ask the TV</button>`,1),
 number:()=>q("num","Does the TV show this number?","If it is the same, choose Allow on the TV.",[["cancel","Cancel"]]).replace("bt w","bt"),
 done:()=>q("ok","This phone is connected","Put this page on the phone’s home screen, so you find it again.",[["finish","Done"]],`<p>${S.os=="iPhone"?"Press Share, then Add to Home Screen.":"Press the three dots, then Add to home screen."}</p><p class="s">It opens only at home and when the TV is on.</p>`),
 unpaired:()=>q("phone","This phone is not connected","On the TV, open Settings, then Phones, then Add a phone. Scan the code with the camera of this phone.",[]),
 old:()=>q("old","This code is too old","A code works one time and for 2 minutes. Select New code on the TV and scan again.",[]),
 refused:()=>q("phone","The TV did not allow this phone","To try again, select Add a phone on the TV and scan the new code.",[]),
 removed:()=>q("phone","This phone was removed","Somebody removed it on the TV. To connect again, open Settings on the TV, then Phones, then Add a phone.",[]),
 lost:()=>q("gone","The TV does not answer","Turn on the TV. Check that this phone uses the Wi-Fi of your home.",[["retry",S.retry?"Looking for the TV":"Try again"]],'<p class="s">If this stays, the TV can have a new address. Then connect the phone again: on the TV, open Settings, Phones, Add a phone.</p>')};
 const CONN=["wait","pair","number","done","unpaired","old","refused","removed","lost"];
 const draw=(foc)=>{const sc=body.querySelector(".scroll"),y=sc&&S.last==S.scr?sc.scrollTop:0;
  const bar=S.v=="A"&&["main","apps","films"].includes(S.scr)?`<nav class="bar" aria-label="LilyTV">${[["main","tv","Home"],["apps","all","Apps"],...(M.nuvio?[["films","find","Films"]]:[])].map(([s,i,l])=>`<button ${A("tab",s)} ${S.scr==s?'aria-current="page"':""}>${IC[i]}<span>${S.scr==s?'<i class="red"></i>':""}${l}</span></button>`).join("")}</nav>`:"";
  body.innerHTML=V[S.scr]()+bar;el.style.setProperty("--up",bar?"76px":body.querySelector(".dock")?"98px":"16px");
  const n=body.querySelector(".scroll");n.scrollTop=S.last==S.scr?y:S.pos?.[S.scr]||0;
  if(S.last!=S.scr&&S.last&&!o.still)n.querySelector("h1")?.focus({preventScroll:true});S.last=S.scr;
  if(foc)body.querySelector(`[data-a="${foc[0]}"][data-x="${CSS.escape(foc[1])}"]`)?.focus({preventScroll:true});o.on?.(S,M)};
 const go=(s,nb)=>{S.pos={...S.pos,[S.scr]:body.querySelector(".scroll")?.scrollTop||0};if(!nb)S.stack.push(S.scr);S.sel=null;S.scr=s;if(!nb)S.pos[s]=0;draw()};
 const back=()=>go(S.stack.pop()||"main",1);
 const res=()=>{const r=body.querySelector(".res");if(r)r.innerHTML=S.scr=="apps"?appFilter():S.scr=="films"?films():V.cres()};
 const sheet=(t,p,b)=>{const was=document.activeElement;lay.innerHTML=`<div class="dim"><div class="sheet" role="dialog" aria-modal="true" aria-label="${esc(t)}"><h2>${esc(t)}</h2><p>${esc(p)}</p>${b.map(([l],i)=>`<button class="li" data-s="${i}"><i class="red"></i><span class="t"><b>${esc(l)}</b></span></button>`).join("")}</div></div>`;
  const end=()=>{lay.innerHTML="";body.inert=false;was?.isConnected&&was.focus()};body.inert=true;lay.querySelector("button").focus({preventScroll:true});
  lay.onclick=e=>{const k=e.target.closest("[data-s]");if(k){end();b[k.dataset.s][1]?.()}else if(!e.target.closest(".sheet"))end()};
  lay.onkeydown=e=>{const L=[...lay.querySelectorAll("button")],i=L.indexOf(document.activeElement);if(e.key=="Escape")end();if(e.key=="Tab"){e.preventDefault();L[(i+(e.shiftKey?-1:1)+L.length)%L.length].focus()}}};
 const mv=(n,d)=>{const i=M.home.indexOf(n),j=i+d;if(j<0||j>=M.home.length)return;M.home.splice(i,1);M.home.splice(j,0,n);msg(`${n} is now number ${j+1}`)};
 const open=(k,t)=>{S.busy=k;draw();clearTimeout(bt);bt=setTimeout(()=>{S.busy=null;draw();msg(o.fail?`The TV did not open ${t}. Press Home on the remote, then try again.`:k[0]=="f"&&/^f\d/.test(k)?"Nuvio is open on the TV. It can ask who is watching first.":`${t} is open on the TV`)},900)};
 const own=()=>M.own[S.own]||S.nd,nameOk=()=>{const v=body.querySelector(".fi");return v.value.trim()};
 const ACT={go:x=>go(x),tab:x=>{S.stack=[];go(x,1)},back,open:x=>open(x,x),nuvio:x=>open("f"+x,FILMS[x][0]),again:()=>{S.load=1;M.net=true;res();setTimeout(()=>{S.load=0;res()},600)},
  sel:x=>{S.sel=S.sel==x?null:x;res();body.querySelector(`[data-x="${x}"]`)?.focus({preventScroll:true})},
  pick:x=>{S.sel=S.sel==x?null:x;draw(["pick",x]);body.querySelector(".acts")?.scrollIntoView({block:"nearest"})},
  up:x=>{mv(x,-1);draw([M.home[0]==x?"down":"up",x])},down:x=>{mv(x,1);draw([M.home.at(-1)==x?"up":"down",x])},
  rm:x=>{const h=[...M.home];i=h.indexOf(x);M.home=h.filter(n=>n!=x);S.sel=null;const nx=M.home[Math.min(i,M.home.length-1)];draw(nx?["pick",nx]:["go","add"]);msg(`${x} removed`,()=>{M.home=h;draw(["pick",x])})},undo:()=>{const u=S.undo;msgE.innerHTML="";u?.()},
  tog:x=>{const i=M.home.indexOf(x);if(i>=0)M.home.splice(i,1);else if(M.home.length>=12)return msg("It has room for 12 apps. Remove one to add another.");else M.home.push(x);draw(["tog",x])},
  gr:()=>{M.greet=!M.greet;draw(["gr",""])},lang:()=>{M.ms=!M.ms;draw(["lang",""])},cw:()=>{M.cw=!M.cw;draw(["cw",""])},unhide:()=>{M.hidden=0;draw();msg("Hidden titles are back on the TV")},
  savename:()=>{M.name=nameOk();back();msg("Saved")},dayt:x=>{M.days[x].on=!M.days[x].on;draw(["dayt",x])},
  day:x=>{const d=M.days[x],L=[-1,0,1].filter(s=>s!=d.sh);sheet(d.n,"The official date can be a day earlier or later. Choose the right day for this year.",[["Keep "+shift(d.d,d.sh),()=>{d.on=true;draw()}],...L.map(s=>[shift(d.d,s),()=>{d.sh=s;d.on=true;draw()}]),[d.on?"Turn off":"Turn on",()=>{d.on=!d.on;draw()}]])},
  own:x=>{S.own=+x;S.nd={t:"",d:1,m:1,y:true};if(x<0&&M.own.length>=12)return msg("12 is the maximum. Remove a day first.");go("own")},
  every:()=>{const d=own();d.t=nameOk();d.y=!d.y;draw(["every",""])},saveown:()=>{const v=nameOk();if(!v){body.querySelector(".fi").focus();return msg("Type a greeting first")}own().t=v;if(S.own<0)M.own.push(S.nd);back();msg("Saved")},
  rmown:()=>{const d=own();sheet("Remove this day?",d.t,[["Keep it"],["Remove",()=>{M.own.splice(S.own,1);back();msg("Removed")}]])},
  ask:()=>{S.pn=nameOk()||S.os;go("number",1);o.ask?.(S.pn)},cancel:()=>{go("unpaired",1);o.cancel?.()},finish:()=>{S.stack=[];go("main",1)},
  retry:()=>{S.retry=1;draw();setTimeout(()=>{S.retry=0;S.stack=[];go("main",1)},1200)}};
 el.addEventListener("click",e=>{const b=e.target.closest("[data-a]");if(b&&!b.disabled)ACT[b.dataset.a](b.dataset.x)});
 el.addEventListener("keydown",e=>{if(e.key=="Escape"&&!lay.innerHTML&&S.stack.length)back();if(e.key=="Enter"&&e.target.matches("input")){e.target.blur();body.querySelector('[data-a^=save],[data-a=ask]')?.click()}});
 let st;el.addEventListener("input",e=>{const k=e.target.dataset.i,v=e.target.value;if(k=="film"||k=="one"){S.q=v;S.sel=null;S.load=1;res();clearTimeout(st);st=setTimeout(()=>{S.load=0;res()},350)}if(k=="app"){S.q2=v;res()}if(k=="name")body.querySelector("[data-prev]").textContent=greetText({...M,name:v.trim()});if(k=="dd")own().d=+v;if(k=="mm")own().m=+v;if(k=="own"&&S.own<0)S.nd.t=v});
 // drag is an extra. Up and Down do the same
 el.addEventListener("pointerdown",e=>{const h=e.target.closest("[data-drag]");if(!h)return;e.preventDefault();const n=h.dataset.drag,ul=body.querySelector(".ed");S.sel=null;draw();const L=()=>[...body.querySelectorAll(".ed>li")],me=L().find(l=>l.dataset.n==n);me.querySelector(".row").classList.add("on");me.querySelector(".li").classList.add("on");
  const move=e=>{const b=body.querySelector(".scroll"),r=b.getBoundingClientRect();if(e.clientY>r.bottom-50)b.scrollTop+=8;if(e.clientY<r.top+50)b.scrollTop-=8;for(const l of L()){if(l==me)continue;const q=l.getBoundingClientRect(),m=q.top+q.height/2,after=!!(me.compareDocumentPosition(l)&4);if(after&&e.clientY>m)l.after(me);else if(!after&&e.clientY<m){l.before(me);break}}};
  const up=()=>{removeEventListener("pointermove",move);removeEventListener("pointerup",up);removeEventListener("pointercancel",up);M.home=L().map(l=>l.dataset.n);draw();msg(`${n} is now number ${M.home.indexOf(n)+1}`)};
  addEventListener("pointermove",move);addEventListener("pointerup",up);addEventListener("pointercancel",up)});
 draw();return{S,M,go,draw,msg,back,el,CONN}
}
