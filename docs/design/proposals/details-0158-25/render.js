// Details review 0.158.25: Reception always five rows, level with its neighbours; Artwork panel scrolling.
// Made-up title, people and figures. Run: NODE_PATH=$(npm root -g) node render.js, writes tv/*.png
const { chromium } = require('playwright');
const sv = (d, s = 28, sw = 1.8) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" ` +
  `stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I = {
  star: '<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1' +
    'M4.9 19.1L7 17M17 7l2.1-2.1"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>', play: '<path d="M7 4l13 8-13 8z"/>',
  spark: '<path d="M12 3l2 7 7 2-7 2-2 7-2-7-7-2 7-2z"/>', up: '<path d="M6 15l6-6 6 6"/>', dn: '<path d="M6 9l6 6 6-6"/>',
  trophy: '<path d="M7 4h10v5a5 5 0 0 1-10 0zM7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3M12 14v4M8 21h8M9 18h6"/>',
};
const speck = (() => {
  let s = 11, out = [];
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  for (let i = 0; i < 900; i++) {
    const a = rnd() < 0.14 ? 0.45 : 0.07 + rnd() * 0.15;
    out.push(`<i style="left:${(rnd() * 1920) | 0}px;top:${(rnd() * 1080) | 0}px;opacity:${a.toFixed(2)}"></i>`);
  }
  return out.join('');
})();
const css = `body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
.fr{margin:20px 40px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;
background:#111215}
.sp i{position:absolute;width:1px;height:1px;background:#fff}
.a{position:absolute}
.top{left:56px;right:56px;top:16px;height:56px;display:flex;align-items:center;gap:44px;font-size:30px;z-index:3}
.top .on{background:rgba(255,255,255,.14);padding:6px 22px;border-radius:14px}
.hd{display:flex;align-items:center;gap:14px;font-size:26px;font-weight:600}
.r{display:flex;align-items:center;height:37px;border-bottom:1px solid rgba(255,255,255,.07);font-size:20px}
.r .l{color:#C9D3E6}.r .v{margin-left:auto;font-weight:600}.r .u{margin-left:auto;color:#8f97a6}
.rec{display:flex;align-items:center;gap:22px;border-bottom:1px solid rgba(255,255,255,.07);font-size:23px}
.rec .big{font-weight:600;font-size:24px}.rec .sm{color:#C9D3E6;font-size:19px}.rec .u{color:#8f97a6;font-size:22px}
.logo{width:72px;display:flex;justify-content:center;flex:none}
.tabs{left:76px;top:212px;display:flex;gap:44px;font-size:30px}
.tabs span{display:flex;gap:12px;align-items:center;padding:8px 20px;border-radius:14px}
.tabs .on{background:#fff;color:#000}
.panel{position:absolute;background:rgba(22,24,28,.99);border-radius:24px;
box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);overflow:hidden}
.th{border-radius:10px;box-shadow:inset 0 0 0 1px #fff;position:absolute}
.chip{padding:8px 20px;border-radius:12px;font-size:24px}
`;
const top = (on) => `<div class="sp">${speck}</div><div class="a top">` +
  ['Home', 'Movies', 'TV Shows', 'Documentaries'].map((t) => `<span class="${t === on ? 'on' : ''}">${t}</span>`).join('') +
  '<span style="margin-left:auto">Files</span><span>Search</span><span>Settings</span><span>11:43</span></div>';
const grad = (h, l) => `linear-gradient(160deg,hsl(${h} 45% ${l}%),hsl(${h + 30} 40% ${l / 3}%))`;

// Frame 1: the Details tab, Reception five rows, level with the two columns beside it
const key = [['Released', '22 October 2026'], ['Runtime', '1 h 54 min'], ['Directed by', 'Ruth Kane'],
  ['Written by', 'Tomas Adair'], ['Genres', 'Animation, Fantasy, Adventure'], ['Studio', 'Ironbridge Pictures'],
  ['Country', 'United Kingdom'], ['Language', 'English'], ['Original title', 'Hollow Green'], ['Budget', '$60 million']];
const tech = [['Resolution', '1920 × 800'], ['Video', 'H.264'], ['HDR', 'None'], ['Frame rate', '24.000 fps'],
  ['Audio', 'AAC · 5.1 · 48000 Hz'], ['Audio languages', 'English'], ['Subtitles', 'Unknown'], ['Size', '2.3 GB'],
  ['File', 'Hollow Green (2026).mp4'], ['Location', 'Seedbox › Movies']];
const col = (x, ic, head, rows) => `<div class="a" style="left:${x}px;top:300px;width:560px">
<div class="hd">${sv(I[ic], 28)}${head}</div><div style="margin-top:22px">` +
  rows.map(([l, v]) => `<div class="r"><span class="l">${l}</span><span class="${v === 'Unknown' ? 'u' : 'v'}">${v}</span>` +
  '</div>').join('') + '</div></div>';
const imdb = '<div style="background:#f5c518;color:#000;font-weight:800;font-size:15px;padding:6px 8px;border-radius:4px">IMDb</div>';
const tom = '<div style="width:34px;height:34px;border-radius:50%;background:#e8362a"></div>';
const meta = '<div style="width:34px;height:34px;border-radius:50%;border:4px solid #f2c118;box-sizing:border-box"></div>';
const tmdb = '<div style="color:#21b4e2;font-weight:800;font-size:22px">TMDB</div>';
const recRows = [[imdb, '<span class="big">7.9/10</span><span class="sm">8.2K votes</span>'],
  [tom, '<span class="big">94%</span><span class="sm">Tomatometer</span>'],
  [meta, '<span class="u">Unavailable</span>'],
  [tmdb, '<span class="big">7.6/10</span><span class="sm">212 votes</span>'],
  [`<div style="color:#e0b84a">${sv(I.trophy, 34)}</div>`, '<span class="u">Unavailable</span>']];
const rec = `<div class="a" style="left:96px;top:300px;width:520px">
<div class="hd">${sv(I.star, 28)}Reception</div><div style="margin-top:22px">` +
  recRows.map(([lg, v]) => `<div class="rec" style="height:74px"><div class="logo">${lg}</div>${v}</div>`).join('') +
  '</div></div>';
const people = (x0, head, names) => `<div class="a" style="left:${x0}px;top:790px"><div class="hd">${sv(I.list, 28)}${head}</div>` +
  '<div style="display:flex;gap:14px;margin-top:20px">' + names.map((n, i) => `<div style="width:112px">` +
  `<div style="height:168px;border-radius:8px;box-shadow:inset 0 0 0 1px #fff;background:${grad(20 + i * 40, 30)}"></div>` +
  `<div style="font-size:17px;margin-top:8px">${n}</div></div>`).join('') + '</div></div>';
const castRow = people(96, 'Cast', ['Ada Finch', 'Leo Marsh', 'Iris Vale', 'Sam Orme', 'June Hart', 'Ned Pike', 'Kit Rowe']) +
  people(1000, 'Crew', ['Ruth Kane', 'Tomas Adair', 'Mo Lister', 'Eve Corrie', 'Bo Grant', 'Hal Dunn', 'Pip Shaw']);
const f1 = top('Movies') +
  `<div class="a" style="left:52px;top:-700px;width:1816px;height:820px;border-radius:24px;background:${grad(90, 22)};` +
  'filter:blur(14px) brightness(.45)"></div>' +
  `<div class="a tabs"><span class="on">${sv(I.info)}Details</span><span>${sv(I.play)}Extras</span>` +
  `<span>${sv(I.spark)}More Like This</span></div>` +
  '<div class="a" style="left:76px;right:76px;top:282px;height:2px;background:rgba(255,255,255,.3)"></div>' +
  rec + col(676, 'list', 'Key information', key) + col(1288, 'gear', 'Technical information', tech) +
  castRow;

// Frame 2: the Artwork panel scrolled: For row fixed, pictures pass under it, fades with arrows, no labels
let cards = '';
const hues = [[30, 40], [200, 35], [330, 30], [140, 28], [45, 50], [260, 32], [10, 40], [180, 30], [90, 35]];
for (let i = 0; i < 9; i++) {
  const x = 40 + (i % 3) * 226;
  const y = -170 + Math.floor(i / 3) * 346;
  const ring = i === 4 ? 'box-shadow:0 0 0 4px #fff;' : '';
  cards += `<div class="th" style="left:${x}px;top:${y}px;width:204px;height:306px;background:${grad(...hues[i])};${ring}">` +
    `${i === 0 ? '<div style="position:absolute;right:10px;top:10px;width:40px;height:40px;border-radius:50%;' +
    'background:#fff;color:#000;display:flex;align-items:center;justify-content:center">' + sv('<path d="M5 12.5l4.5 4.5L19 7.5"/>', 26, 2.4) + '</div>' : ''}</div>`;
}
const f2 = top('Movies') +
  `<div class="a" style="left:52px;top:112px;width:1816px;height:820px;border-radius:24px;background:${grad(90, 30)};` +
  'box-shadow:inset 0 0 0 1px #fff"></div>' +
  '<div class="a" style="left:120px;top:560px;font-size:84px;font-weight:800;letter-spacing:2px">HOLLOW GREEN</div>' +
  `<div class="panel" style="left:1110px;top:112px;width:740px;height:830px">
  <div class="a" style="left:0;right:0;top:0;bottom:0;overflow:hidden">
   <div class="a" style="left:0;right:0;top:118px;bottom:0;overflow:hidden">${cards}</div>
   <div class="a" style="left:0;right:0;top:118px;height:90px;background:linear-gradient(rgba(22,24,28,1),rgba(22,24,28,0))"></div>
   <div class="a" style="left:0;right:0;bottom:0;height:90px;background:linear-gradient(rgba(22,24,28,0),rgba(22,24,28,1))"></div>
   <div class="a" style="left:345px;top:124px;color:#C9D3E6">${sv(I.up, 34, 2.2)}</div>
   <div class="a" style="left:345px;bottom:12px;color:#C9D3E6">${sv(I.dn, 34, 2.2)}</div>
   <div class="a" style="left:0;right:0;top:0;height:118px;background:rgba(22,24,28,1);display:flex;align-items:center;
   gap:14px;padding:0 34px;font-size:24px"><span style="color:#C9D3E6;margin-right:10px">For</span>
   <span class="chip">Hero and rows</span><span class="chip" style="background:rgba(255,255,255,.18)">Library page</span></div>
  </div></div>`;

const frames = [['01-reception-five-rows', f1], ['02-artwork-scrolling', f2]];
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 2004, height: 1124 }, deviceScaleFactor: 1 });
  for (const [n, h] of frames) {
    await p.setContent(`<style>${css}</style><div class="fr">${h}</div>`);
    await p.evaluate(() => document.fonts.ready);
    await p.locator('.fr').screenshot({ path: `tv/${n}.png` });
  }
  await b.close();
})();
