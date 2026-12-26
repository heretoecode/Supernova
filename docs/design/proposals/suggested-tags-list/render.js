// Suggested tags in the Tags list (owner, 26 Dec 2026): More › Tags on any title shows up to three suggestions
// for that title above Users and Tags. Made-up titles. Builds on users-tags-v8 frames 06 and 16.
const C = require('../redraw-0159/common.js');
const { sv, mr, gh, pop } = C;
const A = [['#7a3a2a', '#2a1410'], ['#2f5a46', '#0f1f18'], ['#4d3a6e', '#191326'], ['#7a6128', '#2a210d'],
  ['#2f4f7a', '#0f1a2a']];
function home() {
  let h = C.top({ open: 'Home', third: 'Documentaries', user: 'person' });
  h += C.hero({ logo: 'Whisper Valley', age: 'PG', facts: '2001 · 2 h 5 min · Animation, Fantasy, Family',
    desc: 'A girl who wanders into a hidden valley must work in a spirit bathhouse to free her parents.',
    buttons: [{ t: 'Play' }, { t: 'More', f: true }], dots: true, a: ['#5a7a5a', '#12201a'] });
  h += C.head(52, 976, 'film', 'Recently Added');
  [0, 1, 2, 3, 4].forEach((i) => { h += C.card({ x: 52 + i * 440, y: 1040, t: '', s: '', a: A[i] }); });
  return h;
}
const menu = gh('Playback') + mr({ ic: 'restart', t: 'Play from the start' }) + gh('Library') +
  mr({ ic: 'checkc', t: 'Mark as watched' }) + mr({ ic: 'tag', t: 'Tags', s: 'Me', chev: true, f: true }) +
  mr({ ic: 'fix', t: 'Fix match' }) + mr({ ic: 'minus', t: 'Remove from library' }) + gh('Files & Media') +
  mr({ ic: 'bin', t: 'Delete file' });
const X = 470;
const Y = 150;
const W = 660;
const sug = (o) => mr({ ic: o.ic, t: o.t, s: o.s, f: o.f, tick: o.tick, tickSlot: true });
const list1 = gh('Suggested') +
  sug({ ic: 'cat', t: 'New: Ghibli', s: '9 Studio Ghibli films, none tagged yet', f: true }) +
  sug({ ic: 'classics', t: 'Classics', s: 'Looks like your Classics' }) +
  sug({ ic: 'smile', t: 'Family', s: 'Its genres include Family' }) +
  gh('Users') + mr({ ic: 'person', t: 'Me', tick: true }) + mr({ ic: 'flower', t: 'Alex', tickSlot: true }) +
  mr({ ic: 'two', t: 'Together', tickSlot: true }) +
  gh('Tags') + mr({ ic: 'tree', t: 'Christmas', tickSlot: true }) + mr({ ic: 'bookmark', t: 'Watch Again', tickSlot: true }) +
  mr({ ic: 'plus', t: 'New tag', tickSlot: true });
const list2 = gh('Suggested') +
  sug({ ic: 'classics', t: 'Classics', s: 'Looks like your Classics' }) +
  sug({ ic: 'smile', t: 'Family', s: 'Its genres include Family' }) +
  gh('Users') + mr({ ic: 'person', t: 'Me', tick: true }) + mr({ ic: 'flower', t: 'Alex', tickSlot: true }) +
  mr({ ic: 'two', t: 'Together', tickSlot: true }) +
  gh('Tags') + mr({ ic: 'tree', t: 'Christmas', tickSlot: true }) + mr({ ic: 'cat', t: 'Ghibli', tick: true }) +
  mr({ ic: 'bookmark', t: 'Watch Again', tickSlot: true }) +
  mr({ ic: 'plus', t: 'New tag', tickSlot: true });
const notice = C.undo(1080, 'cat', 'Ghibli made · Whisper Valley tagged',
  'The other 8 Studio Ghibli films are in Library Care › Suggested tags.', 880);
const frames = [
  { name: '01-tags-list-suggested', html: home() + pop(X, Y, 520, menu, 'back') + pop(X, Y, W, list1) },
  { name: '02-after-new-tag', html: home() + pop(X, Y, 520, menu, 'back') + pop(X, Y, W, list2) + notice },
];
C.render(__dirname, frames);
