// Review copies for the owner (23 Dec 2026). Approved before.
module.exports = {
  '01-customise-home': { file: '01 Customise Home - add a Trakt list - review', title: '01 Customise Home', notes: [
      { find: 'Your Trakt list', note: 'A Trakt-list row sits with your other rows: move, hide or edit it like any row.' },
      { find: 'What you can stream from a list', note: 'Add a Trakt list: a new kind of row.' },
      { find: '21 on your services', note: 'On Home the row shows what you can stream, with the service on each card.' }] },
  '02-add-a-trakt-list': { file: '02 Choose a list - review', title: '02 Choose a list', notes: [
      { find: 'Search lists, or paste a link', note: 'Search Trakt\'s lists, or paste a link from the phone app.' },
      { find: 'To see your own lists here', note: 'Your own lists, after signing in (picture 04).' },
      { find: 'Trending on Trakt', up: 60, note: 'Trending and popular lists to pick from.' }] },
  '03-typing': { file: '03 Searching lists - review', title: '03 Searching', notes: [
      { find: '3 Lists Match', up: 60, note: 'Matches as you type, with who made each and its size.' },
      { find: 'Choose a list on the left.', note: 'The row\'s settings fill in once you pick one.' }] },
  '03b-sign-in-here': { file: '04 Signing in to Trakt - review', title: '04 Signing in to Trakt', notes: [
      { find: 'AB12-CD34', note: 'A code to enter on your phone, or scan the QR code.' },
      { find: 'Waiting for you to confirm', note: 'It carries on by itself once you confirm; Back cancels.' },
      { find: 'This only lets Supernova read', note: 'Read-only access.' }] },
  '04-list-chosen': { file: '05 List chosen - the row settings - review', title: '05 List chosen', notes: [
      { find: 'Netflix 9 · Prime Video 7', note: 'How many of its titles you can stream, by service.' },
      { find: 'Row name', note: 'Name, icon and how many titles.' },
      { find: 'Add row', note: 'Add row puts it on Home.' }] },
  '05-home-row': { file: '06 The row on Home - review', title: '06 The row on Home', notes: [
      { find: 'Films to Watch', up: 60, note: 'Your list as a row: only titles you can stream and don\'t have, each marked with its service. OK opens the streaming app.' }] }
};
