// Shared pieces for the 21 Dec 2026 redraws (onboarding v5, Trakt list row v4, users and tags v8), drawn on
// RULES.md as it stands on 21 Dec 2026. Made-up names throughout. Fonts: @fontsource/roboto (FONT_DIR).
const fs = require('fs');
const path = require('path');
const FD = process.env.FONT_DIR;
const font = (w) => `@font-face{font-family:R;font-weight:${w};src:url(data:font/woff2;base64,${
  fs.readFileSync(path.join(FD, `roboto-latin-${w}-normal.woff2`)).toString('base64')})}`;

const P = {
  person: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  two: '<circle cx="9" cy="8" r="3.2"/><circle cx="17" cy="9" r="2.6"/><path d="M3 20a6 6 0 0 1 12 0M15.5 20a4.5 4.5 0 0 1 6 0"/>',
  guest: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0M9 8h6"/>',
  child: '<circle cx="12" cy="6" r="3"/><path d="M8 21v-6l-2-3h12l-2 3v6M10 21v-4h4v4"/>',
  rocket: '<path d="M12 2c3 3 4 7 3 12H9C8 9 9 5 12 2zM9 14l-3 4h4M15 14l3 4h-4M11 20h2"/><circle cx="12" cy="9" r="1.5"/>',
  flower: '<circle cx="12" cy="10" r="2.2"/><path d="M12 7.8c0-3 3-4 3-1s-3 3-3 3M14.2 10c3 0 4 3 1 3s-3-3-3-3M12 12.2c0 3-3 4-3 1s3-3 3-3M9.8 10c-3 0-4-3-1-3s3 3 3 3M12 14v7M12 18l3-2"/>',
  star: '<path d="M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"/>',
  crown: '<path d="M3 8l4 4 5-7 5 7 4-4-2 11H5z"/>',
  cat: '<path d="M5 4l3 4h8l3-4v10a7 7 0 0 1-14 0z"/><path d="M9.5 13h.01M14.5 13h.01M11 16h2"/>',
  dog: '<path d="M6 5c-2 0-3 4-2 6l2-1M18 5c2 0 3 4 2 6l-2-1M6 9a6 7 0 0 0 12 0V7a6 4 0 0 0-12 0z"/><path d="M10 11h.01M14 11h.01M11 15h2"/>',
  coffee: '<path d="M4 9h12v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM16 11h2a2 2 0 0 1 0 4h-2M8 3v3M12 3v3"/>',
  pad: '<rect x="2" y="7" width="20" height="11" rx="5"/><path d="M7 11v3M5.5 12.5h3M15 12h.01M17.5 13.5h.01"/>',
  ball: '<circle cx="12" cy="12" r="9"/><path d="M12 7l4 3-1.5 4.5h-5L8 10zM12 7V3M16 10l4-1M14.5 14.5l2 4M9.5 14.5l-2 4M8 10L4 9"/>',
  tree: '<path d="M12 2l5 7h-3l5 7h-6v5h-2v-5H5l5-7H7z"/>',
  snow: '<path d="M12 2v20M3.3 7l17.4 10M3.3 17L20.7 7M9 4l3 2 3-2M9 20l3-2 3 2"/>',
  pumpkin: '<path d="M12 7c-5 0-8 2.5-8 7s3 7 8 7 8-2.5 8-7-3-7-8-7zM12 7c-2 2-2 12 0 14M12 7c2 2 2 12 0 14M12 7c0-2 1-4 3-4"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
  moon: '<path d="M20 14A8 8 0 1 1 10 4a7 7 0 0 0 10 10z"/>',
  popcorn: '<path d="M6 9h12l-1.5 12h-9zM10 9l.5 12M14 9l-.5 12M6 9a2.5 2.5 0 0 1 3-4 3 3 0 0 1 6 0 2.5 2.5 0 0 1 3 4"/>',
  reel: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="7.5" r="1.8"/><circle cx="12" cy="16.5" r="1.8"/><circle cx="7.5" cy="12" r="1.8"/><circle cx="16.5" cy="12" r="1.8"/>',
  bookmark: '<path d="M6 3h12v18l-6-4-6 4z"/>',
  action: '<path d="M13 2L4 14h7l-1 8 9-12h-7z"/>',
  compass: '<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',
  sparkle: '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8zM19 16l.8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8z"/>',
  smile: '<circle cx="12" cy="12" r="9"/><path d="M8 14a4.5 4.5 0 0 0 8 0M9 9.5h.01M15 9.5h.01"/>',
  search: '<circle cx="11" cy="11" r="6.5"/><path d="M20 20l-4.3-4.3"/>',
  cam: '<rect x="2" y="6" width="14" height="12" rx="2"/><path d="M16 10l6-3v10l-6-3"/>',
  masks: '<path d="M3 4h10v6a5 5 0 0 1-10 0zM11 12h10v4a5 5 0 0 1-10 0M6 8h.01M10 8h.01M14 15h.01M18 15h.01"/>',
  house: '<path d="M4 11l8-7 8 7v9h-5v-6H9v6H4z"/>',
  wand: '<path d="M4 20L16 8M14 4v3M18 6h-3M20 10h-3M18 2v2"/>',
  pillars: '<path d="M3 9l9-5 9 5zM5 9v9M9.5 9v9M14.5 9v9M19 9v9M3 21h18"/>',
  ghost: '<path d="M5 21V10a7 7 0 0 1 14 0v11l-2.5-2-2.3 2-2.2-2-2.2 2-2.3-2zM9.5 10h.01M14.5 10h.01"/>',
  note: '<path d="M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"/>',
  question: '<circle cx="12" cy="12" r="9"/><path d="M9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.7.3-1 .9-1 1.7M12 17h.01"/>',
  leaf: '<path d="M5 19c0-9 5-14 15-15-1 10-6 15-15 15zM5 19l7-7"/>',
  heart: '<path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"/>',
  eye: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  timer: '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2.5M10 2h4M12 2v3"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/>',
  hat: '<path d="M3 17c3 2 15 2 18 0M6 16l2-9 4 3 4-3 2 9"/>',
  tag: '<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="7.5" r="1.2"/>',
  classics: '<rect x="3" y="8" width="18" height="12" rx="1.5"/><path d="M3 8l2-4h14l2 4M8 4l-2 4M13 4l-2 4M18 4l-2 4"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  pencil: '<path d="M4 20l1-5L16 4l4 4L9 19zM14 6l4 4"/>',
  monitor: '<rect x="3" y="4" width="18" height="12" rx="1.5"/><path d="M8 20h8M12 16v4"/>',
  usb: '<rect x="8" y="9" width="8" height="12" rx="1.5"/><path d="M9.5 9V3h5v6M11 5h.01M13 5h.01"/>',
  server: '<rect x="3" y="4" width="18" height="7" rx="1.5"/><rect x="3" y="13" width="18" height="7" rx="1.5"/><path d="M7 7.5h.01M7 16.5h.01"/>',
  nas: '<rect x="6" y="3" width="12" height="18" rx="1.5"/><path d="M9 7h6M9 10h6M12 17h.01"/>',
  folder: '<path d="M3 6h6l2 2h10v11H3z"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7"/>',
  checkc: '<circle cx="12" cy="12" r="9"/><path d="M8 12l3 3 5-6"/>',
  chev: '<path d="M9 5l7 7-7 7"/>',
  dn: '<path d="M6 9l6 6 6-6"/>', up: '<path d="M6 15l6-6 6 6"/>',
  cal: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  bin: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
  reset: '<path d="M2 12s4-7 10-7c3 0 5.5 1.6 7.2 3.4M22 12s-4 7-10 7"/><path d="M19.5 3.5v5h-5"/><circle cx="12" cy="12" r="3"/>',
  play: '<path d="M7 4l13 8-13 8z"/>',
  restart: '<path d="M4 12a8 8 0 1 0 2.3-5.6L4 9M4 4v5h5"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  film: '<rect x="3" y="4" width="18" height="16" rx="1"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
  tv: '<rect x="3" y="4" width="18" height="12" rx="1.5"/><path d="M8 20h8M12 16v4"/>',
  trend: '<path d="M3 17l6-6 4 4 8-8M15 7h6v6"/>',
  lock: '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
  refresh: '<path d="M20 12a8 8 0 1 1-2.3-5.6L20 9M20 4v5h-5"/>',
  archive: '<rect x="3" y="4" width="18" height="5" rx="1"/><path d="M5 9v11h14V9M10 13h4"/>',
  sliders: '<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="9" cy="6" r="2"/><circle cx="15" cy="12" r="2"/><circle cx="8" cy="18" r="2"/>',
  sort: '<path d="M4 6h10M4 12h7M4 18h4M18 5v14M15 16l3 3 3-3"/>',
  order: '<path d="M8 20V4M5 7l3-3 3 3M16 4v16M13 17l3 3 3-3"/>',
  grid: '<rect x="4" y="4" width="7" height="7"/><rect x="13" y="4" width="7" height="7"/><rect x="4" y="13" width="7" height="7"/><rect x="13" y="13" width="7" height="7"/>',
  mic: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',
  vol: '<path d="M4 9h4l5-4v14l-5-4H4zM17 9a4 4 0 0 1 0 6"/>',
  sub: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 12h4M13 12h4M7 15h10"/>',
  pin: '<path d="M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12z"/><circle cx="12" cy="9" r="2.5"/>',
  t: '<path d="M5 5h14M12 5v15"/>',
  icons: '<circle cx="7" cy="7" r="3.5"/><rect x="13.5" y="3.5" width="7" height="7"/><path d="M7 13.5l4 7H3z"/><path d="M17 13.5v7M13.5 17h7"/>',
  hash: '<path d="M9 3L7 21M17 3l-2 18M4 9h17M3 15h17"/>',
  heartp: '<path d="M8 21h8M12 17v4M7 4h10v4a5 5 0 0 1-10 0zM7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4"/>',
  care: '<path d="M3 12h4l3-7 4 14 3-7h4"/>',
  books: '<path d="M4 4v16M8 4v16M12 4v16M16 4l4 16"/>',
  skip: '<path d="M5 5l9 7-9 7zM18 5v14"/>',
  wait: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M16 7l3 3M14 9l2 2"/>',
  phone: '<rect x="7" y="2" width="10" height="20" rx="2"/><path d="M11 18h2"/>',
  link: '<path d="M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1"/>',
  rise: '<path d="M3 17l6-6 4 4 8-8M15 7h6v6"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  move: '<path d="M12 3v18M8 7l4-4 4 4M8 17l4 4 4-4"/>',
  hide: '<path d="M3 3l18 18M10.6 5.1A9.9 9.9 0 0 1 12 5c6 0 10 7 10 7a17 17 0 0 1-3 3.6M6.6 6.6C3.6 8.4 2 12 2 12s4 7 10 7a9.6 9.6 0 0 0 4.4-1"/>',
  showe: '<path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
  fix: '<path d="M4 20l6-6M14 4l6 6-4 4-6-6zM9 9l6 6"/>',
  minus: '<circle cx="12" cy="12" r="9"/><path d="M8 12h8"/>',
  ring: '<circle cx="12" cy="12" r="9"/>',
  tvicon: '<rect x="3" y="4" width="18" height="12" rx="1.5"/><path d="M8 20h8M12 16v4"/>',
  sel: '<rect x="4" y="4" width="16" height="16" rx="3"/><path d="M8 12l3 3 5-6"/>',
  cloud: '<path d="M7 18h10a4 4 0 0 0 .5-8A6 6 0 0 0 6 9a4.5 4.5 0 0 0 1 9z"/>',
  from: '<path d="M3 12h13M12 7l5 5-5 5M20 5v14"/>',
  to: '<path d="M21 12H8M12 7l-5 5 5 5M4 5v14"/>',
  down: '<path d="M12 4v11M7 10l5 5 5-5M5 20h14"/>',
  warn: '<path d="M12 4l9 16H3z M12 10v4 M12 17v.5"/>',
  pause: '<path d="M9 5v14M15 5v14"/>',
  x: '<path d="M6 6l12 12M18 6L6 18"/>',
  gauge: '<path d="M4 17a8 8 0 1 1 16 0M12 17l4-5"/>',
  layers: '<path d="M12 4l9 5-9 5-9-5z M3 14l9 5 9-5"/>',
  gear: '<path d="M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"/>',
  image: '<path d="M4 5h16v14H4z M4 16l5-5 4 4 3-3 4 4"/><circle cx="15.5" cy="8.5" r="1.3"/>',
  done: '<path d="M4 12l5 5L20 6"/>',
  drive: '<path d="M3 14h18v5H3z M5 14l2-8h10l2 8 M17 16.5h.5"/>',
  wifi: '<path d="M5 12a10 10 0 0 1 14 0M8.5 15.5a5 5 0 0 1 7 0M12 19h.01"/>',
};
const sv = (k, s = 28, sw = 1.9) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" ` +
  `stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round">${P[k]}</svg>`;

const css = `${[400, 500, 700].map(font).join('')}
*{box-sizing:border-box;margin:0}
body{background:#D0D0D0;font-family:R;color:#fff}
.wrap{padding:2px;background:#D0D0D0;display:inline-block}
.fr{position:relative;width:1920px;overflow:hidden;background:#000}
.fr canvas{position:absolute;left:0;top:0}
.a{position:absolute}
.soft{color:#C9D3E6}
.top{position:absolute;left:52px;right:52px;top:10px;height:66px;display:flex;align-items:center;font-size:32px;z-index:20}
.top .w{height:66px;padding:0 22px;border-radius:20px;display:flex;align-items:center}
.top .w.open{background:rgba(255,255,255,.16);color:rgba(255,255,255,.72)}
.top .w.f{background:#F4F6FB;color:#0B0D12}
.top .user{width:66px;height:66px;border-radius:20px;display:flex;align-items:center;justify-content:center;margin-right:6px}
.top .user .c{width:52px;height:52px;border-radius:26px;border:1.5px solid rgba(255,255,255,.7);display:flex;
  align-items:center;justify-content:center}
.top .user.f{background:#F4F6FB;color:#0B0D12}.top .user.f .c{border-color:#0B0D12}
.dimall{position:absolute;inset:0;background:rgba(0,0,0,.55);z-index:30}
.pop{position:absolute;background:rgba(22,24,28,.99);border:1.5px solid rgba(255,255,255,.7);border-radius:24px;
  box-shadow:0 18px 48px rgba(0,0,0,.85);z-index:40}
.pop.back{filter:brightness(.45);transform:scale(.96);z-index:35}
.mr{display:flex;align-items:center;min-height:66px;padding:10px 22px;border-radius:16px;font-size:27px;gap:22px}
.mr .ic{flex:none;display:flex;width:30px;justify-content:center}
.mr .tx{display:flex;flex-direction:column;flex:1;min-width:0}
.mr .s{font-size:21px;color:#C9D3E6;margin-top:3px}
.mr .v{margin-left:auto;display:flex;align-items:center;gap:10px;font-weight:500;white-space:nowrap}
.mr .v .q{font-weight:400;color:#C9D3E6}
.mr .ar{color:rgba(255,255,255,.45);font-size:28px;font-weight:400;padding:0 4px}
.mr.f{background:#F4F6FB;color:#0B0D12}.mr.f .s,.mr.f .v .q{color:#3b4250}.mr.f .ar{color:#0B0D12}
.mr.dis{opacity:.4}
.gh{display:flex;align-items:center;gap:18px;color:#9AA4B6;font-size:23px;height:52px;padding:0 10px}
.gh:before,.gh:after{content:'';flex:1;height:1px;background:rgba(255,255,255,.25)}
.sep{height:1px;background:rgba(255,255,255,.22);margin:10px 22px}
.sw{width:84px;height:46px;border-radius:23px;position:relative;flex:none}
.sw.on{background:#fff}.sw.on:after{content:'';position:absolute;right:5px;top:5px;width:36px;height:36px;border-radius:18px;background:#16181C}
.sw.off{background:rgba(255,255,255,.22)}.sw.off:after{content:'';position:absolute;left:5px;top:5px;width:36px;height:36px;border-radius:18px;background:#C9D3E6}
.mr.f .sw.on{background:#0B0D12}.mr.f .sw.on:after{background:#fff}
.mr.f .sw.off{background:#C3C8D2}.mr.f .sw.off:after{background:#fff}
.btn{height:66px;padding:0 22px;border-radius:20px;display:inline-flex;align-items:center;gap:12px;font-size:27px;font-weight:500;white-space:nowrap}
.btn.f{background:#F4F6FB;color:#0B0D12}
.btn.art{box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.7)}
.pill{height:46px;padding:0 18px;border-radius:23px;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.75);display:inline-flex;
  align-items:center;justify-content:center;font-size:21px;gap:8px;white-space:nowrap}
.f .pill{box-shadow:inset 0 0 0 1.5px #0B0D12}
.k{position:absolute;border-radius:14px;background:#2a2d33;display:flex;align-items:center;justify-content:center;font-weight:500}
.k.f{background:#F4F6FB;color:#0B0D12}
.kbox{position:absolute;border:1.5px solid rgba(255,255,255,.7);border-radius:22px}
.field{position:absolute;border-radius:18px;background:#2a2d33;display:flex;align-items:center;gap:20px;padding:0 24px;font-size:28px}
.caret{display:inline-block;width:2px;height:34px;background:#fff;margin-left:3px;vertical-align:middle}
.card{position:absolute;border-radius:14px;overflow:hidden}
.card .edge{position:absolute;inset:0;border-radius:14px;box-shadow:inset 0 0 0 1px #fff,inset 0 0 24px rgba(0,0,0,.35)}
.card .ft{position:absolute;left:0;right:0;bottom:0;padding:40px 20px 16px;background:linear-gradient(transparent,rgba(0,0,0,.8));font-size:24px;font-weight:500}
.card .ft div{font-size:19px;font-weight:400;color:#dfe3ea;margin-top:4px}
.card.f{box-shadow:0 0 0 4px #fff}
.badge{position:absolute;width:48px;height:48px;border-radius:24px;background:#fff;box-shadow:0 2px 8px rgba(0,0,0,.5)}
.hd{position:absolute;display:flex;align-items:center;gap:18px;font-size:32px;font-weight:500}
.note{font-size:22px;color:#C9D3E6}
.svc{font-weight:700;letter-spacing:.5px}
`;

function speckScript(h) {
  return `<canvas id="cv" width="1920" height="${h}"></canvas><script>(function(){const c=document.getElementById('cv')` +
    `.getContext('2d');let s=7;const r=()=>(s=(s*16807)%2147483647)/2147483647;const n=Math.round(1920*${h}*0.02);` +
    `for(let i=0;i<n;i++){const a=r()<0.14?0.45:0.07+r()*0.15;c.fillStyle='rgba(255,255,255,'+a.toFixed(2)+')';` +
    `c.fillRect((r()*1920)|0,(r()*${h})|0,1,1);}})();</script>`;
}

// Review copies (owner, 23 Dec 2026): with REVIEW=1, frames named in the folder's review.js are drawn again into
// review/ with numbered amber boxes round what is new and the notes underneath. The clean mock-ups are untouched.
// review.js: { '<frame name>': { title, intro?, notes: [{ find, note, drop?, box?: [x, y, w, h], up? }] } }.
const ANNOTATE = `(spec) => {
  const fr = document.querySelector('.fr');
  const fb = fr.getBoundingClientRect();
  const hit = (txt) => {
    const w = document.createTreeWalker(fr, NodeFilter.SHOW_TEXT);
    let n;
    let best = null;
    while ((n = w.nextNode())) {
      if (n.textContent.includes(txt)) { best = n.parentElement; break; }
    }
    if (!best) {
      for (const e of fr.querySelectorAll('*')) {
        if (e.textContent.includes(txt) && e.getBoundingClientRect().height < 300) best = e;
      }
    }
    return best;
  };
  const out = [];
  spec.notes.forEach((n, i) => {
    let r;
    if (n.box) {
      r = { x: n.box[0], y: n.box[1], w: n.box[2], h: n.box[3] };
    } else {
      let e = hit(n.find);
      if (!e) { out.push({ i, miss: n.find }); return; }
      const lim = n.up === undefined ? 190 : n.up;
      for (;;) {
        const p = e.parentElement;
        if (!p || p === fr) break;
        const b = p.getBoundingClientRect();
        if (b.height > lim || b.width > 1830) break;
        e = p;
      }
      const b = e.getBoundingClientRect();
      r = { x: b.left - fb.left, y: b.top - fb.top, w: b.width, h: b.height };
    }
    const c = n.drop ? '#8a8f99' : '#ffb020';
    const d = document.createElement('div');
    d.style.cssText = 'position:absolute;z-index:99;pointer-events:none;border:4px solid ' + c + ';border-radius:12px;' +
      'left:' + (r.x - 6) + 'px;top:' + (r.y - 3) + 'px;width:' + (r.w + 12) + 'px;height:' + (r.h + 6) + 'px;' +
      (n.drop ? 'background:repeating-linear-gradient(135deg,rgba(20,22,26,.55) 0 14px,rgba(20,22,26,.25) 14px 28px)' : '');
    const t = document.createElement('div');
    t.textContent = String(i + 1);
    t.style.cssText = 'position:absolute;left:-30px;top:50%;margin-top:-24px;width:48px;height:48px;border-radius:24px;background:' + c +
      ';color:#000;font:700 30px/52px R;text-align:center;box-shadow:0 2px 8px rgba(0,0,0,.6)';
    d.appendChild(t);
    fr.appendChild(d);
  });
  return out;
}`;

function reviewPanel(spec) {
  const esc = (x) => String(x).replace(/&/g, '&amp;').replace(/</g, '&lt;');
  const items = spec.notes.map((n, i) => {
    const c = n.drop ? '#8a8f99' : '#ffb020';
    const body = n.drop ? `<s>${esc(n.find)}</s> Dropped by you: skip it.` : esc(n.note);
    return `<div style="display:flex;gap:22px;margin:0 0 22px"><span style="flex:none;width:52px;height:52px;` +
      `border-radius:26px;background:${c};color:#000;font:700 30px/52px R;text-align:center">${i + 1}</span>` +
      `<span style="font-size:36px;line-height:50px;color:#fff">${body}</span></div>`;
  }).join('');
  const intro = spec.intro ? `<div style="font-size:34px;line-height:48px;color:#C9D3E6;margin:0 0 28px">` +
    `${esc(spec.intro)}</div>` : '';
  return `<div class="rev" style="width:1920px;margin:0 2px 2px;padding:44px 60px 28px;background:#0B0D12;` +
    `border-top:6px solid #ffb020;font-family:R"><div style="font-size:48px;font-weight:700;color:#fff;` +
    `margin:0 0 20px">${esc(spec.title)}</div>${intro}${items}</div>`;
}

async function render(outDir, frames) {
  if (process.env.REVIEW) {
    return renderReview(outDir, frames);
  }
  if (process.env.DUMPTEXT) {
    const { chromium } = require('playwright');
    const b = await chromium.launch();
    const p = await b.newPage({ viewport: { width: 1924, height: 1084 } });
    for (const f of frames) {
      await p.setContent(`<html><head><style>${css}</style></head><body><div class="wrap"><div class="fr" ` +
        `style="height:${f.h || 1080}px">${f.html}</div></div></body></html>`);
      const t = await p.evaluate(() => document.querySelector('.fr').innerText);
      console.log(`### ${f.name}\n${t.replace(/\n+/g, ' | ')}`);
    }
    await b.close();
    return;
  }
  const { chromium } = require('playwright');
  fs.mkdirSync(outDir, { recursive: true });
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1924, height: 1084 }, deviceScaleFactor: 1 });
  for (const f of frames) {
    const h = f.h || 1080;
    await p.setViewportSize({ width: 1924, height: h + 4 });
    await p.setContent(`<html><head><style>${css}</style></head><body><div class="wrap"><div class="fr" ` +
      `style="height:${h}px">${speckScript(h)}${f.html}</div></div></body></html>`);
    await p.waitForTimeout(150);
    await (await p.$('.wrap')).screenshot({ path: path.join(outDir, `${f.name}.png`) });
  }
  await b.close();
}

async function renderReview(outDir, frames) {
  const dir = path.dirname(outDir);
  const specs = require(path.join(dir, 'review.js'));
  const rdir = path.join(dir, 'review');
  fs.mkdirSync(rdir, { recursive: true });
  const { chromium } = require('playwright');
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 1924, height: 1084 }, deviceScaleFactor: 1 });
  for (const f of frames) {
    const spec = specs[f.name];
    if (!spec) continue;
    const h = f.h || 1080;
    await p.setViewportSize({ width: 1924, height: h + 4 });
    await p.setContent(`<html><head><style>${css}</style></head><body><div class="wrap"><div class="fr" ` +
      `style="height:${h}px">${speckScript(h)}${f.html}</div>${reviewPanel(spec)}</div></body></html>`);
    await p.waitForTimeout(150);
    const miss = await p.evaluate(`(${ANNOTATE})(${JSON.stringify(spec)})`);
    miss.forEach((m) => console.log(`  MISSING in ${f.name}: note ${m.i + 1} "${m.miss}"`));
    const name = spec.file || f.name;
    await (await p.$('.wrap')).screenshot({ path: path.join(rdir, `${name}.png`) });
  }
  await b.close();
}

// Top bar (RULES §2). open: name of the open page; focus: name focused; user: icon key or null.
function top({ open = 'Home', focus = null, third = '+', user = null, userF = false, clock = '18:40', dot = false } = {}) {
  const w = (t) => `<span class="w${t === focus ? ' f' : t === open && focus !== t ? ' open' : ''}">${t}</span>`;
  const u = user ? `<span class="user${userF ? ' f' : ''}"><span class="c">${sv(user, 28)}</span></span>` : '';
  return `<div class="top">${u}${w('Home')}${w('Movies')}${w('TV Shows')}${w(third)}<span style="margin-left:auto"></span>` +
    `${dot ? '<span style="width:12px;height:12px;border-radius:6px;background:#fff;margin-right:10px"></span>' : ''}` +
    `${w('Files')}${w('Search')}${w('Settings')}<span class="w" style="padding-right:0">${clock}</span></div>`;
}

// Lifted-pen line (RULES §4, R180): margin to margin, 60% white 2.5 px in the middle, 13% and ~1 px at the ends.
function pen(y, x1 = 52, x2 = 1868) {
  const w = x2 - x1;
  return `<svg class="a" style="left:${x1}px;top:${y - 2}px" width="${w}" height="4"><defs><linearGradient id="pg${y}">` +
    '<stop offset="0" stop-color="#fff" stop-opacity=".13"/><stop offset=".5" stop-color="#fff" stop-opacity=".6"/>' +
    `<stop offset="1" stop-color="#fff" stop-opacity=".13"/></linearGradient></defs><path d="M0 1.5 Q${w / 2} 0.75 ${w} ` +
    `1.5 L${w} 2.5 Q${w / 2} 3.25 0 2.5Z" fill="url(#pg${y})"/></svg>`;
}

// Menu / panel row. o: {ic, t, s, v (html), f, tick, chev, step (value), sw ('on'|'off'), dis, q (soft value)}
function mr(o) {
  let v = '';
  if (o.step !== undefined) v = `<span class="ar">‹</span>${o.step}<span class="ar">›</span>`;
  else if (o.v !== undefined) v = o.v;
  if (o.q) v = `<span class="q">${o.q}</span>`;
  if (o.sw) v = `<span class="sw ${o.sw}"></span>`;
  if (o.tick) v += sv('check', 28, 2.2);
  if (o.chev) v += sv('chev', 26, 2);
  if (o.tickSlot && !o.tick) v += '<span style="width:28px"></span>';
  const ic = o.ic === undefined ? '' : `<span class="ic">${o.ic ? sv(o.ic, o.icS || 30) : ''}</span>`;
  return `<div class="mr${o.f ? ' f' : ''}${o.dis ? ' dis' : ''}"${o.style ? ` style="${o.style}"` : ''}>${ic}` +
    `<span class="tx"><span>${o.t}</span>${o.s ? `<span class="s">${o.s}</span>` : ''}</span>` +
    `${v ? `<span class="v">${v}</span>` : ''}</div>`;
}
const gh = (t) => `<div class="gh">${t}</div>`;
const sep = () => '<div class="sep"></div>';
const pop = (x, y, w, inner, cls = '', pad = '14px 14px') =>
  `<div class="pop ${cls}" style="left:${x}px;top:${y}px;width:${w}px;padding:${pad}">${inner}</div>`;

// The one keyboard (RULES §15): number row, lower-case QWERTY, bottom row #+= · mic · Space · Delete · Clear,
// keys in one thin outline. Returns {html, h}. x,y = the outline's top-left, w its width.
function kb(x, y, w, focus = 't') {
  const pad = 14;
  const kw = (w - 2 * pad) / (10 + 9 * 0.13);
  const g = kw * 0.13;
  const kh = kw;
  const fs = Math.round(kw * 0.42);
  let h = '';
  const rows = ['1234567890', 'qwertyuiop', 'asdfghjkl/', '⇧zxcvbnm.@'];
  rows.forEach((r, ri) => [...r].forEach((c, ci) => {
    h += `<div class="k${c === focus ? ' f' : ''}" style="left:${x + pad + ci * (kw + g)}px;top:${y + pad + ri * (kh + g)}px;` +
      `width:${kw}px;height:${kh}px;font-size:${fs}px">${c}</div>`;
  }));
  const by = y + pad + 4 * (kh + g);
  const tot = w - 2 * pad - 4 * g;
  const parts = [['#+=', 110], ['mic', 110], ['Space', 228], ['Delete', 110], ['Clear', 111]];
  let bx = x + pad;
  for (const [t, u] of parts) {
    const ww = tot * u / 669;
    const lab = t === 'mic' ? sv('mic', Math.round(fs * 1.2)) : t;
    h += `<div class="k${t === focus ? ' f' : ''}" style="left:${bx}px;top:${by}px;width:${ww}px;height:${kh}px;` +
      `font-size:${Math.round(fs * 0.8)}px">${lab}</div>`;
    bx += ww + g;
  }
  const H = 2 * pad + 5 * kh + 4 * g;
  return { html: `<div class="kbox" style="left:${x}px;top:${y}px;width:${w}px;height:${H}px"></div>${h}`, h: H };
}

// Supernova mark (RULES §21): two open white rings; outer gap lower right, inner gap upper left.
function mark(s, sw = 0.09) {
  const R1 = 44;
  const R2 = 26;
  const arc = (r, a0, a1) => {
    const p = (a) => [50 + r * Math.cos(a * Math.PI / 180), 50 + r * Math.sin(a * Math.PI / 180)];
    const [x0, y0] = p(a0);
    const [x1, y1] = p(a1);
    return `M${x0.toFixed(1)} ${y0.toFixed(1)}A${r} ${r} 0 1 1 ${x1.toFixed(1)} ${y1.toFixed(1)}`;
  };
  return `<svg width="${s}" height="${s}" viewBox="0 0 100 100" fill="none" stroke="#fff" stroke-width="${100 * sw}" ` +
    `stroke-linecap="round"><path d="${arc(R1, 70, 20)}"/><path d="${arc(R2, 250, 200)}"/></svg>`;
}

// Flags (simplified, RULES §9).
const flag = (c, w = 40) => {
  const h = Math.round(w * 0.66);
  const F = {
    uk: '<rect width="60" height="40" fill="#012169"/><path d="M0 0L60 40M60 0L0 40" stroke="#fff" stroke-width="8"/>' +
      '<path d="M0 0L60 40M60 0L0 40" stroke="#C8102E" stroke-width="3"/><path d="M30 0v40M0 20h60" stroke="#fff" ' +
      'stroke-width="12"/><path d="M30 0v40M0 20h60" stroke="#C8102E" stroke-width="7"/>',
    ca: '<rect width="60" height="40" fill="#fff"/><rect width="15" height="40" fill="#D52B1E"/><rect x="45" width="15" ' +
      'height="40" fill="#D52B1E"/><path d="M30 9l3 6 4-2-1 8 4-2-1 4-6 2v5h-2v-5l-6-2-1-4 4 2-1-8 4 2z" fill="#D52B1E"/>',
  };
  return `<svg width="${w}" height="${h}" viewBox="0 0 60 40" style="border-radius:4px;flex:none">${F[c]}</svg>`;
};

// Pie badge (RULES §14c). frac 0..1, or 'done'.
function badge(x, y, frac) {
  if (frac === 'done') {
    return `<div class="badge" style="left:${x}px;top:${y}px;display:flex;align-items:center;justify-content:center;` +
      `color:#000">${sv('check', 30, 3)}</div>`;
  }
  const a = frac * 2 * Math.PI;
  const r = 21;
  const ex = 24 + r * Math.sin(a);
  const ey = 24 - r * Math.cos(a);
  return `<svg class="a" style="left:${x}px;top:${y}px;filter:drop-shadow(0 2px 4px rgba(0,0,0,.5))" width="48" ` +
    `height="48"><circle cx="24" cy="24" r="24" fill="#fff"/><path d="M24 24L24 3A21 21 0 ${frac > 0.5 ? 1 : 0} 1 ` +
    `${ex.toFixed(1)} ${ey.toFixed(1)}Z" fill="#000"/></svg>`;
}

// Row card, design A (RULES §14c). c: {x, y, t, s, a: [c1, c2], f, b (badge), logo (html)}
function card(c) {
  const w = c.f ? 432 : 400;
  const h = c.f ? 243 : 225;
  const x = c.f ? c.x - 16 : c.x;
  const y = c.f ? c.y - 9 : c.y;
  return `<div class="card${c.f ? ' f' : ''}" style="left:${x}px;top:${y}px;width:${w}px;height:${h}px;` +
    `background:linear-gradient(150deg,${c.a[0]},${c.a[1]})">` +
    `${c.logo ? `<div style="position:absolute;left:0;right:0;top:${c.f ? 70 : 64}px;display:flex;justify-content:center">` +
      `${c.logo}</div>` : ''}` +
    `<div class="ft">${c.t}<div>${c.s}</div></div><div class="edge"></div></div>` +
    `${c.b !== undefined ? badge(x + w - 56, y + 8, c.b) : ''}`;
}

// Library poster card (LIBRARY.md: 276 wide, six a row, 32 px gaps, caption box #141619 ~100 px, three lines).
function poster(p) {
  const s = p.f ? 1.08 : 1;
  const w = 276 * s;
  const ah = 414 * s;
  const ch = 100 * s;
  const x = p.x - (w - 276) / 2;
  const y = p.y - (ah + ch - 514) / 2;
  const sel = p.sel === undefined ? '' : `<div class="a" style="left:${w - 58}px;top:10px;width:48px;height:48px;` +
    `border-radius:24px;${p.sel ? 'background:#fff;color:#000' : 'border:3px solid #fff;background:rgba(0,0,0,.35)'};` +
    `display:flex;align-items:center;justify-content:center">${p.sel ? sv('check', 30, 3) : ''}</div>`;
  return `<div class="card${p.f ? ' f' : ''}" style="left:${x}px;top:${y}px;width:${w}px;height:${ah + ch}px;` +
    `${p.dim ? 'opacity:.35;' : ''}">` +
    `<div class="a" style="left:0;top:0;width:${w}px;height:${ah}px;background:linear-gradient(160deg,${p.a[0]},${p.a[1]})">` +
    `<div class="a" style="inset:0;box-shadow:inset 0 0 24px rgba(0,0,0,.35)"></div></div>` +
    `<div class="a" style="left:0;top:${ah}px;width:${w}px;height:${ch}px;background:#141619;padding:${11 * s}px ${16 * s}px">` +
    `<div style="font-size:${24 * s}px;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${p.t}</div>` +
    `<div style="font-size:${20 * s}px;color:#C9D3E6;margin-top:${4 * s}px">${p.l2}</div>` +
    `<div style="font-size:${20 * s}px;color:#C9D3E6;margin-top:${2 * s}px">${p.l3}</div></div>` +
    `<div class="a" style="inset:0;border-radius:14px;box-shadow:inset 0 0 0 1px #fff"></div>${sel}</div>` +
    `${p.b !== undefined && p.sel === undefined ? badge(x + w - 56, y + 8, p.b) : ''}`;
}

// Hero (RULES §14d): 1816 x 820 at x 52, y 112, text block anchored to the bottom.
function hero(o) {
  const X = 52;
  const Y = o.y || 112;
  const foot = Y + 820;
  const btnTop = foot - 56 - 66;
  const descTop = btnTop - 40 - 72;
  const extraTop = o.extra ? descTop - 16 - 46 : descTop;
  const factsTop = extraTop - 16 - 36;
  const logoFoot = factsTop - 24;
  const btns = o.buttons.map((b) => `<span class="btn ${b.f ? 'f' : 'art'}">${b.ic ? sv(b.ic, 26) : ''}${b.t}</span>`)
    .join('<span style="width:16px;display:inline-block"></span>');
  const facts = `<span style="border:1.5px solid #fff;border-radius:6px;padding:0 8px;font-size:22px;margin-right:14px">` +
    `${o.age}</span>${o.facts}`;
  return `<div class="a" style="left:${X}px;top:${Y}px;width:1816px;height:820px;border-radius:24px;overflow:hidden;` +
    `background:radial-gradient(ellipse at 68% 40%,${o.a[0]},${o.a[1]} 70%)">` +
    '<div class="a" style="inset:0;background:linear-gradient(90deg,rgba(0,0,0,.78),rgba(0,0,0,.2) 55%,transparent)"></div>' +
    '<div class="a" style="inset:0;background:linear-gradient(0deg,rgba(0,0,0,.4),transparent 30%)"></div>' +
    '<div class="a" style="inset:0;border-radius:24px;box-shadow:inset 0 0 0 1px #fff,inset 0 0 24px rgba(0,0,0,.35)"></div></div>' +
    `<div class="a" style="left:${X + 64}px;top:${logoFoot - 110}px;height:110px;display:flex;align-items:flex-end;` +
    `font-size:84px;font-weight:700;letter-spacing:4px;color:#F2EDE2;text-transform:uppercase">${o.logo}</div>` +
    (o.extra ? `<div class="a" style="left:${X + 64}px;top:${extraTop}px;display:flex;gap:12px">${o.extra}</div>` : '') +
    `<div class="a" style="left:${X + 64}px;top:${factsTop}px;height:36px;display:flex;align-items:center;font-size:27px">` +
    `${facts}</div>` +
    `<div class="a" style="left:${X + 64}px;top:${descTop}px;width:900px;font-size:26px;line-height:36px;color:#e6e9ef">` +
    `${o.desc}</div>` +
    `<div class="a" style="left:${X + 64}px;top:${btnTop}px;display:flex">${btns}</div>` +
    (o.dots ? `<div class="a" style="left:${X + 1816 - 64 - 150}px;top:${btnTop + 26}px;display:flex;gap:12px">` +
      [1, 0, 0, 0, 0, 0].map((d) => `<span style="width:${d ? 30 : 12}px;height:12px;border-radius:6px;` +
        `background:${d ? '#fff' : 'rgba(255,255,255,.4)'}"></span>`).join('') + '</div>' : '');
}

const head = (x, y, ic, t, extra = '') => `<div class="hd" style="left:${x}px;top:${y}px">${sv(ic, 32)}${t}` +
  `${extra ? `<span class="note" style="font-weight:400;font-size:24px;margin-left:6px">${extra}</span>` : ''}</div>`;

// Undo notice (RULES §7b): centred at the foot, Understood (focused) · Undo, a line running down.
function undo(H, ic, line1, line2, y) {
  const w = 1000;
  const top = y || H - 54 - 150;
  return `<div class="pop" style="left:${960 - w / 2}px;top:${top}px;width:${w}px;padding:22px 26px 30px;display:flex;` +
    `align-items:center;gap:22px">${sv(ic, 34)}<div style="flex:1"><div style="font-size:27px;font-weight:500">${line1}` +
    `</div>${line2 ? `<div class="note" style="margin-top:4px">${line2}</div>` : ''}</div>` +
    `<span class="btn f">Understood</span><span class="btn">${sv('restart', 26)}Undo</span>` +
    '<div class="a" style="left:26px;bottom:12px;height:3px;width:62%;background:#fff;border-radius:2px"></div></div>';
}

const svcLogo = (n, s = 40) => {
  const L = { Netflix: ['NETFLIX', '#E50914'], Prime: ['prime video', '#00A8E1'], Disney: ['Disney+', '#4A8DFF'] }[n];
  return `<span class="svc" style="font-size:${s}px;color:${L[1]};text-shadow:0 2px 6px rgba(0,0,0,.6)">${L[0]}</span>`;
};


// Shared tab row (Files and Settings, RULES §4): boxes from y 116, the open tab white with its underline 12 px under
// the letters, the lifted-pen line 12 px below the boxes. tabs: [[icon, name, badge]]; right: html at the right end.
function tabRow(tabs, open, right = '', focus = null) {
  const t = tabs.map(([i, n, b]) => {
    const isOpen = n === open;
    const f = n === focus;
    const col = f ? '#0B0D12' : isOpen ? '#fff' : '#9AA4B6';
    const badge = b ? `<span style="margin-left:4px;min-width:30px;height:30px;border-radius:15px;padding:0 8px;` +
      `background:${f ? '#0B0D12' : '#fff'};color:${f ? '#fff' : '#000'};font-size:19px;font-weight:700;display:flex;` +
      `align-items:center;justify-content:center">${b}</span>` : '';
    const ul = isOpen && !f ? '<span style="position:absolute;left:22px;right:22px;top:56px;height:3px;' +
      'border-radius:2px;background:rgba(255,255,255,.45)"></span>' : '';
    return `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;position:relative;` +
      `border-radius:20px;color:${col};${f ? 'background:#F4F6FB;' : ''}">${sv(i, 26)}${n}${badge}${ul}</span>`;
  }).join('');
  return `<div class="a" style="left:52px;top:116px;display:flex;gap:16px;font-size:28px">${t}</div>` +
    `<div class="a" style="right:52px;top:116px;height:66px;display:flex;align-items:center;gap:12px;font-size:26px">` +
    `${right}</div>` + pen(194);
}

// Flat-page row (Files and Settings, RULES §1/§14): 128 px (96 without a second line), icon or thumbnail, name,
// second line, pill in a fixed column, inline buttons on the focused row, control on the right.
function prow(r, x = 52, w = 1816) {
  const f = r.f;
  const h = r.s ? 128 : 96;
  const lead = r.thumb ? `<span style="width:128px;height:72px;border-radius:8px;flex:none;background:` +
    `linear-gradient(135deg,${r.thumb[0]},${r.thumb[1]});box-shadow:inset 0 0 0 1px #fff"></span>` : sv(r.ic, 32);
  const inkSoft = f ? '#3b4250' : '#C9D3E6';
  const bar = r.bar !== undefined ? `<div style="margin-top:10px;width:520px;height:6px;border-radius:3px;` +
    `background:${f ? 'rgba(11,13,18,.18)' : 'rgba(255,255,255,.2)'}"><div style="width:${r.bar * 100}%;height:6px;` +
    `border-radius:3px;background:${f ? '#0B0D12' : '#fff'}"></div></div>` : '';
  const pill = r.pill !== undefined ? `<div style="width:260px;flex:none">${r.pill ? `<span class="pill" ` +
    `style="width:236px;justify-content:center">${r.pill}</span>` : ''}</div>` : '';
  const btns = f && r.btns ? r.btns.map((b, i) => `<span class="btn" style="${i === (r.bf || 0) ?
    'background:#0B0D12;color:#fff' : 'color:#0B0D12'}">${b[0] ? sv(b[0], 26) : ''}${b[1]}</span>`).join('') : '';
  let ctl = '';
  if (r.step !== undefined) {
    ctl = `<span style="display:flex;align-items:center;font-size:30px;font-weight:500"><span style="color:` +
      `${f ? '#0B0D12' : 'rgba(255,255,255,.45)'};padding:0 10px">‹</span>${r.step}<span style="color:` +
      `${f ? '#0B0D12' : 'rgba(255,255,255,.45)'};padding:0 10px">›</span></span>`;
  } else if (r.sw) {
    ctl = `<span class="mr${f ? ' f' : ''}" style="padding:0;min-height:0;background:none"><span class="sw ${r.sw}">` +
      '</span></span>';
  } else if (r.v !== undefined) {
    ctl = `<span style="font-size:30px;font-weight:500">${r.v}</span>`;
  } else if (r.act) {
    ctl = `<span style="font-size:30px;font-weight:500">${r.act}</span>`;
  }
  const chev = r.chev ? sv('chev', 30, 2) : '';
  const line = r.line ? `<div class="a" style="left:${x + 28}px;top:${r.y + h}px;width:${w - 56}px;height:1px;` +
    'background:rgba(255,255,255,.1)"></div>' : '';
  return `<div class="a${f ? ' f' : ''}" style="left:${x}px;top:${r.y}px;width:${w}px;height:${h}px;border-radius:20px;` +
    `display:flex;align-items:center;padding:0 28px;gap:28px;${f ? 'background:#F4F6FB;color:#0B0D12' : ''}">${lead}` +
    `<div style="width:${r.tw || 760}px;flex:none"><div style="font-size:36px">${r.t}</div>` +
    (r.s ? `<div style="font-size:27px;margin-top:4px;color:${r.red && !f ? '#ff9a8a' : inkSoft}">${r.s}</div>` : '') +
    `${bar}</div>${pill}<div style="margin-left:auto;display:flex;align-items:center;gap:18px">${btns}${ctl}${chev}` +
    `</div></div>${line}`;
}

module.exports = { tabRow, prow, sv, P, render, top, pen, mr, gh, sep, pop, kb, mark, flag, badge, card, poster, hero, head, undo,
  svcLogo };
