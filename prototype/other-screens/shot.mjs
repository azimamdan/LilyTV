// PROTOTYPE. node shot.mjs name "hash" ... -> shots at 1920 x 1080
import {execFileSync as x} from "node:child_process";
const d=import.meta.dirname,a=process.argv.slice(2);
for(let i=0;i<a.length;i+=2)x("google-chrome",["--headless=new","--disable-gpu","--no-sandbox","--hide-scrollbars","--window-size=1920,1080","--virtual-time-budget=3000","--screenshot="+(a[i][0]=="/"?a[i]:d+"/shots/"+a[i])+".png",`file://${d}/out/screens.html#bare=1&${a[i+1]}`],{stdio:"ignore"});
