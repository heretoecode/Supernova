// Fix match restructure (0.158.25 review R104-R109): film, whole show, one episode.
// Made-up titles and sources. Run: NODE_PATH=$(npm root -g) node render.js, writes tv/*.png
const { chromium } = require('playwright');
const sv = (d, s = 28, sw = 1.8) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" ` +
  `stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I = {
  film: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
  tv: '<rect x="3" y="7" width="18" height="12" rx="2"/><path d="M8 3l4 4 4-4"/>',
  ep: '<rect x="3" y="5" width="18" height="13" rx="2"/><path d="M10 9.5v5l4.5-2.5z"/><path d="M7 21h10"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
  qmag: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4M9.5 9a1.8 1.8 0 1 1 2.3 1.8c-.6.2-.8.6-.8 1.2M11 14.5h.01"/>',
  ret: '<path d="M4 12a8 8 0 1 0 2.5-5.8M4 4v4.5h4.5"/>', tick: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  swap: '<path d="M4 8h13l-3-3M20 16H7l3 3"/>', up: '<path d="M6 15l6-6 6 6"/>', dn: '<path d="M6 9l6 6 6-6"/>',
  shift: '<path d="M12 4l7 8h-4v7H9v-7H5z"/>', mic: '<rect x="9" y="3" width="6" height="11" rx="3"/>' +
    '<path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>', del: '<path d="M8 6h12v12H8l-5-6z"/><path d="M11 10l4 4M15 10l-4 4"/>',
  dev: '<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8"/>',
  conn: '<rect x="3" y="4" width="18" height="6" rx="1.5"/><rect x="3" y="14" width="18" height="6" rx="1.5"/>',
  pulse: '<path d="M3 12h4l3-7 4 14 3-7h4"/>', lib: '<path d="M4 4v16M8 4v16M12 4l4 16M16 4l4 16"/>',
  scan: '<path d="M20 12a8 8 0 1 1-2.3-5.6M20 4v4h-4"/>', idk: '<path d="M4 7h16M4 12h10M4 17h7"/>',
};
const speck = (() => {
  let s = 7, out = [];
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  for (let i = 0; i < 900; i++) {
    const a = rnd() < 0.14 ? 0.45 : 0.07 + rnd() * 0.15;
    out.push(`<i style="left:${(rnd() * 1920) | 0}px;top:${(rnd() * 1080) | 0}px;opacity:${a.toFixed(2)}"></i>`);
  }
  return out.join('');
})();
const css = `body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
.cap{font-size:30px;color:#ddd;padding:26px 40px 14px}
.fr{margin:0 40px 10px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;
background:#111215}
.sp i{position:absolute;width:1px;height:1px;background:#fff}
.a{position:absolute}
.top{left:56px;right:56px;top:16px;height:56px;display:flex;align-items:center;gap:44px;font-size:30px}
.top .on{background:rgba(255,255,255,.14);padding:6px 22px;border-radius:14px;color:#fff}
.tabs{left:56px;right:56px;top:100px;height:62px;display:flex;align-items:center;gap:52px;font-size:30px;
border-bottom:1px solid rgba(255,255,255,.16)}
.tabs span{display:flex;align-items:center;gap:14px;height:62px}
.tabs .cur{border-bottom:3px solid rgba(255,255,255,.55)}
.crumb{left:56px;top:200px;font-size:32px;color:#C9D3E6;display:flex;gap:14px;align-items:center}
.crumb b{color:#fff;font-weight:600}
.from{right:56px;top:206px;font-size:24px;color:#C9D3E6}
.hd{display:flex;align-items:center;gap:14px;font-size:30px;font-weight:500}
.lab{color:#C9D3E6}
.box{height:68px;border-radius:14px;background:rgba(255,255,255,.08);display:flex;align-items:center;gap:14px;
padding:0 22px;font-size:30px}
.kb{display:grid;grid-template-columns:repeat(10,62px);gap:11px 11px}
.k{height:60px;border-radius:12px;background:rgba(255,255,255,.08);display:flex;align-items:center;
justify-content:center;font-size:27px}
.k.on{background:#fff;color:#000}
.help{font-size:23px;color:#C9D3E6;line-height:1.45}
.res{display:flex;gap:22px;align-items:center;padding:14px 20px;border-radius:18px;position:relative}
.res.on{background:#fff;color:#000}
.res>div:nth-child(2){max-width:600px}.res .t{font-size:31px}.res .s{font-size:24px;color:#C9D3E6;margin-top:6px}
.res.on .s{color:#333}
.res .d{font-size:23px;color:#333;margin-top:10px;line-height:1.4}
.sep{height:1px;background:rgba(255,255,255,.08);margin:0 20px}
.pill{position:absolute;right:24px;top:50%;transform:translateY(-50%);width:176px;height:44px;border-radius:22px;
border:1.5px solid rgba(255,255,255,.7);display:flex;align-items:center;justify-content:center;font-size:21px}
.res.on .pill{border-color:#000}
.th{flex:none;border-radius:6px;box-shadow:inset 0 0 0 1px #fff}
.btns{display:flex;gap:14px;margin-top:14px}
.b{height:52px;border-radius:12px;padding:0 22px;display:flex;align-items:center;gap:10px;font-size:23px;
border:1.5px solid rgba(0,0,0,.55)}
.b.f{background:#000;color:#fff;border-color:#000}
.arr{position:absolute;right:56px;color:#C9D3E6}
`;
const art = (h, l, w, hgt) => `<div class="th" style="width:${w}px;height:${hgt}px;background:` +
  `linear-gradient(160deg,hsl(${h} 45% ${l}%),hsl(${h + 30} 40% ${l / 3}%))"></div>`;
const chrome = (crumb, from) => `<div class="sp">${speck}</div>
<div class="a top"><span>Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span>
<span style="margin-left:auto" class="on">Files</span><span>Search</span><span>Settings</span><span>18:40</span></div>
<div class="a tabs"><span>${sv(I.dev)}This Device</span><span>${sv(I.conn)}Connections</span>
<span class="cur">${sv(I.pulse)}Library Care</span><span>${sv(I.lib)}Your Library</span>
<span style="margin-left:auto">Scan library ${sv(I.scan)}</span></div>
<div class="a crumb">Library Care <span>›</span> <b>${crumb}</b></div>
<div class="a from">${from}</div>`;
const keys = (typed) => {
  const r = ['1234567890', 'qwertyuiop', 'asdfghjkl/', 'Szxcvbnm.@'];
  let h = '';
  for (const line of r) {
    for (const c of line) {
      h += `<div class="k">${c === 'S' ? sv(I.shift, 26) : c}</div>`;
    }
  }
  h += `<div class="k" style="grid-column:span 2">#+=</div><div class="k" style="grid-column:span 2">` +
    `${sv(I.mic, 26)}</div><div class="k" style="grid-column:span 2">Space</div>` +
    `<div class="k" style="grid-column:span 2">${sv(I.del, 26)}</div><div class="k" style="grid-column:span 2">Clear</div>`;
  return `<div class="box">${sv(I.search, 30)}<span>${typed}</span><span style="width:2px;height:36px;background:#fff">` +
    `</span></div><div class="kb" style="margin-top:20px">${h}</div>`;
};
const left = (icon, head, thumb, lines, typed, help, act = '') => `<div class="a" style="left:56px;top:272px;width:722px">
<div class="hd">${sv(I[icon], 30)}${head}${act}</div>
<div style="display:flex;gap:22px;margin-top:22px;align-items:flex-start">${thumb}
<div style="min-width:0">${lines}</div></div>
<div style="margin-top:28px">${keys(typed)}</div>
<div class="help" style="margin-top:18px">${help}</div></div>`;
const L = (lab, v) => `<div style="font-size:24px;margin-top:6px"><span class="lab">${lab}</span> ${v}</div>`;
const right = (head, rows, more, above = false) => `<div class="a" style="left:836px;top:272px;width:1028px">
<div class="hd">${sv(I.qmag, 30)}${head}</div><div style="margin-top:22px">${rows}</div></div>
${above ? `<div class="arr" style="top:330px">${sv(I.up, 34, 2.2)}</div>` : ''}
${more ? `<div class="arr" style="bottom:56px">${sv(I.dn, 34, 2.2)}</div>` : ''}`;
const res = (on, th, t, s, pill, extra = '') =>
  `<div class="res ${on ? 'on' : ''}">${th}<div><div class="t">${t}</div><div class="s">${s}</div>${extra}</div>` +
  `${pill ? `<div class="pill">${pill}</div>` : ''}</div>`;
const btns = (a, b) => `<div class="btns"><div class="b f">${sv(I.ret, 24)}${a}</div>` +
  `<div class="b">${sv(I.tick, 24)}${b}</div></div>`;
const sep = '<div class="sep"></div>';

const f1 = chrome('Fix match · Lantern Hill', 'From Movies · Back returns there') +
  left('film', 'This movie', art(28, 40, 96, 144),
    `<div style="font-size:31px;font-weight:600">Lantern Hill</div>` +
    L('Matched now as', 'Lantern Hill · 2026 · Movie') +
    L('File', 'Lantern Hill (2026) {tmdb-100234}.mp4') + L('Where', 'Seedbox › Movies · 2.3 GB'),
    'lantern hill',
    'Any style: capitals, dots, dashes and a leading “The” are ignored. A TMDB or IMDb number finds that exact title.') +
  right('Matches on TMDB',
    res(true, art(28, 40, 76, 114), 'Lantern Hill', '2026 · Movie · 1 h 58 min',
      'Current', '<div style="font-size:23px;color:#333;margin-top:8px">Matches the number in the file name</div>' +
      btns('Refresh and return', 'Refresh and stay')) + sep +
    res(false, art(200, 30, 76, 114), 'Lantern Hill', '2014 · Movie · 1 h 41 min', '') + sep +
    res(false, art(330, 30, 76, 114), 'Lantern Hill Road', '1994 · Movie · 1 h 32 min', '') + sep +
    res(false, art(120, 25, 76, 114), 'The Lanterns of Hill End', '2019 · Movie · 1 h 47 min', ''), true);

const f2 = chrome('Fix match · Harbour Wives', 'From TV Shows · Back returns there') +
  left('tv', 'This show', art(10, 38, 96, 144),
    `<div style="font-size:31px;font-weight:600">Harbour Wives</div>` +
    L('Matched now as', 'Dine Out · 2023 · TV show') +
    L('In your library', '3 seasons · 24 episodes') + L('Where', 'Seedbox › TV Shows › Harbour Wives'),
    'harbour wives',
    'A new match applies to all 24 episodes. One episode wrong? Use Fix match on that episode in Files or on Details.') +
  right('Matches on TMDB',
    res(true, art(10, 38, 76, 114), 'Harbour Wives', '2020 · TV show · 3 seasons · 30 episodes', 'Best match',
      `<div style="font-size:23px;color:#333;margin-top:8px">Matches all 24 episodes · 6 not in your library</div>` +
      btns('Match and return', 'Match and stay')) + sep +
    res(false, art(150, 28, 76, 114), 'Harbour Wives: Reunion', '2023 · TV show · 1 season · 4 episodes', '') + sep +
    res(false, art(270, 30, 76, 114), 'Dine Out', '2023 · TV show · 1 season · 6 episodes', 'Current') + sep +
    res(false, art(40, 30, 76, 114), 'Wives of the Harbour', '2009 · TV show · 2 seasons · 12 episodes', ''), false);

const f3 = chrome('Fix match · Harbour Wives · S2 E7', 'From Files · Back returns there') +
  left('ep', 'This episode', art(10, 38, 176, 99),
    `<div style="font-size:31px;font-weight:600">S2 E7 · The Long Lunch</div>` +
    L('Show', 'Harbour Wives · 2020') +
    L('File', 'Harbour.Wives.S02E07.1080p.mkv') + L('Where', 'Seedbox › TV Shows · 1.4 GB'),
    's2 e7',
    'Type S2 E7, an episode title or its TMDB number.',
    `<div class="b" style="margin-left:auto;border-color:rgba(255,255,255,.55)">${sv(I.swap, 24)}Change show</div>`) +
  right('Episodes of Harbour Wives',
    res(false, art(10, 34, 176, 99), 'S2 E6 · Open House', '2021 · 47 min', '') + sep +
    res(true, art(18, 44, 176, 99), 'S2 E7 · The Long Lunch', '2021 · 49 min', 'Best match',
      '<div class="d">Rose finally tells Poppy about the boathouse, and a dinner for twelve becomes a dinner for ' +
      'three.</div>' + btns('Match and return', 'Match and stay')) + sep +
    res(false, art(200, 30, 176, 99), 'S2 E8 · Low Tide', '2021 · 51 min', ''), true, true);

const frames = [
  ['01-fix-match-movie', '1 · Fix match on a movie, from Movies', f1],
  ['02-fix-match-whole-show', '2 · Fix match on a show, from TV Shows or Details: the whole show', f2],
  ['03-fix-match-one-episode', '3 · Fix match on one episode, from Files', f3],
];
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 2004, height: 1180 }, deviceScaleFactor: 1 });
  for (const [n, c, h] of frames) {
    await p.setContent(`<style>${css}</style><div class="cap">${c}</div><div class="fr">${h}</div>`);
    await p.evaluate(() => document.fonts.ready);
    await p.locator('.fr').screenshot({ path: `tv/${n}.png` });
  }
  await b.close();
})();
