// #289, #290, #291, #297: Playback Settings over video (owner's walkthrough, 25 Dec 2026). Made-up film.
const C = require('/home/user/Supernova/docs/design/proposals/redraw-0159/common.js');
const { mr, gh, pop, sv, render, flag } = C;
const video = '<div class="a" style="inset:0;background:' +
  'radial-gradient(ellipse 30% 40% at 22% 52%,rgba(255,196,120,.55),transparent 70%),' +
  'radial-gradient(ellipse 40% 60% at 55% 45%,rgba(120,80,50,.6),transparent 70%),' +
  'linear-gradient(90deg,#3a2616,#5a3c24 30%,#4a3020 60%,#2e1e12)"></div>' +
  '<div class="a" style="left:0;right:0;top:0;height:120px;background:#000"></div>' +
  '<div class="a" style="left:0;right:0;bottom:0;height:150px;background:#000"></div>';
const clock = (t = '22:30') => `<div class="a" style="right:52px;top:22px;font-size:40px">${t}</div>`;
const title = '<div class="a" style="left:52px;top:40px"><div style="font-size:64px;font-weight:700;color:#e33;' +
  'letter-spacing:2px">NORTHWIND</div><div style="font-size:30px;margin-top:6px">S2 · E4 · The Lantern</div></div>';
const ctrl = (y = 905) => `<div class="a" style="left:52px;top:${y - 27}px;width:54px;height:54px;border-radius:27px;` +
  'background:rgba(40,42,48,.9);display:flex;align-items:center;justify-content:center">' + sv('play', 24) + '</div>' +
  `<div class="a" style="left:126px;top:${y - 3}px;width:1160px;height:6px;border-radius:3px;background:rgba(255,255,255,.35)">` +
  '<div style="width:24%;height:6px;border-radius:3px;background:#fff"></div></div>' +
  `<div class="a" style="left:1310px;top:${y - 17}px;font-size:26px">14:49 / 1:00:43 · Ends 23:15</div>` +
  `<div class="a" style="left:1814px;top:${y - 27}px;width:54px;height:54px;border-radius:27px;background:#fff;` +
  'color:#0B0D12;display:flex;align-items:center;justify-content:center">' + sv('gear', 30, 2.2) + '</div>';
const tabs = (open) => '<div style="display:flex;gap:10px;padding:4px 6px 10px">' +
  [['sub', 'Subtitles'], ['vol', 'Audio'], ['play', 'Playback']].map(([i, t]) =>
    `<span class="btn" style="${t === open ? 'background:rgba(255,255,255,.16)' : ''};font-weight:400">${sv(i, 26)}${t}</span>`)
    .join('') + '</div>';
const pills = (...p) => p.map((x) => `<span class="pill">${x}</span>`).join('');
const audio = (f) => tabs('Audio') + gh('Audio Selection') +
  mr({ ic: 'note', t: '<span style="white-space:nowrap;margin-right:18px">Audio track</span>', style: 'font-size:25px;gap:18px', v: `${flag('uk', 34)} English ${pills('Dolby Digital Plus', '5.1')}`, chev: true, f }) +
  gh('Audio Adjustments') + mr({ ic: 'timer', t: 'Audio delay', step: '0 ms' }) +
  mr({ ic: 'vol', t: 'Audio boost', step: 'Off' }) + mr({ ic: 'moon', t: 'Night mode', sw: 'off' }) +
  gh('This Show') + mr({ ic: 'refresh', t: 'Remember for this show', sw: 'off' });
const subs = (f) => tabs('Subtitles') + gh('Subtitle Selection') + mr({ ic: 'sub', t: 'Subtitles', sw: 'on' }) +
  mr({ ic: 'list', t: 'Subtitle track', v: `${flag('uk', 34)} English ${pills('Original')}`, chev: true }) +
  mr({ ic: 'down', t: 'Download subtitles', chev: true, f }) + mr({ ic: 'timer', t: 'Subtitle delay', step: '0 ms' }) +
  gh('Subtitle Appearance') + mr({ ic: 't', t: 'Text size', step: 'Small' }) +
  mr({ ic: 'move', t: 'Vertical position', step: 'Raised 5%' }) + mr({ ic: 'image', t: 'Outline', sw: 'on' }) +
  '<div style="height:30px;display:flex;justify-content:center;color:rgba(255,255,255,.5)">' + sv('dn', 26) + '</div>';
const LIGHT = 'box-shadow:0 10px 24px rgba(0,0,0,.5)';
const light = (h) => h.replace('class="pop ', `style="${LIGHT}" class="pop `).replace(/style="([^"]*)" class="pop ([^"]*)" style="/,
  'class="pop $2" style="$1;');
const cap = (x, y, t) => `<div class="a" style="left:${x}px;top:${y}px;font-size:30px;font-weight:500;` +
  `text-shadow:0 2px 6px #000">${t}</div>`;
const lhead = (ic, t) => `<div class="gh" style="color:#C9D3E6;font-size:24px;padding:4px 10px 8px">` +
  `<span style="display:flex;align-items:center;gap:12px">${sv(ic, 24)}${t}</span></div>`;
// Pills at the app's measured size (about 30 px tall at 1080p).
const PILL = '<style>.pill{height:30px;padding:0 12px;border-radius:15px;font-size:18px}</style>';

// 1: shadow today (left) and proposed (right), same panel at rest.
const bright = '<div class="a" style="left:0;right:0;top:120px;bottom:150px;background:linear-gradient(90deg,#8a6a48,#b08a60 50%,#8a6a48)"></div>';
const f1 = PILL + video + bright + cap(140, 150, 'Today') + cap(1110, 150, 'Proposed') +
  pop(140, 200, 722, audio(false)) + light(pop(1110, 200, 722, audio(false)));

// 2: Audio track list with a title, equal space round the one track; lighter shadow.
const frow = (inner, f, v = '', sub = '') => `<div class="mr${f ? ' f' : ''}"><span class="ic" style="width:40px">` +
  `${flag('uk', 40)}</span><span class="tx"><span style="display:flex;align-items:center;gap:16px">${inner}</span>` +
  `${sub ? `<span class="s">${sub}</span>` : ''}</span>${v ? `<span class="v">${v}</span>` : ''}</div>`;
const list = lhead('note', 'Audio track') +
  frow(`<b>English</b>${pills('Dolby Digital Plus', '5.1')}`, true, sv('check', 28, 2.2));
const f2 = PILL + video + title + clock() + ctrl() + light(pop(1146, 100, 722, audio(true), 'back')) +
  light(pop(1146, 196, 722, list, '', '14px 14px 14px'));

// 3: Download subtitles over the panel's place, its width, with a title; panel between clock and cog.
const res = (t, chip, sub, f) => frow(`<span>${t}</span>${chip ? pills(chip) : ''}`, f, sv('down', 28), sub);
const dl = lhead('down', 'Download subtitles') + mr({ ic: 'sub', t: 'Language', step: 'English' }) +
  res('Northwind · S2 E4', 'Best match', 'northwind.s02e04.1080p.web', true) + res('Northwind · S2 E4') +
  res('Northwind · S2 E4') + res('Northwind · S2 E4', 'SDH') + res('Northwind · S2 E4', 'SDH');
const f3 = PILL + video + title + clock() + ctrl() + light(pop(1146, 100, 722, subs(true), 'back')) +
  light(pop(1146, 250, 722, dl));
render(__dirname, [{ name: '01-shadow-today-proposed', html: f1 }, { name: '02-audio-track-titled', html: f2 },
  { name: '03-download-subtitles-in-place', html: f3 }]);
