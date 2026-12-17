// R204 (17 Dec 2026): a line above each group in menus and panels. Two frames at 1080p, drawn at 2x.
const { chromium } = require('playwright');
const path = require('path');

const ICON = {
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>',
  play: '<path d="M7 4.5v15l12-7.5z"/>',
  restart: '<path d="M4 12a8 8 0 1 0 2.5-5.8"/><path d="M4 4v4.5h4.5"/><path d="M12 8v4l3 2"/>',
  library: '<path d="M4 4v16M8 4v16M12 4v16M16 5l4 15"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7"/>',
  pencil: '<path d="M4 20l4-1 11-11-3-3L5 16z"/>',
  remove: '<path d="M4 4v16M8 8v12M12 6v14M15 12h6"/>',
  file: '<path d="M6 3h8l4 4v14H6z"/><path d="M9 12h6M9 16h6"/>',
  trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/><path d="M10 11v6M14 11v6"/>',
  cc: '<rect x="3" y="6" width="18" height="12" rx="2"/><path d="M10 10.5a2 2 0 1 0 0 3M16 10.5a2 2 0 1 0 0 3"/>',
  list: '<path d="M8 6h12M8 12h12M8 18h12M4 6h.5M4 12h.5M4 18h.5"/>',
  download: '<path d="M12 4v11M7 10l5 5 5-5M5 20h14"/>',
  timer: '<circle cx="12" cy="13" r="7"/><path d="M12 13V9M10 3h4"/>',
  sub: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M6 11h4M12 11h6M6 15h8M16 15h2"/>',
  aa: '<path d="M3 18l4-11 4 11M4.5 14h5M14 18v-5a2.5 2.5 0 0 1 5 0v5M14 15.5h5"/>',
  palette: '<circle cx="12" cy="12" r="9"/><circle cx="8" cy="10" r="1"/><circle cx="12" cy="7.5" r="1"/><circle cx="16" cy="10" r="1"/>',
  updown: '<path d="M12 3v18M8 7l4-4 4 4M8 17l4 4 4-4"/>',
  outline: '<rect x="4" y="4" width="16" height="16" rx="1" stroke-dasharray="2 2"/><path d="M9 16l3-8 3 8M10 13.5h4"/>',
  hatch: '<rect x="4" y="4" width="16" height="16"/><path d="M4 12l8-8M4 20L20 4M12 20l8-8"/>',
  drop: '<path d="M12 3s6 7 6 11a6 6 0 0 1-12 0c0-4 6-11 6-11z"/>',
  repeat: '<path d="M4 9h13l-3-3M20 15H7l3 3"/>',
  audio: '<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16 9a4 4 0 0 1 0 6"/>',
};
const icon = (n, s = 26) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"
   stroke-linecap="round" stroke-linejoin="round">${ICON[n]}</svg>`;

const css = `
*{box-sizing:border-box;margin:0}
body{width:1920px;height:1080px;overflow:hidden;font-family:Roboto,'Helvetica Neue',Arial,sans-serif;color:#fff;
 background:#000;position:relative}
.speck{position:absolute;inset:0;background-image:radial-gradient(rgba(232,232,232,.18) .6px,transparent .8px),
 radial-gradient(rgba(232,232,232,.10) .6px,transparent .8px);background-size:37px 41px,23px 29px;
 background-position:0 0,11px 7px}
.frame{position:absolute;inset:0;border:2px solid #c8c8c8;pointer-events:none;z-index:50}
.bar{position:absolute;top:18px;left:52px;right:52px;display:flex;gap:46px;font-size:30px;align-items:center;
 height:66px;z-index:2}
.bar .home{background:rgba(255,255,255,.14);border-radius:14px;padding:8px 22px;margin-left:-22px}
.bar .sp{flex:1}
.hero{position:absolute;left:52px;top:112px;width:1816px;height:820px;border-radius:20px;border:1px solid #fff;
 overflow:hidden;background:linear-gradient(115deg,#1d2a33 0%,#3b4a52 35%,#8a6a4a 70%,#c9a36b 100%)}
.hero::after{content:"";position:absolute;inset:0;background:linear-gradient(90deg,rgba(0,0,0,.85),rgba(0,0,0,.1) 60%)}
.sliver{position:absolute;top:112px;height:820px;width:26px;background:linear-gradient(#2e4a3a,#6b5a3a);
 border-radius:0 20px 20px 0}
.ht{position:absolute;left:116px;top:420px;z-index:2;font:900 96px Impact,'Arial Black',sans-serif;
 letter-spacing:1px;color:#e7e2d6}
.facts{position:absolute;left:116px;top:560px;z-index:2;font-size:30px;font-weight:600;display:flex;gap:14px;
 align-items:center}
.badge{border:2px solid #fff;padding:2px 8px;font-weight:600}
.morebtn{position:absolute;left:116px;top:760px;z-index:2;border:2px solid #fff;border-radius:16px;
 padding:20px 26px;font-size:26px;font-weight:600}
.dim{position:absolute;inset:0;background:rgba(0,0,0,.55);z-index:3}
.cw{position:absolute;left:52px;top:990px;font-size:34px;z-index:2;display:flex;gap:16px;align-items:center}
.menu{position:absolute;z-index:4;background:rgba(22,24,28,.99);border:1.5px solid rgba(255,255,255,.7);
 border-radius:20px;box-shadow:0 20px 60px rgba(0,0,0,.7);padding:20px 0}
.row{display:flex;align-items:center;gap:22px;height:72px;margin:0 20px;padding:0 20px;border-radius:14px;
 font-size:28px}
.row.f{background:#f4f5f8;color:#000}
.gh{display:flex;align-items:center;gap:22px;height:58px;margin:0 20px;padding:0 16px;font-size:28px;
 font-weight:600}
.gl{height:0;border-top:1.5px solid #3b3e45;margin:12px 0 8px}
.panel{position:absolute;right:62px;top:60px;width:720px;z-index:4;background:rgba(22,24,28,.99);
 border:1.5px solid rgba(255,255,255,.7);border-radius:20px;box-shadow:0 20px 60px rgba(0,0,0,.6);padding:18px 0 20px}
.tabs{display:flex;gap:28px;padding:0 22px 14px;font-size:30px}
.tabs span{display:flex;gap:12px;align-items:center;padding:8px 18px;border-radius:14px}
.tabs .on{background:rgba(255,255,255,.16)}
.ph{display:flex;align-items:center;gap:20px;height:52px;padding:0 26px;font-size:21px;font-weight:600}
.pr{display:flex;align-items:center;gap:22px;height:53px;margin:0 22px;padding:0 12px;font-size:25px;
 border-bottom:1px solid #25272a}
.pr.last{border-bottom:0}
.pr .v{margin-left:auto;display:flex;align-items:center;gap:22px;font-size:25px}
.pr.off{color:rgba(255,255,255,.4)}
.ar{opacity:.45;font-size:22px}
.sw{width:60px;height:34px;border-radius:17px;background:#2a2d33;position:relative}
.sw::after{content:"";position:absolute;left:5px;top:5px;width:24px;height:24px;border-radius:50%;background:#555a63}
.sw.on{background:#fff}.sw.on::after{left:31px;background:#111}
.dots{display:flex;gap:14px}.dots i{width:30px;height:30px;border-radius:50%;display:block}
.video{position:absolute;inset:0;background:linear-gradient(180deg,#c9d2d8 0%,#a9b3b8 30%,#6f5040 34%,#5a3a2a 70%,#3d2a20 100%)}
`;

const homeMenu = () => `
<div class="speck"></div>
<div class="bar"><span class="home">Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span>
<span class="sp"></span><span>Files</span><span>Search</span><span>Settings</span><span style="margin-left:20px">23:01</span></div>
<div class="sliver" style="left:0;border-radius:0 20px 20px 0"></div>
<div class="sliver" style="right:0;border-radius:20px 0 0 20px;background:linear-gradient(#5a3a2a,#2a3a4a)"></div>
<div class="hero"></div>
<div class="ht">THE LONG HARBOUR</div>
<div class="facts"><span class="badge">15</span><span>2022 · Drama, Crime</span></div>
<div class="morebtn">··· &nbsp;More</div>
<div class="cw">${icon('restart', 34)}Continue Watching</div>
<div class="dim"></div>
<div class="menu" style="left:498px;top:150px;width:600px">
 <div class="row f">${icon('info')}Details</div>
 <div class="gl"></div>
 <div class="gh">${icon('play')}Playback</div>
 <div class="row">${icon('play')}Resume · 57 min left</div>
 <div class="row">${icon('restart')}Play from the start</div>
 <div class="gl"></div>
 <div class="gh">${icon('library')}Library</div>
 <div class="row">${icon('restart')}Remove from Continue Watching</div>
 <div class="row">${icon('check')}Mark as unwatched</div>
 <div class="row">${icon('pencil')}Fix match</div>
 <div class="row">${icon('remove')}Remove from library</div>
 <div class="gl"></div>
 <div class="gh">${icon('file')}Files &amp; media</div>
 <div class="row">${icon('trash')}Delete file</div>
</div>`;

const playerPanel = () => `
<div class="video"></div>
<div class="panel">
 <div class="tabs"><span class="on">${icon('cc', 30)}Subtitles</span><span>${icon('audio', 30)}Audio</span>
 <span>${icon('play', 30)}Playback</span></div>
 <div class="ph">${icon('sub')}Subtitle selection</div>
 <div class="pr">${icon('cc')}Subtitles<span class="v"><span class="sw"></span></span></div>
 <div class="pr">${icon('list')}Subtitle track<span class="v">Off <span>›</span></span></div>
 <div class="pr">${icon('download')}Download subtitles<span class="v"><span>›</span></span></div>
 <div class="pr off last">${icon('timer')}Subtitle delay<span class="v"><span class="ar">‹</span>0 ms<span class="ar">›</span></span></div>
 <div class="gl"></div>
 <div class="ph">${icon('sub')}Subtitle appearance</div>
 <div class="pr">${icon('aa')}Text size<span class="v"><span class="ar">‹</span>Medium<span class="ar">›</span></span></div>
 <div class="pr">${icon('palette')}Text colour<span class="v dots"><i style="background:#fff;outline:3px solid #fff;outline-offset:3px"></i>
 <i style="background:#f5c542"></i><i style="background:#22d3e0"></i><i style="background:#3fbf5a"></i><i style="background:#f06292"></i></span></div>
 <div class="pr">${icon('updown')}Vertical position<span class="v"><span class="ar">‹</span>Raised 5%<span class="ar">›</span></span></div>
 <div class="pr">${icon('outline')}Outline<span class="v"><span class="sw on"></span></span></div>
 <div class="pr">${icon('hatch')}Background<span class="v"><span class="sw"></span></span></div>
 <div class="pr off last">${icon('drop')}Background opacity<span class="v"><span class="ar">‹</span>75%<span class="ar">›</span></span></div>
 <div class="gl"></div>
 <div class="ph">${icon('list')}This show</div>
 <div class="pr last">${icon('repeat')}Remember for this show<span class="v"><span class="sw"></span></span></div>
</div>`;

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 2 });
  const frames = [['01-menu-lines-long-press', homeMenu], ['02-menu-lines-player-panel', playerPanel]];
  for (const [name, body] of frames) {
    await page.setContent(`<html><head><style>${css}</style></head><body>${body()}<div class="frame"></div></body></html>`);
    await page.screenshot({ path: path.join(__dirname, 'tv', name + '.png') });
  }
  await browser.close();
})();
