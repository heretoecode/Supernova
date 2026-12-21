// Trakt list row v4 (21 Dec 2026): tv-v3 (approved 30 Nov) redrawn on RULES.md as of 21 Dec 2026.
// Run: FONT_DIR=<@fontsource/roboto files> node render-v4.js  (writes tv-v4/*.png)
const C = require('../redraw-0159/common.js');
const { sv, mr, gh } = C;
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2f4f7a', '#0f1a2a'], ['#6e2f55', '#24101c']];
const dim = '<div class="dimall"></div>';

function homeRows(y0, trakt = true, focus = -1) {
  let h = C.head(52, y0, 'play', 'Continue Watching');
  const cw = [['Tidelands', 'S1 E2 · 31 min left', 0.35], ['The Salt Road', '42 min left', 0.6],
    ['Northern Lights', 'S2 E5 · 12 of 16 left', 0.25], ['Cold Iron', '1 h 2 min left', 0.4], ['Glass Bay', 'S1 E4', 0.1]];
  cw.forEach(([t, s, b], i) => { h += C.card({ x: 52 + i * 440, y: y0 + 64, t, s, a: A[i], b }); });
  if (trakt) {
    const y1 = y0 + 64 + 225 + 64;
    h += C.head(52, y1, 'list', 'Films to Watch', '21 on your services');
    const tw = [['Glass Garden · 2019', 'Movie', 'Netflix'], ['North Window · 2020', 'TV show', 'Prime'],
      ['Copper Coast · 2021', 'Movie', 'Disney'], ['Late Trains · 2022', 'TV show', 'Netflix'],
      ['Blue Harbour · 2023', 'Movie', 'Prime']];
    tw.forEach(([t, s, l], i) => {
      h += C.card({ x: 52 + i * 440, y: y1 + 64, t, s, a: A[(i + 2) % 6], logo: C.svcLogo(l, i === focus ? 46 : 42),
        f: i === focus });
    });
    return { h, y: y1 + 64 + 225 + 64 };
  }
  return { h, y: y0 + 64 + 225 + 64 };
}
const topFade = '<div class="a" style="left:0;right:0;top:0;height:150px;z-index:10;' +
  'background:linear-gradient(#000 0,#000 55%,rgba(0,0,0,0))"></div>';

const frames = [];

// 01 Customise Home, Home scrolled to its foot: the Customise Home button in view, the panel clear of it.
{
  let h = C.top({ open: 'Home', third: 'Documentaries' }) + topFade;
  h += C.head(52, 150, 'list', 'Films to Watch', '21 on your services');
  const tw = [['Glass Garden · 2019', 'Movie', 'Netflix'], ['North Window · 2020', 'TV show', 'Prime'],
    ['Copper Coast · 2021', 'Movie', 'Disney'], ['Late Trains · 2022', 'TV show', 'Netflix'], ['Blue Harbour · 2023', 'Movie', 'Prime']];
  tw.forEach(([t, s, l], i) => { h += C.card({ x: 52 + i * 440, y: 214, t, s, a: A[(i + 2) % 6], logo: C.svcLogo(l, 42) }); });
  h += C.head(52, 503, 'film', 'Recently Added');
  [0, 1, 2, 3, 4].forEach((i) => { h += C.card({ x: 52 + i * 440, y: 567, t: ['Paper Moon', 'Harbour Lights', 'Tenet', 'Snowed In', 'Holly Lane'][i], s: ['Movie', '2 seasons · 16 episodes', 'Movie', 'Movie', 'Movie'][i], a: A[(i + 4) % 6] }); });
  h += `<div class="a" style="left:52px;top:880px"><span class="btn">${sv('pencil', 28)}Customise Home</span></div>`;
  const inner = gh('Shown On Home') +
    mr({ ic: 'play', t: 'Continue Watching' }) + mr({ ic: 'film', t: 'Recently Added' }) +
    mr({ ic: 'leaf', t: 'Nature Nights', q: 'Your row', chev: true }) + mr({ ic: 'list', t: 'Films to Watch', q: 'Your Trakt list', chev: true }) +
    mr({ ic: 'trend', t: 'Trending on Trakt' }) + gh('Hidden') + mr({ ic: 'star', t: 'Popular on Trakt' }) +
    C.sep() + mr({ ic: 'plus', t: 'Add a row', s: 'From your library', chev: true }) +
    mr({ ic: 'checkc', t: 'Add a Trakt list', s: 'What you can stream from a list', chev: true, f: true });
  h += C.pop(1188, 112, 680, inner);
  frames.push({ name: '01-customise-home', html: h });
}

// The one window, "Add a Trakt list" (no title: opened from a named row).
const WX = 132;
const WY = 112;
const WW = 1656;
const LW = 760;
function rightSide(chosen) {
  if (!chosen) {
    return '<div style="font-size:27px;margin:14px 22px 6px">Choose a list on the left.</div>' +
      mr({ ic: 'cloud', t: 'On your services', dis: true }) + gh('The Row') +
      mr({ ic: 't', t: 'Row name', dis: true }) + mr({ ic: 'icons', t: 'Icon', dis: true, chev: true }) +
      mr({ ic: 'hash', t: 'Maximum items', dis: true, step: '20' }) +
      '<div class="note" style="margin:16px 22px;line-height:32px">Only titles you can stream on your services; titles ' +
      'in your library are left out. Checked every day; the row hides while nothing is available.</div>' +
      `<div style="margin:6px 8px;opacity:.4"><span class="btn">${sv('plus', 28)}Add row</span></div>`;
  }
  return '<div style="padding:12px 22px 4px"><div style="font-size:34px;font-weight:500">Christmas Classics</div>' +
    '<div class="note" style="margin-top:6px">by holly_j · 48 titles · trending on Trakt</div></div>' +
    mr({ ic: 'cloud', t: 'On your services', s: 'Netflix 9 · Prime Video 7 · Disney+ 5', v: '21 of 48' }) + gh('The Row') +
    mr({ ic: 't', t: 'Row name', v: 'Christmas Classics' }) + mr({ ic: 'icons', t: 'Icon', v: 'Automatic', chev: true }) +
    mr({ ic: 'hash', t: 'Maximum items', step: '20' }) +
    '<div class="note" style="margin:16px 22px;line-height:32px">Only titles you can stream on your services; titles in ' +
    'your library are left out. Checked every day; the row hides while nothing is available.</div>' +
    `<div style="margin:6px 8px"><span class="btn f">${sv('plus', 28)}Add row</span></div>`;
}
const field = (text, active) => `<div class="field" style="position:relative;height:72px;margin:4px 8px 10px;` +
  `${active ? 'box-shadow:inset 0 0 0 2px #fff' : ''}">${sv('search', 30)}` +
  (text ? `<span>${text}<span class="caret"></span></span>` :
    '<span style="color:#8f97a6">Search lists, or paste a link</span>') + '</div>';
const listRow = (t, by, o = {}) => mr({ ic: 'checkc', t, s: by, f: o.f, tick: o.tick, tickSlot: true, style: o.fade ?
  `opacity:${o.fade}` : '' });
function leftList(opts = {}) {
  let h = field('', false) + gh('Your Lists');
  if (opts.signin) h += opts.signin;
  else h += mr({ ic: 'person', t: 'Sign in to Trakt', s: 'To see your own lists here', chev: true });
  h += gh('Trending on Trakt') +
    listRow('Christmas Classics', 'by holly_j · 48 titles', { f: opts.f === 0, tick: opts.tick }) +
    listRow('Cosy Winter Films', 'by snowday · 36 titles', { fade: opts.short ? 0.35 : undefined }) +
    (opts.short ? '' : listRow('Best of 2026 So Far', 'by filmdiary · 60 titles'));
  if (!opts.short) {
    h += gh('Popular on Trakt') + listRow('Films to Watch Before You Die', 'by cinephile_88 · 1,001 titles') +
      listRow('Best Sitcoms Ever', 'by laughtrack · 75 titles', { fade: 0.55 }) +
      listRow('Classic Film Noir', 'by darkcity · 90 titles', { fade: 0.2 });
  }
  return h;
}
const arrow = (y) => `<div class="a" style="left:${WX + LW / 2 - 16}px;top:${y}px;color:#fff;z-index:45">${sv('dn', 34, 2.4)}</div>`;
function windowFrame(left, chosen, extra = '') {
  let h = C.top({ open: 'Home', third: 'Documentaries' }) + homeRows(150).h + dim;
  h += `<div class="pop" style="left:${WX}px;top:${WY}px;width:${WW}px;height:916px;padding:0;display:flex;overflow:hidden">` +
    `<div style="width:${LW}px;padding:14px 14px;border-right:1px solid rgba(255,255,255,.14);overflow:hidden">${left}</div>` +
    `<div style="flex:1;padding:14px 14px">${rightSide(chosen)}</div></div>${extra}`;
  return h;
}
frames.push({ name: '02-add-a-trakt-list', html: windowFrame(leftList({ f: 0 }), false, arrow(WY + 916 - 60)) });

// 03 typing: the one keyboard inside the window, under the search row; matches filter live under it.
{
  const kx = WX + 14 + 8;
  const ky = WY + 14 + 4 + 72 + 30;
  const k = C.kb(kx, ky, LW - 44, 'r');
  const after = ky + k.h + 16;
  let left = field('christmas', true) + `<div style="height:${k.h + 30}px"></div>` +
    gh('3 Lists Match') + listRow('Christmas Classics', 'by holly_j · 48 titles') +
    listRow('Christmas at the Cinema', 'by festivefilm · 25 titles') + listRow('Christmas Telly', 'by boxingday · 40 titles', { fade: 0.4 });
  const h = windowFrame(left, false, `<div style="position:absolute;z-index:46">${k.html}</div>`);
  frames.push({ name: '03-typing', html: h });
  void after;
}

// 03b sign in to Trakt in place, inside Your Lists.
{
  const qr = (() => {
    let s = 7;
    const r = () => (s = (s * 16807) % 2147483647) / 2147483647;
    let cells = '';
    for (let y = 0; y < 21; y++) for (let x = 0; x < 21; x++) {
      const fin = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13);
      if (fin) continue;
      if (r() < 0.48) cells += `<rect x="${x}" y="${y}" width="1" height="1"/>`;
    }
    const f = (x, y) => `<rect x="${x}" y="${y}" width="7" height="7"/><rect x="${x + 1}" y="${y + 1}" width="5" height="5" ` +
      `fill="#fff"/><rect x="${x + 2}" y="${y + 2}" width="3" height="3"/>`;
    return `<svg width="170" height="170" viewBox="-2 -2 25 25" style="background:#fff;border-radius:8px;flex:none">` +
      `<g fill="#000">${cells}${f(0, 0)}${f(14, 0)}${f(0, 14)}</g></svg>`;
  })();
  const signin = '<div style="margin:6px 8px 10px;padding:20px 22px;border-radius:18px;background:rgba(255,255,255,.05)">' +
    '<div style="font-size:25px;line-height:34px">On your phone, go to <b style="font-weight:500">trakt.tv/activate</b> and ' +
    'enter this code, or scan the QR code to open it with the code filled in.</div>' +
    `<div style="display:flex;align-items:center;gap:40px;margin:20px 0"><div style="font-size:56px;font-weight:500;` +
    `letter-spacing:6px;padding:10px 26px;border-radius:16px;background:#2a2d33">AB12-CD34</div>${qr}</div>` +
    `<div style="display:flex;align-items:center;gap:14px;font-size:24px">${C.mark(30, 0.12)}Waiting for you to confirm · ` +
    'Back cancels</div><div class="note" style="margin-top:14px;line-height:30px">This only lets Supernova read your lists. ' +
    'Telling Trakt what you watch stays off; turn it on in Settings › Services › Trakt.</div>' +
    `<div style="margin-top:14px"><span class="btn f">${sv('refresh', 26)}New code</span></div></div>`;
  frames.push({ name: '03b-sign-in-here', html: windowFrame(leftList({ signin, short: true }), false, arrow(WY + 916 - 52)) });
}

frames.push({ name: '04-list-chosen', html: windowFrame(leftList({ tick: true }), true, arrow(WY + 916 - 60)) });

// 05 the row on Home.
{
  let h = C.top({ open: 'Home', third: 'Documentaries' }) + topFade;
  const r = homeRows(150, true, 0);
  h += r.h + C.head(52, r.y, 'film', 'Recently Added');
  [0, 1, 2, 3, 4].forEach((i) => { h += C.card({ x: 52 + i * 440, y: r.y + 64, t: ['Paper Moon', 'Harbour Lights', 'Tenet', 'Snowed In', 'Holly Lane'][i], s: ['Movie', '2 seasons · 16 episodes', 'Movie', 'Movie', 'Movie'][i], a: A[(i + 4) % 6] }); });
  frames.push({ name: '05-home-row', html: h });
}

C.render(`${__dirname}/tv-v4`, frames).then(() => console.log('trakt done'));
