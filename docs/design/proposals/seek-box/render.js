const { chromium } = require('playwright');
const svg=(d,s=28,sw=1.8)=>`<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I={pause:'<path d="M9 6v12M15 6v12"/>',gear:'<path d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"/><circle cx="12" cy="12" r="3"/>',
chapters:'<path d="M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"/>',episodes:'<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/>'};
const credits=[['Visual Effects by NORTHLIGHT VFX',''],['Senior Visual Effects Supervisor','ALEX MORROW'],['Visual Effects Producer','JUNE HARLOW'],['Visual Effects Coordinator','PRIYA DAS'],['CG Supervisor','TOM VALE'],['Compositing Supervisor','NINA ROSS'],['Digital Artists','LEE PARK  •  SAM OKAFOR'],['',''],['Visual Effects by BRIGHTWATER',''],['Visual Effects Supervisor','OWEN BLAKE'],['Visual Effects Producer','MAYA STONE'],['Compositors','RUTH KANE  •  ELI MARSH']];
const credHTML=(scale)=>`<div style="position:absolute;left:0;top:0;width:1920px;height:1080px;background:#000;transform:scale(${scale});transform-origin:0 0">
 <div style="position:absolute;left:0;right:0;top:225px">${credits.map(([a,b])=>b?`<div style="display:flex;justify-content:center;gap:26px;font-size:30px;line-height:39px"><div style="width:600px;text-align:right;color:#c8c8c8;font-weight:300">${a}</div><div style="width:600px;color:#eee;font-weight:600;font-family:Georgia,serif;letter-spacing:.5px">${b}</div></div>`:(a?`<div style="text-align:center;font-size:30px;line-height:39px;color:#d6d6d6;font-weight:300;margin-left:40px">${a}</div>`:`<div style="height:39px"></div>`)).join('')}</div></div>`;
const BE=1418; const KX=140+(BE-140)*(3672/3687);
function screen(withPic){
 const boxW=withPic?340:150, left=Math.min(KX-boxW/2,BE+16-boxW);
 const box=`<div style="position:absolute;left:${left}px;bottom:${1080-905}px;width:${boxW}px;box-sizing:border-box;padding:${withPic?10:10}px 10px 12px;border-radius:16px;background:rgba(22,24,28,.99);box-shadow:0 0 0 1px rgba(255,255,255,.7),0 10px 30px rgba(0,0,0,.6);text-align:center">
  ${withPic?`<div style="position:relative;width:320px;height:180px;border-radius:10px;overflow:hidden;box-shadow:inset 0 0 0 1px #fff">${credHTML(320/1920)}<div style="position:absolute;inset:0;border-radius:10px;box-shadow:inset 0 0 0 1px #fff, inset 0 0 12px rgba(0,0,0,.5)"></div></div>`:''}
  <div style="font-size:36px;font-weight:700;margin-top:${withPic?8:2}px;line-height:44px">1:01:12</div>
  <div style="font-size:21px;color:#C9D3E6;line-height:26px">Credits</div></div>`;
 return `<div style="position:relative;width:1920px;height:1080px;overflow:hidden;background:#000">${credHTML(1)}
 <div style="position:absolute;left:56px;top:122px;font-size:52px;font-weight:800;letter-spacing:1px">HARBOUR LIGHTS</div>
 <div style="position:absolute;left:56px;top:188px;display:flex;align-items:center;gap:10px;font-size:25px;color:#C9D3E6"><span style="border:2px solid #fff;border-radius:7px;padding:0 8px;color:#fff;font-weight:600">15</span>Season 1 · Episode 3 · The Long Tide</div>
 <div style="position:absolute;left:56px;top:232px;font-size:25px;color:#C9D3E6">2025 · 1 h 1 min · Drama · Crime</div>
 <div style="position:absolute;right:76px;top:30px;font-size:34px">16:30</div>
 ${box}
 <div style="position:absolute;left:56px;top:898px;width:60px;height:60px;border-radius:50%;background:rgba(255,255,255,.14);box-shadow:inset 0 0 0 1px rgba(255,255,255,.35);display:flex;align-items:center;justify-content:center">${svg(I.pause,30,3)}</div>
 <div style="position:absolute;left:140px;top:924px;width:${BE-140}px;height:8px;border-radius:4px;background:rgba(255,255,255,.35)"><div style="width:${KX-140}px;height:8px;border-radius:4px;background:#fff"></div></div>
 <div style="position:absolute;left:${KX-15}px;top:913px;width:30px;height:30px;border-radius:50%;background:#fff;box-shadow:0 0 0 3px rgba(0,0,0,.25)"></div>
 <div style="position:absolute;left:1446px;top:910px;font-size:25px;line-height:36px;white-space:nowrap">1:01:12 / 1:01:27 &nbsp;<span style="color:#888">·</span>&nbsp; Ends 16:30</div>
 <div style="position:absolute;left:1804px;top:898px;width:60px;height:60px;border-radius:50%;background:rgba(255,255,255,.14);box-shadow:inset 0 0 0 1px rgba(255,255,255,.35);display:flex;align-items:center;justify-content:center">${svg(I.gear,32,2)}</div>
 <div style="position:absolute;left:72px;top:982px;display:flex;gap:60px;font-size:25px;color:#C9D3E6"><span style="display:flex;gap:12px;align-items:center">${svg(I.chapters,28)}Chapters</span><span style="display:flex;gap:12px;align-items:center">${svg(I.episodes,28)}Episodes</span></div>
 </div>`;
}
(async()=>{
 const html=`<!doctype html><html><head><meta charset="utf-8"><style>body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
 .cap{font-size:30px;color:#ddd;padding:26px 40px 14px} .fr{margin:0 40px 10px;border:2px solid #c8c8c8;width:1920px}</style></head><body style="width:2004px;padding-bottom:30px">
 <div class="cap">1 · Video frames, picture ready</div><div class="fr">${screen(true)}</div>
 <div class="cap">2 · Picture not ready yet (or Seek preview Off)</div><div class="fr">${screen(false)}</div></body></html>`;
 const b=await chromium.launch(); const p=await b.newPage({viewport:{width:2004,height:1200},deviceScaleFactor:1});
 await p.setContent(html); await p.evaluate(()=>document.fonts.ready);
 await p.screenshot({path:'seek-box.png',fullPage:true}); await b.close();
})();
