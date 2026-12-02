// Users and tags v7 (30 Nov 2026): the agreed design (rounds 1–8, 15–18 Nov; owner's answers 30 Nov) redrawn on
// today's rules. FONT_DIR=<@fontsource/roboto files> node render.js [prefix]
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const F = require('../files-v2/render.js');

const { svg, speckle, keyboard } = F;
const I = Object.assign({}, F.I, {
  me: '<circle cx="12" cy="8" r="4"/><path d="M4.5 21a7.5 7.5 0 0 1 15 0"/>',
  alex: '<circle cx="12" cy="12" r="3"/><path d="M12 3a3 3 0 0 1 0 6M12 15a3 3 0 0 1 0 6M3 12a3 3 0 0 1 6 0M15 12a3 3 0 0 1 6 0"/>',
  together: '<circle cx="9" cy="8" r="3"/><circle cx="16" cy="9" r="2.5"/><path d="M3 20a6 6 0 0 1 12 0M14 20a5 5 0 0 1 7-4.5"/>',
  guest: '<circle cx="12" cy="8" r="4"/><path d="M4.5 21a7.5 7.5 0 0 1 15 0" stroke-dasharray="3 3"/><path d="M8 8h8"/>',
  tag: '<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="8.5" r="1.5"/>',
  xmas: '<path d="M12 3l5 7h-3l4 6h-4l3 4H7l3-4H6l4-6H7z"/><path d="M12 20v2"/>',
  classic: '<rect x="3" y="6" width="18" height="12" rx="2"/><path d="M7 6l2-3M17 6l-2-3M3 10h18"/>',
  edit: '<path d="M14.5 5.5l4 4L8 20H4v-4z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  device: '<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 21h8M12 17v4"/>',
  trakt: '<circle cx="12" cy="12" r="9"/><path d="M8 12l3 3 6-6"/>',
  trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
  name: '<path d="M4 7V5h16v2M12 5v14M9 19h6"/>',
  icon: '<rect x="4" y="4" width="7" height="7" rx="1"/><rect x="13" y="4" width="7" height="7" rx="1"/><rect x="4" y="13" width="7" height="7" rx="1"/><rect x="13" y="13" width="7" height="7" rx="1"/>',
  play: '<path d="M7 4l13 8-13 8z"/>',
  watched: '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l3 3 5-6"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>',
  filter: '<path d="M3 5h18l-7 8v6l-4-2v-4z"/>',
  lock: '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
  swap: '<path d="M4 8h14l-4-4M20 16H6l4 4"/>',
  folder: '<path d="M3 6a1 1 0 0 1 1-1h5l2 2h9a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z"/>',
  cal: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  sparkle: '<path d="M12 3l2 6 6 2-6 2-2 6-2-6-6-2 6-2z"/>',
  skip: '<path d="M5 5l9 7-9 7zM17 5v14"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  wait: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
});

const css = `
.ub{width:52px;height:52px;border-radius:26px;display:flex;align-items:center;justify-content:center;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.55);margin-right:8px;padding:0!important}
.ub.f{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.pane{position:absolute;z-index:12;border-radius:20px;background:rgba(22,24,28,.99);padding:12px 0;
 box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px 12px rgba(0,0,0,.85)}
.pane .g{display:flex;align-items:center;gap:14px;padding:12px 28px 6px;font-size:24px;color:#c9d3e6;white-space:nowrap}
.pane .g:before,.pane .g:after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.pane .it{display:flex;align-items:center;gap:16px;min-height:62px;margin:0 10px;padding:6px 18px;border-radius:14px;
 font-size:26px;white-space:nowrap}
.pane .it.f{background:#f4f6fb;color:#0b0d12}
.pane .it .ic{display:flex;color:#c9d3e6;flex:none}
.pane .it.f .ic{color:#0b0d12}
.pane .it .av{width:44px;height:44px;border-radius:22px;display:flex;align-items:center;justify-content:center;flex:none;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.55)}
.pane .it.f .av{box-shadow:inset 0 0 0 1.5px rgba(11,13,18,.55)}
.pane .it .tx{display:flex;flex-direction:column;gap:2px;min-width:0}
.pane .it .tx small{font-size:21px;color:#c9d3e6}
.pane .it.f .tx small{color:#3a4256}
.pane .it .vl{margin-left:auto;padding-left:30px;display:flex;align-items:center;gap:10px;font-weight:500}
.pane .it .vl .soft{font-weight:400;color:#c9d3e6;font-size:22px}
.pane .it.f .vl .soft{color:#3a4256}
.pane .it .vl i{font-style:normal;opacity:.45;display:flex}
.pane .it.f .vl i{opacity:1}
.pane .line{height:1px;background:rgba(255,255,255,.18);margin:8px 28px}
.pane .note{font-size:22px;color:#c9d3e6;line-height:32px;padding:10px 28px 4px;white-space:normal}
.pane .btns{display:flex;gap:10px;padding:16px 28px 10px;align-items:center}
.pane .btns span{height:52px;padding:0 22px;border-radius:20px;display:flex;align-items:center;gap:10px;font-size:24px;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)}
.pane .btns span.f{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.pane .btns em{font-style:normal;font-size:22px;color:#fff;margin-left:6px}
.pane .chip{height:40px;padding:0 16px;border-radius:16px;display:flex;align-items:center;font-size:21px;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)}
.pane .it.f .chip{box-shadow:inset 0 0 0 1.5px rgba(11,13,18,.45)}
.pane .chip.on{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.pane .it.f .chip.on{background:#0b0d12;color:#fff}
.dim{position:absolute;inset:0;background:rgba(10,11,13,.5);z-index:11}
.hero{position:absolute;left:52px;right:52px;top:110px;height:820px;border-radius:20px;overflow:hidden;
 box-shadow:inset 0 0 0 1px #fff}
.hero .bg{position:absolute;inset:0;background:radial-gradient(ellipse 60% 70% at 72% 40%,#3a5a6e,#0f1a22 70%)}
.hero .fade{position:absolute;inset:0;background:linear-gradient(90deg,rgba(10,11,13,.92),rgba(10,11,13,.2) 65%)}
.hero .tb{position:absolute;left:56px;bottom:56px;width:960px}
.hero .logo{font-size:78px;font-weight:900;letter-spacing:4px;color:#f2ead8}
.hero .facts{font-size:26px;margin-top:16px;display:flex;align-items:center;gap:12px}
.hero .facts .age{height:36px;padding:0 10px;border-radius:8px;box-shadow:inset 0 0 0 1.5px #fff;display:flex;align-items:center}
.hero .tags{display:flex;gap:10px;margin-top:16px;font-size:22px}
.hero .tags span{height:40px;padding:0 14px;border-radius:14px;display:flex;align-items:center;gap:8px;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.55)}
.hero .desc{font-size:25px;color:#e2e6ee;margin-top:16px;line-height:36px}
.hero .bts{display:flex;gap:10px;margin-top:24px}
.hero .bts span{height:52px;padding:0 24px;border-radius:20px;display:flex;align-items:center;gap:10px;font-size:25px;
 box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.45)}
.hero .bts span.f{background:#f4f6fb;color:#0b0d12;box-shadow:none}
.grid{position:absolute;left:52px;top:300px;display:grid;grid-template-columns:repeat(6,264px);gap:32px}
.post{position:relative;width:264px;height:396px;border-radius:12px;overflow:hidden;box-shadow:inset 0 0 0 1px #fff}
.post.f{transform:scale(1.06);box-shadow:0 0 0 4px #fff}
.post .tk{position:absolute;right:10px;top:10px;width:40px;height:40px;border-radius:20px;background:#f4f6fb;color:#0b0d12;
 display:flex;align-items:center;justify-content:center}
.post .tk.off{background:rgba(10,11,13,.6);box-shadow:inset 0 0 0 2px #fff}
.post .nm{position:absolute;left:12px;right:12px;bottom:12px;font-size:21px;font-weight:500}
.tbar{position:absolute;left:52px;right:52px;top:110px;display:flex;align-items:center;gap:10px;font-size:24px}
.tbar span{height:52px;padding:0 20px;border-radius:20px;display:flex;align-items:center;gap:10px}
.tbar span.f{background:#f4f6fb;color:#0b0d12}
.tbar .facts{margin-left:auto;color:#c9d3e6}
.toast2{position:absolute;left:50%;bottom:44px;transform:translateX(-50%);display:flex;align-items:center;gap:22px;
 padding:20px 20px 30px 26px;border-radius:20px;background:rgba(22,24,28,.99);z-index:12;white-space:nowrap;
 box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px 12px rgba(0,0,0,.85)}
.toast2 .tx{display:flex;flex-direction:column;gap:4px;font-size:26px}
.toast2 .tx small{font-size:22px;color:#c9d3e6}
.toast2 .u{height:52px;padding:0 24px;border-radius:20px;display:flex;align-items:center;gap:10px;font-size:24px}
.toast2 .u.f{background:#f4f6fb;color:#0b0d12}
.toast2 .b6{position:absolute;left:24px;right:24px;bottom:10px;height:3px;border-radius:2px;background:rgba(255,255,255,.18)}
.toast2 .b6 b{position:absolute;left:0;top:0;bottom:0;width:55%;border-radius:2px;background:rgba(255,255,255,.7)}
`;

const USERS = { Me: I.me, Alex: I.alex, Together: I.together, Guest: I.guest };

function bar(user = 'Me', o = {}) {
  const tools = o.guest ? '' : '';
  return `<div class="bar"><span class="ub${o.ub ? ' f' : ''}">${svg(USERS[user], 28)}</span><span class="${o.open === 'Home'
    ? 'open' : ''}">Home</span><span class="${o.open === 'Movies' ? 'open' : ''}">Movies</span><span class="${o.open === 'TV'
    ? 'open' : ''}">TV Shows</span><span>Documentaries</span><span class="sp"></span><span class="${o.focus === 'Settings'
    ? '" style="background:#f4f6fb;color:#0b0d12' : ''}">Files</span><span>Search</span><span${o.focus === 'Settings'
    ? ' style="background:#f4f6fb;color:#0b0d12"' : ''}>Settings</span><span>18:40</span>${tools}</div>`;
}

const av = (ic) => `<span class="av">${svg(ic, 24)}</span>`;
const it = (left, n, l, right, f) => `<div class="it${f ? ' f' : ''}">${left}<span class="tx">${n}${l ? `<small>${l}</small>` : ''}
  </span>${right ? `<span class="vl">${right}</span>` : ''}</div>`;
const ic = (x) => `<span class="ic">${svg(x, 26)}</span>`;
const tick = svg(I.check, 26);
const chev = svg(I.chev, 24);

const ARTS = [['#7a3b2e', '#26120d'], ['#2f5c4a', '#0e1d17'], ['#5a4a7a', '#1a1426'], ['#8a6a2a', '#2a1f0a'],
  ['#2d4a7a', '#0d1626'], ['#6a2d5a', '#200d1a']];
const art = k => `linear-gradient(160deg,${ARTS[k % 6][0]},${ARTS[k % 6][1]})`;

function homeBg(user = 'Me') {
  return bar(user, { open: 'Home' }) + `<div class="hero" style="height:620px"><div class="bg"></div><div class="fade"></div>
    <div class="tb"><div class="logo" style="font-size:64px">SNOWED IN</div></div></div>
    <div style="position:absolute;left:52px;top:780px;font-size:30px;font-weight:500">Recently Added</div>
    <div style="position:absolute;left:52px;top:830px;display:flex;gap:40px">${[0, 1, 2, 3, 4].map(k => `<div style="width:400px;
    height:225px;border-radius:14px;background:${art(k)};box-shadow:inset 0 0 0 1px #fff;flex:none"></div>`).join('')}</div>`;
}

// ---------- Round 1: the user switcher ----------
function f01() {
  const menu = `<div class="pane" style="left:30px;top:96px;width:560px">
    ${it(av(I.me), 'Me', 'Default user on this device', tick, true)}${it(av(I.alex), 'Alex', '', '')}
    ${it(av(I.together), 'Together', 'Alex and Me', '')}${it(av(I.guest), 'Guest', 'Watches anything; changes nothing', '')}
    <div class="line"></div>${it(ic(I.edit), 'Edit users and tags', '', chev)}</div>`;
  return homeBg() .replace('<span class="ub">', '<span class="ub f">') + menu
    + '<div class="cap2">01 · The user switcher: the icon at the far left of the top bar; OK switches at once</div>';
}

function f02() {
  const p = `<div class="pane" style="right:52px;top:110px;width:760px"><div class="g">Users</div>
    ${it(av(I.me), 'Me', 'Default user on this device', chev, true)}${it(av(I.alex), 'Alex', '14 titles', chev)}
    ${it(av(I.together), 'Together', 'Alex and Me · 62 titles', chev)}${it(av(I.guest), 'Guest', 'Clear guest when they leave', chev)}
    ${it(ic(I.plus), 'Add a user', '', '')}<div class="g">Tags</div>
    ${it(ic(I.xmas), 'Christmas', '24 titles · on Home in season', chev)}${it(ic(I.classic), 'Classics', '61 titles', chev)}
    ${it(ic(I.plus), 'New tag', '', '')}<div class="g">This Device</div>
    ${it(ic(I.device), 'Default user', 'Supernova opens as this user', `<span class="soft" style="font-size:24px;color:#fff">Me
    </span>${chev}`)}</div>`;
  return homeBg() + '<div class="dim"></div>' + p
    + '<div class="cap2">02 · Edit users and tags: users (edited only here), tags, and this device\'s default user</div>';
}

function f03() {
  const p = `<div class="pane" style="right:52px;top:110px;width:760px"><div style="display:flex;align-items:center;gap:18px;
    padding:18px 28px 10px">${`<span style="width:72px;height:72px;border-radius:36px;display:flex;align-items:center;
    justify-content:center;box-shadow:inset 0 0 0 2px #fff">${svg(I.alex, 40)}</span>`}<div><div style="font-size:32px;
    font-weight:500">Alex</div><div style="font-size:22px;color:#c9d3e6">14 titles · in Together with Me</div></div></div>
    ${it(ic(I.name), 'Name', '', `Alex${chev}`, true)}${it(ic(I.icon), 'Icon', '', `<span class="soft" style="color:#fff">Flower
    </span>${chev}`)}${it(ic(I.trakt), 'Trakt', 'Alex\'s own account; tracking off until turned on', `<span class="soft">Not
    connected</span>${chev}`)}<div class="line"></div>${it(ic(I.trash), 'Delete Alex', '', '')}</div>`;
  return homeBg() + '<div class="dim"></div>' + p
    + '<div class="cap2">03 · Edit a user: name (the one keyboard), icon (the one picker), their own Trakt; Delete apart</div>';
}

function f04() {
  const p = `<div class="pane" style="right:52px;top:110px;width:820px;padding-bottom:16px">
    <div style="padding:22px 28px 6px;font-size:32px;font-weight:500">Delete Alex?</div>
    <div class="note" style="color:#fff;font-size:24px;white-space:nowrap">Alex's progress and watchlist go; no videos are
    deleted.</div><div class="g">Alex's 14 Titles</div>
    ${it(ic(I.together), 'Where they go', '', '<i>‹</i>Move to Together<i>›</i>', true).replace(/<i>‹<\/i>/, `<i>${svg('<path d="M15 6l-6 6 6 6"/>', 24)}</i>`).replace(/<i>›<\/i>/, `<i>${chev}</i>`)}
    <div class="g">Tags Alex Made</div>${it(ic(I.tag), 'Garden Shows', '8 titles', '<span class="soft">Keep</span>')}
    <div class="btns"><span>Keep Alex</span><span class="f">${svg(I.trash, 22)}Delete Alex</span><em>This can't be undone.</em>
    </div></div>`;
  return homeBg() + '<div class="dim"></div>' + p
    + '<div class="cap2">04 · Delete a user: where their titles go, their tags, then Keep (focused first) · Delete</div>';
}

// ---------- Round 2: tagging ----------
function libBg(user = 'Me', focusK = 2) {
  const names = ['Glass Garden', 'North Window', 'Copper Coast', 'Late Trains', 'Blue Harbour', 'Paper Moon',
    'Cold Iron', 'Salt Road', 'Low Tide', 'Kite Hill', 'Red Dune', 'Night Ferry'];
  return bar(user, { open: 'Movies' }) + `<div class="tbar"><span>${svg(I.filter, 22)}Filters</span><span>Sort: Date added</span>
    <span>Newest first</span><span class="facts">214 titles · 12 hidden by Me</span></div>
    <div class="grid">${names.map((n, k) => `<div class="post${k === focusK ? ' f' : ''}" style="background:${art(k)}">
    <div class="nm">${n}</div></div>`).join('')}</div>`;
}

function longMenu(focus) {
  return `<div class="pane" style="left:690px;top:200px;width:560px"><div class="g">Playback</div>
    ${it(ic(I.play), 'Resume', '42 min left', '')}${it(ic(I.back || I.play, 26) && ic(I.wait), 'Play from the start', '', '')}
    <div class="g">Library</div>${it(ic(I.watched), 'Mark as watched', '', '')}${it(ic(I.tag), 'Tags', 'Me', chev, focus)}
    ${it(ic(I.edit), 'Fix match', '', '')}${it(ic('<circle cx="12" cy="12" r="9"/><path d="M8 12h8"/>'), 'Remove from library',
    '', '')}<div class="g">Files &amp; Media</div>${it(ic(I.trash), 'Delete file', '', '')}</div>`;
}

function f05() {
  const m = longMenu(true);
  return libBg() + m + '<div class="cap2">05 · Long-press on any title (library, Home rows incl. Recently Added, Search): Tags ›</div>';
}

function tagsList(o = {}) {
  return `<div class="pane" style="left:${o.left || 760}px;top:${o.top || 330}px;width:600px;padding-bottom:0;overflow:hidden">
    <div class="g">Users</div>${it(av(I.me), 'Me', '', tick)}${it(av(I.alex), 'Alex', '', '', o.f === 'alex')}
    ${it(av(I.together), 'Together', '', '')}<div class="g">Tags</div>${it(ic(I.xmas), 'Christmas', '', '', o.f === 'xmas')}
    ${it(ic(I.classic), 'Classics', '', tick)}${it(ic(I.plus), 'New tag', '', '', o.f === 'new')}
    <div style="height:70px;margin-top:-40px;position:relative;background:linear-gradient(180deg,rgba(22,24,28,0),#121417 70%);
    display:flex;align-items:flex-end;justify-content:center;padding-bottom:10px;color:#fff">${svg(I.down, 30)}</div></div>`;
}

function f06() {
  return libBg() + longMenu(true).replace('class="pane"', 'class="pane" data-x') .replace('data-x style="', 'style="opacity:.5;')
    + tagsList({ f: 'alex', left: 740, top: 470 })
    + '<div class="cap2">06 · Tags: Users and Tags in one list, several can be ticked; Alex here moves the title out of Me\'s view</div>';
}

function f07() {
  const kb = keyboard('t', '').replace('class="kbd"', 'class="kbd" style="position:static;width:auto;margin:6px 10px 4px"')
    .replace('<div class="help"></div>', '');
  const p = `<div class="pane" style="left:690px;top:110px;width:800px">
    <div class="g">Users</div>${it(av(I.me), 'Me', '', tick)}${it(av(I.alex), 'Alex', '', '')}
    <div class="g">Tags</div>${it(ic(I.xmas), 'Christmas', '', '')}${it(ic(I.classic), 'Classics', '', tick)}
    <div style="display:flex;align-items:center;gap:14px;height:62px;margin:4px 10px;padding:0 18px;border-radius:14px;
    background:#24272d;font-size:26px;box-shadow:inset 0 0 0 2px rgba(255,255,255,.6)">${svg(I.tag, 24)}Garden Shows
    <i style="display:inline-block;width:3px;height:30px;background:#fff;margin-left:-8px"></i></div>${kb}</div>`;
  return libBg() + p
    + '<div class="cap2">07 · New tag: the row turns into the box, the one keyboard under it in the list; Done ticks the new tag</div>';
}

function f08() {
  return bar('Me', { open: 'Movies' }) + `<div class="hero"><div class="bg"></div><div class="fade"></div><div class="tb">
    <div class="logo">THE SALT ROAD</div><div class="facts"><span class="age">12</span>· 2023 · 1 h 52 min · Drama, Adventure
    </div><div class="tags"><span>${svg(I.together, 22)}Together</span><span>${svg(I.classic, 22)}Classics</span>
    <span>${svg(I.xmas, 22)}Christmas</span></div><div class="desc">Two brothers walk the old salt road across the moors to
    bring their father home, and find the road remembers more than they do.</div><div class="bts"><span class="f">${svg(I.play,
    22)}Resume · 42 min left</span><span>More</span></div></div></div>
    <div class="cap2">08 · Details: the title's user and tags on one line under the facts; information only (change in More › Tags)</div>`;
}

// ---------- Round 3: library, Home, Search ----------
function f09() {
  const cyc = (on) => `<span style="font-weight:500">${on}</span>`;
  const p = `<div class="pane" style="left:52px;top:180px;width:760px"><div class="note" style="padding-top:4px">OK changes Off ›
    Hide › Only.</div><div class="g">Users</div>${it(av(I.alex), 'Alex', '', `<span style="display:flex;gap:6px">${cyc('Hide')}
    </span>`)}${it(av(I.together), 'Together', '', `<span style="display:flex;gap:6px">${cyc('Hide')}</span>`)}
    <div class="g">Tags</div>${it(ic(I.xmas), 'Christmas', '', `<span style="display:flex;gap:6px">${cyc('Off')}</span>`, true)}
    ${it(ic(I.classic), 'Classics', '', `<span style="display:flex;gap:6px">${cyc('Off')}</span>`)}<div class="line"></div>
    ${it(ic(I.info), 'Me\'s view', 'Alex and Together hidden: from the user, not changed here', '')}</div>`;
  return libBg('Me', -1) + '<div class="dim"></div>' + p
    + '<div class="cap2">09 · Filters: Users and Tags, each Off · Hide · Only; the facts line says how many the view hides</div>';
}

function f10() {
  const tagRows = [{ icon: I.tag, name: 'New titles without a user', line: 'Added since 26 Nov; Tag them opens select mode',
    pill: '8 titles', chev: true, on: true, btns: [['Tag them', I.tag, true]] }, { icon: I.sparkle, name: 'Suggested tags',
    line: 'Titles that look like a tag you use', pill: '3 titles', chev: true, last: true }];
  const body = F.careRows('') + F.hd(I.tag, 'Tags') + tagRows.map(F.crow).join('') + F.scanPart(false);
  return bar('Me').replace('<span>Files</span>', '<span class="open">Files</span>') + F.tabs('Library Care', null)
    .replace('<i>5</i>', '<i>9</i>') + `<div class="list" style="top:212px">${body}</div>`
    + '<div class="cap2">10 · Library Care (whole page): a Tags section after Kept by you</div>';
}

function f11() {
  const names = ['Glass Garden', 'North Window', 'Copper Coast', 'Late Trains', 'Blue Harbour', 'Paper Moon', 'Cold Iron',
    'Salt Road'];
  return bar('Me', { open: 'Movies' }) + `<div class="tbar"><span class="f">${svg(I.tag, 22)}Tag 3 titles</span>
    <span>Select all</span><span>Done</span><span class="facts">Select mode · 3 of 8 ticked</span></div>
    <div class="grid">${names.map((n, k) => `<div class="post${k === 3 ? ' f' : ''}" style="background:${art(k)}">
    <div class="tk${[0, 2, 3].includes(k) ? '' : ' off'}">${[0, 2, 3].includes(k) ? svg(I.check, 24) : ''}</div>
    <div class="nm">${n}</div></div>`).join('')}</div>
    <div class="cap2">11 · Select mode: tick several titles, then Tag 3 titles opens the same Tags list for all of them</div>`;
}

function f12() {
  const r = (n, l, f) => `<div class="r std${f ? ' on' : ''}" style="height:104px"><span class="ic"><span style="width:128px;
    height:72px;border-radius:8px;display:block;background:${art(n.length)};box-shadow:inset 0 0 0 1px #fff"></span></span>
    <span class="t"><b>${n}</b><small>${l}</small></span><i class="ln"></i></div>`;
  const kb = keyboard('n', '').replace('class="kbd"', 'class="kbd" style="left:52px;right:auto;width:760px;top:230px"')
    .replace('<div class="help"></div>', '');
  return bar('Me') + `<div style="position:absolute;left:52px;top:130px;width:760px;height:72px;border-radius:20px;
    background:#24272d;display:flex;align-items:center;gap:16px;padding:0 24px;font-size:30px">${svg(I.search, 28)}garden</div>`
    + kb + `<div style="position:absolute;left:880px;right:110px;top:130px"><div style="display:flex;align-items:center;gap:14px;
    font-size:30px;font-weight:500;margin-bottom:22px">${svg(I.lib, 30)}In Your Library</div>${r('Glass Garden', '2019 · Movie',
    false)}${r('Garden Wars', `2021 · TV show · <span style="display:inline-flex;align-items:center;gap:6px;vertical-align:
    middle">${svg(I.alex, 20)}Alex's, hidden from Me's view</span>`, true)}${r('The Secret Garden', '1993 · Movie', false)}</div>
    <div class="cap2">12 · Search (its own layout) finds everything; a title hidden from the current view says whose it is</div>`;
}

// ---------- Round 4: Guest, Together, seasonal tags, suggestions ----------
function f13() {
  const t = `<div class="toast2">${svg(I.lock, 30)}<span class="tx">You're watching as Guest<small>Files and Settings aren't
    available to Guest.</small></span><i class="b6"><b></b></i></div>`;
  return homeBg('Guest').replace('<span>Settings</span>', '<span style="background:#f4f6fb;color:#0b0d12">Settings</span>') + t
    + '<div class="cap2">13 · Guest: Files and Settings don\'t open; a timed notice, information only (no buttons, not selectable)</div>';
}

function f14() {
  const p = `<div class="dim" style="background:rgba(10,11,13,.6)"></div><div class="pane" style="left:50%;top:50%;
    transform:translate(-50%,-50%);width:860px;padding:30px 0 16px"><div style="padding:0 34px;font-size:34px;font-weight:500">
    Watch without Alex?</div><div class="note" style="padding:10px 34px;font-size:25px;line-height:38px;color:#fff">Alex hasn't
    seen S2 E4 of Northern Lights yet. You're watching Together's show as Me.</div>
    <div class="btns" style="padding:20px 34px 10px"><span class="f">${svg(I.wait, 22)}Wait for Alex</span><span>${svg(I.play,
    22)}Watch now</span><span>${svg(I.together, 22)}We're both here</span></div></div>`;
  return homeBg() + p + '<div class="cap2">14 · A Together show opened alone: Wait (focused) · Watch now · We\'re both here (switches to Together)</div>';
}

function f15() {
  const p = `<div class="pane" style="right:52px;top:110px;width:760px">
    <div style="display:flex;align-items:center;gap:18px;padding:18px 28px 10px"><span style="width:72px;height:72px;
    border-radius:20px;display:flex;align-items:center;justify-content:center;box-shadow:inset 0 0 0 2px #fff">${svg(I.xmas, 40)}
    </span><div><div style="font-size:32px;font-weight:500">Christmas</div><div style="font-size:22px;color:#c9d3e6">24 titles ·
    made by Me</div></div></div>${it(ic(I.name), 'Name', '', `Christmas${chev}`)}${it(ic(I.icon), 'Icon', '',
    `<span class="soft" style="color:#fff">Tree</span>${chev}`)}<div class="g">On Home</div>
    ${it(ic(I.cal), 'Show as a row', '', `<i>${svg('<path d="M15 6l-6 6 6 6"/>', 24)}</i>In season<i>${chev}</i>`, true)}
    ${it(ic(I.cal), 'From', '', `1 Dec${chev}`)}${it(ic(I.cal), 'Until', '', `6 Jan${chev}`)}<div class="line"></div>
    ${it(ic(I.trash), 'Delete Christmas', 'Comes off 24 titles; no videos are deleted', '')}</div>`;
  return homeBg() + '<div class="dim"></div>' + p
    + '<div class="cap2">15 · Edit a tag: name, icon, and a Home row Off · Always · In season (From, Until); Delete apart</div>';
}

function f16() {
  const rows = [['Snowed In', '2024 · Movie · "christmas" in its keywords', 'Christmas'], ['Holly Lane', '2019 · Movie · in the folder Christmas', 'Christmas'],
    ['Garden Wars S3', 'TV show · a new season of Alex\'s show', 'Alex']];
  const r = ([n, l, t], k) => `<div class="r std${k === 0 ? ' on' : ''}${k === 2 ? ' last' : ''}"><span class="ic">${svg(k === 2
    ? I.alex : I.xmas, 34)}</span><span class="t"><b>${n}</b><small>${l}</small></span><span class="rb" style="width:auto">${k === 0
    ? `<span class="f">${svg(I.check, 22)}Add ${t}</span><span>${svg(I.skip, 22)}Skip</span>` : ''}</span><i class="ln"></i></div>`;
  return bar('Me') + `<div class="crumb" style="top:120px"><em>Library Care ›</em>Suggested tags<em style="font-size:24px;
    margin-left:6px">3 titles</em></div><div style="position:absolute;left:52px;right:110px;top:190px">${rows.map(r).join('')}
    <div style="margin-top:30px;font-size:24px;color:#c9d3e6;padding-left:24px">Folder rules you set are applied by themselves;
    these are suggestions, one press each.</div></div>
    <div class="cap2">16 · Suggested tags: Add or Skip, one press each; folder rules apply on their own</div>`;
}

const FRAMES = [['01-user-switcher', f01], ['02-edit-users-and-tags', f02], ['03-edit-a-user', f03], ['04-delete-a-user', f04],
  ['05-long-press-tags', f05], ['06-tags-list', f06], ['07-new-tag', f07], ['08-details-hero-tags', f08],
  ['09-filters', f09], ['10-library-care-tags', f10, 2250], ['11-select-mode', f11], ['12-search-hidden-title', f12],
  ['13-guest-notice', f13], ['14-watch-without-alex', f14], ['15-edit-a-tag', f15], ['16-suggested-tags', f16]];

(async () => {
  const OUT = path.join(__dirname, 'tv');
  fs.mkdirSync(OUT, { recursive: true });
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 } });
  for (const [name, fn, h = 1080] of FRAMES) {
    if (process.argv[2] && !name.startsWith(process.argv[2])) {
      continue;
    }
    await p.setViewportSize({ width: 1920, height: h });
    await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}</style></head><body>
      <div class="screen" style="height:${h}px">${fn()}<div class="border"></div></div>${speckle()}</body></html>`);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: path.join(OUT, `${name}.png`) });
  }
  await b.close();
})();
