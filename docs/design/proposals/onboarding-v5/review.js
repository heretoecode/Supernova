// Review copies for the owner (23 Dec 2026). Approved before; these show what each step does.
module.exports = {
  '01-welcome': { file: '01 Welcome - review', title: '01 Welcome', intro: 'Shown on the first start only.', notes: [
      { find: 'Start fresh', note: 'Start fresh: the three steps that follow (pictures 02–05).' },
      { find: 'Restore from a backup', note: 'Restore from a backup: pictures 07–10.' },
      { find: 'Or look around first', box: [640, 786, 640, 34], note: 'Back skips it all; every page is in the top bar.' }] },
  '02-access': { file: '02 Step 1 - Access to your files - review', title: '02 Step 1: access to your files', notes: [
      { find: 'Step 1 of 3', note: 'Every step says where you are.' },
      { find: 'Press Allow access', up: 60, note: 'What Android will show, in three plain steps.' },
      { find: 'Allow access', up: 70, note: 'Allow access opens Android\'s page; Back returns here.' },
      { find: 'Not now is fine', note: 'Not now: it asks again only when a folder needs it.' }] },
  '03-add-videos': { file: '03 Step 2 - Add your videos - review', title: '03 Step 2: add your videos', notes: [
      { find: 'Choose folders', note: 'Folders on this device.' },
      { find: 'USB drive · 1.8 TB', note: 'Drives found are listed, ready to tick.' },
      { find: 'Added in Files · SFTP', note: 'Connections you already have in Files.' },
      { find: 'Computer or NAS, WebDAV', note: 'Add a server here too.' }] },
  '10-add-videos-no-access': { file: '04 Step 2 if you skipped access - review', title: '04 Step 2 if you pressed Not now', notes: [
      { find: 'Needs access to your files first', note: 'Folders on this device say they need access; OK asks for it there and then.' }] },
  '04-languages': { file: '05 Step 3 - Languages - review', title: '05 Step 3: languages', notes: [
      { find: 'Audio language', note: 'Audio language.' },
      { find: 'On, in this language', note: 'Subtitles on or off, and in which language.' },
      { find: 'From this device', note: 'Country for "where to watch", taken from the Shield.' },
      { find: 'Finish and start scanning', note: 'Only now does anything get scanned.' }] },
  '05-finding': { file: '06 Finding your videos - review', title: '06 Finding your videos', notes: [
      { find: 'Finding your videos', box: [740, 456, 440, 64], note: 'Home fills in as titles are found; you can look around meanwhile.' }] },
  '06-choose-backup': { file: '07 Restore - choose a backup - review', title: '07 Restore: choose a backup', notes: [
      { find: 'Found in Download', note: 'Looks in the usual backups folder.' },
      { find: 'Today · 21:10', note: 'Newest first, with what each holds and its size.' },
      { find: 'Backup from another device?', note: 'How to bring one from elsewhere.' },
      { find: 'Use another folder', note: 'Or look in another folder or on a USB drive.' }] },
  '06b-no-backups': { file: '08 Restore - no backups found - review', title: '08 Restore: none found', notes: [
      { find: 'No backups found yet', note: 'Says where it looked.' },
      { find: 'It shows up here by itself', note: 'Copy one in and it appears; no restart.' },
      { find: 'Or press Back to start fresh', note: 'Back goes to Start fresh.' }] },
  '07-in-this-backup': { file: '09 Restore - what\'s in the backup - review', title: '09 Restore: what\'s in it', notes: [
      { find: 'All tabs', note: 'Each part, with how much of it there is.' },
      { find: '2, sign-in needed after', note: 'Connections come back without passwords.' },
      { find: 'Restore this backup', note: 'Restore, or choose another.' }] },
  '08-restoring': { file: '10 Restoring - review', title: '10 Restoring', notes: [
      { find: 'Settings, rows and pages are back', note: 'Says what\'s done and what\'s next.' }] },
  '09-restored': { file: '11 Restored - review', title: '11 Restored', notes: [
      { find: 'Backups never keep usernames or passwords', note: 'Explains the sign-ins.' },
      { find: 'SFTP · sign-in needed', note: 'Each connection that needs signing in.' },
      { find: 'Restart now', note: 'Restart now, or sign in later in Files.' }] }
};
