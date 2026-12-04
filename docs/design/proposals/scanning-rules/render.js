// Scanning rules (owner, 4 Dec 2026): Settings › Library › Finding Videos, the folder-names list and its keyboard,
// and the per-connection row on Edit. FONT_DIR=<@fontsource/roboto files> node render.js → tv/*.png
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const S = require('../settings-v3/render.js');
const R = require('../refine-0158-19/render.js');

const { F, I, svg } = S;
const SMALL = '<path d="M6 3h8l4 4v14H6z"/><path d="M14 3v4h4"/><path d="M12 11v6M9.5 14.5L12 17l2.5-2.5"/>';
const DEVICE = F.I.device || I.thumbs;

function sections(focus) {
  const all = S.libSections('');
  all[0][2] = all[0][2].filter(r => r.n !== 'Look for new videos');
  const find = [I.newv, 'Finding Videos', [
    { ic: I.newv, n: 'Look for new videos', l: 'Never sooner, never while you watch; Scan library always looks', k: 'step',
      v: 'Every 6 hours' },
    { ic: DEVICE, n: 'Watch this device', l: 'Looks when a video is copied on, never for Supernova\'s own files',
      k: 'sw', v: true },
    { ic: SMALL, n: 'Skip small files', l: 'Keeps samples and trailers out', k: 'step', v: 'Under 100 MB' },
    { ic: F.I.folder, n: 'Skip folders named', l: 'On every drive and connection', k: 'go', v: 'Sample, Making of' },
  ]];
  find[2].forEach(r => {
    r.on = r.n === focus;
  });
  all.splice(1, 0, find);
  return all;
}

function s01() {
  return S.page('Library', sections('Look for new videos'), { cap: '' });
}

const mark = ic => `<span style="width:40px;display:flex;justify-content:center;color:inherit;flex:none">${svg(ic, 28)}</span>`;

function s02() {
  const common = [['Sample', true], ['Samples', false], ['Trailers', false], ['Featurettes', false],
    ['Behind the Scenes', false], ['Deleted Scenes', false], ['Interviews', false], ['Extras', false]];
  const fold = mark(F.I.folder);
  const rows = [[mark(F.I.plus || '<path d="M12 5v14M5 12h14"/>'), 'Add a name', '', false, false],
    S.grp('Common Names'),
    ...common.map(([n, t], k) => [fold, n, '', t, k === 2]),
    S.grp('Your Names'),
    [fold, 'Making of', '', true, false],
    '<div style="padding:18px 24px 6px;font-size:24px;color:#c9d3e6;line-height:34px">Ticked names are skipped.<br>'
      + 'Capital letters don\'t matter.</div>'];
  return S.page('Library', sections('Skip folders named'), { cap: '', arrows: false,
    extra: S.cl(rows, { top: 520, width: 640 }) });
}

function s03() {
  const field = `<div class="fr2 typing"><span class="fic">${svg(F.I.folder, 28)}</span><span class="lb" style="width:240px">
    Folder name</span><span class="vl">Making of<i class="caret" style="margin-left:4px"></i></span><i class="ln"></i></div>`;
  return S.bar() + S.tabs('Library', null) + `<div class="crumb"><em>Library › Skip folders named ›</em>Add a name</div>
    <div class="form" style="width:900px">${field}<div class="fbtns"><span>${svg(I.tick || F.I.tick, 22)}Add</span></div>
    </div>` + S.keyboard('f', '<b>Skip folders named:</b> any folder with this name, on every drive and connection.<br>'
    + 'Done adds it to the list. Back leaves without adding.');
}

function f04() {
  const row = R.frow('newv' in R.I ? 'newv' : 'scan', 'Look for videos', `<span style="flex:1"></span><span style="opacity:.45">
    ${svg('<path d="M15 6l-6 6 6 6"/>', 26)}</span><span>As in Settings · every 6 hours</span><span style="opacity:.45">
    ${svg('<path d="M9 6l6 6-6 6"/>', 26)}</span>`, 'f');
  const form = R.editForm('removed', row).replace('class="frow f"', 'class="frow "');
  return `${R.topbar('Files')}${R.filesTabs()}<div class="crumb">Connections › <b>Edit · Seedbox</b></div>${form}
    ${R.keyboard()}<div class="help"><b>Look for videos:</b> this connection alone. As in Settings · Every 3 hours ·
    Every 12 hours · Daily · Only when I ask.<br>Back leaves without saving.</div>`;
}

const FRAMES = [['01-library-finding-videos', s01, 'S', 3080], ['02-skip-folders-named', s02, 'S', 3080],
  ['03-add-a-name', s03, 'S', 1080], ['04-connection-look-for-videos', f04, 'R', 1080]];

(async () => {
  const OUT = path.join(__dirname, 'tv');
  fs.mkdirSync(OUT, { recursive: true });
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn, kind, h] of FRAMES) {
    const style = kind === 'S' ? `${F.css}${F.css2}${S.css}.cap2{display:none}` : R.css;
    await pg.setViewportSize({ width: 1920, height: h });
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${style}</style></head><body>
      <div class="screen ${kind === 'R' ? 'sp' : ''}" style="height:${h}px">${fn()}<div class="border"></div></div>
      ${(kind === 'S' ? S.speckle : R.speckle)()}</body></html>`;
    await pg.setContent(html);
    await pg.evaluate(() => document.fonts.ready);
    const listEnd = await pg.evaluate(() => {
      const l = document.querySelector('.list');
      const o = document.querySelector('.r.on'); return [l ? l.getBoundingClientRect().bottom : 0, o ? o.getBoundingClientRect().top : 0];
    });
    console.log(name, 'list ends at', JSON.stringify(listEnd));
    await pg.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await browser.close();
})();
