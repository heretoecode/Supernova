const C = require('/home/user/Supernova/docs/design/proposals/redraw-0159/common.js');
const { mr, gh, sep, pop, sv, render } = C;
const menu = (tags, f) => [
  gh('Library'),
  mr({ ic: 'check', t: 'Mark as watched', f: f === 'w' }),
  tags,
  mr({ ic: 'pencil', t: 'Fix match' }),
  mr({ ic: 'books', t: 'Remove from library' }),
  gh('Files &amp; Media'),
  mr({ ic: 'sub', t: 'Subtitles' }),
  mr({ ic: 'image', t: 'Artwork' }),
  mr({ ic: 'list', t: 'Full description' }),
  mr({ ic: 'bin', t: 'Delete file' }),
  sep(),
  mr({ ic: 'link', t: 'TMDB page QR code' }),
].join('');
const cap = (x, t) => `<div class="a" style="left:${x}px;top:70px;font-size:30px;font-weight:500">${t}</div>`;
const now = mr({ ic: 'tag', t: 'Tags', s: 'None yet', chev: true, f: true });
const p1 = mr({ ic: 'tag', t: 'Tags', q: 'None yet', chev: true, f: true });
const p2 = mr({ ic: 'tag', t: 'Tags', q: 'Christmas, Ghibli…', chev: true, f: true });
const html = '<div style="position:absolute;inset:0;background:#000"></div>' +
  cap(70, '1 · Today') + cap(690, '2 · Proposed') + cap(1310, '3 · Proposed, with tags') +
  pop(60, 130, 540, menu(now)) + pop(680, 130, 540, menu(p1)) + pop(1300, 130, 540, menu(p2));
render(__dirname, [{ name: '278-tags-row', html }]);
