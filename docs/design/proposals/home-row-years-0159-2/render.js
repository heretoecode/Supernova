// R249 (owner, 18 Dec 2026): Home's row settings get the library's Year list. 01 the library's list exactly
// (Quick Choices, then Your Own Range); 02 the same with the decades kept under their own heading.
// Made-up library figures. Run: FONT_DIR=<dir with roboto-latin-*-normal.woff2> node render.js
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const FD = process.env.FONT_DIR;
const font = w => `@font-face{font-family:R;font-weight:${w};src:url(data:font/woff2;base64,${
  fs.readFileSync(path.join(FD, `roboto-latin-${w}-normal.woff2`)).toString('base64')})}`;

const S = 'fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"';
const I = {
  t: `<svg viewBox="0 0 24 24" ${S}><path d="M5 5h14M12 5v15"/></svg>`,
  icon: `<svg viewBox="0 0 24 24" ${S}><circle cx="7" cy="7" r="3.5"/><rect x="13.5" y="3.5" width="7" height="7"/>
    <path d="M7 13.5l4 7H3z"/><path d="M17 13.5v7M13.5 17h7"/></svg>`,
  tv: `<svg viewBox="0 0 24 24" ${S}><rect x="3" y="4" width="18" height="12" rx="1.5"/><path d="M8 20h8M12 16v4"/></svg>`,
  filter: `<svg viewBox="0 0 24 24" ${S}><path d="M3 4h18l-7 8v7l-4-2v-5z"/></svg>`,
  cal: `<svg viewBox="0 0 24 24" ${S}><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>`,
  star: `<svg viewBox="0 0 24 24" ${S}><path d="M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"/></svg>`,
  sort: `<svg viewBox="0 0 24 24" ${S}><path d="M4 6h10M4 12h7M4 18h4M18 5v14M15 16l3 3 3-3"/></svg>`,
  order: `<svg viewBox="0 0 24 24" ${S}><path d="M8 20V4M5 7l3-3 3 3M16 4v16M13 17l3 3 3-3"/></svg>`,
  hash: `<svg viewBox="0 0 24 24" ${S}><path d="M9 3L7 21M17 3l-2 18M4 9h17M3 15h17"/></svg>`,
  sync: `<svg viewBox="0 0 24 24" ${S}><path d="M20 8a8 8 0 0 0-14-2L4 8M4 4v4h4M4 16a8 8 0 0 0 14 2l2-2M20 20v-4h-4"/></svg>`,
  bin: `<svg viewBox="0 0 24 24" ${S}><path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/></svg>`,
  inf: `<svg viewBox="0 0 24 24" ${S}><path d="M12 12c-2-3-4-4.5-6-4.5a4.5 4.5 0 0 0 0 9c2 0 4-1.5 6-4.5s4-4.5 6-4.5a4.5 4.5 0 0 1 0 9c-2 0-4-1.5-6-4.5z"/></svg>`,
  clock: `<svg viewBox="0 0 24 24" ${S}><path d="M3.5 12a8.5 8.5 0 1 0 2.5-6M3 3v4h4"/><path d="M12 8v4l3 2"/></svg>`,
};

const css = `${[400, 500, 700].map(font).join('')}
*{box-sizing:border-box;margin:0}body{background:#000;font-family:R}
.screen{position:relative;width:1920px;height:1080px;overflow:hidden;background:#000;color:#fff}
.grain{position:absolute;inset:0;background-image:radial-gradient(rgba(255,255,255,.10) .6px,transparent .8px);
  background-size:7px 9px}
.top{position:absolute;top:30px;left:52px;right:52px;display:flex;font-size:32px;gap:46px;opacity:.35}
.top .r{margin-left:auto;display:flex;gap:46px}
.card{position:absolute;width:400px;height:225px;border:1px solid rgba(255,255,255,.5);border-radius:14px;opacity:.28;
  background:linear-gradient(160deg,#3a3f4a,#15171b)}
.head{position:absolute;left:52px;font-size:32px;font-weight:500;opacity:.3}
.dim{position:absolute;inset:0;background:rgba(0,0,0,.45)}
.pop{position:absolute;background:rgba(22,24,28,.99);border:1.5px solid rgba(255,255,255,.7);border-radius:24px;
  box-shadow:0 18px 60px rgba(0,0,0,.8)}
.panel{left:1118px;top:112px;width:732px;padding:14px 20px 22px}
.row{display:flex;align-items:center;height:60px;padding:0 22px;border-radius:14px;font-size:26px;font-weight:500}
.row svg{width:28px;height:28px;margin-right:22px;flex:none}
.row .v{margin-left:auto;color:#C9D3E6;font-weight:400;display:flex;align-items:center}
.row .ch{margin-left:12px;font-size:24px}
.arr{color:rgba(201,211,230,.45);font-size:26px;margin:0 12px}
.row.path{background:rgba(255,255,255,.22)}
.chips{margin-left:auto;display:flex;gap:6px}.chip{padding:8px 20px;border-radius:12px;color:#C9D3E6;font-weight:400}
.chip.on{background:rgba(255,255,255,.14);color:#fff}
.sw{margin-left:auto;width:96px;height:52px;border-radius:26px;background:#fff;position:relative}
.sw:after{content:'';position:absolute;right:6px;top:6px;width:40px;height:40px;border-radius:20px;background:#16181C}
.line{height:1px;background:rgba(255,255,255,.22);margin:14px 22px}
.sub{font-size:20px;color:#C9D3E6;font-weight:400}
.list{left:648px;width:446px;padding:16px 18px}
.gh{display:flex;align-items:center;gap:16px;color:#9AA3B2;font-size:22px;height:54px;padding:0 8px}
.gh:before,.gh:after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.it{display:flex;align-items:center;min-height:62px;padding:10px 20px;border-radius:14px;font-size:26px}
.it svg{width:28px;height:28px;margin-right:20px;flex:none}
.it .tx{display:flex;flex-direction:column}.it .s{font-size:20px;color:#C9D3E6;margin-top:2px}
.it .val{margin-left:auto;display:flex;align-items:center;font-weight:500}
.it.f{background:#fff;color:#000}.it.f .s{color:#3b4250}.it.f .arr{color:#000}
.it .ns{width:48px;flex:none}
.border{position:absolute;inset:0;border:2px solid #D0D0D0;pointer-events:none}`;

function page() {
  let h = '<div class="grain"></div><div class="top"><span>Home</span><span>Movies</span><span>TV Shows</span>'
    + '<span>Documentaries</span><span class="r"><span>Files</span><span>Search</span><span>Settings</span>'
    + '<span>15:49</span></span></div>';
  h += '<div class="head" style="top:150px">Trending on Trakt · In Your Library</div>';
  h += '<div class="head" style="top:630px">Popular on Trakt · In Your Library</div>';
  for (const y of [210, 690])
    for (const x of [52, 492, 932, 1372])
      h += `<div class="card" style="left:${x}px;top:${y}px"></div>`;
  return h + '<div class="dim"></div>';
}

function panel(years) {
  const r = (ic, name, val, cls = '') => `<div class="row ${cls}">${I[ic]}${name}<span class="v">${val}</span></div>`;
  const step = v => `<span class="arr">‹</span>${v}<span class="arr">›</span>`;
  return `<div class="pop panel">
    ${r('t', 'Row name', 'New row<span class="ch">›</span>')}
    ${r('icon', 'Icon', 'Automatic<span class="ch">›</span>')}
    ${r('tv', 'Includes', step('Both'))}
    ${r('filter', 'Genres', 'Any<span class="ch">›</span>')}
    ${r('cal', 'Years', years + '<span class="ch">›</span>', 'path')}
    ${r('star', 'Minimum rating', step('Any'))}
    ${r('sort', 'Sort by', 'Date added<span class="ch">›</span>')}
    <div class="row">${I.order}Order<span class="chips"><span class="chip on">Newest</span><span class="chip">Oldest</span>
      </span></div>
    ${r('hash', 'Maximum items', step('15'))}
    <div class="row">${I.sync}Add new titles automatically<span class="sw"></span></div>
    <div class="line"></div>
    <div class="row" style="height:74px">${I.bin}<span>Delete this row<br><span class="sub">Your videos are never deleted.
      </span></span></div></div>`;
}

function it(icon, label, sub, val, cls = '') {
  const ic = icon ? I[icon] : '<span class="ns"></span>';
  return `<div class="it ${cls}">${ic}<span class="tx">${label}${sub ? `<span class="s">${sub}</span>` : ''}</span>`
    + `<span class="val">${val || ''}</span></div>`;
}
const step = v => `<span class="arr">‹</span>${v}<span class="arr">›</span>`;

function list(decades) {
  let h = '<div class="gh">Quick Choices</div>';
  h += it('inf', 'Any year', '1994 – 2026 · 96 titles');
  h += it('clock', 'Last 5 years', '2022 – 2026 · 41 titles');
  if (decades) {
    h += '<div class="gh">Decades</div>';
    h += it('', '2020s', '38 titles') + it('', '2010s', '33 titles') + it('', '2000s', '17 titles')
      + it('', '1990s', '8 titles');
  }
  h += '<div class="gh">Your Own Range</div>';
  h += it('', 'From', '', step('1994'), 'f');
  h += it('', 'To', '', step('2026'));
  const top = decades ? 132 : 300;
  return `<div class="pop list" style="top:${top}px">${h}</div>`;
}

const FRAMES = [
  ['01-library-list', () => page() + panel('From 1994') + list(false)],
  ['02-with-decades', () => page() + panel('From 1994') + list(true)],
];

(async () => {
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn] of FRAMES) {
    await pg.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body>
      <div class="screen">${fn()}<div class="border"></div></div></body></html>`);
    await pg.evaluate(() => document.fonts.ready);
    await pg.screenshot({ path: path.join(__dirname, 'tv', `${name}.png`) });
  }
  await browser.close();
})();
