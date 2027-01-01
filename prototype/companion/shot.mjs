// PROTOTYPE. node shot.mjs <playwright-core> file.html out.png width [js to run first] [selector]
import {createRequire} from "node:module";
const [,,pw,f,o,w,js,sel]=process.argv,{chromium}=createRequire(import.meta.url)(pw),b=await chromium.launch({executablePath:"/usr/bin/google-chrome",args:["--no-sandbox"]});
const p=await b.newPage({viewport:{width:+w,height:1080},colorScheme:"dark"});p.on("pageerror",e=>console.log(e.message));await p.goto(`file://${import.meta.dirname}/out/${f}`);await p.evaluate("document.fonts.ready");if(js)await p.evaluate(js);await p.waitForTimeout(500);
await(sel?p.locator(sel).first():p).screenshot({path:o,...(sel?{}:{fullPage:true})});await b.close();
