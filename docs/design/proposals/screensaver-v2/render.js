// Supernova screensaver v2 (22 Dec 2026): the approved design (settings/16–17, REVISIT_LATER › Supernova
// screensaver) redrawn on RULES.md as of 22 Dec 2026. Settings has no Appearance tab any more, so its rows move to
// Settings › System as a Screensaver group.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png)
const C = require('../redraw-0159/common.js');
const { sv, prow } = C;
const TABS = [['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
  ['gear', 'System'], ['info', 'About']];
const frames = [];

function system(focus) {
  let h = C.top({ open: 'Settings', third: 'Documentaries' });
  h += C.tabRow(TABS, 'System');
  let y = 242;
  const sec = (ic, t) => {
    const s = C.head(52, y, ic, t);
    y += 38 + 26;
    return s;
  };
  const row = (r) => {
    const s = prow({ ...r, y, tw: 900 });
    y += r.s ? 128 : 96;
    return s;
  };
  h += sec('gear', 'General') + row({ ic: 'tvicon', t: 'Interface language', s: 'Menus and buttons',
    v: 'Same as the TV', chev: true });
  y += 64;
  h += sec('image', 'Screensaver') +
    row({ ic: 'image', t: 'Supernova screensaver', s: 'Your library\'s pictures when the TV is idle; choose it in ' +
      'Android\'s settings', act: 'Open Android settings', chev: true, f: focus === 'open', line: focus !== 'open' }) +
    row({ ic: 'film', t: 'Shows', s: 'Pictures from these titles', step: 'Both', f: focus === 'shows',
      line: focus !== 'shows' && focus !== 'open' }) +
    row({ ic: 'timer', t: 'Change picture every', s: 'With a slow drift and a cross-fade', step: '20 s', line: true }) +
    row({ ic: 'clock', t: 'Show the title and clock', s: 'Small, in the bottom corners', sw: 'on' });
  y += 64;
  h += sec('archive', 'Backup') +
    row({ ic: 'layers', t: 'What to back up', s: 'Settings, rows, history, matches and connections', step: 'Everything',
      line: true }) +
    row({ ic: 'folder', t: 'Backups folder', s: 'Opens the folder picker', v: 'Download › Supernova › Backups', chev: true,
      line: true }) +
    row({ ic: 'archive', t: 'Back up now', s: 'Last: today · 21:10', act: 'Back up', line: true }) +
    row({ ic: 'restart', t: 'Restore', s: 'From a backup in the folder above', v: '3 backups', chev: true });
  y += 64;
  h += sec('heartp', 'Diagnostics') +
    row({ ic: 'list', t: 'Diagnostic logging', s: 'Keeps a record for reports', sw: 'on', line: true }) +
    row({ ic: 'cal', t: 'Keep diagnostics for', s: 'Older records are cleared', step: '2 weeks', line: true }) +
    row({ ic: 'down', t: 'Save a diagnostic report', s: 'To Download › Supernova › Diagnostics; never includes ' +
      'passwords', act: 'Save', line: true }) +
    row({ ic: 'bin', t: 'Clear diagnostics', s: 'Asks first', act: 'Clear', line: true }) +
    row({ ic: 'link', t: 'Test streaming links', s: 'Opens a long-running title on each service', chev: true });
  return { h, H: y + 80 };
}
{
  const s = system('open');
  frames.push({ name: '01-settings-system-screensaver', h: s.H, html: s.h });
}

// 02 the screensaver: one backdrop at a time, slow drift and cross-fade; title and clock small in the corners.
frames.push({ name: '02-screensaver', html: '<div class="a" style="inset:0;z-index:5;background:' +
  'radial-gradient(ellipse at 62% 38%,#9c8460,#4a3a28 42%,#1a130c 80%)"></div>' +
  '<div class="a" style="inset:0;z-index:6;background:linear-gradient(0deg,rgba(0,0,0,.72),transparent 34%)"></div>' +
  '<div class="a" style="left:64px;bottom:118px;z-index:7;font-size:52px;font-weight:700;letter-spacing:3px;' +
  'color:#F2EDE2;text-transform:uppercase">Slow Harbour</div>' +
  '<div class="a" style="left:64px;bottom:72px;z-index:7;font-size:26px;color:#C9D3E6">TV show · 2022</div>' +
  '<div class="a" style="right:64px;bottom:72px;z-index:7;font-size:56px;font-weight:400">21:47</div>' });

C.render(`${__dirname}/tv`, frames).then(() => console.log('screensaver done'));
