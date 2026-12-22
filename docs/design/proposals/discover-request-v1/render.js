// Discover and request (Seerr), person pages, Coming to Your Library, Settings › Services › Requests.
// 22 Dec 2026, owner asked. Made-up names. Run: FONT_DIR=… node render.js, writes tv/*.png
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, sep, pop } = C;
const frames = [];
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2a4f6e', '#0d1a26'], ['#6e2a4a', '#260d19'], ['#3a5a2a', '#121f0d'], ['#5a5a6a', '#1a1a22']];
const soft = '#C9D3E6';
const dimArt = 'filter:grayscale(.85) brightness(.55)';

// ---- Search: left side as approved (field, keyboard, tips) ----
function searchLeft(text) {
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  h += `<div class="field" style="left:52px;top:144px;width:714px;height:75px">${sv('search', 30)}` +
    (text ? `<span>${text}<span class="caret"></span></span>` :
      '<span style="color:#8f97a6"><span class="caret" style="margin:0 3px 0 0"></span>Movies, TV shows, people…</span>') +
    '</div>';
  const k = C.kb(52, 249, 714, '');
  h += k.html;
  const ty = 249 + k.h + 48;
  h += C.head(52, ty, 'info', 'What you can search');
  [['film', 'Titles', 'in your library, and not yet in it'], ['person', 'People', 'actors, directors and writers'],
    ['tag', 'Genres', 'e.g. "comedy"'], ['cal', 'Years', 'e.g. "1994" or "1990s"']].forEach(([i, b, s], n) => {
    h += `<div class="a" style="left:74px;top:${ty + 62 + n * 52}px;display:flex;align-items:center;gap:22px;font-size:24px">` +
      `${sv(i, 26)}<b style="width:120px;font-weight:500">${b}</b><span class="soft">${s}</span></div>`;
  });
  return h;
}
const R = 830;
const RW = 1038;
function res(y, o) {
  const f = o.f;
  return `<div class="a" style="left:${f ? R - 14 : R}px;width:${f ? RW + 28 : RW}px;top:${y}px;height:100px;display:flex;` +
    `align-items:center;gap:24px;border-radius:16px;${f ? 'background:#F4F6FB;color:#0B0D12;padding:0 14px' : ''}">` +
    `<div style="width:128px;height:72px;border-radius:8px;flex:none;background:linear-gradient(135deg,${o.a[0]},${o.a[1]});` +
    `box-shadow:inset 0 0 0 1px #fff"></div><div style="flex:1;min-width:0"><div style="font-size:30px">${o.t}</div>` +
    `<div style="font-size:23px;margin-top:6px;color:${f ? '#3b4250' : soft}">${o.s}</div></div>` +
    (o.pill ? `<span class="pill" style="${f ? 'box-shadow:inset 0 0 0 1.5px #0B0D12' : ''}">${o.pill}</span>` : '') +
    '</div>' + (o.line ? `<div class="a" style="left:${R}px;top:${y + 104}px;width:${RW}px;height:1px;` +
    'background:rgba(255,255,255,.12)"></div>' : '');
}
const st = {
  req: `${sv('plus', 22)}Request`,
  reqd: `${sv('clock', 22)}Requested`,
  pend: `${sv('lock', 22)}Waiting for approval`,
  dl: (p) => `${sv('down', 22)}Downloading ${p}%`,
  lib: `${sv('check', 22)}In your library`,
  soon: (d) => `${sv('cal', 22)}Out ${d}`,
};

// 01 Search results: In Your Library, then Not in Your Library with Seerr's state in each pill
{
  let h = searchLeft('iron');
  h += C.head(R, 163, 'books', 'In Your Library', '2 titles');
  h += res(226, { t: '<b>Iron</b> Coast', s: '2019 · Movie · 1 h 52 min', a: A[3], line: true });
  h += res(334, { t: 'The <b>Iron</b> Garden', s: '2022 · TV show · Seasons 1–2 of 3', a: A[1],
    pill: `${sv('plus', 22)}Season 3 not in library` });
  h += C.head(R, 502, 'cloud', 'Not in Your Library', 'through Seerr');
  h += res(565, { t: '<b>Iron</b> Harbour', s: '2024 · Movie · thriller · ★ 7.4', a: A[4], pill: st.req, f: true });
  h += res(673, { t: 'Rust and <b>Iron</b>', s: '2021 · TV show · 2 seasons', a: A[0], pill: st.dl(43), line: true });
  h += res(781, { t: 'The <b>Iron</b> Bell', s: '2023 · Movie · drama', a: A[7], pill: st.pend, line: true });
  h += res(889, { t: '<b>Iron</b> Saints', s: '2027 · Movie · not released yet', a: A[5], pill: st.soon('14 Feb'), line: false });
  h += `<div class="a soft" style="left:${R}px;top:1010px;font-size:22px">OK opens the title's page · Request is on its ` +
    'first button</div>';
  frames.push({ name: '01-search-not-in-library', html: h });
}

// 02 Search before typing: Discovery rows, then the approved Genres and People
function mini(x, y, w, t, s, a, o = {}) {
  const hh = Math.round(w * 9 / 16);
  return `<div class="card${o.f ? ' f' : ''}" style="left:${x}px;top:${y}px;width:${w}px;height:${hh}px;` +
    `background:linear-gradient(150deg,${a[0]},${a[1]})"><div class="ft" style="padding:30px 14px 10px;font-size:21px">` +
    `${t}<div style="font-size:17px">${s}</div></div><div class="edge"></div></div>` +
    (o.tag ? `<span class="a" style="left:${x + 10}px;top:${y + 10}px;height:34px;padding:0 12px;border-radius:17px;` +
      `background:rgba(11,13,18,.82);display:flex;align-items:center;gap:6px;font-size:17px;font-weight:500">${o.tag}</span>` : '');
}
{
  let h = searchLeft('');
  const gw = (RW - 3 * 24) / 4;
  const gh2 = Math.round(gw * 9 / 16);
  const rowsD = [
    ['trend', 'Trending This Week', 'from Trakt', [['Iron Harbour', '2024 · Movie', A[4], { f: true }],
      ['Slow Harbour', '2025 · TV show', A[1], { tag: `${sv('check', 16)}In library` }],
      ['Paper Lanterns', '2024 · Movie', A[3]], ['North Window', '2025 · TV show', A[2], { tag: `${sv('down', 16)}43%` }]]],
    ['star', 'Popular', 'on TMDB', [['Glass Garden', '2019 · Movie', A[0], { tag: `${sv('check', 16)}In library` }],
      ['Copper Coast', '2023 · TV show', A[6]], ['Late Trains', '2022 · Movie', A[5]], ['Blue Hour', '2024 · Movie', A[7]]]],
    ['cal', 'Coming Soon', 'films and new seasons', [['Iron Saints', 'Film · 14 Feb', A[5]],
      ['The Iron Garden', 'Season 3 · 2 Mar', A[1], { tag: `${sv('clock', 16)}Requested` }],
      ['Snowline', 'Film · 21 Mar', A[4]], ['Harbour Lights', 'Season 4 · April', A[2]]]]];
  let y = 163;
  rowsD.forEach(([ic, t, ex, cards], ri) => {
    h += C.head(R, y, ic, t, ex);
    cards.forEach(([ct, cs, a, o], i) => { h += mini(R + i * (gw + 24), y + 62, gw, ct, cs, a, o || {}); });
    y += 62 + gh2 + 64;
  });
  h += C.head(R, y, 'tag', 'Genres in Your Library');
  ['Drama', 'Crime', 'Mystery', 'Comedy'].forEach((g, i) => { h += mini(R + i * (gw + 24), y + 62, gw, g, '', A[i + 2]); });
  y += 62 + gh2 + 64;
  h += C.head(R, y, 'person', 'People in Your Library');
  const pw = (RW - 6 * 24) / 7;
  ['AM', 'TL', 'IO', 'JR', 'ME', 'LM', 'FD'].forEach((p, i) => {
    h += `<div class="card" style="left:${R + i * (pw + 24)}px;top:${y + 62}px;width:${pw}px;height:${pw * 1.5}px;` +
      `background:#2a2d33;display:flex;align-items:center;justify-content:center;font-size:36px;color:#cfd3da">${p}` +
      '<div class="edge"></div></div>';
  });
  const H = y + 62 + pw * 1.5 + 60;
  frames.push({ name: '02-search-landing-discover', h: Math.ceil(H), html: h });
}

// Details hero for a title that isn't in the library
const notIn = `<span class="pill" style="height:40px;font-size:20px">${sv('cloud', 20)}Not in your library</span>`;
function detailsTabs(y, open, tabs) {
  return `<div class="a" style="left:52px;top:${y}px;display:flex;gap:16px;font-size:28px">` + tabs.map(([i, t]) =>
    `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;position:relative;` +
    `color:${t === open ? '#fff' : '#9AA4B6'}">${sv(i, 26)}${t}${t === open ? '<span style="position:absolute;left:22px;' +
      'right:22px;top:56px;height:3px;border-radius:2px;background:rgba(255,255,255,.45)"></span>' : ''}</span>`).join('') +
    '</div>' + C.pen(y + 78);
}
const filmTabs = [['info', 'Details'], ['person', 'Cast & Crew'], ['layers', 'More Like This']];
{
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Iron Harbour', age: '15', facts: '2024 · 1 h 58 min · Thriller, Crime · ★ 7.4 TMDB',
    extra: notIn,
    desc: 'A harbour master finds a cargo that isn\'t on any list, and a town that would rather she hadn\'t.',
    buttons: [{ t: 'Request', ic: 'plus', f: true }, { t: 'Trailer', ic: 'play' }, { t: 'More', ic: 'list' }],
    a: ['#2a4f6e', '#0d1a26'] });
  h += detailsTabs(960, 'Details', filmTabs);
  frames.push({ name: '03-details-not-in-library', html: h });
}

// 04 Request a show: choose seasons (side panel, RULES §11)
{
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Rust and Iron', age: '15', facts: '2021 · TV show · 3 seasons · Drama', extra: notIn,
    desc: 'Two brothers inherit a failing shipyard, and the debts that came with it.',
    buttons: [{ t: 'Request', ic: 'plus', f: true }, { t: 'Trailer', ic: 'play' }, { t: 'More', ic: 'list' }],
    a: ['#7a3a2a', '#2a1410'] });
  h += '<div class="dimall"></div>';
  h += pop(1868 - 760, 112, 760, '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">Request Rust and Iron</div>' +
    '<div class="note" style="padding:0 22px 10px">Sent to Seerr, which passes it to Sonarr. It appears in your library ' +
    'by itself.</div>' + gh('Seasons') +
    mr({ ic: 'sel', t: 'All seasons', s: 'And new seasons as they come out', tickSlot: true }) +
    mr({ ic: 'tv', t: 'Season 1', s: '8 episodes · 2021', tick: true }) +
    mr({ ic: 'tv', t: 'Season 2', s: '8 episodes · 2023', tick: true, f: true }) +
    mr({ ic: 'tv', t: 'Season 3', s: '6 episodes · 2025', tickSlot: true }) + sep() +
    mr({ ic: 'person', t: 'Request as', v: 'Me', chev: true }) +
    '<div style="display:flex;gap:16px;padding:14px 22px 10px"><span class="btn" style="box-shadow:inset 0 0 0 1.5px ' +
    `rgba(255,255,255,.7)">${sv('check', 26)}Request 2 seasons</span><span class="btn">${sv('x', 26)}Cancel</span></div>`);
  frames.push({ name: '04-request-seasons', html: h });
}

// 05 After the request: the first button shows Seerr's state; downloading shows its progress
{
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  const bar = '<span class="pill" style="height:40px;font-size:20px">' + `${sv('down', 20)}Downloading · 43%</span>`;
  h += C.hero({ logo: 'Rust and Iron', age: '15', facts: '2021 · TV show · 3 seasons · Drama', extra: bar,
    desc: 'Two brothers inherit a failing shipyard, and the debts that came with it.',
    buttons: [{ t: 'Season 1 · 43% · about 20 min', ic: 'down', f: true }, { t: 'Trailer', ic: 'play' }, { t: 'More', ic: 'list' }],
    a: ['#7a3a2a', '#2a1410'] });
  h += detailsTabs(960, 'Episodes', [['tv', 'Episodes'], ['info', 'Details'], ['person', 'Cast & Crew'],
    ['layers', 'More Like This']]);
  h += C.undo(1080, 'check', 'Requested: Seasons 1 and 2', 'Seerr has passed it to Sonarr. You can carry on watching.');
  frames.push({ name: '05-requested-state', html: h });
}

// 06 TV gaps: a show in the library with missing episodes and a missing season
{
  let h = C.top({ open: 'TV Shows', third: 'Documentaries', user: 'person' });
  h += detailsTabs(116, 'Episodes', [['tv', 'Episodes'], ['info', 'Details'], ['person', 'Cast & Crew'],
    ['layers', 'More Like This']]);
  h += C.head(52, 254, 'tv', 'Season 1', '6 of 6 episodes');
  for (let i = 0; i < 4; i++) h += C.card({ x: 52 + i * 440, y: 318, t: `E${i + 1} · Episode ${i + 1}`, s: '52 min', a: A[1], b: i < 2 ? 'done' : undefined });
  h += C.head(52, 618, 'tv', 'Season 2', '3 of 8 episodes in your library');
  for (let i = 0; i < 4; i++) {
    const miss = i >= 3;
    h += `<div style="${miss ? dimArt : ''}">` + C.card({ x: 52 + i * 440, y: 682, t: `E${i + 1} · ${miss ? 'Not in your library' : 'Episode ' + (i + 1)}`,
      s: miss ? 'Aired 14 Nov' : '49 min', a: A[1] }) + '</div>';
  }
  h += C.prow({ y: 940, ic: 'plus', t: 'Request the rest of Season 2', s: 'Episodes 4–8 · Seerr asks Sonarr for what\'s missing',
    pill: st.req, f: true, tw: 980 });
  h += C.head(52, 1132, 'tv', 'Season 3', 'not in your library');
  for (let i = 0; i < 4; i++) {
    h += `<div style="${dimArt}">` + C.card({ x: 52 + i * 440, y: 1196, t: `E${i + 1}`, s: '2025', a: A[1] }) + '</div>';
  }
  h += C.prow({ y: 1454, ic: 'plus', t: 'Request Season 3', s: '6 episodes · 2025', pill: st.req, tw: 980 });
  frames.push({ name: '06-tv-gaps', h: 1640, html: h });
}

// 07 Film collections on More Like This: owned films open, missing ones carry their state
{
  let h = C.top({ open: 'Movies', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Iron Coast', age: '12', facts: '2019 · 1 h 52 min · Action · ★ 7.1',
    desc: 'The first of the Iron Coast films.', buttons: [{ t: 'Play', ic: 'play' }, { t: 'More', ic: 'list' }],
    a: ['#7a6128', '#2a210d'] });
  h += detailsTabs(960, 'More Like This', filmTabs);
  h += C.head(52, 1098, 'layers', 'In This Collection', 'The Iron Coast Collection · 2 of 4 in your library');
  const col = [['Iron Coast', '2019 · in your library', false], ['Iron Coast II', '2021 · in your library', false],
    ['Iron Coast: Tides', '2023 · not in your library', true, true], ['Iron Coast: Final', '2026 · not in your library', true]];
  col.forEach(([t, s, miss, f], i) => {
    h += `<div style="${miss && !f ? dimArt : ''}">` + C.card({ x: 52 + i * 440, y: 1162, t, s, a: A[3], f }) + '</div>';
  });
  h += `<span class="a pill" style="left:${52 + 2 * 440 - 6}px;top:${1162 + 225 + 28}px;background:#F4F6FB;color:#0B0D12">` +
    `${sv('plus', 22)}Request</span>`;
  h += `<span class="a pill" style="left:${52 + 3 * 440 + 10}px;top:${1162 + 225 + 28}px">${sv('clock', 22)}Requested</span>`;
  h += C.head(52, 1530, 'film', 'More Like This');
  for (let i = 0; i < 4; i++) h += C.card({ x: 52 + i * 440, y: 1594, t: ['Late Trains', 'Copper Coast', 'Blue Hour', 'Snowline'][i], s: '', a: A[i + 4] });
  frames.push({ name: '07-collection-row', h: 1880, html: h });
}

// 08 Person page (whole page)
{
  let h = C.top({ open: 'Search', third: 'Documentaries', user: 'person' });
  h += '<div class="a" style="left:52px;top:116px;width:300px;height:450px;border-radius:18px;' +
    'background:linear-gradient(160deg,#6a5a4a,#1a1c20);box-shadow:inset 0 0 0 1px #fff;display:flex;align-items:center;' +
    'justify-content:center;font-size:90px;color:#e8e2d8">AM</div>';
  h += '<div class="a" style="left:400px;top:130px;font-size:64px;font-weight:700">Ada Morrow</div>';
  h += '<div class="a" style="left:400px;top:222px;font-size:27px">Actor · Director · born 3 March 1984 (42)</div>';
  h += '<div class="a" style="left:400px;top:280px;width:1300px;font-size:26px;line-height:38px;color:#e6e9ef">Began on ' +
    'stage before her first film role in Glass Garden; best known for Tidelands, and directed her first film, The ' +
    'Salt Road, in 2022. Twice nominated for a BAFTA.</div>';
  h += '<div class="a" style="left:400px;top:410px;display:flex;gap:16px">' +
    `<span class="btn art">${sv('books', 26)}In your library: 6</span><span class="btn art">${sv('list', 26)}All 31 titles</span>` +
    `<span class="btn art">${sv('trend', 26)}Trakt</span></div>`;
  h += `<div class="a soft" style="left:400px;top:500px;font-size:22px">Biography and filmography from TMDB</div>`;
  let y = 640;
  h += C.head(52, y, 'books', 'In Your Library', '6 titles');
  ['Glass Garden', 'Tidelands', 'The Salt Road', 'Deep Water'].forEach((t, i) => {
    h += C.card({ x: 52 + i * 440, y: y + 64, t, s: ['2019 · as Nell', '2021 · as Mara', '2022 · director', '2020 · as Ruth'][i], a: A[i] });
  });
  y += 64 + 225 + 64;
  h += C.head(52, y, 'star', 'Known For');
  [['Tidelands', 'In your library', A[1], ''], ['Iron Harbour', '2024 · as Kit', A[4], 'Request'],
    ['North Window', '2025 · as June', A[2], 'Downloading 43%'], ['Paper Lanterns', '2016 · as Ivy', A[3], 'Request']].forEach(([t, s, a, p], i) => {
    h += `<div style="${p === 'Request' ? 'filter:saturate(.6)' : ''}">` + C.card({ x: 52 + i * 440, y: y + 64, t, s, a, f: i === 1 }) + '</div>';
    if (p) h += `<span class="a pill" style="left:${52 + i * 440 + 14}px;top:${y + 64 + 14}px;background:rgba(11,13,18,.82);` +
      `height:38px;font-size:19px">${p === 'Request' ? sv('plus', 18) : sv('down', 18)}${p}</span>`;
  });
  y += 64 + 225 + 64;
  h += C.head(52, y, 'list', 'All Titles', 'newest first');
  const all = [['Snowline', '2027 · as Elsa · not released yet', st.soon('21 Mar')], ['North Window', '2025 · TV show · as June', st.dl(43)],
    ['Iron Harbour', '2024 · as Kit', st.req], ['The Salt Road', '2022 · director', st.lib], ['Tidelands', '2021 · TV show · as Mara', st.lib],
    ['Deep Water', '2020 · as Ruth', st.lib], ['Glass Garden', '2019 · as Nell', st.lib]];
  y += 64;
  all.forEach(([t, s, p], i) => {
    h += C.prow({ y: y + i * 128, thumb: A[i % 8], t, s, pill: p, line: i < all.length - 1, tw: 900 });
  });
  y += all.length * 128;
  h += `<div class="a soft" style="left:80px;top:${y + 20}px;font-size:24px">and 24 more · OK on a title opens its page; ` +
    'one not in your library has Request first</div>';
  frames.push({ name: '08-person-page', h: y + 100, html: h });
}

// 09 Home: Coming to Your Library row (Sonarr's calendar and what's on its way)
{
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Snowed In', age: '12', facts: '2024 · 1 h 38 min · Comedy, Romance', desc: 'Stuck in a mountain inn over Christmas.',
    buttons: [{ t: 'Play', ic: 'play' }, { t: 'More', ic: 'list' }], dots: true, a: ['#4a6f86', '#0d1a24'] });
  h += C.head(52, 976, 'play', 'Continue Watching');
  for (let i = 0; i < 4; i++) h += C.card({ x: 52 + i * 440, y: 1040, t: ['Tidelands', 'Glass Garden', 'Copper Coast', 'Deep Water'][i], s: ['S2 E4', '42 min left', 'S1 E2', '1 h 2 min left'][i], a: A[i], b: 0.4 });
  h += C.head(52, 1329, 'cal', 'Coming to Your Library');
  const cm = [['Rust and Iron', 'Arriving now · Season 1 · 43%', A[0], 0.43, true], ['The Iron Garden', 'Tonight · S3 E5', A[1]],
    ['Harbour Lights', 'Friday · S4 E1 · new season', A[2]], ['Iron Saints', 'Out 14 Feb · requested', A[5]],
    ['Copper Coast', 'Sun 4 Jan · S2 E2', A[6]]];
  cm.forEach(([t, s, a, b, f], i) => {
    h += `<div style="${b === undefined ? 'filter:saturate(.55) brightness(.85)' : ''}">` +
      C.card({ x: 52 + i * 440, y: 1393, t, s, a, b, f }) + '</div>';
  });
  h += `<div class="a soft" style="left:52px;top:1660px;font-size:24px">Upcoming episodes of shows you have (Sonarr) and ` +
    'what you\'ve requested (Seerr), soonest first. When one arrives it moves to Recently Added.</div>';
  frames.push({ name: '09-home-coming-to-your-library', h: 1730, html: h });
}

// 10 Settings › Services, new Requests group (whole tab)
{
  let h = C.top({ open: 'Settings', third: 'Documentaries', user: 'person' });
  h += C.tabRow([['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
    ['gear', 'System'], ['info', 'About']], 'Services');
  let y = 254;
  const group = (ic, t, rows) => {
    h += C.head(52, y, ic, t);
    y += 62;
    rows.forEach((r, i) => { h += C.prow(Object.assign({ y, line: i < rows.length - 1 && !r.f && !(rows[i + 1] || {}).f, tw: 1000 }, r)); y += r.s ? 128 : 96; });
    y += 64;
  };
  group('cloud', 'Where to Watch', [{ ic: 'tv', t: 'Show where to watch', sw: 'on' },
    { ic: 'pin', t: 'Country', v: 'Canada', chev: true }, { ic: 'list', t: 'Your services', v: '4', chev: true }]);
  group('trend', 'Trakt', [{ ic: 'checkc', t: 'Trakt', s: 'Signed in', chev: true }]);
  group('plus', 'Requests', [
    { ic: 'server', t: 'Seerr', s: 'Connected · requesting as Me', chev: true, f: true },
    { ic: 'search', t: 'Titles not in your library in Search', s: 'With Request; off shows only your library', sw: 'on' },
    { ic: 'sparkle', t: 'Discover on Search', s: 'Trending, Popular and Coming Soon before you type', sw: 'on' },
    { ic: 'tv', t: 'Missing episodes and seasons', s: 'Shown greyed on a show\'s Episodes, with Request', sw: 'on' },
    { ic: 'layers', t: 'Missing films in a collection', s: 'On More Like This, with Request', sw: 'on' }]);
  group('cal', 'Coming to Your Library', [
    { ic: 'server', t: 'Sonarr', s: 'For the calendar of upcoming episodes', q: '', v: 'Not set up', chev: true },
    { ic: 'house', t: 'Row on Home', s: 'Upcoming episodes and what you\'ve requested', sw: 'on' },
    { ic: 'cal', t: 'How far ahead', step: '7 days' }]);
  group('star', 'Ratings', [{ ic: 'key', t: 'OMDb ratings key', v: 'Key saved', chev: true }]);
  frames.push({ name: '10-settings-services-requests', h: y + 20, html: h });
}

// 11 Seerr panel: address, key (the one keyboard), Test, Request as
{
  let h = C.top({ open: 'Settings', third: 'Documentaries', user: 'person' });
  h += C.tabRow([['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
    ['gear', 'System'], ['info', 'About']], 'Services');
  h += '<div class="dimall"></div>';
  h += pop(1868 - 820, 112, 820, '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">Seerr</div>' +
    '<div class="note" style="padding:0 22px 10px">Your Seerr server: requests go to it, and it passes them to Sonarr and ' +
    'Radarr.</div>' +
    mr({ ic: 'link', t: 'Address', s: 'Its web address or Tailscale address, with the port', v: 'requests.example.net', chev: true }) +
    mr({ ic: 'key', t: 'API key', s: 'Seerr › Settings › General › API key', v: '••••••••3f9a', chev: true }) +
    mr({ ic: 'refresh', t: 'Test', s: 'Connected · Seerr 2.4 · 3 users', v: sv('checkc', 28), f: true }) + sep() +
    mr({ ic: 'person', t: 'Request as', s: 'Seerr\'s user the requests are sent as', v: 'Me', chev: true }) +
    mr({ ic: 'check', t: 'Ask before requesting', s: 'One more OK, showing what will be requested', sw: 'off' }) + sep() +
    mr({ ic: 'bin', t: 'Disconnect Seerr' }));
  h += pop(1868 - 820, 820, 820, '<div class="note" style="padding:10px 22px">Address and key are typed with the usual keyboard ' +
    '(or pasted from the phone app). The key is never shown in full and never goes in a backup or a diagnostics report.</div>');
  frames.push({ name: '11-seerr-panel', html: h });
}

// 12 Files › Your Library › Your Requests
{
  let h = C.top({ open: 'Files', third: 'Documentaries', user: 'person' });
  h += C.tabRow([['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care'], ['books', 'Your Library']],
    'Your Library', `Scan library${sv('refresh', 28)}`);
  h += '<div class="a soft" style="left:52px;top:226px;font-size:26px">Your Library › <b style="color:#fff;font-weight:500">' +
    'Your Requests</b> · 4 on their way · from Seerr</div>';
  h += C.head(52, 300, 'down', 'On Their Way');
  const rq = [['Rust and Iron', 'Seasons 1–2 · requested 22 Dec by Me', st.dl(43), A[0], 0.43, true],
    ['The Iron Bell', 'Film · requested 21 Dec by Alex', st.pend, A[7]],
    ['The Iron Garden', 'Season 3 · requested 20 Dec by Me · airs weekly', st.reqd, A[1]],
    ['Iron Saints', 'Film · requested 18 Dec by Me', st.soon('14 Feb'), A[5]]];
  let y = 364;
  rq.forEach(([t, s, p, a, bar, f], i) => {
    h += C.prow({ y, thumb: a, t, s, pill: p, bar, f, tw: 900, btns: f ? [['x', 'Cancel request']] : undefined,
      line: !f && i < rq.length - 1 && !(rq[i + 1] || [])[5] });
    y += 128 + (bar !== undefined ? 16 : 0);
  });
  y += 64;
  h += C.head(52, y, 'check', 'Arrived', 'last 30 days');
  y += 64;
  [['Glass Garden', 'Film · arrived 15 Dec', st.lib, A[3]], ['Copper Coast', 'Season 2 · arrived 9 Dec', st.lib, A[6]]].forEach(([t, s, p, a], i) => {
    h += C.prow({ y, thumb: a, t, s, pill: p, tw: 900, line: i === 0 });
    y += 128;
  });
  frames.push({ name: '12-your-requests', h: y + 60, html: h });
}

C.render(`${__dirname}/tv`, frames).then(() => console.log('discover done'));
