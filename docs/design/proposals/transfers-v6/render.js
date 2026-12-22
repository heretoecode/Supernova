// Media Transfers v6 (22 Dec 2026): the 16 Nov design (transfers-settings v2–v5, docs/0.158/MEDIA_TRANSFERS.md)
// redrawn on RULES.md as of 22 Dec 2026, with the whole flow: where a copy starts, the Transfers tab, Needs your OK,
// Boost, Play during a boost, Bring new episodes.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png, one picture per frame)
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, sep, pop, prow } = C;
const A = [['#3c5a6e', '#101a22'], ['#6e5a3c', '#221a10'], ['#4d3a6e', '#191326'], ['#2f5a46', '#0f1f18'],
  ['#6e2f55', '#24101c']];
const FILES_TABS = (badge) => [['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care', 3],
  ['down', 'Transfers', badge], ['books', 'Your Library']];
const scan = `Scan library${sv('refresh', 26)}`;
const frames = [];

// 01 Starting a copy: Files › Connections › Put.io › TV Shows › Marshals › Season 1, Menu on an episode.
{
  let h = C.top({ open: 'Files', third: 'Documentaries' });
  h += C.tabRow(FILES_TABS(0), 'Connections', scan);
  h += '<div class="a soft" style="left:52px;top:226px;font-size:26px">Put.io › TV Shows › Marshals › ' +
    '<b style="color:#fff;font-weight:500">Season 1</b></div>';
  const eps = [['Marshals S1 E4', '2025 · 2.0 GB', 'In library'], ['Marshals S1 E5', '2025 · 2.1 GB', 'In library'],
    ['Marshals S1 E6', '2025 · 2.2 GB', 'In library'], ['Marshals S1 E7', '2025 · 1.9 GB', 'In library']];
  eps.forEach(([t, s, p], i) => {
    h += prow({ y: 286 + i * 128, ic: 'film', t, s, pill: p, tw: 600, f: i === 1, line: i !== 0 && i !== 1 && i < 3 });
  });
  h += pop(1040, 300, 600, mr({ ic: 'play', t: 'Play', tickSlot: true }) + mr({ ic: 'info', t: 'Details', tickSlot: true }) +
    mr({ ic: 'checkc', t: 'Mark as watched', tickSlot: true }) +
    mr({ ic: 'down', t: 'Copy to this device', s: 'To This device › TV Shows · 2.1 GB', tickSlot: true, f: true }) +
    mr({ ic: 'hide', t: 'Exclude', tickSlot: true }) + mr({ ic: 'fix', t: 'Fix match', tickSlot: true }));
  frames.push({ name: '01-copy-to-this-device', html: h });
}

// 02 Pressed: the copy is queued at once; a notice says so (Understood · Undo = cancel the copy).
{
  let h = C.top({ open: 'Files', third: 'Documentaries' });
  h += C.tabRow(FILES_TABS(0), 'Connections', scan);
  h += '<div class="a soft" style="left:52px;top:226px;font-size:26px">Put.io › TV Shows › Marshals › ' +
    '<b style="color:#fff;font-weight:500">Season 1</b></div>';
  const eps = [['Marshals S1 E4', '2025 · 2.0 GB', 'In library'], ['Marshals S1 E5', '2025 · 2.1 GB', 'Copying · 3%'],
    ['Marshals S1 E6', '2025 · 2.2 GB', 'In library'], ['Marshals S1 E7', '2025 · 1.9 GB', 'In library']];
  eps.forEach(([t, s, p], i) => {
    h += prow({ y: 286 + i * 128, ic: 'film', t, s, pill: p, tw: 600, f: i === 1, line: i !== 0 && i !== 1 && i < 3,
      btns: [['play', 'Play'], ['info', 'Details']], bf: -1 });
  });
  h += C.undo(1080, 'down', 'Copying Marshals S1 E5 to this device', 'Follow it in Files › Transfers.');
  frames.push({ name: '02-copy-started', html: h });
}

// The Transfers tab, whole page. o.focus: 'copy' | 'ok' | 'boosted' | 'series'
function transfers(o) {
  let h = C.top({ open: 'Files', third: 'Documentaries', dot: true });
  h += C.tabRow(FILES_TABS(1), 'Transfers', scan);
  let y = 242;
  const sec = (ic, t) => {
    const s = C.head(52, y, ic, t);
    y += 38 + 26;
    return s;
  };
  const row = (r) => {
    const s = prow({ ...r, y, tw: r.tw || 740 });
    y += r.s ? 128 : 96;
    return s;
  };
  h += sec('warn', 'Needs your OK') + row({ thumb: A[1], t: 'Dune: Part Two · 62 GB',
    s: o.focus === 'ok' ? 'Paused: would leave 31 GB free' : 'Paused: would leave 31 GB, under the 10% you keep free',
    pill: 'Needs your OK', f: o.focus === 'ok', tw: o.focus === 'ok' ? 420 : 740,
    btns: [['check', 'Copy anyway'], ['folder', 'Choose another folder'], ['x', 'Cancel']] });
  y += 64;
  const boosted = o.focus === 'boosted';
  h += sec('down', 'Copying now') + row({ thumb: A[0], t: 'Marshals · S1 E5',
    s: boosted ? 'Put.io · 1.4 of 2.1 GB · 67% · boosted until done' :
      'Put.io · 1.4 of 2.1 GB · 67% · slowed while you watch', bar: 0.67, tw: 700,
    f: o.focus === 'copy' || boosted,
    btns: boosted ? [['action', 'Stop boost'], ['pause', 'Pause'], ['x', 'Cancel']] :
      [['action', 'Boost this'], ['action', 'Boost all'], ['pause', 'Pause'], ['x', 'Cancel']] });
  y += 64;
  h += sec('wait', 'Waiting') + row({ thumb: A[2], t: 'Conclave', s: 'From Backup #1 · 4.2 GB · one copy at a time',
    pill: 'Waiting', line: true }) +
    row({ thumb: A[0], t: 'Marshals · S1 E6', s: 'From Put.io · 2.2 GB · new episode', pill: 'Waiting' });
  y += 64;
  h += sec('tv', 'Bringing new episodes') + row({ thumb: A[0], t: 'Marshals',
    s: 'Every new episode, from any connection · last: S1 E6 today', pill: '', f: o.focus === 'series',
    btns: [['x', 'Stop bringing new episodes']] });
  y += 64;
  h += sec('done', 'Finished') + row({ thumb: A[3], t: 'The Salt Road', s: 'Today · 18:02 · 14.8 GB from Seedbox',
    pill: 'Copied and checked', line: true }) +
    row({ thumb: A[4], t: 'Tidelands · S1 E2', s: 'Yesterday · 23:41 · 1.8 GB from Put.io', pill: 'Copied and checked' });
  y += 64;
  h += sec('gauge', 'How copies run') +
    row({ ic: 'drive', t: 'Keep free on this device', s: 'Small overruns are fine; bigger ones wait for your OK',
      step: '10% · 100 GB', line: true }) +
    row({ ic: 'play', t: 'While you watch', s: 'From the network or this device', step: 'Slow down', line: true }) +
    row({ ic: 'moon', t: 'Full speed hours', s: 'Copies run flat out between these times; gently otherwise',
      step: '02:00–07:00', line: true }) +
    row({ ic: 'layers', t: 'Copies at once', s: 'Scans always come first', step: '1' });
  y += 64;
  h += sec('folder', 'Where copies go') +
    row({ ic: 'film', t: 'Movies', s: 'Opens the folder picker', v: 'This device › Movies', chev: true, line: true }) +
    row({ ic: 'tv', t: 'TV Shows', s: 'Opens the folder picker', v: 'This device › TV Shows', chev: true, line: true }) +
    row({ ic: 'bin', t: 'Remove the network copy', s: 'Only once the copy is checked and matched; every copy',
      sw: 'off' });
  return { h, H: y + 80 };
}
{
  const t = transfers({ focus: 'copy' });
  frames.push({ name: '03-transfers-tab', h: t.H, html: t.h });
}
{
  const t = transfers({ focus: 'ok' });
  frames.push({ name: '04-needs-your-ok', h: 1080, html: t.h });
}
{
  const t = transfers({ focus: 'boosted' });
  frames.push({ name: '05-boosted', h: 1080, html: t.h });
}

// 06 Play pressed during a boost: a question about what was just asked for, over Details.
{
  let h = C.top({ open: 'TV Shows', third: 'Documentaries', dot: true });
  h += C.hero({ logo: 'Northern Lights', age: '15', facts: '2024 · 3 seasons · Drama, Mystery',
    desc: 'A lighthouse keeper\'s daughter returns to the island the winter the lights go out, and the village ' +
      'starts keeping secrets again.', buttons: [{ ic: 'play', t: 'Resume S2 E5', f: true }, { t: 'More' }],
    a: ['#3a5a70', '#0b141b'] });
  h += '<div class="dimall"></div>' + pop(470, 330, 980,
    '<div style="padding:16px 18px 6px"><div style="font-size:36px;font-weight:500">Boost is on</div>' +
    '<div style="font-size:26px;margin-top:16px;line-height:36px">Copies are running at full speed, so playback may ' +
    'stutter.</div><div class="note" style="margin-top:6px">Boost picks up again when you stop watching.</div></div>' +
    `<div style="display:flex;gap:16px;padding:22px 4px 6px"><span class="btn f">${sv('gauge', 26)}Slow copies while I ` +
    `watch</span><span class="btn">${sv('action', 26)}Keep boost</span></div>`, '', '22px 22px');
  frames.push({ name: '06-play-during-boost', html: h });
}

// 07 Bring new episodes: Details › More on a series (Files & Media group).
{
  let h = C.top({ open: 'TV Shows', third: 'Documentaries' });
  h += C.hero({ logo: 'Marshals', age: '15', facts: '2025 · 1 season · Western, Drama',
    desc: 'A retired marshal is pulled back into the job when his old partner goes missing on the high plains.',
    buttons: [{ ic: 'play', t: 'Resume S1 E5' }, { t: 'More', f: true }], a: ['#6e5a3c', '#1a140b'] });
  h += pop(560, 130, 660, gh('Playback') + mr({ ic: 'restart', t: 'Restart episode' }) + gh('Library') +
    mr({ ic: 'checkc', t: 'Mark as watched' }) + mr({ ic: 'tag', t: 'Tags', s: 'Me', chev: true }) +
    mr({ ic: 'fix', t: 'Fix match' }) + mr({ ic: 'minus', t: 'Remove from library' }) + gh('Files & Media') +
    mr({ ic: 'down', t: 'Bring new episodes to this device', s: 'Each new episode is copied and checked', f: true }) +
    mr({ ic: 'sub', t: 'Subtitles', chev: true }) + mr({ ic: 'image', t: 'Artwork', chev: true }) +
    mr({ ic: 'bin', t: 'Delete file' }));
  frames.push({ name: '07-bring-new-episodes', html: h });
}

C.render(`${__dirname}/tv`, frames).then(() => console.log('transfers done'));
