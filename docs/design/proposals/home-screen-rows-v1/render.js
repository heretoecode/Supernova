// Supernova on the Shield's home screen v1 (22 Dec 2026, owner asked): Settings › Library gets a group for it; the
// rows picker; Android's own once-per-row question; the Shield's home screen with Supernova's rows and its titles in
// the Shield's Play Next row. Made-up titles. The launcher is drawn plainly (it is Android's, not ours).
// Run: FONT_DIR=<@fontsource/roboto files> node render.js  (writes tv/*.png)
const C = require('../redraw-0159/common.js');
const { sv, prow, pop, mr } = C;
const TABS = [['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['books', 'Library'], ['cloud', 'Services'],
  ['gear', 'System'], ['info', 'About']];
const frames = [];

function library(focus, upTo = 99) {
  let h = C.top({ open: 'Settings', third: 'Documentaries' });
  h += C.tabRow(TABS, 'Library');
  let y = 242;
  const sec = (ic, t) => {
    const s = C.head(52, y, ic, t);
    y += 38 + 26;
    return s;
  };
  const row = (r, line = true) => {
    const s = prow({ ...r, y, tw: 900, f: r.k === focus, line: line && r.k !== focus });
    y += r.s ? 128 : 96;
    return s;
  };
  h += sec('books', 'Your Library') +
    row({ ic: 'sort', t: 'Ignore "The" and "A" when sorting', s: 'Sort titles rebuild by themselves', sw: 'on' }) +
    row({ ic: 'image', t: 'Make thumbnails for network videos', s: 'Pictures for files without artwork', sw: 'off' },
      false);
  y += 64;
  h += sec('fix', 'Details') +
    row({ ic: 'search', t: 'Find details automatically', s: 'Titles, artwork and ratings from TMDB', sw: 'on' }) +
    row({ ic: 'tvicon', t: 'Details language', v: 'Same as the TV', chev: true }) +
    row({ ic: 'list', t: 'Use .nfo files', s: 'Details saved beside your videos come first', sw: 'on' }) +
    row({ ic: 'pencil', t: 'Write .nfo files for new titles', sw: 'off' }) +
    row({ ic: 'archive', t: 'Write .nfo files for the whole library', s: 'About 1,000 files', act: 'Write' }, false);
  y += 64;
  h += sec('sparkle', 'Home Hero') +
    row({ ic: 'cal', t: 'Recently added', sw: 'on' }) +
    row({ ic: 'trend', t: 'Trending on Trakt', sw: 'on' }) +
    row({ ic: 'star', t: 'Popular on Trakt', sw: 'off' }) +
    row({ ic: 'heart', t: 'Because you watched', sw: 'on' }) +
    row({ ic: 'timer', t: 'Change every', s: 'Titles you\'ve started leave the hero', step: '12 s' }, false);
  y += 64;
  // New group.
  h += sec('tv', 'Shield Home Screen') +
    row({ k: 'on', ic: 'tv', t: 'Supernova on the home screen', s: 'Your rows and titles on the Shield\'s own home ' +
      'screen', sw: 'on' }) +
    row({ k: 'next', ic: 'play', t: 'Continue Watching in Play Next', s: 'Titles you\'ve started join the Shield\'s ' +
      'Play Next row; OK carries on playing', sw: 'on' }) +
    row({ k: 'rows', ic: 'layers', t: 'Rows on the home screen', s: 'Which of your Home rows appear; OK on a title ' +
      'opens its Details', v: '2 rows', chev: true }) +
    row({ k: 'who', ic: 'person', t: 'Rows for', s: 'With more than one person: whose rows and Play Next show',
      step: 'Whoever watched last' }, false);
  y += 64;
  if (upTo > 4) {
    h += sec('clock', 'Viewing History') +
      row({ ic: 'clock', t: 'Keep viewing history', sw: 'on' }) +
      row({ ic: 'bin', t: 'Clear viewing history', s: 'Asks first; library and files kept', act: 'Clear' }) +
      row({ ic: 'search', t: 'Keep search history', s: 'Off records nothing and hides Recent searches', sw: 'on' }) +
      row({ ic: 'bin', t: 'Clear search history', act: 'Clear' }, false);
  }
  return { h, H: y + 40 };
}

// 01 Settings › Library, whole page, the new group's rows picker focused.
{
  const s = library('rows');
  frames.push({ name: '01-settings-library-shield-home-screen', h: s.H, html: s.h });
}

// 02 Rows on the home screen: a side panel over Settings, one switch per Home row (Continue Watching is the Play Next
// switch, so it isn't here). Order follows Home's.
const panelRows = (f) => '<div style="padding:14px 22px 6px;font-size:30px;font-weight:500">Rows on the home screen</div>' +
  '<div class="note" style="padding:0 22px 14px">In Home\'s order. Android asks once for each new row.</div>' +
  mr({ ic: 'cal', t: 'Recently Added', s: '20 newest titles', sw: 'on', f: f === 0 }) +
  mr({ ic: 'bookmark', t: 'Watch Next', s: 'Titles you\'ve saved for later', sw: 'off', f: f === 1 }) +
  mr({ ic: 'trend', t: 'Trending on Trakt', s: 'Only titles in your library', sw: 'on', f: f === 2 }) +
  mr({ ic: 'reel', t: 'Friday Films', s: 'Your own row', sw: 'off', f: f === 3 }) +
  mr({ ic: 'tag', t: 'Kids', s: 'Your own row', sw: 'off', f: f === 4 });
{
  const s = library('rows');
  frames.push({ name: '02-rows-on-the-home-screen', html: s.h + '<div class="dimall"></div>' +
    pop(1868 - 760, 112, 760, panelRows(1)) });
}

// 03 Turning a row on: Android's own question (its words and look; drawn plainly). Yes adds the row; No leaves the
// switch off with the notice "Watch Next isn't on the home screen · Android needs a yes".
{
  const s = library('rows');
  const dlg = '<div class="a" style="left:560px;top:300px;width:800px;z-index:60;border-radius:16px;' +
    'background:#2b2f36;box-shadow:0 20px 60px rgba(0,0,0,.8);padding:44px 48px">' +
    `<div style="display:flex;align-items:center;gap:22px">${C.mark(64)}<div style="font-size:34px;` +
    'font-weight:500">Add "Watch Next" to the home screen?</div></div>' +
    '<div style="font-size:26px;color:#C9D3E6;margin-top:22px">Supernova wants to show this row on your home screen.' +
    '</div><div style="display:flex;justify-content:flex-end;gap:18px;margin-top:40px">' +
    '<span class="btn" style="font-size:27px">No</span><span class="btn f" style="background:#F4F6FB;color:#0B0D12">' +
    'Yes</span></div></div>';
  frames.push({ name: '03-android-asks', html: s.h + '<div class="dimall"></div>' +
    pop(1868 - 760, 112, 760, panelRows(1), 'back') + '<div class="a" style="inset:0;background:rgba(0,0,0,.45);' +
    'z-index:50"></div>' + dlg });
}

// 04 The Shield's home screen (Android's launcher, drawn plainly): Supernova's titles in Play Next with progress;
// Supernova's rows each led by the Supernova tile. OK on Play Next plays from where you left off; OK on a row's title
// opens Supernova on its Details; Back from there returns to the home screen.
{
  // Some light artwork on purpose: the dark fade baked into the bottom of every picture keeps the words readable.
  const T = [['#7b5e3c', '#1e140b'], ['#e9e4d8', '#b9c4cf'], ['#6a3d5c', '#1a0e17'], ['#f2efe6', '#d6c39a'],
    ['#7a6a3b', '#1e1a0c'], ['#dfe7ee', '#a9b8c6'], ['#7a3b3b', '#240f0f']];
  const tile = (x, y, w, hh, t, s, i, prog, f) => `<div class="a" style="left:${x}px;top:${y}px;width:${w}px;` +
    `height:${hh}px;border-radius:10px;overflow:hidden;background:linear-gradient(150deg,${T[i % 7][0]},` +
    `${T[i % 7][1]});${f ? 'box-shadow:0 0 0 4px #fff;' : ''}">` +
    '<div style="position:absolute;left:0;right:0;bottom:0;height:62%;background:linear-gradient(transparent,' +
    'rgba(0,0,0,.55) 45%,rgba(0,0,0,.85))"></div>' +
    `<div style="position:absolute;left:18px;right:18px;bottom:${prog !== undefined ? 28 : 18}px;font-size:23px;` +
    'font-weight:500;line-height:28px;text-shadow:0 1px 3px rgba(0,0,0,.8)">' +
    `${t}<div style="font-size:18px;font-weight:400;color:#e6e9ef;margin-top:6px;line-height:22px">${s}</div></div>` +
    (prog !== undefined ? `<div style="position:absolute;left:0;right:0;bottom:0;height:6px;background:` +
      `rgba(255,255,255,.25)"><div style="width:${prog * 100}%;height:6px;background:#fff"></div></div>` : '') +
    '</div>';
  const appTile = (x, y) => `<div class="a" style="left:${x}px;top:${y}px;width:200px;height:170px;border-radius:10px;` +
    `background:#111215;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;` +
    `box-shadow:inset 0 0 0 1px rgba(255,255,255,.25)">${C.mark(70)}<div style="font-size:18px;letter-spacing:2px">` +
    'SUPERNOVA</div></div>';
  let h = '<div class="a" style="inset:0;background:linear-gradient(180deg,#22262d,#15171b);z-index:1"></div>' +
    '<div class="a" style="inset:0;z-index:2">';
  h += `<div class="a" style="left:80px;top:40px;font-size:30px;color:#C9D3E6">${sv('search', 30)}</div>` +
    '<div class="a" style="right:80px;top:40px;font-size:30px">21:47</div>';
  h += '<div class="a" style="left:80px;top:120px;font-size:26px;color:#C9D3E6">Apps</div>';
  for (let i = 0; i < 7; i++) {
    h += `<div class="a" style="left:${80 + i * 252}px;top:166px;width:232px;height:130px;border-radius:10px;` +
      `background:${i === 0 ? '#111215' : '#2f343c'};display:flex;align-items:center;justify-content:center">` +
      `${i === 0 ? C.mark(56) : ''}</div>`;
  }
  h += '<div class="a" style="left:80px;top:340px;font-size:26px;color:#C9D3E6">Play Next</div>';
  const pn = [['Marshals', 'S1 E6 · 38 min left', 0.4], ['Northern Lights', '1 h 12 min left', 0.3],
    ['Slow Harbour', 'S2 E3 · 12 min left', 0.8], ['Glass Harbour', '1 h 50 min left', 0.1]];
  pn.forEach((p, i) => {
    h += tile(80 + i * 432, 386, 400, 225, p[0], p[1], i, p[2], i === 0);
  });
  h += '<div class="a" style="left:80px;top:650px;font-size:26px;color:#C9D3E6">Supernova · Recently Added</div>';
  h += appTile(80, 696);
  ['Conclave', 'Tidelands', 'Frozen Frontier', 'The Long Meridian', 'North of Nowhere', 'Dune: Part Two']
    .forEach((t, i) => {
      h += tile(300 + i * 320, 696, 300, 170, t, i % 2 ? 'TV show' : 'Film', i + 2);
    });
  h += '<div class="a" style="left:80px;top:906px;font-size:26px;color:#C9D3E6">Supernova · Trending on Trakt</div>';
  h += appTile(80, 952);
  ['Marshals', 'Deep Blue Planet', 'Glass Harbour', 'Slow Harbour', 'Conclave', 'Tidelands'].forEach((t, i) => {
    h += tile(300 + i * 320, 952, 300, 170, t, i % 2 ? 'Film' : 'TV show', i + 4);
  });
  h += '</div>';
  frames.push({ name: '04-shield-home-screen', h: 1170, html: h });
}

C.render(`${__dirname}/tv`, frames).then(() => console.log('home screen rows done'));
