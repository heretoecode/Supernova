// Search review 0.158.25: landing sizes, alignment with the field, fade bands, keyboard bottom row.
// Made-up names. Run: NODE_PATH=$(npm root -g) node render.js, writes tv/*.png (one picture per frame)
const { chromium } = require('playwright');
const sv = (d, s = 28, sw = 1.8) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" ` +
  `stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I = {
  play: '<path d="M7 4l13 8-13 8z"/>',
  vol: '<path d="M4 9h4l5-4v14l-5-4H4zM17 9a4 4 0 0 1 0 6"/>',
  sub: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 12h4M13 12h4M7 15h10"/>',
  lib: '<path d="M4 4v16M8 4v16M12 4v16M16 4l4 16"/>',
  wifi: '<path d="M5 12a10 10 0 0 1 14 0M8.5 15.5a5 5 0 0 1 7 0M12 19h.01"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1' +
    'M4.9 19.1L7 17M17 7l2.1-2.1"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
  sliders: '<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="9" cy="6" r="2"/><circle cx="15" cy="12" r="2"/>' +
    '<circle cx="8" cy="18" r="2"/>',
  pause: '<path d="M9 5v14M15 5v14"/>',
  film: '<rect x="3" y="4" width="18" height="16" rx="1"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
  ext: '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
  resume: '<path d="M4 12a8 8 0 1 0 2.3-5.6L4 9M4 4v5h5"/><path d="M10 9l5 3-5 3z"/>',
  bookmark: '<path d="M6 3h12v18l-6-4-6 4z"/>',
  hist: '<path d="M4 12a8 8 0 1 0 2.3-5.6L4 9M4 4v5h5M12 8v4l3 2"/>',
  check: '<circle cx="12" cy="12" r="9"/><path d="M8 12l3 3 5-6"/>',
  people: '<circle cx="9" cy="8" r="3"/><circle cx="17" cy="9" r="2.5"/><path d="M3 20a6 6 0 0 1 12 0M15 20a4 4 0 0 1 6 0"/>',
  refresh: '<path d="M20 12a8 8 0 1 1-2.3-5.6L20 9M20 4v5h-5"/>',
  star: '<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  heart: '<path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"/>',
  doc: '<path d="M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6"/>',
  home: '<path d="M4 11l8-7 8 7v9h-5v-6H9v6H4z"/>',
  folder: '<path d="M3 6h6l2 2h10v11H3z"/>',
  details: '<rect x="4" y="3" width="16" height="18" rx="1"/><path d="M8 3v18"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
  search: '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.5-4.5"/>',
  dn: '<path d="M6 9l6 6 6-6"/>', up: '<path d="M6 15l6-6 6 6"/>',
  size: '<path d="M4 18L9 6l5 12M5.8 14h6.4M15 18l3-7 3 7M16 16h4"/>',
  palette: '<path d="M12 3a9 9 0 1 0 0 18c1 0 1.5-.7 1.5-1.5S13 18 13 17s.7-1.5 1.5-1.5H17a4 4 0 0 0 4-4C21 7 17 3 12 3z"/>' +
    '<circle cx="7.5" cy="11" r="1"/><circle cx="10" cy="7" r="1"/><circle cx="15" cy="7" r="1"/>',
  vpos: '<path d="M12 3v18M8 7l4-4 4 4M8 17l4 4 4-4"/>',
  outline: '<path d="M6 19L12 5l6 14M8.5 14h7"/><path d="M4.5 19L11 3.5h2L19.5 19" opacity=".45"/>',
  box: '<rect x="3" y="8" width="18" height="8" rx="1.5"/><path d="M7 12h10"/>',
  opac: '<circle cx="12" cy="12" r="9"/><path d="M12 3v18" /><path d="M12 6h6M12 10h8.5M12 14h8.5M12 18h6"/>',
};
const speck = (() => {
  let s = 11;
  const out = [];
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  for (let i = 0; i < 900; i++) {
    const a = rnd() < 0.14 ? 0.45 : 0.07 + rnd() * 0.15;
    out.push(`<i style="left:${(rnd() * 1920) | 0}px;top:${(rnd() * 1080) | 0}px;opacity:${a.toFixed(2)}"></i>`);
  }
  return out.join('');
})();
Object.assign(I, {
  tag: '<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="7.5" r="1.2"/>',
  books: '<path d="M4 4v16M8 4v16M12 4v16M16 4l4 16"/>',
  bulb: '<path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z"/>',
  cal: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  funnel: '<path d="M3 4h18l-7 9v6l-4 2v-8z"/>',
  cloud: '<path d="M7 18h10a4 4 0 0 0 .5-8A6 6 0 0 0 6 9a4.5 4.5 0 0 0 1 9z"/>',
  mic: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',
  open: '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
});
const css = `body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
.fr{margin:20px 40px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;
background:#111215}
.sp i{position:absolute;width:1px;height:1px;background:#fff}
.a{position:absolute}
.top{left:74px;right:53px;top:24px;height:56px;display:flex;align-items:center;gap:44px;font-size:30px;z-index:5}
.top .on{background:rgba(255,255,255,.14);padding:6px 22px;border-radius:14px;color:#cfd3da}
.field{left:52px;top:144px;width:714px;height:75px;border-radius:20px;background:#2a2d33;display:flex;
align-items:center;gap:26px;padding:0 26px;box-sizing:border-box;font-size:30px}
.k{position:absolute;height:63px;border-radius:16px;background:#2a2d33;display:flex;align-items:center;
justify-content:center;font-size:26px;font-weight:600}
.k.f{background:#fff;color:#000}
.hd{display:flex;align-items:center;gap:18px;font-size:27px;font-weight:600;height:36px}
.tip{display:flex;align-items:center;height:58px;font-size:24px}
.tip .ic{width:46px;color:#fff}.tip b{width:240px;font-weight:600}.tip span{color:#aab2c0}
.card{position:absolute;border-radius:14px;overflow:hidden;box-shadow:inset 0 0 0 1px #fff}
.card .ft{position:absolute;left:0;right:0;bottom:0;padding:0 14px 10px;
background:linear-gradient(transparent,rgba(0,0,0,.75));font-size:21px;font-weight:600}
.card .ft div{font-size:16px;font-weight:400;color:#dfe3ea;margin-top:2px}
.res{position:absolute;left:830px;right:53px;height:100px;display:flex;align-items:center;gap:24px}
.res .th{width:128px;height:72px;border-radius:8px;flex:none;box-shadow:inset 0 0 0 1px #fff}
.res.f{background:#fff;color:#000;border-radius:16px;left:816px;right:39px;padding-left:14px;
padding-right:14px}.res.f .s{color:#4b5260}
.res .n{font-size:26px}.res .s{font-size:19px;color:#aab2c0;margin-top:6px}
.pill{margin-left:auto;display:flex;align-items:center;gap:10px;height:44px;padding:0 20px;border-radius:20px;
box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.8);font-size:19px}
.ln{position:absolute;left:830px;right:53px;height:1px;
background:linear-gradient(90deg,transparent,rgba(255,255,255,.14) 12%,rgba(255,255,255,.14) 88%,transparent)}
.scard{position:absolute;width:400px;height:225px;border-radius:14px;overflow:hidden;
box-shadow:inset 0 0 0 1px #fff}
.scard .ft{position:absolute;left:0;right:0;bottom:0;padding:0 18px 14px;
background:linear-gradient(transparent,rgba(0,0,0,.8));font-size:24px;font-weight:600}
.scard .ft div{font-size:18px;font-weight:400;color:#dfe3ea;margin-top:4px}
.scard .svc{position:absolute;right:12px;top:12px;display:flex;align-items:center;gap:8px;height:34px;padding:0 12px;
border-radius:17px;background:rgba(17,18,21,.8);font-size:17px;font-weight:600}
.scard.f{box-shadow:0 0 0 4px #fff;transform:scale(1.1)}
.band{position:absolute;left:830px;right:53px;height:84px;display:flex;justify-content:center;z-index:4}
`;
const art = (h1, h2) => `background:linear-gradient(135deg,${h1},${h2})`;
const top = (clock) => `<div class="sp">${speck}</div><div class="a top">` +
  ['Home', 'Movies', 'TV Shows', 'Documentaries'].map((t) => `<span>${t}</span>`).join('') +
  '<span style="margin-left:auto">Files</span><span class="on">Search</span><span>Settings</span>' +
  `<span style="margin-left:24px">${clock}</span></div>`;
const kb = (focus) => {
  const rows = ['1234567890', 'qwertyuiop', 'asdfghjkl/', '⇧zxcvbnm.@'];
  let h = '';
  rows.forEach((r, ri) => [...r].forEach((c, ci) => {
    const x = 56 + ci * 71.2;
    h += `<div class="k${c === focus ? ' f' : ''}" style="left:${x}px;top:${246 + ri * 72}px;width:63px">${c}</div>`;
  }));
  const y = 534;
  h += `<div class="k" style="left:56px;top:${y}px;width:110px;font-size:22px">#+=</div>`;
  h += `<div class="k" style="left:175px;top:${y}px;width:110px">${sv(I.mic, 30)}</div>`;
  h += `<div class="k" style="left:294px;top:${y}px;width:228px;font-size:22px">Space</div>`;
  h += `<div class="k" style="left:531px;top:${y}px;width:110px;font-size:22px">Delete</div>`;
  h += `<div class="k" style="left:650px;top:${y}px;width:111px;font-size:22px">Clear</div>`;
  return h;
};
const tips = '<div class="a" style="left:56px;top:645px;width:720px">' +
  `<div class="hd">${sv(I.bulb, 30)}What you can search</div><div style="height:20px"></div>` +
  [['film', 'Titles', 'movies and TV shows in your library'], ['people', 'People', 'actors, directors and writers'],
    ['funnel', 'Genres', 'e.g. "comedy" or "crime drama"'], ['cal', 'Years', 'e.g. "1994" or "1990s"'],
    ['cloud', 'Your services', 'related titles you can stream']].map(([i, b, s]) =>
    `<div class="tip"><div class="ic" style="padding-left:22px">${sv(I[i], 28)}</div><b>${b}</b><span>${s}</span></div>`)
    .join('') + '</div>';
const left = (text, focus) => `${top('16:38')}<div class="a field">${sv(I.search, 32)}` +
  (text ? `<span>${text}<span style="border-left:2px solid #fff;margin-left:2px"></span></span>` :
    '<span style="color:#8f97a6"><span style="border-left:2px solid #fff;margin-right:2px"></span>' +
    'Movies, TV shows, people…</span>') + `</div>${kb(focus)}${tips}`;
// centre line of the field's text: 181.5 px
const head = (ic, t, y) => `<div class="a hd" style="left:830px;top:${y - 18}px">${sv(I[ic], 32)}${t}</div>`;
const L = 830, W = 1037;
const genres = [['Drama', '252 titles', '#5a3b2e', '#1c1410'], ['Crime', '119 titles', '#3d2a36', '#121018'],
  ['Mystery', '65 titles', '#2e3a4a', '#0e141c'], ['Comedy', '53 titles', '#1f5a5a', '#0d2224'],
  ['Documentary', '39 titles', '#2f5d8a', '#8a6a3a'], ['Thriller', '30 titles', '#6aa0b8', '#7a2a2a'],
  ['Action', '23 titles', '#1a3a3a', '#6a8a7a'], ['Sci-Fi & Fantasy', '20 titles', '#2a5a6a', '#5a1a1a']];
const people = [['Ada Morrow', '6 titles', 'AM'], ['Theo Lane', '5 titles', 'TL'], ['Ines Okafor', '4 titles', 'IO'],
  ['Jonah Reyes', '4 titles', 'JR'], ['Mara Ellison', '4 titles', 'ME'], ['Lena Marsh', '4 titles', 'LM'],
  ['Felix Duarte', '3 titles', 'FD']];
const landing = () => {
  const gw = (W - 3 * 24) / 4, gh = Math.round(gw * 9 / 16);
  let h = head('tag', 'Genres in your library', 181.5);
  genres.forEach(([g, n, c1, c2], i) => {
    const x = L + (i % 4) * (gw + 24), y = 222 + Math.floor(i / 4) * (gh + 24);
    h += `<div class="card" style="left:${x}px;top:${y}px;width:${gw}px;height:${gh}px;${art(c1, c2)}">` +
      `<div class="ft">${g}<div>${n}</div></div></div>`;
  });
  const gEnd = 222 + 2 * gh + 24;
  const ph = gEnd + 64 + 18;
  h += head('people', 'People in your library', ph);
  const pw = (W - 6 * 24) / 7, phh = Math.round(pw * 1.5), py = ph + 18 + 26;
  people.forEach(([n, c, ini], i) => {
    const x = L + i * (pw + 24);
    const bg = i < 2 ? art(i ? '#6a5a4a' : '#4a5a6a', '#1a1c20') : 'background:#2a2d33';
    h += `<div class="card" style="left:${x}px;top:${py}px;width:${pw}px;height:${phh}px;${bg};display:flex;` +
      `align-items:center;justify-content:center;font-size:40px;font-weight:600;color:#cfd3da">${ini}</div>` +
      `<div class="a" style="left:${x}px;top:${py + phh + 12}px;width:${pw}px;font-size:20px;white-space:nowrap;` +
      `overflow:hidden;text-overflow:ellipsis">${n}</div>` +
      `<div class="a" style="left:${x}px;top:${py + phh + 40}px;font-size:17px;color:#aab2c0">${c}</div>`;
  });
  return h;
};
const ring = (sz) => `<svg width="${sz}" height="${sz}" viewBox="0 0 40 40" fill="none" stroke="#fff" ` +
  'stroke-linecap="round"><circle cx="20" cy="20" r="16" stroke-width="3.6" stroke-dasharray="82 18.5" ' +
  'transform="rotate(78 20 20)"/><circle cx="20" cy="20" r="8.5" stroke-width="3.6" stroke-dasharray="42 11.4" ' +
  'transform="rotate(-101 20 20)"/></svg>';
const searching = () => {
  let h = `<div class="a" style="left:830px;top:${181.5 - 20}px;display:flex;align-items:center;gap:18px">` +
    `${ring(36)}<span style="font-size:27px;font-weight:600">Searching for “tide”…</span></div>` +
    '<div class="a" style="left:884px;top:206px;font-size:20px;color:#aab2c0">Looking through 2,155 titles in your ' +
    'library</div>';
  return h + landing().replace(/top:(\d+(\.\d+)?)px/g, (m, v) => `top:${+v + 110}px`)
    .replace(/height:(\d+)px;\$\{/g, (m) => m);
};
const rows = [
  ['<b>Tide</b>lands', '2021 · TV show · 2 seasons', '#1f4a5a', '#0b1820', 'Resume S2 E3'],
  ['<b>Tide</b> Pool', '2019 · Movie · 1 h 41 min', '#4a6a7a', '#1a2a30'],
  ['Low <b>Tide</b>', '2023 · Movie · 1 h 52 min', '#6a5a3a', '#201a10'],
  ['The Salt Road', '2022 · TV show · 1 season · Mara Ellison, creator of Tidelands', '#5a4a3a', '#1a140e'],
  ['Harbour Lights', '2018 · TV show · 3 seasons · Theo Lane, in Tidelands', '#2a3a5a', '#0e121c'],
  ['Deep Water', '2020 · Movie · 2 h 4 min · Ines Okafor, in Tidelands', '#1a5a5a', '#08201f'],
  ['Undertow', '2024 · TV show · 1 season · Jonah Reyes, in Tidelands', '#3a3a5a', '#10101c'],
];
const fadeTop = 'linear-gradient(#111215 30%,rgba(17,18,21,0))';
const fadeBot = 'linear-gradient(rgba(17,18,21,0),#111215 70%)';
const results = () => {
  let h = '';
  let y = 112;
  rows.forEach(([n, s, c1, c2, pill], i) => {
    h += `<div class="res" style="top:${y}px"><div class="th" style="${art(c1, c2)}"></div><div>` +
      `<div class="n">${n}</div><div class="s">${s}</div></div>` +
      (pill ? `<div class="pill">${sv(I.play, 18)}${pill}</div>` : '') + '</div>';
    if (i < rows.length - 1) h += `<div class="ln" style="top:${y + 108}px"></div>`;
    y += 116;
  });
  y += 64 - 16;
  h += `<div class="a hd" style="left:830px;top:${y}px">${sv(I.cloud, 32)}Stream more from the world of Tidelands</div>`;
  y += 36 + 26 - 8;
  [['Tidelands: The Crossing', '2023 · TV show · spin-off', 'Novaflix', '#2a6a7a', '#0a1a20'],
    ['Before the Tide', '2020 · Movie · prequel', 'Streamly', '#5a3a2a', '#1a0e0a']].forEach(([n, s, sv_, c1, c2], i) => {
    h += `<div class="res" style="top:${y}px"><div class="th" style="${art(c1, c2)}"></div><div>` +
      `<div class="n">${n}</div><div class="s">${s}</div></div><div class="pill">${sv_}${sv(I.open, 18)}</div></div>`;
    if (i === 0) h += `<div class="ln" style="top:${y + 108}px"></div>`;
    y += 116;
  });
  // fade bands: top under the field's line, bottom at the screen's foot
  h += `<div class="band" style="top:100px;background:${fadeTop};align-items:flex-start;padding-top:6px">` +
    `${sv(I.up, 30, 2.2)}</div>`;
  h += `<div class="band" style="top:996px;background:${fadeBot};align-items:flex-end;padding-bottom:10px">` +
    `${sv(I.dn, 30, 2.2)}</div>`;
  return h;
};
const split = (focusRow, focusCard) => {
  // library: its own list, rows 222-686, scrolls on its own
  let h = head('books', 'In your library', 181.5) + '<div class="a" style="left:1700px;top:164px;font-size:19px;' +
    'color:#aab2c0">12 titles</div>';
  let y = 212;
  rows.slice(0, 4).forEach(([n, s_, c1, c2, pill], i) => {
    h += `<div class="res${i === focusRow ? ' f' : ''}" style="top:${y}px"><div class="th" style="${art(c1, c2)}">` +
      `</div><div><div class="n">${n}</div><div class="s">${s_}</div></div>` +
      (pill ? `<div class="pill"${i === focusRow ? ' style="box-shadow:inset 0 0 0 1.5px #000"' : ''}>` +
        `${sv(I.play, 18)}${pill}</div>` : '') + '</div>';
    if (i < 3 && i !== focusRow && i + 1 !== focusRow) h += `<div class="ln" style="top:${y + 108}px"></div>`;
    y += 116;
  });
  h += `<div class="band" style="top:610px;background:${fadeBot};align-items:flex-end;padding-bottom:4px">` +
    `${sv(I.dn, 30, 2.2)}</div>`;
  // streaming: bottom third, one row of cards per group, moves on its own
  h += `<div class="a hd" style="left:830px;top:742px">${sv(I.cloud, 32)}Stream more from the world of Tidelands</div>`;
  h += '<div class="a" style="left:1700px;top:750px;font-size:19px;color:#aab2c0">On your services</div>';
  const cards = [['Tidelands: The Crossing', '2023 · TV show · spin-off', 'Novaflix', '#2a6a7a', '#0a1a20'],
    ['Before the Tide', '2020 · Movie · prequel', 'Streamly', '#5a3a2a', '#1a0e0a'],
    ['Tidelands: Origins', '2025 · TV show · prequel', 'Novaflix', '#3a4a6a', '#0e1220']];
  let sy = 790;
  cards.forEach(([n, s_, svc, c1, c2], i) => {
    if (i > 1) return;
    h += `<div class="res${i === focusCard ? ' f' : ''}" style="top:${sy}px"><div class="th" style="${art(c1, c2)}">` +
      `</div><div><div class="n">${n}</div><div class="s">${s_}</div></div>` +
      `<div class="pill"${i === focusCard ? ' style="box-shadow:inset 0 0 0 1.5px #000"' : ''}>${svc}` +
      `${sv(I.open, 18)}</div></div>`;
    if (i === 0 && focusCard < 0) h += `<div class="ln" style="top:${sy + 108}px"></div>`;
    sy += 116;
  });
  h += `<div class="band" style="top:${sy - 48}px;height:84px;background:${fadeBot};align-items:flex-end;` +
    `padding-bottom:4px">${sv(I.dn, 30, 2.2)}</div>`;
  return h;
};
const frames = [
  ['1 Landing - wider cards, seven people, heading on the field line', left('', 't') + landing()],
  ['2 Searching - Supernova mark, line level with the field text', left('tide', 'e') + searching()],
  ['3 Results split - library on top, streaming list below, library focused', left('tide', null) + split(1, -1)],
  ['4 Results split - streaming list focused', left('tide', null) + split(-1, 0)],
];
(async () => {
  const b = await chromium.launch();
  const pg = await b.newPage({ viewport: { width: 2000, height: 1124 }, deviceScaleFactor: 1 });
  for (const [name, f] of frames) {
    await pg.setContent(`<html><head><style>${css}</style></head><body><div class="fr">${f}</div></body></html>`);
    await pg.screenshot({ path: `tv/${name}.png`, clip: { x: 40, y: 20, width: 1924, height: 1084 } });
  }
  await b.close();
})();
