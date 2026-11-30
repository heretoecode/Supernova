// Onboarding v4 (27–30 Nov 2026): the approved v3 flow (onboarding/03) redrawn on today's rules, with the Restore path
// built round the backups folder (owner, 30 Nov). FONT_DIR=<@fontsource/roboto files> node render.js
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const F = require('../files-v2/render.js');

const { svg, speckle, ring } = F;
const I = Object.assign({}, F.I, {
  spark: '<path d="M12 3v4M12 17v4M3 12h4M17 12h4M5.6 5.6l2.8 2.8M15.6 15.6l2.8 2.8M5.6 18.4l2.8-2.8M15.6 8.4l2.8-2.8"/>',
  restore: '<path d="M4 12a8 8 0 1 0 2.3-5.7"/><path d="M4 4v4h4M12 8v4l3 2"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/>',
  backup: '<path d="M4 7h16v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z"/><path d="M3 4h18v3H3zM10 11h4"/>',
  audio: '<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16 8.5a5 5 0 0 1 0 7"/>',
  subs: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 14h4M13 14h4M7 10h10"/>',
  flag: '<path d="M5 21V4M5 4h12l-2 4 2 4H5"/>',
  person: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  restart: '<path d="M20 12a8 8 0 1 1-2.3-5.7"/><path d="M20 4v4h-4"/>',
});

const css = `
.col{position:absolute;left:460px;width:1000px}
.stp{font-size:24px;color:#c9d3e6}
.h1{font-size:44px;font-weight:500;margin-top:10px}
.lead{font-size:27px;color:#c9d3e6;line-height:40px;margin-top:12px}
.rows{margin-top:34px}
.r .tk2{flex:none;display:flex;align-items:center;gap:10px;font-size:26px;font-weight:500;white-space:nowrap}
.btnrow{display:flex;gap:12px;margin-top:34px}
.btnrow span{height:52px;padding:0 24px;border-radius:20px;display:flex;align-items:center;gap:10px;font-size:25px;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)}
.btnrow span.f{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.note{font-size:24px;color:#c9d3e6;line-height:36px;margin-top:26px;display:flex;gap:14px;align-items:flex-start}
.note svg{flex:none;margin-top:4px}
.mark{width:120px;height:120px;border-radius:30px;margin:0 auto;background:radial-gradient(circle at 50% 50%,#fff 0 7%,
 rgba(255,255,255,0) 8%),conic-gradient(from 0deg,#fff 0 4%,transparent 4% 25%,#fff 25% 29%,transparent 29% 50%,#fff 50% 54%,
 transparent 54% 75%,#fff 75% 79%,transparent 79%);box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.4)}
.pbar{height:8px;border-radius:4px;background:rgba(255,255,255,.18);position:relative;margin-top:34px}
.pbar b{position:absolute;left:0;top:0;bottom:0;border-radius:4px;background:#fff}
.flag{width:40px;height:28px;border-radius:4px;overflow:hidden;display:flex;box-shadow:0 0 0 1px rgba(255,255,255,.25)}
.flag i{flex:1}
`;

function bar(focusHome) {
  return `<div class="bar"><span class="${focusHome ? 'f' : 'open'}"${focusHome ? ' style="background:#f4f6fb;color:#0b0d12"'
    : ''}>Home</span><span>Movies</span><span>TV Shows</span><span style="font-size:34px">+</span><span class="sp"></span>
    <span>Files</span><span>Search</span><span>Settings</span><span>18:40</span></div>`;
}

const GB = '<span class="flag"><svg width="40" height="28" viewBox="0 0 60 40"><rect width="60" height="40" fill="#1f3b8a"/>'
  + '<path d="M0 0l60 40M60 0L0 40" stroke="#fff" stroke-width="8"/><path d="M0 0l60 40M60 0L0 40" stroke="#c8102e" '
  + 'stroke-width="3"/><path d="M30 0v40M0 20h60" stroke="#fff" stroke-width="12"/><path d="M30 0v40M0 20h60" '
  + 'stroke="#c8102e" stroke-width="7"/></svg></span>';
const CA = '<span class="flag"><svg width="40" height="28" viewBox="0 0 60 40"><rect width="60" height="40" fill="#fff"/>'
  + '<rect width="15" height="40" fill="#d52b1e"/><rect x="45" width="15" height="40" fill="#d52b1e"/>'
  + '<path d="M30 9l3 7 5-2-2 8 3 1-9 6-9-6 3-1-2-8 5 2z" fill="#d52b1e"/></svg></span>';

// row: icon, name, line, right (html), focused, last, done (tick)
function row(ic, n, l, right, f, last) {
  return `<div class="r std${f ? ' on' : ''}${last ? ' last' : ''}"><span class="ic">${svg(ic, 34)}</span><span class="t"><b>${n}
    </b>${l ? `<small>${l}</small>` : ''}</span><span class="tk2">${right || svg(I.chev, 28)}</span><i class="ln"></i></div>`;
}
const tick = svg(I.tick, 28);

function frame(inner, cap, focusHome) {
  return bar(focusHome) + inner + `<div class="cap2">${cap}</div>`;
}

function f01() {
  return frame(`<div class="col" style="top:230px;text-align:center"><div class="mark"></div>
    <div class="h1" style="margin-top:34px">Welcome to Supernova</div><div class="lead">Your films and TV shows from this
    device, drives and servers, in one place.</div></div>
    <div class="col rows" style="top:560px">${row(I.spark, 'Start fresh', 'Choose your videos and languages', '', true)}
    ${row(I.restore, 'Restore from a backup', 'Bring back your settings, rows, history and connections', '', false, true)}
    <div style="text-align:center;font-size:24px;color:#c9d3e6;margin-top:30px">Or look around first: every page is up in the
    top bar.</div></div>`, '01 · Welcome, on Home under the top bar; Down from Home lands on Start fresh', false);
}

function f02() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 1 of 3</div><div class="h1">Access to your files
    </div><div class="lead">Supernova asks once, so it can play, copy and delete your videos and read your backups without
    Android asking each time. Android shows one screen of its own: switch Supernova on, then press Back.</div>
    <div class="btnrow"><span class="f">${svg(I.shield, 24)}Allow access</span><span>Not now</span></div></div>`,
  '02 · Access to your files (both paths; skipped if already allowed)');
}

function f03() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 2 of 3</div><div class="h1">Add your videos</div>
    <div class="lead">Pick where your films and TV shows are. Nothing is scanned until you finish.</div>
    <div class="rows">${row(I.device, 'Folders on this device', 'Choose folders', '', true)}
    ${row(I.usb, 'Media Drive', 'USB drive · 1.8 TB', '')}
    ${row(I.server, 'Seedbox', 'Added in Files · SFTP · Movies, TV', tick)}
    ${row(I.plus, 'Add a server', 'Computer or NAS, WebDAV, SFTP or FTP', '', false, true)}</div>
    <div class="btnrow"><span>${svg(I.ok, 24)}Continue</span></div></div>`,
  '03 · Add your videos (Start fresh); Add a server opens Files\' connection form; Back returns here');
}

function f04() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 3 of 3</div><div class="h1">Languages</div>
    <div class="lead">Change these any time in Settings.</div>
    <div class="rows">${row(I.audio, 'Audio language', 'Set in Settings', `${GB}English ${tick}`)}
    ${row(I.subs, 'Subtitles', 'On, in this language', `${GB}English ${svg(I.chev, 28)}`, true)}
    ${row(I.flag, 'Where to watch', 'From this device', `${CA}Canada ${svg(I.chev, 28)}`, false, true)}</div>
    <div class="btnrow"><span>${svg(I.scan, 24)}Finish and start scanning</span></div></div>`,
  '04 · Languages: each opens the shared choice list; a row set elsewhere shows where, with a tick');
}

function f05() {
  return frame(`<div class="col" style="top:320px;text-align:center"><div style="display:flex;justify-content:center">
    ${ring(84)}</div><div class="h1" style="margin-top:30px">Finding your videos</div><div class="lead">The first ones appear
    here in a moment, each once its details are in. Look around meanwhile.</div></div>`,
  '05 · Home after Finish: the loading ring; titles appear whole as they are ready (P40)');
}

const BK = [['Today 21:10', 'Everything · 4.2 MB · from Supernova 0.158.12'], ['24 Nov 21:10', 'Everything · 4.1 MB'],
  ['17 Nov 09:44', 'Settings only · 96 KB']];

function f06() {
  const list = BK.map(([n, l], k) => row(I.backup, n, l, '', k === 0, k === BK.length - 1)).join('');
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 2 of 3</div><div class="h1">Choose a backup</div>
    <div class="lead">Found in <b style="color:#fff;font-weight:500">Download › Supernova › Backups</b> on this device.</div>
    <div class="rows">${list}</div>
    <div class="note">${svg(I.info, 26)}<span>Backup from another device? Copy its file into Download › Supernova › Backups
    (from a computer, a phone app or a USB drive) and it appears here.</span></div>
    <div class="btnrow"><span>${svg(I.folder, 24)}Use another folder</span><span>${svg(I.usb, 24)}Look on a USB drive</span>
    </div></div>`, '06 · Restore: the backups folder is read straight away (after Access)');
}

function f06b() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 2 of 3</div><div class="h1">No backups found yet</div>
    <div class="lead">Supernova looks in <b style="color:#fff;font-weight:500">Download › Supernova › Backups</b> on this
    device.</div><div class="note" style="font-size:26px;line-height:40px">${svg(I.info, 26)}<span>Copy a Supernova backup
    there from a computer, a phone app or a USB drive. It shows up here by itself: no need to restart.</span></div>
    <div class="btnrow"><span class="f">${svg(I.restart, 24)}Look again</span><span>${svg(I.folder, 24)}Use another folder
    </span><span>${svg(I.usb, 24)}Look on a USB drive</span></div>
    <div style="font-size:24px;color:#c9d3e6;margin-top:40px">Or go back and Start fresh.</div></div>`,
  '06b · Restore with nothing in the folder: where to put a backup, and it appears by itself');
}

function f07() {
  const kv = [['Settings', 'All tabs'], ['Home rows and library pages', '9 rows · 4 pages'], ['Viewing history',
    '1,206 titles'], ['Fixed matches and hidden titles', '38 · 46'], ['Connections', '2, sign-in needed after']];
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 2 of 3</div><div class="h1">Today 21:10</div>
    <div class="lead">Everything · 4.2 MB · from Supernova 0.158.12</div><div style="margin-top:22px">${kv.map(([a, b]) =>
    `<div class="kv" style="display:flex;justify-content:space-between;font-size:27px;padding:16px 4px;border-bottom:1px solid
    rgba(255,255,255,.1)"><span style="color:#c9d3e6">${a}</span><b style="font-weight:500">${b}</b></div>`).join('')}</div>
    <div class="btnrow"><span class="f">${svg(I.restore, 24)}Restore this backup</span><span>Choose another</span></div></div>`,
  '07 · In this backup: what it holds; no warning on a fresh install (nothing to lose)');
}

function f08() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 3 of 3</div><div class="h1">Restoring</div>
    <div class="lead">Settings, rows and pages are back. Now your viewing history.</div>
    <div class="pbar"><b style="width:62%"></b></div><div style="font-size:24px;color:#c9d3e6;margin-top:12px;
    font-variant-numeric:tabular-nums">62 %</div></div>`, '08 · Restoring, in words and a bar');
}

function f09() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 3 of 3</div><div class="h1">Restored</div>
    <div class="lead">Your settings, rows, history and matches are back. Backups never keep usernames or passwords, so sign in
    to these again.</div><div class="rows">${row(I.server, 'Seedbox', 'SFTP · sign-in needed', '', true)}
    ${row(I.nas, 'Living-room NAS', 'SMB · sign-in needed', '', false, true)}</div>
    <div class="btnrow"><span>${svg(I.restart, 24)}Restart now</span><span>Sign in later, in Files</span></div></div>`,
  '09 · Restored: each connection opens its sign-in (the one keyboard); then Restart now');
}

function f10() {
  return frame(`<div class="col" style="top:210px"><div class="stp">Step 2 of 3</div><div class="h1">Add your videos</div>
    <div class="lead">Pick where your films and TV shows are. Nothing is scanned until you finish.</div>
    <div class="rows">${row(I.device, 'Folders on this device', 'Needs access to your files first', '', true)}
    ${row(I.usb, 'Media Drive', 'Needs access to your files first', '')}
    ${row(I.plus, 'Add a server', 'Computer or NAS, WebDAV, SFTP or FTP', '', false, true)}</div>
    <div class="btnrow"><span>${svg(I.ok, 24)}Continue</span></div></div>`,
  '10 · After "Not now": local rows say so; OK on one asks for access again');
}

const FRAMES = [['01-welcome', f01], ['02-access', f02], ['03-add-videos', f03], ['04-languages', f04],
  ['05-finding', f05], ['06-choose-backup', f06], ['06b-no-backups', f06b], ['07-in-this-backup', f07],
  ['08-restoring', f08], ['09-restored', f09], ['10-add-videos-no-access', f10]];

(async () => {
  const OUT = path.join(__dirname, 'tv');
  fs.mkdirSync(OUT, { recursive: true });
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 } });
  for (const [name, fn] of FRAMES) {
    const html = `<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}</style></head><body>
      <div class="screen" style="height:1080px">${fn()}<div class="border"></div></div>${speckle()}</body></html>`;
    await p.setContent(html);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await b.close();
})();
