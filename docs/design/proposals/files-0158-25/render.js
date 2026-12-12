// Files review 0.158.25 (12 Dec 2026): folder actions inline with the status pill moved in (R155), include or
// exclude a whole drive on This Device (R156), Supernova backups recognised in Files with Restore (R157).
// Built on files-v2's pieces and today's shared tab row (RULES §4). Made-up drives, folders and dates.
// Run: FONT_DIR=<dir with roboto-latin-*-normal.woff2> NODE_PATH=$(npm root -g) node render.js
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const v2 = require('../files-v2/render.js');

const { css, css2, svg, I, speckle, tabs, rbtns } = v2;
const OUT = path.join(__dirname, 'tv');

Object.assign(I, {
  backup: '<path d="M4 7l8-4 8 4v10l-8 4-8-4z"/><path d="M4 7l8 4 8-4M12 11v10"/>',
  restore: '<path d="M4 12a8 8 0 1 0 2.3-5.7"/><path d="M4 4v4h4M12 8v4l3 2"/>',
  include: '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.8 2.8L16.5 9.5"/>',
});

const css3 = `
.tabs{top:116px;gap:16px}
.tabs span{color:#9aa4b6}
.tabs .open{color:#fff}
.scanb{top:116px}
.tline{top:180px}
.crumb{top:228px}
.tools{top:220px}
.r .t{flex:none;width:720px}
.big .t{width:640px}
.r .pill{margin-right:auto}
.r .rb{width:auto;margin-right:8px}
.r .t small.dim{color:#8a93a3}
.r.dim{color:#8a93a3}
.r.dim .ic{color:#6b7382}
`;

function bar() {
  return `<div class="bar"><span>Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span>
    <span class="sp"></span><span class="open">Files</span><span>Search</span><span>Settings</span>
    <span>19:41</span></div>`;
}

// o: icon, name, line, pill, btns, on, last, chev, size, used, dim
function frow(o) {
  const cls = ['r', o.size || 'std'];
  ['on', 'last', 'dim'].forEach((k) => {
    if (o[k]) {
      cls.push(k);
    }
  });
  const used = o.used != null ? `<span class="bar2"><b style="width:${o.used}%"></b></span>` : '';
  const pill = o.pill ? `<span class="pill">${o.pill}</span>` : '<span class="pill none"></span>';
  const btns = o.on && o.btns ? rbtns(o.btns) : '';
  return `<div class="${cls.join(' ')}"><span class="ic">${svg(o.icon, o.size === 'big' ? 40 : 34)}</span>
    <span class="t"><b>${o.name}</b><small class="${o.dim ? 'dim' : ''}">${o.line}</small>${used}</span>${pill}${btns}
    <span class="ch">${o.chev ? svg(I.chev, 28) : ''}</span><i class="ln"></i></div>`;
}

function tools(vonly) {
  return `<div class="tools"><span>${svg(I.grid, 24)}Grid</span><span>${svg(I.sort, 24)}Sort: ${vonly ? 'Name' : 'Date modified'} ▾</span>
    <span>${svg(I.az, 24)}${vonly ? 'A → Z' : 'Newest first'}</span><span>${svg(vonly ? I.vonly : I.file, 24)}${vonly ? 'Videos only' : 'All files'}</span>
    </div>`;
}

// ---------- 1 Folder rows: pill moved in, actions inline ----------
function f1() {
  const B = [['Open', I.open, true], ['Add to library', I.add], ['Exclude', I.exclude]];
  const rows = [
    { name: 'Download', line: 'Folder · 3 videos · 6.2 GB', pill: 'Not added' },
    { name: 'Movies', line: 'Folder · 214 videos · 1.3 TB', pill: 'In library' },
    { name: 'Recordings from the old set-top box', line: 'Folder · 41 videos · 88.4 GB', pill: 'Not added', on: true,
      btns: B },
    { name: 'Kids', line: 'Folder · 57 videos · 102 GB', pill: 'Excluded' },
    { name: 'TV Shows', line: 'Folder · 326 videos · 2.1 TB', pill: 'In library' },
    { name: 'Android', line: 'Folder · no videos', pill: 'Not added', last: true },
  ].map((o) => frow({ icon: I.folder, chev: true, ...o }));
  return bar() + tabs('This Device', null) + '<div class="crumb">Internal storage</div>' + tools(true)
    + `<div class="list" style="top:300px">${rows.join('')}</div>`
    ;
}

// ---------- 2 This Device: a whole drive in or out ----------
function f2() {
  const rows = [
    frow({ size: 'big', icon: I.internal, name: 'Internal storage', line: 'This device · 310 videos · 14.2 GB free of 32 GB',
      used: 56, pill: 'In library', chev: true, on: true, btns: [['Open', I.open, true], ['Exclude', I.exclude]] }),
    frow({ size: 'big', icon: I.usb, name: 'Backup #1', line: 'USB drive · 1,203 videos · 1.1 TB free of 2 TB', used: 45,
      pill: 'Not added', chev: true }),
    frow({ size: 'big', icon: I.usb, name: 'Old camera drive', line: 'USB drive · 12 videos · 40 GB free of 64 GB', used: 37,
      pill: 'Excluded', chev: true, last: true }),
  ];
  return bar() + tabs('This Device', null) + `<div class="list" style="top:228px">${rows.join('')}</div>`
    ;
}

// ---------- 3 A Supernova backup in Files ----------
function f3() {
  const B = [['Restore', I.restore, true], ['Details', I.info]];
  const rows = [
    { icon: I.backup, name: 'Supernova backup 2026-12-12 1955.zip', line: 'Supernova backup · 12 Dec 2026 19:55 · 110 KB',
      pill: 'Backup', on: true, btns: B },
    { icon: I.backup, name: 'Supernova automatic backup 2026-12-11 0130.zip',
      line: 'Supernova backup · automatic · 11 Dec 2026 01:30 · 108 KB', pill: 'Backup' },
    { icon: I.backup, name: 'Supernova backup 2026-12-06 0245.zip', line: 'Supernova backup · 6 Dec 2026 02:45 · 97 KB',
      pill: 'Backup' },
    { icon: I.file, name: 'notes.txt', line: 'Not a video', dim: true, last: true },
  ].map(frow);
  return bar() + tabs('This Device', null)
    + '<div class="crumb"><em>Internal storage › Download › Supernova ›</em>Backups</div>' + tools(false)
    + `<div class="list" style="top:300px">${rows.join('')}</div>`
    ;
}

const FRAMES = [['1 Folder rows - status moved in, actions inline', f1],
  ['2 This Device - a whole drive in or out', f2],
  ['3 Backups folder - a Supernova backup with Restore', f3]];

(async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn] of FRAMES) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${css}${css2}${css3}</style></head><body>
      <div class="screen" style="height:1080px">${fn()}<div class="border"></div></div>${speckle()}</body></html>`;
    await pg.setContent(html);
    await pg.evaluate(() => document.fonts.ready);
    await pg.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await browser.close();
})();
