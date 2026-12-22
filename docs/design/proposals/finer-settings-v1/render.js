// Finer settings v1 (22 Dec 2026, owner asked: all 25 of docs/design/FINER_SETTINGS.md, F1-F25). Whole Settings tabs
// with the new rows in place, then the screens the new settings change. Made-up titles.
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png)
const C = require('../redraw-0159/common.js');
const { sv, prow, pop, mr } = C;
const TABS = [['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
  ['gear', 'System'], ['info', 'About']];
const frames = [];

function page(tab, groups, focus) {
  let h = C.top({ open: 'Settings', third: 'Documentaries' });
  h += C.tabRow(TABS, tab);
  let y = 242;
  groups.forEach(([ic, t, rows]) => {
    h += C.head(52, y, ic, t);
    y += 64;
    rows.forEach((r, i) => {
      const f = r.k === focus;
      const next = rows[i + 1];
      h += prow({ ...r, y, tw: 1000, f, line: i < rows.length - 1 && !f && !(next && next.k === focus) });
      y += r.s ? 128 : 96;
    });
    y += 64;
  });
  return { h, H: y };
}

// 01 Playback
{
  const p = page('Playback', [
    ['play', 'General', [
      { ic: 'pause', t: 'Hide controls when paused', sw: 'off' },
      { ic: 'image', t: 'Seek preview', step: 'Chapter pictures' },
      { k: 'end', ic: 'clock', t: 'Show end time', s: '"Ends at 22:41" beside the time left', sw: 'on' },
      { ic: 'restart', t: 'Jump back', s: 'Left in the player', step: '10 s' },
      { ic: 'skip', t: 'Jump forward', s: 'Right in the player', step: '30 s' },
      { ic: 'layers', t: 'Which version plays', s: 'For a title with more than one version', step: 'Best for this TV' },
      { ic: 'link', t: 'Open videos in another player', sw: 'off' }]],
    ['clock', 'Resume', [
      { ic: 'play', t: 'When a video was started', step: 'Ask' },
      { ic: 'bookmark', t: 'Remember where you stopped', s: 'On this device and network files', sw: 'on' },
      { k: 'back', ic: 'restart', t: 'Go back a little', s: 'Videos resume 5 seconds earlier', step: '5 s' },
      { ic: 'check', t: 'Counts as watched at', s: 'Then it leaves Continue Watching', step: 'When the credits start' }]],
    ['list', 'Up Next', [
      { ic: 'play', t: 'Play the next episode', s: 'By itself when one ends', sw: 'on' },
      { ic: 'tv', t: 'Up Next card', s: 'The next episode, offered as the credits roll', sw: 'on' },
      { ic: 'timer', t: 'Show it before the end', s: 'When the credits aren\'t known', step: '30 s' }]],
    ['skip', 'Skipping', [
      { ic: 'search', t: 'Look up skip times online', s: 'TheIntroDB and IntroDB, when the file doesn\'t mark its parts', sw: 'on' },
      { ic: 'skip', t: 'Intro', step: 'Skip after 5 s' },
      { ic: 'restart', t: 'Recap', step: 'Show button' },
      { ic: 'film', t: 'Preview', step: 'Skip' },
      { ic: 'skip', t: 'Outro', step: 'Show button' },
      { ic: 'list', t: 'Credits', step: 'Skip when binge-watching' },
      { ic: 'film', t: 'Separate rules for films', s: 'Films get their own Intro … Credits choices', sw: 'off' }]],
    ['image', 'Picture', [
      { ic: 'monitor', t: 'Automatic refresh rate', step: 'Match the video' },
      { k: 'wait', ic: 'pause', t: 'Pause while the TV switches', s: 'So the first seconds aren\'t lost while the TV re-syncs', step: '2 s' },
      { ic: 'image', t: 'Picture format', s: 'A change in the player is remembered for that film or show', step: 'Crop black bars' },
      { ic: 'sparkle', t: 'Dolby Vision', step: 'Automatic' },
      { ic: 'tv', t: 'Projector mode', sw: 'off' },
      { ic: 'gauge', t: 'Video decoder', step: 'Automatic' }]],
    ['wifi', 'Streaming', [{ ic: 'layers', t: 'Stream buffer', step: 'Standard' }]]], 'wait');
  frames.push({ name: '01-playback', h: p.H, html: p.h });
}

// 02 Audio
{
  const p = page('Audio', [
    ['vol', 'Language', [
      { ic: 'list', t: 'Separate for films and TV shows', sw: 'on' },
      { ic: 'film', t: 'Films', v: 'Original language', chev: true },
      { ic: 'tv', t: 'TV shows', v: 'English', chev: true },
      { k: 'comm', ic: 'hide', t: 'Never pick commentary or audio description', s: 'You can still choose them in the player', sw: 'on' }]],
    ['vol', 'Sound', [
      { ic: 'vol', t: 'Surround sound', step: 'Automatic' },
      { ic: 'sparkle', t: 'Virtual surround', sw: 'off' },
      { ic: 'gauge', t: 'Audio decoder', step: 'Automatic' },
      { ic: 'timer', t: 'Automatic audio delay', sw: 'on' }]],
    ['tv', 'TV Show Pages', [
      { ic: 'note', t: 'Theme music', s: 'The show\'s theme tune, softly, while its page is open', step: 'Quiet' }]]], 'comm');
  frames.push({ name: '02-audio', h: p.H, html: p.h });
}

// 03 Subtitles
{
  const p = page('Subtitles', [
    ['sub', 'When To Show', [
      { ic: 'sub', t: 'Show subtitles', s: 'Forced only: signs and lines in another language', step: 'Forced only' },
      { ic: 'list', t: 'Full subtitles when the audio is in your language', sw: 'on' },
      { ic: 'sparkle', t: 'Also translate other languages', sw: 'on' },
      { ic: 'vol', t: 'Subtitles for the hard of hearing', step: 'Either' },
      { ic: 'list', t: 'Separate rules for films and TV shows', sw: 'off' }]],
    ['layers', 'Two Languages', [
      { ic: 'layers', t: 'Second language', s: 'Shown at the same time, smaller', v: 'French', chev: true },
      { ic: 'dn', t: 'Where', step: 'Top of the picture' }]],
    ['search', 'Languages', [
      { ic: 'sub', t: 'Preferred subtitle language', v: 'English', chev: true },
      { ic: 'search', t: 'Languages to search online', v: '2', chev: true }]],
    ['down', 'Downloading', [
      { ic: 'checkc', t: 'OpenSubtitles', v: 'Signed in', chev: true },
      { ic: 'search', t: 'Find subtitles when none are included', sw: 'on' },
      { ic: 'clock', t: 'Have subtitles ready', s: 'Fetched while a video prepares, and for the next two episodes', sw: 'on' }]],
    ['t', 'Default Appearance', [
      { k: 'prev', ic: 'eye', t: 'Preview', s: 'Your style, full screen, over a film', chev: true },
      { ic: 't', t: 'Text size', step: 'Medium' },
      { ic: 'icons', t: 'Text colour', v: 'White', chev: true },
      { ic: 'dn', t: 'Vertical position', step: '8%' },
      { ic: 't', t: 'Outline', sw: 'on' },
      { ic: 'image', t: 'Background', sw: 'off' },
      { ic: 'image', t: 'Use the black bars', sw: 'on' },
      { ic: 'restart', t: 'Move up out of the controls\' way', s: 'Rise while the player\'s controls show', sw: 'on' },
      { ic: 'sparkle', t: 'Gentler in HDR', s: 'About 70% bright with a soft shadow during HDR and Dolby Vision', sw: 'on' },
      { ic: 'pencil', t: 'Use my style for styled subtitles', s: 'Ignore ASS/SSA fonts, colours and positions', sw: 'off' },
      { ic: 't', t: 'Font', v: 'Roboto', chev: true }]]], 'prev');
  frames.push({ name: '03-subtitles', h: p.H, html: p.h });
}

// 04 Library
{
  const p = page('Library', [
    ['books', 'Your Library', [
      { ic: 'sort', t: 'Ignore "The" and "A" when sorting', sw: 'on' },
      { ic: 'hide', t: 'Hide spoilers', s: 'Unwatched episodes\' pictures and descriptions', sw: 'on' },
      { ic: 'star', t: 'Hide ratings until watched', sw: 'off' },
      { ic: 'shield', t: 'Age ratings', s: 'The badge on cards and pages', sw: 'on' },
      { k: 'marks', ic: 'check', t: 'Marks on posters', s: 'Unwatched corner · Watched tick · Episodes left', v: '3 of 3', chev: true }]],
    ['play', 'Home Rows', [
      { ic: 'play', t: 'OK on Continue Watching', step: 'Plays' },
      { ic: 'image', t: 'Continue Watching picture', step: 'Episode still' },
      { ic: 'timer', t: 'Drop titles untouched for', s: 'From Continue Watching only; nothing is deleted', step: '6 months' },
      { ic: 'cal', t: 'Hide watched titles in Recently Added', sw: 'on' }]],
    ['moon', 'Evening Mode', [
      { ic: 'moon', t: 'Evening mode', s: 'Warmer, dimmer pages in the evening; films stay as they are', sw: 'on' },
      { ic: 'clock', t: 'From', step: '21:00' },
      { ic: 'sun', t: 'Until', step: '07:00' },
      { ic: 'gauge', t: 'Strength', step: 'Gentle' }]],
    ['fix', 'Details', [
      { ic: 'search', t: 'Find details automatically', sw: 'on' },
      { ic: 'tvicon', t: 'Details language', v: 'Same as the TV', chev: true },
      { ic: 'list', t: 'Use .nfo files', sw: 'on' }]]], 'marks');
  frames.push({ name: '04-library', h: p.H, html: p.h });
}

// 05 Marks on posters panel
{
  const p = page('Library', [['books', 'Your Library', [
    { ic: 'sort', t: 'Ignore "The" and "A" when sorting', sw: 'on' }]]], '');
  const h = p.h + '<div class="dimall"></div>' + pop(1868 - 760, 112, 760,
    '<div style="padding:14px 22px 6px;font-size:30px;font-weight:500">Marks on posters</div>' +
    mr({ ic: 'tag', t: 'Unwatched corner', s: 'A small white corner on titles not started', sw: 'on', f: true }) +
    mr({ ic: 'check', t: 'Watched tick', s: 'On titles you\'ve finished', sw: 'on' }) +
    mr({ ic: 'tv', t: 'Episodes left', s: 'On shows: how many you haven\'t watched', sw: 'on' }));
  frames.push({ name: '05-marks-on-posters-panel', html: h });
}

// Library posters with the marks
function poster(x, y, t, l2, a, mark) {
  let h = C.poster({ x, y, t, l2, l3: '', a });
  if (mark === 'new') h += `<div class="a" style="left:${x + 276 - 56}px;top:${y}px;width:0;height:0;border-top:56px solid #fff;border-left:56px solid transparent;border-top-right-radius:14px"></div>`;
  if (mark === 'done') h += C.badge(x + 276 - 56, y + 8, 'done');
  if (typeof mark === 'number') h += `<div class="a" style="left:${x + 276 - 62}px;top:${y + 10}px;min-width:48px;height:40px;padding:0 10px;border-radius:20px;background:#fff;color:#000;font-size:22px;font-weight:700;display:flex;align-items:center;justify-content:center">${mark}</div>`;
  return h;
}
{
  let h = C.top({ open: 'TV Shows', third: 'Documentaries' });
  const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#e0c89a', '#9a7a4a'],
    ['#2a4f6e', '#0d1a26'], ['#cfd6dd', '#7a8a96']];
  const T = [['Tidelands', '2 seasons', 4], ['Harbour Lights', '3 seasons', 'done'], ['Copper Coast', '1 season', 'new'],
    ['Paper Moon', '1 season', 'new'], ['North Window', '2 seasons', 12], ['Snowline', '1 season', 'done']];
  T.forEach(([t, l2, m], i) => { h += poster(52 + i * 308, 160, t, l2, A[i], m); });
  frames.push({ name: '06-posters-with-marks', h: 760, html: h });
}

// Player: paused with controls; subtitles risen; two languages; Ends at
function film(extra) {
  return '<div class="a" style="inset:0;background:radial-gradient(ellipse at 60% 40%,#3d5a6e,#0a1016 75%)"></div>' +
    '<div class="a" style="left:0;right:0;bottom:0;height:520px;background:linear-gradient(transparent,rgba(0,0,0,.85))"></div>' + extra;
}
function hud(o = {}) {
  let h = '<div class="a" style="left:96px;top:60px;font-size:40px;font-weight:700">Tidelands</div>' +
    '<div class="a soft" style="left:96px;top:114px;font-size:26px">S2 E4 · The Low Road</div>';
  h += '<div class="a" style="left:96px;top:930px;width:1728px;height:8px;border-radius:4px;background:rgba(255,255,255,.25)">' +
    '<div style="width:62%;height:8px;border-radius:4px;background:#fff"></div></div>';
  h += '<div class="a" style="left:96px;top:956px;font-size:26px">31:12</div>';
  h += `<div class="a" style="right:96px;top:956px;font-size:26px">−19:02${o.ends ? '<span class="soft"> · Ends at 22:41</span>' : ''}</div>`;
  h += '<div class="a" style="left:50%;top:850px;transform:translateX(-50%);display:flex;gap:18px">' +
    `<span class="btn">${sv('restart', 28)}</span><span class="btn f">${sv('play', 28)}</span><span class="btn">${sv('skip', 28)}</span>` +
    `<span class="btn">${sv('sub', 28)}</span><span class="btn">${sv('sliders', 28)}</span></div>`;
  return h;
}
const sub = (y, t, size = 40, op = 1) => `<div class="a" style="left:0;right:0;top:${y}px;text-align:center;font-size:${size}px;` +
  `font-weight:500;color:rgba(255,255,255,${op});text-shadow:0 0 4px #000,0 0 4px #000,0 2px 6px #000">${t}</div>`;
{
  const h = film(sub(200, 'Je ne pensais pas que tu reviendrais.', 30, 0.8) + hud({ ends: true }) +
    sub(740, 'I didn\'t think you\'d come back.'));
  frames.push({ name: '07-player-ends-at-two-languages-risen', html: h });
}
{
  const h = film(sub(70, 'Je ne pensais pas que tu reviendrais.', 30, 0.8) + sub(960, 'I didn\'t think you\'d come back.'));
  frames.push({ name: '08-player-two-languages-playing', html: h });
}
// Credits: Up Next card and the skip button counting down
{
  let h = '<div class="a" style="inset:0;background:#05070a"></div>' +
    '<div class="a" style="left:180px;top:200px;width:700px;font-size:30px;line-height:52px;color:#cfd3da;text-align:center">' +
    'Directed by<br><b style="color:#fff">Mara Ellison</b><br><br>Written by<br><b style="color:#fff">Jonah Reyes</b><br>' +
    '<br>Director of Photography<br><b style="color:#fff">Felix Duarte</b></div>';
  h += '<div class="a" style="left:1068px;top:620px;width:800px;border-radius:24px;border:1.5px solid rgba(255,255,255,.7);' +
    'background:rgba(22,24,28,.97);padding:22px;display:flex;gap:24px">' +
    '<div class="card" style="position:relative;width:320px;height:180px;flex:none;background:linear-gradient(150deg,#2f5a46,#0f1f18)">' +
    '<div class="edge"></div></div><div><div class="soft" style="font-size:22px">Up Next · in 30 s</div>' +
    '<div style="font-size:30px;font-weight:500;margin-top:6px">S2 E5 · Slack Water</div>' +
    '<div class="soft" style="font-size:22px;margin-top:6px">48 min</div>' +
    `<div style="display:flex;gap:14px;margin-top:20px"><span class="btn f">${sv('play', 26)}Play now</span>` +
    '<span class="btn">Keep watching</span></div></div></div>';
  frames.push({ name: '09-up-next-card', html: h });
}
{
  let h = film('') + '<div class="a" style="left:96px;top:60px;font-size:40px;font-weight:700">Tidelands</div>';
  h += '<div class="a" style="right:96px;top:880px;display:flex;align-items:center;gap:14px">' +
    `<span class="btn f" style="position:relative;overflow:hidden">${sv('skip', 26)}Skip intro · 3` +
    '<span style="position:absolute;left:0;bottom:0;height:5px;width:40%;background:#0B0D12"></span></span></div>' +
    '<div class="a soft" style="right:96px;top:964px;font-size:22px">Back keeps the intro</div>';
  frames.push({ name: '10-skip-after-5-seconds', html: h });
}
// Subtitle preview, full screen
{
  let h = film('') + sub(860, 'I didn\'t think you\'d come back.');
  h += pop(52, 52, 620, '<div style="padding:10px 18px 4px;font-size:28px;font-weight:500">Preview</div>' +
    mr({ ic: 't', t: 'Text size', step: 'Medium', f: true }) + mr({ ic: 'dn', t: 'Vertical position', step: '8%' }) +
    mr({ ic: 'sparkle', t: 'As in HDR', s: 'See how Gentler in HDR looks', sw: 'off' }) +
    '<div class="note" style="padding:8px 18px">Up and Down change the setting; Back returns to Settings.</div>');
  frames.push({ name: '11-subtitle-preview', html: h });
}
// Evening mode on Home
{
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Snowed In', age: '12', facts: '2024 · 1 h 38 min · Comedy', desc: 'Stuck in a mountain inn over Christmas.',
    buttons: [{ t: 'Play', ic: 'play', f: true }, { t: 'More', ic: 'list' }], dots: true, a: ['#4a6f86', '#0d1a24'] });
  ['#7a3a2a', '#2f5a46', '#4d3a6e', '#7a6128'].forEach((c, i) => { h += C.card({ x: 52 + i * 440, y: 1000, t: ['Tidelands', 'Glass Garden', 'Copper Coast', 'Deep Water'][i], s: '', a: [c, '#111'] }); });
  h = `<div style="position:absolute;inset:0;filter:sepia(.28) brightness(.8) saturate(1.1)">${h}</div>`;
  frames.push({ name: '12-evening-mode-home', h: 1260, html: h });
}

C.render(`${__dirname}/tv`, frames).then(() => console.log('finer done'));
