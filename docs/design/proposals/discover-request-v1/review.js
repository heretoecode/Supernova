// Review copies for the owner (23 Dec 2026). Order: the request journey first, then each other part.
module.exports = {
  '01-search-not-in-library': { file: '01 Search - titles not in your library - review', title: '01 Search: titles not in your library',
    intro: 'Typing "iron": your own titles first, then what you don\'t have, from Seerr.', notes: [
      { find: 'Season 3 not in library', note: 'A show you have part of says what\'s missing.' },
      { find: 'Not in Your Library', up: 80, note: 'New section under your own results: titles you don\'t have yet.' },
      { find: 'Iron Harbour', note: 'One pill per title says where it stands: Request…' },
      { find: 'Downloading 43%', note: '…already downloading, with progress…' },
      { find: 'Waiting for approval', note: '…requested and waiting for approval in Seerr…' },
      { find: 'Out 14 Feb', note: '…or not out yet, with its date.' },
      { find: 'What you can search', up: 600, note: 'The help box now says you can search titles not in your library too.' }] },
  '03-details-not-in-library': { file: '02 A title\'s page with Request - review', title: '02 A title\'s page with Request', notes: [
      { find: 'Not in your library', note: 'A title you don\'t have opens the normal page, marked "Not in your library".' },
      { find: 'Request', up: 90, note: 'Request is the first button, where Play would be. Trailer and More as usual.' }] },
  '04-request-seasons': { file: '03 Requesting a show - choose seasons - review', title: '03 Requesting a show: choose seasons',
    intro: 'No quality choice: you have one Radarr and one Sonarr, so it just goes.', notes: [
      { find: 'All seasons', note: 'All seasons, and new ones as they come out; or pick seasons below.' },
      { find: 'Season 1', up: 70, note: 'Tick the seasons you want.' },
      { find: 'Request as', note: 'Which Seerr user the request is sent as.' },
      { find: 'Request 2 seasons', note: 'The button says what will be requested.' }] },
  '05-requested-state': { file: '04 After requesting - downloading - review', title: '04 After requesting: downloading', notes: [
      { find: 'Downloading · 43%', note: 'The page\'s pill now shows progress.' },
      { find: 'Season 1 · 43% · about 20 min', note: 'The first button becomes the progress, with time left. It turns into Play when it arrives.' },
      { find: 'Requested: Seasons 1 and 2', up: 200, note: 'The usual notice at the foot, with Undo to cancel the request.' }] },
  '12-your-requests': { file: '05 Your Requests list - review', title: '05 Your Requests (Files › Your Library)', notes: [
      { find: 'Your Requests', note: 'A new page in Your Library: everything requested, from Seerr.' },
      { find: 'Rust and Iron', note: 'On their way, each with its state and who asked. The focused row offers Cancel request.' },
      { find: 'Arrived', up: 60, note: 'Arrived in the last 30 days.' }] },
  '02-search-landing-discover': { file: '06 Search before typing - Trending, Popular, Coming Soon - review', title: '06 Search before you type: Discover', notes: [
      { find: 'Trending This Week', up: 60, note: 'Trending this week, from Trakt. Titles you have say "In library".' },
      { find: 'Popular', up: 60, note: 'Popular, from TMDB.' },
      { find: 'Coming Soon', up: 60, note: 'Coming Soon: films and new seasons on their way, with dates.' },
      { find: 'Genres in Your Library', up: 60, note: 'Genres and people from your own library, as shortcuts.' }] },
  '06-tv-gaps': { file: '07 Missing episodes and seasons - review', title: '07 A show\'s Episodes: what\'s missing', notes: [
      { find: '3 of 8 episodes in your library', note: 'A season you have part of says how much.' },
      { find: 'E4 · Not in your library', note: 'Missing episodes shown greyed, with their air date.' },
      { find: 'Request the rest of Season 2', note: 'One button to request the rest of the season.' },
      { find: 'Request Season 3', note: 'A whole missing season, greyed, with Request.' }] },
  '07-collection-row': { file: '08 Missing films in a collection - review', title: '08 A film\'s collection: the ones you\'re missing', notes: [
      { find: 'In This Collection', up: 60, note: 'New row: the rest of the series, "2 of 4 in your library".' },
      { find: 'Iron Coast: Tides', note: 'Missing films with a Request pill.' },
      { find: 'Iron Coast: Final', note: 'One already requested says so.' }] },
  '08-person-page': { file: '09 Person page (whole page) - review', title: '09 A person\'s page (whole page)', notes: [
      { find: 'Ada Morrow', up: 200, note: 'Photo, name, roles, born; a short biography from TMDB.' },
      { find: 'In your library: 6', note: 'Jump to what you have, or all their titles; their Trakt page.' },
      { find: 'In Your Library', up: 60, note: 'What you have by them.' },
      { find: 'Known For', up: 60, note: 'Known For, with Request on those you don\'t have.' },
      { find: 'All Titles', up: 60, note: 'Everything, newest first, each with its state.' }] },
  '09-home-coming-to-your-library': { file: '10 Home - Coming to Your Library row - review', title: '10 Home: Coming to Your Library (Sonarr calendar)', notes: [
      { find: 'Coming to Your Library', up: 60, note: 'New Home row: upcoming episodes of shows you have, and what you\'ve requested, soonest first.' },
      { find: 'Arriving now', note: 'Something downloading right now shows its progress.' },
      { find: 'Tonight · S3 E5', note: 'Each card says when: Tonight, Friday, a date.' }] },
  '10-settings-services-requests': { file: '11 Settings - Services tab with Requests - review', title: '11 Settings › Services', notes: [
      { find: 'Connected · requesting as Me', note: 'Seerr: connect it (picture 12).' },
      { find: 'Titles not in your library in Search', note: 'Switches for each part: Search results…' },
      { find: 'Discover on Search', note: '…Discover before you type…' },
      { find: 'Missing episodes and seasons', note: '…missing episodes…' },
      { find: 'Missing films in a collection', note: '…and missing films.' },
      { find: 'For the calendar of upcoming episodes', note: 'Sonarr: only needed for the calendar row.' },
      { find: 'Upcoming episodes and what you', note: 'The Home row on or off, and how far ahead it looks.' }] },
  '11-seerr-panel': { file: '12 Connecting Seerr - review', title: '12 Connecting Seerr', notes: [
      { find: 'requests.example.net', note: 'Address of your Seerr server, with the port (made-up example).' },
      { find: '3f9a', note: 'API key: typed or pasted from the phone app; never shown in full, never in backups or reports.' },
      { find: 'Connected · Seerr 2.4', note: 'Test: checks it works.' },
      { find: 'Ask before requesting', note: 'Ask before requesting: one more OK showing what will be requested. Your call: on or off?' }] }
};
