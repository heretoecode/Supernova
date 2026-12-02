// Users and tags v7, frames 16b and 16c (owner, 2 Dec 2026): Suggested tags with TMDB and usage reasons, a new tag
// offered at the top (16b), and what Make tag leads to (16c: the tag made, the Undo notice).
// Run: FONT_DIR=<@fontsource/roboto files> node render-16b.js
const fs = require('fs');
const path = require('path');

let src = fs.readFileSync(path.join(__dirname, 'render.js'), 'utf8');
src = src.slice(0, src.indexOf('const FRAMES = ['));
src = src.replace("const { chromium } = require('playwright');", '');
const m = new Function('require', '__dirname', `${src}
return { F, svg, speckle, I, css, bar };`)(require, __dirname);
const { F, svg, speckle, I, css, bar } = m;
const { chromium } = require('playwright');

const CAT = '<path d="M5 20V9L4 3l5 4h6l5-4-1 6v11z"/><path d="M9 13h.1M15 13h.1M10.5 16.5h3"/>';
const UNDO = '<path d="M4 12a8 8 0 1 0 2.3-5.7"/><path d="M4 4v4h4"/>';

const NEW_TAG = ['Ghibli', '9 Studio Ghibli films, none tagged yet · icon: Cat', 'Make tag'];
const TITLES = [
  ['Snowed In', '2024 · Movie · "christmas" in its TMDB keywords', 'Christmas', I.xmas],
  ['Tenet', '2020 · Movie · 4 Nolan films are tagged Classics', 'Classics', I.classic],
  ['Garden Wars S3', 'TV show · a new season of Alex\'s show', 'Alex', I.alex],
  ['Harbour Lights', 'TV show · only Alex watches this', 'Alex', I.alex],
  ['Paper Moon', '1973 · Movie · looks like your Classics: older, highly rated', 'Classics', I.classic],
  ['The Long Night Part 2', '2022 · Movie · same collection as 1 you tagged Together', 'Together', I.together],
];

function row(icon, name, line, buttons, on, last) {
  const btns = on ? buttons.map(([l, ic, f]) => `<span class="${f ? 'f' : ''}">${svg(ic, 22)}${l}</span>`).join('') : '';
  return `<div class="r std${on ? ' on' : ''}${last ? ' last' : ''}"><span class="ic">${svg(icon, 34)}</span>
    <span class="t"><b>${name}</b><small>${line}</small></span><span class="rb" style="width:auto">${btns}</span>
    <i class="ln"></i></div>`;
}

function page(withNewTag, focus) {
  const count = withNewTag ? '1 new tag · 6 titles' : '6 titles';
  let body = '';
  if (withNewTag) {
    const [n, l, b] = NEW_TAG;
    body += F.hd(I.plus, 'New tags', true)
      + row(CAT, n, l, [[b, I.plus, true], ['Skip', I.skip, false]], focus === -1, true);
  }
  body += F.hd(I.sparkle, 'Titles', !withNewTag);
  TITLES.forEach(([n, l, t, ic], k) => {
    body += row(ic, n, l, [[`Add ${t}`, I.check, true], ['Skip', I.skip, false]], focus === k, k === TITLES.length - 1);
  });
  return bar('Me').replace('<span>Files</span>', '<span class="open">Files</span>')
    + `<div class="crumb" style="top:120px"><em>Library Care ›</em>Suggested tags<em style="font-size:24px;
    margin-left:6px">${count}</em></div><div style="position:absolute;left:52px;right:110px;top:200px">${body}
    <div style="margin-top:30px;font-size:24px;color:#c9d3e6;padding-left:24px">Nothing is tagged until you press;
    a skipped suggestion doesn't come back. Folder rules you set apply on their own.</div></div>`;
}

function f16b() {
  return page(true, -1)
    + '<div class="cap2">16b · Suggested tags: a new tag offered first, then titles with their reason; one press each</div>';
}

function f16c() {
  const t = `<div class="toast2" style="bottom:100px">${svg(CAT, 30)}<span class="tx">Ghibli made<small>9 films tagged; rename or change
    its icon in Edit users and tags.</small></span><span class="u" style="box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)">${svg(UNDO, 22)}Undo</span><i class="b6"><b></b></i>
    </div>`;
  return page(false, 0).replace('6 titles</em>', '6 titles</em>') + t
    + '<div class="cap2">16c · Make tag: the tag is made and the films tagged at once; Undo notice; focus on the next row</div>';
}

(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 } });
  for (const [name, fn, h] of [['16b-suggest-a-new-tag', f16b, 1300], ['16c-new-tag-made', f16c, 1180]]) {
    await p.setViewportSize({ width: 1920, height: h });
    await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}</style></head>
      <body><div class="screen" style="height:${h}px">${fn()}<div class="border"></div></div>${speckle()}</body></html>`);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: path.join(__dirname, 'tv', `${name}.png`) });
  }
  await b.close();
})();
