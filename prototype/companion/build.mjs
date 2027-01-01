// PROTOTYPE. node build.mjs  -> out/*.html, each one file with everything inside
import {readFileSync as r,writeFileSync as w,mkdirSync} from "node:fs";
const d=import.meta.dirname+"/",f=n=>r(d+n,"utf8");mkdirSync(d+"out",{recursive:true});
const atk=r(d+"AtkinsonHyperlegibleNext-latin.woff2").toString("base64");
// TMDB allows its logo in white. The shape is the original
const logo=(f("tmdb.svg").match(/viewBox="[^"]+"/)[0]),path=f("tmdb.svg").match(/<path[^>]* d="([^"]+)"/)[1];
const css=`@font-face{font-family:Atk;src:url(data:font/woff2;base64,${atk}) format("woff2");font-weight:200 800}\n`+f("phone.css");
const js=f("glyphs.js")+`\nconst TMDB='<svg role="img" aria-label="TMDB" ${logo}><path d="${path}"/></svg>';\n`+f("phone.js");
let ex=n=>{try{return f(n)}catch{return""}};
for(const n of ["variants","phone","states","tv"]){const s=ex(n+".src.html");if(s)w(d+"out/"+n+".html",s.replace("@@CSS@@",()=>css+ex("tv.css")+f("frame.css")).replace("@@JS@@",()=>js+ex("qr.js")+ex("tv.js")+f("frame.js")))}
