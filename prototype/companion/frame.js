// PROTOTYPE. Frame(el,{w,h,kind}) draws a phone with browser bars, notch and keyboard around the companion.
const KIND={safari:{w:390,h:844,t:50,url:"b",sab:0},small:{w:320,h:568,t:20,url:"b",sab:0},chrome:{w:360,h:720,t:28,url:"t",sab:0},icon:{w:430,h:932,t:0,url:"",sat:54,sab:30}};
function Frame(el,o={}){const k={...KIND[o.kind||"safari"]};el.className="fr";el.style.cssText=`width:${k.w}px;height:${k.h}px`;
 const bar=c=>`<div class="ub ${c}"><span>192.0.2.10</span></div>`;
 el.innerHTML=(k.sat?'<div class="nt"></div>':`<div class="st" style="height:${k.t}px">${k.t>40?'<div class="nt"></div>':""}</div>`)+(k.url=="t"?bar("top"):"")+`<div class="ap"><div></div></div><div class="kb" hidden aria-hidden="true">${["qwertyuiop","asdfghjkl","zxcvbnm"].map(r=>`<p>${[...r].map(c=>`<i>${c}</i>`).join("")}</p>`).join("")}<p><i class="sp"></i></p></div>`+(k.url=="b"?bar("bot"):"");
 const a=el.querySelector(".ap>div");if(k.sat){a.style.setProperty("--sat",k.sat+"px");a.style.setProperty("--sab",k.sab+"px")}
 const ph=Phone(a,o),kb=el.querySelector(".kb"),show=v=>{kb.hidden=!v;el.classList.toggle("typing",v);a.style.setProperty("--sab",v?"0px":(k.sab||0)+"px");if(v)a.querySelector(".fi:focus,.fi")?.scrollIntoView({block:"nearest"})};
 if(o.kb)show(true);else if(!matchMedia("(pointer:coarse)").matches){a.addEventListener("focusin",e=>{if(e.target.matches("input"))show(true)});a.addEventListener("focusout",()=>setTimeout(()=>{if(!a.querySelector("input:focus"))show(false)},120))}
 return ph}
