// Network statistics v1 (22 Dec 2026, owner asked): how each connection did over the last 7 days, as a new section
// on Files › Your Library (read-only, like the rest of that page). Numbers come from 0.160.4's diagnostics
// (network per connection). Made-up names and figures.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png)
const C = require('../redraw-0159/common.js');
const { sv } = C;
const TABS = [['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care', 3],
  ['down', 'Transfers'], ['books', 'Your Library']];
const scan = `Scan library${sv('refresh', 26)}`;

let y = 242;
let h = C.top({ open: 'Files', third: 'Documentaries' });
h += C.tabRow(TABS, 'Your Library', scan);
const sec = (ic, t) => {
  const s = C.head(52, y, ic, t);
  y += 38 + 26;
  return s;
};
const note = (t) => {
  const s = `<div class="a note" style="left:52px;top:${y - 8}px;font-size:26px">${t}</div>`;
  y += 48;
  return s;
};
// One read-only row: icon, name, second line; up to two stacked values on the right (value over its label).
const stat = (ic, t, s, vals, last = false, red = false) => {
  const col = (v) => `<div style="width:240px;text-align:right"><div style="font-size:32px;font-weight:500">` +
    `${v[0]}</div><div style="font-size:23px;color:${v[2] ? '#ff9a8a' : '#C9D3E6'};margin-top:2px">${v[1]}</div></div>`;
  const r = `<div class="a" style="left:52px;top:${y}px;width:1816px;height:112px;display:flex;align-items:center;` +
    `padding:0 28px;gap:28px">${sv(ic, 32)}<div style="flex:1;min-width:0"><div style="font-size:34px">${t}</div>` +
    `<div style="font-size:26px;margin-top:4px;color:${red ? '#ff9a8a' : '#C9D3E6'}">${s}</div></div>` +
    `${vals.map(col).join('')}</div>` + (last ? '' : `<div class="a" style="left:80px;top:${y + 112}px;width:1760px;` +
    'height:1px;background:rgba(255,255,255,.08)"></div>');
  y += 112;
  if (last) {
    y += 64;
  }
  return r;
};

h += sec('books', 'Total Library') +
  stat('books', 'All library pages', '520 titles · 1,808 videos', [['3.4 TB', 'in all']]) +
  stat('check', 'Watched', '318 of 520 titles', [['61%', 'watched']]) +
  stat('clock', 'Time to watch everything', 'Every unwatched title and episode', [['2,140 h', 'to watch']]) +
  stat('image', 'Picture', '4K 640 · 1080p 1,020 · 720p 96 · SD 52 · HDR 412', [['1,808', 'videos']]) +
  stat('cal', 'Added this month', 'Since 1 Dec 2026', [['23', 'titles']], true);
h += sec('layers', 'By Library Page') +
  stat('film', 'Movies', '214 titles', [['1.4 TB', '214 titles']]) +
  stat('tv', 'TV Shows', '210 titles · 1,412 episodes', [['1.6 TB', '1,412 videos']]) +
  stat('globe' in C.P ? 'globe' : 'compass', 'Documentaries', '96 titles', [['0.4 TB', '182 videos']], true);
h += sec('server', 'By Source') + note('The videos in your library on each source, not the space left on it.') +
  stat('monitor', 'Internal storage', 'This device', [['0.1 TB', '92 videos']]) +
  stat('usb', 'Backup #1', 'USB drive', [['0.9 TB', '412 videos']]) +
  stat('usb', 'Backup #2', 'USB drive', [['1.2 TB', '268 videos']]) +
  stat('nas', 'Living-room NAS', 'SMB · 3 folders', [['0.8 TB', '610 videos']]) +
  stat('cloud', 'Put.io', 'WebDAV', [['0.3 TB', '302 videos']]) +
  stat('server', 'Seedbox', 'SFTP · 2 folders', [['0.1 TB', '124 videos']]) +
  stat('layers', 'By connection type', 'USB 2.1 TB · SMB 0.8 TB · WebDAV 0.3 TB · SFTP 0.1 TB · this device 0.1 TB', [],
    true);
// New: how each connection did.
h += sec('gauge', 'How Your Connections Did') +
  note('The last 7 days, measured while playing and scanning. A 4K film needs about 10 MB/s.') +
  stat('nas', 'Living-room NAS', 'SMB · Fine for 4K · 6 plays · 3 scans',
    [['92 MB/s', 'average speed'], ['No drops', 'reliability']]) +
  stat('cloud', 'Put.io', 'WebDAV · Too slow for 4K at times: 4 pauses to fill up · 3 plays',
    [['9 MB/s', 'average speed'], ['Dropped 3×', 'reliability', true]], false, true) +
  stat('server', 'Seedbox', 'SFTP · Fine for 4K · 11 plays · 4 scans',
    [['38 MB/s', 'average speed'], ['Dropped 1×', 'reliability']]) +
  stat('usb', 'USB drives', 'Backup #1 · Backup #2 · Fine for everything · 14 plays',
    [['120 MB/s', 'average speed'], ['No errors', 'reliability']]) +
  stat('layers', 'By connection type', 'SMB 92 MB/s · SFTP 38 MB/s · WebDAV 9 MB/s · USB 120 MB/s', [], true);
h += sec('film', 'Biggest Movies') +
  stat('film', 'The Long Meridian', '2019 · 4K HDR · 2 h 51 min', [['84.2 GB', 'size']]) +
  stat('film', 'Glass Harbour', '2023 · 4K HDR · 2 h 38 min', [['71.6 GB', 'size']]) +
  stat('film', 'North of Nowhere', '2021 · 4K · 2 h 24 min', [['63.9 GB', 'size']], true);
h += sec('tv', 'Most Space Per Episode') +
  stat('tv', 'Frozen Frontier', '6 episodes · 14.4 GB', [['2.4 GB', 'per episode']]) +
  stat('tv', 'Tidelands', '16 episodes · 35.2 GB', [['2.2 GB', 'per episode']]) +
  stat('tv', 'Deep Blue Planet', '6 episodes · 12.6 GB', [['2.1 GB', 'per episode']], true);

C.render(`${__dirname}/tv`, [{ name: '01-your-library-connections', h: y + 16, html: h }])
  .then(() => console.log('network stats done'));
