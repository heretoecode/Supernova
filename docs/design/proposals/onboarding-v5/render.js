// Onboarding v5 (21 Dec 2026): onboarding-v4 (approved 30 Nov) redrawn on RULES.md as of 21 Dec 2026.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png, one picture per frame)
const C = require('../redraw-0159/common.js');
const { sv } = C;
const X = 460;
const W = 1000;

const step = (n, h, intro) => `<div class="a soft" style="left:${X}px;top:200px;font-size:24px">${n}</div>` +
  `<div class="a" style="left:${X}px;top:236px;font-size:48px;font-weight:500">${h}</div>` +
  `<div class="a soft" style="left:${X}px;top:306px;width:${W}px;font-size:27px;line-height:38px">${intro}</div>`;

// Flat-page rows (RULES §1: about 128 px, names 36, second lines 27), lines only between selectable rows.
function rows(y, list) {
  let h = '';
  list.forEach((r, i) => {
    const f = r.f;
    const ink = f ? '#0B0D12' : '#fff';
    const soft = f ? '#3b4250' : '#C9D3E6';
    h += `<div class="a" style="left:${X}px;top:${y + i * 128}px;width:${W}px;height:128px;border-radius:20px;` +
      `display:flex;align-items:center;gap:28px;padding:0 30px;color:${ink};${f ? 'background:#F4F6FB;' : ''}">` +
      `${sv(r.ic, 34)}<div style="flex:1"><div style="font-size:36px">${r.t}</div>` +
      `<div style="font-size:27px;color:${soft};margin-top:4px">${r.s}</div></div>` +
      `${r.v ? `<div style="display:flex;align-items:center;gap:14px;font-size:30px;font-weight:500">${r.v}</div>` : ''}` +
      `${r.end === 'tick' ? sv('check', 32, 2.2) : r.end === 'none' ? '' : sv('chev', 30, 2)}</div>`;
    if (i < list.length - 1 && !f && !list[i + 1].f) {
      h += `<div class="a" style="left:${X + 30}px;top:${y + (i + 1) * 128}px;width:${W - 60}px;height:1px;` +
        'background:rgba(255,255,255,.1)"></div>';
    }
  });
  return h;
}
const btns = (y, list) => `<div class="a" style="left:${X}px;top:${y}px;display:flex;gap:16px">` +
  list.map((b) => `<span class="btn${b.f ? ' f' : ''}">${b.ic ? sv(b.ic, 28) : ''}${b.t}</span>`).join('') + '</div>';
const page = (inner, focusBar = null) => C.top({ open: 'Home', focus: focusBar }) + inner;

const frames = [];
frames.push({ name: '01-welcome', html: page(
  `<div class="a" style="left:0;right:0;top:170px;display:flex;justify-content:center">${C.mark(132)}</div>` +
  '<div class="a" style="left:0;right:0;top:336px;text-align:center;font-size:52px;font-weight:500">Welcome to Supernova</div>' +
  '<div class="a soft" style="left:0;right:0;top:412px;text-align:center;font-size:29px">Your films and TV shows from ' +
  'anywhere, in one place.</div>' +
  rows(500, [{ ic: 'sparkle', t: 'Start fresh', s: 'Choose your videos and languages', f: true },
    { ic: 'restart', t: 'Restore from a backup', s: 'Bring back your settings, rows, history and connections' }]) +
  '<div class="a soft" style="left:0;right:0;top:790px;text-align:center;font-size:26px">Or look around first: every ' +
  'page is up in the top bar.</div>') });

const howTo = (y, list) => list.map((t, i) => `<div class="a" style="left:${X}px;top:${y + i * 64}px;width:${W}px;` +
  `display:flex;align-items:center;gap:22px;font-size:30px"><span style="width:46px;height:46px;border-radius:23px;` +
  `box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.75);display:flex;align-items:center;justify-content:center;` +
  `font-size:24px;font-weight:500;flex:none">${i + 1}</span><span>${t}</span></div>`).join('');
frames.push({ name: '02-access', html: page(step('Step 1 of 3', 'Access to your files',
  'Supernova asks once, so it can play, copy and delete your videos and read your backups without Android asking each ' +
  'time.') +
  howTo(400, ['Press <b style="font-weight:500">Allow access</b>: Android opens its own page for Supernova.',
    'Turn on its one switch, <b style="font-weight:500">Allow access to manage all files</b>.',
    'Press <b style="font-weight:500">Back</b>: you come straight back here for step 2.']) +
  btns(620, [{ ic: 'shield', t: 'Allow access', f: true }, { ic: 'skip', t: 'Not now' }]) +
  `<div class="a soft" style="left:${X}px;top:716px;width:${W}px;font-size:26px">Not now is fine: a folder on this ` +
  'device will ask again when you open it.</div>') });

frames.push({ name: '03-add-videos', html: page(step('Step 2 of 3', 'Add your videos',
  'Pick where your films and TV shows are. Nothing is scanned until you finish.') +
  rows(380, [{ ic: 'monitor', t: 'Folders on this device', s: 'Choose folders', f: true },
    { ic: 'usb', t: 'Media Drive', s: 'USB drive · 1.8 TB' },
    { ic: 'server', t: 'Seedbox', s: 'Added in Files · SFTP · Movies, TV Shows', end: 'tick' },
    { ic: 'plus', t: 'Add a server', s: 'Computer or NAS, WebDAV, SFTP or FTP' }]) +
  btns(918, [{ ic: 'check', t: 'Continue' }])) });

frames.push({ name: '04-languages', html: page(step('Step 3 of 3', 'Languages', 'Change these any time in Settings.') +
  rows(380, [{ ic: 'vol', t: 'Audio language', s: 'Set in Settings', v: `${C.flag('uk', 44)}English`, end: 'tick' },
    { ic: 'sub', t: 'Subtitles', s: 'On, in this language', v: `${C.flag('uk', 44)}English`, f: true },
    { ic: 'pin', t: 'Where to watch', s: 'From this device', v: `${C.flag('ca', 44)}Canada` }]) +
  btns(790, [{ ic: 'refresh', t: 'Finish and start scanning' }])) });

frames.push({ name: '05-finding', html: page(
  `<div class="a" style="left:0;right:0;top:300px;display:flex;justify-content:center">${C.mark(110)}</div>` +
  '<div class="a" style="left:0;right:0;top:446px;text-align:center;font-size:44px;font-weight:500">Finding your videos</div>' +
  '<div class="a soft" style="left:0;right:0;top:514px;text-align:center;font-size:28px">They\'ll appear here as ' +
  'they\'re ready. Feel free to look around.</div>', 'Home') });

frames.push({ name: '06-choose-backup', html: page(step('Step 2 of 3', 'Choose a backup',
  'Found in <b style="color:#fff;font-weight:500">Download › Supernova › Backups</b> on this device.') +
  rows(380, [{ ic: 'archive', t: 'Today · 21:10', s: 'Everything · 4.2 MB · from Supernova 0.159.3', f: true },
    { ic: 'archive', t: '14 Dec · 21:10', s: 'Everything · 4.1 MB' },
    { ic: 'archive', t: '7 Dec · 09:44', s: 'Settings only · 96 KB' }]) +
  `<div class="a soft" style="left:${X}px;top:790px;width:${W}px;display:flex;gap:18px;font-size:25px;line-height:36px">` +
  `<span style="flex:none;margin-top:4px">${sv('info', 28)}</span><span>Backup from another device? Copy its file into ` +
  'Download › Supernova › Backups (from a computer, a phone app or a USB drive) and it appears here.</span></div>' +
  btns(890, [{ ic: 'folder', t: 'Use another folder' }, { ic: 'usb', t: 'Look on a USB drive' }])) });

frames.push({ name: '06b-no-backups', html: page(step('Step 2 of 3', 'No backups found yet',
  'Supernova looks in <b style="color:#fff;font-weight:500">Download › Supernova › Backups</b> on this device.') +
  `<div class="a soft" style="left:${X}px;top:380px;width:${W}px;display:flex;gap:18px;font-size:25px;line-height:36px">` +
  `<span style="flex:none;margin-top:4px">${sv('info', 28)}</span><span>Copy a Supernova backup there from a computer, a ` +
  'phone app or a USB drive. It shows up here by itself: no need to restart.</span></div>' +
  btns(490, [{ ic: 'refresh', t: 'Look again', f: true }, { ic: 'folder', t: 'Use another folder' },
    { ic: 'usb', t: 'Look on a USB drive' }]) +
  `<div class="a soft" style="left:${X}px;top:590px;font-size:25px">Or press Back to start fresh.</div>`) });

const fact = (l, v, y, last) => `<div class="a" style="left:${X + 30}px;top:${y}px;width:${W - 60}px;height:64px;` +
  `display:flex;align-items:center;font-size:28px;${last ? '' : 'border-bottom:1px solid rgba(255,255,255,.1);'}">` +
  `<span class="soft">${l}</span><span style="margin-left:auto;font-weight:500">${v}</span></div>`;
frames.push({ name: '07-in-this-backup', html: page(step('Step 2 of 3', 'Today · 21:10',
  'Everything · 4.2 MB · from Supernova 0.159.3') +
  fact('Settings', 'All tabs', 380) + fact('Home rows and library pages', '9 rows · 4 pages', 444) +
  fact('Viewing history', '1,206 titles', 508) + fact('Fixed matches and hidden titles', '38 · 46', 572) +
  fact('Connections', '2, sign-in needed after', 636, true) +
  btns(740, [{ ic: 'restart', t: 'Restore this backup', f: true }, { ic: 'archive', t: 'Choose another' }])) });

frames.push({ name: '08-restoring', html: page(step('Step 3 of 3', 'Restoring',
  'Settings, rows and pages are back. Now your viewing history.') +
  `<div class="a" style="left:${X}px;top:390px;width:${W}px;height:8px;border-radius:4px;background:rgba(255,255,255,.18)">` +
  '<div style="width:62%;height:8px;border-radius:4px;background:#fff"></div></div>' +
  `<div class="a soft" style="left:${X}px;top:414px;font-size:26px;font-variant-numeric:tabular-nums">62%</div>`, 'Home') });

frames.push({ name: '09-restored', html: page(step('Step 3 of 3', 'Restored',
  'Your settings, rows, history and matches are back. Backups never keep usernames or passwords, so sign in to these ' +
  'again.') +
  rows(420, [{ ic: 'server', t: 'Seedbox', s: 'SFTP · sign-in needed', f: true },
    { ic: 'nas', t: 'Living-room NAS', s: 'SMB · sign-in needed' }]) +
  btns(700, [{ ic: 'refresh', t: 'Restart now' }, { ic: 'skip', t: 'Sign in later, in Files' }])) });

frames.push({ name: '10-add-videos-no-access', html: page(step('Step 2 of 3', 'Add your videos',
  'Pick where your films and TV shows are. Nothing is scanned until you finish.') +
  rows(380, [{ ic: 'monitor', t: 'Folders on this device', s: 'Needs access to your files first', f: true },
    { ic: 'usb', t: 'Media Drive', s: 'Needs access to your files first' },
    { ic: 'plus', t: 'Add a server', s: 'Computer or NAS, WebDAV, SFTP or FTP' }]) +
  btns(790, [{ ic: 'check', t: 'Continue' }])) });

C.render(`${__dirname}/tv`, frames).then(() => console.log('onboarding done'));
