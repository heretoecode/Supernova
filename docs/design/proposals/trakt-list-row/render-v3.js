// Trakt list row, v3 (30 Nov 2026): the approved 16 Nov design (optB) redrawn on today's rules: current top bar,
// Customise Home as built (Shown on Home / Hidden), panels with the outline, steppers, row design A, the service's
// logo centred on each card (as More Like This). No Phone key any more (RULES §15), so a list is found by name.
// node render-v3.js <font dir>
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
process.env.FONT_DIR = process.env.FONT_DIR || process.argv[2];
const F = require('../files-v2/render.js');

const { svg, speckle, keyboard } = F;
const I = Object.assign({}, F.I, {
  trakt: '<circle cx="12" cy="12" r="9"/><path d="M8 12l3 3 6-6"/>',
  rows: '<path d="M4 6h16M4 12h16M4 18h16"/>',
  name: '<path d="M4 7V5h16v2M12 5v14M9 19h6"/>',
  icon: '<rect x="4" y="4" width="7" height="7" rx="1"/><rect x="13" y="4" width="7" height="7" rx="1"/><rect x="4" y="13" width="7" height="7" rx="1"/><rect x="13" y="13" width="7" height="7" rx="1"/>',
  max: '<path d="M4 6h10M4 12h16M4 18h7"/>',
  cloud: '<path d="M7 18h10a4 4 0 0 0 .6-8A6 6 0 0 0 6 9.5 4.3 4.3 0 0 0 7 18z"/>',
  link: '<path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/>',
  cw: '<path d="M7 4l13 8-13 8z"/>',
  ra: '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M8 3h8"/>',
  leaf: '<path d="M5 19c10 0 14-6 14-14C9 5 5 9 5 19zM5 19l8-8"/>',
  trend: '<path d="M3 17l6-6 4 4 8-8M15 7h6v6"/>',
  hidden: '<path d="M3 3l18 18"/><path d="M10.6 6.1A10 10 0 0 1 22 12s-1.3 2.3-3.6 4.2M6.4 7.5C3.6 9.4 2 12 2 12s4 7 10 7c1.4 0 2.7-.4 3.9-1"/>',
  find: '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.5-4.5"/>',
  person: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  fire: '<path d="M12 3c1 4 5 5 5 10a5 5 0 0 1-10 0c0-3 2-4 2-7 1 1 2 2 3 3 0-2 0-4 0-6z"/>',
  move: '<path d="M12 4v16M8 8l4-4 4 4M8 16l4 4 4-4"/>',
  edit: '<path d="M14.5 5.5l4 4L8 20H4v-4z"/>',
});

const css = `
.pane{position:absolute;z-index:12;border-radius:20px;background:rgba(22,24,28,.99);padding:12px 0;
 box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px 12px rgba(0,0,0,.85)}
.pane .g{display:flex;align-items:center;gap:14px;padding:12px 28px 6px;font-size:24px;color:#c9d3e6;white-space:nowrap}
.pane .g:before,.pane .g:after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.pane .it{display:flex;align-items:center;gap:16px;min-height:62px;margin:0 10px;padding:6px 18px;border-radius:14px;
 font-size:26px;white-space:nowrap}
.pane .it.f{background:#f4f6fb;color:#0b0d12}
.pane .it.dis{opacity:.4}
.pane .it .ic{display:flex;color:#c9d3e6;flex:none}
.pane .it.f .ic{color:#0b0d12}
.pane .it .tx{display:flex;flex-direction:column;gap:2px;min-width:0}
.pane .it .tx small{font-size:21px;color:#c9d3e6}
.pane .it.f .tx small{color:#3a4256}
.pane .it .vl{margin-left:auto;padding-left:30px;display:flex;align-items:center;gap:10px;font-weight:500}
.pane .it .vl .soft{font-weight:400;color:#c9d3e6}
.pane .it.f .vl .soft{color:#3a4256}
.pane .it .vl i{font-style:normal;opacity:.45;display:flex}
.pane .it.f .vl i{opacity:1}
.pane .bt{display:flex;gap:8px;margin-left:auto;padding-left:20px}
.pane .bt span{height:44px;padding:0 16px;border-radius:16px;display:flex;align-items:center;gap:8px;font-size:21px;
 box-shadow:inset 0 0 0 1.5px rgba(11,13,18,.45)}
.pane .bt span.f{background:#0b0d12;color:#fff;box-shadow:none}
.pane .line{height:1px;background:rgba(255,255,255,.18);margin:8px 28px}
.pane .note{font-size:22px;color:#c9d3e6;line-height:32px;padding:10px 28px 4px;white-space:normal}
.pane .wide{margin:14px 22px 10px;height:56px;border-radius:20px;display:flex;align-items:center;justify-content:center;
 gap:10px;font-size:25px;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)}
.pane .wide.f{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.pane .srch{display:flex;align-items:center;gap:16px;height:64px;margin:6px 10px;padding:0 18px;border-radius:14px;
 font-size:26px;background:#24272d;box-shadow:inset 0 0 0 2px rgba(255,255,255,.6)}
.hrow{position:absolute;left:52px;right:0}
.hrow .hh{display:flex;align-items:center;gap:14px;font-size:30px;font-weight:500;margin-bottom:22px}
.hrow .hh small{font-size:23px;color:#c9d3e6;font-weight:400;margin-left:8px}
.hrow .hh svg{color:#c9d3e6}
.cards{display:flex;gap:40px}
.cd{position:relative;width:400px;height:225px;border-radius:14px;overflow:hidden;flex:none}
.cd.f{transform:scale(1.08);transform-origin:left center;box-shadow:0 0 0 4px #fff;z-index:2}
.cd .art{position:absolute;inset:0}
.cd .fade{position:absolute;left:0;right:0;bottom:0;height:60%;background:linear-gradient(0deg,rgba(8,9,11,.92),rgba(8,9,11,0))}
.cd .e{position:absolute;inset:0;border-radius:14px;box-shadow:inset 0 0 0 1px #fff,inset 0 0 24px rgba(0,0,0,.35)}
.cd.f .e{box-shadow:inset 0 0 24px rgba(0,0,0,.35)}
.cd .c1{position:absolute;left:18px;bottom:40px;font-size:24px;font-weight:500}
.cd .c2{position:absolute;left:18px;bottom:14px;font-size:19px;color:#c9d3e6}
.cd .lg{position:absolute;left:50%;top:42%;transform:translate(-50%,-50%);height:54px;padding:0 18px;border-radius:12px;
 display:flex;align-items:center;font-size:28px;font-weight:900;letter-spacing:1px;color:#fff;
 box-shadow:0 4px 14px rgba(0,0,0,.5)}
.dim{position:absolute;inset:0;background:rgba(10,11,13,.5);z-index:11}
`;

function bar() {
  return `<div class="bar"><span class="open">Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span>
    <span class="sp"></span><span>Files</span><span>Search</span><span>Settings</span><span>18:40</span></div>`;
}

const ARTS = [['#7a3b2e', '#26120d'], ['#2f5c4a', '#0e1d17'], ['#5a4a7a', '#1a1426'], ['#8a6a2a', '#2a1f0a'],
  ['#2d4a7a', '#0d1626'], ['#6a2d5a', '#200d1a']];
const art = k => `linear-gradient(160deg,${ARTS[k % 6][0]},${ARTS[k % 6][1]})`;
const LOGO = { N: ['#e50914', 'NETFLIX'], P: ['#00a8e1', 'prime video'], D: ['#113ccf', 'Disney+'] };

function card(t, l, k, f, logo) {
  const lg = logo ? `<span class="lg" style="background:${LOGO[logo][0]};${logo === 'P' ? 'font-weight:700;font-size:25px;'
    + 'letter-spacing:0' : ''}">${LOGO[logo][1]}</span>` : '';
  return `<div class="cd${f ? ' f' : ''}"><div class="art" style="background:${art(k)}"></div><div class="fade"></div>${lg}
    <div class="c1">${t}</div><div class="c2">${l}</div><div class="e"></div></div>`;
}

function homeRows(top, traktFocus) {
  const cw = [['Tidelands', 'S1 E2 · 31 min left'], ['The Salt Road', '42 min left'], ['Northern Lights', 'S2 E5'],
    ['Cold Iron', '1 h 2 min left'], ['Glass Bay', 'S1 E4']];
  const tk = [['Glass Garden', '2019 · Movie', 'N'], ['North Window', '2020 · TV show', 'P'], ['Copper Coast', '2021 · Movie',
    'D'], ['Late Trains', '2022 · TV show', 'N'], ['Blue Harbour', '2023 · Movie', 'P']];
  return `<div class="hrow" style="top:${top}px"><div class="hh">${svg(I.cw, 30)}Continue Watching</div><div class="cards">
    ${cw.map(([a, b], k) => card(a, b, k, false)).join('')}</div></div>
    <div class="hrow" style="top:${top + 340}px"><div class="hh">${svg(I.rows, 30)}Films to Watch<small>12 on your services
    </small></div><div class="cards">${tk.map(([a, b, l], k) => card(a, b, k + 2, traktFocus && k === 0, l)).join('')}
    </div></div>`;
}

function customise(focus) {
  const R = [[I.cw, 'Continue Watching'], [I.ra, 'Recently Added'], [I.leaf, 'Nature Nights', 'Your row'],
    [I.trend, 'Trending on Trakt']];
  const H = [[I.fire, 'Popular on Trakt']];
  const it = ([ic, n, side]) => `<div class="it">${svg(ic, 26)}<span>${n}</span>${side ? `<span class="vl"><span class="soft"
    style="font-size:21px">${side}</span></span>` : ''}</div>`;
  const add = (ic, n, l, f) => `<div class="it${f ? ' f' : ''}"><span class="ic">${svg(ic, 26)}</span><span class="tx">${n}
    <small>${l}</small></span></div>`;
  return `<div class="pane" style="right:52px;top:110px;width:680px"><div class="g">Shown on Home</div>${R.map(it).join('')}
    <div class="g">Hidden</div>${H.map(it).join('')}<div class="line"></div>
    ${add(I.plus, 'Add a row', 'From your library', focus === 'row')}
    ${add(I.trakt, 'Add a Trakt list', 'What you can stream from a list', focus === 'trakt')}</div>`;
}

function page(inner, cap) {
  return bar() + `<div style="position:absolute;left:52px;right:0;top:120px;height:430px;border-radius:20px;
    background:linear-gradient(120deg,#3b2f26,#141519 70%);box-shadow:inset 0 0 0 1px #fff"><div style="position:absolute;
    left:52px;bottom:60px;font-size:64px;font-weight:900;letter-spacing:6px;color:#efe6d6">SNOWED IN</div></div>`
    + homeRows(600, false) + inner + `<div class="cap2">${cap}</div>`;
}

function t01() {
  return page(customise('trakt'), '01 · Customise Home: Add a Trakt list under Add a row');
}

// One window for the whole job (owner, 30 Nov: no stacked panels): left, choose a list; right, the row.
function bigWindow(o) {
  const it = (ic, n, l, f) => `<div class="it${f ? ' f' : ''}"><span class="ic">${svg(ic, 26)}</span><span class="tx">${n}
    <small>${l}</small></span></div>`;
  const field = `<div class="srch" style="${o.typing ? '' : 'box-shadow:none;color:#c9d3e6'}${o.focus === 'search'
    ? ';background:#f4f6fb;color:#0b0d12' : ''}">${svg(I.find, 26)}${o.typing ? 'christmas<i style="display:inline-block;'
    + 'width:3px;height:32px;background:#fff;margin-left:-6px"></i>' : 'Search lists, or paste a link'}</div>`;
  const signIn = `<div style="margin:6px 28px 10px;padding:20px 22px;border-radius:16px;background:#1d2026">
    <div style="font-size:24px">On your phone, go to <b style="font-weight:500">trakt.tv/activate</b> and enter this code,
    </div><div style="font-size:22px;color:#c9d3e6;margin-top:4px">or scan the QR code to open it with the code filled in.
    </div>
    <div style="display:flex;gap:24px;align-items:center;justify-content:space-around;margin-top:16px"><span style="padding:12px 22px;border-radius:16px;
    background:#2a2e35;font-size:40px;font-weight:500;letter-spacing:5px;white-space:nowrap">AB12-CD34</span>
    <svg width="110" height="110" style="border-radius:8px;flex:none"><rect width="110" height="110" fill="#fff"/>
    <rect x="8" y="8" width="26" height="26" fill="#000"/><rect x="13" y="13" width="16" height="16" fill="#fff"/>
    <rect x="76" y="8" width="26" height="26" fill="#000"/><rect x="81" y="13" width="16" height="16" fill="#fff"/>
    <rect x="8" y="76" width="26" height="26" fill="#000"/><rect x="13" y="81" width="16" height="16" fill="#fff"/>
    ${Array.from({ length: 34 }, (_, k) => `<rect x="${40 + (k * 29) % 62}" y="${10 + (k * 41) % 90}" width="7" height="7"
    fill="#000"/>`).join('')}</svg></div><div style="display:flex;align-items:center;gap:10px;margin-top:14px;font-size:21px;
    color:#c9d3e6">${F.ring(22)}Waiting for you to confirm · Back cancels</div>
    <div style="display:flex;gap:10px;margin-top:14px;font-size:21px;line-height:30px;color:#fff">${svg(I.info, 22)}<span>This
    only lets Supernova read your lists. Telling Trakt what you watch stays off; turn it on in Settings › Services ›
    Trakt.</span></div></div>`;
  const yours = o.signIn ? signIn : it(I.person, 'Sign in to Trakt', 'To see your own lists here', o.focus === 'signin');
  const lists = `<div class="g">Your Lists</div>${yours}<div class="g">Trending on Trakt</div>
    ${it(I.trakt, 'Christmas Classics', 'by holly_j · 48 titles', o.focus === 'list').replace('</span></div>', o.chosen
    ? `</span><span style="margin-left:auto;display:flex">${svg(I.tick, 26)}</span></div>` : '</span></div>')}
    ${it(I.trakt, 'Cosy Winter Films', 'by snowday · 36 titles', false)}
    ${o.signIn ? '' : it(I.trakt, 'Best of 2026 So Far', 'by filmdiary · 60 titles', false)}
    <div class="g">Popular on Trakt</div>${it(I.trakt, 'Films to Watch Before You Die', 'by cinephile_88 · 1,001 titles',
    false)}${o.signIn ? '' : it(I.trakt, 'Best Sitcoms Ever', 'by laughtrack · 75 titles', false)}`;
  const kb = o.typing ? keyboard('r', '').replace('class="kbd"', 'class="kbd" style="position:static;width:auto;'
    + 'margin:8px 10px 0"').replace('<div class="help"></div>', '') : '';
  const band = o.typing ? '' : `<div style="position:absolute;left:0;right:0;bottom:0;height:84px;border-radius:0 0 0 20px;
    background:linear-gradient(180deg,rgba(22,24,28,0),rgba(22,24,28,.96) 55%,#121417);display:flex;align-items:flex-end;
    justify-content:center;padding-bottom:12px;color:#fff">${svg(I.down, 32)}</div>`;
  const left = `<div style="position:absolute;left:0;top:0;bottom:0;width:760px;padding:6px 0;overflow:hidden">${field}${o.typing
    ? kb : lists + (o.signIn ? '' : `${it(I.trakt, 'Classic Film Noir', 'by darkcity · 90 titles', false)}`)}${band}</div>`;
  const row = (ic, n, l, v, f, dis, chev = true) => `<div class="it${f ? ' f' : ''}${dis ? ' dis' : ''}"><span class="ic">${svg(
    ic, 26)}</span><span class="tx">${n}${l ? `<small>${l}</small>` : ''}</span><span class="vl">${v}${chev ? svg(I.chev, 24)
    : ''}</span></div>`;
  const step = v => `<i>${svg('<path d="M15 6l-6 6 6 6"/>', 24)}</i>${v}<i>${svg(I.chev, 24)}</i>`;
  const ch = o.chosen;
  const right = `<div style="position:absolute;left:770px;right:0;top:0;bottom:0;padding:6px 0;border-left:1px solid
    rgba(255,255,255,.14)">${ch ? `<div style="padding:14px 28px 8px"><div style="font-size:30px;font-weight:500">Christmas
    Classics</div><div style="font-size:22px;color:#c9d3e6;margin-top:6px">by holly_j · 48 titles · trending on Trakt</div>
    </div>` : `<div style="padding:18px 28px;font-size:24px;color:#c9d3e6">Choose a list on the left.</div>`}
    ${row(I.cloud, 'On your services', ch ? 'Netflix 9 · Prime Video 7 · Disney+ 5' : '', ch ? '21 of 48' : '', false, !ch,
    false)}<div class="g">The Row</div>
    ${row(I.name, 'Row name', '', ch ? 'Christmas Classics' : '', false, !ch)}
    ${row(I.icon, 'Icon', '', ch ? 'Automatic' : '', false, !ch)}
    ${row(I.max, 'Maximum items', '', ch ? step('20') : '', false, !ch, false)}
    <div class="note">Only titles you can stream on your services; titles in your library are left out. Checked every day;
    the row hides while nothing is available.</div><div class="wide${o.focus === 'add' ? ' f' : ''}" style="${ch ? ''
    : 'opacity:.4'}">${svg(I.plus, 24)}Add row</div></div>`;
  return `<div class="pane" style="left:160px;right:160px;top:150px;height:820px;padding:0">
    <div style="padding:26px 28px 0;font-size:30px;font-weight:500">Add a Trakt list</div>
    <div style="position:absolute;left:0;right:0;top:80px;bottom:0">${left}${right}</div></div>`;
}

function t02() {
  return page('<div class="dim" style="background:rgba(10,11,13,.7)"></div>' + bigWindow({ focus: 'list' }),
    '02 · Add a Trakt list: one window; choose on the left, the row on the right');
}

function t03() {
  return page('<div class="dim" style="background:rgba(10,11,13,.7)"></div>' + bigWindow({ typing: true }),
    '03 · OK on the search row: the one keyboard inside the window, under the row; Done shows the matches');
}

function t03b() {
  return page('<div class="dim" style="background:rgba(10,11,13,.7)"></div>' + bigWindow({ signIn: true }),
    '03b · Sign in to Trakt in place: the code shows inside Your Lists; once confirmed, your lists fill in');
}

function t04() {
  return page('<div class="dim" style="background:rgba(10,11,13,.7)"></div>' + bigWindow({ chosen: true, focus: 'add' }),
    '04 · A list chosen: what you can stream from it, the row\'s name, icon and size, then Add row');
}

function t05() {
  return bar() + homeRows(150, true) + `<div class="hrow" style="top:880px"><div class="hh">${svg(I.ra, 30)}Recently Added</div></div>`
    + '<div class="cap2">05 · The row on Home: each card carries its service\'s logo; OK opens the title in that app</div>';
}

const FRAMES = [['01-customise-home', t01], ['02-add-a-trakt-list', t02], ['03-typing', t03], ['03b-sign-in-here', t03b],
  ['04-list-chosen', t04], ['05-home-row', t05]];

(async () => {
  const OUT = path.join(__dirname, 'tv-v3');
  fs.mkdirSync(OUT, { recursive: true });
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 } });
  for (const [name, fn] of FRAMES) {
    await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}</style></head><body>
      <div class="screen" style="height:1080px">${fn()}<div class="border"></div></div>${speckle()}</body></html>`);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await b.close();
})();
