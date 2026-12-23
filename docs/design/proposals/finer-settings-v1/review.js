// Review copies for the owner (23 Dec 2026): numbered boxes and notes. REVIEW=1 node render.js -> review/.
module.exports = {
  '01-playback': { file: '01 Playback tab (whole page) - review', title: '01 Settings › Playback (whole page)',
    intro: 'Boxed rows are new; the rest already exist and are shown for context.', notes: [
      { find: 'Show end time', note: 'Show end time: "Ends at 22:41" beside the time left in the player.' },
      { find: 'Jump back', note: 'Jump back: what one press of Left does (5, 10, 15, 30 or 60 s). Holding still speeds up, starting from this step.' },
      { find: 'Jump forward', note: 'Jump forward: the same for Right. Back and forward are separate: short back, longer forward.' },
      { find: 'Which version plays', note: 'Which version plays: when you have two copies of a title (e.g. 4K and 1080p), which one Play picks.' },
      { find: 'Go back a little', note: 'Go back a little: a resumed video starts a few seconds before where you stopped.' },
      { find: 'Counts as watched at', note: 'Counts as watched at: when a title is marked watched and leaves Continue Watching.' },
      { find: 'Up Next card', note: 'Up Next card: the next episode offered as the credits roll (picture 02).' },
      { find: 'Show it before the end', note: 'Show it before the end: when the card appears if the credits\' timing isn\'t known.' },
      { find: 'Skip after 5 s', note: 'Intro: new choice "Skip after 5 s", a countdown and then it skips by itself (picture 03).' },
      { find: 'Separate rules for films', note: 'Separate rules for films: films get their own intro and credits choices. Off unless you want it.' },
      { find: 'Pause while the TV switches', note: 'Pause while the TV switches: waits 2 s while the TV changes refresh rate, so the opening isn\'t lost.' },
      { find: 'Picture format', note: 'Picture format: the default (Crop black bars); a change in the player is remembered for that film or show.' }] },
  '09-up-next-card': { file: '02 Up Next card during the credits - review', title: '02 Up Next card during the credits', notes: [
      { find: 'Up Next · in 30 s', up: 400, note: 'The card in the corner as the credits roll: the next episode, a countdown, Play now or Keep watching (stay with the credits).' }] },
  '10-skip-after-5-seconds': { file: '03 Skip intro counting down - review', title: '03 Skip intro counting down', notes: [
      { find: 'Skip intro · 3', note: 'With Intro set to "Skip after 5 s": the button counts down, the bar along its foot shows the time left, then it skips by itself. OK skips now.' },
      { find: 'Back keeps the intro', note: 'Back cancels the countdown and keeps the intro playing.' }] },
  '02-audio': { file: '04 Audio tab (whole page) - review', title: '04 Settings › Audio (whole page)',
    intro: 'Separate languages for films and TV are gone, as you asked: one Audio language row again.', notes: [
      { find: 'Never pick commentary', note: 'Never pick commentary or audio description: they\'re never chosen automatically; you can still pick them in the player.' },
      { find: 'Theme music', note: 'Theme music (new group, TV Show Pages): the show\'s theme tune plays softly while its page is open. Off · Quiet · Normal.' }] },
  '03-subtitles': { file: '05 Subtitles tab (whole page) - review', title: '05 Settings › Subtitles (whole page)',
    intro: 'Two languages and separate rules for films and TV are gone, as you asked.', notes: [
      { find: 'Forced only: signs', note: 'Show subtitles gains "Forced only": just signs and lines in another language, for when you watch without subtitles.' },
      { find: 'Also translate other languages', note: 'Already built: your Chinese show with Spanish scenes. To be proven on a playing video and the Shield (F26, issue 191).' },
      { find: 'Your style, full screen', note: 'Preview: your subtitle style, full screen over a film (picture 07).' },
      { find: 'Move up out of the controls', note: 'Move up out of the controls\' way: subtitles rise while the player\'s controls show (picture 06).' },
      { find: 'Gentler in HDR', note: 'Gentler in HDR: about 70% bright with a soft shadow during HDR and Dolby Vision, so white text doesn\'t glare. Only visible on an HDR screen.' },
      { find: 'Use my style for styled subtitles', note: 'Use my style for styled subtitles: ignore the fonts, colours and positions fancy (ASS/SSA) subtitles bring with them.' }] },
  '07-player-subtitles-risen-ends-at': { file: '06 Subtitles moved up, and the end time - review', title: '06 Player: subtitles moved up, and the end time', notes: [
      { find: 'come back', box: [600, 738, 720, 56], note: 'With the controls showing, the subtitle rises above them instead of hiding behind them; it drops back when they go.' },
      { find: 'Ends at 22:41', note: 'Show end time: "Ends at 22:41" beside the time left.' }] },
  '11-subtitle-preview': { file: '07 Subtitle style preview, full screen - review', title: '07 Subtitle style preview, full screen', notes: [
      { find: 'come back', box: [600, 858, 720, 56], note: 'A sample line in your current style over a film still.' },
      { find: 'Text size', up: 500, note: 'Change size and position and see it at once. "As in HDR" shows what Gentler in HDR looks like.' }] },
  '04-library': { file: '08 Library tab (whole page) - review', title: '08 Settings › Library (whole page)', notes: [
      { find: 'Hide ratings until watched', note: 'Hide ratings until watched: no scores on titles you haven\'t seen, so they don\'t sway you.' },
      { find: 'The badge on cards', note: 'Age ratings: the 12 / 15 / 18 badge on cards and pages, on or off.' },
      { find: 'Marks on posters', note: 'Marks on posters: choose which marks show (pictures 09 and 10).' },
      { find: 'OK on Continue Watching', note: 'OK on Continue Watching: plays straight away, or opens the title\'s page.' },
      { find: 'Continue Watching picture', note: 'Continue Watching picture: the episode\'s still, or the show\'s artwork.' },
      { find: 'Drop titles untouched for', note: 'Drop titles untouched for: they leave Continue Watching after this long; nothing is deleted.' },
      { find: 'Hide watched titles in Recently Added', note: 'Hide watched titles in Recently Added.' },
      { find: 'Warmer, dimmer pages', up: 700, note: 'Evening mode (new group): warmer, dimmer pages between the times you set; films are never changed (picture 11).' }] },
  '05-marks-on-posters-panel': { file: '09 Marks on posters - the choices - review', title: '09 Marks on posters: the choices', notes: [
      { find: 'Unwatched corner', note: 'Unwatched corner: a small white corner on titles you haven\'t started.' },
      { find: 'Watched tick', note: 'Watched tick: on titles you\'ve finished.' },
      { find: 'Episodes left', note: 'Episodes left: on shows, how many episodes you haven\'t watched.' }] },
  '06-posters-with-marks': { file: '10 Posters with the marks - review', title: '10 Posters with the marks', notes: [
      { find: 'Tidelands', up: 700, note: 'A number in the corner: episodes left to watch.' },
      { find: 'Harbour Lights', up: 700, note: 'A tick: finished.' },
      { find: 'Copper Coast', up: 700, note: 'A white corner: not started.' }] },
  '12-evening-mode-home': { file: '11 Evening mode on Home - review', title: '11 Evening mode on Home',
    intro: 'Judge the whole picture: is it pleasantly warm and calm, or just murky? Films and the player are never tinted.', notes: [] }
};
