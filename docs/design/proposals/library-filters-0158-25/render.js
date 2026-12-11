// Library pages: Filters sub-lists beside their menu, Customise page keyboard, steppers, flags, studio logos.
// Made-up titles, studios and counts. Run: node render.js (Playwright), writes tv/*.png
const { chromium } = require('playwright');
const sv = (d, s = 28, sw = 1.8) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" ` +
  `stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I = {
  eye: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  shapes: '<circle cx="8" cy="8" r="4"/><rect x="13" y="13" width="7" height="7" rx="1"/><path d="M16 3l4 6h-8z"/>',
  cal: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  calplus: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4M12 13v5M9.5 15.5h5"/>',
  cloud: '<path d="M7 18h10a4 4 0 0 0 .5-8A6 6 0 0 0 6 9a4.5 4.5 0 0 0 1 9z"/>',
  x: '<path d="M6 6l12 12M18 6L6 18"/>', search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
  tlist: '<path d="M10 6h11M10 12h11M10 18h11"/><path d="M3 6l1.5 1.5L7 5M3 12l1.5 1.5L7 11M3 18l1.5 1.5L7 17"/>',
  mtn: '<path d="M3 20l6-10 4 6 3-4 5 8z"/><path d="M9 4v4M9 4l4 1.5L9 7"/>',
  pencil: '<path d="M15 4l5 5L9 20H4v-5z"/>',
  smile: '<path d="M4 5h16v6a8 8 0 0 1-16 0z"/><path d="M9 10h.01M15 10h.01M9 14c2 1.5 4 1.5 6 0"/>',
  sad: '<path d="M4 5h16v6a8 8 0 0 1-16 0z"/><path d="M9 10h.01M15 10h.01M9 16c2-1.5 4-1.5 6 0M15.5 12.5v1.5"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><circle cx="12" cy="11" r="2.5"/>',
  cam: '<rect x="3" y="8" width="13" height="11" rx="2"/><path d="M16 12l5-3v9l-5-3M6 8a3 3 0 1 1 5 0"/>',
  fam: '<circle cx="8" cy="7" r="3"/><circle cx="16" cy="7" r="3"/><path d="M3 20a5 5 0 0 1 10 0M11 20a5 5 0 0 1 10 0"/>',
  qmag: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4M9.5 9a1.8 1.8 0 1 1 2.3 1.8c-.6.2-.8.6-.8 1.2M11 14.5h.01"/>',
  news: '<rect x="3" y="5" width="18" height="14" rx="1.5"/><path d="M7 9h5v4H7zM15 9h2M15 13h2M7 16h10"/>',
  rocket: '<path d="M12 3c4 2 6 6 5 11l-2 2H9l-2-2C6 9 8 5 12 3z"/><circle cx="12" cy="10" r="1.6"/><path d="M9 16l-2 4M15 16l2 4"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  layers: '<path d="M12 3l9 5-9 5-9-5z"/><path d="M3 13l9 5 9-5"/>',
  star: '<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"/>',
  building: '<path d="M4 21V5l8-2v18M12 8h8v13M4 21h17"/><path d="M7 8h2M7 12h2M7 16h2M15 12h2M15 16h2"/>',
  tv: '<rect x="3" y="7" width="18" height="12" rx="2"/><path d="M8 3l4 4 4-4"/>',
  sort: '<path d="M4 6h10M4 12h7M4 18h4M17 5v14M14 16l3 3 3-3"/>', down: '<path d="M12 4v16M6 14l6 6 6-6"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/>' +
    '<rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>', tick: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  filt: '<path d="M3 5h18l-7 8v6l-4 2v-8z"/>', name: '<path d="M5 6h14M12 6v13"/>',
  chev: '<path d="M6 9l6 6 6-6"/>', l: '<path d="M15 6l-6 6 6 6"/>', r: '<path d="M9 6l6 6-6 6"/>',
  clap: '<rect x="3" y="9" width="18" height="12" rx="1.5"/><path d="M3 9l2-5 16 0-2 5M8 4l-1.5 5M13 4l-1.5 5M18 4l-1.5 5"/>',
};
const css = `body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
.cap{font-size:30px;color:#ddd;padding:26px 40px 14px}
.fr{margin:0 40px 10px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;
background:#16181C}
.dim{position:absolute;inset:0;background:rgba(0,0,0,.55)}
.panel{position:absolute;background:rgba(22,24,28,.99);border-radius:24px;
box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);padding:18px}
.under{filter:brightness(.45)}
.h{display:flex;align-items:center;gap:16px;color:#C9D3E6;font-size:22px;margin:12px 6px 6px}
.h::before,.h::after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.row{display:flex;align-items:center;gap:18px;padding:0 18px;border-radius:16px;height:62px;font-size:25px}
.row.on{background:#fff;color:#000}.row.path{background:rgba(255,255,255,.22)}
.v{margin-left:auto;color:#C9D3E6;font-size:22px;display:flex;align-items:center;gap:6px}
.row.on .v{color:#000}
.chip{padding:6px 16px;border-radius:12px;font-size:22px}.row.on .chip.sel{background:#000;color:#fff}
.chip.sel{background:rgba(255,255,255,.18)}
.poster{position:absolute;width:274px;height:510px;border-radius:12px;overflow:hidden;
box-shadow:inset 0 0 0 1px #fff;background:#1b1e24}
.poster .art{height:410px}.poster .t{font-size:17px;font-weight:600;padding:12px 14px 2px}
.poster .s{font-size:14px;color:#C9D3E6;padding:2px 14px}
.flag{width:36px;height:25px;border-radius:4px;overflow:hidden;box-shadow:0 0 0 1px rgba(255,255,255,.35);flex:none}
.logo{width:110px;height:34px;display:flex;align-items:center;justify-content:flex-start;flex:none}
`;
const row = (ic, t, extra = '', cls = '') =>
  `<div class="row ${cls}">${ic ? sv(I[ic], 28) : ''}<span>${t}</span>${extra}</div>`;
const val = (t, chev = true) => `<span class="v">${t}${chev ? sv(I.r, 20, 2) : ''}</span>`;
const step = (t) => `<span class="v">${sv(I.l, 24, 2.2)}<span style="min-width:150px;text-align:center">${t}</span>` +
  `${sv(I.r, 24, 2.2)}</span>`;
const hues = [[24, 40], [200, 30], [340, 35], [140, 25], [260, 30], [30, 55], [190, 45], [10, 50], [280, 20],
  [100, 30], [220, 50], [50, 40]];
const titles = [['The Long Quiet', '8 episodes'], ['Harbour Lights', '5 episodes'], ['Ninefold', '6 episodes'],
  ['Mr Pemberton', '2 seasons · 15 episodes'], ['Saltmarsh', '2 episodes'], ['Glass Orchard', '7 episodes'],
  ['Northern Line', '4 episodes'], ['Copper Vale', '6 episodes'], ['The Quiet Ward', '3 episodes'],
  ['Blackwater', '9 episodes'], ['Kestrel', '5 episodes'], ['Under Fen', '8 episodes']];
const xs = [52, 359, 667, 976, 1283, 1591];
const posters = (top0, tabs) => titles.map(([t, s], i) => {
  const [h, l] = hues[i];
  const x = xs[i % 6];
  const y = top0 + Math.floor(i / 6) * 548;
  return `<div class="poster" style="left:${x}px;top:${y}px"><div class="art" style="background:` +
    `linear-gradient(160deg,hsl(${h} 45% ${l}%),hsl(${h + 30} 40% ${l / 3}%))"></div>` +
    `<div class="t">${t}</div><div class="s">${s}</div><div class="s">${tabs}</div></div>`;
}).join('');
const top = (page) => {
  const L = ['Home', 'Movies', 'TV Shows', 'Documentaries'].map((n) => n === page
    ? `<span style="background:rgba(255,255,255,.14);padding:6px 18px;border-radius:14px">${n}</span>`
    : `<span style="padding:6px 0">${n}</span>`).join('');
  return `<div style="position:absolute;left:62px;top:22px;display:flex;gap:40px;font-size:29px;color:#C9D3E6;` +
    `align-items:center">${L}</div><div style="position:absolute;right:62px;top:28px;font-size:29px;display:flex;` +
    `gap:42px;color:#C9D3E6"><span>Files</span><span>Search</span><span>Settings</span>` +
    `<span style="color:#fff">22:01</span></div>`;
};
const toolbar = (sort, filtOn) => `<div style="position:absolute;left:58px;top:128px;display:flex;gap:44px;` +
  `align-items:center;font-size:24px;font-weight:600">` +
  `<span style="display:flex;gap:14px;align-items:center;padding:12px 22px;border-radius:16px;` +
  `${filtOn ? 'background:rgba(255,255,255,.22)' : ''}">${sv(I.filt, 26)}Filters</span>` +
  `<span style="display:flex;gap:12px;align-items:center">${sv(I.sort, 26)}Sort: ${sort}</span>` +
  `<span style="display:flex;gap:12px;align-items:center">${sv(I.down, 26)}Newest first</span>` +
  `<span style="display:flex;gap:12px;align-items:center">${sv(I.list, 26)}List view</span></div>` +
  `<div style="position:absolute;left:62px;right:62px;top:194px;height:1px;background:rgba(255,255,255,.2)"></div>`;
const page = (pg, sort, filtOn) => `${top(pg)}${toolbar(sort, filtOn)}` +
  `${posters(246, pg === 'TV Shows' ? '11 Dec 2026' : 'Added 8 Dec 2026')}<div class="dim"></div>`;
const filters = (pathRow) => {
  const r = [['eye', 'Watched · All'], ['shapes', 'Genre · Any'], ['cal', 'Year · Any'],
    ['cloud', 'Streaming services · Any']];
  return `<div class="panel under" style="left:62px;top:206px;width:400px">` +
    r.map(([ic, t], i) => row(ic, t, '', i === pathRow ? 'path' : '')).join('') +
    `<div style="height:1px;background:rgba(255,255,255,.2);margin:8px 6px"></div>${row('x', 'Clear filters')}</div>`;
};
// Picture 1: Filters sub-lists beside the menu
const genres = [['mtn', 'Action & Adventure', 16], ['pencil', 'Animation', 1], ['smile', 'Comedy', 29],
  ['shield', 'Crime', 104], ['cam', 'Documentary', 33], ['sad', 'Drama', 197], ['fam', 'Family', 4],
  ['qmag', 'Mystery', 58], ['news', 'News', 2], ['rocket', 'Sci-Fi & Fantasy', 21]];
const p1a = () => `${page('TV Shows', 'Last episode added', true)}${filters(1)}
<div class="panel" style="left:512px;top:${206 + 62}px;width:640px">
${row('search', 'Search genres')}
${row('tlist', 'Match', `<span class="v"><span class="chip sel">Any</span><span class="chip">All</span></span>`, 'on')}
${genres.map(([ic, n, c]) => row(ic, `${n} · ${c} title${c > 1 ? 's' : ''}`)).join('')}</div>`;
const years = [['This year · 2026', 11], ['Last 5 years · 2022 – 2026', 172], ['2020s', 210], ['2010s', 26],
  ['2000s', 3], ['1980s', 1], ['1960s', 2]];
const p1b = () => `${page('TV Shows', 'Last episode added', true)}${filters(2)}
<div class="panel" style="left:512px;top:${206 + 124}px;width:620px">
<div class="h">Your Own Range</div>
${row('pencil', 'From', step('Any'), 'on')}${row('pencil', 'To', val('Any', false))}
<div class="h">Quick Choices</div>
${row('cal', 'Any year', `<span class="v">${sv(I.tick, 26, 2.2)}</span>`)}
${years.map(([n, c]) => row('cal', `${n} · ${c} title${c > 1 ? 's' : ''}`)).join('')}</div>`;
// Picture 2: own page Customise panel
const cust = (focus, under) => {
  const R = [['name', 'Page name', val('Documentaries')], ['layers', 'Includes', val('Movies and TV shows', false)],
    ['shapes', 'Genres', val('Documentary')], ['cal', 'Years', val('Any')],
    ['star', 'Minimum rating', val('Any', false)], ['globe', 'Original language', val('Any')],
    ['building', 'Studio / Network', val('Any')]];
  const S = [['sort', 'Sort by', focus === 'sort' ? step('Date added') : val('Date added', false)],
    ['down', 'Order', `<span class="v"><span class="chip sel">Newest</span><span class="chip">Oldest</span></span>`],
    ['grid', 'View', `<span class="v"><span class="chip sel">Grid</span><span class="chip">List</span></span>`],
    ['eye', 'Show', val('All', false)]];
  const cl = (k) => (k && focus === k ? 'on' : (k && under === k ? 'path' : ''));
  return `<div class="panel" style="right:52px;top:96px;width:760px">
<div class="h">What To Show</div>${R.map(([ic, t, v], i) => row(ic, t, v, cl(i === 0 ? 'name' : ''))).join('')}
<div class="h">How To Show It</div>${S.map(([ic, t, v], i) => row(ic, t, v, cl(i === 0 ? 'sort' : ''))).join('')}
<div style="height:1px;background:rgba(255,255,255,.2);margin:8px 6px"></div>
<div class="row" style="height:78px">${sv(I.trash, 28)}<div><div>Delete this page</div>` +
    `<div style="font-size:19px;color:#C9D3E6">Your videos stay in your library.</div></div></div></div>`;
};
const keys = (() => {
  const k = (t, w = 1, on = false) => `<div style="flex:${w};height:64px;border-radius:14px;display:flex;` +
    `align-items:center;justify-content:center;font-size:25px;font-weight:600;` +
    `background:${on ? '#fff' : '#0d0e11'};color:${on ? '#000' : '#fff'}">${t}</div>`;
  const line = (s, on = '') => `<div style="display:flex;gap:9px;margin-top:9px">` +
    [...s].map((c) => k(c, 1, c === on)).join('') + '</div>';
  return `<div style="height:58px;border-radius:29px;background:#0d0e11;display:flex;align-items:center;` +
    `padding:0 24px;font-size:26px;font-weight:600">Documentaries<span style="width:2px;height:30px;` +
    `background:#fff;margin-left:2px"></span></div>${line('1234567890')}${line('qwertyuiop', 't')}` +
    `${line('asdfghjkl/')}${line('⇧zxcvbnm.@')}<div style="display:flex;gap:9px;margin-top:9px">` +
    `${k('#+=', 2)}${k('Space', 4)}${k('⌫', 2)}${k('Done', 2)}</div>`;
})();
const p2a = () => `${page('Documentaries', 'Date added', false)}<div class="under">${cust('', 'name')}</div>
<div class="panel" style="right:52px;top:${96 + 18 + 46 + 62 + 8}px;width:760px;padding:22px">${keys}</div>`;
const p2b = () => `${page('Documentaries', 'Date added', false)}${cust('sort', '')}`;
// Picture 3: language flags and studio logos
const fl = {
  da: '<rect width="36" height="25" fill="#c8102e"/><rect x="11" width="4" height="25" fill="#fff"/>' +
    '<rect y="10.5" width="36" height="4" fill="#fff"/>',
  en: '<rect width="36" height="25" fill="#012169"/><path d="M0 0L36 25M36 0L0 25" stroke="#fff" stroke-width="5"/>' +
    '<path d="M0 0L36 25M36 0L0 25" stroke="#c8102e" stroke-width="2"/><path d="M18 0v25M0 12.5h36" ' +
    'stroke="#fff" stroke-width="7"/><path d="M18 0v25M0 12.5h36" stroke="#c8102e" stroke-width="4"/>',
  fr: '<rect width="12" height="25" fill="#0055a4"/><rect x="12" width="12" height="25" fill="#fff"/>' +
    '<rect x="24" width="12" height="25" fill="#ef4135"/>',
  de: '<rect width="36" height="8.4" fill="#000"/><rect y="8.3" width="36" height="8.4" fill="#dd0000"/>' +
    '<rect y="16.6" width="36" height="8.4" fill="#ffce00"/>',
  it: '<rect width="12" height="25" fill="#009246"/><rect x="12" width="12" height="25" fill="#fff"/>' +
    '<rect x="24" width="12" height="25" fill="#ce2b37"/>',
  ja: '<rect width="36" height="25" fill="#fff"/><circle cx="18" cy="12.5" r="7" fill="#bc002d"/>',
  ko: '<rect width="36" height="25" fill="#fff"/><path d="M11.5 12.5a6.5 6.5 0 0 1 13 0z" fill="#cd2e3a"/>' +
    '<path d="M11.5 12.5a6.5 6.5 0 0 0 13 0z" fill="#0047a0"/>',
  pl: '<rect width="36" height="12.5" fill="#fff"/><rect y="12.5" width="36" height="12.5" fill="#dc143c"/>',
  es: '<rect width="36" height="25" fill="#aa151b"/><rect y="6.25" width="36" height="12.5" fill="#f1bf00"/>',
  sv: '<rect width="36" height="25" fill="#006aa7"/><rect x="11" width="4.5" height="25" fill="#fecc00"/>' +
    '<rect y="10.3" width="36" height="4.5" fill="#fecc00"/>',
};
const flag = (k) => `<span class="flag"><svg width="36" height="25" viewBox="0 0 36 25">${fl[k]}</svg></span>`;
const langs = [['da', 'Danish', 1], ['en', 'English', 212], ['fr', 'French', 3], ['de', 'German', 1],
  ['it', 'Italian', 2], ['ja', 'Japanese', 2], ['ko', 'Korean', 5], ['pl', 'Polish', 1], ['es', 'Spanish', 4],
  ['sv', 'Swedish', 1]];
const lrow = ([k, n, c]) => `<div class="row">${flag(k)}<span>${n} · ${c} title${c > 1 ? 's' : ''}</span></div>`;
const p3a = () => `${page('Documentaries', 'Date added', false)}<div class="under">${cust('', '')}</div>
<div class="panel" style="right:52px;top:150px;width:560px">${row('search', 'Search original languages')}
${row('x', 'Any', `<span class="v">${sv(I.tick, 26, 2.2)}</span>`, 'on')}${langs.map(lrow).join('')}</div>`;
const W = 'fill="#fff"';
const marks = {
  north: `<svg width="110" height="34"><polygon points="4,30 17,6 30,30" ${W}/><text x="36" y="25" ${W} ` +
    `font-family="Inter" font-weight="800" font-size="17" letter-spacing="1">NORTH</text></svg>`,
  harbour: `<svg width="110" height="34"><circle cx="15" cy="17" r="12" fill="none" stroke="#fff" stroke-width="3"/>` +
    `<path d="M6 19h18" stroke="#fff" stroke-width="3"/><text x="33" y="24" ${W} font-family="Inter" ` +
    `font-weight="700" font-size="17">harbour</text></svg>`,
  cobalt: `<svg width="110" height="34"><rect x="2" y="5" width="30" height="24" rx="5" fill="none" stroke="#fff" ` +
    `stroke-width="3"/><text x="9" y="23" ${W} font-family="Inter" font-weight="800" font-size="15">C</text>` +
    `<text x="38" y="24" ${W} font-family="Inter" font-weight="800" font-size="17">TV</text></svg>`,
  fern: `<svg width="110" height="34"><text x="2" y="25" ${W} font-family="Georgia,serif" font-style="italic" ` +
    `font-size="22">Fern&amp;Co</text></svg>`,
  iron: `<svg width="110" height="34"><path d="M3 28 Q17 4 31 28" fill="none" stroke="#fff" stroke-width="3.5"/>` +
    `<text x="37" y="24" ${W} font-family="Inter" font-weight="800" font-size="11.5">IRONBRIDGE</text></svg>`,
  meridian: `<svg width="110" height="34"><text x="2" y="24" ${W} font-family="Inter" font-weight="300" ` +
    `font-size="16" letter-spacing="2">MERIDIAN</text></svg>`,
};
const studios = [['north', 'Northlight Pictures', 3], ['', 'Two Rivers Productions', 1, 'building'],
  ['harbour', 'Blue Harbour Films', 2], ['cobalt', 'Cobalt Television', 6], ['fern', 'Fern & Co', 1],
  ['', 'Hollin Street Media', 1, 'building'], ['iron', 'Ironbridge Studios', 4], ['', 'Lantern Radio TV', 2, 'tv'],
  ['meridian', 'Meridian Network', 5]];
const srow = ([m, n, c, fb]) => `<div class="row" style="height:66px"><span class="logo">${m ? marks[m]
  : `<span style="width:110px;display:flex;justify-content:center">${sv(I[fb], 30)}</span>`}</span>` +
  `<span>${n} · ${c} title${c > 1 ? 's' : ''}</span></div>`;
const p3b = () => `${page('Documentaries', 'Date added', false)}<div class="under">${cust('', '')}</div>
<div class="panel" style="right:52px;top:150px;width:700px">${row('search', 'Search studios and networks')}
${row('x', 'Any', `<span class="v">${sv(I.tick, 26, 2.2)}</span>`, 'on')}${studios.map(srow).join('')}</div>`;
const shots = [
  ['01-filters-sub-lists-beside-the-menu', [
    ['1 · TV Shows › Filters › Genre: the list opens beside the menu; Match as two chips; an icon per genre', p1a],
    ['2 · Filters › Year: beside the menu, Your Own Range first', p1b]]],
  ['02-customise-page-keyboard-and-sort', [
    ['3 · Your own page › Customise › Page name: the keyboard opens over the panel, below Page name', p2a],
    ['4 · Customise › Sort by as ‹ › steps; its own icon on every row, white until focused', p2b]]],
  ['03-language-flags-and-studio-logos', [
    ['5 · Original language: A to Z, a flag on each', p3a],
    ['6 · Studio / Network: the studio\'s own logo in white; an icon where there is none', p3b]]],
];
(async () => {
  const b = await chromium.launch();
  for (const [file, frames] of shots) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head>` +
      `<body style="width:2004px;padding-bottom:30px">` +
      frames.map(([c, f]) => `<div class="cap">${c}</div><div class="fr">${f()}</div>`).join('') + '</body></html>';
    const p = await b.newPage({ viewport: { width: 2004, height: 1200 } });
    await p.setContent(html);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: `tv/${file}.png`, fullPage: true });
    await p.close();
  }
  await b.close();
})();
