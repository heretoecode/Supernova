// Refinement build 0.158.19 (4 Dec 2026): the owner's 0.158.18 walkthrough items that need a look before coding.
// 01-02 player controls lower, smaller, time only, title block closed up (P64-P66, P84);
// 03-04 Playback Settings as one outlined box, values on one centre line, filled focus (P67, P68, P86, P87, P69);
// 05-07 a connection's folders, each its own row (P61); 08 the trailer window's plain surround (P76);
// 09 the interface language list: small chevrons, the neutral mark, filled focus (P80, P81, P86).
// 1920 x 1080 for the TV. Made-up titles and names. Run: FONT_DIR=<roboto files> node render.js
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const fontDir = process.env.FONT_DIR;
const OUT = path.join(__dirname, 'tv');

function font(w) {
  const data = fs.readFileSync(path.join(fontDir, `roboto-latin-${w}-normal.woff2`)).toString('base64');
  return `@font-face{font-family:R;font-weight:${w};src:url(data:font/woff2;base64,${data}) format('woff2')}`;
}

function svg(d, s = 28, sw = 1.8) {
  return `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}"
    stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
}

const I = {
  pause: '<path d="M9 6v12M15 6v12"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1'
    + 'M4.9 19.1L7 17M17 7l2.1-2.1"/>',
  chapters: '<path d="M4 6h16M4 12h10M4 18h13"/>',
  episodes: '<rect x="3" y="5" width="18" height="13" rx="2"/><path d="M10 9v5l4-2.5z"/>',
  cc: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 10h4M7 14h7M13 10h4M16 14h1"/>',
  audio: '<path d="M4 9h4l5-4v14l-5-4H4z"/><path d="M16 9a4 4 0 0 1 0 6"/>',
  play: '<path d="M7 4l13 8-13 8z"/>',
  list: '<path d="M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
  dl: '<path d="M12 4v11M7 10l5 5 5-5M5 20h14"/>',
  timer: '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2M9 2h6"/>',
  size: '<path d="M3 18l5-12 5 12M5 14h6"/><path d="M15 18l3-7 3 7M16 16h4"/>',
  palette: '<path d="M12 3a9 9 0 1 0 0 18c1.2 0 1.6-1 1-1.9-.7-1 0-2.1 1.2-2.1H17a4 4 0 0 0 4-4c0-5.5-4-10-9-10z"/>'
    + '<circle cx="7.5" cy="11" r="1"/><circle cx="10" cy="7" r="1"/><circle cx="15" cy="7.5" r="1"/>',
  vpos: '<path d="M12 3v18M8 7l4-4 4 4M8 17l4 4 4-4"/>',
  outline: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M9 16l3-8 3 8M10 13.5h4"/>',
  bg: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M3 15l6-6 5 5 3-3 4 4"/>',
  drop: '<path d="M12 3l6 8a6.5 6.5 0 1 1-12 0z"/>',
  remember: '<path d="M4 8h13l-3-3M20 16H7l3 3"/>',
  chev: '<path d="M9 6l6 6-6 6"/>',
  left: '<path d="M15 6l-6 6 6 6"/>',
  tick: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  device: '<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/>',
  conn: '<rect x="3" y="4" width="18" height="7" rx="2"/><rect x="3" y="13" width="18" height="7" rx="2"/>'
    + '<path d="M7 7.5h.01M7 16.5h.01"/>',
  care: '<path d="M3 12h4l3-7 4 14 3-7h4"/>',
  lib: '<rect x="3" y="4" width="4" height="16" rx="1"/><rect x="9" y="4" width="4" height="16" rx="1"/>'
    + '<path d="M15.5 5.2l3.8-1 3.2 15.4-3.8 1z"/>',
  scan: '<path d="M20 12a8 8 0 1 1-2.3-5.7"/><path d="M20 4v4h-4"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/>',
  text: '<path d="M5 6h14M12 6v13"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"/>',
  folder: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  person: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l8-8M16 7l2 2"/>',
  eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  bookmark: '<path d="M6 3h12v18l-6-4-6 4z"/>',
  pulse: '<path d="M3 12h4l3-6 4 12 3-6h4"/>',
  change: '<path d="M14.5 5.5l4 4L8 20H4v-4z"/>',
  trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
  open: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v1H7l-4 9z"/><path d="M7 10h15l-3 9H3"/>',
  use: '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.8 2.8L16.5 9.5"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
  star: '<path d="M12 3l2 6.5L20.5 12 14 14l-2 7-2-7-6.5-2L10 9.5z"/>',
  cloud: '<path d="M7 18h10a4 4 0 0 0 .6-8A6 6 0 0 0 6 9.5 4.3 4.3 0 0 0 7 18z"/>',
  wifi: '<path d="M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0M12 19.5h.01"/>',
  speed: '<path d="M4 18a8 8 0 1 1 16 0"/><path d="M12 18l4-6"/>',
};

// flags: drawn simply, 40 x 26
const FLAG = {
  uk: `<svg width="40" height="26" viewBox="0 0 60 30"><clipPath id="u"><rect width="60" height="30" rx="3"/></clipPath>
    <g clip-path="url(#u)"><rect width="60" height="30" fill="#012169"/>
    <path d="M0 0l60 30M60 0L0 30" stroke="#fff" stroke-width="6"/>
    <path d="M0 0l60 30M60 0L0 30" stroke="#C8102E" stroke-width="2.5"/>
    <path d="M30 0v30M0 15h60" stroke="#fff" stroke-width="10"/>
    <path d="M30 0v30M0 15h60" stroke="#C8102E" stroke-width="6"/></g></svg>`,
  de: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="3" height=".67" fill="#000"/>'
    + '<rect y=".67" width="3" height=".67" fill="#D00"/><rect y="1.33" width="3" height=".67" fill="#FFCE00"/></svg>',
  es: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="3" height="2" fill="#AA151B"/>'
    + '<rect y=".5" width="3" height="1" fill="#F1BF00"/></svg>',
  fr: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="1" height="2" fill="#0055A4"/>'
    + '<rect x="1" width="1" height="2" fill="#fff"/><rect x="2" width="1" height="2" fill="#EF4135"/></svg>',
  it: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="1" height="2" fill="#009246"/>'
    + '<rect x="1" width="1" height="2" fill="#fff"/><rect x="2" width="1" height="2" fill="#CE2B37"/></svg>',
  nl: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="3" height=".67" fill="#AE1C28"/>'
    + '<rect y=".67" width="3" height=".67" fill="#fff"/><rect y="1.33" width="3" height=".67" fill="#21468B"/></svg>',
  hu: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="3" height=".67" fill="#CE2939"/>'
    + '<rect y=".67" width="3" height=".67" fill="#fff"/><rect y="1.33" width="3" height=".67" fill="#477050"/></svg>',
  lt: '<svg width="40" height="26" viewBox="0 0 3 2"><rect width="3" height=".67" fill="#FDB913"/>'
    + '<rect y=".67" width="3" height=".67" fill="#006A44"/><rect y="1.33" width="3" height=".67" fill="#C1272D"/></svg>',
};
function flag(k) {
  return `<span class="flag">${FLAG[k]}</span>`;
}
// the neutral mark (RULES §9): a flag-shaped soft grey tile; a small sparkle for "follow the system"
function neutral() {
  return `<span class="flag neutral"><svg width="18" height="18" viewBox="0 0 24 24" fill="#fff">
    <path d="M12 2l2.2 7.8L22 12l-7.8 2.2L12 22l-2.2-7.8L2 12l7.8-2.2z"/></svg></span>`;
}

const css = `${[400, 500, 700, 900].map(font).join('')}
*{box-sizing:border-box;margin:0;padding:0}
body{background:#111215;font-family:R,sans-serif;width:1920px;height:1080px;overflow:hidden;color:#fff}
.screen{position:relative;width:1920px;height:1080px;overflow:hidden}
.screen>canvas{position:absolute;left:0;top:0}
.border{position:absolute;inset:0;border:2px solid #c9ccd3;z-index:60}
.video{position:absolute;inset:0;background:
 radial-gradient(ellipse 900px 520px at 62% 42%,#6b5844 0%,rgba(60,48,38,.6) 45%,transparent 75%),
 radial-gradient(ellipse 700px 420px at 24% 72%,#2c4038 0%,transparent 70%),
 radial-gradient(ellipse 600px 500px at 85% 80%,#3a2a24 0%,transparent 70%),#15130f}
.fade{position:absolute;inset:0;background:linear-gradient(180deg,rgba(0,0,0,.62) 0%,rgba(0,0,0,0) 32%,
 rgba(0,0,0,0) 58%,rgba(0,0,0,.78) 100%)}
.flag{display:inline-flex;width:40px;height:26px;border-radius:4px;overflow:hidden;flex:none;
 box-shadow:0 0 0 1px rgba(255,255,255,.18)}
.flag.neutral{background:#5b6170;align-items:center;justify-content:center}
/* title block */
.tb{position:absolute;left:72px;top:52px}
.logo{font-weight:900;font-size:88px;letter-spacing:1px;line-height:88px}
.ep{font-size:34px;font-weight:500;margin-top:24px}
.meta{display:flex;align-items:center;gap:14px;font-size:30px;margin-top:12px;color:#eef1f7}
.age{display:inline-flex;align-items:center;justify-content:center;height:36px;min-width:44px;padding:0 8px;
 border:2px solid #fff;border-radius:8px;font-size:24px;font-weight:700;line-height:1}
.clock{position:absolute;right:72px;top:56px;font-size:34px}
/* controls */
.ctl{position:absolute;left:72px;right:72px;display:flex;align-items:center;gap:26px;height:52px}
.sq{width:52px;height:52px;border-radius:20px;display:flex;align-items:center;justify-content:center;
 background:rgba(0,0,0,.45)}
.sq.f{background:#f4f6fb;color:#0b0d12}
.bar2{flex:1;position:relative;height:6px;border-radius:3px;background:rgba(255,255,255,.28)}
.bar2 .done{position:absolute;left:0;top:0;bottom:0;border-radius:3px;background:#fff}
.bar2 .knob{position:absolute;top:50%;width:30px;height:30px;margin:-15px 0 0 -15px;border-radius:50%;background:#fff;
 box-shadow:0 0 0 6px rgba(255,255,255,.18)}
.times{font-size:30px;white-space:nowrap}
.btn{height:52px;border-radius:20px;padding:0 22px;display:flex;align-items:center;gap:12px;font-size:30px;
 background:rgba(0,0,0,.45)}
.prev{position:absolute;width:320px;height:180px;border-radius:12px;border:1px solid #fff;overflow:hidden;
 background:radial-gradient(ellipse at 40% 40%,#4b6a5a,#1c2723 70%)}
.prev .t{position:absolute;left:16px;bottom:12px;font-size:32px;font-weight:700;text-shadow:0 1px 4px #000}
.tabs{position:absolute;left:72px;display:flex;gap:36px;align-items:center}
.tab{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:12px;font-size:32px;
 position:relative}
.tab.dull::after{content:'';position:absolute;left:22px;right:22px;bottom:-6px;height:2px;
 background:rgba(255,255,255,.35)}
.tab.on{background:#f4f6fb;color:#0b0d12}
.tab.under::after{content:'';position:absolute;left:22px;right:22px;bottom:-6px;height:3px;background:#fff}
.tline{position:absolute;left:72px;right:72px;height:2px;background:linear-gradient(90deg,transparent,
 rgba(255,255,255,.35) 8%,rgba(255,255,255,.35) 92%,transparent)}
.cards{position:absolute;left:72px;display:flex;gap:40px}
.card{width:400px;height:225px;border-radius:14px;position:relative;overflow:hidden;flex:none;
 box-shadow:inset 0 0 0 1px #fff,inset 0 0 18px rgba(0,0,0,.45)}
.card .foot{position:absolute;left:0;right:0;bottom:0;padding:0 18px 14px;
 background:linear-gradient(180deg,transparent,rgba(0,0,0,.78))}
.card .n{font-size:28px;font-weight:500;margin-top:40px}
.card .s{font-size:22px;color:#dfe4ee;margin-top:4px}
.badge{position:absolute;right:14px;top:14px;width:44px;height:44px;border-radius:50%;background:#fff;color:#000;
 display:flex;align-items:center;justify-content:center}
/* panel */
.panel{position:absolute;right:56px;top:56px;width:760px;border-radius:24px;background:rgba(22,24,28,.99);
 box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);padding:18px 22px 22px}
.ptabs{display:flex;gap:14px;margin-bottom:10px}
.ptab{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:12px;font-size:30px;
 position:relative}
.ptab.under::after{content:'';position:absolute;left:22px;right:22px;bottom:-4px;height:3px;background:#fff}
.gh{display:flex;align-items:center;gap:18px;font-size:28px;color:#e6e9f0;height:58px;padding:0 4px}
.gh::before,.gh::after{content:'';flex:1;height:1px;background:rgba(255,255,255,.28)}
.prow{height:62px;border-radius:16px;display:flex;align-items:center;gap:18px;padding:0 18px;font-size:30px}
.prow .lab{flex:1;white-space:nowrap}
.prow .val{display:flex;align-items:center;gap:12px;font-weight:500}
.prow.f{background:#f4f6fb;color:#0b0d12}
.prow.dim{color:rgba(255,255,255,.4)}
.pill{height:34px;padding:0 14px;border-radius:17px;border:1.5px solid currentColor;display:inline-flex;
 align-items:center;font-size:20px;font-weight:500;white-space:nowrap}
.soft{opacity:.45}
.sw{width:60px;height:34px;border-radius:17px;position:relative;background:#f4f6fb}
.sw::after{content:'';position:absolute;top:4px;right:4px;width:26px;height:26px;border-radius:50%;background:#16181c}
.sw.off{background:#4a4e58}
.sw.off::after{right:auto;left:4px;background:#f4f6fb}
.dots{display:flex;gap:12px}
.dot{width:30px;height:30px;border-radius:50%}
.dot.sel{box-shadow:0 0 0 3px #16181c,0 0 0 5px #fff}
.sub{position:absolute;left:0;right:800px;text-align:center;font-size:52px;font-weight:500;
 text-shadow:0 0 4px #000,0 2px 6px #000}
/* stacked list */
.behind{filter:brightness(.45);transform:scale(.96);transform-origin:right top}
.list{position:absolute;z-index:20;border-radius:24px;background:rgba(22,24,28,.99);
 box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 26px 70px rgba(0,0,0,.95);padding:16px}
.lrow{border-radius:16px;display:flex;align-items:center;gap:18px;padding:0 18px;font-size:30px;min-height:72px}
.lrow.f{background:#f4f6fb;color:#0b0d12}
.lrow .main{flex:1;min-width:0}
.lrow .one{display:flex;align-items:center;gap:12px;flex-wrap:nowrap}
.lrow .two{font-size:22px;color:#4b5263;margin-top:6px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.lsep{height:1px;background:rgba(255,255,255,.08);margin:0 18px}
/* app pages */
.topbar{position:absolute;top:0;left:0;right:0;height:84px;display:flex;align-items:center;padding:0 30px;
 font-size:30px;z-index:5}
.topbar span{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center}
.topbar .open{background:rgba(255,255,255,.15);color:rgba(255,255,255,.72)}
.topbar .dotm{padding:0 14px}
.topbar .sp{flex:1}
.ftabs{position:absolute;left:52px;right:52px;top:104px;display:flex;align-items:center;gap:20px;height:56px}
.ftab{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:12px;font-size:30px;
 position:relative}
.ftab.dull::after{content:'';position:absolute;left:22px;right:22px;bottom:-6px;height:2px;
 background:rgba(255,255,255,.55)}
.ftab .cnt{width:30px;height:30px;border-radius:50%;background:#fff;color:#000;font-size:19px;font-weight:700;
 display:flex;align-items:center;justify-content:center}
.ftabs .sp{flex:1}
.fline{position:absolute;left:52px;right:52px;top:170px;height:1px;background:rgba(255,255,255,.14)}
.crumb{position:absolute;left:52px;top:200px;font-size:32px;color:#c9d3e6}
.crumb b{color:#fff;font-weight:500}
.form{position:absolute;left:52px;top:258px;width:940px}
.frow{height:62px;border-radius:16px;display:flex;align-items:center;padding:0 22px;font-size:30px;position:relative}
.frow+.frow::before{content:'';position:absolute;left:22px;right:22px;top:0;height:1px;
 background:rgba(255,255,255,.08)}
.frow.f::before,.frow.f+.frow::before{display:none}
.frow .ic{width:46px;display:flex}
.frow .lab{width:250px;white-space:nowrap}
.frow .val{flex:1;display:flex;align-items:center;gap:14px;min-width:0;white-space:nowrap}
.frow .val .q{color:#c9d3e6;font-size:26px}
.frow.dim{color:rgba(255,255,255,.4)}
.frow.f{background:#f4f6fb;color:#0b0d12}
.frow.f .val .q{color:#4b5263}
.ib{height:44px;padding:0 14px;border-radius:16px;border:1.5px solid currentColor;display:flex;align-items:center;
 gap:8px;font-size:22px;font-weight:500}
.fbtns{display:flex;gap:20px;margin:20px 0 0 22px}
.fbtn{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:12px;font-size:28px}
.answer{white-space:nowrap;margin:14px 0 0 22px;font-size:26px;color:#c9d3e6;line-height:38px}
.answer b{color:#fff;font-weight:500}
.kb{position:absolute;left:1016px;right:52px;top:262px;display:flex;flex-direction:column;gap:12px}
.krow{display:flex;gap:12px}
.key{flex:1;height:64px;border-radius:16px;background:#24272d;display:flex;align-items:center;justify-content:center;
 font-size:30px}
.key.wide{flex:1.6;font-size:24px}
.key.space{flex:2.9}
.help{position:absolute;left:1016px;right:52px;top:750px;font-size:26px;line-height:38px;color:#c9d3e6}
.help b{color:#fff;font-weight:500}
.notice{position:absolute;left:50%;transform:translateX(-50%);bottom:52px;border-radius:24px;
 background:rgba(22,24,28,.99);box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);
 padding:22px 26px 26px;display:flex;align-items:center;gap:24px}
.notice .tx{font-size:28px;white-space:nowrap}
.notice .tx .l2{font-size:24px;color:#c9d3e6;margin-top:6px}
.notice .nb{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;font-size:28px}
.notice .nb.f{background:#f4f6fb;color:#0b0d12}
.notice .time{position:absolute;left:26px;right:26px;bottom:10px;height:3px;border-radius:2px;
 background:rgba(255,255,255,.15)}
.notice .time i{position:absolute;left:0;top:0;bottom:0;width:62%;background:rgba(255,255,255,.6);border-radius:2px}
.brows{position:absolute;left:52px;right:52px;top:322px}
.brow{height:96px;border-radius:16px;display:flex;align-items:center;gap:22px;padding:0 26px;position:relative}
.brow+.brow::before{content:'';position:absolute;left:26px;right:26px;top:0;height:1px;
 background:rgba(255,255,255,.08)}
.brow.f::before,.brow.f+.brow::before{display:none}
.brow.f{background:#f4f6fb;color:#0b0d12}
.brow .nm{font-size:32px}
.brow .l2{font-size:24px;color:#c9d3e6;margin-top:6px}
.brow.f .l2{color:#4b5263}
.brow .mid{flex:1}
.brow .pl{height:44px;padding:0 20px;border-radius:20px;border:1.5px solid currentColor;display:flex;
 align-items:center;font-size:24px;margin-right:30px}
.brow .acts{display:flex;gap:12px}
.where{position:absolute;left:52px;top:262px;font-size:26px;color:#c9d3e6}
`;

function speckle() {
  return `<script>{
  const rng=function(seed){return()=>{seed|=0;seed=seed+0x6D2B79F5|0;let t=Math.imul(seed^seed>>>15,1|seed);
    t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
  const sc=document.querySelector('.screen.sp');if(sc){const cv=document.createElement('canvas');cv.width=1920;
  cv.height=1080;sc.prepend(cv);const g=cv.getContext('2d'),r=rng(20261118),n=1920*1080*20/1000;
  g.fillStyle='#111215';g.fillRect(0,0,1920,1080);for(let i=0;i<n;i++){const x=r()*1920|0,y=r()*1080|0,
  a=r()<1/7?.45:.07+r()*.15;g.fillStyle='rgba(255,255,255,'+a+')';g.fillRect(x,y,1,1)}}}</script>`;
}

// ---------- player ----------
function titleBlock() {
  return `<div class="tb"><div class="logo">THE LONG TIDE</div>
    <div class="ep">Season 1 · Episode 27</div>
    <div class="meta"><span class="age">15</span><span>2024 · 52 min · Drama, Mystery</span></div></div>
    <div class="clock">21:40</div>`;
}

function controls(top, focusBar) {
  const pct = 28;
  return `<div class="ctl" style="top:${top}px">
    <div class="sq">${svg(I.pause, 26, 2.2)}</div>
    <div class="bar2"><div class="done" style="width:${pct}%"></div>
      <div class="knob" style="left:${pct}%;${focusBar ? '' : 'box-shadow:none;width:18px;height:18px;margin:-9px 0 0 -9px'}">
      </div></div>
    <div class="times">14:47 / 52:10 · Ends 22:18</div>
    <div class="btn">${svg(I.gear, 26)}Settings</div></div>`;
}

function f01b() {
  // Seek preview Off: the time alone in a small box over the knob
  const x = 72 + 78 + (1776 - 78 - 26 - 404 - 26 - 172 - 26) * 0.28;
  return `<div class="video"></div><div class="fade"></div>${titleBlock()}
    <div style="position:absolute;left:${x - 62}px;top:832px;width:124px;height:52px;border-radius:20px;
      background:rgba(22,24,28,.99);box-shadow:0 0 0 1px #fff;display:flex;align-items:center;justify-content:center;
      font-size:30px;font-weight:700">14:47</div>
    ${controls(902, true)}
    <div class="tabs" style="top:990px"><div class="tab dull">${svg(I.episodes, 28)}Episodes</div></div>`;
}

function f01() {
  // at rest: the controls on one line near the foot; the Episodes tab waits under it; the strip opens on Down
  return `<div class="video"></div><div class="fade"></div>${titleBlock()}
    <div class="prev" style="left:${72 + 78 + (1776 - 78 - 26 - 404 - 26 - 172 - 26) * 0.28 - 160}px;top:690px">
      <div class="t">14:47</div></div>
    ${controls(902, true)}
    <div class="tabs" style="top:990px"><div class="tab dull">${svg(I.episodes, 28)}Episodes</div></div>`;
}

const EPS = [
  ['Episode 25', 'S1 E25 · 49 min', 'tick', '#4a3a2c'],
  ['Episode 26', 'S1 E26 · 51 min', 'tick', '#2c3e52'],
  ['Episode 27', 'Playing · 37 min left', 'pie', '#3b2a33'],
  ['Episode 28', 'S1 E28 · 50 min', '', '#24403a'],
  ['Episode 29', 'S1 E29 · 53 min', '', '#3e3a26'],
];
function pieBadge() {
  return `<svg width="34" height="34" viewBox="0 0 34 34"><circle cx="17" cy="17" r="15" fill="none" stroke="#000"
    stroke-width="2"/><path d="M17 17V2a15 15 0 0 1 10.6 25.6z" fill="#000"/></svg>`;
}
function f02() {
  // Down from the controls: the strip rises, the controls ride up with it
  const cards = EPS.map(([n, s, b, c]) => `<div class="card" style="background:radial-gradient(ellipse at 50% 40%,
    ${c},#0e0f12 85%)">${b === 'tick' ? `<div class="badge">${svg(I.tick, 26, 2.6)}</div>` : ''}
    ${b === 'pie' ? `<div class="badge">${pieBadge()}</div>` : ''}
    <div class="foot"><div class="n">${n}</div><div class="s">${s}</div></div></div>`).join('');
  return `<div class="video"></div><div class="fade" style="background:linear-gradient(180deg,rgba(0,0,0,.62) 0%,
    rgba(0,0,0,0) 30%,rgba(0,0,0,.35) 50%,rgba(0,0,0,.85) 100%)"></div>${titleBlock()}
    ${controls(640, false)}
    <div class="tabs" style="top:728px"><div class="tab on">${svg(I.episodes, 28)}Episodes</div></div>
    <div class="tline" style="top:796px"></div>
    <div class="cards" style="top:826px">${cards}</div>`;
}

function panelTabs(open) {
  const t = [['cc', 'Subtitles'], ['audio', 'Audio'], ['play', 'Playback']];
  return `<div class="ptabs">${t.map(([i, n]) => `<div class="ptab ${n === open ? 'under' : ''}">
    ${svg(I[i], 28)}${n}</div>`).join('')}</div>`;
}
function prow(icon, lab, val, cls = '') {
  return `<div class="prow ${cls}">${svg(I[icon], 28)}<div class="lab">${lab}</div><div class="val">${val}</div></div>`;
}
function stepper(v, focused) {
  return `<span class="${focused ? '' : 'soft'}">${svg(I.left, 26, 2.2)}</span><span>${v}</span>
    <span class="${focused ? '' : 'soft'}">${svg(I.chev, 26, 2.2)}</span>`;
}
function subtitlePanel(focus) {
  const f = (k) => (focus === k ? 'f' : '');
  return `<div class="panel">${panelTabs('Subtitles')}
    <div class="gh">Subtitle Selection</div>
    ${prow('cc', 'Subtitles', '<div class="sw"></div>')}
    ${prow('list', 'Subtitle track', `${flag('uk')}<span>English</span><span class="pill">Original</span>
      <span class="pill">SDH</span>${svg(I.chev, 26, 2.2)}`, f('track'))}
    ${prow('dl', 'Download subtitles', svg(I.chev, 26, 2.2), f('dl'))}
    ${prow('timer', 'Subtitle delay', '<span>−</span><span>0 ms</span><span>+</span>')}
    <div class="gh">Subtitle Appearance</div>
    ${prow('size', 'Text size', stepper('Medium', false))}
    ${prow('palette', 'Text colour', `<div class="dots"><div class="dot sel" style="background:#fff"></div>
      <div class="dot" style="background:#f5c542"></div><div class="dot" style="background:#3fd3e0"></div>
      <div class="dot" style="background:#4cc75a"></div><div class="dot" style="background:#ef6fa0"></div></div>`)}
    ${prow('vpos', 'Vertical position', '<span>−</span><span>Raised 5%</span><span>+</span>')}
    ${prow('outline', 'Outline', '<div class="sw"></div>')}
    ${prow('bg', 'Background', '<div class="sw off"></div>')}
    ${prow('drop', 'Background opacity', stepper('75%', false), 'dim')}
    <div class="gh">This Show</div>
    ${prow('remember', 'Remember for this show', '<div class="sw off"></div>')}</div>`;
}
function f03() {
  return `<div class="video"></div>${subtitlePanel('track')}
    <div class="sub" style="top:900px">and cross the water before the tide turns.</div>`;
}

function f04() {
  const res = [
    ['Best match', 'Matches your file', '', '18,402 downloads', 'The.Long.Tide.S01E27.1080p.WEB-DL.DDP5.1.H.264-NTb'],
    ['', 'Matches your file', 'SDH', '6,115 downloads', ''],
    ['', '', '', '2,930 downloads', ''],
    ['', '', 'Forced', '412 downloads', ''],
  ];
  const rows = res.map(([b, m, s, d, rel], i) => {
    const pills = [b, m, s, d].filter(Boolean).map(p => `<span class="pill">${p}</span>`).join('');
    return `${i ? '<div class="lsep"></div>' : ''}<div class="lrow ${i === 0 ? 'f' : ''}"
      style="${i === 0 ? 'min-height:104px' : ''}">${flag('uk')}<div class="main">
      <div class="one"><span style="font-weight:500">The Long Tide · S1 E27</span>${pills}</div>
      ${rel ? `<div class="two">${rel}</div>` : ''}</div>${svg(I.dl, 28)}</div>`;
  }).join('');
  return `<div class="video"></div><div class="behind">${subtitlePanel('dl')}</div>
    <div class="list" style="right:104px;top:250px;width:1040px">
      <div class="lrow">${svg(I.globe, 28)}<div class="main">Language</div>
        ${svg(I.left, 26, 2.2)}<span style="font-weight:500">English</span>${svg(I.chev, 26, 2.2)}</div>
      <div class="lsep"></div>${rows}</div>
    <div class="sub" style="top:900px">and cross the water before the tide turns.</div>`;
}

// ---------- Files › Connections › Edit ----------
function topbar(open) {
  const items = ['Files', 'Search', 'Settings'].map(n => `<span class="${n === open ? 'open' : ''}">${n}</span>`);
  return `<div class="topbar"><span>Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span>
    <span class="sp"></span><span class="dotm">●</span>${items.join('')}<span>18:40</span></div>`;
}
function filesTabs() {
  return `<div class="ftabs"><div class="ftab">${svg(I.device, 30)}This Device</div>
    <div class="ftab dull">${svg(I.conn, 30)}Connections</div>
    <div class="ftab">${svg(I.care, 30)}Library Care<span class="cnt">5</span></div>
    <div class="ftab">${svg(I.lib, 30)}Your Library</div><div class="sp"></div>
    <div class="ftab">Scan library ${svg(I.scan, 28)}</div></div><div class="fline"></div>`;
}
const KEYS = [['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'], ['q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'],
  ['a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l', '/'], ['⇧', 'z', 'x', 'c', 'v', 'b', 'n', 'm', '.', '@']];
function keyboard() {
  const rows = KEYS.map(r => `<div class="krow">${r.map(k => `<div class="key">${k}</div>`).join('')}</div>`);
  return `<div class="kb">${rows.join('')}<div class="krow"><div class="key wide">#+=</div>
    <div class="key wide">${svg('<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>', 28)}</div><div class="key space">Space</div><div class="key wide">⌫</div>
    <div class="key wide">Clear</div></div><div class="krow"><div class="key">Done</div><div class="key">Cancel</div>
    </div></div>`;
}
function frow(icon, lab, val, cls = '') {
  return `<div class="frow ${cls}"><span class="ic">${svg(I[icon], 28)}</span><span class="lab">${lab}</span>
    <span class="val">${val}</span></div>`;
}
function editForm(state, extra = '') {
  const second = state === 'removed' ? '' : frow('folder', '', `<span>/media2</span>
      <span class="q">· empty</span><span style="flex:1"></span>
      <span class="ib">${svg(I.change, 22)}Change</span><span class="ib">${svg(I.trash, 22)}Remove</span>`, 'f');
  const firstFocus = state === 'removed' ? 'f' : '';
  const firstBtns = state === 'removed' ? `<span style="flex:1"></span><span class="ib">${svg(I.change, 22)}Change</span>
      <span class="ib">${svg(I.trash, 22)}Remove</span>` : '';
  const answer = state === 'removed'
    ? '<b>✓ Connected</b> · /media: 179 videos'
    : '<b>✓ Connected</b> · /media: 179 videos · <b>/media2: empty</b>, nothing to play';
  return `<div class="form">
    ${frow('conn', 'Type', `<span>SFTP</span><span style="flex:1"></span>${svg(I.chev, 26, 2)}`)}
    ${frow('shield', 'Encryption', '<span>Always on with SFTP</span>', 'dim')}
    ${frow('text', 'Name', 'Seedbox')}
    ${frow('globe', 'Address', 'seedbox.example.net')}
    ${frow('folder', 'Folders', `<span>/media</span><span class="q">· 179 videos</span>${firstBtns}`,
      firstFocus)}
    ${second}
    ${frow('plus', 'Add a folder', '')}
    ${frow('person', 'Username', 'alex')}
    ${frow('key', 'Password', `<span>••••••••••</span><span style="flex:1"></span>${svg(I.eye, 28)}`)}
    ${frow('bookmark', 'Remember password', '<span style="flex:1"></span><div class="sw"></div>')}
    ${extra}
    <div class="fbtns"><div class="fbtn">${svg(I.pulse, 26)}Test connection</div>
      <div class="fbtn">${svg(I.tick, 26)}Save</div></div>
    <div class="answer">${answer}</div></div>`;
}
function editPage(state) {
  return `${topbar('Files')}${filesTabs()}
    <div class="crumb">Connections › <b>Edit · Seedbox</b></div>${editForm(state)}${keyboard()}
    <div class="help"><b>SFTP:</b> a computer or server you sign in to over SSH.<br>Each folder is looked in on its
    own; Add a folder for another one.<br>Back leaves without saving.</div>`;
}
function f05() {
  return editPage('two');
}
function f06() {
  return `${editPage('removed')}<div class="notice">${svg(I.folder, 34)}<div class="tx">
    /media2 removed from Seedbox<div class="l2">It was empty, so nothing leaves your library. Nothing is deleted on the server.</div></div><div class="nb f">Understood</div><div class="nb">Undo</div>
    <div class="time"><i></i></div></div>`;
}
function f07() {
  const rows = [
    ['media', 'Folder · 179 videos · 1.4 TB', 'In this connection', false],
    ['media2', 'Folder · empty', 'In this connection', false],
    ['downloads', 'Folder · 12 videos · 61.2 GB', '', true],
    ['incoming', 'Folder · 3 videos · 9.8 GB', '', false],
    ['scripts', 'Folder · no videos', '', false],
  ];
  const out = rows.map(([n, l, p, f]) => `<div class="brow ${f ? 'f' : ''}">${svg(I.folder, 34)}
    <div class="mid"><div class="nm">${n}</div><div class="l2">${l}</div></div>
    ${p ? `<div class="pl">${p}</div>` : ''}
    ${f ? `<div class="acts"><span class="ib">${svg(I.open, 22)}Open</span>
      <span class="ib">${svg(I.use, 22)}Use this folder</span></div>` : ''}
    ${svg(I.chev, 28, 2)}</div>`).join('');
  return `${topbar('Files')}${filesTabs()}
    <div class="crumb">Connections › Edit · Seedbox › <b>Choose a folder</b></div>
    <div class="where">On Seedbox: /home/alex</div><div class="brows">${out}</div>`;
}

// ---------- Details › Extras › trailer window ----------
function f08() {
  const page = `<div style="position:absolute;inset:0">${topbar('')}
    <div style="position:absolute;left:52px;right:52px;top:96px;height:560px;border-radius:24px;
      background:radial-gradient(ellipse at 70% 40%,#3d4a5c,#14171c 75%);box-shadow:inset 0 0 0 1px #fff"></div>
    <div style="position:absolute;left:96px;top:420px;font-size:80px;font-weight:900">THE LONG TIDE</div>
    <div style="position:absolute;left:52px;top:700px;display:flex;gap:40px;font-size:30px">
      <span>Details</span><span>Episodes</span><span style="border-bottom:3px solid #fff">Extras</span>
      <span>More Like This</span></div>
    <div style="position:absolute;left:52px;top:800px;width:400px;height:225px;border-radius:14px;
      background:radial-gradient(ellipse at 40% 40%,#5a4a3a,#16130f 80%);box-shadow:inset 0 0 0 1px #fff"></div></div>`;
  return `${page}<div style="position:absolute;inset:0;background:rgba(0,0,0,.72);z-index:6"></div>
    <div style="position:absolute;z-index:7;left:340px;top:150px;width:1240px;height:698px;border-radius:18px;overflow:hidden;
      box-shadow:0 0 0 1px #fff,0 18px 48px rgba(0,0,0,.85);background:radial-gradient(ellipse 700px 420px at 55% 45%,
      #5c6f86 0%,#2a3646 45%,#0e1218 85%)">
      <div class="sub" style="top:600px;font-size:40px;right:0">The tide doesn't wait for anyone.</div></div>`;
}

// ---------- Settings › System › Interface language ----------
function f09() {
  const langs = [
    ['neutral', 'System', false, true],
    ['de', 'Deutsch'], ['uk', 'English'], ['es', 'español'], ['fr', 'français'], ['it', 'italiano'],
    ['lt', 'lietuvių (Lietuva)'], ['hu', 'magyar (Magyarország)'], ['nl', 'Nederlands'],
  ];
  const rows = langs.map(([k, n, , chosen], i) => `<div class="lrow ${i === 0 ? 'f' : ''}" style="min-height:76px">
    ${k === 'neutral' ? neutral() : flag(k)}<div class="main">${n}</div>
    ${chosen ? svg(I.tick, 30, 2.4) : ''}</div>`).join('');
  const settingsRows = [
    ['globe', 'Interface language', 'System', true],
    ['', '', '', false],
  ];
  void settingsRows;
  const page = `${topbar('Settings')}
    <div class="ftabs" style="top:104px">
      <div class="ftab">${svg(I.play, 28)}Playback</div><div class="ftab">${svg(I.audio, 28)}Audio</div>
      <div class="ftab">${svg(I.cc, 28)}Subtitles</div><div class="ftab">${svg(I.lib, 28)}Library</div>
      <div class="ftab">${svg(I.wifi, 28)}Services</div><div class="ftab dull">${svg(I.gear, 28)}System</div>
      <div class="ftab">${svg(I.info, 28)}About</div></div>
    <div style="position:absolute;left:52px;top:222px;display:flex;align-items:center;gap:16px;font-size:32px;
      font-weight:500">${svg(I.gear, 30)}General</div>
    <div style="position:absolute;left:52px;width:1260px;top:276px">
      <div class="brow" style="box-shadow:inset 0 0 0 2px rgba(255,255,255,.55)">${svg(I.globe, 32)}<div class="mid">
        <div class="nm">Interface language</div><div class="l2">Language of Supernova's menus and labels</div></div>
        <div style="font-size:30px;margin-right:12px">System</div>${svg(I.chev, 28, 2)}</div>
    </div>
    <div style="position:absolute;left:52px;top:440px;display:flex;align-items:center;gap:16px;font-size:32px;
      font-weight:500">${svg(I.folder, 30)}Backup</div>
    <div style="position:absolute;left:52px;width:1260px;top:494px">
      <div class="brow">${svg(I.list, 32)}<div class="mid"><div class="nm">What to back up</div>
        <div class="l2">Everything, settings only, or the groups you choose</div></div></div>
      <div class="brow">${svg(I.timer, 32)}<div class="mid"><div class="nm">Back up automatically</div>
        <div class="l2">Keeps the last five; never removes a backup you made</div></div></div>
      <div class="brow">${svg(I.folder, 32)}<div class="mid"><div class="nm">Backups folder</div>
        <div class="l2">Download › Supernova › Backups</div></div></div>
      <div class="brow">${svg(I.cloud, 32)}<div class="mid"><div class="nm">Back up now</div>
        <div class="l2">Last: today 01:10</div></div></div></div>`;
  const chevUp = `<div style="height:36px;display:flex;justify-content:center;align-items:center;
    color:rgba(255,255,255,.85)">${svg('<path d="M6 15l6-6 6 6"/>', 30, 2.4)}</div>`;
  const chevDown = chevUp.replace('M6 15l6-6 6 6', 'M6 9l6 6 6-6');
  return `${page}<div class="list" style="right:52px;top:110px;width:560px;padding:16px">
    <div class="lrow" style="min-height:72px">${svg(I.search, 30)}<div class="main" style="color:#c9d3e6">
      Search interface languages</div></div>
    <div style="position:relative">${rows}
      <div style="position:absolute;left:0;right:0;bottom:0;height:76px;background:linear-gradient(180deg,
        rgba(22,24,28,0),rgba(22,24,28,.97) 70%)"></div>
      <div style="position:absolute;left:0;right:0;bottom:0">${chevDown}</div></div></div>`;
}

const FRAMES = [
  ['01-player-controls', f01, false], ['01b-player-controls-time-only', f01b, false], ['02-player-episodes-open', f02, false],
  ['03-panel-subtitles', f03, false], ['04-download-subtitles', f04, false],
  ['05-connection-folders', f05, true], ['06-folder-removed-undo', f06, true],
  ['07-choose-a-folder', f07, true], ['08-trailer-window', f08, true],
  ['09-interface-language', f09, true],
];

module.exports = { css, svg, I, speckle, topbar, filesTabs, frow, editForm, keyboard };

if (require.main === module) (async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn, sp] of FRAMES) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body>
      <div class="screen ${sp ? 'sp' : ''}">${fn()}<div class="border"></div></div>${speckle()}</body></html>`;
    await pg.setContent(html);
    await pg.evaluate(() => document.fonts.ready);
    await pg.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await browser.close();
})();
