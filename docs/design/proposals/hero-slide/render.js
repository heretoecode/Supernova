const { chromium } = require('playwright');
const W=1776,G=40,X0=72,TOP=150,H=820;
const heroes=[
 {t:'HARBOUR LIGHTS',f:'2025 · 6 seasons · Drama · Crime',p:'A harbour town keeps its secrets until a storm washes one ashore.',bg:'linear-gradient(120deg,#0f2a3a 0%,#1d4f6a 45%,#c98b4b 100%)',sun:'#f2c27a'},
 {t:'THE GLASS ORCHARD',f:'2024 · 1 h 52 min · Fantasy · Mystery',p:'An orchard of glass trees appears overnight in a quiet valley.',bg:'linear-gradient(140deg,#16301f 0%,#3f7a4f 50%,#cfe3c2 100%)',sun:'#e9f7e1'},
 {t:'NORTHBOUND',f:'2023 · 2 h 4 min · Thriller',p:'The last train north, one passenger short of a full carriage.',bg:'linear-gradient(110deg,#1a1a2e 0%,#3a2f6b 50%,#a05a8c 100%)',sun:'#ffd1e8'},
 {t:'SALT & IRON',f:'2025 · 2 seasons · Drama · History',p:'Two families, one shipyard, and a century of rivalry.',bg:'linear-gradient(130deg,#2b1a12 0%,#6b3a22 50%,#d9a066 100%)',sun:'#ffe2b8'},
];
const card=(h,i)=>`<div class="card" id="c${i}"><div class="art" style="background:${h.bg}">
 <div style="position:absolute;right:220px;top:120px;width:300px;height:300px;border-radius:50%;background:${h.sun};opacity:.55;filter:blur(6px)"></div>
 <div style="position:absolute;left:0;right:0;bottom:0;height:420px;background:linear-gradient(0deg,rgba(0,0,0,.25),transparent)"></div>
 <div style="position:absolute;right:0;top:0;bottom:0;width:60%;background:repeating-linear-gradient(100deg,rgba(255,255,255,.04) 0 40px,transparent 40px 90px)"></div></div>
 <div class="shade"></div>
 <div class="txt"><div class="logo">${h.t}</div><div class="facts"><span class="badge">15</span>${h.f}</div><div class="plot">${h.p}</div>
 <div class="more" id="m${i}"><svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="5" cy="12" r="1.2"/><circle cx="12" cy="12" r="1.2"/><circle cx="19" cy="12" r="1.2"/></svg>More</div></div></div>`;
const html=`<!doctype html><html><head><meta charset="utf-8"><style>
body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
#wrap{position:relative;width:1920px;height:1160px;}
#scr{position:absolute;left:0;top:0;width:1920px;height:1080px;overflow:hidden;background:#16181C}
.card{position:absolute;top:${TOP}px;width:${W}px;height:${H}px;border-radius:22px;overflow:hidden}
.art{position:absolute;inset:0}
.shade{position:absolute;inset:0;border-radius:22px;box-shadow:inset 0 0 0 1px #fff,inset 0 0 40px rgba(0,0,0,.55);background:linear-gradient(90deg,rgba(10,12,16,.82) 0%,rgba(10,12,16,.35) 45%,transparent 70%)}
.txt{position:absolute;left:72px;bottom:80px;width:760px}
.logo{font-size:84px;font-weight:900;letter-spacing:2px;line-height:1}
.facts{margin-top:22px;font-size:27px;color:#C9D3E6;display:flex;align-items:center;gap:12px}
.badge{border:2px solid #fff;border-radius:7px;padding:0 8px;color:#fff;font-weight:600;font-size:24px}
.plot{margin-top:14px;font-size:27px;line-height:38px;color:#fff}
.more{margin-top:30px;display:inline-flex;align-items:center;gap:12px;height:64px;padding:0 30px;border-radius:32px;font-size:27px;font-weight:600;background:rgba(255,255,255,.14);box-shadow:inset 0 0 0 1px rgba(255,255,255,.4)}
.more.on{background:#fff;color:#000;box-shadow:none}
#bar{position:absolute;left:72px;top:34px;display:flex;gap:14px;font-size:27px}
.tb{padding:10px 24px;border-radius:26px;color:#C9D3E6;position:relative}
.tb.on{background:#fff;color:#000;font-weight:600}
.tb.path::after{content:'';position:absolute;left:24px;right:24px;bottom:-4px;height:3px;border-radius:2px;background:#fff}
#pill{position:absolute;left:96px;top:92px;width:96px;height:5px;border-radius:3px;background:rgba(255,255,255,.25);overflow:hidden}
#pf{height:100%;background:#fff;width:0}
#clock{position:absolute;right:76px;top:36px;font-size:34px}
#dots{position:absolute;top:${TOP+H+22}px;left:0;right:0;display:flex;justify-content:center;gap:22px}
.dot{width:12px;height:12px;border-radius:6px;background:rgba(255,255,255,.35)}
#ad{position:absolute;top:${TOP+H+22}px;height:12px;width:26px;border-radius:6px;background:#fff}
#row{position:absolute;left:72px;top:1030px;font-size:30px;font-weight:600;display:flex;gap:12px;align-items:center}
#cap{position:absolute;left:0;top:1080px;width:1920px;height:80px;display:flex;align-items:center;padding-left:40px;font-size:32px;color:#ddd;background:#2a2c31;box-sizing:border-box}
#edge{position:absolute;inset:0 0 80px 0;box-shadow:inset 0 0 0 2px #c8c8c8;pointer-events:none}
</style></head><body><div id="wrap"><div id="scr">
<div id="bar"><div class="tb" id="tHome">Home</div><div class="tb">Movies</div><div class="tb">TV Shows</div><div class="tb">Files</div><div class="tb">Search</div><div class="tb">Settings</div></div>
<div id="pill"><div id="pf"></div></div><div id="clock">20:14</div>
${[0,1,2,3,4].map(i=>card(heroes[i%4],i)).join('')}
${[-1].map(()=>'').join('')}
<div id="dots">${heroes.map(()=>'<div class="dot"></div>').join('')}</div><div id="ad"></div>
<div id="row">▶ Continue Watching</div>
</div><div id="cap"></div><div id="edge"></div></div>
<script>
window.setState=(s)=>{
 for(let i=0;i<5;i++){const c=document.getElementById('c'+i);const d=i-s.off;
   c.style.left=(${X0}+d*(${W}+${G}))+'px';
   const moving=Math.abs(s.off-Math.round(s.off))>0.001; c.style.opacity=(Math.abs(d)<0.001||moving)?1:(Math.abs(d)<1.5?0:0);
   document.getElementById('m'+i).classList.toggle('on',s.focus==='more');}
 const th=document.getElementById('tHome'); th.classList.toggle('on',s.focus==='home'); th.classList.toggle('path',s.focus==='more');
 document.getElementById('pf').style.width=(s.pill*100)+'%'; document.getElementById('pill').style.opacity=s.focus==='home'?1:0;
 const dots=document.querySelectorAll('.dot'); const r=dots[0].getBoundingClientRect(); const step=34;
 let p=s.off%4; let x=r.left+p*step; if(p>3){x=r.left+3*step-(p-3)*3*step;}
 const ad=document.getElementById('ad'); ad.style.left=(x-7)+'px';
 document.getElementById('cap').textContent=s.cap;
};
</script></body></html>`;
const ease=t=>1-Math.pow(1-t,3);
const ev=[ // [start, from, to]
 [3.0,0,1],[5.2,1,2],[6.6,2,3],[8.0,3,2],[9.4,2,3],[10.8,3,4]];
function state(t){
 let off=0; for(const [s,a,b] of ev){ if(t>=s+0.4) off=b; else if(t>=s){off=a+(b-a)*ease((t-s)/0.4);break;} else break;}
 const focus=t<4.3?'home':'more';
 let pill=0; if(t<3.0) pill=Math.min(1,t/3.0); else if(t<4.3) pill=Math.min(1,(t-3.4)/3.0)*(t>3.4?1:0);
 let cap='Automatic change: the pill fills (8 s, shortened here), then the next hero slides in';
 if(t>=4.0) cap='Down: More is focused';
 if(t>=5.0) cap='Right: the next hero slides in from the right';
 if(t>=7.8) cap='Left: the previous hero slides back in from the left';
 if(t>=9.2) cap='Right again';
 if(t>=10.6) cap='After the last hero: on to the first, same direction';
 if(off>=3.999) off=off; 
 return {off,focus,pill,cap};
}
(async()=>{
 const b=await chromium.launch(); const pg=await b.newPage({viewport:{width:1920,height:1160}});
 await pg.setContent(html); await pg.evaluate(()=>document.fonts.ready);
 const fps=30, T=12.6;
 for(let n=0;n<Math.round(T*fps);n++){ const s=state(n/fps); await pg.evaluate(st=>setState(st),s);
   await pg.screenshot({path:`f/${String(n).padStart(4,'0')}.png`}); }
 await b.close();
})();
