// J2 choose a version at Play, and P94 a connection's own page (owner, 4 Dec 2026).
// FONT_DIR=<@fontsource/roboto files> node render.js → tv/*.png (1920×1080, speckled, framed)
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const R = require('../refine-0158-19/render.js');

const { svg } = R;
const IC = {
  film: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
  folder: '<path d="M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z"/>',
  play: '<path d="M7 4l13 8-13 8z"/>', trailer: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M10 9l5 3-5 3z"/>',
  more: '<circle cx="5" cy="12" r="1.3"/><circle cx="12" cy="12" r="1.3"/><circle cx="19" cy="12" r="1.3"/>',
  tick: '<path d="M5 12.5l4.5 4.5L19 7.5"/>', open: '<path d="M4 12h14M13 6l6 6-6 6"/>',
  ex: '<circle cx="12" cy="12" r="9"/><path d="M6 6l12 12"/>', inc: '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l3 3 5-6"/>',
  plus: '<path d="M12 5v14M5 12h14"/>', conn: '<circle cx="8" cy="12" r="4"/><circle cx="16" cy="12" r="4"/>',
  trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>', scan: '<path d="M20 12a8 8 0 1 1-2.3-5.7"/><path d="M20 4v4h-4"/>',
  missing: '<path d="M6 3h8l4 4v14H6z"/><path d="M14 3v4h4"/><path d="M10 12l4 4M14 12l-4 4"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>',
};
const css = `${R.css}
.art{position:absolute;left:52px;right:52px;top:120px;height:820px;border-radius:28px;overflow:hidden;
  background:radial-gradient(ellipse at 72% 40%,#7a8fa8 0,#3d5068 30%,#1d2633 60%,#10151c 100%);
  box-shadow:inset 0 0 0 1px #fff}
.art::before{content:'';position:absolute;inset:0;background:linear-gradient(90deg,rgba(8,10,14,.42) 0,rgba(8,10,14,.2) 35%,
  rgba(8,10,14,0) 58%)}
.art .sea{position:absolute;left:0;right:0;bottom:0;height:300px;background:linear-gradient(180deg,#2b3a4c,#0e131a)}
.art .hill{position:absolute;right:120px;bottom:250px;width:700px;height:200px;border-radius:50% 50% 0 0;background:#1a222d}
.hb{position:absolute;left:110px;top:430px;text-shadow:0 2px 12px rgba(0,0,0,.6)}
.hb .t{font-size:72px;font-weight:700}
.hb .m{font-size:28px;color:#c9d3e6;margin-top:10px}
.hb .d{font-size:28px;width:820px;line-height:40px;margin-top:16px}
.hbtn{position:absolute;left:110px;top:790px;display:flex;gap:14px}
.hbtn span{height:52px;padding:0 24px;border-radius:20px;display:flex;align-items:center;gap:10px;font-size:28px;
  background:rgba(255,255,255,.14)}
.hbtn span.f{background:#f4f6fb;color:#0b0d12}
.dtabs{position:absolute;left:52px;top:975px;display:flex;gap:56px;font-size:30px;color:#c9d3e6}
.dtabs b{color:#fff;font-weight:500}
.pane{position:absolute;background:rgba(22,24,28,.99);border-radius:28px;padding:14px;
  box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 24px 64px 16px rgba(0,0,0,.9)}
.pane .hd{font-size:24px;color:#c9d3e6;padding:12px 22px 14px;display:flex;align-items:center;gap:16px}
.pane .hd::before,.pane .hd::after{content:'';flex:1;height:1px;background:rgba(255,255,255,.2)}
.v{display:flex;align-items:center;gap:20px;padding:16px 22px;border-radius:20px;position:relative}
.v.f{background:#f4f6fb;color:#0b0d12}
.v .ic{width:40px;display:flex;justify-content:center;flex:none}
.v .tx{flex:1;min-width:0}
.v .a{font-size:30px;font-weight:500;white-space:nowrap}
.v .b{font-size:24px;color:#c9d3e6;margin-top:6px;white-space:nowrap}
.v.f .b{color:#3b4250}
.v .tag{font-size:22px;font-weight:500;padding:4px 14px;border-radius:14px;box-shadow:inset 0 0 0 1.5px currentColor;flex:none}
.v + .v::before{content:'';position:absolute;left:22px;right:22px;top:0;height:1px;background:rgba(255,255,255,.12)}
.v.f::before,.v.f + .v::before{display:none}
.swr{display:flex;align-items:center;gap:20px;padding:20px 22px;font-size:28px}
.swr .sw2{width:66px;height:36px;border-radius:18px;background:#3a3e46;position:relative;margin-left:auto}
.swr .sw2::after{content:'';position:absolute;left:5px;top:5px;width:26px;height:26px;border-radius:50%;background:#9aa3b2}
.dim{position:absolute;inset:0;background:rgba(0,0,0,.45)}
.prep{position:absolute;inset:0;background:radial-gradient(ellipse at 65% 40%,#2e3c4e,#0b0e13 70%)}
.ptitle{position:absolute;left:96px;top:80px;text-shadow:0 2px 12px rgba(0,0,0,.7)}
.ptitle .t{font-size:48px;font-weight:700}
.ptitle .m{font-size:26px;color:#c9d3e6;margin-top:8px}
.spin{position:absolute;left:50%;top:50%;width:84px;height:84px;margin:-42px;border-radius:50%;
  border:6px solid rgba(255,255,255,.18);border-top-color:#fff}
.spl{position:absolute;left:0;right:0;top:600px;text-align:center;font-size:28px;color:#c9d3e6}
.rows{position:absolute;left:52px;right:52px;top:262px}
.hd2{display:flex;align-items:center;gap:16px;font-size:30px;font-weight:500;margin:0 0 26px 4px}
.row{height:100px;border-radius:20px;display:flex;align-items:center;padding:0 22px;position:relative}
.row + .row::before{content:'';position:absolute;left:22px;right:22px;top:0;height:1px;background:rgba(255,255,255,.12)}
.row.f::before,.row.f + .row::before{display:none}
.row.f{background:#f4f6fb;color:#0b0d12}
.row .ic{width:60px;display:flex}
.row .tx{width:720px}
.row .a{font-size:32px;font-weight:500;white-space:nowrap}
.row .b{font-size:24px;color:#c9d3e6;margin-top:6px;white-space:nowrap}
.row.f .b{color:#3b4250}
.row .pill{width:290px;height:50px;border-radius:25px;box-shadow:inset 0 0 0 2px currentColor;display:flex;
  align-items:center;justify-content:center;font-size:26px}
.row .pill.ex{opacity:.6}
.row .btns{margin-left:auto;display:flex;gap:10px}
.row .btns span{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:8px;font-size:26px;
  background:#e2e6ee}
.row .btns span.k{background:#0b0d12;color:#fff}
.row .chev{margin-left:auto;opacity:.8}
.note{font-size:25px;color:#c9d3e6;margin:30px 0 0 26px;line-height:36px}
`;

const hero = (focusBtn) => `${R.topbar('')}<div class="art"><div class="sea"></div><div class="hill"></div></div>
  <div class="hb"><div class="t">The Long Harbour</div><div class="m">2019 · Drama · 2 h 4 min · 12</div>
  <div class="d">A lighthouse keeper's daughter comes home to a town that has decided to forget the night the ferry went
  down.</div></div><div class="hbtn"><span class="${focusBtn ? 'f' : ''}">${svg(IC.play, 26)}Resume · 41 min left</span>
  <span>${svg(IC.trailer, 26)}Trailer</span><span>${svg(IC.more, 26)}</span></div>
  <div class="dtabs"><b>Details</b><span>More Like This</span></div>`;

function j1() {
  const v = (f, ic, a, b, tag) => `<div class="v${f ? ' f' : ''}"><span class="ic">${svg(ic, 30)}</span><span class="tx">
    <div class="a">${a}</div><div class="b">${b}</div></span>${tag ? `<span class="tag">${tag}</span>` : ''}</div>`;
  return hero(false) + `<div class="pane" style="right:52px;top:470px;width:900px">
    <div class="hd">Play Which Copy</div>
    ${v(true, IC.film, '4K · HDR10 · Dolby Atmos', 'Seedbox · /media/Films · 18.4 GB', 'Last played')}
    ${v(false, IC.film, '1080p · SDR · 5.1', 'This device · Movies · 6.1 GB')}
    <div class="swr">${svg(IC.tick, 28)}Always play the one I choose<span class="sw2"></span></div></div>`;
}

function j2() {
  return `<div class="prep"></div><div class="ptitle"><div class="t">The Long Harbour</div><div class="m">2019 · Resuming at
    1 h 23 min</div></div><div class="spin"></div><div class="spl">Preparing playback</div>
    <div class="notice">${svg(IC.missing, 34)}<div class="tx">Playing the copy on Seedbox<div class="l2">The copy on This
    device wasn't found. Your place and history carry on.</div></div><div class="nb f">Understood</div>
    <div class="nb">Show</div><div class="time"><i></i></div></div>`;
}

function j3() {
  return `${R.topbar('Files')}<div class="ftabs"><div class="ftab">${svg(R.I.device, 30)}This Device</div>
    <div class="ftab">${svg(R.I.conn, 30)}Connections</div><div class="ftab dull">${svg(R.I.care, 30)}Library Care
    <span class="cnt">2</span></div><div class="ftab">${svg(R.I.lib, 30)}Your Library</div><div class="sp"></div>
    <div class="ftab">Scan library ${svg(R.I.scan, 28)}</div></div><div class="fline"></div>
    <div class="crumb">Library Care › <b>Missing files</b></div>
    <div class="rows" style="top:290px"><div class="row f"><span class="ic">${svg(IC.missing, 34)}</span><span class="tx">
    <div class="a">The Long Harbour</div><div class="b">Was on This device · Movies · 1080p · 6.1 GB</div></span>
    <span class="pill">Plays from Seedbox</span><span class="btns"><span class="k">${svg(IC.scan, 22)}Look again</span>
    <span>${svg(IC.trash, 22)}Forget this copy</span></span></div>
    <div class="row"><span class="ic">${svg(IC.missing, 34)}</span><span class="tx"><div class="a">Sea Fever · S1 E3</div>
    <div class="b">Was on USB drive "Archive" · not plugged in</div></span><span class="pill">No other copy</span></div>
    <div class="note">Forget this copy keeps the title, its history and any other copy; nothing is deleted from a drive.</div>
    </div>`;
}

function folderPage(state) {
  const rows = [
    ['/media', '179 videos · looked in at 10:32', state === 'sub' ? null : 'Included', false],
    ['/media2', state === 'excluded' ? 'Excluded · not looked in' : 'Empty · nothing to play',
      state === 'excluded' ? 'Excluded' : 'Included', state !== 'excluded'],
  ];
  const sub = [['Films', '91 videos', 'Included', false], ['TV', '83 videos', 'Included', true],
    ['Samples', '5 videos · skipped', 'Excluded', false], ['Downloads', 'Empty', 'Included', false]];
  const list = state === 'sub' ? sub : rows;
  const body = list.map(([a, b, p, f]) => `<div class="row${f ? ' f' : ''}"><span class="ic">${svg(IC.folder, 34)}</span>
    <span class="tx"><div class="a">${a}</div><div class="b">${b}</div></span><span class="pill${p === 'Excluded' ? ' ex' : ''}">
    ${p}</span>${f ? `<span class="btns"><span class="k">${svg(IC.open, 22)}Open</span><span>${svg(p === 'Excluded' ? IC.inc
    : IC.ex, 22)}${p === 'Excluded' ? 'Include' : 'Exclude'}</span></span>` : `<span class="chev">${svg(R.I.chev, 28)}</span>`}
    </div>`).join('');
  const crumb = state === 'sub' ? 'Connections › Seedbox › <b>/media</b>' : 'Connections › <b>Seedbox</b>';
  const head = state === 'sub' ? 'Folders In /media' : 'Top Folders';
  const add = state === 'sub' ? '' : `<div class="row"><span class="ic">${svg(IC.plus, 34)}</span><span class="tx">
    <div class="a">Add a folder</div><div class="b">Another folder on this connection</div></span></div>`;
  const note = state === 'sub' ? 'Excluded folders aren\'t looked in; their videos leave the library, history kept.'
    : 'Each top folder is looked in on its own. Exclude keeps a folder out without removing it from the connection.';
  const notice = state === 'excluded' ? `<div class="notice">${svg(IC.folder, 34)}<div class="tx">/media2 excluded
    <div class="l2">It was empty, so nothing leaves your library.</div></div><div class="nb f">Understood</div>
    <div class="nb">Undo</div><div class="time"><i></i></div></div>` : '';
  return `${R.topbar('Files')}${R.filesTabs().replace(">5<", ">2<")}<div class="crumb">${crumb}</div><div class="rows">
    <div class="hd2">${svg(IC.folder, 30)}${head}</div>${body}${add}<div class="note">${note}</div></div>${notice}`;
}

const FRAMES = [['01-play-which-copy', j1], ['02-other-copy-plays', j2], ['03-missing-files', j3],
  ['04-connection-top-folders', () => folderPage('two')], ['05-folder-excluded-undo', () => folderPage('excluded')],
  ['06-open-a-top-folder', () => folderPage('sub')]];

(async () => {
  const OUT = path.join(__dirname, 'tv');
  fs.mkdirSync(OUT, { recursive: true });
  const browser = await chromium.launch();
  const pg = await browser.newPage({ viewport: { width: 1920, height: 1080 }, deviceScaleFactor: 1 });
  for (const [name, fn] of FRAMES) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${css}</style></head><body>
      <div class="screen sp">${fn()}<div class="border"></div></div>${R.speckle()}</body></html>`;
    await pg.setContent(html);
    await pg.evaluate(() => document.fonts.ready);
    await pg.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await browser.close();
})();
