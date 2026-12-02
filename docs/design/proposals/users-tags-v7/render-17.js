// Users and tags v7, frame 17 (owner, 2 Dec 2026): the one icon picker, extended for users and tags (People,
// Occasions, then today's genre icons), opening under Edit a user's Icon row.
// Run: FONT_DIR=<@fontsource/roboto files> node render-17.js
const fs = require('fs');
const path = require('path');

let src = fs.readFileSync(path.join(__dirname, 'render.js'), 'utf8');
src = src.slice(0, src.indexOf('const FRAMES = ['));
src = src.replace("const { chromium } = require('playwright');", '');
const m = new Function('require', '__dirname', `${src}
return { F, svg, speckle, I, css, it, ic, chev, homeBg };`)(require, __dirname);
const { F, svg, speckle, I, css, it, ic, chev, homeBg } = m;
const { chromium } = require('playwright');

let gsrc = fs.readFileSync(path.join(__dirname, '..', 'home-v3', 'render-3.js'), 'utf8');
gsrc = gsrc.slice(gsrc.indexOf('const GEN = ['));
gsrc = gsrc.slice(0, gsrc.indexOf(']];') + 3);
const GEN = new Function(`${gsrc}\nreturn GEN;`)();

const PEOPLE = [
  ['Person', I.me],
  ['Two people', I.together],
  ['Guest', I.guest],
  ['Child', '<circle cx="12" cy="9" r="3"/><path d="M7.5 20a4.5 4.5 0 0 1 9 0"/><path d="M10 4.5l2-1.5 2 1.5"/>'],
  ['Rocket', '<path d="M12 2c4 3 5 8 3 13H9C7 10 8 5 12 2z"/><circle cx="12" cy="9" r="2"/>'
    + '<path d="M9 15l-3 3v3l4-2M15 15l3 3v3l-4-2"/>'],
  ['Flower', I.alex],
  ['Star', '<path d="M12 3l2.6 5.6 6.1.7-4.5 4.2 1.2 6L12 16.6 6.6 19.5l1.2-6-4.5-4.2 6.1-.7z"/>'],
  ['Crown', '<path d="M3 8l4 4 5-7 5 7 4-4-2 11H5z"/>'],
  ['Cat', '<path d="M5 20V9L4 3l5 4h6l5-4-1 6v11z"/><path d="M9 13h.1M15 13h.1M10.5 16.5h3"/>'],
  ['Dog', '<path d="M6 8c-2 0-3 3-2 6M18 8c2 0 3 3 2 6"/><path d="M6 8a6 6 0 0 1 12 0v6a6 6 0 0 1-12 0z"/>'
    + '<path d="M10 12h.1M14 12h.1M11 16h2"/>'],
  ['Coffee', '<path d="M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"/><path d="M17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3"/>'],
  ['Gamepad', '<rect x="2" y="7" width="20" height="11" rx="5"/><path d="M7 11v3M5.5 12.5h3M15 12h.1M18 13h.1"/>'],
  ['Football', '<circle cx="12" cy="12" r="9"/><path d="M12 7l4 3-1.5 4.5h-5L8 10z"/>'
    + '<path d="M12 7V3M16 10l4-1.5M14.5 14.5l2.5 3.5M9.5 14.5L7 18M8 10L4 8.5"/>'],
];

const OCCASIONS = [
  ['Christmas tree', I.xmas],
  ['Snowflake', '<path d="M12 2v20M3.3 7l17.4 10M3.3 17L20.7 7"/><path d="M9.5 3.5L12 6l2.5-2.5M9.5 20.5L12 18l2.5 2.5"/>'],
  ['Pumpkin', '<ellipse cx="12" cy="14" rx="8" ry="6.5"/><path d="M12 7.5c-2 2-2 11 0 13M12 7.5c2 2 2 11 0 13M12 7.5V4l2-1"/>'],
  ['Sun', '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4'
    + 'M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>'],
  ['Moon', '<path d="M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z"/>'],
  ['Popcorn', '<path d="M6 10l2 11h8l2-11z"/><path d="M10 10l.5 11M14 10l-.5 11"/>'
    + '<path d="M6 10a2.5 2.5 0 0 1 1-4.5 3 3 0 0 1 5-2 3 3 0 0 1 5 2A2.5 2.5 0 0 1 18 10"/>'],
  ['Film reel', '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="1.5"/><circle cx="12" cy="7" r="2"/>'
    + '<circle cx="12" cy="17" r="2"/><circle cx="7" cy="12" r="2"/><circle cx="17" cy="12" r="2"/>'],
  ['Bookmark', '<path d="M6 3h12v18l-6-4-6 4z"/>'],
];

const GENRES = GEN.filter(([n]) => n !== 'Automatic');

const extra = `
.pk{position:absolute;right:62px;width:740px;padding:10px 16px 18px;z-index:13;border-radius:18px;
 background:rgba(22,24,28,.99);box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 24px 64px 16px rgba(0,0,0,.9)}
.pk .g{display:flex;align-items:center;gap:14px;padding:14px 12px 8px;font-size:22px;color:#c9d3e6;white-space:nowrap}
.pk .g:before,.pk .g:after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.pk .gr{display:grid;grid-template-columns:repeat(5,1fr);gap:6px}
.pk .tile{height:108px;border-radius:16px;display:flex;flex-direction:column;align-items:center;justify-content:center;
 gap:10px;font-size:19px;position:relative;text-align:center;line-height:22px}
.pk .tile.on{background:#f4f6fb;color:#0b0d12}
.pk .tile .tk{position:absolute;right:10px;top:8px}
`;

function group(name, list, current) {
  const tiles = list.map(([n, d]) => {
    const on = n === current;
    const tk = on ? `<span class="tk">${svg(I.check, 20)}</span>` : '';
    return `<div class="tile${on ? ' on' : ''}">${svg(d, 34)}<span>${n}</span>${tk}</div>`;
  }).join('');
  return `<div class="g">${name}</div><div class="gr">${tiles}</div>`;
}

function f17() {
  const head = `<div style="display:flex;align-items:center;gap:18px;padding:18px 28px 10px"><span style="width:72px;
    height:72px;border-radius:36px;display:flex;align-items:center;justify-content:center;box-shadow:inset 0 0 0 2px #fff">
    ${svg(I.alex, 40)}</span><div><div style="font-size:32px;font-weight:500">Alex</div><div style="font-size:22px;
    color:#c9d3e6">14 titles · in Together with Me</div></div></div>`;
  const panel = `<div class="pane" style="right:52px;top:110px;width:760px">${head}
    ${it(ic(I.name), 'Name', '', `Alex${chev}`)}${it(ic(I.icon), 'Icon', '', `<span class="soft" style="color:#0b0d12">Flower
    </span>${chev}`, true)}<div style="height:1190px"></div></div>`;
  const picker = `<div class="pk" style="top:338px">${group('People', PEOPLE, 'Flower')}
    ${group('Occasions', OCCASIONS, '')}${group('Genres', GENRES, '')}</div>`;
  return homeBg() + '<div class="dim" style="height:2000px"></div>' + panel + picker
    + '<div class="cap2">17 · Icon: the one picker, under the Icon row; People, Occasions, Genres; OK chooses and returns</div>';
}

(async () => {
  const h = 1600;
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: h } });
  await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}${extra}</style>
    </head><body><div class="screen" style="height:${h}px">${f17()}<div class="border"></div></div>${speckle()}</body></html>`);
  await p.evaluate(() => document.fonts.ready);
  await p.screenshot({ path: path.join(__dirname, 'tv', '17-icon-picker.png') });
  await b.close();
})();
