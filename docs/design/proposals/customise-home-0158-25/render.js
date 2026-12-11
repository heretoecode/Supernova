const { chromium } = require('playwright');
const sv=(d,s=28,sw=1.8)=>`<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I={hist:'<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5M12 7v5l3 2"/>',cal:'<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
book:'<path d="M6 3h12v18l-6-4-6 4z"/>',star:'<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
spark:'<path d="M12 3c.6 4.5 2.5 6.4 7 7-4.5.6-6.4 2.5-7 7-.6-4.5-2.5-6.4-7-7 4.5-.6 6.4-2.5 7-7z"/>',tick:'<path d="M5 12.5l4.5 4.5L19 7.5"/>',plus:'<path d="M12 5v14M5 12h14"/>',
ud:'<path d="M8 9l4-4 4 4M8 15l4 4 4-4"/>',T:'<path d="M5 6h14M12 6v13"/>',shapes:'<circle cx="8" cy="8" r="4"/><rect x="13" y="13" width="7" height="7" rx="1"/><path d="M16 3l4 6h-8z"/>',
tv:'<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 21h8"/>',filt:'<path d="M3 5h18l-7 8v6l-4 2v-8z"/>',sort:'<path d="M4 6h10M4 12h7M4 18h4M17 5v14M14 16l3 3 3-3"/>',ord:'<path d="M7 4v16M4 7l3-3 3 3M17 20V4M14 17l3 3 3-3"/>',
hash:'<path d="M5 9h15M4 15h15M10 3L8 21M16 3l-2 18"/>',sync:'<path d="M20 12a8 8 0 0 1-14 5M4 12a8 8 0 0 1 14-5"/><path d="M18 3v4h-4M6 21v-4h4"/>',
sword:'<path d="M14 4l6 0 0 6-9 9-3-3z"/><path d="M5 19l3-3"/>',compass:'<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',pencil:'<path d="M15 4l5 5L9 20H4v-5z"/>',mask:'<path d="M4 5h16v6a8 8 0 0 1-16 0z"/><path d="M9 10h.01M15 10h.01M9 14c2 1.5 4 1.5 6 0"/>',
shield:'<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><circle cx="12" cy="11" r="2.5"/>',cam:'<rect x="3" y="8" width="13" height="11" rx="2"/><path d="M16 12l5-3v9l-5-3M6 8a3 3 0 1 1 5 0"/>',fam:'<circle cx="8" cy="7" r="3"/><circle cx="16" cy="7" r="3"/><path d="M3 20a5 5 0 0 1 10 0M11 20a5 5 0 0 1 10 0"/>',wand:'<path d="M4 20L16 8M14 4v3M18 6h3M17 10l2 2"/>',
glass:'<path d="M7 3h10M7 21h10M8 3c0 6 8 6 8 12v6M16 3c0 6-8 6-8 12v6"/>',ghost:'<path d="M6 20V10a6 6 0 0 1 12 0v10l-3-2-3 2-3-2z"/><path d="M10 10h.01M14 10h.01"/>',kite:'<path d="M12 3l6 7-6 11-6-11z"/>',music:'<path d="M9 18V5l11-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="17" cy="16" r="3"/>'};
const css=`body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}.cap{font-size:30px;color:#ddd;padding:26px 40px 14px}.fr{margin:0 40px 10px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;background:#16181C}
.bgrow{position:absolute;left:72px;display:flex;gap:40px}.bgc{width:400px;height:225px;border-radius:14px;background:linear-gradient(135deg,#2e3440,#1c2028);box-shadow:inset 0 0 0 1px rgba(255,255,255,.8)}
.dim{position:absolute;inset:0;background:rgba(0,0,0,.55)}
.panel{position:absolute;background:rgba(22,24,28,.99);border-radius:24px;box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);padding:18px}
.h{display:flex;align-items:center;gap:16px;color:#C9D3E6;font-size:22px;margin:14px 6px 8px}.h::before,.h::after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.row{display:flex;align-items:center;gap:18px;padding:12px 18px;border-radius:16px;min-height:62px}.row .t{font-size:25px;font-weight:600}.row .s{font-size:20px;color:#C9D3E6;margin-top:3px}
.row.on{background:#fff;color:#000}.row.on .s{color:#333}.btn{padding:10px 20px;border-radius:12px;font-size:22px;font-weight:600}.row.on .btn.k{background:#000;color:#fff}
.v{margin-left:auto;color:#C9D3E6;font-size:22px}`;
const row=(ic,t,s,extra='',on=false)=>`<div class="row ${on?'on':''}">${sv(I[ic],28)}<div style="flex:1"><div class="t">${t}</div>${s?`<div class="s">${s}</div>`:''}</div>${extra}</div>`;
const bg=`<div style="position:absolute;left:72px;top:34px;display:flex;gap:44px;font-size:27px;color:#C9D3E6"><span style="color:#fff">Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span></div><div style="position:absolute;right:76px;top:34px;font-size:30px;display:flex;gap:44px;color:#C9D3E6"><span>Files</span><span>Search</span><span>Settings</span><span style="color:#fff">17:06</span></div>
<div style="position:absolute;left:72px;top:150px;font-size:30px;font-weight:600">Trending on Trakt · In Your Library</div><div class="bgrow" style="top:210px">${'<div class="bgc"></div>'.repeat(5)}</div>
<div style="position:absolute;left:72px;top:500px;font-size:30px;font-weight:600">Popular on Trakt · In Your Library</div><div class="bgrow" style="top:560px">${'<div class="bgc"></div>'.repeat(5)}</div>
<div style="position:absolute;left:${960-130}px;top:${785+ (1080-785)/2 -38}px;width:260px;height:76px;border-radius:18px;background:#fff;color:#000;display:flex;align-items:center;justify-content:center;gap:14px;font-size:25px;font-weight:600">${sv('<path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',28)}Customise Home</div><div class="dim"></div>`;
const f1=()=>`${bg}<div class="panel" style="right:52px;top:118px;width:730px">
<div class="h">Shown On Home</div>
${row('hist','Continue Watching','Unfinished films and next episodes',`<span style="color:#000">${sv(I.ud,30,2.2)}</span><span class="btn k">Move</span><span class="btn">Hide</span>`,true)}
${row('cal','Recently Added','Newest in your library')}${row('book','Watch Next','Titles you saved for later')}${row('star','Trending on Trakt','In your library')}${row('star','Popular on Trakt','In your library')}
<div class="h">Hidden</div>${row('spark','Because You Watched','Similar titles in your library')}${row('tick','Recently Watched','What you finished last')}
<div style="height:1px;background:rgba(255,255,255,.2);margin:10px 6px"></div>${row('plus','Add a row','')}</div>`;
const names=[['spark','Automatic'],['sword','Action'],['compass','Adventure'],['pencil','Animation'],['mask','Comedy'],['shield','Crime'],['cam','Documentary'],['mask','Drama'],['fam','Family'],['wand','Fantasy'],['glass','History'],['ghost','Horror'],['kite','Kids'],['music','Music'],['star','Mystery'],['tv','News']];
const tile=([ic,n],i)=>`<div style="width:146px;height:124px;border-radius:16px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;font-size:20px;position:relative;${i==0?'background:#fff;color:#000':''}">${sv(I[ic],34)}${n}${i==0?`<span style="position:absolute;right:12px;top:10px">${sv(I.tick,20,2.4)}</span>`:''}</div>`;
const f2=()=>`${bg}
<div class="panel" style="right:52px;top:118px;width:640px;filter:brightness(.45);transform:scale(.96);transform-origin:right top">
${row('T','Row name','',`<span class="v">New row ›</span>`)}${row('shapes','Icon','',`<span class="v">Automatic ›</span>`)}${row('tv','Includes','',`<span class="v">Both</span>`)}${row('filt','Genres','',`<span class="v">Any ›</span>`)}${row('cal','Years','',`<span class="v">Any ›</span>`)}${row('star','Minimum rating','',`<span class="v">Any</span>`)}${row('sort','Sort by','',`<span class="v">Date added ›</span>`)}${row('ord','Order','',`<span class="v">Newest · Oldest</span>`)}${row('hash','Maximum items','',`<span class="v">15</span>`)}${row('sync','Add new titles automatically','',`<span class="v">On</span>`)}</div>
<div class="panel" style="right:96px;top:200px;width:${146*4+12*3}px;padding:22px">
<div style="height:${124*3.5+12*3}px;overflow:hidden;position:relative"><div style="display:grid;grid-template-columns:repeat(4,146px);gap:12px">${names.map(tile).join('')}</div>
<div style="position:absolute;left:0;right:0;bottom:0;height:90px;background:linear-gradient(180deg,rgba(22,24,28,0),rgba(22,24,28,.97) 75%)"></div>
<div style="position:absolute;left:0;right:0;bottom:2px;display:flex;justify-content:center;color:#C9D3E6">${sv('<path d="M6 9l6 6 6-6"/>',30,2)}</div></div></div>`;
(async()=>{const html=`<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body style="width:2004px;padding-bottom:30px">
<div class="cap">1 · Customise Home sized to its content, Continue Watching picked up with Move</div><div class="fr">${f1()}</div>
<div class="cap">2 · Add a row › Icon: a smaller picker that scrolls</div><div class="fr">${f2()}</div></body></html>`;
const b=await chromium.launch();const p=await b.newPage({viewport:{width:2004,height:1200}});await p.setContent(html);await p.evaluate(()=>document.fonts.ready);await p.screenshot({path:'customise-home.png',fullPage:true});await b.close();})();
