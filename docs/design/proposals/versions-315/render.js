// #315: the versions menu says where each copy is (owner's walkthrough, 26 Dec 2026). Made-up show.
const C = require('/home/user/Supernova/docs/design/proposals/redraw-0159/common.js');
const { mr, pop, sv, render, top, tabRow, card, head } = C;
const lhead = (ic, t) => `<div class="gh" style="color:#C9D3E6;font-size:24px;padding:4px 10px 8px">` +
  `<span style="display:flex;align-items:center;gap:12px">${sv(ic, 24)}${t}</span></div>`;
const page = top({ open: 'TV Shows', clock: '10:24' }) +
  tabRow([['info', 'Details'], ['tvicon', 'Episodes'], ['play', 'Extras'], ['sparkle', 'More Like This']], 'Episodes') +
  head(52, 236, 'tvicon', 'Season 1') +
  card({ x: 52, y: 300, a: ['#3c4a5c', '#1d2530'], t: '1 · The Long Night', s: '58 min' }) +
  card({ x: 484, y: 300, f: true, a: ['#4a5a6e', '#26303c'], t: '2 · Northern Lights', s: '54 min' }) +
  card({ x: 916, y: 300, a: ['#5a6e80', '#2a3644'], t: '3 · The Crossing', s: '56 min' }) +
  card({ x: 1348, y: 300, a: ['#384050', '#1a1e28'], t: '4 · Frost', s: '52 min' });
const row = (ic, where, f, tick) => mr({ ic, t: '720p · H.264 · AAC 5.1', s: `0.9 GB · ${where}`, f, tick, tickSlot: true });
const menu = lhead('layers', 'Choose a Copy') + row('tvicon', 'On this Shield', true, true) + row('server', 'SFTP 1', false, false);
const f1 = page + pop(484, 568, 560, menu);
render(__dirname, [{ name: '01-versions-say-where', html: f1 }]);
