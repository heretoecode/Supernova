// Settings › Playback with Picture and Streaming holding Advanced's rows (owner, 3 Dec 2026): Stream buffer shown to
// everyone (no hidden unlock); Parser synchronisation stays hidden. Whole tab, top to bottom, Stream buffer focused.
// Run: FONT_DIR=<@fontsource/roboto files> node render-streaming.js
const fs = require('fs');
const path = require('path');

let src = fs.readFileSync(path.join(__dirname, 'render.js'), 'utf8');
src = src.slice(0, src.indexOf('const ROUNDS = {'));
src = src.replace("const { chromium } = require('playwright');", '');
const m = new Function('require', '__dirname', `${src}
return { F, I, css, page, SKIP, SKIPIC, speckle };`)(require, __dirname);
const { F, I, css, page, SKIP, SKIPIC, speckle } = m;
const { chromium } = require('playwright');

function frame() {
  return page('Playback', [
    [I.general, 'General', [
      { ic: I.pause, n: 'Hide controls when paused', l: 'Only the picture shows while you pause', k: 'sw', v: true },
      { ic: I.seek, n: 'Seek previews', x: 'Experimental', l: 'Pictures above the progress bar as you seek', k: 'sw',
        v: true },
      { ic: I.other, n: 'Open videos in another player', l: 'Play shows your other players to choose from', k: 'sw',
        v: false },
    ]],
    [I.resume, 'Resume', [
      { ic: I.resume, n: 'When a video was started', l: 'What Play does on a video you have started', k: 'step',
        v: 'Ask' },
      { ic: I.bookmark, n: 'Remember where you stopped', l: 'On this device and on network files', k: 'sw', v: true },
      { ic: I.rewind, n: 'Start a little earlier', l: 'Goes back a few seconds when you resume', k: 'step',
        v: '5 seconds' },
    ]],
    [I.skip, 'Skipping', [
      { ic: I.find, n: 'Look up skip times online', l: 'TheIntroDB and IntroDB, when the file doesn\'t mark its parts',
        k: 'sw', v: true },
    ].concat(SKIP.map((n, k) => ({ ic: SKIPIC[k], n, l: k === 4 ? 'The end credits of a film or episode' : '',
      k: 'step', v: ['Skip when binge-watching', 'Show button', 'Show button', 'Off', 'Show button'][k] })))],
    [I.picture, 'Picture', [
      { ic: I.refresh, n: 'Automatic refresh rate', l: 'The TV follows the video\'s frame rate', k: 'chips',
        v: ['Off', 'Match the video'], c: 1 },
      { ic: I.hdr, n: 'Dolby Vision', l: 'When the TV and the file both have it', k: 'step', v: 'Automatic' },
      { ic: I.projector, n: 'Projector mode', l: 'Flips the picture for a ceiling or rear projector', k: 'sw',
        v: false },
      { ic: I.cpu, n: 'Video decoder', l: 'Hardware is faster; Software plays the odd file Hardware can\'t', k: 'step',
        v: 'Automatic' },
      { ic: I.frame, n: 'Largest key frame', l: 'Raise only if a very high-bitrate file breaks up', k: 'step',
        v: 'Automatic' },
    ]],
    [I.buffer, 'Streaming', [
      { ic: I.buffer, n: 'Stream buffer', l: 'Reads ahead on network videos: more rides out a slow connection, '
        + 'uses more memory', k: 'step', v: 'Automatic', on: true },
    ]],
  ], { tabFocus: null, cap: 'Playback · Picture and Streaming take Advanced\'s rows; Stream buffer for everyone' });
}

(async () => {
  const h = 2860;
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1920, height: h } });
  await p.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${F.css}${F.css2}${css}</style></head>
    <body><div class="screen" style="height:${h}px">${frame()}<div class="border"></div></div>${speckle()}</body></html>`);
  await p.evaluate(() => document.fonts.ready);
  await p.screenshot({ path: path.join(__dirname, 'tv', '20-playback-streaming.png') });
  await b.close();
})();
