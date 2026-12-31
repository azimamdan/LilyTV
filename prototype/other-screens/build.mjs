// PROTOTYPE. node build.mjs  -> writes out/screens.html, one file with everything inside
import {readFileSync as r,writeFileSync as w,mkdirSync} from "node:fs";
const d=import.meta.dirname+"/";mkdirSync(d+"out",{recursive:true});
const G=r(d+"../home-screen/proto.src.html","utf8").match(/^const G=.*$/m)[0];
const stills=r(d+"stills.txt","utf8").trim().split("\n");
w(d+"out/screens.html",r(d+"screens.src.html","utf8").replace("@@ATK@@",()=>r(d+"AtkinsonHyperlegibleNext-latin.woff2").toString("base64")).replace("@@G@@",()=>G).replace("@@STILLS@@",()=>JSON.stringify(stills)));
