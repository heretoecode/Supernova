// Open tab shown by an underline (today) or by the top bar's grey box (proposed). Owner's idea, 27 Dec 2026.
// The remote is down in the Extras rows; the top bar has Home open. Made-up show.
const C = require('../redraw-0159/common.js');
const { sv, top, pen, card, head, render } = C;
const strip = '<div class="a" style="left:52px;top:-24px;width:1816px;height:120px;border-radius:0 0 24px 24px;overflow:hidden;' +
  'background:linear-gradient(90deg,#3a3226,#5a4c38 50%,#2a241c)"><div class="a" style="inset:0;' +
  'background:linear-gradient(0deg,rgba(0,0,0,.25),rgba(0,0,0,.65))"></div><div class="a" style="inset:0;' +
  'border-radius:0 0 24px 24px;box-shadow:inset 0 0 0 1px #fff"></div></div>';
const TABS = [['info', 'Details'], ['tvicon', 'Episodes'], ['play', 'Extras'], ['sparkle', 'More Like This']];
function tabs(style) {
  const t = TABS.map(([i, n]) => {
    const open = n === 'Extras';
    const ul = open && style === 'line' ? '<span style="position:absolute;left:22px;right:22px;top:56px;height:3px;' +
      'border-radius:2px;background:#fff"></span>' : '';
    const box = open && style === 'box' ? 'background:rgba(255,255,255,.16);color:rgba(255,255,255,.72);' : '';
    const col = open ? '#fff' : '#9AA4B6';
    return `<span style="height:66px;padding:0 22px;display:flex;align-items:center;gap:12px;position:relative;` +
      `border-radius:20px;color:${col};${box}">${sv(i, 26)}${n}${ul}</span>`;
  }).join('');
  return `<div class="a" style="left:52px;top:116px;display:flex;gap:16px;font-size:28px">${t}</div>` + pen(194);
}
const A = [['#5a4a3a', '#1f1812'], ['#3a4a3a', '#141c14'], ['#4a3a4a', '#1a121a'], ['#3a4250', '#12161c']];
function rows() {
  let h = head(52, 236, 'play', 'Trailers');
  h += card({ x: 52, y: 300, f: true, a: A[0], t: 'Official Trailer', s: '2 min' });
  h += card({ x: 484, y: 300, a: A[1], t: 'Teaser Trailer', s: '1 min' });
  h += head(52, 589, 'film', 'Teasers');
  [0, 1, 2].forEach((i) => { h += card({ x: 52 + i * 432, y: 653, a: A[(i + 2) % 4], t: ['Made in the City', 'New in Town', 'Teaser'][i], s: '1 min' }); });
  h += head(52, 942, 'cam', 'Behind the Scenes');
  [0, 1, 2, 3].forEach((i) => { h += card({ x: 52 + i * 432, y: 1006, a: A[i], t: '', s: '' }); });
  h += '<div class="a" style="left:0;right:0;top:930px;height:150px;background:linear-gradient(transparent,rgba(0,0,0,.55) 35%,#000 92%)"></div>' +
    `<div class="a" style="left:940px;top:1028px;color:rgba(255,255,255,.6)">${sv('dn', 30)}</div>`;
  return h;
}
const page = (style) => strip + top({ open: 'Home', third: 'Documentaries', clock: '01:20' }) + tabs(style) + rows();
render(__dirname, [{ name: '01-today-underline', html: page('line') }, { name: '02-proposed-grey-box', html: page('box') }]);
