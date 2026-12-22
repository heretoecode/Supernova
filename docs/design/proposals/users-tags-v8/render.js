// Users and tags v8 (21 Dec 2026): users-tags-v7 (approved 2 Dec) redrawn on RULES.md as of 21 Dec 2026, plus
// 03g (Guest's own panel, listed in the sheet but never drawn) and 18 (the onboarding "Who's watching?" step).
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png, one picture per frame)
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, sep, pop } = C;
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2f4f7a', '#0f1a2a'], ['#6e2f55', '#24101c']];
const frames = [];
const dim = '<div class="dimall" style="background:rgba(0,0,0,.45)"></div>';

function home(o = {}) {
  let h = C.top({ open: 'Home', third: 'Documentaries', user: o.user || 'person', userF: o.userF, focus: o.focus });
  h += C.hero({ logo: 'Snowed In', age: '12', facts: '2024 · 1 h 38 min · Comedy, Romance, Family',
    desc: 'Stuck in a mountain inn over Christmas, two rival bakers have one week to save the village fair, and each ' +
      'other\'s recipes.', buttons: [{ t: 'More', f: o.heroF }], dots: true, a: ['#4a6f86', '#0d1a24'] });
  h += C.head(52, 976, 'film', 'Recently Added');
  [0, 1, 2, 3, 4].forEach((i) => { h += C.card({ x: 52 + i * 440, y: 1040, t: '', s: '', a: A[i] }); });
  return h;
}
const panel = (inner, y = 112, w = 760) => pop(1868 - w, y, w, inner);
const PW = 760;

// 01 user switcher
frames.push({ name: '01-user-switcher', html: home() + pop(52, 100, 560,
  mr({ ic: 'person', t: 'Me', s: 'Default user on this device', tick: true, f: true }) +
  mr({ ic: 'flower', t: 'Alex', tickSlot: true }) + mr({ ic: 'two', t: 'Together', s: 'Alex and Me', tickSlot: true }) +
  mr({ ic: 'guest', t: 'Guest', s: 'Watches anything; changes nothing', tickSlot: true }) + sep() +
  mr({ ic: 'pencil', t: 'Edit users and tags', chev: true })) });

// 02 Edit users and tags
const usersPanel = (focusRow) => gh('Users') +
  mr({ ic: 'person', t: 'Me', s: 'Default user on this device', chev: true, f: focusRow === 'me' }) +
  mr({ ic: 'flower', t: 'Alex', s: '14 titles', chev: true, f: focusRow === 'alex' }) +
  mr({ ic: 'two', t: 'Together', s: 'Alex and Me · 62 titles', chev: true }) +
  mr({ ic: 'guest', t: 'Guest', s: 'Watches anything; changes nothing', chev: true, f: focusRow === 'guest' }) +
  mr({ ic: 'plus', t: 'Add a user' }) + gh('Tags') +
  mr({ ic: 'tree', t: 'Christmas', s: '24 titles · on Home in season', chev: true, f: focusRow === 'xmas' }) +
  mr({ ic: 'classics', t: 'Classics', s: '61 titles', chev: true }) + mr({ ic: 'tag', t: 'New tag' }) +
  gh('This Device') + mr({ ic: 'monitor', t: 'Default user', s: 'Supernova opens as this user', v: 'Me', chev: true });
frames.push({ name: '02-edit-users-and-tags', html: home() + dim + panel(usersPanel('me')) });

// 03 Edit a user
const userHead = (ic, name, line) => `<div style="display:flex;align-items:center;gap:22px;padding:16px 22px 18px">` +
  `<span style="width:72px;height:72px;border-radius:36px;border:1.5px solid rgba(255,255,255,.7);display:flex;` +
  `align-items:center;justify-content:center">${sv(ic, 38)}</span><div><div style="font-size:36px;font-weight:500">${name}` +
  `</div><div class="note" style="margin-top:4px">${line}</div></div></div>`;
const alexPanel = (f, iconRowF) => userHead('flower', 'Alex', '14 titles · in Together with Me') +
  mr({ ic: 't', t: 'Name', v: 'Alex', f: f === 'name' }) +
  mr({ ic: 'icons', t: 'Icon', v: 'Flower', chev: true, f: f === 'icon', style: iconRowF ? 'background:rgba(255,255,255,.16)' : '' }) +
  mr({ ic: 'checkc', t: 'Trakt', s: 'Alex\'s own account; tracking off until turned on', q: 'Not connected', chev: true }) +
  sep() + mr({ ic: 'bin', t: 'Delete Alex', f: f === 'del' });
frames.push({ name: '03-edit-a-user', html: home() + dim + panel(alexPanel('name')) });

// 03g Guest's panel, Clear guest pressed: done at once with the Undo notice
frames.push({ name: '03g-edit-guest', html: home() + dim + panel(userHead('guest', 'Guest', 'Watches anything; changes nothing') +
  mr({ ic: 't', t: 'Name', v: 'Guest' }) + mr({ ic: 'icons', t: 'Icon', v: 'Guest', chev: true }) + sep() +
  mr({ ic: 'restart', t: 'Clear guest', s: 'Progress and watchlist reset' })) +
  C.undo(1080, 'guest', 'Guest cleared', 'Progress and watchlist reset; nothing else changed.') });

// 04 Delete a user: the warning on top of Edit a user, over the same spot (RULES §11, R257)
{
  const chips = (on) => `<span style="display:flex;gap:6px;font-weight:400">${['Keep', 'Delete'].map((c) =>
    `<span style="padding:8px 20px;border-radius:14px;${c === on ? 'background:rgba(255,255,255,.16);color:#fff' : 'color:#C9D3E6'}">${c}</span>`).join('')}</span>`;
  const warn = '<div style="padding:18px 22px 6px"><div style="font-size:36px;font-weight:500">Delete Alex?</div>' +
    '<div style="font-size:26px;margin-top:14px">Alex\'s progress and watchlist go.</div>' +
    '<div class="note" style="margin-top:6px">No videos are deleted.</div></div>' +
    gh('Alex\'s 14 Titles') + mr({ ic: 'two', t: 'Where they go', step: 'Move to Together' }) +
    gh('Tags Alex Made') + mr({ ic: 'leaf', t: 'Garden Shows', s: '8 titles', v: chips('Keep') }) +
    `<div style="display:flex;gap:16px;align-items:center;padding:18px 8px 8px"><span class="btn f">Keep Alex</span>` +
    `<span class="btn">${sv('bin', 26)}Delete Alex</span></div>`;
  frames.push({ name: '04-delete-a-user', html: home() + dim + pop(1868 - PW, 112, PW, alexPanel('del'), 'back') +
    pop(1868 - PW, 112, PW, warn) });
}

// Library page (Movies) with toolbar and posters
function movies(o = {}) {
  let h = C.top({ open: 'Movies', third: 'Documentaries', user: 'person', focus: o.barFocus });
  const tb = o.toolbar || [[`${sv('sliders', 26)}Filters`, o.filtersOpen], [`${sv('sort', 26)}Sort: Date added`],
    [`${sv('order', 26)}Newest first`], [`${sv('grid', 26)}List view`]];
  h += `<div class="a" style="left:52px;top:116px;display:flex;gap:16px">${tb.map(([t, f]) => `<span class="btn${f ? ' f' : ''}"` +
    ` style="font-weight:400">${t}</span>`).join('')}</div>`;
  h += `<div class="a soft" style="right:52px;top:116px;height:66px;display:flex;align-items:center;font-size:26px">` +
    `${o.facts || '214 titles · 12 hidden by Me'}</div>`;
  h += C.pen(194);
  const T = [['Glass Garden', '1 h 52 min', 'Added 18 Dec'], ['North Window', '2 h 4 min', 'Added 16 Dec'],
    ['Copper Coast', '42 min left', 'Added 15 Dec'], ['Late Trains', '1 h 41 min', 'Added 12 Dec'],
    ['Blue Harbour', '2 h 10 min', 'Added 9 Dec'], ['Paper Moon', '1 h 42 min', 'Added 4 Dec'],
    ['Holly Lane', '1 h 35 min', 'Added 2 Dec'], ['Tenet', '2 h 30 min', 'Added 28 Nov']];
  T.forEach(([t, l2, l3], i) => {
    const col = i % 6;
    const row = Math.floor(i / 6);
    h += C.poster({ x: 52 + col * 308, y: 218 + row * 546, t, l2, l3, a: A[i % 6], f: o.pf === i,
      b: i === 2 ? 0.6 : undefined, sel: o.sel ? o.sel[i] : undefined });
  });
  return h;
}

// 05 long-press menu beside the poster
const lpMenu = (f) => gh('Playback') + mr({ ic: 'play', t: 'Resume', s: '42 min left' }) +
  mr({ ic: 'restart', t: 'Play from the start' }) + gh('Library') + mr({ ic: 'checkc', t: 'Mark as watched' }) +
  mr({ ic: 'reset', t: 'Reset watch status' }) + mr({ ic: 'tag', t: 'Tags', s: 'Me · Classics', chev: true, f: f === 'tags' }) +
  mr({ ic: 'fix', t: 'Fix match' }) + mr({ ic: 'minus', t: 'Remove from library' }) + gh('Files & Media') +
  mr({ ic: 'bin', t: 'Delete file' });
const MX = 52 + 2 * 308 + 276 + 12 + 24; // 24 px clear of the grown poster
frames.push({ name: '05-long-press-tags', html: movies({ pf: 2 }) + pop(MX, 150, 520, lpMenu('tags')) });

// 06 Tags list on top of the menu, over the same spot (R257)
const tagsList = (f, typing) => gh('Users') + mr({ ic: 'person', t: 'Me', tick: true }) +
  mr({ ic: 'flower', t: 'Alex', tickSlot: true, f: f === 'alex' }) + mr({ ic: 'two', t: 'Together', tickSlot: true }) +
  gh('Tags') + mr({ ic: 'tree', t: 'Christmas', tickSlot: true }) + mr({ ic: 'classics', t: 'Classics', tick: true }) +
  (typing || mr({ ic: 'plus', t: 'New tag', tickSlot: true }));
frames.push({ name: '06-tags-list', html: movies({ pf: 2 }) + pop(MX, 150, 520, lpMenu('tags'), 'back') +
  pop(MX, 150, 520, tagsList('alex')) });

// 07 New tag: the row turns into the box, the one keyboard under it inside the list
{
  const LWd = 640;
  const box = `<div class="field" style="position:relative;height:72px;margin:6px 8px;box-shadow:inset 0 0 0 2px #fff">` +
    `${sv('tag', 28)}<span>Garden Shows<span class="caret"></span></span></div>`;
  const listTop = 150;
  const kx = MX + 14 + 8;
  const k = C.kb(kx, listTop + 14 + 52 * 2 + 66 * 5 + 6 + 72 + 30, LWd - 44, 't');
  const listInner = tagsList('', box) + `<div style="height:${k.h + 40}px"></div>`;
  frames.push({ name: '07-new-tag', html: movies({ pf: 2 }) + pop(MX, 150, 520, lpMenu('tags'), 'back') +
    pop(MX, listTop, LWd, listInner) + `<div style="position:absolute;z-index:46">${k.html}</div>` });
}

// 08 Details hero: the title's users and tags under the facts, information only
{
  const pills = [['two', 'Together'], ['classics', 'Classics'], ['tree', 'Christmas']]
    .map(([i, t]) => `<span class="pill">${sv(i, 22)}${t}</span>`).join('');
  let h = C.top({ open: 'Movies', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'The Salt Road', age: '12', facts: '2023 · 1 h 52 min · Drama, Adventure', extra: pills,
    desc: 'Two brothers walk the old salt road across the moors to bring their father home, and find the road remembers ' +
      'more than they do.', buttons: [{ ic: 'play', t: 'Resume · 42 min left', f: true }, { t: 'More' }],
    a: ['#5a7a8a', '#0e1820'] });
  h += `<div class="a" style="left:52px;top:976px;display:flex;gap:16px;font-size:28px">` +
    [['info', 'Details'], ['film', 'Extras'], ['sparkle', 'More Like This']].map(([i, t]) =>
      `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;color:#9AA4B6">${sv(i, 26)}${t}</span>`).join('') +
    '</div>';
  frames.push({ name: '08-details-hero-tags', html: h });
}

// 09 Filters, with the Users and Tags groups (three choices each: stepped, RULES §8)
frames.push({ name: '09-filters', html: movies({ filtersOpen: false }) + pop(52, 206, 640,
  gh('Titles') + mr({ ic: 'checkc', t: 'Watched', v: 'All', chev: true }) + mr({ ic: 'icons', t: 'Genre', v: 'Any', chev: true }) +
  mr({ ic: 'cal', t: 'Year', v: 'Any year', chev: true }) + mr({ ic: 'cloud', t: 'Streaming services', v: 'Any', chev: true }) +
  gh('Users') + mr({ ic: 'flower', t: 'Alex', step: 'Hide' }) + mr({ ic: 'two', t: 'Together', step: 'Hide' }) +
  gh('Tags') + mr({ ic: 'tree', t: 'Christmas', step: 'Off', f: true }) + mr({ ic: 'classics', t: 'Classics', step: 'Off' }) +
  '<div style="display:flex;gap:18px;padding:14px 22px;font-size:23px;color:#C9D3E6;line-height:32px">' +
  `<span style="flex:none">${sv('info', 26)}</span><span>Me's view hides Alex and Together. Change who's watching in the ` +
  'top bar.</span></div>' + sep() + mr({ ic: 'minus', t: 'Clear filters' })) });

// 10 Files › Library Care (whole page)
{
  const H = 2640;
  let h = C.top({ open: 'Files', third: 'Documentaries', user: 'person' });
  const tabs = [['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care'], ['books', 'Your Library']];
  h += `<div class="a" style="left:52px;top:116px;display:flex;gap:16px;font-size:28px">` + tabs.map(([i, t]) =>
    `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;position:relative;` +
    `color:${t === 'Library Care' ? '#fff' : '#9AA4B6'}">${sv(i, 26)}${t}${t === 'Library Care' ? '<span style="margin-left:4px;' +
      'width:30px;height:30px;border-radius:15px;background:#fff;color:#000;font-size:19px;font-weight:700;display:flex;' +
      'align-items:center;justify-content:center">9</span><span style="position:absolute;left:22px;right:22px;top:56px;' +
      'height:3px;border-radius:2px;background:#fff"></span>' : ''}</span>`).join('') + '</div>';
  h += `<div class="a" style="right:52px;top:116px;height:66px;display:flex;align-items:center;gap:12px;font-size:28px">` +
    `Scan library${sv('refresh', 28)}</div>` + C.pen(194);
  let y = 242;
  const sec = (ic, t) => { const s = C.head(52, y, ic, t); y += 38 + 26; return s; };
  const row = (r) => {
    const f = r.f;
    const s = `<div class="a" style="left:52px;top:${y}px;width:1816px;height:128px;border-radius:20px;display:flex;` +
      `align-items:center;padding:0 28px;gap:28px;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${sv(r.ic, 32)}` +
      `<div style="width:760px"><div style="font-size:36px">${r.t}</div><div style="font-size:27px;margin-top:4px;` +
      `color:${r.red ? '#ff9a8a' : f ? '#3b4250' : '#C9D3E6'}">${r.s}</div></div>` +
      `<div class="${f ? 'f' : ''}" style="width:240px"><span class="pill" style="width:220px">${r.p}</span></div>` +
      `<div style="margin-left:auto;display:flex;align-items:center;gap:18px">${r.b || ''}${r.chev === false ? '' : sv('chev', 30, 2)}</div></div>` +
      (r.line ? `<div class="a" style="left:80px;top:${y + 128}px;width:1760px;height:1px;background:rgba(255,255,255,.1)"></div>` : '');
    y += 128;
    return s;
  };
  h += sec('heartp', 'Library health') +
    row({ ic: 'archive', t: 'Missing files', s: 'In your library but no longer found', p: '3 files', line: 1 }) +
    row({ ic: 'minus', t: 'Couldn\'t be read', s: 'Files Supernova could not open', p: 'None', chev: false, line: 1 }) +
    row({ ic: 'search', t: 'Not matched', s: 'Videos without a movie or TV show', p: '4 videos', line: 1 }) +
    row({ ic: 'fix', t: 'To fix', s: 'Opened in Fix match and left as they were', p: '2 titles', line: 1 }) +
    row({ ic: 'checkc', t: 'Check matches', s: 'Look every title up again; you see the changes first', p: 'Last: 17 Nov' });
  y += 64; h += sec('books', 'Kept by you') +
    row({ ic: 'hide', t: 'Excluded from hero', s: 'Titles kept off Home\'s hero', p: '46 titles' });
  y += 64; h += sec('tag', 'Tags') +
    row({ ic: 'person', t: 'New titles without a user', s: 'Added since 26 Nov', p: '8 titles', f: true,
      b: `<span class="btn" style="background:#0B0D12;color:#fff">${sv('tag', 26)}Tag them</span>` }) +
    row({ ic: 'sparkle', t: 'Suggested tags', s: 'Titles that look like a tag you use', p: '3 titles' });
  y += 64; h += sec('refresh', 'Scanning') +
    row({ ic: 'refresh', t: 'Scan one source', s: 'One drive, server or folder only', p: '' }).replace('<span class="pill" style="width:220px"></span>', '');
  y += 64; h += sec('clock', 'Recent scans') +
    row({ ic: 'cloud', t: 'Put.io', s: 'Today · 18:28 · 3 new · 1 updated', p: 'Finished', line: 1 }) +
    row({ ic: 'nas', t: 'Living-room NAS', s: 'Today · 17:28 · couldn\'t connect', p: 'Failed', red: 1, line: 1 }) +
    row({ ic: 'usb', t: 'Backup #1', s: 'Today · 16:02 · the drive was removed', p: 'Stopped', line: 1 }) +
    row({ ic: 'clock', t: 'Show all scans', s: 'The last ten', p: '' }).replace('<span class="pill" style="width:220px"></span>', '');
  frames.push({ name: '10-library-care-tags', h: Math.max(H, y + 80), html: h });
}

// 11 select mode
frames.push({ name: '11-select-mode', html: movies({ pf: 3, facts: 'Select mode · 3 of 8 ticked',
  toolbar: [[`${sv('tag', 26)}Tag 3 titles`], [`${sv('sel', 26)}Select all`], [`${sv('check', 26)}Done`]],
  sel: [true, false, true, true, false, false, false, false] }) });

// 12 Search finds everything; a title hidden from the view says whose it is
{
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  h += `<div class="field" style="left:52px;top:144px;width:714px;height:75px">${sv('search', 30)}<span>garden` +
    '<span class="caret"></span></span></div>';
  h += C.kb(52, 249, 714, '').html;
  h += C.head(830, 144, 'books', 'In Your Library');
  const res = [['Glass <b style="font-weight:700">Garden</b>', '2019 · Movie', A[0]], ['<b style="font-weight:700">Garden</b> Wars', `2021 · TV show · ${sv('flower', 22)} Alex's, hidden from Me's view`, A[5], true],
    ['The Secret <b style="font-weight:700">Garden</b>', '1993 · Movie', A[2]]];
  res.forEach(([t, s, a, f], i) => {
    const y = 214 + i * 108;
    h += `<div class="a" style="left:${f ? 816 : 830}px;width:${f ? 1052 : 1038}px;top:${y}px;height:100px;display:flex;` +
      `align-items:center;gap:24px;border-radius:16px;${f ? 'background:#F4F6FB;color:#0B0D12;padding:0 14px' : ''}">` +
      `<div style="width:128px;height:72px;border-radius:8px;flex:none;background:linear-gradient(135deg,${a[0]},${a[1]});` +
      'box-shadow:inset 0 0 0 1px #fff"></div><div><div style="font-size:30px">' +
      `${t}</div><div style="font-size:23px;margin-top:6px;display:flex;align-items:center;gap:8px;` +
      `color:${f ? '#3b4250' : '#C9D3E6'}">${s}</div></div></div>`;
  });
  frames.push({ name: '12-search-hidden-title', html: h });
}

// 13 Guest notice: information only, times out, focus stays where it was
frames.push({ name: '13-guest-notice', html: home({ user: 'guest', focus: 'Settings' }) +
  '<div class="pop" style="left:560px;top:876px;width:800px;padding:24px 28px 34px;display:flex;align-items:center;gap:24px">' +
  `${sv('lock', 36)}<div><div style="font-size:28px;font-weight:500">You're watching as Guest</div>` +
  '<div class="note" style="margin-top:4px">Files and Settings aren\'t available to Guest.</div></div>' +
  '<div class="a" style="left:28px;bottom:14px;height:3px;width:55%;background:#fff;border-radius:2px"></div></div>' });

// 14 Watch without Alex?
frames.push({ name: '14-watch-without-alex', html: home() + '<div class="dimall"></div>' + pop(510, 330, 900,
  '<div style="padding:16px 18px 6px"><div style="font-size:36px;font-weight:500">Watch without Alex?</div>' +
  '<div style="font-size:26px;margin-top:16px;line-height:36px">Alex hasn\'t seen S2 E4 of Northern Lights yet.</div>' +
  '<div class="note" style="margin-top:6px">You\'re watching Together\'s show as Me.</div></div>' +
  `<div style="display:flex;gap:16px;padding:22px 4px 6px"><span class="btn f">${sv('wait', 26)}Wait for Alex</span>` +
  `<span class="btn">${sv('play', 26)}Watch now</span><span class="btn">${sv('two', 26)}We're both here</span></div>`,
  '', '22px 22px') });

// 15 Edit a tag
frames.push({ name: '15-edit-a-tag', html: home() + dim + panel(
  userHead('tree', 'Christmas', '24 titles · made by Me') + mr({ ic: 't', t: 'Name', v: 'Christmas' }) +
  mr({ ic: 'icons', t: 'Icon', v: 'Christmas tree', chev: true }) + gh('On Home') +
  mr({ ic: 'list', t: 'Show as a row', step: 'In season', f: true }) + mr({ ic: 'from', t: 'From', v: '1 Dec', chev: true }) +
  mr({ ic: 'to', t: 'Until', v: '6 Jan', chev: true }) + sep() +
  mr({ ic: 'bin', t: 'Delete Christmas', s: 'Comes off 24 titles; no videos are deleted' })) });

// 16, 16b, 16c Suggested tags (a Library Care page in the Files tab)
function careSub(crumb, inner, extra = '') {
  let h = C.top({ open: 'Files', third: 'Documentaries', user: 'person' });
  const tabs = [['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care'], ['books', 'Your Library']];
  h += `<div class="a" style="left:52px;top:116px;display:flex;gap:16px;font-size:28px">` + tabs.map(([i, t]) =>
    `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;position:relative;` +
    `color:${t === 'Library Care' ? '#fff' : '#9AA4B6'}">${sv(i, 26)}${t}${t === 'Library Care' ? '<span style="position:absolute;' +
      'left:22px;right:22px;top:56px;height:3px;border-radius:2px;background:rgba(255,255,255,.45)"></span>' : ''}</span>`).join('') +
    `</div><div class="a" style="right:52px;top:116px;height:66px;display:flex;align-items:center;gap:12px;font-size:28px">` +
    `Scan library${sv('refresh', 28)}</div>` + C.pen(194);
  h += `<div class="a soft" style="left:52px;top:226px;font-size:26px">${crumb}</div>`;
  return h + inner + extra;
}
function sugRows(y, list) {
  let h = '';
  list.forEach((r, i) => {
    const f = r.f;
    h += `<div class="a" style="left:52px;top:${y + i * 128}px;width:1816px;height:128px;border-radius:20px;display:flex;` +
      `align-items:center;padding:0 28px;gap:28px;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${sv(r.ic, 32)}` +
      `<div style="flex:1"><div style="font-size:36px">${r.t}</div><div style="font-size:27px;margin-top:4px;` +
      `color:${f ? '#3b4250' : '#C9D3E6'}">${r.s}</div></div>${f ? r.b : ''}</div>`;
    if (i < list.length - 1 && !f && !list[i + 1].f) {
      h += `<div class="a" style="left:80px;top:${y + (i + 1) * 128}px;width:1760px;height:1px;background:rgba(255,255,255,.1)"></div>`;
    }
  });
  return h;
}
const inl = (ic, t) => `<span class="btn" style="background:#0B0D12;color:#fff">${sv(ic, 26)}${t}</span>`;
const inl2 = (ic, t) => `<span class="btn" style="color:#0B0D12">${sv(ic, 26)}${t}</span>`;
const titles6 = (fFirst) => [
  { ic: 'tree', t: 'Snowed In', s: '2024 · Movie · "christmas" in its TMDB keywords', f: fFirst, b: inl('check', 'Add Christmas') + inl2('skip', 'Skip') },
  { ic: 'classics', t: 'Tenet', s: '2020 · Movie · 4 Nolan films are tagged Classics' },
  { ic: 'flower', t: 'Garden Wars', s: 'TV show · a new season of Alex\'s show' },
  { ic: 'flower', t: 'Harbour Lights', s: 'TV show · only Alex watches this' },
  { ic: 'classics', t: 'Paper Moon', s: '1973 · Movie · looks like your Classics: older, highly rated' },
  { ic: 'two', t: 'The Long Night Part 2', s: '2022 · Movie · same collection as 1 you tagged Together' }];
const noteAt = (y, t) => `<div class="a soft" style="left:80px;top:${y}px;font-size:24px">${t}</div>`;
frames.push({ name: '16-suggested-tags', html: careSub('Library Care › <b style="color:#fff;font-weight:500">Suggested ' +
  'tags</b> · 3 titles', C.head(52, 290, 'sparkle', 'Titles') + sugRows(354, [
  { ic: 'tree', t: 'Snowed In', s: '2024 · Movie · "christmas" in its TMDB keywords', f: true, b: inl('check', 'Add Christmas') + inl2('skip', 'Skip') },
  { ic: 'tree', t: 'Holly Lane', s: '2019 · Movie · in the folder Christmas' },
  { ic: 'flower', t: 'Garden Wars', s: 'TV show · a new season of Alex\'s show' }]) +
  noteAt(774, 'Folder rules you set are applied by themselves; these are suggestions, one press each.')) });
frames.push({ name: '16b-suggest-a-new-tag', h: 1500, html: careSub('Library Care › <b style="color:#fff;font-weight:500">' +
  'Suggested tags</b> · 1 new tag · 6 titles', C.head(52, 290, 'plus', 'New tags') + sugRows(354, [
  { ic: 'cat', t: 'Ghibli', s: '9 Studio Ghibli films, none tagged yet · icon: Cat', f: true, b: inl('plus', 'Make tag') + inl2('skip', 'Skip') }]) +
  C.head(52, 546, 'sparkle', 'Titles') + sugRows(610, titles6(false)) +
  noteAt(1410, 'Nothing is tagged until you press; a skipped suggestion doesn\'t come back. Folder rules you set apply on their own.')) });
frames.push({ name: '16c-new-tag-made', h: 1380, html: careSub('Library Care › <b style="color:#fff;font-weight:500">' +
  'Suggested tags</b> · 6 titles', C.head(52, 290, 'sparkle', 'Titles') + sugRows(354, titles6(true)) +
  noteAt(1154, 'Nothing is tagged until you press; a skipped suggestion doesn\'t come back. Folder rules you set apply on their own.')) +
  C.undo(1280, 'cat', 'Ghibli made · 9 films tagged', 'Rename it or change its icon in Edit users and tags.', 1240) });

// 17 the one icon picker, under the Icon row, the panel's width; the Icon row stays in view
{
  const groups = [['People', [['person', 'Person'], ['two', 'Two people'], ['guest', 'Guest'], ['child', 'Child'],
    ['rocket', 'Rocket'], ['flower', 'Flower'], ['star', 'Star'], ['crown', 'Crown'], ['cat', 'Cat'], ['dog', 'Dog'],
    ['coffee', 'Coffee'], ['pad', 'Gamepad'], ['ball', 'Football']]],
  ['Occasions', [['tree', 'Christmas tree'], ['snow', 'Snowflake'], ['pumpkin', 'Pumpkin'], ['sun', 'Sun'], ['moon', 'Moon'],
    ['popcorn', 'Popcorn'], ['reel', 'Film reel'], ['bookmark', 'Bookmark']]],
  ['Genres', [['action', 'Action'], ['compass', 'Adventure'], ['sparkle', 'Animation'], ['smile', 'Comedy'], ['search', 'Crime'],
    ['cam', 'Documentary'], ['masks', 'Drama'], ['house', 'Family'], ['wand', 'Fantasy'], ['pillars', 'History'],
    ['ghost', 'Horror'], ['note', 'Music'], ['question', 'Mystery'], ['leaf', 'Nature'], ['heart', 'Romance'],
    ['eye', 'Science fiction'], ['timer', 'Thriller'], ['shield', 'War'], ['hat', 'Western']]]];
  let grid = '';
  for (const [g, items] of groups) {
    grid += gh(g) + '<div style="display:grid;grid-template-columns:repeat(5,1fr);gap:6px;padding:4px 4px 10px">';
    for (const [ic, t] of items) {
      const f = t === 'Flower';
      grid += `<div style="height:112px;border-radius:16px;display:flex;flex-direction:column;align-items:center;` +
        `justify-content:center;gap:10px;position:relative;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${sv(ic, 34)}` +
        `<span style="font-size:20px">${t}</span>${f ? `<span style="position:absolute;right:10px;top:8px">${sv('check', 22, 2.4)}</span>` : ''}</div>`;
    }
    grid += '</div>';
  }
  const H = 1720;
  const head = alexPanel('', true);
  let h = home() + dim + `<div class="pop" style="left:${1868 - PW}px;top:112px;width:${PW}px;padding:14px">${head}</div>`;
  h += `<div class="pop" style="left:${1868 - PW}px;top:${112 + 14 + 124 + 66 * 2 + 4}px;width:${PW}px;padding:10px 14px">${grid}</div>`;
  frames.push({ name: '17-icon-picker', h: H, html: h });
}

// 18 the onboarding step "Who's watching?" (optional, before Languages; ONBOARDING.md)
{
  const X = 460;
  const W = 1000;
  let h = C.top({ open: 'Home' });
  h += `<div class="a soft" style="left:${X}px;top:200px;font-size:24px">Step 3 of 4 · optional</div>` +
    `<div class="a" style="left:${X}px;top:236px;font-size:48px;font-weight:500">Who's watching?</div>` +
    `<div class="a soft" style="left:${X}px;top:306px;width:${W}px;font-size:27px;line-height:38px">Each person gets their own ` +
    'progress, watchlist and Continue Watching. Nothing is ever locked away. Skip this if it\'s just you.</div>';
  const rows = [{ ic: 'person', t: 'Me', s: 'Default user on this device', end: 'chev', f: true },
    { ic: 'plus', t: 'Add a person', s: 'A name and an icon', end: 'chev' },
    { ic: 'guest', t: 'Guest', s: 'For visitors: watches anything; changes nothing', sw: 'off' }];
  rows.forEach((r, i) => {
    const f = r.f;
    h += `<div class="a" style="left:${X}px;top:${420 + i * 128}px;width:${W}px;height:128px;border-radius:20px;display:flex;` +
      `align-items:center;gap:28px;padding:0 30px;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${sv(r.ic, 34)}` +
      `<div style="flex:1"><div style="font-size:36px">${r.t}</div><div style="font-size:27px;margin-top:4px;` +
      `color:${f ? '#3b4250' : '#C9D3E6'}">${r.s}</div></div>${r.sw ? `<span class="sw ${r.sw}"></span>` : sv('chev', 30, 2)}</div>`;
    if (i === 1) h += `<div class="a" style="left:${X + 30}px;top:${420 + 2 * 128}px;width:${W - 60}px;height:1px;background:rgba(255,255,255,.1)"></div>`;
  });
  h += `<div class="a" style="left:${X}px;top:832px;display:flex;gap:16px"><span class="btn">${sv('check', 28)}Continue</span>` +
    `<span class="btn">${sv('skip', 28)}Skip this step</span></div>`;
  frames.push({ name: '18-onboarding-whos-watching', html: h });
}


// 19–22 folder rules (21 Dec, owner approved the proposal): Edit a user › Automatic tagging › Folders.
// Edit a tag gets the same group; drawn here for a user only.
const alexRules = (folders, f) => userHead('flower', 'Alex', '14 titles · in Together with Me') +
  mr({ ic: 't', t: 'Name', v: 'Alex' }) + mr({ ic: 'icons', t: 'Icon', v: 'Flower', chev: true }) +
  mr({ ic: 'checkc', t: 'Trakt', s: 'Alex\'s own account; tracking off until turned on', q: 'Not connected', chev: true }) +
  gh('Automatic Tagging') +
  mr({ ic: 'folder', t: 'Folders', s: 'New videos in these folders become Alex\'s', v: folders, chev: true, f }) +
  sep() + mr({ ic: 'bin', t: 'Delete Alex' });
frames.push({ name: '19-automatic-tagging', html: home() + dim + panel(alexRules('None', true)) });

const folderList = (rows) => '<div style="padding:14px 22px 6px;font-size:26px;color:#C9D3E6;line-height:36px">' +
  'New videos that arrive in these folders become Alex\'s by themselves.</div>' + gh('Alex\'s Folders') + rows +
  mr({ ic: 'plus', t: 'Add a folder', s: 'Opens the folder picker', f: !rows });
frames.push({ name: '20-folders-list', html: home() + dim + pop(1868 - PW, 112, PW, alexRules('None', true), 'back') +
  pop(1868 - PW, 470, PW, folderList('<div class="note" style="padding:6px 22px 14px">No folders yet.</div>')) });

// 21 the one folder picker (RULES §7b), as everywhere: task heading, breadcrumb, Use this folder · Open, New folder.
{
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person' });
  h += '<div class="a" style="left:52px;top:130px;font-size:44px;font-weight:500">Choose a folder for Alex</div>' +
    '<div class="a soft" style="left:52px;top:196px;font-size:27px">Media Drive › <b style="color:#fff;font-weight:500">' +
    'TV Shows</b></div>';
  const rows = [['Garden Wars', '2 seasons · 18 videos', true], ['Gardeners\' World', '6 seasons · 140 videos'],
    ['Harbour Lights', '2 seasons · 16 videos'], ['Northern Lights', '3 seasons · 30 videos'], ['Tidelands', '1 season · 8 videos']];
  let y = 270;
  rows.forEach(([t, s2, f], i) => {
    h += `<div class="a" style="left:52px;top:${y}px;width:1816px;height:128px;border-radius:20px;display:flex;` +
      `align-items:center;padding:0 28px;gap:28px;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${sv('folder', 32)}` +
      `<div style="flex:1"><div style="font-size:36px">${t}</div><div style="font-size:27px;margin-top:4px;` +
      `color:${f ? '#3b4250' : '#C9D3E6'}">${s2}</div></div>` +
      (f ? `${inl('check', 'Use this folder')}${inl2('folder', 'Open')}` : sv('chev', 30, 2)) + '</div>';
    if (i < rows.length - 1 && !f) {
      h += `<div class="a" style="left:80px;top:${y + 128}px;width:1760px;height:1px;background:rgba(255,255,255,.1)"></div>`;
    }
    y += 128;
  });
  h += `<div class="a" style="left:52px;top:${y + 24}px"><span class="btn">${sv('plus', 28)}New folder</span></div>`;
  frames.push({ name: '21-choose-a-folder', html: h });
}

// 22 back on the list: the folder added; titles already there become Alex's at once, with Undo.
{
  const row = mr({ ic: 'folder', t: 'Garden Wars', s: 'Media Drive › TV Shows · 18 videos', f: true,
    v: '<span style="display:flex;gap:10px"><span class="btn" style="height:54px;background:#0B0D12;color:#fff;' +
      `font-size:23px">${sv('minus', 22)}Remove</span></span>` });
  frames.push({ name: '22-folder-added', html: home() + dim + pop(1868 - PW, 112, PW, alexRules('1 folder'), 'back') +
    pop(1868 - PW, 470, PW, folderList(row)) +
    C.undo(1080, 'flower', 'Garden Wars added · 18 videos now Alex\'s',
      'New videos in it follow by themselves.') });
}

// ---- 22 Dec 2026 (owner asked): groups of users, and bulk auto-tagging ----
// 23 Edit users and tags: groups listed with the users, "Add a group" beside "Add a user".
const usersPanel2 = (f) => gh('Users') +
  mr({ ic: 'person', t: 'Me', s: 'Default user on this device', chev: true }) +
  mr({ ic: 'flower', t: 'Alex', s: '14 titles · in Together', chev: true }) +
  mr({ ic: 'guest', t: 'Guest', s: 'Watches anything; changes nothing', chev: true }) +
  mr({ ic: 'plus', t: 'Add a user', f: f === 'user' }) + gh('Groups') +
  mr({ ic: 'two', t: 'Together', s: 'Alex and Me · 62 titles', chev: true, f: f === 'together' }) +
  mr({ ic: 'plus', t: 'Add a group', s: 'Two or more people who watch together', f: f === 'group' }) + gh('Tags') +
  mr({ ic: 'tree', t: 'Christmas', s: '24 titles · on Home in season', chev: true }) +
  mr({ ic: 'classics', t: 'Classics', s: '61 titles', chev: true }) + mr({ ic: 'tag', t: 'New tag' }) +
  gh('This Device') + mr({ ic: 'monitor', t: 'Default user', s: 'Supernova opens as this user', v: 'Me', chev: true });
frames.push({ name: '23-users-and-groups', h: 1200, html: home() + dim + panel(usersPanel2('group')) });

// 24 Edit a group: Members opens the people list over the same spot; a group needs two people.
const groupPanel = (f) => userHead('two', 'Together', 'Group · 62 titles · watched here counts for each member') +
  mr({ ic: 't', t: 'Name', v: 'Together' }) + mr({ ic: 'icons', t: 'Icon', v: 'Two people', chev: true }) +
  mr({ ic: 'person', t: 'Members', v: 'Alex and Me', chev: true, f: f === 'members' }) + sep() +
  mr({ ic: 'bin', t: 'Delete Together', s: 'Its titles go back to their members' });
frames.push({ name: '24-edit-a-group-members', html: home() + dim + pop(1868 - PW, 112, PW, groupPanel('members'), 'back') +
  pop(1868 - PW, 440, PW, '<div class="note" style="padding:10px 22px 8px">A group needs at least two people.</div>' +
    mr({ ic: 'person', t: 'Me', tick: true }) + mr({ ic: 'flower', t: 'Alex', tick: true }) +
    mr({ ic: 'star', t: 'Sam', tickSlot: true, f: true }) + mr({ ic: 'guest', t: 'Guest', s: 'Can\'t be in a group', dis: true,
      tickSlot: true })) });

// 25 Add a user: "Also in" puts the new person straight into groups (several allowed), or makes a new one.
const samPanel = (f) => userHead('star', 'Sam', 'New user') +
  mr({ ic: 't', t: 'Name', v: 'Sam' }) + mr({ ic: 'icons', t: 'Icon', v: 'Star', chev: true }) +
  mr({ ic: 'two', t: 'Also in', s: 'Groups Sam watches with', v: 'None', chev: true, f: f === 'also' }) +
  mr({ ic: 'checkc', t: 'Trakt', s: 'Sam\'s own account; tracking off until turned on', q: 'Not connected', chev: true });
frames.push({ name: '25-add-a-user-also-in', html: home() + dim + pop(1868 - PW, 112, PW, samPanel('also'), 'back') +
  pop(1868 - PW, 440, PW, mr({ ic: 'two', t: 'Together', s: 'Alex and Me', tick: true, f: true }) +
    mr({ ic: 'popcorn', t: 'Film club', s: 'Me and Jo', tickSlot: true }) + sep() +
    mr({ ic: 'plus', t: 'New group with Sam', s: 'Choose who else is in it' })) });

// 26 Select mode › Add suggested tags: how many per title, then a plain preview before anything changes.
frames.push({ name: '26-add-suggested-tags', html: movies({ pf: 3, facts: 'Select mode · 12 of 214 ticked',
  toolbar: [[`${sv('tag', 26)}Tag 12 titles`], [`${sv('sparkle', 26)}Add suggested tags`, true],
    [`${sv('sel', 26)}Select all`], [`${sv('check', 26)}Done`]],
  sel: [true, true, true, true, false, true, true, true] }) + '<div class="dimall"></div>' +
  pop(380, 200, 1060, '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">Add suggested tags</div>' +
    '<div class="note" style="padding:0 22px 10px">From TMDB keywords, collections and studios, and your own tags. ' +
    'Only your tags, and new ones shared by 5 or more titles.</div>' +
    mr({ ic: 'layers', t: 'Top tags per title', s: 'The strongest suggestions only', step: '2' }) + sep() +
    '<div style="padding:8px 22px;font-size:27px">Adds <b style="font-weight:500">19 tags</b> across 12 titles · ' +
    '<b style="font-weight:500">2 new tags</b>: Ghibli, Time travel</div>' +
    mr({ ic: 'film', t: 'Glass Garden', s: 'Classics · Ghibli (new)' }) +
    mr({ ic: 'film', t: 'Late Trains', s: 'Time travel (new) · Classics' }) +
    mr({ ic: 'film', t: 'Holly Lane', s: 'Christmas' }) +
    '<div class="note" style="padding:6px 22px 12px">and 9 more · nothing changes until Apply</div>' +
    '<div style="display:flex;gap:16px;padding:6px 22px 12px"><span class="btn f" style="background:#F4F6FB;' +
    `color:#0B0D12">${sv('check', 26)}Apply</span><span class="btn">${sv('x', 26)}Cancel</span></div>`) });

// 27 Library Care › Suggested tags: the same for every title at once, at the top of the list.
frames.push({ name: '27-suggested-tags-all', h: 1490, html: careSub('Library Care › <b style="color:#fff;font-weight:500">' +
  'Suggested tags</b> · 48 titles', C.head(52, 290, 'sparkle', 'Every Title') +
  C.prow({ y: 354, ic: 'sparkle', t: 'Add top suggestions for every title', s: 'Shows what it will add first; Undo ' +
    'afterwards', step: 'Top 2', f: true, tw: 900 }) +
  C.head(52, 546, 'sparkle', 'Titles') + sugRows(610, titles6(false)) +
  noteAt(1410, 'OK on the top row shows what it will add, as in Select mode; nothing is tagged until Apply.')) });

C.render(`${__dirname}/tv`, frames).then(() => console.log('users done'));
