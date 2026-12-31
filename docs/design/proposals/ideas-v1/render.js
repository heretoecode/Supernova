// Ideas not yet drawn (31 Dec 2026, owner asked): Space saver, Rate it when it ends, Night mode and clearer dialogue,
// content warnings, deleting through Sonarr / Radarr, Jellyfin watched state, anime metadata, more than one library
// page, subtitle presets, themes, updates, picture in picture. Made-up titles, servers and figures.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png); REVIEW=1 for the review copies.
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, sep, pop } = C;
const frames = [];
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2a4f6e', '#0d1a26'], ['#6e2a4a', '#260d19'], ['#3a5a2a', '#121f0d'], ['#5a5a6a', '#1a1a22']];
const ink = (h) => h.replace(/color:#3b4250/g, 'color:#0B0D12');

// Tabs with the grey box for the open tab (RULES §3, 27 Dec: no underlines).
function tabs(list, open, right = '') {
  const t = list.map(([i, n]) => {
    const o = n === open;
    return `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;border-radius:20px;` +
      `${o ? 'background:rgba(255,255,255,.16);color:rgba(255,255,255,.72)' : 'color:#9AA4B6'}">${sv(i, 26)}${n}</span>`;
  }).join('');
  return `<div class="a" style="left:52px;top:116px;display:flex;gap:16px;font-size:28px">${t}</div>` +
    `<div class="a" style="right:52px;top:116px;height:66px;display:flex;align-items:center;gap:12px;font-size:26px">` +
    `${right}</div>` + C.pen(194);
}
const STABS = [['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
  ['gear', 'System'], ['info', 'About']];
function settings(tab, groups, focus, top) {
  let h = C.top({ open: 'Settings', third: 'Documentaries' }) + tabs(STABS, tab);
  let y = top || 242;
  groups.forEach(([ic, t, rows, extra]) => {
    h += C.head(52, y, ic, t, extra || '');
    y += 64;
    rows.forEach((r, i) => {
      if (r.html) {
        h += r.html(y);
        y += r.h;
        return;
      }
      const f = r.k === focus;
      const next = rows[i + 1];
      h += C.prow({ ...r, y, tw: 1000, f, line: i < rows.length - 1 && !f && !(next && next.k === focus) });
      y += r.s ? 128 : 96;
    });
    y += 64;
  });
  return { h: ink(h), H: y };
}
const chips = (list, on) => list.map((c) => `<span class="pill" style="${c === on ?
  'background:#fff;color:#000;box-shadow:none' : ''}">${c}</span>`).join('<span style="width:12px;display:inline-block"></span>');
function film(extra, a = ['#3d5a6e', '#0a1016']) {
  return `<div class="a" style="inset:0;background:radial-gradient(ellipse at 60% 40%,${a[0]},${a[1]} 75%)"></div>` +
    '<div class="a" style="left:0;right:0;bottom:0;height:520px;background:linear-gradient(transparent,rgba(0,0,0,.85))"></div>' + extra;
}
const subLine = (y, t) => `<div class="a" style="left:0;right:0;top:${y}px;text-align:center;font-size:40px;font-weight:500;` +
  `text-shadow:0 0 4px #000,0 0 4px #000,0 2px 6px #000">${t}</div>`;
const prim = (ic, t) => `<span class="btn f" style="background:#F4F6FB;color:#0B0D12">${sv(ic, 26)}${t}</span>`;

// ---- 01 Space saver: Files › Library Care ----
{
  let h = C.top({ open: 'Files', third: 'Documentaries', user: 'person' });
  h += tabs([['monitor', 'This Device'], ['server', 'Connections'], ['care', 'Library Care'], ['books', 'Your Library']],
    'Library Care', `Scan library${sv('refresh', 28)}`);
  h += '<div class="a soft" style="left:52px;top:226px;font-size:26px">Library Care › <b style="color:#fff;font-weight:500">' +
    'Space Saver</b></div>';
  h += C.head(52, 290, 'drive', 'Space on the Seedbox');
  h += '<div class="a" style="left:80px;top:362px;width:1760px">' +
    '<div style="display:flex;justify-content:space-between;font-size:30px"><span><b style="font-weight:500">1.42 TB</b> used of 2 TB</span>' +
    '<span class="soft">580 GB free · Radarr and Sonarr report it</span></div>' +
    '<div style="margin-top:16px;height:14px;border-radius:7px;background:rgba(255,255,255,.18);position:relative">' +
    '<div style="position:absolute;left:0;top:0;height:14px;width:71%;border-radius:7px;background:#fff"></div>' +
    '<div style="position:absolute;left:58%;top:-6px;width:3px;height:26px;background:#ffb020"></div></div>' +
    '<div class="soft" style="font-size:24px;margin-top:12px">Watched titles take 268 GB of that (the amber mark)</div></div>';
  h += C.head(52, 556, 'done', 'Watched, Still Taking Space', 'biggest first');
  const rows = [['Glass Garden', 'Film · watched 12 Dec · 58 GB · 4K', 'Watched', A[0], true],
    ['Copper Coast', 'TV show · Seasons 1–3 watched · 41 GB', 'Watched', A[6]],
    ['Late Trains', 'Film · watched 3 Nov · 22 GB', 'Watched', A[5]],
    ['North Window', 'TV show · Season 1 watched, Season 2 not started · 19 GB', 'Part watched', A[2]]];
  let y = 620;
  rows.forEach(([t, s, p, a, f], i) => {
    h += C.prow({ y, thumb: a, t, s, pill: p, f, tw: 640, btns: f ? [['bin', 'Remove'], ['skip', 'Keep']] : undefined,
      line: !f && i < rows.length - 1 });
    y += 128;
  });
  h += `<div class="a soft" style="left:80px;top:${y + 24}px;font-size:24px;width:1700px;line-height:34px">Remove deletes ` +
    'the file on the server and tells Radarr or Sonarr to stop looking for it, so it isn\'t fetched again. Keep takes it off ' +
    'this list for good.</div>';
  frames.push({ name: '01-space-saver', h: y + 120, html: ink(h) });
}

// ---- 02 When a film ends: Rate it, and Space saver's offer ----
{
  let h = '<div class="a" style="inset:0;background:#05070a"></div>' +
    '<div class="a" style="left:180px;top:220px;width:700px;font-size:30px;line-height:52px;color:#cfd3da;text-align:center">' +
    'Directed by<br><b style="color:#fff">Mara Ellison</b><br><br>Written by<br><b style="color:#fff">Jonah Reyes</b><br>' +
    '<br>Music by<br><b style="color:#fff">Ines Calder</b></div>';
  const stars = Array.from({ length: 10 }, (_, i) => `<span style="width:58px;height:58px;border-radius:29px;display:inline-flex;` +
    `align-items:center;justify-content:center;font-size:26px;font-weight:500;${i === 7 ? 'background:#F4F6FB;color:#0B0D12' :
      i < 7 ? 'background:rgba(255,255,255,.85);color:#0B0D12' : 'box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.6)'}">${i + 1}</span>`)
    .join('<span style="width:8px;display:inline-block"></span>');
  h += pop(1000, 300, 868, '<div style="padding:10px 14px">' +
    '<div class="soft" style="font-size:24px">You\'ve finished</div>' +
    '<div style="font-size:44px;font-weight:700;margin-top:6px">Blue Harbour</div>' +
    `<div style="display:flex;align-items:center;gap:12px;margin-top:26px;font-size:28px;font-weight:500">${sv('star', 30)}` +
    'How was it?<span class="soft" style="font-weight:400;font-size:24px">· sent to Trakt</span></div>' +
    `<div style="margin-top:18px">${stars}</div>` +
    '<div class="note" style="margin-top:10px">8 · Great. Left and Right to change, OK to send. Back skips it.</div>' +
    '<div class="sep" style="margin:26px 0 22px"></div>' +
    `<div style="display:flex;align-items:center;gap:12px;font-size:28px;font-weight:500">${sv('drive', 30)}Done with it?</div>` +
    '<div class="note" style="margin-top:6px">It takes 31 GB on the Seedbox. Removing it tells Radarr not to fetch it again.</div>' +
    `<div style="display:flex;gap:16px;margin-top:18px"><span class="btn art">${sv('bin', 26)}Remove it</span>` +
    `<span class="btn art">${sv('check', 26)}Keep it</span><span class="btn art">${sv('clock', 26)}Ask in a week</span></div></div>`);
  frames.push({ name: '02-film-ends-rate-and-space', html: h });
}

// ---- 03 Night mode and clearer dialogue: the player's Sound panel ----
{
  const panel = '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">Sound</div>' +
    mr({ ic: 'vol', t: 'Audio track', v: 'English · Dolby Digital 5.1', chev: true }) +
    mr({ ic: 'gauge', t: 'Audio boost', step: 'Off' }) +
    mr({ ic: 'clock', t: 'Audio delay', step: '0 ms' }) + gh('For quiet evenings') +
    mr({ ic: 'moon', t: 'Night mode', s: 'Loud bangs quieter, whispers louder', sw: 'on', f: true }) +
    mr({ ic: 'mic', t: 'Clearer dialogue', s: 'Voices lifted above music and effects', step: 'Medium' }) +
    mr({ ic: 'timer', t: 'Night mode on its own', s: 'Switches on after this time', step: '22:00' }) +
    '<div class="note" style="padding:10px 22px 14px">Night mode works on the sound the Shield decodes. With Atmos or DTS sent ' +
    'untouched to an amplifier, use the amplifier\'s own night setting; the row says so.</div>';
  const h = film(subLine(900, '(whispering) Don\'t wake him. Not yet.')) + pop(1868 - 780, 52, 780, panel);
  frames.push({ name: '03-night-mode-clearer-dialogue', html: ink(h) });
}

// ---- 04 Content warnings as a film starts ----
{
  let h = film('', ['#5a3d2a', '#120a06']);
  h += '<div class="a" style="left:96px;top:72px;display:flex;gap:22px;align-items:flex-start">' +
    '<span style="border:2.5px solid #fff;border-radius:10px;padding:2px 14px;font-size:44px;font-weight:700">15</span>' +
    '<div><div style="font-size:30px;font-weight:500">Strong language · violence · drug use</div>' +
    '<div class="soft" style="font-size:24px;margin-top:6px">Rated by the BBFC · from the film\'s own rating details</div></div></div>';
  h += '<div class="a" style="left:96px;top:196px;width:420px;height:4px;border-radius:2px;background:rgba(255,255,255,.25)">' +
    '<div style="width:60%;height:4px;border-radius:2px;background:#fff"></div></div>';
  frames.push({ name: '04-content-warnings', html: h });
}

// ---- 05 Removing a title: tell Radarr too ----
{
  let h = C.top({ open: 'Movies', third: 'Documentaries', user: 'person' });
  const T = ['Glass Garden', 'North Window', 'Copper Coast', 'Late Trains', 'Blue Harbour', 'Paper Moon'];
  T.forEach((t, i) => { h += C.poster({ x: 52 + i * 308, y: 160, t, l2: '1 h 52 min', l3: 'Added 18 Dec', a: A[i % 8] }); });
  h += '<div class="dimall"></div>';
  h += pop(560, 250, 800, '<div style="padding:10px 14px 4px"><div style="font-size:34px;font-weight:700">Remove Glass Garden?</div>' +
    '<div class="note" style="margin-top:8px;font-size:24px">The file is deleted from the Seedbox. This can\'t be undone ' +
    'after the notice has gone.</div></div>' +
    mr({ ic: 'rise', t: 'Tell Radarr to stop looking for it', s: 'Otherwise Radarr fetches it again', sw: 'on', f: true }) +
    mr({ ic: 'list', t: 'Take it off my Trakt watchlist too', sw: 'off' }) + sep() +
    `<div style="display:flex;gap:16px;padding:12px 14px 10px"><span class="btn art">${sv('bin', 26)}Remove</span>` +
    `<span class="btn art">${sv('x', 26)}Cancel</span></div>`);
  frames.push({ name: '05-remove-tell-radarr', html: ink(h) });
}

// ---- 06 Settings › Services: Sonarr and Radarr, Jellyfin ----
{
  const p = settings('Services', [
    ['rise', 'Sonarr and Radarr', [
      { ic: 'tv', t: 'Sonarr', s: 'Connected · seedbox.example · TV shows', chev: true },
      { ic: 'film', t: 'Radarr', s: 'Connected · seedbox.example · films', chev: true },
      { k: 'tell', ic: 'bin', t: 'When I remove a title', s: 'What Sonarr and Radarr are told', step: 'Stop looking for it' },
      { ic: 'drive', t: 'Space Saver', s: 'Offer to remove what you\'ve watched', step: 'At the end' },
      { ic: 'clock', t: 'Remove watched titles by themselves', s: 'Only titles every user has finished', step: 'Never' }]],
    ['server', 'Jellyfin', [
      { ic: 'server', t: 'Jellyfin', s: 'Connected · seedbox.example', chev: true },
      { ic: 'done', t: 'Share watched with Jellyfin', s: 'Both ways: finished in either, ticked in both', sw: 'on' },
      { ic: 'person', t: 'Jellyfin user for each Supernova user', s: 'Me → alex · Guest → none', chev: true }]]
  ], 'tell');
  frames.push({ name: '06-settings-services-arr-jellyfin', h: p.H, html: p.h });
}

// ---- 07 Settings › Library: anime, library pages ----
{
  const p = settings('Library', [
    ['books', 'Library Pages', [
      { ic: 'reel', t: 'Documentaries', s: 'Your own page · 3 folders · in the top bar', chev: true },
      { ic: 'star', t: 'Kids', s: 'Your own page · tag Kids · in the top bar', chev: true },
      { k: 'add', ic: 'plus', t: 'Add a page', s: 'Up to four of your own, each with its own folders, tags or genres' }]],
    ['flower', 'Anime', [
      { ic: 'search', t: 'Find anime on AniList', s: 'Better names, seasons and pictures for anime than TMDB', sw: 'on' },
      { ic: 'hash', t: 'Episode numbers', s: 'Many anime count episodes straight through', step: 'Seasons' },
      { ic: 't', t: 'Titles', step: 'English' },
      { ic: 'folder', t: 'Which folders are anime', s: 'Anime (seedbox.example)', chev: true }]]
  ], 'add');
  frames.push({ name: '07-settings-library-pages-anime', h: p.H, html: p.h });
}

// ---- 08 Add a page: the panel, then naming it with the one keyboard ----
{
  let h = C.top({ open: 'Settings', third: 'Documentaries' }).replace('Documentaries</span>', 'Documentaries</span><span class="w">Kids</span>');
  h += tabs(STABS, 'Library');
  h += '<div class="dimall"></div>';
  h += pop(1868 - 820, 52, 820, '<div style="padding:14px 22px 4px;font-size:30px;font-weight:500">New Library Page</div>' +
    mr({ ic: 'pencil', t: 'Name', v: 'Anime', chev: true, f: true }) +
    mr({ ic: 'books', t: 'Icon', v: sv('flower', 30), chev: true }) + gh('What it shows') +
    mr({ ic: 'folder', t: 'Folders', v: 'Anime', chev: true }) +
    mr({ ic: 'tag', t: 'Tags', q: 'Any', chev: true }) +
    mr({ ic: 'masks', t: 'Genres', q: 'Any', chev: true }) +
    mr({ ic: 'film', t: 'Films and shows', step: 'Both' }) + gh('Where') +
    mr({ ic: 'monitor', t: 'In the top bar', sw: 'on' }) +
    mr({ ic: 'house', t: 'A row on Home', sw: 'off' }) + sep() +
    `<div style="padding:12px 22px 14px;display:flex;gap:16px">${prim('check', 'Add page')}<span class="btn art">Cancel</span></div>`);
  frames.push({ name: '08-add-a-page-panel', html: ink(h) });
}
{
  let h = C.top({ open: 'Settings', third: 'Documentaries' });
  h += tabs(STABS, 'Library') + '<div class="dimall"></div>';
  const k = C.kb(372, 380, 1176, 't');
  h += pop(352, 200, 1216, '<div style="padding:10px 10px 0"><div class="soft" style="font-size:24px">Name the page</div>' +
    '<div style="margin-top:12px;height:76px;border-radius:16px;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.7);' +
    'display:flex;align-items:center;padding:0 24px;font-size:36px">Anime<span style="width:3px;height:40px;background:#fff;' +
    `margin-left:4px"></span></div><div style="height:${k.h + 30}px"></div></div>`);
  h += `<div class="a" style="inset:0;z-index:60">${k.html}</div>`;
  frames.push({ name: '09-add-a-page-name', html: h });
}

// ---- 10 Settings › Subtitles: presets ----
{
  const preview = (y) => '<div class="a" style="left:52px;top:' + y + 'px;width:1816px;height:300px;border-radius:20px;overflow:hidden;' +
    'background:radial-gradient(ellipse at 60% 40%,#3d5a6e,#0a1016 75%)"><div style="position:absolute;left:0;right:0;bottom:40px;' +
    'text-align:center;font-size:44px;font-weight:500;color:#fff;text-shadow:0 0 4px #000,0 2px 6px #000">' +
    'I didn\'t think you\'d come back.</div><div class="a" style="left:24px;top:20px;font-size:22px;color:#C9D3E6">Preview · Large</div>' +
    '<div class="a" style="inset:0;border-radius:20px;box-shadow:inset 0 0 0 1px #fff"></div></div>';
  const presetRow = (y) => `<div class="a" style="left:52px;top:${y}px;width:1816px;height:128px;border-radius:20px;` +
    'background:#F4F6FB;color:#0B0D12;display:flex;align-items:center;padding:0 28px;gap:28px">' + sv('layers', 32) +
    '<div style="width:520px"><div style="font-size:36px">Style</div><div style="font-size:27px;margin-top:4px">' +
    'A preset sets all the rows below at once</div></div><div style="margin-left:auto">' +
    chips(['Standard', 'Large', 'Gentle for HDR', 'Cinema', 'My own'], 'Large').replace(/class="pill" style=""/g,
      'class="pill" style="box-shadow:inset 0 0 0 1.5px #0B0D12;color:#0B0D12"').replace('background:#fff;color:#000',
      'background:#0B0D12;color:#fff') + '</div></div>';
  const p = settings('Subtitles', [
    ['sub', 'Look', [
      { html: presetRow, h: 128 },
      { ic: 't', t: 'Size', step: 'Large' },
      { ic: 't', t: 'Font', step: 'Roboto Medium' },
      { ic: 'image', t: 'Colour', step: 'White' },
      { ic: 'layers', t: 'Outline and shadow', step: 'Soft shadow' },
      { ic: 'gauge', t: 'Brightness on HDR films', step: '80%' },
      { ic: 'plus', t: 'Save these as a preset', s: 'Becomes My own; change any row and the chip switches to My own' }]],
    ['image', 'Preview', [{ html: preview, h: 300 }]]
  ], 'none');
  frames.push({ name: '10-settings-subtitle-presets', h: p.H, html: p.h });
}

// ---- 11 Settings › System: look and updates ----
{
  const sw = (c, n, on) => `<span style="display:inline-flex;flex-direction:column;align-items:center;gap:8px;margin-left:18px">` +
    `<span style="width:96px;height:56px;border-radius:12px;background:${c};box-shadow:inset 0 0 0 ${on ? '4px #fff' : '1.5px rgba(255,255,255,.5)'}"></span>` +
    `<span style="font-size:22px">${n}</span></span>`;
  const look = (y) => `<div class="a" style="left:52px;top:${y}px;width:1816px;height:150px;display:flex;align-items:center;` +
    `padding:0 28px;gap:28px">${sv('image', 32)}<div style="width:640px"><div style="font-size:36px">Background</div>` +
    '<div style="font-size:27px;margin-top:4px;color:#C9D3E6">Pages only; pictures and the player are never tinted</div></div>' +
    `<div style="margin-left:auto;display:flex">${sw('#16181C', 'Charcoal', true)}${sw('#000', 'Black', false)}` +
    `${sw('#121826', 'Midnight', false)}${sw('#1c1712', 'Warm', false)}</div></div>`;
  const p = settings('System', [
    ['image', 'Look', [
      { html: look, h: 150 },
      { ic: 'sparkle', t: 'Speckle on the background', sw: 'on' },
      { ic: 'moon', t: 'Evening mode', s: 'Warms and dims the pages after a set time (Finer settings F25)', step: '21:00' }]],
    ['refresh', 'Updates', [
      { k: 'chk', ic: 'refresh', t: 'Check for updates', s: 'Supernova 0.162.2 · up to date · checked today 18:40', act: 'Check now' },
      { ic: 'clock', t: 'Look by itself', step: 'Once a day' },
      { ic: 'link', t: 'Where updates come from', s: 'Supernova\'s private release page; Obtainium can use it too', v: 'GitHub' },
      { ic: 'pin', t: 'Install', s: 'Android asks you to confirm each update', step: 'Ask me' }]]
  ], 'chk');
  frames.push({ name: '11-settings-system-look-updates', h: p.H, html: p.h });
}

// ---- 12 Home: an update ready, and picture in picture ----
{
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person', dot: true });
  h += C.hero({ logo: 'Snowed In', age: '12', facts: '2024 · 1 h 38 min · Comedy', desc: 'Stuck in a mountain inn over Christmas.',
    buttons: [{ t: 'Play', ic: 'play', f: true }, { t: 'More', ic: 'list' }], dots: true, a: ['#4a6f86', '#0d1a24'] });
  h += pop(1868 - 700, 112, 700, `<div style="display:flex;gap:18px;padding:10px 12px">${sv('rocket', 40)}<div>` +
    '<div style="font-size:30px;font-weight:500">Supernova 0.163.1 is ready</div>' +
    '<div class="note" style="margin-top:6px">3 fixes and Night mode. Install takes about a minute; what you\'re watching is kept.</div>' +
    `<div style="display:flex;gap:14px;margin-top:16px"><span class="btn art">${sv('down', 26)}Install</span>` +
    `<span class="btn art">${sv('info', 26)}What's new</span><span class="btn art">Later</span></div></div></div>`);
  h += '<div class="a" style="left:1868px;top:560px;transform:translateX(-100%);width:560px;height:315px;border-radius:16px;overflow:hidden;' +
    'background:radial-gradient(ellipse at 60% 40%,#3d5a6e,#0a1016 75%);box-shadow:0 10px 40px rgba(0,0,0,.7),inset 0 0 0 2px #fff">' +
    '<div style="position:absolute;left:16px;bottom:12px;font-size:22px;font-weight:500;text-shadow:0 1px 4px #000">Tidelands · S2 E4</div>' +
    '<div style="position:absolute;left:0;right:0;bottom:0;height:5px;background:rgba(255,255,255,.3)"><div style="width:62%;height:5px;background:#fff"></div></div></div>';
  frames.push({ name: '12-home-update-and-picture-in-picture', html: h });
}

C.render(`${__dirname}/tv`, frames).then(() => console.log('ideas done'));
