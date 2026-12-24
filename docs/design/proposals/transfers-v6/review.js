// Review copies for the owner (23 Dec 2026). Approved before.
module.exports = {
  '01-copy-to-this-device': { file: '01 Copy to this device - review', title: '01 Copy to this device', notes: [
      { find: 'Copy to this device', box: [1052, 508, 576, 80], note: 'In a network file\'s menu: copy it to the Shield, with where it goes and its size.' }] },
  '02-copy-started': { file: '02 Copy started - review', title: '02 Copy started', notes: [
      { find: 'Copying · 3%', note: 'The row shows progress; you can still play it.' },
      { find: 'Follow it in Files', up: 120, note: 'The usual notice, with Undo.' }] },
  '03-transfers-tab': { file: '03 Files - Transfers tab - review', title: '03 Files › Transfers', notes: [
      { find: 'Transfers', box: [850, 128, 230, 44], note: 'New tab in Files, with a count of what needs you.' },
      { find: 'Needs your OK', up: 60, note: 'Needs your OK: paused, with the reason.' },
      { find: 'slowed while you watch', note: 'Copying now: slowed while you watch. Boost this or Boost all.' },
      { find: 'one copy at a time', note: 'Waiting: one copy at a time.' },
      { find: 'Every new episode, from any connection', note: 'Shows set to bring each new episode.' },
      { find: 'Copied and checked', note: 'Finished, each one checked.' }] },
  '04-needs-your-ok': { file: '04 A copy that needs your OK - review', title: '04 Needs your OK', notes: [
      { find: 'Copy anyway', up: 60, note: 'Copy anyway, choose another folder, or cancel.' }] },
  '05-boosted': { file: '05 Boosted - review', title: '05 Boosted', notes: [
      { find: 'boosted until done', note: 'Full speed until done; Stop boost to undo.' }] },
  '06-play-during-boost': { file: '06 Playing while boosted - review', title: '06 Playing during a boost', notes: [
      { find: 'Boost is on', up: 200, note: 'Warns playback may stutter; slow the copies or keep boost.' }] },
  '07-bring-new-episodes': { file: '07 Bring new episodes to this device - review', title: '07 Bring new episodes', notes: [
      { find: 'Bring new episodes to this device', note: 'In a show\'s More menu: each new episode is copied to the Shield and checked.' }] }
};
