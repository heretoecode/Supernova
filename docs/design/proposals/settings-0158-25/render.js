// Settings review 0.158.25: Trakt sign-in pop-up, About lists with dots, Settings rows sample.
// Made-up names and codes. Run: NODE_PATH=$(npm root -g) node render.js, writes tv/*.png
const { chromium } = require('playwright');
const sv = (d, s = 28, sw = 1.8) =>
  `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw}" ` +
  `stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const I = {
  play: '<path d="M7 4l13 8-13 8z"/>',
  vol: '<path d="M4 9h4l5-4v14l-5-4H4zM17 9a4 4 0 0 1 0 6"/>',
  sub: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 12h4M13 12h4M7 15h10"/>',
  lib: '<path d="M4 4v16M8 4v16M12 4v16M16 4l4 16"/>',
  wifi: '<path d="M5 12a10 10 0 0 1 14 0M8.5 15.5a5 5 0 0 1 7 0M12 19h.01"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1' +
    'M4.9 19.1L7 17M17 7l2.1-2.1"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
  sliders: '<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="9" cy="6" r="2"/><circle cx="15" cy="12" r="2"/>' +
    '<circle cx="8" cy="18" r="2"/>',
  pause: '<path d="M9 5v14M15 5v14"/>',
  film: '<rect x="3" y="4" width="18" height="16" rx="1"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
  ext: '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
  resume: '<path d="M4 12a8 8 0 1 0 2.3-5.6L4 9M4 4v5h5"/><path d="M10 9l5 3-5 3z"/>',
  bookmark: '<path d="M6 3h12v18l-6-4-6 4z"/>',
  hist: '<path d="M4 12a8 8 0 1 0 2.3-5.6L4 9M4 4v5h5M12 8v4l3 2"/>',
  check: '<circle cx="12" cy="12" r="9"/><path d="M8 12l3 3 5-6"/>',
  people: '<circle cx="9" cy="8" r="3"/><circle cx="17" cy="9" r="2.5"/><path d="M3 20a6 6 0 0 1 12 0M15 20a4 4 0 0 1 6 0"/>',
  refresh: '<path d="M20 12a8 8 0 1 1-2.3-5.6L20 9M20 4v5h-5"/>',
  star: '<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  heart: '<path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"/>',
  doc: '<path d="M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6"/>',
  home: '<path d="M4 11l8-7 8 7v9h-5v-6H9v6H4z"/>',
  folder: '<path d="M3 6h6l2 2h10v11H3z"/>',
  details: '<rect x="4" y="3" width="16" height="18" rx="1"/><path d="M8 3v18"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
  search: '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.5-4.5"/>',
  dn: '<path d="M6 9l6 6 6-6"/>', up: '<path d="M6 15l6-6 6 6"/>',
  size: '<path d="M4 18L9 6l5 12M5.8 14h6.4M15 18l3-7 3 7M16 16h4"/>',
  palette: '<path d="M12 3a9 9 0 1 0 0 18c1 0 1.5-.7 1.5-1.5S13 18 13 17s.7-1.5 1.5-1.5H17a4 4 0 0 0 4-4C21 7 17 3 12 3z"/>' +
    '<circle cx="7.5" cy="11" r="1"/><circle cx="10" cy="7" r="1"/><circle cx="15" cy="7" r="1"/>',
  vpos: '<path d="M12 3v18M8 7l4-4 4 4M8 17l4 4 4-4"/>',
  outline: '<path d="M6 19L12 5l6 14M8.5 14h7"/><path d="M4.5 19L11 3.5h2L19.5 19" opacity=".45"/>',
  box: '<rect x="3" y="8" width="18" height="8" rx="1.5"/><path d="M7 12h10"/>',
  opac: '<circle cx="12" cy="12" r="9"/><path d="M12 3v18" /><path d="M12 6h6M12 10h8.5M12 14h8.5M12 18h6"/>',
};
const speck = (() => {
  let s = 11;
  const out = [];
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  for (let i = 0; i < 900; i++) {
    const a = rnd() < 0.14 ? 0.45 : 0.07 + rnd() * 0.15;
    out.push(`<i style="left:${(rnd() * 1920) | 0}px;top:${(rnd() * 1080) | 0}px;opacity:${a.toFixed(2)}"></i>`);
  }
  return out.join('');
})();
const css = `body{margin:0;background:#2a2c31;font-family:Inter;color:#fff}
.fr{margin:20px 40px;border:2px solid #c8c8c8;width:1920px;height:1080px;position:relative;overflow:hidden;
background:#111215}
.sp i{position:absolute;width:1px;height:1px;background:#fff}
.a{position:absolute}
.top{left:56px;right:56px;top:16px;height:56px;display:flex;align-items:center;gap:44px;font-size:30px;z-index:3}
.top .on{background:rgba(255,255,255,.14);padding:6px 22px;border-radius:14px}
.tabs{left:64px;right:64px;top:116px;display:flex;gap:16px;align-items:center;font-size:28px;
padding-bottom:12px;border-bottom:2px solid rgba(255,255,255,.28)}
.tabs span{position:relative;display:flex;gap:12px;align-items:center;padding:0 22px;height:52px;border-radius:20px;
color:#9aa4b6}
.tabs .on{background:#fff;color:#000}
.tabs .path{color:#fff}
.tabs .path:after{content:'';position:absolute;left:22px;right:22px;bottom:-5px;height:3px;border-radius:2px;
background:#fff}
.hd{display:flex;align-items:center;gap:16px;font-size:26px;font-weight:600}
.row{display:flex;align-items:center;gap:26px;height:100px;padding:0 22px;border-radius:16px;position:relative}
.row .ic{width:30px;display:flex;justify-content:center;flex:none}
.row .n{font-size:22px}.row .s{font-size:17px;color:#aab2c0;margin-top:6px}
.row .val{margin-left:auto;display:flex;align-items:center;gap:14px;font-size:20px;font-weight:600}
.row .val .ar{color:#8f97a6;font-weight:400}
.ln{height:1px;background:rgba(255,255,255,.08);margin:0 22px}
.row.f{background:#fff;color:#000}.row.f .s{color:#4b5260}.row.f .val .ar{color:#4b5260}
.sw{width:64px;height:36px;border-radius:18px;position:relative;flex:none;margin-left:auto;margin-right:8px}
.sw i{position:absolute;top:4px;width:28px;height:28px;border-radius:50%}
.panel{position:absolute;background:rgba(22,24,28,.99);border-radius:24px;
box-shadow:0 0 0 1.5px rgba(255,255,255,.7),0 18px 48px rgba(0,0,0,.85);overflow:hidden}
.btn{display:inline-flex;align-items:center;gap:12px;padding:0 26px;height:58px;border-radius:14px;font-size:22px;
background:rgba(255,255,255,.10)}
.btn.f{background:#fff;color:#000}
.blur{filter:blur(6px) brightness(.55)}
.li{display:flex;gap:14px;font-size:21px;line-height:1.38;margin-top:6px}
.li b{flex:none;width:7px;height:7px;border-radius:50%;background:#fff;margin-top:11px;font-weight:400}
.gh{display:flex;align-items:center;gap:12px;font-size:20px;font-weight:600;color:#C9D3E6;margin-top:22px}
.vh{display:flex;align-items:baseline;gap:12px}
`;
const top = (clock) => `<div class="sp">${speck}</div><div class="a top">` +
  ['Home', 'Movies', 'TV Shows', 'Documentaries'].map((t) => `<span>${t}</span>`).join('') +
  '<span style="margin-left:auto">Files</span><span>Search</span><span class="on">Settings</span>' +
  `<span>${clock}</span></div>`;
const TABS = [['play', 'Playback'], ['vol', 'Audio'], ['sub', 'Subtitles'], ['lib', 'Library'], ['wifi', 'Services'],
  ['gear', 'System'], ['info', 'About']];
const tabs = (cur, focused) => '<div class="a tabs">' + TABS.map(([ic, t]) => {
  const cls = t === cur ? (focused ? 'on' : 'path') : '';
  return `<span class="${cls}">${sv(I[ic], 26)}${t}</span>`;
}).join('') + '</div>';
const sw = (on, foc) => {
  if (foc) {
    const bg = on ? '#000' : '#c3c8d0';
    return `<div class="sw" style="background:${bg}"><i style="background:#fff;${on ? 'right:4px' : 'left:4px'}">` +
      '</i></div>';
  }
  const bg = on ? '#fff' : '#3a3e46';
  const kn = on ? '#111215' : '#8f97a6';
  return `<div class="sw" style="background:${bg}"><i style="background:${kn};${on ? 'right:4px' : 'left:4px'}"></i>` +
    '</div>';
};
const step = (v) => `<div class="val"><span class="ar">‹</span>${v}<span class="ar">›</span></div>`;
const row = (ic, n, s, ctl, f) => `<div class="row${f ? ' f' : ''}"><div class="ic">${sv(I[ic], 30)}</div>` +
  `<div><div class="n">${n}</div><div class="s">${s}</div></div>${ctl}</div>`;
const heading = (ic, t, mt) => `<div class="hd" style="margin:${mt}px 22px 26px">${sv(I[ic], 28)}${t}</div>`;
const page = (top_, inner) => `<div class="a" style="left:64px;right:64px;top:${top_}px">${inner}</div>`;

// ---------- Picture 1: Trakt sign-in as a pop-up ----------
const qr = (n, px) => {
  let s = 7 + n;
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  let cells = '';
  const N = 25;
  const c = px / N;
  for (let y = 0; y < N; y++) {
    for (let x = 0; x < N; x++) {
      const fin = (x < 7 && y < 7) || (x > 17 && y < 7) || (x < 7 && y > 17);
      let on;
      if (fin) {
        const fx = x > 17 ? x - 18 : x;
        const fy = y > 17 ? y - 18 : y;
        on = fx === 0 || fx === 6 || fy === 0 || fy === 6 || (fx > 1 && fx < 5 && fy > 1 && fy < 5);
      } else {
        on = rnd() < 0.48;
      }
      if (on) {
        cells += `<rect x="${(x * c).toFixed(2)}" y="${(y * c).toFixed(2)}" width="${c.toFixed(2)}" ` +
          `height="${c.toFixed(2)}"/>`;
      }
    }
  }
  return `<div style="background:#fff;padding:14px;border-radius:10px;display:inline-block">` +
    `<svg width="${px}" height="${px}" fill="#000">${cells}</svg></div>`;
};
const servicesRows = (signedIn) => {
  const un = signedIn ? '' : '<br><span style="color:#8f97a6">Sign in to Trakt first</span>';
  return heading('wifi', 'Where to watch', 34) +
    row('wifi', 'Show where to watch', 'Off removes every streaming button and row', sw(true, false)) +
    '<div class="ln"></div>' +
    row('globe', 'Country', 'Which services are offered where you are',
      '<div class="val">🇬🇧&nbsp;United Kingdom<span class="ar">›</span></div>') +
    heading('check', 'Trakt', 56) +
    row('people', 'Trakt', signedIn ? 'Signed in as river_fox' : 'Your watched history and lists',
      `<div class="val">${signedIn ? 'river_fox' : 'Sign in'}<span class="ar">›</span></div>`, !signedIn) +
    '<div class="ln"></div>' +
    row('play', 'Scrobble while watching', 'Trakt shows what you are watching now' + un, sw(signedIn, false)) +
    '<div class="ln"></div>' +
    row('bookmark', 'Sync resume points', 'Carry on where you stopped on another device' + un, sw(signedIn, false));
};
const traktPop = (expired) => {
  const code = expired ? '<span style="color:#6b7280">ES5G5FKE</span>' : 'K7QM4TRA';
  const state = expired
    ? '<span style="color:#e8b04a">This code has run out. Get a new one.</span>'
    : 'Waiting for you to sign in… The code works for 10 minutes.';
  return `<div class="panel" style="left:470px;top:250px;width:980px;padding:44px 52px 46px;box-sizing:border-box">
<div class="hd" style="font-size:30px">${sv(I.check, 32)}Sign in to Trakt</div>
<div style="display:flex;gap:48px;margin-top:30px;align-items:center">
<div style="flex:1">
<div style="font-size:22px;color:#C9D3E6">On your phone, scan the code, or go to <b style="color:#fff">trakt.tv/activate</b> and
enter:</div>
<div style="font-size:72px;font-weight:700;letter-spacing:10px;margin:22px 0 18px">${code}</div>
<div style="font-size:19px;color:#aab2c0">${state}</div>
</div>
<div style="${expired ? 'opacity:.25' : ''}">${qr(3, 220)}</div></div>
<div style="margin-top:36px;display:flex;gap:18px">
<span class="btn f">${sv(I.refresh, 26)}New code</span></div>
<div style="font-size:17px;color:#8f97a6;margin-top:22px">No account? The QR code lets you join Trakt too. This closes by
itself once you have signed in.</div></div>`;
};
const p1 = [
  `${top('12:34')}${tabs('Services')}<div class="blur">${page(228, servicesRows(false))}</div>${traktPop(false)}`,
  `${top('12:44')}${tabs('Services')}<div class="blur">${page(228, servicesRows(false))}</div>${traktPop(true)}`,
  `${top('12:35')}${tabs('Services')}${page(228, servicesRows(true).replace('<div class="row f">',
    '<div class="row">').replace('people', 'people'))}` +
    `<div class="panel" style="left:760px;top:950px;padding:18px 30px;font-size:20px;display:flex;gap:14px;
align-items:center">${sv(I.check, 26)}Signed in to Trakt as river_fox</div>`,
];
// focus the Trakt row in the signed-in frame
p1[2] = p1[2].replace('<div class="row"><div class="ic">' + sv(I.people, 30),
  '<div class="row f"><div class="ic">' + sv(I.people, 30));

// ---------- Picture 2: About, What's New and Earlier versions with dots; licence text full width ----------
const leftCol = (focus) => {
  const r = (ic, n, s, k) => `<div class="row${focus === k ? ' f' : ''}" style="height:88px">` +
    `<div class="ic">${sv(I[ic], 28)}</div><div><div class="n">${n}</div><div class="s">${s}</div></div>` +
    `<div class="val"><span class="ar">›</span></div></div>`;
  return `<div class="a" style="left:64px;top:338px;width:560px">
<div class="hd" style="margin:0 22px 20px">${sv(I.star, 28)}This version</div>
${r('list', 'What’s New in 0.158.26', 'Home, Details, Settings, Player', 'new')}
${r('hist', 'Earlier versions', 'Back to 0.133', 'old')}
<div class="hd" style="margin:56px 22px 20px">${sv(I.heart, 28)}Credits</div>
${r('wifi', 'Services', '11 services Supernova uses', 'svc')}
${r('doc', 'Open-source licences', 'The software inside Supernova', 'lic')}</div>`;
};
const header = `<div class="a" style="left:86px;top:238px;display:flex;gap:24px;align-items:center">
<div style="width:72px;height:72px;display:flex;align-items:center;justify-content:center">
${sv('<circle cx="12" cy="12" r="8"/><path d="M12 4a8 8 0 0 1 0 16M12 8a4 4 0 0 1 0 8"/>', 64, 1.6)}</div>
<div><div style="font-size:40px;font-weight:700">Supernova 0.158.26</div>
<div style="font-size:21px;color:#C9D3E6;margin-top:4px">Built 14 Dec 2026 · based on NOVA 6.6.4 · Android TV 11</div>
</div></div><div class="a" style="left:655px;top:300px;bottom:60px;width:1px;background:rgba(255,255,255,.12)"></div>`;
const grp = (ic, t, items) => `<div class="gh">${sv(I[ic], 22)}${t}</div>` +
  items.map((x) => `<div class="li"><b></b><span>${x}</span></div>`).join('');
const right = (inner) => `<div class="a" style="left:690px;top:338px;right:64px;bottom:40px;overflow:hidden">${inner}` +
  '</div><div class="a" style="left:1260px;top:1010px;color:#fff">' + sv(I.dn, 30) + '</div>';
const vhead = (v, d, sum) => `<div class="vh"><span style="font-size:28px;font-weight:700">${v}</span>` +
  `<span style="font-size:20px;color:#C9D3E6">· ${d}</span></div>` +
  `<div style="font-size:20px;color:#C9D3E6;margin-top:6px">${sum}</div>`;
const whatsNew = vhead('0.158.26', '14 Dec 2026', 'The Settings review, Details fixes and smoother About pages') +
  grp('home', 'Home', ['The big picture waits one interval after your last key press, then changes every interval']) +
  grp('details', 'Details', ['Reception always shows five rows; a missing score says Unavailable',
    'Streaming buttons open the title itself in the service’s app',
    'Holding a card for its menu keeps the ring on the card']) +
  grp('gear', 'Settings', ['Trakt sign-in is a small pop-up with a New code button',
    'Every language and country has its flag',
    'The backups folder is chosen with the folder picker, no typing']) +
  grp('play', 'Player', ['Find subtitles online uses the player’s own list, clean names with the full name beneath']);
const earlier = vhead('0.158.25', '11 Dec 2026', 'Walkthrough fixes, a new About page and five of NOVA’s fixes') +
  grp('home', 'Home', ['The pill fills while the big picture waits']) +
  grp('lib', 'Library pages', ['Holding Down or Up scrolls smoothly at an even pace']) +
  grp('folder', 'Files', ['A connection that keeps refusing its sign-in is paused and marked Needs a look']) +
  `<div style="height:34px"></div>` +
  vhead('0.158.24', '10 Dec 2026', 'Connections, NOVA, today’s fixes and diagnostics that find the faults') +
  grp('home', 'Home', ['Home no longer runs out of memory while the hero changes by itself']) +
  grp('folder', 'Files', ['Left at the start of a Connections row stays on that row',
    'Open on a connection with several folders shows its Top Folders, each Included or Excluded']) +
  grp('details', 'Details and the player', ['Play Which Copy: each copy’s facts and where it lives, the last played first']);
const lic = `<div style="display:flex;align-items:baseline;gap:16px"><span style="font-size:28px;font-weight:700">AudioCompress</span>
<span style="font-size:20px;color:#C9D3E6">· LGPL 2.1 · Native audio dynamics processing</span></div>
<div style="font-size:18px;color:#8f97a6;margin-top:8px">Back returns to the list · Up and Down scroll a page at a time</div>
<div style="font-size:21px;line-height:1.5;margin-top:26px;color:#e9edf3">
<div style="font-weight:600">GNU Lesser General Public License · Version 2.1, February 1999</div>
<p>Copyright (C) 1991, 1999 Free Software Foundation, Inc. Everyone is permitted to copy and distribute verbatim
copies of this license document, but changing it is not allowed.</p>
<p>[This is the first released version of the Lesser GPL. It also counts as the successor of the GNU Library Public
License, version 2, hence the version number 2.1.]</p>
<div style="font-weight:600;margin-top:10px">Preamble</div>
<p>The licenses for most software are designed to take away your freedom to share and change it. By contrast, the
GNU General Public Licenses are intended to guarantee your freedom to share and change free software, to make sure
the software is free for all its users.</p>
<p>This license, the Lesser General Public License, applies to some specially designated software packages,
typically libraries, of the Free Software Foundation and other authors who decide to use it. You can use it too, but
we suggest you first think carefully about whether this license or the ordinary General Public License is the better
strategy to use in any particular case, based on the explanations below.</p></div>`;
const p2 = [
  `${top('12:36')}${tabs('About')}${header}${leftCol('new')}${right(whatsNew)}`,
  `${top('12:37')}${tabs('About')}${header}${leftCol('old')}${right(earlier)}`,
  `${top('12:37')}${tabs('About')}${header}${leftCol('')}` +
    `<div class="a" style="left:64px;top:338px;width:560px">` +
    `<div style="position:absolute;left:0;right:0;top:${20 + 88 * 2 + 56 + 46 + 20 + 88 + 96}px;height:3px;` +
    'background:#fff"></div></div>' +
    `<div class="a" style="left:690px;top:338px;right:64px;bottom:40px;overflow:hidden;border-radius:16px;
box-shadow:inset 0 0 0 3px #fff;padding:22px 26px;box-sizing:border-box">${lic}</div>` +
    '<div class="a" style="left:1260px;top:1010px;color:#fff">' + sv(I.dn, 30) + '</div>',
];

// ---------- Picture 3: Settings rows sample (gap under the top bar, switch on a focused row, Default appearance) ----
const p3 = [
  `${top('12:28')}${tabs('Playback')}${page(228,
    heading('sliders', 'General', 34) +
    row('pause', 'Hide controls when paused', 'Only the picture shows while you pause', sw(true, true), true) +
    '<div class="ln"></div>' +
    row('film', 'Seek preview', 'Off, the chapter’s picture, or the nearest frame, above the seek bar while you skip',
      step('Off')) + '<div class="ln"></div>' +
    row('ext', 'Open videos in another player', 'Play shows your other players to choose from', sw(false, false)) +
    heading('resume', 'Resume', 56) +
    row('play', 'When a video was started', 'What Play does on a video you have started', step('Resume')) +
    '<div class="ln"></div>' +
    row('bookmark', 'Remember where you stopped', 'On this device and on network files', sw(true, false)) +
    '<div class="ln"></div>' +
    row('hist', 'Start a little earlier', 'Goes back a few seconds when you resume', step('5 seconds')))}`,
  `${top('12:28')}${tabs('Playback')}${page(228,
    heading('sliders', 'General', 34) +
    row('pause', 'Hide controls when paused', 'Only the picture shows while you pause', sw(false, true), true) +
    '<div class="ln"></div>' +
    row('film', 'Seek preview', 'Off, the chapter’s picture, or the nearest frame, above the seek bar while you skip',
      step('Off')) + '<div class="ln"></div>' +
    row('ext', 'Open videos in another player', 'Play shows your other players to choose from', sw(false, false)))}`,
  `${top('12:31')}${tabs('Subtitles')}${page(228,
    heading('palette', 'Default appearance', 34) +
    '<div style="height:130px;margin:0 22px 10px;border-radius:16px;background:#07080b;display:flex;align-items:flex-end;' +
    'justify-content:center;padding-bottom:26px;box-sizing:border-box;font-size:34px;' +
    'text-shadow:0 0 3px #000,0 0 3px #000">This is how your subtitles look</div>' +
    row('size', 'Text size', 'Small, medium, large or extra large', step('Medium')) + '<div class="ln"></div>' +
    row('palette', 'Text colour', 'White, yellow, cyan, green or pink', step('White'), true) +
    row('vpos', 'Vertical position', 'Right raises the subtitles, Left lowers them', step('Raised 5%')) +
    '<div class="ln"></div>' +
    row('outline', 'Outline', 'A dark edge round each letter', sw(true, false)) + '<div class="ln"></div>' +
    row('box', 'Background', 'A dark box behind the words', sw(false, false)) + '<div class="ln"></div>' +
    row('opac', 'Background opacity', 'How solid the box is', step('75%')))}`,
];

(async () => {
  const b = await chromium.launch();
  const pg = await b.newPage({ viewport: { width: 2000, height: 1200 }, deviceScaleFactor: 1 });
  const pics = [['01-trakt-sign-in-popup', p1], ['02-about-lists-with-dots', p2], ['03-settings-rows-sample', p3]];
  for (const [name, frames] of pics) {
    const html = `<html><head><style>${css}</style></head><body>` +
      frames.map((f) => `<div class="fr">${f}</div>`).join('') + '</body></html>';
    await pg.setContent(html);
    await pg.screenshot({ path: `tv/${name}.png`, fullPage: true });
  }
  await b.close();
})();
