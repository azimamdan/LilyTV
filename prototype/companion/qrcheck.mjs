// PROTOTYPE. node qrcheck.mjs <playwright-core> <node_modules with jsqr+pngjs+qrcode-generator> : can a second program read the code?
// A camera takes many pictures, so each case has 8 with small movements. L = level L, 29 modules (the design). M = level M, 33 modules, the same field size
import {createRequire} from "node:module";
const R=createRequire(import.meta.url),[,,pw,nm]=process.argv,{chromium}=R(pw),jsQR=R(nm+"/jsqr"),{PNG}=R(nm+"/pngjs"),qg=R(nm+"/qrcode-generator"),b=await chromium.launch({executablePath:"/usr/bin/google-chrome",args:["--no-sandbox"]});
const want="http://192.0.2.10:8765/#EXAMPLEexample1234567A",c=qg(4,"M");c.addData(want);c.make();const M=Array.from({length:33},(_,y)=>Array.from({length:33},(_,x)=>+c.isDark(y,x)).join(""));
const p=await b.newPage({viewport:{width:1920,height:1080}});const pic=async m=>{await p.goto(`file://${import.meta.dirname}/out/tv.html`);await p.evaluate(m=>{document.body.innerHTML='<div id="x"></div>';TV(document.getElementById("x"),{scr:"add"});if(m){const s=document.querySelector(".qr svg");s.setAttribute("viewBox","0 0 33 33");s.style.cssText="width:594px;height:594px;margin:-7px";s.innerHTML=m.flatMap((r,y)=>[...r].map((v,x)=>+v?`<path d="M${x} ${y}h1v1h-1z"/>`:"")).join("")}},m);await p.waitForTimeout(200);return(await p.screenshot()).toString("base64")};
const im={L:await pic(),M:await pic(M)};
// size of the white field in the camera picture, blur, sideways angle
const CASES=[[370,0,0],[185,.6,0],[150,.6,0],[120,.5,0],[100,.5,0],[185,.6,30],[150,.5,45]];
const run=async k=>{const q=await b.newPage({viewport:{width:900,height:600}});for(const[f,bl,an]of CASES){let n=0;const w=f*960/370;for(let i=0;i<8;i++){const r=()=>Math.random();
 await q.setContent(`<body style="margin:0;background:#222;overflow:hidden;perspective:1500px"><img style="position:absolute;left:${450-w*.755+r()}px;top:${300-w*9/32+r()}px;width:${w*(.98+r()*.04)}px;filter:blur(${bl}px);transform-origin:75% 50%;transform:rotateY(${an}deg) rotate(${r()*8-4}deg)" src="data:image/png;base64,${im[k]}">`);await q.evaluate(()=>document.images[0].decode());
 const g=PNG.sync.read(await q.screenshot());for(let i=0;i<g.data.length;i+=4){const n=(r()-.5)*24;for(const c of[0,1,2])g.data[i+c]=Math.max(0,Math.min(255,g.data[i+c]+n))}
 if(jsQR(new Uint8ClampedArray(g.data),g.width,g.height)?.data==want)n++}console.log(k,`field ${f} px, blur ${bl}, angle ${an}: ${n} of 8`)}};
await Promise.all([run("L"),run("M")]);await b.close();
