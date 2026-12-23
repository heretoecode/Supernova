// AI-list picks v1 (23 Dec 2026, owner asked): 1 Surprise me and tonight rows, 3 "What did they say?",
// 4 Worth upgrading, 5 Playing at its best. (2, gentler HDR subtitles, is drawn in finer-settings-v1.) Made-up titles.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png)
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, sep, pop } = C;
const frames = [];
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2a4f6e', '#0d1a26'], ['#6e2a4a', '#260d19'], ['#3a5a2a', '#121f0d'], ['#5a5a6a', '#1a1a22']];

// ---- 1 Surprise me ----
function movies(focusBtn, dimAll) {
  let h = C.top({ open: 'Movies', third: 'Documentaries', user: 'person' });
  const tb = [['sliders', 'Filters'], ['sort', 'Sort: Date added'], ['order', 'Newest first'], ['grid', 'List view'],
    ['sparkle', 'Surprise me']];
  h += '<div class="a" style="left:52px;top:116px;display:flex;gap:16px">' + tb.map(([i, t]) =>
    `<span class="btn${t === focusBtn ? ' f' : ''}" style="font-weight:400">${sv(i, 26)}${t}</span>`).join('') + '</div>';
  h += '<div class="a soft" style="right:52px;top:116px;height:66px;display:flex;align-items:center;font-size:26px">' +
    '214 titles</div>' + C.pen(194);
  const T = ['Glass Garden', 'North Window', 'Copper Coast', 'Late Trains', 'Blue Harbour', 'Paper Moon', 'Holly Lane',
    'Tenet', 'Snowline', 'Iron Coast', 'Deep Water', 'Slow Harbour'];
  T.forEach((t, i) => {
    h += C.poster({ x: 52 + (i % 6) * 308, y: 218 + Math.floor(i / 6) * 546, t, l2: '1 h 52 min', l3: 'Added 18 Dec', a: A[i % 8] });
  });
  return h + (dimAll ? '<div class="dimall"></div>' : '');
}
const surprisePanel = (f) => '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">Surprise me</div>' +
  '<div class="note" style="padding:0 22px 10px">One title from your library, picked at random from what fits.</div>' +
  mr({ ic: 'eye', t: 'Only unwatched', sw: 'on', f: f === 'unw' }) +
  mr({ ic: 'tag', t: 'Genre', v: 'Any', chev: true }) +
  mr({ ic: 'timer', t: 'Length', step: 'Under 2 hours', f: f === 'len' }) +
  mr({ ic: 'star', t: 'Rated at least', step: '7', f: f === 'rate' }) +
  mr({ ic: 'person', t: 'For', v: 'Me', chev: true }) + sep() +
  '<div style="padding:10px 22px 12px"><span class="btn f" style="background:#F4F6FB;color:#0B0D12">' +
  `${sv('sparkle', 26)}Pick one · 38 fit</span></div>`;
frames.push({ name: '01-surprise-me-choices', html: movies('Surprise me', true) + pop(1868 - 760, 112, 760, surprisePanel('len')) });

// 02 the pick
{
  let h = movies('', true);
  h += pop(360, 150, 1200, '<div style="display:flex;gap:36px;padding:18px">' +
    '<div class="card" style="position:relative;width:420px;height:630px;flex:none;background:linear-gradient(160deg,#2a4f6e,#0d1a26)">' +
    '<div class="edge"></div></div><div style="flex:1;padding-top:10px">' +
    '<div class="soft" style="font-size:24px">Tonight, how about…</div>' +
    '<div style="font-size:56px;font-weight:700;margin-top:10px">Blue Harbour</div>' +
    '<div style="font-size:26px;margin-top:14px;display:flex;align-items:center;gap:12px"><span style="border:1.5px solid #fff;' +
    'border-radius:6px;padding:0 8px;font-size:22px">12</span>2021 · 1 h 48 min · Drama, Mystery · ★ 7.6</div>' +
    '<div style="font-size:26px;line-height:38px;color:#e6e9ef;margin-top:22px">A lighthouse keeper\'s daughter returns ' +
    'to the island the year the lamp goes dark, and finds her father kept more than the light.</div>' +
    '<div class="soft" style="font-size:22px;margin-top:20px">Unwatched · under 2 hours · rated 7 or more · added 3 weeks ago</div>' +
    `<div style="display:flex;gap:16px;margin-top:40px"><span class="btn f">${sv('play', 26)}Play</span>` +
    `<span class="btn art">${sv('refresh', 26)}Another</span><span class="btn art">${sv('info', 26)}Details</span></div>` +
    '<div class="note" style="margin-top:18px">Another never repeats a title this evening. Back returns to Movies.</div></div></div>');
  frames.push({ name: '02-surprise-me-pick', html: h });
}

// 03 Home with tonight rows
{
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Snowed In', age: '12', facts: '2024 · 1 h 38 min · Comedy', desc: 'Stuck in a mountain inn over Christmas.',
    buttons: [{ t: 'Play', ic: 'play' }, { t: 'More', ic: 'list' }], dots: true, a: ['#4a6f86', '#0d1a24'] });
  const rows = [['play', 'Continue Watching', '', ['Tidelands', 'Glass Garden', 'Copper Coast', 'Deep Water'], ['S2 E4', '42 min left', 'S1 E2', '1 h left']],
    ['sparkle', 'Something for Tonight', 'unwatched, under 2 hours, highly rated', ['Blue Harbour', 'Late Trains', 'Paper Moon', 'Snowline'], ['1 h 48 · ★ 7.6', '1 h 41 · ★ 7.3', '1 h 42 · ★ 8.1', '1 h 55 · ★ 7.0']],
    ['timer', 'Under 90 Minutes', 'unwatched', ['Holly Lane', 'North Window', 'Iron Coast', 'Slow Harbour'], ['1 h 25', '1 h 28', '1 h 19', '1 h 22']],
    ['star', 'Hidden Gems', 'rated highly, never opened, in your library over a year', ['Tenet', 'Deep Water', 'Copper Coast', 'Glass Garden'], ['★ 7.9 · added 2023', '★ 7.8 · added 2022', '★ 8.0 · added 2023', '★ 7.7 · added 2021']]];
  let y = 976;
  rows.forEach(([ic, t, ex, ts, ss], r) => {
    h += C.head(52, y, ic, t, ex);
    ts.forEach((ct, i) => { h += C.card({ x: 52 + i * 440, y: y + 64, t: ct, s: ss[i], a: A[(i + r * 2) % 8], f: r === 1 && i === 0, b: r === 0 ? 0.4 : undefined }); });
    y += 64 + 225 + 64;
  });
  frames.push({ name: '03-home-tonight-rows', h: y, html: h });
}

// ---- Player helpers ----
function film(extra) {
  return '<div class="a" style="inset:0;background:radial-gradient(ellipse at 60% 40%,#3d5a6e,#0a1016 75%)"></div>' +
    '<div class="a" style="left:0;right:0;bottom:0;height:520px;background:linear-gradient(transparent,rgba(0,0,0,.85))"></div>' + extra;
}
const sub = (y, t) => `<div class="a" style="left:0;right:0;top:${y}px;text-align:center;font-size:40px;font-weight:500;` +
  `text-shadow:0 0 4px #000,0 0 4px #000,0 2px 6px #000">${t}</div>`;

// 04 "What did they say?"
{
  let h = film(sub(940, 'You left the boat untied. Again.'));
  h += '<div class="a" style="left:50%;top:60px;transform:translateX(-50%);height:66px;padding:0 26px;border-radius:33px;' +
    'background:rgba(22,24,28,.92);border:1.5px solid rgba(255,255,255,.7);display:flex;align-items:center;gap:14px;font-size:27px">' +
    `${sv('restart', 28)}Back 10 s · subtitles on until 42:10</div>`;
  frames.push({ name: '04-what-did-they-say', html: h });
}

// ---- 4 Worth upgrading ----
function care(inner, H) {
  let h = C.top({ open: 'Files', third: 'Documentaries', user: 'person' });
  h += C.tabRow([['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care'], ['books', 'Your Library']],
    'Library Care', `Scan library${sv('refresh', 28)}`);
  h += '<div class="a soft" style="left:52px;top:226px;font-size:26px">Library Care › <b style="color:#fff;font-weight:500">' +
    'Worth Upgrading</b> · 23 titles</div>';
  return h + inner;
}
{
  const rows = [
    ['Glass Garden', '2019 · Film · 720p, 1.8 Mb/s · stereo only', 'Low quality', A[0], true],
    ['Copper Coast', 'TV show · Season 1 · 480p DVD copies · AVI files', 'Old format', A[6]],
    ['Late Trains', '2022 · Film · 1080p · no surround track', 'Stereo only', A[5]],
    ['Paper Moon', '1973 · Film · 1080p, 2.1 Mb/s · blocky in dark scenes', 'Low bitrate', A[3]],
    ['North Window', 'TV show · Season 2 · 720p while Season 1 is 1080p', 'Mixed quality', A[2]]];
  let inner = C.head(52, 290, 'rise', 'Worth a Better Copy', 'worst first');
  let y = 354;
  rows.forEach(([t, s, p, a, f], i) => {
    inner += C.prow({ y, thumb: a, t, s, pill: p, f, tw: 560, btns: f ? [['search', 'Find a better copy'], ['skip', 'Keep this one']] : undefined,
      line: !f && i < rows.length - 1 });
    y += 128;
  });
  inner += `<div class="a soft" style="left:80px;top:${y + 24}px;font-size:24px;width:1700px;line-height:34px">Find a better copy asks ` +
    'Radarr (films) or Sonarr (shows) to search for an upgrade; the new copy replaces the old one when it arrives, and your ' +
    'progress carries over. Keep this one hides it from this list.</div>';
  frames.push({ name: '05-worth-upgrading', h: y + 140, html: care(inner) });
}
{
  const rows = [
    ['Glass Garden', '2019 · Film · Radarr found a 1080p copy, 5.1 surround · downloading', 'Downloading 31%', A[0], 0.31],
    ['Copper Coast', 'TV show · Season 1 · 480p DVD copies · AVI files', 'Old format', A[6], undefined, true]];
  let inner = C.head(52, 290, 'rise', 'Worth a Better Copy', 'worst first');
  let y = 354;
  rows.forEach(([t, s, p, a, bar, f]) => {
    inner += C.prow({ y, thumb: a, t, s, pill: p, bar, f, tw: 560, btns: f ? [['search', 'Find a better copy'], ['skip', 'Keep this one']] : undefined });
    y += 128 + (bar !== undefined ? 16 : 0);
  });
  inner += C.undo(1080, 'search', 'Radarr is searching for Glass Garden', 'It shows here as it downloads; the old copy stays until the new one arrives.');
  frames.push({ name: '06-worth-upgrading-searching', html: care(inner) });
}

// ---- 5 Playing at its best? ----
function bestPanel(ok) {
  const line = (ic, t, v, warn) => mr({ ic, t, v: `<span style="${warn ? 'color:#ff9a8a' : ''}">${v}</span>` });
  const head = ok ?
    `<div style="display:flex;align-items:center;gap:16px;padding:16px 22px 6px">${sv('checkc', 40)}<div><div style="font-size:32px;font-weight:500">All good</div>` +
      '<div class="note">Picture and sound are reaching your TV and amplifier as they are in the file.</div></div></div>' :
    `<div style="display:flex;align-items:center;gap:16px;padding:16px 22px 6px;color:#ff9a8a">${sv('warn', 40)}<div><div style="font-size:32px;font-weight:500;color:#fff">One thing to fix</div>` +
      '<div class="note">The TV is showing this 24 fps film at 60 Hz, so movement judders. Turn on Automatic refresh rate.</div></div></div>' +
      `<div style="padding:4px 22px 10px"><span class="btn f" style="background:#F4F6FB;color:#0B0D12">${sv('gear', 26)}Turn it on</span></div>`;
  return head + gh('Picture') +
    line('image', 'Video', '4K · HEVC · Dolby Vision 8.1') +
    line('monitor', 'Frame rate', ok ? '23.976 fps · TV at 23.976 Hz' : '23.976 fps · TV at 60 Hz', !ok) +
    line('sparkle', 'Decoder', 'Hardware') +
    line('gauge', 'Dropped frames', ok ? 'None' : '212 in 10 min', !ok) + gh('Sound') +
    line('vol', 'Audio', 'TrueHD Atmos 7.1') +
    line('vol', 'To the amplifier', 'Untouched (passthrough)') + gh('Connection') +
    line('wifi', 'Seedbox', '18 MB/s · film needs 7 MB/s') +
    line('layers', 'Buffer', '42 s ahead');
}
frames.push({ name: '07-playing-at-its-best-all-good', html: film('') + pop(1868 - 780, 52, 780, bestPanel(true)) });
frames.push({ name: '08-playing-at-its-best-problem', html: film('') + pop(1868 - 780, 52, 780, bestPanel(false)) });

C.render(`${__dirname}/tv`, frames).then(() => console.log('picks done'));
