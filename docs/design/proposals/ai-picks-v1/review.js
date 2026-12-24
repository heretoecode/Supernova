// Review copies for the owner (23 Dec 2026).
module.exports = {
  '01-surprise-me-choices': { file: '01 Surprise me - the choices - review', title: '01 Surprise me: the choices', notes: [
      { find: 'Surprise me', up: 70, note: 'A new Surprise me button at the end of a library page\'s toolbar opens this panel.' },
      { find: 'Only unwatched', note: 'Only unwatched titles.' },
      { find: 'Genre', note: 'A genre, or Any.' },
      { find: 'Under 2 hours', note: 'Length: any, under 90 minutes, under 2 hours…' },
      { find: 'Rated at least', note: 'Lowest rating to consider.' },
      { find: 'For', box: [1132, 470, 712, 52], note: 'Whose library it picks from (users and tags).' },
      { find: 'Pick one · 38 fit', note: 'Shows how many titles fit before you press it.' }] },
  '02-surprise-me-pick': { file: '02 Surprise me - the pick - review', title: '02 Surprise me: the pick', notes: [
      { find: 'Tonight, how about', up: 120, note: 'One title, with its poster and details.' },
      { find: 'Unwatched · under 2 hours', note: 'Why it fits your choices.' },
      { find: 'Another', up: 80, note: 'Play, Another (never repeats a title that evening) or Details.' }] },
  '03-home-tonight-rows': { file: '03 Home - Something for Tonight, Under 90 Minutes, Hidden Gems - review', title: '03 Home: three optional rows',
    intro: 'Each row can be switched on or off in Customise Home.', notes: [
      { find: 'Something for Tonight', up: 60, note: 'Something for Tonight: unwatched, under 2 hours, highly rated. Changes each day.' },
      { find: 'Under 90 Minutes', up: 60, note: 'Under 90 Minutes: unwatched, for a short evening.' },
      { find: 'Hidden Gems', up: 60, note: 'Hidden Gems: rated highly, in your library over a year, never opened.' }] },
  '04-what-did-they-say': { file: '04 What did they say - back 10 s with subtitles - review', title: '04 What did they say?',
    intro: 'One press (holding Left is the suggestion: your call) jumps back 10 seconds and turns subtitles on until you\'re past that moment, then they turn off by themselves.', notes: [
      { find: 'Back 10 s', note: 'A small notice says what happened and when subtitles turn off again.' },
      { find: 'untied', box: [600, 938, 720, 56], note: 'The missed line, now with its subtitle.' }] },
  '05-worth-upgrading': { file: '05 Library Care - Worth a Better Copy - review', title: '05 Library Care › Worth Upgrading', notes: [
      { find: 'Worth a Better Copy', up: 60, note: 'A new Library Care list: weak copies, worst first.' },
      { find: 'Low quality', up: 50, note: 'Each title gets one label: low quality, old format, stereo only, low bitrate, mixed quality across seasons.' },
      { find: 'Find a better copy', up: 50, note: 'Asks Radarr (films) or Sonarr (shows) to search for a better copy. Needs the Seerr / *arr connection first.' },
      { find: 'Keep this one', up: 50, note: 'Takes the title off this list.' }] },
  '06-worth-upgrading-searching': { file: '06 After Find a better copy - Radarr searching - review', title: '06 After Find a better copy', notes: [
      { find: 'Downloading 31%', note: 'Its row shows the better copy downloading.' },
      { find: 'Radarr is searching', up: 200, note: 'The old copy stays until the new one arrives; your progress carries over.' }] },
  '07-playing-at-its-best-all-good': { file: '07 Playing at its best - all good - review', title: '07 Playing at its best? (all good)',
    intro: 'A panel in the player, from Settings in the controls.', notes: [
      { find: 'All good', up: 120, note: 'The verdict first, in plain words.' },
      { find: 'Frame rate', note: 'Picture: format, frame rate against the TV\'s, decoder, dropped frames.' },
      { find: 'To the amplifier', note: 'Sound: format, and whether it reaches the amplifier untouched.' },
      { find: 'Seedbox', note: 'Connection: speed against what the film needs, and the buffer.' }] },
  '08-playing-at-its-best-problem': { file: '08 Playing at its best - one thing to fix - review', title: '08 Playing at its best? (a problem)', notes: [
      { find: 'One thing to fix', up: 120, note: 'What\'s wrong and what it causes, in plain words.' },
      { find: 'Turn it on', note: 'A button that fixes it there and then.' },
      { find: 'TV at 60 Hz', note: 'Faulty values in red.' },
      { find: '212 in 10 min', note: 'And their effect: dropped frames.' }] }
};
